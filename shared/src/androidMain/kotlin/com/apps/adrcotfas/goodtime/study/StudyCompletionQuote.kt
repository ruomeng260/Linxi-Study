package com.apps.adrcotfas.goodtime.study

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.provider.Settings
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.apps.adrcotfas.goodtime.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.koin.compose.koinInject

internal class StudyCompletionRepository(context: Context) {
    private val prefs = context.completionPreferences()
    private val boot = Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, 0)
    private val connectivity = context.getSystemService(ConnectivityManager::class.java)
    private val daily = DailyQuoteRepository(context)
    private val focusQuotes by lazy { context.readCompletionQuotes(R.raw.study_completion_focus) }
    private val restQuotes by lazy { context.readCompletionQuotes(R.raw.study_completion_rest) }

    suspend fun quoteFor(isBreak: Boolean, sessionStartTime: Long): StudyQuote? = withContext(Dispatchers.IO) {
        if (sessionStartTime <= 0L) return@withContext null
        synchronized(this@StudyCompletionRepository) {
            val group = if (isBreak) "rest" else "focus"
            val event = "$boot:$sessionStartTime"
            val previous = prefs.getString("${group}_last", null)?.let {
                runCatching { Json.decodeFromString<StudyQuote>(it) }.getOrNull()
            }
            if (previous != null && prefs.getString("${group}_event", null) == event) return@synchronized previous

            val local = if (isBreak) restQuotes else focusQuotes
            val online = if (onlineEnabled()) readOnline(group) else emptyList()
            val lines = local.map { StudyQuote(it, "", "") } + online
            val used = prefs.getStringSet("${group}_used", emptySet()).orEmpty()
            val remaining = lines.filterNot { it.text in used }
            val line = remaining.randomOrNull() ?: lines.filterNot { it.text == previous?.text }.random()
            val nextUsed = if (remaining.isEmpty()) setOf(line.text) else used + line.text
            prefs.edit()
                .putString("${group}_event", event)
                .putString("${group}_last", Json.encodeToString(line))
                .putStringSet("${group}_used", nextUsed)
                .commit()
            line
        }
    }

    fun onlineEnabled(): Boolean = prefs.getBoolean("online_enabled", true)

    fun setOnlineEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("online_enabled", enabled).remove("refresh_attempt").apply()
    }

    fun onlineConnections() = callbackFlow<Unit> {
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
                if (capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)) trySend(Unit)
            }
        }
        connectivity.registerDefaultNetworkCallback(callback)
        awaitClose { connectivity.unregisterNetworkCallback(callback) }
    }.conflate()

    suspend fun refreshOnline() = withContext(Dispatchers.IO) {
        val connected = connectivity.getNetworkCapabilities(connectivity.activeNetwork)
            ?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true
        if (!connected) return@withContext
        synchronized(DailyQuoteRepository.quoteStorageLock) {
            val now = System.currentTimeMillis()
            val last = prefs.getLong("refresh_attempt", 0)
            if (!onlineEnabled() || now - last in 0 until REFRESH_INTERVAL_MS) return@withContext
            prefs.edit().putLong("refresh_attempt", now).apply()
        }
        repeat(2) { attempt ->
            if (attempt > 0) delay(1_000)
            if (!onlineEnabled()) return@withContext
            daily.fetchOnline()?.let(::cacheOnline)
        }
    }

    private fun cacheOnline(quote: StudyQuote) {
        val focus = focusTerms.any(quote.text::contains)
        val rest = restTerms.any(quote.text::contains)
        if (focus == rest || unsuitableTerms.any(quote.text::contains)) return
        val group = if (rest) "rest" else "focus"
        synchronized(DailyQuoteRepository.quoteStorageLock) {
            val reserved = prefs.getStringSet("online_texts", emptySet()).orEmpty()
            if (!onlineEnabled() || quote.text in reserved || daily.reservesText(quote.text) ||
                quote.text in focusQuotes || quote.text in restQuotes
            ) return
            val updated = (readOnline(group) + quote).takeLast(32)
            prefs.edit()
                .putString("online_$group", Json.encodeToString(updated))
                .putStringSet("online_texts", reserved + quote.text)
                .apply()
        }
    }

    private fun readOnline(group: String): List<StudyQuote> =
        runCatching {
            Json.decodeFromString<List<StudyQuote>>(prefs.getString("online_$group", "[]").orEmpty())
        }.getOrDefault(emptyList())

    private fun Context.readCompletionQuotes(resource: Int): List<String> =
        resources.openRawResource(resource).bufferedReader(Charsets.UTF_8).use { it.readLines() }
            .filter { it.isNotBlank() }

    companion object {
        private const val REFRESH_INTERVAL_MS = 6 * 60 * 60 * 1000L
        private val focusTerms = listOf("读书", "求知", "学问", "积累", "思考", "练习", "专注", "坚持", "耕耘", "勤学", "光阴", "磨砺", "学而")
        private val restTerms = listOf("歇", "从容", "闲适", "缓缓", "清风", "闲坐", "松弛", "心安", "小憩", "休息", "散步", "悠然", "静坐")
        private val unsuitableTerms = listOf("死", "痛苦", "仇恨", "绝望", "孤独", "杀", "恐惧")

        private fun Context.completionPreferences() = getSharedPreferences("study_completion_quotes", Context.MODE_PRIVATE)

        fun reservesOnlineText(context: Context, text: String): Boolean =
            text in context.completionPreferences().getStringSet("online_texts", emptySet()).orEmpty()
    }
}

@Composable
internal actual fun StudyAutoCompletionQuote() {
    val repository = koinInject<StudyCompletionRepository>()
    val scope = rememberCoroutineScope()
    val date = rememberStudyTime().toLocalDate()
    LifecycleResumeEffect(repository, date) {
        val refresh = scope.launch { repository.onlineConnections().collect { repository.refreshOnline() } }
        onPauseOrDispose { refresh.cancel() }
    }
}

@Composable
internal actual fun StudyFinishTheme(isBreak: Boolean, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Color(0xFF69517D),
            onPrimary = Color.White,
            surface = if (isBreak) Color(0xFFE2F1EC) else Color(0xFFFFE9D8),
            surfaceContainerLow = Color(0xFFF5EFF5),
            surfaceContainer = Color(0xFFF1EBF3),
            surfaceContainerHigh = Color(0xFFEFE7F3),
            surfaceContainerHighest = Color(0xFFE9E1EF),
            onSurface = DeskTitle,
            onSurfaceVariant = DeskHint,
            secondaryContainer = if (isBreak) Color(0xFFDCEFE8) else Color(0xFFFFE4CE),
            onSecondaryContainer = if (isBreak) Color(0xFF305F54) else Color(0xFF804728),
            outline = Color(0xFF92889B),
        ),
        content = content,
    )
}

@Composable
internal actual fun StudyCompletionHeader(title: String, sessionStartTime: Long, isBreak: Boolean, duration: String, label: String) {
    val line = if (sessionStartTime > 0L) key(sessionStartTime, isBreak) {
        val repository = koinInject<StudyCompletionRepository>()
        val quote by produceState<StudyQuote?>(null) { value = repository.quoteFor(isBreak, sessionStartTime) }
        quote
    } else null
    val speaking by timerSpeech.collectAsStateWithLifecycle()
    val settings = rememberDeskCompanionSettings()
    val showCharacter = settings.position != DeskCompanionPosition.HIDDEN && sessionStartTime > 0L
    val illustration: @Composable () -> Unit = {
        val face = speaking?.face ?: if (isBreak) RuolinFace.OpenBook else RuolinFace.Confetti
        DeskSticker(face, Modifier.size(88.dp))
    }
    Row(
        Modifier.fillMaxWidth().padding(start = 6.dp, end = 6.dp, top = 12.dp, bottom = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (showCharacter && settings.position == DeskCompanionPosition.LEFT) illustration()
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                if (label.isBlank()) title else "$title  ·  $label",
                color = MaterialTheme.colorScheme.onSecondaryContainer, style = MaterialTheme.typography.titleSmall,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Text(duration, style = MaterialTheme.typography.headlineLarge, color = DeskTitle, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
            val caption = speaking?.text ?: line?.text
            if (caption != null) Text(caption, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (speaking == null && line != null && line.author.isNotBlank()) {
                Text("${line.author} · ${line.source}", style = MaterialTheme.typography.labelSmall)
            }
        }
        if (showCharacter && settings.position == DeskCompanionPosition.RIGHT) illustration()
    }
}

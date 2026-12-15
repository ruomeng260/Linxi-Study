/**
 *     Goodtime Productivity
 *     Copyright (C) 2025 Adrian Cotfas
 *
 *     This program is free software: you can redistribute it and/or modify
 *     it under the terms of the GNU General Public License as published by
 *     the Free Software Foundation, either version 3 of the License, or
 *     (at your option) any later version.
 *
 *     This program is distributed in the hope that it will be useful,
 *     but WITHOUT ANY WARRANTY; without even the implied warranty of
 *     MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *     GNU General Public License for more details.
 *
 *     You should have received a copy of the GNU General Public License
 *     along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
package com.apps.adrcotfas.goodtime.study

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.json.JSONObject
import java.net.URL
import java.time.LocalDate
import javax.net.ssl.HttpsURLConnection

@Serializable
data class StudyQuote(val text: String, val author: String, val source: String, val url: String = "")

/** Stable per local date. Online candidates are saved for a later day, never swapped into a running session. */
class DailyQuoteRepository(context: Context) {
    private val context = context.applicationContext
    private val prefs = this.context.getSharedPreferences("study_daily_quote_v1", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun today(date: LocalDate = LocalDate.now()): StudyQuote = withContext(Dispatchers.IO) {
        synchronized(quoteStorageLock) {
            val day = date.toString()
            val saved = runCatching { json.decodeFromString<StudyQuote>(prefs.getString("shown", "").orEmpty()) }.getOrNull()
            if (prefs.getString("shown_day", "") == day && saved != null) return@synchronized saved
            val pending = runCatching { json.decodeFromString<StudyQuote>(prefs.getString("candidate", "").orEmpty()) }.getOrNull()
            val lastText = saved?.text
            val chosen = pending?.takeIf { it.text != lastText } ?: chooseLocal(date, lastText)
            check(
                prefs.edit().putString("shown_day", day).putString("shown", json.encodeToString(chosen))
                    .putStringSet("shown_texts", prefs.getStringSet("shown_texts", emptySet()).orEmpty() + chosen.text)
                    .remove("candidate").commit(),
            )
            chosen
        }
    }

    suspend fun refreshCandidate(date: LocalDate = LocalDate.now()) = withContext(Dispatchers.IO) {
        val day = date.toString()
        if (!prefs.getBoolean("online", true) || prefs.getString("attempt_day", "") == day) return@withContext
        // Avoid repeated requests while moving between settings and the focus screen.
        prefs.edit().putString("attempt_day", day).apply()
        val candidate = fetchOnline() ?: return@withContext
        synchronized(quoteStorageLock) {
            if (!StudyCompletionRepository.reservesOnlineText(context, candidate.text)) {
                prefs.edit().putString("candidate", json.encodeToString(candidate)).apply()
            }
        }
    }

    internal fun reservesText(text: String): Boolean =
        LOCAL_QUOTES.any { it.text == text } ||
            text in prefs.getStringSet("shown_texts", emptySet()).orEmpty() ||
            listOf("shown", "candidate").any { key ->
                runCatching { json.decodeFromString<StudyQuote>(prefs.getString(key, "").orEmpty()).text }.getOrNull() == text
            }

    internal fun fetchOnline(): StudyQuote? {
        return runCatching {
            val connection = URL("https://v1.hitokoto.cn/?c=d&c=i&c=k&min_length=8&max_length=48").openConnection() as HttpsURLConnection
            connection.connectTimeout = 4000
            connection.readTimeout = 4000
            try {
                require(connection.responseCode == 200)
                val text = connection.inputStream.bufferedReader().use { reader ->
                    val buffer = CharArray(16_385)
                    var used = 0
                    while (used < buffer.size) {
                        val count = reader.read(buffer, used, buffer.size - used)
                        if (count < 0) break
                        used += count
                    }
                    require(used <= 16_384)
                    String(buffer, 0, used)
                }
                val data = JSONObject(text)
                StudyQuote(data.optString("hitokoto"), data.optString("from_who"), data.optString("from"))
                    .takeIf(::isSuitableOnlineQuote)
            } finally {
                connection.disconnect()
            }
        }.getOrNull()
    }

    fun onlineEnabled(): Boolean = prefs.getBoolean("online", true)
    fun setOnlineEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("online", enabled).apply()
    }

    companion object {
        internal val quoteStorageLock = Any()
        private val cliches = listOf("加油", "你若盛开", "全力以赴", "成功的路", "相信自己", "最好的自己", "坚持就是胜利", "逆袭", "鸡汤", "努力就", "梦想就")

        // Only named, attributed literary/poetic/thought excerpts are candidates. This is a tone
        // filter, not proof of attribution; the provider's original source is retained for inspection.
        fun isSuitableOnlineQuote(quote: StudyQuote): Boolean = quote.text.length in 8..48 &&
            quote.author.isNotBlank() && quote.author != "null" && quote.source.isNotBlank() && quote.source != "null" &&
            quote.author.length <= 40 && quote.source.length <= 100 &&
            cliches.none { quote.text.contains(it) } && quote.text.none { it == '\n' || it == '<' || it == '>' }

        fun chooseLocal(date: LocalDate, previous: String? = null): StudyQuote {
            val index = Math.floorMod(date.toEpochDay(), LOCAL_QUOTES.size.toLong()).toInt()
            val first = LOCAL_QUOTES[index]
            return if (first.text == previous) LOCAL_QUOTES[(index + 1) % LOCAL_QUOTES.size] else first
        }

        val LOCAL_QUOTES = listOf(
            StudyQuote("草木有本心，何求美人折。", "张九龄", "感遇十二首·其一"),
            StudyQuote("不能亲手创造的东西，我就还没有理解。", "理查德·费曼", "黑板留句·自译", "https://magazine.caltech.edu/post/biology-through-the-eyes-of-a-physicist"),
            StudyQuote("纵浪大化中，不喜亦不惧。", "陶渊明", "形影神·神释"),
            StudyQuote("我居住在可能之中。", "艾米莉·狄金森", "诗作 Fr466·首句自译", "https://www.emilydickinsonmuseum.org/emily-dickinson/poetry/tips-for-reading/"),
            StudyQuote("为学日益，为道日损。", "老子", "道德经·第四十八章"),
            StudyQuote("君子欲讷于言而敏于行。", "孔子", "论语·里仁"),
            StudyQuote("学而不思则罔，思而不学则殆。", "孔子", "论语·为政"),
            StudyQuote("知之者不如好之者，好之者不如乐之者。", "孔子", "论语·雍也"),
            StudyQuote("君子博学而日参省乎己，则知明而行无过矣。", "荀子", "劝学"),
            StudyQuote("知困，然后能自强也。", "礼记", "学记"),
            StudyQuote("行到水穷处，坐看云起时。", "王维", "终南别业"),
            StudyQuote("此中有真意，欲辨已忘言。", "陶渊明", "饮酒·其五"),
            StudyQuote("一旦事实与假说相悖，就放弃那个假说，无论曾多么喜爱它。", "查尔斯·达尔文", "自传·节译", "https://darwin-online.org.uk/converted/pdf/1902_Autobiography_F1473.pdf"),
            StudyQuote("看似寻常最奇崛，成如容易却艰辛。", "王安石", "题张司业诗"),
            StudyQuote("纸上得来终觉浅，绝知此事要躬行。", "陆游", "冬夜读书示子聿"),
            StudyQuote("江山留胜迹，我辈复登临。", "孟浩然", "与诸子登岘山"),
            StudyQuote("人生如逆旅，我亦是行人。", "苏轼", "临江仙·送钱穆父"),
            StudyQuote("何须浅碧深红色，自是花中第一流。", "李清照", "鹧鸪天·桂花"),
            StudyQuote("万物静观皆自得，四时佳兴与人同。", "程颢", "秋日偶成"),
            StudyQuote("我们知道自己是什么，却不知道自己可能成为什么。", "威廉·莎士比亚", "哈姆雷特·第四幕第五场·自译", "https://shakespeare.folger.edu/downloads/pdf/hamlet_PDF_FolgerShakespeare.pdf"),
        )
    }
}

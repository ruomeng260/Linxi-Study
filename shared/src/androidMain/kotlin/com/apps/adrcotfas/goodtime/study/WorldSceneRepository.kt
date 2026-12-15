package com.apps.adrcotfas.goodtime.study

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.apps.adrcotfas.goodtime.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.URL
import java.time.LocalDate
import javax.net.ssl.HttpsURLConnection
import kotlin.random.Random

internal const val WORLD_SCENES_KEY = "world_scenes"
internal const val WORLD_MODE = "world_scene_mode"
internal const val WORLD_FIXED = "world_scene_fixed"
internal const val WORLD_INTERVAL = "world_scene_interval"
internal const val WORLD_LAST_SCENE = "world_scene_last"
internal const val WORLD_REFRESH = "world_scene_refresh"

internal enum class WorldRotation(val title: String) {
    Ordered("顺序轮换"), Shuffled("随机轮换"), Fixed("固定风景"),
}

internal data class WorldSelection(val enabled: Boolean, val rotation: WorldRotation, val fixed: Int, val interval: Int) {
    fun index(day: LocalDate): Int {
        if (rotation == WorldRotation.Fixed) return fixed
        val count = worldSceneSources.size
        val step = Math.floorDiv(day.toEpochDay(), interval.toLong())
        val position = Math.floorMod(step, count.toLong()).toInt()
        if (rotation == WorldRotation.Ordered) return position
        val cycle = Math.floorDiv(step, count.toLong())
        fun order(seed: Long) = worldSceneSources.indices.shuffled(Random(seed))
        val order = order(cycle).toMutableList()
        if (order.first() == order(cycle - 1).last()) {
            val first = order[0]
            order[0] = order[1]
            order[1] = first
        }
        return order[position]
    }
}

internal fun SharedPreferences.worldSelection() = WorldSelection(
    enabled = getBoolean(WORLD_SCENES_KEY, false),
    rotation = WorldRotation.entries.firstOrNull { it.name == getString(WORLD_MODE, null) } ?: WorldRotation.Ordered,
    fixed = getInt(WORLD_FIXED, 0).coerceIn(worldSceneSources.indices),
    interval = getInt(WORLD_INTERVAL, 1).coerceIn(1, 7),
)

internal data class WorldScene(
    val title: String,
    val photo: String,
    val page: String,
    val photographer: String,
    val offline: Int,
    val offlineFile: String,
    val offlineCredit: String,
)

internal val worldSceneSources = listOf(
    WorldScene("加拿大梦莲湖", "1746147520347-4b4574999995", "o5nOR7XVPZw", "Joshua Woroniecki",
        R.drawable.world_moraine, "Moraine_Lake_Panorama.jpg", "Farwestern · 公有领域"),
    WorldScene("新西兰米尔福德峡湾", "1519872833225-f27c707002e9", "heJsYOyzTIY", "Jeff Finley",
        R.drawable.world_milford, "00_1371_New_Zealand_-_Milford_Sound.jpg", "W. Bulach · CC BY-SA 4.0"),
    WorldScene("意大利多洛米蒂", "1521534282958-93bd18297354", "pn_Pp9P8P2U", "Wolfgang Moritzer",
        R.drawable.world_dolomites, "Panoramica_Tre_Cime_di_Lavaredo.jpg", "Angeloperrone · CC BY-SA 4.0"),
)

private fun WorldScene.cacheFile(context: Context) =
    File(File(context.cacheDir, "world-unsplash").apply { mkdirs() }, "$photo.jpg")

internal suspend fun loadWorldPreview(context: Context, scene: WorldScene): Bitmap? = withContext(Dispatchers.IO) {
    BitmapFactory.decodeFile(scene.cacheFile(context).path) ?: BitmapFactory.decodeResource(context.resources, scene.offline)
}

internal suspend fun refreshWorldPhoto(context: Context, scene: WorldScene, force: Boolean): Bitmap? = withContext(Dispatchers.IO) {
    val file = scene.cacheFile(context)
    if (!force) BitmapFactory.decodeFile(file.path)?.let { return@withContext it }
    for (width in listOf(1280, 960)) {
        val downloaded = downloadWorldPhoto(scene, width, file)
        if (downloaded != null) return@withContext downloaded
    }
    null
}

private fun downloadWorldPhoto(scene: WorldScene, width: Int, file: File): Bitmap? = runCatching {
    val connection = URL("https://images.unsplash.com/photo-${scene.photo}?w=$width&q=78&fit=max&fm=jpg")
        .openConnection() as HttpsURLConnection
    connection.connectTimeout = 6000
    connection.readTimeout = 6000
    connection.setRequestProperty("User-Agent", "Linxi/1.0 Android scene viewer")
    try {
        check(connection.responseCode == 200)
        check(connection.contentType?.startsWith("image/") == true)
        val bytes = connection.inputStream.use { input ->
            val output = java.io.ByteArrayOutputStream()
            val buffer = ByteArray(8192)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                check(output.size() + count <= 2_000_000)
                output.write(buffer, 0, count)
            }
            output.toByteArray()
        }
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        require(bounds.outWidth in 320..2400 && bounds.outHeight in 160..2400)
        requireNotNull(BitmapFactory.decodeByteArray(bytes, 0, bytes.size)).also {
            val cache = android.util.AtomicFile(file)
            val stream = cache.startWrite()
            try {
                stream.write(bytes)
                cache.finishWrite(stream)
            } catch (failure: java.io.IOException) {
                cache.failWrite(stream)
                throw failure
            }
        }
    } finally {
        connection.disconnect()
    }
}.onFailure { android.util.Log.w("WorldSceneRepository", "Could not download ${scene.photo} at $width px", it) }.getOrNull()

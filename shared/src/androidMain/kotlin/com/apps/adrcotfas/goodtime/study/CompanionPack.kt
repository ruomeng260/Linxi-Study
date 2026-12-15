package com.apps.adrcotfas.goodtime.study

import android.content.Context
import android.content.pm.PackageManager
import android.content.res.AssetManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.AudioAttributes
import android.media.MediaDataSource
import android.media.MediaPlayer
import android.util.Log
import java.io.DataInputStream
import java.io.FileNotFoundException
import java.io.IOException
import java.security.GeneralSecurityException
import java.security.MessageDigest
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

// Offline packaging for separately distributed art. The signing certificate is
// public, so this is a barrier to casual extraction, not a secret or a DRM check.
internal class CompanionPack private constructor(
    private val assets: AssetManager,
    private val key: SecretKeySpec,
    private val entries: Map<String, Pair<Int, Int>>,
) {
    private val captions by lazy {
        try {
            org.json.JSONObject(String(read("voice/captions.json"), Charsets.UTF_8))
        } catch (_: IOException) {
            org.json.JSONObject()
        }
    }

    companion object {
        fun caption(id: String) = instance?.captions?.optString(id).orEmpty()

        private const val FILE = "linxi.lxp"
        @Volatile private var loaded = false
        @Volatile private var instance: CompanionPack? = null

        fun get(context: Context): CompanionPack? {
            if (!loaded) synchronized(this) {
                if (!loaded) {
                    instance = try {
                        open(context.applicationContext)
                    } catch (_: FileNotFoundException) {
                        null // The community build does not ship the character pack.
                    } catch (e: GeneralSecurityException) {
                        Log.w("CompanionPack", "The media index does not match this build", e)
                        null
                    } catch (e: IOException) {
                        Log.w("CompanionPack", "Missing or unreadable media index", e)
                        null
                    }
                    loaded = true
                }
            }
            return instance
        }

        @Suppress("DEPRECATION")
        private fun open(context: Context): CompanionPack {
            val assets = context.assets
            val input = assets.open(FILE, AssetManager.ACCESS_RANDOM)
            return DataInputStream(input).use { stream ->
                if (stream.readInt() != 0x4c585031) throw IOException("Unknown media version")
                val salt = ByteArray(16).also(stream::readFully)
                val offset = stream.readInt()
                val cert = context.packageManager.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES)
                    .signatures!!.first().toByteArray()
                val hash = MessageDigest.getInstance("SHA-256")
                val key = SecretKeySpec(hash.digest(hash.digest(cert) + salt), "AES")
                if (stream.skipBytes(offset - 24) != offset - 24) throw IOException("Incomplete media pack")
                val index = decrypt(key, "index", stream.readBytes())
                val entries = DataInputStream(index.inputStream()).use { data ->
                    val count = data.readInt()
                    buildMap { repeat(count) { put(data.readUTF(), data.readInt() to data.readInt()) } }
                }
                CompanionPack(assets, key, entries)
            }
        }

        private fun decrypt(key: SecretKeySpec, name: String, sealed: ByteArray): ByteArray {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, sealed, 0, 12))
            cipher.updateAAD(name.toByteArray())
            return cipher.doFinal(sealed, 12, sealed.size - 12)
        }
    }

    fun read(name: String): ByteArray {
        val (offset, size) = entries[name] ?: throw FileNotFoundException(name)
        val data = ByteArray(size)
        DataInputStream(assets.open(FILE, AssetManager.ACCESS_RANDOM)).use {
            if (it.skipBytes(offset) != offset) throw IOException("Incomplete media pack")
            it.readFully(data)
        }
        return try {
            decrypt(key, name, data)
        } catch (failure: GeneralSecurityException) {
            throw IOException("Invalid media entry", failure)
        }
    }

    fun bitmap(name: String): Bitmap {
        val data = read(name)
        return BitmapFactory.decodeByteArray(data, 0, data.size) ?: throw IOException("Bad bitmap")
    }

    fun source(name: String): MediaDataSource = object : MediaDataSource() {
        private val data = read(name)
        override fun getSize() = data.size.toLong()
        override fun readAt(position: Long, buffer: ByteArray, offset: Int, size: Int): Int {
            if (size == 0) return 0
            if (position < 0 || position >= data.size) return -1
            val start = position.toInt()
            val count = minOf(size, data.size - start)
            data.copyInto(buffer, offset, start, start + count)
            return count
        }
        override fun close() = Unit
    }
}

fun companionWallpaper(context: Context, name: String): Bitmap? =
    CompanionPack.get(context)?.bitmap("startup/study_startup_$name.webp")

internal fun Context.voicePlayer(audio: String, attributes: AudioAttributes): MediaPlayer? {
    val pack = CompanionPack.get(this) ?: return null
    val player = MediaPlayer()
    try {
        player.setAudioAttributes(attributes)
        player.setDataSource(pack.source("voice/jingxue_voice_$audio.ogg"))
        player.prepare()
        return player
    } catch (failure: IOException) {
        Log.w("CompanionPack", "Cannot prepare speech", failure)
        player.release()
        return null
    }
}

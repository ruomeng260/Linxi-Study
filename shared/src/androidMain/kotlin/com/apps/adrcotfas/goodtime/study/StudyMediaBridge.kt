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

import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.media.AudioManager
import android.os.Build
import android.media.MediaMetadata
import android.media.browse.MediaBrowser
import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.service.media.MediaBrowserService
import android.service.notification.NotificationListenerService
import android.view.KeyEvent
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.Closeable

/** The system binding enables media-session access. Other apps' notifications are not collected. */
class NeteaseNotificationListener : NotificationListenerService()

data class MusicSource(val packageName: String, val label: String)

data class StudyPlayback(
    val authorized: Boolean = false,
    val connected: Boolean = false,
    val playing: Boolean = false,
    val title: String = "",
    val artist: String = "",
    val canToggle: Boolean = false,
    val starting: Boolean = false,
    val startMessage: String? = null,
    val canSkip: Boolean = false,
    val canPrevious: Boolean = false,
    val canSeek: Boolean = false,
    val artwork: Bitmap? = null,
    val duration: Long = 0,
    val position: Long = 0,
    val updatedAt: Long = 0,
    val speed: Float = 0f,
    val source: MusicSource? = null,
    val sources: List<MusicSource> = emptyList(),
)

class StudyMediaBridge(private val context: Context) : Closeable {
    private val manager = context.getSystemService(MediaSessionManager::class.java)
    private val component = ComponentName(context, NeteaseNotificationListener::class.java)
    private val handler = Handler(Looper.getMainLooper())
    private val mutableState = MutableStateFlow(StudyPlayback())
    val state = mutableState.asStateFlow()
    private val preferences = context.getSharedPreferences("study_music", Context.MODE_PRIVATE)
    private var selected = preferences.getString("source_package", null)
        ?: listOf("com.netease.cloudmusic", "com.netease.cloudmusic.lite").firstOrNull { canLaunch(it) }
    private var sources = emptyList<MusicSource>()
    private var controller: MediaController? = null
    private var browser: MediaBrowser? = null
    private var starting = false
    private var foreground = false
    private var openedForPlay = false
    private var requestedSession: MediaSession.Token? = null
    private var startMessage: String? = null
    private val connectSource = Runnable {
        if (starting && requestedSession == null) selected?.let(::startFromMediaService)
    }
    private val openPlayer = Runnable { launchForPlayback() }
    private val startTimeout = Runnable {
        if (browser?.isConnected == false) disconnectBrowser()
        finishStart("尚未开始播放，请先在音乐应用内完成首次设置并选一首歌。")
    }
    private var listening = false
    private val sessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { attach(it.orEmpty()) }
    private val callback = object : MediaController.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadata?) = publish()
        override fun onPlaybackStateChanged(state: PlaybackState?) {
            controller?.let(::playWhenConnected)
            publish()
        }
        override fun onSessionDestroyed() {
            disconnectBrowser()
            setController(null)
            refresh()
        }
    }

    fun setForeground(value: Boolean) {
        foreground = value
    }

    fun refresh() {
        sources = availableSources(emptyList())
        val authorized = context.packageName in NotificationManagerCompat.getEnabledListenerPackages(context)
        if (!authorized) {
            close()
            publish(authorized = false)
            return
        }
        try {
            if (!listening) {
                manager.addOnActiveSessionsChangedListener(sessionsListener, component, handler)
                listening = true
            }
            attach(manager.getActiveSessions(component))
        } catch (_: SecurityException) {
            close()
            publish(authorized = false)
        }
    }

    private fun attach(sessions: List<MediaController>) {
        sources = availableSources(sessions)
        val selectedSessions = sessions.filter { it.packageName == selected }
        val browserSession = browser?.takeIf { it.isConnected }
        val next = selectedSessions.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
            ?: selectedSessions.firstOrNull { it.canStart() }
            ?: browserSession?.let { activeBrowser ->
                controller?.takeIf { it.sessionToken == activeBrowser.sessionToken }
                    ?: MediaController(context, activeBrowser.sessionToken)
            }
            ?: selectedSessions.firstOrNull()
        setController(next)
        if (next != null) playWhenConnected(next)
        publish()
    }

    private fun setController(next: MediaController?) {
        if (controller?.sessionToken != next?.sessionToken) {
            controller?.unregisterCallback(callback)
            controller = next
            next?.registerCallback(callback, handler)
        }
    }

    private fun publish(authorized: Boolean = true) {
        val current = controller
        val playback = current?.playbackState
        val actions = playback?.actions ?: 0L
        val playing = playback?.state == PlaybackState.STATE_PLAYING
        if (playing) {
            starting = false
            startMessage = null
            handler.removeCallbacks(connectSource)
            handler.removeCallbacks(startTimeout)
            handler.removeCallbacks(openPlayer)
        }
        val metadata = current?.metadata
        mutableState.value = StudyPlayback(
            authorized = authorized,
            connected = current != null,
            playing = playing,
            title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE).orEmpty(),
            artist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST).orEmpty(),
            canToggle = actions and (if (playing) PlaybackState.ACTION_PAUSE else PlaybackState.ACTION_PLAY) != 0L ||
                actions and PlaybackState.ACTION_PLAY_PAUSE != 0L,
            starting = starting,
            startMessage = startMessage,
            canSkip = actions and PlaybackState.ACTION_SKIP_TO_NEXT != 0L,
            canPrevious = actions and PlaybackState.ACTION_SKIP_TO_PREVIOUS != 0L,
            canSeek = actions and PlaybackState.ACTION_SEEK_TO != 0L,
            artwork = metadata?.description?.iconBitmap,
            duration = metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L,
            position = playback?.position ?: 0L,
            updatedAt = playback?.lastPositionUpdateTime ?: 0L,
            speed = playback?.playbackSpeed ?: 0f,
            source = selected?.let { MusicSource(it, appLabel(it)) },
            sources = sources,
        )
    }

    fun toggle() {
        val playback = state.value
        if (starting) return
        if (!playback.authorized) {
            openAuthorization()
            return
        }
        if (playback.playing) {
            if (playback.canToggle) controller?.let { player ->
                if ((player.playbackState?.actions ?: 0L) and PlaybackState.ACTION_PAUSE != 0L) {
                    player.transportControls.pause()
                } else player.sendPlayPauseKey()
            }
            return
        }
        val packageName = selected ?: return
        beginStart()
        val current = controller
        if (current != null && current.canStart()) {
            playWhenConnected(current)
        } else if (resumeSystemPlayer(packageName)) {
            // Give Android a chance to restore the last session before binding a browser.
            handler.postDelayed(connectSource, 900L)
        } else {
            startFromMediaService(packageName)
        }
    }

    private fun resumeSystemPlayer(packageName: String): Boolean {
        if (Build.VERSION.SDK_INT < 33) return false
        return try {
            if (manager.mediaKeyEventSessionPackageName != packageName) return false
            val audio = context.getSystemService(AudioManager::class.java)
            audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MEDIA_PLAY))
            audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_MEDIA_PLAY))
            true
        } catch (_: SecurityException) {
            false
        }
    }

    private fun beginStart() {
        starting = true
        openedForPlay = false
        requestedSession = null
        startMessage = null
        handler.postDelayed(openPlayer, 3_000L)
        handler.postDelayed(startTimeout, 18_000L)
        publish()
    }

    private fun playWhenConnected(player: MediaController) {
        if (starting && requestedSession != player.sessionToken && player.canStart() &&
            player.playbackState?.state != PlaybackState.STATE_PLAYING
        ) {
            requestedSession = player.sessionToken
            if ((player.playbackState?.actions ?: 0L) and PlaybackState.ACTION_PLAY != 0L) {
                player.transportControls.play()
            } else player.sendPlayPauseKey()
        }
    }

    private fun MediaController.canStart(): Boolean =
        (playbackState?.actions ?: 0L) and (PlaybackState.ACTION_PLAY or PlaybackState.ACTION_PLAY_PAUSE) != 0L

    private fun MediaController.sendPlayPauseKey() {
        dispatchMediaButtonEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE))
        dispatchMediaButtonEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE))
    }

    private fun startFromMediaService(packageName: String) {
        val service = context.packageManager.queryIntentServices(
            Intent(MediaBrowserService.SERVICE_INTERFACE).setPackage(packageName), 0,
        ).map { it.serviceInfo }.firstOrNull { service ->
            service.exported && (service.permission == null ||
                context.checkSelfPermission(service.permission) == PackageManager.PERMISSION_GRANTED)
        }
        if (service == null) {
            launchForPlayback()
            return
        }
        disconnectBrowser()
        val connection = object : MediaBrowser.ConnectionCallback() {
            override fun onConnected() {
                val activeBrowser = browser?.takeIf { it.isConnected } ?: return
                if (!starting) return
                val player = MediaController(context, activeBrowser.sessionToken)
                setController(player)
                playWhenConnected(player)
                publish()
            }

            override fun onConnectionFailed() {
                disconnectBrowser()
                refresh()
                launchForPlayback()
            }

            override fun onConnectionSuspended() {
                disconnectBrowser()
                refresh()
                launchForPlayback()
            }
        }
        browser = MediaBrowser(context, ComponentName(packageName, service.name), connection, null)
            .also { it.connect() }
    }

    private fun launchForPlayback() {
        if (!starting || openedForPlay || !foreground) return
        // A player can be buffering after acknowledging play. Leave its UI alone.
        if (controller?.playbackState?.state == PlaybackState.STATE_BUFFERING ||
            controller?.playbackState?.state == PlaybackState.STATE_CONNECTING
        ) return
        openedForPlay = true
        handler.removeCallbacks(openPlayer)
        disconnectBrowser()
        requestedSession = null
        if (!openSelected()) finishStart("无法打开所选音乐应用，请检查是否已安装。")
        else refresh()
    }

    private fun finishStart(message: String) {
        starting = false
        startMessage = message
        handler.removeCallbacks(connectSource)
        handler.removeCallbacks(startTimeout)
        handler.removeCallbacks(openPlayer)
        publish()
    }

    private fun disconnectBrowser() {
        browser?.disconnect()
        browser = null
    }

    fun next() {
        if (state.value.canSkip) controller?.transportControls?.skipToNext()
    }

    fun previous() {
        if (state.value.canPrevious) controller?.transportControls?.skipToPrevious()
    }

    fun seek(fraction: Float) {
        val playback = state.value
        if (playback.canSeek && playback.duration > 0) {
            controller?.transportControls?.seekTo((fraction * playback.duration).toLong())
        }
    }

    fun position(playback: StudyPlayback): Long {
        val elapsed = if (playback.playing && playback.updatedAt > 0) {
            SystemClock.elapsedRealtime() - playback.updatedAt
        } else {
            0L
        }
        return (playback.position + (elapsed * playback.speed).toLong())
            .coerceIn(0L, playback.duration.coerceAtLeast(0L))
    }

    fun select(packageName: String) {
        if (packageName == selected || sources.none { it.packageName == packageName }) return
        close()
        selected = packageName
        preferences.edit().putString("source_package", packageName).apply()
        refresh()
    }

    fun openSelected(): Boolean {
        val launch = selected?.let(context.packageManager::getLaunchIntentForPackage) ?: return false
        return try {
            context.startActivity(launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: SecurityException) {
            false
        }
    }

    private fun canLaunch(packageName: String) = context.packageManager.getLaunchIntentForPackage(packageName) != null

    private fun appLabel(packageName: String): String = try {
        val manager = context.packageManager
        manager.getApplicationLabel(manager.getApplicationInfo(packageName, 0)).toString()
    } catch (_: PackageManager.NameNotFoundException) {
        knownApps[packageName] ?: packageName
    }

    private fun availableSources(sessions: List<MediaController>): List<MusicSource> {
        val mediaApps = context.packageManager.queryIntentServices(Intent("android.media.browse.MediaBrowserService"), 0)
            .map { it.serviceInfo.packageName }
        val installed = (knownApps.keys + mediaApps).filter(::canLaunch)
        return (installed + sessions.map { it.packageName }).distinct()
            .filterNot { it == context.packageName }
            .map { MusicSource(it, appLabel(it)) }.sortedBy { it.label }
    }

    fun openAuthorization() {
        val details = if (Build.VERSION.SDK_INT >= 30) {
            Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS)
                .putExtra(Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME, component.flattenToString())
        } else null
        if (details != null) {
            try {
                context.startActivity(details.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                return
            } catch (_: ActivityNotFoundException) {
                // Some vendor builds expose only the full listener list.
            }
        }
        context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    override fun close() {
        if (listening) manager.removeOnActiveSessionsChangedListener(sessionsListener)
        listening = false
        disconnectBrowser()
        setController(null)
        handler.removeCallbacks(connectSource)
        handler.removeCallbacks(startTimeout)
        handler.removeCallbacks(openPlayer)
        starting = false
        startMessage = null
    }

    companion object {
        private val knownApps = mapOf(
            "com.netease.cloudmusic" to "网易云音乐",
            "com.netease.cloudmusic.lite" to "网易云音乐极速版",
            "com.tencent.qqmusic" to "QQ 音乐",
            "com.kugou.android" to "酷狗音乐",
            "cn.kuwo.player" to "酷我音乐",
            "cmccwm.mobilemusic" to "咪咕音乐",
            "com.luna.music" to "汽水音乐",
            "com.huawei.music" to "华为音乐",
            "com.spotify.music" to "Spotify",
            "com.apple.android.music" to "Apple Music",
            "com.google.android.apps.youtube.music" to "YouTube Music",
        )

        internal fun isKnownMusicPackage(packageName: String) = packageName in knownApps
    }
}

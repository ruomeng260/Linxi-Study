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
package com.apps.adrcotfas.goodtime

import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.net.toUri
import androidx.core.view.WindowCompat
import androidx.core.view.doOnPreDraw
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.apps.adrcotfas.goodtime.app.R
import com.apps.adrcotfas.goodtime.bl.notifications.NotificationArchManager
import com.apps.adrcotfas.goodtime.common.askForAlarmPermission
import com.apps.adrcotfas.goodtime.common.shouldAskForAlarmPermission
import com.apps.adrcotfas.goodtime.main.GoodtimeMainActivity
import com.apps.adrcotfas.goodtime.main.TimerViewModel
import com.apps.adrcotfas.goodtime.pip.CourseTimerOverlay
import com.apps.adrcotfas.goodtime.platform.PlatformContext
import com.apps.adrcotfas.goodtime.settings.restoreGoodtimeLauncherIfNeeded
import com.apps.adrcotfas.goodtime.study.StudyCourseLauncher
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.koin.androidx.viewmodel.ext.android.viewModel
import org.koin.core.component.inject

/**
 * MainActivity - Thin lifecycle wrapper for GoodtimeApp.
 * Handles Android-specific initialization and delegates UI to shared GoodtimeApp composable.
 */
class MainActivity : GoodtimeMainActivity(), StudyCourseLauncher {
    private val notificationManager: NotificationArchManager by inject()
    private val timerViewModel: TimerViewModel by viewModel<TimerViewModel>()

    private var pendingCourseLaunch: Boolean? = null
    private var courseOverlay: CourseTimerOverlay? = null
    private var courseLaunch: Job? = null

    private var wallpaperIndex = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        val fromLauncher = intent.action == Intent.ACTION_MAIN && intent.hasCategory(Intent.CATEGORY_LAUNCHER)
        val intro = getSharedPreferences("study_intro", MODE_PRIVATE)
        wallpaperIndex = savedInstanceState?.getInt("wallpaper_index")
            ?: intro.getInt("next_wallpaper", 0).mod(startupWallpapers.size)
        if (fromLauncher && savedInstanceState == null) {
            intro.edit().putInt("next_wallpaper", (wallpaperIndex + 1) % startupWallpapers.size).apply()
        }
        window.setBackgroundDrawableResource(android.R.color.transparent)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            // Leave the launcher visible until the first wallpaper frame is ready.
            window.decorView.doOnPreDraw { setTranslucent(false) }
        }
        WindowCompat.setDecorFitsSystemWindows(window, false)
        splashScreen.setOnExitAnimationListener { it.remove() }
        log.d { "onCreate" }

        restoreGoodtimeLauncherIfNeeded(this)

        pendingCourseLaunch = savedInstanceState?.let {
            when {
                it.containsKey("course_permission") -> it.getBoolean("course_permission")
                it.getBoolean("course_overlay_visible") -> false
                else -> null
            }
        }
        setContent {
            val platformContext = remember { PlatformContext(this) }
            val appState by viewModel.uiState.collectAsStateWithLifecycle()
            var mainContentReady by rememberSaveable { mutableStateOf(false) }
            Box(Modifier.fillMaxSize()) {
                if (!appState.loading) {
                    GoodtimeApp(
                        platformContext = platformContext,
                        mainViewModel = viewModel,
                        onUpdateClicked = { triggerAppUpdate() },
                        onMainContentReady = { mainContentReady = true },
                    )
                }
                StartupScreen(
                    loading = appState.loading || (!appState.showOnboarding && !mainContentReady),
                    showIntro = savedInstanceState == null && fromLauncher,
                    wallpaper = startupWallpapers[wallpaperIndex],
                )
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putInt("wallpaper_index", wallpaperIndex)
        pendingCourseLaunch?.let { outState.putBoolean("course_permission", it) }
        outState.putBoolean("course_overlay_visible", courseOverlay != null)
        super.onSaveInstanceState(outState)
    }

    override fun onResume() {
        super.onResume()
        val pending = pendingCourseLaunch ?: return
        pendingCourseLaunch = null
        if (Settings.canDrawOverlays(this)) {
            window.decorView.post { launchCourseFocus(pending) }
        }
    }

    override fun launchCourseFocus(openBilibili: Boolean) {
        if (courseLaunch?.isActive == true) return
        if (!Settings.canDrawOverlays(this)) {
            val settings = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION)
                .setData("package:$packageName".toUri())
            try {
                pendingCourseLaunch = openBilibili
                courseMessage("请找到霖汐并允许显示在其他应用上层")
                startActivity(settings)
            } catch (_: ActivityNotFoundException) {
                pendingCourseLaunch = null
                courseMessage("请在系统设置中允许霖汐显示在其他应用上层")
            }
            return
        }
        courseLaunch = lifecycleScope.launch {
            val ready = withTimeoutOrNull(3_000) { timerViewModel.timerUiState.first { it.isReady } }
            if (ready == null) {
                courseMessage("计时器正在准备，请稍后再试")
                return@launch
            }
            if (openBilibili && !ready.isActive && !ready.isFinished) {
                if (!startCourseTimer()) return@launch
                if (withTimeoutOrNull(2_000) { timerViewModel.timerUiState.first { it.isActive } } == null) {
                    courseMessage("计时未启动，请重试")
                    return@launch
                }
            }
            if (!showCourseOverlay()) {
                courseMessage("悬浮窗未打开，请检查显示在其他应用上层的权限")
                return@launch
            }
            if (openBilibili) launchBilibili()
        }
    }

    private fun startCourseTimer(): Boolean {
        if (shouldAskForAlarmPermission()) {
            courseMessage("请允许准点提醒，再启动网课计时")
            askForAlarmPermission()
            return false
        }
        timerViewModel.startTimer()
        return true
    }

    private fun showCourseOverlay(): Boolean {
        if (courseOverlay != null) return true
        val overlay = CourseTimerOverlay(
            this,
            timerViewModel,
            onClose = ::closeCourseOverlay,
            onStart = { startCourseTimer() },
            onReturn = {
                startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT))
                closeCourseOverlay()
            },
        )
        if (!overlay.show()) return false
        courseOverlay = overlay
        return true
    }

    private fun closeCourseOverlay() {
        courseOverlay?.close()
        courseOverlay = null
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        courseOverlay?.reposition()
    }

    private fun launchBilibili() {
        val app = sequenceOf("tv.danmaku.bili", "com.bilibili.app.in")
            .firstNotNullOfOrNull(packageManager::getLaunchIntentForPackage)
        try {
            startActivity(app ?: Intent(Intent.ACTION_VIEW, "https://www.bilibili.com/".toUri()))
        } catch (_: ActivityNotFoundException) {
            courseMessage("未找到 B 站或浏览器，可手动打开网课应用")
        }
    }

    private fun courseMessage(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    override fun onDestroy() {
        log.d { "onDestroy" }
        closeCourseOverlay()
        notificationManager.clearFinishedNotification()
        super.onDestroy()
    }
}

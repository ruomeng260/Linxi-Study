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
package com.apps.adrcotfas.goodtime.main

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitDragOrCancellation
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.apps.adrcotfas.goodtime.bl.FinishActionType
import com.apps.adrcotfas.goodtime.bl.TimerManager
import com.apps.adrcotfas.goodtime.bl.getLabelData
import com.apps.adrcotfas.goodtime.common.isPortrait
import com.apps.adrcotfas.goodtime.data.model.Label
import com.apps.adrcotfas.goodtime.data.settings.isDarkTheme
import com.apps.adrcotfas.goodtime.main.dialcontrol.DialControl
import com.apps.adrcotfas.goodtime.main.dialcontrol.rememberCustomDialControlState
import com.apps.adrcotfas.goodtime.main.dialcontrol.updateEnabledOptions
import com.apps.adrcotfas.goodtime.main.finishedsession.FinishedSessionSheet
import com.apps.adrcotfas.goodtime.onboarding.tutorial.TutorialScreen
import com.apps.adrcotfas.goodtime.platform.isFDroid
import com.apps.adrcotfas.goodtime.settings.permissions.getPermissionsState
import com.apps.adrcotfas.goodtime.settings.permissions.rememberAlarmPermissionRequester
import com.apps.adrcotfas.goodtime.settings.timerstyle.InitTimerStyle
import com.apps.adrcotfas.goodtime.platform.getPlatformConfiguration
import com.apps.adrcotfas.goodtime.study.StudyCompanionOverlay
import com.apps.adrcotfas.goodtime.study.StudyTool
import com.apps.adrcotfas.goodtime.study.StudyAutoCompletionQuote
import com.apps.adrcotfas.goodtime.study.StudySceneBackground
import com.apps.adrcotfas.goodtime.ui.ConfirmationDialog
import goodtime_productivity.shared.generated.resources.Res
import goodtime_productivity.shared.generated.resources.main_reset_break_budget
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds

@Composable
fun MainScreen(
    navController: NavController,
    onSurfaceClick: () -> Unit,
    hideBottomBar: () -> Boolean,
    viewModel: TimerViewModel = koinViewModel(),
    mainViewModel: MainViewModel,
    onUpdateClicked: () -> Unit,
    onContentReady: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle(TimerMainUiState())
    val mainUiState by mainViewModel.uiState.collectAsStateWithLifecycle(MainUiState())

    val updateAvailable = mainUiState.isUpdateAvailable
    val wasNotificationPermissionDenied = mainUiState.wasNotificationPermissionDenied

    if (uiState.isLoading) return

    val permissionState = getPermissionsState()
    val requestAlarmPermission = rememberAlarmPermissionRequester(permissionState)
    val coroutineScope = rememberCoroutineScope()

    InitTimerStyle(viewModel)

    LifecycleResumeEffect(Unit) {
        viewModel.refreshStartOfToday()
        onPauseOrDispose {
            // do nothing
        }
    }

    val timerUiState by viewModel.timerUiState.collectAsStateWithLifecycle(TimerUiState())

    // Collected without reading .value here, so the ticking values only recompose the leaf
    // composables that call the lambdas (the timer text / the finished sheet), not this screen.
    val displayTimeState = viewModel.displayTime.collectAsStateWithLifecycle()
    val idleTimeState = viewModel.idleTime.collectAsStateWithLifecycle()

    val timerStyle = uiState.timerStyle
    val label = timerUiState.label

    val haptic = LocalHapticFeedback.current

    val dialControlState =
        rememberCustomDialControlState(
            onSkip = viewModel::skip,
            onTop = viewModel::addOneMinute,
            onBottom = viewModel::resetTimer,
        )

    dialControlState.updateEnabledOptions(timerUiState)
    val gestureModifier = Modifier.pointerInput(dialControlState, timerUiState.isActive, timerUiState.timerType) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            dialControlState.onDown()
            var commit = false
            try {
                if (timerUiState.isActive) {
                    var change = awaitTouchSlopOrCancellation(down.id) { event, _ -> event.consume() }
                    while (change != null && change.pressed) {
                        dialControlState.onDrag(change.position - down.position)
                        change.consume()
                        change = awaitDragOrCancellation(change.id)
                    }
                    commit = change != null && !change.pressed
                } else {
                    do {
                        val event = awaitPointerEvent()
                    } while (event.changes.any { it.pressed })
                }
            } finally {
                dialControlState.onRelease(commit)
            }
        }
    }

    val yOffset = remember { Animatable(0f) }
    ScreensaverMode(
        enabled = uiState.screensaverMode,
        isTimerActive = timerUiState.isActive,
        yOffset = yOffset,
    )

    val isDarkTheme = uiState.darkThemePreference.isDarkTheme(isSystemInDarkTheme())
    val backgroundColor by animateColorAsState(
        if (isDarkTheme &&
            uiState.trueBlackMode &&
            timerUiState.isActive
        ) {
            Color.Black
        } else {
            MaterialTheme.colorScheme.surface
        },
        label = "main background color",
    )

    val actionBadgeItemCount = permissionState.count() + if (updateAvailable) 1 else 0
    val interactionSource = remember { MutableInteractionSource() }

    var showNavigationSheet by rememberSaveable { mutableStateOf(false) }
    var showStudySettings by rememberSaveable { mutableStateOf(false) }
    var showSelectLabelDialog by rememberSaveable { mutableStateOf(false) }
    var showResetBreakBudgetDialog by rememberSaveable { mutableStateOf(false) }
    var showFinishedSessionSheet by remember(timerUiState.isFinished, timerUiState.endTime) {
        mutableStateOf(timerUiState.isFinished && viewModel.isWithinInactivityTimeout())
    }

    val showTutorial = uiState.showTutorial
    val isAndroid = getPlatformConfiguration().isAndroid
    val isPortrait = isPortrait()
    val surfaceTapModifier =
        if (isAndroid && !showTutorial) {
            Modifier
        } else {
            Modifier.clickable(interactionSource = interactionSource, indication = null) {
                onSurfaceClick()
            }
        }

    AnimatedVisibility(
        timerUiState.isReady,
        enter = if (isAndroid) EnterTransition.None else fadeIn(),
        exit = fadeOut(),
    ) {
        LaunchedEffect(Unit) {
            withFrameNanos { }
            onContentReady()
        }
        Scaffold(modifier = Modifier.fillMaxSize()) { _ ->
            Surface(modifier = Modifier.fillMaxSize().then(surfaceTapModifier)) {
                Box(Modifier.fillMaxSize().background(backgroundColor)) {
                    if (!showTutorial) {
                        StudySceneBackground(Modifier.fillMaxSize(), timerUiState.isActive)
                    }
                    Box(
                        modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing),
                        contentAlignment = Alignment.Center,
                    ) {
                        val tutorialModifier =
                            if (showTutorial) Modifier.blur(radius = 4.dp) else Modifier
                        val modifier =
                            Modifier.offset {
                                if (isPortrait) {
                                    IntOffset(
                                        0,
                                        yOffset.value.roundToInt(),
                                    )
                                } else {
                                    IntOffset(yOffset.value.roundToInt(), 0)
                                }
                            }

                        val alphaModifier =
                            Modifier.graphicsLayer {
                                alpha = if (dialControlState.isDragging) 0.38f else 1f
                            }
                        MainTimerView(
                            modifier = alphaModifier.then(modifier),
                            state = dialControlState,
                            gestureModifier = gestureModifier.then(tutorialModifier),
                            timerUiState = timerUiState,
                            displayTime = { displayTimeState.value },
                            progressTime = viewModel::currentDisplayTime,
                            timerStyle = timerStyle,
                            domainLabel = label,
                            onStart = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                coroutineScope.launch {
                                    if (!requestAlarmPermission()) {
                                        viewModel.startTimer()
                                    }
                                }
                            },
                            onToggle = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                coroutineScope.launch {
                                    if (!requestAlarmPermission()) {
                                        viewModel.toggleTimer()
                                    }
                                }
                            },
                            onLongClick = {
                                if (isAndroid) showStudySettings = true
                                else navController.navigate(SettingsDest)
                            },
                            onBreakBudgetClick = { showResetBreakBudgetDialog = true },
                            onAddOneMinute = viewModel::addOneMinute,
                            showPrimaryAction = !showTutorial,
                            useSceneContrast = !showTutorial && !isDarkTheme,
                        )
                        DialControl(state = dialControlState, modifier = modifier, switchLabel = if (timerUiState.isBreak) "回到学习" else "去休息")
                        if (!showTutorial) {
                            StudyCompanionOverlay(
                                modifier = Modifier.fillMaxSize(),
                                bottomPadding = 16.dp,
                                isTimerActive = timerUiState.isActive,
                                isFocusing = timerUiState.isActive && !timerUiState.isPaused && !timerUiState.isBreak,
                                isResting = timerUiState.isActive && timerUiState.isBreak,
                                isRestRunning = timerUiState.isActive && timerUiState.isBreak && !timerUiState.isPaused,
                                onSwitchPeriod = if (!timerUiState.isFinished && (timerUiState.isBreak ||
                                    (label.profile.isBreakEnabled && (label.profile.isCountdown || timerUiState.breakBudgetMinutes > 0)))) {
                                    {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        if (timerUiState.isActive) {
                                            viewModel.skip()
                                        } else {
                                            coroutineScope.launch {
                                                if (!requestAlarmPermission()) viewModel.startTimer(com.apps.adrcotfas.goodtime.bl.TimerType.BREAK)
                                            }
                                        }
                                    }
                                } else null,
                                sessionsToday = uiState.sessionCountToday,
                                showCompletion = showFinishedSessionSheet,
                                showSettings = showStudySettings,
                                onShowSettingsChange = { showStudySettings = it },
                                onTimerSettings = { navController.navigate(TimerDurationsDest) },
                                onSoundSettings = { navController.navigate(NotificationSettingsDest) },
                                onTools = { tool ->
                                    when (tool) {
                                        StudyTool.LABELS -> showSelectLabelDialog = true
                                        StudyTool.STATS -> navController.navigate(StatsDest)
                                        StudyTool.LABEL_MANAGER -> navController.navigate(LabelsDest)
                                        StudyTool.APPEARANCE -> navController.navigate(UserInterfaceDest)
                                        StudyTool.BACKUP -> navController.navigate(BackupDest)
                                        StudyTool.LICENSES -> navController.navigate(LicensesDest)
                                    }
                                },
                            )
                        }
                        if (showTutorial) {
                            TutorialScreen(
                                onClose = { viewModel.setShowTutorial(false) },
                            )
                        } else if (!isAndroid) {
                            BottomAppBar(
                                modifier = Modifier.align(Alignment.BottomCenter),
                                hide = hideBottomBar(),
                                onShowSheet = { showNavigationSheet = true },
                                onLabelClick = { showSelectLabelDialog = true },
                                labelData = label.getLabelData(),
                                sessionCountToday = uiState.sessionCountToday,
                                badgeItemCount = actionBadgeItemCount,
                                navController = navController,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showNavigationSheet) {
        MainNavigationSheet(
            onHideSheet = { showNavigationSheet = false },
            navController = navController,
            onUpdateClicked = onUpdateClicked,
            actionBadgeCount = actionBadgeItemCount,
            showPro = isFDroid() || !uiState.isPro,
            isUpdateAvailable = updateAvailable,
            wasNotificationPermissionDenied = wasNotificationPermissionDenied,
            onNotificationPermissionGranted = { granted: Boolean ->
                mainViewModel.setNotificationPermissionGranted(granted)
            },
        )
    }

    // Auto-reset once the inactivity timeout elapses (immediately if already past it, e.g. after
    // foregrounding). A one-shot delay avoids a per-second ticker running while finished.
    LaunchedEffect(timerUiState.isFinished, timerUiState.endTime) {
        if (timerUiState.isFinished) {
            val remaining = TimerManager.AUTOSTART_TIMEOUT - viewModel.currentIdleTime()
            if (remaining > 0) delay(remaining.milliseconds)
            showFinishedSessionSheet = false
            viewModel.resetTimer(actionType = FinishActionType.MANUAL_DO_NOTHING)
        }
    }

    if (showFinishedSessionSheet) {
        FinishedSessionSheet(
            timerUiState = timerUiState,
            idleTime = { idleTimeState.value },
            onHideSheet = { showFinishedSessionSheet = false },
            onNext = {
                viewModel.next()
                // ask for in-app review if the user just completed a focus session
                if (!timerUiState.isBreak) {
                    viewModel.askForReviewIfEligible()
                }
            },
            onReset = {
                viewModel.resetTimer(actionType = FinishActionType.MANUAL_DO_NOTHING)
            },
            onUpdateFinishedSession = { updateDuration, notes ->
                viewModel.updateFinishedSession(updateDuration, notes)
            },
        )
    }

    StudyAutoCompletionQuote()

    if (showResetBreakBudgetDialog) {
        ConfirmationDialog(
            title = stringResource(Res.string.main_reset_break_budget),
            onConfirm = {
                viewModel.resetBreakBudget()
                showResetBreakBudgetDialog = false
            },
            onDismiss = { showResetBreakBudgetDialog = false },
        )
    }

    if (showSelectLabelDialog) {
        SelectActiveLabelDialog(
            initialSelectedLabel = timerUiState.label.label.name,
            onDismiss = { showSelectLabelDialog = false },
            onConfirm = { selectedLabels ->
                if (selectedLabels.isNotEmpty()) {
                    val first = selectedLabels.first()
                    if (first != label.label.name) {
                        viewModel.setActiveLabel(first)
                    }
                }
                showSelectLabelDialog = false
            },
            onNavigateToLabels = {
                navController.navigate(LabelsDest)
                showSelectLabelDialog = false
            },
            onNavigateToActiveLabel = {
                navController.navigate(AddEditLabelDest(name = timerUiState.label.getLabelName()))
                showSelectLabelDialog = false
            },
            onNavigateToTimerDurations = {
                navController.navigate(TimerDurationsDest)
                showSelectLabelDialog = false
            },
            onClearLabel = {
                viewModel.setActiveLabel(Label.DEFAULT_LABEL_NAME)
                showSelectLabelDialog = false
            },
        )
    }
}

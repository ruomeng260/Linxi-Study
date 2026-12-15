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
package com.apps.adrcotfas.goodtime.main.finishedsession

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import com.apps.adrcotfas.goodtime.bl.TimeUtils.formatMilliseconds
import com.apps.adrcotfas.goodtime.bl.TimerType
import com.apps.adrcotfas.goodtime.bl.isBreak
import com.apps.adrcotfas.goodtime.common.formatOverview
import com.apps.adrcotfas.goodtime.main.TimerUiState
import com.apps.adrcotfas.goodtime.platform.getPlatformConfiguration
import com.apps.adrcotfas.goodtime.study.StudyCompletionHeader
import com.apps.adrcotfas.goodtime.study.StudyFinishTheme
import com.apps.adrcotfas.goodtime.ui.DragHandle
import com.apps.adrcotfas.goodtime.ui.FullscreenEffect
import com.apps.adrcotfas.goodtime.ui.TextBox
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FinishedSessionSheet(
    timerUiState: TimerUiState,
    idleTime: () -> Long,
    onNext: () -> Unit,
    onReset: () -> Unit,
    onUpdateFinishedSession: (updateDuration: Boolean, notes: String) -> Unit,
    onHideSheet: () -> Unit,
) {
    val viewModelStore = remember { ViewModelStore() }
    val localOwner =
        remember {
            object : ViewModelStoreOwner {
                override val viewModelStore = viewModelStore
            }
        }
    CompositionLocalProvider(LocalViewModelStoreOwner provides localOwner) {
        val viewModel: FinishedSessionViewModel = koinViewModel()
        DisposableEffect(Unit) {
            onDispose { viewModelStore.clear() }
        }

        val uiState by viewModel.uiState.collectAsStateWithLifecycle()
        val coroutineScope = rememberCoroutineScope()
        val finishedSessionSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val hideFinishedSessionSheet = {
            coroutineScope.launch { finishedSessionSheetState.hide() }.invokeOnCompletion {
                if (!finishedSessionSheetState.isVisible) {
                    onHideSheet()
                }
            }
        }

        val isBreak = rememberSaveable { timerUiState.timerType.isBreak }
        var addIdleTime by rememberSaveable { mutableStateOf(false) }
        var notes by rememberSaveable { mutableStateOf("") }
        val isFullscreen = uiState.isFullscreen

        val saveEdits = {
            if (addIdleTime || notes.isNotEmpty()) {
                onUpdateFinishedSession(addIdleTime, notes)
            }
        }

        val android = getPlatformConfiguration().isAndroid
        StudyFinishTheme(isBreak) {
            ModalBottomSheet(
                onDismissRequest = {
                    saveEdits()
                    onReset()
                    onHideSheet()
                },
                containerColor = if (android) Color.Transparent else MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
                dragHandle = if (android) null else ({
                    if (!uiState.isLoading) {
                        DragHandle(
                            buttonText =
                            if (isBreak || !timerUiState.label.profile.isBreakEnabled) {
                                uiState.strings.mainStartFocus
                            } else {
                                uiState.strings.mainStartBreak
                            },
                            onClose = {
                                saveEdits()
                                onReset()
                                hideFinishedSessionSheet()
                            },
                            onClick = {
                                saveEdits()
                                onNext()
                                hideFinishedSessionSheet()
                            },
                            isEnabled = true,
                        )
                    }
                }),
                sheetState = finishedSessionSheetState,
                shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
            ) {
                if (isFullscreen) {
                    FullscreenEffect()
                }

                if (uiState.isLoading) {
                    Box(
                        modifier =
                        Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.secondaryContainer)
                            .height(if (android) 170.dp else 300.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator()
                    }
                } else {
                    FinishedSessionContent(
                        timerUiState = timerUiState,
                        idleTime = idleTime,
                        finishedSessionUiState = uiState,
                        addIdleMinutes = addIdleTime,
                        onChangeAddIdleMinutes = { addIdleTime = it },
                        notes = notes,
                        onNotesChanged = { notes = it },
                        onClose = {
                            saveEdits()
                            onReset()
                            hideFinishedSessionSheet()
                        },
                        onContinue = {
                            saveEdits()
                            onNext()
                            hideFinishedSessionSheet()
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun FinishedSessionContent(
    timerUiState: TimerUiState,
    idleTime: () -> Long,
    finishedSessionUiState: FinishedSessionUiState,
    addIdleMinutes: Boolean,
    onChangeAddIdleMinutes: (Boolean) -> Unit,
    notes: String,
    onNotesChanged: (String) -> Unit,
    onClose: () -> Unit,
    onContinue: () -> Unit,
) {
    val useStudyDesign = getPlatformConfiguration().isAndroid
    val advance by androidx.compose.runtime.rememberUpdatedState(onContinue)
    var ready by androidx.compose.runtime.remember { mutableStateOf(false) }
    val gesture = if (!useStudyDesign) Modifier else Modifier.pointerInput(Unit) {
        val threshold = 38.dp.toPx()
        var direction = 1f
        var distance = 0f
        detectHorizontalDragGestures(
            onDragStart = { direction = if (it.x < size.width / 2f) 1f else -1f },
            onDragCancel = { ready = false; distance = 0f },
            onDragEnd = {
                if (ready) advance()
                ready = false
                distance = 0f
            },
            onHorizontalDrag = { change, delta ->
                change.consume()
                distance += direction * delta
                ready = distance >= threshold
            },
        )
    }
    val panel = if (useStudyDesign) {
        Modifier.fillMaxWidth().background(
            Brush.linearGradient(
                listOf(MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.surfaceContainer),
            ),
        )
    } else Modifier
    Column(
        modifier = panel
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = if (useStudyDesign) 8.dp else 16.dp)
            .imePadding(),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.Top),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val isBreak = timerUiState.isBreak
        val compact = useStudyDesign
        var showRestDetails by rememberSaveable { mutableStateOf(false) }
        val strings = finishedSessionUiState.strings
        val extraMillis = if (addIdleMinutes) idleTime() else 0L
        Column(gesture.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            if (compact) {
                Spacer(Modifier.width(32.dp).height(4.dp).background(
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.36f), RoundedCornerShape(2.dp),
                ))
            }
            StudyCompletionHeader(
                title = if (isBreak) strings.mainBreakComplete else strings.mainFocusComplete,
                sessionStartTime = timerUiState.sessionStartTime,
                isBreak = isBreak,
                duration = if (useStudyDesign) {
                    "${(timerUiState.completedMinutes.minutes + extraMillis.milliseconds).inWholeMinutes} 分钟"
                } else (timerUiState.completedMinutes.minutes + extraMillis.milliseconds).formatOverview(),
                label = if (isBreak || timerUiState.label.isDefault()) "" else timerUiState.label.getLabelName(),
            )
            if (compact) {
                androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxWidth().padding(top = 4.dp)) {
                    val actions: @Composable () -> Unit = {
                        TextButton(onClick = onClose) { Text("回书桌") }
                        androidx.compose.material3.FilledTonalButton(
                            onClick = { showRestDetails = !showRestDetails },
                            colors = androidx.compose.material3.ButtonDefaults.filledTonalButtonColors(
                                containerColor = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.10f),
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            ),
                        ) {
                            Text(if (showRestDetails) "收起记录" else "本轮记录")
                        }
                    }
                    val next = if (isBreak || !timerUiState.label.profile.isBreakEnabled) "专注" else "休息"
                    val hint: @Composable () -> Unit = {
                        androidx.compose.material3.Surface(
                            color = if (ready) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primary.copy(alpha = 0.09f),
                            contentColor = if (ready) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                            shape = RoundedCornerShape(24.dp),
                        ) {
                            Text(
                                if (ready) "松开开始$next" else "›  向内滑动开始$next  ‹",
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp),
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                    if (maxWidth >= 396.dp) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            actions()
                            Spacer(Modifier.weight(1f))
                            hint()
                        }
                    } else {
                        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                            Row(verticalAlignment = Alignment.CenterVertically) { actions() }
                            hint()
                        }
                    }
                }
            }
        }
        if (!compact || showRestDetails) {
            CurrentSessionCard(
                timerUiState,
                idleTime,
                addIdleMinutes,
                onChangeAddIdleMinutes,
                finishedSessionUiState.isPro,
                notes,
                onNotesChanged,
                strings,
                showDuration = !useStudyDesign,
            )
            HistoryCard(finishedSessionUiState)
        }
    }
}

@Composable
private fun CurrentSessionCard(
    timerUiState: TimerUiState,
    idleTime: () -> Long,
    addIdleMinutes: Boolean,
    onAddIdleMinutesChanged: (Boolean) -> Unit,
    enabled: Boolean,
    notes: String,
    onNotesChanged: (String) -> Unit,
    strings: FinishedSessionStrings,
    showDuration: Boolean,
) {
    val isBreak = timerUiState.isBreak
    val idleMillis = idleTime()

    val duration =
        timerUiState.completedMinutes.minutes.inWholeMilliseconds
            .plus(
                if (addIdleMinutes) idleMillis else 0,
            ).milliseconds
            .formatOverview()
    Card(modifier = Modifier.wrapContentSize()) {
        Column(
            modifier =
            Modifier
                .animateContentSize()
                .padding(16.dp),
        ) {
            Text(
                strings.mainThisSession,
                style =
                MaterialTheme.typography.titleSmall.copy(
                    MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                ),
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier =
                Modifier
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(32.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (showDuration) {
                    StatColumn(
                        label = if (isBreak) strings.statsBreak else strings.statsFocus,
                        value = duration,
                    )
                }

                if (!isBreak) {
                    val interruptions = timerUiState.timeSpentPaused.milliseconds.inWholeMinutes
                    if (interruptions > 0) {
                        StatColumn(
                            label = strings.mainInterruptions,
                            value = interruptions.minutes.formatOverview(),
                        )
                    }
                }

                if (idleMillis > 0) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        StatColumn(
                            label = strings.mainIdle,
                            value = idleMillis.formatMilliseconds(),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Crossfade(
                            modifier = Modifier.size(36.dp),
                            targetState = addIdleMinutes,
                        ) {
                            if (it) {
                                FilledTonalIconButton(onClick = { onAddIdleMinutesChanged(false) }) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = strings.mainConsiderIdleTimeAsExtraFocus,
                                    )
                                }
                            } else {
                                IconButton(onClick = { onAddIdleMinutesChanged(true) }) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = strings.mainConsiderIdleTimeAsExtraFocus,
                                    )
                                }
                            }
                        }
                    }
                }
            }
            TextBox(
                modifier = Modifier.padding(top = 12.dp),
                value = notes,
                onValueChange = onNotesChanged,
                enabled = enabled,
                placeholder = strings.statsAddNotes,
            )
        }
    }
}

@Composable
fun HistoryCard(finishedSessionUiState: FinishedSessionUiState) {
    if (finishedSessionUiState.todayWorkMinutes > 0 || finishedSessionUiState.todayBreakMinutes > 0) {
        val strings = finishedSessionUiState.strings
        Card(
            modifier =
            Modifier
                .wrapContentSize()
                .padding(),
        ) {
            Column(
                modifier =
                Modifier
                    .padding(16.dp)
                    .animateContentSize(),
            ) {
                Text(
                    strings.statsToday,
                    style =
                    MaterialTheme.typography.titleSmall.copy(
                        MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                    ),
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier =
                    Modifier
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(32.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    StatColumn(
                        label = strings.statsFocus,
                        value = finishedSessionUiState.todayWorkMinutes.minutes.formatOverview(),
                    )
                    StatColumn(
                        label = strings.statsBreak,
                        value = finishedSessionUiState.todayBreakMinutes.minutes.formatOverview(),
                    )
                    if (finishedSessionUiState.todayInterruptedMinutes > 0) {
                        StatColumn(
                            label = strings.mainInterruptions,
                            value = finishedSessionUiState.todayInterruptedMinutes.minutes.formatOverview(),
                        )
                    }
                }
            }
        }
    }
}

@Preview
@Composable
fun FinishedSessionContentPreview() {
    FinishedSessionContent(
        timerUiState =
        TimerUiState(
            timerType = TimerType.FOCUS,
            completedMinutes = 25,
            timeSpentPaused = 2.minutes.inWholeMilliseconds,
            endTime = 0,
        ),
        idleTime = { 3.minutes.inWholeMilliseconds },
        finishedSessionUiState =
        FinishedSessionUiState(
            todayWorkMinutes = 90,
            todayBreakMinutes = 55,
            todayInterruptedMinutes = 2,
            isPro = false,
        ),
        addIdleMinutes = true,
        onChangeAddIdleMinutes = {},
        notes = "Some notes",
        onNotesChanged = {},
        onContinue = {},
        onClose = {},
    )
}

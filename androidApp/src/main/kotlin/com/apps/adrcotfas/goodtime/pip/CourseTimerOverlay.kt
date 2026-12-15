package com.apps.adrcotfas.goodtime.pip

import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.provider.Settings
import android.util.Log
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowInsets
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import com.apps.adrcotfas.goodtime.common.formatMillisToTime
import com.apps.adrcotfas.goodtime.bl.FinishActionType
import com.apps.adrcotfas.goodtime.main.TimerUiState
import com.apps.adrcotfas.goodtime.main.TimerViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

internal class CourseTimerOverlay(
    private val activity: ComponentActivity,
    private val timer: TimerViewModel,
    private val onClose: () -> Unit,
    onStart: () -> Unit,
    onReturn: () -> Unit,
) {
    private val context = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        activity.createWindowContext(WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, null)
    } else activity
    private val windows = context.getSystemService(WindowManager::class.java)
    private val preferences = context.getSharedPreferences("course_timer", Context.MODE_PRIVATE)
    private var dockRight = preferences.getBoolean("dock_right", true)
    private var verticalPosition = preferences.getFloat("vertical_position", 0f)
    private var expanded = false
    private var confirmingStop = false
    private var updates: Job? = null
    private val height = dp(42)
    private val compactWidth = dp(110)

    private val params = WindowManager.LayoutParams(
        compactWidth,
        height,
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
        PixelFormat.TRANSLUCENT,
    ).apply {
        gravity = Gravity.TOP or Gravity.LEFT
        title = "霖汐 · 网课计时"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) setFitInsetsTypes(0)
    }

    private val root = DockableRow(context)
    private val readout = LinearLayout(context).apply { gravity = Gravity.CENTER }
    private val dot = View(context)
    private val time = label("", 16f).apply {
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        fontFeatureSettings = "'tnum'"
        setPadding(dp(7), 0, 0, 0)
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
    }
    private val controls = LinearLayout(context).apply { visibility = View.GONE }
    private val confirmation = LinearLayout(context).apply { visibility = View.GONE }
    private val timerAction = button("") {
        val state = timer.timerUiState.value
        when {
            state.isFinished -> timer.next()
            !state.isActive -> onStart()
            else -> timer.toggleTimer()
        }
        expand(false)
    }
    private val nextPhase = button("") {
        timer.skip()
        expand(false)
    }
    private val stopAction = button("结束") {
        confirmingStop = true
        refreshControls()
    }
    private val collapse = Runnable { expand(false) }
    private var renderedState: TimerUiState? = null

    init {
        root.orientation = LinearLayout.VERTICAL
        root.gravity = Gravity.CENTER_VERTICAL
        readout.addView(dot, LinearLayout.LayoutParams(dp(5), dp(5)))
        readout.addView(time, LinearLayout.LayoutParams(-2, height))
        readout.setOnClickListener { expand(!expanded) }
        root.addView(readout, LinearLayout.LayoutParams(-1, height))
        controls.addWeighted(timerAction, 1.25f)
        controls.addWeighted(nextPhase, 1.25f)
        controls.addWeighted(stopAction)
        controls.addWeighted(button("返回", onReturn).apply { contentDescription = "返回霖汐" })
        controls.addWeighted(button("隐藏", onClose).apply { contentDescription = "隐藏悬浮窗，计时继续" })
        confirmation.addWeighted(button("取消") {
            confirmingStop = false
            refreshControls()
        })
        confirmation.addWeighted(button("确认结束计时") {
            val action = if (timer.timerUiState.value.isFinished) FinishActionType.MANUAL_DO_NOTHING else FinishActionType.MANUAL_RESET
            timer.resetTimer(action)
            expand(false)
        })
        root.addView(controls, LinearLayout.LayoutParams(-1, height))
        root.addView(confirmation, LinearLayout.LayoutParams(-1, height))
    }

    fun show(): Boolean {
        if (!Settings.canDrawOverlays(activity)) return false
        render(timer.timerUiState.value, timer.currentDisplayTime())
        placeAtEdge()
        try {
            windows.addView(root, params)
        } catch (failure: WindowManager.BadTokenException) {
            Log.w("CourseTimerOverlay", "Unable to add timer overlay", failure)
            return false
        } catch (failure: SecurityException) {
            Log.w("CourseTimerOverlay", "Overlay permission is unavailable", failure)
            return false
        }
        updates = activity.lifecycleScope.launch {
            combine(timer.timerUiState, timer.displayTime) { state, millis -> state to millis }
                .collect { (state, millis) -> render(state, millis) }
        }
        return true
    }

    fun close() {
        updates?.cancel()
        root.removeCallbacks(collapse)
        if (root.isAttachedToWindow) windows.removeViewImmediate(root)
    }

    fun reposition() {
        placeAtEdge()
        updateLayout()
    }

    private fun render(state: TimerUiState, millis: Long) {
        val status = when {
            !state.isReady -> "正在准备"
            state.isFinished && state.isBreak -> "休息结束"
            state.isFinished -> "专注结束"
            !state.isActive -> "待开始"
            state.isPaused -> "已暂停"
            state.isBreak -> "休息中"
            else -> "网课专注"
        }
        val value = if (state.isActive) formatMillisToTime(millis) else status
        time.text = when {
            confirmingStop -> "结束当前计时？"
            expanded && state.isActive -> "$status  $value"
            else -> value
        }
        val action = if (expanded) "收起控制" else "展开控制"
        readout.contentDescription = if (state.isActive) "$status $value，$action" else "$status，$action"
        if (renderedState == state) return
        renderedState = state
        val tint = when {
            state.isFinished -> 0xFFFFD79C.toInt()
            state.isPaused -> 0xFFE5C591.toInt()
            state.isBreak -> 0xFFA0CDD2.toInt()
            else -> 0xFFDFB17D.toInt()
        }
        root.background = pill(if (state.isFinished) 0xF0423125.toInt() else 0xE5292524.toInt()).apply {
            setStroke(dp(1), if (state.isFinished) tint else (tint and 0x00FFFFFF) or 0x44000000)
        }
        dot.background = pill(tint)
        time.setTextColor(if (state.isFinished) tint else TEXT_COLOR)
        timerAction.isEnabled = state.isReady && (!state.isActive || !state.isBreak || state.label.profile.isCountdown)
        timerAction.alpha = if (timerAction.isEnabled) 1f else 0.35f
        timerAction.text = when {
            state.isFinished && !state.isBreak && state.label.profile.isBreakEnabled -> "开始休息"
            state.isFinished -> "开始专注"
            !state.isActive -> "开始专注"
            state.isPaused -> "继续"
            else -> "暂停"
        }
        nextPhase.visibility = if (state.isActive) View.VISIBLE else View.GONE
        nextPhase.text = if (state.isBreak || !state.label.profile.isBreakEnabled) "下一轮" else "去休息"
        nextPhase.isEnabled = state.isBreak || state.isCountdown || state.breakBudgetMinutes > 0
        nextPhase.alpha = if (nextPhase.isEnabled) 1f else 0.35f
        stopAction.visibility = if (state.isActive || state.isFinished) View.VISIBLE else View.GONE
    }

    private fun expand(value: Boolean) {
        expanded = value
        confirmingStop = false
        refreshControls()
    }

    private fun refreshControls() {
        controls.visibility = if (expanded && !confirmingStop) View.VISIBLE else View.GONE
        confirmation.visibility = if (expanded && confirmingStop) View.VISIBLE else View.GONE
        params.width = if (expanded) dp(300) else compactWidth
        params.height = if (expanded) 2 * height else height
        reposition()
        render(timer.timerUiState.value, timer.currentDisplayTime())
        root.removeCallbacks(collapse)
        if (expanded && !confirmingStop) root.postDelayed(collapse, 9_000L)
    }

    private fun LinearLayout.addWeighted(view: View, weight: Float = 1f) {
        addView(view, LinearLayout.LayoutParams(0, this@CourseTimerOverlay.height, weight))
    }

    private fun button(value: String, action: () -> Unit) = Button(context, null, android.R.attr.borderlessButtonStyle).apply {
        text = value
        textSize = 12f
        setTextColor(TEXT_COLOR)
        minWidth = 0
        minimumWidth = 0
        setPadding(0, 0, 0, 0)
        isSingleLine = true
        setOnClickListener { action() }
    }

    private fun label(value: String, size: Float) = TextView(context).apply {
        text = value
        textSize = size
        setTextColor(TEXT_COLOR)
        gravity = Gravity.CENTER
        includeFontPadding = false
        isSingleLine = true
    }

    private fun dp(value: Int): Int = (value * context.resources.displayMetrics.density).roundToInt()

    private fun pill(color: Int) = GradientDrawable().apply {
        cornerRadius = height / 2f
        setColor(color)
    }

    private fun travelBounds(): Rect {
        val area = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val metrics = windows.maximumWindowMetrics
            val insets = metrics.windowInsets.getInsetsIgnoringVisibility(
                WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout(),
            )
            Rect(insets.left, insets.top, metrics.bounds.width() - insets.right, metrics.bounds.height() - insets.bottom)
        } else {
            @Suppress("DEPRECATION")
            val metrics = android.util.DisplayMetrics().also { windows.defaultDisplay.getRealMetrics(it) }
            Rect(0, dp(24), metrics.widthPixels, metrics.heightPixels - dp(32))
        }
        area.inset(dp(9), dp(10))
        area.right = (area.right - params.width).coerceAtLeast(area.left)
        area.bottom = (area.bottom - params.height).coerceAtLeast(area.top)
        return area
    }

    private fun placeAtEdge() {
        val area = travelBounds()
        params.x = if (dockRight) area.right else area.left
        params.y = area.top + (area.height() * verticalPosition).roundToInt()
    }

    private fun updateLayout() {
        if (root.isAttachedToWindow) windows.updateViewLayout(root, params)
    }

    private inner class DockableRow(context: Context) : LinearLayout(context) {
        private val slop = ViewConfiguration.get(context).scaledTouchSlop
        private var downX = 0f
        private var downY = 0f
        private var startX = 0
        private var startY = 0
        private var dragging = false

        override fun onInterceptTouchEvent(event: MotionEvent): Boolean {
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = event.rawX
                    downY = event.rawY
                    startX = params.x
                    startY = params.y
                    dragging = false
                    removeCallbacks(collapse)
                    if (expanded && !confirmingStop) postDelayed(collapse, 9_000L)
                }
                MotionEvent.ACTION_MOVE -> {
                    if (abs(event.rawX - downX) > slop || abs(event.rawY - downY) > slop) {
                        dragging = true
                        removeCallbacks(collapse)
                        return true
                    }
                }
            }
            return false
        }

        override fun onTouchEvent(event: MotionEvent): Boolean {
            if (!dragging) return super.onTouchEvent(event)
            val area = travelBounds()
            when (event.actionMasked) {
                MotionEvent.ACTION_MOVE -> {
                    params.x = (startX + (event.rawX - downX).roundToInt()).coerceIn(area.left, area.right)
                    params.y = (startY + (event.rawY - downY).roundToInt()).coerceIn(area.top, area.bottom)
                    updateLayout()
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    dragging = false
                    dockRight = params.x >= area.centerX()
                    verticalPosition = (params.y - area.top).toFloat() / area.height().coerceAtLeast(1)
                    preferences.edit().putBoolean("dock_right", dockRight)
                        .putFloat("vertical_position", verticalPosition).apply()
                    expand(false)
                }
            }
            return true
        }
    }

    private companion object {
        val TEXT_COLOR = Color.rgb(247, 236, 220)
    }
}

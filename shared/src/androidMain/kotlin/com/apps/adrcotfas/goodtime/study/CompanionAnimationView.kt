package com.apps.adrcotfas.goodtime.study

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.util.Log
import android.view.View
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first

private val cushionClips = setOf(CompanionAction.ROCKING, CompanionAction.BLOW_TEA, CompanionAction.STRETCH,
    CompanionAction.RUB_EYES, CompanionAction.SWING, CompanionAction.NOD, CompanionAction.SWAY, CompanionAction.REST_PEEK)
internal val restOnlyActions = cushionClips + CompanionAction.REST
private typealias DisplayFrame = suspend (IntArray, Long, Long) -> Unit

// A resident take loops inside its moving pose. One short aside may follow
// the exit; afterwards the resident always takes over, including after a tap.
internal enum class DeskCycle(val resident: CompanionAction, vararg val asides: CompanionAction) {
    FOCUS(CompanionAction.WRITING, CompanionAction.PAGE_PEEK, CompanionAction.READ_CLOSELY,
        CompanionAction.TURN_PAGE, CompanionAction.THINK_TILT, CompanionAction.NOTE),
    REST(CompanionAction.ROCKING, CompanionAction.STRETCH, CompanionAction.BLOW_TEA,
        CompanionAction.NOD, CompanionAction.RUB_EYES, CompanionAction.SWAY, CompanionAction.REST_PEEK),
    IDLE(CompanionAction.READING, CompanionAction.PEEK, CompanionAction.WINDOW, CompanionAction.TEA_AT_BOOK,
        CompanionAction.SKETCH_SAILBOAT, CompanionAction.LOOK_UP, CompanionAction.ANSWER),
    MUSIC(CompanionAction.READING, CompanionAction.LISTEN, CompanionAction.PIANO, CompanionAction.WINDOW),
}

/** The last completed pose owns the stage while the next transparent video buffers. */
internal class CompanionAnimationView(context: Context, initialResting: Boolean) : View(context) {
    private var resting = initialResting
    private var targetResting: Boolean? = null
    private var configured = false
    private var animate = false
    private val visible = MutableStateFlow(false)
    private var released = false
    private var playback: Job? = null
    private var playing: CompanionAction? = null
    private var cycle: DeskCycle? = null
    private var step = 0
    private var music = false
    private var musicTurn = 0
    private var nextMusic = false
    private var remaining = Long.MAX_VALUE
    private var windingDown = false
    private var lastAction: CompanionAction? = null
    private var looping = false
    private var pending = ArrayDeque<CompanionAction>()
    private var offered: CompanionCue? = null
    private var activeCue: CompanionCue? = null
    private var consumed: CompanionCue? = null
    private var onDispatched: (CompanionCue) -> Unit = {}
    private var onStarted: (CompanionCue) -> Unit = {}

    private val pack = requireNotNull(CompanionPack.get(context))
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var standby: BufferedClip? = null

    // The second decoder stops on frame one until the current clip has landed.
    // It cannot update the visible bitmap or trigger speech while waiting.
    private inner class BufferedClip(val action: CompanionAction) {
        val display = CompletableDeferred<DisplayFrame>()
        val decoder = scope.async {
            playCompanionVideo(pack, action.asset) { pixels, time, left ->
                display.await().invoke(pixels, time, left)
            }
        }
    }

    private fun discardStandby() {
        standby?.decoder?.cancel()
        standby = null
    }

    private fun prepareNext() {
        val current = cycle ?: return
        val cue = offered?.action
        val queued = pending.firstOrNull()
        val action = queued ?: cue ?: nextInCycle(current)
        if (action == playing || (action in cushionClips) != (current == DeskCycle.REST)) return
        standby = BufferedClip(action)
    }

    private suspend fun play(action: CompanionAction, display: DisplayFrame) {
        val ready = standby
        if (ready == null || ready.action != action || ready.decoder.isCancelled) {
            discardStandby()
            playCompanionVideo(pack, action.asset, display)
            return
        }
        standby = null
        ready.display.complete(display)
        try {
            ready.decoder.await()
        } finally {
            ready.decoder.cancel()
        }
    }

    private val paint = Paint(Paint.FILTER_BITMAP_FLAG)
    private var light: Int? = null
    private val contact = DeskContactShadow()

    fun setDeskLight(tint: Int?) {
        if (light == tint) return
        light = tint
        val filter = tint?.let { android.graphics.LightingColorFilter(it, 0) }
        paint.colorFilter = filter
        incomingPaint.colorFilter = filter
        invalidate()
    }

    private val bounds = Rect()
    private val frame = Bitmap.createBitmap(VIDEO_WIDTH, VIDEO_HEIGHT, Bitmap.Config.ARGB_8888)
    private val readingPose = loadPose("neutral")
    private val cushionPose = loadPose("rest-neutral")
    private var picture = if (resting) cushionPose else readingPose

    init {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    private fun loadPose(name: String): Bitmap =
        pack.bitmap("travel/$name.png")

    // Snapshot only on early interruption, never allocate a bitmap per frame.
    // Add premultiplied colors in an isolated layer to avoid a see-through flash.
    private val outgoing by lazy { Bitmap.createBitmap(VIDEO_WIDTH, VIDEO_HEIGHT, Bitmap.Config.ARGB_8888) }
    private val incomingPaint = Paint(Paint.FILTER_BITMAP_FLAG).apply {
        xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.ADD)
    }
    private var joinAt = -1L

    private fun softenCut() {
        val buffer = Canvas(outgoing)
        buffer.drawBitmap(picture, 0f, 0f, Paint().apply {
            xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.SRC)
        })
        joinAt = android.os.SystemClock.uptimeMillis()
    }

    override fun onDraw(canvas: Canvas) {
        bounds.set(0, 0, width, height)
        if (light != null) contact.draw(canvas, picture, width, height)
        val t = (android.os.SystemClock.uptimeMillis() - joinAt) / 175f
        if (joinAt < 0 || t >= 1f) {
            joinAt = -1L
            canvas.drawBitmap(picture, null, bounds, paint)
            return
        }
        val alpha = (255f * t * t * (3f - 2f * t)).toInt().coerceIn(0, 255)
        val layer = canvas.saveLayer(0f, 0f, width.toFloat(), height.toFloat(), null)
        paint.alpha = 255 - alpha
        canvas.drawBitmap(outgoing, null, bounds, paint)
        paint.alpha = 255
        incomingPaint.alpha = alpha
        canvas.drawBitmap(picture, null, bounds, incomingPaint)
        canvas.restoreToCount(layer)
        postInvalidateOnAnimation()
    }

    fun configure(
        active: Boolean, motion: Boolean, desiredResting: Boolean?, cue: CompanionCue?,
        onDispatched: (CompanionCue) -> Unit, onStarted: (CompanionCue) -> Unit,
        requestedCycle: DeskCycle?, musicPlaying: Boolean,
    ) {
        visible.value = active
        if (!active && motion) {
            // A sheet or a backgrounded activity temporarily covers the same desk.
            // Preserve the frame, decoder clock, resident position and pending transfer.
            discardStandby()
            return
        }
        val wasResting = resting
        if (!configured) {
            resting = desiredResting ?: resting
            configured = true
        }
        targetResting = desiredResting
        this.onDispatched = onDispatched
        this.onStarted = onStarted
        offered = cue?.takeUnless { it === consumed || it === activeCue }
        val enabled = active && motion
        val nextCycle = requestedCycle.takeIf { enabled }
        val changed = cycle != nextCycle
        cycle = nextCycle
        if (changed) {
            step = 0
            musicTurn = 0
        }
        if (changed || music != musicPlaying) nextMusic = nextCycle == DeskCycle.FOCUS && musicPlaying
        music = musicPlaying
        if (changed || !enabled || (offered != null && standby?.action != offered?.action)) discardStandby()
        val movingSeat = playing == CompanionAction.READ || playing == CompanionAction.REST
        val deliberate = offered != null && (desiredResting == null || offered?.interaction == true)
        val phaseChanged = changed && activeCue?.voice != CompanionVoice.TASK_DONE
        val interrupt = playing != null && (phaseChanged || deliberate || (looping && offered != null))
        // Never cut the transfer between the book and cushion. Replace its destination instead.
        val finish = enabled && interrupt && (movingSeat || remaining <= 760L)
        if (finish) {
            windingDown = true
            pending.clear()
            activeCue = null
        }
        val stopping = (animate && !enabled) || (interrupt && !finish)
        if (stopping) {
            if (enabled && picture === frame) softenCut() else joinAt = -1L
            playback?.cancel()
            looping = false
            playing = null
            pending.clear()
            activeCue = null
        }
        animate = enabled
        if (!motion && desiredResting != null) resting = desiredResting
        advance()
        if (wasResting != resting || (stopping && playing == null)) showPose()
    }

    private fun showPose() {
        picture = if (resting) cushionPose else readingPose
        invalidate()
    }

    private fun dispatch(cue: CompanionCue) {
        consumed = cue
        if (offered === cue) offered = null
        onDispatched(cue)
    }

    private fun nextInCycle(current: DeskCycle): CompanionAction {
        if (lastAction != current.resident) return current.resident
        if (current == DeskCycle.FOCUS && music && nextMusic) {
            return if (musicTurn % 2 == 0) CompanionAction.LISTEN else CompanionAction.PIANO
        }
        return current.asides[step]
    }

    private fun scheduleCycle() {
        val current = cycle ?: return
        if (resting != (current == DeskCycle.REST)) return
        val action = nextInCycle(current)
        if (action != current.resident) {
            if (current == DeskCycle.FOCUS && music && nextMusic) {
                nextMusic = false
                musicTurn++
            } else {
                step = (step + 1) % current.asides.size
                nextMusic = music && current == DeskCycle.FOCUS
            }
        }
        looping = true
        start(action)
    }

    private fun advance() {
        if (!animate || !visible.value || playing != null || released) return
        if (pending.isNotEmpty()) {
            val next = pending.removeFirst()
            if (targetResting != false || next !in restOnlyActions) {
                start(next)
                return
            }
            pending.clear()
            showPose()
        }
        activeCue = null
        val cue = offered
        val target = targetResting
        if (cue != null && (cue.expired ||
                (cue.action == CompanionAction.READ && target == true) ||
                (cue.action in restOnlyActions && target == false))) {
            dispatch(cue)
            advance()
            return
        }
        val transition = when (target) {
            resting, null -> null
            true -> CompanionAction.REST
            false -> CompanionAction.READ
        }
        val celebrateFirst = transition == CompanionAction.REST && cue?.action == CompanionAction.CELEBRATE
        if (transition != null && cue?.action != transition && !celebrateFirst) {
            start(transition)
            return
        }
        if (cue == null) return scheduleCycle()
        offered = null
        if ((cue.action == CompanionAction.READ && !resting) || (cue.action == CompanionAction.REST && resting)) {
            if (target == null) {
                // Replaying a transfer in preview needs the opposite starting pose.
                activeCue = cue
                pending.addLast(cue.action)
                start(if (resting) CompanionAction.READ else CompanionAction.REST)
            } else {
                dispatch(cue)
                onStarted(cue)
                advance()
            }
            return
        }
        activeCue = cue
        if (cue.action in cushionClips && !resting) {
            pending.addLast(cue.action)
            start(CompanionAction.REST)
        } else if (resting && cue.action != CompanionAction.READ && cue.action !in cushionClips) {
            if (target == true) {
                // An incidental reminder must not pull her off the cushion.
                dispatch(cue)
                onStarted(cue)
                activeCue = null
                start(CompanionAction.REST_PEEK)
            } else {
                pending.addLast(cue.action)
                start(CompanionAction.READ)
            }
        } else start(cue.action)
    }

    private fun start(action: CompanionAction) {
        playing = action
        lastAction = action
        remaining = Long.MAX_VALUE
        windingDown = false
        val lead = when {
            activeCue?.voice == CompanionVoice.FOCUS -> 470
            activeCue?.action == action || looping -> action.feedbackMillis
            else -> -1
        }
        playback = scope.launch {
            var first = true
            var feedbackSent = false
            var nextPart = 0
            try {
                play(action) { pixels, time, left ->
                    if (!visible.value) visible.first { it }
                    if (left <= 480L && standby == null && !windingDown) prepareNext()
                    if (first && joinAt >= 0L) joinAt = android.os.SystemClock.uptimeMillis()
                    remaining = left
                    frame.setPixels(pixels, 0, VIDEO_WIDTH, 0, 0, VIDEO_WIDTH, VIDEO_HEIGHT)
                    picture = frame
                    invalidate()
                    if (first) {
                        first = false
                        Log.d("DeskCompanion", "Playing ${action.asset} from ${if (resting) "cushion" else "reading"}")
                        activeCue?.takeIf { it.action == action && it !== consumed }?.let(::dispatch)
                    }
                    // The linked take starts writing at frame 152 and raising a hand at 344.
                    // Follow the actual video timestamps, even after a late decoder frame.
                    if (action == CompanionAction.SOLVE && !windingDown && lead >= 0) {
                        val line = when {
                            nextPart < 3 && time >= 14_680L -> CompanionVoice.ANSWER.also { nextPart = 3 }
                            nextPart < 2 && time >= 6_540L -> CompanionVoice.CALCULATE.also { nextPart = 2 }
                            nextPart == 0 && time >= lead -> CompanionVoice.TRACE.also { nextPart = 1 }
                            else -> null
                        }
                        if (line != null) {
                            feedbackSent = true
                            onStarted(CompanionCue(action, voice = line, automatic = looping))
                        }
                    } else if (!windingDown && !feedbackSent && lead >= 0 && time >= lead) {
                        feedbackSent = true
                        if (looping) {
                            if (action != cycle?.resident && action != CompanionAction.BLINK && action != CompanionAction.LOOK_UP &&
                                action != CompanionAction.PEEK && action != CompanionAction.THINK_TILT) {
                                onStarted(CompanionCue(action, voice = action.line, automatic = true))
                            }
                        } else activeCue?.takeUnless { it.expired }?.let(onStarted)
                    }
                }
                resting = action == CompanionAction.REST || action in cushionClips
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: IOException) {
                videoFailed(action, failure, feedbackSent)
            } catch (failure: IllegalStateException) {
                videoFailed(action, failure, feedbackSent)
            } catch (failure: IllegalArgumentException) {
                videoFailed(action, failure, feedbackSent)
            }
            playing = null
            looping = false
            if (picture !== frame) showPose()
            advance()
        }
    }

    private fun videoFailed(action: CompanionAction, failure: Exception, feedbackSent: Boolean) {
        Log.w("DeskCompanion", "Cannot play ${action.asset}", failure)
        activeCue?.let { cue ->
            if (cue !== consumed) dispatch(cue)
            if (!feedbackSent && !cue.expired && cue.action == action) onStarted(cue)
        }
        resting = targetResting ?: resting
        showPose()
        pending.clear()
    }

    fun dispose() {
        released = true
        scope.cancel()
    }
}

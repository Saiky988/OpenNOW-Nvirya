package com.opencloudgaming.opennow

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ColorMatrix
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.audiofx.DynamicsProcessing
import android.media.audiofx.LoudnessEnhancer
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.PixelCopy
import android.view.SurfaceView
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

// MARK: - Math / Humanization Helpers

internal fun nvClamp(v: Float, lo: Float, hi: Float): Float = v.coerceIn(lo, hi)
internal fun nvClamp(v: Double, lo: Double, hi: Double): Double = v.coerceIn(lo, hi)
internal fun nvClamp(v: Int, lo: Int, hi: Int): Int = v.coerceIn(lo, hi)

internal fun nvRandRange(lo: Double, hi: Double): Double =
    if (hi <= lo) lo else lo + Random.nextDouble() * (hi - lo)

internal fun nvRandGauss(): Double {
    val u1 = Random.nextDouble().coerceAtLeast(1e-7)
    val u2 = Random.nextDouble()
    return sqrt(-2.0 * ln(u1)) * cos(2.0 * PI * u2)
}

internal fun nvJitterTime(ms: Double): Long {
    val jittered = ms * (1.0 + nvClamp(nvRandGauss() * 0.14, -0.32, 0.40))
    return jittered.coerceAtLeast(6.0).roundToInt().toLong()
}

// MARK: - ColorMatrix Builder (Zero GPU Cost When Neutral)

internal fun isNvisColorMatrixNeutral(cfg: NvisAssistConfig): Boolean = !cfg.hasVideoAdjustments

internal fun buildNvisVideoColorMatrix(cfg: NvisAssistConfig): ColorMatrix {
    val result = ColorMatrix()

    // Grayscale blend
    val gray = cfg.fxGrayscale.coerceIn(0f, 1f)
    val sat = (cfg.fxSaturation.coerceIn(0f, 2f) * (1f - gray)).coerceAtLeast(0f)
    if (abs(sat - 1f) > 0.005f) {
        val satMatrix = ColorMatrix().apply { setSaturation(sat) }
        result.postConcat(satMatrix)
    }

    // Sepia blend
    val sepia = cfg.fxSepia.coerceIn(0f, 1f)
    if (sepia > 0.005f) {
        val inv = 1f - sepia
        val sepiaMatrix = ColorMatrix(
            floatArrayOf(
                inv + sepia * 0.393f, sepia * 0.769f, sepia * 0.189f, 0f, 0f,
                sepia * 0.349f, inv + sepia * 0.686f, sepia * 0.168f, 0f, 0f,
                sepia * 0.272f, sepia * 0.534f, inv + sepia * 0.131f, 0f, 0f,
                0f, 0f, 0f, 1f, 0f,
            ),
        )
        result.postConcat(sepiaMatrix)
    }

    // Contrast + Brightness
    val contrast = cfg.fxContrast.coerceIn(0.5f, 1.8f)
    val brightness = cfg.fxBrightness.coerceIn(-0.4f, 0.4f) * 255f
    if (abs(contrast - 1f) > 0.005f || abs(brightness) > 0.5f) {
        val translate = (1f - contrast) * 128f + brightness
        val cbMatrix = ColorMatrix(
            floatArrayOf(
                contrast, 0f, 0f, 0f, translate,
                0f, contrast, 0f, 0f, translate,
                0f, 0f, contrast, 0f, translate,
                0f, 0f, 0f, 1f, 0f,
            ),
        )
        result.postConcat(cbMatrix)
    }

    // Hue rotation (degrees)
    val hue = cfg.fxHueDeg
    if (abs(hue) > 0.5f) {
        val rad = Math.toRadians(hue.toDouble())
        val cosA = cos(rad).toFloat()
        val sinA = sin(rad).toFloat()
        val lumR = 0.213f
        val lumG = 0.715f
        val lumB = 0.072f
        val hueMatrix = ColorMatrix(
            floatArrayOf(
                lumR + cosA * (1f - lumR) + sinA * (-lumR),
                lumG + cosA * (-lumG) + sinA * (-lumG),
                lumB + cosA * (-lumB) + sinA * (1f - lumB), 0f, 0f,

                lumR + cosA * (-lumR) + sinA * 0.143f,
                lumG + cosA * (1f - lumG) + sinA * 0.140f,
                lumB + cosA * (-lumB) + sinA * (-0.283f), 0f, 0f,

                lumR + cosA * (-lumR) + sinA * (-(1f - lumR)),
                lumG + cosA * (-lumG) + sinA * lumG,
                lumB + cosA * (1f - lumB) + sinA * lumB, 0f, 0f,

                0f, 0f, 0f, 1f, 0f,
            ),
        )
        result.postConcat(hueMatrix)
    }

    return result
}

// MARK: - Synthetic Multi-Touch Engine (Slots 5..7 — Always Clears Orphans on Detach)

internal object NvisTouchEngine {
    private val lock = Any()
    private val activeSlots = mutableMapOf<Int, Pair<Int, Int>>()
    private val ownerSlots = mutableMapOf<String, MutableSet<Int>>()
    private val slotOwner = mutableMapOf<Int, String>()
    private val syntheticPool = intArrayOf(7, 6, 5)
    private var slotCursor = 0

    @Volatile
    private var touchSender: ((List<TouchRecord>) -> Boolean)? = null

    fun attach(sender: ((List<TouchRecord>) -> Boolean)?) {
        val detached = sender == null
        touchSender = sender
        if (detached) {
            cancelAll()
        }
    }

    fun isAvailable(): Boolean = touchSender != null

    fun activeSyntheticSlotCount(): Int = synchronized(lock) { activeSlots.size }

    fun nextSlot(): Int = synchronized(lock) {
        val s = syntheticPool[slotCursor % syntheticPool.size]
        slotCursor += 1
        s
    }

    fun acquireSlot(owner: String): Int = synchronized(lock) {
        val used = ownerSlots.values.flatten().toSet()
        val chosen = syntheticPool.firstOrNull { it !in used }
            ?: syntheticPool[slotCursor % syntheticPool.size].also { slotCursor += 1 }
        ownerSlots.getOrPut(owner) { mutableSetOf() }.add(chosen)
        slotOwner[chosen] = owner
        chosen
    }

    private fun percentToNative(pct: Double, jitterPx: Double = 0.0, axisLength: Double = 1000.0): Int {
        val jitterPct = if (axisLength > 1.0) (jitterPx / axisLength * 100.0) else 0.0
        val clamped = nvClamp(pct + jitterPct, 0.2, 99.8)
        return (clamped / 100.0 * TOUCH_COORDINATE_MAX).roundToInt().coerceIn(0, TOUCH_COORDINATE_MAX)
    }

    fun send(phase: Int, xPct: Double, yPct: Double, slot: Int, jitterPx: Double = 0.0, owner: String = ""): Boolean {
        val sender = touchSender ?: return false
        val nx = percentToNative(xPct, jitterPx, 1000.0)
        val ny = percentToNative(yPct, jitterPx, 560.0)
        synchronized(lock) {
            if (phase == TouchPhase.UP || phase == TouchPhase.CANCEL) {
                activeSlots.remove(slot)
                if (owner.isNotEmpty()) {
                    ownerSlots[owner]?.remove(slot)
                    if (ownerSlots[owner]?.isEmpty() == true) ownerSlots.remove(owner)
                    if (slotOwner[slot] == owner) slotOwner.remove(slot)
                } else {
                    val prevOwner = slotOwner.remove(slot)
                    if (prevOwner != null) {
                        ownerSlots[prevOwner]?.remove(slot)
                        if (ownerSlots[prevOwner]?.isEmpty() == true) ownerSlots.remove(prevOwner)
                    }
                }
            } else {
                activeSlots[slot] = nx to ny
                if (owner.isNotEmpty()) {
                    ownerSlots.getOrPut(owner) { mutableSetOf() }.add(slot)
                    slotOwner[slot] = owner
                }
            }
        }
        val record = TouchRecord(
            slot = slot,
            phase = phase,
            x = nx,
            y = ny,
            timestampUs = SystemClock.elapsedRealtimeNanos() / 1000L,
        )
        return runCatching { sender(listOf(record)) }.getOrDefault(false)
    }

    fun releaseOwner(owner: String) {
        val sender = touchSender
        val records = synchronized(lock) {
            val slots = ownerSlots.remove(owner)?.toList().orEmpty()
            val nowUs = SystemClock.elapsedRealtimeNanos() / 1000L
            slots.mapNotNull { slot ->
                if (slotOwner[slot] == owner) slotOwner.remove(slot)
                val pos = activeSlots.remove(slot)
                pos?.let { TouchRecord(slot = slot, phase = TouchPhase.CANCEL, x = it.first, y = it.second, timestampUs = nowUs) }
            }
        }
        if (sender != null && records.isNotEmpty()) {
            runCatching { sender(records) }
        }
    }

    /** Always clears internal slot maps even when touchSender is already null (prevents post-reconnect slot leaks). */
    fun cancelAll() {
        val sender = touchSender
        val snapshot = synchronized(lock) {
            val copy = activeSlots.toMap()
            activeSlots.clear()
            ownerSlots.clear()
            slotOwner.clear()
            copy
        }
        if (sender == null || snapshot.isEmpty()) return
        val nowUs = SystemClock.elapsedRealtimeNanos() / 1000L
        val records = snapshot.map { (slot, pos) ->
            TouchRecord(slot = slot, phase = TouchPhase.CANCEL, x = pos.first, y = pos.second, timestampUs = nowUs)
        }
        runCatching { sender(records) }
    }

    /** Input guard: drops synthetic slots when neither Macro, Lyre nor Gyro is active. */
    fun cleanupOrphans(anyActiveEngine: Boolean): Int {
        if (anyActiveEngine) return 0
        val count = activeSyntheticSlotCount()
        if (count > 0) cancelAll()
        return count
    }
}

// MARK: - Macro Ripple Visual Indicator Event

internal data class NvisRippleEvent(
    val id: Long,
    val xPct: Float,
    val yPct: Float,
    val colorHex: Long,
    val createdAtMs: Long,
)

// MARK: - Macro Engine v3 (chainId, delayMs, macroMaxMin, pauseMode, ripple, rawEv 1:1 30Hz keepalive)

internal object NvisMacroEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val jobs = ConcurrentHashMap<String, Job>()
    private val lastChoiceIdx = ConcurrentHashMap<String, Int>()
    private val seqIdx = ConcurrentHashMap<String, Int>()
    @Volatile private var rippleSeq = 0L
    @Volatile private var pauseUntilMs = 0L
    @Volatile private var macroSessionStartMs = 0L

    var runningIds by mutableStateOf<Set<String>>(emptySet())
        private set
    var runningStepIndex by mutableStateOf<Map<String, Int>>(emptyMap())
        private set
    var rippleEvents by mutableStateOf<List<NvisRippleEvent>>(emptyList())
        private set

    fun isRunning(id: String): Boolean = id in runningIds

    fun activeCount(): Int = runningIds.size

    fun notifyRealTouch(xPct: Float, yPct: Float) {
        val cfg = NvisAssistStore.config
        if (cfg.macroPauseMode == "never" || runningIds.isEmpty()) return
        val shouldPause = when (cfg.macroPauseMode) {
            "any" -> true
            "near" -> {
                val radius = cfg.macroPauseRadius.coerceIn(5, 60).toFloat()
                val activeMacros = cfg.macros.filter { it.id in runningIds }
                activeMacros.any { m ->
                    hypot(m.btnX - xPct, m.btnY - yPct) <= radius ||
                        m.steps.any { s -> hypot(s.x.toFloat() - xPct, s.y.toFloat() - yPct) <= radius }
                }
            }
            else -> false
        }
        if (shouldPause) {
            pauseUntilMs = SystemClock.elapsedRealtime() + cfg.macroPauseMs.coerceIn(200, 10_000).toLong()
        }
    }

    private suspend fun awaitUnpaused() {
        while (true) {
            val rem = pauseUntilMs - SystemClock.elapsedRealtime()
            if (rem <= 0L) return
            delay(rem.coerceAtMost(150L))
        }
    }

    private fun emitRipple(xPct: Double, yPct: Double, colorHex: Long) {
        val cfg = NvisAssistStore.config
        if (!cfg.macroRipple || cfg.batterySaver) return
        val now = SystemClock.elapsedRealtime()
        rippleSeq += 1L
        val next = (rippleEvents.filter { now - it.createdAtMs < 480L } + NvisRippleEvent(
            id = rippleSeq,
            xPct = xPct.toFloat(),
            yPct = yPct.toFloat(),
            colorHex = colorHex,
            createdAtMs = now,
        )).takeLast(12)
        rippleEvents = next
    }

    fun pruneRipples() {
        if (rippleEvents.isEmpty()) return
        val now = SystemClock.elapsedRealtime()
        val kept = rippleEvents.filter { now - it.createdAtMs < 480L }
        if (kept.size != rippleEvents.size) rippleEvents = kept
    }

    fun toggle(macro: NvisMacro, humanCadence: Boolean, microBreakEvery: Int) {
        if (isRunning(macro.id)) {
            stop(macro.id)
        } else {
            start(macro, humanCadence, microBreakEvery, once = macro.mode == NvisMacroMode.Once)
        }
    }

    fun runOnce(macro: NvisMacro, humanCadence: Boolean) {
        start(macro, humanCadence, microBreakEvery = 0, once = true)
    }

    fun testTemplate(template: NvisMacroTemplate, humanCadence: Boolean) {
        val tempMacro = NvisMacro(
            id = "tpl_test_${template.id}",
            name = template.name,
            on = true,
            mode = NvisMacroMode.Once,
            btnColorHex = template.btnColorHex,
            steps = template.steps,
            rawEv = template.ev,
            rawDurMs = template.durMs,
        )
        runOnce(tempMacro, humanCadence)
    }

    fun start(
        macro: NvisMacro,
        humanCadence: Boolean,
        microBreakEvery: Int,
        once: Boolean = false,
        visitedChain: Set<String> = emptySet(),
    ) {
        val hasContent = macro.rawEv.isNotEmpty() || macro.steps.isNotEmpty()
        if (!hasContent || !NvisTouchEngine.isAvailable()) {
            NvisAssistStore.showToast(
                if (!hasContent) {
                    NvisAssistStore.tr("Macro has no steps", "Macro chưa có bước nào", "宏没有步骤")
                } else {
                    NvisAssistStore.tr("Touch stream unavailable", "Luồng cảm ứng chưa sẵn sàng", "触控流未就绪")
                },
            )
            return
        }
        stop(macro.id)
        if (runningIds.isEmpty()) macroSessionStartMs = SystemClock.elapsedRealtime()
        runningIds = runningIds + macro.id

        val cfgSnapshot = NvisAssistStore.config
        val localDeadlineMs = if (!once && macro.autoStopMin > 0) {
            SystemClock.elapsedRealtime() + macro.autoStopMin.coerceIn(1, 240) * 60_000L
        } else 0L
        val globalDeadlineMs = if (!once && cfgSnapshot.macroMaxMin > 0) {
            macroSessionStartMs + cfgSnapshot.macroMaxMin.coerceIn(1, 480) * 60_000L
        } else 0L
        val effectiveDeadlineMs = when {
            localDeadlineMs > 0L && globalDeadlineMs > 0L -> minOf(localDeadlineMs, globalDeadlineMs)
            localDeadlineMs > 0L -> localDeadlineMs
            else -> globalDeadlineMs
        }

        var completedNormally = false
        val job = scope.launch {
            var iteration = 0
            val maxLoops = if (once) 1 else macro.loops
            try {
                if (macro.delayMs > 0) {
                    delay(macro.delayMs.coerceIn(0, 5000).toLong())
                }
                while (true) {
                    if (effectiveDeadlineMs > 0L && SystemClock.elapsedRealtime() >= effectiveDeadlineMs) break
                    awaitUnpaused()
                    iteration += 1
                    val speed = nvClamp(macro.speed, 0.25, 4.0)
                    if (macro.rawEv.isNotEmpty()) {
                        executeRawEv(macro.id, macro.rawEv, speed, macro.btnColorHex)
                    } else {
                        for ((sIdx, step) in macro.steps.withIndex()) {
                            awaitUnpaused()
                            runningStepIndex = runningStepIndex + (macro.id to sIdx)
                            executeStep(macro.id, step, speed, humanCadence, macro.btnColorHex)
                        }
                    }
                    if (maxLoops > 0 && iteration >= maxLoops) {
                        completedNormally = true
                        break
                    }
                    var pauseMs = macro.interval / speed
                    if (humanCadence) {
                        pauseMs = nvJitterTime(pauseMs).toDouble()
                        if (microBreakEvery > 0 && iteration % microBreakEvery == 0) {
                            pauseMs += nvRandRange(180.0, 420.0)
                        }
                    }
                    delay(pauseMs.coerceAtLeast(16.0).roundToInt().toLong())
                }
            } catch (_: CancellationException) {
                // Normal stop
            } finally {
                NvisTouchEngine.releaseOwner(macro.id)
                runningIds = runningIds - macro.id
                runningStepIndex = runningStepIndex - macro.id
                jobs.remove(macro.id)
                if (completedNormally && macro.chainId.isNotBlank() && macro.id !in visitedChain) {
                    val next = NvisAssistStore.config.macros.firstOrNull {
                        it.id == macro.chainId && it.id !in visitedChain
                    }
                    if (next != null && NvisAssistStore.isStreamActive) {
                        start(
                            macro = next,
                            humanCadence = NvisAssistStore.config.macroHumanCadence,
                            microBreakEvery = NvisAssistStore.config.macroMicroBreakEvery,
                            once = next.mode == NvisMacroMode.Once,
                            visitedChain = visitedChain + macro.id,
                        )
                    }
                }
            }
        }
        jobs[macro.id] = job
    }

    fun stop(id: String) {
        jobs.remove(id)?.cancel()
        NvisTouchEngine.releaseOwner(id)
        runningIds = runningIds - id
        runningStepIndex = runningStepIndex - id
    }

    fun stopAll() {
        val all = jobs.keys.toList()
        all.forEach { jobs.remove(it)?.cancel() }
        runningIds = emptySet()
        runningStepIndex = emptyMap()
        rippleEvents = emptyList()
        pauseUntilMs = 0L
        NvisTouchEngine.cancelAll()
    }

    /** 1:1 Active-Hold rawEv player with 30Hz keepalive during sustained holds. */
    private suspend fun executeRawEv(
        owner: String,
        frames: List<NvisRawEvFrame>,
        speed: Double,
        colorHex: Long,
    ) {
        if (frames.isEmpty()) return
        val sorted = frames.sortedBy { it.t }
        val baseWallMs = SystemClock.elapsedRealtime()
        val slot = NvisTouchEngine.acquireSlot(owner)
        var isHeld = false
        var lastX = 50.0
        var lastY = 50.0
        var lastKeepaliveMs = baseWallMs
        for (ev in sorted) {
            awaitUnpaused()
            val targetMs = baseWallMs + (ev.t / speed).roundToInt().toLong()
            while (true) {
                val now = SystemClock.elapsedRealtime()
                val rem = targetMs - now
                if (rem <= 0L) break
                if (isHeld && now - lastKeepaliveMs >= 33L) {
                    NvisTouchEngine.send(TouchPhase.MOVE, lastX, lastY, slot, owner = owner)
                    lastKeepaliveMs = now
                }
                delay(rem.coerceAtMost(33L))
            }
            val cx = nvClamp(ev.x, 0.5, 99.5)
            val cy = nvClamp(ev.y, 0.5, 99.5)
            lastX = cx
            lastY = cy
            when (ev.p) {
                0 -> {
                    NvisTouchEngine.send(TouchPhase.DOWN, cx, cy, slot, owner = owner)
                    emitRipple(cx, cy, colorHex)
                    isHeld = true
                    lastKeepaliveMs = SystemClock.elapsedRealtime()
                }
                1 -> {
                    NvisTouchEngine.send(TouchPhase.MOVE, cx, cy, slot, owner = owner)
                    isHeld = true
                    lastKeepaliveMs = SystemClock.elapsedRealtime()
                }
                else -> {
                    NvisTouchEngine.send(TouchPhase.UP, cx, cy, slot, owner = owner)
                    isHeld = false
                }
            }
        }
        if (isHeld) {
            NvisTouchEngine.send(TouchPhase.UP, lastX, lastY, slot, owner = owner)
        }
    }

    private suspend fun executeStep(owner: String, step: NvisMacroStep, speed: Double, human: Boolean, colorHex: Long) {
        val repeatCount = step.rep.coerceIn(1, 20)
        for (i in 0 until repeatCount) {
            awaitUnpaused()
            when (step.t) {
                NvisStepType.Wait, NvisStepType.Repeat -> {
                    val waitMs = step.wait / speed
                    delay(if (human) nvJitterTime(waitMs) else waitMs.coerceAtLeast(8.0).roundToInt().toLong())
                }
                NvisStepType.Tap, NvisStepType.Hold -> {
                    val slot = NvisTouchEngine.acquireSlot(owner)
                    val sx = nvClamp(step.x + if (human) nvRandGauss() * step.spread * 0.4 else 0.0, 0.5, 99.5)
                    val sy = nvClamp(step.y + if (human) nvRandGauss() * step.spread * 0.4 else 0.0, 0.5, 99.5)
                    val holdMs = if (step.t == NvisStepType.Hold) step.dur / speed else step.hold / speed
                    NvisTouchEngine.send(TouchPhase.DOWN, sx, sy, slot, owner = owner)
                    emitRipple(sx, sy, colorHex)
                    delay(if (human) nvJitterTime(holdMs) else holdMs.coerceAtLeast(10.0).roundToInt().toLong())
                    NvisTouchEngine.send(TouchPhase.UP, sx, sy, slot, owner = owner)
                }
                NvisStepType.Burst -> {
                    val count = step.cnt.coerceIn(2, 30)
                    val slot = NvisTouchEngine.acquireSlot(owner)
                    for (b in 0 until count) {
                        val ox = nvClamp(step.x + nvRandRange(-step.spread, step.spread), 0.8, 99.2)
                        val oy = nvClamp(step.y + nvRandRange(-step.spread, step.spread), 0.8, 99.2)
                        NvisTouchEngine.send(TouchPhase.DOWN, ox, oy, slot, owner = owner)
                        emitRipple(ox, oy, colorHex)
                        val holdMs = step.hold / speed
                        delay(if (human) nvJitterTime(holdMs) else holdMs.coerceAtLeast(10.0).roundToInt().toLong())
                        NvisTouchEngine.send(TouchPhase.UP, ox, oy, slot, owner = owner)
                        if (b < count - 1) delay((12.0 / speed).coerceAtLeast(6.0).roundToInt().toLong())
                    }
                }
                NvisStepType.Multi -> {
                    val slot1 = NvisTouchEngine.acquireSlot(owner)
                    val slot2 = NvisTouchEngine.acquireSlot(owner)
                    val holdMs = step.hold / speed
                    NvisTouchEngine.send(TouchPhase.DOWN, step.x, step.y, slot1, owner = owner)
                    NvisTouchEngine.send(TouchPhase.DOWN, step.x2, step.y2, slot2, owner = owner)
                    emitRipple(step.x, step.y, colorHex)
                    emitRipple(step.x2, step.y2, colorHex)
                    delay(if (human) nvJitterTime(holdMs) else holdMs.coerceAtLeast(10.0).roundToInt().toLong())
                    NvisTouchEngine.send(TouchPhase.UP, step.x2, step.y2, slot2, owner = owner)
                    NvisTouchEngine.send(TouchPhase.UP, step.x, step.y, slot1, owner = owner)
                }
                NvisStepType.Swipe, NvisStepType.Elastic -> {
                    val slot = NvisTouchEngine.acquireSlot(owner)
                    val durMs = (step.dur / speed).coerceAtLeast(40.0)
                    val chunks = (durMs / 16.0).roundToInt().coerceIn(4, 36)
                    NvisTouchEngine.send(TouchPhase.DOWN, step.x, step.y, slot, owner = owner)
                    emitRipple(step.x, step.y, colorHex)
                    for (c in 1..chunks) {
                        delay((durMs / chunks).roundToInt().toLong())
                        val f = c.toDouble() / chunks.toDouble()
                        val cx = step.x + (step.x2 - step.x) * f
                        val cy = step.y + (step.y2 - step.y) * f
                        NvisTouchEngine.send(TouchPhase.MOVE, cx, cy, slot, owner = owner)
                    }
                    if (step.t == NvisStepType.Elastic) {
                        if (step.hold > 0.0) delay((step.hold / speed).coerceAtLeast(8.0).roundToInt().toLong())
                        NvisTouchEngine.send(TouchPhase.MOVE, step.x, step.y, slot, owner = owner)
                    }
                    NvisTouchEngine.send(
                        TouchPhase.UP,
                        if (step.t == NvisStepType.Elastic) step.x else step.x2,
                        if (step.t == NvisStepType.Elastic) step.y else step.y2,
                        slot,
                        owner = owner,
                    )
                }
                NvisStepType.Area -> {
                    val rows = step.rows.coerceIn(1, 10)
                    val cols = step.cols.coerceIn(1, 10)
                    val slot = NvisTouchEngine.acquireSlot(owner)
                    for (r in 0 until rows) {
                        for (c in 0 until cols) {
                            val cellW = step.w / cols
                            val cellH = step.h / rows
                            val cx = step.x + cellW * (c + 0.5)
                            val cy = step.y + cellH * (r + 0.5)
                            val ox = if (human && step.gaussDist) nvRandGauss() * cellW * 0.14 else 0.0
                            val oy = if (human && step.gaussDist) nvRandGauss() * cellH * 0.14 else 0.0
                            val tx = nvClamp(cx + ox, 0.8, 99.2)
                            val ty = nvClamp(cy + oy, 0.8, 99.2)
                            NvisTouchEngine.send(TouchPhase.DOWN, tx, ty, slot, owner = owner)
                            emitRipple(tx, ty, colorHex)
                            delay(if (human) nvJitterTime(step.hold / speed) else (step.hold / speed).roundToInt().toLong().coerceAtLeast(10L))
                            NvisTouchEngine.send(TouchPhase.UP, tx, ty, slot, owner = owner)
                        }
                    }
                }
                NvisStepType.Choice -> {
                    val count = step.opts.coerceIn(2, 8)
                    val chosen = when (step.pick) {
                        NvisBarPick.All -> (0 until count).toList()
                        NvisBarPick.Seq -> {
                            val cur = seqIdx[step.id] ?: 0
                            seqIdx[step.id] = (cur + 1) % count
                            listOf(cur)
                        }
                        NvisBarPick.Rand -> listOf(Random.nextInt(count))
                        NvisBarPick.RandNr -> {
                            val prev = lastChoiceIdx[step.id] ?: -1
                            var cand = Random.nextInt(count)
                            if (count > 1 && cand == prev) cand = (cand + 1) % count
                            lastChoiceIdx[step.id] = cand
                            listOf(cand)
                        }
                    }
                    val boxH = ((step.h - step.gap * (count - 1)) / count).coerceAtLeast(1.2)
                    val padPct = nvClamp(step.pad, 4.0, 35.0) / 100.0
                    val slot = NvisTouchEngine.acquireSlot(owner)
                    for (idx in chosen) {
                        val topY = step.y + idx * (boxH + step.gap)
                        val px = step.w * padPct
                        val py = boxH * padPct
                        val xMin = step.x + px
                        val xMax = (step.x + step.w - px).coerceAtLeast(xMin)
                        val yMin = topY + py
                        val yMax = (topY + boxH - py).coerceAtLeast(yMin)
                        val tx = if (human && step.gaussDist) {
                            nvClamp((xMin + xMax) * 0.5 + nvRandGauss() * (xMax - xMin) * 0.3, xMin, xMax)
                        } else nvRandRange(xMin, xMax)
                        val ty = if (human && step.gaussDist) {
                            nvClamp((yMin + yMax) * 0.5 + nvRandGauss() * (yMax - yMin) * 0.3, yMin, yMax)
                        } else nvRandRange(yMin, yMax)
                        NvisTouchEngine.send(TouchPhase.DOWN, tx, ty, slot, owner = owner)
                        emitRipple(tx, ty, colorHex)
                        delay(if (human) nvJitterTime(step.hold / speed) else (step.hold / speed).roundToInt().toLong().coerceAtLeast(10L))
                        NvisTouchEngine.send(TouchPhase.UP, tx, ty, slot, owner = owner)
                    }
                }
                NvisStepType.Circle -> {
                    val pts = step.cnt.coerceIn(6, 24)
                    val slot = NvisTouchEngine.acquireSlot(owner)
                    for (k in 0 until pts) {
                        val a = 2.0 * PI * k / pts
                        val tx = nvClamp(step.x + cos(a) * step.rad, 0.8, 99.2)
                        val ty = nvClamp(step.y + sin(a) * step.rad, 0.8, 99.2)
                        NvisTouchEngine.send(if (k == 0) TouchPhase.DOWN else TouchPhase.MOVE, tx, ty, slot, owner = owner)
                        if (k == 0) emitRipple(tx, ty, colorHex)
                        delay(if (human) nvJitterTime(step.dur / pts / speed) else (step.dur / pts / speed).roundToInt().toLong().coerceAtLeast(12L))
                    }
                    NvisTouchEngine.send(TouchPhase.UP, nvClamp(step.x + step.rad, 0.8, 99.2), step.y, slot, owner = owner)
                }
            }
            if (step.t != NvisStepType.Wait && step.t != NvisStepType.Repeat && step.wait > 0.0) {
                delay(if (human) nvJitterTime(step.wait / speed) else (step.wait / speed).roundToInt().toLong().coerceAtLeast(8L))
            }
        }
    }

    /** Finds a non-overlapping screen slot (%) for a new macro or template button. */
    fun findFreeBtnSlot(existing: List<NvisMacro>, preferredX: Float = 90f, preferredY: Float = 26f): Pair<Float, Float> {
        val candidates = buildList {
            add(preferredX to preferredY)
            for (col in listOf(91f, 80f, 9f, 20f)) {
                for (row in listOf(22f, 35f, 48f, 61f, 74f)) {
                    add(col to row)
                }
            }
        }
        return candidates.firstOrNull { (cx, cy) ->
            existing.none { m -> m.on && hypot(m.btnX - cx, m.btnY - cy) < 10.5f }
        } ?: (preferredX to preferredY)
    }

    /** Neatly arranges all macro buttons along right/left edges without overlapping. */
    fun autoArrangeAllButtons(macros: List<NvisMacro>): List<NvisMacro> {
        var row = 0
        var col = 0
        val cols = floatArrayOf(91f, 81f, 9f, 19f)
        return macros.map { m ->
            val x = cols[col % cols.size]
            val y = (20f + row * 13.5f).coerceIn(18f, 84f)
            row += 1
            if (row >= 5) {
                row = 0
                col += 1
            }
            m.copy(btnX = x, btnY = y)
        }
    }
}

// MARK: - Gyro Motion Aim Engine (Android SensorManager)

internal object NvisGyroEngine : SensorEventListener {
    private var sensorManager: SensorManager? = null
    private var running = false
    private var smoothX = 0f
    private var smoothY = 0f
    private var lastNs = 0L
    private var aimX = 50.0
    private var aimY = 50.0
    private var touchActive = false

    fun sync(context: Context, enabled: Boolean) {
        if (enabled && !running && NvisTouchEngine.isAvailable()) {
            val mgr = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager ?: return
            val gyro = mgr.getDefaultSensor(Sensor.TYPE_GYROSCOPE) ?: return
            sensorManager = mgr
            smoothX = 0f
            smoothY = 0f
            lastNs = 0L
            aimX = 50.0
            aimY = 50.0
            touchActive = false
            running = mgr.registerListener(this, gyro, SensorManager.SENSOR_DELAY_GAME)
        } else if ((!enabled || !NvisTouchEngine.isAvailable()) && running) {
            stop()
        }
    }

    fun isRunning(): Boolean = running

    fun stop() {
        runCatching { sensorManager?.unregisterListener(this) }
        sensorManager = null
        running = false
        if (touchActive) {
            NvisTouchEngine.send(TouchPhase.UP, aimX, aimY, slot = 7)
            touchActive = false
        }
    }

    override fun onSensorChanged(event: SensorEvent?) {
        val ev = event ?: return
        val cfg = NvisAssistStore.config
        if (!cfg.gyroAim || !NvisTouchEngine.isAvailable()) {
            stop()
            return
        }
        val nowNs = ev.timestamp
        if (lastNs == 0L) {
            lastNs = nowNs
            return
        }
        val dt = ((nowNs - lastNs) / 1_000_000_000.0).coerceIn(0.0, 0.05)
        lastNs = nowNs

        var rx = ev.values[0]
        var ry = ev.values[1]
        val dz = cfg.gyroDeadzone.coerceIn(0f, 0.8f)
        if (abs(rx) < dz) rx = 0f
        if (abs(ry) < dz) ry = 0f
        if (rx == 0f && ry == 0f) {
            if (touchActive) {
                NvisTouchEngine.send(TouchPhase.UP, aimX, aimY, slot = 7)
                touchActive = false
                aimX = 50.0
                aimY = 50.0
            }
            return
        }

        val alpha = (1f - cfg.gyroSmoothing.coerceIn(0.1f, 0.9f)).coerceIn(0.1f, 0.9f)
        smoothX += (ry - smoothX) * alpha
        smoothY += (rx - smoothY) * alpha
        val sens = cfg.gyroSens.coerceIn(0.3f, 4.0f) * 32.0
        val dySign = if (cfg.gyroInvertY) -1.0 else 1.0

        val dx = -smoothX * sens * dt
        val dy = smoothY * sens * dt * dySign
        if (!touchActive) {
            aimX = 62.0
            aimY = 50.0
            NvisTouchEngine.send(TouchPhase.DOWN, aimX, aimY, slot = 7)
            touchActive = true
        }
        aimX = (aimX + dx).coerceIn(22.0, 92.0)
        aimY = (aimY + dy).coerceIn(14.0, 86.0)
        NvisTouchEngine.send(TouchPhase.MOVE, aimX, aimY, slot = 7)
        if (aimX <= 24.0 || aimX >= 90.0 || aimY <= 16.0 || aimY >= 84.0) {
            NvisTouchEngine.send(TouchPhase.UP, aimX, aimY, slot = 7)
            aimX = 62.0
            aimY = 50.0
            touchActive = false
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}

// MARK: - Audio DSP Controller (Zero Overhead When Neutral / Flat 1.0x)

internal object NvisAudioController {
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var dynamicsProcessing: Any? = null // DynamicsProcessing on API 28+
    private var lastBoost = 1f
    private var lastEq = "flat"
    private var lastComp = false

    fun apply(cfg: NvisAssistConfig, audioSessionId: Int = 0) {
        if (cfg.isAudioDspNeutral) {
            release()
            return
        }
        val boost = cfg.audioBoost.coerceIn(1f, 2.5f)
        val eq = cfg.audioEq
        val comp = cfg.audioCompressor
        if (boost == lastBoost && eq == lastEq && comp == lastComp &&
            (loudnessEnhancer != null || dynamicsProcessing != null)
        ) {
            return
        }
        lastBoost = boost
        lastEq = eq
        lastComp = comp

        // Gain boost via LoudnessEnhancer (API 19+, converts linear gain 1..2.5 to millibels)
        if (boost > 1.01f) {
            runCatching {
                val enhancer = loudnessEnhancer ?: LoudnessEnhancer(audioSessionId).also { loudnessEnhancer = it }
                val gainDb = 20.0 * kotlin.math.log10(boost.toDouble())
                enhancer.setTargetGain((gainDb * 100.0).roundToInt().coerceIn(0, 900))
                enhancer.enabled = true
            }
        } else {
            runCatching { loudnessEnhancer?.release() }
            loudnessEnhancer = null
        }

        // EQ + Anti-clip Limiter via DynamicsProcessing (API 28+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && (eq != "flat" || comp)) {
            runCatching {
                val prev = dynamicsProcessing as? DynamicsProcessing
                prev?.release()
                val bandCount = 5
                val config = DynamicsProcessing.Config.Builder(
                    DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION,
                    2,
                    false, 0,
                    false, 0,
                    eq != "flat", bandCount,
                    comp,
                ).build()
                val dp = DynamicsProcessing(0, audioSessionId, config)
                if (eq != "flat") {
                    val cutoffs = floatArrayOf(120f, 400f, 1200f, 4000f, 10000f)
                    val gains = when (eq) {
                        "voice" -> floatArrayOf(-3f, 1f, 4.5f, 3f, -1f)
                        "bass" -> floatArrayOf(5.5f, 3f, 0f, -1f, 0.5f)
                        "crisp" -> floatArrayOf(-1f, 0f, 1.5f, 4f, 5f)
                        else -> floatArrayOf(0f, 0f, 0f, 0f, 0f)
                    }
                    val postEq = DynamicsProcessing.Eq(true, true, bandCount)
                    for (i in 0 until bandCount) {
                        postEq.setBand(i, DynamicsProcessing.EqBand(true, cutoffs[i], gains[i]))
                    }
                    dp.setPostEqAllChannelsTo(postEq)
                }
                if (comp) {
                    val limiter = DynamicsProcessing.Limiter(
                        true,
                        true,
                        0,
                        2f,
                        40f,
                        8f,
                        -1.5f,
                        0f,
                    )
                    dp.setLimiterAllChannelsTo(limiter)
                }
                dp.enabled = true
                dynamicsProcessing = dp
            }
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            runCatching { (dynamicsProcessing as? DynamicsProcessing)?.release() }
            dynamicsProcessing = null
        }
    }

    fun release() {
        runCatching { loudnessEnhancer?.release() }
        loudnessEnhancer = null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            runCatching { (dynamicsProcessing as? DynamicsProcessing)?.release() }
        }
        dynamicsProcessing = null
        lastBoost = 1f
        lastEq = "flat"
        lastComp = false
    }
}

// MARK: - 3-Level Auto Eco Guard (Hysteresis: 3 ticks down / 6 ticks up)

internal object NvisAutoEcoController {
    var level by mutableIntStateOf(0) // 0=normal, 1=mild, 2=medium, 3=heavy
        private set
    private var badTicks = 0
    private var goodTicks = 0

    fun reset() {
        level = 0
        badTicks = 0
        goodTicks = 0
    }

    fun observe(enabled: Boolean, fps: Int?, batteryPct: Int?): Int {
        if (!enabled) {
            if (level != 0) reset()
            return 0
        }
        val f = fps ?: 60
        val lowBat = batteryPct != null && batteryPct in 1..20
        val target = when {
            f in 1..15 -> 3
            f in 1..21 || lowBat -> 2
            f in 1..25 -> 1
            else -> 0
        }
        if (target > level) {
            badTicks += 1
            goodTicks = 0
            if (badTicks >= 3) {
                level = target
                badTicks = 0
            }
        } else if (target < level) {
            goodTicks += 1
            badTicks = 0
            if (goodTicks >= 6) {
                level = (level - 1).coerceAtLeast(target)
                goodTicks = 0
            }
        } else {
            badTicks = 0
            goodTicks = 0
        }
        return level
    }
}

// MARK: - Macro Pixel Guard (Beta Fade-to-Black Auto-Stop via 4x4 PixelCopy)

internal object NvisPixelGuard {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var darkSamples = 0
    private var inFlight = false

    fun reset() {
        darkSamples = 0
        inFlight = false
    }

    fun sample(surfaceView: SurfaceView?) {
        if (surfaceView == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.O || inFlight) return
        if (!surfaceView.holder.surface.isValid || surfaceView.width <= 0 || surfaceView.height <= 0) return
        inFlight = true
        val bmp = Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888)
        runCatching {
            PixelCopy.request(
                surfaceView,
                bmp,
                { result ->
                    try {
                        if (result == PixelCopy.SUCCESS) {
                            var sum = 0.0
                            for (y in 0 until 4) {
                                for (x in 0 until 4) {
                                    val px = bmp.getPixel(x, y)
                                    val r = (px shr 16) and 0xFF
                                    val g = (px shr 8) and 0xFF
                                    val b = px and 0xFF
                                    sum += (0.299 * r + 0.587 * g + 0.114 * b) / 255.0
                                }
                            }
                            val avg = sum / 16.0
                            if (avg < 0.03) {
                                darkSamples += 1
                                if (darkSamples >= 3 && NvisMacroEngine.runningIds.isNotEmpty()) {
                                    darkSamples = 0
                                    NvisMacroEngine.stopAll()
                                    NvisAssistStore.showToast(
                                        NvisAssistStore.tr(
                                            "Pixel Guard stopped macros (black screen)",
                                            "Pixel Guard đã dừng Macro (màn đen)",
                                            "像素守卫已停止宏（黑屏）",
                                        ),
                                    )
                                }
                            } else {
                                darkSamples = 0
                            }
                        }
                    } finally {
                        bmp.recycle()
                        inFlight = false
                    }
                },
                mainHandler,
            )
        }.onFailure {
            bmp.recycle()
            inFlight = false
        }
    }
}

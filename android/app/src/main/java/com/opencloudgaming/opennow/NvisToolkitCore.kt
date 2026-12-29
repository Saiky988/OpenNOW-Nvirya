package com.opencloudgaming.opennow

import android.graphics.ColorMatrix
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

// MARK: - Math / Humanization Helpers (Ported from iOS NviryaToolkitCore.swift)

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

// MARK: - Gesture Action & Lyre Grid

internal object NvisGestureAction {
    const val OPEN_MENU = "openMenu"
    const val TOGGLE_UI = "toggleUi"
}

@Serializable
internal data class NvisLyreGridRect(
    val x: Float = 16f,
    val y: Float = 50f,
    val w: Float = 68f,
    val h: Float = 36f,
)

// MARK: - ColorMatrix Builder for Real GPU Video Adjustments

internal fun buildNvisVideoColorMatrix(cfg: NvisAssistConfig): ColorMatrix {
    val result = ColorMatrix()

    // Grayscale blend
    val gray = cfg.fxGrayscale.coerceIn(0f, 1f)
    val sat = (cfg.fxSaturation.coerceIn(0f, 2f) * (1f - gray)).coerceAtLeast(0f)
    if (kotlin.math.abs(sat - 1f) > 0.005f) {
        val satMatrix = ColorMatrix().apply { setSaturation(sat) }
        result.postConcat(satMatrix)
    }

    // Contrast + Brightness
    val contrast = cfg.fxContrast.coerceIn(0.5f, 1.8f)
    val brightness = cfg.fxBrightness.coerceIn(-0.4f, 0.4f) * 255f
    if (kotlin.math.abs(contrast - 1f) > 0.005f || kotlin.math.abs(brightness) > 0.5f) {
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
    if (kotlin.math.abs(hue) > 0.5f) {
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

// MARK: - Synthetic Multi-Touch Engine (Slots 5..7 — Zero Collision With Real Fingers 0..4)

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
        touchSender = sender
    }

    fun isAvailable(): Boolean = touchSender != null

    fun nextSlot(): Int = synchronized(lock) {
        val s = syntheticPool[slotCursor % syntheticPool.size]
        slotCursor += 1
        s
    }

    fun acquireSlot(owner: String): Int = synchronized(lock) {
        val used = ownerSlots.values.flatten().toSet()
        val chosen = syntheticPool.firstOrNull { it !in used } ?: syntheticPool[slotCursor % syntheticPool.size].also { slotCursor += 1 }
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

    fun cancelAll() {
        val sender = touchSender ?: return
        val snapshot = synchronized(lock) {
            val copy = activeSlots.toMap()
            activeSlots.clear()
            ownerSlots.clear()
            slotOwner.clear()
            copy
        }
        if (snapshot.isEmpty()) return
        val nowUs = SystemClock.elapsedRealtimeNanos() / 1000L
        val records = snapshot.map { (slot, pos) ->
            TouchRecord(slot = slot, phase = TouchPhase.CANCEL, x = pos.first, y = pos.second, timestampUs = nowUs)
        }
        runCatching { sender(records) }
    }
}

// MARK: - Macro Models & Engine (Ported from iOS NviryaToolkitCore.swift)

@Serializable
internal enum class NvisMacroMode {
    Toggle,
    Hold,
    Once,
}

@Serializable
internal enum class NvisStepType {
    Tap,
    Burst,
    Multi,
    Swipe,
    Elastic,
    Area,
    Choice,
    Circle,
    Hold,
    Wait,
    Repeat;

    val shortLabel: String
        get() = when (this) {
            Tap -> "Tap"
            Burst -> "Burst"
            Multi -> "2-Finger"
            Swipe -> "Swipe"
            Elastic -> "Elastic"
            Area -> "Grid Zone"
            Choice -> "Dialog"
            Circle -> "Circle"
            Hold -> "Hold"
            Wait -> "Wait"
            Repeat -> "Repeat"
        }
}

@Serializable
internal enum class NvisBarPick {
    RandNr,
    Seq,
    Rand,
    All,
}

@Serializable
internal data class NvisMacroStep(
    val id: String = UUID.randomUUID().toString(),
    val t: NvisStepType = NvisStepType.Tap,
    val x: Double = 50.0,
    val y: Double = 50.0,
    val x2: Double = 70.0,
    val y2: Double = 50.0,
    val w: Double = 28.0,
    val h: Double = 24.0,
    val rows: Int = 3,
    val cols: Int = 1,
    val opts: Int = 3,
    val gap: Double = 1.4,
    val pad: Double = 15.0,
    val pick: NvisBarPick = NvisBarPick.RandNr,
    val gaussDist: Boolean = true,
    val rad: Double = 8.0,
    val cnt: Int = 5,
    val spread: Double = 1.5,
    val dur: Double = 180.0,
    val hold: Double = 28.0,
    val wait: Double = 60.0,
    val rep: Int = 1,
)

@Serializable
internal data class NvisMacro(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "Macro",
    val on: Boolean = true,
    val mode: NvisMacroMode = NvisMacroMode.Toggle,
    val interval: Double = 60.0,
    val loops: Int = 0,
    val speed: Double = 1.0,
    val btnX: Float = 90f,
    val btnY: Float = 30f,
    val btnSizeDp: Float = 48f,
    val btnOpacity: Float = 0.88f,
    val btnColorHex: Long = 0xFF22D37DL,
    val btnShape: String = "circle",
    val btnIcon: String = "",
    val hotkey: String = "",
    val gameScope: String = "global",
    val autoStopMin: Int = 0,
    val lockedPos: Boolean = true,
    val schemaVersion: Int = 2,
    val steps: List<NvisMacroStep> = emptyList(),
) {
    companion object {
        fun defaultMacros(): List<NvisMacro> = listOf(
            NvisMacro(
                id = "default_skip_dialogue",
                name = "Skip",
                on = true,
                mode = NvisMacroMode.Toggle,
                interval = 110.0,
                loops = 0,
                speed = 1.0,
                btnX = 91f,
                btnY = 28f,
                steps = listOf(
                    NvisMacroStep(
                        t = NvisStepType.Tap,
                        x = 74.0,
                        y = 70.0,
                        spread = 3.2,
                        hold = 32.0,
                        wait = 95.0,
                    ),
                ),
            ),
            NvisMacro(
                id = "default_quick_loot",
                name = "Loot",
                on = false,
                mode = NvisMacroMode.Hold,
                interval = 85.0,
                loops = 0,
                speed = 1.0,
                btnX = 91f,
                btnY = 42f,
                steps = listOf(
                    NvisMacroStep(
                        t = NvisStepType.Area,
                        x = 66.0,
                        y = 56.0,
                        w = 18.0,
                        h = 18.0,
                        rows = 3,
                        cols = 1,
                        hold = 26.0,
                        wait = 60.0,
                    ),
                ),
            ),
        )
    }
}

internal object NvisMacroEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val jobs = ConcurrentHashMap<String, Job>()
    private val lastChoiceIdx = ConcurrentHashMap<String, Int>()
    private val seqIdx = ConcurrentHashMap<String, Int>()

    var runningIds by mutableStateOf<Set<String>>(emptySet())
        private set
    var runningStepIndex by mutableStateOf<Map<String, Int>>(emptyMap())
        private set

    fun isRunning(id: String): Boolean = id in runningIds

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

    fun start(macro: NvisMacro, humanCadence: Boolean, microBreakEvery: Int, once: Boolean = false) {
        if (macro.steps.isEmpty() || !NvisTouchEngine.isAvailable()) {
            NvisAssistStore.toastText = if (macro.steps.isEmpty()) {
                NvisAssistStore.tr("Macro has no steps", "Macro chưa có bước nào", "宏没有步骤")
            } else {
                NvisAssistStore.tr("Touch stream unavailable", "Luồng cảm ứng chưa sẵn sàng", "触控流未就绪")
            }
            return
        }
        stop(macro.id)
        runningIds = runningIds + macro.id
        val deadlineMs = if (!once && macro.autoStopMin > 0) {
            SystemClock.elapsedRealtime() + macro.autoStopMin.coerceIn(1, 240) * 60_000L
        } else 0L
        val job = scope.launch {
            var iteration = 0
            val maxLoops = if (once) 1 else macro.loops
            try {
                while (true) {
                    if (deadlineMs > 0L && SystemClock.elapsedRealtime() >= deadlineMs) break
                    iteration += 1
                    val speed = nvClamp(macro.speed, 0.25, 4.0)
                    for ((sIdx, step) in macro.steps.withIndex()) {
                        runningStepIndex = runningStepIndex + (macro.id to sIdx)
                        executeStep(macro.id, step, speed, humanCadence)
                    }
                    if (maxLoops > 0 && iteration >= maxLoops) break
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
        NvisTouchEngine.cancelAll()
    }

    private suspend fun executeStep(owner: String, step: NvisMacroStep, speed: Double, human: Boolean) {
        val repeatCount = step.rep.coerceIn(1, 20)
        for (i in 0 until repeatCount) {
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
                    delay(if (human) nvJitterTime(holdMs) else holdMs.coerceAtLeast(10.0).roundToInt().toLong())
                    NvisTouchEngine.send(TouchPhase.UP, step.x2, step.y2, slot2, owner = owner)
                    NvisTouchEngine.send(TouchPhase.UP, step.x, step.y, slot1, owner = owner)
                }
                NvisStepType.Swipe, NvisStepType.Elastic -> {
                    val slot = NvisTouchEngine.acquireSlot(owner)
                    val durMs = (step.dur / speed).coerceAtLeast(40.0)
                    val chunks = (durMs / 16.0).roundToInt().coerceIn(4, 36)
                    NvisTouchEngine.send(TouchPhase.DOWN, step.x, step.y, slot, owner = owner)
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

        var rx = ev.values[0] // pitch (up/down)
        var ry = ev.values[1] // yaw (left/right)
        val dz = cfg.gyroDeadzone.coerceIn(0f, 0.8f)
        if (kotlin.math.abs(rx) < dz) rx = 0f
        if (kotlin.math.abs(ry) < dz) ry = 0f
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

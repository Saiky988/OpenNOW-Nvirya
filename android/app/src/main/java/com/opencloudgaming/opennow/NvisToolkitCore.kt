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

    private fun percentToNative(pct: Double, jitterPx: Double = 0.0, axisLength: Double = 1000.0): Int {
        val jitterPct = if (axisLength > 1.0) (jitterPx / axisLength * 100.0) else 0.0
        val clamped = nvClamp(pct + jitterPct, 0.2, 99.8)
        return (clamped / 100.0 * TOUCH_COORDINATE_MAX).roundToInt().coerceIn(0, TOUCH_COORDINATE_MAX)
    }

    fun send(phase: Int, xPct: Double, yPct: Double, slot: Int, jitterPx: Double = 0.0): Boolean {
        val sender = touchSender ?: return false
        val nx = percentToNative(xPct, jitterPx, 1000.0)
        val ny = percentToNative(yPct, jitterPx, 560.0)
        synchronized(lock) {
            if (phase == TouchPhase.UP || phase == TouchPhase.CANCEL) {
                activeSlots.remove(slot)
            } else {
                activeSlots[slot] = nx to ny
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

    fun cancelAll() {
        val sender = touchSender ?: return
        val snapshot = synchronized(lock) {
            val copy = activeSlots.toMap()
            activeSlots.clear()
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
}

@Serializable
internal enum class NvisStepType {
    Tap,
    Swipe,
    Area,
    Choice,
    Circle,
    Hold,
    Wait,
    Repeat;

    val shortLabel: String
        get() = when (this) {
            Tap -> "Tap"
            Swipe -> "Swipe"
            Area -> "Area"
            Choice -> "Choice"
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

    fun isRunning(id: String): Boolean = id in runningIds

    fun toggle(macro: NvisMacro, humanCadence: Boolean, microBreakEvery: Int) {
        if (isRunning(macro.id)) {
            stop(macro.id)
        } else {
            start(macro, humanCadence, microBreakEvery)
        }
    }

    fun start(macro: NvisMacro, humanCadence: Boolean, microBreakEvery: Int) {
        if (macro.steps.isEmpty() || !NvisTouchEngine.isAvailable()) {
            NvisAssistStore.toastText = if (macro.steps.isEmpty()) "Macro has no steps" else "Touch stream unavailable"
            return
        }
        stop(macro.id)
        runningIds = runningIds + macro.id
        val job = scope.launch {
            var iteration = 0
            try {
                while (true) {
                    iteration += 1
                    val speed = nvClamp(macro.speed, 0.25, 4.0)
                    for (step in macro.steps) {
                        executeStep(step, speed, humanCadence)
                    }
                    if (macro.loops > 0 && iteration >= macro.loops) break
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
                runningIds = runningIds - macro.id
                jobs.remove(macro.id)
            }
        }
        jobs[macro.id] = job
    }

    fun stop(id: String) {
        jobs.remove(id)?.cancel()
        runningIds = runningIds - id
    }

    fun stopAll() {
        val all = jobs.keys.toList()
        all.forEach { jobs.remove(it)?.cancel() }
        runningIds = emptySet()
        NvisTouchEngine.cancelAll()
    }

    private suspend fun executeStep(step: NvisMacroStep, speed: Double, human: Boolean) {
        val repeatCount = step.rep.coerceIn(1, 20)
        for (i in 0 until repeatCount) {
            when (step.t) {
                NvisStepType.Wait -> {
                    val waitMs = step.wait / speed
                    delay(if (human) nvJitterTime(waitMs) else waitMs.coerceAtLeast(8.0).roundToInt().toLong())
                }
                NvisStepType.Tap, NvisStepType.Hold -> {
                    val slot = NvisTouchEngine.nextSlot()
                    val sx = step.x + if (human) nvRandGauss() * step.spread * 0.4 else 0.0
                    val sy = step.y + if (human) nvRandGauss() * step.spread * 0.4 else 0.0
                    val holdMs = if (step.t == NvisStepType.Hold) step.dur / speed else step.hold / speed
                    NvisTouchEngine.send(TouchPhase.DOWN, sx, sy, slot)
                    delay(if (human) nvJitterTime(holdMs) else holdMs.coerceAtLeast(10.0).roundToInt().toLong())
                    NvisTouchEngine.send(TouchPhase.UP, sx, sy, slot)
                }
                NvisStepType.Swipe -> {
                    val slot = NvisTouchEngine.nextSlot()
                    val durMs = (step.dur / speed).coerceAtLeast(40.0)
                    val chunks = (durMs / 16.0).roundToInt().coerceIn(3, 24)
                    NvisTouchEngine.send(TouchPhase.DOWN, step.x, step.y, slot)
                    for (c in 1..chunks) {
                        delay((durMs / chunks).roundToInt().toLong())
                        val f = c.toDouble() / chunks.toDouble()
                        val cx = step.x + (step.x2 - step.x) * f
                        val cy = step.y + (step.y2 - step.y) * f
                        NvisTouchEngine.send(TouchPhase.MOVE, cx, cy, slot)
                    }
                    NvisTouchEngine.send(TouchPhase.UP, step.x2, step.y2, slot)
                }
                NvisStepType.Area -> {
                    val slot = NvisTouchEngine.nextSlot()
                    val ox = if (human && step.gaussDist) nvRandGauss() * step.w * 0.2 else nvRandRange(-step.w * 0.45, step.w * 0.45)
                    val oy = if (human && step.gaussDist) nvRandGauss() * step.h * 0.2 else nvRandRange(-step.h * 0.45, step.h * 0.45)
                    val tx = step.x + ox
                    val ty = step.y + oy
                    NvisTouchEngine.send(TouchPhase.DOWN, tx, ty, slot)
                    delay(if (human) nvJitterTime(step.hold / speed) else (step.hold / speed).roundToInt().toLong().coerceAtLeast(10L))
                    NvisTouchEngine.send(TouchPhase.UP, tx, ty, slot)
                }
                NvisStepType.Choice -> {
                    val count = step.opts.coerceIn(2, 8)
                    val idx = when (step.pick) {
                        NvisBarPick.Seq -> {
                            val cur = seqIdx[step.id] ?: 0
                            seqIdx[step.id] = (cur + 1) % count
                            cur
                        }
                        NvisBarPick.Rand -> Random.nextInt(count)
                        NvisBarPick.RandNr -> {
                            val prev = lastChoiceIdx[step.id] ?: -1
                            var cand = Random.nextInt(count)
                            if (count > 1 && cand == prev) cand = (cand + 1) % count
                            lastChoiceIdx[step.id] = cand
                            cand
                        }
                    }
                    val stepY = if (count > 1) step.h / count else 0.0
                    val tx = step.x + if (human) nvRandGauss() * step.spread * 0.35 else 0.0
                    val ty = step.y - step.h * 0.5 + stepY * (idx + 0.5)
                    val slot = NvisTouchEngine.nextSlot()
                    NvisTouchEngine.send(TouchPhase.DOWN, tx, ty, slot)
                    delay(if (human) nvJitterTime(step.hold / speed) else (step.hold / speed).roundToInt().toLong().coerceAtLeast(10L))
                    NvisTouchEngine.send(TouchPhase.UP, tx, ty, slot)
                }
                NvisStepType.Circle -> {
                    val pts = step.cnt.coerceIn(3, 12)
                    val slot = NvisTouchEngine.nextSlot()
                    for (k in 0 until pts) {
                        val a = 2.0 * PI * k / pts
                        val tx = step.x + cos(a) * step.rad
                        val ty = step.y + sin(a) * step.rad
                        NvisTouchEngine.send(if (k == 0) TouchPhase.DOWN else TouchPhase.MOVE, tx, ty, slot)
                        delay(if (human) nvJitterTime(step.dur / pts / speed) else (step.dur / pts / speed).roundToInt().toLong().coerceAtLeast(12L))
                    }
                    NvisTouchEngine.send(TouchPhase.UP, step.x + step.rad, step.y, slot)
                }
                NvisStepType.Repeat -> {
                    delay(if (human) nvJitterTime(step.wait / speed) else (step.wait / speed).roundToInt().toLong().coerceAtLeast(10L))
                }
            }
            if (i < repeatCount - 1 && step.wait > 0.0 && step.t != NvisStepType.Wait) {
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

package com.opencloudgaming.opennow

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.opencloudgaming.opennow.ui.theme.OpenNowPalette
import java.util.Locale
import kotlin.math.roundToInt

// MARK: - Isolated 1Hz Telemetry Ring Buffer (Never Triggers Video/Assist Recompose)

internal object NvisTelemetryBuffer {
    private const val CAPACITY = 30
    val fpsSamples = FloatArray(CAPACITY)
    val pingSamples = FloatArray(CAPACITY)
    val lagSamples = FloatArray(CAPACITY)
    var sampleCount = 0
        private set

    var latestFps: Int = 0
        private set
    var latestPing: Int = 0
        private set
    var latestJitter: Double = 0.0
        private set
    var latestLossPct: Double = 0.0
        private set
    var latestDecodeMs: Double = 0.0
        private set
    var latestBitrateKbps: Int = 0
        private set
    var isSpike: Boolean = false
        private set

    /** Single observable counter read only by the leaf HUD composable. */
    var tick by mutableIntStateOf(0)
        private set

    fun push(stats: StreamRuntimeStats) {
        val fps = (stats.decodedFps ?: stats.fps ?: 0).coerceIn(0, 360)
        val ping = (stats.pingMs ?: 0).coerceIn(0, 999)
        val lag = (stats.jitterMs ?: 0.0).coerceIn(0.0, 200.0)
        val loss = (stats.packetLossPct ?: 0.0).coerceIn(0.0, 100.0)
        shiftPush(fpsSamples, fps.toFloat())
        shiftPush(pingSamples, ping.toFloat())
        shiftPush(lagSamples, lag.toFloat())
        sampleCount = (sampleCount + 1).coerceAtMost(CAPACITY)
        latestFps = fps
        latestPing = ping
        latestJitter = lag
        latestLossPct = loss
        latestDecodeMs = stats.decodeMs ?: 0.0
        latestBitrateKbps = stats.bitrateKbps ?: 0
        isSpike = loss > 2.0 || lag > 25.0 || ping > 110
        tick += 1
    }

    fun reset() {
        fpsSamples.fill(0f)
        pingSamples.fill(0f)
        lagSamples.fill(0f)
        sampleCount = 0
        latestFps = 0
        latestPing = 0
        latestJitter = 0.0
        latestLossPct = 0.0
        latestDecodeMs = 0.0
        latestBitrateKbps = 0
        isSpike = false
        tick += 1
    }

    private fun shiftPush(arr: FloatArray, value: Float) {
        for (i in 0 until arr.size - 1) arr[i] = arr[i + 1]
        arr[arr.lastIndex] = value
    }
}

// MARK: - 3-Graph Live Telemetry HUD (Leaf Composable — Drag + 4-Corner Snap + Tap Mode Cycle)

@Composable
internal fun NvisTelemetryHudOverlay(
    context: Context,
    modifier: Modifier = Modifier,
) {
    val cfg = NvisAssistStore.config
    if (!cfg.hudOn) return

    // Isolated 1Hz subscription
    val version = NvisTelemetryBuffer.tick
    val spike = NvisTelemetryBuffer.isSpike
    val borderColor = if (spike) OpenNowPalette.StatusFair else OpenNowPalette.PanelHairline
    val detail = cfg.hudDetail
    val density = LocalDensity.current

    fun cycleMode() {
        val next = when (cfg.hudDetail) {
            "graphs" -> "full"
            "full" -> "mini"
            else -> "graphs"
        }
        NvisAssistStore.update(context) { it.copy(hudDetail = next) }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val fullW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val fullH = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val padPx = with(density) { 10.dp.roundToPx() }
        val hudWidthDp = when (detail) {
            "mini" -> 148.dp
            "full" -> 212.dp
            else -> 198.dp
        }
        val hudWidthPx = with(density) { hudWidthDp.roundToPx() }
        val hudHeightPx = with(density) { (if (detail == "mini") 32.dp else if (detail == "full") 108.dp else 74.dp).roundToPx() }

        val targetX = when {
            cfg.hudPos == "custom" && cfg.hudCustomX >= 0f -> (cfg.hudCustomX / 100f * fullW).roundToInt()
            cfg.hudPos == "tl" || cfg.hudPos == "bl" -> padPx
            else -> (fullW - hudWidthPx - padPx).roundToInt()
        }.coerceIn(padPx, (fullW - hudWidthPx - padPx).roundToInt().coerceAtLeast(padPx))

        val targetY = when {
            cfg.hudPos == "custom" && cfg.hudCustomY >= 0f -> (cfg.hudCustomY / 100f * fullH).roundToInt()
            cfg.hudPos == "bl" || cfg.hudPos == "br" -> (fullH - hudHeightPx - padPx).roundToInt()
            else -> (padPx + with(density) { 36.dp.roundToPx() })
        }.coerceIn(padPx, (fullH - hudHeightPx - padPx).roundToInt().coerceAtLeast(padPx))

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = OpenNowPalette.PanelOverVideo,
            border = BorderStroke(if (spike) 1.5.dp else 0.8.dp, borderColor),
            modifier = Modifier
                .offset { IntOffset(targetX, targetY) }
                .width(hudWidthDp)
                .alpha(cfg.hudOpacity.coerceIn(0.4f, 1f))
                .streamTouchPassthrough("nvis-telemetry-hud")
                .clickable { cycleMode() }
                .pointerInput(fullW, fullH) {
                    detectDragGestures(
                        onDragEnd = {
                            val cur = NvisAssistStore.config
                            if (cur.hudPos == "custom") {
                                val cx = cur.hudCustomX
                                val cy = cur.hudCustomY
                                val nearLeft = cx < 20f
                                val nearRight = cx > 62f
                                val nearTop = cy < 25f
                                val nearBottom = cy > 65f
                                if ((nearLeft || nearRight) && (nearTop || nearBottom)) {
                                    val corner = (if (nearTop) "t" else "b") + (if (nearLeft) "l" else "r")
                                    NvisAssistStore.update(context) { it.copy(hudPos = corner, hudCustomX = -1f, hudCustomY = -1f) }
                                }
                            }
                        },
                    ) { change, dragAmount ->
                        change.consume()
                        NvisAssistStore.update(context) { cur ->
                            val curX = if (cur.hudCustomX >= 0f) cur.hudCustomX else (targetX / fullW * 100f)
                            val curY = if (cur.hudCustomY >= 0f) cur.hudCustomY else (targetY / fullH * 100f)
                            cur.copy(
                                hudPos = "custom",
                                hudCustomX = (curX + dragAmount.x / fullW * 100f).coerceIn(1f, 88f),
                                hudCustomY = (curY + dragAmount.y / fullH * 100f).coerceIn(2f, 86f),
                            )
                        }
                    }
                },
        ) {
            // Read tick so Compose re-draws only this leaf surface at 1Hz
            if (version >= 0) {
                val fps = NvisTelemetryBuffer.latestFps
                val ping = NvisTelemetryBuffer.latestPing
                val jitter = NvisTelemetryBuffer.latestJitter
                when (detail) {
                    "mini" -> {
                        Row(
                            Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                "${fps}fps",
                                color = if (fps in 1..25) OpenNowPalette.StatusPoor else OpenNowPalette.AccentDefault,
                                fontSize = 10.5.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                "${ping}ms",
                                color = if (ping > 110) OpenNowPalette.StatusFair else OpenNowPalette.TextPrimary,
                                fontSize = 10.5.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                String.format(Locale.US, "%.0f", jitter),
                                color = if (jitter > 25.0) OpenNowPalette.StatusFair else OpenNowPalette.TextMuted,
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                            )
                        }
                    }
                    else -> {
                        Column(
                            Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                NvisSparklineCell(
                                    label = "FPS",
                                    value = "$fps",
                                    samples = NvisTelemetryBuffer.fpsSamples,
                                    maxVal = 120f,
                                    color = if (fps in 1..25) OpenNowPalette.StatusPoor else OpenNowPalette.AccentDefault,
                                    modifier = Modifier.weight(1f),
                                )
                                NvisSparklineCell(
                                    label = "PING",
                                    value = "${ping}",
                                    samples = NvisTelemetryBuffer.pingSamples,
                                    maxVal = 180f,
                                    color = if (ping > 110) OpenNowPalette.StatusFair else Color(0xFF32D7FF),
                                    modifier = Modifier.weight(1f),
                                )
                                NvisSparklineCell(
                                    label = "LAG",
                                    value = String.format(Locale.US, "%.0f", jitter),
                                    samples = NvisTelemetryBuffer.lagSamples,
                                    maxVal = 60f,
                                    color = if (jitter > 25.0) OpenNowPalette.StatusFair else Color(0xFFBF5AF2),
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            if (detail == "full") {
                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        String.format(Locale.US, "%.1f Mbps", NvisTelemetryBuffer.latestBitrateKbps / 1000.0),
                                        color = OpenNowPalette.TextMuted,
                                        fontSize = 9.sp,
                                        fontFamily = FontFamily.Monospace,
                                    )
                                    Text(
                                        String.format(Locale.US, "L:%.1f%%", NvisTelemetryBuffer.latestLossPct),
                                        color = if (NvisTelemetryBuffer.latestLossPct > 2.0) OpenNowPalette.StatusFair else OpenNowPalette.TextMuted,
                                        fontSize = 9.sp,
                                        fontFamily = FontFamily.Monospace,
                                    )
                                    Text(
                                        String.format(Locale.US, "D:%.1fms", NvisTelemetryBuffer.latestDecodeMs),
                                        color = OpenNowPalette.TextMuted,
                                        fontSize = 9.sp,
                                        fontFamily = FontFamily.Monospace,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NvisSparklineCell(
    label: String,
    value: String,
    samples: FloatArray,
    maxVal: Float,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .background(Color.White.copy(alpha = 0.04f), RoundedCornerShape(6.dp))
            .padding(horizontal = 4.dp, vertical = 3.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = OpenNowPalette.TextMuted, fontSize = 7.5.sp, fontWeight = FontWeight.Bold)
            Text(value, color = color, fontSize = 8.5.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
        }
        Canvas(Modifier.fillMaxWidth().height(26.dp)) {
            val w = size.width
            val h = size.height
            val n = samples.size
            if (n < 2) return@Canvas
            val safeMax = maxVal.coerceAtLeast(1f)
            val path = Path()
            for (i in 0 until n) {
                val x = w * i / (n - 1).toFloat()
                val y = h - (samples[i].coerceIn(0f, safeMax) / safeMax) * (h - 2f) - 1f
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(path, color = color, style = Stroke(width = 1.6f * density))
            val lastY = h - (samples[n - 1].coerceIn(0f, safeMax) / safeMax) * (h - 2f) - 1f
            drawCircle(color = color, radius = 2f * density, center = Offset(w, lastY))
        }
    }
}

package com.opencloudgaming.opennow

import android.content.Context
import android.os.SystemClock
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.opencloudgaming.opennow.ui.theme.OpenNowPalette
import java.util.Locale
import kotlin.math.hypot
import kotlin.math.roundToInt

@Composable
internal fun NvisMacroLayoutStudioOverlay(
    context: Context,
    fullW: Float,
    fullH: Float,
    onDone: () -> Unit,
) {
    val cfg = NvisAssistStore.config
    val density = LocalDensity.current
    fun tr(en: String, vi: String, zh: String = en) = NvisAssistStore.tr(en, vi, zh)

    var activeMacroId by remember { mutableStateOf(cfg.macros.firstOrNull()?.id) }
    val activeMacro = cfg.macros.firstOrNull { it.id == activeMacroId } ?: cfg.macros.firstOrNull()
    var selectedStepIdx by remember { mutableStateOf<Int?>(null) }
    var buttonSelected by remember { mutableStateOf(false) }
    var showGrid by remember { mutableStateOf(false) }
    var recordingMode by remember { mutableStateOf(false) }
    var rawFrames by remember { mutableStateOf<List<NvisRawEvFrame>>(emptyList()) }
    var rawRecStartMs by remember { mutableLongStateOf(0L) }
    var recCountdown by remember { mutableIntStateOf(0) }
    var recordedCount by remember { mutableIntStateOf(0) }
    var lastRecordedUpMs by remember { mutableLongStateOf(0L) }
    var dragReadout by remember { mutableStateOf<String?>(null) }
    var macroMenuOpen by remember { mutableStateOf(false) }
    var addStepMenuOpen by remember { mutableStateOf(false) }
    var presetMenuOpen by remember { mutableStateOf(false) }

    fun mutateActive(pushUndo: Boolean = false, fn: (NvisMacro) -> NvisMacro) {
        val target = activeMacro ?: return
        if (pushUndo) NvisMacroHistory.push(cfg.macros)
        NvisAssistStore.update(context) { cur ->
            cur.copy(macros = cur.macros.map { if (it.id == target.id) fn(it) else it })
        }
    }

    val safeStepIdx = selectedStepIdx?.takeIf { activeMacro != null && it in activeMacro.steps.indices }
    val activeColor = activeMacro?.let { Color(0xFF000000L or (it.btnColorHex and 0xFFFFFFL)) } ?: OpenNowPalette.AccentDefault
    val liveRunningStep = activeMacro?.let { NvisMacroEngine.runningStepIndex[it.id] }
    val isTesting = activeMacro?.let { NvisMacroEngine.isRunning(it.id) } == true
    val studioFocusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        runCatching { studioFocusRequester.requestFocus() }
    }
    LaunchedEffect(recCountdown) {
        if (recCountdown > 0) {
            kotlinx.coroutines.delay(1000L)
            recCountdown -= 1
            if (recCountdown == 0) {
                rawFrames = emptyList()
                rawRecStartMs = SystemClock.uptimeMillis()
                recordedCount = 0
                lastRecordedUpMs = 0L
                recordingMode = true
            }
        }
    }

    fun nudgeSelected(dx: Float, dy: Float) {
        val m = activeMacro ?: return
        if (buttonSelected || (safeStepIdx == null && m.steps.isEmpty())) {
            mutateActive { cur ->
                val nx = (cur.btnX + dx).coerceIn(3f, 95f)
                val ny = (cur.btnY + dy).coerceIn(6f, 92f)
                dragReadout = "BTN  X:${nx.toInt()}%  Y:${ny.toInt()}%"
                cur.copy(btnX = nx, btnY = ny)
            }
        } else {
            val idx = safeStepIdx ?: 0.also { selectedStepIdx = 0 }
            mutateActive { cur ->
                cur.copy(steps = cur.steps.mapIndexed { i, st ->
                    if (i != idx) st else {
                        val nx = (st.x + dx).coerceIn(1.5, 98.5)
                        val ny = (st.y + dy).coerceIn(3.0, 97.0)
                        dragReadout = "S${idx + 1}  X:${nx.toInt()}%  Y:${ny.toInt()}%"
                        st.copy(x = nx, y = ny)
                    }
                })
            }
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = if (recordingMode) 0.14f else 0.30f))
            .focusRequester(studioFocusRequester)
            .focusable()
            .onPreviewKeyEvent { ev ->
                if (ev.type != KeyEventType.KeyDown || activeMacro == null) return@onPreviewKeyEvent false
                when (ev.key) {
                    Key.DirectionLeft -> { nudgeSelected(-1.5f, 0f); true }
                    Key.DirectionRight -> { nudgeSelected(1.5f, 0f); true }
                    Key.DirectionUp -> { nudgeSelected(0f, -1.5f); true }
                    Key.DirectionDown -> { nudgeSelected(0f, 1.5f); true }
                    Key.ButtonL1 -> {
                        val i = cfg.macros.indexOfFirst { it.id == activeMacro.id }.coerceAtLeast(0)
                        activeMacroId = cfg.macros[(i + cfg.macros.size - 1) % cfg.macros.size].id
                        selectedStepIdx = null; buttonSelected = false; dragReadout = null; true
                    }
                    Key.ButtonR1 -> {
                        val i = cfg.macros.indexOfFirst { it.id == activeMacro.id }.coerceAtLeast(0)
                        activeMacroId = cfg.macros[(i + 1) % cfg.macros.size].id
                        selectedStepIdx = null; buttonSelected = false; dragReadout = null; true
                    }
                    Key.ButtonX -> {
                        if (buttonSelected) {
                            buttonSelected = false
                            selectedStepIdx = if (activeMacro.steps.isNotEmpty()) 0 else null
                        } else if (safeStepIdx == null || safeStepIdx >= activeMacro.steps.lastIndex) {
                            selectedStepIdx = null
                            buttonSelected = true
                        } else {
                            selectedStepIdx = safeStepIdx + 1
                        }
                        dragReadout = null
                        true
                    }
                    Key.ButtonY -> {
                        val newStep = defaultStepForType(NvisStepType.Tap)
                        mutateActive(pushUndo = true) { m -> m.copy(steps = m.steps + newStep) }
                        selectedStepIdx = activeMacro.steps.size
                        buttonSelected = false
                        true
                    }
                    Key.ButtonStart -> {
                        if (isTesting) NvisMacroEngine.stop(activeMacro.id)
                        else NvisMacroEngine.runOnce(activeMacro, cfg.macroHumanCadence)
                        true
                    }
                    Key.ButtonB, Key.Back, Key.Escape -> {
                        if (safeStepIdx != null || buttonSelected) {
                            selectedStepIdx = null; buttonSelected = false; dragReadout = null
                        } else {
                            recordingMode = false; onDone()
                        }
                        true
                    }
                    else -> false
                }
            },
    ) {
        // 1. Guide grid + Connector lines + Swipe arrows + Circle rings (drawn behind handles)
        Canvas(Modifier.fillMaxSize()) {
            if (showGrid || dragReadout != null) {
                val gCol = Color.White.copy(alpha = 0.16f)
                val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 10f))
                for (f in listOf(0.25f, 0.5f, 0.75f)) {
                    drawLine(gCol, Offset(size.width * f, 0f), Offset(size.width * f, size.height), strokeWidth = 1f, pathEffect = dash)
                    drawLine(gCol, Offset(0f, size.height * f), Offset(size.width, size.height * f), strokeWidth = 1f, pathEffect = dash)
                }
            }
            if (activeMacro != null) {
                // Button -> Step 1 link line
                val firstSpatial = activeMacro.steps.firstOrNull { it.t != NvisStepType.Wait && it.t != NvisStepType.Repeat }
                if (firstSpatial != null) {
                    val bPt = Offset(activeMacro.btnX / 100f * size.width, activeMacro.btnY / 100f * size.height)
                    val sPt = Offset(firstSpatial.x.toFloat() / 100f * size.width, firstSpatial.y.toFloat() / 100f * size.height)
                    drawLine(
                        color = activeColor.copy(alpha = 0.45f),
                        start = bPt,
                        end = sPt,
                        strokeWidth = 2f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f)),
                    )
                }
                // Step visual paths
                activeMacro.steps.forEachIndexed { idx, step ->
                    val isSel = safeStepIdx == idx
                    val isLive = liveRunningStep == idx
                    when (step.t) {
                        NvisStepType.Swipe, NvisStepType.Elastic, NvisStepType.Multi -> {
                            val p1 = Offset(step.x.toFloat() / 100f * size.width, step.y.toFloat() / 100f * size.height)
                            val p2 = Offset(step.x2.toFloat() / 100f * size.width, step.y2.toFloat() / 100f * size.height)
                            val lineColor = when {
                                isLive -> OpenNowPalette.AccentDefault
                                step.t == NvisStepType.Multi -> Color(0xFFBF5AF2)
                                isSel -> Color(0xFFFFB020)
                                else -> Color(0xFF32D7FF).copy(alpha = 0.85f)
                            }
                            drawLine(
                                color = lineColor,
                                start = p1,
                                end = p2,
                                strokeWidth = if (isSel || isLive) 4.5f else 3f,
                                pathEffect = if (step.t == NvisStepType.Multi) PathEffect.dashPathEffect(floatArrayOf(10f, 8f)) else null,
                            )
                            if (step.t != NvisStepType.Multi) {
                                val dx = p2.x - p1.x
                                val dy = p2.y - p1.y
                                val len = hypot(dx, dy)
                                if (len > 24f) {
                                    val ux = dx / len
                                    val uy = dy / len
                                    val head = 16f
                                    val back = Offset(p2.x - ux * head, p2.y - uy * head)
                                    val perp = Offset(-uy * head * 0.55f, ux * head * 0.55f)
                                    drawLine(lineColor, p2, back + perp, strokeWidth = 3.5f)
                                    drawLine(lineColor, p2, back - perp, strokeWidth = 3.5f)
                                }
                            }
                        }
                        NvisStepType.Circle -> {
                            val center = Offset(step.x.toFloat() / 100f * size.width, step.y.toFloat() / 100f * size.height)
                            val radiusPx = (step.rad.toFloat() / 100f * size.width).coerceAtLeast(18f)
                            drawCircle(
                                color = if (isLive || isSel) OpenNowPalette.AccentDefault else Color(0xFF32D7FF).copy(alpha = 0.8f),
                                radius = radiusPx,
                                center = center,
                                style = Stroke(width = if (isSel) 3.5f else 2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))),
                            )
                        }
                        NvisStepType.Burst -> {
                            if (step.spread > 0.2) {
                                val center = Offset(step.x.toFloat() / 100f * size.width, step.y.toFloat() / 100f * size.height)
                                val r = (step.spread.toFloat() / 100f * size.width).coerceAtLeast(16f)
                                drawCircle(
                                    color = (if (isLive) OpenNowPalette.AccentDefault else Color(0xFFFFB020)).copy(alpha = 0.45f),
                                    radius = r,
                                    center = center,
                                    style = Stroke(width = 1.8f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))),
                                )
                            }
                        }
                        else -> Unit
                    }
                }
            }
        }

        // 2. Live 1:1 Active-Hold Touch Recorder full-screen capture surface
        if (recCountdown > 0) {
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.25f)), contentAlignment = Alignment.Center) {
                Surface(shape = CircleShape, color = Color(0xCC0A0E14), border = BorderStroke(2.dp, OpenNowPalette.AccentDefault)) {
                    Text("$recCountdown", color = OpenNowPalette.AccentDefault, fontSize = 42.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 28.dp, vertical = 14.dp))
                }
            }
        }
        if (recordingMode && activeMacro != null) {
            Box(
                Modifier
                    .fillMaxSize()
                    .streamTouchPassthrough("nvis-macro-recorder")
                    .pointerInput(activeMacro.id, fullW, fullH) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val downPos = down.position
                            val downMs = SystemClock.uptimeMillis()
                            if (rawRecStartMs == 0L) rawRecStartMs = downMs
                            var lastPos = downPos
                            var maxDist = 0f
                            val startX = (downPos.x / fullW * 100.0).coerceIn(1.0, 99.0)
                            val startY = (downPos.y / fullH * 100.0).coerceIn(2.0, 98.0)
                            val localFrames = ArrayList<NvisRawEvFrame>(16)
                            localFrames.add(NvisRawEvFrame(t = (downMs - rawRecStartMs).toInt().coerceAtLeast(0), x = startX, y = startY, d = 0, p = 0))
                            var lastMoveMs = downMs
                            while (true) {
                                val ev = awaitPointerEvent()
                                val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                                lastPos = ch.position
                                val nowEv = SystemClock.uptimeMillis()
                                val d = (lastPos - downPos).getDistance()
                                if (d > maxDist) maxDist = d
                                if (!ch.pressed) {
                                    ch.consume()
                                    val ux = (lastPos.x / fullW * 100.0).coerceIn(1.0, 99.0)
                                    val uy = (lastPos.y / fullH * 100.0).coerceIn(2.0, 98.0)
                                    localFrames.add(NvisRawEvFrame(t = (nowEv - rawRecStartMs).toInt().coerceAtLeast(0), x = ux, y = uy, d = (nowEv - downMs).toInt(), p = 2))
                                    break
                                }
                                if (nowEv - lastMoveMs >= 28L) {
                                    val mx = (lastPos.x / fullW * 100.0).coerceIn(1.0, 99.0)
                                    val my = (lastPos.y / fullH * 100.0).coerceIn(2.0, 98.0)
                                    localFrames.add(NvisRawEvFrame(t = (nowEv - rawRecStartMs).toInt().coerceAtLeast(0), x = mx, y = my, d = (nowEv - downMs).toInt(), p = 1))
                                    lastMoveMs = nowEv
                                }
                                ch.consume()
                            }
                            if (rawFrames.size < NVIS_MAX_RAW_EV_FRAMES) {
                                rawFrames = (rawFrames + localFrames).take(NVIS_MAX_RAW_EV_FRAMES)
                            }
                            val upMs = SystemClock.uptimeMillis()
                            val durMs = (upMs - downMs).coerceIn(18L, 3500L).toDouble()
                            val x1 = startX
                            val y1 = startY
                            val x2 = (lastPos.x / fullW * 100.0).coerceIn(1.0, 99.0)
                            val y2 = (lastPos.y / fullH * 100.0).coerceIn(2.0, 98.0)
                            val distPct = hypot(x2 - x1, y2 - y1)
                            val gapMs = if (lastRecordedUpMs > 0L) (downMs - lastRecordedUpMs).coerceIn(0L, 3000L).toDouble() else 0.0
                            lastRecordedUpMs = upMs

                            val newStep = when {
                                distPct >= 4.0 -> NvisMacroStep(t = NvisStepType.Swipe, x = x1, y = y1, x2 = x2, y2 = y2, dur = durMs.coerceAtLeast(80.0), wait = 40.0)
                                durMs >= 180.0 -> NvisMacroStep(t = NvisStepType.Hold, x = x1, y = y1, dur = durMs, wait = 40.0)
                                else -> NvisMacroStep(t = NvisStepType.Tap, x = x1, y = y1, hold = durMs.coerceIn(18.0, 120.0), wait = 40.0)
                            }
                            mutateActive(pushUndo = true) { m ->
                                val updated = m.steps.toMutableList()
                                if (updated.isNotEmpty() && gapMs >= 120.0) {
                                    val last = updated.last()
                                    updated[updated.lastIndex] = last.copy(wait = gapMs)
                                }
                                updated.add(newStep)
                                m.copy(steps = updated, rawEv = rawFrames, rawDurMs = (upMs - rawRecStartMs).toInt().coerceAtLeast(0))
                            }
                            recordedCount += 1
                            dragReadout = "${newStep.t.shortLabel} · ${rawFrames.size}f (${x1.toInt()}%, ${y1.toInt()}%)"
                        }
                    },
            )
            Surface(
                shape = CircleShape,
                color = Color(0xFFB71C1C).copy(alpha = 0.92f),
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 22.dp),
            ) {
                Text(
                    tr(
                        "1:1 Rec ($recordedCount · ${rawFrames.size}f) — Tap, Hold or Swipe",
                        "Ghi 1:1 ($recordedCount · ${rawFrames.size}f) — Chạm, Giữ hoặc Vuốt",
                        "1:1 录制 ($recordedCount · ${rawFrames.size}f) — 点击/长按/滑动",
                    ),
                    color = Color.White,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                )
            }
        }

        // 3. Active Macro Draggable Trigger Button & Interactive Step Handles
        if (!recordingMode && activeMacro != null) {
            val sizeDp = activeMacro.btnSizeDp.coerceIn(36f, 76f).dp
            val btnW = if (activeMacro.btnShape == "pill") sizeDp * 1.45f else sizeDp
            val btnShape = when (activeMacro.btnShape) {
                "rounded" -> RoundedCornerShape(12.dp)
                "pill" -> RoundedCornerShape(50)
                else -> CircleShape
            }
            val halfWPx = with(density) { (btnW / 2f).roundToPx() }
            val halfHPx = with(density) { (sizeDp / 2f).roundToPx() }
            val bx = (activeMacro.btnX / 100f * fullW).roundToInt()
            val by = (activeMacro.btnY / 100f * fullH).roundToInt()
            Surface(
                shape = btnShape,
                color = OpenNowPalette.PanelOverVideo,
                border = BorderStroke(if (buttonSelected) 2.5.dp else 1.8.dp, activeColor),
                modifier = Modifier
                    .offset {
                        IntOffset(
                            (bx - halfWPx).coerceIn(8, (fullW - halfWPx * 2f).roundToInt().coerceAtLeast(8)),
                            (by - halfHPx).coerceIn(12, (fullH - halfHPx * 2f).roundToInt().coerceAtLeast(12)),
                        )
                    }
                    .width(btnW)
                    .height(sizeDp)
                    .streamTouchPassthrough("nvis-edit-btn-${activeMacro.id}")
                    .clickable {
                        buttonSelected = true
                        selectedStepIdx = null
                    }
                    .pointerInput(activeMacro.id, fullW, fullH) {
                        detectDragGestures(
                            onDragStart = {
                                NvisMacroHistory.push(cfg.macros)
                                buttonSelected = true
                                selectedStepIdx = null
                            },
                            onDragEnd = {
                                dragReadout = null
                                if (cfg.btnEdgeSnap) {
                                    mutateActive { m -> m.copy(btnX = if (m.btnX < 50f) 6f else 92f) }
                                }
                            },
                            onDragCancel = { dragReadout = null },
                        ) { change, dragAmount ->
                            change.consume()
                            mutateActive { m ->
                                val nx = (m.btnX + dragAmount.x / fullW * 100f).coerceIn(3f, 95f)
                                val ny = (m.btnY + dragAmount.y / fullH * 100f).coerceIn(6f, 92f)
                                dragReadout = "BTN  X:${nx.toInt()}%  Y:${ny.toInt()}%"
                                m.copy(btnX = nx, btnY = ny)
                            }
                        }
                    },
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                    Text(
                        activeMacro.name.take(if (activeMacro.btnShape == "pill") 8 else 5),
                        color = activeColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
            }

            // Step Handles
            val handleHalf = with(density) { 14.dp.roundToPx() }
            val resizeHalf = with(density) { 11.dp.roundToPx() }
            activeMacro.steps.forEachIndexed { sIdx, step ->
                val isSel = safeStepIdx == sIdx
                val isLive = liveRunningStep == sIdx
                if (step.t == NvisStepType.Area || step.t == NvisStepType.Choice) {
                    val leftPx = (step.x.toFloat() / 100f * fullW).roundToInt()
                    val topPx = (step.y.toFloat() / 100f * fullH).roundToInt()
                    val wPx = (step.w.toFloat() / 100f * fullW).roundToInt().coerceAtLeast(with(density) { 46.dp.roundToPx() })
                    val hPx = (step.h.toFloat() / 100f * fullH).roundToInt().coerceAtLeast(with(density) { 36.dp.roundToPx() })
                    val boxW = with(density) { wPx.toDp() }
                    val boxH = with(density) { hPx.toDp() }
                    val tint = if (isLive || isSel) OpenNowPalette.AccentDefault else Color(0xFF32D7FF)
                    Box(
                        Modifier
                            .offset { IntOffset(leftPx.coerceIn(4, (fullW - wPx).roundToInt().coerceAtLeast(4)), topPx.coerceIn(4, (fullH - hPx).roundToInt().coerceAtLeast(4))) }
                            .width(boxW)
                            .height(boxH)
                            .clip(RoundedCornerShape(8.dp))
                            .background(tint.copy(alpha = 0.16f))
                            .border(BorderStroke(if (isSel || isLive) 2.dp else 1.3.dp, tint), RoundedCornerShape(8.dp))
                            .streamTouchPassthrough("nvis-edit-box-$sIdx")
                            .clickable {
                                selectedStepIdx = sIdx
                                buttonSelected = false
                            }
                            .pointerInput(activeMacro.id, sIdx, fullW, fullH) {
                                detectDragGestures(
                                    onDragStart = {
                                        NvisMacroHistory.push(cfg.macros)
                                        selectedStepIdx = sIdx
                                        buttonSelected = false
                                    },
                                    onDragEnd = { dragReadout = null },
                                    onDragCancel = { dragReadout = null },
                                ) { change, dragAmount ->
                                    change.consume()
                                    mutateActive { m ->
                                        m.copy(steps = m.steps.mapIndexed { idx, st ->
                                            if (idx != sIdx) st
                                            else {
                                                val nx = (st.x + dragAmount.x / fullW * 100.0).coerceIn(1.0, (98.0 - st.w).coerceAtLeast(1.0))
                                                val ny = (st.y + dragAmount.y / fullH * 100.0).coerceIn(2.0, (98.0 - st.h).coerceAtLeast(2.0))
                                                dragReadout = "S${sIdx + 1}  X:${nx.toInt()}%  Y:${ny.toInt()}%"
                                                st.copy(x = nx, y = ny)
                                            }
                                        })
                                    }
                                }
                            },
                    ) {
                        if (step.t == NvisStepType.Choice) {
                            Column(Modifier.fillMaxSize().padding(3.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                val opts = step.opts.coerceIn(2, 8)
                                for (i in 0 until opts) {
                                    Box(
                                        Modifier.weight(1f).fillMaxSize()
                                            .border(0.8.dp, tint.copy(alpha = 0.7f), RoundedCornerShape(4.dp)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text("${i + 1}", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        } else {
                            Column(Modifier.fillMaxSize().padding(2.dp)) {
                                val rows = step.rows.coerceIn(1, 6)
                                val cols = step.cols.coerceIn(1, 6)
                                for (r in 0 until rows) {
                                    Row(Modifier.weight(1f).fillMaxSize()) {
                                        for (c in 0 until cols) {
                                            Box(Modifier.weight(1f).fillMaxSize().border(0.6.dp, tint.copy(alpha = 0.5f)))
                                        }
                                    }
                                }
                            }
                        }
                        Surface(shape = CircleShape, color = tint, modifier = Modifier.align(Alignment.TopStart).padding(2.dp).size(18.dp)) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("${sIdx + 1}", color = Color(0xFF07090D), fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    // Bottom-right Resize Handle
                    Surface(
                        shape = CircleShape,
                        color = tint,
                        border = BorderStroke(1.5.dp, Color.White),
                        modifier = Modifier
                            .offset { IntOffset((leftPx + wPx - resizeHalf).coerceIn(8, (fullW.roundToInt() - 24).coerceAtLeast(8)), (topPx + hPx - resizeHalf).coerceIn(8, (fullH.roundToInt() - 24).coerceAtLeast(8))) }
                            .size(22.dp)
                            .streamTouchPassthrough("nvis-resize-$sIdx")
                            .pointerInput(activeMacro.id, sIdx, fullW, fullH) {
                                detectDragGestures(
                                    onDragStart = {
                                        NvisMacroHistory.push(cfg.macros)
                                        selectedStepIdx = sIdx
                                        buttonSelected = false
                                    },
                                    onDragEnd = { dragReadout = null },
                                    onDragCancel = { dragReadout = null },
                                ) { change, dragAmount ->
                                    change.consume()
                                    mutateActive { m ->
                                        m.copy(steps = m.steps.mapIndexed { idx, st ->
                                            if (idx != sIdx) st
                                            else {
                                                val nw = (st.w + dragAmount.x / fullW * 100.0).coerceIn(6.0, 85.0)
                                                val nh = (st.h + dragAmount.y / fullH * 100.0).coerceIn(6.0, 85.0)
                                                dragReadout = "S${sIdx + 1}  W:${nw.toInt()}%  H:${nh.toInt()}%"
                                                st.copy(w = nw, h = nh)
                                            }
                                        })
                                    }
                                }
                            },
                    ) {}
                } else if (step.t != NvisStepType.Wait && step.t != NvisStepType.Repeat) {
                    val sx = (step.x.toFloat() / 100f * fullW).roundToInt()
                    val sy = (step.y.toFloat() / 100f * fullH).roundToInt()
                    val bg = when {
                        isLive || isSel -> OpenNowPalette.AccentDefault
                        step.t == NvisStepType.Hold -> Color(0xFFFFB020)
                        step.t == NvisStepType.Multi -> Color(0xFFBF5AF2)
                        else -> Color(0xFF1E90FF)
                    }
                    Surface(
                        shape = CircleShape,
                        color = bg.copy(alpha = 0.92f),
                        border = BorderStroke(if (isSel || isLive) 2.5.dp else 1.5.dp, Color.White),
                        modifier = Modifier
                            .offset { IntOffset((sx - handleHalf).coerceIn(4, (fullW - handleHalf * 2f).roundToInt().coerceAtLeast(4)), (sy - handleHalf).coerceIn(4, (fullH - handleHalf * 2f).roundToInt().coerceAtLeast(4))) }
                            .size(28.dp)
                            .streamTouchPassthrough("nvis-edit-step-$sIdx")
                            .clickable {
                                selectedStepIdx = sIdx
                                buttonSelected = false
                            }
                            .pointerInput(activeMacro.id, sIdx, fullW, fullH) {
                                detectDragGestures(
                                    onDragStart = {
                                        NvisMacroHistory.push(cfg.macros)
                                        selectedStepIdx = sIdx
                                        buttonSelected = false
                                    },
                                    onDragEnd = { dragReadout = null },
                                    onDragCancel = { dragReadout = null },
                                ) { change, dragAmount ->
                                    change.consume()
                                    mutateActive { m ->
                                        m.copy(steps = m.steps.mapIndexed { idx, st ->
                                            if (idx != sIdx) st
                                            else {
                                                val nx = (st.x + dragAmount.x / fullW * 100.0).coerceIn(1.5, 98.5)
                                                val ny = (st.y + dragAmount.y / fullH * 100.0).coerceIn(3.0, 97.0)
                                                dragReadout = "S${sIdx + 1}  X:${nx.toInt()}%  Y:${ny.toInt()}%"
                                                st.copy(x = nx, y = ny)
                                            }
                                        })
                                    }
                                }
                            },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("${sIdx + 1}", color = if (isSel || isLive) Color(0xFF07090D) else Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    // Secondary endpoint handle for Swipe / Elastic / Multi
                    if (step.t == NvisStepType.Swipe || step.t == NvisStepType.Elastic || step.t == NvisStepType.Multi) {
                        val ex = (step.x2.toFloat() / 100f * fullW).roundToInt()
                        val ey = (step.y2.toFloat() / 100f * fullH).roundToInt()
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFFFF7A18),
                            border = BorderStroke(1.5.dp, Color.White),
                            modifier = Modifier
                                .offset { IntOffset((ex - handleHalf).coerceIn(4, (fullW - handleHalf * 2f).roundToInt().coerceAtLeast(4)), (ey - handleHalf).coerceIn(4, (fullH - handleHalf * 2f).roundToInt().coerceAtLeast(4))) }
                                .size(26.dp)
                                .streamTouchPassthrough("nvis-edit-end-$sIdx")
                                .pointerInput(activeMacro.id, sIdx, fullW, fullH) {
                                    detectDragGestures(
                                        onDragStart = {
                                            NvisMacroHistory.push(cfg.macros)
                                            selectedStepIdx = sIdx
                                            buttonSelected = false
                                        },
                                        onDragEnd = { dragReadout = null },
                                        onDragCancel = { dragReadout = null },
                                    ) { change, dragAmount ->
                                        change.consume()
                                        mutateActive { m ->
                                            m.copy(steps = m.steps.mapIndexed { idx, st ->
                                                if (idx != sIdx) st
                                                else {
                                                    val nx = (st.x2 + dragAmount.x / fullW * 100.0).coerceIn(1.5, 98.5)
                                                    val ny = (st.y2 + dragAmount.y / fullH * 100.0).coerceIn(3.0, 97.0)
                                                    dragReadout = "S${sIdx + 1}B  X2:${nx.toInt()}%  Y2:${ny.toInt()}%"
                                                    st.copy(x2 = nx, y2 = ny)
                                                }
                                            })
                                        }
                                    }
                                },
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("${sIdx + 1}B", color = Color.White, fontSize = 8.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    // Radius drag handle for Circle
                    if (step.t == NvisStepType.Circle) {
                        val rx = ((step.x + step.rad).toFloat() / 100f * fullW).roundToInt()
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFF32D7FF),
                            border = BorderStroke(1.5.dp, Color.White),
                            modifier = Modifier
                                .offset { IntOffset((rx - resizeHalf).coerceIn(8, (fullW.roundToInt() - 24).coerceAtLeast(8)), (sy - resizeHalf).coerceIn(8, (fullH.roundToInt() - 24).coerceAtLeast(8))) }
                                .size(22.dp)
                                .streamTouchPassthrough("nvis-rad-$sIdx")
                                .pointerInput(activeMacro.id, sIdx, fullW) {
                                    detectDragGestures(
                                        onDragStart = {
                                            NvisMacroHistory.push(cfg.macros)
                                            selectedStepIdx = sIdx
                                            buttonSelected = false
                                        },
                                        onDragEnd = { dragReadout = null },
                                        onDragCancel = { dragReadout = null },
                                    ) { change, dragAmount ->
                                        change.consume()
                                        mutateActive { m ->
                                            m.copy(steps = m.steps.mapIndexed { idx, st ->
                                                if (idx != sIdx) st
                                                else {
                                                    val nr = (st.rad + dragAmount.x / fullW * 100.0).coerceIn(2.0, 32.0)
                                                    dragReadout = "S${sIdx + 1}  R:${nr.toInt()}%"
                                                    st.copy(rad = nr)
                                                }
                                            })
                                        }
                                    }
                                },
                        ) {}
                    }
                }
            }
        }

        // 4. Top Floating Studio Toolbar
        Column(
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 12.dp, start = 10.dp, end = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = OpenNowPalette.PanelOverVideo,
                border = BorderStroke(1.dp, OpenNowPalette.PanelHairline),
                modifier = Modifier.streamTouchPassthrough("nvis-edit-toolbar"),
            ) {
                Row(
                    Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    // Macro Selector Dropdown
                    Box {
                        Surface(
                            onClick = { macroMenuOpen = true },
                            shape = CircleShape,
                            color = OpenNowPalette.PanelRowRest,
                        ) {
                            Row(Modifier.padding(horizontal = 9.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Box(Modifier.size(8.dp).clip(CircleShape).background(activeColor))
                                Text(
                                    activeMacro?.let { "${it.name} (${it.steps.size})" } ?: tr("Macro", "Macro", "宏"),
                                    color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1,
                                )
                                Icon(Icons.Rounded.ArrowDropDown, null, tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(15.dp))
                            }
                        }
                        DropdownMenu(expanded = macroMenuOpen, onDismissRequest = { macroMenuOpen = false }, containerColor = OpenNowPalette.PanelOverVideo) {
                            cfg.macros.forEach { m ->
                                DropdownMenuItem(
                                    text = { Text("${m.name} (${m.steps.size})${if (!m.on) " · off" else ""}", color = if (m.id == activeMacro?.id) OpenNowPalette.AccentDefault else Color.White, fontSize = 12.sp) },
                                    onClick = {
                                        activeMacroId = m.id
                                        selectedStepIdx = null
                                        buttonSelected = false
                                        macroMenuOpen = false
                                    },
                                )
                            }
                            HorizontalDivider(color = OpenNowPalette.PanelHairline, thickness = 0.5.dp)
                            DropdownMenuItem(
                                text = { Text(tr("+ New Macro", "+ Thêm Macro", "+ 新建宏"), color = OpenNowPalette.AccentDefault, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) },
                                onClick = {
                                    macroMenuOpen = false
                                    activeMacroId = NvisAssistStore.addMacro(context)
                                    selectedStepIdx = 0
                                },
                            )
                            if (activeMacro != null) {
                                DropdownMenuItem(
                                    text = { Text(tr("Duplicate Macro", "Nhân bản Macro", "复制宏"), color = Color.White, fontSize = 12.sp) },
                                    onClick = {
                                        macroMenuOpen = false
                                        activeMacroId = NvisAssistStore.duplicateMacro(context, activeMacro.id)
                                    },
                                )
                                if (cfg.macros.size > 1) {
                                    DropdownMenuItem(
                                        text = { Text(tr("Delete Macro", "Xóa Macro", "删除宏"), color = Color(0xFFFF6B72), fontSize = 12.sp) },
                                        onClick = {
                                            macroMenuOpen = false
                                            NvisAssistStore.deleteMacro(context, activeMacro.id)
                                            activeMacroId = NvisAssistStore.config.macros.firstOrNull()?.id
                                            selectedStepIdx = null
                                        },
                                    )
                                }
                            }
                        }
                    }

                    // Preset Menu
                    Box {
                        NvisStudioPillButton(Icons.Rounded.AutoAwesome, tr("Preset", "Mẫu", "预设"), OpenNowPalette.PanelRowRest, Color.White) {
                            presetMenuOpen = true
                        }
                        DropdownMenu(expanded = presetMenuOpen, onDismissRequest = { presetMenuOpen = false }, containerColor = OpenNowPalette.PanelOverVideo) {
                            NvisMacroPresets.all.forEach { def ->
                                DropdownMenuItem(
                                    text = { Text(NvisMacroPresets.title(def), color = Color.White, fontSize = 12.sp) },
                                    onClick = {
                                        presetMenuOpen = false
                                        activeMacroId = NvisAssistStore.addMacroFromPreset(context, def.id)
                                        selectedStepIdx = null
                                    },
                                )
                            }
                        }
                    }

                    // + Step Menu (all types!)
                    if (activeMacro != null && !recordingMode) {
                        Box {
                            NvisStudioPillButton(Icons.Rounded.Add, tr("Step", "Bước", "步骤"), OpenNowPalette.AccentDefault.copy(alpha = 0.20f), OpenNowPalette.AccentDefault) {
                                addStepMenuOpen = true
                            }
                            DropdownMenu(expanded = addStepMenuOpen, onDismissRequest = { addStepMenuOpen = false }, containerColor = OpenNowPalette.PanelOverVideo) {
                                NvisStepType.entries.forEach { st ->
                                    DropdownMenuItem(
                                        text = { Text(st.shortLabel, color = Color.White, fontSize = 12.sp) },
                                        onClick = {
                                            addStepMenuOpen = false
                                            val newStep = defaultStepForType(st)
                                            mutateActive(pushUndo = true) { m -> m.copy(steps = m.steps + newStep) }
                                            selectedStepIdx = activeMacro.steps.size
                                            buttonSelected = false
                                        },
                                    )
                                }
                            }
                        }
                    }

                    // Live 1:1 Touch Recorder Toggle (supports 3s countdown & saves to nvis_templates.json)
                    if (activeMacro != null) {
                        NvisStudioPillButton(
                            icon = if (recordingMode) Icons.Rounded.Stop else Icons.Rounded.FiberManualRecord,
                            label = if (recordingMode) tr("Save", "Lưu", "保存") else if (recCountdown > 0) "${recCountdown}s" else tr("Rec", "Ghi", "录制"),
                            bg = if (recordingMode) Color(0xFFD32F2F) else Color(0xFFFF453A).copy(alpha = 0.18f),
                            fg = if (recordingMode) Color.White else Color(0xFFFF6B72),
                        ) {
                            if (recordingMode) {
                                recordingMode = false
                                if (rawFrames.isNotEmpty()) {
                                    val tpl = NvisMacroTemplate(
                                        name = "${activeMacro.name} #${NvisAssistStore.templates.size + 1}",
                                        mode = activeMacro.mode,
                                        gameProfile = activeMacro.gameProfile,
                                        btnColorHex = activeMacro.btnColorHex,
                                        durMs = (SystemClock.uptimeMillis() - rawRecStartMs).toInt().coerceAtLeast(0),
                                        steps = activeMacro.steps,
                                        ev = rawFrames,
                                    )
                                    NvisAssistStore.saveTemplate(context, tpl)
                                }
                                rawFrames = emptyList()
                                dragReadout = null
                            } else if (recCountdown == 0) {
                                selectedStepIdx = null
                                buttonSelected = false
                                if (cfg.recCountdown) {
                                    recCountdown = 3
                                } else {
                                    rawFrames = emptyList()
                                    rawRecStartMs = SystemClock.uptimeMillis()
                                    recordedCount = 0
                                    lastRecordedUpMs = 0L
                                    recordingMode = true
                                }
                            } else {
                                recCountdown = 0
                            }
                        }
                    }

                    // Auto-Arrange Buttons
                    if (!recordingMode) {
                        NvisStudioPillButton(Icons.Rounded.Refresh, tr("Tidy", "Sắp", "整理"), OpenNowPalette.PanelRowRest, Color.White) {
                            NvisAssistStore.autoArrangeButtons(context)
                        }
                    }

                    // Test Run
                    if (activeMacro != null && !recordingMode) {
                        NvisStudioPillButton(
                            icon = if (isTesting) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                            label = if (isTesting) tr("Stop", "Dừng", "停止") else tr("Test", "Thử", "试跑"),
                            bg = OpenNowPalette.PanelRowRest,
                            fg = if (isTesting) Color(0xFFFF6B72) else OpenNowPalette.AccentDefault,
                        ) {
                            if (isTesting) NvisMacroEngine.stop(activeMacro.id)
                            else NvisMacroEngine.runOnce(activeMacro, cfg.macroHumanCadence)
                        }
                    }

                    // Grid Toggle
                    Surface(
                        onClick = { showGrid = !showGrid },
                        shape = CircleShape,
                        color = if (showGrid) OpenNowPalette.AccentDefault.copy(alpha = 0.25f) else OpenNowPalette.PanelRowRest,
                    ) {
                        Icon(Icons.Rounded.GridOn, null, tint = if (showGrid) OpenNowPalette.AccentDefault else Color.White.copy(alpha = 0.78f), modifier = Modifier.padding(6.dp).size(15.dp))
                    }

                    // Undo / Redo
                    if (NvisMacroHistory.undoCount > 0) {
                        Surface(onClick = { NvisAssistStore.undoMacros(context) }, shape = CircleShape, color = OpenNowPalette.PanelRowRest) {
                            Text("↶", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp))
                        }
                    }
                    if (NvisMacroHistory.redoCount > 0) {
                        Surface(onClick = { NvisAssistStore.redoMacros(context) }, shape = CircleShape, color = OpenNowPalette.PanelRowRest) {
                            Text("↷", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp))
                        }
                    }

                    // Done
                    Surface(
                        onClick = {
                            recordingMode = false
                            onDone()
                        },
                        shape = CircleShape,
                        color = OpenNowPalette.AccentDefault,
                    ) {
                        Row(Modifier.padding(horizontal = 11.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            Icon(Icons.Rounded.Check, null, tint = OpenNowPalette.OnAccent, modifier = Modifier.size(14.dp))
                            Text(tr("Done", "Xong", "完成"), color = OpenNowPalette.OnAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Live Drag Coordinate Badge
            dragReadout?.let { text ->
                Surface(shape = CircleShape, color = Color(0xCC0A0E14), border = BorderStroke(0.8.dp, OpenNowPalette.AccentDefault.copy(alpha = 0.6f))) {
                    Text(text, color = OpenNowPalette.AccentDefault, fontSize = 10.5.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp))
                }
            }
        }

        // 5. Compact Bottom Inspector Bar (for selected Step or selected Macro Button)
        if (!recordingMode && dragReadout == null && activeMacro != null && (safeStepIdx != null || buttonSelected)) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = OpenNowPalette.PanelOverVideo,
                border = BorderStroke(1.dp, OpenNowPalette.PanelHairline),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 12.dp, start = 12.dp, end = 12.dp)
                    .streamTouchPassthrough("nvis-edit-inspector"),
            ) {
                Row(
                    Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (safeStepIdx != null) {
                        val sIdx = safeStepIdx
                        val step = activeMacro.steps[sIdx]
                        Text("S${sIdx + 1} · ${step.t.shortLabel}", color = OpenNowPalette.AccentDefault, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        if (step.t != NvisStepType.Wait && step.t != NvisStepType.Repeat) {
                            val isDur = step.t == NvisStepType.Hold || step.t == NvisStepType.Swipe || step.t == NvisStepType.Elastic || step.t == NvisStepType.Circle
                            val cur = if (isDur) step.dur else step.hold
                            NvisCompactStepper(if (isDur) tr("Dur", "Giữ", "时") else tr("Hold", "Nhấn", "按"), "${cur.toInt()}ms",
                                onMinus = {
                                    mutateActive { m ->
                                        m.copy(steps = m.steps.mapIndexed { i, st ->
                                            if (i != sIdx) st else if (isDur) st.copy(dur = (st.dur - 40.0).coerceAtLeast(20.0)) else st.copy(hold = (st.hold - 6.0).coerceAtLeast(10.0))
                                        })
                                    }
                                },
                                onPlus = {
                                    mutateActive { m ->
                                        m.copy(steps = m.steps.mapIndexed { i, st ->
                                            if (i != sIdx) st else if (isDur) st.copy(dur = (st.dur + 40.0).coerceAtMost(3500.0)) else st.copy(hold = (st.hold + 6.0).coerceAtMost(600.0))
                                        })
                                    }
                                },
                            )
                        }
                        NvisCompactStepper(tr("Wait", "Chờ", "等"), "${step.wait.toInt()}ms",
                            onMinus = { mutateActive { m -> m.copy(steps = m.steps.mapIndexed { i, st -> if (i == sIdx) st.copy(wait = (st.wait - 20.0).coerceAtLeast(0.0)) else st }) } },
                            onPlus = { mutateActive { m -> m.copy(steps = m.steps.mapIndexed { i, st -> if (i == sIdx) st.copy(wait = (st.wait + 20.0).coerceAtMost(3000.0)) else st }) } },
                        )
                        if (step.t == NvisStepType.Choice) {
                            NvisCompactStepper(tr("Opts", "Ô", "项"), "${step.opts}",
                                onMinus = { mutateActive { m -> m.copy(steps = m.steps.mapIndexed { i, st -> if (i == sIdx) st.copy(opts = (st.opts - 1).coerceAtLeast(2)) else st }) } },
                                onPlus = { mutateActive { m -> m.copy(steps = m.steps.mapIndexed { i, st -> if (i == sIdx) st.copy(opts = (st.opts + 1).coerceAtMost(8)) else st }) } },
                            )
                        } else if (step.t == NvisStepType.Burst) {
                            NvisCompactStepper(tr("Cnt", "Lần", "次"), "${step.cnt}",
                                onMinus = { mutateActive { m -> m.copy(steps = m.steps.mapIndexed { i, st -> if (i == sIdx) st.copy(cnt = (st.cnt - 1).coerceAtLeast(2)) else st }) } },
                                onPlus = { mutateActive { m -> m.copy(steps = m.steps.mapIndexed { i, st -> if (i == sIdx) st.copy(cnt = (st.cnt + 1).coerceAtMost(24)) else st }) } },
                            )
                        }
                        NvisCompactStepper(tr("Rep", "Lặp", "复"), "×${step.rep}",
                            onMinus = { mutateActive { m -> m.copy(steps = m.steps.mapIndexed { i, st -> if (i == sIdx) st.copy(rep = (st.rep - 1).coerceAtLeast(1)) else st }) } },
                            onPlus = { mutateActive { m -> m.copy(steps = m.steps.mapIndexed { i, st -> if (i == sIdx) st.copy(rep = (st.rep + 1).coerceAtMost(10)) else st }) } },
                        )
                        if (sIdx > 0) {
                            NvisIconPill(Icons.Rounded.ExpandLess) {
                                NvisAssistStore.moveStep(context, activeMacro.id, sIdx, sIdx - 1)
                                selectedStepIdx = sIdx - 1
                            }
                        }
                        if (sIdx < activeMacro.steps.lastIndex) {
                            NvisIconPill(Icons.Rounded.ExpandMore) {
                                NvisAssistStore.moveStep(context, activeMacro.id, sIdx, sIdx + 1)
                                selectedStepIdx = sIdx + 1
                            }
                        }
                        NvisIconPill(Icons.Rounded.ContentCopy) {
                            NvisAssistStore.duplicateStep(context, activeMacro.id, sIdx)
                            selectedStepIdx = sIdx + 1
                        }
                        NvisIconPill(Icons.Rounded.Delete, tint = Color(0xFFFF6B72)) {
                            mutateActive(pushUndo = true) { m -> m.copy(steps = m.steps.filterIndexed { i, _ -> i != sIdx }) }
                            selectedStepIdx = null
                        }
                        NvisIconPill(Icons.Rounded.Close) { selectedStepIdx = null }
                    } else if (buttonSelected) {
                        Text(activeMacro.name.take(8), color = activeColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        NvisCompactStepper(tr("Size", "Cỡ", "大"), "${activeMacro.btnSizeDp.toInt()}dp",
                            onMinus = { mutateActive { m -> m.copy(btnSizeDp = (m.btnSizeDp - 4f).coerceAtLeast(36f)) } },
                            onPlus = { mutateActive { m -> m.copy(btnSizeDp = (m.btnSizeDp + 4f).coerceAtMost(76f)) } },
                        )
                        NvisCompactStepper(tr("Alpha", "Mờ", "透"), "${(activeMacro.btnOpacity * 100).toInt()}%",
                            onMinus = { mutateActive { m -> m.copy(btnOpacity = (m.btnOpacity - 0.1f).coerceAtLeast(0.35f)) } },
                            onPlus = { mutateActive { m -> m.copy(btnOpacity = (m.btnOpacity + 0.1f).coerceAtMost(1f)) } },
                        )
                        NvisMacroPalette.shapes.forEach { (sid, _) ->
                            Surface(
                                onClick = { mutateActive { m -> m.copy(btnShape = sid) } },
                                shape = RoundedCornerShape(6.dp),
                                color = if (activeMacro.btnShape == sid) OpenNowPalette.AccentDefault else OpenNowPalette.PanelRowRest,
                            ) {
                                Text(
                                    sid.take(1).uppercase(Locale.US),
                                    color = if (activeMacro.btnShape == sid) Color(0xFF07090D) else Color.White,
                                    fontSize = 10.sp, fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }
                        NvisMacroPalette.colors.forEach { (_, hex) ->
                            Box(
                                Modifier.size(18.dp).clip(CircleShape).background(Color(hex))
                                    .border(if ((activeMacro.btnColorHex and 0xFFFFFFL) == (hex and 0xFFFFFFL)) 2.dp else 0.8.dp, Color.White, CircleShape)
                                    .clickable { mutateActive { m -> m.copy(btnColorHex = hex) } },
                            )
                        }
                        NvisIconPill(Icons.Rounded.Close) { buttonSelected = false }
                    }
                }
            }
        }
    }
}

private fun defaultStepForType(st: NvisStepType): NvisMacroStep = when (st) {
    NvisStepType.Choice -> NvisMacroStep(t = st, x = 56.0, y = 38.0, w = 28.0, h = 24.0, opts = 3, gap = 1.4, pad = 15.0, pick = NvisBarPick.RandNr, gaussDist = true, hold = 20.0, wait = 25.0)
    NvisStepType.Area -> NvisMacroStep(t = st, x = 56.0, y = 38.0, w = 22.0, h = 24.0, rows = 3, cols = 2, hold = 18.0, wait = 18.0)
    NvisStepType.Swipe, NvisStepType.Elastic -> NvisMacroStep(t = st, x = 25.0, y = 65.0, x2 = 25.0, y2 = 35.0, dur = 260.0, hold = 20.0, wait = 30.0)
    NvisStepType.Multi -> NvisMacroStep(t = st, x = 35.0, y = 55.0, x2 = 65.0, y2 = 55.0, hold = 32.0, wait = 30.0)
    NvisStepType.Circle -> NvisMacroStep(t = st, x = 50.0, y = 55.0, rad = 8.0, cnt = 10, dur = 650.0, wait = 60.0)
    NvisStepType.Burst -> NvisMacroStep(t = st, x = 62.0, y = 52.0, cnt = 4, spread = 2.2, hold = 16.0, wait = 20.0)
    NvisStepType.Hold -> NvisMacroStep(t = st, x = 50.0, y = 50.0, dur = 350.0, wait = 40.0)
    NvisStepType.Wait, NvisStepType.Repeat -> NvisMacroStep(t = st, wait = 200.0)
    NvisStepType.Tap -> NvisMacroStep(t = st, x = 50.0, y = 50.0, hold = 28.0, wait = 60.0)
}

@Composable
private fun NvisStudioPillButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    bg: Color,
    fg: Color,
    onClick: () -> Unit,
) {
    Surface(onClick = onClick, shape = CircleShape, color = bg) {
        Row(
            Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Icon(icon, null, tint = fg, modifier = Modifier.size(13.dp))
            Text(label, color = fg, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun NvisCompactStepper(label: String, value: String, onMinus: () -> Unit, onPlus: () -> Unit) {
    Row(
        Modifier.clip(RoundedCornerShape(8.dp)).background(OpenNowPalette.PanelRowRest).padding(horizontal = 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Icon(Icons.Rounded.Remove, null, tint = Color.White, modifier = Modifier.size(18.dp).clickable(onClick = onMinus).padding(2.dp))
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, color = OpenNowPalette.TextMuted, fontSize = 8.5.sp)
            Text(value, color = Color.White, fontSize = 9.5.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.SemiBold)
        }
        Icon(Icons.Rounded.Add, null, tint = Color.White, modifier = Modifier.size(18.dp).clickable(onClick = onPlus).padding(2.dp))
    }
}

@Composable
private fun NvisIconPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color = Color.White,
    onClick: () -> Unit,
) {
    Surface(onClick = onClick, shape = CircleShape, color = OpenNowPalette.PanelRowRest) {
        Icon(icon, null, tint = tint, modifier = Modifier.padding(6.dp).size(14.dp))
    }
}

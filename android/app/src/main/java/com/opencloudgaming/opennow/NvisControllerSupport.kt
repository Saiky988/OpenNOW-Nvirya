package com.opencloudgaming.opennow

import android.content.Context
import android.hardware.input.InputManager
import android.os.Build
import android.os.CombinedVibration
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.InputDevice
import android.view.KeyEvent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.opencloudgaming.opennow.ui.theme.OpenNowPalette
import kotlinx.coroutines.delay
import java.util.concurrent.ConcurrentHashMap

// MARK: - In-Stream Gamepad Hotkey -> Macro Router

internal object NvisControllerHotkeyRouter {
    private val heldByDevice = ConcurrentHashMap<Int, MutableSet<Int>>()
    private val activeHoldMacros = ConcurrentHashMap<String, Pair<Int, String>>() // hotkey -> (deviceId, macroId)

    fun onKeyEvent(event: KeyEvent): Boolean {
        if (!NvisAssistStore.isStreamActive || !NvisAssistStore.config.macroEnabled) return false
        if (NvisAssistStore.editingMacroLayout || NativeStreamInputRouter.isStreamUiActiveForHotkeys()) return false
        val isGamepad = (event.source and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD ||
            (event.source and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK
        if (!isGamepad) return false

        val deviceId = event.deviceId
        val held = heldByDevice.getOrPut(deviceId) { ConcurrentHashMap.newKeySet() }

        if (event.action == KeyEvent.ACTION_UP) {
            held.remove(event.keyCode)
            val released = activeHoldMacros.entries.filter { (combo, info) ->
                info.first == deviceId && !comboMatches(combo, held)
            }
            released.forEach { (combo, info) ->
                activeHoldMacros.remove(combo)
                NvisMacroEngine.stop(info.second)
            }
            return false
        }
        if (event.action != KeyEvent.ACTION_DOWN || event.repeatCount > 0) return false
        held.add(event.keyCode)

        val cfg = NvisAssistStore.config
        val matching = cfg.macros.filter {
            it.on && it.hotkey.isNotBlank() &&
                macroMatchesScope(it, NvisAssistStore.activeGameKey) &&
                comboMatches(it.hotkey, held)
        }
        if (matching.isEmpty()) return false

        matching.forEach { macro ->
            when (macro.mode) {
                NvisMacroMode.Hold -> {
                    activeHoldMacros[macro.hotkey] = deviceId to macro.id
                    NvisMacroEngine.start(macro, cfg.macroHumanCadence, cfg.macroMicroBreakEvery)
                }
                NvisMacroMode.Once -> NvisMacroEngine.runOnce(macro, cfg.macroHumanCadence)
                NvisMacroMode.Toggle -> NvisMacroEngine.toggle(macro, cfg.macroHumanCadence, cfg.macroMicroBreakEvery)
            }
        }
        return true
    }

    fun releaseDevice(deviceId: Int) {
        heldByDevice.remove(deviceId)
        val released = activeHoldMacros.entries.filter { it.value.first == deviceId }
        released.forEach { (combo, info) ->
            activeHoldMacros.remove(combo)
            NvisMacroEngine.stop(info.second)
        }
    }

    fun releaseAll() {
        heldByDevice.clear()
        activeHoldMacros.values.forEach { (_, id) -> NvisMacroEngine.stop(id) }
        activeHoldMacros.clear()
    }

    private fun comboMatches(raw: String, held: Set<Int>): Boolean = when (raw.uppercase()) {
        "L3+R3" -> KeyEvent.KEYCODE_BUTTON_THUMBL in held && KeyEvent.KEYCODE_BUTTON_THUMBR in held
        "LB+A" -> KeyEvent.KEYCODE_BUTTON_L1 in held && KeyEvent.KEYCODE_BUTTON_A in held
        "RB+A" -> KeyEvent.KEYCODE_BUTTON_R1 in held && KeyEvent.KEYCODE_BUTTON_A in held
        "LB+X" -> KeyEvent.KEYCODE_BUTTON_L1 in held && KeyEvent.KEYCODE_BUTTON_X in held
        "RB+X" -> KeyEvent.KEYCODE_BUTTON_R1 in held && KeyEvent.KEYCODE_BUTTON_X in held
        "LB+Y" -> KeyEvent.KEYCODE_BUTTON_L1 in held && KeyEvent.KEYCODE_BUTTON_Y in held
        "RB+Y" -> KeyEvent.KEYCODE_BUTTON_R1 in held && KeyEvent.KEYCODE_BUTTON_Y in held
        "HOLD:SELECT" -> KeyEvent.KEYCODE_BUTTON_SELECT in held
        else -> false
    }
}

// MARK: - Live Controller Tester & Diagnostics Dialog

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun NvisControllerTesterDialog(
    deadzonePct: Float = 0.15f,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val family = rememberPhysicalControllerFamily(enabled = true)
    var pressedKeys by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var deviceLabel by remember { mutableStateOf("No controller detected") }
    val focusRequester = remember { FocusRequester() }
    fun tr(en: String, vi: String, zh: String = en) = NvisAssistStore.tr(en, vi, zh)

    DisposableEffect(context) {
        fun refresh() {
            val ids = InputDevice.getDeviceIds()
            val pad = ids.toList().mapNotNull { InputDevice.getDevice(it) }.firstOrNull { d ->
                !d.isVirtual && (
                    (d.sources and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD ||
                        (d.sources and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK
                    )
            }
            deviceLabel = pad?.name ?: tr("No controller detected", "Chưa phát hiện tay cầm", "未检测到手柄")
        }
        refresh()
        val mgr = context.getSystemService(Context.INPUT_SERVICE) as? InputManager
        val listener = object : InputManager.InputDeviceListener {
            override fun onInputDeviceAdded(deviceId: Int) = refresh()
            override fun onInputDeviceRemoved(deviceId: Int) {
                NvisControllerHotkeyRouter.releaseDevice(deviceId)
                refresh()
            }
            override fun onInputDeviceChanged(deviceId: Int) = refresh()
        }
        mgr?.registerInputDeviceListener(listener, null)
        onDispose { mgr?.unregisterInputDeviceListener(listener) }
    }

    LaunchedEffect(Unit) {
        delay(80)
        runCatching { focusRequester.requestFocus() }
    }

    val buttonChips = listOf(
        KeyEvent.KEYCODE_BUTTON_A to "A",
        KeyEvent.KEYCODE_BUTTON_B to "B",
        KeyEvent.KEYCODE_BUTTON_X to "X",
        KeyEvent.KEYCODE_BUTTON_Y to "Y",
        KeyEvent.KEYCODE_BUTTON_L1 to "L1",
        KeyEvent.KEYCODE_BUTTON_R1 to "R1",
        KeyEvent.KEYCODE_BUTTON_L2 to "L2",
        KeyEvent.KEYCODE_BUTTON_R2 to "R2",
        KeyEvent.KEYCODE_BUTTON_THUMBL to "L3",
        KeyEvent.KEYCODE_BUTTON_THUMBR to "R3",
        KeyEvent.KEYCODE_BUTTON_SELECT to "SEL",
        KeyEvent.KEYCODE_BUTTON_START to "STA",
        KeyEvent.KEYCODE_DPAD_UP to "↑",
        KeyEvent.KEYCODE_DPAD_DOWN to "↓",
        KeyEvent.KEYCODE_DPAD_LEFT to "←",
        KeyEvent.KEYCODE_DPAD_RIGHT to "→",
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = OpenNowPalette.PanelOverVideo,
        modifier = Modifier
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent { ev ->
                val code = ev.nativeKeyEvent.keyCode
                if (code == KeyEvent.KEYCODE_BACK || code == KeyEvent.KEYCODE_ESCAPE) return@onPreviewKeyEvent false
                when (ev.type) {
                    KeyEventType.KeyDown -> {
                        pressedKeys = pressedKeys + code
                        true
                    }
                    KeyEventType.KeyUp -> {
                        pressedKeys = pressedKeys - code
                        true
                    }
                    else -> false
                }
            },
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    tr("Controller Tester", "Kiểm tra Tay cầm & TV", "手柄测试器"),
                    color = OpenNowPalette.TextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                )
                Text(
                    "${family?.name ?: "TV / Remote"} · $deviceLabel",
                    color = OpenNowPalette.AccentDefault,
                    fontSize = 11.sp,
                    maxLines = 1,
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Text(
                    tr(
                        "Press any button on your gamepad or TV remote to test live input.",
                        "Bấm bất kỳ nút nào trên tay cầm hoặc điều khiển TV để kiểm tra phản hồi.",
                        "按下手柄或遥控器任意按键测试响应。",
                    ),
                    color = OpenNowPalette.TextMuted,
                    fontSize = 11.5.sp,
                )

                // Deadzone visual ring preview
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        StickDeadzonePreview(deadzonePct = deadzonePct, pressed = KeyEvent.KEYCODE_BUTTON_THUMBL in pressedKeys)
                        Text("L-Stick (${(deadzonePct * 100).toInt()}%)", color = OpenNowPalette.TextMuted, fontSize = 9.5.sp, fontFamily = FontFamily.Monospace)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        StickDeadzonePreview(deadzonePct = deadzonePct, pressed = KeyEvent.KEYCODE_BUTTON_THUMBR in pressedKeys)
                        Text("R-Stick (${(deadzonePct * 100).toInt()}%)", color = OpenNowPalette.TextMuted, fontSize = 9.5.sp, fontFamily = FontFamily.Monospace)
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    buttonChips.forEach { (code, lbl) ->
                        val active = code in pressedKeys
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (active) OpenNowPalette.AccentDefault else OpenNowPalette.PanelRowRest,
                            border = BorderStroke(0.8.dp, if (active) OpenNowPalette.AccentDefault else OpenNowPalette.PanelHairline),
                        ) {
                            Text(
                                lbl,
                                color = if (active) OpenNowPalette.OnAccent else OpenNowPalette.TextMuted,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { testDeviceVibration(context) },
                        colors = ButtonDefaults.buttonColors(containerColor = OpenNowPalette.AccentDefault, contentColor = OpenNowPalette.OnAccent),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(tr("Test Vibration", "Thử rung", "测试震动"), fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(tr("Close", "Đóng", "关闭"), color = OpenNowPalette.AccentDefault)
            }
        },
    )
}

@Composable
private fun StickDeadzonePreview(deadzonePct: Float, pressed: Boolean) {
    Canvas(Modifier.size(56.dp)) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val r = size.minDimension / 2f - 2f
        drawCircle(color = OpenNowPalette.PanelRowRest, radius = r, center = center)
        drawCircle(color = OpenNowPalette.PanelHairline, radius = r, center = center, style = Stroke(2f))
        drawCircle(
            color = OpenNowPalette.AccentDefault.copy(alpha = 0.25f),
            radius = (r * deadzonePct.coerceIn(0.05f, 0.5f)),
            center = center,
        )
        drawCircle(
            color = if (pressed) OpenNowPalette.AccentDefault else Color.White.copy(alpha = 0.78f),
            radius = 6.dp.toPx(),
            center = center,
        )
    }
}

private fun testDeviceVibration(context: Context) {
    runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.vibrate(CombinedVibration.createParallel(VibrationEffect.createOneShot(180L, VibrationEffect.DEFAULT_AMPLITUDE)))
        } else {
            @Suppress("DEPRECATION")
            val v = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v?.vibrate(VibrationEffect.createOneShot(180L, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                v?.vibrate(180L)
            }
        }
    }
}

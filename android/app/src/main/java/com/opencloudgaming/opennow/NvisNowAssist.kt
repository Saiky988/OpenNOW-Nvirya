package com.opencloudgaming.opennow

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.hardware.Sensor
import android.os.SystemClock
import android.view.MotionEvent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.PanTool
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.opencloudgaming.opennow.ui.theme.OpenNowPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

// MARK: - Studio Filter Presets (All 24 Presets synced with iOS)

internal data class NvisFilterPreset(
    val id: String,
    val name: String,
    val contrast: Float = 1f,
    val saturation: Float = 1f,
    val brightness: Float = 0f,
    val grayscale: Float = 0f,
    val tintColor: Long? = null,
    val tintAlpha: Float = 0f,
    val vignette: Float = 0f,
)

internal object NvisFilters {
    val all: List<NvisFilterPreset> = listOf(
        NvisFilterPreset("off", "Off (Original)"),
        NvisFilterPreset("genshin_vivid", "Anime Vivid Pro (Genshin/HSR)", 1.14f, 1.38f, 0.04f, 0f, 0xFFFF963C, 0.06f, 0.08f),
        NvisFilterPreset("wuwa_crisp", "Wuthering Crisp HDR (WuWa)", 1.24f, 1.26f, 0.02f, 0f, 0xFFA5E1FF, 0.06f, 0.14f),
        NvisFilterPreset("rtx_hdr", "NVIDIA RTX Vibrance HDR", 1.20f, 1.42f, 0.03f, 0f, null, 0f, 0.10f),
        NvisFilterPreset("oled_pop", "OLED Super Pop (Deep Black)", 1.28f, 1.48f, -0.01f, 0f, null, 0f, 0.15f),
        NvisFilterPreset("golden_hour", "Golden Hour Sunset", 1.10f, 1.28f, 0.03f, 0f, 0xFFFFC855, 0.14f, 0.15f),
        NvisFilterPreset("sakura_bloom", "Inazuma Sakura Bloom", 1.06f, 1.24f, 0.05f, 0f, 0xFFFF91C3, 0.13f, 0.12f),
        NvisFilterPreset("fontaine_aqua", "Fontaine Crystal Aqua", 1.12f, 1.30f, 0.04f, 0f, 0xFF46D7FF, 0.10f, 0.08f),
        NvisFilterPreset("cyber_edgerunner", "Cyberpunk Neon", 1.25f, 1.52f, 0.01f, 0f, 0xFFBE5AFF, 0.12f, 0.22f),
        NvisFilterPreset("wukong_myth", "Dark Myth Cinema (Wukong)", 1.26f, 0.92f, -0.02f, 0f, 0xFF46CD87, 0.08f, 0.28f),
        NvisFilterPreset("fps_compet", "FPS Spotter (Shadow Boost)", 1.16f, 1.36f, 0.14f, 0f, null, 0f, 0f),
        NvisFilterPreset("night_vision", "Night Cave Explorer", 0.94f, 1.12f, 0.20f, 0f, 0xFFA5E1FF, 0.06f, 0f),
        NvisFilterPreset("kodak_gold", "Kodak Gold 200 Film", 1.08f, 1.18f, 0.02f, 0f, 0xFFFFC855, 0.10f, 0.18f),
        NvisFilterPreset("fuji_velvia", "Fujifilm Velvia 50 (Lush)", 1.18f, 1.50f, 0.01f, 0f, null, 0f, 0.12f),
        NvisFilterPreset("cinema_imax", "IMAX Teal & Orange", 1.22f, 1.08f, 0f, 0f, 0xFF37B9CD, 0.10f, 0.26f),
        NvisFilterPreset("ghibli_warm", "Studio Ghibli Painterly", 1.04f, 1.32f, 0.05f, 0f, 0xFFFFAF5F, 0.09f, 0.05f),
        NvisFilterPreset("pastel_dream", "Soft Pastel Dream", 0.88f, 0.94f, 0.08f, 0f, 0xFFFF91C3, 0.10f, 0.06f),
        NvisFilterPreset("arctic_frost", "Dragonspine Frost", 1.16f, 1.10f, 0.05f, 0f, 0xFFA5E1FF, 0.12f, 0.10f),
        NvisFilterPreset("blood_moon", "Crimson Abyss", 1.24f, 1.20f, -0.02f, 0f, 0xFFF54655, 0.14f, 0.30f),
        NvisFilterPreset("eye_comfort", "Eye Comfort (Warm Night)", 0.96f, 0.95f, -0.02f, 0f, 0xFFFFAF5F, 0.15f, 0f),
        NvisFilterPreset("manga_ink", "High-Contrast Manga Ink", 1.38f, 0f, 0.03f, 1f, null, 0f, 0.25f),
        NvisFilterPreset("noir_detective", "Classic Silver Noir", 1.22f, 0f, -0.02f, 1f, null, 0f, 0.35f),
        NvisFilterPreset("retro_crt", "90s Retro Arcade", 1.12f, 1.15f, 0.02f, 0f, 0xFF9B6BFF, 0.09f, 0.22f),
        NvisFilterPreset("vivid", "Balanced Everyday Vivid", 1.12f, 1.24f, 0.02f, 0f, null, 0f, 0f),
    )

    val crosshairColors: List<Pair<String, Long>> = listOf(
        "Emerald" to 0xFF22D37D,
        "Blue" to 0xFF0A84FF,
        "Red" to 0xFFFF453A,
        "Amber" to 0xFFFFD60A,
        "Cyan" to 0xFF64D2FF,
        "White" to 0xFFFFFFFF,
    )

    fun byId(id: String): NvisFilterPreset = all.firstOrNull { it.id == id } ?: all.first()
}

// MARK: - Persistent Game Assist Config (Full iOS Parity)

@Serializable
internal data class NvisAssistConfig(
    val threeFingerToggleUi: Boolean = true,
    val threeFingerAction: String = NvisGestureAction.OPEN_MENU, // openMenu or toggleUi
    val keepMacrosWhenUiHidden: Boolean = true,
    val hideUiWhenCapturing: Boolean = true,
    val quickBall: Boolean = true,
    val quickBallX: Float = 4f,
    val quickBallY: Float = 48f,
    val btnEdgeSnap: Boolean = true,
    val btnAutoFade: Boolean = true,
    val sessionTimer: Boolean = true,
    val sessionLimitMin: Int = 60,
    val afkGuard: Boolean = false,
    val oledDim: Float = 0f,
    val fxPresetId: String = "off",
    val fxContrast: Float = 1f,
    val fxSaturation: Float = 1f,
    val fxBrightness: Float = 0f,
    val fxHueDeg: Float = 0f,
    val fxGrayscale: Float = 0f,
    val fxTintAlpha: Float = 0f,
    val fxVignette: Float = 0f,
    val crosshairStyle: String = "off", // off, dot, cross, circle, tcross
    val crosshairSize: Float = 14f,
    val crosshairColor: Long = 0xFF22D37D,
    val crosshairOpacity: Float = 0.9f,
    val gyroAim: Boolean = false,
    val gyroSens: Float = 1.2f,
    val gyroSmoothing: Float = 0.72f,
    val gyroDeadzone: Float = 0.15f,
    val gyroInvertY: Boolean = false,
    val macroEnabled: Boolean = false,
    val macroHumanCadence: Boolean = true,
    val macroMicroBreakEvery: Int = 12,
    val macros: List<NvisMacro> = NvisMacro.defaultMacros(),
    val lyreGrid: NvisLyreGridRect = NvisLyreGridRect(),
    val lyreHumanStyle: String = "pro",
    val lyreTimingJitter: Float = 3.5f,
    val lyreSpeed: Float = 1.0f,
    val lyreTranspose: Int = 0,
    val lyreQueueMode: String = "loopAll",
    val lyreSharpMode: String = "nearest",
    val lyreRowOrder: String = "highTop",
    val lyreTwoThumbCap: Boolean = false,
    val lyreBreathPause: Boolean = true,
    val lyreFloatingBar: Boolean = true,
    val lyreFavs: List<String> = emptyList(),
    val assistLang: String = "auto", // auto, vi, en, zh
) {
    val hasVideoAdjustments: Boolean
        get() = abs(fxContrast - 1f) > 0.005f ||
            abs(fxSaturation - 1f) > 0.005f ||
            abs(fxBrightness) > 0.005f ||
            abs(fxHueDeg) > 0.5f ||
            fxGrayscale > 0.005f
}

internal data class NvisCloudSong(
    val id: String,
    val name: String,
    val bpm: Int,
    val tag: String,
)

// MARK: - Process-Wide Singleton Store

internal object NvisAssistStore {
    private const val PREFS_NAME = "nvisnow_assist_v1"
    private const val KEY_CFG = "cfg_json"
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private var loaded = false

    var config by mutableStateOf(NvisAssistConfig())
        private set
    var uiHiddenByGesture by mutableStateOf(false)
    var isRecordingActive by mutableStateOf(false)
    var captureCleanMode by mutableStateOf(false)
    var captureTempReveal by mutableStateOf(false)
    var afkBlackout by mutableStateOf(false)

    val isCaptureHidingAllUI: Boolean
        get() = captureCleanMode || (config.hideUiWhenCapturing && isRecordingActive && !captureTempReveal)

    fun enterCleanCaptureMode() {
        captureCleanMode = true
        captureTempReveal = false
        editingMacroLayout = false
        toastText = null
    }
    var touchLocked by mutableStateOf(false)
    var sessionStartedAtMs by mutableLongStateOf(SystemClock.elapsedRealtime())
    var toastText by mutableStateOf<String?>(null)
    var cloudSongs by mutableStateOf<List<NvisCloudSong>>(emptyList())
    var cloudSyncing by mutableStateOf(false)
    var menuToggleToken by mutableIntStateOf(0)
    var editingMacroLayout by mutableStateOf(false)
    var activeGameKey by mutableStateOf("global")
    var lyreBarDismissed by mutableStateOf(false)
    @Volatile var isStreamActive = false
    @Volatile var hideStreamButtonsActive = false

    fun resolvedLang(): String {
        val explicit = config.assistLang
        if (explicit != "auto") return explicit
        val sys = Locale.getDefault().language.lowercase(Locale.US)
        return when {
            sys.startsWith("vi") -> "vi"
            sys.startsWith("zh") -> "zh"
            else -> "en"
        }
    }

    fun tr(en: String, vi: String, zh: String = en): String = when (resolvedLang()) {
        "vi" -> vi
        "zh" -> zh
        else -> en
    }

    fun exportConfigJson(): String = json.encodeToString(config)

    fun importConfigJson(context: Context, raw: String): Boolean = runCatching {
        val decoded = json.decodeFromString<NvisAssistConfig>(raw.trim())
        config = decoded
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putString(KEY_CFG, json.encodeToString(decoded)).apply()
        toastText = tr("Config imported", "Đã nhập cấu hình", "已导入配置")
        true
    }.getOrElse {
        toastText = tr("Invalid JSON config", "JSON cấu hình không hợp lệ", "JSON 配置无效")
        false
    }

    fun unstickInput() {
        NvisMacroEngine.stopAll()
        NvisLyreEngine.stop()
        NvisGyroEngine.stop()
        NvisTouchEngine.cancelAll()
        toastText = tr("Cleared stuck touches", "Đã gỡ kẹt chạm", "已清除卡住的触控")
    }

    fun addMacro(context: Context): String {
        NvisMacroHistory.push(config.macros)
        val m = NvisMacro(
            name = "Macro ${config.macros.size + 1}",
            on = true,
            mode = NvisMacroMode.Toggle,
            interval = 120.0,
            btnX = 88f,
            btnY = (26f + (config.macros.size % 5) * 12f).coerceIn(18f, 80f),
            gameScope = "global",
            steps = listOf(NvisMacroStep(t = NvisStepType.Tap, x = 50.0, y = 50.0, hold = 32.0, wait = 80.0)),
        )
        update(context) { it.copy(macroEnabled = true, macros = it.macros + m) }
        return m.id
    }

    fun addMacroFromPreset(context: Context, presetId: String): String? {
        val def = NvisMacroPresets.all.firstOrNull { it.id == presetId } ?: return null
        NvisMacroHistory.push(config.macros)
        val created = def.factory().copy(id = java.util.UUID.randomUUID().toString())
        update(context) { it.copy(macroEnabled = true, macros = it.macros + created) }
        toastText = NvisMacroPresets.title(def)
        return created.id
    }

    fun importSingleMacro(context: Context, raw: String): String? {
        val decoded = NvisMacroPortableCodec.decode(raw)
        if (decoded == null) {
            toastText = tr("Invalid Macro JSON", "JSON Macro không hợp lệ", "宏 JSON 无效")
            return null
        }
        NvisMacroHistory.push(config.macros)
        update(context) { it.copy(macroEnabled = true, macros = it.macros + decoded) }
        toastText = tr("Imported: ${decoded.name}", "Đã nhập: ${decoded.name}", "已导入: ${decoded.name}")
        return decoded.id
    }

    fun undoMacros(context: Context) {
        val prev = NvisMacroHistory.undo(config.macros) ?: return
        update(context) { it.copy(macros = prev) }
    }

    fun redoMacros(context: Context) {
        val next = NvisMacroHistory.redo(config.macros) ?: return
        update(context) { it.copy(macros = next) }
    }

    fun duplicateStep(context: Context, macroId: String, stepIndex: Int) {
        NvisMacroHistory.push(config.macros)
        update(context) { cur ->
            cur.copy(macros = cur.macros.map { m ->
                if (m.id != macroId || stepIndex !in m.steps.indices) m
                else {
                    val copy = m.steps[stepIndex].copy(
                        id = java.util.UUID.randomUUID().toString(),
                        x = (m.steps[stepIndex].x + 3.0).coerceIn(2.0, 96.0),
                        y = (m.steps[stepIndex].y + 3.0).coerceIn(4.0, 94.0),
                    )
                    val list = m.steps.toMutableList()
                    list.add(stepIndex + 1, copy)
                    m.copy(steps = list)
                }
            })
        }
    }

    fun moveStep(context: Context, macroId: String, fromIndex: Int, toIndex: Int) {
        val macro = config.macros.firstOrNull { it.id == macroId } ?: return
        if (fromIndex !in macro.steps.indices || toIndex !in macro.steps.indices || fromIndex == toIndex) return
        NvisMacroHistory.push(config.macros)
        update(context) { cur ->
            cur.copy(macros = cur.macros.map { m ->
                if (m.id != macroId) m
                else {
                    val list = m.steps.toMutableList()
                    val item = list.removeAt(fromIndex)
                    list.add(toIndex, item)
                    m.copy(steps = list)
                }
            })
        }
    }

    fun duplicateMacro(context: Context, id: String): String? {
        val src = config.macros.firstOrNull { it.id == id } ?: return null
        NvisMacroHistory.push(config.macros)
        val copy = src.copy(
            id = java.util.UUID.randomUUID().toString(),
            name = "${src.name} Copy",
            btnY = (src.btnY + 11f).coerceIn(14f, 84f),
            steps = src.steps.map { it.copy(id = java.util.UUID.randomUUID().toString()) },
        )
        update(context) { it.copy(macros = it.macros + copy) }
        return copy.id
    }

    fun deleteMacro(context: Context, id: String) {
        NvisMacroHistory.push(config.macros)
        NvisMacroEngine.stop(id)
        update(context) { it.copy(macros = it.macros.filterNot { m -> m.id == id }) }
    }

    fun resetDefaultMacros(context: Context) {
        NvisMacroHistory.push(config.macros)
        NvisMacroEngine.stopAll()
        update(context) { it.copy(macros = NvisMacro.defaultMacros()) }
        toastText = tr("Macros reset", "Đã đặt lại Macro mặc định", "已重置默认宏")
    }

    private var lastThreeFingerDownMs = 0L
    private var threeFingerArmed = true
    private var lastTopTapDownMs = 0L

    fun requestMenuToggle() {
        if (captureCleanMode) captureCleanMode = false
        if (isRecordingActive) captureTempReveal = true
        if (uiHiddenByGesture) uiHiddenByGesture = false
        menuToggleToken += 1
    }

    /** OS-level MotionEvent detector called in MainActivity.dispatchTouchEvent BEFORE
     *  shouldForwardTouchBeforeViews can swallow the touch into native stream input. */
    fun onActivityMotionEvent(event: MotionEvent, widthPx: Int, heightPx: Int, density: Float) {
        if (!isStreamActive || widthPx <= 0 || heightPx <= 0) return
        val action = event.actionMasked
        val count = event.pointerCount

        if (config.threeFingerToggleUi || captureCleanMode || uiHiddenByGesture || (config.hideUiWhenCapturing && isRecordingActive && !captureTempReveal)) {
            if (count >= 3 && (action == MotionEvent.ACTION_POINTER_DOWN || action == MotionEvent.ACTION_DOWN) && threeFingerArmed) {
                threeFingerArmed = false
                val now = SystemClock.uptimeMillis()
                if (now - lastThreeFingerDownMs in 80L..500L) {
                    lastThreeFingerDownMs = 0L
                    handleThreeFingerDoubleTap(onOpenControls = ::requestMenuToggle)
                } else {
                    lastThreeFingerDownMs = now
                }
            } else if (count < 2 || action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                threeFingerArmed = true
            }
        }

        if (hideStreamButtonsActive && action == MotionEvent.ACTION_DOWN && count == 1) {
            val x = event.x
            val y = event.y
            val inCenter = x in (widthPx * 0.35f)..(widthPx * 0.65f)
            val inTop = y <= 56f * density
            if (inCenter && inTop) {
                val now = SystemClock.uptimeMillis()
                if (now - lastTopTapDownMs in 60L..420L) {
                    lastTopTapDownMs = 0L
                    requestMenuToggle()
                } else {
                    lastTopTapDownMs = now
                }
            }
        }
    }

    fun ensureLoaded(context: Context) {
        if (loaded) return
        loaded = true
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_CFG, null) ?: return
        runCatching { json.decodeFromString<NvisAssistConfig>(raw) }.getOrNull()?.let {
            config = it
        }
    }

    fun update(context: Context, transform: (NvisAssistConfig) -> NvisAssistConfig) {
        val next = transform(config)
        config = next
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_CFG, json.encodeToString(next)).apply()
    }

    fun applyPreset(context: Context, presetId: String) {
        val p = NvisFilters.byId(presetId)
        update(context) {
            it.copy(
                fxPresetId = p.id,
                fxContrast = p.contrast,
                fxSaturation = p.saturation,
                fxBrightness = p.brightness,
                fxGrayscale = p.grayscale,
                fxHueDeg = 0f,
                fxTintAlpha = p.tintAlpha,
                fxVignette = p.vignette,
            )
        }
    }

    fun resetPicture(context: Context) {
        applyPreset(context, "off")
        update(context) { it.copy(oledDim = 0f) }
        toastText = "Picture reset"
    }

    fun applyQuickMode(context: Context, mode: String) {
        when (mode) {
            "balanced" -> {
                applyPreset(context, "off")
                update(context) { it.copy(oledDim = 0f, afkGuard = false) }
                toastText = "Mode: Balanced"
            }
            "cinema" -> {
                applyPreset(context, "genshin_vivid")
                update(context) { it.copy(oledDim = 0f) }
                toastText = "Mode: Cinema"
            }
            "afk" -> {
                update(context) { it.copy(oledDim = 0.45f, afkGuard = true) }
                toastText = tr("Mode: AFK Eco", "Chế độ: Tiết kiệm AFK", "模式：挂机省电")
            }
            "lyre" -> {
                update(context) { it.copy(lyreFloatingBar = true) }
                lyreBarDismissed = false
                if (isStreamActive) NvisLyreEngine.calibratingGrid = true
                toastText = tr("Mode: Co-op Lyre", "Chế độ: Đàn Lyre", "模式：协奏琴")
            }
        }
    }

    fun resetSessionTimer() {
        sessionStartedAtMs = SystemClock.elapsedRealtime()
        toastText = "Session timer reset"
    }

    fun toggleUiByGesture() {
        if (captureCleanMode) {
            captureCleanMode = false
            uiHiddenByGesture = false
            toastText = tr("UI Shown", "Đã hiện UI", "界面已显示")
            return
        }
        if (config.hideUiWhenCapturing && isRecordingActive && !captureTempReveal) {
            captureTempReveal = true
            uiHiddenByGesture = false
            toastText = tr("UI Shown", "Đã hiện UI", "界面已显示")
            return
        }
        if (!config.threeFingerToggleUi) {
            if (uiHiddenByGesture) {
                uiHiddenByGesture = false
                toastText = tr("UI Shown", "Đã hiện UI", "界面已显示")
            }
            return
        }
        uiHiddenByGesture = !uiHiddenByGesture
        toastText = if (uiHiddenByGesture) {
            if (config.keepMacrosWhenUiHidden) {
                tr("Menu Hidden (Macros kept · 3-finger double-tap)", "Đã ẩn Menu (giữ Macro · chạm đúp 3 ngón)", "菜单已隐藏（保留宏 · 三指双击显示）")
            } else {
                tr("UI Hidden · 3-finger double-tap to show", "Đã ẩn UI (chạm đúp 3 ngón để hiện)", "界面已隐藏（三指双击显示）")
            }
        } else {
            tr("UI Shown", "Đã hiện UI", "界面已显示")
        }
    }

    fun handleThreeFingerDoubleTap(onOpenControls: (() -> Unit)?) {
        if (captureCleanMode || (config.hideUiWhenCapturing && isRecordingActive && !captureTempReveal)) {
            captureCleanMode = false
            if (isRecordingActive) captureTempReveal = true
            uiHiddenByGesture = false
            if (config.threeFingerAction == NvisGestureAction.OPEN_MENU && onOpenControls != null) {
                onOpenControls()
            } else {
                toastText = tr("UI Shown", "Đã hiện UI", "界面已显示")
            }
            return
        }
        if (!config.threeFingerToggleUi) {
            if (uiHiddenByGesture) {
                uiHiddenByGesture = false
                toastText = tr("UI Shown", "Đã hiện UI", "界面已显示")
            }
            return
        }
        if (config.threeFingerAction == NvisGestureAction.OPEN_MENU && onOpenControls != null) {
            if (uiHiddenByGesture) uiHiddenByGesture = false
            onOpenControls()
        } else {
            toggleUiByGesture()
        }
    }

    suspend fun syncCloudLyre() {
        cloudSyncing = true
        try {
            NvisLyreEngine.syncIndex()
        } finally {
            cloudSyncing = NvisLyreEngine.syncing
        }
    }
}

// MARK: - In-Stream Assist Underlay (Color Tint, Vignette, OLED Dimmer, Crosshair, Timer)

@Composable
internal fun NvisNowStreamAssistOverlay(
    isStreaming: Boolean,
    hudHidden: Boolean = false,
    touchSender: ((List<TouchRecord>) -> Boolean)? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    LaunchedEffect(Unit) { NvisAssistStore.ensureLoaded(context) }

    DisposableEffect(touchSender, isStreaming) {
        NvisTouchEngine.attach(if (isStreaming) touchSender else null)
        onDispose {
            NvisMacroEngine.stopAll()
            NvisLyreEngine.stop()
            NvisTouchEngine.attach(null)
        }
    }

    val cfg = NvisAssistStore.config
    val preset = remember(cfg.fxPresetId) { NvisFilters.byId(cfg.fxPresetId) }

    LaunchedEffect(NvisAssistStore.toastText) {
        if (NvisAssistStore.toastText != null) {
            delay(1500)
            NvisAssistStore.toastText = null
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        if (preset.tintColor != null && cfg.fxTintAlpha > 0.005f) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color(preset.tintColor).copy(alpha = cfg.fxTintAlpha.coerceIn(0f, 0.35f))),
            )
        }
        if (cfg.fxVignette > 0.005f) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = cfg.fxVignette.coerceIn(0f, 0.55f))),
                        ),
                    ),
            )
        }
        if (cfg.oledDim > 0.005f) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = cfg.oledDim.coerceIn(0f, 0.78f))),
            )
        }

        val captureHidden = NvisAssistStore.isCaptureHidingAllUI
        if (isStreaming && cfg.crosshairStyle != "off" && !captureHidden) {
            val chColor = Color(cfg.crosshairColor).copy(alpha = cfg.crosshairOpacity.coerceIn(0.2f, 1f))
            val chSize = cfg.crosshairSize.coerceIn(6f, 36f)
            Canvas(Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val r = chSize * density * 0.5f
                val stroke = 1.8f * density
                when (cfg.crosshairStyle) {
                    "dot" -> drawCircle(chColor, radius = (r * 0.38f).coerceAtLeast(2.5f * density), center = Offset(cx, cy))
                    "circle" -> {
                        drawCircle(chColor, radius = r, center = Offset(cx, cy), style = Stroke(stroke))
                        drawCircle(chColor, radius = 1.8f * density, center = Offset(cx, cy))
                    }
                    "cross" -> {
                        drawLine(chColor, Offset(cx - r, cy), Offset(cx + r, cy), strokeWidth = stroke)
                        drawLine(chColor, Offset(cx, cy - r), Offset(cx, cy + r), strokeWidth = stroke)
                    }
                    "tcross" -> {
                        drawLine(chColor, Offset(cx - r, cy), Offset(cx + r, cy), strokeWidth = stroke)
                        drawLine(chColor, Offset(cx, cy), Offset(cx, cy + r), strokeWidth = stroke)
                    }
                }
            }
        }

        val menuHidden = captureHidden || NvisAssistStore.uiHiddenByGesture || hudHidden
        if (isStreaming && cfg.sessionTimer && !menuHidden) {
            NvisSessionTimerPill(
                limitMin = cfg.sessionLimitMin,
                startedAtMs = NvisAssistStore.sessionStartedAtMs,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 10.dp),
            )
        }
    }
}

// MARK: - Top-Layer Floating Controls (ABOVE StreamTouchLayoutOverlay + streamTouchPassthrough)

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun NvisNowFloatingControlsOverlay(
    isStreaming: Boolean,
    hudHidden: Boolean = false,
    onOpenControls: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val touchSlop = LocalViewConfiguration.current.touchSlop
    val cfg = NvisAssistStore.config
    val captureHidden = NvisAssistStore.isCaptureHidingAllUI
    val menuHidden = captureHidden || NvisAssistStore.uiHiddenByGesture || hudHidden
    val macrosHidden = captureHidden || hudHidden || (NvisAssistStore.uiHiddenByGesture && !cfg.keepMacrosWhenUiHidden)

    LaunchedEffect(captureHidden) {
        if (captureHidden) NvisAssistStore.toastText = null
    }

    // Sync Android Gyroscope Aim Engine lifecycle with live stream
    DisposableEffect(context, isStreaming, cfg.gyroAim) {
        NvisGyroEngine.sync(context, isStreaming && cfg.gyroAim)
        onDispose {
            NvisGyroEngine.stop()
        }
    }

    // Auto-dismiss toast after 2.2s
    LaunchedEffect(NvisAssistStore.toastText) {
        if (NvisAssistStore.toastText != null) {
            delay(2200L)
            NvisAssistStore.toastText = null
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val fullW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val fullH = constraints.maxHeight.toFloat().coerceAtLeast(1f)

        // 1. Floating Macro Trigger Buttons (LOCKED by default — tap/hold never drags by mistake!)
        // Dragging only works inside NvisMacroLayoutEditorOverlay via "Edit Layout".
        if (isStreaming && cfg.macroEnabled && !macrosHidden && !NvisAssistStore.editingMacroLayout) {
            cfg.macros.filter { it.on && macroMatchesScope(it, NvisAssistStore.activeGameKey) }.forEach { macro ->
                val running = NvisMacroEngine.isRunning(macro.id)
                val sizeDp = macro.btnSizeDp.coerceIn(36f, 76f).dp
                val btnW = if (macro.btnShape == "pill") sizeDp * 1.45f else sizeDp
                val btnShape = when (macro.btnShape) {
                    "rounded" -> RoundedCornerShape(12.dp)
                    "pill" -> RoundedCornerShape(50)
                    else -> CircleShape
                }
                val accentColor = Color(0xFF000000L or (macro.btnColorHex and 0xFFFFFFL))
                val halfWPx = with(density) { (btnW / 2f).roundToPx() }
                val halfHPx = with(density) { (sizeDp / 2f).roundToPx() }
                val ox = (macro.btnX / 100f * fullW).roundToInt()
                val oy = (macro.btnY / 100f * fullH).roundToInt()
                Surface(
                    shape = btnShape,
                    color = if (running) accentColor else OpenNowPalette.PanelOverVideo,
                    border = BorderStroke(1.2.dp, if (running) accentColor else accentColor.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                (ox - halfWPx).coerceIn(8, (fullW - halfWPx * 2f).roundToInt().coerceAtLeast(8)),
                                (oy - halfHPx).coerceIn(12, (fullH - halfHPx * 2f).roundToInt().coerceAtLeast(12)),
                            )
                        }
                        .width(btnW)
                        .height(sizeDp)
                        .streamTouchPassthrough("nvis-macro-${macro.id}")
                        .alpha(if (cfg.btnAutoFade && !running) (macro.btnOpacity * 0.78f).coerceIn(0.35f, 1f) else macro.btnOpacity.coerceIn(0.35f, 1f))
                        .pointerInput(macro.id, macro.mode) {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                                if (macro.mode == NvisMacroMode.Hold) {
                                    NvisMacroEngine.start(macro, cfg.macroHumanCadence, cfg.macroMicroBreakEvery)
                                    waitForUpOrCancellation()
                                    NvisMacroEngine.stop(macro.id)
                                } else {
                                    val up = waitForUpOrCancellation()
                                    if (up != null) {
                                        NvisMacroEngine.toggle(macro, cfg.macroHumanCadence, cfg.macroMicroBreakEvery)
                                    }
                                }
                            }
                        },
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                        Text(
                            macro.name.take(if (macro.btnShape == "pill") 8 else 5),
                            color = if (running) OpenNowPalette.OnAccent else OpenNowPalette.TextPrimary,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        // 1b. Interactive Macro Layout Editor Overlay (Drag buttons & step targets directly on game!)
        if (isStreaming && NvisAssistStore.editingMacroLayout) {
            NvisMacroLayoutEditorOverlay(
                context = context,
                fullW = fullW,
                fullH = fullH,
                onDone = { NvisAssistStore.editingMacroLayout = false },
            )
        }

        // 1c. Floating Mini Lyre Music Bar
        if (isStreaming && cfg.lyreFloatingBar && !NvisAssistStore.lyreBarDismissed &&
            !macrosHidden && NvisLyreEngine.currentSong != null && !NvisLyreEngine.calibratingGrid
        ) {
            NvisLyreFloatingBarOverlay(
                onOpenControls = onOpenControls,
                onDismissBar = { NvisAssistStore.lyreBarDismissed = true },
            )
        }

        // 2. Floating Quick Ball (1-tap ALWAYS opens Stream Controls; drag moves it)
        if (isStreaming && cfg.quickBall && !menuHidden) {
            val ballSizeDp = 46.dp
            val ballSizePx = with(density) { ballSizeDp.roundToPx() }
            val maxX = (fullW - ballSizePx - 8f).roundToInt().coerceAtLeast(8)
            val maxY = (fullH - ballSizePx - 16f).roundToInt().coerceAtLeast(16)
            var dragging by remember { mutableStateOf(false) }
            val alpha by animateFloatAsState(
                targetValue = if (dragging || !cfg.btnAutoFade) 0.96f else 0.72f,
                label = "quick-ball-alpha",
            )
            val bx = (cfg.quickBallX / 100f * fullW).roundToInt().coerceIn(8, maxX)
            val by = (cfg.quickBallY / 100f * fullH).roundToInt().coerceIn(16, maxY)
            Surface(
                shape = CircleShape,
                color = OpenNowPalette.PanelOverVideo,
                border = BorderStroke(1.5.dp, OpenNowPalette.AccentDefault.copy(alpha = 0.70f)),
                modifier = Modifier
                    .offset { IntOffset(bx, by) }
                    .size(ballSizeDp)
                    .streamTouchPassthrough("nvis-quick-ball")
                    .alpha(alpha)
                    .pointerInput(fullW, fullH, touchSlop) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val downPos = down.position
                            var moved = false
                            drag(down.id) { change ->
                                val delta = change.positionChange()
                                if (!moved && (change.position - downPos).getDistance() >= touchSlop) {
                                    moved = true
                                    dragging = true
                                }
                                if (moved) {
                                    change.consume()
                                    NvisAssistStore.update(context) { cur ->
                                        cur.copy(
                                            quickBallX = (cur.quickBallX + delta.x / fullW * 100f).coerceIn(1f, 92f),
                                            quickBallY = (cur.quickBallY + delta.y / fullH * 100f).coerceIn(4f, 88f),
                                        )
                                    }
                                }
                            }
                            dragging = false
                            if (!moved) {
                                onOpenControls()
                            } else if (cfg.btnEdgeSnap) {
                                NvisAssistStore.update(context) { cur ->
                                    cur.copy(quickBallX = if (cur.quickBallX < 50f) 2f else 90f)
                                }
                            }
                        }
                    },
            ) {
                Box(contentAlignment = Alignment.Center) {
                    OpenNowAppIcon(size = 26.dp)
                }
            }
        }

        // 3. Lyre 3x7 Grid Calibration Overlay
        if (isStreaming && NvisLyreEngine.calibratingGrid) {
            NvisLyreGridCalibrationOverlay(context = context) {
                NvisLyreEngine.calibratingGrid = false
            }
        }

        // 4. Touch Lock Overlay
        if (isStreaming && NvisAssistStore.touchLocked) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.02f))
                    .combinedClickable(
                        onClick = {},
                        onLongClick = {
                            NvisAssistStore.touchLocked = false
                            NvisAssistStore.toastText = "Touch Unlocked"
                        },
                    ),
                contentAlignment = Alignment.BottomCenter,
            ) {
                Surface(
                    shape = CircleShape,
                    color = OpenNowPalette.PanelOverVideo,
                    border = BorderStroke(1.dp, OpenNowPalette.PanelHairline),
                    modifier = Modifier.padding(bottom = 26.dp),
                ) {
                    Row(
                        Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.Lock, null, tint = OpenNowPalette.AccentDefault, modifier = Modifier.size(16.dp))
                        Text("Hold screen to unlock", color = OpenNowPalette.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // 5. AFK Blackout Overlay
        if (isStreaming && NvisAssistStore.afkBlackout) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .combinedClickable(
                        onClick = {},
                        onDoubleClick = { NvisAssistStore.afkBlackout = false },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.NightsStay, null, tint = OpenNowPalette.AccentDefault, modifier = Modifier.size(34.dp))
                    Text("AFK Blackout", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text("Double-tap to wake", color = Color.White.copy(alpha = 0.5f), fontSize = 12.sp)
                }
            }
        }

        // 6. Toast Pill (suppressed during clean capture / recording)
        if (!captureHidden) {
            NvisAssistStore.toastText?.let { msg ->
                Surface(
                    shape = CircleShape,
                    color = OpenNowPalette.PanelOverVideo,
                    border = BorderStroke(1.dp, OpenNowPalette.PanelHairline),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 44.dp),
                ) {
                    Text(
                        msg,
                        color = OpenNowPalette.TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun NvisSessionTimerPill(
    limitMin: Int,
    startedAtMs: Long,
    modifier: Modifier = Modifier,
) {
    var nowMs by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    LaunchedEffect(startedAtMs) {
        while (true) {
            delay(1000L)
            nowMs = SystemClock.elapsedRealtime()
        }
    }
    val totalSec = limitMin.coerceIn(15, 600) * 60L
    val elapsedSec = ((nowMs - startedAtMs) / 1000L).coerceAtLeast(0L)
    val remSec = (totalSec - elapsedSec).coerceAtLeast(0L)
    val h = remSec / 3600L
    val m = (remSec % 3600L) / 60L
    val s = remSec % 60L
    val formatted = if (h > 0) String.format(Locale.US, "%d:%02d:%02d", h, m, s) else String.format(Locale.US, "%02d:%02d", m, s)
    val tint = when {
        remSec <= 180L -> OpenNowPalette.StatusPoor
        remSec <= 600L -> OpenNowPalette.StatusFair
        else -> OpenNowPalette.TextPrimary
    }

    Surface(
        shape = CircleShape,
        color = OpenNowPalette.PanelOverVideo,
        border = BorderStroke(1.dp, OpenNowPalette.PanelHairline),
        modifier = modifier,
    ) {
        Row(
            Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(6.dp).clip(CircleShape).background(tint))
            Text(formatted, color = tint, fontSize = 11.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.SemiBold)
        }
    }
}

// MARK: - Game Assist Theme Adapter (In-Stream = Matte Obsidian, Settings = Light/Dark MaterialTheme)

private val LocalNvisInStream = compositionLocalOf { false }

@Composable
private fun nvisCardBg(): Color =
    if (LocalNvisInStream.current) OpenNowPalette.PanelRowRest else MaterialTheme.colorScheme.surface

@Composable
private fun nvisInnerBg(): Color =
    if (LocalNvisInStream.current) OpenNowPalette.Panel else MaterialTheme.colorScheme.surfaceVariant

@Composable
private fun nvisText(): Color =
    if (LocalNvisInStream.current) OpenNowPalette.TextPrimary else MaterialTheme.colorScheme.onSurface

@Composable
private fun nvisTextMuted(): Color =
    if (LocalNvisInStream.current) OpenNowPalette.TextMuted else MaterialTheme.colorScheme.onSurfaceVariant

@Composable
private fun nvisBorder(): Color =
    if (LocalNvisInStream.current) OpenNowPalette.PanelHairline else MaterialTheme.colorScheme.outlineVariant

@Composable
private fun nvisAccent(): Color =
    if (LocalNvisInStream.current) OpenNowPalette.AccentDefault else MaterialTheme.colorScheme.primary

@Composable
private fun nvisOnAccent(): Color =
    if (LocalNvisInStream.current) OpenNowPalette.OnAccent else MaterialTheme.colorScheme.onPrimary

// MARK: - Game Assist Panel (4 Clean Sub-Tabs: Display / Controls / Macro / Lyre)

private enum class AssistSubTab(@androidx.annotation.StringRes val labelRes: Int) {
    Display(R.string.assist_tab_display),
    Controls(R.string.assist_tab_controls),
    Macro(R.string.assist_tab_macro),
    Lyre(R.string.assist_tab_lyre),
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun NvisGameAssistPanel(
    inStream: Boolean = false,
    onClosePanel: (() -> Unit)? = null,
) {
    CompositionLocalProvider(LocalNvisInStream provides inStream) {
        NvisGameAssistPanelContent(inStream = inStream, onClosePanel = onClosePanel)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NvisGameAssistPanelContent(
    inStream: Boolean,
    onClosePanel: (() -> Unit)?,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) { NvisAssistStore.ensureLoaded(context) }
    val cfg = NvisAssistStore.config
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var lyreQuery by rememberSaveable { mutableStateOf("") }
    var expandedMacroId by rememberSaveable { mutableStateOf<String?>(null) }
    var macroScopeFilter by rememberSaveable { mutableIntStateOf(0) } // 0=All, 1=This Game, 2=Global
    var presetMenuOpen by remember { mutableStateOf(false) }
    var showMacroImportDialog by remember { mutableStateOf(false) }
    var macroImportDraft by remember { mutableStateOf("") }
    var showImportDialog by remember { mutableStateOf(false) }
    var importDraft by remember { mutableStateOf("") }

    fun tr(en: String, vi: String, zh: String = en) = NvisAssistStore.tr(en, vi, zh)

    if (showMacroImportDialog) {
        AlertDialog(
            onDismissRequest = { showMacroImportDialog = false },
            containerColor = nvisCardBg(),
            title = { Text(tr("Import Macro JSON", "Nhập Macro JSON", "导入宏 JSON"), color = nvisText()) },
            text = {
                OutlinedTextField(
                    value = macroImportDraft,
                    onValueChange = { macroImportDraft = it },
                    placeholder = { Text("{\"name\":\"Skip\",...}", fontSize = 11.sp) },
                    modifier = Modifier.fillMaxWidth().height(140.dp),
                    textStyle = MaterialTheme.typography.bodySmall.copy(color = nvisText(), fontFamily = FontFamily.Monospace),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val newId = NvisAssistStore.importSingleMacro(context, macroImportDraft)
                    if (newId != null) {
                        expandedMacroId = newId
                        showMacroImportDialog = false
                    }
                }) { Text(tr("Import", "Nhập", "导入"), color = nvisAccent()) }
            },
            dismissButton = {
                TextButton(onClick = { showMacroImportDialog = false }) { Text(tr("Cancel", "Hủy", "取消"), color = nvisTextMuted()) }
            },
        )
    }

    if (showImportDialog) {
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            containerColor = nvisCardBg(),
            title = { Text(tr("Import Config JSON", "Nhập cấu hình JSON", "导入配置 JSON"), color = nvisText()) },
            text = {
                OutlinedTextField(
                    value = importDraft,
                    onValueChange = { importDraft = it },
                    placeholder = { Text("{ ... }", fontFamily = FontFamily.Monospace) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 140.dp, max = 240.dp),
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace, color = nvisText()),
                )
            },
            confirmButton = {
                Button(
                    onClick = { if (NvisAssistStore.importConfigJson(context, importDraft)) showImportDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = nvisAccent(), contentColor = nvisOnAccent()),
                ) { Text(tr("Apply", "Áp dụng", "应用")) }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) { Text(tr("Cancel", "Hủy", "取消"), color = nvisTextMuted()) }
            },
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        // Compact 32dp segmented switcher matching iOS
        Row(
            Modifier
                .fillMaxWidth()
                .height(32.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(nvisInnerBg())
                .padding(2.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            val tabLabels = listOf(
                tr("Display", "Hiển thị", "画面"),
                tr("Controls", "Điều khiển", "操控"),
                "Macro",
                "Lyre",
            )
            tabLabels.forEachIndexed { idx, lbl ->
                val active = selectedTab == idx
                Surface(
                    onClick = { selectedTab = idx },
                    shape = RoundedCornerShape(7.dp),
                    color = if (active) nvisCardBg() else Color.Transparent,
                    shadowElevation = if (active && !inStream) 1.dp else 0.dp,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            lbl,
                            color = if (active) nvisText() else nvisTextMuted(),
                            fontSize = 11.sp,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        when (selectedTab) {
            0 -> {
                // Display Tab: 2x2 Quick Modes + Dropdown 24 Studio Filters + Tight Sliders
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        NvisModeButton(tr("Balanced", "Cân bằng", "均衡"), Modifier.weight(1f)) { NvisAssistStore.applyQuickMode(context, "balanced") }
                        NvisModeButton(tr("Cinema", "Điện ảnh", "电影"), Modifier.weight(1f)) { NvisAssistStore.applyQuickMode(context, "cinema") }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        NvisModeButton(tr("Co-op Lyre", "Đàn Lyre", "协奏琴"), Modifier.weight(1f)) {
                            NvisAssistStore.applyQuickMode(context, "lyre")
                            if (inStream) onClosePanel?.invoke()
                        }
                        NvisModeButton(tr("AFK Eco", "Tiết kiệm", "省电"), Modifier.weight(1f)) { NvisAssistStore.applyQuickMode(context, "afk") }
                    }
                    if (inStream) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            NvisModeButton(tr("AFK Blackout", "Màn đen AFK", "息屏挂机"), Modifier.weight(1f)) {
                                NvisAssistStore.afkBlackout = true
                                onClosePanel?.invoke()
                            }
                            NvisModeButton(tr("Touch Lock", "Khóa chạm", "防误触锁"), Modifier.weight(1f)) {
                                NvisAssistStore.touchLocked = true
                                onClosePanel?.invoke()
                            }
                        }
                    }
                }

                NvisCard(
                    title = tr("Color Preset", "Bộ lọc màu", "色彩预设"),
                    icon = Icons.Rounded.Tune,
                    trailing = {
                        Text(
                            tr("Reset", "Đặt lại", "重置"),
                            color = nvisAccent(),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.clickable { NvisAssistStore.resetPicture(context) }.padding(horizontal = 4.dp, vertical = 2.dp),
                        )
                    },
                ) {
                    val activePreset = NvisFilters.byId(cfg.fxPresetId)
                    NvisDropdownRow(
                        label = tr("Preset (${NvisFilters.all.size})", "Bộ lọc (${NvisFilters.all.size})", "预设 (${NvisFilters.all.size})"),
                        selectedText = activePreset.name,
                        options = NvisFilters.all.map { it.id to it.name },
                        onSelect = { id -> NvisAssistStore.applyPreset(context, id) },
                    )
                    NvisSliderRow(tr("Brightness", "Độ sáng", "亮度"), cfg.fxBrightness, -0.35f..0.35f, String.format(Locale.US, "%+.0f%%", cfg.fxBrightness * 100f)) { v ->
                        NvisAssistStore.update(context) { it.copy(fxBrightness = v) }
                    }
                    NvisSliderRow(tr("Contrast", "Tương phản", "对比度"), cfg.fxContrast, 0.6f..1.6f, "${(cfg.fxContrast * 100).toInt()}%") { v ->
                        NvisAssistStore.update(context) { it.copy(fxContrast = v) }
                    }
                    NvisSliderRow(tr("Saturation", "Bão hòa", "饱和度"), cfg.fxSaturation, 0f..2f, "${(cfg.fxSaturation * 100).toInt()}%") { v ->
                        NvisAssistStore.update(context) { it.copy(fxSaturation = v) }
                    }
                    NvisSliderRow(tr("Tint Strength", "Phủ sắc", "色调"), cfg.fxTintAlpha, 0f..0.35f, "${(cfg.fxTintAlpha * 100).toInt()}%") { v ->
                        NvisAssistStore.update(context) { it.copy(fxTintAlpha = v) }
                    }
                    NvisSliderRow(tr("Vignette", "Tối góc", "暗角"), cfg.fxVignette, 0f..0.50f, "${(cfg.fxVignette * 100).toInt()}%") { v ->
                        NvisAssistStore.update(context) { it.copy(fxVignette = v) }
                    }
                    NvisSliderRow(tr("OLED Dimmer", "Làm tối OLED", "OLED降亮"), cfg.oledDim, 0f..0.75f, "${(cfg.oledDim * 100).toInt()}%") { v ->
                        NvisAssistStore.update(context) { it.copy(oledDim = v) }
                    }
                }
            }

            1 -> {
                // Controls Tab: Gyro Aim + Crosshair Dropdown + Gestures + Unstick + Language + JSON Backup
                NvisCard(title = tr("Aim & Crosshair", "Ngắm & Tâm ngắm", "瞄准与准星"), icon = Icons.Rounded.Bolt) {
                    NvisSwitchRow(tr("Gyro Motion Aim", "Ngắm bằng con quay (Gyro)", "陀螺仪瞄准"), cfg.gyroAim) { on ->
                        NvisAssistStore.update(context) { it.copy(gyroAim = on) }
                    }
                    if (cfg.gyroAim) {
                        NvisSliderRow(tr("Sensitivity", "Độ nhạy", "灵敏度"), cfg.gyroSens, 0.3f..4.0f, String.format(Locale.US, "%.1f×", cfg.gyroSens)) { v ->
                            NvisAssistStore.update(context) { it.copy(gyroSens = v) }
                        }
                        NvisSliderRow(tr("Smoothing", "Làm mượt", "平滑"), cfg.gyroSmoothing, 0.1f..0.9f, "${(cfg.gyroSmoothing * 100).toInt()}%") { v ->
                            NvisAssistStore.update(context) { it.copy(gyroSmoothing = v) }
                        }
                        NvisSliderRow(tr("Deadzone", "Vùng chết", "死区"), cfg.gyroDeadzone, 0f..0.8f, String.format(Locale.US, "%.2f", cfg.gyroDeadzone)) { v ->
                            NvisAssistStore.update(context) { it.copy(gyroDeadzone = v) }
                        }
                        NvisSwitchRow(tr("Invert Y-Axis", "Đảo trục dọc Y", "反转 Y 轴"), cfg.gyroInvertY) { on ->
                            NvisAssistStore.update(context) { it.copy(gyroInvertY = on) }
                        }
                    }
                    HorizontalDivider(color = nvisBorder(), thickness = 0.5.dp)
                    NvisDropdownRow(
                        label = tr("Crosshair", "Tâm ngắm", "准星"),
                        selectedText = cfg.crosshairStyle.uppercase(Locale.US),
                        options = listOf("off", "dot", "cross", "circle", "tcross").map { it to it.uppercase(Locale.US) },
                        onSelect = { st -> NvisAssistStore.update(context) { it.copy(crosshairStyle = st) } },
                    )
                    if (cfg.crosshairStyle != "off") {
                        NvisSliderRow(tr("Size", "Kích thước", "大小"), cfg.crosshairSize, 6f..36f, "${cfg.crosshairSize.toInt()}dp") { v ->
                            NvisAssistStore.update(context) { it.copy(crosshairSize = v) }
                        }
                        NvisSliderRow(tr("Opacity", "Độ mờ", "透明度"), cfg.crosshairOpacity, 0.25f..1f, "${(cfg.crosshairOpacity * 100).toInt()}%") { v ->
                            NvisAssistStore.update(context) { it.copy(crosshairOpacity = v) }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(tr("Color", "Màu sắc", "颜色"), color = nvisTextMuted(), fontSize = 11.5.sp)
                            Spacer(Modifier.weight(1f))
                            NvisFilters.crosshairColors.forEach { (_, hex) ->
                                val active = cfg.crosshairColor == hex
                                Box(
                                    Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(Color(hex))
                                        .border(if (active) 2.5.dp else 1.dp, nvisText().copy(alpha = if (active) 1f else 0.45f), CircleShape)
                                        .clickable { NvisAssistStore.update(context) { it.copy(crosshairColor = hex) } },
                                )
                            }
                        }
                    }
                }

                NvisCard(title = tr("Session & Protection", "Phiên chơi & Bảo vệ", "会话与保护"), icon = Icons.Rounded.TouchApp) {
                    NvisSwitchRow(tr("3-Finger Double-Tap", "Chạm đúp 3 ngón", "三指双击"), cfg.threeFingerToggleUi) { on ->
                        NvisAssistStore.update(context) { it.copy(threeFingerToggleUi = on) }
                    }
                    if (cfg.threeFingerToggleUi) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            NvisChoicePill(
                                label = tr("Open Menu", "Mở Menu", "打开菜单"),
                                selected = cfg.threeFingerAction == NvisGestureAction.OPEN_MENU,
                                modifier = Modifier.weight(1f),
                                onClick = { NvisAssistStore.update(context) { it.copy(threeFingerAction = NvisGestureAction.OPEN_MENU) } },
                            )
                            NvisChoicePill(
                                label = tr("Toggle UI", "Ẩn/Hiện UI", "隐藏界面"),
                                selected = cfg.threeFingerAction == NvisGestureAction.TOGGLE_UI,
                                modifier = Modifier.weight(1f),
                                onClick = { NvisAssistStore.update(context) { it.copy(threeFingerAction = NvisGestureAction.TOGGLE_UI) } },
                            )
                        }
                    }
                    NvisSwitchRow(tr("Keep Macros When UI Hidden", "Giữ nút Macro khi ẩn Menu", "隐藏菜单时保留宏按钮"), cfg.keepMacrosWhenUiHidden) { on ->
                        NvisAssistStore.update(context) { it.copy(keepMacrosWhenUiHidden = on) }
                    }
                    NvisSwitchRow(tr("Hide UI When Capturing", "Ẩn Menu & nút khi chụp/quay", "录屏/截图时隐藏界面与按钮"), cfg.hideUiWhenCapturing) { on ->
                        NvisAssistStore.update(context) { it.copy(hideUiWhenCapturing = on) }
                    }
                    if (inStream) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Surface(
                                onClick = {
                                    NvisAssistStore.captureCleanMode = false
                                    NvisAssistStore.uiHiddenByGesture = true
                                    NvisAssistStore.toastText = if (cfg.keepMacrosWhenUiHidden) {
                                        tr("Menu Hidden (Macros kept · 3-finger double-tap)", "Đã ẩn Menu (giữ Macro · chạm đúp 3 ngón)", "菜单已隐藏（保留宏 · 三指双击显示）")
                                    } else {
                                        tr("UI Hidden · 3-finger double-tap to show", "Đã ẩn UI (chạm đúp 3 ngón để hiện)", "界面已隐藏（三指双击显示）")
                                    }
                                    onClosePanel?.invoke()
                                },
                                shape = RoundedCornerShape(9.dp),
                                color = nvisInnerBg(),
                                modifier = Modifier.weight(1f),
                            ) {
                                Row(
                                    Modifier.padding(vertical = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(Icons.Rounded.VisibilityOff, null, tint = nvisText(), modifier = Modifier.size(14.dp))
                                    Text(tr("Hide Menu", "Ẩn Menu", "隐藏菜单"), color = nvisText(), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                            Surface(
                                onClick = {
                                    NvisAssistStore.enterCleanCaptureMode()
                                    onClosePanel?.invoke()
                                },
                                shape = RoundedCornerShape(9.dp),
                                color = nvisAccent().copy(alpha = 0.16f),
                                modifier = Modifier.weight(1f),
                            ) {
                                Row(
                                    Modifier.padding(vertical = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(Icons.Rounded.NightsStay, null, tint = nvisAccent(), modifier = Modifier.size(14.dp))
                                    Text(tr("Clean Capture", "Chụp/Quay sạch", "纯净录屏"), color = nvisAccent(), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                    NvisSwitchRow(tr("Floating Quick Ball", "Nút nổi Quick Ball", "悬浮球"), cfg.quickBall) { on ->
                        NvisAssistStore.update(context) { it.copy(quickBall = on) }
                    }
                    NvisSwitchRow(tr("Session Countdown", "Đếm ngược phiên chơi", "会话倒计时"), cfg.sessionTimer) { on ->
                        NvisAssistStore.update(context) { it.copy(sessionTimer = on) }
                    }
                    if (cfg.sessionTimer) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.weight(1f)) {
                                NvisDropdownRow(
                                    label = tr("Limit", "Giới hạn", "时长"),
                                    selectedText = when (cfg.sessionLimitMin) { 60 -> "60m"; 180 -> "3h"; 360 -> "6h"; else -> "8h" },
                                    options = listOf("60" to "60m", "180" to "3h", "360" to "6h", "480" to "8h"),
                                    onSelect = { raw -> raw.toIntOrNull()?.let { m -> NvisAssistStore.update(context) { it.copy(sessionLimitMin = m) } } },
                                )
                            }
                            Surface(
                                onClick = { NvisAssistStore.resetSessionTimer() },
                                shape = RoundedCornerShape(8.dp),
                                color = nvisInnerBg(),
                            ) {
                                Text(tr("Reset", "Đặt lại", "重置"), color = nvisText(), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp))
                            }
                        }
                    }
                    NvisSwitchRow(tr("Anti-AFK Guard", "Chống ngắt AFK", "防挂机"), cfg.afkGuard) { on ->
                        NvisAssistStore.update(context) { it.copy(afkGuard = on) }
                    }
                    HorizontalDivider(color = nvisBorder(), thickness = 0.5.dp)
                    Surface(
                        onClick = { NvisAssistStore.unstickInput() },
                        shape = RoundedCornerShape(9.dp),
                        color = OpenNowPalette.StatusFair.copy(alpha = 0.16f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            Modifier.padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.PanTool, null, tint = OpenNowPalette.StatusFair, modifier = Modifier.size(14.dp))
                            Text(tr("Unstick Touch", "Gỡ kẹt chạm", "解除卡触"), color = OpenNowPalette.StatusFair, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    NvisDropdownRow(
                        label = tr("Language", "Ngôn ngữ", "语言"),
                        selectedText = when (cfg.assistLang) { "vi" -> "Tiếng Việt"; "en" -> "English"; "zh" -> "中文"; else -> "Auto" },
                        options = listOf("auto" to "Auto", "vi" to "Tiếng Việt", "en" to "English", "zh" to "中文"),
                        onSelect = { lang -> NvisAssistStore.update(context) { it.copy(assistLang = lang) } },
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            onClick = {
                                val cm = context.getSystemService(ClipboardManager::class.java)
                                cm?.setPrimaryClip(ClipData.newPlainText("NvisNOW Assist Config", NvisAssistStore.exportConfigJson()))
                                NvisAssistStore.toastText = tr("JSON copied", "Đã sao chép JSON", "已复制 JSON")
                            },
                            shape = RoundedCornerShape(8.dp),
                            color = nvisInnerBg(),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(tr("Copy JSON", "Sao chép JSON", "复制 JSON"), color = nvisText(), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 8.dp))
                        }
                        Surface(
                            onClick = {
                                val cm = context.getSystemService(ClipboardManager::class.java)
                                importDraft = cm?.primaryClip?.getItemAt(0)?.text?.toString().orEmpty()
                                showImportDialog = true
                            },
                            shape = RoundedCornerShape(8.dp),
                            color = nvisInnerBg(),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(tr("Import JSON", "Nhập JSON", "导入 JSON"), color = nvisAccent(), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 8.dp))
                        }
                    }
                }
            }

            2 -> {
                // Macro Tab: Full iOS Parity — Locked Buttons by default + Edit Layout Overlay + Add/Edit/Delete/Step Editor
                NvisCard(title = tr("Macro Settings", "Cài đặt Macro", "宏设置"), icon = Icons.Rounded.TouchApp) {
                    NvisSwitchRow(tr("Enable Macros", "Bật nút Macro nổi", "启用宏按钮"), cfg.macroEnabled) { on ->
                        if (!on) NvisMacroEngine.stopAll()
                        NvisAssistStore.update(context) { it.copy(macroEnabled = on) }
                    }
                    NvisSwitchRow(tr("Human Cadence", "Nhịp bấm tự nhiên", "拟人节奏"), cfg.macroHumanCadence) { on ->
                        NvisAssistStore.update(context) { it.copy(macroHumanCadence = on) }
                    }
                    if (cfg.macroHumanCadence) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(tr("Micro-Break Every", "Nghỉ ngắn mỗi", "微停顿间隔"), color = nvisTextMuted(), fontSize = 11.5.sp, modifier = Modifier.weight(1f))
                            IconButton(
                                onClick = { NvisAssistStore.update(context) { it.copy(macroMicroBreakEvery = (it.macroMicroBreakEvery - 2).coerceAtLeast(0)) } },
                                modifier = Modifier.size(28.dp),
                            ) { Icon(Icons.Rounded.Remove, null, tint = nvisText(), modifier = Modifier.size(16.dp)) }
                            Text(
                                if (cfg.macroMicroBreakEvery == 0) tr("Off", "Tắt", "关") else "${cfg.macroMicroBreakEvery}",
                                color = nvisText(), fontSize = 11.5.sp, fontFamily = FontFamily.Monospace,
                            )
                            IconButton(
                                onClick = { NvisAssistStore.update(context) { it.copy(macroMicroBreakEvery = (it.macroMicroBreakEvery + 2).coerceAtMost(40)) } },
                                modifier = Modifier.size(28.dp),
                            ) { Icon(Icons.Rounded.Add, null, tint = nvisText(), modifier = Modifier.size(16.dp)) }
                        }
                    }
                    NvisSwitchRow(tr("Edge-Snap Buttons", "Tự dính cạnh", "吸附边缘"), cfg.btnEdgeSnap) { on ->
                        NvisAssistStore.update(context) { it.copy(btnEdgeSnap = on) }
                    }
                    NvisSwitchRow(tr("Auto-Fade Idle", "Tự làm mờ nút", "闲置透明"), cfg.btnAutoFade) { on ->
                        NvisAssistStore.update(context) { it.copy(btnAutoFade = on) }
                    }
                }

                // Edit Layout + Stop All primary actions
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        onClick = {
                            NvisAssistStore.update(context) { it.copy(macroEnabled = true) }
                            if (inStream) {
                                NvisAssistStore.editingMacroLayout = true
                                onClosePanel?.invoke()
                            } else {
                                NvisAssistStore.toastText = tr("Launch a game to edit positions", "Vào game để kéo vị trí nút", "进入游戏后拖动布局")
                            }
                        },
                        shape = RoundedCornerShape(10.dp),
                        color = nvisAccent(),
                        modifier = Modifier.weight(1f),
                    ) {
                        Row(
                            Modifier.padding(vertical = 9.dp),
                            horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.ViewInAr, null, tint = nvisOnAccent(), modifier = Modifier.size(15.dp))
                            Text(tr("Edit Layout", "Chỉnh bố cục", "编辑布局"), color = nvisOnAccent(), fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Surface(
                        onClick = { NvisMacroEngine.stopAll() },
                        shape = RoundedCornerShape(10.dp),
                        color = OpenNowPalette.ErrorContainer.copy(alpha = 0.85f),
                        modifier = Modifier.weight(1f),
                    ) {
                        Row(
                            Modifier.padding(vertical = 9.dp),
                            horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.Stop, null, tint = OpenNowPalette.OnErrorContainer, modifier = Modifier.size(15.dp))
                            Text(tr("Stop All", "Dừng tất cả", "全部停止"), color = OpenNowPalette.OnErrorContainer, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                // Scope Filter + Preset + Import + Undo/Redo + Add Macro
                val filteredMacros = cfg.macros.filter { m ->
                    when (macroScopeFilter) {
                        1 -> m.gameScope == NvisAssistStore.activeGameKey
                        2 -> m.gameScope.isBlank() || m.gameScope == "global"
                        else -> true
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    NvisChoicePill(tr("All (${cfg.macros.size})", "Tất cả (${cfg.macros.size})", "全部 (${cfg.macros.size})"), macroScopeFilter == 0, Modifier.weight(1f)) { macroScopeFilter = 0 }
                    NvisChoicePill(tr("Game", "Game này", "当前"), macroScopeFilter == 1, Modifier.weight(1f)) { macroScopeFilter = 1 }
                    NvisChoicePill(tr("Global", "Toàn cục", "全局"), macroScopeFilter == 2, Modifier.weight(1f)) { macroScopeFilter = 2 }
                }

                Row(Modifier.fillMaxWidth().padding(horizontal = 2.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Box {
                        Surface(
                            onClick = { presetMenuOpen = true },
                            shape = CircleShape,
                            color = nvisInnerBg(),
                            border = BorderStroke(0.75.dp, nvisBorder()),
                        ) {
                            Row(Modifier.padding(horizontal = 9.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                Icon(Icons.Rounded.AutoAwesome, null, tint = nvisAccent(), modifier = Modifier.size(13.dp))
                                Text(tr("Presets", "Mẫu", "预设"), color = nvisText(), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        DropdownMenu(expanded = presetMenuOpen, onDismissRequest = { presetMenuOpen = false }, containerColor = nvisCardBg()) {
                            NvisMacroPresets.all.forEach { def ->
                                DropdownMenuItem(
                                    text = { Text(NvisMacroPresets.title(def), color = nvisText(), fontSize = 12.sp) },
                                    onClick = {
                                        presetMenuOpen = false
                                        expandedMacroId = NvisAssistStore.addMacroFromPreset(context, def.id)
                                    },
                                )
                            }
                        }
                    }
                    Surface(
                        onClick = {
                            val cm = context.getSystemService(ClipboardManager::class.java)
                            macroImportDraft = cm?.primaryClip?.getItemAt(0)?.text?.toString().orEmpty()
                            showMacroImportDialog = true
                        },
                        shape = CircleShape,
                        color = nvisInnerBg(),
                        border = BorderStroke(0.75.dp, nvisBorder()),
                    ) {
                        Text(tr("Import", "Nhập", "导入"), color = nvisText(), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp))
                    }
                    Spacer(Modifier.weight(1f))
                    if (NvisMacroHistory.undoCount > 0) {
                        Surface(
                            onClick = { NvisAssistStore.undoMacros(context) },
                            shape = CircleShape,
                            color = nvisInnerBg(),
                        ) {
                            Text("↶", color = nvisText(), fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp))
                        }
                    }
                    if (NvisMacroHistory.redoCount > 0) {
                        Surface(
                            onClick = { NvisAssistStore.redoMacros(context) },
                            shape = CircleShape,
                            color = nvisInnerBg(),
                        ) {
                            Text("↷", color = nvisText(), fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp))
                        }
                    }
                    Surface(
                        onClick = { expandedMacroId = NvisAssistStore.addMacro(context) },
                        shape = CircleShape,
                        color = nvisAccent().copy(alpha = 0.16f),
                    ) {
                        Row(Modifier.padding(horizontal = 9.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            Icon(Icons.Rounded.Add, null, tint = nvisAccent(), modifier = Modifier.size(14.dp))
                            Text(tr("Add", "Thêm", "新建"), color = nvisAccent(), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                filteredMacros.forEach { macro ->
                    NvisMacroEditorCard(
                        context = context,
                        macro = macro,
                        inStream = inStream,
                        expanded = expandedMacroId == macro.id,
                        onToggleExpand = { expandedMacroId = if (expandedMacroId == macro.id) null else macro.id },
                    )
                }

                Text(
                    tr("Reset Defaults", "Đặt lại mặc định", "恢复默认"),
                    color = nvisTextMuted(),
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().clickable { NvisAssistStore.resetDefaultMacros(context) }.padding(vertical = 6.dp),
                )
            }

            else -> {
                // Lyre Tab: Play Style + Queue Mode + Tags + A-B Loop + Scrub + Floating Mini Bar + Grid
                NvisCard(title = tr("Cloud Lyre Studio", "Đàn Lyre đám mây", "云端协奏琴"), icon = Icons.Rounded.MusicNote) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        Surface(
                            onClick = { scope.launch { NvisAssistStore.syncCloudLyre() } },
                            shape = RoundedCornerShape(9.dp),
                            color = nvisAccent(),
                            modifier = Modifier.weight(1f),
                        ) {
                            Row(Modifier.padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.CloudDownload, null, tint = nvisOnAccent(), modifier = Modifier.size(15.dp))
                                Text(
                                    if (NvisLyreEngine.syncing) tr("Syncing…", "Đang tải…", "同步中…")
                                    else tr("Sync (${NvisLyreEngine.songs.size})", "Đồng bộ (${NvisLyreEngine.songs.size})", "同步 (${NvisLyreEngine.songs.size})"),
                                    color = nvisOnAccent(), fontSize = 11.5.sp, fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                        if (inStream) {
                            Surface(
                                onClick = {
                                    NvisLyreEngine.calibratingGrid = !NvisLyreEngine.calibratingGrid
                                    onClosePanel?.invoke()
                                },
                                shape = RoundedCornerShape(9.dp),
                                color = nvisInnerBg(),
                                border = BorderStroke(1.dp, nvisBorder()),
                            ) {
                                Row(Modifier.padding(horizontal = 10.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.GridOn, null, tint = nvisText(), modifier = Modifier.size(15.dp))
                                    Text(tr("Grid", "Căn lưới", "校准"), color = nvisText(), fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }

                    NvisLyreEngine.currentSong?.let { activeSong ->
                        Surface(shape = RoundedCornerShape(10.dp), color = nvisInnerBg(), modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(activeSong.name, color = nvisText(), fontWeight = FontWeight.SemiBold, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                    IconButton(onClick = { if (NvisLyreEngine.isPlaying) NvisLyreEngine.stop() else NvisLyreEngine.play(activeSong, cfg) }, modifier = Modifier.size(26.dp)) {
                                        Icon(if (NvisLyreEngine.isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow, null, tint = if (NvisLyreEngine.isPlaying) OpenNowPalette.StatusPoor else nvisAccent(), modifier = Modifier.size(16.dp))
                                    }
                                    IconButton(onClick = { NvisLyreEngine.playNext(cfg) }, modifier = Modifier.size(26.dp)) {
                                        Icon(Icons.Rounded.SkipNext, null, tint = nvisAccent(), modifier = Modifier.size(16.dp))
                                    }
                                }
                                Slider(
                                    value = NvisLyreEngine.progress,
                                    onValueChange = { NvisLyreEngine.seekTo(it) },
                                    colors = SliderDefaults.colors(thumbColor = nvisAccent(), activeTrackColor = nvisAccent(), inactiveTrackColor = nvisBorder()),
                                    modifier = Modifier.fillMaxWidth().height(20.dp),
                                )
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    NvisChoicePill("A", NvisLyreEngine.loopAMs != null, Modifier.weight(1f)) { NvisLyreEngine.markLoopA() }
                                    NvisChoicePill("B", NvisLyreEngine.loopBMs != null, Modifier.weight(1f)) { NvisLyreEngine.markLoopB() }
                                    NvisChoicePill(tr("Clear", "Xóa", "清除"), false, Modifier.weight(1f)) { NvisLyreEngine.clearABLoop() }
                                }
                            }
                        }
                    }

                    NvisDropdownRow(
                        label = tr("Play Style", "Phong cách", "演奏风格"),
                        selectedText = NvisLyreEngine.humanPresets.firstOrNull { it.first == cfg.lyreHumanStyle }?.second ?: "Pro",
                        options = NvisLyreEngine.humanPresets,
                        onSelect = { style -> NvisLyreEngine.applyHumanStyle(context, style) },
                    )
                    NvisDropdownRow(
                        label = tr("Queue Mode", "Chế độ phát", "播放模式"),
                        selectedText = when (cfg.lyreQueueMode) { "loopOne" -> tr("Loop One", "Lặp 1 bài", "单曲循环"); "shuffle" -> tr("Shuffle", "Ngẫu nhiên", "随机"); "once" -> tr("Once", "1 lần", "单次"); else -> tr("Loop All", "Lặp tất cả", "列表循环") },
                        options = listOf(
                            "loopAll" to tr("Loop All", "Lặp tất cả", "列表循环"),
                            "loopOne" to tr("Loop One", "Lặp 1 bài", "单曲循环"),
                            "shuffle" to tr("Shuffle", "Ngẫu nhiên", "随机"),
                            "once" to tr("Once", "1 lần", "单次"),
                        ),
                        onSelect = { qm -> NvisAssistStore.update(context) { it.copy(lyreQueueMode = qm) } },
                    )
                    NvisSwitchRow(tr("Floating Mini Bar", "Thanh nhạc nổi", "悬浮音乐条"), cfg.lyreFloatingBar) { on ->
                        NvisAssistStore.lyreBarDismissed = false
                        NvisAssistStore.update(context) { it.copy(lyreFloatingBar = on) }
                    }

                    if (NvisLyreEngine.songs.isNotEmpty()) {
                        val tags = NvisLyreEngine.availableTags()
                        if (tags.size > 1) {
                            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                tags.forEach { tag ->
                                    NvisChoicePill(tag, NvisLyreEngine.activeTag == tag) { NvisLyreEngine.activeTag = tag }
                                }
                            }
                        }
                        OutlinedTextField(
                            value = lyreQuery,
                            onValueChange = { lyreQuery = it },
                            placeholder = { Text(tr("Search songs", "Tìm bài hát", "搜索曲目"), fontSize = 11.5.sp) },
                            leadingIcon = { Icon(Icons.Rounded.Search, null, modifier = Modifier.size(16.dp)) },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodySmall.copy(color = nvisText()),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        val filtered = NvisLyreEngine.songs.filter { song ->
                            (NvisLyreEngine.activeTag == "All" || song.tag == NvisLyreEngine.activeTag) &&
                                (lyreQuery.isBlank() || song.name.contains(lyreQuery, ignoreCase = true))
                        }.take(18)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            filtered.forEach { song ->
                                val isFav = song.id in cfg.lyreFavs
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(nvisInnerBg())
                                        .clickable {
                                            if (inStream) {
                                                NvisAssistStore.lyreBarDismissed = false
                                                NvisLyreEngine.play(song, cfg)
                                            } else {
                                                NvisAssistStore.toastText = tr("Launch a game to play", "Vào game để phát đàn", "进入游戏后演奏")
                                            }
                                        }
                                        .padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, null, tint = nvisAccent(), modifier = Modifier.size(16.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(song.name, color = nvisText(), fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("${song.bpm} BPM · ${song.tag}", color = nvisTextMuted(), fontSize = 9.5.sp)
                                    }
                                    IconButton(
                                        onClick = {
                                            NvisAssistStore.update(context) { cur ->
                                                cur.copy(lyreFavs = if (isFav) cur.lyreFavs - song.id else cur.lyreFavs + song.id)
                                            }
                                        },
                                        modifier = Modifier.size(26.dp),
                                    ) {
                                        Icon(if (isFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, null, tint = if (isFav) Color(0xFFFF453A) else nvisTextMuted(), modifier = Modifier.size(15.dp))
                                    }
                                }
                            }
                        }
                    }

                    NvisSliderRow(tr("Speed", "Tốc độ", "速度"), cfg.lyreSpeed, 0.5f..1.5f, String.format(Locale.US, "%.2f×", cfg.lyreSpeed)) { v ->
                        NvisAssistStore.update(context) { it.copy(lyreSpeed = v) }
                    }
                    NvisSliderRow(tr("Transpose", "Chuyển tông", "移调"), cfg.lyreTranspose.toFloat(), -12f..12f, String.format(Locale.US, "%+d st", cfg.lyreTranspose)) { v ->
                        NvisAssistStore.update(context) { it.copy(lyreTranspose = v.roundToInt()) }
                    }
                    NvisSwitchRow(tr("Two-Thumb Cap", "Giới hạn 2 ngón", "双指限制"), cfg.lyreTwoThumbCap) { on ->
                        NvisAssistStore.update(context) { it.copy(lyreTwoThumbCap = on) }
                    }
                    NvisSwitchRow(tr("Breath Pause", "Nghỉ lấy hơi", "换气停顿"), cfg.lyreBreathPause) { on ->
                        NvisAssistStore.update(context) { it.copy(lyreBreathPause = on) }
                    }
                }
            }
        }
    }
}

@Composable
private fun NvisMacroEditorCard(
    context: Context,
    macro: NvisMacro,
    inStream: Boolean,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
) {
    val cfg = NvisAssistStore.config
    val running = NvisMacroEngine.isRunning(macro.id)
    fun tr(en: String, vi: String, zh: String = en) = NvisAssistStore.tr(en, vi, zh)
    fun mutate(fn: (NvisMacro) -> NvisMacro) {
        NvisAssistStore.update(context) { cur ->
            cur.copy(macros = cur.macros.map { if (it.id == macro.id) fn(it) else it })
        }
    }

    Surface(
        shape = RoundedCornerShape(11.dp),
        color = nvisCardBg(),
        border = BorderStroke(0.75.dp, if (running) nvisAccent().copy(alpha = 0.6f) else nvisBorder()),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(horizontal = 10.dp, vertical = 7.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    Modifier.weight(1f).clickable(onClick = onToggleExpand),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null, tint = nvisTextMuted(), modifier = Modifier.size(16.dp))
                    Column(Modifier.weight(1f)) {
                        Text(macro.name, color = nvisText(), fontWeight = FontWeight.SemiBold, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${macro.mode.name.uppercase(Locale.US)} · ${macro.steps.size} step · ${macro.interval.toInt()}ms", color = nvisTextMuted(), fontSize = 10.sp)
                    }
                }
                if (inStream) {
                    IconButton(
                        onClick = { NvisMacroEngine.toggle(macro, cfg.macroHumanCadence, cfg.macroMicroBreakEvery) },
                        modifier = Modifier.size(28.dp),
                    ) {
                        Icon(if (running) Icons.Rounded.Stop else Icons.Rounded.PlayArrow, null, tint = if (running) OpenNowPalette.StatusPoor else nvisAccent(), modifier = Modifier.size(17.dp))
                    }
                }
                Switch(
                    checked = macro.on,
                    onCheckedChange = { en ->
                        if (!en) NvisMacroEngine.stop(macro.id)
                        mutate { it.copy(on = en) }
                    },
                    colors = SwitchDefaults.colors(checkedThumbColor = nvisOnAccent(), checkedTrackColor = nvisAccent()),
                )
            }

            if (expanded) {
                HorizontalDivider(color = nvisBorder(), thickness = 0.5.dp)
                OutlinedTextField(
                    value = macro.name,
                    onValueChange = { name -> mutate { it.copy(name = name) } },
                    label = { Text(tr("Name", "Tên", "名称"), fontSize = 10.sp) },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodySmall.copy(color = nvisText()),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    NvisChoicePill("Toggle", macro.mode == NvisMacroMode.Toggle, Modifier.weight(1f)) { mutate { it.copy(mode = NvisMacroMode.Toggle) } }
                    NvisChoicePill("Hold", macro.mode == NvisMacroMode.Hold, Modifier.weight(1f)) { mutate { it.copy(mode = NvisMacroMode.Hold) } }
                    NvisChoicePill("Once", macro.mode == NvisMacroMode.Once, Modifier.weight(1f)) { mutate { it.copy(mode = NvisMacroMode.Once) } }
                }
                NvisSliderRow(tr("Interval", "Chu kỳ", "间隔"), macro.interval.toFloat(), 15f..2500f, "${macro.interval.toInt()}ms") { v -> mutate { it.copy(interval = v.toDouble()) } }
                NvisSliderRow(tr("Speed", "Tốc độ", "速度"), macro.speed.toFloat(), 0.5f..2.5f, String.format(Locale.US, "%.2f×", macro.speed)) { v -> mutate { it.copy(speed = v.toDouble()) } }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(tr("Loops", "Số vòng", "循环"), color = nvisTextMuted(), fontSize = 11.sp, modifier = Modifier.weight(1f))
                    IconButton(onClick = { mutate { it.copy(loops = (it.loops - 1).coerceAtLeast(0)) } }, modifier = Modifier.size(26.dp)) { Icon(Icons.Rounded.Remove, null, tint = nvisText(), modifier = Modifier.size(14.dp)) }
                    Text(if (macro.loops == 0) "∞" else "${macro.loops}", color = nvisText(), fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                    IconButton(onClick = { mutate { it.copy(loops = (it.loops + 1).coerceAtMost(999)) } }, modifier = Modifier.size(26.dp)) { Icon(Icons.Rounded.Add, null, tint = nvisText(), modifier = Modifier.size(14.dp)) }
                }
                NvisSliderRow(tr("Auto-Stop", "Tự dừng", "自动停"), macro.autoStopMin.toFloat(), 0f..180f, if (macro.autoStopMin == 0) tr("Off", "Tắt", "关") else "${macro.autoStopMin}m") { v -> mutate { it.copy(autoStopMin = v.roundToInt()) } }
                NvisSliderRow(tr("Button Size", "Cỡ nút", "按钮大小"), macro.btnSizeDp, 36f..76f, "${macro.btnSizeDp.toInt()}dp") { v -> mutate { it.copy(btnSizeDp = v) } }
                NvisSliderRow(tr("Opacity", "Độ mờ", "透明度"), macro.btnOpacity, 0.35f..1f, "${(macro.btnOpacity * 100).toInt()}%") { v -> mutate { it.copy(btnOpacity = v) } }

                // Shape & Color
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    NvisMacroPalette.shapes.forEach { (sid, label) ->
                        NvisChoicePill(label, macro.btnShape == sid, Modifier.weight(1f)) { mutate { it.copy(btnShape = sid) } }
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(tr("Color", "Màu", "颜色"), color = nvisTextMuted(), fontSize = 11.sp, modifier = Modifier.weight(1f))
                    NvisMacroPalette.colors.forEach { (_, hex) ->
                        val active = (macro.btnColorHex and 0xFFFFFFL) == (hex and 0xFFFFFFL)
                        Box(
                            Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(Color(hex))
                                .border(if (active) 2.5.dp else 1.dp, nvisText().copy(alpha = if (active) 1f else 0.35f), CircleShape)
                                .clickable { mutate { it.copy(btnColorHex = hex) } },
                        )
                    }
                }

                // Scope & Gamepad Hotkey
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    val isGlobal = macro.gameScope.isBlank() || macro.gameScope == "global"
                    NvisChoicePill(tr("Global", "Toàn cục", "全局"), isGlobal, Modifier.weight(1f)) { mutate { it.copy(gameScope = "global") } }
                    NvisChoicePill(
                        tr("This Game", "Game này", "当前游戏"),
                        !isGlobal,
                        Modifier.weight(1f),
                    ) {
                        val key = NvisAssistStore.activeGameKey.ifBlank { "global" }
                        mutate { it.copy(gameScope = key) }
                    }
                }
                NvisDropdownRow(
                    label = tr("Hotkey", "Phím tắt tay cầm", "手柄快捷键"),
                    selectedText = NvisMacroPalette.hotkeys.firstOrNull { it.first == macro.hotkey }?.second ?: macro.hotkey.ifBlank { "None" },
                    options = NvisMacroPalette.hotkeys,
                    onSelect = { hk -> mutate { it.copy(hotkey = hk) } },
                )

                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(tr("STEPS (${macro.steps.size})", "CÁC BƯỚC (${macro.steps.size})", "步骤 (${macro.steps.size})"), color = nvisTextMuted(), fontSize = 10.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    Text(
                        tr("+ Add Step", "+ Thêm bước", "+ 添加步骤"),
                        color = nvisAccent(),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clickable {
                            NvisMacroHistory.push(cfg.macros)
                            mutate { it.copy(steps = it.steps + NvisMacroStep(t = NvisStepType.Tap, x = 50.0, y = 50.0, hold = 28.0, wait = 60.0)) }
                        }.padding(4.dp),
                    )
                }
                macro.steps.forEachIndexed { sIdx, step ->
                    val stepActive = NvisMacroEngine.runningStepIndex[macro.id] == sIdx
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = nvisInnerBg(),
                        border = if (stepActive) BorderStroke(1.2.dp, nvisAccent()) else null,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("S${sIdx + 1}", color = if (stepActive) nvisAccent() else nvisText(), fontSize = 10.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                Box(Modifier.weight(1f)) {
                                    NvisDropdownRow(
                                        label = "",
                                        selectedText = step.t.shortLabel,
                                        options = NvisStepType.entries.map { it.name to it.shortLabel },
                                        onSelect = { raw ->
                                            val nt = runCatching { NvisStepType.valueOf(raw) }.getOrDefault(NvisStepType.Tap)
                                            NvisMacroHistory.push(cfg.macros)
                                            mutate { m -> m.copy(steps = m.steps.mapIndexed { i, st -> if (i == sIdx) st.copy(t = nt) else st }) }
                                        },
                                    )
                                }
                                if (sIdx > 0) {
                                    IconButton(onClick = { NvisAssistStore.moveStep(context, macro.id, sIdx, sIdx - 1) }, modifier = Modifier.size(22.dp)) {
                                        Icon(Icons.Rounded.ExpandLess, null, tint = nvisTextMuted(), modifier = Modifier.size(14.dp))
                                    }
                                }
                                if (sIdx < macro.steps.lastIndex) {
                                    IconButton(onClick = { NvisAssistStore.moveStep(context, macro.id, sIdx, sIdx + 1) }, modifier = Modifier.size(22.dp)) {
                                        Icon(Icons.Rounded.ExpandMore, null, tint = nvisTextMuted(), modifier = Modifier.size(14.dp))
                                    }
                                }
                                IconButton(onClick = { NvisAssistStore.duplicateStep(context, macro.id, sIdx) }, modifier = Modifier.size(22.dp)) {
                                    Icon(Icons.Rounded.ContentCopy, null, tint = nvisTextMuted(), modifier = Modifier.size(13.dp))
                                }
                                IconButton(
                                    onClick = {
                                        NvisMacroHistory.push(cfg.macros)
                                        mutate { m -> m.copy(steps = m.steps.filterIndexed { i, _ -> i != sIdx }) }
                                    },
                                    modifier = Modifier.size(22.dp),
                                ) { Icon(Icons.Rounded.Delete, null, tint = OpenNowPalette.StatusPoor, modifier = Modifier.size(14.dp)) }
                            }
                            if (step.t != NvisStepType.Wait && step.t != NvisStepType.Repeat) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Box(Modifier.weight(1f)) {
                                        NvisSliderRow("X%", step.x.toFloat(), 0f..100f, "${step.x.toInt()}%") { v ->
                                            mutate { m -> m.copy(steps = m.steps.mapIndexed { i, st -> if (i == sIdx) st.copy(x = v.toDouble()) else st }) }
                                        }
                                    }
                                    Box(Modifier.weight(1f)) {
                                        NvisSliderRow("Y%", step.y.toFloat(), 0f..100f, "${step.y.toInt()}%") { v ->
                                            mutate { m -> m.copy(steps = m.steps.mapIndexed { i, st -> if (i == sIdx) st.copy(y = v.toDouble()) else st }) }
                                        }
                                    }
                                }
                            }
                            if (step.t == NvisStepType.Swipe || step.t == NvisStepType.Elastic || step.t == NvisStepType.Multi) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Box(Modifier.weight(1f)) {
                                        NvisSliderRow("X2%", step.x2.toFloat(), 0f..100f, "${step.x2.toInt()}%") { v ->
                                            mutate { m -> m.copy(steps = m.steps.mapIndexed { i, st -> if (i == sIdx) st.copy(x2 = v.toDouble()) else st }) }
                                        }
                                    }
                                    Box(Modifier.weight(1f)) {
                                        NvisSliderRow("Y2%", step.y2.toFloat(), 0f..100f, "${step.y2.toInt()}%") { v ->
                                            mutate { m -> m.copy(steps = m.steps.mapIndexed { i, st -> if (i == sIdx) st.copy(y2 = v.toDouble()) else st }) }
                                        }
                                    }
                                }
                            }
                            if (step.t == NvisStepType.Area || step.t == NvisStepType.Choice) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Box(Modifier.weight(1f)) {
                                        NvisSliderRow("W%", step.w.toFloat(), 4f..85f, "${step.w.toInt()}%") { v ->
                                            mutate { m -> m.copy(steps = m.steps.mapIndexed { i, st -> if (i == sIdx) st.copy(w = v.toDouble()) else st }) }
                                        }
                                    }
                                    Box(Modifier.weight(1f)) {
                                        NvisSliderRow("H%", step.h.toFloat(), 4f..85f, "${step.h.toInt()}%") { v ->
                                            mutate { m -> m.copy(steps = m.steps.mapIndexed { i, st -> if (i == sIdx) st.copy(h = v.toDouble()) else st }) }
                                        }
                                    }
                                }
                            }
                            if (step.t == NvisStepType.Area) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Box(Modifier.weight(1f)) {
                                        NvisSliderRow(tr("Rows", "Hàng", "行"), step.rows.toFloat(), 1f..8f, "${step.rows}") { v ->
                                            mutate { m -> m.copy(steps = m.steps.mapIndexed { i, st -> if (i == sIdx) st.copy(rows = v.roundToInt()) else st }) }
                                        }
                                    }
                                    Box(Modifier.weight(1f)) {
                                        NvisSliderRow(tr("Cols", "Cột", "列"), step.cols.toFloat(), 1f..8f, "${step.cols}") { v ->
                                            mutate { m -> m.copy(steps = m.steps.mapIndexed { i, st -> if (i == sIdx) st.copy(cols = v.roundToInt()) else st }) }
                                        }
                                    }
                                }
                            }
                            if (step.t == NvisStepType.Choice) {
                                NvisSliderRow(tr("Options", "Số ô", "选项"), step.opts.toFloat(), 2f..8f, "${step.opts}") { v ->
                                    mutate { m -> m.copy(steps = m.steps.mapIndexed { i, st -> if (i == sIdx) st.copy(opts = v.roundToInt()) else st }) }
                                }
                                NvisDropdownRow(
                                    label = tr("Pick", "Chọn ô", "模式"),
                                    selectedText = step.pick.name,
                                    options = NvisBarPick.entries.map { it.name to it.name },
                                    onSelect = { raw ->
                                        val np = runCatching { NvisBarPick.valueOf(raw) }.getOrDefault(NvisBarPick.RandNr)
                                        mutate { m -> m.copy(steps = m.steps.mapIndexed { i, st -> if (i == sIdx) st.copy(pick = np) else st }) }
                                    },
                                )
                            }
                            if (step.t == NvisStepType.Burst) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Box(Modifier.weight(1f)) {
                                        NvisSliderRow(tr("Count", "Số lần", "次数"), step.cnt.toFloat(), 2f..24f, "${step.cnt}") { v ->
                                            mutate { m -> m.copy(steps = m.steps.mapIndexed { i, st -> if (i == sIdx) st.copy(cnt = v.roundToInt()) else st }) }
                                        }
                                    }
                                    Box(Modifier.weight(1f)) {
                                        NvisSliderRow(tr("Spread", "Lệch%", "扩散"), step.spread.toFloat(), 0f..10f, String.format(Locale.US, "%.1f%%", step.spread)) { v ->
                                            mutate { m -> m.copy(steps = m.steps.mapIndexed { i, st -> if (i == sIdx) st.copy(spread = v.toDouble()) else st }) }
                                        }
                                    }
                                }
                            }
                            if (step.t == NvisStepType.Circle) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Box(Modifier.weight(1f)) {
                                        NvisSliderRow(tr("Radius", "Bán kính", "半径"), step.rad.toFloat(), 2f..30f, "${step.rad.toInt()}%") { v ->
                                            mutate { m -> m.copy(steps = m.steps.mapIndexed { i, st -> if (i == sIdx) st.copy(rad = v.toDouble()) else st }) }
                                        }
                                    }
                                    Box(Modifier.weight(1f)) {
                                        NvisSliderRow(tr("Points", "Điểm", "点数"), step.cnt.toFloat(), 6f..24f, "${step.cnt}") { v ->
                                            mutate { m -> m.copy(steps = m.steps.mapIndexed { i, st -> if (i == sIdx) st.copy(cnt = v.roundToInt()) else st }) }
                                        }
                                    }
                                }
                            }
                            if (step.t != NvisStepType.Wait && step.t != NvisStepType.Repeat) {
                                val msVal = if (step.t == NvisStepType.Hold || step.t == NvisStepType.Swipe || step.t == NvisStepType.Elastic || step.t == NvisStepType.Circle) step.dur else step.hold
                                NvisSliderRow(tr("Hold/Dur", "Giữ/Kéo", "持续"), msVal.toFloat(), 12f..2500f, "${msVal.toInt()}ms") { v ->
                                    mutate { m ->
                                        m.copy(steps = m.steps.mapIndexed { i, st ->
                                            if (i != sIdx) st
                                            else if (st.t == NvisStepType.Hold || st.t == NvisStepType.Swipe || st.t == NvisStepType.Elastic || st.t == NvisStepType.Circle) st.copy(dur = v.toDouble())
                                            else st.copy(hold = v.toDouble())
                                        })
                                    }
                                }
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Box(Modifier.weight(1f)) {
                                    NvisSliderRow(tr("Wait", "Chờ", "等待"), step.wait.toFloat(), 0f..2000f, "${step.wait.toInt()}ms") { v ->
                                        mutate { m -> m.copy(steps = m.steps.mapIndexed { i, st -> if (i == sIdx) st.copy(wait = v.toDouble()) else st }) }
                                    }
                                }
                                Box(Modifier.width(92.dp)) {
                                    NvisSliderRow(tr("Rep", "Lặp", "重复"), step.rep.toFloat(), 1f..10f, "×${step.rep}") { v ->
                                        mutate { m -> m.copy(steps = m.steps.mapIndexed { i, st -> if (i == sIdx) st.copy(rep = v.roundToInt()) else st }) }
                                    }
                                }
                            }
                        }
                    }
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    if (inStream) {
                        Surface(
                            onClick = { NvisMacroEngine.runOnce(macro, cfg.macroHumanCadence) },
                            shape = RoundedCornerShape(8.dp),
                            color = nvisAccent().copy(alpha = 0.16f),
                            modifier = Modifier.weight(1f),
                        ) {
                            Row(Modifier.padding(vertical = 7.dp), horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.PlayArrow, null, tint = nvisAccent(), modifier = Modifier.size(13.dp))
                                Text(tr("Test", "Thử", "试跑"), color = nvisAccent(), fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                    Surface(
                        onClick = {
                            val cm = context.getSystemService(ClipboardManager::class.java)
                            cm?.setPrimaryClip(ClipData.newPlainText(macro.name, NvisMacroPortableCodec.encode(macro)))
                            NvisAssistStore.toastText = tr("Macro JSON copied", "Đã sao chép JSON Macro", "已复制宏 JSON")
                        },
                        shape = RoundedCornerShape(8.dp),
                        color = nvisInnerBg(),
                        modifier = Modifier.weight(1f),
                    ) {
                        Row(Modifier.padding(vertical = 7.dp), horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.ContentCopy, null, tint = nvisText(), modifier = Modifier.size(12.dp))
                            Text(tr("JSON", "JSON", "JSON"), color = nvisText(), fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    Surface(
                        onClick = { NvisAssistStore.duplicateMacro(context, macro.id) },
                        shape = RoundedCornerShape(8.dp),
                        color = nvisInnerBg(),
                        modifier = Modifier.weight(1f),
                    ) {
                        Row(Modifier.padding(vertical = 7.dp), horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.ContentCopy, null, tint = nvisText(), modifier = Modifier.size(12.dp))
                            Text(tr("Dup", "Nhân bản", "复制"), color = nvisText(), fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    Surface(
                        onClick = { NvisAssistStore.deleteMacro(context, macro.id) },
                        shape = RoundedCornerShape(8.dp),
                        color = OpenNowPalette.ErrorContainer.copy(alpha = 0.75f),
                        modifier = Modifier.weight(1f),
                    ) {
                        Row(Modifier.padding(vertical = 7.dp), horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Delete, null, tint = OpenNowPalette.OnErrorContainer, modifier = Modifier.size(12.dp))
                            Text(tr("Del", "Xóa", "删除"), color = OpenNowPalette.OnErrorContainer, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NvisMacroLayoutEditorOverlay(
    context: Context,
    fullW: Float,
    fullH: Float,
    onDone: () -> Unit,
) {
    val cfg = NvisAssistStore.config
    val density = LocalDensity.current
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.30f))) {
        // Draggable Macro Trigger Buttons
        cfg.macros.filter { it.on }.forEach { macro ->
            val sizeDp = macro.btnSizeDp.coerceIn(38f, 72f).dp
            val halfPx = with(density) { (sizeDp / 2f).roundToPx() }
            val ox = (macro.btnX / 100f * fullW).roundToInt()
            val oy = (macro.btnY / 100f * fullH).roundToInt()
            Surface(
                shape = CircleShape,
                color = OpenNowPalette.PanelOverVideo,
                border = BorderStroke(2.dp, OpenNowPalette.AccentDefault),
                modifier = Modifier
                    .offset { IntOffset((ox - halfPx).coerceIn(8, (fullW - halfPx * 2f).roundToInt().coerceAtLeast(8)), (oy - halfPx).coerceIn(12, (fullH - halfPx * 2f).roundToInt().coerceAtLeast(12))) }
                    .size(sizeDp)
                    .streamTouchPassthrough("nvis-edit-btn-${macro.id}")
                    .pointerInput(macro.id, fullW, fullH) {
                        detectDragGestures(
                            onDragEnd = {
                                if (cfg.btnEdgeSnap) {
                                    NvisAssistStore.update(context) { cur ->
                                        cur.copy(macros = cur.macros.map { m -> if (m.id == macro.id) m.copy(btnX = if (m.btnX < 50f) 5f else 92f) else m })
                                    }
                                }
                            },
                        ) { change, dragAmount ->
                            change.consume()
                            NvisAssistStore.update(context) { cur ->
                                cur.copy(macros = cur.macros.map { m ->
                                    if (m.id == macro.id) m.copy(
                                        btnX = (m.btnX + dragAmount.x / fullW * 100f).coerceIn(3f, 95f),
                                        btnY = (m.btnY + dragAmount.y / fullH * 100f).coerceIn(6f, 92f),
                                    ) else m
                                })
                            }
                        }
                    },
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(macro.name.take(5), color = OpenNowPalette.AccentDefault, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }

            // Draggable Step Target Handles
            val handleHalf = with(density) { 14.dp.roundToPx() }
            macro.steps.forEachIndexed { sIdx, step ->
                if (step.t != NvisStepType.Wait && step.t != NvisStepType.Repeat) {
                    val sx = (step.x.toFloat() / 100f * fullW).roundToInt()
                    val sy = (step.y.toFloat() / 100f * fullH).roundToInt()
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFF1E90FF).copy(alpha = 0.88f),
                        border = BorderStroke(1.5.dp, Color.White),
                        modifier = Modifier
                            .offset { IntOffset((sx - handleHalf).coerceIn(4, (fullW - handleHalf * 2f).roundToInt().coerceAtLeast(4)), (sy - handleHalf).coerceIn(4, (fullH - handleHalf * 2f).roundToInt().coerceAtLeast(4))) }
                            .size(28.dp)
                            .streamTouchPassthrough("nvis-edit-step-${macro.id}-$sIdx")
                            .pointerInput(macro.id, sIdx, fullW, fullH) {
                                detectDragGestures { change, dragAmount ->
                                    change.consume()
                                    NvisAssistStore.update(context) { cur ->
                                        cur.copy(macros = cur.macros.map { m ->
                                            if (m.id != macro.id) m
                                            else m.copy(steps = m.steps.mapIndexed { idx, st ->
                                                if (idx != sIdx) st
                                                else st.copy(
                                                    x = (st.x + dragAmount.x / fullW * 100.0).coerceIn(2.0, 98.0),
                                                    y = (st.y + dragAmount.y / fullH * 100.0).coerceIn(4.0, 96.0),
                                                )
                                            })
                                        })
                                    }
                                }
                            },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("${sIdx + 1}", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Top Floating Done Bar
        Surface(
            shape = CircleShape,
            color = OpenNowPalette.PanelOverVideo,
            border = BorderStroke(1.dp, OpenNowPalette.PanelHairline),
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 16.dp).streamTouchPassthrough("nvis-edit-done"),
        ) {
            Row(Modifier.padding(start = 14.dp, end = 6.dp, top = 5.dp, bottom = 5.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    NvisAssistStore.tr("Drag buttons & step targets", "Kéo nút & chấm vị trí bước", "拖动按钮与步骤坐标"),
                    color = OpenNowPalette.TextPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold,
                )
                Surface(
                    onClick = onDone,
                    shape = CircleShape,
                    color = OpenNowPalette.AccentDefault,
                ) {
                    Row(Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.Check, null, tint = OpenNowPalette.OnAccent, modifier = Modifier.size(14.dp))
                        Text(NvisAssistStore.tr("Done", "Xong", "完成"), color = OpenNowPalette.OnAccent, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun NvisDropdownRow(
    label: String,
    selectedText: String,
    options: List<Pair<String, String>>,
    onSelect: (String) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (label.isNotBlank()) {
            Text(label, color = nvisText(), fontSize = 12.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Box {
            Surface(
                onClick = { open = true },
                shape = RoundedCornerShape(8.dp),
                color = nvisInnerBg(),
                border = BorderStroke(0.75.dp, nvisBorder()),
            ) {
                Row(
                    Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(selectedText, color = nvisAccent(), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Icon(Icons.Rounded.ArrowDropDown, null, tint = nvisAccent(), modifier = Modifier.size(16.dp))
                }
            }
            DropdownMenu(
                expanded = open,
                onDismissRequest = { open = false },
                containerColor = nvisCardBg(),
            ) {
                options.forEach { (id, title) ->
                    DropdownMenuItem(
                        text = { Text(title, color = nvisText(), fontSize = 12.sp) },
                        onClick = {
                            open = false
                            onSelect(id)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun NvisCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = nvisCardBg(),
        border = if (LocalNvisInStream.current) BorderStroke(0.75.dp, nvisBorder()) else null,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(icon, null, tint = nvisAccent(), modifier = Modifier.size(15.dp))
                Text(title, color = nvisText(), fontWeight = FontWeight.SemiBold, fontSize = 12.sp, modifier = Modifier.weight(1f))
                trailing?.invoke()
            }
            content()
        }
    }
}

@Composable
private fun NvisModeButton(
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(9.dp),
        color = nvisCardBg(),
        border = BorderStroke(0.75.dp, nvisBorder()),
        modifier = modifier.height(34.dp),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
            Text(
                label,
                color = nvisText(),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun NvisChoicePill(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = if (selected) nvisAccent().copy(alpha = 0.16f) else nvisInnerBg(),
        border = if (selected) BorderStroke(1.dp, nvisAccent().copy(alpha = 0.50f)) else null,
        modifier = modifier,
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)) {
            Text(
                label,
                color = if (selected) nvisAccent() else nvisText(),
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun NvisSwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 34.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, color = nvisText(), fontSize = 12.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = nvisOnAccent(),
                checkedTrackColor = nvisAccent(),
            ),
        )
    }
}

@Composable
private fun NvisSliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    formatted: String,
    onValueChange: (Float) -> Unit,
) {
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = nvisTextMuted(), fontSize = 11.sp)
            Text(formatted, color = nvisText(), fontSize = 11.sp, fontFamily = FontFamily.Monospace)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = nvisAccent(),
                activeTrackColor = nvisAccent(),
                inactiveTrackColor = nvisBorder(),
            ),
            modifier = Modifier.height(22.dp),
        )
    }
}

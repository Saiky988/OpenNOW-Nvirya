package com.opencloudgaming.opennow

import android.content.Context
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
import androidx.compose.foundation.gestures.drag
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
    val lyreFavs: List<String> = emptyList(),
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
    var afkBlackout by mutableStateOf(false)
    var touchLocked by mutableStateOf(false)
    var sessionStartedAtMs by mutableLongStateOf(SystemClock.elapsedRealtime())
    var toastText by mutableStateOf<String?>(null)
    var cloudSongs by mutableStateOf<List<NvisCloudSong>>(emptyList())
    var cloudSyncing by mutableStateOf(false)
    var menuToggleToken by mutableIntStateOf(0)
    @Volatile var isStreamActive = false
    @Volatile var hideStreamButtonsActive = false

    private var lastThreeFingerDownMs = 0L
    private var threeFingerArmed = true
    private var lastTopTapDownMs = 0L

    fun requestMenuToggle() {
        if (uiHiddenByGesture) uiHiddenByGesture = false
        menuToggleToken += 1
    }

    /** OS-level MotionEvent detector called in MainActivity.dispatchTouchEvent BEFORE
     *  shouldForwardTouchBeforeViews can swallow the touch into native stream input. */
    fun onActivityMotionEvent(event: MotionEvent, widthPx: Int, heightPx: Int, density: Float) {
        if (!isStreamActive || widthPx <= 0 || heightPx <= 0) return
        val action = event.actionMasked
        val count = event.pointerCount

        if (config.threeFingerToggleUi) {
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
                toastText = "Mode: AFK Eco"
            }
        }
    }

    fun resetSessionTimer() {
        sessionStartedAtMs = SystemClock.elapsedRealtime()
        toastText = "Session timer reset"
    }

    fun toggleUiByGesture() {
        if (!config.threeFingerToggleUi) return
        uiHiddenByGesture = !uiHiddenByGesture
        toastText = if (uiHiddenByGesture) "UI Hidden · 3-finger double-tap to show" else "UI Shown"
    }

    fun handleThreeFingerDoubleTap(onOpenControls: (() -> Unit)?) {
        if (!config.threeFingerToggleUi) return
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

        if (isStreaming && cfg.crosshairStyle != "off") {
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

        val effectiveHidden = NvisAssistStore.uiHiddenByGesture || hudHidden
        if (isStreaming && cfg.sessionTimer && !effectiveHidden) {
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
    val effectiveHidden = NvisAssistStore.uiHiddenByGesture || hudHidden

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val fullW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val fullH = constraints.maxHeight.toFloat().coerceAtLeast(1f)

        // 1. Floating Macro Trigger Buttons (Draggable, unified tap/drag, passthrough)
        if (isStreaming && cfg.macroEnabled && !effectiveHidden) {
            val halfPx = with(density) { 26.dp.roundToPx() }
            cfg.macros.filter { it.on }.forEach { macro ->
                val running = NvisMacroEngine.isRunning(macro.id)
                val ox = (macro.btnX / 100f * fullW).roundToInt()
                val oy = (macro.btnY / 100f * fullH).roundToInt()
                Surface(
                    shape = CircleShape,
                    color = if (running) OpenNowPalette.AccentDefault else OpenNowPalette.PanelOverVideo,
                    border = BorderStroke(1.dp, if (running) OpenNowPalette.AccentDefault else OpenNowPalette.PanelHairline),
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                (ox - halfPx).coerceIn(8, (fullW - halfPx * 2f).roundToInt().coerceAtLeast(8)),
                                (oy - halfPx).coerceIn(16, (fullH - halfPx * 2f).roundToInt().coerceAtLeast(16)),
                            )
                        }
                        .streamTouchPassthrough("nvis-macro-${macro.id}")
                        .alpha(if (cfg.btnAutoFade && !running) 0.72f else 1f)
                        .pointerInput(macro.id, macro.mode, fullW, fullH) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                val downPos = down.position
                                var moved = false
                                if (macro.mode == NvisMacroMode.Hold) {
                                    NvisMacroEngine.start(macro, cfg.macroHumanCadence, cfg.macroMicroBreakEvery)
                                }
                                drag(down.id) { change ->
                                    val delta = change.positionChange()
                                    if (!moved && (change.position - downPos).getDistance() >= touchSlop) {
                                        moved = true
                                    }
                                    if (moved) {
                                        change.consume()
                                        NvisAssistStore.update(context) { cur ->
                                            val updated = cur.macros.map { m ->
                                                if (m.id == macro.id) {
                                                    m.copy(
                                                        btnX = (m.btnX + delta.x / fullW * 100f).coerceIn(4f, 94f),
                                                        btnY = (m.btnY + delta.y / fullH * 100f).coerceIn(6f, 90f),
                                                    )
                                                } else m
                                            }
                                            cur.copy(macros = updated)
                                        }
                                    }
                                }
                                if (macro.mode == NvisMacroMode.Hold) {
                                    NvisMacroEngine.stop(macro.id)
                                } else if (!moved) {
                                    NvisMacroEngine.toggle(macro, cfg.macroHumanCadence, cfg.macroMicroBreakEvery)
                                } else if (cfg.btnEdgeSnap) {
                                    NvisAssistStore.update(context) { cur ->
                                        val updated = cur.macros.map { m ->
                                            if (m.id == macro.id) m.copy(btnX = if (m.btnX < 50f) 5f else 92f) else m
                                        }
                                        cur.copy(macros = updated)
                                    }
                                }
                            }
                        },
                ) {
                    Text(
                        macro.name.take(5),
                        color = if (running) OpenNowPalette.OnAccent else OpenNowPalette.TextPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    )
                }
            }
        }

        // 2. Floating Quick Ball (1-tap ALWAYS opens Stream Controls; drag moves it)
        if (isStreaming && cfg.quickBall && !effectiveHidden) {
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

        // 6. Toast Pill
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

    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        // Sleek iOS-style 36dp segmented switcher
        Row(
            Modifier
                .fillMaxWidth()
                .height(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(nvisInnerBg())
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            AssistSubTab.entries.forEachIndexed { idx, tab ->
                val active = selectedTab == idx
                Surface(
                    onClick = { selectedTab = idx },
                    shape = RoundedCornerShape(8.dp),
                    color = if (active) nvisCardBg() else Color.Transparent,
                    shadowElevation = if (active && !inStream) 1.dp else 0.dp,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            stringResource(tab.labelRes),
                            color = if (active) nvisText() else nvisTextMuted(),
                            fontSize = 12.sp,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        when (AssistSubTab.entries[selectedTab]) {
            AssistSubTab.Display -> {
                NvisCard(title = stringResource(R.string.assist_quick_modes), icon = Icons.Rounded.AutoAwesome) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NvisModeButton(stringResource(R.string.assist_mode_balanced), Modifier.weight(1f)) { NvisAssistStore.applyQuickMode(context, "balanced") }
                        NvisModeButton(stringResource(R.string.assist_mode_cinema), Modifier.weight(1f)) { NvisAssistStore.applyQuickMode(context, "cinema") }
                        NvisModeButton(stringResource(R.string.assist_mode_afk_eco), Modifier.weight(1f)) { NvisAssistStore.applyQuickMode(context, "afk") }
                    }
                    if (inStream) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            NvisModeButton(stringResource(R.string.assist_afk_blackout), Modifier.weight(1f)) {
                                NvisAssistStore.afkBlackout = true
                                onClosePanel?.invoke()
                            }
                            NvisModeButton(stringResource(R.string.assist_touch_lock), Modifier.weight(1f)) {
                                NvisAssistStore.touchLocked = true
                                onClosePanel?.invoke()
                            }
                        }
                    }
                }

                NvisCard(title = stringResource(R.string.assist_studio_filters, NvisFilters.all.size), icon = Icons.Rounded.Tune) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        NvisFilters.all.chunked(2).forEach { pair ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                pair.forEach { preset ->
                                    val selected = cfg.fxPresetId == preset.id
                                    Surface(
                                        onClick = { NvisAssistStore.applyPreset(context, preset.id) },
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (selected) nvisAccent().copy(alpha = 0.14f) else nvisInnerBg(),
                                        border = if (selected) BorderStroke(1.dp, nvisAccent().copy(alpha = 0.55f)) else null,
                                        modifier = Modifier.weight(1f).heightIn(min = 42.dp),
                                    ) {
                                        Row(
                                            Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Box(
                                                Modifier
                                                    .size(7.dp)
                                                    .clip(CircleShape)
                                                    .background(if (selected) nvisAccent() else nvisTextMuted().copy(alpha = 0.35f)),
                                            )
                                            Text(
                                                preset.name,
                                                color = if (selected) nvisAccent() else nvisText(),
                                                fontSize = 11.sp,
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f),
                                            )
                                        }
                                    }
                                }
                                if (pair.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                    NvisSliderRow(stringResource(R.string.assist_contrast), cfg.fxContrast, 0.7f..1.6f, String.format(Locale.US, "%.2f×", cfg.fxContrast)) { v ->
                        NvisAssistStore.update(context) { it.copy(fxContrast = v) }
                    }
                    NvisSliderRow(stringResource(R.string.assist_saturation), cfg.fxSaturation, 0f..2f, String.format(Locale.US, "%.2f×", cfg.fxSaturation)) { v ->
                        NvisAssistStore.update(context) { it.copy(fxSaturation = v) }
                    }
                    NvisSliderRow(stringResource(R.string.assist_brightness), cfg.fxBrightness, -0.25f..0.25f, String.format(Locale.US, "%+.2f", cfg.fxBrightness)) { v ->
                        NvisAssistStore.update(context) { it.copy(fxBrightness = v) }
                    }
                    NvisSliderRow(stringResource(R.string.assist_tint), cfg.fxTintAlpha, 0f..0.35f, "${(cfg.fxTintAlpha * 100).toInt()}%") { v ->
                        NvisAssistStore.update(context) { it.copy(fxTintAlpha = v) }
                    }
                    NvisSliderRow(stringResource(R.string.assist_vignette), cfg.fxVignette, 0f..0.50f, "${(cfg.fxVignette * 100).toInt()}%") { v ->
                        NvisAssistStore.update(context) { it.copy(fxVignette = v) }
                    }
                    NvisSliderRow(stringResource(R.string.assist_oled_dimmer), cfg.oledDim, 0f..0.75f, "${(cfg.oledDim * 100).toInt()}%") { v ->
                        NvisAssistStore.update(context) { it.copy(oledDim = v) }
                    }
                    OutlinedButton(
                        onClick = { NvisAssistStore.resetPicture(context) },
                        border = BorderStroke(1.dp, nvisBorder()),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.assist_reset_picture))
                    }
                }
            }

            AssistSubTab.Controls -> {
                NvisCard(title = stringResource(R.string.assist_gestures_title), icon = Icons.Rounded.TouchApp) {
                    NvisSwitchRow(stringResource(R.string.assist_three_finger), cfg.threeFingerToggleUi) { on ->
                        NvisAssistStore.update(context) { it.copy(threeFingerToggleUi = on) }
                    }
                    if (cfg.threeFingerToggleUi) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            NvisChoicePill(
                                label = stringResource(R.string.assist_action_open_menu),
                                selected = cfg.threeFingerAction == NvisGestureAction.OPEN_MENU,
                                modifier = Modifier.weight(1f),
                                onClick = { NvisAssistStore.update(context) { it.copy(threeFingerAction = NvisGestureAction.OPEN_MENU) } },
                            )
                            NvisChoicePill(
                                label = stringResource(R.string.assist_action_toggle_ui),
                                selected = cfg.threeFingerAction == NvisGestureAction.TOGGLE_UI,
                                modifier = Modifier.weight(1f),
                                onClick = { NvisAssistStore.update(context) { it.copy(threeFingerAction = NvisGestureAction.TOGGLE_UI) } },
                            )
                        }
                        Text(
                            stringResource(R.string.assist_gesture_hint),
                            color = nvisTextMuted(),
                            fontSize = 11.sp,
                        )
                    }
                    NvisSwitchRow(stringResource(R.string.assist_quick_ball), cfg.quickBall) { on ->
                        NvisAssistStore.update(context) { it.copy(quickBall = on) }
                    }
                    NvisSwitchRow(stringResource(R.string.assist_edge_snap), cfg.btnEdgeSnap) { on ->
                        NvisAssistStore.update(context) { it.copy(btnEdgeSnap = on) }
                    }
                    NvisSwitchRow(stringResource(R.string.assist_auto_fade), cfg.btnAutoFade) { on ->
                        NvisAssistStore.update(context) { it.copy(btnAutoFade = on) }
                    }
                }

                NvisCard(title = stringResource(R.string.assist_crosshair_session), icon = Icons.Rounded.Bolt) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("off", "dot", "cross", "circle", "tcross").forEach { style ->
                            NvisChoicePill(
                                label = style.uppercase(Locale.US),
                                selected = cfg.crosshairStyle == style,
                                onClick = { NvisAssistStore.update(context) { it.copy(crosshairStyle = style) } },
                            )
                        }
                    }
                    if (cfg.crosshairStyle != "off") {
                        NvisSliderRow(stringResource(R.string.assist_size), cfg.crosshairSize, 6f..36f, "${cfg.crosshairSize.toInt()}dp") { v ->
                            NvisAssistStore.update(context) { it.copy(crosshairSize = v) }
                        }
                        NvisSliderRow(stringResource(R.string.assist_opacity), cfg.crosshairOpacity, 0.25f..1f, "${(cfg.crosshairOpacity * 100).toInt()}%") { v ->
                            NvisAssistStore.update(context) { it.copy(crosshairOpacity = v) }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(stringResource(R.string.assist_color), color = nvisTextMuted(), fontSize = 12.sp)
                            Spacer(Modifier.weight(1f))
                            NvisFilters.crosshairColors.forEach { (_, hex) ->
                                val active = cfg.crosshairColor == hex
                                Box(
                                    Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(Color(hex))
                                        .border(if (active) 2.5.dp else 1.dp, nvisText().copy(alpha = if (active) 1f else 0.45f), CircleShape)
                                        .clickable { NvisAssistStore.update(context) { it.copy(crosshairColor = hex) } },
                                )
                            }
                        }
                    }

                    NvisSwitchRow(stringResource(R.string.assist_session_timer), cfg.sessionTimer) { on ->
                        NvisAssistStore.update(context) { it.copy(sessionTimer = on) }
                    }
                    if (cfg.sessionTimer) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(60 to "60m", 180 to "3h", 360 to "6h", 480 to "8h").forEach { (mins, lbl) ->
                                NvisChoicePill(
                                    label = lbl,
                                    selected = cfg.sessionLimitMin == mins,
                                    onClick = { NvisAssistStore.update(context) { it.copy(sessionLimitMin = mins) } },
                                )
                            }
                            OutlinedButton(onClick = { NvisAssistStore.resetSessionTimer() }) {
                                Text(stringResource(R.string.assist_reset), fontSize = 11.sp)
                            }
                        }
                    }
                    NvisSwitchRow(stringResource(R.string.assist_anti_afk), cfg.afkGuard) { on ->
                        NvisAssistStore.update(context) { it.copy(afkGuard = on) }
                    }
                }
            }

            AssistSubTab.Macro -> {
                NvisCard(title = stringResource(R.string.assist_macro_engine), icon = Icons.Rounded.TouchApp) {
                    NvisSwitchRow(stringResource(R.string.assist_enable_macros), cfg.macroEnabled) { on ->
                        if (!on) NvisMacroEngine.stopAll()
                        NvisAssistStore.update(context) { it.copy(macroEnabled = on) }
                    }
                    NvisSwitchRow(stringResource(R.string.assist_human_cadence), cfg.macroHumanCadence) { on ->
                        NvisAssistStore.update(context) { it.copy(macroHumanCadence = on) }
                    }
                    cfg.macros.forEach { macro ->
                        val running = NvisMacroEngine.isRunning(macro.id)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = nvisInnerBg(),
                            border = BorderStroke(1.dp, if (running) nvisAccent().copy(alpha = 0.55f) else nvisBorder()),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(macro.name, color = nvisText(), fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                    Text("${macro.mode.name} · ${macro.steps.size} step(s) · ${macro.interval.toInt()}ms", color = nvisTextMuted(), fontSize = 11.sp)
                                }
                                if (inStream) {
                                    IconButton(
                                        onClick = { NvisMacroEngine.toggle(macro, cfg.macroHumanCadence, cfg.macroMicroBreakEvery) },
                                    ) {
                                        Icon(
                                            if (running) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                            contentDescription = macro.name,
                                            tint = if (running) OpenNowPalette.StatusPoor else nvisAccent(),
                                        )
                                    }
                                }
                                Switch(
                                    checked = macro.on,
                                    onCheckedChange = { enabled ->
                                        if (!enabled) NvisMacroEngine.stop(macro.id)
                                        NvisAssistStore.update(context) { cur ->
                                            cur.copy(macros = cur.macros.map { if (it.id == macro.id) it.copy(on = enabled) else it })
                                        }
                                    },
                                    colors = SwitchDefaults.colors(checkedThumbColor = nvisOnAccent(), checkedTrackColor = nvisAccent()),
                                )
                            }
                        }
                    }
                    Text(
                        "Macro buttons float over native touch streams using isolated slots 5–7.",
                        color = nvisTextMuted(),
                        fontSize = 11.sp,
                    )
                }
            }

            AssistSubTab.Lyre -> {
                NvisCard(title = stringResource(R.string.assist_lyre_studio), icon = Icons.Rounded.MusicNote) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { scope.launch { NvisAssistStore.syncCloudLyre() } },
                            colors = ButtonDefaults.buttonColors(containerColor = nvisAccent(), contentColor = nvisOnAccent()),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.CloudDownload, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                if (NvisLyreEngine.syncing) stringResource(R.string.assist_syncing)
                                else stringResource(R.string.assist_sync_count, NvisLyreEngine.songs.size),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        if (inStream) {
                            OutlinedButton(onClick = {
                                NvisLyreEngine.calibratingGrid = !NvisLyreEngine.calibratingGrid
                                onClosePanel?.invoke()
                            }) {
                                Icon(Icons.Rounded.GridOn, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(R.string.assist_grid), fontSize = 12.sp)
                            }
                        }
                    }

                    if (NvisLyreEngine.isPlaying || NvisLyreEngine.currentSong != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = nvisInnerBg(),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        NvisLyreEngine.currentSong?.name ?: "",
                                        color = nvisText(),
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    IconButton(onClick = { NvisLyreEngine.stop() }, modifier = Modifier.size(30.dp)) {
                                        Icon(Icons.Rounded.Stop, null, tint = OpenNowPalette.StatusPoor, modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { NvisLyreEngine.playNext(cfg) }, modifier = Modifier.size(30.dp)) {
                                        Icon(Icons.Rounded.SkipNext, null, tint = nvisAccent(), modifier = Modifier.size(18.dp))
                                    }
                                }
                                LinearProgressIndicator(
                                    progress = { NvisLyreEngine.progress },
                                    color = nvisAccent(),
                                    trackColor = nvisBorder(),
                                    modifier = Modifier.fillMaxWidth().height(3.dp),
                                )
                            }
                        }
                    }

                    if (NvisLyreEngine.songs.isNotEmpty()) {
                        OutlinedTextField(
                            value = lyreQuery,
                            onValueChange = { lyreQuery = it },
                            placeholder = { Text(stringResource(R.string.assist_search_songs), fontSize = 12.sp) },
                            leadingIcon = { Icon(Icons.Rounded.Search, null, modifier = Modifier.size(18.dp)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        val filtered = NvisLyreEngine.songs.filter {
                            lyreQuery.isBlank() || it.name.contains(lyreQuery, ignoreCase = true)
                        }.take(12)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            filtered.forEach { song ->
                                val isFav = song.id in cfg.lyreFavs
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(nvisInnerBg())
                                        .clickable {
                                            if (inStream) NvisLyreEngine.play(song, cfg)
                                            else NvisAssistStore.toastText = "Launch a game to play"
                                        }
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, null, tint = nvisAccent(), modifier = Modifier.size(18.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(song.name, color = nvisText(), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("${song.bpm} BPM · ${song.tag}", color = nvisTextMuted(), fontSize = 10.sp)
                                    }
                                    IconButton(
                                        onClick = {
                                            NvisAssistStore.update(context) { cur ->
                                                val nextFavs = if (isFav) cur.lyreFavs - song.id else cur.lyreFavs + song.id
                                                cur.copy(lyreFavs = nextFavs)
                                            }
                                        },
                                        modifier = Modifier.size(28.dp),
                                    ) {
                                        Icon(
                                            if (isFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                            null,
                                            tint = if (isFav) Color(0xFFFF453A) else nvisTextMuted(),
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    NvisSliderRow(stringResource(R.string.assist_speed), cfg.lyreSpeed, 0.5f..1.5f, String.format(Locale.US, "%.2f×", cfg.lyreSpeed)) { v ->
                        NvisAssistStore.update(context) { it.copy(lyreSpeed = v) }
                    }
                    NvisSliderRow(stringResource(R.string.assist_transpose), cfg.lyreTranspose.toFloat(), -12f..12f, String.format(Locale.US, "%+d st", cfg.lyreTranspose)) { v ->
                        NvisAssistStore.update(context) { it.copy(lyreTranspose = v.roundToInt()) }
                    }
                    NvisSwitchRow(stringResource(R.string.assist_two_thumb), cfg.lyreTwoThumbCap) { on ->
                        NvisAssistStore.update(context) { it.copy(lyreTwoThumbCap = on) }
                    }
                    NvisSwitchRow(stringResource(R.string.assist_breath_pause), cfg.lyreBreathPause) { on ->
                        NvisAssistStore.update(context) { it.copy(lyreBreathPause = on) }
                    }
                }
            }
        }
    }
}

@Composable
private fun NvisCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    content: @Composable () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = nvisCardBg(),
        border = if (LocalNvisInStream.current) BorderStroke(0.75.dp, nvisBorder()) else null,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(icon, null, tint = nvisAccent(), modifier = Modifier.size(16.dp))
                Text(title, color = nvisText(), fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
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
        shape = RoundedCornerShape(10.dp),
        color = nvisInnerBg(),
        modifier = modifier.height(38.dp),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
            Text(
                label,
                color = nvisText(),
                fontSize = 12.sp,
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
        shape = RoundedCornerShape(10.dp),
        color = if (selected) nvisAccent().copy(alpha = 0.16f) else nvisInnerBg(),
        border = if (selected) BorderStroke(1.dp, nvisAccent().copy(alpha = 0.50f)) else null,
        modifier = modifier,
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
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
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, color = nvisText(), fontSize = 13.sp, modifier = Modifier.weight(1f))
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
            Text(label, color = nvisTextMuted(), fontSize = 12.sp)
            Text(formatted, color = nvisText(), fontSize = 12.sp, fontFamily = FontFamily.Monospace)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = nvisAccent(),
                activeTrackColor = nvisAccent(),
            ),
        )
    }
}

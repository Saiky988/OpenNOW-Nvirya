package com.opencloudgaming.opennow

import android.content.Context
import android.os.SystemClock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.util.UUID
import kotlin.math.abs

// MARK: - Constants & Shared Identifiers

internal const val NVIS_MAX_TEMPLATES = 40
internal const val NVIS_MAX_RAW_EV_FRAMES = 3500
internal const val NVIS_SAVE_DEBOUNCE_MS = 250L
internal const val NVIS_TEMPLATES_FILENAME = "nvis_templates.json"
internal const val NVIS_LYRE_TEST_SONG_ID = "__nvis_test_21__"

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

// MARK: - 14 Named Tints (Synced with JS v4.7)

internal data class NvisTintDef(
    val id: String,
    val name: String,
    val nameVi: String,
    val nameZh: String,
    val colorHex: Long?,
    val defaultAlpha: Float = 0.12f,
)

internal object NvisTints {
    val none = NvisTintDef("none", "None", "Không", "无", null, 0f)

    val all: List<NvisTintDef> = listOf(
        none,
        NvisTintDef("warm", "Warm Sunset", "Hoàng hôn ấm", "暖阳橙", 0xFFFF963CL, 0.12f),
        NvisTintDef("gold", "Golden Hour", "Nắng vàng", "流金暖", 0xFFFFC855L, 0.12f),
        NvisTintDef("sakura", "Sakura Pink", "Hồng hoa đào", "樱花粉", 0xFFFF91C3L, 0.12f),
        NvisTintDef("crimson", "Crimson Moon", "Trăng đỏ", "绯红月", 0xFFF54655L, 0.13f),
        NvisTintDef("amber", "Amber Dusk", "Hổ phách", "琥珀暮", 0xFFFFAF5FL, 0.12f),
        NvisTintDef("emerald", "Jade Forest", "Ngọc lục bảo", "翡翠林", 0xFF46CD87L, 0.10f),
        NvisTintDef("aqua", "Fontaine Aqua", "Xanh pha lê", "枫丹水", 0xFF46D7FFL, 0.11f),
        NvisTintDef("ice", "Arctic Frost", "Băng tuyết", "凛冬冰", 0xFFA5E1FFL, 0.11f),
        NvisTintDef("teal", "Cinema Teal", "Xanh điện ảnh", "电影青", 0xFF37B9CDL, 0.11f),
        NvisTintDef("cobalt", "Deep Cobalt", "Xanh cobalt", "深钴蓝", 0xFF3B82F6L, 0.11f),
        NvisTintDef("violet", "Neon Violet", "Tím neon", "霓虹紫", 0xFF9B6BFFL, 0.11f),
        NvisTintDef("cyber", "Cyber Magenta", "Tím hồng cyber", "赛博紫", 0xFFBE5AFFL, 0.12f),
        NvisTintDef("sepia_warm", "Film Sepia", "Nâu phim cũ", "胶片棕", 0xFF704214L, 0.14f),
        NvisTintDef("night_eye", "Night Comfort", "Dịu mắt đêm", "护眼暖", 0xFFFFB266L, 0.14f),
    )

    fun byId(id: String): NvisTintDef = all.firstOrNull { it.id == id } ?: none
}

// MARK: - Studio Filter Presets (All 24 Presets synced with JS v4.7 & iOS)

internal data class NvisFilterPreset(
    val id: String,
    val name: String,
    val contrast: Float = 1f,
    val saturation: Float = 1f,
    val brightness: Float = 0f,
    val hueDeg: Float = 0f,
    val sepia: Float = 0f,
    val grayscale: Float = 0f,
    val tintId: String = "none",
    val tintColor: Long? = null,
    val tintAlpha: Float = 0f,
    val vignette: Float = 0f,
)

internal object NvisFilters {
    val all: List<NvisFilterPreset> = listOf(
        NvisFilterPreset("off", "Off (Original)"),
        NvisFilterPreset("genshin_vivid", "Anime Vivid Pro (Genshin/HSR)", 1.14f, 1.38f, 0.04f, 0f, 0f, 0f, "warm", 0xFFFF963CL, 0.06f, 0.08f),
        NvisFilterPreset("wuwa_crisp", "Wuthering Crisp HDR (WuWa)", 1.24f, 1.26f, 0.02f, 0f, 0f, 0f, "ice", 0xFFA5E1FFL, 0.06f, 0.14f),
        NvisFilterPreset("rtx_hdr", "NVIDIA RTX Vibrance HDR", 1.20f, 1.42f, 0.03f, 0f, 0f, 0f, "none", null, 0f, 0.10f),
        NvisFilterPreset("oled_pop", "OLED Super Pop (Deep Black)", 1.28f, 1.48f, -0.01f, 0f, 0f, 0f, "none", null, 0f, 0.15f),
        NvisFilterPreset("golden_hour", "Golden Hour Sunset", 1.10f, 1.28f, 0.03f, 0f, 0f, 0f, "gold", 0xFFFFC855L, 0.14f, 0.15f),
        NvisFilterPreset("sakura_bloom", "Inazuma Sakura Bloom", 1.06f, 1.24f, 0.05f, 0f, 0f, 0f, "sakura", 0xFFFF91C3L, 0.13f, 0.12f),
        NvisFilterPreset("fontaine_aqua", "Fontaine Crystal Aqua", 1.12f, 1.30f, 0.04f, 0f, 0f, 0f, "aqua", 0xFF46D7FFL, 0.10f, 0.08f),
        NvisFilterPreset("cyber_edgerunner", "Cyberpunk Neon", 1.25f, 1.52f, 0.01f, 0f, 0f, 0f, "cyber", 0xFFBE5AFFL, 0.12f, 0.22f),
        NvisFilterPreset("wukong_myth", "Dark Myth Cinema (Wukong)", 1.26f, 0.92f, -0.02f, 0f, 0f, 0f, "emerald", 0xFF46CD87L, 0.08f, 0.28f),
        NvisFilterPreset("fps_compet", "FPS Spotter (Shadow Boost)", 1.16f, 1.36f, 0.14f, 0f, 0f, 0f, "none", null, 0f, 0f),
        NvisFilterPreset("night_vision", "Night Cave Explorer", 0.94f, 1.12f, 0.20f, 0f, 0f, 0f, "ice", 0xFFA5E1FFL, 0.06f, 0f),
        NvisFilterPreset("kodak_gold", "Kodak Gold 200 Film", 1.08f, 1.18f, 0.02f, 0f, 0.18f, 0f, "gold", 0xFFFFC855L, 0.10f, 0.18f),
        NvisFilterPreset("fuji_velvia", "Fujifilm Velvia 50 (Lush)", 1.18f, 1.50f, 0.01f, 0f, 0f, 0f, "none", null, 0f, 0.12f),
        NvisFilterPreset("cinema_imax", "IMAX Teal & Orange", 1.22f, 1.08f, 0f, 0f, 0f, 0f, "teal", 0xFF37B9CDL, 0.10f, 0.26f),
        NvisFilterPreset("ghibli_warm", "Studio Ghibli Painterly", 1.04f, 1.32f, 0.05f, 0f, 0.08f, 0f, "amber", 0xFFFFAF5FL, 0.09f, 0.05f),
        NvisFilterPreset("pastel_dream", "Soft Pastel Dream", 0.88f, 0.94f, 0.08f, 0f, 0f, 0f, "sakura", 0xFFFF91C3L, 0.10f, 0.06f),
        NvisFilterPreset("arctic_frost", "Dragonspine Frost", 1.16f, 1.10f, 0.05f, 0f, 0f, 0f, "ice", 0xFFA5E1FFL, 0.12f, 0.10f),
        NvisFilterPreset("blood_moon", "Crimson Abyss", 1.24f, 1.20f, -0.02f, 0f, 0f, 0f, "crimson", 0xFFF54655L, 0.14f, 0.30f),
        NvisFilterPreset("eye_comfort", "Eye Comfort (Warm Night)", 0.96f, 0.95f, -0.02f, 0f, 0.12f, 0f, "night_eye", 0xFFFFB266L, 0.15f, 0f),
        NvisFilterPreset("manga_ink", "High-Contrast Manga Ink", 1.38f, 0f, 0.03f, 0f, 0f, 1f, "none", null, 0f, 0.25f),
        NvisFilterPreset("noir_detective", "Classic Silver Noir", 1.22f, 0f, -0.02f, 0f, 0f, 1f, "none", null, 0f, 0.35f),
        NvisFilterPreset("retro_crt", "90s Retro Arcade", 1.12f, 1.15f, 0.02f, 0f, 0.05f, 0f, "violet", 0xFF9B6BFFL, 0.09f, 0.22f),
        NvisFilterPreset("vivid", "Balanced Everyday Vivid", 1.12f, 1.24f, 0.02f, 0f, 0f, 0f, "none", null, 0f, 0f),
    )

    val quickChipIds: List<String> = listOf(
        "off",
        "genshin_vivid",
        "wuwa_crisp",
        "rtx_hdr",
        "oled_pop",
        "fps_compet",
        "eye_comfort",
    )

    val crosshairColors: List<Pair<String, Long>> = listOf(
        "Emerald" to 0xFF22D37DL,
        "Blue" to 0xFF0A84FFL,
        "Red" to 0xFFFF453AL,
        "Amber" to 0xFFFFD60AL,
        "Cyan" to 0xFF64D2FFL,
        "White" to 0xFFFFFFFFL,
    )

    fun byId(id: String): NvisFilterPreset = all.firstOrNull { it.id == id } ?: all.first()
}

// MARK: - Custom User Filter Preset

@Serializable
internal data class NvisUserPreset(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "Preset",
    val contrast: Float = 1f,
    val saturation: Float = 1f,
    val brightness: Float = 0f,
    val hueDeg: Float = 0f,
    val sepia: Float = 0f,
    val grayscale: Float = 0f,
    val tintId: String = "none",
    val tintAlpha: Float = 0f,
    val vignette: Float = 0f,
    val sharpen: Float = 0f,
    val oledDim: Float = 0f,
)

// MARK: - Macro v3 Models & 1:1 Active-Hold Raw Event Frames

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

/** Single 1:1 active-hold frame recorded at real timestamp offsets.
 *  p: 0 = DOWN, 1 = MOVE, 2 = UP */
@Serializable
internal data class NvisRawEvFrame(
    val t: Int = 0,
    val x: Double = 50.0,
    val y: Double = 50.0,
    val d: Int = 0,
    val p: Int = 0,
)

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
    val schemaVersion: Int = 3,
    val steps: List<NvisMacroStep> = emptyList(),
    // v3 parity fields
    val chainId: String = "",
    val delayMs: Int = 0,
    val showLabel: Boolean = true,
    val gameProfile: String = "all",
    val rawDurMs: Int = 0,
    val rawEv: List<NvisRawEvFrame> = emptyList(),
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

/** Stored in separate filesDir/nvis_templates.json so heavy rawEv frames never bloat SharedPreferences. */
@Serializable
internal data class NvisMacroTemplate(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "Template",
    val createdAtMs: Long = System.currentTimeMillis(),
    val mode: NvisMacroMode = NvisMacroMode.Once,
    val gameProfile: String = "all",
    val btnColorHex: Long = 0xFF22D37DL,
    val showBtn: Boolean = false,
    val linkedMacroId: String = "",
    val durMs: Int = 0,
    val steps: List<NvisMacroStep> = emptyList(),
    val ev: List<NvisRawEvFrame> = emptyList(),
)

internal data class NvisCloudSong(
    val id: String,
    val name: String,
    val bpm: Int,
    val tag: String,
    val noteCount: Int = 0,
    val durationMs: Double = 0.0,
) {
    val notesPerSec: Double
        get() = if (noteCount > 0 && durationMs > 500.0) noteCount / (durationMs / 1000.0) else 0.0
}

// MARK: - Full Off-by-Default Assist Config (JS v4.7 Full Parity)

@Serializable
internal data class NvisAssistConfig(
    // Mobile menu gesture stays ON so users can always open controls when HUD is hidden.
    val threeFingerToggleUi: Boolean = true,
    val threeFingerAction: String = NvisGestureAction.OPEN_MENU,
    val keepMacrosWhenUiHidden: Boolean = true,
    val hideUiWhenCapturing: Boolean = true,
    // General & Scale (all optional features strictly OFF by default)
    val uiScale: Int = 100, // 80..250%
    val btnGlobalScale: Int = 100, // 70..220%
    val quickBall: Boolean = false,
    val quickBallX: Float = 4f,
    val quickBallY: Float = 48f,
    val sessionTimer: Boolean = false,
    val sessionLimitMin: Int = 60, // 30 / 60 / 120 / 360
    val inputGuard: Boolean = false,
    val assistLang: String = "auto", // auto, vi, en, zh
    // Battery, Screen & Stream
    val batterySaver: Boolean = false,
    val autoEcoGuard: Boolean = false,
    val oledDim: Float = 0f,
    val wakeLockOn: Boolean = false,
    val afkGuard: Boolean = false,
    val streamLatencyMode: String = "auto", // auto, low, smooth
    val freezeGuard: Boolean = false,
    val viewZoom: Float = 1f, // 1.0..2.0
    val viewX: Float = 0f, // -30..+30%
    val viewY: Float = 0f, // -30..+30%
    // Audio DSP
    val silent: Boolean = false,
    val audioBoost: Float = 1f, // 1.0..2.5
    val audioCompressor: Boolean = false,
    val audioEq: String = "flat", // flat, voice, bass, crisp
    // HUD & Aim
    val hudOn: Boolean = false,
    val hudDetail: String = "graphs", // graphs, full, mini
    val hudPos: String = "tr", // tl, tr, bl, br, custom
    val hudCustomX: Float = -1f,
    val hudCustomY: Float = -1f,
    val hudOpacity: Float = 0.88f,
    val crosshairStyle: String = "off", // off, dot, cross, circle, tcross
    val crosshairSize: Float = 14f,
    val crosshairColor: Long = 0xFF22D37DL,
    val crosshairOpacity: Float = 0.9f,
    val crosshairOffsetX: Float = 0f, // -30..+30%
    val crosshairOffsetY: Float = 0f, // -30..+30%
    val gyroAim: Boolean = false,
    val gyroSens: Float = 1.2f,
    val gyroSmoothing: Float = 0.72f,
    val gyroDeadzone: Float = 0.15f,
    val gyroInvertY: Boolean = false,
    // Picture
    val fxPresetId: String = "off",
    val fxContrast: Float = 1f,
    val fxSaturation: Float = 1f,
    val fxBrightness: Float = 0f,
    val fxHueDeg: Float = 0f,
    val fxSepia: Float = 0f,
    val fxGrayscale: Float = 0f,
    val fxTintId: String = "none",
    val fxTintAlpha: Float = 0f,
    val fxVignette: Float = 0f,
    val fxSharpen: Float = 0f, // 0..1
    val fxSharpenEco: Boolean = false,
    val userPresets: List<NvisUserPreset> = emptyList(),
    // 2K Screenshot Studio
    val shotBtn: Boolean = false,
    val shotBtnX: Float = 92f,
    val shotBtnY: Float = 18f,
    val shotScale: Float = 1.5f, // 1.0, 1.5, 2.0 (capped 2560px)
    val shotSharpness: Float = 0.35f, // 0..1
    val shotApplyFx: Boolean = true,
    val shotFormat: String = "png", // png, jpeg
    val shotCleanUi: Boolean = true,
    val shotShare: Boolean = false,
    // Macro v3
    val macroEnabled: Boolean = false,
    val macroHumanCadence: Boolean = false,
    val macroMicroBreakEvery: Int = 12,
    val macroPauseMode: String = "never", // never, near, any
    val macroPauseRadius: Int = 18, // % of screen width
    val macroPauseMs: Int = 1200,
    val macroMaxMin: Int = 0, // 0 = unlimited
    val macroRipple: Boolean = false,
    val macroPixelGuard: Boolean = false,
    val freeDragBtns: Boolean = false,
    val btnEdgeSnap: Boolean = false,
    val btnAutoFade: Boolean = false,
    val macros: List<NvisMacro> = NvisMacro.defaultMacros(),
    // Recorder
    val recCountdown: Boolean = true,
    // Lyre Studio
    val lyreGrid: NvisLyreGridRect = NvisLyreGridRect(),
    val lyreHumanStyle: String = "pro", // pro, expressive, casual, learner, drunk, off
    val lyreTimingJitter: Float = 3.5f,
    val lyreRubato: Float = 0f, // 0..1
    val lyreChordSpread: Float = 6f, // 0..35ms
    val lyreSlipMode: String = "off", // off, grace, neighbor, drop
    val lyreSlipRate: Float = 0.03f, // 0..0.25
    val lyreHandDrift: Boolean = false,
    val lyreTouchMode: String = "pluck", // pluck, sustain
    val lyreAutoFitKey: Boolean = false,
    val lyreSpeed: Float = 1.0f,
    val lyreTranspose: Int = 0,
    val lyreQueueMode: String = "loopAll",
    val lyreSharpMode: String = "nearest",
    val lyreRowOrder: String = "highTop",
    val lyreTwoThumbCap: Boolean = false,
    val lyreBreathPause: Boolean = true,
    val lyreFloatingBar: Boolean = false,
    val lyreCountdown: Boolean = false,
    val lyreFavs: List<String> = emptyList(),
) {
    val hasVideoAdjustments: Boolean
        get() = abs(fxContrast - 1f) > 0.005f ||
            abs(fxSaturation - 1f) > 0.005f ||
            abs(fxBrightness) > 0.005f ||
            abs(fxHueDeg) > 0.5f ||
            fxSepia > 0.005f ||
            fxGrayscale > 0.005f

    val activeTintColor: Long?
        get() = if (fxTintId != "none") {
            NvisTints.byId(fxTintId).colorHex
        } else {
            NvisFilters.byId(fxPresetId).tintColor
        }

    val isVisualNeutral: Boolean
        get() = fxPresetId == "off" &&
            !hasVideoAdjustments &&
            fxTintAlpha <= 0.005f &&
            fxVignette <= 0.005f &&
            fxSharpen <= 0.005f &&
            oledDim <= 0.005f

    val isViewTransformNeutral: Boolean
        get() = abs(viewZoom - 1f) <= 0.005f && abs(viewX) <= 0.1f && abs(viewY) <= 0.1f

    val isAudioDspNeutral: Boolean
        get() = audioBoost <= 1.01f && audioEq == "flat" && !audioCompressor
}

// MARK: - Full JSON Backup Envelope (Config + Heavy Templates)

@Serializable
internal data class NvisBackupEnvelope(
    val schemaVersion: Int = 3,
    val exportedAtMs: Long = System.currentTimeMillis(),
    val config: NvisAssistConfig = NvisAssistConfig(),
    val templates: List<NvisMacroTemplate> = emptyList(),
)

// MARK: - Debounced Async IO Storage (Config in Prefs + Templates in filesDir/nvis_templates.json)

internal object NvisStorageIO {
    private const val PREFS_NAME = "nvisnow_assist_v1"
    private const val KEY_CFG = "cfg_json"
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var cfgSaveJob: Job? = null
    private var tplSaveJob: Job? = null
    @Volatile private var pendingCfg: NvisAssistConfig? = null
    @Volatile private var pendingTemplates: List<NvisMacroTemplate>? = null

    fun loadConfig(context: Context): NvisAssistConfig {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_CFG, null) ?: return NvisAssistConfig()
        return runCatching { json.decodeFromString<NvisAssistConfig>(raw) }.getOrDefault(NvisAssistConfig())
    }

    fun scheduleConfigSave(context: Context, cfg: NvisAssistConfig) {
        val appCtx = context.applicationContext
        pendingCfg = cfg
        cfgSaveJob?.cancel()
        cfgSaveJob = ioScope.launch {
            delay(NVIS_SAVE_DEBOUNCE_MS)
            val snapshot = pendingCfg ?: return@launch
            runCatching {
                val encoded = json.encodeToString(snapshot)
                appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    .edit()
                    .putString(KEY_CFG, encoded)
                    .apply()
            }
        }
    }

    fun saveConfigImmediateAsync(context: Context, cfg: NvisAssistConfig) {
        val appCtx = context.applicationContext
        pendingCfg = cfg
        cfgSaveJob?.cancel()
        ioScope.launch {
            runCatching {
                val encoded = json.encodeToString(cfg)
                appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    .edit()
                    .putString(KEY_CFG, encoded)
                    .apply()
            }
        }
    }

    suspend fun loadTemplatesAsync(context: Context): List<NvisMacroTemplate> = withContext(Dispatchers.IO) {
        val file = File(context.applicationContext.filesDir, NVIS_TEMPLATES_FILENAME)
        if (!file.exists()) return@withContext emptyList()
        runCatching {
            val raw = file.readText(Charsets.UTF_8)
            json.decodeFromString<List<NvisMacroTemplate>>(raw).take(NVIS_MAX_TEMPLATES)
        }.getOrDefault(emptyList())
    }

    fun scheduleTemplatesSave(context: Context, templates: List<NvisMacroTemplate>) {
        val appCtx = context.applicationContext
        val capped = templates.take(NVIS_MAX_TEMPLATES).map { t ->
            if (t.ev.size > NVIS_MAX_RAW_EV_FRAMES) t.copy(ev = t.ev.take(NVIS_MAX_RAW_EV_FRAMES)) else t
        }
        pendingTemplates = capped
        tplSaveJob?.cancel()
        tplSaveJob = ioScope.launch {
            delay(NVIS_SAVE_DEBOUNCE_MS)
            val snapshot = pendingTemplates ?: return@launch
            writeTemplatesFile(appCtx, snapshot)
        }
    }

    private fun writeTemplatesFile(appCtx: Context, templates: List<NvisMacroTemplate>) {
        runCatching {
            val target = File(appCtx.filesDir, NVIS_TEMPLATES_FILENAME)
            val tmp = File(appCtx.filesDir, "$NVIS_TEMPLATES_FILENAME.tmp")
            tmp.writeText(json.encodeToString(templates), Charsets.UTF_8)
            if (!tmp.renameTo(target)) {
                target.writeText(tmp.readText(Charsets.UTF_8), Charsets.UTF_8)
                tmp.delete()
            }
        }
    }

    fun exportBackup(cfg: NvisAssistConfig, templates: List<NvisMacroTemplate>): String =
        json.encodeToString(NvisBackupEnvelope(config = cfg, templates = templates))

    fun decodeBackup(raw: String): NvisBackupEnvelope? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        // Full v3 backup envelope first
        runCatching {
            val env = json.decodeFromString<NvisBackupEnvelope>(trimmed)
            // Guard against a plain NvisAssistConfig JSON matching all defaults
            if (trimmed.contains("\"config\"") && trimmed.contains("\"templates\"")) {
                return env.copy(templates = env.templates.take(NVIS_MAX_TEMPLATES))
            }
        }
        // Fallback: legacy config-only JSON
        return runCatching {
            val cfg = json.decodeFromString<NvisAssistConfig>(trimmed)
            NvisBackupEnvelope(config = cfg, templates = emptyList())
        }.getOrNull()
    }

    /** Smart UTF-8 / UTF-16 LE / UTF-16 BE BOM decoder for imported JSON files. */
    fun decodeBytesSmart(bytes: ByteArray): String {
        if (bytes.size >= 2) {
            val b0 = bytes[0].toInt() and 0xFF
            val b1 = bytes[1].toInt() and 0xFF
            if (b0 == 0xFF && b1 == 0xFE) return String(bytes, 2, bytes.size - 2, Charsets.UTF_16LE)
            if (b0 == 0xFE && b1 == 0xFF) return String(bytes, 2, bytes.size - 2, Charsets.UTF_16BE)
        }
        if (bytes.size >= 3 &&
            (bytes[0].toInt() and 0xFF) == 0xEF &&
            (bytes[1].toInt() and 0xFF) == 0xBB &&
            (bytes[2].toInt() and 0xFF) == 0xBF
        ) {
            return String(bytes, 3, bytes.size - 3, Charsets.UTF_8)
        }
        return String(bytes, Charsets.UTF_8)
    }

    fun elapsedMs(): Long = SystemClock.elapsedRealtime()
}

// MARK: - Tips / Help Catalog (VI / EN / ZH)

internal data class NvisTipEntry(
    val id: String,
    val group: String,
    val titleEn: String,
    val titleVi: String,
    val titleZh: String,
    val bodyEn: String,
    val bodyVi: String,
    val bodyZh: String,
)

internal object NvisTipCatalog {
    val groups: List<Pair<String, Triple<String, String, String>>> = listOf(
        "all" to Triple("All", "Tất cả", "全部"),
        "general" to Triple("General", "Chung", "通用"),
        "hud" to Triple("HUD & Aim", "HUD & Ngắm", "HUD与瞄准"),
        "picture" to Triple("Picture", "Hình ảnh", "画面"),
        "screen" to Triple("Screen & Audio", "Màn hình & Âm thanh", "屏幕与音频"),
        "screenshot" to Triple("Screenshot", "Chụp ảnh", "截图"),
        "macro" to Triple("Macro", "Macro", "宏"),
        "recorder" to Triple("Recorder", "Ghi thao tác", "录制"),
        "lyre" to Triple("Lyre", "Đàn Lyre", "协奏琴"),
        "popups" to Triple("Pop-ups", "Thông báo", "弹窗"),
    )

    val entries: List<NvisTipEntry> = listOf(
        NvisTipEntry("ui_scale", "general", "UI & Button Scale", "Tỉ lệ giao diện & nút", "界面与按钮缩放",
            "Scale Assist drawer (80-250%) and macro buttons globally (70-220%) for phones, tablets, or TVs.",
            "Phóng to/thu nhỏ bảng Assist (80-250%) và toàn bộ nút Macro (70-220%) cho điện thoại, tablet hoặc TV.",
            "缩放辅助面板 (80-250%) 与全部宏按钮 (70-220%)，适配手机、平板与电视。"),
        NvisTipEntry("quick_ball", "general", "Quick Ball Gestures", "Thao tác Quick Ball", "悬浮球手势",
            "Tap to open Menu, double-tap to unstick touches, long-press to open Quick Macros drawer.",
            "Chạm để mở Menu, chạm đúp để gỡ kẹt chạm, nhấn giữ để mở ngăn Macro nhanh.",
            "单击打开菜单，双击解除卡触，长按打开快捷宏抽屉。"),
        NvisTipEntry("session_timer", "general", "Session Countdown", "Đếm ngược phiên chơi", "会话倒计时",
            "Track 30m/60m/120m/360m play sessions. 10/5/1m warnings respect your Notifications & Pop-ups switches.",
            "Theo dõi phiên chơi 30/60/120/360 phút. Cảnh báo 10/5/1p tuân theo cài đặt Thông báo & Pop-up.",
            "追踪 30/60/120/360 分钟会话，10/5/1 分钟提醒受弹窗设置控制。"),
        NvisTipEntry("touch_lock", "general", "Touch Lock & AFK Blackout", "Khóa chạm & Màn đen AFK", "防误触锁与息屏挂机",
            "Touch Lock needs a 1.2s hold to unlock. AFK Blackout turns the screen OLED black; double-tap to wake.",
            "Khóa chạm cần giữ 1.2 giây để mở. Màn đen AFK tắt sáng OLED; chạm đúp để đánh thức.",
            "防误触锁需长按 1.2 秒解锁。息屏挂机全黑省电，双击唤醒。"),
        NvisTipEntry("input_guard", "general", "Input Guard", "Bảo vệ gỡ kẹt chạm", "输入守卫",
            "Automatically cleans up orphaned synthetic touch slots (5-7) when no finger, Macro, Lyre or Gyro owns them.",
            "Tự dọn slot cảm ứng ảo (5-7) bị treo khi không còn ngón tay, Macro, Lyre hay Gyro sử dụng.",
            "在无真实触控、宏、琴或陀螺仪占用时自动清理孤儿虚拟触控槽位。"),
        NvisTipEntry("hud_graphs", "hud", "3-Graph Live Telemetry", "HUD 3 đồ thị trực tiếp", "三图实时遥测",
            "Live FPS, PING, and LAG sparklines with spike amber border (loss>2%, jitter>25ms, RTT>110ms). Drag to move, tap to cycle mode.",
            "Biểu đồ trực tiếp FPS, PING, LAG kèm viền vàng khi giật (loss>2%, jitter>25ms, RTT>110ms). Kéo để dời, chạm để đổi kiểu.",
            "实时 FPS/PING/LAG 波形图，波动时亮琥珀边框。可拖动并点击切换模式。"),
        NvisTipEntry("crosshair", "hud", "Crosshair Offset", "Dời tâm ngắm X/Y", "准星偏移",
            "Adjust X% and Y% offsets for asymmetric camera games. Kept off by default.",
            "Chỉnh lệch X% / Y% cho game có góc camera lệch. Mặc định tắt.",
            "支持 X/Y 偏移，适配偏心视角游戏，默认关闭。"),
        NvisTipEntry("fx_compare", "picture", "Hold to Compare & User Presets", "Giữ để so sánh & Preset riêng", "长按对比与自定义预设",
            "Hold the Compare button to preview the raw unmodified stream. Save or delete your own filter presets anytime.",
            "Nhấn giữ nút So sánh để xem hình gốc chưa qua bộ lọc. Có thể lưu hoặc xóa preset màu cá nhân.",
            "长按对比按钮查看原始画面，可随时保存或删除自定义滤镜预设。"),
        NvisTipEntry("sharpen", "picture", "Live Sharpening (CAS)", "Làm nét trực tiếp (CAS)", "实时锐化",
            "Applies edge-aware sharpening without hurting latency when set to 0. Enable Eco mode to halve GPU cost.",
            "Làm nét hình trực tiếp; bằng 0 sẽ bỏ qua hoàn toàn để không tốn GPU. Bật Eco để giảm tải.",
            "设为 0 时完全跳过以实现零开销，开启 Eco 可进一步降低 GPU 负载。"),
        NvisTipEntry("screen_zoom", "screen", "View Zoom & Pan", "Phóng to & Kéo khung", "画面缩放与平移",
            "Zoom 1.0-2.0x and pan without changing the negotiated WebRTC resolution. Tap Reset to return to 1x.",
            "Phóng to 1.0-2.0× và kéo khung mà không đổi độ phân giải gốc WebRTC. Nhấn Đặt lại để về 1×.",
            "1.0-2.0× 缩放与平移而不改变 WebRTC 原始分辨率。"),
        NvisTipEntry("eco_guard", "screen", "Battery Saver & Auto Eco", "Tiết kiệm pin & Eco tự động", "省电与自动降耗",
            "Battery Saver disables ripples/extra animations. Auto Eco steps down cleanly across 3 levels on low FPS (<26/<22/<16) or battery ≤20%.",
            "Tiết kiệm pin tắt hiệu ứng phụ. Eco tự động có 3 mức khi FPS thấp (<26/<22/<16) hoặc pin ≤20%.",
            "省电模式关闭多余动效；自动 Eco 在低帧率或电量 ≤20% 时按 3 级平滑降耗。"),
        NvisTipEntry("audio_dsp", "screen", "Silent, Boost & EQ", "Tắt tiếng game, Khuếch đại & EQ", "静音、增益与均衡",
            "Silent mutes game audio without stopping music apps. Boost (1-2.5x), anti-clip compressor, and EQ use zero DSP when flat/1x.",
            "Tắt tiếng game không ảnh hưởng nhạc nền. Khuếch đại (1-2.5×), chống rè và EQ tốn 0% CPU khi để mặc định.",
            "静音仅关闭游戏声音不影响后台音乐。默认 Flat/1× 时零 DSP 开销。"),
        NvisTipEntry("latency_freeze", "screen", "Latency Mode & Freeze Guard", "Chế độ trễ & Chống đứng hình", "延迟模式与卡顿恢复",
            "Choose Auto/Low/Smooth jitter handling. Freeze Guard triggers Recover Stream if no frames decode for >3s.",
            "Chọn Auto/Low/Smooth. Chống đứng hình tự khôi phục luồng nếu >3s không có khung hình mới.",
            "可选自动/低延迟/平滑模式。卡顿守卫在超过 3 秒无新帧时自动恢复。"),
        NvisTipEntry("shot_studio", "screenshot", "2K Screenshot Studio", "Chụp ảnh 2K Studio", "2K 截图工作室",
            "Upscale up to 2560px with 3x3 unsharp clarifier, bake active filter/tint, PNG or JPEG, optional Clean UI and share sheet.",
            "Phóng lớn tối đa 2560px kèm làm nét, áp dụng sẵn bộ lọc màu, PNG/JPEG, ẩn UI sạch và chia sẻ.",
            "最高放大至 2560px 并锐化、烘焙当前滤镜、支持 PNG/JPEG 与纯净截图。"),
        NvisTipEntry("macro_chain", "macro", "Chain, Delay & Pause on Touch", "Nối chuỗi, Trễ & Tạm dừng khi chạm", "串联、延迟与触控暂停",
            "Chain macros via chainId, add start delays, cap runtime (macroMaxMin), show tap ripples, or auto-pause when your finger touches near/anywhere.",
            "Nối tiếp macro bằng chainId, thêm độ trễ, giới hạn thời gian chạy, hiện sóng chạm hoặc tự tạm dừng khi bạn chạm màn hình.",
            "支持链式触发、启动延迟、最长运行限制、波纹提示及真实触控自动暂停。"),
        NvisTipEntry("macro_pixel", "macro", "Pixel Guard (Beta)", "Pixel Guard (Beta)", "像素守卫（测试）",
            "Samples a tiny brightness check every 500ms and stops running macros if the screen fades to black (e.g. crash/loading/disconnect).",
            "Lấy mẫu độ sáng rất nhẹ mỗi 500ms và tự dừng macro khi màn hình tối đen kéo dài (lỗi/ngắt kết nối).",
            "每 500ms 轻采样亮度，画面持续全黑时自动停止运行中的宏。"),
        NvisTipEntry("raw_recorder", "recorder", "1:1 Active-Hold Recorder", "Ghi thao tác 1:1", "1:1 实时录制器",
            "Records real touch DOWN/MOVE/UP timings into a separate nvis_templates.json file (up to 40 templates, 3500 frames) so settings stay snappy.",
            "Ghi chuẩn thời gian chạm/giữ/vuốt vào file riêng nvis_templates.json (tối đa 40 mẫu, 3500 frame) để không làm nặng cài đặt.",
            "以真实时间戳录制触控并独立保存至 nvis_templates.json，不拖慢设置存储。"),
        NvisTipEntry("lyre_studio", "lyre", "Lyre Studio & 21-Key Viz", "Lyre Studio & Phím 21 nốt", "协奏琴工作室与 21 键可视",
            "Includes live 21-key preview, -10s/+10s skip, Stealth 34dp dot, 3s countdown, gapless 80% prefetch, 21-key test song, 6 humanizers, Auto-Fit Key, and UTF-8/UTF-16 JSON import.",
            "Có bàn phím mini 21 phím trực tiếp, tua -10s/+10s, chấm ẩn 34dp, đếm ngược 3s, tải trước 80%, bài test 21 phím, 6 kiểu người thật, Auto-Fit Key và nhập JSON UTF-8/UTF-16.",
            "含实时 21 键可视、快退快进 10s、隐身圆点、3 秒倒计时、80% 预加载、21 键测试曲、6 种拟人预设及 UTF-8/UTF-16 导入。"),
        NvisTipEntry("popups", "popups", "Quiet / Off-by-Default Pop-ups", "Tắt Pop-up & Mặc định sạch", "安静模式与默认关闭",
            "All optional features and pop-ups start OFF on fresh install. Manage every alert category in Settings -> Notifications & Pop-ups.",
            "Mọi tính năng phụ và pop-up đều TẮT sẵn khi cài mới. Quản lý từng loại trong Cài đặt -> Thông báo & Pop-up.",
            "新安装默认关闭所有辅助功能和弹窗，可在设置 -> 通知与弹窗中单独开启。"),
    )

    fun title(e: NvisTipEntry): String = NvisAssistStore.tr(e.titleEn, e.titleVi, e.titleZh)
    fun body(e: NvisTipEntry): String = NvisAssistStore.tr(e.bodyEn, e.bodyVi, e.bodyZh)
}

package com.opencloudgaming.opennow

import android.content.Context
import android.os.SystemClock
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.opencloudgaming.opennow.ui.theme.OpenNowPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.math.ceil

// MARK: - Studio Filter Presets (All 24 Presets from v4.7.js)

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
        "Emerald" to 0xFF2CE58B,
        "Blue" to 0xFF0A84FF,
        "Red" to 0xFFFF453A,
        "Amber" to 0xFFFFD60A,
        "Cyan" to 0xFF64D2FF,
        "White" to 0xFFFFFFFF,
    )

    fun byId(id: String): NvisFilterPreset = all.firstOrNull { it.id == id } ?: all.first()
}

// MARK: - Persistent Game Assist Config

@Serializable
internal data class NvisAssistConfig(
    val threeFingerToggleUi: Boolean = true,
    val sessionTimer: Boolean = true,
    val sessionLimitMin: Int = 60,
    val afkGuard: Boolean = false,
    val oledDim: Float = 0f,
    val fxPresetId: String = "off",
    val fxContrast: Float = 1f,
    val fxSaturation: Float = 1f,
    val fxBrightness: Float = 0f,
    val fxTintAlpha: Float = 0f,
    val fxVignette: Float = 0f,
    val crosshairStyle: String = "off", // off, dot, cross, circle, tcross
    val crosshairSize: Float = 14f,
    val crosshairColor: Long = 0xFF2CE58B,
    val crosshairOpacity: Float = 0.9f,
    val lyreHumanStyle: String = "pro",
    val lyreSpeed: Float = 1.0f,
    val lyreTranspose: Int = 0,
    val lyreQueueMode: String = "loopAll",
    val lyreTwoThumbCap: Boolean = false,
    val lyreBreathPause: Boolean = true,
)

internal data class NvisCloudSong(
    val id: String,
    val name: String,
    val bpm: Int,
    val tag: String,
)

// MARK: - Process-Wide Singleton Store (Zero Allocation / Zero Recomposition Lag)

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

    private val httpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(6, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .build()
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
                fxTintAlpha = p.tintAlpha,
                fxVignette = p.vignette,
            )
        }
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
        toastText = if (uiHiddenByGesture) "UI Hidden (3-finger double-tap to show)" else "UI Shown"
    }

    suspend fun syncCloudLyre() {
        if (cloudSyncing) return
        cloudSyncing = true
        try {
            val songs = withContext(Dispatchers.IO) {
                val req = Request.Builder()
                    .url("https://lyre.nvirya.com/api/gfn/lyre/index")
                    .header("Accept", "application/json")
                    .build()
                httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use emptyList<NvisCloudSong>()
                    val body = resp.body?.string().orEmpty()
                    val root = json.parseToJsonElement(body) as? JsonObject ?: return@use emptyList()
                    val arr = root["songs"] as? JsonArray ?: return@use emptyList()
                    arr.mapNotNull { el ->
                        val o = el as? JsonObject ?: return@mapNotNull null
                        val id = o["id"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                        val name = o["name"]?.jsonPrimitive?.contentOrNull ?: "Untitled"
                        val bpm = o["bpm"]?.jsonPrimitive?.intOrNull ?: 120
                        val tag = o["tag"]?.jsonPrimitive?.contentOrNull ?: "Cloud"
                        NvisCloudSong(id, name, bpm, tag)
                    }
                }
            }
            cloudSongs = songs
            toastText = if (songs.isNotEmpty()) "Synced ${songs.size} Cloud Lyre songs" else "Cloud Lyre unavailable"
        } catch (_: Exception) {
            toastText = "Cloud Lyre sync failed"
        } finally {
            cloudSyncing = false
        }
    }
}

// MARK: - In-Stream Assist Overlay (Zero-Lag, Touch-Transparent + 3-Finger Double-Tap)

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun NvisNowStreamAssistOverlay(
    isStreaming: Boolean,
    hudHidden: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    LaunchedEffect(Unit) { NvisAssistStore.ensureLoaded(context) }

    val cfg = NvisAssistStore.config
    val preset = remember(cfg.fxPresetId) { NvisFilters.byId(cfg.fxPresetId) }

    // Auto-clear toast
    LaunchedEffect(NvisAssistStore.toastText) {
        if (NvisAssistStore.toastText != null) {
            delay(1400)
            NvisAssistStore.toastText = null
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .then(
                if (isStreaming && cfg.threeFingerToggleUi) {
                    Modifier.pointerInput(cfg.threeFingerToggleUi) {
                        var lastThreeFingerDownMs = 0L
                        var wasThreeFingers = false
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                val pressedCount = event.changes.count { it.pressed }
                                if (pressedCount >= 3 && !wasThreeFingers) {
                                    wasThreeFingers = true
                                    val now = SystemClock.uptimeMillis()
                                    if (now - lastThreeFingerDownMs in 80L..420L) {
                                        lastThreeFingerDownMs = 0L
                                        NvisAssistStore.toggleUiByGesture()
                                    } else {
                                        lastThreeFingerDownMs = now
                                    }
                                } else if (pressedCount == 0) {
                                    wasThreeFingers = false
                                }
                            }
                        }
                    }
                } else {
                    Modifier
                },
            ),
    ) {
        // 1. Studio Color Tint + Cinema Vignette + OLED Dimmer (Zero Touch Blocking)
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

        // 2. Crosshair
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
                        drawCircle(chColor, radius = r, center = Offset(cx, cy), style = androidx.compose.ui.graphics.drawscope.Stroke(stroke))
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

        // 3. Isolated 1Hz Session Timer Pill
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

        // 6. Subtle Toast Pill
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

// MARK: - Game Assist Panel (Shared by Settings & In-Stream Controls — Full TV D-Pad Support!)

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun NvisGameAssistPanel(
    inStream: Boolean = false,
    onClosePanel: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) { NvisAssistStore.ensureLoaded(context) }
    val cfg = NvisAssistStore.config

    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        // Quick Modes
        NvisCard(title = "Quick Modes", icon = Icons.Rounded.AutoAwesome) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                NvisModeButton("Balanced") { NvisAssistStore.applyQuickMode(context, "balanced") }
                NvisModeButton("Cinema") { NvisAssistStore.applyQuickMode(context, "cinema") }
                NvisModeButton("AFK Eco") { NvisAssistStore.applyQuickMode(context, "afk") }
                if (inStream) {
                    NvisModeButton("AFK Blackout") {
                        NvisAssistStore.afkBlackout = true
                        onClosePanel?.invoke()
                    }
                    NvisModeButton("Touch Lock") {
                        NvisAssistStore.touchLocked = true
                        onClosePanel?.invoke()
                    }
                }
            }
        }

        // Studio Color Filters (24 Presets) + Display
        NvisCard(title = "Studio Color Filters (24)", icon = Icons.Rounded.Tune) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                NvisFilters.all.forEach { preset ->
                    val selected = cfg.fxPresetId == preset.id
                    FilterChip(
                        selected = selected,
                        onClick = { NvisAssistStore.applyPreset(context, preset.id) },
                        label = {
                            Text(
                                preset.name,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontSize = 11.sp,
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = OpenNowPalette.AccentDefault.copy(alpha = 0.22f),
                            selectedLabelColor = OpenNowPalette.AccentDefault,
                            containerColor = OpenNowPalette.PanelRowRest,
                            labelColor = OpenNowPalette.TextPrimary,
                        ),
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            NvisSliderRow("Tint Strength", cfg.fxTintAlpha, 0f..0.35f, "${(cfg.fxTintAlpha * 100).toInt()}%") { v ->
                NvisAssistStore.update(context) { it.copy(fxTintAlpha = v) }
            }
            NvisSliderRow("Cinema Vignette", cfg.fxVignette, 0f..0.50f, "${(cfg.fxVignette * 100).toInt()}%") { v ->
                NvisAssistStore.update(context) { it.copy(fxVignette = v) }
            }
            NvisSliderRow("OLED Night Dimmer", cfg.oledDim, 0f..0.75f, "${(cfg.oledDim * 100).toInt()}%") { v ->
                NvisAssistStore.update(context) { it.copy(oledDim = v) }
            }
            OutlinedButton(
                onClick = {
                    NvisAssistStore.applyPreset(context, "off")
                    NvisAssistStore.update(context) { it.copy(oledDim = 0f) }
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Reset Picture")
            }
        }

        // Crosshair & Session & Gesture
        NvisCard(title = "Crosshair, Session & Controls", icon = Icons.Rounded.Bolt) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("off", "dot", "cross", "circle", "tcross").forEach { style ->
                    FilterChip(
                        selected = cfg.crosshairStyle == style,
                        onClick = { NvisAssistStore.update(context) { it.copy(crosshairStyle = style) } },
                        label = { Text(style.uppercase(Locale.US), fontSize = 11.sp) },
                    )
                }
            }
            if (cfg.crosshairStyle != "off") {
                NvisSliderRow("Crosshair Size", cfg.crosshairSize, 6f..36f, "${cfg.crosshairSize.toInt()}dp") { v ->
                    NvisAssistStore.update(context) { it.copy(crosshairSize = v) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Color", color = OpenNowPalette.TextMuted, fontSize = 12.sp)
                    Spacer(Modifier.weight(1f))
                    NvisFilters.crosshairColors.forEach { (_, hex) ->
                        val active = cfg.crosshairColor == hex
                        Box(
                            Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(Color(hex))
                                .border(if (active) 2.5.dp else 1.dp, Color.White, CircleShape)
                                .clickable { NvisAssistStore.update(context) { it.copy(crosshairColor = hex) } },
                        )
                    }
                }
            }

            NvisSwitchRow("3-Finger Double-Tap UI", cfg.threeFingerToggleUi) { on ->
                NvisAssistStore.update(context) { it.copy(threeFingerToggleUi = on) }
            }
            NvisSwitchRow("Session Countdown", cfg.sessionTimer) { on ->
                NvisAssistStore.update(context) { it.copy(sessionTimer = on) }
            }
            if (cfg.sessionTimer) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(60 to "60m", 180 to "3h", 360 to "6h", 480 to "8h").forEach { (mins, lbl) ->
                        FilterChip(
                            selected = cfg.sessionLimitMin == mins,
                            onClick = { NvisAssistStore.update(context) { it.copy(sessionLimitMin = mins) } },
                            label = { Text(lbl, fontSize = 11.sp) },
                        )
                    }
                    OutlinedButton(onClick = { NvisAssistStore.resetSessionTimer() }) {
                        Text("Reset Timer", fontSize = 11.sp)
                    }
                }
            }
            NvisSwitchRow("Anti-AFK Guard", cfg.afkGuard) { on ->
                NvisAssistStore.update(context) { it.copy(afkGuard = on) }
            }
        }

        // Cloud Lyre Studio
        NvisCard(title = "Cloud Lyre Studio", icon = Icons.Rounded.MusicNote) {
            Button(
                onClick = { scope.launch { NvisAssistStore.syncCloudLyre() } },
                colors = ButtonDefaults.buttonColors(
                    containerColor = OpenNowPalette.AccentDefault,
                    contentColor = OpenNowPalette.OnAccent,
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Rounded.CloudDownload, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    if (NvisAssistStore.cloudSyncing) "Syncing Cloud Lyre..."
                    else "Sync Cloud Lyre (${NvisAssistStore.cloudSongs.size} songs)",
                    fontWeight = FontWeight.SemiBold,
                )
            }
            NvisSliderRow("Speed", cfg.lyreSpeed, 0.5f..1.5f, String.format(Locale.US, "%.2fx", cfg.lyreSpeed)) { v ->
                NvisAssistStore.update(context) { it.copy(lyreSpeed = v) }
            }
            NvisSwitchRow("Two-Thumb Cap", cfg.lyreTwoThumbCap) { on ->
                NvisAssistStore.update(context) { it.copy(lyreTwoThumbCap = on) }
            }
            NvisSwitchRow("Breath Pause", cfg.lyreBreathPause) { on ->
                NvisAssistStore.update(context) { it.copy(lyreBreathPause = on) }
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
        shape = RoundedCornerShape(16.dp),
        color = OpenNowPalette.PanelAlt,
        border = BorderStroke(1.dp, OpenNowPalette.PanelHairline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(icon, null, tint = OpenNowPalette.AccentDefault, modifier = Modifier.size(18.dp))
                Text(title, color = OpenNowPalette.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
            content()
        }
    }
}

@Composable
private fun NvisModeButton(label: String, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        border = BorderStroke(1.dp, OpenNowPalette.PanelHairline),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = OpenNowPalette.PanelRowRest,
            contentColor = OpenNowPalette.TextPrimary,
        ),
    ) {
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun NvisSwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, color = OpenNowPalette.TextPrimary, fontSize = 13.sp, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = OpenNowPalette.OnAccent,
                checkedTrackColor = OpenNowPalette.AccentDefault,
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
            Text(label, color = OpenNowPalette.TextMuted, fontSize = 12.sp)
            Text(formatted, color = OpenNowPalette.TextPrimary, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = OpenNowPalette.AccentDefault,
                activeTrackColor = OpenNowPalette.AccentDefault,
            ),
        )
    }
}

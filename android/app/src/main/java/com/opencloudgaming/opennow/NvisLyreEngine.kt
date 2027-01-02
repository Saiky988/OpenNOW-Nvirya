package com.opencloudgaming.opennow

import android.content.Context
import android.os.SystemClock
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.opencloudgaming.opennow.ui.theme.OpenNowPalette
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

internal data class NvisLyreNote(
    val value: Int,
    val timeMs: Double,
    val holdMs: Double,
    val isKeyIndex: Boolean,
)

internal data class NvisLyreEvent(
    val timeMs: Double,
    val keyIndex: Int, // 0..20 (3 rows x 7 cols)
    val holdMs: Double,
    val isSlip: Boolean = false,
)

private data class PendingLyreRelease(
    val releaseWallMs: Long,
    val px: Double,
    val py: Double,
    val slot: Int,
    val keyIndex: Int,
)

internal object NvisLyreEngine {
    private const val API_BASE = "https://lyre.nvirya.com"
    private const val SYNC_TIMEOUT_MS = 12_000L
    private val json = Json { ignoreUnknownKeys = true }
    private val httpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(6, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .build()
    }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val noteCache = LinkedHashMap<String, List<NvisLyreNote>>(18, 0.75f, true)
    private val localImportedNotes = mutableMapOf<String, List<NvisLyreNote>>()
    private var playJob: Job? = null
    private var prefetchJob: Job? = null
    private var prefetchedSongId: String? = null
    private var syncWatchdogStartedMs = 0L

    private val semiToCol = intArrayOf(0, 0, 1, 1, 2, 3, 3, 4, 4, 5, 5, 6)
    private val semiToColUp = intArrayOf(0, 1, 1, 2, 2, 3, 4, 4, 5, 5, 6, 6)
    private val semiNatural = intArrayOf(0, -1, 1, -1, 2, 3, -1, 4, -1, 5, -1, 6)
    private val keyLabels = arrayOf(
        "Q", "W", "E", "R", "T", "Y", "U",
        "A", "S", "D", "F", "G", "H", "J",
        "Z", "X", "C", "V", "B", "N", "M",
    )

    val builtInTestSong = NvisCloudSong(
        id = NVIS_LYRE_TEST_SONG_ID,
        name = "21-Key Scale & Chord Test",
        bpm = 120,
        tag = "Test",
        noteCount = 24,
        durationMs = 5400.0,
    )

    var songs by mutableStateOf<List<NvisCloudSong>>(emptyList())
        private set
    var importedSongs by mutableStateOf<List<NvisCloudSong>>(emptyList())
        private set
    var syncing by mutableStateOf(false)
        private set
    var manifestStatus by mutableStateOf<String?>(null)
        private set
    var currentSong by mutableStateOf<NvisCloudSong?>(null)
        private set
    var isPlaying by mutableStateOf(false)
        private set
    var progress by mutableFloatStateOf(0f)
        private set
    var currentSongIndex by mutableIntStateOf(-1)
        private set
    var totalDurationMs by mutableStateOf(0.0)
        private set
    var currentTimeMs by mutableStateOf(0.0)
        private set
    var countdownSec by mutableIntStateOf(0)
        private set
    var stealthMinimized by mutableStateOf(false)
    var activeTag by mutableStateOf("All")
    var loopAMs by mutableStateOf<Double?>(null)
    var loopBMs by mutableStateOf<Double?>(null)
    var calibratingGrid by mutableStateOf(false)
    /** Live 21-key visualizer state: keyIndex (0..20) -> isSlip. */
    var activeKeys by mutableStateOf<Map<Int, Boolean>>(emptyMap())
        private set
    var lastAutoFitShift by mutableIntStateOf(0)
        private set

    /** 6 Humanizer presets matching JS v4.7. */
    val humanPresets: List<Pair<String, String>> = listOf(
        "pro" to "Pro (Natural)",
        "expressive" to "Expressive",
        "casual" to "Casual",
        "learner" to "Learner",
        "drunk" to "Drunk (Wild)",
        "off" to "Exact (Quantized)",
    )

    fun keyLabel(index: Int): String = keyLabels.getOrElse(index) { "?" }

    fun allSongs(): List<NvisCloudSong> = listOf(builtInTestSong) + importedSongs + songs

    fun sortedFilteredSongs(query: String, favIds: List<String>): List<NvisCloudSong> {
        val favSet = favIds.toSet()
        return allSongs()
            .filter { song ->
                (activeTag == "All" || song.tag == activeTag) &&
                    (query.isBlank() || song.name.contains(query, ignoreCase = true))
            }
            .sortedWith(
                compareByDescending<NvisCloudSong> { it.id in favSet }
                    .thenByDescending { it.id == NVIS_LYRE_TEST_SONG_ID }
                    .thenBy { it.name.lowercase() },
            )
    }

    fun availableTags(): List<String> {
        val tags = allSongs().map { it.tag }.filter { it.isNotBlank() }.distinct().sorted()
        return listOf("All") + tags
    }

    fun applyHumanStyle(context: Context, styleId: String) {
        val (jitter, rubato, spread, slipMode, slipRate, breath) = when (styleId) {
            "expressive" -> NvisHumanParams(6.0f, 0.35f, 12f, "grace", 0.02f, true)
            "casual" -> NvisHumanParams(8.5f, 0.25f, 14f, "neighbor", 0.04f, true)
            "learner" -> NvisHumanParams(12.0f, 0.40f, 20f, "drop", 0.07f, true)
            "drunk" -> NvisHumanParams(18.0f, 0.70f, 28f, "neighbor", 0.14f, true)
            "off" -> NvisHumanParams(0f, 0f, 0f, "off", 0f, false)
            else -> NvisHumanParams(3.5f, 0.12f, 6f, "off", 0.01f, true)
        }
        NvisAssistStore.update(context) {
            it.copy(
                lyreHumanStyle = styleId,
                lyreTimingJitter = jitter,
                lyreRubato = rubato,
                lyreChordSpread = spread,
                lyreSlipMode = slipMode,
                lyreSlipRate = slipRate,
                lyreBreathPause = breath,
            )
        }
    }

    private data class NvisHumanParams(
        val jitter: Float,
        val rubato: Float,
        val spread: Float,
        val slipMode: String,
        val slipRate: Float,
        val breath: Boolean,
    )

    fun clearABLoop() {
        loopAMs = null
        loopBMs = null
    }

    fun markLoopA() {
        loopAMs = currentTimeMs
        if (loopBMs != null && loopBMs!! <= currentTimeMs) loopBMs = null
    }

    fun markLoopB() {
        if (loopAMs == null) loopAMs = 0.0
        if (currentTimeMs > (loopAMs ?: 0.0) + 500.0) loopBMs = currentTimeMs
    }

    fun seekTo(fraction: Float) {
        val song = currentSong ?: return
        val clamped = fraction.coerceIn(0f, 1f)
        val startMs = clamped * totalDurationMs
        if (isPlaying) {
            play(song, NvisAssistStore.config, startAtMs = startMs, skipCountdown = true)
        } else {
            progress = clamped
            currentTimeMs = startMs
        }
    }

    fun skipByMs(deltaMs: Double) {
        val song = currentSong ?: return
        val target = (currentTimeMs + deltaMs).coerceIn(0.0, totalDurationMs.coerceAtLeast(1.0))
        if (isPlaying) {
            play(song, NvisAssistStore.config, startAtMs = target, skipCountdown = true)
        } else {
            currentTimeMs = target
            progress = if (totalDurationMs > 0.0) (target / totalDurationMs).toFloat().coerceIn(0f, 1f) else 0f
        }
    }

    /** Tap a key on the 21-key mini visualizer to preview/test alignment live. */
    fun testPlayKey(keyIndex: Int) {
        val idx = keyIndex.coerceIn(0, 20)
        val grid = NvisAssistStore.config.lyreGrid
        val colW = grid.w / 7f
        val rowH = grid.h / 3f
        val row = idx / 7
        val col = idx % 7
        val px = grid.x + colW * (col + 0.5f)
        val py = grid.y + rowH * (row + 0.5f)
        activeKeys = activeKeys + (idx to false)
        scope.launch {
            if (NvisTouchEngine.isAvailable()) {
                val slot = NvisTouchEngine.acquireSlot("lyre-test-$idx")
                NvisTouchEngine.send(TouchPhase.DOWN, px.toDouble(), py.toDouble(), slot, owner = "lyre-test-$idx")
                delay(90L)
                NvisTouchEngine.send(TouchPhase.UP, px.toDouble(), py.toDouble(), slot, owner = "lyre-test-$idx")
            } else {
                delay(180L)
            }
            activeKeys = activeKeys - idx
        }
    }

    fun importJsonBytes(bytes: ByteArray, fallbackName: String = "Imported Song"): NvisCloudSong? {
        val text = NvisStorageIO.decodeBytesSmart(bytes)
        return importJsonText(text, fallbackName)
    }

    fun importJsonText(raw: String, fallbackName: String = "Imported Song"): NvisCloudSong? {
        val trimmed = raw.trim().removePrefix("\uFEFF")
        if (trimmed.isEmpty()) return null
        return runCatching {
            val elem = json.parseToJsonElement(trimmed)
            var songName = fallbackName
            var bpm = 120
            val notesArr: JsonArray? = when (elem) {
                is JsonArray -> elem
                is JsonObject -> {
                    songName = elem["name"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: fallbackName
                    bpm = elem["bpm"]?.jsonPrimitive?.intOrNull ?: 120
                    (elem["notes"] as? JsonArray) ?: (elem["songNotes"] as? JsonArray)
                }
                else -> null
            }
            if (notesArr == null || notesArr.isEmpty()) return@runCatching null
            val parsed = parseNoteArray(notesArr)
            if (parsed.isEmpty()) return@runCatching null
            val dur = parsed.maxOfOrNull { it.timeMs + it.holdMs } ?: 0.0
            val song = NvisCloudSong(
                id = "local_${UUID.randomUUID()}",
                name = songName.take(64),
                bpm = bpm.coerceIn(30, 320),
                tag = "Local",
                noteCount = parsed.size,
                durationMs = dur,
            )
            localImportedNotes[song.id] = parsed
            importedSongs = (listOf(song) + importedSongs).take(30)
            NvisAssistStore.showToast(
                NvisAssistStore.tr("Imported ${parsed.size} notes", "Đã nhập ${parsed.size} nốt", "已导入 ${parsed.size} 个音符"),
            )
            song
        }.getOrElse {
            NvisAssistStore.showToast(
                NvisAssistStore.tr("Invalid Lyre JSON", "JSON bài đàn không hợp lệ", "曲谱 JSON 无效"),
            )
            null
        }
    }

    private fun parseNoteArray(arr: JsonArray): List<NvisLyreNote> = arr.mapNotNull { el ->
        when (el) {
            is JsonArray -> {
                if (el.size < 2) return@mapNotNull null
                val v = el[0].jsonPrimitive.intOrNull ?: el[0].jsonPrimitive.doubleOrNull?.toInt() ?: 60
                val t = el[1].jsonPrimitive.doubleOrNull ?: el[1].jsonPrimitive.intOrNull?.toDouble() ?: 0.0
                val h = if (el.size >= 3) (el[2].jsonPrimitive.doubleOrNull ?: 35.0) else 35.0
                val isK = if (el.size >= 4) ((el[3].jsonPrimitive.intOrNull ?: 0) == 1) else false
                NvisLyreNote(value = v, timeMs = t.coerceAtLeast(0.0), holdMs = h.coerceIn(18.0, 2500.0), isKeyIndex = isK)
            }
            is JsonObject -> {
                // Support common Genshin Sky Studio / JSON formats ({key:"1Key0", time:120})
                val t = el["time"]?.jsonPrimitive?.doubleOrNull ?: el["t"]?.jsonPrimitive?.doubleOrNull ?: return@mapNotNull null
                val rawKey = el["key"]?.jsonPrimitive?.contentOrNull
                val numVal = el["key"]?.jsonPrimitive?.intOrNull ?: el["note"]?.jsonPrimitive?.intOrNull ?: el["midi"]?.jsonPrimitive?.intOrNull
                val h = el["duration"]?.jsonPrimitive?.doubleOrNull ?: el["hold"]?.jsonPrimitive?.doubleOrNull ?: 40.0
                if (numVal != null) {
                    NvisLyreNote(value = numVal, timeMs = t.coerceAtLeast(0.0), holdMs = h.coerceIn(18.0, 2500.0), isKeyIndex = numVal in 0..20)
                } else if (rawKey != null) {
                    val keyIdx = rawKey.substringAfter("Key", "").toIntOrNull()
                        ?: return@mapNotNull null
                    NvisLyreNote(value = keyIdx.coerceIn(0, 20), timeMs = t.coerceAtLeast(0.0), holdMs = h.coerceIn(18.0, 2500.0), isKeyIndex = true)
                } else null
            }
            else -> null
        }
    }

    private fun buildTest21Notes(): List<NvisLyreNote> {
        val list = ArrayList<NvisLyreNote>(24)
        var t = 120.0
        for (k in 0..20) {
            list.add(NvisLyreNote(value = k, timeMs = t, holdMs = 70.0, isKeyIndex = true))
            t += 180.0
        }
        // Final C-major chord
        t += 120.0
        for (k in listOf(0, 2, 4, 7)) {
            list.add(NvisLyreNote(value = k, timeMs = t, holdMs = 360.0, isKeyIndex = true))
        }
        return list
    }

    /** Stall-protected syncIndex with >10s recovery and non-blocking manifest check. */
    suspend fun syncIndex() {
        val now = SystemClock.elapsedRealtime()
        if (syncing) {
            if (now - syncWatchdogStartedMs < 10_500L) return
            // Recover from a stalled sync lock
            syncing = false
        }
        syncing = true
        syncWatchdogStartedMs = now
        try {
            val loaded = withTimeoutOrNull(SYNC_TIMEOUT_MS) {
                withContext(Dispatchers.IO) {
                    checkManifestInternal()
                    val req = Request.Builder()
                        .url("$API_BASE/api/gfn/lyre/index")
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
                            val cnt = o["count"]?.jsonPrimitive?.intOrNull ?: o["noteCount"]?.jsonPrimitive?.intOrNull ?: 0
                            val dur = o["duration"]?.jsonPrimitive?.doubleOrNull ?: o["durationMs"]?.jsonPrimitive?.doubleOrNull ?: 0.0
                            NvisCloudSong(id, name, bpm, tag, cnt, dur)
                        }
                    }
                }
            }
            if (loaded != null) {
                songs = loaded
                NvisAssistStore.cloudSongs = loaded
                NvisAssistStore.showToast(
                    if (loaded.isNotEmpty()) {
                        NvisAssistStore.tr("Synced ${loaded.size} Cloud Lyre songs", "Đã đồng bộ ${loaded.size} bài Lyre", "已同步 ${loaded.size} 首曲目")
                    } else {
                        NvisAssistStore.tr("Cloud Lyre unavailable", "Cloud Lyre tạm không khả dụng", "云端曲库暂不可用")
                    },
                )
            } else {
                NvisAssistStore.showToast(
                    NvisAssistStore.tr("Lyre sync timed out (>12s)", "Đồng bộ Lyre quá hạn (>12s)", "曲库同步超时 (>12s)"),
                )
            }
        } catch (_: Exception) {
            NvisAssistStore.showToast(NvisAssistStore.tr("Cloud Lyre sync failed", "Đồng bộ Lyre lỗi", "云端曲库同步失败"))
        } finally {
            syncing = false
        }
    }

    private fun checkManifestInternal() {
        runCatching {
            val req = Request.Builder()
                .url("$API_BASE/api/gfn/manifest")
                .header("Accept", "application/json")
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    val body = resp.body?.string().orEmpty()
                    val obj = json.parseToJsonElement(body) as? JsonObject
                    val ver = obj?.get("version")?.jsonPrimitive?.contentOrNull
                    manifestStatus = ver ?: "ok"
                }
            }
        }
    }

    private suspend fun fetchNotes(songId: String): List<NvisLyreNote>? {
        if (songId == NVIS_LYRE_TEST_SONG_ID) return buildTest21Notes()
        localImportedNotes[songId]?.let { return it }
        synchronized(noteCache) {
            noteCache[songId]?.let { return it }
        }
        return withTimeoutOrNull(10_000L) {
            withContext(Dispatchers.IO) {
                val encoded = URLEncoder.encode(songId, "UTF-8").replace("+", "%20")
                val req = Request.Builder()
                    .url("$API_BASE/api/gfn/lyre/songs/$encoded")
                    .header("Accept", "application/json")
                    .build()
                runCatching {
                    httpClient.newCall(req).execute().use { resp ->
                        if (!resp.isSuccessful) return@use null
                        val body = resp.body?.string().orEmpty()
                        val root = json.parseToJsonElement(body) as? JsonObject ?: return@use null
                        val arr = root["notes"] as? JsonArray ?: return@use null
                        val parsed = parseNoteArray(arr)
                        if (parsed.isEmpty()) return@use null
                        synchronized(noteCache) {
                            noteCache[songId] = parsed
                            while (noteCache.size > 16) {
                                val firstKey = noteCache.keys.firstOrNull() ?: break
                                noteCache.remove(firstKey)
                            }
                        }
                        parsed
                    }
                }.getOrNull()
            }
        }
    }

    /** Computes the transpose (-6..+5) yielding the fewest accidentals (black keys). */
    private fun computeAutoFitShift(notes: List<NvisLyreNote>): Int {
        val midiNotes = notes.filter { !it.isKeyIndex }.map { it.value }
        if (midiNotes.isEmpty()) return 0
        var bestShift = 0
        var bestMisses = Int.MAX_VALUE
        for (shift in 0..11) {
            val s = if (shift <= 6) shift else shift - 12
            var misses = 0
            for (m in midiNotes) {
                val semi = (((m + s - 48) % 12) + 12) % 12
                if (semiNatural[semi] < 0) misses += 1
            }
            if (misses < bestMisses) {
                bestMisses = misses
                bestShift = s
            }
        }
        return bestShift
    }

    private fun buildEvents(notes: List<NvisLyreNote>, cfg: NvisAssistConfig): List<NvisLyreEvent> {
        val autoShift = if (cfg.lyreAutoFitKey) computeAutoFitShift(notes) else 0
        lastAutoFitShift = autoShift
        val effectiveTranspose = if (cfg.lyreAutoFitKey) autoShift else nvClamp(cfg.lyreTranspose, -12, 12)

        val mapped = ArrayList<NvisLyreEvent>(notes.size)
        for (n in notes) {
            val k: Int = if (n.isKeyIndex) {
                val oct = nvClamp(n.value / 7, 0, 2)
                val col = nvClamp(n.value % 7, 0, 6)
                val row = if (cfg.lyreRowOrder == "lowTop") oct else (2 - oct)
                row * 7 + col
            } else {
                var midi = n.value + effectiveTranspose
                while (midi < 48) midi += 12
                while (midi > 83) midi -= 12
                val oct = nvClamp((midi - 48) / 12, 0, 2)
                val semi = ((midi - 48) % 12 + 12) % 12
                val col = when (cfg.lyreSharpMode) {
                    "skip" -> {
                        val c = semiNatural[semi]
                        if (c < 0) continue
                        c
                    }
                    "up" -> semiToColUp[semi]
                    else -> semiToCol[semi]
                }
                val row = if (cfg.lyreRowOrder == "lowTop") oct else (2 - oct)
                row * 7 + col
            }
            if (k in 0..20) mapped.add(NvisLyreEvent(n.timeMs, k, n.holdMs))
        }
        mapped.sortWith(compareBy<NvisLyreEvent> { it.timeMs }.thenBy { it.keyIndex })

        val human = cfg.lyreHumanStyle != "off"
        val jitterAmp = if (human) nvClamp(cfg.lyreTimingJitter.toDouble(), 0.0, 25.0) else 0.0
        val rubatoAmp = if (human) nvClamp(cfg.lyreRubato.toDouble(), 0.0, 1.0) * 18.0 else 0.0
        val spreadMs = if (human) nvClamp(cfg.lyreChordSpread.toDouble(), 0.0, 35.0) else 0.0
        val slipMode = if (human) cfg.lyreSlipMode else "off"
        val slipRate = nvClamp(cfg.lyreSlipRate.toDouble(), 0.0, 0.25)

        val out = ArrayList<NvisLyreEvent>(mapped.size + 8)
        var i = 0
        while (i < mapped.size) {
            var j = i + 1
            while (j < mapped.size && abs(mapped[j].timeMs - mapped[i].timeMs) < 8.0) j++
            val limit = if (human && cfg.lyreTwoThumbCap && (j - i) > 2) i + 2 else j
            for (idx in i until limit) {
                val e = mapped[idx]
                val rubatoWave = if (rubatoAmp > 0.0) sin(e.timeMs / 2400.0) * rubatoAmp else 0.0
                val jitter = if (human) nvRandGauss() * jitterAmp else 0.0
                val spread = if (human) (idx - i) * spreadMs else 0.0
                val targetT = (e.timeMs + rubatoWave + jitter + spread).coerceAtLeast(0.0)
                if (slipMode != "off" && slipRate > 0.0 && Random.nextDouble() < slipRate) {
                    when (slipMode) {
                        "drop" -> continue
                        "grace" -> {
                            val neighbor = (e.keyIndex + if (Random.nextBoolean()) 1 else -1).coerceIn(0, 20)
                            out.add(NvisLyreEvent((targetT - 35.0).coerceAtLeast(0.0), neighbor, 24.0, isSlip = true))
                            out.add(e.copy(timeMs = targetT))
                        }
                        "neighbor" -> {
                            val neighbor = (e.keyIndex + if (Random.nextBoolean()) 1 else -1).coerceIn(0, 20)
                            out.add(e.copy(timeMs = targetT, keyIndex = neighbor, isSlip = true))
                        }
                        else -> out.add(e.copy(timeMs = targetT))
                    }
                } else {
                    out.add(e.copy(timeMs = targetT))
                }
            }
            i = j
        }
        out.sortBy { it.timeMs }
        return out
    }

    private fun pickNextSong(cfg: NvisAssistConfig): NvisCloudSong? {
        val pool = allSongs().let { list ->
            if (activeTag == "All") list else list.filter { it.tag == activeTag }.ifEmpty { list }
        }
        if (pool.size <= 1) return null
        return when (cfg.lyreQueueMode) {
            "shuffle" -> pool[Random.nextInt(pool.size)]
            "loopAll" -> {
                val idx = pool.indexOfFirst { it.id == currentSong?.id }
                pool[(idx + 1).mod(pool.size)]
            }
            else -> null
        }
    }

    private fun triggerPrefetchIfNeeded(cfg: NvisAssistConfig) {
        if (prefetchedSongId != null || prefetchJob?.isActive == true) return
        val next = pickNextSong(cfg) ?: return
        if (next.id == currentSong?.id || next.id == NVIS_LYRE_TEST_SONG_ID) return
        prefetchedSongId = next.id
        prefetchJob = scope.launch {
            fetchNotes(next.id)
        }
    }

    private fun drainDueReleases(pending: MutableList<PendingLyreRelease>, nowWallMs: Long, forceAll: Boolean = false) {
        var idx = pending.size - 1
        while (idx >= 0) {
            val r = pending[idx]
            if (forceAll || nowWallMs >= r.releaseWallMs) {
                NvisTouchEngine.send(TouchPhase.UP, r.px, r.py, r.slot, owner = "lyre")
                activeKeys = activeKeys - r.keyIndex
                pending.removeAt(idx)
            }
            idx -= 1
        }
    }

    fun play(song: NvisCloudSong, cfg: NvisAssistConfig, startAtMs: Double = 0.0, skipCountdown: Boolean = false) {
        if (!NvisTouchEngine.isAvailable()) {
            NvisAssistStore.showToast(
                NvisAssistStore.tr("Start a native touch stream to play", "Vào stream cảm ứng để phát đàn", "请先开启触控串流"),
            )
            return
        }
        stop(resetLoop = song.id != currentSong?.id)
        currentSong = song
        currentSongIndex = allSongs().indexOfFirst { it.id == song.id }
        prefetchedSongId = null
        isPlaying = true
        if (startAtMs <= 0.0) {
            progress = 0f
            currentTimeMs = 0.0
        }

        playJob = scope.launch {
            val pendingReleases = ArrayList<PendingLyreRelease>(12)
            try {
                if (cfg.lyreCountdown && !skipCountdown && startAtMs <= 0.0) {
                    for (c in 3 downTo 1) {
                        countdownSec = c
                        delay(1000L)
                    }
                    countdownSec = 0
                }
                val rawNotes = fetchNotes(song.id)
                if (rawNotes.isNullOrEmpty()) {
                    NvisAssistStore.showToast(NvisAssistStore.tr("Unable to load song notes", "Không tải được nốt nhạc", "无法加载乐谱"))
                    isPlaying = false
                    return@launch
                }
                val speed = nvClamp(cfg.lyreSpeed.toDouble(), 0.5, 1.5)
                val events = buildEvents(rawNotes, cfg)
                if (events.isEmpty()) {
                    isPlaying = false
                    return@launch
                }
                if (cfg.lyreAutoFitKey && lastAutoFitShift != 0) {
                    NvisAssistStore.showToast("Auto-Key: ${if (lastAutoFitShift > 0) "+" else ""}$lastAutoFitShift st")
                }
                val totalMs = (events.last().timeMs / speed).coerceAtLeast(1.0)
                totalDurationMs = totalMs
                var offsetMs = startAtMs.coerceIn(0.0, totalMs)
                val grid = cfg.lyreGrid
                val colW = grid.w / 7f
                val rowH = grid.h / 3f

                while (true) {
                    val startWallMs = SystemClock.elapsedRealtime() - offsetMs.roundToInt().toLong()
                    var jumpedToLoop = false
                    for ((idx, ev) in events.withIndex()) {
                        val targetMs = ev.timeMs / speed
                        if (targetMs < offsetMs - 10.0) continue
                        val b = loopBMs
                        val a = loopAMs
                        if (a != null && b != null && b > a + 500.0 && targetMs >= b) {
                            drainDueReleases(pendingReleases, SystemClock.elapsedRealtime(), forceAll = true)
                            offsetMs = a
                            jumpedToLoop = true
                            break
                        }

                        // Single-loop scheduler: wake up for whichever comes first (next note OR earliest release)
                        val noteWallMs = startWallMs + targetMs.roundToInt().toLong()
                        while (true) {
                            val nowWall = SystemClock.elapsedRealtime()
                            drainDueReleases(pendingReleases, nowWall)
                            if (nowWall >= noteWallMs) break
                            val nextRelWall = pendingReleases.minOfOrNull { it.releaseWallMs } ?: Long.MAX_VALUE
                            val wakeWall = minOf(noteWallMs, nextRelWall)
                            val sleepMs = (wakeWall - nowWall).coerceIn(1L, 120L)
                            delay(sleepMs)
                        }

                        val curCfg = NvisAssistStore.config
                        if (curCfg.lyreBreathPause && idx > 0 && idx % 64 == 0) {
                            delay(nvRandRange(80.0, 180.0).roundToInt().toLong())
                        }
                        val row = ev.keyIndex / 7
                        val col = ev.keyIndex % 7
                        val driftX = if (curCfg.lyreHandDrift) nvRandGauss().toFloat() * 0.7f else 0f
                        val driftY = if (curCfg.lyreHandDrift) nvRandGauss().toFloat() * 0.55f else 0f
                        val humanJitterX = if (curCfg.lyreHumanStyle != "off") nvRandGauss().toFloat() * 0.35f else 0f
                        val humanJitterY = if (curCfg.lyreHumanStyle != "off") nvRandGauss().toFloat() * 0.35f else 0f
                        val px = (grid.x + colW * (col + 0.5f) + driftX + humanJitterX).toDouble()
                        val py = (grid.y + rowH * (row + 0.5f) + driftY + humanJitterY).toDouble()

                        val slot = NvisTouchEngine.nextSlot()
                        NvisTouchEngine.send(TouchPhase.DOWN, px, py, slot, owner = "lyre")
                        activeKeys = activeKeys + (ev.keyIndex to ev.isSlip)
                        val tapMs = if (curCfg.lyreTouchMode == "sustain") {
                            (ev.holdMs / speed).coerceIn(28.0, 1200.0).roundToInt().toLong()
                        } else {
                            ev.holdMs.coerceIn(22.0, 75.0).roundToInt().toLong()
                        }
                        pendingReleases.add(
                            PendingLyreRelease(
                                releaseWallMs = SystemClock.elapsedRealtime() + tapMs,
                                px = px,
                                py = py,
                                slot = slot,
                                keyIndex = ev.keyIndex,
                            ),
                        )

                        currentTimeMs = targetMs
                        val prog = (targetMs / totalMs).toFloat().coerceIn(0f, 1f)
                        progress = prog
                        if (prog >= 0.80f) {
                            triggerPrefetchIfNeeded(curCfg)
                        }
                    }
                    if (!jumpedToLoop) break
                }

                // Drain remaining held notes cleanly
                while (pendingReleases.isNotEmpty()) {
                    val nowWall = SystemClock.elapsedRealtime()
                    drainDueReleases(pendingReleases, nowWall)
                    if (pendingReleases.isNotEmpty()) {
                        val nextRel = pendingReleases.minOf { it.releaseWallMs }
                        delay((nextRel - nowWall).coerceIn(1L, 80L))
                    }
                }
                progress = 1f
                isPlaying = false
                val latestCfg = NvisAssistStore.config
                val pool = allSongs().let { list ->
                    if (activeTag == "All") list else list.filter { it.tag == activeTag }.ifEmpty { list }
                }
                if (latestCfg.lyreQueueMode == "loopOne") {
                    play(song, latestCfg, skipCountdown = true)
                } else if (latestCfg.lyreQueueMode == "loopAll" && pool.size > 1) {
                    playNext(latestCfg, skipCountdown = true)
                } else if (latestCfg.lyreQueueMode == "shuffle" && pool.size > 1) {
                    val next = pool[Random.nextInt(pool.size)]
                    play(next, latestCfg, skipCountdown = true)
                }
            } catch (_: CancellationException) {
                // Stopped by user
            } finally {
                drainDueReleases(pendingReleases, SystemClock.elapsedRealtime(), forceAll = true)
                activeKeys = emptyMap()
                countdownSec = 0
                if (playJob?.isActive != true) {
                    isPlaying = false
                }
            }
        }
    }

    fun playNext(cfg: NvisAssistConfig, skipCountdown: Boolean = false) {
        val pool = allSongs().let { list ->
            if (activeTag == "All") list else list.filter { it.tag == activeTag }.ifEmpty { list }
        }
        if (pool.isEmpty()) return
        val curInPool = pool.indexOfFirst { it.id == currentSong?.id }
        val nextIdx = (curInPool + 1).mod(pool.size)
        play(pool[nextIdx], cfg, skipCountdown = skipCountdown)
    }

    fun stop(resetLoop: Boolean = false) {
        playJob?.cancel()
        playJob = null
        prefetchJob?.cancel()
        prefetchJob = null
        isPlaying = false
        countdownSec = 0
        progress = 0f
        currentTimeMs = 0.0
        activeKeys = emptyMap()
        if (resetLoop) clearABLoop()
        NvisTouchEngine.releaseOwner("lyre")
    }
}

// MARK: - 21-Key Live Mini Visualizer (Highlights Active & Slip Notes + Tap-to-Test)

@Composable
internal fun NvisLyreMiniVisualizer(
    modifier: Modifier = Modifier,
) {
    val active = NvisLyreEngine.activeKeys
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Color.Black.copy(alpha = 0.28f))
            .padding(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        for (row in 0 until 3) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                for (col in 0 until 7) {
                    val idx = row * 7 + col
                    val isSlip = active[idx]
                    val lit = isSlip != null
                    val bg = when {
                        isSlip == true -> OpenNowPalette.StatusFair
                        lit -> OpenNowPalette.AccentDefault
                        else -> Color.White.copy(alpha = 0.08f)
                    }
                    val fg = if (lit) OpenNowPalette.OnAccent else OpenNowPalette.TextPrimary.copy(alpha = 0.85f)
                    Box(
                        Modifier
                            .weight(1f)
                            .height(26.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(bg)
                            .border(0.6.dp, Color.White.copy(alpha = if (lit) 0.55f else 0.14f), RoundedCornerShape(6.dp))
                            .clickable { NvisLyreEngine.testPlayKey(idx) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            NvisLyreEngine.keyLabel(idx),
                            color = fg,
                            fontSize = 9.5.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}

// MARK: - Floating Mini Lyre Bar (Stealth 34dp Dot + -10s/+10s + Countdown)

@Composable
internal fun NvisLyreFloatingBarOverlay(
    onOpenControls: () -> Unit,
    onDismissBar: () -> Unit,
) {
    val song = NvisLyreEngine.currentSong ?: return
    val playing = NvisLyreEngine.isPlaying
    val stealth = NvisLyreEngine.stealthMinimized
    val cfg = NvisAssistStore.config
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }
    Box(Modifier.fillMaxSize()) {
        if (stealth) {
            Surface(
                onClick = { NvisLyreEngine.stealthMinimized = false },
                shape = CircleShape,
                color = OpenNowPalette.PanelOverVideo,
                border = BorderStroke(1.2.dp, if (playing) OpenNowPalette.AccentDefault else OpenNowPalette.PanelHairline),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 12.dp, end = 12.dp)
                    .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
                    .size(34.dp)
                    .streamTouchPassthrough("nvis-lyre-stealth")
                    .pointerInput(Unit) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            offsetX += dragAmount.x
                            offsetY += dragAmount.y
                        }
                    },
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = if (playing) OpenNowPalette.AccentDefault else OpenNowPalette.TextMuted,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        } else {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = OpenNowPalette.PanelOverVideo,
                border = BorderStroke(1.dp, OpenNowPalette.PanelHairline),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 12.dp)
                    .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
                    .streamTouchPassthrough("nvis-lyre-bar")
                    .pointerInput(Unit) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            offsetX += dragAmount.x
                            offsetY += dragAmount.y
                        }
                    },
            ) {
                Column(
                    Modifier.padding(horizontal = 10.dp, vertical = 6.dp).width(310.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        IconButton(
                            onClick = { if (playing) NvisLyreEngine.stop() else NvisLyreEngine.play(song, cfg) },
                            modifier = Modifier.size(28.dp),
                        ) {
                            Icon(
                                if (playing) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = if (playing) OpenNowPalette.StatusPoor else OpenNowPalette.AccentDefault,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        IconButton(onClick = { NvisLyreEngine.skipByMs(-10_000.0) }, modifier = Modifier.size(24.dp)) {
                            Icon(Icons.Rounded.FastRewind, null, tint = OpenNowPalette.TextPrimary, modifier = Modifier.size(14.dp))
                        }
                        IconButton(onClick = { NvisLyreEngine.skipByMs(10_000.0) }, modifier = Modifier.size(24.dp)) {
                            Icon(Icons.Rounded.FastForward, null, tint = OpenNowPalette.TextPrimary, modifier = Modifier.size(14.dp))
                        }
                        Text(
                            if (NvisLyreEngine.countdownSec > 0) "Starting in ${NvisLyreEngine.countdownSec}s…" else song.name,
                            color = if (NvisLyreEngine.countdownSec > 0) OpenNowPalette.StatusFair else OpenNowPalette.TextPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).padding(horizontal = 2.dp),
                        )
                        IconButton(onClick = { NvisLyreEngine.playNext(cfg) }, modifier = Modifier.size(24.dp)) {
                            Icon(Icons.Rounded.SkipNext, null, tint = OpenNowPalette.AccentDefault, modifier = Modifier.size(16.dp))
                        }
                        IconButton(onClick = { NvisLyreEngine.stealthMinimized = true }, modifier = Modifier.size(24.dp)) {
                            Icon(Icons.Rounded.Remove, null, tint = OpenNowPalette.TextMuted, modifier = Modifier.size(14.dp))
                        }
                        IconButton(onClick = onDismissBar, modifier = Modifier.size(22.dp)) {
                            Icon(Icons.Rounded.Close, null, tint = OpenNowPalette.TextMuted, modifier = Modifier.size(14.dp))
                        }
                    }
                    Slider(
                        value = NvisLyreEngine.progress,
                        onValueChange = { NvisLyreEngine.seekTo(it) },
                        colors = SliderDefaults.colors(
                            thumbColor = OpenNowPalette.AccentDefault,
                            activeTrackColor = OpenNowPalette.AccentDefault,
                            inactiveTrackColor = OpenNowPalette.PanelHairline,
                        ),
                        modifier = Modifier.fillMaxWidth().height(20.dp).padding(horizontal = 4.dp),
                    )
                }
            }
        }
    }
}

@Composable
internal fun NvisLyreGridCalibrationOverlay(
    context: Context,
    onDone: () -> Unit,
) {
    val cfg = NvisAssistStore.config
    val grid = cfg.lyreGrid
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val fullW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val fullH = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val leftPx = (grid.x / 100f) * fullW
        val topPx = (grid.y / 100f) * fullH

        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.28f)),
        )

        Box(
            Modifier
                .offset { IntOffset(leftPx.roundToInt(), topPx.roundToInt()) }
                .size(width = maxWidth * (grid.w / 100f), height = maxHeight * (grid.h / 100f))
                .border(2.dp, OpenNowPalette.AccentDefault, RoundedCornerShape(10.dp))
                .background(OpenNowPalette.AccentDefault.copy(alpha = 0.12f), RoundedCornerShape(10.dp))
                .pointerInput(Unit) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        NvisAssistStore.update(context) { current ->
                            val g = current.lyreGrid
                            val nx = (g.x + dragAmount.x / fullW * 100f).coerceIn(0f, 100f - g.w)
                            val ny = (g.y + dragAmount.y / fullH * 100f).coerceIn(0f, 100f - g.h)
                            current.copy(lyreGrid = g.copy(x = nx, y = ny))
                        }
                    }
                },
        ) {
            Column(Modifier.fillMaxSize()) {
                repeat(3) {
                    Row(Modifier.weight(1f).fillMaxWidth()) {
                        repeat(7) {
                            Box(
                                Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .border(0.5.dp, Color.White.copy(alpha = 0.35f)),
                            )
                        }
                    }
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = OpenNowPalette.PanelOverVideo,
            border = BorderStroke(1.dp, OpenNowPalette.PanelHairline),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 18.dp),
        ) {
            Row(
                Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Drag to align 3×7 Lyre grid", color = OpenNowPalette.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Button(
                    onClick = onDone,
                    colors = ButtonDefaults.buttonColors(containerColor = OpenNowPalette.AccentDefault, contentColor = OpenNowPalette.OnAccent),
                ) {
                    Icon(Icons.Rounded.Check, null, modifier = Modifier.size(16.dp))
                    Text("Done", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

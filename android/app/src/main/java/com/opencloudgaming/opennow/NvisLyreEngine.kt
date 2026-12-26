package com.opencloudgaming.opennow

import android.content.Context
import android.os.SystemClock
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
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
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.math.roundToInt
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
)

internal object NvisLyreEngine {
    private const val API_BASE = "https://lyre.nvirya.com"
    private val json = Json { ignoreUnknownKeys = true }
    private val httpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(6, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .build()
    }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val noteCache = LinkedHashMap<String, List<NvisLyreNote>>(16, 0.75f, true)
    private var playJob: Job? = null

    private val semiToCol = intArrayOf(0, 0, 1, 1, 2, 3, 3, 4, 4, 5, 5, 6)
    private val semiToColUp = intArrayOf(0, 1, 1, 2, 2, 3, 4, 4, 5, 5, 6, 6)
    private val semiNatural = intArrayOf(0, -1, 1, -1, 2, 3, -1, 4, -1, 5, -1, 6)

    var songs by mutableStateOf<List<NvisCloudSong>>(emptyList())
        private set
    var syncing by mutableStateOf(false)
        private set
    var currentSong by mutableStateOf<NvisCloudSong?>(null)
        private set
    var isPlaying by mutableStateOf(false)
        private set
    var progress by mutableFloatStateOf(0f)
        private set
    var currentSongIndex by mutableIntStateOf(-1)
        private set
    var calibratingGrid by mutableStateOf(false)

    suspend fun syncIndex() {
        if (syncing) return
        syncing = true
        try {
            val loaded = withContext(Dispatchers.IO) {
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
                        NvisCloudSong(id, name, bpm, tag)
                    }
                }
            }
            songs = loaded
            NvisAssistStore.cloudSongs = loaded
            NvisAssistStore.toastText = if (loaded.isNotEmpty()) "Synced ${loaded.size} Cloud Lyre songs" else "Cloud Lyre unavailable"
        } catch (_: Exception) {
            NvisAssistStore.toastText = "Cloud Lyre sync failed"
        } finally {
            syncing = false
        }
    }

    private suspend fun fetchNotes(songId: String): List<NvisLyreNote>? {
        synchronized(noteCache) {
            noteCache[songId]?.let { return it }
        }
        return withContext(Dispatchers.IO) {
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
                    val parsed = arr.mapNotNull { el ->
                        val n = el as? JsonArray ?: return@mapNotNull null
                        if (n.size < 2) return@mapNotNull null
                        val v = n[0].jsonPrimitive.intOrNull ?: n[0].jsonPrimitive.doubleOrNull?.toInt() ?: 60
                        val t = n[1].jsonPrimitive.doubleOrNull ?: n[1].jsonPrimitive.intOrNull?.toDouble() ?: 0.0
                        val h = if (n.size >= 3) (n[2].jsonPrimitive.doubleOrNull ?: 35.0) else 35.0
                        val isK = if (n.size >= 4) ((n[3].jsonPrimitive.intOrNull ?: 0) == 1) else false
                        NvisLyreNote(value = v, timeMs = t.coerceAtLeast(0.0), holdMs = h.coerceIn(18.0, 2000.0), isKeyIndex = isK)
                    }
                    if (parsed.isEmpty()) return@use null
                    synchronized(noteCache) {
                        noteCache[songId] = parsed
                        while (noteCache.size > 15) {
                            val firstKey = noteCache.keys.firstOrNull() ?: break
                            noteCache.remove(firstKey)
                        }
                    }
                    parsed
                }
            }.getOrNull()
        }
    }

    private fun buildEvents(notes: List<NvisLyreNote>, cfg: NvisAssistConfig): List<NvisLyreEvent> {
        val mapped = ArrayList<NvisLyreEvent>(notes.size)
        for (n in notes) {
            val k: Int = if (n.isKeyIndex) {
                val oct = nvClamp(n.value / 7, 0, 2)
                val col = nvClamp(n.value % 7, 0, 6)
                val row = if (cfg.lyreRowOrder == "lowTop") oct else (2 - oct)
                row * 7 + col
            } else {
                var midi = n.value + nvClamp(cfg.lyreTranspose, -12, 12)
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
        val jitterAmp = if (human) nvClamp(cfg.lyreTimingJitter.toDouble(), 0.0, 20.0) else 0.0
        val out = ArrayList<NvisLyreEvent>(mapped.size)
        var i = 0
        while (i < mapped.size) {
            var j = i + 1
            while (j < mapped.size && abs(mapped[j].timeMs - mapped[i].timeMs) < 8.0) j++
            val limit = if (human && cfg.lyreTwoThumbCap && (j - i) > 2) i + 2 else j
            for (idx in i until limit) {
                val e = mapped[idx]
                val jitter = if (human) nvRandGauss() * jitterAmp else 0.0
                val spread = if (human) (idx - i) * 5.0 else 0.0
                out.add(e.copy(timeMs = (e.timeMs + jitter + spread).coerceAtLeast(0.0)))
            }
            i = j
        }
        out.sortBy { it.timeMs }
        return out
    }

    fun play(song: NvisCloudSong, cfg: NvisAssistConfig) {
        if (!NvisTouchEngine.isAvailable()) {
            NvisAssistStore.toastText = "Start a native touch stream to play"
            return
        }
        stop()
        currentSong = song
        currentSongIndex = songs.indexOfFirst { it.id == song.id }
        isPlaying = true
        progress = 0f

        playJob = scope.launch {
            try {
                val rawNotes = fetchNotes(song.id)
                if (rawNotes.isNullOrEmpty()) {
                    NvisAssistStore.toastText = "Unable to load song notes"
                    isPlaying = false
                    return@launch
                }
                val speed = nvClamp(cfg.lyreSpeed.toDouble(), 0.5, 1.5)
                val events = buildEvents(rawNotes, cfg)
                if (events.isEmpty()) {
                    isPlaying = false
                    return@launch
                }
                val totalMs = (events.last().timeMs / speed).coerceAtLeast(1.0)
                val startWallMs = SystemClock.elapsedRealtime()
                val grid = cfg.lyreGrid
                val colW = grid.w / 7f
                val rowH = grid.h / 3f

                for ((idx, ev) in events.withIndex()) {
                    val targetMs = ev.timeMs / speed
                    val waitMs = (startWallMs + targetMs.roundToInt().toLong()) - SystemClock.elapsedRealtime()
                    if (waitMs > 0L) delay(waitMs)
                    if (cfg.lyreBreathPause && idx > 0 && idx % 64 == 0) {
                        delay(nvRandRange(80.0, 180.0).roundToInt().toLong())
                    }
                    val row = ev.keyIndex / 7
                    val col = ev.keyIndex % 7
                    val px = grid.x + colW * (col + 0.5f) + (if (cfg.lyreHumanStyle != "off") nvRandGauss().toFloat() * 0.4f else 0f)
                    val py = grid.y + rowH * (row + 0.5f) + (if (cfg.lyreHumanStyle != "off") nvRandGauss().toFloat() * 0.4f else 0f)
                    val slot = NvisTouchEngine.nextSlot()
                    NvisTouchEngine.send(TouchPhase.DOWN, px.toDouble(), py.toDouble(), slot)
                    val tapMs = ev.holdMs.coerceIn(22.0, 75.0).roundToInt().toLong()
                    scope.launch {
                        delay(tapMs)
                        NvisTouchEngine.send(TouchPhase.UP, px.toDouble(), py.toDouble(), slot)
                    }
                    progress = (targetMs / totalMs).toFloat().coerceIn(0f, 1f)
                }
                progress = 1f
                isPlaying = false
                if (cfg.lyreQueueMode == "loopOne") {
                    play(song, NvisAssistStore.config)
                } else if (cfg.lyreQueueMode == "loopAll" && songs.size > 1) {
                    playNext(NvisAssistStore.config)
                } else if (cfg.lyreQueueMode == "shuffle" && songs.size > 1) {
                    val next = songs[Random.nextInt(songs.size)]
                    play(next, NvisAssistStore.config)
                }
            } catch (_: CancellationException) {
                // Stopped by user
            } finally {
                if (playJob?.isActive != true) {
                    isPlaying = false
                }
            }
        }
    }

    fun playNext(cfg: NvisAssistConfig) {
        if (songs.isEmpty()) return
        val nextIdx = (currentSongIndex + 1).mod(songs.size)
        play(songs[nextIdx], cfg)
    }

    fun stop() {
        playJob?.cancel()
        playJob = null
        isPlaying = false
        progress = 0f
        NvisTouchEngine.cancelAll()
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
        val boxW = (grid.w / 100f) * fullW
        val boxH = (grid.h / 100f) * fullH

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

package com.opencloudgaming.opennow

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

// MARK: - Portable Cross-Platform Macro Schema v3 (Backwards-Compatible with v1/v2 & iOS)

@Serializable
internal data class NvisPortableMacroStep(
    val id: String = UUID.randomUUID().toString(),
    val t: String = "tap",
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
    val pick: String = "rand_nr",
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
internal data class NvisPortableMacro(
    val schemaVersion: Int = 3,
    val id: String = UUID.randomUUID().toString(),
    val name: String = "Macro",
    val on: Boolean = true,
    val mode: String = "toggle",
    val interval: Double = 60.0,
    val loops: Int = 0,
    val speed: Double = 1.0,
    val btnX: Double = 91.0,
    val btnY: Double = 28.0,
    val btnSize: Double = 48.0,
    val btnOpacity: Double = 0.88,
    val btnColorHex: Long = 0x22D37D,
    val btnShape: String = "circle",
    val btnIcon: String = "",
    val hotkey: String = "",
    val gameScope: String = "global",
    val autoStopMin: Int = 0,
    val lockedPos: Boolean = true,
    val chainId: String = "",
    val delayMs: Int = 0,
    val showLabel: Boolean = true,
    val gameProfile: String = "all",
    val rawDurMs: Int = 0,
    val rawEv: List<NvisRawEvFrame> = emptyList(),
    val steps: List<NvisPortableMacroStep> = emptyList(),
)

internal object NvisMacroProfiles {
    val all: List<Pair<String, Triple<String, String, String>>> = listOf(
        "all" to Triple("All", "Tất cả", "全部"),
        "genshin" to Triple("Genshin", "Genshin", "原神"),
        "wuwa" to Triple("WuWa", "WuWa", "鸣潮"),
        "hsr" to Triple("HSR", "HSR", "星铁"),
        "fps" to Triple("FPS", "FPS", "射击"),
        "custom" to Triple("Custom", "Tùy chỉnh", "自定义"),
    )

    fun label(id: String): String {
        val entry = all.firstOrNull { it.first == id }?.second ?: return id
        return NvisAssistStore.tr(entry.first, entry.second, entry.third)
    }
}

internal object NvisMacroPortableCodec {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true; prettyPrint = true }

    private fun typeToPortable(t: NvisStepType): String = when (t) {
        NvisStepType.Tap -> "tap"
        NvisStepType.Burst -> "burst"
        NvisStepType.Multi -> "multi"
        NvisStepType.Circle -> "circle"
        NvisStepType.Elastic -> "elastic"
        NvisStepType.Choice -> "bar"
        NvisStepType.Area -> "zone"
        NvisStepType.Swipe -> "swipe"
        NvisStepType.Hold -> "hold"
        NvisStepType.Wait -> "wait"
        NvisStepType.Repeat -> "wait"
    }

    private fun portableToType(raw: String): NvisStepType = when (raw.lowercase()) {
        "tap" -> NvisStepType.Tap
        "burst" -> NvisStepType.Burst
        "multi" -> NvisStepType.Multi
        "circle" -> NvisStepType.Circle
        "elastic" -> NvisStepType.Elastic
        "bar", "choice" -> NvisStepType.Choice
        "zone", "area" -> NvisStepType.Area
        "swipe" -> NvisStepType.Swipe
        "hold" -> NvisStepType.Hold
        "wait" -> NvisStepType.Wait
        "repeat" -> NvisStepType.Repeat
        else -> NvisStepType.Tap
    }

    private fun pickToPortable(p: NvisBarPick): String = when (p) {
        NvisBarPick.RandNr -> "rand_nr"
        NvisBarPick.Rand -> "rand"
        NvisBarPick.Seq -> "seq"
        NvisBarPick.All -> "all"
    }

    private fun portableToPick(raw: String): NvisBarPick = when (raw.lowercase()) {
        "rand_nr", "randnr" -> NvisBarPick.RandNr
        "rand" -> NvisBarPick.Rand
        "seq" -> NvisBarPick.Seq
        "all" -> NvisBarPick.All
        else -> NvisBarPick.RandNr
    }

    private fun modeToPortable(m: NvisMacroMode): String = when (m) {
        NvisMacroMode.Toggle -> "toggle"
        NvisMacroMode.Hold -> "hold"
        NvisMacroMode.Once -> "once"
    }

    private fun portableToMode(raw: String): NvisMacroMode = when (raw.lowercase()) {
        "hold" -> NvisMacroMode.Hold
        "once" -> NvisMacroMode.Once
        else -> NvisMacroMode.Toggle
    }

    fun encode(macro: NvisMacro): String {
        val portable = NvisPortableMacro(
            schemaVersion = 3,
            id = macro.id,
            name = macro.name,
            on = macro.on,
            mode = modeToPortable(macro.mode),
            interval = macro.interval,
            loops = macro.loops,
            speed = macro.speed,
            btnX = macro.btnX.toDouble(),
            btnY = macro.btnY.toDouble(),
            btnSize = macro.btnSizeDp.toDouble(),
            btnOpacity = macro.btnOpacity.toDouble(),
            btnColorHex = macro.btnColorHex and 0xFFFFFFL,
            btnShape = macro.btnShape,
            btnIcon = macro.btnIcon,
            hotkey = macro.hotkey,
            gameScope = macro.gameScope,
            autoStopMin = macro.autoStopMin,
            lockedPos = macro.lockedPos,
            chainId = macro.chainId,
            delayMs = macro.delayMs,
            showLabel = macro.showLabel,
            gameProfile = macro.gameProfile,
            rawDurMs = macro.rawDurMs,
            rawEv = macro.rawEv.take(NVIS_MAX_RAW_EV_FRAMES),
            steps = macro.steps.map { s ->
                NvisPortableMacroStep(
                    id = s.id,
                    t = typeToPortable(s.t),
                    x = s.x,
                    y = s.y,
                    x2 = s.x2,
                    y2 = s.y2,
                    w = s.w,
                    h = s.h,
                    rows = s.rows,
                    cols = s.cols,
                    opts = s.opts,
                    gap = s.gap,
                    pad = s.pad,
                    pick = pickToPortable(s.pick),
                    gaussDist = s.gaussDist,
                    rad = s.rad,
                    cnt = s.cnt,
                    spread = s.spread,
                    dur = s.dur,
                    hold = s.hold,
                    wait = s.wait,
                    rep = s.rep,
                )
            },
        )
        return json.encodeToString(portable)
    }

    fun encodeTemplate(tpl: NvisMacroTemplate): String = json.encodeToString(tpl)

    fun decodeTemplate(raw: String): NvisMacroTemplate? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        return runCatching {
            val t = json.decodeFromString<NvisMacroTemplate>(trimmed)
            t.copy(
                id = UUID.randomUUID().toString(),
                ev = t.ev.take(NVIS_MAX_RAW_EV_FRAMES),
                steps = t.steps.map { it.copy(id = UUID.randomUUID().toString()) },
            )
        }.getOrNull()
    }

    fun decode(raw: String): NvisMacro? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        runCatching {
            val p = json.decodeFromString<NvisPortableMacro>(trimmed)
            return NvisMacro(
                id = UUID.randomUUID().toString(),
                name = p.name.ifBlank { "Imported" },
                on = p.on,
                mode = portableToMode(p.mode),
                interval = p.interval.coerceIn(15.0, 5000.0),
                loops = p.loops.coerceIn(0, 999),
                speed = p.speed.coerceIn(0.25, 4.0),
                btnX = p.btnX.toFloat().coerceIn(3f, 95f),
                btnY = p.btnY.toFloat().coerceIn(6f, 92f),
                btnSizeDp = p.btnSize.toFloat().coerceIn(36f, 76f),
                btnOpacity = p.btnOpacity.toFloat().coerceIn(0.35f, 1f),
                btnColorHex = (0xFF000000L or (p.btnColorHex and 0xFFFFFFL)),
                btnShape = p.btnShape.ifBlank { "circle" },
                btnIcon = p.btnIcon,
                hotkey = p.hotkey,
                gameScope = p.gameScope.ifBlank { "global" },
                autoStopMin = p.autoStopMin.coerceIn(0, 240),
                lockedPos = p.lockedPos,
                schemaVersion = 3,
                chainId = p.chainId,
                delayMs = p.delayMs.coerceIn(0, 5000),
                showLabel = p.showLabel,
                gameProfile = p.gameProfile.ifBlank { "all" },
                rawDurMs = p.rawDurMs.coerceAtLeast(0),
                rawEv = p.rawEv.take(NVIS_MAX_RAW_EV_FRAMES),
                steps = p.steps.map { s ->
                    NvisMacroStep(
                        id = UUID.randomUUID().toString(),
                        t = portableToType(s.t),
                        x = s.x.coerceIn(0.5, 99.5),
                        y = s.y.coerceIn(0.5, 99.5),
                        x2 = s.x2.coerceIn(0.5, 99.5),
                        y2 = s.y2.coerceIn(0.5, 99.5),
                        w = s.w.coerceIn(4.0, 90.0),
                        h = s.h.coerceIn(4.0, 90.0),
                        rows = s.rows.coerceIn(1, 10),
                        cols = s.cols.coerceIn(1, 10),
                        opts = s.opts.coerceIn(2, 8),
                        gap = s.gap.coerceIn(0.0, 8.0),
                        pad = s.pad.coerceIn(4.0, 35.0),
                        pick = portableToPick(s.pick),
                        gaussDist = s.gaussDist,
                        rad = s.rad.coerceIn(2.0, 35.0),
                        cnt = s.cnt.coerceIn(2, 30),
                        spread = s.spread.coerceIn(0.0, 12.0),
                        dur = s.dur.coerceIn(20.0, 5000.0),
                        hold = s.hold.coerceIn(8.0, 2000.0),
                        wait = s.wait.coerceIn(0.0, 5000.0),
                        rep = s.rep.coerceIn(1, 20),
                    )
                },
            )
        }.onSuccess { return it }
        return runCatching {
            val m = json.decodeFromString<NvisMacro>(trimmed)
            m.copy(
                id = UUID.randomUUID().toString(),
                schemaVersion = 3,
                steps = m.steps.map { it.copy(id = UUID.randomUUID().toString()) },
            )
        }.getOrNull()
    }
}

// MARK: - Macro Presets, Colors, Shapes & Hotkey Options

internal object NvisMacroPalette {
    val colors: List<Pair<String, Long>> = listOf(
        "Emerald" to 0xFF22D37DL,
        "Blue" to 0xFF0A84FFL,
        "Amber" to 0xFFFFB020L,
        "Red" to 0xFFFF453AL,
        "Cyan" to 0xFF32D7FFL,
        "Purple" to 0xFFBF5AF2L,
    )

    val shapes: List<Pair<String, String>> = listOf(
        "circle" to "Circle",
        "rounded" to "Rounded",
        "pill" to "Pill",
    )

    val hotkeys: List<Pair<String, String>> = listOf(
        "" to "None",
        "L3+R3" to "L3 + R3",
        "LB+A" to "LB + A",
        "RB+A" to "RB + A",
        "LB+X" to "LB + X",
        "RB+X" to "RB + X",
        "LB+Y" to "LB + Y",
        "RB+Y" to "RB + Y",
        "HOLD:SELECT" to "Hold Select",
        "BACK1" to "Back Button 1",
        "BACK2" to "Back Button 2",
    )
}

internal data class NvisMacroPresetDef(
    val id: String,
    val titleEn: String,
    val titleVi: String,
    val titleZh: String,
    val factory: () -> NvisMacro,
)

internal object NvisMacroPresets {
    val all: List<NvisMacroPresetDef> = listOf(
        NvisMacroPresetDef("skip_dialog", "Skip Dialogue", "Bỏ qua hội thoại", "跳过剧情") {
            NvisMacro(
                name = "Skip",
                on = true,
                mode = NvisMacroMode.Toggle,
                interval = 65.0,
                btnX = 91f,
                btnY = 26f,
                btnColorHex = 0xFF22D37DL,
                gameProfile = "genshin",
                steps = listOf(
                    NvisMacroStep(t = NvisStepType.Tap, x = 50.0, y = 60.0, hold = 20.0, wait = 25.0),
                    NvisMacroStep(t = NvisStepType.Choice, x = 62.0, y = 42.0, w = 28.0, h = 24.0, opts = 3, gap = 1.4, pad = 15.0, pick = NvisBarPick.RandNr, gaussDist = true, hold = 20.0, wait = 22.0),
                ),
            )
        },
        NvisMacroPresetDef("turbo_loot", "Turbo Loot", "Nhặt đồ nhanh", "极速拾取") {
            NvisMacro(
                name = "Loot",
                on = true,
                mode = NvisMacroMode.Hold,
                interval = 25.0,
                btnX = 91f,
                btnY = 40f,
                btnColorHex = 0xFFFFB020L,
                gameProfile = "genshin",
                steps = listOf(
                    NvisMacroStep(t = NvisStepType.Burst, x = 66.0, y = 55.0, cnt = 4, spread = 1.8, hold = 16.0, wait = 10.0),
                    NvisMacroStep(t = NvisStepType.Area, x = 62.0, y = 42.0, w = 18.0, h = 26.0, rows = 3, cols = 1, hold = 16.0, wait = 10.0),
                ),
            )
        },
        NvisMacroPresetDef("auto_walk", "Auto Walk", "Tự động chạy", "自动行走") {
            NvisMacro(
                name = "Walk",
                on = true,
                mode = NvisMacroMode.Toggle,
                interval = 35.0,
                btnX = 91f,
                btnY = 54f,
                btnColorHex = 0xFF0A84FFL,
                steps = listOf(
                    NvisMacroStep(t = NvisStepType.Swipe, x = 18.0, y = 72.0, x2 = 18.0, y2 = 42.0, dur = 1800.0, wait = 15.0),
                ),
            )
        },
        NvisMacroPresetDef("auto_jump_dash", "Auto Jump / Dash", "Nhảy / Lướt lặp", "自动跳跃冲刺") {
            NvisMacro(
                name = "Dash",
                on = true,
                mode = NvisMacroMode.Toggle,
                interval = 180.0,
                btnX = 91f,
                btnY = 68f,
                btnColorHex = 0xFF32D7FFL,
                steps = listOf(
                    NvisMacroStep(t = NvisStepType.Tap, x = 86.0, y = 72.0, spread = 1.6, hold = 24.0, wait = 90.0),
                    NvisMacroStep(t = NvisStepType.Tap, x = 84.0, y = 84.0, spread = 1.6, hold = 38.0, wait = 120.0),
                ),
            )
        },
        NvisMacroPresetDef("anti_afk_orbit", "Anti-AFK Orbit", "Xoay vòng chống AFK", "防掉线转圈") {
            NvisMacro(
                name = "Orbit",
                on = true,
                mode = NvisMacroMode.Toggle,
                interval = 2500.0,
                btnX = 9f,
                btnY = 30f,
                btnColorHex = 0xFFBF5AF2L,
                steps = listOf(
                    NvisMacroStep(t = NvisStepType.Circle, x = 20.0, y = 72.0, rad = 8.0, cnt = 10, dur = 750.0, wait = 120.0),
                ),
            )
        },
        NvisMacroPresetDef("dialog_spam", "Dialog Choice Spam", "Spam chọn hội thoại", "对话连点") {
            NvisMacro(
                name = "Opt+",
                on = true,
                mode = NvisMacroMode.Toggle,
                interval = 90.0,
                btnX = 9f,
                btnY = 44f,
                btnColorHex = 0xFFFF453AL,
                gameProfile = "hsr",
                steps = listOf(
                    NvisMacroStep(t = NvisStepType.Choice, x = 60.0, y = 40.0, w = 28.0, h = 28.0, opts = 4, gap = 1.2, pad = 12.0, pick = NvisBarPick.All, gaussDist = true, hold = 18.0, wait = 20.0),
                ),
            )
        },
    )

    fun title(def: NvisMacroPresetDef): String = NvisAssistStore.tr(def.titleEn, def.titleVi, def.titleZh)
}

// MARK: - In-Memory Undo/Redo History for Macro Editing

internal object NvisMacroHistory {
    private const val MAX_DEPTH = 25
    private val undoStack = ArrayDeque<List<NvisMacro>>()
    private val redoStack = ArrayDeque<List<NvisMacro>>()

    var undoCount by mutableIntStateOf(0)
        private set
    var redoCount by mutableIntStateOf(0)
        private set

    fun push(snapshot: List<NvisMacro>) {
        if (undoStack.lastOrNull() == snapshot) return
        if (undoStack.size >= MAX_DEPTH) undoStack.removeFirst()
        undoStack.addLast(snapshot)
        redoStack.clear()
        syncCounts()
    }

    fun undo(current: List<NvisMacro>): List<NvisMacro>? {
        if (undoStack.isEmpty()) return null
        val prev = undoStack.removeLast()
        redoStack.addLast(current)
        syncCounts()
        return prev
    }

    fun redo(current: List<NvisMacro>): List<NvisMacro>? {
        if (redoStack.isEmpty()) return null
        val next = redoStack.removeLast()
        undoStack.addLast(current)
        syncCounts()
        return next
    }

    fun clear() {
        undoStack.clear()
        redoStack.clear()
        syncCounts()
    }

    private fun syncCounts() {
        undoCount = undoStack.size
        redoCount = redoStack.size
    }
}

internal fun macroMatchesScope(macro: NvisMacro, activeGameKey: String): Boolean {
    if (macro.gameScope.isBlank() || macro.gameScope == "global") return true
    if (activeGameKey.isBlank() || activeGameKey == "global") return true
    return macro.gameScope == activeGameKey
}

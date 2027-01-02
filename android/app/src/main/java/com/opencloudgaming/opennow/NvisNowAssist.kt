package com.opencloudgaming.opennow

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.SystemClock
import android.view.MotionEvent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.PanTool
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SettingsBackupRestore
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.opencloudgaming.opennow.ui.theme.LocalReduceMotion
import com.opencloudgaming.opennow.ui.theme.OpenNowPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToInt

// MARK: - Process-Wide Singleton Store (Async Debounced IO + Separate Templates File + Popup Gate)

internal object NvisAssistStore {
    private var loaded = false
    private var templatesLoaded = false

    var config by mutableStateOf(NvisAssistConfig())
        private set
    var templates by mutableStateOf<List<NvisMacroTemplate>>(emptyList())
        private set
    var uiHiddenByGesture by mutableStateOf(false)
    var isRecordingActive by mutableStateOf(false)
    var captureCleanMode by mutableStateOf(false)
    var captureTempReveal by mutableStateOf(false)
    var afkBlackout by mutableStateOf(false)
    var touchLocked by mutableStateOf(false)
    var holdingCompareOriginal by mutableStateOf(false)
    var quickMacrosDrawerOpen by mutableStateOf(false)
    var sessionStartedAtMs by mutableLongStateOf(SystemClock.elapsedRealtime())
    var toastText by mutableStateOf<String?>(null)
    var cloudSongs by mutableStateOf<List<NvisCloudSong>>(emptyList())
    var cloudSyncing by mutableStateOf(false)
    var menuToggleToken by mutableIntStateOf(0)
    var editingMacroLayout by mutableStateOf(false)
    var activeGameKey by mutableStateOf("global")
    var lyreBarDismissed by mutableStateOf(false)

    // Pop-up contract flags synced from AppSettings
    @Volatile var suppressAllPopups: Boolean = false
    @Volatile var allowAssistToasts: Boolean = false
    @Volatile var allowSessionTimerAlerts: Boolean = false

    @Volatile var isStreamActive = false
    @Volatile var hideStreamButtonsActive = false

    // Runtime hooks wired by OpenNowStreamSurface
    var onRecoverStream: (() -> Unit)? = null
    var onCaptureScreenshot: (() -> Unit)? = null
    var onLatencyModeChanged: ((String) -> Unit)? = null
    var onAudioChanged: ((NvisAssistConfig) -> Unit)? = null

    val isCaptureHidingAllUI: Boolean
        get() = captureCleanMode || (config.hideUiWhenCapturing && isRecordingActive && !captureTempReveal)

    fun enterCleanCaptureMode() {
        captureCleanMode = true
        captureTempReveal = false
        editingMacroLayout = false
        toastText = null
    }

    /** Popup-gated toast helper. Strictly silent when suppressAllPopups=true or showAssistToasts=false. */
    fun showToast(message: String) {
        if (suppressAllPopups || !allowAssistToasts) return
        if (isCaptureHidingAllUI) return
        toastText = message
    }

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

    fun ensureLoaded(context: Context) {
        if (!loaded) {
            loaded = true
            config = NvisStorageIO.loadConfig(context)
        }
    }

    suspend fun ensureTemplatesLoaded(context: Context) {
        if (templatesLoaded) return
        templatesLoaded = true
        templates = NvisStorageIO.loadTemplatesAsync(context)
    }

    fun update(context: Context, transform: (NvisAssistConfig) -> NvisAssistConfig) {
        val next = transform(config)
        val audioChanged = next.silent != config.silent ||
            next.audioBoost != config.audioBoost ||
            next.audioEq != config.audioEq ||
            next.audioCompressor != config.audioCompressor
        val latencyChanged = next.streamLatencyMode != config.streamLatencyMode
        config = next
        NvisStorageIO.scheduleConfigSave(context, next)
        if (audioChanged) onAudioChanged?.invoke(next)
        if (latencyChanged) onLatencyModeChanged?.invoke(next.streamLatencyMode)
    }

    fun resetCleanDefaults(context: Context) {
        NvisMacroEngine.stopAll()
        NvisLyreEngine.stop()
        NvisGyroEngine.stop()
        val clean = NvisAssistConfig()
        config = clean
        NvisStorageIO.saveConfigImmediateAsync(context, clean)
        onAudioChanged?.invoke(clean)
        onLatencyModeChanged?.invoke(clean.streamLatencyMode)
        showToast(tr("Defaults restored (all off)", "Đã khôi phục mặc định sạch (tắt hết)", "已恢复默认关闭"))
    }

    fun exportConfigJson(): String = NvisStorageIO.exportBackup(config, templates)

    fun importConfigJson(context: Context, raw: String): Boolean {
        val env = NvisStorageIO.decodeBackup(raw)
        if (env == null) {
            showToast(tr("Invalid JSON config", "JSON cấu hình không hợp lệ", "JSON 配置无效"))
            return false
        }
        config = env.config
        NvisStorageIO.saveConfigImmediateAsync(context, env.config)
        if (env.templates.isNotEmpty()) {
            templates = env.templates.take(NVIS_MAX_TEMPLATES)
            NvisStorageIO.scheduleTemplatesSave(context, templates)
        }
        onAudioChanged?.invoke(env.config)
        onLatencyModeChanged?.invoke(env.config.streamLatencyMode)
        showToast(tr("Backup imported", "Đã nhập bản sao lưu", "已导入备份"))
        return true
    }

    fun saveTemplate(context: Context, tpl: NvisMacroTemplate) {
        val capped = tpl.copy(ev = tpl.ev.take(NVIS_MAX_RAW_EV_FRAMES))
        val next = (listOf(capped) + templates.filterNot { it.id == capped.id }).take(NVIS_MAX_TEMPLATES)
        templates = next
        NvisStorageIO.scheduleTemplatesSave(context, next)
        showToast(tr("Saved template: ${tpl.name}", "Đã lưu mẫu: ${tpl.name}", "已保存模板: ${tpl.name}"))
    }

    fun renameTemplate(context: Context, id: String, newName: String) {
        val next = templates.map { if (it.id == id) it.copy(name = newName.take(48)) else it }
        templates = next
        NvisStorageIO.scheduleTemplatesSave(context, next)
    }

    fun duplicateTemplate(context: Context, id: String) {
        val src = templates.firstOrNull { it.id == id } ?: return
        val copy = src.copy(
            id = UUID.randomUUID().toString(),
            name = "${src.name} Copy",
            createdAtMs = System.currentTimeMillis(),
            showBtn = false,
            linkedMacroId = "",
        )
        val next = (listOf(copy) + templates).take(NVIS_MAX_TEMPLATES)
        templates = next
        NvisStorageIO.scheduleTemplatesSave(context, next)
    }

    fun deleteTemplate(context: Context, id: String) {
        val target = templates.firstOrNull { it.id == id }
        if (target != null && target.linkedMacroId.isNotBlank()) {
            deleteMacro(context, target.linkedMacroId)
        }
        val next = templates.filterNot { it.id == id }
        templates = next
        NvisStorageIO.scheduleTemplatesSave(context, next)
    }

    fun toggleTemplateButton(context: Context, id: String) {
        val tpl = templates.firstOrNull { it.id == id } ?: return
        if (tpl.showBtn && tpl.linkedMacroId.isNotBlank()) {
            deleteMacro(context, tpl.linkedMacroId)
            val next = templates.map { if (it.id == id) it.copy(showBtn = false, linkedMacroId = "") else it }
            templates = next
            NvisStorageIO.scheduleTemplatesSave(context, next)
        } else {
            val (bx, by) = NvisMacroEngine.findFreeBtnSlot(config.macros)
            val m = NvisMacro(
                name = tpl.name.take(16),
                on = true,
                mode = tpl.mode,
                btnX = bx,
                btnY = by,
                btnColorHex = tpl.btnColorHex,
                gameProfile = tpl.gameProfile,
                steps = tpl.steps,
                rawEv = tpl.ev,
                rawDurMs = tpl.durMs,
            )
            update(context) { it.copy(macroEnabled = true, macros = it.macros + m) }
            val next = templates.map { if (it.id == id) it.copy(showBtn = true, linkedMacroId = m.id) else it }
            templates = next
            NvisStorageIO.scheduleTemplatesSave(context, next)
            showToast(tr("Added button: ${m.name}", "Đã thêm nút: ${m.name}", "已添加按钮: ${m.name}"))
        }
    }

    fun importTemplateJson(context: Context, raw: String): Boolean {
        val decoded = NvisMacroPortableCodec.decodeTemplate(raw) ?: return false
        saveTemplate(context, decoded)
        return true
    }

    fun saveUserPreset(context: Context, name: String) {
        val c = config
        val cleanName = name.trim().ifBlank { "My Preset ${c.userPresets.size + 1}" }.take(28)
        val preset = NvisUserPreset(
            name = cleanName,
            contrast = c.fxContrast,
            saturation = c.fxSaturation,
            brightness = c.fxBrightness,
            hueDeg = c.fxHueDeg,
            sepia = c.fxSepia,
            grayscale = c.fxGrayscale,
            tintId = c.fxTintId,
            tintAlpha = c.fxTintAlpha,
            vignette = c.fxVignette,
            sharpen = c.fxSharpen,
            oledDim = c.oledDim,
        )
        update(context) { it.copy(userPresets = (it.userPresets + preset).takeLast(20)) }
        showToast(tr("Saved preset: $cleanName", "Đã lưu preset: $cleanName", "已保存预设: $cleanName"))
    }

    fun applyUserPreset(context: Context, preset: NvisUserPreset) {
        update(context) {
            it.copy(
                fxPresetId = "custom",
                fxContrast = preset.contrast,
                fxSaturation = preset.saturation,
                fxBrightness = preset.brightness,
                fxHueDeg = preset.hueDeg,
                fxSepia = preset.sepia,
                fxGrayscale = preset.grayscale,
                fxTintId = preset.tintId,
                fxTintAlpha = preset.tintAlpha,
                fxVignette = preset.vignette,
                fxSharpen = preset.sharpen,
                oledDim = preset.oledDim,
            )
        }
        showToast(preset.name)
    }

    fun deleteUserPreset(context: Context, id: String) {
        update(context) { it.copy(userPresets = it.userPresets.filterNot { p -> p.id == id }) }
    }

    fun unstickInput() {
        NvisMacroEngine.stopAll()
        NvisLyreEngine.stop()
        NvisGyroEngine.stop()
        NvisTouchEngine.cancelAll()
        showToast(tr("Cleared stuck touches", "Đã gỡ kẹt chạm", "已清除卡住的触控"))
    }

    fun autoArrangeButtons(context: Context) {
        NvisMacroHistory.push(config.macros)
        update(context) { it.copy(macros = NvisMacroEngine.autoArrangeAllButtons(it.macros)) }
        showToast(tr("Buttons arranged", "Đã sắp xếp nút gọn gàng", "已整理按钮布局"))
    }

    fun addMacro(context: Context): String {
        NvisMacroHistory.push(config.macros)
        val (bx, by) = NvisMacroEngine.findFreeBtnSlot(config.macros)
        val m = NvisMacro(
            name = "Macro ${config.macros.size + 1}",
            on = true,
            mode = NvisMacroMode.Toggle,
            interval = 120.0,
            btnX = bx,
            btnY = by,
            gameScope = "global",
            steps = listOf(NvisMacroStep(t = NvisStepType.Tap, x = 50.0, y = 50.0, hold = 32.0, wait = 80.0)),
        )
        update(context) { it.copy(macroEnabled = true, macros = it.macros + m) }
        return m.id
    }

    fun addMacroFromPreset(context: Context, presetId: String): String? {
        val def = NvisMacroPresets.all.firstOrNull { it.id == presetId } ?: return null
        NvisMacroHistory.push(config.macros)
        val (bx, by) = NvisMacroEngine.findFreeBtnSlot(config.macros)
        val created = def.factory().copy(id = UUID.randomUUID().toString(), btnX = bx, btnY = by)
        update(context) { it.copy(macroEnabled = true, macros = it.macros + created) }
        showToast(NvisMacroPresets.title(def))
        return created.id
    }

    fun importSingleMacro(context: Context, raw: String): String? {
        val decoded = NvisMacroPortableCodec.decode(raw)
        if (decoded == null) {
            showToast(tr("Invalid Macro JSON", "JSON Macro không hợp lệ", "宏 JSON 无效"))
            return null
        }
        NvisMacroHistory.push(config.macros)
        update(context) { it.copy(macroEnabled = true, macros = it.macros + decoded) }
        showToast(tr("Imported: ${decoded.name}", "Đã nhập: ${decoded.name}", "已导入: ${decoded.name}"))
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
                        id = UUID.randomUUID().toString(),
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
        val (bx, by) = NvisMacroEngine.findFreeBtnSlot(config.macros, src.btnX, (src.btnY + 11f).coerceIn(18f, 84f))
        val copy = src.copy(
            id = UUID.randomUUID().toString(),
            name = "${src.name} Copy",
            btnX = bx,
            btnY = by,
            steps = src.steps.map { it.copy(id = UUID.randomUUID().toString()) },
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
        showToast(tr("Macros reset", "Đã đặt lại Macro mặc định", "已重置默认宏"))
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

    fun onActivityMotionEvent(event: MotionEvent, widthPx: Int, heightPx: Int, density: Float) {
        if (!isStreamActive || widthPx <= 0 || heightPx <= 0) return
        val action = event.actionMasked
        val count = event.pointerCount

        // Pause running macros when real finger touches screen (macroPauseMode: near/any)
        if (config.macroPauseMode != "never" && action == MotionEvent.ACTION_DOWN && !editingMacroLayout) {
            NvisMacroEngine.notifyRealTouch(
                xPct = (event.x / widthPx * 100f).coerceIn(0f, 100f),
                yPct = (event.y / heightPx * 100f).coerceIn(0f, 100f),
            )
        }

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

    fun applyPreset(context: Context, presetId: String) {
        val p = NvisFilters.byId(presetId)
        update(context) {
            it.copy(
                fxPresetId = p.id,
                fxContrast = p.contrast,
                fxSaturation = p.saturation,
                fxBrightness = p.brightness,
                fxHueDeg = p.hueDeg,
                fxSepia = p.sepia,
                fxGrayscale = p.grayscale,
                fxTintId = p.tintId,
                fxTintAlpha = p.tintAlpha,
                fxVignette = p.vignette,
            )
        }
    }

    fun resetPicture(context: Context) {
        applyPreset(context, "off")
        update(context) { it.copy(oledDim = 0f, fxSharpen = 0f, fxSharpenEco = false) }
        showToast(tr("Picture reset", "Đã đặt lại hình ảnh", "画面已重置"))
    }

    fun resetViewTransform(context: Context) {
        update(context) { it.copy(viewZoom = 1f, viewX = 0f, viewY = 0f) }
        showToast(tr("View reset to 1×", "Đã đưa khung hình về 1×", "画面已重置为 1×"))
    }

    fun applyQuickMode(context: Context, mode: String) {
        when (mode) {
            "balanced" -> {
                applyPreset(context, "off")
                update(context) { it.copy(oledDim = 0f, afkGuard = false, batterySaver = false) }
                showToast(tr("Mode: Balanced", "Chế độ: Cân bằng", "模式：均衡"))
            }
            "cinema" -> {
                applyPreset(context, "genshin_vivid")
                update(context) { it.copy(oledDim = 0f) }
                showToast(tr("Mode: Cinema", "Chế độ: Điện ảnh", "模式：电影"))
            }
            "afk" -> {
                update(context) { it.copy(oledDim = 0.45f, afkGuard = true, batterySaver = true) }
                showToast(tr("Mode: AFK Eco", "Chế độ: Tiết kiệm AFK", "模式：挂机省电"))
            }
            "lyre" -> {
                update(context) { it.copy(lyreFloatingBar = true) }
                lyreBarDismissed = false
                if (isStreamActive) NvisLyreEngine.calibratingGrid = true
                showToast(tr("Mode: Co-op Lyre", "Chế độ: Đàn Lyre", "模式：协奏琴"))
            }
        }
    }

    fun resetSessionTimer() {
        sessionStartedAtMs = SystemClock.elapsedRealtime()
        showToast(tr("Session timer reset", "Đã đặt lại đồng hồ phiên", "会话计时已重置"))
    }

    fun toggleUiByGesture() {
        if (captureCleanMode) {
            captureCleanMode = false
            uiHiddenByGesture = false
            showToast(tr("UI Shown", "Đã hiện UI", "界面已显示"))
            return
        }
        if (config.hideUiWhenCapturing && isRecordingActive && !captureTempReveal) {
            captureTempReveal = true
            uiHiddenByGesture = false
            showToast(tr("UI Shown", "Đã hiện UI", "界面已显示"))
            return
        }
        if (!config.threeFingerToggleUi) {
            if (uiHiddenByGesture) {
                uiHiddenByGesture = false
                showToast(tr("UI Shown", "Đã hiện UI", "界面已显示"))
            }
            return
        }
        uiHiddenByGesture = !uiHiddenByGesture
        showToast(
            if (uiHiddenByGesture) {
                if (config.keepMacrosWhenUiHidden) {
                    tr("Menu Hidden (Macros kept)", "Đã ẩn Menu (giữ Macro)", "菜单已隐藏（保留宏）")
                } else {
                    tr("UI Hidden · 3-finger double-tap", "Đã ẩn UI · chạm đúp 3 ngón", "界面已隐藏 · 三指双击")
                }
            } else {
                tr("UI Shown", "Đã hiện UI", "界面已显示")
            },
        )
    }

    fun handleThreeFingerDoubleTap(onOpenControls: (() -> Unit)?) {
        if (captureCleanMode || (config.hideUiWhenCapturing && isRecordingActive && !captureTempReveal)) {
            captureCleanMode = false
            if (isRecordingActive) captureTempReveal = true
            uiHiddenByGesture = false
            if (config.threeFingerAction == NvisGestureAction.OPEN_MENU && onOpenControls != null) {
                onOpenControls()
            } else {
                showToast(tr("UI Shown", "Đã hiện UI", "界面已显示"))
            }
            return
        }
        if (!config.threeFingerToggleUi) {
            if (uiHiddenByGesture) {
                uiHiddenByGesture = false
                showToast(tr("UI Shown", "Đã hiện UI", "界面已显示"))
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

// MARK: - In-Stream Assist Underlay (14 Tints, Vignette, OLED Dimmer, Crosshair X/Y, Ripples, Timer)

@Composable
internal fun NvisNowStreamAssistOverlay(
    isStreaming: Boolean,
    hudHidden: Boolean = false,
    touchSender: ((List<TouchRecord>) -> Boolean)? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        NvisAssistStore.ensureLoaded(context)
        NvisAssistStore.ensureTemplatesLoaded(context)
    }

    val currentTouchSender by rememberUpdatedState(touchSender)
    val stableTouchSender = remember {
        { touches: List<TouchRecord> -> currentTouchSender?.invoke(touches) ?: false }
    }
    DisposableEffect(isStreaming) {
        NvisTouchEngine.attach(if (isStreaming) stableTouchSender else null)
        onDispose {
            NvisMacroEngine.stopAll()
            NvisLyreEngine.stop()
            NvisGyroEngine.stop()
            NvisAudioController.release()
            NvisTouchEngine.attach(null)
        }
    }

    val cfg = NvisAssistStore.config
    val compareRaw = NvisAssistStore.holdingCompareOriginal

    // Input Guard periodic orphan slot cleanup when enabled
    LaunchedEffect(isStreaming, cfg.inputGuard) {
        while (isStreaming && cfg.inputGuard) {
            delay(4000L)
            val anyEngine = NvisMacroEngine.runningIds.isNotEmpty() ||
                NvisLyreEngine.isPlaying ||
                NvisGyroEngine.isRunning()
            NvisTouchEngine.cleanupOrphans(anyEngine)
        }
    }

    // Prune macro tap ripples when ripple indicator is enabled
    val ripples = NvisMacroEngine.rippleEvents
    LaunchedEffect(ripples.size) {
        if (ripples.isNotEmpty()) {
            delay(500L)
            NvisMacroEngine.pruneRipples()
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        if (!compareRaw) {
            val tintHex = cfg.activeTintColor
            if (tintHex != null && cfg.fxTintAlpha > 0.005f) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Color(tintHex).copy(alpha = cfg.fxTintAlpha.coerceIn(0f, 0.35f))),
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
        }

        val captureHidden = NvisAssistStore.isCaptureHidingAllUI
        if (isStreaming && cfg.macroRipple && !cfg.batterySaver && ripples.isNotEmpty() && !captureHidden) {
            Canvas(Modifier.fillMaxSize()) {
                val now = SystemClock.elapsedRealtime()
                for (r in ripples) {
                    val age = ((now - r.createdAtMs).coerceIn(0L, 480L)) / 480f
                    val alpha = (1f - age).coerceIn(0f, 1f) * 0.75f
                    val radius = (10f + age * 28f) * density
                    val cx = r.xPct / 100f * size.width
                    val cy = r.yPct / 100f * size.height
                    drawCircle(
                        color = Color(0xFF000000L or (r.colorHex and 0xFFFFFFL)).copy(alpha = alpha),
                        radius = radius,
                        center = Offset(cx, cy),
                        style = Stroke(width = 2f * density),
                    )
                }
            }
        }

        if (isStreaming && cfg.crosshairStyle != "off" && !captureHidden) {
            val chColor = Color(cfg.crosshairColor).copy(alpha = cfg.crosshairOpacity.coerceIn(0.2f, 1f))
            val chSize = cfg.crosshairSize.coerceIn(6f, 36f)
            val offXPct = cfg.crosshairOffsetX.coerceIn(-30f, 30f) / 100f
            val offYPct = cfg.crosshairOffsetY.coerceIn(-30f, 30f) / 100f
            Canvas(Modifier.fillMaxSize()) {
                val cx = size.width * (0.5f + offXPct)
                val cy = size.height * (0.5f + offYPct)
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

// MARK: - Top-Layer Floating Controls (HUD, Macro Buttons, Free Drag, Quick Ball + Macros Drawer, Camera, Lock 1.2s, AFK)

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
    val reduceMotion = LocalReduceMotion.current
    val cfg = NvisAssistStore.config
    val captureHidden = NvisAssistStore.isCaptureHidingAllUI
    val menuHidden = captureHidden || NvisAssistStore.uiHiddenByGesture || hudHidden
    val macrosHidden = captureHidden || hudHidden || (NvisAssistStore.uiHiddenByGesture && !cfg.keepMacrosWhenUiHidden)
    val globalBtnScale = (cfg.btnGlobalScale.coerceIn(70, 220) / 100f)

    LaunchedEffect(captureHidden) {
        if (captureHidden) NvisAssistStore.toastText = null
    }

    DisposableEffect(context, isStreaming, cfg.gyroAim) {
        NvisGyroEngine.sync(context, isStreaming && cfg.gyroAim)
        onDispose { NvisGyroEngine.stop() }
    }

    LaunchedEffect(NvisAssistStore.toastText) {
        if (NvisAssistStore.toastText != null) {
            delay(2200L)
            NvisAssistStore.toastText = null
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val fullW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val fullH = constraints.maxHeight.toFloat().coerceAtLeast(1f)

        // 0. 3-Graph Live Telemetry HUD (Isolated 1Hz Leaf — Off by default)
        if (isStreaming && cfg.hudOn && !menuHidden) {
            NvisTelemetryHudOverlay(context = context)
        }

        // 0b. Floating 2K Screenshot Camera Button (Off by default)
        if (isStreaming && cfg.shotBtn && !menuHidden) {
            NvisFloatingCameraButton(
                context = context,
                onCapture = { NvisAssistStore.onCaptureScreenshot?.invoke() },
            )
        }

        // 1. Floating Macro Trigger Buttons (supports freeDragBtns, showLabel, btnGlobalScale, btnAutoFade)
        if (isStreaming && cfg.macroEnabled && !macrosHidden && !NvisAssistStore.editingMacroLayout) {
            cfg.macros.filter { it.on && macroMatchesScope(it, NvisAssistStore.activeGameKey) }.forEach { macro ->
                val running = NvisMacroEngine.isRunning(macro.id)
                val sizeDp = (macro.btnSizeDp * globalBtnScale).coerceIn(32f, 96f).dp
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
                var idleFaded by remember(macro.id, cfg.btnAutoFade) { mutableStateOf(false) }
                LaunchedEffect(running, cfg.btnAutoFade) {
                    if (cfg.btnAutoFade && !running) {
                        delay(4000L)
                        idleFaded = true
                    } else {
                        idleFaded = false
                    }
                }
                val targetAlpha = if (idleFaded && !running) 0.30f else macro.btnOpacity.coerceIn(0.35f, 1f)
                val animatedAlpha by animateFloatAsState(
                    targetValue = targetAlpha,
                    animationSpec = if (cfg.batterySaver || reduceMotion) snap() else spring(dampingRatio = 0.85f, stiffness = 420f),
                    label = "macro-btn-alpha",
                )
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
                        .alpha(animatedAlpha)
                        .pointerInput(macro.id, macro.mode, cfg.freeDragBtns, fullW, fullH, touchSlop) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                val downPos = down.position
                                var dragged = false
                                if (cfg.freeDragBtns) {
                                    drag(down.id) { change ->
                                        val delta = change.positionChange()
                                        if (!dragged && (change.position - downPos).getDistance() >= touchSlop) {
                                            dragged = true
                                        }
                                        if (dragged) {
                                            change.consume()
                                            NvisAssistStore.update(context) { cur ->
                                                cur.copy(macros = cur.macros.map { m ->
                                                    if (m.id != macro.id) m else m.copy(
                                                        btnX = (m.btnX + delta.x / fullW * 100f).coerceIn(3f, 95f),
                                                        btnY = (m.btnY + delta.y / fullH * 100f).coerceIn(6f, 92f),
                                                    )
                                                })
                                            }
                                        }
                                    }
                                    if (dragged) {
                                        if (cfg.btnEdgeSnap) {
                                            NvisAssistStore.update(context) { cur ->
                                                cur.copy(macros = cur.macros.map { m ->
                                                    if (m.id != macro.id) m else m.copy(btnX = if (m.btnX < 50f) 6f else 92f)
                                                })
                                            }
                                        }
                                        return@awaitEachGesture
                                    }
                                    NvisMacroEngine.toggle(macro, cfg.macroHumanCadence, cfg.macroMicroBreakEvery)
                                } else if (macro.mode == NvisMacroMode.Hold) {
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
                        if (macro.showLabel) {
                            Text(
                                macro.name.take(if (macro.btnShape == "pill") 8 else 5),
                                color = if (running) OpenNowPalette.OnAccent else OpenNowPalette.TextPrimary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                            )
                        } else {
                            Box(Modifier.size(8.dp).clip(CircleShape).background(if (running) OpenNowPalette.OnAccent else accentColor))
                        }
                    }
                }
            }
        }

        // 1b. Interactive Macro Layout Studio Overlay
        if (isStreaming && NvisAssistStore.editingMacroLayout) {
            NvisMacroLayoutStudioOverlay(
                context = context,
                fullW = fullW,
                fullH = fullH,
                onDone = { NvisAssistStore.editingMacroLayout = false },
            )
        }

        // 1c. Floating Mini Lyre Music Bar (with Stealth Dot & -10s/+10s)
        if (isStreaming && cfg.lyreFloatingBar && !NvisAssistStore.lyreBarDismissed &&
            !macrosHidden && NvisLyreEngine.currentSong != null && !NvisLyreEngine.calibratingGrid
        ) {
            NvisLyreFloatingBarOverlay(
                onOpenControls = onOpenControls,
                onDismissBar = { NvisAssistStore.lyreBarDismissed = true },
            )
        }

        // 2. Floating Quick Ball (Tap = Menu, Double-tap = Unstick, Long-Press = Quick Macros Drawer!)
        if (isStreaming && cfg.quickBall && !menuHidden) {
            val ballSizeDp = 46.dp
            val ballSizePx = with(density) { ballSizeDp.roundToPx() }
            val maxX = (fullW - ballSizePx - 8f).roundToInt().coerceAtLeast(8)
            val maxY = (fullH - ballSizePx - 16f).roundToInt().coerceAtLeast(16)
            var dragging by remember { mutableStateOf(false) }
            var lastTapMs by remember { mutableLongStateOf(0L) }
            val scope = rememberCoroutineScope()
            val alpha by animateFloatAsState(
                targetValue = if (dragging || !cfg.btnAutoFade) 0.96f else 0.72f,
                animationSpec = if (cfg.batterySaver || reduceMotion) snap() else spring(dampingRatio = 0.85f, stiffness = 420f),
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
                            var longPressed = false
                            val lpJob = scope.launch {
                                delay(480L)
                                if (!moved) {
                                    longPressed = true
                                    NvisAssistStore.quickMacrosDrawerOpen = !NvisAssistStore.quickMacrosDrawerOpen
                                }
                            }
                            drag(down.id) { change ->
                                val delta = change.positionChange()
                                if (!moved && (change.position - downPos).getDistance() >= touchSlop) {
                                    moved = true
                                    dragging = true
                                    lpJob.cancel()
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
                            lpJob.cancel()
                            dragging = false
                            if (!moved && !longPressed) {
                                val now = SystemClock.uptimeMillis()
                                if (now - lastTapMs in 60L..320L) {
                                    lastTapMs = 0L
                                    NvisAssistStore.unstickInput()
                                } else {
                                    lastTapMs = now
                                    onOpenControls()
                                }
                            } else if (moved && cfg.btnEdgeSnap) {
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

        // 2b. Quick Macros Drawer (opened via Quick Ball long-press)
        AnimatedVisibility(
            visible = isStreaming && NvisAssistStore.quickMacrosDrawerOpen && !menuHidden,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.CenterStart).padding(start = 16.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = OpenNowPalette.PanelOverVideo,
                border = BorderStroke(1.dp, OpenNowPalette.PanelHairline),
                modifier = Modifier.width(210.dp).streamTouchPassthrough("nvis-quick-macros"),
            ) {
                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(NvisAssistStore.tr("Quick Macros", "Macro nhanh", "快捷宏"), color = OpenNowPalette.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        IconButton(onClick = { NvisAssistStore.quickMacrosDrawerOpen = false }, modifier = Modifier.size(22.dp)) {
                            Icon(Icons.Rounded.Close, null, tint = OpenNowPalette.TextMuted, modifier = Modifier.size(14.dp))
                        }
                    }
                    cfg.macros.take(8).forEach { m ->
                        val active = NvisMacroEngine.isRunning(m.id)
                        Surface(
                            onClick = { NvisMacroEngine.toggle(m, cfg.macroHumanCadence, cfg.macroMicroBreakEvery) },
                            shape = RoundedCornerShape(8.dp),
                            color = if (active) OpenNowPalette.AccentDefault.copy(alpha = 0.22f) else OpenNowPalette.PanelRowRest,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(Modifier.padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(m.name, color = if (active) OpenNowPalette.AccentDefault else OpenNowPalette.TextPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                Icon(if (active) Icons.Rounded.Stop else Icons.Rounded.PlayArrow, null, tint = if (active) OpenNowPalette.StatusPoor else OpenNowPalette.AccentDefault, modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                    Surface(
                        onClick = { NvisMacroEngine.stopAll(); NvisAssistStore.quickMacrosDrawerOpen = false },
                        shape = RoundedCornerShape(8.dp),
                        color = OpenNowPalette.ErrorContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(NvisAssistStore.tr("Stop All", "Dừng tất cả", "全部停止"), color = OpenNowPalette.OnErrorContainer, fontSize = 11.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 6.dp))
                    }
                }
            }
        }

        // 3. Lyre 3x7 Grid Calibration Overlay
        if (isStreaming && NvisLyreEngine.calibratingGrid) {
            NvisLyreGridCalibrationOverlay(context = context) {
                NvisLyreEngine.calibratingGrid = false
            }
        }

        // 4. Touch Lock Overlay (Hold 1.2s with progress indicator to unlock)
        if (isStreaming && NvisAssistStore.touchLocked) {
            var holdProgress by remember { mutableFloatStateOf(0f) }
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.04f))
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            val start = SystemClock.uptimeMillis()
                            while (true) {
                                val elapsed = SystemClock.uptimeMillis() - start
                                holdProgress = (elapsed / 1200f).coerceIn(0f, 1f)
                                if (elapsed >= 1200L) {
                                    NvisAssistStore.touchLocked = false
                                    holdProgress = 0f
                                    NvisAssistStore.showToast(NvisAssistStore.tr("Touch Unlocked", "Đã mở khóa chạm", "已解锁触控"))
                                    break
                                }
                                val ev = withTimeoutOrNull(40L) { awaitPointerEvent() }
                                if (ev != null && ev.changes.none { it.pressed }) {
                                    holdProgress = 0f
                                    break
                                }
                            }
                        }
                    },
                contentAlignment = Alignment.BottomCenter,
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = OpenNowPalette.PanelOverVideo,
                    border = BorderStroke(1.dp, OpenNowPalette.PanelHairline),
                    modifier = Modifier.padding(bottom = 26.dp),
                ) {
                    Column(
                        Modifier.padding(horizontal = 16.dp, vertical = 9.dp).width(196.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Lock, null, tint = OpenNowPalette.AccentDefault, modifier = Modifier.size(15.dp))
                            Text(NvisAssistStore.tr("Hold 1.2s to unlock", "Giữ 1.2s để mở khóa", "长按 1.2 秒解锁"), color = OpenNowPalette.TextPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                        if (holdProgress > 0.02f) {
                            LinearProgressIndicator(
                                progress = { holdProgress },
                                color = OpenNowPalette.AccentDefault,
                                trackColor = OpenNowPalette.PanelHairline,
                                modifier = Modifier.fillMaxWidth().height(3.dp).clip(CircleShape),
                            )
                        }
                    }
                }
            }
        }

        // 5. AFK OLED Blackout Overlay (Shows clock + active macro count, double-tap to wake)
        if (isStreaming && NvisAssistStore.afkBlackout) {
            var nowText by remember { mutableStateOf("") }
            LaunchedEffect(Unit) {
                val fmt = SimpleDateFormat("HH:mm:ss", Locale.US)
                while (true) {
                    nowText = fmt.format(Date())
                    delay(1000L)
                }
            }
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
                    Icon(Icons.Rounded.NightsStay, null, tint = OpenNowPalette.AccentDefault.copy(alpha = 0.7f), modifier = Modifier.size(30.dp))
                    Text(nowText, color = Color.White.copy(alpha = 0.85f), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 24.sp)
                    Text(
                        "${NvisMacroEngine.activeCount()} ${NvisAssistStore.tr("macro running", "macro đang chạy", "宏运行中")}",
                        color = OpenNowPalette.AccentDefault.copy(alpha = 0.7f),
                        fontSize = 12.sp,
                    )
                    Text(NvisAssistStore.tr("Double-tap to wake", "Chạm đúp để đánh thức", "双击唤醒"), color = Color.White.copy(alpha = 0.35f), fontSize = 11.sp)
                }
            }
        }

        // 6. Screenshot Preview & Share Sheet
        NvisScreenshotStudio.previewResult?.let { result ->
            NvisScreenshotPreviewDialog(
                context = context,
                result = result,
                onDismiss = { NvisScreenshotStudio.dismissPreview() },
            )
        }

        // 7. Toast Pill (Strictly gated by allowAssistToasts & !suppressAllPopups)
        if (!captureHidden && NvisAssistStore.allowAssistToasts && !NvisAssistStore.suppressAllPopups) {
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
    val context = LocalContext.current
    var nowMs by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    var sentWarnings by remember(startedAtMs, limitMin) { mutableStateOf(emptySet<Int>()) }
    LaunchedEffect(startedAtMs, limitMin) {
        while (true) {
            delay(1000L)
            val now = SystemClock.elapsedRealtime()
            nowMs = now
            val remSec = (limitMin.coerceIn(15, 600) * 60L - ((now - startedAtMs) / 1000L)).coerceAtLeast(0L)
            if (NvisAssistStore.allowSessionTimerAlerts && !NvisAssistStore.suppressAllPopups) {
                for (mark in listOf(600, 300, 60)) {
                    if (remSec <= mark && mark !in sentWarnings) {
                        sentWarnings = sentWarnings + mark
                        val mins = mark / 60
                        android.widget.Toast.makeText(
                            context,
                            NvisAssistStore.tr("$mins min left in session", "Còn $mins phút trong phiên chơi", "会话剩余 $mins 分钟"),
                            android.widget.Toast.LENGTH_SHORT,
                        ).show()
                    }
                }
            }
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

// MARK: - Theme Adapter (In-Stream = Matte Obsidian, Settings = Light/Dark MaterialTheme)

private val LocalNvisInStream = compositionLocalOf { false }
private val LocalNvisTipJump = compositionLocalOf<(String) -> Unit> { {} }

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

// MARK: - Full 9-Tab Game Assist Studio Panel (JS v4.7 Full Parity)

@Composable
internal fun NvisGameAssistPanel(
    inStream: Boolean = false,
    onClosePanel: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        NvisAssistStore.ensureLoaded(context)
        NvisAssistStore.ensureTemplatesLoaded(context)
    }
    val cfg = NvisAssistStore.config
    val baseDensity = LocalDensity.current
    val scaleFactor = (cfg.uiScale.coerceIn(80, 250) / 100f).coerceIn(0.8f, 1.55f)
    val scaledDensity = remember(baseDensity, scaleFactor, inStream) {
        if (inStream && scaleFactor != 1f) Density(baseDensity.density * scaleFactor, baseDensity.fontScale)
        else baseDensity
    }
    CompositionLocalProvider(
        LocalNvisInStream provides inStream,
        LocalDensity provides scaledDensity,
    ) {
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
    val cfg = NvisAssistStore.config
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var tipFilterGroup by rememberSaveable { mutableStateOf("all") }
    var tipQuery by rememberSaveable { mutableStateOf("") }
    var lyreQuery by rememberSaveable { mutableStateOf("") }
    var expandedMacroId by rememberSaveable { mutableStateOf<String?>(null) }
    var macroScopeFilter by rememberSaveable { mutableIntStateOf(0) }
    var presetMenuOpen by remember { mutableStateOf(false) }
    var showMacroImportDialog by remember { mutableStateOf(false) }
    var macroImportDraft by remember { mutableStateOf("") }
    var showTemplateImportDialog by remember { mutableStateOf(false) }
    var templateImportDraft by remember { mutableStateOf("") }
    var showLyreImportDialog by remember { mutableStateOf(false) }
    var lyreImportDraft by remember { mutableStateOf("") }
    var showUserPresetDialog by remember { mutableStateOf(false) }
    var userPresetDraft by remember { mutableStateOf("") }
    var showControllerTester by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    var importDraft by remember { mutableStateOf("") }

    fun tr(en: String, vi: String, zh: String = en) = NvisAssistStore.tr(en, vi, zh)
    fun openTipsFor(group: String) {
        tipFilterGroup = group
        selectedTab = 8
    }

    val lyreFilePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            }.getOrNull()?.let { bytes ->
                NvisLyreEngine.importJsonBytes(bytes, fallbackName = "Imported Song")
            }
        }
    }

    if (showControllerTester) {
        NvisControllerTesterDialog(onDismiss = { showControllerTester = false })
    }

    if (showUserPresetDialog) {
        AlertDialog(
            onDismissRequest = { showUserPresetDialog = false },
            containerColor = nvisCardBg(),
            title = { Text(tr("Save Filter Preset", "Lưu preset màu", "保存滤镜预设"), color = nvisText()) },
            text = {
                OutlinedTextField(
                    value = userPresetDraft,
                    onValueChange = { userPresetDraft = it },
                    placeholder = { Text(tr("Preset name", "Tên preset", "预设名称"), fontSize = 12.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    textStyle = MaterialTheme.typography.bodySmall.copy(color = nvisText()),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    NvisAssistStore.saveUserPreset(context, userPresetDraft)
                    userPresetDraft = ""
                    showUserPresetDialog = false
                }) { Text(tr("Save", "Lưu", "保存"), color = nvisAccent()) }
            },
            dismissButton = {
                TextButton(onClick = { showUserPresetDialog = false }) { Text(tr("Cancel", "Hủy", "取消"), color = nvisTextMuted()) }
            },
        )
    }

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

    if (showTemplateImportDialog) {
        AlertDialog(
            onDismissRequest = { showTemplateImportDialog = false },
            containerColor = nvisCardBg(),
            title = { Text(tr("Import Template JSON", "Nhập mẫu ghi JSON", "导入录制模板 JSON"), color = nvisText()) },
            text = {
                OutlinedTextField(
                    value = templateImportDraft,
                    onValueChange = { templateImportDraft = it },
                    placeholder = { Text("{\"name\":\"Combo\",\"ev\":[...]}", fontSize = 11.sp) },
                    modifier = Modifier.fillMaxWidth().height(140.dp),
                    textStyle = MaterialTheme.typography.bodySmall.copy(color = nvisText(), fontFamily = FontFamily.Monospace),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (NvisAssistStore.importTemplateJson(context, templateImportDraft)) {
                        showTemplateImportDialog = false
                    } else {
                        NvisAssistStore.showToast(tr("Invalid template JSON", "JSON mẫu không hợp lệ", "模板 JSON 无效"))
                    }
                }) { Text(tr("Import", "Nhập", "导入"), color = nvisAccent()) }
            },
            dismissButton = {
                TextButton(onClick = { showTemplateImportDialog = false }) { Text(tr("Cancel", "Hủy", "取消"), color = nvisTextMuted()) }
            },
        )
    }

    if (showLyreImportDialog) {
        AlertDialog(
            onDismissRequest = { showLyreImportDialog = false },
            containerColor = nvisCardBg(),
            title = { Text(tr("Paste Lyre Song JSON", "Dán JSON bài đàn", "粘贴曲谱 JSON"), color = nvisText()) },
            text = {
                OutlinedTextField(
                    value = lyreImportDraft,
                    onValueChange = { lyreImportDraft = it },
                    placeholder = { Text("{\"name\":\"Song\",\"notes\":[...]}", fontSize = 11.sp) },
                    modifier = Modifier.fillMaxWidth().height(140.dp),
                    textStyle = MaterialTheme.typography.bodySmall.copy(color = nvisText(), fontFamily = FontFamily.Monospace),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (NvisLyreEngine.importJsonText(lyreImportDraft) != null) showLyreImportDialog = false
                }) { Text(tr("Import", "Nhập", "导入"), color = nvisAccent()) }
            },
            dismissButton = {
                TextButton(onClick = { showLyreImportDialog = false }) { Text(tr("Cancel", "Hủy", "取消"), color = nvisTextMuted()) }
            },
        )
    }

    if (showImportDialog) {
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            containerColor = nvisCardBg(),
            title = { Text(tr("Restore Backup JSON", "Khôi phục sao lưu JSON", "恢复备份 JSON"), color = nvisText()) },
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

    CompositionLocalProvider(LocalNvisTipJump provides ::openTipsFor) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .onPreviewKeyEvent { ev ->
                    if (ev.type == KeyEventType.KeyDown) {
                        when (ev.key) {
                            Key.ButtonL2 -> { selectedTab = (selectedTab + 8) % 9; true }
                            Key.ButtonR2 -> { selectedTab = (selectedTab + 1) % 9; true }
                            else -> false
                        }
                    } else false
                },
        ) {
            // 9 Sub-Tabs Bar (scrollable pill bar matching iOS parity)
            val tabLabels = listOf(
                tr("General", "Chung", "通用"),
                tr("HUD", "HUD & Ngắm", "HUD"),
                tr("Picture", "Hình ảnh", "画面"),
                tr("Screen", "Màn hình", "屏幕"),
                tr("Shot", "Chụp ảnh", "截图"),
                "Macro",
                tr("Rec", "Ghi", "录制"),
                "Lyre",
                tr("Tips ?", "Hướng dẫn", "帮助"),
            )
            Row(
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .clip(RoundedCornerShape(10.dp))
                    .background(nvisInnerBg())
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                tabLabels.forEachIndexed { idx, lbl ->
                    val active = selectedTab == idx
                    var tabFocused by remember { mutableStateOf(false) }
                    Surface(
                        onClick = { selectedTab = idx },
                        shape = RoundedCornerShape(7.dp),
                        color = if (active) nvisCardBg() else Color.Transparent,
                        shadowElevation = if (active && !inStream) 1.dp else 0.dp,
                        modifier = Modifier
                            .height(29.dp)
                            .controllerFocusRing(focused = tabFocused, cornerRadius = 7.dp, color = nvisAccent())
                            .onFocusChanged { tabFocused = it.isFocused },
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 9.dp)) {
                            Text(
                                lbl,
                                color = if (active) nvisAccent() else nvisTextMuted(),
                                fontSize = 11.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            when (selectedTab) {
                // 0: General
                0 -> NvisGeneralTab(context, inStream, onClosePanel, onOpenControllerTester = { showControllerTester = true }, onOpenImport = {
                    val cm = context.getSystemService(ClipboardManager::class.java)
                    importDraft = cm?.primaryClip?.getItemAt(0)?.text?.toString().orEmpty()
                    showImportDialog = true
                })

                // 1: HUD & Aim
                1 -> NvisHudAimTab(context)

                // 2: Picture (Hold-to-Compare, 24 Filters, 14 Tints, Hue/Sepia/Gray/Vignette/CAS Sharpen, User Presets)
                2 -> NvisPictureTab(context, onOpenSavePreset = { showUserPresetDialog = true })

                // 3: Screen, Battery, Audio DSP & Stream Latency
                3 -> NvisScreenTab(context)

                // 4: 2K Screenshot Studio
                4 -> NvisScreenshotTab(context, inStream, onClosePanel)

                // 5: Macro v3
                5 -> NvisMacroTab(
                    context = context,
                    inStream = inStream,
                    expandedMacroId = expandedMacroId,
                    onExpandMacro = { expandedMacroId = it },
                    macroScopeFilter = macroScopeFilter,
                    onScopeChange = { macroScopeFilter = it },
                    presetMenuOpen = presetMenuOpen,
                    onPresetMenuChange = { presetMenuOpen = it },
                    onOpenMacroImport = {
                        val cm = context.getSystemService(ClipboardManager::class.java)
                        macroImportDraft = cm?.primaryClip?.getItemAt(0)?.text?.toString().orEmpty()
                        showMacroImportDialog = true
                    },
                    onClosePanel = onClosePanel,
                )

                // 6: 1:1 Active-Hold Recorder & Template Library
                6 -> NvisRecorderTab(
                    context = context,
                    inStream = inStream,
                    onClosePanel = onClosePanel,
                    onOpenTemplateImport = {
                        val cm = context.getSystemService(ClipboardManager::class.java)
                        templateImportDraft = cm?.primaryClip?.getItemAt(0)?.text?.toString().orEmpty()
                        showTemplateImportDialog = true
                    },
                )

                // 7: Lyre Studio
                7 -> NvisLyreTab(
                    context = context,
                    inStream = inStream,
                    lyreQuery = lyreQuery,
                    onQueryChange = { lyreQuery = it },
                    onPickJsonFile = { lyreFilePicker.launch("application/json") },
                    onOpenPasteDialog = {
                        val cm = context.getSystemService(ClipboardManager::class.java)
                        lyreImportDraft = cm?.primaryClip?.getItemAt(0)?.text?.toString().orEmpty()
                        showLyreImportDialog = true
                    },
                    onClosePanel = onClosePanel,
                )

                // 8: Tips (?)
                else -> NvisTipsTab(
                    filterGroup = tipFilterGroup,
                    onFilterChange = { tipFilterGroup = it },
                    query = tipQuery,
                    onQueryChange = { tipQuery = it },
                )
            }
        }
    }
}

// MARK: - Sub-Tab 0: General

@Composable
private fun NvisGeneralTab(
    context: Context,
    inStream: Boolean,
    onClosePanel: (() -> Unit)?,
    onOpenControllerTester: () -> Unit,
    onOpenImport: () -> Unit,
) {
    val cfg = NvisAssistStore.config
    val tipJump = LocalNvisTipJump.current
    fun tr(en: String, vi: String, zh: String = en) = NvisAssistStore.tr(en, vi, zh)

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

    NvisCard(title = tr("Scale & Session", "Tỉ lệ & Phiên chơi", "缩放与会话"), icon = Icons.Rounded.Tune, tipGroup = "general") {
        NvisSliderRow(tr("UI Scale", "Tỉ lệ bảng Assist", "界面缩放"), cfg.uiScale.toFloat(), 80f..250f, "${cfg.uiScale}%") { v ->
            NvisAssistStore.update(context) { it.copy(uiScale = v.roundToInt()) }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            listOf(100, 150, 200).forEach { pct ->
                NvisChoicePill("$pct%", cfg.uiScale == pct, Modifier.weight(1f)) {
                    NvisAssistStore.update(context) { it.copy(uiScale = pct) }
                }
            }
        }
        NvisSliderRow(tr("Global Button Scale", "Tỉ lệ nút Macro", "按钮全局缩放"), cfg.btnGlobalScale.toFloat(), 70f..220f, "${cfg.btnGlobalScale}%") { v ->
            NvisAssistStore.update(context) { it.copy(btnGlobalScale = v.roundToInt()) }
        }
        HorizontalDivider(color = nvisBorder(), thickness = 0.5.dp)
        NvisSwitchRow(tr("Session Countdown", "Đếm ngược phiên chơi", "会话倒计时"), cfg.sessionTimer) { on ->
            NvisAssistStore.update(context) { it.copy(sessionTimer = on) }
        }
        if (cfg.sessionTimer) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                listOf(30 to "30m", 60 to "60m", 120 to "2h", 360 to "6h").forEach { (m, label) ->
                    NvisChoicePill(label, cfg.sessionLimitMin == m, Modifier.weight(1f)) {
                        NvisAssistStore.update(context) { it.copy(sessionLimitMin = m) }
                    }
                }
                Surface(onClick = { NvisAssistStore.resetSessionTimer() }, shape = RoundedCornerShape(8.dp), color = nvisInnerBg()) {
                    Text(tr("Reset", "Đặt lại", "重置"), color = nvisText(), fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp))
                }
            }
        }
        NvisSwitchRow(tr("Floating Quick Ball", "Nút nổi Quick Ball", "悬浮球"), cfg.quickBall) { on ->
            NvisAssistStore.update(context) { it.copy(quickBall = on) }
        }
        NvisSwitchRow(tr("Input Guard (orphan cleanup)", "Bảo vệ dọn chạm treo", "输入守卫"), cfg.inputGuard) { on ->
            NvisAssistStore.update(context) { it.copy(inputGuard = on) }
        }
        NvisSwitchRow(tr("3-Finger Double-Tap", "Chạm đúp 3 ngón", "三指双击"), cfg.threeFingerToggleUi) { on ->
            NvisAssistStore.update(context) { it.copy(threeFingerToggleUi = on) }
        }
        if (cfg.threeFingerToggleUi) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                NvisChoicePill(tr("Open Menu", "Mở Menu", "打开菜单"), cfg.threeFingerAction == NvisGestureAction.OPEN_MENU, Modifier.weight(1f)) {
                    NvisAssistStore.update(context) { it.copy(threeFingerAction = NvisGestureAction.OPEN_MENU) }
                }
                NvisChoicePill(tr("Toggle UI", "Ẩn/Hiện UI", "隐藏界面"), cfg.threeFingerAction == NvisGestureAction.TOGGLE_UI, Modifier.weight(1f)) {
                    NvisAssistStore.update(context) { it.copy(threeFingerAction = NvisGestureAction.TOGGLE_UI) }
                }
            }
        }
        NvisSwitchRow(tr("Keep Macros When UI Hidden", "Giữ nút Macro khi ẩn Menu", "隐藏菜单时保留宏按钮"), cfg.keepMacrosWhenUiHidden) { on ->
            NvisAssistStore.update(context) { it.copy(keepMacrosWhenUiHidden = on) }
        }
        NvisSwitchRow(tr("Hide UI When Capturing", "Ẩn Menu & nút khi chụp/quay", "录屏/截图时隐藏界面"), cfg.hideUiWhenCapturing) { on ->
            NvisAssistStore.update(context) { it.copy(hideUiWhenCapturing = on) }
        }
        if (inStream) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    onClick = {
                        NvisAssistStore.captureCleanMode = false
                        NvisAssistStore.uiHiddenByGesture = true
                        onClosePanel?.invoke()
                    },
                    shape = RoundedCornerShape(9.dp),
                    color = nvisInnerBg(),
                    modifier = Modifier.weight(1f),
                ) {
                    Row(Modifier.padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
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
                    Row(Modifier.padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.NightsStay, null, tint = nvisAccent(), modifier = Modifier.size(14.dp))
                        Text(tr("Clean Capture", "Chụp sạch", "纯净模式"), color = nvisAccent(), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }

    NvisCard(title = tr("Tools & Backup", "Công cụ & Sao lưu", "工具与备份"), icon = Icons.Rounded.SettingsBackupRestore, tipGroup = "popups") {
        NvisDropdownRow(
            label = tr("Language", "Ngôn ngữ", "语言"),
            selectedText = when (cfg.assistLang) { "vi" -> "Tiếng Việt"; "en" -> "English"; "zh" -> "中文"; else -> "Auto" },
            options = listOf("auto" to "Auto", "vi" to "Tiếng Việt", "en" to "English", "zh" to "中文"),
            onSelect = { lang -> NvisAssistStore.update(context) { it.copy(assistLang = lang) } },
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Surface(onClick = onOpenControllerTester, shape = RoundedCornerShape(9.dp), color = nvisAccent().copy(alpha = 0.14f), modifier = Modifier.weight(1f)) {
                Text(tr("Pad Tester", "Test tay cầm", "手柄测试"), color = nvisAccent(), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 8.dp))
            }
            Surface(onClick = { NvisAssistStore.unstickInput() }, shape = RoundedCornerShape(9.dp), color = OpenNowPalette.StatusFair.copy(alpha = 0.16f), modifier = Modifier.weight(1f)) {
                Text(tr("Unstick Touch", "Gỡ kẹt chạm", "解除卡触"), color = OpenNowPalette.StatusFair, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 8.dp))
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Surface(
                onClick = {
                    val cm = context.getSystemService(ClipboardManager::class.java)
                    cm?.setPrimaryClip(ClipData.newPlainText("NvisNOW Backup", NvisAssistStore.exportConfigJson()))
                    NvisAssistStore.showToast(tr("Backup JSON copied", "Đã chép JSON sao lưu", "已复制备份 JSON"))
                },
                shape = RoundedCornerShape(8.dp), color = nvisInnerBg(), modifier = Modifier.weight(1f),
            ) {
                Text(tr("Backup JSON", "Sao lưu JSON", "备份 JSON"), color = nvisText(), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 8.dp))
            }
            Surface(onClick = onOpenImport, shape = RoundedCornerShape(8.dp), color = nvisInnerBg(), modifier = Modifier.weight(1f)) {
                Text(tr("Restore JSON", "Khôi phục JSON", "恢复 JSON"), color = nvisAccent(), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 8.dp))
            }
        }
        Text(
            tr("Reset All to Clean Defaults (Off)", "Đặt lại toàn bộ mặc định sạch (Tắt)", "全部恢复默认关闭"),
            color = nvisTextMuted(), fontSize = 10.5.sp, textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().clickable { NvisAssistStore.resetCleanDefaults(context) }.padding(vertical = 4.dp),
        )
        Text(
            tr("Need help? Tap ? on any section.", "Cần hướng dẫn? Nhấn ? ở mỗi nhóm.", "需要帮助？点击任意分组的 ?"),
            color = nvisAccent(), fontSize = 10.sp, textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().clickable { tipJump("general") },
        )
    }
}

// MARK: - Sub-Tab 1: HUD & Aim

@Composable
private fun NvisHudAimTab(context: Context) {
    val cfg = NvisAssistStore.config
    fun tr(en: String, vi: String, zh: String = en) = NvisAssistStore.tr(en, vi, zh)

    NvisCard(title = tr("3-Graph Telemetry HUD", "HUD 3 đồ thị trực tiếp", "三图实时遥测"), icon = Icons.Rounded.Bolt, tipGroup = "hud") {
        NvisSwitchRow(tr("Enable 3-Graph HUD", "Bật HUD 3 đồ thị", "开启三图 HUD"), cfg.hudOn) { on ->
            NvisAssistStore.update(context) { it.copy(hudOn = on) }
        }
        if (cfg.hudOn) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                listOf("graphs" to tr("Graphs", "Đồ thị", "波形"), "full" to tr("Full", "Đầy đủ", "完整"), "mini" to "Mini").forEach { (id, lbl) ->
                    NvisChoicePill(lbl, cfg.hudDetail == id, Modifier.weight(1f)) {
                        NvisAssistStore.update(context) { it.copy(hudDetail = id) }
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                listOf("tl" to "TL", "tr" to "TR", "bl" to "BL", "br" to "BR").forEach { (id, lbl) ->
                    NvisChoicePill(lbl, cfg.hudPos == id, Modifier.weight(1f)) {
                        NvisAssistStore.update(context) { it.copy(hudPos = id, hudCustomX = -1f, hudCustomY = -1f) }
                    }
                }
            }
            NvisSliderRow(tr("HUD Opacity", "Độ mờ HUD", "HUD 透明度"), cfg.hudOpacity, 0.4f..1f, "${(cfg.hudOpacity * 100).toInt()}%") { v ->
                NvisAssistStore.update(context) { it.copy(hudOpacity = v) }
            }
        }
    }

    NvisCard(title = tr("Crosshair & Gyro Aim", "Tâm ngắm & Gyro", "准星与陀螺仪"), icon = Icons.Rounded.TouchApp, tipGroup = "hud") {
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
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(Modifier.weight(1f)) {
                    NvisSliderRow("X%", cfg.crosshairOffsetX, -30f..30f, String.format(Locale.US, "%+.0f%%", cfg.crosshairOffsetX)) { v ->
                        NvisAssistStore.update(context) { it.copy(crosshairOffsetX = v) }
                    }
                }
                Box(Modifier.weight(1f)) {
                    NvisSliderRow("Y%", cfg.crosshairOffsetY, -30f..30f, String.format(Locale.US, "%+.0f%%", cfg.crosshairOffsetY)) { v ->
                        NvisAssistStore.update(context) { it.copy(crosshairOffsetY = v) }
                    }
                }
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
        HorizontalDivider(color = nvisBorder(), thickness = 0.5.dp)
        NvisSwitchRow(tr("Gyro Motion Aim", "Ngắm con quay (Gyro)", "陀螺仪瞄准"), cfg.gyroAim) { on ->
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
    }
}

// MARK: - Sub-Tab 2: Picture (Hold-to-Compare, 24 Presets, 14 Tints, User Presets, CAS Sharpen)

@Composable
private fun NvisPictureTab(context: Context, onOpenSavePreset: () -> Unit) {
    val cfg = NvisAssistStore.config
    fun tr(en: String, vi: String, zh: String = en) = NvisAssistStore.tr(en, vi, zh)

    // Hold-to-Compare Original button
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (NvisAssistStore.holdingCompareOriginal) OpenNowPalette.StatusFair.copy(alpha = 0.24f) else nvisCardBg(),
        border = BorderStroke(1.dp, if (NvisAssistStore.holdingCompareOriginal) OpenNowPalette.StatusFair else nvisBorder()),
        modifier = Modifier
            .fillMaxWidth()
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    NvisAssistStore.holdingCompareOriginal = true
                    waitForUpOrCancellation()
                    NvisAssistStore.holdingCompareOriginal = false
                }
            },
    ) {
        Row(
            Modifier.padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.Compare, null, tint = if (NvisAssistStore.holdingCompareOriginal) OpenNowPalette.StatusFair else nvisAccent(), modifier = Modifier.size(16.dp))
            Text(
                if (NvisAssistStore.holdingCompareOriginal) tr("Showing Original…", "Đang xem ảnh gốc…", "正在对比原图…")
                else tr("Hold to Compare Original", "Nhấn giữ để so sánh gốc", "长按对比原始画面"),
                color = nvisText(), fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold,
            )
        }
    }

    NvisCard(
        title = tr("Color Filters & 14 Tints", "Bộ lọc màu & 14 Tông phủ", "滤镜与 14 种色调"),
        icon = Icons.Rounded.Tune,
        tipGroup = "picture",
        trailing = {
            Text(
                tr("Reset", "Đặt lại", "重置"),
                color = nvisAccent(), fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clickable { NvisAssistStore.resetPicture(context) }.padding(horizontal = 4.dp, vertical = 2.dp),
            )
        },
    ) {
        // Quick preset chips
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            NvisFilters.quickChipIds.forEach { pid ->
                val p = NvisFilters.byId(pid)
                NvisChoicePill(p.name.substringBefore(" ("), cfg.fxPresetId == pid) {
                    NvisAssistStore.applyPreset(context, pid)
                }
            }
        }
        val activePreset = NvisFilters.byId(cfg.fxPresetId)
        NvisDropdownRow(
            label = tr("Preset (${NvisFilters.all.size})", "Bộ lọc (${NvisFilters.all.size})", "预设 (${NvisFilters.all.size})"),
            selectedText = if (cfg.fxPresetId == "custom") tr("Custom", "Tùy chỉnh", "自定义") else activePreset.name,
            options = NvisFilters.all.map { it.id to it.name },
            onSelect = { id -> NvisAssistStore.applyPreset(context, id) },
        )
        // 14 Named Tints dropdown
        val curTint = NvisTints.byId(cfg.fxTintId)
        NvisDropdownRow(
            label = tr("Tint (14)", "Phủ sắc (14)", "色调 (14)"),
            selectedText = tr(curTint.name, curTint.nameVi, curTint.nameZh),
            options = NvisTints.all.map { it.id to tr(it.name, it.nameVi, it.nameZh) },
            onSelect = { tid ->
                val def = NvisTints.byId(tid)
                NvisAssistStore.update(context) { it.copy(fxTintId = tid, fxTintAlpha = if (tid == "none") 0f else def.defaultAlpha) }
            },
        )
        NvisSliderRow(tr("Tint Strength", "Độ phủ sắc", "色调强度"), cfg.fxTintAlpha, 0f..0.35f, "${(cfg.fxTintAlpha * 100).toInt()}%") { v ->
            NvisAssistStore.update(context) { it.copy(fxTintAlpha = v) }
        }
        NvisSliderRow(tr("Brightness", "Độ sáng", "亮度"), cfg.fxBrightness, -0.35f..0.35f, String.format(Locale.US, "%+.0f%%", cfg.fxBrightness * 100f)) { v ->
            NvisAssistStore.update(context) { it.copy(fxBrightness = v) }
        }
        NvisSliderRow(tr("Contrast", "Tương phản", "对比度"), cfg.fxContrast, 0.6f..1.6f, "${(cfg.fxContrast * 100).toInt()}%") { v ->
            NvisAssistStore.update(context) { it.copy(fxContrast = v) }
        }
        NvisSliderRow(tr("Saturation", "Bão hòa", "饱和度"), cfg.fxSaturation, 0f..2f, "${(cfg.fxSaturation * 100).toInt()}%") { v ->
            NvisAssistStore.update(context) { it.copy(fxSaturation = v) }
        }
        NvisSliderRow(tr("Hue Rotate", "Xoay sắc độ", "色相旋转"), cfg.fxHueDeg, -180f..180f, String.format(Locale.US, "%+.0f°", cfg.fxHueDeg)) { v ->
            NvisAssistStore.update(context) { it.copy(fxHueDeg = v) }
        }
        NvisSliderRow(tr("Sepia", "Nâu cổ điển", "复古棕"), cfg.fxSepia, 0f..1f, "${(cfg.fxSepia * 100).toInt()}%") { v ->
            NvisAssistStore.update(context) { it.copy(fxSepia = v) }
        }
        NvisSliderRow(tr("Grayscale", "Trắng đen", "灰度"), cfg.fxGrayscale, 0f..1f, "${(cfg.fxGrayscale * 100).toInt()}%") { v ->
            NvisAssistStore.update(context) { it.copy(fxGrayscale = v) }
        }
        NvisSliderRow(tr("Vignette", "Tối góc", "暗角"), cfg.fxVignette, 0f..0.50f, "${(cfg.fxVignette * 100).toInt()}%") { v ->
            NvisAssistStore.update(context) { it.copy(fxVignette = v) }
        }
        HorizontalDivider(color = nvisBorder(), thickness = 0.5.dp)
        NvisSliderRow(tr("Live CAS Sharpen", "Làm nét CAS", "实时锐化 CAS"), cfg.fxSharpen, 0f..1f, if (cfg.fxSharpen <= 0.01f) tr("Off", "Tắt", "关") else "${(cfg.fxSharpen * 100).toInt()}%") { v ->
            NvisAssistStore.update(context) { it.copy(fxSharpen = v) }
        }
        if (cfg.fxSharpen > 0.01f) {
            NvisSwitchRow(tr("Sharpen Eco Mode", "Làm nét tiết kiệm GPU", "锐化省电模式"), cfg.fxSharpenEco) { on ->
                NvisAssistStore.update(context) { it.copy(fxSharpenEco = on) }
            }
        }
    }

    // Custom User Presets
    NvisCard(
        title = tr("My Presets (${cfg.userPresets.size})", "Preset cá nhân (${cfg.userPresets.size})", "我的预设 (${cfg.userPresets.size})"),
        icon = Icons.Rounded.AutoAwesome,
        trailing = {
            Text(
                tr("+ Save", "+ Lưu", "+ 保存"),
                color = nvisAccent(), fontSize = 11.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.clickable(onClick = onOpenSavePreset).padding(horizontal = 4.dp, vertical = 2.dp),
            )
        },
    ) {
        if (cfg.userPresets.isEmpty()) {
            Text(tr("No saved presets yet.", "Chưa có preset nào.", "暂无自定义预设。"), color = nvisTextMuted(), fontSize = 11.sp)
        } else {
            cfg.userPresets.forEach { preset ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(nvisInnerBg()).clickable { NvisAssistStore.applyUserPreset(context, preset) }.padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(preset.name, color = nvisText(), fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    IconButton(onClick = { NvisAssistStore.deleteUserPreset(context, preset.id) }, modifier = Modifier.size(24.dp)) {
                        Icon(Icons.Rounded.Delete, null, tint = OpenNowPalette.StatusPoor, modifier = Modifier.size(14.dp))
                    }
                }
            }
        }
    }
}

// MARK: - Sub-Tab 3: Screen, Battery, Audio DSP & Stream Latency

@Composable
private fun NvisScreenTab(context: Context) {
    val cfg = NvisAssistStore.config
    fun tr(en: String, vi: String, zh: String = en) = NvisAssistStore.tr(en, vi, zh)

    NvisCard(
        title = tr("View Zoom & Pan", "Phóng to & Kéo khung", "画面缩放与平移"),
        icon = Icons.Rounded.ViewInAr,
        tipGroup = "screen",
        trailing = {
            Text(
                tr("Reset", "Đặt lại", "重置"),
                color = nvisAccent(), fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clickable { NvisAssistStore.resetViewTransform(context) }.padding(horizontal = 4.dp, vertical = 2.dp),
            )
        },
    ) {
        NvisSliderRow(tr("Zoom", "Thu phóng", "缩放"), cfg.viewZoom, 1.0f..2.0f, String.format(Locale.US, "%.2f×", cfg.viewZoom)) { v ->
            NvisAssistStore.update(context) { it.copy(viewZoom = v) }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(Modifier.weight(1f)) {
                NvisSliderRow("Pan X%", cfg.viewX, -30f..30f, String.format(Locale.US, "%+.0f%%", cfg.viewX)) { v ->
                    NvisAssistStore.update(context) { it.copy(viewX = v) }
                }
            }
            Box(Modifier.weight(1f)) {
                NvisSliderRow("Pan Y%", cfg.viewY, -30f..30f, String.format(Locale.US, "%+.0f%%", cfg.viewY)) { v ->
                    NvisAssistStore.update(context) { it.copy(viewY = v) }
                }
            }
        }
    }

    NvisCard(title = tr("Battery & Display", "Pin & Màn hình", "电池与显示"), icon = Icons.Rounded.NightsStay, tipGroup = "screen") {
        NvisSwitchRow(tr("Battery Saver (Eco)", "Tiết kiệm pin (Eco)", "省电模式"), cfg.batterySaver) { on ->
            NvisAssistStore.update(context) { it.copy(batterySaver = on) }
        }
        NvisSwitchRow(tr("Auto Eco Guard (3-level)", "Eco tự động (3 mức)", "自动降耗 (3级)"), cfg.autoEcoGuard) { on ->
            NvisAssistStore.update(context) { it.copy(autoEcoGuard = on) }
        }
        if (cfg.autoEcoGuard) {
            Text(
                "${tr("Current Level", "Mức hiện tại", "当前等级")}: L${NvisAutoEcoController.level}",
                color = if (NvisAutoEcoController.level > 0) OpenNowPalette.StatusFair else nvisAccent(),
                fontSize = 10.5.sp, fontFamily = FontFamily.Monospace,
            )
        }
        NvisSliderRow(tr("OLED Dimmer", "Làm tối OLED", "OLED 降亮"), cfg.oledDim, 0f..0.75f, "${(cfg.oledDim * 100).toInt()}%") { v ->
            NvisAssistStore.update(context) { it.copy(oledDim = v) }
        }
        NvisSwitchRow(tr("Keep Screen On", "Giữ sáng màn hình", "保持常亮"), cfg.wakeLockOn) { on ->
            NvisAssistStore.update(context) { it.copy(wakeLockOn = on) }
        }
        NvisSwitchRow(tr("Anti-AFK Guard", "Chống ngắt AFK", "防挂机"), cfg.afkGuard) { on ->
            NvisAssistStore.update(context) { it.copy(afkGuard = on) }
        }
    }

    NvisCard(title = tr("Audio DSP & Latency", "Âm thanh DSP & Độ trễ", "音频 DSP 与延迟"), icon = Icons.Rounded.Bolt, tipGroup = "screen") {
        NvisSwitchRow(tr("Silent Game Audio", "Tắt tiếng game (giữ nhạc nền)", "游戏静音（保留后台音乐）"), cfg.silent) { on ->
            NvisAssistStore.update(context) { it.copy(silent = on) }
        }
        NvisSliderRow(tr("Audio Boost", "Khuếch đại âm", "音量增益"), cfg.audioBoost, 1.0f..2.5f, "${(cfg.audioBoost * 100).toInt()}%") { v ->
            NvisAssistStore.update(context) { it.copy(audioBoost = v) }
        }
        NvisSwitchRow(tr("Anti-Clip Compressor", "Chống rè (Limiter)", "防爆音压缩器"), cfg.audioCompressor) { on ->
            NvisAssistStore.update(context) { it.copy(audioCompressor = on) }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            listOf("flat" to "Flat", "voice" to "Voice", "bass" to "Bass", "crisp" to "Crisp").forEach { (id, lbl) ->
                NvisChoicePill(lbl, cfg.audioEq == id, Modifier.weight(1f)) {
                    NvisAssistStore.update(context) { it.copy(audioEq = id) }
                }
            }
        }
        HorizontalDivider(color = nvisBorder(), thickness = 0.5.dp)
        Text(tr("Stream Latency Mode", "Chế độ độ trễ luồng", "串流延迟模式"), color = nvisTextMuted(), fontSize = 11.sp)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            listOf("auto" to "Auto", "low" to "Low", "smooth" to "Smooth").forEach { (id, lbl) ->
                NvisChoicePill(lbl, cfg.streamLatencyMode == id, Modifier.weight(1f)) {
                    NvisAssistStore.update(context) { it.copy(streamLatencyMode = id) }
                }
            }
        }
        NvisSwitchRow(tr("Freeze Guard (>3s)", "Chống đứng hình (>3s)", "卡顿自动恢复 (>3s)"), cfg.freezeGuard) { on ->
            NvisAssistStore.update(context) { it.copy(freezeGuard = on) }
        }
        Surface(
            onClick = {
                val hook = NvisAssistStore.onRecoverStream
                if (hook != null) {
                    hook()
                    NvisAssistStore.showToast(tr("Recovering stream…", "Đang khôi phục luồng…", "正在恢复串流…"))
                } else {
                    NvisAssistStore.showToast(tr("No active stream", "Chưa có luồng phát", "暂无活动串流"))
                }
            },
            shape = RoundedCornerShape(9.dp),
            color = nvisAccent().copy(alpha = 0.16f),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(Modifier.padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Refresh, null, tint = nvisAccent(), modifier = Modifier.size(15.dp))
                Text(tr("Recover Stream", "Khôi phục luồng phát", "恢复串流"), color = nvisAccent(), fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

// MARK: - Sub-Tab 4: 2K Screenshot Studio

@Composable
private fun NvisScreenshotTab(context: Context, inStream: Boolean, onClosePanel: (() -> Unit)?) {
    val cfg = NvisAssistStore.config
    fun tr(en: String, vi: String, zh: String = en) = NvisAssistStore.tr(en, vi, zh)

    NvisCard(title = tr("2K Screenshot Studio", "Chụp ảnh 2K Studio", "2K 截图工作室"), icon = Icons.Rounded.CameraAlt, tipGroup = "screenshot") {
        NvisSwitchRow(tr("Floating Camera Button", "Nút chụp nổi", "悬浮截图按钮"), cfg.shotBtn) { on ->
            NvisAssistStore.update(context) { it.copy(shotBtn = on) }
        }
        Text(tr("Upscale (max 2560px)", "Độ phóng lớn (tối đa 2560px)", "放大倍率 (最高 2560px)"), color = nvisTextMuted(), fontSize = 11.sp)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            listOf(1.0f to "1×", 1.5f to "1.5×", 2.0f to "2×").forEach { (s, lbl) ->
                NvisChoicePill(lbl, kotlin.math.abs(cfg.shotScale - s) < 0.05f, Modifier.weight(1f)) {
                    NvisAssistStore.update(context) { it.copy(shotScale = s) }
                }
            }
        }
        NvisSliderRow(tr("Unsharp Clarifier", "Làm nét ảnh chụp", "锐化增强"), cfg.shotSharpness, 0f..1f, "${(cfg.shotSharpness * 100).toInt()}%") { v ->
            NvisAssistStore.update(context) { it.copy(shotSharpness = v) }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            listOf("png" to "PNG", "jpeg" to "JPEG 98%").forEach { (id, lbl) ->
                NvisChoicePill(lbl, cfg.shotFormat == id, Modifier.weight(1f)) {
                    NvisAssistStore.update(context) { it.copy(shotFormat = id) }
                }
            }
        }
        NvisSwitchRow(tr("Bake Active Filter/Tint", "Áp dụng bộ lọc màu", "烘焙当前滤镜"), cfg.shotApplyFx) { on ->
            NvisAssistStore.update(context) { it.copy(shotApplyFx = on) }
        }
        NvisSwitchRow(tr("Clean UI (hide overlays)", "Ẩn toàn bộ UI khi chụp", "纯净截图（隐藏界面）"), cfg.shotCleanUi) { on ->
            NvisAssistStore.update(context) { it.copy(shotCleanUi = on) }
        }
        NvisSwitchRow(tr("Auto-Open Share Sheet", "Tự mở chia sẻ", "自动弹出分享"), cfg.shotShare) { on ->
            NvisAssistStore.update(context) { it.copy(shotShare = on) }
        }
        Surface(
            onClick = {
                if (inStream && NvisAssistStore.onCaptureScreenshot != null) {
                    onClosePanel?.invoke()
                    NvisAssistStore.onCaptureScreenshot?.invoke()
                } else {
                    NvisAssistStore.showToast(tr("Launch a game to capture", "Vào game để chụp ảnh", "进入游戏后截图"))
                }
            },
            shape = RoundedCornerShape(10.dp),
            color = nvisAccent(),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(Modifier.padding(vertical = 9.dp), horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.CameraAlt, null, tint = nvisOnAccent(), modifier = Modifier.size(16.dp))
                Text(tr("Capture Now", "Chụp ngay", "立即截图"), color = nvisOnAccent(), fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

// MARK: - Sub-Tab 5: Macro v3

@Composable
private fun NvisMacroTab(
    context: Context,
    inStream: Boolean,
    expandedMacroId: String?,
    onExpandMacro: (String?) -> Unit,
    macroScopeFilter: Int,
    onScopeChange: (Int) -> Unit,
    presetMenuOpen: Boolean,
    onPresetMenuChange: (Boolean) -> Unit,
    onOpenMacroImport: () -> Unit,
    onClosePanel: (() -> Unit)?,
) {
    val cfg = NvisAssistStore.config
    fun tr(en: String, vi: String, zh: String = en) = NvisAssistStore.tr(en, vi, zh)

    NvisCard(title = tr("Macro v3 Engine", "Cài đặt Macro v3", "宏引擎 v3"), icon = Icons.Rounded.TouchApp, tipGroup = "macro") {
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
                IconButton(onClick = { NvisAssistStore.update(context) { it.copy(macroMicroBreakEvery = (it.macroMicroBreakEvery - 2).coerceAtLeast(0)) } }, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Rounded.Remove, null, tint = nvisText(), modifier = Modifier.size(16.dp))
                }
                Text(if (cfg.macroMicroBreakEvery == 0) tr("Off", "Tắt", "关") else "${cfg.macroMicroBreakEvery}", color = nvisText(), fontSize = 11.5.sp, fontFamily = FontFamily.Monospace)
                IconButton(onClick = { NvisAssistStore.update(context) { it.copy(macroMicroBreakEvery = (it.macroMicroBreakEvery + 2).coerceAtMost(40)) } }, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Rounded.Add, null, tint = nvisText(), modifier = Modifier.size(16.dp))
                }
            }
        }
        Text(tr("Pause on Real Touch", "Tạm dừng khi chạm thật", "真实触控暂停"), color = nvisTextMuted(), fontSize = 11.sp)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            listOf("never" to tr("Never", "Không", "从不"), "near" to tr("Near", "Gần", "附近"), "any" to tr("Any", "Bất kỳ", "任意")).forEach { (id, lbl) ->
                NvisChoicePill(lbl, cfg.macroPauseMode == id, Modifier.weight(1f)) {
                    NvisAssistStore.update(context) { it.copy(macroPauseMode = id) }
                }
            }
        }
        if (cfg.macroPauseMode != "never") {
            if (cfg.macroPauseMode == "near") {
                NvisSliderRow(tr("Pause Radius", "Bán kính dừng", "暂停半径"), cfg.macroPauseRadius.toFloat(), 5f..50f, "${cfg.macroPauseRadius}%") { v ->
                    NvisAssistStore.update(context) { it.copy(macroPauseRadius = v.roundToInt()) }
                }
            }
            NvisSliderRow(tr("Resume Delay", "Đợi chạy lại", "恢复延迟"), cfg.macroPauseMs.toFloat(), 300f..5000f, "${cfg.macroPauseMs}ms") { v ->
                NvisAssistStore.update(context) { it.copy(macroPauseMs = v.roundToInt()) }
            }
        }
        NvisSliderRow(tr("Global Max Runtime", "Giới hạn chạy tối đa", "全局最长运行"), cfg.macroMaxMin.toFloat(), 0f..240f, if (cfg.macroMaxMin == 0) tr("Off", "Tắt", "关") else "${cfg.macroMaxMin}m") { v ->
            NvisAssistStore.update(context) { it.copy(macroMaxMin = v.roundToInt()) }
        }
        NvisSwitchRow(tr("Tap Ripple Effect", "Sóng chạm Macro", "点击波纹"), cfg.macroRipple) { on ->
            NvisAssistStore.update(context) { it.copy(macroRipple = on) }
        }
        NvisSwitchRow(tr("Pixel Guard (Beta black-stop)", "Pixel Guard (dừng màn đen)", "像素守卫（黑屏停）"), cfg.macroPixelGuard) { on ->
            NvisAssistStore.update(context) { it.copy(macroPixelGuard = on) }
        }
        NvisSwitchRow(tr("Free Drag Buttons", "Kéo nút trực tiếp", "自由拖动按钮"), cfg.freeDragBtns) { on ->
            NvisAssistStore.update(context) { it.copy(freeDragBtns = on) }
        }
        NvisSwitchRow(tr("Edge-Snap Buttons", "Tự dính cạnh", "吸附边缘"), cfg.btnEdgeSnap) { on ->
            NvisAssistStore.update(context) { it.copy(btnEdgeSnap = on) }
        }
        NvisSwitchRow(tr("Auto-Fade Idle (4s → 30%)", "Tự làm mờ nút (4s → 30%)", "闲置淡出 (4s → 30%)"), cfg.btnAutoFade) { on ->
            NvisAssistStore.update(context) { it.copy(btnAutoFade = on) }
        }
    }

    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Surface(
            onClick = {
                NvisAssistStore.update(context) { it.copy(macroEnabled = true) }
                if (inStream) {
                    NvisAssistStore.editingMacroLayout = true
                    onClosePanel?.invoke()
                } else {
                    NvisAssistStore.showToast(tr("Launch a game to edit positions", "Vào game để kéo vị trí nút", "进入游戏后拖动布局"))
                }
            },
            shape = RoundedCornerShape(10.dp), color = nvisAccent(), modifier = Modifier.weight(1f),
        ) {
            Row(Modifier.padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.ViewInAr, null, tint = nvisOnAccent(), modifier = Modifier.size(14.dp))
                Text(tr("Edit", "Chỉnh", "编辑"), color = nvisOnAccent(), fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
        Surface(
            onClick = { NvisAssistStore.autoArrangeButtons(context) },
            shape = RoundedCornerShape(10.dp), color = nvisInnerBg(), modifier = Modifier.weight(1f),
        ) {
            Row(Modifier.padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Refresh, null, tint = nvisText(), modifier = Modifier.size(14.dp))
                Text(tr("Arrange", "Sắp xếp", "整理"), color = nvisText(), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        Surface(
            onClick = { NvisMacroEngine.stopAll() },
            shape = RoundedCornerShape(10.dp), color = OpenNowPalette.ErrorContainer.copy(alpha = 0.88f), modifier = Modifier.weight(1f),
        ) {
            Row(Modifier.padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Stop, null, tint = OpenNowPalette.OnErrorContainer, modifier = Modifier.size(14.dp))
                Text(tr("Stop", "Dừng", "停止"), color = OpenNowPalette.OnErrorContainer, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }

    val filteredMacros = cfg.macros.filter { m ->
        when (macroScopeFilter) {
            1 -> m.gameScope == NvisAssistStore.activeGameKey
            2 -> m.gameScope.isBlank() || m.gameScope == "global"
            else -> true
        }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        NvisChoicePill(tr("All (${cfg.macros.size})", "Tất cả (${cfg.macros.size})", "全部 (${cfg.macros.size})"), macroScopeFilter == 0, Modifier.weight(1f)) { onScopeChange(0) }
        NvisChoicePill(tr("Game", "Game này", "当前"), macroScopeFilter == 1, Modifier.weight(1f)) { onScopeChange(1) }
        NvisChoicePill(tr("Global", "Toàn cục", "全局"), macroScopeFilter == 2, Modifier.weight(1f)) { onScopeChange(2) }
    }

    Row(Modifier.fillMaxWidth().padding(horizontal = 2.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box {
            Surface(onClick = { onPresetMenuChange(true) }, shape = CircleShape, color = nvisInnerBg(), border = BorderStroke(0.75.dp, nvisBorder())) {
                Row(Modifier.padding(horizontal = 9.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    Icon(Icons.Rounded.AutoAwesome, null, tint = nvisAccent(), modifier = Modifier.size(13.dp))
                    Text(tr("Presets", "Mẫu", "预设"), color = nvisText(), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            DropdownMenu(expanded = presetMenuOpen, onDismissRequest = { onPresetMenuChange(false) }, containerColor = nvisCardBg()) {
                NvisMacroPresets.all.forEach { def ->
                    DropdownMenuItem(
                        text = { Text(NvisMacroPresets.title(def), color = nvisText(), fontSize = 12.sp) },
                        onClick = {
                            onPresetMenuChange(false)
                            onExpandMacro(NvisAssistStore.addMacroFromPreset(context, def.id))
                        },
                    )
                }
            }
        }
        Surface(onClick = onOpenMacroImport, shape = CircleShape, color = nvisInnerBg(), border = BorderStroke(0.75.dp, nvisBorder())) {
            Text(tr("Import", "Nhập", "导入"), color = nvisText(), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp))
        }
        Spacer(Modifier.weight(1f))
        if (NvisMacroHistory.undoCount > 0) {
            Surface(onClick = { NvisAssistStore.undoMacros(context) }, shape = CircleShape, color = nvisInnerBg()) {
                Text("↶", color = nvisText(), fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp))
            }
        }
        if (NvisMacroHistory.redoCount > 0) {
            Surface(onClick = { NvisAssistStore.redoMacros(context) }, shape = CircleShape, color = nvisInnerBg()) {
                Text("↷", color = nvisText(), fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp))
            }
        }
        Surface(onClick = { onExpandMacro(NvisAssistStore.addMacro(context)) }, shape = CircleShape, color = nvisAccent().copy(alpha = 0.16f)) {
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
            onToggleExpand = { onExpandMacro(if (expandedMacroId == macro.id) null else macro.id) },
        )
    }

    Text(
        tr("Reset Defaults", "Đặt lại mặc định", "恢复默认"),
        color = nvisTextMuted(), fontSize = 11.sp, textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().clickable { NvisAssistStore.resetDefaultMacros(context) }.padding(vertical = 6.dp),
    )
}

// MARK: - Sub-Tab 6: 1:1 Active-Hold Recorder & Template Library

@Composable
private fun NvisRecorderTab(
    context: Context,
    inStream: Boolean,
    onClosePanel: (() -> Unit)?,
    onOpenTemplateImport: () -> Unit,
) {
    val cfg = NvisAssistStore.config
    val templates = NvisAssistStore.templates
    var renamingId by remember { mutableStateOf<String?>(null) }
    var renameDraft by remember { mutableStateOf("") }
    fun tr(en: String, vi: String, zh: String = en) = NvisAssistStore.tr(en, vi, zh)

    NvisCard(title = tr("1:1 Active-Hold Recorder", "Ghi thao tác 1:1", "1:1 实时录制器"), icon = Icons.Rounded.FiberManualRecord, tipGroup = "recorder") {
        NvisSwitchRow(tr("3s Countdown Before Record", "Đếm ngược 3s trước khi ghi", "录制前 3 秒倒计时"), cfg.recCountdown) { on ->
            NvisAssistStore.update(context) { it.copy(recCountdown = on) }
        }
        Surface(
            onClick = {
                if (inStream) {
                    NvisAssistStore.editingMacroLayout = true
                    onClosePanel?.invoke()
                } else {
                    NvisAssistStore.showToast(tr("Launch a game to record 1:1", "Vào game để ghi thao tác", "进入游戏后录制"))
                }
            },
            shape = RoundedCornerShape(10.dp),
            color = Color(0xFFD32F2F),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(Modifier.padding(vertical = 9.dp), horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.FiberManualRecord, null, tint = Color.White, modifier = Modifier.size(15.dp))
                Text(tr("Open Recorder Studio", "Mở Studio ghi 1:1", "打开 1:1 录制工作室"), color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
            }
        }
        Text(
            tr("Stored separately in nvis_templates.json (max 40 templates, 3500 frames).", "Lưu tách biệt ở nvis_templates.json (tối đa 40 mẫu, 3500 frame).", "独立保存在 nvis_templates.json（最多 40 个模板）。"),
            color = nvisTextMuted(), fontSize = 10.sp,
        )
    }

    NvisCard(
        title = tr("Template Library (${templates.size}/40)", "Thư viện mẫu (${templates.size}/40)", "模板库 (${templates.size}/40)"),
        icon = Icons.Rounded.ViewInAr,
        trailing = {
            Text(tr("Import", "Nhập", "导入"), color = nvisAccent(), fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clickable(onClick = onOpenTemplateImport).padding(horizontal = 4.dp))
        },
    ) {
        if (templates.isEmpty()) {
            Text(tr("No templates recorded yet.", "Chưa có mẫu nào được ghi.", "暂无录制模板。"), color = nvisTextMuted(), fontSize = 11.sp)
        } else {
            templates.forEach { tpl ->
                Surface(shape = RoundedCornerShape(9.dp), color = nvisInnerBg(), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        if (renamingId == tpl.id) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                OutlinedTextField(
                                    value = renameDraft,
                                    onValueChange = { renameDraft = it },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                    textStyle = MaterialTheme.typography.bodySmall.copy(color = nvisText()),
                                )
                                TextButton(onClick = {
                                    NvisAssistStore.renameTemplate(context, tpl.id, renameDraft)
                                    renamingId = null
                                }) { Text("OK", color = nvisAccent(), fontSize = 11.sp) }
                            }
                        } else {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(tpl.name, color = nvisText(), fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${tpl.ev.size} frames · ${tpl.durMs}ms", color = nvisTextMuted(), fontSize = 9.5.sp, fontFamily = FontFamily.Monospace)
                                }
                                if (inStream) {
                                    IconButton(onClick = { NvisMacroEngine.testTemplate(tpl, cfg.macroHumanCadence) }, modifier = Modifier.size(26.dp)) {
                                        Icon(Icons.Rounded.PlayArrow, null, tint = nvisAccent(), modifier = Modifier.size(16.dp))
                                    }
                                }
                                IconButton(onClick = { NvisAssistStore.toggleTemplateButton(context, tpl.id) }, modifier = Modifier.size(26.dp)) {
                                    Icon(if (tpl.showBtn) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff, null, tint = if (tpl.showBtn) nvisAccent() else nvisTextMuted(), modifier = Modifier.size(15.dp))
                                }
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                NvisChoicePill(tr("Rename", "Đổi tên", "重命名"), false, Modifier.weight(1f)) {
                                    renameDraft = tpl.name
                                    renamingId = tpl.id
                                }
                                NvisChoicePill(tr("Dup", "Nhân bản", "复制"), false, Modifier.weight(1f)) { NvisAssistStore.duplicateTemplate(context, tpl.id) }
                                NvisChoicePill("JSON", false, Modifier.weight(1f)) {
                                    val cm = context.getSystemService(ClipboardManager::class.java)
                                    cm?.setPrimaryClip(ClipData.newPlainText(tpl.name, NvisMacroPortableCodec.encodeTemplate(tpl)))
                                    NvisAssistStore.showToast(tr("Template JSON copied", "Đã chép JSON mẫu", "已复制模板 JSON"))
                                }
                                NvisChoicePill(tr("Del", "Xóa", "删除"), false, Modifier.weight(1f)) { NvisAssistStore.deleteTemplate(context, tpl.id) }
                            }
                        }
                    }
                }
            }
        }
    }
}

// MARK: - Sub-Tab 7: Lyre Studio (21-Key Viz, -10s/+10s, Stealth, 6 Humanizers, Auto-Fit, Import)

@Composable
private fun NvisLyreTab(
    context: Context,
    inStream: Boolean,
    lyreQuery: String,
    onQueryChange: (String) -> Unit,
    onPickJsonFile: () -> Unit,
    onOpenPasteDialog: () -> Unit,
    onClosePanel: (() -> Unit)?,
) {
    val scope = rememberCoroutineScope()
    val cfg = NvisAssistStore.config
    fun tr(en: String, vi: String, zh: String = en) = NvisAssistStore.tr(en, vi, zh)

    NvisCard(title = tr("Cloud Lyre Studio", "Đàn Lyre Studio", "云端协奏琴工作室"), icon = Icons.Rounded.MusicNote, tipGroup = "lyre") {
        // 21-Key Live Mini Visualizer
        NvisLyreMiniVisualizer()

        Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.fillMaxWidth()) {
            Surface(
                onClick = { scope.launch { NvisAssistStore.syncCloudLyre() } },
                shape = RoundedCornerShape(9.dp), color = nvisAccent(), modifier = Modifier.weight(1f),
            ) {
                Row(Modifier.padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.CloudDownload, null, tint = nvisOnAccent(), modifier = Modifier.size(14.dp))
                    Text(
                        if (NvisLyreEngine.syncing) tr("Syncing…", "Đang tải…", "同步中…")
                        else tr("Sync (${NvisLyreEngine.songs.size})", "Đồng bộ (${NvisLyreEngine.songs.size})", "同步 (${NvisLyreEngine.songs.size})"),
                        color = nvisOnAccent(), fontSize = 11.sp, fontWeight = FontWeight.Bold,
                    )
                }
            }
            if (inStream) {
                Surface(
                    onClick = {
                        NvisLyreEngine.calibratingGrid = !NvisLyreEngine.calibratingGrid
                        onClosePanel?.invoke()
                    },
                    shape = RoundedCornerShape(9.dp), color = nvisInnerBg(), border = BorderStroke(1.dp, nvisBorder()),
                ) {
                    Row(Modifier.padding(horizontal = 10.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.GridOn, null, tint = nvisText(), modifier = Modifier.size(14.dp))
                        Text(tr("Grid", "Căn lưới", "校准"), color = nvisText(), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Surface(onClick = onPickJsonFile, shape = RoundedCornerShape(8.dp), color = nvisInnerBg(), modifier = Modifier.weight(1f)) {
                Row(Modifier.padding(vertical = 7.dp), horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.UploadFile, null, tint = nvisAccent(), modifier = Modifier.size(14.dp))
                    Text(tr("Import .json", "Mở .json", "导入 .json"), color = nvisText(), fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            Surface(onClick = onOpenPasteDialog, shape = RoundedCornerShape(8.dp), color = nvisInnerBg(), modifier = Modifier.weight(1f)) {
                Text(tr("Paste JSON", "Dán JSON", "粘贴 JSON"), color = nvisAccent(), fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 7.dp))
            }
        }
        NvisLyreEngine.manifestStatus?.let { mv ->
            Text("Manifest: $mv", color = nvisTextMuted(), fontSize = 9.5.sp, fontFamily = FontFamily.Monospace)
        }

        // Active Transport (-10s / Play-Stop / +10s / Next / Stealth / A-B Loop)
        NvisLyreEngine.currentSong?.let { activeSong ->
            Surface(shape = RoundedCornerShape(10.dp), color = nvisInnerBg(), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            if (NvisLyreEngine.countdownSec > 0) "Starting in ${NvisLyreEngine.countdownSec}s…" else activeSong.name,
                            color = if (NvisLyreEngine.countdownSec > 0) OpenNowPalette.StatusFair else nvisText(),
                            fontWeight = FontWeight.SemiBold, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = { NvisLyreEngine.skipByMs(-10_000.0) }, modifier = Modifier.size(24.dp)) {
                            Icon(Icons.Rounded.FastRewind, null, tint = nvisText(), modifier = Modifier.size(14.dp))
                        }
                        IconButton(onClick = { if (NvisLyreEngine.isPlaying) NvisLyreEngine.stop() else NvisLyreEngine.play(activeSong, cfg) }, modifier = Modifier.size(26.dp)) {
                            Icon(if (NvisLyreEngine.isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow, null, tint = if (NvisLyreEngine.isPlaying) OpenNowPalette.StatusPoor else nvisAccent(), modifier = Modifier.size(16.dp))
                        }
                        IconButton(onClick = { NvisLyreEngine.skipByMs(10_000.0) }, modifier = Modifier.size(24.dp)) {
                            Icon(Icons.Rounded.FastForward, null, tint = nvisText(), modifier = Modifier.size(14.dp))
                        }
                        IconButton(onClick = { NvisLyreEngine.playNext(cfg) }, modifier = Modifier.size(24.dp)) {
                            Icon(Icons.Rounded.SkipNext, null, tint = nvisAccent(), modifier = Modifier.size(16.dp))
                        }
                    }
                    Slider(
                        value = NvisLyreEngine.progress,
                        onValueChange = { NvisLyreEngine.seekTo(it) },
                        colors = SliderDefaults.colors(thumbColor = nvisAccent(), activeTrackColor = nvisAccent(), inactiveTrackColor = nvisBorder()),
                        modifier = Modifier.fillMaxWidth().height(20.dp),
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        NvisChoicePill("A", NvisLyreEngine.loopAMs != null, Modifier.weight(1f)) { NvisLyreEngine.markLoopA() }
                        NvisChoicePill("B", NvisLyreEngine.loopBMs != null, Modifier.weight(1f)) { NvisLyreEngine.markLoopB() }
                        NvisChoicePill(tr("Clear", "Xóa", "清除"), false, Modifier.weight(1f)) { NvisLyreEngine.clearABLoop() }
                        NvisChoicePill(tr("Stealth", "Thu chấm", "隐身"), NvisLyreEngine.stealthMinimized, Modifier.weight(1f)) {
                            NvisLyreEngine.stealthMinimized = !NvisLyreEngine.stealthMinimized
                        }
                    }
                }
            }
        }

        // Song list (Built-in 21-key test song + Local imports + Cloud songs, favorites sorted first!)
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
            onValueChange = onQueryChange,
            placeholder = { Text(tr("Search songs", "Tìm bài hát", "搜索曲目"), fontSize = 11.5.sp) },
            leadingIcon = { Icon(Icons.Rounded.Search, null, modifier = Modifier.size(16.dp)) },
            singleLine = true,
            textStyle = MaterialTheme.typography.bodySmall.copy(color = nvisText()),
            modifier = Modifier.fillMaxWidth(),
        )
        val filtered = NvisLyreEngine.sortedFilteredSongs(lyreQuery, cfg.lyreFavs).take(20)
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            filtered.forEach { song ->
                val isFav = song.id in cfg.lyreFavs
                val densLabel = if (song.notesPerSec > 0.1) String.format(Locale.US, " · %.1f n/s", song.notesPerSec) else ""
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
                                NvisAssistStore.showToast(tr("Launch a game to play", "Vào game để phát đàn", "进入游戏后演奏"))
                            }
                        }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Rounded.PlayArrow, null, tint = nvisAccent(), modifier = Modifier.size(16.dp))
                    Column(Modifier.weight(1f)) {
                        Text(song.name, color = nvisText(), fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${song.bpm} BPM · ${song.tag}$densLabel", color = nvisTextMuted(), fontSize = 9.5.sp)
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

        HorizontalDivider(color = nvisBorder(), thickness = 0.5.dp)
        // Humanizer (6 presets + rubato + chordSpread + slipMode/Rate + handDrift + touchMode + autoFitKey)
        NvisDropdownRow(
            label = tr("Play Style (6)", "Phong cách (6)", "演奏风格 (6)"),
            selectedText = NvisLyreEngine.humanPresets.firstOrNull { it.first == cfg.lyreHumanStyle }?.second ?: "Pro",
            options = NvisLyreEngine.humanPresets,
            onSelect = { style -> NvisLyreEngine.applyHumanStyle(context, style) },
        )
        NvisSliderRow(tr("Rubato", "Ngân nhịp (Rubato)", "自由速度"), cfg.lyreRubato, 0f..1f, "${(cfg.lyreRubato * 100).toInt()}%") { v ->
            NvisAssistStore.update(context) { it.copy(lyreRubato = v) }
        }
        NvisSliderRow(tr("Chord Spread", "Rải hợp âm", "和弦分散"), cfg.lyreChordSpread, 0f..35f, "${cfg.lyreChordSpread.toInt()}ms") { v ->
            NvisAssistStore.update(context) { it.copy(lyreChordSpread = v) }
        }
        NvisDropdownRow(
            label = tr("Slip Mode", "Trượt nốt giả lập", "失误模拟"),
            selectedText = cfg.lyreSlipMode.uppercase(Locale.US),
            options = listOf("off" to "Off", "grace" to "Grace Note", "neighbor" to "Neighbor Key", "drop" to "Drop Note"),
            onSelect = { m -> NvisAssistStore.update(context) { it.copy(lyreSlipMode = m) } },
        )
        if (cfg.lyreSlipMode != "off") {
            NvisSliderRow(tr("Slip Rate", "Tỉ lệ trượt", "失误率"), cfg.lyreSlipRate, 0f..0.25f, "${(cfg.lyreSlipRate * 100).toInt()}%") { v ->
                NvisAssistStore.update(context) { it.copy(lyreSlipRate = v) }
            }
        }
        NvisSwitchRow(tr("Hand Drift", "Độ trôi tay tự nhiên", "手部漂移"), cfg.lyreHandDrift) { on ->
            NvisAssistStore.update(context) { it.copy(lyreHandDrift = on) }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            NvisChoicePill(tr("Pluck", "Gảy nhanh", "拨奏"), cfg.lyreTouchMode == "pluck", Modifier.weight(1f)) {
                NvisAssistStore.update(context) { it.copy(lyreTouchMode = "pluck") }
            }
            NvisChoicePill(tr("Sustain", "Giữ ngân", "延音"), cfg.lyreTouchMode == "sustain", Modifier.weight(1f)) {
                NvisAssistStore.update(context) { it.copy(lyreTouchMode = "sustain") }
            }
        }
        NvisSwitchRow(tr("Auto-Fit Key (fewest sharps)", "Tự dò tông ít dấu thăng", "自动定调"), cfg.lyreAutoFitKey) { on ->
            NvisAssistStore.update(context) { it.copy(lyreAutoFitKey = on) }
        }
        NvisSwitchRow(tr("3s Countdown", "Đếm ngược 3s trước khi phát", "3 秒倒计时"), cfg.lyreCountdown) { on ->
            NvisAssistStore.update(context) { it.copy(lyreCountdown = on) }
        }
        NvisSwitchRow(tr("Floating Mini Bar", "Thanh nhạc nổi", "悬浮音乐条"), cfg.lyreFloatingBar) { on ->
            NvisAssistStore.lyreBarDismissed = false
            NvisAssistStore.update(context) { it.copy(lyreFloatingBar = on) }
        }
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

// MARK: - Sub-Tab 8: Tips / Help (?)

@Composable
private fun NvisTipsTab(
    filterGroup: String,
    onFilterChange: (String) -> Unit,
    query: String,
    onQueryChange: (String) -> Unit,
) {
    fun tr(en: String, vi: String, zh: String = en) = NvisAssistStore.tr(en, vi, zh)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = { Text(tr("Search tips…", "Tìm hướng dẫn…", "搜索帮助…"), fontSize = 11.5.sp) },
            leadingIcon = { Icon(Icons.Rounded.Search, null, modifier = Modifier.size(16.dp)) },
            singleLine = true,
            textStyle = MaterialTheme.typography.bodySmall.copy(color = nvisText()),
            modifier = Modifier.fillMaxWidth(),
        )
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            NvisTipCatalog.groups.forEach { (id, labels) ->
                NvisChoicePill(tr(labels.first, labels.second, labels.third), filterGroup == id) {
                    onFilterChange(id)
                }
            }
        }
        val items = NvisTipCatalog.entries.filter { e ->
            (filterGroup == "all" || e.group == filterGroup) &&
                (query.isBlank() ||
                    NvisTipCatalog.title(e).contains(query, ignoreCase = true) ||
                    NvisTipCatalog.body(e).contains(query, ignoreCase = true))
        }
        items.forEach { tip ->
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = nvisCardBg(),
                border = BorderStroke(0.75.dp, nvisBorder()),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Icon(Icons.Rounded.HelpOutline, null, tint = nvisAccent(), modifier = Modifier.size(14.dp))
                        Text(NvisTipCatalog.title(tip), color = nvisText(), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    Text(NvisTipCatalog.body(tip), color = nvisTextMuted(), fontSize = 11.sp, lineHeight = 15.sp)
                }
            }
        }
    }
}

// MARK: - Macro v3 Editor Card (Includes chainId, delayMs, showLabel, gameProfile, rawEv count)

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
                        val rawInfo = if (macro.rawEv.isNotEmpty()) " · ${macro.rawEv.size}f" else ""
                        Text("${macro.mode.name.uppercase(Locale.US)} · ${macro.steps.size}s$rawInfo · ${macro.interval.toInt()}ms", color = nvisTextMuted(), fontSize = 10.sp)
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
                NvisSwitchRow(tr("Show Button Label", "Hiện chữ trên nút", "显示按钮文字"), macro.showLabel) { on -> mutate { it.copy(showLabel = on) } }
                NvisSliderRow(tr("Start Delay", "Độ trễ khởi đầu", "启动延迟"), macro.delayMs.toFloat(), 0f..5000f, "${macro.delayMs}ms") { v -> mutate { it.copy(delayMs = v.roundToInt()) } }
                NvisSliderRow(tr("Interval", "Chu kỳ", "间隔"), macro.interval.toFloat(), 15f..2500f, "${macro.interval.toInt()}ms") { v -> mutate { it.copy(interval = v.toDouble()) } }
                NvisSliderRow(tr("Speed", "Tốc độ", "速度"), macro.speed.toFloat(), 0.5f..2.5f, String.format(Locale.US, "%.2f×", macro.speed)) { v -> mutate { it.copy(speed = v.toDouble()) } }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(tr("Loops", "Số vòng", "循环"), color = nvisTextMuted(), fontSize = 11.sp, modifier = Modifier.weight(1f))
                    IconButton(onClick = { mutate { it.copy(loops = (it.loops - 1).coerceAtLeast(0)) } }, modifier = Modifier.size(26.dp)) { Icon(Icons.Rounded.Remove, null, tint = nvisText(), modifier = Modifier.size(14.dp)) }
                    Text(if (macro.loops == 0) "∞" else "${macro.loops}", color = nvisText(), fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                    IconButton(onClick = { mutate { it.copy(loops = (it.loops + 1).coerceAtMost(999)) } }, modifier = Modifier.size(26.dp)) { Icon(Icons.Rounded.Add, null, tint = nvisText(), modifier = Modifier.size(14.dp)) }
                }
                NvisSliderRow(tr("Auto-Stop", "Tự dừng", "自动停"), macro.autoStopMin.toFloat(), 0f..180f, if (macro.autoStopMin == 0) tr("Off", "Tắt", "关") else "${macro.autoStopMin}m") { v -> mutate { it.copy(autoStopMin = v.roundToInt()) } }

                // Chain next macro (chainId)
                val chainOptions = listOf("" to tr("None", "Không", "无")) +
                    cfg.macros.filter { it.id != macro.id }.map { it.id to it.name }
                NvisDropdownRow(
                    label = tr("Chain Next Macro", "Nối tiếp Macro", "串联下一个宏"),
                    selectedText = chainOptions.firstOrNull { it.first == macro.chainId }?.second ?: tr("None", "Không", "无"),
                    options = chainOptions,
                    onSelect = { cid -> mutate { it.copy(chainId = cid) } },
                )
                // Game Profile
                NvisDropdownRow(
                    label = tr("Game Profile", "Hồ sơ game", "游戏配置"),
                    selectedText = NvisMacroProfiles.label(macro.gameProfile),
                    options = NvisMacroProfiles.all.map { it.first to NvisMacroProfiles.label(it.first) },
                    onSelect = { pid -> mutate { it.copy(gameProfile = pid) } },
                )
                NvisSliderRow(tr("Button Size", "Cỡ nút", "按钮大小"), macro.btnSizeDp, 36f..76f, "${macro.btnSizeDp.toInt()}dp") { v -> mutate { it.copy(btnSizeDp = v) } }
                NvisSliderRow(tr("Opacity", "Độ mờ", "透明度"), macro.btnOpacity, 0.35f..1f, "${(macro.btnOpacity * 100).toInt()}%") { v -> mutate { it.copy(btnOpacity = v) } }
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
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    val isGlobal = macro.gameScope.isBlank() || macro.gameScope == "global"
                    NvisChoicePill(tr("Global", "Toàn cục", "全局"), isGlobal, Modifier.weight(1f)) { mutate { it.copy(gameScope = "global") } }
                    NvisChoicePill(tr("This Game", "Game này", "当前游戏"), !isGlobal, Modifier.weight(1f)) {
                        mutate { it.copy(gameScope = NvisAssistStore.activeGameKey.ifBlank { "global" }) }
                    }
                }
                NvisDropdownRow(
                    label = tr("Hotkey", "Phím tắt tay cầm", "手柄快捷键"),
                    selectedText = NvisMacroPalette.hotkeys.firstOrNull { it.first == macro.hotkey }?.second ?: macro.hotkey.ifBlank { "None" },
                    options = NvisMacroPalette.hotkeys,
                    onSelect = { hk -> mutate { it.copy(hotkey = hk) } },
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    if (inStream) {
                        Surface(onClick = { NvisMacroEngine.runOnce(macro, cfg.macroHumanCadence) }, shape = RoundedCornerShape(8.dp), color = nvisAccent().copy(alpha = 0.16f), modifier = Modifier.weight(1f)) {
                            Text(tr("Test", "Thử", "试跑"), color = nvisAccent(), fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 7.dp))
                        }
                    }
                    Surface(
                        onClick = {
                            val cm = context.getSystemService(ClipboardManager::class.java)
                            cm?.setPrimaryClip(ClipData.newPlainText(macro.name, NvisMacroPortableCodec.encode(macro)))
                            NvisAssistStore.showToast(tr("Macro JSON copied", "Đã sao chép JSON Macro", "已复制宏 JSON"))
                        },
                        shape = RoundedCornerShape(8.dp), color = nvisInnerBg(), modifier = Modifier.weight(1f),
                    ) {
                        Text("JSON", color = nvisText(), fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 7.dp))
                    }
                    Surface(onClick = { NvisAssistStore.duplicateMacro(context, macro.id) }, shape = RoundedCornerShape(8.dp), color = nvisInnerBg(), modifier = Modifier.weight(1f)) {
                        Text(tr("Dup", "Nhân bản", "复制"), color = nvisText(), fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 7.dp))
                    }
                    Surface(onClick = { NvisAssistStore.deleteMacro(context, macro.id) }, shape = RoundedCornerShape(8.dp), color = OpenNowPalette.ErrorContainer.copy(alpha = 0.75f), modifier = Modifier.weight(1f)) {
                        Text(tr("Del", "Xóa", "删除"), color = OpenNowPalette.OnErrorContainer, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 7.dp))
                    }
                }
            }
        }
    }
}

// MARK: - Reusable Controls (With Optional `?` Tip Icon)

@Composable
private fun NvisDropdownRow(
    label: String,
    selectedText: String,
    options: List<Pair<String, String>>,
    onSelect: (String) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    var focused by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (label.isNotBlank()) {
            Text(label, color = nvisText(), fontSize = 12.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Box {
            Surface(
                onClick = { open = true },
                shape = RoundedCornerShape(8.dp),
                color = nvisInnerBg(),
                border = BorderStroke(if (focused) 2.dp else 0.75.dp, if (focused) nvisAccent() else nvisBorder()),
                modifier = Modifier.onFocusChanged { focused = it.isFocused },
            ) {
                Row(
                    Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(selectedText, color = nvisText(), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.heightIn(max = 20.dp))
                    Icon(Icons.Rounded.ArrowDropDown, null, tint = nvisTextMuted(), modifier = Modifier.size(16.dp))
                }
            }
            DropdownMenu(expanded = open, onDismissRequest = { open = false }, containerColor = nvisCardBg()) {
                options.forEach { (id, text) ->
                    DropdownMenuItem(
                        text = { Text(text, color = nvisText(), fontSize = 12.sp) },
                        onClick = { open = false; onSelect(id) },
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
    tipGroup: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val tipJump = LocalNvisTipJump.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = nvisCardBg(),
        border = BorderStroke(0.75.dp, nvisBorder()),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(11.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(icon, null, tint = nvisAccent(), modifier = Modifier.size(15.dp))
                Text(title, color = nvisText(), fontWeight = FontWeight.SemiBold, fontSize = 12.sp, modifier = Modifier.weight(1f))
                if (tipGroup != null) {
                    Icon(
                        Icons.Rounded.HelpOutline,
                        contentDescription = "Tips",
                        tint = nvisTextMuted(),
                        modifier = Modifier.size(16.dp).clickable { tipJump(tipGroup) },
                    )
                }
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
    var focused by remember { mutableStateOf(false) }
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(9.dp),
        color = nvisCardBg(),
        border = BorderStroke(if (focused) 2.dp else 0.75.dp, if (focused) nvisAccent() else nvisBorder()),
        modifier = modifier.height(34.dp).onFocusChanged { focused = it.isFocused },
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
            Text(label, color = nvisText(), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
    var focused by remember { mutableStateOf(false) }
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = if (selected) nvisAccent().copy(alpha = 0.16f) else nvisInnerBg(),
        border = when {
            focused -> BorderStroke(2.dp, nvisAccent())
            selected -> BorderStroke(1.dp, nvisAccent().copy(alpha = 0.50f))
            else -> null
        },
        modifier = modifier.onFocusChanged { focused = it.isFocused },
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
            Text(
                label,
                color = if (selected) nvisAccent() else nvisText(),
                fontSize = 10.5.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun NvisSwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    var focused by remember { mutableStateOf(false) }
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 34.dp)
            .clip(RoundedCornerShape(8.dp))
            .controllerFocusRing(focused = focused, cornerRadius = 8.dp, color = nvisAccent())
            .onFocusChanged { focused = it.isFocused }
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, color = nvisText(), fontSize = 12.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = nvisOnAccent(), checkedTrackColor = nvisAccent()),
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
    val focusManager = LocalFocusManager.current
    var focused by remember { mutableStateOf(false) }
    val step = ((range.endInclusive - range.start) / 20f).coerceAtLeast(0.01f)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .controllerFocusRing(focused = focused, cornerRadius = 8.dp, color = nvisAccent(), strokeWidth = 1.5.dp)
            .padding(horizontal = 2.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = nvisTextMuted(), fontSize = 11.sp)
            Text(formatted, color = nvisText(), fontSize = 11.sp, fontFamily = FontFamily.Monospace)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(thumbColor = nvisAccent(), activeTrackColor = nvisAccent(), inactiveTrackColor = nvisBorder()),
            modifier = Modifier
                .height(22.dp)
                .onFocusChanged { focused = it.isFocused }
                .onPreviewKeyEvent { ev ->
                    handleSliderDpadInput(ev, value, range.start, range.endInclusive, step, focusManager, onValueChange)
                },
        )
    }
}

@Composable
internal fun NvisControllerLegendRow(
    family: AndroidControllerFamily?,
    inDrawer: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val (tabLbl, okLbl, backLbl) = when (family) {
        AndroidControllerFamily.PlayStation -> Triple("L1/R1", "✕", "○")
        AndroidControllerFamily.Nintendo -> Triple("L/R", "A", "B")
        else -> Triple("LB/RB", "A", "B")
    }
    val tr = { en: String, vi: String, zh: String -> NvisAssistStore.tr(en, vi, zh) }
    val items = if (inDrawer) {
        listOf(
            tabLbl to tr("Tab", "Tab", "切页"),
            "L2/R2" to tr("Sub", "Mục", "子页"),
            okLbl to tr("OK", "Chọn", "确定"),
            "←/→" to tr("Tune", "Chỉnh", "调节"),
            backLbl to tr("Back", "Lùi", "返回"),
        )
    } else {
        listOf(
            tabLbl to tr("Tab", "Tab", "切页"),
            okLbl to tr("Open", "Mở", "打开"),
            "X" to tr("Fav", "Thích", "收藏"),
            "Y" to tr("Play", "Chơi", "启动"),
        )
    }
    Row(
        modifier
            .fillMaxWidth()
            .background(if (inDrawer) Color(0xCC0A0E14) else Color.Transparent)
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items.forEach { (key, desc) ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Surface(
                    shape = RoundedCornerShape(5.dp),
                    color = OpenNowPalette.PanelRowRest,
                    border = BorderStroke(0.6.dp, OpenNowPalette.PanelHairline),
                ) {
                    Text(
                        key,
                        color = OpenNowPalette.AccentDefault,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                    )
                }
                Text(desc, color = OpenNowPalette.TextMuted, fontSize = 10.sp, maxLines = 1)
            }
        }
    }
}

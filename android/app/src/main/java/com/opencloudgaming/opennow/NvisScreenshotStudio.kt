package com.opencloudgaming.opennow

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.opencloudgaming.opennow.ui.theme.OpenNowPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

// MARK: - 2K Screenshot Studio Pipeline (1x/1.5x/2x max 2560px + Unsharp + Filter Bake + PNG/JPEG)

internal data class NvisScreenshotResult(
    val bitmap: Bitmap,
    val savedUri: Uri?,
    val width: Int,
    val height: Int,
    val formatLabel: String,
)

internal object NvisScreenshotStudio {
    private const val MAX_EDGE_PX = 2560

    var busy by mutableStateOf(false)
        private set
    var previewResult by mutableStateOf<NvisScreenshotResult?>(null)
        private set

    fun dismissPreview() {
        val old = previewResult
        previewResult = null
        old?.bitmap?.takeIf { !it.isRecycled }?.recycle()
    }

    suspend fun captureAndProcess(
        context: Context,
        captureRaw: suspend () -> Bitmap,
    ): NvisScreenshotResult? {
        if (busy) return null
        busy = true
        val cfg = NvisAssistStore.config
        val prevClean = NvisAssistStore.captureCleanMode
        val shouldClean = cfg.shotCleanUi
        return try {
            if (shouldClean) {
                NvisAssistStore.captureCleanMode = true
                delay(48L)
            }
            val raw = captureRaw()
            if (shouldClean) NvisAssistStore.captureCleanMode = prevClean

            val processed = withContext(Dispatchers.Default) {
                processBitmap(raw, cfg)
            }
            if (processed !== raw && !raw.isRecycled) raw.recycle()

            val isJpeg = cfg.shotFormat.equals("jpeg", ignoreCase = true)
            val uri = withContext(Dispatchers.IO) {
                saveToMediaStore(context.applicationContext, processed, isJpeg)
            }
            val result = NvisScreenshotResult(
                bitmap = processed,
                savedUri = uri,
                width = processed.width,
                height = processed.height,
                formatLabel = if (isJpeg) "JPEG" else "PNG",
            )
            dismissPreview()
            previewResult = result
            NvisAssistStore.showToast(
                if (uri != null) {
                    NvisAssistStore.tr(
                        "Saved ${result.width}×${result.height} ${result.formatLabel}",
                        "Đã lưu ${result.width}×${result.height} ${result.formatLabel}",
                        "已保存 ${result.width}×${result.height} ${result.formatLabel}",
                    )
                } else {
                    NvisAssistStore.tr("Screenshot ready", "Ảnh chụp sẵn sàng", "截图已就绪")
                },
            )
            if (cfg.shotShare && uri != null) {
                shareUri(context, uri, isJpeg)
            }
            result
        } catch (_: Exception) {
            NvisAssistStore.showToast(
                NvisAssistStore.tr("Screenshot failed", "Chụp ảnh thất bại", "截图失败"),
            )
            null
        } finally {
            if (shouldClean) NvisAssistStore.captureCleanMode = prevClean
            busy = false
        }
    }

    private fun processBitmap(src: Bitmap, cfg: NvisAssistConfig): Bitmap {
        val safeSrc = if (src.config == Bitmap.Config.ARGB_8888) src else src.copy(Bitmap.Config.ARGB_8888, false)
        val scaleReq = cfg.shotScale.coerceIn(1f, 2f)
        val maxDim = max(safeSrc.width, safeSrc.height).toFloat().coerceAtLeast(1f)
        val maxAllowedScale = MAX_EDGE_PX.toFloat() / maxDim
        val effectiveScale = scaleReq.coerceAtMost(maxAllowedScale).coerceAtLeast(0.5f)
        val targetW = (safeSrc.width * effectiveScale).roundToInt().coerceIn(1, MAX_EDGE_PX)
        val targetH = (safeSrc.height * effectiveScale).roundToInt().coerceIn(1, MAX_EDGE_PX)

        val out = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        if (cfg.shotApplyFx && !isNvisColorMatrixNeutral(cfg)) {
            paint.colorFilter = ColorMatrixColorFilter(buildNvisVideoColorMatrix(cfg))
        }
        canvas.drawBitmap(safeSrc, null, android.graphics.Rect(0, 0, targetW, targetH), paint)

        if (cfg.shotApplyFx) {
            val tint = cfg.activeTintColor
            if (tint != null && cfg.fxTintAlpha > 0.005f) {
                val a = (cfg.fxTintAlpha.coerceIn(0f, 0.35f) * 255f).roundToInt()
                val tintColor = (a shl 24) or (tint.toInt() and 0x00FFFFFF)
                canvas.drawColor(tintColor)
            }
            if (cfg.fxVignette > 0.005f) {
                val vAlpha = (cfg.fxVignette.coerceIn(0f, 0.55f) * 255f).roundToInt()
                val vigPaint = Paint().apply {
                    shader = RadialGradient(
                        targetW * 0.5f,
                        targetH * 0.5f,
                        max(targetW, targetH) * 0.65f,
                        intArrayOf(0x00000000, (vAlpha shl 24)),
                        null,
                        Shader.TileMode.CLAMP,
                    )
                }
                canvas.drawRect(0f, 0f, targetW.toFloat(), targetH.toFloat(), vigPaint)
            }
        }

        if (safeSrc !== src && !safeSrc.isRecycled) safeSrc.recycle()

        val sharp = cfg.shotSharpness.coerceIn(0f, 1f)
        return if (sharp > 0.01f) applyUnsharp3x3(out, sharp) else out
    }

    /** Lightweight 3x3 unsharp clarifier with zero RenderScript dependency. */
    private fun applyUnsharp3x3(src: Bitmap, strength: Float): Bitmap {
        val w = src.width
        val h = src.height
        if (w < 3 || h < 3) return src
        val total = w * h
        val pixels = IntArray(total)
        val outPixels = IntArray(total)
        src.getPixels(pixels, 0, w, 0, 0, w, h)
        System.arraycopy(pixels, 0, outPixels, 0, total)
        val amt = strength.coerceIn(0f, 1f) * 1.15f
        for (y in 1 until h - 1) {
            val row = y * w
            val rowUp = row - w
            val rowDn = row + w
            for (x in 1 until w - 1) {
                val idx = row + x
                val c = pixels[idx]
                val u = pixels[rowUp + x]
                val d = pixels[rowDn + x]
                val l = pixels[idx - 1]
                val r = pixels[idx + 1]

                val cr = (c shr 16) and 0xFF
                val cg = (c shr 8) and 0xFF
                val cb = c and 0xFF

                val avgR = (((u shr 16) and 0xFF) + ((d shr 16) and 0xFF) + ((l shr 16) and 0xFF) + ((r shr 16) and 0xFF)) * 0.25f
                val avgG = (((u shr 8) and 0xFF) + ((d shr 8) and 0xFF) + ((l shr 8) and 0xFF) + ((r shr 8) and 0xFF)) * 0.25f
                val avgB = ((u and 0xFF) + (d and 0xFF) + (l and 0xFF) + (r and 0xFF)) * 0.25f

                val nr = (cr + (cr - avgR) * amt).roundToInt().coerceIn(0, 255)
                val ng = (cg + (cg - avgG) * amt).roundToInt().coerceIn(0, 255)
                val nb = (cb + (cb - avgB) * amt).roundToInt().coerceIn(0, 255)
                outPixels[idx] = (0xFF shl 24) or (nr shl 16) or (ng shl 8) or nb
            }
        }
        src.setPixels(outPixels, 0, w, 0, 0, w, h)
        return src
    }

    private fun saveToMediaStore(context: Context, bitmap: Bitmap, isJpeg: Boolean): Uri? {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val ext = if (isJpeg) "jpg" else "png"
        val mime = if (isJpeg) "image/jpeg" else "image/png"
        val name = "NvisNOW_$stamp.$ext"
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, name)
            put(MediaStore.Images.Media.MIME_TYPE, mime)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/NvisNOW")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }
        val uri = runCatching { resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) }.getOrNull()
            ?: return null
        return runCatching {
            resolver.openOutputStream(uri)?.use { out ->
                val format = if (isJpeg) Bitmap.CompressFormat.JPEG else Bitmap.CompressFormat.PNG
                bitmap.compress(format, if (isJpeg) 98 else 100, out)
            } ?: error("Output stream unavailable")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val done = ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }
                resolver.update(uri, done, null, null)
            }
            uri
        }.getOrElse {
            runCatching { resolver.delete(uri, null, null) }
            null
        }
    }

    fun shareUri(context: Context, uri: Uri, isJpeg: Boolean) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = if (isJpeg) "image/jpeg" else "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching {
            context.startActivity(Intent.createChooser(intent, NvisAssistStore.tr("Share Screenshot", "Chia sẻ ảnh chụp", "分享截图")))
        }
    }
}

// MARK: - Floating Draggable Camera Button (Off by default: shotBtn = false)

@Composable
internal fun NvisFloatingCameraButton(
    context: Context,
    onCapture: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cfg = NvisAssistStore.config
    if (!cfg.shotBtn) return
    val density = LocalDensity.current
    val touchSlop = LocalViewConfiguration.current.touchSlop
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val fullW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val fullH = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val sizeDp = 42.dp
        val sizePx = with(density) { sizeDp.roundToPx() }
        val bx = (cfg.shotBtnX / 100f * fullW).roundToInt().coerceIn(8, (fullW - sizePx - 8f).roundToInt().coerceAtLeast(8))
        val by = (cfg.shotBtnY / 100f * fullH).roundToInt().coerceIn(12, (fullH - sizePx - 12f).roundToInt().coerceAtLeast(12))

        Surface(
            shape = CircleShape,
            color = OpenNowPalette.PanelOverVideo,
            border = BorderStroke(1.2.dp, OpenNowPalette.AccentDefault.copy(alpha = 0.65f)),
            modifier = Modifier
                .offset { IntOffset(bx, by) }
                .size(sizeDp)
                .streamTouchPassthrough("nvis-shot-btn")
                .pointerInput(fullW, fullH, touchSlop) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val downPos = down.position
                        var moved = false
                        drag(down.id) { change ->
                            val delta = change.positionChange()
                            if (!moved && (change.position - downPos).getDistance() >= touchSlop) {
                                moved = true
                            }
                            if (moved) {
                                change.consume()
                                NvisAssistStore.update(context) { cur ->
                                    cur.copy(
                                        shotBtnX = (cur.shotBtnX + delta.x / fullW * 100f).coerceIn(1f, 92f),
                                        shotBtnY = (cur.shotBtnY + delta.y / fullH * 100f).coerceIn(4f, 88f),
                                    )
                                }
                            }
                        }
                        if (!moved) onCapture()
                    }
                },
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    Icons.Rounded.CameraAlt,
                    contentDescription = null,
                    tint = if (NvisScreenshotStudio.busy) OpenNowPalette.StatusFair else OpenNowPalette.AccentDefault,
                    modifier = Modifier.size(19.dp),
                )
            }
        }
    }
}

// MARK: - Screenshot Preview & Share Sheet

@Composable
internal fun NvisScreenshotPreviewDialog(
    context: Context,
    result: NvisScreenshotResult,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = OpenNowPalette.PanelOverVideo,
            border = BorderStroke(1.dp, OpenNowPalette.PanelHairline),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Column {
                        Text(
                            NvisAssistStore.tr("2K Screenshot Studio", "Ảnh chụp 2K Studio", "2K 截图工作室"),
                            color = OpenNowPalette.TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            "${result.width}×${result.height} · ${result.formatLabel}",
                            color = OpenNowPalette.AccentDefault,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Rounded.Close, null, tint = OpenNowPalette.TextMuted, modifier = Modifier.size(18.dp))
                    }
                }
                if (!result.bitmap.isRecycled) {
                    Image(
                        bitmap = result.bitmap.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 120.dp, max = 280.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.Black),
                    )
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        border = BorderStroke(1.dp, OpenNowPalette.PanelHairline),
                    ) {
                        Text(NvisAssistStore.tr("Close", "Đóng", "关闭"), color = OpenNowPalette.TextPrimary, fontSize = 12.sp)
                    }
                    if (result.savedUri != null) {
                        Button(
                            onClick = {
                                NvisScreenshotStudio.shareUri(context, result.savedUri, result.formatLabel == "JPEG")
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = OpenNowPalette.AccentDefault,
                                contentColor = OpenNowPalette.OnAccent,
                            ),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.Share, null, modifier = Modifier.size(15.dp))
                            Text(NvisAssistStore.tr("Share", "Chia sẻ", "分享"), fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 5.dp))
                        }
                    }
                }
            }
        }
    }
}

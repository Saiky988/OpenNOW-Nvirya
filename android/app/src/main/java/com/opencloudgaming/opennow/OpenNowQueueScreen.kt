package com.opencloudgaming.opennow

import android.os.SystemClock
import android.view.View
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.HourglassEmpty
import androidx.compose.material3.IconButton
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import kotlinx.coroutines.delay
import com.opencloudgaming.opennow.ui.theme.LocalReduceMotion
import com.opencloudgaming.opennow.ui.theme.OpenNowMotion
import com.opencloudgaming.opennow.ui.theme.OpenNowPalette
import kotlin.math.roundToInt
import kotlin.math.sin

private val QueueObsidian = Color(0xFF080A0D)
private val QueueCardInset = Color(0xFF1C212A)
private val QueueCancelBg = Color(0xFF33181C)
private val QueueCancelInk = Color(0xFFFFB8BF)

@Composable
internal fun QueueLoadingScreen(state: OpenNowUiState, viewModel: OpenNowViewModel) {
    val queueColorScheme = androidx.compose.material3.darkColorScheme(
        primary = OpenNowPalette.AccentDefault,
        onPrimary = OpenNowPalette.OnAccent,
        background = QueueObsidian,
        surface = OpenNowPalette.Panel,
        surfaceVariant = QueueCardInset,
        onBackground = OpenNowPalette.TextPrimary,
        onSurface = OpenNowPalette.TextPrimary,
        onSurfaceVariant = OpenNowPalette.TextMuted,
        outlineVariant = Color.White.copy(alpha = 0.075f),
        outline = Color.White.copy(alpha = 0.16f),
        errorContainer = QueueCancelBg,
        onErrorContainer = QueueCancelInk,
    )
    MaterialTheme(colorScheme = queueColorScheme) {
        QueueScreenLayout(banner = {
            if (canShowQueueBanner(state)) {
                QueueBannerAd(
                    sessionId = state.streamSession?.sessionId.orEmpty(),
                    containerColor = QueueObsidian,
                )
            }
        }) { footerHeight ->
            ExpressiveSection(enabled = !state.settings.experimentalSpaceUi) {
                QueueLoadingContent(state, viewModel, footerHeight)
            }
        }
    }
}

private enum class QueueScreenSlot { Content, Footer }

@Composable
internal fun QueueScreenLayout(
    banner: @Composable () -> Unit,
    content: @Composable (footerHeight: Int) -> Unit,
) {
    SubcomposeLayout(Modifier.fillMaxSize()) { constraints ->
        val footer = subcompose(QueueScreenSlot.Footer) { Box { banner() } }
            .single().measure(constraints.copy(minHeight = 0))
        val footerHeight = footer.height
        val contentHeight = constraints.maxHeight - footerHeight
        val queue = subcompose(QueueScreenSlot.Content) { Box { content(footerHeight) } }
            .single().measure(constraints.copy(minHeight = contentHeight, maxHeight = contentHeight))
        layout(queue.width, constraints.maxHeight) {
            queue.placeRelative(0, 0)
            footer.placeRelative(0, contentHeight)
        }
    }
}

internal fun Alignment.centerAboveQueueFooter(footerHeight: Int): Alignment {
    if (footerHeight == 0) return this
    return Alignment { size, space, layoutDirection ->
        // Center against the full viewport and keep the panel above the footer on short screens.
        val viewport = IntSize(space.width, space.height + footerHeight)
        val center = align(size, viewport, layoutDirection)
        center.copy(y = minOf(center.y, space.height - size.height))
    }
}

@Composable
private fun QueueLoadingContent(state: OpenNowUiState, viewModel: OpenNowViewModel, footerHeight: Int) {
    BackHandler(
        enabled = state.canMinimizeLaunch(),
        onBack = viewModel::minimizeStreamLaunch,
    )
    val session = state.streamSession
    val game = state.streamGame
    val ads = sessionAdItems(session?.adState)
    val ad = ads.firstOrNull { it.adId == state.queueAdActiveId } ?: ads.firstOrNull()
    val mediaUrls = remember(ad?.adMediaFiles, ad?.adUrl, ad?.mediaUrl) { sessionAdMediaUrls(ad) }
    val hasPlayableAd = ad != null && mediaUrls.isNotEmpty()
    val missingRequiredAdMedia = !hasPlayableAd && isSessionAdsRequired(session?.adState)
    LaunchedEffect(session?.sessionId, ad?.adId, missingRequiredAdMedia) {
        if (ad != null && missingRequiredAdMedia) {
            viewModel.reportQueueAd(
                ad.adId, "cancel", watchedTimeInMs = 0L, cancelReason = "error", errorInfo = "Missing ad media URL",
            )
        }
    }
    val queuePosition = activeQueuePosition(state)
    val visibleQueuePosition = rememberStableQueuePosition(state.queueLaunchId, queuePosition)
    val launchStatus = queueLaunchStatus(state, visibleQueuePosition)
    val queueCopy = queueLaunchStatusText(state, visibleQueuePosition)
    val queueWait by viewModel.queueWait.collectAsStateWithLifecycle()
    val waitCopy = if (state.xboxActive) {
        xboxWaitText(state.partner.launch)
    } else if (state.streamStatus == "queue" && queuePosition != null &&
        launchStatus.kind == QueueLaunchStatusKind.QueuePosition && session?.adState?.isQueuePaused != true
    ) {
        queueWaitText(queueWait?.takeIf { it.sessionId == session?.sessionId })
    } else {
        null
    }
    val isSettingUp = launchStatus.kind == QueueLaunchStatusKind.ConnectingStream ||
        launchStatus.kind == QueueLaunchStatusKind.SettingUpRig
    val setupProgress = remember(session?.sessionId) { Animatable(0f) }
    val setupProgressProvider = remember(setupProgress) { { setupProgress.value } }
    val reduceMotion = LocalReduceMotion.current
    LaunchedEffect(isSettingUp, session?.sessionId, reduceMotion) {
        if (isSettingUp && reduceMotion) {
            // Keep setup feedback without running a frame clock alongside decoder startup.
            val start = SystemClock.elapsedRealtime()
            do {
                val elapsed = SystemClock.elapsedRealtime() - start
                setupProgress.snapTo(QUEUE_SETUP_PROGRESS_LIMIT * (elapsed.toFloat() / QUEUE_SETUP_PROGRESS_DURATION_MS).coerceAtMost(1f))
                if (elapsed >= QUEUE_SETUP_PROGRESS_DURATION_MS) break
                delay(250L)
            } while (true)
        } else if (isSettingUp) {
            setupProgress.snapTo(0f)
            setupProgress.animateTo(
                targetValue = QUEUE_SETUP_PROGRESS_LIMIT,
                animationSpec = tween(
                    durationMillis = QUEUE_SETUP_PROGRESS_DURATION_MS,
                    easing = LinearEasing,
                ),
            )
        } else {
            setupProgress.snapTo(0f)
        }
    }
    if (state.settings.experimentalSpaceUi && !hasPlayableAd) {
        val statusAlignment = remember(footerHeight) { Alignment.CenterStart.centerAboveQueueFooter(footerHeight) }
        SpaceLaunchScreen(state, queueCopy,
            queuePosition = launchStatus.queuePosition,
            waitCopy = waitCopy,
            connectingProgress = setupProgressProvider.takeIf { isSettingUp },
            onMinimize = viewModel::minimizeStreamLaunch,
            onCancel = { viewModel.stopStream(StreamStopOrigin.QueueCancel) },
            statusAlignment = statusAlignment)
        return
    }
    val entranceState = remember(game?.id) {
        MutableTransitionState(false).apply { targetState = true }
    }
    val contentAlignment = remember(footerHeight) { Alignment.Center.centerAboveQueueFooter(footerHeight) }

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .then(if (state.settings.experimentalSpaceUi) Modifier.spaceSafeViewport() else Modifier)
            .clipToBounds(),
        contentAlignment = Alignment.Center,
    ) {
        // Strictly Obsidian #080A0D static backdrop — zero GPU blur so TV and decoder startup stay crisp.
        QueueObsidianBackdrop()
        val useLandscapeAdLayout = hasPlayableAd && maxWidth > maxHeight
        val horizontal = maxWidth >= 560.dp && maxWidth > maxHeight

        Box(
            Modifier
                .fillMaxSize()
                .padding(18.dp),
            contentAlignment = contentAlignment,
        ) {
            AnimatedVisibility(
                visibleState = entranceState,
                enter = fadeIn(
                    tween(if (reduceMotion) 0 else OpenNowMotion.DurationFast),
                ) + scaleIn(
                    initialScale = if (reduceMotion) 1f else 0.965f,
                    animationSpec = tween(
                        if (reduceMotion) 0 else OpenNowMotion.DurationStandard,
                        easing = OpenNowMotion.EasingStandard,
                    ),
                ) + slideInVertically(
                    initialOffsetY = { if (reduceMotion) 0 else it / 18 },
                    animationSpec = tween(
                        if (reduceMotion) 0 else OpenNowMotion.DurationStandard,
                        easing = OpenNowMotion.EasingStandard,
                    ),
                ),
            ) {
                if (ad != null && hasPlayableAd) {
                    QueueAdPanel(
                        ad = ad,
                        mediaUrls = mediaUrls,
                        viewModel = viewModel,
                        game = game,
                        queueCopy = queueCopy,
                        queuePosition = launchStatus.queuePosition,
                        waitCopy = waitCopy,
                        connectingProgress = setupProgressProvider.takeIf { isSettingUp },
                        error = state.error,
                        playbackKey = session?.sessionId.orEmpty(),
                        compact = useLandscapeAdLayout,
                        onMinimize = viewModel::minimizeStreamLaunch,
                        onCancel = { viewModel.stopStream(StreamStopOrigin.QueueCancel) },
                        modifier = Modifier
                            .fillMaxWidth(if (useLandscapeAdLayout) 0.72f else 1f)
                            .widthIn(max = if (useLandscapeAdLayout) 900.dp else 620.dp),
                    )
                } else {
                    QueueStatusPanel(
                        game = game,
                        queueCopy = queueCopy,
                        queuePosition = launchStatus.queuePosition,
                        waitCopy = waitCopy,
                        connectingProgress = setupProgressProvider.takeIf { isSettingUp },
                        isSettingUp = isSettingUp,
                        error = state.error,
                        horizontal = horizontal,
                        onMinimize = if (state.canMinimizeLaunch()) viewModel::minimizeStreamLaunch else null,
                        onCancel = { viewModel.stopStream(StreamStopOrigin.QueueCancel) },
                        modifier = Modifier
                            .widthIn(max = if (horizontal) 780.dp else 420.dp)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                    )
                }
            }
        }
    }
}

@Composable
private fun QueueObsidianBackdrop(modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxSize()
            .background(QueueObsidian),
    ) {
        Box(
            Modifier
                .matchParentSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            OpenNowPalette.AccentDefault.copy(alpha = 0.085f),
                            Color.Transparent,
                        ),
                        radius = 900f,
                    ),
                ),
        )
    }
}

@Composable
internal fun AnimatedQueueStatusText(
    queueCopy: String,
    queuePosition: Int?,
    compact: Boolean,
    modifier: Modifier = Modifier,
    style: TextStyle? = null,
    contentColor: Color = TextMuted,
    reduceMotion: Boolean = LocalReduceMotion.current,
) {
    val textStyle = style ?: (if (compact) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.titleMedium)
        .copy(fontWeight = FontWeight.Normal)
    if (queuePosition == null) {
        Text(
            queueCopy,
            modifier = modifier,
            color = if (style == null) queueIdleStatusColor(queueCopy) else contentColor,
            style = textStyle,
            textAlign = TextAlign.Center,
        )
        return
    }

    val parts = remember(queueCopy, queuePosition) { queueStatusParts(queueCopy, queuePosition) }
    var previousQueuePosition by remember { mutableStateOf<Int?>(null) }
    val numberProgress = remember { Animatable(1f) }
    var numberTrigger by remember { mutableStateOf(0) }
    var numberFrom by remember { mutableStateOf(parts.number) }
    var numberTo by remember { mutableStateOf(parts.number) }
    val heat = queueUrgency(queuePosition)
    val hotQueue = queuePosition < 10
    val glow: State<Float>
    val moleculePhase: State<Float>
    val animate = !reduceMotion && androidx.compose.ui.platform.LocalWindowInfo.current.isWindowFocused
    if (!animate || !hotQueue) {
        glow = remember { mutableFloatStateOf(0.72f) }
        moleculePhase = remember { mutableFloatStateOf(0f) }
    } else {
        val transition = rememberInfiniteTransition(label = "queue-status-glow")
        glow = transition.animateFloat(
            initialValue = 0.55f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = if (hotQueue) 520 else 1100, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "queue-status-glow-alpha",
        )
        moleculePhase = transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = (190 - heat * 95).roundToInt().coerceIn(92, 190),
                    easing = LinearEasing,
                ),
            ),
            label = "queue-status-molecule-phase",
        )
    }
    val statusColor by animateColorAsState(
        targetValue = if (hotQueue) queueUrgencyColor(queuePosition) else contentColor,
        animationSpec = tween(durationMillis = if (animate) 240 else 0),
        label = "queue-status-color",
    )

    LaunchedEffect(queuePosition, parts.number) {
        val current = queuePosition
        val previous = previousQueuePosition
        if (previous != null && current < previous) {
            numberFrom = numberTo
            numberTo = parts.number
            numberTrigger += 1
        } else {
            numberFrom = parts.number
            numberTo = parts.number
        }
        previousQueuePosition = current
    }

    LaunchedEffect(numberTrigger, animate) {
        if (!animate) {
            numberProgress.snapTo(1f)
            return@LaunchedEffect
        }
        if (numberTrigger == 0) return@LaunchedEffect
        numberProgress.snapTo(0f)
        numberProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = if (hotQueue) 320 else 420),
        )
    }

    val moleculeCagePx = with(LocalDensity.current) {
        (if (hotQueue) (0.45f + heat * 1.45f).dp else 0.dp).toPx()
    }
    val numberAnimating = numberTrigger > 0 && numberFrom != numberTo
    val numberTravelPx = with(LocalDensity.current) { (if (compact) 18.dp else 22.dp).toPx() }

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            parts.prefix,
            color = contentColor,
            style = textStyle,
            textAlign = TextAlign.Center,
        )
        AnimatedQueueNumber(
            currentNumber = parts.number,
            previousNumber = numberFrom,
            targetNumber = numberTo,
            animating = numberAnimating,
            phaseProvider = { numberProgress.value },
            travelPx = numberTravelPx,
            color = statusColor,
            style = textStyle.copy(
                shadow = Shadow(
                    color = statusColor.copy(alpha = heat * 0.68f),
                    offset = Offset(0f, 0f),
                    blurRadius = 18f + heat * 14f,
                ),
            ),
            glow = glow,
            moleculePhase = moleculePhase,
            moleculeCagePx = moleculeCagePx,
            heat = heat,
        )
        Text(
            parts.suffix,
            color = contentColor,
            style = textStyle,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun AnimatedQueueNumber(
    currentNumber: String,
    previousNumber: String,
    targetNumber: String,
    animating: Boolean,
    phaseProvider: () -> Float,
    travelPx: Float,
    color: Color,
    style: TextStyle,
    glow: State<Float>,
    moleculePhase: State<Float>,
    moleculeCagePx: Float,
    heat: Float,
) {
    val fromNumber = if (animating) previousNumber else currentNumber
    val toNumber = if (animating) targetNumber else currentNumber
    val slotCount = toNumber.length

    Row(
        modifier = Modifier
            .clipToBounds()
            .graphicsLayer {
                val phase = moleculePhase.value
                translationX = if (moleculeCagePx > 0f) {
                    (sin(phase * 31.415928f) * 0.64f + sin(phase * 106.81416f) * 0.36f) * moleculeCagePx
                } else {
                    0f
                }
                translationY = if (moleculeCagePx > 0f) {
                    (sin(phase * 43.982296f) * 0.55f + sin(phase * 81.68141f) * 0.45f) * moleculeCagePx * 0.55f
                } else {
                    0f
                }
                val pulse = 1f + heat * 0.012f * glow.value
                scaleX = pulse
                scaleY = pulse
            },
        // The sentence follows the locale, but digit slots always run left to right.
        horizontalArrangement = Arrangement.Absolute.Left,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(slotCount) { slotIndex ->
            val fromDigit = fromNumber.rightAlignedCharAt(slotIndex, slotCount)
            val toDigit = toNumber.rightAlignedCharAt(slotIndex, slotCount)
            QueueNumberDigitSlot(
                fromDigit = fromDigit,
                toDigit = toDigit,
                digitChanged = animating && fromDigit != toDigit,
                phaseProvider = phaseProvider,
                travelPx = travelPx,
                color = color,
                style = style,
            )
        }
    }
}

@Composable
private fun QueueNumberDigitSlot(
    fromDigit: Char?,
    toDigit: Char?,
    digitChanged: Boolean,
    phaseProvider: () -> Float,
    travelPx: Float,
    color: Color,
    style: TextStyle,
) {
    val from = fromDigit?.toString().orEmpty()
    val to = toDigit?.toString().orEmpty()
    Box(
        modifier = Modifier.clipToBounds(),
        contentAlignment = Alignment.Center,
    ) {
        if (from.isNotEmpty()) {
            Text(
                from,
                modifier = Modifier.graphicsLayer(alpha = 0f),
                color = color,
                style = style,
                textAlign = TextAlign.Center,
            )
        }
        if (to.isNotEmpty() && to != from) {
            Text(
                to,
                modifier = Modifier.graphicsLayer(alpha = 0f),
                color = color,
                style = style,
                textAlign = TextAlign.Center,
            )
        }
        if (digitChanged) {
            if (from.isNotEmpty()) {
                Text(
                    from,
                    modifier = Modifier.graphicsLayer {
                        val phase = phaseProvider()
                        translationY = -travelPx * phase
                        scaleX = 1f - phase * 0.03f
                        scaleY = 1f - phase * 0.03f
                        alpha = 1f - phase
                    },
                    color = color,
                    style = style,
                    textAlign = TextAlign.Center,
                )
            }
            if (to.isNotEmpty()) {
                Text(
                    to,
                    modifier = Modifier.graphicsLayer {
                        val phase = phaseProvider()
                        translationY = travelPx * (1f - phase)
                        scaleX = 0.97f + phase * 0.03f
                        scaleY = 0.97f + phase * 0.03f
                        alpha = phase
                    },
                    color = color,
                    style = style,
                    textAlign = TextAlign.Center,
                )
            }
        } else if (to.isNotEmpty()) {
            Text(
                to,
                color = color,
                style = style,
                textAlign = TextAlign.Center,
            )
        }
    }
}

private fun String.rightAlignedCharAt(slotIndex: Int, slotCount: Int): Char? =
    getOrNull(length - slotCount + slotIndex)

private data class QueueStatusParts(
    val prefix: String,
    val number: String,
    val suffix: String,
)

private fun queueStatusParts(queueCopy: String, queuePosition: Int): QueueStatusParts {
    val number = queuePosition.toString()
    // Android can format %d with Arabic-Indic digits. Keep the original glyphs.
    val index = queueCopy.indexOf(number).takeIf { it >= 0 } ?: queueCopy.indices.firstOrNull { start ->
        number.indices.all { offset ->
            queueCopy.getOrNull(start + offset)?.digitToIntOrNull() == number[offset].digitToInt()
        }
    } ?: -1
    if (index < 0) {
        return QueueStatusParts(prefix = "$queueCopy ", number = number, suffix = "")
    }
    return QueueStatusParts(
        prefix = queueCopy.substring(0, index),
        number = queueCopy.substring(index, index + number.length),
        suffix = queueCopy.substring(index + number.length),
    )
}

private fun queueUrgency(queuePosition: Int?): Float {
    val position = queuePosition ?: return 0f
    if (position >= 10) return 0f
    return ((10 - position).toFloat() / 9f).coerceIn(0f, 1f)
}

private fun activeQueuePosition(state: OpenNowUiState): Int? =
    queueDisplayPosition(state)

@Composable
private fun rememberStableQueuePosition(sessionId: String?, queuePosition: Int?): Int? {
    var stableQueuePosition by remember(sessionId) { mutableStateOf(queuePosition) }
    LaunchedEffect(sessionId, queuePosition) {
        if (queuePosition == stableQueuePosition) return@LaunchedEffect
        if (queuePosition == null || stableQueuePosition == null) {
            stableQueuePosition = queuePosition
            return@LaunchedEffect
        }
        delay(QUEUE_POSITION_VISUAL_SETTLE_MS)
        stableQueuePosition = queuePosition
    }
    return stableQueuePosition
}

@Composable
private fun queueLaunchStatusText(state: OpenNowUiState, queuePosition: Int?): String {
    val status = queueLaunchStatus(state, queuePosition)
    val label = status.labelResource(state.xboxActive)
    return if (status.queuePosition != null) stringResource(label, status.queuePosition) else stringResource(label)
}

@Composable
private fun xboxWaitText(launch: PartnerLaunch?): String? {
    val since = launch?.waitingSinceMs ?: return null
    launch.estimatedWaitSeconds?.let { return stringResource(R.string.xbox_queue_estimate, it) }
    var elapsed by remember(since) { mutableStateOf(0L) }
    LaunchedEffect(since) {
        while (true) {
            elapsed = (SystemClock.elapsedRealtime() - since).coerceAtLeast(0L) / 1000L
            delay(1000L)
        }
    }
    return stringResource(R.string.xbox_queue_elapsed, elapsed / 60, elapsed % 60)
}

@Composable
private fun queueWaitText(update: QueueWaitUpdate?): String? {
    if (update == null) return null
    var expired by remember(update.expiresAtMs) { mutableStateOf(false) }
    LaunchedEffect(update.expiresAtMs) {
        delay((update.expiresAtMs - SystemClock.elapsedRealtime()).coerceAtLeast(0))
        expired = true
    }
    if (expired || SystemClock.elapsedRealtime() >= update.expiresAtMs) return null
    return when (val status = update.status) {
        QueueWaitStatus.Holding -> stringResource(R.string.queue_wait_holding)
        is QueueWaitStatus.Estimate -> when {
            status.lowMinutes > 60 -> stringResource(R.string.queue_wait_over_one_hour)
            status.lowMinutes == 1 && status.highMinutes == 1 -> stringResource(R.string.queue_wait_about_one_minute)
            status.lowMinutes == status.highMinutes -> stringResource(R.string.queue_wait_about_minutes, status.lowMinutes)
            status.highMinutes > 60 -> stringResource(R.string.queue_wait_open_range, status.lowMinutes)
            else -> stringResource(R.string.queue_wait_range, status.lowMinutes, status.highMinutes)
        }
    }
}

@Composable
private fun QueueWaitLabel(copy: String) {
    Text(copy, color = TextMuted, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun QueueProgressIndicator(
    connectingProgress: (() -> Float)?,
    modifier: Modifier = Modifier,
) {
    val trackShape = RoundedCornerShape(999.dp)
    when {
        connectingProgress != null -> {
            // Flat emerald progress bar with zero wavy/infinite GPU shader while WebRTC + decoder start.
            Box(
                modifier
                    .height(5.dp)
                    .clip(trackShape)
                    .background(QueueCardInset),
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(connectingProgress().coerceIn(0f, 1f))
                        .height(5.dp)
                        .clip(trackShape)
                        .background(OpenNowPalette.AccentDefault),
                )
            }
        }
        LocalReduceMotion.current -> {
            Box(
                modifier
                    .height(5.dp)
                    .clip(trackShape)
                    .background(QueueCardInset),
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(0.35f)
                        .height(5.dp)
                        .clip(trackShape)
                        .background(OpenNowPalette.AccentDefault.copy(alpha = 0.72f)),
                )
            }
        }
        else -> LinearProgressIndicator(
            modifier = modifier.height(5.dp).clip(trackShape),
            color = OpenNowPalette.AccentDefault,
            trackColor = QueueCardInset,
        )
    }
}

@Composable
private fun queueIdleStatusColor(queueCopy: String): Color =
    if (queueCopy == stringResource(R.string.queue_starting_session)) OpenNowPalette.AccentDefault else OpenNowPalette.TextMuted

private fun queueUrgencyColor(queuePosition: Int?): Color {
    val heat = queueUrgency(queuePosition)
    if (heat <= 0f) return OpenNowPalette.TextMuted
    val green = (0.57f - 0.49f * heat).coerceIn(0.06f, 0.57f)
    val blue = (0.25f - 0.17f * heat).coerceIn(0.08f, 0.25f)
    return Color(red = 1f, green = green, blue = blue, alpha = 1f)
}

@Composable
private fun QueueStatusPanel(
    game: GameInfo?,
    queueCopy: String,
    queuePosition: Int?,
    waitCopy: String?,
    connectingProgress: (() -> Float)?,
    isSettingUp: Boolean = connectingProgress != null,
    error: String?,
    horizontal: Boolean,
    onMinimize: (() -> Unit)?,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val artworkShape = RoundedCornerShape(16.dp)
    val artwork: @Composable (Modifier) -> Unit = { layout ->
        Box(
            layout
                .aspectRatio(16f / 9f)
                .clip(artworkShape)
                .background(OpenNowPalette.Panel)
                .border(1.dp, Color.White.copy(alpha = 0.08f), artworkShape),
        ) {
            UrlImage(
                gameTvBannerImageUrl(LocalContext.current, game),
                Modifier.fillMaxSize(),
            )
            // Static bottom scrim — zero blur overhead on TV or low-power devices.
            Box(
                Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            0.45f to Color.Transparent,
                            1f to QueueObsidian.copy(alpha = 0.82f),
                        ),
                    ),
            )
        }
    }
    val status: @Composable (Modifier) -> Unit = { layout ->
        Column(
            layout,
            horizontalAlignment = if (horizontal) Alignment.Start else Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.queue_cloud_tag),
                color = OpenNowPalette.AccentDefault,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.6.sp,
                maxLines = 1,
            )
            Text(
                text = game?.title ?: stringResource(R.string.queue_starting_stream),
                color = OpenNowPalette.TextPrimary,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = if (horizontal) TextAlign.Start else TextAlign.Center,
            )
            if (queuePosition != null) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clearAndSetSemantics { contentDescription = queueCopy },
                    shape = RoundedCornerShape(14.dp),
                    color = QueueCardInset,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.075f)),
                ) {
                    Row(
                        Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                stringResource(R.string.queue_title),
                                color = OpenNowPalette.TextPrimary,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                stringResource(R.string.queue_live_position),
                                color = OpenNowPalette.TextMuted,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        AnimatedQueueStatusText(
                            queueCopy = queuePosition.toString(),
                            queuePosition = queuePosition,
                            compact = horizontal,
                            reduceMotion = LocalReduceMotion.current || isSettingUp,
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum",
                            ),
                            contentColor = OpenNowPalette.AccentDefault,
                        )
                    }
                }
            } else {
                Text(
                    queueCopy,
                    color = if (isSettingUp) OpenNowPalette.AccentDefault else OpenNowPalette.TextMuted,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    textAlign = if (horizontal) TextAlign.Start else TextAlign.Center,
                )
            }
            QueueProgressIndicator(connectingProgress, Modifier.fillMaxWidth())
            waitCopy?.let {
                Text(
                    it,
                    color = OpenNowPalette.TextMuted,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontFeatureSettings = "tnum",
                    ),
                    textAlign = if (horizontal) TextAlign.Start else TextAlign.Center,
                )
            }
            Spacer(Modifier.height(2.dp))
            QueueActions(stack = false, onMinimize = onMinimize, onCancel = onCancel)
            error?.let {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = QueueCancelBg.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, OpenNowPalette.StatusPoor.copy(alpha = 0.30f)),
                ) {
                    Text(
                        it,
                        Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        color = QueueCancelInk,
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
    if (horizontal) {
        Row(modifier, horizontalArrangement = Arrangement.spacedBy(24.dp), verticalAlignment = Alignment.CenterVertically) {
            artwork(Modifier.weight(1.05f))
            status(Modifier.weight(1f))
        }
    } else {
        Column(
            modifier,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            artwork(Modifier.fillMaxWidth())
            status(Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun QueueAdPanel(
    ad: SessionAdInfo,
    mediaUrls: List<String>,
    viewModel: OpenNowViewModel,
    game: GameInfo?,
    queueCopy: String,
    queuePosition: Int?,
    waitCopy: String?,
    connectingProgress: (() -> Float)?,
    error: String?,
    playbackKey: String,
    compact: Boolean,
    onMinimize: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(28.dp),
        color = Panel.copy(alpha = 0.95f),
        tonalElevation = 8.dp,
    ) {
        if (compact) {
            Row(
                Modifier.padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                QueueAdPlayback(
                    ad = ad,
                    mediaUrls = mediaUrls,
                    playbackKey = playbackKey,
                    viewModel = viewModel,
                    modifier = Modifier
                        .weight(1.55f)
                        .aspectRatio(16f / 9f),
                )
                Column(
                    Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    QueueAdHeading(game = game, compact = true)
                    QueueStatusAndActions(
                        queueCopy = queueCopy,
                        queuePosition = queuePosition,
                        waitCopy = waitCopy,
                        connectingProgress = connectingProgress,
                        compact = true,
                        stackActions = true,
                        onMinimize = onMinimize,
                        onCancel = onCancel,
                    )
                    error?.let {
                        Text(it, color = Color(0xffff9f9f), textAlign = TextAlign.Center)
                    }
                }
            }
        } else {
            Column(
                Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                QueueAdHeading(game = game, compact = false)
                QueueAdPlayback(
                    ad = ad,
                    mediaUrls = mediaUrls,
                    playbackKey = playbackKey,
                    viewModel = viewModel,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp),
                )
                QueueStatusAndActions(
                    queueCopy = queueCopy,
                    queuePosition = queuePosition,
                    waitCopy = waitCopy,
                    connectingProgress = connectingProgress,
                    compact = false,
                    stackActions = false,
                    onMinimize = onMinimize,
                    onCancel = onCancel,
                )
                error?.let {
                    Text(it, color = Color(0xffff9f9f), textAlign = TextAlign.Center)
                }
            }
        }
    }
}

@Composable
private fun QueueAdPlayback(
    ad: SessionAdInfo,
    mediaUrls: List<String>,
    playbackKey: String,
    viewModel: OpenNowViewModel,
    modifier: Modifier = Modifier,
) {
    QueueAdPlayer(
        adId = ad.adId,
        mediaUrls = mediaUrls,
        playbackKey = playbackKey,
        modifier = modifier,
        onStarted = { viewModel.reportQueueAd(ad.adId, "start") },
        onPaused = { viewModel.reportQueueAd(ad.adId, "pause") },
        onResumed = { viewModel.reportQueueAd(ad.adId, "resume") },
        onFinished = { watchedTimeInMs ->
            viewModel.reportQueueAd(ad.adId, "finish", watchedTimeInMs = watchedTimeInMs)
        },
        onError = { watchedTimeInMs, errorInfo ->
            viewModel.reportQueueAd(
                ad.adId,
                "cancel",
                watchedTimeInMs = watchedTimeInMs,
                cancelReason = "error",
                errorInfo = errorInfo,
            )
        },
    )
}

@Composable
private fun QueueAdHeading(game: GameInfo?, compact: Boolean) {
    Column(Modifier.fillMaxWidth()) {
        Text(
            stringResource(R.string.queue_advertisement),
            color = TextMuted,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
        Text(
            game?.title ?: stringResource(R.string.queue_starting_stream),
            color = TextPrimary,
            style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun QueueStatusAndActions(
    queueCopy: String,
    queuePosition: Int?,
    waitCopy: String?,
    connectingProgress: (() -> Float)?,
    compact: Boolean,
    stackActions: Boolean,
    onMinimize: () -> Unit,
    onCancel: () -> Unit,
) {
    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp),
    ) {
        AnimatedQueueStatusText(
            queueCopy = queueCopy,
            queuePosition = queuePosition,
            compact = compact,
        )
        waitCopy?.let { QueueWaitLabel(it) }
        QueueProgressIndicator(
            connectingProgress = connectingProgress,
            modifier = Modifier.fillMaxWidth(),
        )
        QueueActions(stackActions, onMinimize, onCancel)
    }
}

@Composable
private fun QueueActions(stack: Boolean, onMinimize: (() -> Unit)?, onCancel: () -> Unit) {
    val reduce = LocalReduceMotion.current
    val buttonShape = RoundedCornerShape(12.dp)
    val actions: @Composable (Modifier) -> Unit = { layout ->
        val height = 48.dp
        val padding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
        if (onMinimize != null) {
            val minSource = remember { MutableInteractionSource() }
            val minPressed by minSource.collectIsPressedAsState()
            val minScale by animateFloatAsState(
                targetValue = if (minPressed && !reduce) 0.97f else 1f,
                animationSpec = if (reduce) snap() else spring(dampingRatio = 0.75f, stiffness = 620f),
                label = "queue-minimize-scale",
            )
            FilledTonalButton(
                onClick = onMinimize,
                interactionSource = minSource,
                modifier = layout.heightIn(min = height).graphicsLayer { scaleX = minScale; scaleY = minScale },
                shape = buttonShape,
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = QueueCardInset,
                    contentColor = OpenNowPalette.TextPrimary,
                ),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                contentPadding = padding,
            ) {
                Text(
                    stringResource(R.string.action_minimize),
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        val cancelSource = remember { MutableInteractionSource() }
        val cancelPressed by cancelSource.collectIsPressedAsState()
        val cancelScale by animateFloatAsState(
            targetValue = if (cancelPressed && !reduce) 0.97f else 1f,
            animationSpec = if (reduce) snap() else spring(dampingRatio = 0.75f, stiffness = 620f),
            label = "queue-cancel-scale",
        )
        OutlinedButton(
            onClick = onCancel,
            interactionSource = cancelSource,
            modifier = layout.heightIn(min = height).graphicsLayer { scaleX = cancelScale; scaleY = cancelScale },
            shape = buttonShape,
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = QueueCancelBg,
                contentColor = QueueCancelInk,
            ),
            border = BorderStroke(1.dp, OpenNowPalette.StatusPoor.copy(alpha = 0.35f)),
            contentPadding = padding,
        ) {
            Text(
                stringResource(R.string.action_cancel),
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
    if (stack) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { actions(Modifier.fillMaxWidth()) }
    } else {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            actions(Modifier.weight(1f))
        }
    }
}

@Composable
internal fun SpaceMinimizedQueueControl(
    state: OpenNowUiState,
    compact: Boolean,
    onRestore: () -> Unit,
    onCancel: () -> Unit,
) {
    val position = rememberStableQueuePosition(state.queueLaunchId, activeQueuePosition(state))
    val status = queueLaunchStatusText(state, position)
    val title = state.streamGame?.title ?: stringResource(R.string.queue_starting_stream)
    val showOutline = state.page != AppPage.Settings
    Row(Modifier.testTag("space-queue-rail"), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        SpaceControl("$title, $status", Modifier.widthIn(max = if (compact) 100.dp else 220.dp).testTag("space-queue-restore"),
            showFocusOutline = showOutline, onClick = onRestore) {
            Icon(Icons.Outlined.HourglassEmpty, null, Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
            Text(if (compact) position?.toString() ?: stringResource(R.string.action_view) else status,
                color = SpaceWhite, style = MaterialTheme.typography.labelMedium,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        SpaceControl(stringResource(R.string.action_cancel), Modifier.testTag("space-queue-rail-cancel"),
            showFocusOutline = showOutline, onClick = onCancel) {
            Icon(Icons.Outlined.Close, null, Modifier.size(18.dp))
        }
    }
}

@Composable
internal fun MinimizedQueueDock(
    state: OpenNowUiState,
    onRestore: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val queuePosition = activeQueuePosition(state)
    val visibleQueuePosition = rememberStableQueuePosition(state.queueLaunchId, queuePosition)
    val queueCopy = queueLaunchStatusText(state, visibleQueuePosition)
    Surface(
        modifier = modifier
            .fillMaxWidth(),
        shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp),
        color = Panel.copy(alpha = 0.98f),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Row(
            Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.primary)
            Column(Modifier.weight(1f)) {
                Text(
                    state.streamGame?.title ?: stringResource(R.string.queue_starting_stream),
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                MinimizedQueueStatusText(
                    queueCopy = queueCopy,
                    queuePosition = visibleQueuePosition,
                )
            }
            TextButton(onClick = onRestore) { Text(stringResource(R.string.action_view)) }
            OutlinedButton(onClick = onCancel, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    }
}

@Composable
private fun MinimizedQueueStatusText(
    queueCopy: String,
    queuePosition: Int?,
) {
    if (queuePosition == null) {
        Text(queueCopy, color = queueIdleStatusColor(queueCopy), style = MaterialTheme.typography.bodySmall)
        return
    }
    val parts = queueStatusParts(queueCopy, queuePosition)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(parts.prefix, color = TextMuted, style = MaterialTheme.typography.bodySmall)
        Text(
            parts.number,
            color = queueUrgencyColor(queuePosition),
            style = MaterialTheme.typography.bodySmall,
        )
        Text(parts.suffix, color = TextMuted, style = MaterialTheme.typography.bodySmall)
    }
}

private const val QUEUE_AD_FORCE_PLAY_TIMEOUT_MS = 10_000L
private const val QUEUE_SETUP_PROGRESS_DURATION_MS = 12_000
private const val QUEUE_SETUP_PROGRESS_LIMIT = 0.9f
private const val QUEUE_AD_START_TIMEOUT_MS = 30_000L
private const val QUEUE_AD_SOURCE_TIMEOUT_MS = 10_000L
private const val QUEUE_AD_STUCK_TIMEOUT_MS = 30_000L
private const val QUEUE_AD_PROGRESS_CHECK_INTERVAL_MS = 1_000L

@Composable
private fun QueueAdPlayer(
    adId: String,
    mediaUrls: List<String>,
    playbackKey: String,
    modifier: Modifier = Modifier,
    onStarted: () -> Unit,
    onPaused: () -> Unit,
    onResumed: () -> Unit,
    onFinished: (watchedTimeInMs: Long) -> Unit,
    onError: (watchedTimeInMs: Long, errorInfo: String) -> Unit,
) {
    val context = LocalContext.current
    var muted by remember { mutableStateOf(false) }
    val player = remember(adId, mediaUrls, playbackKey) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(mediaUrls.first()))
            volume = if (muted) 0f else 1f
            playWhenReady = true
        }
    }
    var reportedStart by remember(player) { mutableStateOf(false) }
    var reportedFinish by remember(player) { mutableStateOf(false) }
    var reportedPause by remember(player) { mutableStateOf(false) }
    var playing by remember(player) { mutableStateOf(player.playWhenReady) }
    var controlsVisible by remember(player) { mutableStateOf(false) }
    val loadStartedAtMs = remember(player) { SystemClock.elapsedRealtime() }
    var sourceStartedAtMs by remember(player) { mutableStateOf(loadStartedAtMs) }
    var sourceIndex by remember(player) { mutableStateOf(0) }

    fun tryNextSource(nowMs: Long): Boolean {
        if (reportedStart || nowMs - loadStartedAtMs >= QUEUE_AD_START_TIMEOUT_MS) return false
        val next = mediaUrls.getOrNull(sourceIndex + 1) ?: return false
        sourceIndex++
        sourceStartedAtMs = nowMs
        player.setMediaItem(MediaItem.fromUri(next))
        player.prepare()
        player.play()
        return true
    }

    LaunchedEffect(player) {
        var forcePlayAttempted = false
        var playbackObserved = false
        var lastPositionMs = player.currentPosition.coerceAtLeast(0L)
        var lastProgressAtMs = loadStartedAtMs
        while (!reportedFinish) {
            delay(QUEUE_AD_PROGRESS_CHECK_INTERVAL_MS)
            val nowMs = SystemClock.elapsedRealtime()
            if (!reportedStart) {
                if (nowMs - sourceStartedAtMs >= QUEUE_AD_SOURCE_TIMEOUT_MS && tryNextSource(nowMs)) continue
                if (!forcePlayAttempted && nowMs - loadStartedAtMs >= QUEUE_AD_FORCE_PLAY_TIMEOUT_MS) {
                    forcePlayAttempted = true
                    player.play()
                }
                if (nowMs - loadStartedAtMs >= QUEUE_AD_START_TIMEOUT_MS) {
                    reportedFinish = true
                    onError(player.currentPosition.coerceAtLeast(0L), "Ad play timeout")
                    break
                }
                continue
            }

            if (!playbackObserved) {
                playbackObserved = true
                lastPositionMs = player.currentPosition.coerceAtLeast(0L)
                lastProgressAtMs = nowMs
            }
            if (!player.playWhenReady || player.playbackState == Player.STATE_ENDED) {
                lastPositionMs = player.currentPosition.coerceAtLeast(0L)
                lastProgressAtMs = nowMs
                continue
            }

            val positionMs = player.currentPosition.coerceAtLeast(0L)
            if (positionMs > lastPositionMs) {
                lastPositionMs = positionMs
                lastProgressAtMs = nowMs
            } else if (nowMs - lastProgressAtMs >= QUEUE_AD_STUCK_TIMEOUT_MS) {
                reportedFinish = true
                onError(positionMs, "Ad video is stuck")
                break
            }
        }
    }
    LaunchedEffect(controlsVisible, playing) {
        if (controlsVisible && playing) {
            delay(2400L)
            controlsVisible = false
        }
    }
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                playing = isPlaying
                if (!isPlaying) controlsVisible = true
                if (isPlaying && !reportedStart && !reportedFinish) {
                    reportedStart = true
                    onStarted()
                }
            }

            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                if (!reportedStart || reportedFinish) return
                if (playWhenReady && reportedPause) {
                    reportedPause = false
                    onResumed()
                } else if (!playWhenReady && player.playbackState != Player.STATE_ENDED && !reportedPause) {
                    reportedPause = true
                    onPaused()
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED && !reportedFinish) {
                    reportedFinish = true
                    onFinished(player.currentPosition.coerceAtLeast(0L))
                }
            }

            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                if (!reportedFinish) {
                    if (tryNextSource(SystemClock.elapsedRealtime())) return
                    reportedFinish = true
                    onError(player.currentPosition.coerceAtLeast(0L), "Ad playback failed (${error.errorCodeName})")
                }
            }
        }
        player.addListener(listener)
        player.prepare()
        onDispose {
            player.removeListener(listener)
            player.release()
        }
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable { controlsVisible = true },
    ) {
        AndroidView(
            modifier = Modifier
                .fillMaxSize(),
            factory = { ctx -> PlayerView(ctx).apply { this.player = player; useController = false } },
            update = { it.player = player; it.useController = false },
        )
        AnimatedVisibility(
            visible = controlsVisible || !playing,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            Row(
                modifier = Modifier
                    .padding(bottom = 12.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color.Black.copy(alpha = 0.58f))
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                QueueAdIconButton(
                    label = if (playing) "Pause ad" else "Play ad",
                    icon = if (playing) QueueAdControlIcon.Pause else QueueAdControlIcon.Play,
                    onClick = {
                        controlsVisible = true
                        if (playing) {
                            player.pause()
                            playing = false
                        } else {
                            player.play()
                            playing = true
                        }
                    },
                )
                QueueAdIconButton(
                    label = if (muted) "Unmute ad" else "Mute ad",
                    icon = if (muted) QueueAdControlIcon.Muted else QueueAdControlIcon.Volume,
                    onClick = {
                        controlsVisible = true
                        muted = !muted
                        player.volume = if (muted) 0f else 1f
                    },
                )
            }
        }
    }
}

private enum class QueueAdControlIcon { Play, Pause, Volume, Muted }

@Composable
private fun QueueAdIconButton(label: String, icon: QueueAdControlIcon, onClick: () -> Unit) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(42.dp)
            .semantics { contentDescription = label },
    ) {
        QueueAdControlIconView(icon = icon, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun QueueAdControlIconView(icon: QueueAdControlIcon, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        when (icon) {
            QueueAdControlIcon.Play -> {
                val path = Path().apply {
                    moveTo(w * 0.35f, h * 0.24f)
                    lineTo(w * 0.35f, h * 0.76f)
                    lineTo(w * 0.76f, h * 0.5f)
                    close()
                }
                drawPath(path, Color.White)
            }
            QueueAdControlIcon.Pause -> {
                drawRoundRect(Color.White, Offset(w * 0.28f, h * 0.24f), Size(w * 0.14f, h * 0.52f), CornerRadius(w * 0.04f, w * 0.04f))
                drawRoundRect(Color.White, Offset(w * 0.58f, h * 0.24f), Size(w * 0.14f, h * 0.52f), CornerRadius(w * 0.04f, w * 0.04f))
            }
            QueueAdControlIcon.Volume, QueueAdControlIcon.Muted -> {
                val body = Path().apply {
                    moveTo(w * 0.18f, h * 0.42f)
                    lineTo(w * 0.34f, h * 0.42f)
                    lineTo(w * 0.52f, h * 0.26f)
                    lineTo(w * 0.52f, h * 0.74f)
                    lineTo(w * 0.34f, h * 0.58f)
                    lineTo(w * 0.18f, h * 0.58f)
                    close()
                }
                drawPath(body, Color.White)
                if (icon == QueueAdControlIcon.Volume) {
                    drawLine(Color.White, Offset(w * 0.62f, h * 0.38f), Offset(w * 0.72f, h * 0.5f), strokeWidth = w * 0.08f)
                    drawLine(Color.White, Offset(w * 0.72f, h * 0.5f), Offset(w * 0.62f, h * 0.62f), strokeWidth = w * 0.08f)
                } else {
                    drawLine(Color.White, Offset(w * 0.64f, h * 0.36f), Offset(w * 0.84f, h * 0.64f), strokeWidth = w * 0.08f)
                    drawLine(Color.White, Offset(w * 0.84f, h * 0.36f), Offset(w * 0.64f, h * 0.64f), strokeWidth = w * 0.08f)
                }
            }
        }
    }
}

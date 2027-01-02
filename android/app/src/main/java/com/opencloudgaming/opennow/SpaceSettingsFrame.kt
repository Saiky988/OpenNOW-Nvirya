package com.opencloudgaming.opennow

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import com.opencloudgaming.opennow.ui.theme.LocalReduceMotion
import com.opencloudgaming.opennow.ui.theme.OpenNowMotion
import androidx.compose.ui.input.key.*
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal val LocalSpaceSettingsEntry = staticCompositionLocalOf<FocusRequester?> { null }

internal data class SpaceSettingsSection(
    val id: String,
    val title: String,
    val summary: String,
    val icon: ImageVector,
)

internal data class SpaceSettingsHeaderInfo(
    val accountLabel: String? = null,
    val streamSummary: String? = null,
    val controllerFamily: AndroidControllerFamily? = null,
    val controllerLabel: String? = null,
)

/** Xbox Series / PS5 inspired console settings layout with zero GPU blur overhead. */
@Composable
internal fun SpaceSettingsFrame(
    sections: List<SpaceSettingsSection>,
    selectedId: String,
    onSelect: (String) -> Unit,
    headerInfo: SpaceSettingsHeaderInfo? = null,
    content: @Composable () -> Unit,
) {
    val section = sections.firstOrNull { it.id == selectedId } ?: sections.first()
    val scroll = rememberScrollState()
    val entry = LocalSpaceSettingsEntry.current ?: remember { FocusRequester() }
    val reduceMotion = LocalReduceMotion.current
    val contentById by rememberUpdatedState(content)
    LaunchedEffect(selectedId) { scroll.scrollTo(0) }

    fun cycleSection(delta: Int) {
        if (sections.isEmpty()) return
        val index = sections.indexOfFirst { it.id == section.id }.coerceAtLeast(0)
        onSelect(sections[(index + delta + sections.size) % sections.size].id)
    }

    CompositionLocalProvider(LocalSpaceAnimatedFocusOutline provides false) {
        BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF0E1218),
                            SpaceInk,
                        ),
                    ),
                )
                .onPreviewKeyEvent { event ->
                    when {
                        event.type == KeyEventType.KeyDown && event.key == Key.ButtonL2 -> {
                            cycleSection(-1); true
                        }
                        event.type == KeyEventType.KeyDown && event.key == Key.ButtonR2 -> {
                            cycleSection(1); true
                        }
                        else -> false
                    }
                }
                .testTag("space-settings"),
        ) {
            val wide = maxWidth >= 640.dp
            Column(Modifier.fillMaxSize()) {
                SpaceSettingsTopBar(
                    title = stringResource(R.string.nav_settings),
                    sectionTitle = section.title,
                    headerInfo = headerInfo,
                    wide = wide,
                )
                HorizontalDivider(color = SpaceWhite.copy(alpha = .08f), thickness = 1.dp)

                val rail: @Composable () -> Unit = {
                    if (wide) {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 16.dp, end = 10.dp, top = 16.dp, bottom = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            items(sections, key = { it.id }) { item ->
                                SpaceConsoleCategoryTile(
                                    item = item,
                                    active = item.id == section.id,
                                    onMoveRight = { entry.requestFocus() },
                                    onClick = { onSelect(item.id) },
                                )
                            }
                            item {
                                Spacer(Modifier.height(10.dp))
                                SettingsVersion(Modifier.fillMaxWidth().wrapContentWidth())
                            }
                        }
                    } else {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(sections, key = { it.id }) { item ->
                                SpaceConsoleCategoryChip(
                                    item = item,
                                    active = item.id == section.id,
                                    onMoveDown = { entry.requestFocus() },
                                    onClick = { onSelect(item.id) },
                                )
                            }
                        }
                    }
                }

                val controls: @Composable () -> Unit = {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .padding(
                                start = if (wide) 6.dp else 12.dp,
                                end = if (wide) 18.dp else 12.dp,
                                top = if (wide) 16.dp else 4.dp,
                                bottom = 12.dp,
                            )
                            .clip(RoundedCornerShape(16.dp))
                            .background(SpaceSurface)
                            .border(1.dp, SpaceCardBorder, RoundedCornerShape(16.dp)),
                    ) {
                        AnimatedContent(
                            targetState = section,
                            transitionSpec = {
                                if (reduceMotion) {
                                    fadeIn(snap()) togetherWith fadeOut(snap())
                                } else {
                                    (fadeIn(tween(OpenNowMotion.DurationStandard, easing = OpenNowMotion.EasingStandard)) +
                                        slideInVertically(tween(OpenNowMotion.DurationStandard, easing = OpenNowMotion.EasingStandard)) { it / 28 }) togetherWith
                                        (fadeOut(tween(OpenNowMotion.DurationFast)) +
                                            slideOutVertically(tween(OpenNowMotion.DurationFast)) { -it / 40 })
                                }
                            },
                            label = "space-settings-section",
                        ) { activeSection ->
                            Column(
                                Modifier
                                    .fillMaxSize()
                                    .then(if (activeSection.id == section.id) Modifier.focusRequester(entry) else Modifier)
                                    .focusGroup()
                                    .verticalScroll(scroll)
                                    .padding(horizontal = if (wide) 24.dp else 16.dp, vertical = if (wide) 22.dp else 16.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                ) {
                                    Box(
                                        Modifier
                                            .size(if (wide) 44.dp else 38.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(SpaceAccent.copy(alpha = .14f))
                                            .border(1.dp, SpaceAccent.copy(alpha = .32f), RoundedCornerShape(12.dp)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            activeSection.icon,
                                            contentDescription = null,
                                            tint = SpaceAccent,
                                            modifier = Modifier.size(if (wide) 22.dp else 20.dp),
                                        )
                                    }
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            activeSection.title,
                                            color = SpaceWhite,
                                            style = if (wide) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        if (activeSection.summary.isNotBlank()) {
                                            Text(
                                                activeSection.summary,
                                                color = SpaceMuted,
                                                style = MaterialTheme.typography.bodySmall,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                                HorizontalDivider(color = SpaceCardBorder, thickness = 1.dp)
                                contentById()
                                if (!wide) {
                                    Spacer(Modifier.height(6.dp))
                                    SettingsVersion(Modifier.fillMaxWidth().wrapContentWidth())
                                }
                            }
                        }
                    }
                }

                Box(Modifier.weight(1f).fillMaxWidth()) {
                    if (wide) {
                        Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(Modifier.weight(.30f).fillMaxHeight()) { rail() }
                            Box(Modifier.weight(.70f).fillMaxHeight()) { controls() }
                        }
                    } else {
                        Column(Modifier.fillMaxSize()) {
                            rail()
                            Box(Modifier.weight(1f)) { controls() }
                        }
                    }
                }

                if (wide || headerInfo?.controllerFamily != null) {
                    HorizontalDivider(color = SpaceWhite.copy(alpha = .07f), thickness = 1.dp)
                    SpaceConsoleSettingsLegend(family = headerInfo?.controllerFamily)
                }
            }
        }
    }
}

@Composable
private fun SpaceSettingsTopBar(
    title: String,
    sectionTitle: String,
    headerInfo: SpaceSettingsHeaderInfo?,
    wide: Boolean,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = if (wide) 22.dp else 14.dp, vertical = if (wide) 14.dp else 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                title.uppercase(),
                color = SpaceAccent,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.4.sp,
                maxLines = 1,
            )
            Text(
                sectionTitle,
                color = SpaceWhite,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (wide && headerInfo != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                headerInfo.streamSummary?.takeIf { it.isNotBlank() }?.let { summary ->
                    SpaceStatusPill(text = summary, dotColor = SpaceIce)
                }
                val ctrlConnected = headerInfo.controllerFamily != null
                headerInfo.controllerLabel?.takeIf { it.isNotBlank() }?.let { label ->
                    SpaceStatusPill(
                        text = label,
                        dotColor = if (ctrlConnected) SpaceAccent else SpaceMuted.copy(alpha = .5f),
                    )
                }
                headerInfo.accountLabel?.takeIf { it.isNotBlank() }?.let { account ->
                    SpaceStatusPill(text = account, dotColor = null)
                }
            }
        }
    }
}

@Composable
private fun SpaceStatusPill(
    text: String,
    dotColor: Color?,
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = Color(0xFF152030),
        border = BorderStroke(1.dp, SpaceWhite.copy(alpha = .11f)),
    ) {
        Row(
            Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            if (dotColor != null) {
                Box(Modifier.size(7.dp).clip(CircleShape).background(dotColor))
            }
            Text(
                text,
                color = SpaceWhite.copy(alpha = .92f),
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SpaceConsoleCategoryTile(
    item: SpaceSettingsSection,
    active: Boolean,
    onMoveRight: () -> Boolean,
    onClick: () -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    val source = remember { MutableInteractionSource() }
    val hovered by source.collectIsHoveredAsState()
    val pressed by source.collectIsPressedAsState()
    val reduceMotion = LocalReduceMotion.current
    val focusManager = LocalFocusManager.current
    val shape = RoundedCornerShape(12.dp)
    val highlighted = focused || hovered
    val scale by animateFloatAsState(
        targetValue = when {
            reduceMotion -> 1f
            pressed -> 0.97f
            highlighted -> 1.02f
            else -> 1f
        },
        animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 0.78f, stiffness = 560f),
        label = "space-cat-tile-scale",
    )
    val bg = when {
        highlighted -> SpaceSurfaceElevated
        active -> SpaceSurface
        else -> SpaceSurface.copy(alpha = .55f)
    }
    val borderColor = when {
        focused -> SpaceAccent
        highlighted -> SpaceWhite.copy(alpha = .28f)
        active -> SpaceAccent.copy(alpha = .40f)
        else -> SpaceCardBorder
    }
    Row(
        Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(bg)
            .border(if (focused) 2.dp else 1.dp, borderColor, shape)
            .onFocusChanged { focused = it.isFocused }
            .hoverable(source)
            .onPreviewKeyEvent { event ->
                if (event.key == Key.DirectionRight && event.type == KeyEventType.KeyDown) onMoveRight()
                else handleDpadFocusMove(event, focusManager)
            }
            .clickable(interactionSource = source, indication = null, onClick = onClick)
            .semantics {
                contentDescription = item.title
                selected = active
            }
            .padding(start = 6.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            Modifier
                .width(3.5.dp)
                .height(26.dp)
                .clip(RoundedCornerShape(50))
                .background(if (active || focused) SpaceAccent else Color.Transparent),
        )
        Box(
            Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(
                    if (active || focused) SpaceAccent.copy(alpha = .18f)
                    else SpaceWhite.copy(alpha = .07f),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                item.icon,
                contentDescription = null,
                tint = if (active || focused) SpaceAccent else SpaceMuted,
                modifier = Modifier.size(19.dp),
            )
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                item.title,
                color = if (active || focused) SpaceWhite else SpaceWhite.copy(alpha = .88f),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (active || focused) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (item.summary.isNotBlank()) {
                Text(
                    item.summary,
                    color = if (focused) SpaceWhite.copy(alpha = .74f) else SpaceMuted.copy(alpha = .82f),
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun SpaceConsoleCategoryChip(
    item: SpaceSettingsSection,
    active: Boolean,
    onMoveDown: () -> Boolean,
    onClick: () -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val reduceMotion = LocalReduceMotion.current
    val scale by animateFloatAsState(
        targetValue = when {
            reduceMotion -> 1f
            pressed -> 0.96f
            focused -> 1.03f
            else -> 1f
        },
        animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 0.76f, stiffness = 580f),
        label = "space-cat-chip-scale",
    )
    val shape = RoundedCornerShape(10.dp)
    Row(
        Modifier
            .defaultMinSize(minHeight = 42.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(
                when {
                    focused -> SpaceSurfaceElevated
                    active -> SpaceAccent.copy(alpha = .16f)
                    else -> SpaceSurface
                },
            )
            .border(
                if (focused) 2.dp else 1.dp,
                when {
                    focused -> SpaceAccent
                    active -> SpaceAccent.copy(alpha = .50f)
                    else -> SpaceCardBorder
                },
                shape,
            )
            .onFocusChanged { focused = it.isFocused }
            .hoverable(source)
            .onPreviewKeyEvent { event ->
                if (event.key == Key.DirectionDown && event.type == KeyEventType.KeyDown) onMoveDown()
                else false
            }
            .clickable(interactionSource = source, indication = null, onClick = onClick)
            .semantics {
                contentDescription = item.title
                selected = active
            }
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Icon(
            item.icon,
            contentDescription = null,
            tint = if (active || focused) SpaceAccent else SpaceMuted,
            modifier = Modifier.size(16.dp),
        )
        Text(
            item.title,
            color = if (active || focused) SpaceWhite else SpaceMuted,
            fontSize = 12.5.sp,
            fontWeight = if (active || focused) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
        )
    }
}

@Composable
private fun SpaceConsoleSettingsLegend(family: AndroidControllerFamily?) {
    val (tabLbl, sectionLbl, okLbl, backLbl) = when (family) {
        AndroidControllerFamily.PlayStation -> listOf("L1/R1", "L2/R2", "✕", "○")
        AndroidControllerFamily.Nintendo -> listOf("L/R", "ZL/ZR", "A", "B")
        else -> listOf("LB/RB", "LT/RT", "A", "B")
    }
    val tr = { en: String, vi: String, zh: String -> NvisAssistStore.tr(en, vi, zh) }
    val hints = listOf(
        tabLbl to tr("Tab", "Tab", "切页"),
        sectionLbl to tr("Section", "Mục", "分类"),
        okLbl to tr("Select", "Chọn", "确定"),
        "←/→" to tr("Pane", "Khung", "切换"),
        backLbl to tr("Back", "Lùi", "返回"),
    )
    Row(
        Modifier
            .fillMaxWidth()
            .background(Color(0xFF0A1019))
            .padding(horizontal = 18.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.End),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        hints.forEach { (key, label) ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Surface(
                    shape = RoundedCornerShape(5.dp),
                    color = Color(0xFF182436),
                    border = BorderStroke(0.8.dp, SpaceWhite.copy(alpha = .18f)),
                ) {
                    Text(
                        key,
                        color = SpaceAccent,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
                Text(label, color = SpaceMuted, fontSize = 11.sp, maxLines = 1)
            }
        }
    }
}

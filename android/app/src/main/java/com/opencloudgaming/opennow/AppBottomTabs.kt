package com.opencloudgaming.opennow

import android.os.Build
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.opencloudgaming.opennow.ui.theme.LocalReduceMotion
import com.opencloudgaming.opennow.ui.theme.OpenNowMotion
import com.opencloudgaming.opennow.ui.theme.OpenNowPalette
import com.opencloudgaming.opennow.ui.theme.isOpenNowDarkSurface
import kotlin.math.roundToInt

private enum class MainTab(val label: Int) {
    Home(R.string.nav_home_ios),
    Browse(R.string.nav_browse),
    Library(R.string.nav_library),
    Settings(R.string.nav_settings),
}

@Composable
internal fun AppBottomTabs(
    page: AppPage,
    browseActive: Boolean,
    hasMessage: Boolean,
    onBrowse: () -> Unit,
    onSearch: () -> Unit,
    onNavigate: (AppPage) -> Unit,
    backdrop: TabBackdrop? = null,
) {
    if (LocalInterfaceStyle.current != InterfaceStyle.Default) {
        FloatingBottomTabs(page, browseActive, hasMessage, onBrowse, onSearch, onNavigate, backdrop)
        return
    }
    val colors = MaterialTheme.colorScheme
    val haptics = LocalOpenNowHaptics.current
    val dark = isOpenNowDarkSurface()
    val reduce = LocalReduceMotion.current
    val activeTab = when {
        page == AppPage.Home && !browseActive -> MainTab.Home
        page == AppPage.Home && browseActive -> MainTab.Browse
        page == AppPage.Library -> MainTab.Library
        page == AppPage.Settings -> MainTab.Settings
        else -> MainTab.Home
    }
    val indicatorPos by animateFloatAsState(
        targetValue = activeTab.ordinal.toFloat(),
        animationSpec = if (reduce) snap() else spring(dampingRatio = 0.82f, stiffness = 540f),
        label = "bottom-tab-indicator",
    )
    Column(
        Modifier
            .fillMaxWidth()
            .background(if (dark) OpenNowPalette.Panel else OpenNowPalette.LightPanel),
    ) {
        HorizontalDivider(
            thickness = 0.5.dp,
            color = if (dark) OpenNowPalette.PanelHairline else OpenNowPalette.LightHairline,
        )
        Box(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .height(60.dp),
        ) {
            BoxWithConstraints(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp)
                    .matchParentSize(),
            ) {
                val count = MainTab.entries.size
                val slotWidthPx = constraints.maxWidth.toFloat() / count
                Box(
                    Modifier
                        .width(maxWidth / count)
                        .fillMaxHeight()
                        .padding(horizontal = 6.dp)
                        .offset { IntOffset((slotWidthPx * indicatorPos).roundToInt(), 0) }
                        .background(
                            color = colors.primary.copy(alpha = if (dark) 0.14f else 0.10f),
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
                        ),
                )
            }
            Row(
                Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp)
                    .selectableGroup(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MainTab.entries.forEach { tab ->
                    val selected = tab == activeTab
                    val tint by animateColorAsState(
                        targetValue = if (selected) colors.primary else colors.onSurfaceVariant,
                        animationSpec = if (reduce) snap() else tween(OpenNowMotion.DurationFast),
                        label = "bottom-tab-tint",
                    )
                    var tabFocused by remember { mutableStateOf(false) }
                    val source = remember { MutableInteractionSource() }
                    val pressed by source.collectIsPressedAsState()
                    val pressScale by animateFloatAsState(
                        targetValue = if (pressed && !reduce) 0.94f else if (tabFocused && !reduce) 1.03f else 1f,
                        animationSpec = if (reduce) snap() else spring(dampingRatio = 0.72f, stiffness = 620f),
                        label = "bottom-tab-scale",
                    )
                    Column(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(horizontal = 2.dp, vertical = 4.dp)
                            .graphicsLayer {
                                scaleX = pressScale
                                scaleY = pressScale
                            }
                            .controllerFocusRing(focused = tabFocused, cornerRadius = 14.dp, color = colors.primary)
                            .onFocusChanged { tabFocused = it.isFocused }
                            .selectable(
                                selected = selected,
                                interactionSource = source,
                                indication = null,
                                role = Role.Tab,
                            ) {
                                haptics?.play(HapticCue.Activate)
                                when (tab) {
                                    MainTab.Home -> onNavigate(AppPage.Home)
                                    MainTab.Browse -> onBrowse()
                                    MainTab.Library -> onNavigate(AppPage.Library)
                                    MainTab.Settings -> onNavigate(AppPage.Settings)
                                }
                            },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            when (tab) {
                                MainTab.Home -> Icon(
                                    if (selected) Icons.Rounded.Home else Icons.Outlined.Home,
                                    contentDescription = null,
                                    tint = tint,
                                    modifier = Modifier.size(22.dp),
                                )
                                MainTab.Browse -> Icon(
                                    if (selected) Icons.Rounded.GridView else Icons.Outlined.GridView,
                                    contentDescription = null,
                                    tint = tint,
                                    modifier = Modifier.size(21.dp),
                                )
                                MainTab.Library -> Icon(
                                    painterResource(R.drawable.ic_tab_library),
                                    contentDescription = null,
                                    tint = tint,
                                    modifier = Modifier.size(20.dp),
                                )
                                MainTab.Settings -> Icon(
                                    painterResource(R.drawable.ic_tab_settings),
                                    contentDescription = null,
                                    tint = tint,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            if (tab == MainTab.Settings && hasMessage) {
                                NavigationNotificationDot(
                                    Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = 5.dp, y = (-2).dp),
                                )
                            }
                        }
                        Text(
                            stringResource(tab.label),
                            color = tint,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FloatingBottomTabs(
    page: AppPage,
    browseActive: Boolean,
    hasMessage: Boolean,
    onBrowse: () -> Unit,
    onSearch: () -> Unit,
    onNavigate: (AppPage) -> Unit,
    backdrop: TabBackdrop?,
) {
    val haptics = LocalOpenNowHaptics.current
    val glass = glassEnabled
    Box(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center) {
        Row(Modifier.widthIn(max = 520.dp).fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f).navigationCapsule(backdrop).padding(if (glass) 5.dp else 8.dp)) {
                val select: (MainTab) -> Unit = { tab ->
                    haptics?.play(HapticCue.Activate)
                    when (tab) {
                        MainTab.Home -> onNavigate(AppPage.Home)
                        MainTab.Browse -> onBrowse()
                        MainTab.Library -> onNavigate(AppPage.Library)
                        MainTab.Settings -> onNavigate(AppPage.Settings)
                    }
                }
                if (glass) GlassTabs(page, browseActive, hasMessage, select)
                else MaterialTabs(page, browseActive, hasMessage, select)
            }
            Box(Modifier.size(64.dp).navigationCapsule(backdrop).tabFocus().clickable(role = Role.Button) {
                haptics?.play(HapticCue.Activate)
                onSearch()
            }, contentAlignment = Alignment.Center) {
                Icon(painterResource(R.drawable.ic_search), stringResource(R.string.nav_search),
                    Modifier.size(28.dp), tint = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

@Composable
private fun MaterialTabs(page: AppPage, browseActive: Boolean, hasMessage: Boolean, onSelect: (MainTab) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val accent = colors.primary
    val selectedFill = accent.copy(alpha = 0.14f)
    val selectedInk = accent
    val reduce = LocalReduceMotion.current
    Row(Modifier.fillMaxWidth().selectableGroup().height(IntrinsicSize.Min),
        verticalAlignment = Alignment.CenterVertically) {
        MainTab.entries.forEach { tab ->
            val selected = when (tab) {
                MainTab.Home -> page == AppPage.Home && !browseActive
                MainTab.Browse -> page == AppPage.Home && browseActive
                MainTab.Library -> page == AppPage.Library
                MainTab.Settings -> page == AppPage.Settings
            }
            val ink by animateColorAsState(
                if (selected) selectedInk else colors.onSurfaceVariant,
                animationSpec = if (reduce) snap() else tween(OpenNowMotion.DurationFast),
                label = "material-tab-ink",
            )
            val source = remember { MutableInteractionSource() }
            val pressed by source.collectIsPressedAsState()
            val scale by animateFloatAsState(
                if (pressed && !reduce) 0.95f else 1f,
                animationSpec = if (reduce) snap() else spring(dampingRatio = 0.72f, stiffness = 620f),
                label = "material-tab-scale",
            )
            Box(Modifier.weight(1f).fillMaxHeight().heightIn(min = 48.dp)
                .graphicsLayer { scaleX = scale; scaleY = scale }
                .tabFocus()
                .background(if (selected) selectedFill else Color.Transparent)
                .selectable(selected, interactionSource = source, indication = null, role = Role.Tab) { onSelect(tab) },
                contentAlignment = Alignment.Center) {
                Column(Modifier.padding(horizontal = 4.dp, vertical = 5.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    when (tab) {
                        MainTab.Home -> Icon(if (selected) Icons.Rounded.Home else Icons.Outlined.Home, null, Modifier.size(20.dp), tint = ink)
                        MainTab.Browse -> Icon(if (selected) Icons.Rounded.GridView else Icons.Outlined.GridView, null, Modifier.size(19.dp), tint = ink)
                        MainTab.Library -> Icon(painterResource(R.drawable.ic_tab_library), null, Modifier.size(19.dp), tint = ink)
                        MainTab.Settings -> Icon(painterResource(R.drawable.ic_tab_settings), null, Modifier.size(19.dp), tint = ink)
                    }
                    Text(stringResource(tab.label), color = ink, style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (tab == MainTab.Settings && hasMessage) {
                    NavigationNotificationDot(Modifier.align(Alignment.TopEnd).padding(top = 6.dp, end = 11.dp))
                }
            }
        }
    }
}

@Composable
private fun BoxScope.GlassTabs(page: AppPage, browseActive: Boolean, hasMessage: Boolean, onSelect: (MainTab) -> Unit) {
    val activeTab = when {
        page == AppPage.Home && !browseActive -> MainTab.Home
        page == AppPage.Home && browseActive -> MainTab.Browse
        page == AppPage.Library -> MainTab.Library
        page == AppPage.Settings -> MainTab.Settings
        else -> null
    }
    val active = activeTab?.ordinal ?: -1
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val select by rememberUpdatedState(onSelect)
    val haptics = LocalOpenNowHaptics.current
    val drag = remember(active) { mutableFloatStateOf(-1f) }
    val preview by remember(drag) { derivedStateOf { drag.floatValue.roundToInt() } }
    val dragging = preview >= 0
    val reduce = LocalReduceMotion.current
    val lift = animateFloatAsState(
        if (dragging) 1f else 0f,
        animationSpec = if (reduce) snap() else spring(stiffness = 640f),
        label = "glass-tab-lift",
    )
    val position = animateFloatAsState(
        if (dragging) preview.toFloat() else active.coerceAtLeast(0).toFloat(),
        animationSpec = if (LocalReduceMotion.current) snap() else spring(dampingRatio = .83f, stiffness = 520f),
        label = "glass-tab-position",
    )
    val tint = MaterialTheme.colorScheme.primary
    if (active >= 0) {
        BoxWithConstraints(Modifier.matchParentSize()) {
            val tabWidth = constraints.maxWidth.toFloat() / MainTab.entries.size
            Box(Modifier.fillMaxHeight().fillMaxWidth(1f / MainTab.entries.size)
                .offset {
                    val index = drag.floatValue.takeIf { it >= 0f } ?: position.value
                    IntOffset((tabWidth * index).roundToInt(), 0)
                }
                .graphicsLayer {
                    scaleX = 1f + .07f * lift.value
                    scaleY = 1f + .12f * lift.value
                }
                .background(Color.Black.copy(alpha = .40f), CircleShape)
                .then(if (dragging) Modifier.background(Color.White.copy(alpha = .16f), CircleShape)
                    .border(1.dp, Color.White.copy(alpha = .3f), CircleShape) else Modifier))
        }
    }
    Row(Modifier.fillMaxWidth().selectableGroup().height(IntrinsicSize.Min)
        .pointerInput(active, rtl) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                val hold = awaitLongPressOrCancellation(down.id) ?: return@awaitEachGesture
                val count = MainTab.entries.size
                fun track(x: Float) {
                    val logicalX = if (rtl) size.width - x else x
                    val index = (logicalX * count / size.width - .5f).coerceIn(0f, count - 1f)
                    if (index.roundToInt() != drag.floatValue.roundToInt()) haptics?.play(HapticCue.FocusMove)
                    drag.floatValue = index
                }
                track(hold.position.x)
                try {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.singleOrNull() ?: break
                        if (change.id != hold.id || change.isConsumed) break
                        change.consume()
                        if (change.position.y !in -size.height.toFloat()..size.height * 2f) break
                        track(change.position.x)
                        if (!change.pressed) {
                            val target = MainTab.entries[drag.floatValue.roundToInt()]
                            if (target != activeTab) select(target)
                            break
                        }
                    }
                } finally {
                    drag.floatValue = -1f
                }
            }
        }) {
        MainTab.entries.forEach { tab ->
            val selected = tab == activeTab
            val highlighted = if (dragging) preview == tab.ordinal else selected
            val ink = if (highlighted) tint else MaterialTheme.colorScheme.onSurfaceVariant
            Column(
                Modifier.weight(1f).fillMaxHeight().heightIn(min = 54.dp)
                    .tabFocus()
                    .selectable(selected, role = Role.Tab) {
                        onSelect(tab)
                    }.padding(vertical = 5.dp, horizontal = 3.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(1.dp, Alignment.CenterVertically),
            ) {
                Box {
                    when (tab) {
                        MainTab.Home -> Icon(if (highlighted) Icons.Rounded.Home else Icons.Outlined.Home, null, Modifier.size(23.dp), tint = ink)
                        MainTab.Browse -> Icon(if (highlighted) Icons.Rounded.GridView else Icons.Outlined.GridView, null, Modifier.size(22.dp), tint = ink)
                        MainTab.Library -> Icon(painterResource(R.drawable.ic_tab_library), null, Modifier.size(22.dp), tint = ink)
                        MainTab.Settings -> Icon(painterResource(R.drawable.ic_tab_settings), null, Modifier.size(22.dp), tint = ink)
                    }
                    if (tab == MainTab.Settings && hasMessage) {
                        NavigationNotificationDot(Modifier.align(Alignment.TopEnd).offset(x = 4.dp))
                    }
                }
                Text(stringResource(tab.label), color = ink, style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/** The field replaces the tab strip so Scaffold reserves the IME and field height together. */
@Composable
internal fun GlassSearchBar(
    target: SearchTarget,
    query: String,
    searching: Boolean,
    onQueryChange: (String) -> Unit,
    onClose: () -> Unit,
) {
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val reduce = LocalReduceMotion.current
    val expansion = remember { Animatable(if (reduce) 1f else 0f) }
    val dismiss = {
        keyboard?.hide()
        onClose()
    }
    BackHandler(onBack = dismiss)
    // On modern edge-to-edge windows the IME inset moves the bar. Suppress Android's
    // simultaneous focus pan while it animates, then restore the host's original mode.
    val window = LocalActivity.current?.window
    if (window != null && Build.VERSION.SDK_INT >= 30) {
        DisposableEffect(window) {
            val original = window.attributes.softInputMode
            val flags = original and WindowManager.LayoutParams.SOFT_INPUT_MASK_ADJUST.inv()
            window.setSoftInputMode(flags or WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING)
            onDispose { window.setSoftInputMode(original) }
        }
    }
    Box(Modifier.fillMaxWidth().navigationBarsPadding().imePadding()
        .padding(horizontal = 14.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
        BoxWithConstraints(Modifier.widthIn(max = 520.dp).fillMaxWidth().clip(CircleShape)) {
            LaunchedEffect(target) {
                focus.requestFocus()
                keyboard?.show()
                if (!reduce) expansion.animateTo(1f, tween(230))
            }
            val width = constraints.maxWidth
            Row(Modifier.fillMaxWidth().offset {
                IntOffset(((width - 64.dp.roundToPx()) * (1f - expansion.value)).roundToInt(), 0)
            }, horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                NativeSearchField(
                    query = query,
                    onQueryChange = onQueryChange,
                    placeholder = stringResource(when (target) {
                        SearchTarget.Store -> R.string.search_games
                        SearchTarget.Library -> R.string.nav_library
                        SearchTarget.Settings -> R.string.search_settings
                    }),
                    searching = searching,
                    modifier = Modifier.weight(1f).navigationCapsule(null),
                    focusRequester = focus,
                    embedded = true,
                )
                IconButton(onClick = dismiss, modifier = Modifier.size(56.dp).navigationCapsule(null)) {
                    Icon(painterResource(R.drawable.ic_clear), stringResource(R.string.action_close), tint = if (glassEnabled) Color.White else MaterialTheme.colorScheme.onSurface)
                }
            }
        }
    }
}

@Composable
private fun Modifier.tabFocus(): Modifier {
    var focused by remember { mutableStateOf(false) }
    val ring = if (glassEnabled) Color.White else MaterialTheme.colorScheme.primary
    return onFocusChanged { focused = it.isFocused }
        .then(if (focused) Modifier.border(2.dp, ring, CircleShape) else Modifier)
        .clip(CircleShape)
}

@Composable
internal fun Modifier.navigationCapsule(backdrop: TabBackdrop?): Modifier {
    if (!glassEnabled) return clip(CircleShape).background(MaterialTheme.colorScheme.surface)
        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
    val base = if (LocalLightweightUi.current) this else shadow(9.dp, CircleShape, clip = false)
    return base.glassSurface(CircleShape, backdrop, prominent = true)
}

/** Shared tint for navigation and catalog controls. Only stationary controls sample artwork. */
@Composable
internal fun Modifier.glassSurface(
    shape: Shape,
    backdrop: TabBackdrop? = null,
    prominent: Boolean = false,
): Modifier {
    if (!glassEnabled) return this
    val light = LocalLightweightUi.current
    val fill = remember(light) {
        Brush.verticalGradient(listOf(
            if (light) Color(0xeb303032) else Color(0xb8323234),
            if (light) Color(0xec202022) else Color(0xc01e1e20),
        ))
    }
    return glassEdge(shape, prominent = prominent)
        .magnifyBackdrop(backdrop)
        .background(fill)
}

// Reuse a wallpaper or hero image display list, never a scrolling list or the video surface.
internal class TabBackdrop(val layer: GraphicsLayer) {
    var origin by mutableStateOf(Offset.Zero)
}

@Composable
internal fun rememberTabBackdrop(visible: Boolean): TabBackdrop? {
    if (!visible || !glassEnabled || LocalLightweightUi.current || LocalReduceMotion.current || android.os.Build.VERSION.SDK_INT < 31) return null
    val layer = rememberGraphicsLayer()
    return remember(layer) { TabBackdrop(layer) }
}

internal fun Modifier.tabBackdropSource(backdrop: TabBackdrop?): Modifier {
    if (backdrop == null) return this
    return onGloballyPositioned { backdrop.origin = it.positionInRoot() }.drawWithContent {
        backdrop.layer.record { this@drawWithContent.drawContent() }
        drawLayer(backdrop.layer)
    }
}

@Composable
private fun Modifier.magnifyBackdrop(backdrop: TabBackdrop?): Modifier {
    if (backdrop == null) return this
    var origin by remember { mutableStateOf(Offset.Zero) }
    return onGloballyPositioned { origin = it.positionInRoot() }.drawBehind {
        val offset = backdrop.origin - origin
        scale(1.12f, 1.32f, center) {
            translate(offset.x, offset.y) { drawLayer(backdrop.layer) }
        }
    }
}

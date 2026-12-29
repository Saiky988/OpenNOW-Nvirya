package com.opencloudgaming.opennow

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.text.font.FontWeight
import com.opencloudgaming.opennow.ui.controls.ControlRowStyle
import com.opencloudgaming.opennow.ui.controls.ControlSectionStyle
import com.opencloudgaming.opennow.ui.controls.LocalControlRowStyle
import com.opencloudgaming.opennow.ui.controls.LocalControlSectionStyle
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.opencloudgaming.opennow.ui.theme.LocalReduceMotion

internal val LocalSpaceUiPresentation = staticCompositionLocalOf { false }

/** Classify the device/window independently of landscape width for details and portrait layouts. */
internal fun shouldUseSpacePortraitArtwork(tvProfile: Boolean, smallestScreenWidthDp: Int): Boolean =
    tvProfile || smallestScreenWidthDp >= 600

/** A single visual system across discovery, game hubs, settings, and session launch. */
@Composable
internal fun SpaceUiTheme(enabled: Boolean = true,
    physicalControllerConnected: Boolean = LocalSpaceControllerConnected.current, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (!enabled) MaterialTheme.colorScheme else MaterialTheme.colorScheme.copy(
            primary = SpaceAccent, onPrimary = Color(0xFF051A0D), primaryContainer = Color(0xFF153425),
            onPrimaryContainer = SpaceWhite, background = SpaceInk, onBackground = SpaceWhite,
            surface = SpaceSurface, onSurface = SpaceWhite,
            surfaceVariant = Color(0xFF1B283A), onSurfaceVariant = SpaceMuted,
            secondary = SpaceIce, onSecondary = SpaceInk,
            secondaryContainer = Color(0xFF203044), onSecondaryContainer = SpaceWhite,
            tertiary = SpaceIce, onTertiary = SpaceInk,
            tertiaryContainer = Color(0xFF1C2B3D), onTertiaryContainer = SpaceWhite,
            surfaceTint = SpaceAccent, surfaceDim = SpaceInk, surfaceBright = Color(0xFF243449),
            surfaceContainerLowest = SpaceInk, surfaceContainerLow = Color(0xFF0C131E),
            surfaceContainer = SpaceSurface, surfaceContainerHigh = SpaceSurfaceElevated,
            surfaceContainerHighest = Color(0xFF1E2C40),
            outline = SpaceWhite.copy(alpha = .24f), outlineVariant = SpaceWhite.copy(alpha = .10f),
            inverseSurface = SpaceWhite, inverseOnSurface = SpaceInk, inversePrimary = Color(0xFF13883F),
        ),
        shapes = if (!enabled) MaterialTheme.shapes else MaterialTheme.shapes.copy(
            extraSmall = RoundedCornerShape(6.dp), small = RoundedCornerShape(10.dp),
            medium = RoundedCornerShape(12.dp), large = RoundedCornerShape(16.dp),
            extraLarge = RoundedCornerShape(20.dp),
        ),
    ) {
        val rows = ControlRowStyle.settings().copy(
            shape = RoundedCornerShape(12.dp), containerRest = Color(0xFF131D2C).copy(alpha = .78f),
            containerFocused = Color(0xFF203046), borderRestWidth = 1.dp, borderFocusWidth = 2.dp,
            horizontalPadding = 18.dp, verticalPadding = 14.dp,
            labelStyle = MaterialTheme.typography.bodyLarge, labelWeight = FontWeight.Medium,
            supportingColor = SpaceMuted, focusable = true, showFocusRing = true,
            dividerColor = SpaceWhite.copy(alpha = .08f),
        )
        val sections = ControlSectionStyle.settings().copy(
            usesCard = true, titleStyle = MaterialTheme.typography.labelLarge,
            titleWeight = FontWeight.SemiBold, titleColor = SpaceIce.copy(alpha = .88f), itemSpacing = 8.dp,
        )
        CompositionLocalProvider(
            LocalSpaceControllerConnected provides physicalControllerConnected,
            LocalSpaceUiPresentation provides (enabled || LocalSpaceUiPresentation.current),
            androidx.compose.material3.LocalContentColor provides (if (enabled) SpaceWhite else androidx.compose.material3.LocalContentColor.current),
            LocalControlRowStyle provides (if (enabled) rows else LocalControlRowStyle.current),
            LocalControlSectionStyle provides (if (enabled) sections else LocalControlSectionStyle.current),
            LocalActiveSelectionColor provides (if (enabled) SpaceAccent else LocalActiveSelectionColor.current),
            LocalActiveSelectionSecondaryColor provides (if (enabled) SpaceIce else LocalActiveSelectionSecondaryColor.current),
            LocalSelectionTintColor provides (if (enabled) SpaceAccent else LocalSelectionTintColor.current),
            LocalAbsoluteCinemaEffects provides (if (enabled) false else LocalAbsoluteCinemaEffects.current),
            LocalAbsoluteCinemaEverywhere provides (if (enabled) false else LocalAbsoluteCinemaEverywhere.current),
        ) { content() }
    }
}

/** Clip after applying insets: zooming artwork and entrance layers stay inside the camera-safe scene. */
@Composable
internal fun Modifier.spaceSafeViewport(insets: WindowInsets = WindowInsets.displayCutout): Modifier =
    background(SpaceInk).spaceSafeContent(insets)

@Composable
internal fun Modifier.spaceSafeContent(insets: WindowInsets = WindowInsets.displayCutout): Modifier =
    windowInsetsPadding(insets).clipToBounds()

@Composable
internal fun SpaceSceneBackdrop(url: String?) {
    val reduceMotion = LocalReduceMotion.current
    Box(Modifier.fillMaxSize().clipToBounds().background(SpaceInk)) {
        Crossfade(url, animationSpec = tween(if (reduceMotion) 0 else if (LocalSpaceFastNavigation.current) 80 else 480), label = "space-scene") { image ->
            if (image != null) UrlImage(image, Modifier.fillMaxSize().spaceArtworkArrival(image))
        }
        Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(listOf(SpaceInk.copy(alpha = .96f), SpaceInk.copy(alpha = .28f)))))
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(SpaceInk.copy(alpha = .36f), Color.Transparent, SpaceInk))))
        // Cached, static lighting gives unillustrated screens the same depth as game hubs.
        // No blur, particles, timers, or per-frame background work on phone/TV GPUs.
        Box(Modifier.fillMaxSize().drawWithCache {
            val horizon = Brush.radialGradient(
                listOf(Color(0xFF447BC2).copy(alpha = .17f), Color.Transparent),
                center = Offset(size.width * .85f, size.height * 1.12f),
                radius = size.maxDimension * .8f,
            )
            val overhead = Brush.radialGradient(
                listOf(SpaceIce.copy(alpha = .06f), Color.Transparent),
                center = Offset(size.width * .15f, -size.height * .3f),
                radius = size.maxDimension * .6f,
            )
            onDrawBehind { drawRect(horizon); drawRect(overhead) }
        })
    }
}

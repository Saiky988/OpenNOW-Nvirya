package com.opencloudgaming.opennow.ui.theme

import android.content.Context
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.opencloudgaming.opennow.StreamQualityLevel

enum class AppAppearanceMode(val storageValue: String) {
    System("system"),
    Light("light"),
    Dark("dark");

    companion object {
        private const val PREFS_NAME = "nvisnow_appearance"
        private const val KEY_MODE = "appearance_mode"

        fun fromStorage(raw: String?): AppAppearanceMode =
            entries.firstOrNull { it.storageValue == raw } ?: System

        fun load(context: Context): AppAppearanceMode {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            return fromStorage(prefs.getString(KEY_MODE, System.storageValue))
        }

        fun save(context: Context, mode: AppAppearanceMode) {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_MODE, mode.storageValue)
                .apply()
        }
    }
}

val LocalAppAppearanceMode = staticCompositionLocalOf { AppAppearanceMode.System }
val LocalAppAppearanceSetter = staticCompositionLocalOf<(AppAppearanceMode) -> Unit> { {} }

/**
 * The single source of truth for every colour in the app (mirrors iOS OpenNOWDesign.swift).
 */
object OpenNowPalette {
    // Dark Obsidian surfaces
    val Background = Color(0xff0a0b0e)
    val Panel = Color(0xff13161c)
    val PanelAlt = Color(0xff1c212a)

    // Light Crisp surfaces
    val LightBackground = Color(0xfff5f7fa)
    val LightPanel = Color(0xffffffff)
    val LightPanelAlt = Color(0xffebf0f5)

    // Text (Dark)
    val TextPrimary = Color(0xfff4f6f8)
    val TextMuted = Color(0xff9aa3ae)

    // Text (Light)
    val LightTextPrimary = Color(0xff111827)
    val LightTextMuted = Color(0xff5b6472)

    /** Sits on top of the accent — near-black so bright dark-mode accents stay legible. */
    val OnAccent = Color(0xff08090c)

    // Accents (mirrors UiAccent in Models.kt & iOS OpenNOWDesign.swift)
    val AccentDefault = Color(0xff22d37d)
    val AccentDefaultLight = Color(0xff0b7a4a)
    val AccentDefaultSecondary = Color(0xfff4fff7)
    val AccentPixel = Color(0xff8ab4f8)
    val AccentHotPink = Color(0xffff4fb8)
    val AccentLime = Color(0xffc7ef6b)
    val AccentCoral = Color(0xffff8d7a)
    val AccentViolet = Color(0xffc7a4ff)
    /** Reserved for the animated Absolute Cinema focus/hover energy, not ordinary theme chrome. */
    val AccentCinemaOrange = Color(0xffff6a2b)
    val AccentCinemaBlue = Color(0xff42c9ff)
    val AccentSwitchRed = Color(0xffff4554)
    val AccentSwitchBlue = Color(0xff66d9ff)

    // Chrome
    /** Translucent wash behind the top bar so content scrolls under it legibly. */
    val ChromeScrim = Color.Black.copy(alpha = 0.16f)

    // Feedback
    val ErrorContainer = Color(0xff33181c)
    val OnErrorContainer = Color(0xffffb8bf)
    val LightErrorContainer = Color(0xfffdecec)
    val LightOnErrorContainer = Color(0xff8c1d2a)

    /**
     * The quality ladder, shared by the in-stream stats pill and the post-session report so the two
     * stop disagreeing about what "bad" looks like. Good deliberately has no tint of its own —
     * colouring the normal case just makes the abnormal one harder to spot.
     */
    val StatusGood = AccentDefault
    val StatusFair = Color(0xffffc95a)
    val LightStatusFair = Color(0xff8a5a08)
    val StatusPoor = AccentCoral
    val LightStatusPoor = Color(0xffa93a26)

    /** Advisory notices that are neither an error nor a quality reading — privacy disclosures. */
    val StatusNotice = Color(0xffffc266)
    val LightStatusNotice = Color(0xff8a5308)

    // Chrome that sits on top of live video
    /**
     * Panel fill. Deliberately not opaque — the whole point of the controls panel is to be usable
     * without leaving the game — but firm enough that TextMuted still clears 4.5:1 over bright
     * gameplay, which it does not at the old 0.93.
     */
    val PanelOverVideo = Color(0xff0d1117).copy(alpha = 0.96f)

    /**
     * Row fills inside a panel over video. Opaque tones rather than translucent white, which used
     * to composite differently against every frame of the game behind it.
     */
    val PanelRowRest = Color(0xff161d26)
    val PanelRowFocused = Color(0xff23303e)

    /** Hairline that keeps an overlay's edge visible against a bright frame. */
    val PanelHairline = Color.White.copy(alpha = 0.08f)
    val LightHairline = Color.Black.copy(alpha = 0.08f)

    /** Full-screen wash behind a stream overlay. */
    val StreamScrim = Color.Black.copy(alpha = 0.55f)

    // Imagery
    /** Backdrop for box art that is still loading, empty, or failed. */
    val ImagePlaceholder = Color(0xff0e1317)
    val LightImagePlaceholder = Color(0xffe5eaf0)

    /** Base tone the shimmer band sweeps across. */
    val ShimmerBase = Color(0xff0d1216)
    val LightShimmerBase = Color(0xffeaf0f6)

    /** Backdrop behind the catalog wallpaper. */
    val WallpaperBackdrop = Color(0xff07100b)
}

@androidx.compose.runtime.Composable
fun isOpenNowDarkSurface(): Boolean {
    val bg = androidx.compose.material3.MaterialTheme.colorScheme.background
    return (bg.red * 0.299f + bg.green * 0.587f + bg.blue * 0.114f) < 0.5f
}

@androidx.compose.runtime.Composable
fun statusFairColor(): Color =
    if (isOpenNowDarkSurface()) OpenNowPalette.StatusFair else OpenNowPalette.LightStatusFair

@androidx.compose.runtime.Composable
fun statusPoorColor(): Color =
    if (isOpenNowDarkSurface()) OpenNowPalette.StatusPoor else OpenNowPalette.LightStatusPoor

@androidx.compose.runtime.Composable
fun statusNoticeColor(): Color =
    if (isOpenNowDarkSurface()) OpenNowPalette.StatusNotice else OpenNowPalette.LightStatusNotice

@androidx.compose.runtime.Composable
fun imagePlaceholderColor(): Color =
    if (isOpenNowDarkSurface()) OpenNowPalette.ImagePlaceholder else OpenNowPalette.LightImagePlaceholder

@androidx.compose.runtime.Composable
fun shimmerBaseColor(): Color =
    if (isOpenNowDarkSurface()) OpenNowPalette.ShimmerBase else OpenNowPalette.LightShimmerBase

/**
 * Colour for a quality reading, or `null` when the metric is fine and should simply render in the
 * normal text colour. Returning null rather than a "good" green is deliberate: if every number is
 * tinted, none of them stand out.
 */
fun StreamQualityLevel.tint(): Color? = when (this) {
    StreamQualityLevel.Good -> null
    StreamQualityLevel.Fair -> OpenNowPalette.StatusFair
    StreamQualityLevel.Poor -> OpenNowPalette.StatusPoor
}

package com.samsara.umbra.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

enum class NightAccentPalette {
    CRIMSON,
    AMBER,
    MOONLIGHT
}

enum class DisplayThemeMode {
    AUTO,
    NIGHT,
    DAY
}

@Immutable
data class UmbraColors(
    val background: Color = SurfaceAmoledBlack,
    val primary: Color = AccentNightCrimson,
    val secondary: Color = AccentCrimsonSecondary,
    val muted: Color = TextNightMuted,
    val glow: Color = AccentCrimsonGlow,
    val outline: Color = AccentStandMuted,
    val isNightActive: Boolean = true
)

val LocalUmbraColors = staticCompositionLocalOf { UmbraColors() }
val LocalUmbraTypography = staticCompositionLocalOf { UmbraTypography }

object UmbraThemeTokens {
    val colors: UmbraColors
        @Composable
        @ReadOnlyComposable
        get() = LocalUmbraColors.current

    val typography: UmbraTypeScale
        @Composable
        @ReadOnlyComposable
        get() = LocalUmbraTypography.current
}

@Composable
fun UmbraTheme(
    isNightMode: Boolean,
    nightPalette: NightAccentPalette = NightAccentPalette.CRIMSON,
    content: @Composable () -> Unit
) {
    val targetPrimary = when {
        !isNightMode -> DayPrimaryText
        nightPalette == NightAccentPalette.CRIMSON -> AccentNightCrimson
        nightPalette == NightAccentPalette.AMBER -> AccentAmberPrimary
        else -> AccentMoonlightPrimary
    }
    val targetSecondary = when {
        !isNightMode -> when (nightPalette) {
            NightAccentPalette.CRIMSON -> AccentNightCrimson
            NightAccentPalette.AMBER -> AccentAmberPrimary
            NightAccentPalette.MOONLIGHT -> Color(0xFFB0B0B0)
        }
        nightPalette == NightAccentPalette.CRIMSON -> AccentCrimsonSecondary
        nightPalette == NightAccentPalette.AMBER -> AccentAmberSecondary
        else -> AccentMoonlightSecondary
    }
    val targetMuted = when {
        !isNightMode -> DaySecondaryText
        nightPalette == NightAccentPalette.CRIMSON -> TextNightMuted
        nightPalette == NightAccentPalette.AMBER -> TextAmberMuted
        else -> TextMoonlightMuted
    }
    val targetGlow = when {
        !isNightMode -> Color(0x26FFFFFF)
        nightPalette == NightAccentPalette.CRIMSON -> AccentCrimsonGlow
        nightPalette == NightAccentPalette.AMBER -> AccentAmberGlow
        else -> AccentMoonlightGlow
    }
    val targetOutline = when {
        !isNightMode -> DaySurfaceOutline
        nightPalette == NightAccentPalette.CRIMSON -> AccentStandMuted
        nightPalette == NightAccentPalette.AMBER -> AccentAmberSecondary.copy(alpha = 0.45f)
        else -> AccentMoonlightOutline
    }

    val animSpec = tween<Color>(durationMillis = 800)
    val primary by animateColorAsState(targetPrimary, animSpec, label = "umbraPrimary")
    val secondary by animateColorAsState(targetSecondary, animSpec, label = "umbraSecondary")
    val muted by animateColorAsState(targetMuted, animSpec, label = "umbraMuted")
    val glow by animateColorAsState(targetGlow, animSpec, label = "umbraGlow")
    val outline by animateColorAsState(targetOutline, animSpec, label = "umbraOutline")

    val umbraColors = UmbraColors(
        background = SurfaceAmoledBlack,
        primary = primary,
        secondary = secondary,
        muted = muted,
        glow = glow,
        outline = outline,
        isNightActive = isNightMode
    )

    CompositionLocalProvider(
        LocalUmbraColors provides umbraColors,
        LocalUmbraTypography provides UmbraTypography,
        content = content
    )
}

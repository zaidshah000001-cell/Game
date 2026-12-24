package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

enum class AccentPreset(
    val displayName: String,
    val primary: Color,
    val primaryDark: Color,
    val softTint: Color,
    val secondary: Color,
    val secondarySoft: Color
) {
    INDIGO(
        displayName = "Indigo",
        primary = ElectricIndigo,
        primaryDark = ElectricIndigoDark,
        softTint = ElectricIndigoSoft,
        secondary = NeonCyan,
        secondarySoft = NeonCyanSoft
    ),
    CYAN(
        displayName = "Cyan",
        primary = NeonCyanDark,
        primaryDark = Color(0xFF006F8A),
        softTint = NeonCyanSoft,
        secondary = ElectricIndigo,
        secondarySoft = ElectricIndigoSoft
    ),
    MAGENTA(
        displayName = "Coral",
        primary = VividMagenta,
        primaryDark = VividMagentaDark,
        softTint = VividMagentaSoft,
        secondary = SolarAmber,
        secondarySoft = SolarAmberSoft
    ),
    MINT(
        displayName = "Mint",
        primary = AcidMintDark,
        primaryDark = Color(0xFF007846),
        softTint = AcidMintSoft,
        secondary = NeonCyan,
        secondarySoft = NeonCyanSoft
    )
}

@Immutable
data class PrismColors(
    val canvas: Color = PureWhite,
    val surfaceElevated: Color = SoftAlabaster,
    val surfaceCard: Color = PureWhite,
    val surfaceFrost: Color = FrostSurface,
    val border: Color = HairlineBorder,
    val divider: Color = SoftDivider,
    val inkPrimary: Color = InkPrimary,
    val inkSecondary: Color = InkSecondary,
    val inkTertiary: Color = InkTertiary,
    val accent: Color = ElectricIndigo,
    val accentDark: Color = ElectricIndigoDark,
    val accentSoft: Color = ElectricIndigoSoft,
    val cyan: Color = NeonCyan,
    val cyanSoft: Color = NeonCyanSoft,
    val magenta: Color = VividMagenta,
    val magentaSoft: Color = VividMagentaSoft,
    val amber: Color = SolarAmber,
    val amberSoft: Color = SolarAmberSoft,
    val mint: Color = AcidMint,
    val mintSoft: Color = AcidMintSoft,
    val violet: Color = HyperViolet,
    val violetSoft: Color = HyperVioletSoft,
    val danger: Color = CrimsonAlert,
    val arenaBg: Color = ArenaSurface,
    val arenaGrid: Color = ArenaGridLine
)

val LocalPrismColors = staticCompositionLocalOf { PrismColors() }

val PrismShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun PrismBreakTheme(
    accentPreset: AccentPreset = AccentPreset.INDIGO,
    content: @Composable () -> Unit
) {
    val prismColors = PrismColors(
        accent = accentPreset.primary,
        accentDark = accentPreset.primaryDark,
        accentSoft = accentPreset.softTint
    )
    val colorScheme = lightColorScheme(
        primary = accentPreset.primary,
        onPrimary = PureWhite,
        primaryContainer = accentPreset.softTint,
        onPrimaryContainer = accentPreset.primaryDark,
        secondary = accentPreset.secondary,
        onSecondary = PureWhite,
        secondaryContainer = accentPreset.secondarySoft,
        onSecondaryContainer = InkPrimary,
        tertiary = VividMagenta,
        onTertiary = PureWhite,
        tertiaryContainer = VividMagentaSoft,
        onTertiaryContainer = VividMagentaDark,
        background = PureWhite,
        onBackground = InkPrimary,
        surface = PureWhite,
        onSurface = InkPrimary,
        surfaceVariant = SoftAlabaster,
        onSurfaceVariant = InkSecondary,
        surfaceContainerLowest = PureWhite,
        surfaceContainerLow = ArenaSurface,
        surfaceContainer = SoftAlabaster,
        surfaceContainerHigh = FrostSurface,
        surfaceContainerHighest = HairlineBorder,
        outline = HairlineBorder,
        outlineVariant = SoftDivider,
        error = CrimsonAlert,
        onError = PureWhite
    )

    CompositionLocalProvider(LocalPrismColors provides prismColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = PrismTypography,
            shapes = PrismShapes,
            content = content
        )
    }
}

object PrismTheme {
    val colors: PrismColors
        @Composable get() = LocalPrismColors.current
}

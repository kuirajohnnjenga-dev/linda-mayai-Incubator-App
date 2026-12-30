package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableChipColors
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Adaptive semantic colors that match BOTH Light Mode and Dark Mode cleanly.
 */
data class SvExtraColors(
    val isDark: Boolean,
    val headerBg: Color,
    val headerBgEnd: Color,
    val heading: Color,
    val accentText: Color,
    val positive: Color,
    val positiveContainer: Color,
    val alert: Color,
    val alertContainer: Color,
    val onAlertContainer: Color,
    val disabledBg: Color,
    val disabledInk: Color,
    val softNeutralBg: Color,
)

private val LightSvExtras = SvExtraColors(
    isDark = false,
    headerBg = SvNavy,
    headerBgEnd = SvNavyMid,
    heading = SvNavy,
    accentText = LightAccentText,
    positive = LightPositive,
    positiveContainer = LightPositiveContainer,
    alert = LightAlert,
    alertContainer = LightAlertContainer,
    onAlertContainer = LightOnAlertContainer,
    disabledBg = LightDisabledBg,
    disabledInk = LightDisabledInk,
    softNeutralBg = LightSecondaryContainer,
)

private val DarkSvExtras = SvExtraColors(
    isDark = true,
    headerBg = SvNavyDarkest,
    headerBgEnd = SvNavyMid,
    heading = DarkInk,
    accentText = DarkAccentText,
    positive = DarkPositive,
    positiveContainer = DarkPositiveContainer,
    alert = DarkAlert,
    alertContainer = DarkAlertContainer,
    onAlertContainer = DarkOnAlertContainer,
    disabledBg = DarkDisabledBg,
    disabledInk = DarkDisabledInk,
    softNeutralBg = DarkSecondaryContainer,
)

private val LocalSvExtraColors = staticCompositionLocalOf { LightSvExtras }

object SvTheme {
    val colors: SvExtraColors
        @Composable
        @ReadOnlyComposable
        get() = LocalSvExtraColors.current
}

private val LightSvColorScheme = lightColorScheme(
    primary = SvVoltOrange,
    onPrimary = SvNavy,
    primaryContainer = LightPrimaryContainer,
    onPrimaryContainer = LightOnPrimaryContainer,
    secondary = SvNavy,
    onSecondary = Color.White,
    secondaryContainer = LightSecondaryContainer,
    onSecondaryContainer = LightOnSecondaryContainer,
    tertiary = LightAlert,
    onTertiary = Color.White,
    tertiaryContainer = LightAlertContainer,
    onTertiaryContainer = LightOnAlertContainer,
    background = LightCanvas,
    onBackground = SvNavy,
    surface = LightSurface,
    onSurface = SvNavy,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = Color(0xFF44556B),
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
    error = LightAlert,
    onError = Color.White,
    errorContainer = LightAlertContainer,
    onErrorContainer = LightOnAlertContainer,
)

private val DarkSvColorScheme = darkColorScheme(
    primary = SvVoltOrange,
    onPrimary = SvNavy,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = DarkSecondary,
    onSecondary = SvNavy,
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = DarkOnSecondaryContainer,
    tertiary = DarkAlert,
    onTertiary = Color(0xFF3E110B),
    tertiaryContainer = DarkAlertContainer,
    onTertiaryContainer = DarkOnAlertContainer,
    background = DarkCanvas,
    onBackground = DarkInk,
    surface = DarkSurface,
    onSurface = DarkInk,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkInkMuted,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = DarkAlert,
    onError = Color(0xFF3E110B),
    errorContainer = DarkAlertContainer,
    onErrorContainer = DarkOnAlertContainer,
)

val FarmShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

/**
 * Shared adaptive high-contrast VoltGo Systems button & chip styles.
 */
object FarmButtons {
    @Composable
    fun primary(): ButtonColors {
        val c = SvTheme.colors
        return ButtonDefaults.buttonColors(
            containerColor = SvVoltOrange,
            contentColor = SvNavy,
            disabledContainerColor = c.disabledBg,
            disabledContentColor = c.disabledInk,
        )
    }

    @Composable
    fun dark(): ButtonColors {
        val c = SvTheme.colors
        return if (c.isDark) {
            ButtonDefaults.buttonColors(
                containerColor = SvNavyLifted,
                contentColor = Color.White,
                disabledContainerColor = c.disabledBg,
                disabledContentColor = c.disabledInk,
            )
        } else {
            ButtonDefaults.buttonColors(
                containerColor = SvNavy,
                contentColor = Color.White,
                disabledContainerColor = c.disabledBg,
                disabledContentColor = c.disabledInk,
            )
        }
    }

    @Composable
    fun danger(): ButtonColors {
        val c = SvTheme.colors
        return ButtonDefaults.buttonColors(
            containerColor = LightAlert,
            contentColor = Color.White,
            disabledContainerColor = c.disabledBg,
            disabledContentColor = c.disabledInk,
        )
    }

    @Composable
    fun positive(): ButtonColors {
        val c = SvTheme.colors
        return ButtonDefaults.buttonColors(
            containerColor = LightPositive,
            contentColor = Color.White,
            disabledContainerColor = c.disabledBg,
            disabledContentColor = c.disabledInk,
        )
    }

    @Composable
    fun filterChipColors(): SelectableChipColors = FilterChipDefaults.filterChipColors(
        selectedContainerColor = SvVoltOrange,
        selectedLabelColor = SvNavy,
        selectedLeadingIconColor = SvNavy,
        containerColor = MaterialTheme.colorScheme.surface,
        labelColor = MaterialTheme.colorScheme.onSurface,
    )
}

@Composable
fun HatchPulseTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkSvColorScheme else LightSvColorScheme
    val extras = if (darkTheme) DarkSvExtras else LightSvExtras
    CompositionLocalProvider(LocalSvExtraColors provides extras) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = FarmShapes,
            content = content,
        )
    }
}

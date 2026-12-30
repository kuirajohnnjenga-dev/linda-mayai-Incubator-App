package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// VoltGo Systems Official Brand Palette — Deep Navy (#0A182B), Mid Navy (#152E4E), Volt Orange (#F89F28), Volt Gold (#FBBB49)
val SvNavy = Color(0xFF0A182B)              // Official VoltGo logo primary navy
val SvNavyMid = Color(0xFF152E4E)           // Official logo secondary navy
val SvNavyLifted = Color(0xFF1E3A5F)        // Harmonious elevated navy surface (dark mode)
val SvNavyDarkest = Color(0xFF07111F)       // Harmonious deep navy (dark mode hero/header anchor, never harsh black!)
val SvVoltOrange = Color(0xFFF89F28)        // Signature VoltGo orange CTA
val SvVoltGold = Color(0xFFFBBB49)          // Bright volt highlight / bolt accent

// Light Mode surfaces & containers
val LightCanvas = Color(0xFFF3F6FA)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFE8EEF5)
val LightOutline = Color(0xFFC5D0DF)
val LightOutlineVariant = Color(0xFFDCE4EE)
val LightPrimaryContainer = Color(0xFFFFF1D9)
val LightOnPrimaryContainer = Color(0xFF5A3400)
val LightSecondaryContainer = Color(0xFFE5ECF4)
val LightOnSecondaryContainer = SvNavy
val LightAccentText = Color(0xFFA85C00)
val LightDisabledBg = Color(0xFFD6DEE8)
val LightDisabledInk = Color(0xFF6B798C)
val LightPositive = Color(0xFF1E7A50)
val LightPositiveContainer = Color(0xFFE2F3EA)
val LightAlert = Color(0xFFC83E2B)
val LightAlertContainer = Color(0xFFFDEAE7)
val LightOnAlertContainer = Color(0xFF64190F)

// Dark Mode surfaces & containers — Pure cohesive VoltGo Navy (ZERO black-vs-navy clash!)
val DarkCanvas = Color(0xFF0F213A)          // Primary logo navy canvas
val DarkSurface = Color(0xFF172F50)         // Lifted navy card
val DarkSurfaceVariant = Color(0xFF203D64)  // Subtle raised navy container
val DarkOutline = Color(0xFF3E5B82)
val DarkOutlineVariant = Color(0xFF29466E)
val DarkInk = Color(0xFFF5F8FC)
val DarkInkMuted = Color(0xFFBACCE2)
val DarkPrimaryContainer = Color(0xFF3D2A0D)     // Warm deep amber-navy card (no jarring cream flash!)
val DarkOnPrimaryContainer = Color(0xFFFFD99B)
val DarkSecondary = Color(0xFF96C7FA)
val DarkSecondaryContainer = Color(0xFF1E3B61)
val DarkOnSecondaryContainer = Color(0xFFEAF3FF)
val DarkAccentText = SvVoltGold
val DarkDisabledBg = Color(0xFF263E5E)
val DarkDisabledInk = Color(0xFF8EA3BD)
val DarkPositive = Color(0xFF7BE0AE)
val DarkPositiveContainer = Color(0xFF143D33)
val DarkAlert = Color(0xFFFF8F7E)
val DarkAlertContainer = Color(0xFF471E20)
val DarkOnAlertContainer = Color(0xFFFFDAD4)

// Legacy constant aliases kept for gradual cleanup — prefer MaterialTheme.colorScheme & SvTheme.colors!
val SvVoltContainer = LightPrimaryContainer
val SvVoltInk = LightOnPrimaryContainer
val SvVoltTextOnLight = LightAccentText
val StatusGreen = LightPositive
val StatusGreenContainer = LightPositiveContainer
val TerracottaAlert = LightAlert
val TerracottaContainer = LightAlertContainer
val DisabledButtonBg = LightDisabledBg
val DisabledButtonInk = LightDisabledInk
val SoilEspresso = SvNavy
val SoilEspressoMid = SvNavyMid
val HarvestAmber = SvVoltOrange
val HarvestAmberBright = SvVoltGold
val HarvestAmberContainer = LightPrimaryContainer
val HarvestAmberInk = LightOnPrimaryContainer
val HarvestGreenDeep = SvNavy
val HarvestGreenMid = SvNavyMid
val EmeraldAction = SvVoltOrange
val EmeraldBright = SvVoltGold
val SageContainer = LightSecondaryContainer
val SageSoft = LightSurfaceVariant
val MaizeAmber = SvVoltGold
val MaizeAmberDark = LightAccentText
val MaizeContainer = LightPrimaryContainer
val FarmCanvas = LightCanvas
val FarmSurface = LightSurface
val FarmSurfaceVariant = LightSurfaceVariant
val FarmOutline = LightOutline
val FarmOutlineVariant = LightOutlineVariant
val InkPrimary = SvNavy
val InkSecondary = Color(0xFF44556B)
val InkMuted = Color(0xFF6B7B8F)
val DarkPrimary = SvVoltOrange
val DarkTertiary = DarkAlert
val DarkTertiaryContainer = DarkAlertContainer

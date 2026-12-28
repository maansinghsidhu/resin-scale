package com.northfield.resinscale.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

val LightBackground = Color(0xFFF4F8FA)
val LightSurface = Color(0xFFF4F8FA)
val LightSurfaceLowest = Color(0xFFFFFFFF)
val LightSurfaceLow = Color(0xFFEAF1F4)
val LightSurfaceContainer = Color(0xFFE0EAEF)
val LightSurfaceHigh = Color(0xFFD5E2E8)
val LightOnSurface = Color(0xFF11181C)
val LightOnSurfaceVariant = Color(0xFF3E5059)
val LightOutline = Color(0xFF6B7F89)
val LightOutlineVariant = Color(0xFFC2D0D8)

val LightPrimary = Color(0xFF0A6C75)
val LightOnPrimary = Color(0xFFFFFFFF)
val LightPrimaryContainer = Color(0xFFCBEFF2)
val LightOnPrimaryContainer = Color(0xFF00373C)

val LightSecondary = Color(0xFF8C5305)
val LightOnSecondary = Color(0xFFFFFFFF)
val LightSecondaryContainer = Color(0xFFFCE3BD)
val LightOnSecondaryContainer = Color(0xFF331D00)
val AmberPourAccent = Color(0xFFD48C2A)

val LightTertiary = Color(0xFF2E5F73)
val LightOnTertiary = Color(0xFFFFFFFF)
val LightError = Color(0xFFBA1A1A)
val LightOnError = Color(0xFFFFFFFF)
val LightErrorContainer = Color(0xFFFFDAD6)
val LightOnErrorContainer = Color(0xFF410002)

val DarkBackground = Color(0xFF11181C)
val DarkSurface = Color(0xFF11181C)
val DarkSurfaceLowest = Color(0xFF0B1013)
val DarkSurfaceLow = Color(0xFF162026)
val DarkSurfaceContainer = Color(0xFF1C2930)
val DarkSurfaceHigh = Color(0xFF24343D)
val DarkOnSurface = Color(0xFFEDF4F7)
val DarkOnSurfaceVariant = Color(0xFFB2C4CD)
val DarkOutline = Color(0xFF7D919B)
val DarkOutlineVariant = Color(0xFF31424B)

val DarkPrimary = Color(0xFF4AD0DC)
val DarkOnPrimary = Color(0xFF00363B)
val DarkPrimaryContainer = Color(0xFF0E7C86)
val DarkOnPrimaryContainer = Color(0xFFF0FDFF)

val DarkSecondary = Color(0xFFF0B354)
val DarkOnSecondary = Color(0xFF2A1900)
val DarkSecondaryContainer = Color(0xFF6B4206)
val DarkOnSecondaryContainer = Color(0xFFFFDFB3)

val DarkTertiary = Color(0xFF8ACAE2)
val DarkOnTertiary = Color(0xFF003546)
val DarkError = Color(0xFFFFB4AB)
val DarkOnError = Color(0xFF690005)
val DarkErrorContainer = Color(0xFF93000A)
val DarkOnErrorContainer = Color(0xFFFFDAD6)

val ExothermSafeLight = Color(0xFF0D6B4A)
val ExothermCautionLight = Color(0xFF8F4E00)
val ExothermDangerLight = Color(0xFFBA1A1A)

val ExothermSafeDark = Color(0xFF4DD39F)
val ExothermCautionDark = Color(0xFFF5A623)
val ExothermDangerDark = Color(0xFFFF6B6B)

val ResinLightColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = LightOnPrimary,
    primaryContainer = LightPrimaryContainer,
    onPrimaryContainer = LightOnPrimaryContainer,
    secondary = LightSecondary,
    onSecondary = LightOnSecondary,
    secondaryContainer = LightSecondaryContainer,
    onSecondaryContainer = LightOnSecondaryContainer,
    tertiary = LightTertiary,
    onTertiary = LightOnTertiary,
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceContainer,
    onSurfaceVariant = LightOnSurfaceVariant,
    surfaceContainerLowest = LightSurfaceLowest,
    surfaceContainerLow = LightSurfaceLow,
    surfaceContainer = LightSurfaceContainer,
    surfaceContainerHigh = LightSurfaceHigh,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
    error = LightError,
    onError = LightOnError,
    errorContainer = LightErrorContainer,
    onErrorContainer = LightOnErrorContainer,
)

val ResinDarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = DarkSecondary,
    onSecondary = DarkOnSecondary,
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = DarkOnSecondaryContainer,
    tertiary = DarkTertiary,
    onTertiary = DarkOnTertiary,
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceContainer,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceContainerLowest = DarkSurfaceLowest,
    surfaceContainerLow = DarkSurfaceLow,
    surfaceContainer = DarkSurfaceContainer,
    surfaceContainerHigh = DarkSurfaceHigh,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = DarkError,
    onError = DarkOnError,
    errorContainer = DarkErrorContainer,
    onErrorContainer = DarkOnErrorContainer,
)

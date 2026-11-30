package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val ModernLightColorScheme = lightColorScheme(
    primary = ModernPurple,
    onPrimary = Color.White,
    primaryContainer = PastelPrimaryBg,
    onPrimaryContainer = PastelPrimaryText,
    secondary = ModernPurpleDark,
    onSecondary = Color.White,
    secondaryContainer = PastelSecondaryBg,
    onSecondaryContainer = PastelSecondaryText,
    tertiary = PastelVerifyText,
    onTertiary = Color.White,
    tertiaryContainer = PastelVerifyBg,
    onTertiaryContainer = PastelVerifyText,
    background = AppBackground,
    onBackground = TextPrimary,
    surface = CardSurface,
    onSurface = TextPrimary,
    surfaceVariant = InputBackground,
    onSurfaceVariant = PastelSecondaryText,
    outline = InputBorder,
    outlineVariant = InputBorder,
    error = PastelDeleteText,
    onError = Color.White,
    errorContainer = PastelDeleteBg,
    onErrorContainer = PastelDeleteText
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = false,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ModernLightColorScheme,
        typography = Typography,
        content = content
    )
}

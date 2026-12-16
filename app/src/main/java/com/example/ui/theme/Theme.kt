package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val ClassicLightColorScheme =
    lightColorScheme(
        primary = WoodBrown,
        onPrimary = ParchmentCream,
        primaryContainer = AmberLight,
        onPrimaryContainer = WoodDark,
        secondary = AmberGold,
        onSecondary = WoodDark,
        background = ParchmentCream,
        onBackground = TextPrimary,
        surface = ParchmentDark,
        onSurface = TextPrimary,
        surfaceVariant = AmberLight,
        onSurfaceVariant = TextSecondary
    )

private val ClassicDarkColorScheme =
    darkColorScheme(
        primary = AmberGold,
        onPrimary = WoodDark,
        primaryContainer = WoodBrown,
        onPrimaryContainer = AmberLight,
        secondary = AmberGold,
        onSecondary = WoodDark,
        background = WoodDark,
        onBackground = ParchmentCream,
        surface = WoodBrown,
        onSurface = ParchmentCream,
        surfaceVariant = Color(0xFF3E2723),
        onSurfaceVariant = AmberLight
    )

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = false,
    dynamicColor: Boolean = false, // Keep false to strictly respect classic yellowish palette
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) ClassicDarkColorScheme else ClassicLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}

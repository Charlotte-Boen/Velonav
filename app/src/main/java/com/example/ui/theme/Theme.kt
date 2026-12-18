package com.example.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CardElevation
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.model.AppThemeStyle
import com.example.model.ThemeMode

val LocalAppThemeStyle = staticCompositionLocalOf { AppThemeStyle.ONE_UI }
val LocalIsDarkTheme = staticCompositionLocalOf { false }

private val OneUiDarkColorScheme = darkColorScheme(
    primary = OneUiDarkPrimary,
    onPrimary = OneUiDarkOnPrimary,
    primaryContainer = OneUiDarkPrimaryContainer,
    onPrimaryContainer = OneUiDarkOnPrimaryContainer,
    secondary = OneUiDarkSecondary,
    onSecondary = OneUiDarkOnSecondary,
    secondaryContainer = OneUiDarkSecondaryContainer,
    onSecondaryContainer = OneUiDarkOnSecondaryContainer,
    tertiary = OneUiDarkTertiary,
    onTertiary = OneUiDarkOnTertiary,
    tertiaryContainer = OneUiDarkTertiaryContainer,
    onTertiaryContainer = OneUiDarkOnTertiaryContainer,
    background = OneUiDarkBackground,
    onBackground = OneUiDarkOnBackground,
    surface = OneUiDarkSurface,
    onSurface = OneUiDarkOnSurface,
    surfaceVariant = OneUiDarkSurfaceVariant,
    onSurfaceVariant = OneUiDarkOnSurfaceVariant,
    surfaceContainerLow = OneUiDarkSurfaceContainerLow,
    surfaceContainer = OneUiDarkSurfaceContainer,
    surfaceContainerHigh = OneUiDarkSurfaceContainerHigh,
    outline = OneUiDarkOutline,
    outlineVariant = OneUiDarkOutlineVariant
)

private val OneUiLightColorScheme = lightColorScheme(
    primary = OneUiLightPrimary,
    onPrimary = OneUiLightOnPrimary,
    primaryContainer = OneUiLightPrimaryContainer,
    onPrimaryContainer = OneUiLightOnPrimaryContainer,
    secondary = OneUiLightSecondary,
    onSecondary = OneUiLightOnSecondary,
    secondaryContainer = OneUiLightSecondaryContainer,
    onSecondaryContainer = OneUiLightOnSecondaryContainer,
    tertiary = OneUiLightTertiary,
    onTertiary = OneUiLightOnTertiary,
    tertiaryContainer = OneUiLightTertiaryContainer,
    onTertiaryContainer = OneUiLightOnTertiaryContainer,
    background = OneUiLightBackground,
    onBackground = OneUiLightOnBackground,
    surface = OneUiLightSurface,
    onSurface = OneUiLightOnSurface,
    surfaceVariant = OneUiLightSurfaceVariant,
    onSurfaceVariant = OneUiLightOnSurfaceVariant,
    surfaceContainerLow = OneUiLightSurfaceContainerLow,
    surfaceContainer = OneUiLightSurfaceContainer,
    surfaceContainerHigh = OneUiLightSurfaceContainerHigh,
    outline = OneUiLightOutline,
    outlineVariant = OneUiLightOutlineVariant
)

private val MonetFallbackDarkColorScheme = darkColorScheme(
    primary = MonetDarkPrimary,
    onPrimary = MonetDarkOnPrimary,
    primaryContainer = MonetDarkPrimaryContainer,
    onPrimaryContainer = MonetDarkOnPrimaryContainer,
    secondary = MonetDarkSecondary,
    onSecondary = MonetDarkOnSecondary,
    secondaryContainer = MonetDarkSecondaryContainer,
    onSecondaryContainer = MonetDarkOnSecondaryContainer,
    tertiary = MonetDarkTertiary,
    onTertiary = MonetDarkOnTertiary,
    tertiaryContainer = MonetDarkTertiaryContainer,
    onTertiaryContainer = MonetDarkOnTertiaryContainer,
    background = MonetDarkBackground,
    onBackground = MonetDarkOnBackground,
    surface = MonetDarkSurface,
    onSurface = MonetDarkOnSurface,
    surfaceVariant = MonetDarkSurfaceVariant,
    onSurfaceVariant = MonetDarkOnSurfaceVariant,
    surfaceContainerLow = MonetDarkSurfaceContainerLow,
    surfaceContainer = MonetDarkSurfaceContainer,
    surfaceContainerHigh = MonetDarkSurfaceContainerHigh,
    outline = MonetDarkOutline,
    outlineVariant = MonetDarkOutlineVariant
)

private val MonetFallbackLightColorScheme = lightColorScheme(
    primary = MonetLightPrimary,
    onPrimary = MonetLightOnPrimary,
    primaryContainer = MonetLightPrimaryContainer,
    onPrimaryContainer = MonetLightOnPrimaryContainer,
    secondary = MonetLightSecondary,
    onSecondary = MonetLightOnSecondary,
    secondaryContainer = MonetLightSecondaryContainer,
    onSecondaryContainer = MonetLightOnSecondaryContainer,
    tertiary = MonetLightTertiary,
    onTertiary = MonetLightOnTertiary,
    tertiaryContainer = MonetLightTertiaryContainer,
    onTertiaryContainer = MonetLightOnTertiaryContainer,
    background = MonetLightBackground,
    onBackground = MonetLightOnBackground,
    surface = MonetLightSurface,
    onSurface = MonetLightOnSurface,
    surfaceVariant = MonetLightSurfaceVariant,
    onSurfaceVariant = MonetLightOnSurfaceVariant,
    surfaceContainerLow = MonetLightSurfaceContainerLow,
    surfaceContainer = MonetLightSurfaceContainer,
    surfaceContainerHigh = MonetLightSurfaceContainerHigh,
    outline = MonetLightOutline,
    outlineVariant = MonetLightOutlineVariant
)

// Signature Samsung One UI 9 continuous squircle geometry (28.dp primary cards)
val VeloShapes = Shapes(
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

// Material You expressive rounded geometry (24.dp tonal containers)
val MaterialYouShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun oneUiCardBorder(): BorderStroke? {
    val style = LocalAppThemeStyle.current
    if (style != AppThemeStyle.ONE_UI) return null
    val isDark = LocalIsDarkTheme.current
    return if (isDark) {
        BorderStroke(
            width = 0.85.dp,
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.13f),
                    Color.White.copy(alpha = 0.04f)
                )
            )
        )
    } else {
        BorderStroke(
            width = 0.85.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.80f)
        )
    }
}

@Composable
fun oneUiCardElevation(): CardElevation {
    val style = LocalAppThemeStyle.current
    val isDark = LocalIsDarkTheme.current
    return if (style == AppThemeStyle.ONE_UI && !isDark) {
        CardDefaults.cardElevation(defaultElevation = 1.dp)
    } else {
        CardDefaults.cardElevation(defaultElevation = 0.dp)
    }
}

@Composable
fun oneUiFloatingBarBorder(): BorderStroke? {
    val style = LocalAppThemeStyle.current
    if (style != AppThemeStyle.ONE_UI) return null
    val isDark = LocalIsDarkTheme.current
    return if (isDark) {
        BorderStroke(
            width = 1.dp,
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.20f),
                    Color.White.copy(alpha = 0.06f)
                )
            )
        )
    } else {
        BorderStroke(
            width = 1.dp,
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.95f),
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.85f)
                )
            )
        )
    }
}

@Composable
fun VeloNavTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    themeStyle: AppThemeStyle = AppThemeStyle.ONE_UI,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = when (themeStyle) {
        AppThemeStyle.MATERIAL_YOU -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val context = LocalContext.current
                if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            } else {
                if (isDark) MonetFallbackDarkColorScheme else MonetFallbackLightColorScheme
            }
        }
        AppThemeStyle.ONE_UI -> {
            if (isDark) OneUiDarkColorScheme else OneUiLightColorScheme
        }
    }

    val shapes = if (themeStyle == AppThemeStyle.MATERIAL_YOU) {
        MaterialYouShapes
    } else {
        VeloShapes
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !isDark
            insetsController.isAppearanceLightNavigationBars = !isDark
        }
    }

    CompositionLocalProvider(
        LocalAppThemeStyle provides themeStyle,
        LocalIsDarkTheme provides isDark
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = shapes,
            content = content
        )
    }
}

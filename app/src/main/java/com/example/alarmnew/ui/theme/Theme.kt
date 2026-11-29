package com.example.alarmnew.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.example.alarmnew.settings.AlarmAccent
import com.example.alarmnew.settings.AlarmStyle
import com.example.alarmnew.settings.AlarmThemeMode

private val DarkColorScheme = darkColorScheme(
    primary = Purple80,
    secondary = PurpleGrey80,
    tertiary = Pink80
)

private val LightColorScheme = lightColorScheme(
    primary = Purple40,
    secondary = PurpleGrey40,
    tertiary = Pink40,
)

@Composable
internal fun AlarmNewTheme(
    mode: AlarmThemeMode = AlarmThemeMode.SYSTEM,
    accent: AlarmAccent = AlarmAccent.SYSTEM,
    style: AlarmStyle = AlarmStyle.MATERIAL,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (mode) {
        AlarmThemeMode.SYSTEM -> isSystemInDarkTheme()
        AlarmThemeMode.LIGHT -> false
        AlarmThemeMode.DARK -> true
    }
    val base = if (darkTheme) DarkColorScheme else LightColorScheme
    val colorScheme = when {
        accent != AlarmAccent.SYSTEM -> base.withAccent(accent, darkTheme)
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        else -> base
    }
    val view = LocalView.current
    val window = (view.context as? Activity)?.window
    if (window != null && !view.isInEditMode) {
        SideEffect {
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
    ) {
        LiquidGlassBackdrop(enabled = style == AlarmStyle.LIQUID_GLASS, dark = darkTheme, content = content)
    }
}

internal fun AlarmAccent.swatch(): Color? = if (this == AlarmAccent.SYSTEM) null else accentColors(this, false).primary

private fun ColorScheme.withAccent(accent: AlarmAccent, dark: Boolean): ColorScheme {
    val colors = accentColors(accent, dark)
    return copy(
        primary = colors.primary,
        onPrimary = colors.onPrimary,
        primaryContainer = colors.container,
        onPrimaryContainer = colors.onContainer,
        secondary = colors.primary,
        onSecondary = colors.onPrimary,
        secondaryContainer = colors.container,
        onSecondaryContainer = colors.onContainer,
    )
}

private data class AccentColors(val primary: Color, val onPrimary: Color, val container: Color, val onContainer: Color)

private fun accentColors(accent: AlarmAccent, dark: Boolean): AccentColors = when (accent) {
    AlarmAccent.SYSTEM, AlarmAccent.PURPLE -> if (dark) {
        AccentColors(Color(0xFFD5BBFF), Color(0xFF3B1766), Color(0xFF512B7E), Color(0xFFEEDCFF))
    } else {
        AccentColors(Color(0xFF68449B), Color.White, Color(0xFFEDDCFF), Color(0xFF26094C))
    }
    AlarmAccent.BLUE -> if (dark) {
        AccentColors(Color(0xFFA9CDFF), Color(0xFF00315A), Color(0xFF174976), Color(0xFFD4E5FF))
    } else {
        AccentColors(Color(0xFF245D93), Color.White, Color(0xFFD4E5FF), Color(0xFF001B35))
    }
    AlarmAccent.GREEN -> if (dark) {
        AccentColors(Color(0xFFA8D397), Color(0xFF123808), Color(0xFF28501D), Color(0xFFC4F0B2))
    } else {
        AccentColors(Color(0xFF3D6831), Color.White, Color(0xFFC4F0B2), Color(0xFF102F08))
    }
    AlarmAccent.ORANGE -> if (dark) {
        AccentColors(Color(0xFFFFB77C), Color(0xFF4D2600), Color(0xFF693A0A), Color(0xFFFFDCC3))
    } else {
        AccentColors(Color(0xFF8B4C18), Color.White, Color(0xFFFFDCC3), Color(0xFF301300))
    }
}

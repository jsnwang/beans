package com.moo.beans.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.materialkolor.rememberDynamicColorScheme
import com.moo.beans.data.DarkModePreference

private const val DEFAULT_SEED_ARGB: Long = 0xFF6650A4L

@Composable
expect fun platformSystemColorScheme(useDarkTheme: Boolean): ColorScheme?

@Composable
fun BeansTheme(
    darkPreference: DarkModePreference = DarkModePreference.System,
    content: @Composable () -> Unit,
) {
    val useDarkTheme = when (darkPreference) {
        DarkModePreference.System -> isSystemInDarkTheme()
        DarkModePreference.Light -> false
        DarkModePreference.Dark -> true
    }
    val colors = platformSystemColorScheme(useDarkTheme)
        ?: rememberDynamicColorScheme(
            seedColor = Color(DEFAULT_SEED_ARGB),
            isDark = useDarkTheme,
            isAmoled = false,
        )
    MaterialTheme(
        colorScheme = colors,
        typography = beansTypography(),
        shapes = beansShapes,
        content = content,
    )
}

package com.moo.beans.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Bubbly Gen-Z typography scale layered on top of Material 3 defaults.
 * Big and heavy on the display/headline end (for prompts and money totals); generous on body.
 * Existing callers that use MaterialTheme.typography.headlineLarge etc. pick this up automatically.
 *
 * [fontFamily] is applied to every text style so the whole app picks up the rounded humanist look.
 */
@Composable
internal fun beansTypography(fontFamily: FontFamily = beansFontFamily()): Typography {
    val base = Typography()
    fun apply(style: androidx.compose.ui.text.TextStyle) = style.copy(fontFamily = fontFamily)
    return base.copy(
        displayLarge = apply(base.displayLarge).copy(fontSize = 64.sp, fontWeight = FontWeight.Black),
        displayMedium = apply(base.displayMedium).copy(fontSize = 48.sp, fontWeight = FontWeight.Black),
        displaySmall = apply(base.displaySmall).copy(fontSize = 40.sp, fontWeight = FontWeight.ExtraBold),

        headlineLarge = apply(base.headlineLarge).copy(fontSize = 34.sp, fontWeight = FontWeight.Black, lineHeight = 40.sp),
        headlineMedium = apply(base.headlineMedium).copy(fontSize = 28.sp, fontWeight = FontWeight.ExtraBold),
        headlineSmall = apply(base.headlineSmall).copy(fontSize = 24.sp, fontWeight = FontWeight.ExtraBold),

        titleLarge = apply(base.titleLarge).copy(fontSize = 22.sp, fontWeight = FontWeight.SemiBold),
        titleMedium = apply(base.titleMedium).copy(fontSize = 18.sp, fontWeight = FontWeight.SemiBold),
        titleSmall = apply(base.titleSmall).copy(fontSize = 16.sp, fontWeight = FontWeight.Medium),

        bodyLarge = apply(base.bodyLarge).copy(fontSize = 18.sp),
        bodyMedium = apply(base.bodyMedium).copy(fontSize = 16.sp),
        bodySmall = apply(base.bodySmall).copy(fontSize = 14.sp),

        labelLarge = apply(base.labelLarge).copy(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
        labelMedium = apply(base.labelMedium).copy(fontSize = 14.sp, fontWeight = FontWeight.Medium),
        labelSmall = apply(base.labelSmall).copy(fontSize = 12.sp, fontWeight = FontWeight.Medium),
    )
}

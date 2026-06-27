package com.moo.beans.ui.components

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

/**
 * Single-line text that auto-shrinks its font size to fit the available width.
 * Important for users with large system font scales where prominent display values
 * (e.g. TIP / TOTAL or a money input) would otherwise overflow or wrap.
 *
 * The font size starts at [style]`.fontSize` (or [maxFontSize] if provided) and shrinks
 * iteratively (~8% per step) until the text fits or we hit [minFontSize].
 */
@Composable
fun AutoShrinkText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    minFontSize: TextUnit = 18.sp,
    maxFontSize: TextUnit = style.fontSize,
    textAlign: TextAlign? = null,
) {
    BoxWithConstraints(modifier = modifier) {
        val widthPx = with(LocalDensity.current) { maxWidth.toPx().toInt() }
        val fittingSize = rememberFittingFontSize(
            text = text,
            maxWidthPx = widthPx,
            maxFontSize = maxFontSize,
            minFontSize = minFontSize,
            style = style,
        )
        Text(
            text = text,
            style = style.copy(fontSize = fittingSize),
            maxLines = 1,
            softWrap = false,
            textAlign = textAlign,
        )
    }
}

/**
 * Computes the largest font size (between [minFontSize] and [maxFontSize]) at which
 * [text] rendered in [style] fits within [maxWidthPx]. Measures synchronously via
 * `TextMeasurer` so there's no resize flicker on first draw.
 */
@Composable
fun rememberFittingFontSize(
    text: String,
    maxWidthPx: Int,
    maxFontSize: TextUnit,
    minFontSize: TextUnit,
    style: TextStyle,
): TextUnit {
    val measurer = rememberTextMeasurer()
    return remember(text, maxWidthPx, maxFontSize, minFontSize, style) {
        if (maxWidthPx <= 0) return@remember maxFontSize
        var size = maxFontSize.value
        val floor = minFontSize.value
        while (size > floor) {
            val layout = measurer.measure(
                text = text,
                style = style.copy(fontSize = size.sp),
                constraints = Constraints(maxWidth = maxWidthPx),
                softWrap = false,
                maxLines = 1,
            )
            if (!layout.hasVisualOverflow) break
            size *= 0.92f
        }
        size.coerceAtLeast(floor).sp
    }
}

package com.moo.beans.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import com.moo.beans.util.toFixed2

private val MoneyRegex = Regex("""^\d*\.?\d{0,2}$""")
private val MaxFontSize = 60.sp
private val MinFontSize = 28.sp

/**
 * BlaBlaCar-style filled tonal money input. Big centered text inside a soft rounded container.
 * Shows a `$0.00` placeholder when empty; once the user types, a `$` prefix appears inline.
 *
 * Font size auto-shrinks if the value (or placeholder) would overflow the box — important for
 * users with large system font scales.
 */
@Composable
fun BigMoneyField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "$0.00",
) {
    val baseStyle: TextStyle = LocalTextStyle.current.copy(
        fontWeight = FontWeight.Black,
        textAlign = TextAlign.Center,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    val dollarPrefix = remember {
        VisualTransformation { input ->
            if (input.text.isEmpty()) {
                TransformedText(input, OffsetMapping.Identity)
            } else {
                val transformed = AnnotatedString("$" + input.text)
                val mapping = object : OffsetMapping {
                    override fun originalToTransformed(offset: Int) = offset + 1
                    override fun transformedToOriginal(offset: Int) = (offset - 1).coerceAtLeast(0)
                }
                TransformedText(transformed, mapping)
            }
        }
    }
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(horizontal = 24.dp, vertical = 40.dp),
        contentAlignment = Alignment.Center,
    ) {
        val maxWidthPx = with(LocalDensity.current) { maxWidth.toPx().toInt() }
        // Size text against the widest of placeholder vs current value so the box doesn't jump
        // as the user types — the cursor and digits stay at one consistent size per layout.
        val measurementText = listOf(placeholder, "$" + value.ifEmpty { "0.00" })
            .maxBy { it.length }
        val fittingSize = rememberFittingFontSize(
            text = measurementText,
            maxWidthPx = maxWidthPx,
            maxFontSize = MaxFontSize,
            minFontSize = MinFontSize,
            style = baseStyle,
        )
        // The cursor's height tracks the layout's line height, not the font size. By default
        // lineHeight ≈ 1.2 × fontSize (font ascent + descent), so a 60sp Black cursor looks like
        // a tall slash above and below the centered digits. Forcing lineHeight = fontSize and
        // trimming the line padding to the centre constrains the cursor to ~font-size height.
        val displayStyle = baseStyle.copy(
            fontSize = fittingSize,
            lineHeight = fittingSize,
            lineHeightStyle = LineHeightStyle(
                alignment = LineHeightStyle.Alignment.Center,
                trim = LineHeightStyle.Trim.Both,
            ),
        )
        val placeholderStyle = displayStyle.copy(
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
        )
        val cursor = SolidColor(MaterialTheme.colorScheme.primary)
        // Track focus so we only reformat on an actual focus-loss transition. Without this guard,
        // onFocusChanged fires once on initial composition (isFocused = false) and reformats a
        // pre-filled value, spuriously mutating the hoisted state before the user touches anything.
        var wasFocused by remember { mutableStateOf(false) }
        BasicTextField(
            value = value,
            onValueChange = { raw ->
                if (raw.isEmpty() || (raw.length <= 10 && raw.matches(MoneyRegex))) {
                    onValueChange(raw)
                }
            },
            singleLine = true,
            textStyle = displayStyle,
            cursorBrush = cursor,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            visualTransformation = dollarPrefix,
            decorationBox = { innerTextField ->
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    if (value.isEmpty()) {
                        Text(text = placeholder, style = placeholderStyle)
                    }
                    innerTextField()
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { focusState ->
                    if (wasFocused && !focusState.isFocused && value.isNotEmpty()) {
                        onValueChange((value.toDoubleOrNull() ?: 0.0).toFixed2())
                    }
                    wasFocused = focusState.isFocused
                },
        )
    }
}

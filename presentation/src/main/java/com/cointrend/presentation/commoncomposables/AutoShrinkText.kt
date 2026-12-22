package com.cointrend.presentation.commoncomposables

import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.sp

/** Smallest size a value is shrunk to; below it the text is cut off with an ellipsis. */
private val MinFontSize = 10.sp

/**
 * One line of text that gets smaller instead of being cut off when it doesn't fit, e.g. long
 * values with large system fonts. It is drawn only once the size fits, so it doesn't flicker.
 */
@Composable
fun AutoShrinkText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
    fontWeight: FontWeight? = null,
    textAlign: TextAlign? = null
) {
    val baseFontSize: TextUnit = if (style.fontSize.isSpecified) style.fontSize else 14.sp
    var fontSize by remember(text, baseFontSize) { mutableStateOf(baseFontSize) }
    var isReady by remember(text, baseFontSize) { mutableStateOf(false) }

    Text(
        text = text,
        modifier = modifier.drawWithContent { if (isReady) drawContent() },
        style = style,
        color = color,
        fontSize = fontSize,
        fontWeight = fontWeight,
        textAlign = textAlign,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
        onTextLayout = { result ->
            if (result.didOverflowWidth && fontSize > MinFontSize) {
                fontSize = maxOf(MinFontSize, fontSize * 0.9f)
            } else {
                isReady = true
            }
        }
    )
}

private fun maxOf(a: TextUnit, b: TextUnit): TextUnit = if (a.value >= b.value) a else b

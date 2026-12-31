package com.ronnyapps.ronnybrowser.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import com.ronnyapps.ronnybrowser.ui.theme.RonnyMotion

/**
 * NumberFlow-inspired rolling odometer text composable.
 * Animates ONLY the digits/characters that actually change with GPU vertical slide + fade
 * and enforces tabular numerals (`tnum`) to guarantee zero horizontal jitter.
 */
@Composable
fun RollingNumberText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontWeight: FontWeight? = null,
    style: TextStyle = LocalTextStyle.current,
    maxLines: Int = 1
) {
    val previousTextRef = remember { mutableStateOf(text) }
    val previousText = previousTextRef.value

    val mergedStyle = remember(style, fontSize, fontWeight, color) {
        style.merge(
            TextStyle(
                color = color,
                fontSize = fontSize,
                fontWeight = fontWeight,
                fontFeatureSettings = "tnum"
            )
        )
    }

    // Align numeric comparison right-to-left when lengths match or differ slightly
    Row(
        modifier = modifier
            .animateContentSize(animationSpec = RonnyMotion.weightedIntSize())
            .clipToBounds(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val len = text.length
        for (i in 0 until len) {
            val ch = text[i]
            val revIdx = len - 1 - i
            val prevIdx = previousText.length - 1 - revIdx
            val prevChar = if (prevIdx in previousText.indices) previousText[prevIdx] else ch
            val slotKey = if (ch.isDigit() || prevChar.isDigit()) "d_$revIdx" else "c_${i}_$ch"

            androidx.compose.runtime.key(slotKey) {
                if (ch.isDigit()) {
                    val directionUp = ch >= prevChar
                    AnimatedContent(
                        targetState = ch,
                        transitionSpec = {
                            val dir = if (directionUp) 1 else -1
                            (slideInVertically(animationSpec = RonnyMotion.impactIntOffset()) { h -> (h * 0.85f * dir).toInt() } +
                                fadeIn(animationSpec = RonnyMotion.SmoothEase)) togetherWith
                                (slideOutVertically(animationSpec = RonnyMotion.impactIntOffset()) { h -> (-h * 0.85f * dir).toInt() } +
                                    fadeOut(animationSpec = RonnyMotion.SmoothEase))
                        },
                        label = "odometer_digit"
                    ) { digit ->
                        Text(
                            text = digit.toString(),
                            style = mergedStyle,
                            maxLines = maxLines,
                            softWrap = false
                        )
                    }
                } else {
                    Text(
                        text = ch.toString(),
                        style = mergedStyle,
                        maxLines = maxLines,
                        softWrap = false
                    )
                }
            }
        }
    }

    SideEffect {
        previousTextRef.value = text
    }
}

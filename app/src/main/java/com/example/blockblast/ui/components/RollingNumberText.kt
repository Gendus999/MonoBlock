package com.example.blockblast.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import java.text.NumberFormat
import java.util.Locale

private val RollEaseOut = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

/**
 * Displays an integer where each digit smoothly rolls vertically (odometer style)
 * when its value changes. Uses tabular numerals to prevent horizontal jitter.
 */
@Composable
fun RollingNumberText(
    value: Int,
    color: Color,
    fontSize: TextUnit,
    fontWeight: FontWeight,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    durationMillis: Int = 340,
    modifier: Modifier = Modifier
) {
    val formatter = remember { NumberFormat.getIntegerInstance(Locale.US) }
    val formatted = formatter.format(value)

    var lastValue by remember { mutableIntStateOf(value) }
    var isIncreasing by remember { mutableStateOf(true) }
    if (value != lastValue) {
        isIncreasing = value >= lastValue
        lastValue = value
    }
    val currentDirection by rememberUpdatedState(isIncreasing)

    val textStyle = remember(color, fontSize, fontWeight, letterSpacing) {
        TextStyle(
            color = color,
            fontSize = fontSize,
            fontWeight = fontWeight,
            letterSpacing = letterSpacing,
            fontFeatureSettings = "tnum"
        )
    }

    Row(
        modifier = modifier.animateContentSize(
            animationSpec = tween(durationMillis = 220, easing = RollEaseOut)
        ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (i in formatted.indices) {
            val char = formatted[i]
            val placeFromRight = formatted.length - 1 - i
            key(placeFromRight) {
                if (char.isDigit()) {
                    AnimatedContent(
                        targetState = char,
                        transitionSpec = {
                            val up = currentDirection
                            val slideSpec = tween<androidx.compose.ui.unit.IntOffset>(
                                durationMillis = durationMillis,
                                easing = RollEaseOut
                            )
                            val fadeInSpec = tween<Float>(
                                durationMillis = (durationMillis * 0.72f).toInt(),
                                easing = RollEaseOut
                            )
                            val fadeOutSpec = tween<Float>(
                                durationMillis = (durationMillis * 0.58f).toInt(),
                                easing = RollEaseOut
                            )
                            val enter = slideInVertically(animationSpec = slideSpec) { height ->
                                if (up) height else -height
                            } + fadeIn(animationSpec = fadeInSpec)
                            val exit = slideOutVertically(animationSpec = slideSpec) { height ->
                                if (up) -height else height
                            } + fadeOut(animationSpec = fadeOutSpec)
                            enter togetherWith exit
                        },
                        modifier = Modifier.clipToBounds(),
                        label = "digit_roll_$placeFromRight"
                    ) { targetChar ->
                        Text(
                            text = targetChar.toString(),
                            style = textStyle,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                } else {
                    Text(
                        text = char.toString(),
                        style = textStyle,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

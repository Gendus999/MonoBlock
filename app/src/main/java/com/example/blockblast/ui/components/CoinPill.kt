package com.example.blockblast.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.NumberFormat
import java.util.Locale

@Composable
fun WhiteCoinIcon(
    modifier: Modifier = Modifier,
    size: Dp = 18.dp,
    coinColor: Color = Color.White,
    innerAccentColor: Color = Color(0xFF0A0A0F)
) {
    Canvas(modifier = modifier.size(size)) {
        val diameter = minOf(this.size.width, this.size.height)
        val radius = diameter / 2f
        val center = Offset(this.size.width / 2f, this.size.height / 2f)

        // Outer solid coin face
        drawCircle(
            color = coinColor,
            radius = radius,
            center = center
        )

        // Inner engraved ring
        drawCircle(
            color = innerAccentColor.copy(alpha = 0.72f),
            radius = radius * 0.70f,
            center = center,
            style = Stroke(width = (diameter * 0.08f).coerceAtLeast(1.2f))
        )

        // Crisp minimalist inner diamond emblem
        val d = radius * 0.36f
        val diamond = Path().apply {
            moveTo(center.x, center.y - d)
            lineTo(center.x + d * 0.85f, center.y)
            lineTo(center.x, center.y + d)
            lineTo(center.x - d * 0.85f, center.y)
            close()
        }
        drawPath(
            path = diamond,
            color = innerAccentColor.copy(alpha = 0.85f)
        )

        // Subtle top-left specular glint
        drawRoundRect(
            color = Color.White.copy(alpha = if (coinColor == Color.White) 0.35f else 0.2f),
            topLeft = Offset(center.x - radius * 0.35f, center.y - radius * 0.88f),
            size = Size(radius * 0.7f, radius * 0.14f),
            cornerRadius = CornerRadius(radius * 0.07f, radius * 0.07f)
        )
    }
}

@Composable
fun CoinPill(
    coins: Int,
    modifier: Modifier = Modifier,
    coinSize: Dp = 18.dp,
    fontSize: TextUnit = 13.sp,
    containerColor: Color = Color(0xFF14141D),
    borderColor: Color = Color(0xFF2B2B3A),
    contentColor: Color = Color.White
) {
    val formatter = NumberFormat.getIntegerInstance(Locale.US)

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(containerColor)
            .border(1.dp, borderColor, RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag("coin_pill"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        WhiteCoinIcon(
            size = coinSize,
            coinColor = contentColor,
            innerAccentColor = containerColor
        )
        Text(
            text = formatter.format(coins),
            color = contentColor,
            fontSize = fontSize,
            fontWeight = FontWeight.Black,
            letterSpacing = 0.3.sp,
            modifier = Modifier.testTag("coin_count_text")
        )
    }
}

package com.example.blockblast.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.blockblast.model.DEFAULT_GRID_BORDER_OPACITY
import kotlin.math.roundToInt

@Composable
fun GridOutlineSliderCard(
    opacity: Int,
    onOpacityChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val clamped = opacity.coerceIn(0, 100)
    val subtitle = when (clamped) {
        0 -> "Outline hidden"
        DEFAULT_GRID_BORDER_OPACITY -> "Default visibility"
        100 -> "Full white outline"
        else -> "Board cell outline visibility"
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF13131B))
            .border(1.dp, Color(0xFF282838), RoundedCornerShape(16.dp))
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("grid_outline_slider_card")
    ) {
        // Header row: icon + title/subtitle + mini live preview + percentage badge
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.GridView,
                    contentDescription = null,
                    tint = if (clamped > 0) Color.White else Color(0xFF7A7A88),
                    modifier = Modifier.size(20.dp)
                )
                Column {
                    Text(
                        text = "Grid Cell Outline",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = subtitle,
                        color = Color(0xFFA0A0B0),
                        fontSize = 11.sp,
                        lineHeight = 14.sp
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Live 2x2 mini preview reflecting the exact outline alpha
                Canvas(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFF0C0C10))
                ) {
                    val gap = 2.dp.toPx()
                    val pad = 2.dp.toPx()
                    val cell = (size.width - pad * 2f - gap) / 2f
                    val alpha = clamped / 100f
                    val radius = CornerRadius(2.5.dp.toPx(), 2.5.dp.toPx())
                    for (r in 0..1) {
                        for (c in 0..1) {
                            val topLeft = Offset(pad + c * (cell + gap), pad + r * (cell + gap))
                            drawRoundRect(
                                color = Color(0xFF14141E),
                                topLeft = topLeft,
                                size = Size(cell, cell),
                                cornerRadius = radius
                            )
                            if (alpha > 0f) {
                                drawRoundRect(
                                    color = Color.White.copy(alpha = alpha),
                                    topLeft = topLeft,
                                    size = Size(cell, cell),
                                    cornerRadius = radius,
                                    style = Stroke(width = 1.dp.toPx())
                                )
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF0A0A10))
                        .border(1.dp, Color(0xFF2B2B3C), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "$clamped%",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier.testTag("grid_outline_value_text")
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Controls row: Thick < button | Smooth 0..100 slider (step 1) | Thick > button
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            ThickChevronButton(
                pointsRight = false,
                enabled = clamped > 0,
                contentDescription = "Decrease grid outline by 1",
                onClick = { onOpacityChange((clamped - 1).coerceAtLeast(0)) },
                testTag = "grid_outline_decrease_button"
            )

            Slider(
                value = clamped.toFloat(),
                onValueChange = { raw ->
                    val stepped = raw.roundToInt().coerceIn(0, 100)
                    if (stepped != clamped) {
                        onOpacityChange(stepped)
                    }
                },
                valueRange = 0f..100f,
                colors = SliderDefaults.colors(
                    thumbColor = Color.White,
                    activeTrackColor = Color.White,
                    inactiveTrackColor = Color(0xFF262634)
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("grid_outline_slider")
            )

            ThickChevronButton(
                pointsRight = true,
                enabled = clamped < 100,
                contentDescription = "Increase grid outline by 1",
                onClick = { onOpacityChange((clamped + 1).coerceAtMost(100)) },
                testTag = "grid_outline_increase_button"
            )
        }
    }
}

@Composable
private fun ThickChevronButton(
    pointsRight: Boolean,
    enabled: Boolean,
    contentDescription: String,
    onClick: () -> Unit,
    testTag: String
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (enabled) Color(0xFF1A1A26) else Color(0xFF0E0E15))
            .border(
                width = 1.dp,
                color = if (enabled) Color(0xFF333348) else Color(0xFF1E1E2A),
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            )
            .semantics { this.contentDescription = contentDescription }
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        val tint = if (enabled) Color.White else Color(0xFF4A4A5C)
        Canvas(modifier = Modifier.size(16.dp)) {
            val w = size.width
            val h = size.height
            val path = Path().apply {
                if (pointsRight) {
                    // Thick ">"
                    moveTo(w * 0.28f, h * 0.14f)
                    lineTo(w * 0.74f, h * 0.50f)
                    lineTo(w * 0.28f, h * 0.86f)
                } else {
                    // Thick "<"
                    moveTo(w * 0.72f, h * 0.14f)
                    lineTo(w * 0.26f, h * 0.50f)
                    lineTo(w * 0.72f, h * 0.86f)
                }
            }
            drawPath(
                path = path,
                color = tint,
                style = Stroke(
                    width = 3.8.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
        }
    }
}

package com.saqr.nazzil.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.saqr.nazzil.ui.theme.LocalNazzilColors

/**
 * Warm paper backdrop with a quiet editorial motif: concentric ink arcs in one corner
 * and a small dot grid in the other. Drawn once per screen; low alpha keeps content first.
 */
@Composable
fun PaperBackground(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val colors = LocalNazzilColors.current
    val background = MaterialTheme.colorScheme.background
    val spark = MaterialTheme.colorScheme.tertiary
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Box(modifier = modifier.fillMaxSize().background(background)) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val ink = colors.pattern
            val arcX = if (rtl) w * 0.04f else w * 0.96f
            val arcY = h * 0.03f
            val baseRadius = size.minDimension * 0.22f
            for (i in 1..5) {
                val r = baseRadius + i * size.minDimension * 0.105f
                drawArc(
                    color = ink.copy(alpha = 0.052f),
                    startAngle = if (rtl) 0f else 90f,
                    sweepAngle = 90f,
                    useCenter = false,
                    topLeft = Offset(arcX - r, arcY - r),
                    size = Size(r * 2f, r * 2f),
                    style = Stroke(width = 1.4.dp.toPx()),
                )
            }
            val dotX = if (rtl) w * 0.82f else w * 0.18f
            val dotY = h * 0.80f
            val step = 19.dp.toPx()
            val direction = if (rtl) -1f else 1f
            for (row in 0..3) {
                for (col in 0..4) {
                    drawCircle(
                        color = ink.copy(alpha = 0.085f),
                        radius = 2.1.dp.toPx(),
                        center = Offset(dotX + col * step * direction, dotY + row * step),
                    )
                }
            }
            // A lone saffron dot as a small spark near the dot grid.
            drawCircle(
                color = spark.copy(alpha = 0.35f),
                radius = 3.2.dp.toPx(),
                center = Offset(dotX - step * direction, dotY - step),
            )
        }
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopStart) { content() }
    }
}

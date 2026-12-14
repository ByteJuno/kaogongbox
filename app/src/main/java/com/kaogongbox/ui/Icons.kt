package com.kaogongbox.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun BackChevronIcon(
    tint: Color = BoxColors.InkPrimary,
    size: Dp = 20.dp
) {
    Canvas(modifier = Modifier.size(size)) {
        val stroke = Stroke(width = this.size.minDimension * 0.11f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val path = Path().apply {
            moveTo(this@Canvas.size.width * 0.65f, this@Canvas.size.height * 0.22f)
            lineTo(this@Canvas.size.width * 0.32f, this@Canvas.size.height * 0.50f)
            lineTo(this@Canvas.size.width * 0.65f, this@Canvas.size.height * 0.78f)
        }
        drawPath(path, color = tint, style = stroke)
    }
}

@Composable
fun RestartArrowIcon(
    tint: Color = BoxColors.InkPrimary,
    size: Dp = 18.dp
) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val strokeWidth = w * 0.11f
        val inset = w * 0.16f
        drawArc(
            color = tint,
            startAngle = -45f,
            sweepAngle = 285f,
            useCenter = false,
            topLeft = Offset(inset, inset),
            size = androidx.compose.ui.geometry.Size(w - inset * 2f, h - inset * 2f),
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
        )
        // Arrow head near top-right
        val tipX = w * 0.80f
        val tipY = h * 0.30f
        val head = Path().apply {
            moveTo(tipX - w * 0.16f, tipY - h * 0.04f)
            lineTo(tipX, tipY)
            lineTo(tipX - w * 0.03f, tipY - h * 0.16f)
        }
        drawPath(
            head,
            color = tint,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
fun SettingsGearIcon(
    tint: Color = BoxColors.InkPrimary,
    size: Dp = 20.dp
) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h / 2f
        val strokeWidth = w * 0.10f
        drawCircle(
            color = tint,
            radius = w * 0.18f,
            center = Offset(cx, cy),
            style = Stroke(width = strokeWidth)
        )
        drawCircle(
            color = tint,
            radius = w * 0.34f,
            center = Offset(cx, cy),
            style = Stroke(width = strokeWidth)
        )
        // 4 subtle cardinal notches
        val notchInner = w * 0.34f
        val notchOuter = w * 0.44f
        val dirs = listOf(
            Offset(0f, -1f), Offset(0f, 1f), Offset(-1f, 0f), Offset(1f, 0f),
            Offset(0.707f, -0.707f), Offset(-0.707f, 0.707f),
            Offset(-0.707f, -0.707f), Offset(0.707f, 0.707f)
        )
        for (d in dirs) {
            drawLine(
                color = tint,
                start = Offset(cx + d.x * notchInner, cy + d.y * notchInner),
                end = Offset(cx + d.x * notchOuter, cy + d.y * notchOuter),
                strokeWidth = strokeWidth,
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
fun CloseCrossIcon(
    tint: Color = BoxColors.InkSecondary,
    size: Dp = 18.dp
) {
    Canvas(modifier = Modifier.size(size)) {
        val strokeWidth = this.size.minDimension * 0.12f
        val p1 = this.size.width * 0.25f
        val p2 = this.size.width * 0.75f
        drawLine(tint, Offset(p1, p1), Offset(p2, p2), strokeWidth = strokeWidth, cap = StrokeCap.Round)
        drawLine(tint, Offset(p2, p1), Offset(p1, p2), strokeWidth = strokeWidth, cap = StrokeCap.Round)
    }
}

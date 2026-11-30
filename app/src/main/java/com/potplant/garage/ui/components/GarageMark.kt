package com.potplant.garage.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke

/** Premium metallic G mark on a subtle midnight glass tile. */
@Composable
fun GarageMark(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.aspectRatio(1f)) {
        val scale = size.minDimension / 108f
        val left = (size.width - 108f * scale) / 2f
        val top = (size.height - 108f * scale) / 2f
        fun p(x: Float, y: Float) = Offset(left + x * scale, top + y * scale)

        val card = Path().apply {
            moveTo(p(31f, 10f).x, p(31f, 10f).y)
            lineTo(p(77f, 10f).x, p(77f, 10f).y)
            cubicTo(p(88.6f, 10f).x, p(88.6f, 10f).y, p(98f, 19.4f).x, p(98f, 19.4f).y, p(98f, 31f).x, p(98f, 31f).y)
            lineTo(p(98f, 77f).x, p(98f, 77f).y)
            cubicTo(p(98f, 88.6f).x, p(98f, 88.6f).y, p(88.6f, 98f).x, p(88.6f, 98f).y, p(77f, 98f).x, p(77f, 98f).y)
            lineTo(p(31f, 98f).x, p(31f, 98f).y)
            cubicTo(p(19.4f, 98f).x, p(19.4f, 98f).y, p(10f, 88.6f).x, p(10f, 88.6f).y, p(10f, 77f).x, p(10f, 77f).y)
            lineTo(p(10f, 31f).x, p(10f, 31f).y)
            cubicTo(p(10f, 19.4f).x, p(10f, 19.4f).y, p(19.4f, 10f).x, p(19.4f, 10f).y, p(31f, 10f).x, p(31f, 10f).y)
            close()
        }

        drawPath(
            card,
            Brush.linearGradient(listOf(Color(0xFF151B21), Color(0xFF0D1217)), p(20f, 15f), p(90f, 95f))
        )
        drawPath(
            card,
            Brush.linearGradient(listOf(Color(0xFF263A3D), Color(0xFF172126), Color(0xFF102B2A)), p(12f, 12f), p(96f, 96f)),
            style = Stroke(width = scale)
        )

        val glyph = Path().apply {
            moveTo(p(74f, 35f).x, p(74f, 35f).y)
            cubicTo(p(69f, 30f).x, p(69f, 30f).y, p(63f, 28f).x, p(63f, 28f).y, p(55f, 28f).x, p(55f, 28f).y)
            cubicTo(p(39f, 28f).x, p(39f, 28f).y, p(29f, 39f).x, p(29f, 39f).y, p(29f, 54f).x, p(29f, 54f).y)
            cubicTo(p(29f, 69f).x, p(29f, 69f).y, p(39f, 80f).x, p(39f, 80f).y, p(55f, 80f).x, p(55f, 80f).y)
            lineTo(p(65f, 80f).x, p(65f, 80f).y)
            cubicTo(p(74f, 80f).x, p(74f, 80f).y, p(78f, 75f).x, p(78f, 75f).y, p(78f, 66f).x, p(78f, 66f).y)
            lineTo(p(78f, 58f).x, p(78f, 58f).y)
            lineTo(p(58f, 58f).x, p(58f, 58f).y)
        }
        drawPath(
            glyph,
            Brush.linearGradient(listOf(Color.White, Color(0xFFE7ECF3), Color(0xFFAEBBD0)), p(30f, 30f), p(80f, 80f)),
            style = Stroke(width = 6f * scale, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

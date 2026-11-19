package com.boho.vestire.ui.components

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
import androidx.compose.ui.unit.dp

/** Ojito dibujado a mano. `tachado = true` le pone la rayita (montos ocultos). */
@Composable
fun IconoOjo(tachado: Boolean, color: Color, modifier: Modifier = Modifier.size(24.dp)) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val grosor = 1.8.dp.toPx()
        val contorno = Path().apply {
            moveTo(w * 0.05f, h * 0.5f)
            quadraticBezierTo(w * 0.5f, h * 0.02f, w * 0.95f, h * 0.5f)
            quadraticBezierTo(w * 0.5f, h * 0.98f, w * 0.05f, h * 0.5f)
            close()
        }
        drawPath(contorno, color, style = Stroke(width = grosor, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawCircle(color, radius = w * 0.14f, center = center)
        if (tachado) {
            drawLine(color, Offset(w * 0.15f, h * 0.88f), Offset(w * 0.85f, h * 0.12f), strokeWidth = grosor, cap = StrokeCap.Round)
        }
    }
}
package com.manish.edgelightning.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

/** Hue = angle, saturation = distance from centre. Brightness is dimmed by [value]. */
@Composable
fun ColorWheel(
    hue: Float,
    sat: Float,
    value: Float,
    onChange: (hue: Float, sat: Float) -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier
) {
    var size by remember { mutableStateOf(IntSize.Zero) }
    val change by rememberUpdatedState(onChange)
    val finish by rememberUpdatedState(onFinish)

    fun pick(p: Offset) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = min(cx, cy)
        if (r <= 0f) return
        val dx = p.x - cx
        val dy = p.y - cy
        val s = (hypot(dx, dy) / r).coerceIn(0f, 1f)
        var deg = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
        if (deg < 0f) deg += 360f
        change(deg, s)
    }

    Canvas(
        modifier
            .onSizeChanged { size = it }
            .pointerInput(Unit) {
                detectTapGestures(onTap = { pick(it); finish() })
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { pick(it) },
                    onDrag = { change, _ -> pick(change.position) },
                    onDragEnd = { finish() },
                    onDragCancel = { finish() }
                )
            }
    ) {
        val c = center
        val r = min(this.size.width, this.size.height) / 2f
        drawCircle(
            brush = Brush.sweepGradient(
                listOf(Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red),
                center = c
            ),
            radius = r, center = c
        )
        drawCircle(
            brush = Brush.radialGradient(listOf(Color.White, Color.Transparent), center = c, radius = r),
            radius = r, center = c
        )
        drawCircle(color = Color.Black.copy(alpha = (1f - value).coerceIn(0f, 1f)), radius = r, center = c)
        val rad = Math.toRadians(hue.toDouble())
        val p = Offset(c.x + (cos(rad) * sat * r).toFloat(), c.y + (sin(rad) * sat * r).toFloat())
        // hairline rim, then a selector ring that shows the exact colour being picked
        drawCircle(Color.White.copy(alpha = 0.12f), radius = r, center = c, style = Stroke(width = 1.dp.toPx()))
        val picked = Color.hsv(hue.coerceIn(0f, 360f), sat.coerceIn(0f, 1f), value.coerceIn(0f, 1f))
        drawCircle(Color.Black.copy(alpha = 0.35f), radius = 17.dp.toPx(), center = p)
        drawCircle(Color.White, radius = 14.dp.toPx(), center = p)
        drawCircle(picked, radius = 11.dp.toPx(), center = p)
        drawCircle(Color.Black.copy(alpha = 0.25f), radius = 11.dp.toPx(), center = p, style = Stroke(width = 1.dp.toPx()))
    }
}

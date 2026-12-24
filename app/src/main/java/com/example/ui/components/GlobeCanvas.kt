package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import com.example.ui.theme.BrightCyan
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldAccent
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun InteractiveGlobeCanvas(modifier: Modifier = Modifier) {
    var dragYaw by remember { mutableFloatStateOf(0f) }
    var dragPitch by remember { mutableFloatStateOf(0.28f) }

    val transition = rememberInfiniteTransition(label = "globe_rotation")
    val autoAngle by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 18_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "globe_angle"
    )
    val orbitAngle by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7_500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbit_angle"
    )

    Canvas(
        modifier = modifier.pointerInput(Unit) {
            detectDragGestures { change, dragAmount ->
                change.consume()
                dragYaw += dragAmount.x * 0.008f
                dragPitch = (dragPitch + dragAmount.y * 0.005f).coerceIn(-0.85f, 0.85f)
            }
        }
    ) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val radius = size.minDimension * 0.36f
        val yaw = autoAngle + dragYaw
        val pitch = dragPitch

        // Ambient radial cyan glow
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(ElectricCyan.copy(alpha = 0.24f), Color.Transparent),
                center = Offset(cx, cy),
                radius = radius * 1.48f
            ),
            radius = radius * 1.48f,
            center = Offset(cx, cy)
        )

        val latBands = 10
        val lonSteps = 22
        val cosP = cos(pitch)
        val sinP = sin(pitch)

        for (i in 1 until latBands) {
            val phi = -PI / 2.0 + (PI * i / latBands)
            val cosPhi = cos(phi)
            val sinPhi = sin(phi)

            for (j in 0 until lonSteps) {
                val theta = (2.0 * PI * j / lonSteps) + yaw
                val x0 = cosPhi * cos(theta)
                val y0 = sinPhi
                val z0 = cosPhi * sin(theta)

                // Pitch rotation
                val y1 = y0 * cosP - z0 * sinP
                val z1 = y0 * sinP + z0 * cosP

                val depth = ((z1 + 1.0) / 2.0).toFloat()
                val scale = 0.65f + 0.35f * depth
                val px = cx + (x0 * radius).toFloat()
                val py = cy + (y1 * radius).toFloat()

                val nodeColor = if ((i + j) % 5 == 0) EmeraldAccent else BrightCyan
                drawCircle(
                    color = nodeColor.copy(alpha = (0.12f + 0.82f * depth).coerceIn(0f, 1f)),
                    radius = (1.6f + 2.8f * scale).coerceAtLeast(1.2f),
                    center = Offset(px, py)
                )
            }
        }

        // Two orbiting satellite rings
        val sat1X = cx + cos(orbitAngle) * radius * 1.24f
        val sat1Y = cy + sin(orbitAngle) * radius * 0.42f
        val sat2X = cx + cos(-orbitAngle * 1.35f + 1.2f) * radius * 1.18f
        val sat2Y = cy + sin(-orbitAngle * 1.35f + 1.2f) * radius * 0.56f

        drawCircle(color = ElectricCyan.copy(alpha = 0.25f), radius = radius * 1.22f, center = Offset(cx, cy), style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1f))
        drawCircle(color = BrightCyan.copy(alpha = 0.35f), radius = 10f, center = Offset(sat1X, sat1Y))
        drawCircle(color = Color.White, radius = 4f, center = Offset(sat1X, sat1Y))

        drawCircle(color = EmeraldAccent.copy(alpha = 0.35f), radius = 9f, center = Offset(sat2X, sat2Y))
        drawCircle(color = EmeraldAccent, radius = 4f, center = Offset(sat2X, sat2Y))
    }
}

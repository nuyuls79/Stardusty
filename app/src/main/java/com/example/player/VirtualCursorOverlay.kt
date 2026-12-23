package com.example.player

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.ui.theme.NebulaCyan
import com.example.ui.theme.StardustGold
import com.example.ui.theme.StardustObsidian

@Composable
fun VirtualCursorOverlay(
    cursorX: Float,
    cursorY: Float,
    visible: Boolean,
    clickPulseId: Long,
    modifier: Modifier = Modifier,
) {
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = spring(stiffness = 500f),
        label = "cursorAlpha",
    )
    if (alpha <= 0.01f) return

    // Toggle ring radius slightly when click pulse ID updates for snappy visual tap feedback
    val pulseRadius by animateFloatAsState(
        targetValue = if (clickPulseId % 2L == 0L) 20f else 28f,
        animationSpec = spring(stiffness = 700f),
        label = "cursorPulse",
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        val pos = Offset(
            x = cursorX.coerceIn(0f, size.width),
            y = cursorY.coerceIn(0f, size.height),
        )
        val outerHaloPx = 18.dp.toPx()
        val ringPx = (pulseRadius * 0.52f).dp.toPx()
        val corePx = 5.5.dp.toPx()

        // Soft glowing aura so the pointer stands out over bright AND dark movie scenes
        drawCircle(
            color = StardustGold.copy(alpha = 0.20f * alpha),
            radius = outerHaloPx,
            center = pos,
        )
        drawCircle(
            color = NebulaCyan.copy(alpha = 0.85f * alpha),
            radius = ringPx,
            center = pos,
            style = Stroke(width = 2.dp.toPx()),
        )

        // Crisp dark outline + bright Stardust gold center dot
        drawCircle(
            color = StardustObsidian.copy(alpha = 0.9f * alpha),
            radius = corePx + 2.dp.toPx(),
            center = pos,
        )
        drawCircle(
            color = StardustGold.copy(alpha = alpha),
            radius = corePx,
            center = pos,
        )

        // Small directional pointer tip anchored at exact click coordinate
        val tipPath = Path().apply {
            moveTo(pos.x, pos.y)
            lineTo(pos.x + 14.dp.toPx(), pos.y + 6.dp.toPx())
            lineTo(pos.x + 7.dp.toPx(), pos.y + 14.dp.toPx())
            close()
        }
        drawPath(
            path = tipPath,
            color = Color.White.copy(alpha = 0.92f * alpha),
        )
        drawPath(
            path = tipPath,
            color = StardustObsidian.copy(alpha = 0.85f * alpha),
            style = Stroke(width = 1.2.dp.toPx()),
        )
    }
}

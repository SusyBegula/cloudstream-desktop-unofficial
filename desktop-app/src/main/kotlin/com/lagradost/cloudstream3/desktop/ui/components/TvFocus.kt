package com.lagradost.cloudstream3.desktop.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lagradost.cloudstream3.desktop.ui.theme.LocalTvMode

/** Draw inside the bounds so a lazy row never clips the focused tile. */
@Composable
fun Modifier.tvFocus(radius: Dp = 12.dp): Modifier {
    if (!LocalTvMode.current) return this
    var focused by remember { mutableStateOf(false) }
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val alpha by animateFloatAsState(if (focused) 1f else if (hovered) .6f else 0f, tween(120))
    return onFocusChanged { focused = it.isFocused }.hoverable(interaction).drawWithContent {
        drawContent()
        val inset = 1.dp.toPx()
        if (alpha > 0f && size.minDimension > 2 * inset) {
            drawRoundRect(
                Color.White.copy(alpha = alpha), Offset(inset, inset),
                Size(size.width - 2 * inset, size.height - 2 * inset),
                CornerRadius((radius.toPx().coerceAtMost(size.minDimension / 2) - inset).coerceAtLeast(0f)), style = Stroke(2 * inset),
            )
        }
    }
}

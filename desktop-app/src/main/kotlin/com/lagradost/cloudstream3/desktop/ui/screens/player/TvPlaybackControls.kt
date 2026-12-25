package com.lagradost.cloudstream3.desktop.ui.screens.player

import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal fun timeLabel(seconds: Long): String {
    val mins = seconds / 60
    return if (mins < 60) "%d:%02d".format(mins, seconds % 60)
    else "%d:%02d:%02d".format(mins / 60, mins % 60, seconds % 60)
}

@Composable
internal fun TvPlaybackControls(
    controls: TvPlaybackState,
    title: String,
    position: Long,
    duration: Long,
    source: Int,
    episode: String? = null,
    fullscreen: Boolean = false,
    perform: (PlaybackAction) -> Unit,
) {
    if (!controls.visible) return
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val compact = maxWidth < 760.dp || maxHeight < 480.dp
        val edge = if (compact) 10.dp else 26.dp
        val step = minOf(if (compact) 47.dp else 59.dp, (maxWidth - edge * 2) / controls.actions.size)
        val button = minOf(step, 48.dp)
        val iconSize = minOf(button * .72f, if (compact) 26.dp else 31.dp)
        val inset = edge + (step - iconSize) / 2
        val selected = controls.selected.takeIf { controls.keyboard }
        var hovered by remember { mutableStateOf<PlaybackAction?>(null) }
        val currentPerform by rememberUpdatedState(perform)

        fun label(action: PlaybackAction) = when (action) {
            PlaybackAction.PLAY -> if (controls.paused) "Play" else "Pause"
            PlaybackAction.MUTE -> if (controls.muted) "Unmute" else "Mute · ${controls.volume}%"
            PlaybackAction.SPEED -> "Speed   ${controls.speed.toDoubleOrNull() ?: 1.0}×"
            PlaybackAction.SOURCE -> "Switch source · ${source + 1}"
            PlaybackAction.FULLSCREEN -> if (fullscreen) "Exit fullscreen" else "Fullscreen"
            else -> action.label
        }

        @Composable
        fun actionButton(action: PlaybackAction) {
            val interaction = remember { MutableInteractionSource() }
            val over by interaction.collectIsHoveredAsState()
            LaunchedEffect(over) {
                if (over) hovered = action else if (hovered == action) hovered = null
            }
            val active = over || selected == action || (controls.menu && action == PlaybackAction.SETTINGS)
            val icon = when {
                action == PlaybackAction.PLAY && !controls.paused -> Icons.Default.Pause
                action == PlaybackAction.MUTE && controls.muted -> Icons.AutoMirrored.Filled.VolumeOff
                action == PlaybackAction.FULLSCREEN && fullscreen -> Icons.Default.FullscreenExit
                else -> action.icon
            }
            Box(Modifier.size(step, button).clickable(interaction, indication = null) {
                controls.activate(action, currentPerform)
            }, contentAlignment = Alignment.Center) {
                Box(Modifier.size(button).background(if (active) Color.White.copy(alpha = .22f) else Color.Transparent, CircleShape),
                    contentAlignment = Alignment.Center) {
                    Icon(icon, label(action), Modifier.size(if (action == PlaybackAction.PLAY) iconSize * 1.18f else iconSize), tint = Color.White)
                }
            }
        }

        Box(Modifier.fillMaxWidth().fillMaxHeight(.16f)
            .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = .56f), Color.Transparent))))
        Box(Modifier.padding(start = edge - 6.dp, top = if (compact) 5.dp else 20.dp)) {
            actionButton(PlaybackAction.BACK)
        }
        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(if (compact) 215.dp else 325.dp)
            .background(Brush.verticalGradient(0f to Color.Transparent, .62f to Color.Black.copy(alpha = .52f),
                1f to Color.Black.copy(alpha = .89f))))
        Column(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(horizontal = edge)
            .padding(bottom = if (compact) 6.dp else 18.dp)) {
            val textInset = inset - edge
            if (!controls.menu || !compact) {
                Column(Modifier.padding(horizontal = textInset).fillMaxWidth(if (controls.menu) .6f else 1f)) {
                    Text(title, color = Color.White, fontSize = if (compact) 21.sp else 28.sp,
                        lineHeight = if (compact) 26.sp else 34.sp, fontWeight = FontWeight.Medium,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                    episode?.let {
                        Text(it, color = Color(0xFFF2F2F2), fontSize = if (compact) 14.sp else 16.sp,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            Spacer(Modifier.height(if (compact) 4.dp else 12.dp))
            Timeline(controls, position, duration, Modifier.fillMaxWidth().padding(horizontal = textInset))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                controls.transport.forEach { actionButton(it) }
                Spacer(Modifier.weight(1f))
                controls.tools.forEach { actionButton(it) }
            }
        }
        if (controls.menu) {
            Box(Modifier.fillMaxSize().clickable(remember { MutableInteractionSource() }, indication = null) { controls.dismissMenu() })
            Column(Modifier.align(Alignment.BottomEnd).padding(end = inset, bottom = if (compact) 88.dp else 120.dp)
                .width(226.dp).clip(RoundedCornerShape(16.dp)).background(Color(0xF216171B)).padding(6.dp)) {
                controls.options.forEach { action ->
                    val interaction = remember { MutableInteractionSource() }
                    val over by interaction.collectIsHoveredAsState()
                    Row(Modifier.fillMaxWidth().height(if (compact) 37.dp else 46.dp).clip(RoundedCornerShape(10.dp))
                        .background(if (selected == action || over) Color.White.copy(alpha = .18f) else Color.Transparent)
                        .clickable(interaction, indication = null) { controls.activate(action, currentPerform) }
                        .padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(action.icon, null, Modifier.size(22.dp), tint = Color.White)
                        Spacer(Modifier.width(12.dp))
                        Text(label(action), color = Color.White, fontSize = 15.sp)
                    }
                }
            }
        } else if (!compact) {
            (selected ?: hovered)?.let { action ->
                val area = when (action) {
                    PlaybackAction.BACK -> Alignment.TopStart
                    in controls.transport -> Alignment.BottomStart
                    else -> Alignment.BottomEnd
                }
                Box(Modifier.align(area).padding(horizontal = inset)
                    .padding(top = 74.dp, bottom = if (area == Alignment.BottomStart) 180.dp else 120.dp)) {
                    Text(label(action), color = Color.White, fontSize = 14.sp, modifier = Modifier
                        .background(Color(0xD916171B), RoundedCornerShape(8.dp)).padding(horizontal = 12.dp, vertical = 6.dp))
                }
            }
        }
    }
}

@Composable
private fun Timeline(controls: TvPlaybackState, position: Long, duration: Long, modifier: Modifier) {
    var preview by remember { mutableStateOf<Float?>(null) }
    val progress = preview ?: if (duration > 0) (position.toFloat() / duration).coerceIn(0f, 1f) else 0f
    val time = if (preview == null) position else (duration * progress).toLong()
    Row(modifier.height(48.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(18.dp)) {
        if (duration <= 0) {
            Text("LIVE", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            return@Row
        }
        Text(timeLabel(time), color = Color.White, fontSize = 15.sp)
        val interaction = remember { MutableInteractionSource() }
        val hovered by interaction.collectIsHoveredAsState()
        Canvas(Modifier.weight(1f).fillMaxHeight().hoverable(interaction).pointerInput(duration) {
            awaitEachGesture {
                val down = awaitFirstDown()
                down.consume()
                controls.dragging = true
                try {
                    preview = (down.position.x / size.width).coerceIn(0f, 1f)
                    val completed = drag(down.id) {
                        it.consume()
                        preview = (it.position.x / size.width).coerceIn(0f, 1f)
                    }
                    if (completed) preview?.let { controls.seekTo(it, duration) }
                } finally {
                    preview = null
                    controls.dragging = false
                }
            }
        }) {
            val active = hovered || preview != null
            val thickness = if (active) 6.dp.toPx() else 4.dp.toPx()
            fun track(fraction: Float, color: Color) {
                drawLine(color, Offset(0f, center.y), Offset(size.width * fraction, center.y), thickness)
            }
            track(1f, Color.White.copy(alpha = .25f))
            track((controls.buffered.toFloat() / duration).coerceIn(0f, 1f), Color.White.copy(alpha = .26f))
            val red = Color(0xFFE52430)
            track(progress, red)
            if (active) drawCircle(red, 7.dp.toPx(), Offset(size.width * progress, center.y))
        }
        Text("-${timeLabel((duration - time).coerceAtLeast(0))}", color = Color.White, fontSize = 15.sp)
    }
}

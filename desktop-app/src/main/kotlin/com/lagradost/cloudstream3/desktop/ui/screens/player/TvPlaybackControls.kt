package com.lagradost.cloudstream3.desktop.ui.screens.player

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

internal enum class PlaybackAction(val label: String, val icon: ImageVector, val command: String? = null) {
    BACK("Back", Icons.AutoMirrored.Filled.ArrowBack),
    RESTART("Restart", Icons.Default.RestartAlt, "seek 0 absolute"),
    REWIND("−10 s", Icons.Default.Replay10, "seek -10 relative"),
    PLAY("Play / pause", Icons.Default.PlayArrow, "cycle pause"),
    FORWARD("+10 s", Icons.Default.Forward10, "seek 10 relative"),
    SPEED("Speed", Icons.Default.Speed, "cycle-values speed 1.0 1.25 1.5 1.75 2.0 0.75"),
    SUBTITLES("Subtitles", Icons.Default.Subtitles, "cycle sub"),
    AUDIO("Audio", Icons.Default.Audiotrack, "cycle audio"),
    RESIZE("Resize", Icons.Default.AspectRatio, "cycle-values panscan 0 1"),
    FULLSCREEN("Fullscreen", Icons.Default.Fullscreen),
    SOURCE("Source", Icons.Default.Dns),
    NEXT("Next", Icons.Default.SkipNext),
}

/** libmpv owns keyboard focus while its native video surface is mounted. */
internal class TvPlaybackState(canSwitch: Boolean, hasNext: Boolean) {
    val actions = PlaybackAction.entries.filter {
        (canSwitch || it != PlaybackAction.SOURCE) && (hasNext || it != PlaybackAction.NEXT)
    }
    var selected by mutableIntStateOf(actions.indexOf(PlaybackAction.PLAY))
    var visible by mutableStateOf(true)
    var interaction by mutableLongStateOf(0)
    var paused by mutableStateOf(false)
    var speed by mutableStateOf("1")
    var command: ((String) -> Unit)? = null

    fun reveal() {
        interaction++
        visible = true
    }

    fun seekTo(fraction: Float, duration: Long) {
        if (duration <= 0L) return
        reveal()
        val seconds = (fraction.coerceIn(0f, 1f) * duration).toLong()
        command?.invoke("seek $seconds absolute")
    }

    fun handles(key: String?): Boolean = when (key) {
        "ENTER", "LEFT", "RIGHT", "UP", "DOWN", "ESC", "BS" -> true
        else -> false
    }

    fun key(key: String, perform: (PlaybackAction) -> Unit): Boolean {
        if (key == "ESC" || key == "BS") {
            if (visible) visible = false else perform(PlaybackAction.BACK)
            return true
        }
        if (!handles(key)) return false
        val wasVisible = visible
        reveal()
        when (key) {
            "UP" -> selected = actions.indexOf(PlaybackAction.PLAY)
            "DOWN" -> if (wasVisible) visible = false
            "LEFT", "RIGHT" -> {
                val delta = if (key == "LEFT") -1 else 1
                selected = (selected + delta).coerceIn(actions.indices)
            }
            "ENTER" -> if (wasVisible) perform(actions[selected]) else selected = actions.indexOf(PlaybackAction.PLAY)
        }
        return true
    }
}

private fun timeLabel(seconds: Long): String {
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
    perform: (PlaybackAction) -> Unit,
) {
    if (!controls.visible) return
    LaunchedEffect(controls.interaction, controls.paused) {
        if (!controls.paused) {
            delay(5000)
            controls.visible = false
        }
    }
    val colors = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().background(colors.background).padding(horizontal = 24.dp, vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis, color = colors.onBackground, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(if (duration > 0) "${timeLabel(position)} / ${timeLabel(duration)}" else "Live", color = colors.onSurfaceVariant, style = MaterialTheme.typography.labelLarge)
        }
        if (duration > 0) {
            Slider(
                value = (position.toFloat() / duration).coerceIn(0f, 1f),
                onValueChange = { controls.seekTo(it, duration) },
                modifier = Modifier.fillMaxWidth().height(32.dp),
                colors = SliderDefaults.colors(inactiveTrackColor = colors.surfaceVariant),
            )
        }
        val state = rememberLazyListState()
        LaunchedEffect(controls.selected) {
            val last = state.layoutInfo.visibleItemsInfo.lastOrNull()
            if (controls.selected <= state.firstVisibleItemIndex || last == null || controls.selected >= last.index) {
                state.scrollToItem((controls.selected - 1).coerceAtLeast(0))
            }
        }
        LazyRow(Modifier.fillMaxWidth(), state = state, horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
            itemsIndexed(controls.actions) { index, action ->
                val label = when (action) {
                    PlaybackAction.PLAY -> if (controls.paused) "Play" else "Pause"
                    PlaybackAction.SPEED -> "${controls.speed.toDoubleOrNull()?.toString() ?: "1.0"}×"
                    PlaybackAction.SOURCE -> "Source ${source + 1}"
                    else -> action.label
                }
                val selected = index == controls.selected
                val background by animateColorAsState(if (selected) colors.primary else colors.surface)
                val foreground by animateColorAsState(if (selected) colors.onPrimary else colors.onSurface)
                Column(
                    Modifier.width(84.dp).clip(RoundedCornerShape(16.dp)).background(background)
                        .clickable { controls.reveal(); controls.selected = index; perform(action) }.padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(if (action == PlaybackAction.PLAY && !controls.paused) Icons.Default.Pause else action.icon, null, tint = foreground)
                    Text(label, style = MaterialTheme.typography.labelSmall, color = foreground)
                }
            }
        }
    }
}

package com.lagradost.cloudstream3.desktop.ui.screens.player

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.vector.ImageVector

internal enum class PlaybackAction(val label: String, val icon: ImageVector, val command: String? = null) {
    BACK("Back", Icons.AutoMirrored.Filled.ArrowBack),
    PLAY("Play", Icons.Default.PlayArrow, "cycle pause"),
    REWIND("Back 10 seconds", Icons.Default.Replay10, "seek -10 relative+exact"),
    FORWARD("Forward 10 seconds", Icons.Default.Forward10, "seek 10 relative+exact"),
    MUTE("Mute", Icons.AutoMirrored.Filled.VolumeUp, "cycle mute"),
    NEXT("Next episode", Icons.Default.SkipNext),
    SUBTITLES("Subtitles", Icons.Outlined.Subtitles, "cycle sub"),
    SETTINGS("Playback settings", Icons.Outlined.Settings),
    RESIZE("Fit / fill", Icons.Default.AspectRatio, "cycle-values panscan 0 1"),
    SOURCE("Switch source", Icons.Outlined.Dns),
    FULLSCREEN("Fullscreen", Icons.Default.Fullscreen),
    RESTART("Restart", Icons.Default.RestartAlt, "seek 0 absolute"),
    SPEED("Speed", Icons.Default.Speed, "cycle-values speed 1.0 1.25 1.5 1.75 2.0 0.75"),
    AUDIO("Audio track", Icons.Default.Audiotrack, "cycle audio"),
}

internal fun episodeCaption(season: Int?, episode: Int?, name: String?): String? {
    if (episode == null) return null
    val number = listOfNotNull(season?.let { "S$it" }, "E$episode").joinToString(" · ")
    val title = name?.trim()?.takeUnless {
        it.equals("Episode $episode", true) || it.equals("E$episode", true) || it.equals("S${season}E$episode", true)
    }
    return if (title.isNullOrEmpty()) number else "$number  $title"
}

/** The native video surface routes both remote input and pointer events to this state. */
internal class TvPlaybackState(canSwitch: Boolean, hasNext: Boolean) {
    val transport = listOf(PlaybackAction.PLAY, PlaybackAction.REWIND, PlaybackAction.FORWARD, PlaybackAction.MUTE)
    val tools = buildList {
        if (hasNext) add(PlaybackAction.NEXT)
        add(PlaybackAction.SUBTITLES)
        add(PlaybackAction.SETTINGS)
        add(PlaybackAction.RESIZE)
        if (canSwitch) add(PlaybackAction.SOURCE)
        add(PlaybackAction.FULLSCREEN)
    }
    val options = listOf(PlaybackAction.SPEED, PlaybackAction.AUDIO, PlaybackAction.RESTART)
    val actions = listOf(PlaybackAction.BACK) + transport + tools
    var selected by mutableStateOf(PlaybackAction.PLAY)
    var keyboard by mutableStateOf(false)
    var menu by mutableStateOf(false)
    var visible by mutableStateOf(true)
    var interaction by mutableLongStateOf(0)
    var paused by mutableStateOf(false)
    var muted by mutableStateOf(false)
    var volume by mutableIntStateOf(100)
    var speed by mutableStateOf("1")
    var buffered by mutableLongStateOf(0L)
    var dragging by mutableStateOf(false)
    var command: ((String) -> Unit)? = null

    fun reveal() {
        interaction++
        visible = true
    }

    fun hide() {
        visible = false
        keyboard = false
    }

    fun seekTo(fraction: Float, duration: Long) {
        if (duration <= 0L) return
        reveal()
        val seconds = (fraction.coerceIn(0f, 1f) * duration).toLong()
        command?.invoke("seek $seconds absolute")
    }

    fun dismissMenu() {
        menu = false
        selected = PlaybackAction.SETTINGS
        reveal()
    }

    fun activate(action: PlaybackAction, perform: (PlaybackAction) -> Unit) {
        reveal()
        if (action == PlaybackAction.SETTINGS) {
            if (menu) dismissMenu() else {
                menu = true
                selected = options.first()
            }
            return
        }
        if (action !in options) {
            menu = false
            selected = action
        }
        if (action == PlaybackAction.RESTART) dismissMenu()
        perform(action)
    }

    fun handles(key: String?): Boolean = when (key) {
        "ENTER", "LEFT", "RIGHT", "UP", "DOWN", "ESC", "BS" -> true
        else -> false
    }

    fun key(key: String, perform: (PlaybackAction) -> Unit): Boolean {
        if (!handles(key)) return false
        if (key == "ESC" || key == "BS") {
            when {
                menu -> dismissMenu()
                visible -> hide()
                else -> perform(PlaybackAction.BACK)
            }
            return true
        }
        // Mouse movement, pausing and seeking can all reveal the overlay without
        // giving its buttons focus. Only explicit navigation should take the arrows.
        val navigating = visible && keyboard
        reveal()
        if (!menu && !navigating) {
            when (key) {
                "LEFT" -> perform(PlaybackAction.REWIND)
                "RIGHT" -> perform(PlaybackAction.FORWARD)
                "ENTER" -> perform(PlaybackAction.PLAY)
                "UP" -> {
                    keyboard = true
                    selected = PlaybackAction.PLAY
                }
                "DOWN" -> hide()
            }
            return true
        }
        keyboard = true
        if (menu) {
            when (key) {
                "ENTER" -> activate(selected, perform)
                "LEFT" -> dismissMenu()
                "UP", "DOWN" -> {
                    val next = options.indexOf(selected) + if (key == "UP") -1 else 1
                    if (next > options.lastIndex) dismissMenu() else selected = options[next.coerceAtLeast(0)]
                }
            }
            return true
        }
        when (key) {
            "UP" -> selected = PlaybackAction.BACK
            "DOWN" -> if (selected == PlaybackAction.BACK) selected = PlaybackAction.PLAY else hide()
            "LEFT", "RIGHT" -> {
                val next = actions.indexOf(selected) + if (key == "LEFT") -1 else 1
                selected = actions[next.coerceIn(actions.indices)]
            }
            "ENTER" -> activate(selected, perform)
        }
        return true
    }
}

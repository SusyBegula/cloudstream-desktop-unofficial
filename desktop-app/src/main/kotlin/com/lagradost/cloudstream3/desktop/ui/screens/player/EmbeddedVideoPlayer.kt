package com.lagradost.cloudstream3.desktop.ui.screens.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.WindowPlacement
import com.lagradost.cloudstream3.desktop.player.ComposeMpvPlayer
import com.lagradost.cloudstream3.desktop.ui.LocalWindowState
import com.lagradost.cloudstream3.desktop.ui.VideoLaunchData
import com.lagradost.common.storage.DesktopDataStore

@Composable
fun EmbeddedVideoPlayer(
    launchData: VideoLaunchData,
    onClose: () -> Unit,
) {
    var currentLinkIndex by remember { mutableStateOf(launchData.initialIndex) }
    val tv = com.lagradost.cloudstream3.desktop.ui.theme.LocalTvMode.current

    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isFinished by remember { mutableStateOf(false) }
    var replayTrigger by remember { mutableStateOf(0) }
    var currentStartPositionMs by remember { mutableStateOf(launchData.startPositionMs) }

    var lastPositionSec by remember { mutableStateOf(0L) }
    var lastDurationSec by remember { mutableStateOf(0L) }
    var lastSavedPositionSec by remember { mutableStateOf(0L) }
    val windowState = LocalWindowState.current
    val isFullscreen = windowState?.placement == WindowPlacement.Fullscreen
    val autoFullscreen = remember {
        DesktopDataStore.getKey<Boolean>(com.lagradost.cloudstream3.desktop.player.PlayerConfig.PREF_AUTO_FULLSCREEN) ?: true
    }
    var previousPlacement by remember {
        mutableStateOf(
            if (windowState?.placement != WindowPlacement.Fullscreen) {
                windowState?.placement ?: WindowPlacement.Maximized
            } else {
                WindowPlacement.Maximized
            },
        )
    }

    val controls = remember(tv, launchData) {
        if (tv) TvPlaybackState(launchData.links.size > 1, launchData.nextEpisode != null || launchData.onPlayNext != null) else null
    }
    fun close(playNext: Boolean = false) {
        if (windowState?.placement == WindowPlacement.Fullscreen) windowState.placement = previousPlacement
        launchData.onClosed?.invoke()
        if (playNext) launchData.nextEpisode?.onPlay?.invoke() ?: launchData.onPlayNext?.invoke()
        onClose()
    }
    fun toggleFullscreen() {
        if (windowState?.placement == WindowPlacement.Fullscreen) {
            windowState.placement = previousPlacement
        } else {
            previousPlacement = windowState?.placement ?: WindowPlacement.Maximized
            windowState?.placement = WindowPlacement.Fullscreen
        }
    }
    fun perform(action: PlaybackAction) {
        when (action) {
            PlaybackAction.BACK -> close()
            PlaybackAction.FULLSCREEN -> toggleFullscreen()
            PlaybackAction.NEXT -> close(playNext = true)
            PlaybackAction.SOURCE -> {
                currentStartPositionMs = lastPositionSec * 1000L
                currentLinkIndex = (currentLinkIndex + 1) % launchData.links.size
                isLoading = true
            }
            else -> action.command?.let { controls?.command?.invoke(it) }
        }
    }

    LaunchedEffect(Unit) {
        if (autoFullscreen && windowState?.placement != WindowPlacement.Fullscreen) {
            previousPlacement = windowState?.placement ?: WindowPlacement.Maximized
            windowState?.placement = WindowPlacement.Fullscreen
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            if (windowState?.placement == WindowPlacement.Fullscreen) {
                windowState.placement = previousPlacement
            }
            if (lastDurationSec > 0 && lastPositionSec > 0) {
                val updatedHistory = launchData.history.copy(
                    position = lastPositionSec,
                    duration = lastDurationSec,
                    updateTime = System.currentTimeMillis(),
                )
                DesktopDataStore.setLastWatched(updatedHistory)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        // --- Top AppBar for Back Button ---
        if (!tv && !isFullscreen && !isFinished) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .background(Color.Black),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = { close() },
                    modifier = Modifier.padding(horizontal = 8.dp),
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White,
                    )
                }
                Text(
                    text = launchData.title ?: "",
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                )
            }
        }

        // --- Video Engine / Loading / Error Container ---
        Box(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            if (errorMessage == null && !isFinished) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                ) {
                    key(currentLinkIndex, replayTrigger) {
                        ComposeMpvPlayer(
                            modifier = Modifier.fillMaxSize(),
                            link = launchData.links[currentLinkIndex],
                            controls = controls,
                            overlayContent = {
                                if (controls != null) {
                                    val history = launchData.history
                                    TvPlaybackControls(
                                        controls, history.showName.ifBlank { launchData.title.orEmpty() },
                                        lastPositionSec, lastDurationSec, currentLinkIndex,
                                        episodeCaption(history.season, history.episode, launchData.episodeTitle),
                                        isFullscreen, ::perform,
                                    )
                                }
                            },
                            perform = ::perform,
                            title = launchData.title,
                            subtitles = launchData.subtitles,
                            startPositionMs = currentStartPositionMs,
                            isFullscreen = isFullscreen,
                            onPlaybackReady = {
                                controls?.reveal()
                                isLoading = false
                            },
                            onPlaybackError = { error ->
                                if (currentLinkIndex + 1 < launchData.links.size) {
                                    currentLinkIndex++
                                    isLoading = true
                                } else {
                                    isLoading = false
                                    if (launchData.onError != null) {
                                        launchData.onError.invoke(error)
                                        onClose()
                                    } else {
                                        errorMessage = error
                                    }
                                }
                            },
                            onFinished = {
                                val finalDuration = maxOf(lastDurationSec, launchData.history.duration)
                                if (finalDuration > 0) {
                                    val updatedHistory = launchData.history.copy(
                                        position = finalDuration,
                                        duration = finalDuration,
                                        updateTime = System.currentTimeMillis(),
                                    )
                                    DesktopDataStore.setLastWatched(updatedHistory)
                                }
                                isFinished = true
                            },
                            onToggleFullscreen = ::toggleFullscreen,
                            onPositionChange = { posMs, durMs ->
                                val currentPosSec = posMs / 1000L
                                val currentDurSec = durMs / 1000L
                                lastPositionSec = currentPosSec
                                lastDurationSec = currentDurSec

                                if (kotlin.math.abs(currentPosSec - lastSavedPositionSec) >= 5) {
                                    lastSavedPositionSec = currentPosSec
                                    val updatedHistory = launchData.history.copy(
                                        position = currentPosSec,
                                        duration = currentDurSec,
                                        updateTime = System.currentTimeMillis(),
                                    )
                                    DesktopDataStore.setLastWatched(updatedHistory)
                                }
                            },
                            onCloseRequest = { close() },
                        )
                    }
                }
            }

            // --- Loading State ---
            if (isLoading && errorMessage == null && !isFinished) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.primary,
                            strokeWidth = 4.dp,
                            modifier = Modifier.size(48.dp),
                        )
                        if (launchData.links.size > 1) {
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = "Trying stream ${currentLinkIndex + 1} of ${launchData.links.size}...",
                                color = MaterialTheme.colorScheme.onSurface,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                }
            }

            // --- Error State ---
            if (errorMessage != null) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = "Playback Failed",
                        color = MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = errorMessage ?: "Unknown error",
                        color = Color.LightGray,
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    Button(onClick = onClose) {
                        Text("Go Back")
                    }
                }
            }

            // --- Next Episode / Finished Screen Overlay ---
            if (isFinished) {
                NextEpisodeOverlay(
                    launchData = launchData,
                    onPlayNext = { close(playNext = true) },
                    onReplay = {
                        currentStartPositionMs = 0L
                        isFinished = false
                        isLoading = true
                        replayTrigger++
                    },
                    onClose = { close() },
                )
            }
        }
    }
}

package com.lagradost.cloudstream3.desktop.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.*
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.lagradost.cloudstream3.desktop.download.DownloadStatus
import com.lagradost.cloudstream3.desktop.download.FfmpegDownloadManager
import com.lagradost.cloudstream3.desktop.repo.DesktopRepositoryManager
import com.lagradost.cloudstream3.desktop.ui.navigation.NavController
import com.lagradost.cloudstream3.desktop.ui.navigation.Screen
import com.lagradost.cloudstream3.desktop.ui.screens.browse.BrowseCategory
import com.lagradost.cloudstream3.desktop.ui.screens.details.TvDetailsBack
import com.lagradost.cloudstream3.desktop.ui.screens.home.HomeViewModel
import com.lagradost.cloudstream3.desktop.ui.screens.home.ProviderSelector
import com.lagradost.cloudstream3.desktop.updater.AppUpdateDialog
import com.lagradost.cloudstream3.desktop.updater.AppUpdateNotificationBanner

internal data class RailItem(val label: String, val icon: ImageVector, val target: Screen)

internal val tvRail = listOf(
    RailItem("Home", Icons.Outlined.Home, Screen.Home),
    RailItem("Search", Icons.Outlined.Search, Screen.Search),
    RailItem("Library", Icons.Outlined.VideoLibrary, Screen.Library),
    RailItem("Downloads", Icons.Outlined.Download, Screen.Downloads),
    RailItem("Settings", Icons.Outlined.Settings, Screen.Settings),
)

internal val desktopShortcuts = listOf(
    RailItem("Movies", Icons.Default.Movie, Screen.Catalog(BrowseCategory.MOVIES)),
    RailItem("TV shows", Icons.Default.Tv, Screen.Catalog(BrowseCategory.SHOWS)),
    RailItem("Anime", Icons.Default.Animation, Screen.Catalog(BrowseCategory.ANIME)),
    RailItem("Browser", Icons.Default.Explore, Screen.Browse),
    RailItem("Extensions", Icons.Default.Extension, Screen.Extensions),
)

@Composable
internal fun TvAppShell(nav: NavController, home: HomeViewModel, content: @Composable () -> Unit) {
    val current = nav.currentScreen
    val destinations = tvRail
    val more = remember { FocusRequester() }
    var showMore by remember { mutableStateOf(false) }
    val desktopPage = desktopShortcuts.any { it.target == current }
    val buttons = remember { destinations.associate { it.target to FocusRequester() } }
    val back = remember { FocusRequester() }
    val rail = buttons[current] ?: if (desktopPage) more else buttons.getValue(Screen.Home)

    val focus = LocalFocusManager.current
    var railFocused by remember { mutableStateOf(false) }
    val downloads by FfmpegDownloadManager.downloadsFlow.collectAsState()
    val repos by DesktopRepositoryManager.savedRepositories.collectAsState()
    val details = current is Screen.Details
    val full = current == Screen.Home || details
    LaunchedEffect(current) {
        withFrameNanos { }
        if (current != Screen.Search && !details) rail.requestFocus()
    }
    CompositionLocalProvider(LocalAppHeaderHeight provides 0.dp, LocalContentColor provides MaterialTheme.colorScheme.onBackground) {
        Box(
            Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).onKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onKeyEvent false
                when (event.key) {
                    Key.Escape, Key.Back -> {
                        if (details || nav.canGoBack()) nav.goBack() else rail.requestFocus()
                        true
                    }
                    Key.DirectionLeft -> if (!details && !railFocused) {
                        if (!focus.moveFocus(FocusDirection.Left)) rail.requestFocus()
                        true
                    } else false
                    Key.DirectionRight -> if (railFocused) {
                        focus.moveFocus(FocusDirection.Right)
                        true
                    } else false
                    else -> false
                }
            },
        ) {
            Column(Modifier.fillMaxSize().padding(start = if (details) 0.dp else 80.dp)) {
                AppUpdateNotificationBanner()
                if (current is Screen.Catalog || current == Screen.Browse || current == Screen.Search) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp), horizontalArrangement = Arrangement.End) {
                        TvProvider(home)
                    }
                }
                Box(
                    Modifier.weight(1f).fillMaxWidth()
                        .padding(if (full) 0.dp else 24.dp)
                        .focusGroup(),
                ) { content() }
            }
            if (details) {
                TvDetailsBack(nav::goBack)
            } else Column(
                Modifier.align(Alignment.CenterStart).padding(start = 14.dp, top = 8.dp, bottom = 8.dp)
                    .width(60.dp).clip(RoundedCornerShape(30.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, Color.White.copy(alpha = .07f), RoundedCornerShape(30.dp))
                    .onFocusChanged { railFocused = it.hasFocus }.focusGroup()
                    .verticalScroll(rememberScrollState()).padding(horizontal = 7.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (nav.canGoBack()) {
                    RailButton("Back", Icons.AutoMirrored.Filled.ArrowBack, false, 0, back, null, buttons.getValue(Screen.Home), nav::goBack)
                }
                destinations.forEachIndexed { index, item ->
                    val count = when (item.target) {
                        Screen.Downloads -> downloads.count { it.status == DownloadStatus.Downloading }
                        else -> 0
                    }
                    RailButton(
                        item.label, item.icon, item.target == current, count, buttons.getValue(item.target),
                        destinations.getOrNull(index - 1)?.let { buttons[it.target] } ?: back.takeIf { nav.canGoBack() },
                        destinations.getOrNull(index + 1)?.let { buttons[it.target] } ?: more,
                    ) {
                        if (item.target == current) focus.moveFocus(FocusDirection.Right) else nav.navigate(item.target)
                    }
                }
                Box {
                    RailButton("Desktop features", Icons.Default.MoreHoriz, desktopPage, 0, more, buttons[Screen.Settings], null) {
                        showMore = true
                    }
                    DropdownMenu(expanded = showMore, onDismissRequest = { showMore = false }) {
                        desktopShortcuts.forEach { item ->
                            DropdownMenuItem(
                                leadingIcon = { Icon(item.icon, null) },
                                text = { Text(item.label) },
                                trailingIcon = {
                                    if (item.target == Screen.Extensions && repos.isNotEmpty()) Badge { Text(repos.size.toString()) }
                                },
                                onClick = {
                                    showMore = false
                                    nav.navigate(item.target)
                                },
                            )
                        }
                    }
                }
            }
            AppUpdateDialog()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RailButton(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    count: Int,
    requester: FocusRequester,
    previous: FocusRequester?,
    next: FocusRequester?,
    click: () -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val colors = MaterialTheme.colorScheme
    val background by animateColorAsState(when {
        focused -> colors.primary
        selected -> colors.secondaryContainer
        hovered -> colors.surfaceVariant
        else -> Color.Transparent
    })
    val tint by animateColorAsState(when {
        focused -> colors.onPrimary
        selected -> colors.primary
        hovered -> colors.onSurface
        else -> colors.onSurfaceVariant
    })
    TooltipBox(
        positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
        tooltip = { PlainTooltip { Text(label) } },
        state = rememberTooltipState(),
    ) {
        Row(
            Modifier.size(46.dp).clip(RoundedCornerShape(23.dp)).background(background)
                .focusRequester(requester).onFocusChanged { focused = it.isFocused }
                .onPreviewKeyEvent { event ->
                    when (event.key) {
                        Key.DirectionDown, Key.DirectionUp -> {
                            if (event.type == KeyEventType.KeyDown) {
                                (if (event.key == Key.DirectionDown) next else previous)?.requestFocus()
                            }
                            true
                        }
                        Key.Enter, Key.NumPadEnter, Key.DirectionCenter -> {
                            if (event.type == KeyEventType.KeyUp) click()
                            true
                        }
                        else -> false
                    }
                }
                .selectable(selected, interactionSource = interaction, indication = null, role = Role.Tab, onClick = click),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                BadgedBox(badge = { if (count > 0) Badge { Text(count.toString()) } }) {
                    Icon(icon, label, tint = tint)
                }
            }
        }
    }
}

@Composable
internal fun TvProvider(home: HomeViewModel) {
    val providers by home.providers.collectAsState()
    val selected by home.selectedProvider.collectAsState()
    val icons by home.mergedPluginIcons.collectAsState()
    ProviderSelector(providers, selected, home::selectProvider, icons)
}

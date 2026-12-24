package com.lagradost.cloudstream3.desktop.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.lagradost.cloudstream3.desktop.ui.components.tvFocus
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
    RailItem("Home", Icons.Default.Home, Screen.Home),
    RailItem("Search", Icons.Default.Search, Screen.Search),
    RailItem("Library", Icons.Default.VideoLibrary, Screen.Library),
    RailItem("Downloads", Icons.Default.Download, Screen.Downloads),
    RailItem("Settings", Icons.Default.Settings, Screen.Settings),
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
            Column(Modifier.fillMaxSize().padding(start = if (details) 0.dp else 62.dp)) {
                AppUpdateNotificationBanner()
                if (current is Screen.Catalog || current == Screen.Browse || current == Screen.Search) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp), horizontalArrangement = Arrangement.End) {
                        TvProvider(home)
                    }
                }
                Box(
                    Modifier.weight(1f).fillMaxWidth()
                        .padding(if (full) 0.dp else 16.dp)
                        .focusGroup(),
                ) { content() }
            }
            if (details) {
                TvDetailsBack(nav::goBack)
            } else Column(
                Modifier.width(62.dp).fillMaxHeight().background(MaterialTheme.colorScheme.surfaceVariant)
                    .onFocusChanged { railFocused = it.hasFocus }.focusGroup()
                    .verticalScroll(rememberScrollState()).padding(horizontal = 6.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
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
    TooltipBox(
        positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
        tooltip = { PlainTooltip { Text(label) } },
        state = rememberTooltipState(),
    ) {
        Row(
            Modifier.fillMaxWidth().height(44.dp)
                .focusRequester(requester).tvFocus()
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
                .padding(4.dp).background(if (selected) Color(0xFFE9EAEE) else Color.Transparent, RoundedCornerShape(24.dp))
                .selectable(selected, role = Role.Tab, onClick = click),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val tint = if (selected) MaterialTheme.colorScheme.surfaceVariant else Color.White
            Box(Modifier.width(50.dp), contentAlignment = Alignment.Center) {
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

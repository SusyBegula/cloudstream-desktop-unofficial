package com.lagradost.cloudstream3.desktop.ui.screens.details

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.lagradost.cloudstream3.Episode
import com.lagradost.cloudstream3.LoadResponse
import com.lagradost.cloudstream3.MainAPI
import com.lagradost.cloudstream3.desktop.download.DownloadStatus
import com.lagradost.cloudstream3.desktop.download.FfmpegDownloadManager
import com.lagradost.cloudstream3.desktop.ui.components.PosterCard
import com.lagradost.cloudstream3.desktop.ui.components.tvFocus
import com.lagradost.cloudstream3.desktop.ui.navigation.NavController
import com.lagradost.cloudstream3.desktop.ui.navigation.Screen
import com.lagradost.cloudstream3.fixUrlNull
import com.lagradost.common.storage.DesktopBookmark
import com.lagradost.common.storage.DesktopDataStore
import com.lagradost.common.storage.WatchList

@Composable
internal fun TvDetails(
    nav: NavController,
    provider: MainAPI,
    data: LoadResponse,
    resume: Boolean,
    loading: Boolean,
    play: (() -> Unit)?,
    showEpisodes: (() -> Unit)?,
    download: Episode?,
    onDownload: (Episode) -> Unit,
) {
    val updates by DesktopDataStore.libraryUpdates.collectAsState()
    val title = DesktopBookmark("${provider.name}_${data.url.hashCode()}", data.name, data.url, provider.name, provider.fixUrlNull(data.posterUrl))
    val favourite = remember(title, updates) { DesktopDataStore.isBookmarked(title.id) }
    val list = remember(title, updates) { DesktopDataStore.getWatchLists().find { it.title.id == title.id }?.list }
    var menu by remember { mutableStateOf(false) }
    var expanded by remember { mutableStateOf(false) }
    val background = MaterialTheme.colorScheme.background
    val image = provider.fixUrlNull(data.backgroundPosterUrl ?: data.posterUrl)
    Box(Modifier.fillMaxWidth().background(background)) {
        AsyncImage(
            image, null,
            Modifier.fillMaxWidth().height(275.dp), contentScale = ContentScale.Crop,
        )
        Box(Modifier.fillMaxWidth().height(275.dp).background(Brush.verticalGradient(listOf(Color.Transparent, background))))
        Column(Modifier.fillMaxWidth().padding(start = 28.dp, end = 28.dp, top = if (image == null) 28.dp else 158.dp, bottom = 18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(data.name, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (loading) return@Column
            val actions = remember { FocusRequester() }
            LaunchedEffect(data.url) { actions.requestFocus() }
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (play != null) Action(if (resume) "Resume" else "Play", Icons.Default.PlayArrow, Modifier.focusRequester(actions), play)
                Box {
                    Action(
                        list?.label ?: "Bookmark",
                        if (list == null) Icons.Default.BookmarkBorder else Icons.Default.Bookmark,
                        if (play == null) Modifier.focusRequester(actions) else Modifier,
                    ) { menu = true }
                    DropdownMenu(menu, { menu = false }) {
                        WatchList.entries.forEach { status ->
                            DropdownMenuItem(text = { Text(status.label) }, onClick = { DesktopDataStore.setWatchList(title, status); menu = false })
                        }
                        if (list != null) DropdownMenuItem(text = { Text("Remove from list") }, onClick = { DesktopDataStore.setWatchList(title, null); menu = false })
                    }
                }
                Action(if (favourite) "Favourited" else "Favourite", if (favourite) Icons.Default.Favorite else Icons.Default.FavoriteBorder) {
                    if (favourite) DesktopDataStore.removeBookmark(title.id) else DesktopDataStore.addBookmark(title)
                }
                Action("Search", Icons.Default.Search) { nav.search(data.name) }
                if (showEpisodes != null) Action("Episodes", Icons.Default.VideoLibrary, click = showEpisodes)
                if (download != null) {
                    val changes by DesktopDataStore.downloadUpdates.collectAsState()
                    val active by FfmpegDownloadManager.downloadsFlow.collectAsState()
                    val downloaded = remember(data.url, download.data, changes) {
                        FfmpegDownloadManager.isEpisodeDownloaded(data.url, download.data)
                    }
                    val progress = active.find { it.showUrl == data.url && it.episodeId == download.data && it.status == DownloadStatus.Downloading }
                    val label = when {
                        downloaded -> "Downloaded"
                        progress != null -> progress.speed.ifBlank { "Downloading…" }
                        else -> "Download"
                    }
                    Action(label, if (downloaded) Icons.Default.Check else Icons.Default.Download) { onDownload(download) }
                }
            }
            Text(
                listOfNotNull(provider.name, data.type.name, data.year?.toString(), data.score?.let { "★ ${it.toString(10)}" }, data.duration?.let { "$it min" }).joinToString("    •    "),
                style = MaterialTheme.typography.titleMedium,
            )
            data.plot?.takeIf { it.isNotBlank() }?.let {
                Text(it, Modifier.tvFocus().clickable { expanded = !expanded }.padding(vertical = 4.dp), maxLines = if (expanded) Int.MAX_VALUE else 3, overflow = TextOverflow.Ellipsis)
            }
            if (!data.tags.isNullOrEmpty()) Text(data.tags.orEmpty().joinToString("   •   "), color = Color.LightGray)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                items(data.actors.orEmpty()) { person ->
                    Column(Modifier.width(96.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        CastAvatar(person.actor.name, provider.fixUrlNull(person.actor.image))
                        Text(person.actor.name, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelSmall)
                        person.roleString?.let { Text(it, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelSmall, color = Color.LightGray) }
                    }
                }
            }
        }
    }
}

@Composable
private fun Action(label: String, icon: ImageVector, modifier: Modifier = Modifier, click: () -> Unit) {
    Column(
        modifier.widthIn(min = 86.dp).background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(10.dp))
            .tvFocus().clickable(onClick = click).padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(icon, null)
        Text(label, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
internal fun TvRecommendations(nav: NavController, provider: MainAPI, data: LoadResponse) {
    val titles = data.recommendations.orEmpty()
    if (titles.isEmpty()) return
    Text("Recommendations", Modifier.padding(18.dp), style = MaterialTheme.typography.titleLarge)
    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(horizontal = 18.dp)) {
        items(titles) { item ->
            PosterCard(item, provider) { nav.navigate(Screen.Details(provider, item.url, item.name, item.posterUrl)) }
        }
    }
}

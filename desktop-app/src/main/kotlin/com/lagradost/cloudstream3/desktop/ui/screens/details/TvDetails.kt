package com.lagradost.cloudstream3.desktop.ui.screens.details

import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.lagradost.cloudstream3.desktop.utils.DesktopClipboard
import com.lagradost.cloudstream3.fixUrlNull
import com.lagradost.common.storage.DesktopBookmark
import com.lagradost.common.storage.DesktopDataStore
import com.lagradost.common.storage.WatchList
import kotlinx.coroutines.delay

private val Cream = Color(0xFFF4F1EB)
private val Ink = Color(0xFF090B12)

private fun Dp.heroInset() = (this * .0435f).coerceIn(18.dp, 116.dp)

@Composable
internal fun TvDetailsBack(onBack: () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth().padding(top = 14.dp)) {
        RoundAction(
            "Back", Icons.AutoMirrored.Filled.ArrowBack, Modifier.padding(start = maxWidth.heroInset()),
            back = true, click = onBack,
        )
    }
}

@Composable
internal fun TvDetails(
    provider: MainAPI,
    data: LoadResponse,
    info: TitleInfo,
    viewport: Dp,
    resume: Boolean,
    loading: Boolean,
    play: (() -> Unit)?,
    showEpisodes: (() -> Unit)?,
    download: Episode?,
    onDownload: (Episode) -> Unit,
) {
    val poster = provider.fixUrlNull(data.posterUrl)
    val backdrop = provider.fixUrlNull(data.backgroundPosterUrl?.takeIf { it.isNotBlank() })
    val providerLogo = provider.fixUrlNull(data.logoUrl?.takeIf { it.isNotBlank() })
    var logoFailed by remember(providerLogo) { mutableStateOf(false) }
    val logo = providerLogo?.takeUnless { logoFailed } ?: info.logo
    var logoReady by remember(logo) { mutableStateOf(false) }
    val title = DesktopBookmark("${provider.name}_${data.url.hashCode()}", data.name, data.url, provider.name, poster)
    BoxWithConstraints(Modifier.fillMaxWidth().heightIn(min = viewport).background(Ink)) {
        val inset = maxWidth.heroInset()
        val compact = viewport < 620.dp
        val width = (maxWidth - inset * 2).coerceIn(0.dp, 560.dp)
        val logoWidth = minOf(width, 420.dp, viewport * .56f)
        val logoHeight = minOf(146.dp, viewport * .18f)
        Backdrop(backdrop, poster, Modifier.matchParentSize())
        Column(
            Modifier.align(Alignment.BottomStart)
                .padding(start = inset, top = 70.dp, bottom = (viewport * .058f).coerceIn(20.dp, 84.dp))
                .width(width),
        ) {
            Box(contentAlignment = Alignment.BottomStart) {
                if (logo != null) {
                    AsyncImage(
                        model = logo, contentDescription = data.name,
                        modifier = Modifier.width(logoWidth).height(logoHeight),
                        alignment = Alignment.BottomStart, contentScale = ContentScale.Fit,
                        onSuccess = { logoReady = true },
                        onError = { logoReady = false; logoFailed = true },
                    )
                }
                if (!logoReady) TitleText(data.name, compact)
            }
            Spacer(Modifier.height(if (compact) 12.dp else 20.dp))
            if (loading) {
                CircularProgressIndicator(Modifier.size(32.dp), color = Cream, strokeWidth = 2.dp)
            } else {
                TitleMetadata(data, info, compact)
                Spacer(Modifier.height(if (compact) 14.dp else 22.dp))
                TitleActions(title, info.publicLink, resume, play, showEpisodes, download, onDownload)
            }
        }
    }
}

@Composable
private fun Backdrop(image: String?, poster: String?, modifier: Modifier) {
    var failed by remember(image) { mutableStateOf(false) }
    Box(modifier.background(Brush.linearGradient(listOf(Color(0xFF34343F), Color(0xFF17171C))))) {
        AsyncImage(
            model = if (failed || image == null) poster else image,
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
            onError = { failed = true },
        )
        // Keep the centre of the frame bright and shade the title and controls independently.
        Box(
            Modifier.fillMaxSize()
                .background(Brush.horizontalGradient(0f to Color(0xB0090B12), .28f to Color(0x620B0A0D), .65f to Color.Transparent))
                .background(
                    Brush.verticalGradient(
                        0f to Color(0x8009080B), .12f to Color.Transparent, .50f to Color.Transparent,
                        .68f to Color(0x2E0C090A), .85f to Color(0xAA090B12), 1f to Color(0xFC090B12),
                    ),
                ),
        )
    }
}

@Composable
private fun TitleText(name: String, compact: Boolean) {
    Text(
        displayTitle(name), fontSize = if (compact) 34.sp else 48.sp, lineHeight = if (compact) 38.sp else 51.sp,
        fontWeight = FontWeight.ExtraBold, letterSpacing = (-1).sp, color = Color.White,
        maxLines = 3, overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun TitleMetadata(data: LoadResponse, info: TitleInfo, compact: Boolean) {
    val rating = data.contentRating?.takeIf { it.isNotBlank() } ?: info.certification
    val score = data.score?.toStringNull(0.1, 10)
    val credit = info.directors ?: info.creators
    val gap = if (compact) 6.dp else 10.dp
    Column(verticalArrangement = Arrangement.spacedBy(gap)) {
        if (data.year != null || data.duration != null || rating != null || score != null) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                data.year?.let { Text(it.toString(), fontSize = 16.sp, color = Cream) }
                data.duration?.takeIf { it > 0 }?.let { Text(runtimeLabel(it), fontSize = 16.sp, color = Cream) }
                rating?.let {
                    Text(
                        it, Modifier.widthIn(max = 92.dp).border(1.dp, Color(0x88FFFFFF), RoundedCornerShape(3.dp))
                            .padding(horizontal = 6.dp, vertical = 1.dp),
                        color = Cream, fontSize = 12.sp, lineHeight = 17.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
                score?.let {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        Icon(Icons.Default.Star, "Rating", Modifier.size(15.dp), tint = Color(0xFFE01822))
                        Text(it, fontSize = 16.sp, color = Cream)
                    }
                }
            }
        }
        if (!data.tags.isNullOrEmpty()) {
            Text(
                data.tags.orEmpty().joinToString("  ·  "), color = Cream, fontSize = 15.sp, fontWeight = FontWeight.Medium,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        data.plot?.trim()?.takeIf { it.isNotBlank() }?.let { plot ->
            var expanded by remember(data.url) { mutableStateOf(false) }
            Text(
                plot, Modifier.tvFocus().clickable { expanded = !expanded },
                color = Color(0xFFE3E1E2), fontSize = 16.sp, lineHeight = 25.sp,
                maxLines = if (expanded) Int.MAX_VALUE else 3, overflow = TextOverflow.Ellipsis,
            )
        }
        if (credit != null) {
            Row {
                Text(if (info.directors != null) "Director: " else "Created by: ", color = Color(0xFFA9A6A8), fontSize = 14.sp)
                Text(credit, color = Color.White, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun TitleActions(
    title: DesktopBookmark,
    publicLink: String?,
    resume: Boolean,
    play: (() -> Unit)?,
    episodes: (() -> Unit)?,
    download: Episode?,
    onDownload: (Episode) -> Unit,
) {
    val initial = remember { FocusRequester() }
    LaunchedEffect(title.id) { initial.requestFocus() }
    val clipboard = LocalClipboardManager.current
    var notice by remember(title.id) { mutableStateOf<String?>(null) }
    LaunchedEffect(notice) {
        if (notice != null) {
            delay(2200)
            notice = null
        }
    }
    Row(
        Modifier.horizontalScroll(rememberScrollState()),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (play != null) {
            Button(
                onClick = play, modifier = Modifier.focusRequester(initial).height(46.dp).widthIn(min = 132.dp),
                shape = CircleShape, colors = ButtonDefaults.buttonColors(containerColor = Cream, contentColor = Ink),
                contentPadding = PaddingValues(horizontal = 24.dp),
            ) {
                Icon(Icons.Default.PlayArrow, null, Modifier.size(22.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (resume) "Resume" else "Play", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        SaveMenu(title, if (play == null) Modifier.focusRequester(initial) else Modifier)
        RoundAction("Share", Icons.Default.Share) {
            // Provider URLs may hold private playback data. Only share a public link or the title.
            val copied = DesktopClipboard.copyText(publicLink ?: title.name, clipboard)
            notice = when {
                !copied -> "Couldn’t copy to clipboard"
                publicLink != null -> "Link copied"
                else -> "Title copied"
            }
        }
        if (download != null) DownloadAction(title.url, download, onDownload)
        if (episodes != null) RoundAction("Episodes", Icons.Default.VideoLibrary, click = episodes)
        notice?.let { Text(it, Modifier.padding(start = 6.dp), color = Cream, fontSize = 14.sp) }
    }
}

@Composable
private fun SaveMenu(title: DesktopBookmark, modifier: Modifier) {
    val updates by DesktopDataStore.libraryUpdates.collectAsState()
    val favourite = remember(title.id, updates) { DesktopDataStore.isBookmarked(title.id) }
    val list = remember(title.id, updates) { DesktopDataStore.getWatchLists().find { it.title.id == title.id }?.list }
    var menu by remember(title.id) { mutableStateOf(false) }
    Box {
        RoundAction("Save to library", if (favourite || list != null) Icons.Default.Check else Icons.Default.Add, modifier) { menu = true }
        DropdownMenu(menu, { menu = false }) {
            DropdownMenuItem(
                text = { Text(if (favourite) "Remove from favourites" else "Add to favourites") },
                leadingIcon = { Icon(if (favourite) Icons.Default.Favorite else Icons.Default.FavoriteBorder, null) },
                onClick = {
                    if (favourite) DesktopDataStore.removeBookmark(title.id) else DesktopDataStore.addBookmark(title)
                    menu = false
                },
            )
            HorizontalDivider()
            WatchList.entries.forEach { status ->
                DropdownMenuItem(
                    text = { Text(status.label) },
                    trailingIcon = { if (status == list) Icon(Icons.Default.Check, "Selected") },
                    onClick = { DesktopDataStore.setWatchList(title, status); menu = false },
                )
            }
            if (list != null) DropdownMenuItem(text = { Text("Remove from list") }, onClick = { DesktopDataStore.setWatchList(title, null); menu = false })
        }
    }
}

@Composable
private fun DownloadAction(url: String, episode: Episode, onDownload: (Episode) -> Unit) {
    val changes by DesktopDataStore.downloadUpdates.collectAsState()
    val active by FfmpegDownloadManager.downloadsFlow.collectAsState()
    val downloaded = remember(url, episode.data, changes) { FfmpegDownloadManager.isEpisodeDownloaded(url, episode.data) }
    val progress = active.find { it.showUrl == url && it.episodeId == episode.data && it.status == DownloadStatus.Downloading }
    val label = when {
        downloaded -> "Downloaded"
        progress != null -> progress.speed.ifBlank { "Downloading…" }
        else -> "Download"
    }
    RoundAction(label, if (downloaded) Icons.Default.Check else Icons.Default.Download) { onDownload(episode) }
    if (progress != null) Text(label, color = Cream, fontSize = 13.sp)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RoundAction(
    label: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    back: Boolean = false,
    click: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val hovered by interaction.collectIsHoveredAsState()
    val active = focused || hovered
    val fill = when {
        focused -> MaterialTheme.colorScheme.primary
        hovered -> Cream
        back -> Color(0xBB111013)
        else -> Color(0xAD383C4D)
    }
    Box(modifier) {
        TooltipBox(
            positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
            tooltip = { PlainTooltip { Text(label) } }, state = rememberTooltipState(),
        ) {
            Box(
                Modifier.size(if (back) 42.dp else 46.dp).clip(CircleShape)
                    .background(fill).border(1.dp, if (active) Color.Transparent else Color(0x38FFFFFF), CircleShape)
                    .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = click),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, label, Modifier.size(if (back) 18.dp else 20.dp), tint = if (active) Ink else Cream)
            }
        }
    }
}

@Composable
internal fun TvTitleExtras(nav: NavController, provider: MainAPI, data: LoadResponse) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 22.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(provider.name, style = MaterialTheme.typography.titleMedium)
            TextButton(onClick = { nav.search(data.name) }, modifier = Modifier.tvFocus()) {
                Icon(Icons.Default.Search, null, tint = Cream)
                Spacer(Modifier.width(6.dp))
                Text("Search other providers", color = Cream)
            }
        }
        if (!data.actors.isNullOrEmpty()) {
            Text("Cast", Modifier.padding(vertical = 18.dp), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                items(data.actors.orEmpty()) { person ->
                    Column(Modifier.width(106.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        CastAvatar(person.actor.name, provider.fixUrlNull(person.actor.image))
                        Text(person.actor.name, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelMedium)
                        person.roleString?.let { Text(it, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelSmall, color = Color.LightGray) }
                    }
                }
            }
        }
    }
}

@Composable
internal fun TvRecommendations(nav: NavController, provider: MainAPI, data: LoadResponse) {
    val titles = data.recommendations.orEmpty()
    if (titles.isEmpty()) return
    Text("Recommendations", Modifier.padding(horizontal = 32.dp, vertical = 18.dp), style = MaterialTheme.typography.titleLarge)
    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(horizontal = 32.dp)) {
        items(titles) { item ->
            PosterCard(item, provider) { nav.navigate(Screen.Details(provider, item.url, item.name, item.posterUrl)) }
        }
    }
}

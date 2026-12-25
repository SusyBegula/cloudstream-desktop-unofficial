package com.lagradost.cloudstream3.desktop.ui.screens.home

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.lagradost.cloudstream3.desktop.ui.TvProvider
import com.lagradost.cloudstream3.desktop.ui.components.TitleFilter
import com.lagradost.cloudstream3.desktop.ui.components.tvFocus
import com.lagradost.cloudstream3.desktop.ui.navigation.NavController
import com.lagradost.cloudstream3.desktop.ui.navigation.Screen
import com.lagradost.cloudstream3.desktop.ui.screens.details.displayTitle
import com.lagradost.cloudstream3.desktop.ui.screens.details.runtimeLabel
import com.lagradost.common.storage.DesktopDataStore
import com.lagradost.common.storage.WatchList

@Composable
internal fun TvHero(
    title: String,
    image: String?,
    meta: HeroMeta?,
    page: Int,
    count: Int,
    onFocus: (Boolean) -> Unit,
    move: (Int) -> Unit,
    open: () -> Unit,
) {
    val background = MaterialTheme.colorScheme.background
    val accent = MaterialTheme.colorScheme.primary
    val multiple = count > 1
    BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        val compact = maxWidth < 1010.dp
        val height = (maxWidth * .40f).coerceIn(360.dp, 600.dp)
        val showDots = maxWidth > 590.dp
        val gutter = if (compact) 20.dp else 38.dp
        Box(
            Modifier.fillMaxWidth().height(height).clip(RoundedCornerShape(24.dp))
                .tvFocus(24.dp).onFocusChanged { onFocus(it.hasFocus) }
                .onKeyEvent {
                    if (!multiple || it.type != KeyEventType.KeyDown) false else when (it.key) {
                        Key.DirectionRight -> { move(1); true }
                        Key.DirectionLeft -> { move(-1); true }
                        else -> false
                    }
                }.clickable(onClick = open),
        ) {
            Crossfade(image, Modifier.fillMaxSize()) { url ->
                AsyncImage(url, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            }
            Box(Modifier.fillMaxSize()
                .background(Brush.horizontalGradient(0f to background.copy(alpha = .98f),
                    .28f to background.copy(alpha = .72f), .75f to Color.Transparent))
                .background(Brush.verticalGradient(0f to background.copy(alpha = .12f), .4f to Color.Transparent,
                    .8f to background.copy(alpha = .48f), 1f to background)))
            Column(
                Modifier.align(Alignment.BottomStart).padding(gutter)
                    .widthIn(max = 620.dp).fillMaxWidth(.85f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("FEATURED", color = accent, fontSize = 12.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
                Text(displayTitle(title), color = Color.White, fontWeight = FontWeight.Bold,
                    fontSize = if (compact) 32.sp else 46.sp, lineHeight = if (compact) 37.sp else 51.sp,
                    letterSpacing = (-1).sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (meta != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        meta.score?.let {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Star, "Rating", Modifier.size(16.dp), tint = Color(0xFFFFD277))
                                Text(" $it", fontWeight = FontWeight.SemiBold)
                            }
                        }
                        meta.year?.let { Text(it.toString()) }
                        meta.duration?.takeIf { it > 0 }?.let { Text(runtimeLabel(it)) }
                        Text(meta.tags.joinToString("  ·  "), color = Color(0xFFE4E5F0), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    meta.plot?.let { Text(it, color = Color(0xFFE0E2EC), fontSize = 15.sp, lineHeight = 22.sp,
                        maxLines = if (compact) 2 else 3, overflow = TextOverflow.Ellipsis) }
                    meta.cast?.takeIf { height > 435.dp }?.let {
                        Text(it, color = Color(0xFFC5C8D7), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Spacer(Modifier.height(2.dp))
                Row(Modifier.background(Color.White, CircleShape).padding(horizontal = 21.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Info, null, Modifier.size(19.dp), tint = background)
                    Spacer(Modifier.width(8.dp))
                    Text("More info", color = background, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                }
            }
            if (multiple) Row(Modifier.align(Alignment.BottomEnd).padding(gutter),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (showDots) {
                    repeat(count) { index ->
                        Box(Modifier.height(5.dp).width(if (index == page) 22.dp else 5.dp)
                            .background(if (index == page) accent else Color.White.copy(alpha = .45f), CircleShape))
                    }
                    Spacer(Modifier.width(8.dp))
                }
                for (direction in listOf(-1, 1)) {
                    IconButton(onClick = { move(direction) },
                        colors = IconButtonDefaults.iconButtonColors(containerColor = Color(0x42FFFFFF)),
                        modifier = Modifier.tvFocus(24.dp)) {
                        if (direction < 0) Icon(Icons.Default.ChevronLeft, "Previous")
                        else Icon(Icons.Default.ChevronRight, "Next")
                    }
                }
            }
        }
    }
}

@Composable
internal fun TvHomeBar(nav: NavController, home: HomeViewModel, reload: () -> Unit) {
    val selected by home.selectedProvider.collectAsState()
    val profile by DesktopDataStore.activeProfile.collectAsState()
    var profiles by remember { mutableStateOf(false) }
    var noTitles by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().height(74.dp).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        Image(painterResource("logo_ui.png"), null, Modifier.size(52.dp))
        Text("CloudStream", Modifier.weight(1f), fontSize = 21.sp, letterSpacing = (-.6).sp,
            fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.background(MaterialTheme.colorScheme.surface, CircleShape).padding(horizontal = 6.dp)) {
                TvProvider(home)
            }
            if (selected?.hasMainPage == true) IconButton(onClick = reload, modifier = Modifier.tvFocus(24.dp)) { Icon(Icons.Default.Refresh, "Reload provider") }
            if (selected != null) IconButton(onClick = { nav.navigate(Screen.Search) }, modifier = Modifier.tvFocus(24.dp)) { Icon(Icons.Default.Search, "Search") }
            if (selected?.hasMainPage == true) IconButton(onClick = {
                selected?.let { provider ->
                    val title = randomTitle(provider)
                    if (title != null) nav.navigate(Screen.Details(provider, title.url, title.name, title.posterUrl)) else noTitles = true
                }
            }, modifier = Modifier.tvFocus(24.dp)) { Icon(Icons.Default.Shuffle, "Random title") }
            FilledIconButton(onClick = { profiles = true }, modifier = Modifier.tvFocus(24.dp),
                colors = IconButtonDefaults.filledIconButtonColors(containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.primary)) { Icon(Icons.Default.AccountCircle, "Switch profile, ${profile.name}") }
        }
    }
    if (profiles) ProfilesDialog { profiles = false }
    if (noTitles) {
        AlertDialog(
            onDismissRequest = { noTitles = false },
            text = { Text("No titles loaded yet.") },
            confirmButton = { TextButton(onClick = { noTitles = false }) { Text("OK") } },
        )
    }
}

@Composable
internal fun ProfilesDialog(close: () -> Unit) {
    val profiles by DesktopDataStore.profiles.collectAsState()
    val active by DesktopDataStore.activeProfile.collectAsState()
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = close, title = { Text("Switch profile") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text("Profiles keep separate watch history, favourites and lists on this device.")
                profiles.forEach { profile ->
                    TextButton(onClick = { DesktopDataStore.switchProfile(profile); close() }, modifier = Modifier.fillMaxWidth().tvFocus()) {
                        Text(profile.name)
                        if (profile == active) Icon(Icons.Default.Check, "Current profile")
                    }
                }
                OutlinedTextField(name, { name = it.take(32) }, singleLine = true, label = { Text("New profile") })
            }
        },
        confirmButton = {
            Button(onClick = { DesktopDataStore.addProfile(name); close() }, enabled = name.isNotBlank() && profiles.none { it.name.equals(name.trim(), true) }) { Text("Add profile") }
        },
        dismissButton = { TextButton(onClick = close) { Text("Cancel") } },
    )
}

@Composable
internal fun TvSavedRow(nav: NavController, home: HomeViewModel) {
    val updates by DesktopDataStore.libraryUpdates.collectAsState()
    val saved = remember(updates) { DesktopDataStore.getWatchLists() }
    val favourites = remember(updates) { DesktopDataStore.getBookmarks() }
    if (saved.isEmpty() && favourites.isEmpty()) return
    val providers by home.providers.collectAsState()
    val lists = WatchList.entries.filter { list -> saved.any { it.list == list } }
    var selected by remember(updates) { mutableStateOf(lists.firstOrNull()) }
    val titles = if (selected == null) favourites else saved.filter { it.list == selected }.map { it.title }
    Column(Modifier.padding(horizontal = 16.dp)) {
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            lists.forEach { list ->
                TitleFilter(list.label, selected == list) { selected = list }
            }
            if (favourites.isNotEmpty()) TitleFilter("Favourites", selected == null) { selected = null }
            TextButton(onClick = { nav.navigate(Screen.Library) }) { Text("Library") }
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(titles.asReversed()) { title ->
                Column(Modifier.width(146.dp).clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.surface).tvFocus().clickable {
                    val provider = providers.find { it.name == title.apiName }
                    nav.navigate(if (provider == null) Screen.Extensions else Screen.Details(provider, title.url, title.name, title.posterUrl))
                }) {
                    AsyncImage(title.posterUrl, null, Modifier.fillMaxWidth().aspectRatio(2f / 3), contentScale = ContentScale.Crop)
                    Text(title.name, Modifier.padding(8.dp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

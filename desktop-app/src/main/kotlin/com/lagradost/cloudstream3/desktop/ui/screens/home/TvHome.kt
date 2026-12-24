package com.lagradost.cloudstream3.desktop.ui.screens.home

import androidx.compose.animation.Crossfade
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
import com.lagradost.cloudstream3.desktop.ui.components.tvFocus
import com.lagradost.cloudstream3.desktop.ui.navigation.NavController
import com.lagradost.cloudstream3.desktop.ui.navigation.Screen
import com.lagradost.cloudstream3.desktop.ui.screens.browse.BrowseCategory
import com.lagradost.common.storage.DesktopDataStore
import com.lagradost.common.storage.WatchList

@Composable
internal fun TvHero(
    title: String,
    image: String?,
    meta: HeroMeta?,
    onFocus: (Boolean) -> Unit,
    move: (Int) -> Unit,
    open: () -> Unit,
) {
    Box(
        Modifier.fillMaxWidth().padding(horizontal = 10.dp).height(400.dp)
            .clip(RoundedCornerShape(10.dp)).tvFocus().onFocusChanged { onFocus(it.isFocused) }
            .onKeyEvent {
                if (it.type != KeyEventType.KeyDown) false else when (it.key) {
                    Key.DirectionRight -> { move(1); true }
                    Key.DirectionLeft -> { move(-1); true }
                    else -> false
                }
            }.clickable(onClick = open),
    ) {
        Crossfade(image, Modifier.fillMaxSize()) { url ->
            AsyncImage(url, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        }
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0x66000000), Color.Transparent, Color.Black))))
        Column(Modifier.align(Alignment.BottomStart).padding(20.dp).fillMaxWidth(.83f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 25.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                meta?.score?.let { Text(it, Modifier.background(Color(0xFF22694F), RoundedCornerShape(4.dp)).padding(horizontal = 6.dp, vertical = 2.dp), color = Color.White) }
                meta?.year?.let { Text(it.toString(), color = Color.White) }
                meta?.duration?.let { Text("$it min", color = Color.White) }
            }
            meta?.plot?.let { Text(it, color = Color.White, fontSize = 15.sp, maxLines = 3, overflow = TextOverflow.Ellipsis) }
            meta?.cast?.let { Text(it, color = Color.LightGray, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                meta?.tags?.forEach { Text(it, Modifier.background(Color(0x663F4148), RoundedCornerShape(16.dp)).padding(horizontal = 10.dp, vertical = 4.dp), style = MaterialTheme.typography.labelMedium, maxLines = 1) }
            }
        }
        Row(Modifier.align(Alignment.BottomEnd).padding(10.dp)) {
            IconButton(onClick = { move(-1) }, modifier = Modifier.tvFocus()) { Icon(Icons.Default.ChevronLeft, "Previous") }
            IconButton(onClick = { move(1) }, modifier = Modifier.tvFocus()) { Icon(Icons.Default.ChevronRight, "Next") }
        }
    }
}

@Composable
internal fun TvHomeBar(nav: NavController, home: HomeViewModel, reload: () -> Unit) {
    val selected by home.selectedProvider.collectAsState()
    val profile by DesktopDataStore.activeProfile.collectAsState()
    var profiles by remember { mutableStateOf(false) }
    var noTitles by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 10.dp), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(10.dp)), verticalAlignment = Alignment.CenterVertically) {
            TvProvider(home)
            if (selected?.hasMainPage == true) IconButton(onClick = reload, modifier = Modifier.tvFocus()) { Icon(Icons.Default.Refresh, "Reload provider") }
            if (selected != null) IconButton(onClick = { nav.navigate(Screen.Search) }, modifier = Modifier.tvFocus()) { Icon(Icons.Default.Search, "Search") }
            if (selected?.hasMainPage == true) IconButton(onClick = {
                selected?.let { provider ->
                    val title = randomTitle(provider)
                    if (title != null) nav.navigate(Screen.Details(provider, title.url, title.name, title.posterUrl)) else noTitles = true
                }
            }, modifier = Modifier.tvFocus()) { Icon(Icons.Default.PlayArrow, "Random title") }
            IconButton(onClick = { profiles = true }, modifier = Modifier.tvFocus()) { Icon(Icons.Default.AccountCircle, "Switch profile, ${profile.name}") }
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
                FilterChip(selected == list, { selected = list }, { Text(list.label) }, modifier = Modifier.tvFocus())
            }
            if (favourites.isNotEmpty()) FilterChip(selected == null, { selected = null }, { Text("Favourites") }, modifier = Modifier.tvFocus())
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

@Composable
internal fun TvEmptyHome(nav: NavController, hasProviders: Boolean) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 10.dp).heightIn(min = 320.dp)
            .background(Brush.verticalGradient(listOf(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.background)), RoundedCornerShape(10.dp))
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
    ) {
        Image(painterResource("logo_ui.png"), null, Modifier.size(76.dp))
        Text("CloudStream", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text(if (hasProviders) "Choose a provider with a home page, or explore the catalog." else "Install a provider to stream titles, or browse the catalog first.")
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(onClick = { nav.navigate(Screen.Extensions) }, modifier = Modifier.tvFocus()) { Text(if (hasProviders) "Extensions" else "Install extensions") }
            OutlinedButton(onClick = { nav.navigate(Screen.Catalog(BrowseCategory.MOVIES)) }, modifier = Modifier.tvFocus()) { Text("Explore catalog", color = Color.White) }
        }
    }
}

package com.lagradost.cloudstream3.desktop.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SortByAlpha
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.lagradost.cloudstream3.APIHolder
import com.lagradost.cloudstream3.desktop.ui.components.TitleFilter
import com.lagradost.cloudstream3.desktop.ui.components.TvEmptyIcon
import com.lagradost.cloudstream3.desktop.ui.components.searchFieldColors
import com.lagradost.cloudstream3.desktop.ui.components.tvFocus
import com.lagradost.cloudstream3.desktop.ui.navigation.NavController
import com.lagradost.cloudstream3.desktop.ui.navigation.Screen
import com.lagradost.cloudstream3.desktop.ui.screens.browse.BrowseCategory
import com.lagradost.cloudstream3.desktop.ui.theme.LocalTvMode
import com.lagradost.common.storage.DesktopBookmark
import com.lagradost.common.storage.DesktopDataStore
import com.lagradost.common.storage.WatchList

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ComposeLibraryScreen(navController: NavController) {
    val tv = LocalTvMode.current
    val updates by DesktopDataStore.libraryUpdates.collectAsState()
    var list by rememberSaveable { mutableStateOf<WatchList?>(null) }
    var query by rememberSaveable { mutableStateOf("") }
    var alphabetical by rememberSaveable { mutableStateOf(false) }
    var showError by remember { mutableStateOf<String?>(null) }
    val titles = remember(list, updates, query, alphabetical) {
        val source = if (list == null) DesktopDataStore.getBookmarks() else DesktopDataStore.getWatchLists().filter { it.list == list }.map { it.title }
        val found = source.filter { it.name.contains(query.trim(), ignoreCase = true) }
        if (alphabetical) found.sortedBy { it.name.lowercase() } else found.asReversed()
    }
    fun open(title: DesktopBookmark) {
        val provider = APIHolder.getApiFromNameNull(title.apiName)
        if (provider == null) showError = "Install or enable ${title.apiName} to open this title."
        else navController.navigate(Screen.Details(provider, title.url, title.name, title.posterUrl))
    }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(if (tv) "Library" else "Favourites", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            if (tv) Spacer(Modifier.weight(.9f))
            OutlinedTextField(query, { query = it }, Modifier.weight(1f), singleLine = true,
                shape = if (tv) RoundedCornerShape(28.dp) else OutlinedTextFieldDefaults.shape,
                colors = searchFieldColors(),
                leadingIcon = { Icon(Icons.Default.Search, null) }, placeholder = { Text("Search library") })
            IconToggleButton(alphabetical, { alphabetical = it }, Modifier.tvFocus()) { Icon(Icons.Default.SortByAlpha, "Sort by title") }
            IconButton(onClick = { titles.randomOrNull()?.let(::open) }, enabled = titles.isNotEmpty(), modifier = Modifier.tvFocus()) { Icon(Icons.Default.Shuffle, "Random title") }
        }
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TitleFilter("Favourites", list == null) { list = null }
            WatchList.entries.forEach { status ->
                TitleFilter(status.label, list == status) { list = status }
            }
        }
        Box(modifier = Modifier.weight(1f)) {
            if (titles.isEmpty()) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (tv) TvEmptyIcon(if (query.isNotBlank()) Icons.Default.Search else Icons.Outlined.Bookmarks)
                    Text(
                        if (query.isNotBlank()) "No matches" else if (list == null) "No favourites yet" else "This list is empty",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (tv) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        if (tv && query.isNotBlank()) "Try another title or clear your search."
                        else if (!tv && list == null) "Use the heart on a title’s details page to save it here."
                        else if (tv) "Open a title and select + to save it here."
                        else "Select + on the TV details page to save a title here.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    Button(onClick = {
                        if (tv && query.isNotBlank()) query = ""
                        else navController.navigate(Screen.Catalog(BrowseCategory.MOVIES))
                    }, modifier = Modifier.tvFocus(24.dp)) {
                        Text(if (tv && query.isNotBlank()) "Clear search" else "Explore titles")
                    }
                }
            } else {
                val gridScale by com.lagradost.cloudstream3.desktop.ui.theme.AppearanceConfig.gridScale.collectAsState()
                val minSize = when (gridScale) {
                    "Compact" -> 120.dp
                    "Large" -> 180.dp
                    else -> 150.dp
                }

                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = minSize),
                    contentPadding = PaddingValues(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(titles, key = { it.id }) { bookmark ->
                        BookmarkCard(
                            bookmark = bookmark,
                            onClick = { open(bookmark) },
                            onDelete = {
                                if (list == null) DesktopDataStore.removeBookmark(bookmark.id)
                                else DesktopDataStore.setWatchList(bookmark, null)
                            },
                        )
                    }
                }
            }
        }
    }

    if (showError != null) {
        AlertDialog(
            onDismissRequest = { showError = null },
            title = { Text("Provider Missing") },
            text = { Text(showError!!) },
            confirmButton = {
                Button(onClick = { showError = null }) { Text("OK") }
            },
        )
    }
}

@Composable
fun BookmarkCard(bookmark: DesktopBookmark, onClick: () -> Unit, onDelete: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(260.dp).tvFocus()
            .clickable { onClick() },
        shape = RoundedCornerShape(8.dp),
        elevation = CardDefaults.cardElevation(4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Poster
                if (bookmark.posterUrl != null) {
                    AsyncImage(
                        model = bookmark.posterUrl,
                        contentDescription = bookmark.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp)),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .background(Color.DarkGray),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("No Poster", color = MaterialTheme.colorScheme.onSurface)
                    }
                }

                // Title & Provider
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = bookmark.name,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = bookmark.apiName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Delete Button (Top Right over Poster)
            IconButton(
                onClick = onDelete,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .size(32.dp).tvFocus()
                    .background(Color.Black.copy(alpha = 0.5f), RoundedCornerShape(16.dp)),
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Remove from list",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

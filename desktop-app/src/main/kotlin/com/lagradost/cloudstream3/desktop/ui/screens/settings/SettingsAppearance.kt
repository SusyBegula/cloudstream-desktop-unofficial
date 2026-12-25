package com.lagradost.cloudstream3.desktop.ui.screens.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lagradost.cloudstream3.desktop.ui.components.tvFocus
import com.lagradost.cloudstream3.desktop.ui.screens.home.ProfilesDialog
import com.lagradost.common.storage.DesktopDataStore

@Composable
fun SettingsAppearance() {
    val tv by AppearanceConfig.tvMode.collectAsState()
    val profile by DesktopDataStore.activeProfile.collectAsState()
    var showProfiles by remember { mutableStateOf(false) }
    if (showProfiles) ProfilesDialog { showProfiles = false }
    val scale by AppearanceConfig.gridScale.collectAsState()
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ListItem(
            headlineContent = { Text("Android TV layout") },
            supportingContent = { Text("Use the side rail and remote controls. Turn off to restore the desktop header.") },
            trailingContent = { Switch(checked = tv, onCheckedChange = AppearanceConfig::setTvMode, modifier = Modifier.tvFocus()) },
        )
        OutlinedButton(modifier = Modifier.tvFocus(), onClick = { showProfiles = true }) { Text("Switch profile · ${profile.name}", color = MaterialTheme.colorScheme.onSurface) }
        Text("Grid size", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            listOf("Compact", "Normal", "Large").forEach { size ->
                FilterChip(modifier = Modifier.tvFocus(), selected = scale == size, onClick = { AppearanceConfig.setGridScale(size) }, label = { Text(size) })
            }
        }
    }
}

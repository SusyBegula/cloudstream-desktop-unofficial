package com.lagradost.cloudstream3.desktop.ui.screens.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lagradost.cloudstream3.desktop.ui.components.tvFocus
import com.lagradost.cloudstream3.desktop.ui.navigation.NavController
import com.lagradost.cloudstream3.desktop.ui.navigation.Screen
import com.lagradost.cloudstream3.desktop.ui.theme.LocalTvMode

enum class SettingsTab(val title: String) {
    PLAYER("Player"),
    APPEARANCE("Appearance"),
    NETWORK("Network"),
    ADVANCED("Advanced"),
    ABOUT("About"),
}

@Composable
fun ComposeSettingsScreen(navController: NavController, onErrorLogs: () -> Unit = {}) {
    var selectedTab by remember { mutableStateOf(SettingsTab.PLAYER) }

    val settingsContent: @Composable () -> Unit = {
        when (selectedTab) {
            SettingsTab.APPEARANCE -> SettingsAppearance()
            SettingsTab.PLAYER -> SettingsPlayer()
            SettingsTab.NETWORK -> SettingsNetwork()
            SettingsTab.ADVANCED -> SettingsAdvanced(onErrorLogs)
            SettingsTab.ABOUT -> SettingsAbout()
        }
    }
    if (LocalTvMode.current) {
        Row(Modifier.fillMaxSize().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(28.dp)) {
            Column(Modifier.fillMaxWidth(.26f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Settings", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                SettingsTab.entries.forEach { tab ->
                    NavigationDrawerItem(
                        label = { Text(tab.title) },
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        modifier = Modifier.tvFocus(),
                    )
                }
                NavigationDrawerItem(
                    label = { Text("Extensions") },
                    selected = false,
                    onClick = { navController.navigate(Screen.Extensions) },
                    modifier = Modifier.tvFocus(),
                )
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(selectedTab.title, style = MaterialTheme.typography.headlineSmall)
                settingsContent()
            }
        }
        return
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 800.dp)
                .fillMaxHeight()
                .padding(24.dp),
            horizontalAlignment = Alignment.Start,
        ) {
            Text("Settings", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(24.dp))

            ScrollableTabRow(
                selectedTabIndex = selectedTab.ordinal,
                containerColor = Color.Transparent,
                contentColor = MaterialTheme.colorScheme.primary,
                edgePadding = 0.dp,
                divider = {},
                indicator = { tabPositions ->
                    if (selectedTab.ordinal < tabPositions.size) {
                        TabRowDefaults.SecondaryIndicator(
                            Modifier.tabIndicatorOffset(tabPositions[selectedTab.ordinal]),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                },
            ) {
                SettingsTab.values().forEach { tab ->
                    Tab(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        text = {
                            Text(
                                tab.title,
                                color = if (selectedTab == tab) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = if (selectedTab == tab) FontWeight.Bold else FontWeight.Normal,
                            )
                        },
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Box(modifier = Modifier.fillMaxSize()) {
                settingsContent()
            }
        }
    }
}

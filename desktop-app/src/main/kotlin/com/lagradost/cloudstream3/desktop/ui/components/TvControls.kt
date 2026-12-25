package com.lagradost.cloudstream3.desktop.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.lagradost.cloudstream3.desktop.ui.theme.LocalTvMode

@Composable
internal fun searchFieldColors() = if (LocalTvMode.current) {
    OutlinedTextFieldDefaults.colors(
        focusedContainerColor = MaterialTheme.colorScheme.surface,
        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
        focusedLeadingIconColor = MaterialTheme.colorScheme.primary,
    )
} else OutlinedTextFieldDefaults.colors()

@Composable
internal fun TitleFilter(label: String, selected: Boolean, onClick: () -> Unit) {
    if (!LocalTvMode.current) {
        FilterChip(selected, onClick, { Text(label) })
        return
    }
    FilterChip(
        selected, onClick, { Text(label) }, modifier = Modifier.tvFocus(24.dp), shape = CircleShape,
        colors = FilterChipDefaults.filterChipColors(
            containerColor = MaterialTheme.colorScheme.surface,
            labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
            selectedContainerColor = MaterialTheme.colorScheme.primary,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
        ),
        border = null,
    )
}

@Composable
internal fun TvEmptyIcon(icon: ImageVector) {
    val color = MaterialTheme.colorScheme.primary
    Box(Modifier.size(80.dp).background(color.copy(alpha = .05f), CircleShape), contentAlignment = Alignment.Center) {
        Box(Modifier.size(60.dp).background(color.copy(alpha = .1f), CircleShape), contentAlignment = Alignment.Center) {
            Icon(icon, null, Modifier.size(30.dp), tint = color)
        }
    }
    Spacer(Modifier.height(20.dp))
}

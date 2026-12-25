package com.lagradost.cloudstream3.desktop.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf
import com.lagradost.common.storage.DesktopDataStore
import kotlinx.coroutines.flow.MutableStateFlow

val LocalTvMode = staticCompositionLocalOf { false }

object AppearanceConfig {
    private const val PREF_TV = "pref_tv_layout"
    val tvMode = MutableStateFlow(DesktopDataStore.getKey<Boolean>(PREF_TV) ?: true)
    val gridScale = MutableStateFlow(DesktopDataStore.getKey<String>("pref_grid_scale") ?: "Normal")

    fun setTvMode(enabled: Boolean) {
        DesktopDataStore.setKey(PREF_TV, enabled)
        tvMode.value = enabled
    }

    fun setGridScale(scale: String) {
        DesktopDataStore.setKey("pref_grid_scale", scale)
        gridScale.value = scale
    }
}

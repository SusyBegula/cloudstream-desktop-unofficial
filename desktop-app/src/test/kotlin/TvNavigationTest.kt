@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class, androidx.compose.ui.InternalComposeUiApi::class)

package com.lagradost.cloudstream3.desktop.ui

import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.PointerButton
import androidx.compose.ui.input.pointer.PointerEventType
import com.lagradost.cloudstream3.MainAPI
import com.lagradost.cloudstream3.Score
import com.lagradost.cloudstream3.TvType
import com.lagradost.cloudstream3.desktop.ui.components.LocalDesktopTheme
import com.lagradost.cloudstream3.desktop.ui.navigation.NavController
import com.lagradost.cloudstream3.desktop.ui.navigation.Screen
import com.lagradost.cloudstream3.desktop.ui.screens.ComposeDownloadsScreen
import com.lagradost.cloudstream3.desktop.ui.screens.ComposeExtensionScreen
import com.lagradost.cloudstream3.desktop.ui.screens.ComposeHomeScreen
import com.lagradost.cloudstream3.desktop.ui.screens.ComposeLibraryScreen
import com.lagradost.cloudstream3.desktop.ui.screens.DetailsContent
import com.lagradost.cloudstream3.desktop.ui.screens.SearchScreen
import com.lagradost.cloudstream3.desktop.ui.screens.browse.BrowseCategory
import com.lagradost.cloudstream3.desktop.ui.screens.details.TitleInfo
import com.lagradost.cloudstream3.desktop.ui.screens.home.HeroCache
import com.lagradost.cloudstream3.desktop.ui.screens.home.HeroMeta
import com.lagradost.cloudstream3.desktop.ui.screens.home.HomeHeroCarousel
import com.lagradost.cloudstream3.desktop.ui.screens.home.HomeViewModel
import com.lagradost.cloudstream3.desktop.ui.screens.player.PlaybackAction
import com.lagradost.cloudstream3.desktop.ui.screens.player.TvPlaybackControls
import com.lagradost.cloudstream3.desktop.ui.screens.player.TvPlaybackState
import com.lagradost.cloudstream3.desktop.ui.screens.player.episodeCaption
import com.lagradost.cloudstream3.desktop.ui.screens.player.timeLabel
import com.lagradost.cloudstream3.desktop.ui.screens.settings.ComposeSettingsScreen
import com.lagradost.cloudstream3.desktop.ui.theme.AppearanceConfig
import com.lagradost.cloudstream3.desktop.ui.theme.LocalTvMode
import com.lagradost.cloudstream3.desktop.ui.theme.televisionColors
import com.lagradost.cloudstream3.desktop.ui.theme.televisionScheme
import com.lagradost.cloudstream3.newMovieLoadResponse
import com.lagradost.cloudstream3.newMovieSearchResponse
import com.lagradost.common.storage.*
import java.io.File
import kotlin.test.*
import kotlinx.coroutines.runBlocking

class TvNavigationTest {
    @Test
    fun railMatchesAndroidAndKeepsDesktopDestinations() {
        assertEquals(listOf(Screen.Home, Screen.Search, Screen.Library, Screen.Downloads, Screen.Settings), tvRail.map { it.target })
        assertEquals(BrowseCategory.entries.map { Screen.Catalog(it) } + listOf(Screen.Browse, Screen.Extensions), desktopShortcuts.map { it.target })
        val nav = NavController()
        nav.search("A title")
        assertEquals("A title", nav.consumeSearchTitle())
        assertNull(nav.consumeSearchTitle())
        nav.goBack()
        assertEquals(Screen.Home, nav.currentScreen)
    }

    @Test
    fun separateProfileDoesNotChangeOriginalLibrary() {
        val db = DesktopDataStore
        db.switchProfile(db.profiles.value.first())
        assertEquals("user_bookmarks", db.profileKey("user_bookmarks"))
        val before = db.getBookmarks()
        val history = db.getAllWatchHistory()
        val title = DesktopBookmark("id", "Movie", "url", "Example", null)
        db.addProfile("Viewer ${db.profiles.value.size}")
        try {
            assertTrue(db.getBookmarks().isEmpty())
            db.addBookmark(title)
            db.setWatchList(title, WatchList.WATCHING)
            db.setWatchList(title, WatchList.COMPLETED)
            assertEquals(SavedTitle(title, WatchList.COMPLETED), db.getWatchLists().single())
            db.setWatchList(title, null)
            assertTrue(db.getWatchLists().isEmpty())
            assertEquals(title, db.getBookmarks().single())
            db.setLastWatched(WatchHistory("id", "Movie", "url", "Example", null, null, null, null, 50, 100))
            assertEquals(50L, db.getLastWatched("id")?.position)
        } finally {
            db.switchProfile(db.profiles.value.first())
        }
        assertEquals(before, db.getBookmarks())
        assertEquals(history, db.getAllWatchHistory())
    }

    @Test
    fun playbackOffersOnlyAvailableControlsAndBackHidesFirst() {
        val controls = TvPlaybackState(canSwitch = false, hasNext = false)
        val calls = mutableListOf<PlaybackAction>()
        val commands = mutableListOf<String>()
        controls.command = { commands.add(it) }
        controls.seekTo(.25f, 60L)
        controls.seekTo(2f, 60L)
        controls.seekTo(.5f, 0L)
        assertEquals(listOf("seek 15 absolute", "seek 60 absolute"), commands)
        assertFalse(PlaybackAction.SOURCE in controls.actions)
        assertFalse(PlaybackAction.NEXT in controls.actions)
        assertFalse(controls.key("f", calls::add))
        controls.key("UP", calls::add)
        controls.key("ENTER", calls::add)
        controls.key("RIGHT", calls::add)
        controls.key("ENTER", calls::add)
        controls.key("RIGHT", calls::add)
        controls.key("ENTER", calls::add)
        controls.key("ESC", calls::add)
        assertFalse(controls.visible)
        controls.key("ESC", calls::add)
        assertEquals(listOf(PlaybackAction.PLAY, PlaybackAction.REWIND, PlaybackAction.FORWARD, PlaybackAction.BACK), calls)
    }

    @Test
    fun arrowKeysSeekUntilControlsAreExplicitlyFocused() {
        val controls = TvPlaybackState(canSwitch = true, hasNext = true)
        val calls = mutableListOf<PlaybackAction>()
        fun press(key: String) = assertTrue(controls.key(key, calls::add))

        press("RIGHT")
        press("RIGHT")
        press("ENTER")
        controls.paused = true
        press("LEFT")
        assertFalse(controls.keyboard)
        assertEquals(listOf(PlaybackAction.FORWARD, PlaybackAction.FORWARD, PlaybackAction.PLAY, PlaybackAction.REWIND), calls)
        calls.clear()

        press("UP")
        assertEquals(PlaybackAction.PLAY, controls.selected)
        press("RIGHT")
        assertEquals(PlaybackAction.REWIND, controls.selected)
        assertTrue(calls.isEmpty())
        press("DOWN")
        assertFalse(controls.visible)
        press("LEFT")
        assertTrue(controls.visible)
        press("RIGHT")
        assertEquals(listOf(PlaybackAction.REWIND, PlaybackAction.FORWARD), calls)

        press("UP")
        controls.hide()
        controls.reveal()
        press("LEFT")
        assertEquals(PlaybackAction.REWIND, calls.last())
    }

    @Test
    fun playerLabelsSeparateEpisodeTitlesFromNumbers() {
        assertNull(episodeCaption(null, null, "A movie"))
        assertEquals("S1 · E1  Pilot", episodeCaption(1, 1, " Pilot "))
        assertEquals("S2 · E4", episodeCaption(2, 4, "S2E4"))
        assertEquals("E4", episodeCaption(null, 4, "Episode 4"))
        assertEquals("0:04", timeLabel(4))
        assertEquals("3:02:06", timeLabel(10926))
    }

    @Test
    fun playbackSettingsKeepKeyboardFocusUntilDismissed() {
        val controls = TvPlaybackState(canSwitch = true, hasNext = true)
        val calls = mutableListOf<PlaybackAction>()
        controls.activate(PlaybackAction.SETTINGS, calls::add)
        assertEquals(PlaybackAction.SPEED, controls.selected)
        controls.key("DOWN", calls::add)
        controls.key("ENTER", calls::add)
        assertEquals(listOf(PlaybackAction.AUDIO), calls)
        assertTrue(controls.menu)
        controls.key("ESC", calls::add)
        assertFalse(controls.menu)
        assertTrue(controls.visible)
        assertEquals(PlaybackAction.SETTINGS, controls.selected)
        controls.key("UP", calls::add)
        assertEquals(PlaybackAction.BACK, controls.selected)
        controls.key("DOWN", calls::add)
        assertEquals(PlaybackAction.PLAY, controls.selected)
    }

    @Test
    fun timelineDragSeeksOnceOnRelease() {
        val controls = TvPlaybackState(canSwitch = true, hasNext = true)
        val commands = mutableListOf<String>()
        controls.command = { commands.add(it) }
        val scene = ImageComposeScene(1280, 720) {
            TvPlaybackControls(controls, "The Crossing", 4, 1000, 0) {}
        }
        try {
            scene.render(0L).close()
            scene.sendPointerEvent(PointerEventType.Press, Offset(200f, 630f), button = PointerButton.Primary)
            scene.sendPointerEvent(PointerEventType.Move, Offset(640f, 630f))
            scene.render(100_000_000L).close()
            assertTrue(controls.dragging)
            assertTrue(commands.isEmpty())
            scene.sendPointerEvent(PointerEventType.Release, Offset(640f, 630f), button = PointerButton.Primary)
            assertFalse(controls.dragging)
            val seconds = commands.single().removePrefix("seek ").removeSuffix(" absolute").toInt()
            assertTrue(seconds in 480..520, "Expected a seek near the middle, got $seconds")
        } finally {
            scene.close()
        }
    }

    @Test
    fun renderDetailsAndPlaybackAtTelevisionSize() {
        val provider = object : MainAPI() { override var name = "Example" }
        val movie = runBlocking {
            provider.newMovieLoadResponse("The Crossing", "https://example.org/movie", TvType.Movie, "media") {
                year = 2024
                duration = 94
                score = Score.from10(7.6)
                tags = listOf("Adventure", "Drama")
                plot = "A small crew takes the long way home."
            }
        }
        val nav = NavController().apply { navigate(Screen.Details(provider, movie.url)) }
        val controls = TvPlaybackState(true, true)
        var played = false
        val scene = ImageComposeScene(1280, 720) {
            val scope = rememberCoroutineScope()
            val home = remember { HomeViewModel(scope) }
            val theme = televisionColors()
            CompositionLocalProvider(LocalTvMode provides true, LocalDesktopTheme provides theme) {
                MaterialTheme(colorScheme = televisionScheme(theme)) {
                    TvAppShell(nav, home) {
                        DetailsContent(nav, provider, movie, 0, onPlay = { played = true },
                            titleInfo = TitleInfo(certification = "PG", directors = "Sam Lee"))
                    }
                }
            }
        }
        try {
            scene.render(0L).close()
            scene.render(300_000_000L).use { image -> File("build/tv-details.png").writeBytes(image.encodeToData()!!.bytes) }
            scene.sendKeyEvent(KeyEvent(Key.Enter, KeyEventType.KeyDown))
            scene.sendKeyEvent(KeyEvent(Key.Enter, KeyEventType.KeyUp))
            scene.render(350_000_000L).close()
            assertTrue(played, "Play should have initial focus")
            scene.sendKeyEvent(KeyEvent(Key.Escape, KeyEventType.KeyDown))
            assertEquals(Screen.Home, nav.currentScreen)
            scene.setContent {
                MaterialTheme(colorScheme = televisionScheme(televisionColors())) {
                    TvPlaybackControls(controls, movie.name, 720, 5640, 0) {}
                }
            }
            scene.render(400_000_000L).close()
            scene.render(600_000_000L).use { image -> File("build/tv-controls.png").writeBytes(image.encodeToData()!!.bytes) }
        } finally {
            scene.close()
        }
    }

    @Test
    fun canSwitchBetweenDesktopAndTvShells() {
        val initial = AppearanceConfig.tvMode.value
        AppearanceConfig.setTvMode(true)
        val scene = ImageComposeScene(1100, 650) { CloudstreamApp() }
        try {
            scene.render(0L).close()
            scene.render(200_000_000L).close()
            AppearanceConfig.setTvMode(false)
            scene.render(300_000_000L).close()
            scene.render(500_000_000L).close()
            assertEquals(false, DesktopDataStore.getKey<Boolean>("pref_tv_layout"))
            AppearanceConfig.setTvMode(true)
            scene.render(600_000_000L).close()
            assertEquals(true, DesktopDataStore.getKey<Boolean>("pref_tv_layout"))
        } finally {
            scene.close()
            AppearanceConfig.setTvMode(initial)
        }
    }

    @Test
    fun featuredTitlesRenderWithoutNetworkAccess() {
        val provider = object : MainAPI() { override var name = "Test" }
        val titles = listOf("Crossing", "Tomorrow").map {
            provider.newMovieSearchResponse(it, "https://example.org/$it", fix = false)
        }
        val keys = titles.map { "${provider.name}_${it.url}" }
        keys.forEach {
            HeroCache.cache[it] = HeroMeta(null, listOf("Drama"), "A journey home.", "8.1", 2024, 90, "Sample cast")
        }
        val scene = ImageComposeScene(960, 540) {
            CompositionLocalProvider(LocalTvMode provides true) {
                HomeHeroCarousel(titles, provider) { _, _ -> }
            }
        }
        try {
            repeat(6) { scene.render(it * 100_000_000L).close() }
        } finally {
            scene.close()
            keys.forEach { HeroCache.cache.remove(it) }
        }
    }

    @Test
    fun compactWelcomeScreenOpensExtensionsFromKeyboard() {
        val nav = NavController()
        val scene = ImageComposeScene(820, 540) {
            val scope = rememberCoroutineScope()
            val home = remember { HomeViewModel(scope) }
            val theme = televisionColors()
            CompositionLocalProvider(LocalTvMode provides true, LocalDesktopTheme provides theme) {
                MaterialTheme(colorScheme = televisionScheme(theme)) {
                    TvAppShell(nav, home) { ComposeHomeScreen(nav, home) }
                }
            }
        }
        try {
            repeat(5) { scene.render(it * 100_000_000L).close() }
            scene.render(500_000_000L).use { File("build/tv-compact.png").writeBytes(it.encodeToData()!!.bytes) }
            for (key in listOf(Key.DirectionRight, Key.Enter)) {
                scene.sendKeyEvent(KeyEvent(key, KeyEventType.KeyDown))
                scene.sendKeyEvent(KeyEvent(key, KeyEventType.KeyUp))
            }
            assertEquals(Screen.Extensions, nav.currentScreen)
        } finally {
            scene.close()
        }
    }

    @Test
    fun keyboardOpensLibraryAndReturnsHome() {
        val nav = NavController()
        val scene = ImageComposeScene(1100, 650) {
            val scope = rememberCoroutineScope()
            val home = remember { HomeViewModel(scope) }
            val theme = televisionColors()
            CompositionLocalProvider(LocalTvMode provides true, LocalDesktopTheme provides theme) {
                MaterialTheme(colorScheme = televisionScheme(theme)) {
                    TvAppShell(nav, home) {
                        when (nav.currentScreen) {
                            Screen.Home -> ComposeHomeScreen(nav, home)
                            Screen.Search -> SearchScreen(nav, home, rememberLazyGridState())
                            Screen.Extensions -> ComposeExtensionScreen(nav)
                            Screen.Library -> ComposeLibraryScreen(nav)
                            Screen.Settings -> ComposeSettingsScreen(nav)
                            Screen.Downloads -> ComposeDownloadsScreen(nav)
                            else -> Unit
                        }
                    }
                }
            }
        }
        var time = 0L
        fun render(name: String? = null) {
            repeat(7) { scene.render(time).close(); time += 100_000_000L }
            if (name != null) scene.render(time).use { image ->
                File("build/$name.png").writeBytes(image.encodeToData()!!.bytes)
            }
        }
        fun press(key: Key) {
            scene.sendKeyEvent(KeyEvent(key, KeyEventType.KeyDown))
            scene.sendKeyEvent(KeyEvent(key, KeyEventType.KeyUp))
            render()
        }
        try {
            render("tv-home")
            press(Key.DirectionDown)
            press(Key.Enter)
            assertEquals(Screen.Search, nav.currentScreen)
            render("tv-search")
            press(Key.Escape)
            assertEquals(Screen.Home, nav.currentScreen)
            nav.navigate(Screen.Extensions)
            render("tv-extensions")
            press(Key.Escape)
            assertEquals(Screen.Home, nav.currentScreen)
            press(Key.DirectionDown)
            press(Key.DirectionDown)
            press(Key.Enter)
            render("tv-library")
            assertEquals(Screen.Library, nav.currentScreen)
            press(Key.DirectionDown)
            press(Key.Enter)
            assertEquals(Screen.Downloads, nav.currentScreen)
            render("tv-downloads")
            press(Key.DirectionDown)
            press(Key.Enter)
            assertEquals(Screen.Settings, nav.currentScreen)
            render("tv-settings")
            repeat(3) { press(Key.Escape) }
            assertEquals(Screen.Home, nav.currentScreen)
        } finally {
            scene.close()
        }
    }
}

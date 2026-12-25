package com.lagradost.common.storage

import com.fasterxml.jackson.core.type.TypeReference
import com.fasterxml.jackson.databind.DeserializationFeature
import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import com.fasterxml.jackson.module.kotlin.readValue
import com.lagradost.common.logging.AppLogger
import com.lagradost.common.platform.PlatformPaths
import kotlinx.coroutines.flow.MutableStateFlow
import java.io.File
import java.util.concurrent.ConcurrentHashMap

data class ViewerProfile(val id: String, val name: String)

enum class WatchList(val label: String) {
    WATCHING("Watching"),
    PLAN_TO_WATCH("Plan to watch"),
    ON_HOLD("On hold"),
    DROPPED("Dropped"),
    COMPLETED("Completed"),
}

data class SavedTitle(val title: DesktopBookmark, val list: WatchList)

data class DesktopBookmark(
    // E.g., "${apiName}_${url.hashCode()}"
    val id: String,
    val name: String,
    val url: String,
    val apiName: String,
    val posterUrl: String?,
)

data class WatchHistory(
    // E.g., "${apiName}_${showUrl.hashCode()}"
    val parentId: String,
    val showName: String,
    val showUrl: String,
    val apiName: String,
    val posterUrl: String?,
    // Episode number, or null if it's a movie
    val episode: Int?,
    // Season number, or null if it's a movie
    val season: Int?,
    // The specific URL/ID of the episode, useful for resuming
    val episodeId: String?,
    // watched time in seconds
    val position: Long,
    // total duration in seconds
    val duration: Long,
    val updateTime: Long = System.currentTimeMillis(),
)

data class PluginUpdateRecord(
    val pluginName: String,
    val version: Int,
    val iconUrl: String?,
    val timestamp: Long = System.currentTimeMillis(),
)

data class DownloadedItemRecord(
    val id: String,
    val showName: String,
    val showUrl: String,
    val episodeId: String?,
    val episodeTitle: String,
    val season: Int?,
    val episode: Int?,
    val posterUrl: String?,
    val localFilePath: String,
    val totalBytes: Long,
    val downloadDate: Long = System.currentTimeMillis(),
)

object DesktopDataStore {
    @PublishedApi internal val mapper: ObjectMapper =
        jacksonObjectMapper()
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false)

    private val appDataDir = PlatformPaths.appDataDir
    private val dataFile = File(PlatformPaths.dataDir, "datastore.json")

    @PublishedApi internal val cache = ConcurrentHashMap<String, String>()

    /** Call this early in app lifecycle to safely trigger <clinit> outside the plugin sandbox */
    fun init() {}

    val historyUpdates = MutableStateFlow(0)
    val pluginUpdatesFlow = MutableStateFlow(0)

    init {
        if (!dataFile.exists()) {
            dataFile.writeText("{}")
        } else {
            try {
                val map: Map<String, String> = mapper.readValue(dataFile)
                cache.putAll(map)
            } catch (e: Exception) {
                AppLogger.e("Failed to load datastore.json", e)
            }
        }
    }

    private fun saveToFile() {
        try {
            mapper.writeValue(dataFile, cache.toMap())
        } catch (e: Exception) {
            AppLogger.e("Failed to save datastore.json", e)
        }
    }

    fun <T> setKey(
        key: String,
        value: T,
    ) {
        try {
            val json = mapper.writeValueAsString(value)
            cache[key] = json
            saveToFile()
        } catch (e: Exception) {
            AppLogger.e("Failed to serialize key $key", e)
        }
    }

    fun <T> getKey(
        key: String,
        clazz: Class<T>,
    ): T? {
        val json = cache[key] ?: return null
        return try {
            mapper.readValue(json, clazz)
        } catch (e: Exception) {
            null
        }
    }

    inline fun <reified T> getKey(key: String): T? {
        val json = cache[key] ?: return null
        return try {
            mapper.readValue(json)
        } catch (e: Exception) {
            null
        }
    }

    fun removeKey(key: String) {
        if (cache.remove(key) != null) {
            saveToFile()
        }
    }

    // The original profile keeps the original storage keys. No migration is required.
    private val defaultProfile = ViewerProfile("default", "Default")
    val profiles = MutableStateFlow(listOf(defaultProfile) + getKey<List<ViewerProfile>>("viewer_profiles").orEmpty())
    val activeProfile = MutableStateFlow(
        profiles.value.firstOrNull { it.id == getKey<String>("active_profile") } ?: defaultProfile,
    )
    val libraryUpdates = MutableStateFlow(0)

    fun switchProfile(profile: ViewerProfile) {
        require(profile in profiles.value)
        setKey("active_profile", profile.id)
        activeProfile.value = profile
        historyUpdates.value++
        libraryUpdates.value++
    }

    fun addProfile(name: String) {
        val clean = name.trim()
        require(clean.isNotBlank() && profiles.value.none { it.name.equals(clean, true) })
        val profile = ViewerProfile(java.util.UUID.randomUUID().toString(), clean)
        profiles.value += profile
        setKey("viewer_profiles", profiles.value.drop(1))
        switchProfile(profile)
    }

    fun profileKey(key: String): String = profileKey(key, activeProfile.value.id)

    fun getWatchLists(): List<SavedTitle> = getKey<List<SavedTitle>>(profileKey("watch_lists")).orEmpty()

    fun setWatchList(title: DesktopBookmark, list: WatchList?) {
        val remaining = getWatchLists().filterNot { it.title.id == title.id }
        setKey(profileKey("watch_lists"), if (list == null) remaining else remaining + SavedTitle(title, list))
        libraryUpdates.value++
    }

    private val bookmarksKey get() = profileKey("user_bookmarks")

    fun getBookmarks(): List<DesktopBookmark> {
        val json = cache[bookmarksKey] ?: return emptyList()
        return try {
            mapper.readValue(json, object : TypeReference<List<DesktopBookmark>>() {})
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun addBookmark(bookmark: DesktopBookmark) {
        val current = getBookmarks().toMutableList()
        // Remove if already exists to update it
        current.removeAll { it.id == bookmark.id }
        current.add(bookmark)
        setKey(bookmarksKey, current)
        libraryUpdates.value++
    }

    fun removeBookmark(id: String) {
        val current = getBookmarks().toMutableList()
        current.removeAll { it.id == id }
        setKey(bookmarksKey, current)
        libraryUpdates.value++
    }

    fun isBookmarked(id: String): Boolean {
        return getBookmarks().any { it.id == id }
    }

    private val watchHistoryKey get() = profileKey("user_watch_history")

    fun getAllWatchHistory(): List<WatchHistory> {
        val json = cache[watchHistoryKey] ?: return emptyList()
        return try {
            mapper.readValue(json, object : TypeReference<List<WatchHistory>>() {})
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun clearAllWatchHistory() {
        removeKey(watchHistoryKey)
        historyUpdates.value++
    }

    fun removeWatchHistory(parentId: String) {
        val current = getAllWatchHistory().toMutableList()
        val removed = current.removeIf { it.parentId == parentId }
        if (removed) {
            setKey(watchHistoryKey, current)
            historyUpdates.value++
        }
    }

    /**
     * Unique resume key per show/episode (Android stores position per episode id).
     */
    fun watchHistoryId(
        apiName: String,
        showUrl: String,
        season: Int? = null,
        episode: Int? = null,
        episodeData: String? = null,
    ): String {
        val base = "${apiName}_${showUrl.hashCode()}"
        return if (season != null || episode != null || !episodeData.isNullOrBlank()) {
            "${base}_s${season ?: 0}_e${episode ?: 0}_${episodeData?.hashCode() ?: 0}"
        } else {
            base
        }
    }

    fun setLastWatched(history: WatchHistory) {
        // Store the real progress; resume logic handles completion thresholds.
        val normalizedDuration = history.duration.coerceAtLeast(0)
        val normalizedPosition = if (normalizedDuration > 0) {
            history.position.coerceIn(0, normalizedDuration)
        } else {
            history.position.coerceAtLeast(0)
        }

        val newHistory = history.copy(
            position = normalizedPosition,
            duration = normalizedDuration,
            updateTime = System.currentTimeMillis(),
        )

        val current = getAllWatchHistory().toMutableList()
        current.removeAll { it.parentId == newHistory.parentId && it.episodeId == newHistory.episodeId }
        current.add(newHistory)
        setKey(watchHistoryKey, current)
        historyUpdates.value++
    }

    fun getLastWatched(parentId: String): WatchHistory? {
        return getAllWatchHistory()
            .filter { it.parentId == parentId }
            .maxByOrNull { it.updateTime }
    }

    fun getLatestWatchHistoryForShow(showUrl: String): WatchHistory? {
        return getAllWatchHistory()
            .filter { it.showUrl == showUrl }
            .maxByOrNull { it.updateTime }
    }

    fun getEpisodeWatched(
        parentId: String,
        episodeId: String?,
    ): WatchHistory? {
        return getAllWatchHistory().find { it.parentId == parentId && it.episodeId == episodeId }
    }

    private const val UPDATES_HISTORY_KEY = "plugin_updates_history_v2"
    private const val UNREAD_UPDATES_KEY = "unread_plugin_updates"

    fun getUpdatesHistory(): List<PluginUpdateRecord> {
        val json = cache[UPDATES_HISTORY_KEY] ?: return emptyList()
        return try {
            mapper.readValue(json, object : TypeReference<List<PluginUpdateRecord>>() {})
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun addUpdateHistory(history: List<PluginUpdateRecord>) {
        if (history.isEmpty()) return

        val consolidatedHistory = history.sortedByDescending { it.timestamp }
            .distinctBy { it.pluginName }

        val current = getUpdatesHistory().toMutableList()
        val incomingNames = consolidatedHistory.map { it.pluginName }.toSet()
        current.removeAll { it.pluginName in incomingNames }

        current.addAll(0, consolidatedHistory) // add to top
        current.sortByDescending { it.timestamp }
        if (current.size > 50) {
            current.subList(50, current.size).clear()
        }
        setKey(UPDATES_HISTORY_KEY, current)
        pluginUpdatesFlow.value++
    }

    fun hasUnreadUpdates(): Boolean {
        return getKey<Boolean>(UNREAD_UPDATES_KEY) ?: false
    }

    fun setUnreadUpdates(hasUnread: Boolean) {
        setKey(UNREAD_UPDATES_KEY, hasUnread)
        pluginUpdatesFlow.value++
    }

    val downloadUpdates = MutableStateFlow(0)
    private const val DOWNLOADS_KEY = "offline_downloads_v1"

    fun getAllDownloads(): List<DownloadedItemRecord> {
        val json = cache[DOWNLOADS_KEY] ?: return emptyList()
        return try {
            mapper.readValue(json, object : TypeReference<List<DownloadedItemRecord>>() {})
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun saveDownload(download: DownloadedItemRecord) {
        val current = getAllDownloads().toMutableList()
        current.removeAll { it.id == download.id || it.localFilePath == download.localFilePath }
        current.add(download)
        setKey(DOWNLOADS_KEY, current)
        downloadUpdates.value++
    }

    fun removeDownload(id: String) {
        val current = getAllDownloads().toMutableList()
        val item = current.find { it.id == id }
        if (item != null) {
            try {
                File(item.localFilePath).delete()
            } catch (_: Exception) {}
            current.removeAll { it.id == id }
            setKey(DOWNLOADS_KEY, current)
            downloadUpdates.value++
        }
    }

    fun getDownloadedEpisode(showUrl: String, episodeId: String?): DownloadedItemRecord? {
        return getAllDownloads().find {
            it.showUrl == showUrl && it.episodeId == episodeId && File(it.localFilePath).exists()
        }
    }
}


internal fun profileKey(key: String, id: String): String = if (id == "default") key else "profile/$id/$key"

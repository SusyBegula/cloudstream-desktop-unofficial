package com.lagradost.cloudstream3.desktop.ui.screens.details

import org.json.JSONArray
import org.json.JSONObject

/** Supplemental display data from the same TMDB match as the backdrop. */
data class TitleInfo(
    val logo: String? = null,
    val certification: String? = null,
    val directors: String? = null,
    val creators: String? = null,
    val publicLink: String? = null,
)

private fun JSONArray?.objects() = (0 until (this?.length() ?: 0)).mapNotNull { this?.optJSONObject(it) }

private fun JSONObject.text(key: String) = optString(key).trim().takeUnless { it.isEmpty() || it == "null" }

internal fun JSONObject.titleInfo(isSeries: Boolean): TitleInfo {
    val language = text("original_language")
    val logo = optJSONObject("images")?.optJSONArray("logos").objects()
        .filter {
            val code = it.text("iso_639_1")
            (code == null || code == "en" || code == language) &&
                it.text("file_path")?.endsWith(".png", ignoreCase = true) == true
        }
        .maxByOrNull {
            when (it.text("iso_639_1")) {
                "en" -> 3
                null -> 1
                else -> 2
            }
        }?.text("file_path")

    val certification = if (isSeries) {
        optJSONObject("content_ratings")?.optJSONArray("results").objects()
            .firstOrNull { it.text("iso_3166_1") == "US" }?.text("rating")
    } else {
        optJSONObject("release_dates")?.optJSONArray("results").objects()
            .firstOrNull { it.text("iso_3166_1") == "US" }?.optJSONArray("release_dates").objects()
            .sortedByDescending { it.optInt("type") == 3 }
            .firstNotNullOfOrNull { it.text("certification") }
    }
    val directors = optJSONObject("credits")?.optJSONArray("crew").objects()
        .filter { it.text("job") == "Director" }.mapNotNull { it.text("name") }.distinct()
    val creators = optJSONArray("created_by").objects().mapNotNull { it.text("name") }.distinct()
    val kind = if (isSeries) "tv" else "movie"
    return TitleInfo(
        logo = logo?.let { "https://image.tmdb.org/t/p/w500$it" },
        certification = certification,
        directors = directors.joinToString().ifBlank { null },
        creators = creators.joinToString().ifBlank { null },
        publicLink = optInt("id").takeIf { it > 0 }?.let { "https://www.themoviedb.org/$kind/$it" },
    )
}

internal fun runtimeLabel(minutes: Int): String = when {
    minutes < 60 -> "${minutes}m"
    minutes % 60 == 0 -> "${minutes / 60}h"
    else -> "${minutes / 60}h ${minutes % 60}m"
}

// Keep a long subtitle together when the title artwork is unavailable.
internal fun displayTitle(name: String): String =
    if (name.length >= 20) name.replaceFirst(": ", ":\n") else name

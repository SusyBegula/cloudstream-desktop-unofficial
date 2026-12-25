package com.lagradost.cloudstream3.desktop.ui.screens.details

import org.json.JSONObject
import kotlin.test.Test
import kotlin.test.assertEquals

class TitleInfoTest {
    @Test
    fun movieUsesEnglishLogoAndTheatricalCertification() {
        val movie = JSONObject("""
            {
                "id": 42, "original_language": "fr",
                "images": {"logos": [
                    {"iso_639_1": "fr", "file_path": "/original.png"},
                    {"iso_639_1": "en", "file_path": "/vector.svg"},
                    {"iso_639_1": "en", "file_path": "/title.png"}
                ]},
                "release_dates": {"results": [
                    {"iso_3166_1": "US", "release_dates": [
                        {"type": 4, "certification": "Unrated"},
                        {"type": 3, "certification": "PG"}
                    ]}
                ]},
                "credits": {"crew": [
                    {"job": "Director", "name": "Jane"},
                    {"job": "Producer", "name": "Ari"},
                    {"job": "Director", "name": "Jun"}
                ]}
            }
        """)
        assertEquals(
            TitleInfo(
                logo = "https://image.tmdb.org/t/p/w500/title.png",
                certification = "PG", directors = "Jane, Jun",
                publicLink = "https://www.themoviedb.org/movie/42",
            ),
            movie.titleInfo(isSeries = false),
        )
    }

    @Test
    fun seriesUsesCreatorsAndSkipsUnrelatedLogoLanguages() {
        val show = JSONObject("""
            {
                "id": 51, "original_language": "ja",
                "images": {"logos": [{"iso_639_1": "fr", "file_path": "/other.png"}]},
                "created_by": [{"name": "Akira"}],
                "content_ratings": {"results": [{"iso_3166_1": "US", "rating": "TV-PG"}]}
            }
        """)
        assertEquals(
            TitleInfo(certification = "TV-PG", creators = "Akira", publicLink = "https://www.themoviedb.org/tv/51"),
            show.titleInfo(isSeries = true),
        )
        assertEquals(TitleInfo(), JSONObject().titleInfo(isSeries = false))
    }

    @Test
    fun runtimeShowsOnlyNonzeroUnits() {
        assertEquals("44m", runtimeLabel(44))
        assertEquals("2h", runtimeLabel(120))
        assertEquals("2h 8m", runtimeLabel(128))
    }
}

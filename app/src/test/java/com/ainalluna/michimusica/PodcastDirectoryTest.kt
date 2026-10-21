package com.ainalluna.michimusica

import com.ainalluna.michimusica.podcasts.PodcastDirectory
import com.ainalluna.michimusica.podcasts.PodcastLookup
import com.ainalluna.michimusica.podcasts.PodcastResolution
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/** Buscar podcasts por nombre y aceptar enlaces normales (MMA-047). */
class PodcastDirectoryTest {
    private val appleJson = """{"resultCount":2,"results":[
        {"wrapperType":"track","kind":"podcast","collectionId":1,"artistName":"Santiago Camacho","collectionName":"Días Extraños",
         "feedUrl":"http://feeds.ivoox.com/feed_fg_f1413939_filtro_1.xml","artworkUrl100":"https://img/100.jpg","artworkUrl600":"https://img/600.jpg","trackCount":250},
        {"kind":"podcast","collectionName":"Sin RSS","artistName":"Nadie","trackCount":3},
        {"kind":"podcast","collectionName":"Otro","artistName":"Alguien","feedUrl":"https://example.org/rss","trackCount":12}
    ]}"""

    @Test fun plainTextIsASearchAndLinksAreNot() {
        assertEquals(PodcastLookup.Search("Días Extraños"), PodcastDirectory.classify("  Días   Extraños "))
        assertFalse(PodcastDirectory.looksLikeLink("Días Extraños"))
        assertTrue(PodcastDirectory.looksLikeLink("www.ivoox.com/podcast-dias-extranos_sq_f1413939_1.html"))
        assertTrue(PodcastDirectory.looksLikeLink("https://feeds.ivoox.com/feed_fg_f1413939_filtro_1.xml"))
        try { PodcastDirectory.classify("   "); fail() } catch (expected: IllegalArgumentException) { }
    }

    @Test fun knownHostsAreRecognised() {
        assertEquals(PodcastLookup.Ivoox("413939"), PodcastDirectory.classify("https://www.ivoox.com/podcast-dias-extranos_sq_f1413939_1.html"))
        // Espacios insertados por el teclado del móvil dentro de un enlace.
        assertEquals(PodcastLookup.Ivoox("413939"), PodcastDirectory.classify("https://www. ivoox. com/ podcast-dias-extranos_sq_f1413939_1 .html"))
        assertEquals(PodcastLookup.Search("Radio 3.0 show"), PodcastDirectory.classify("Radio 3.0 show"))
        assertEquals(PodcastLookup.Feed("https://feeds.ivoox.com/feed_fg_f1413939_filtro_1.xml"), PodcastDirectory.classify("http://feeds.ivoox.com/feed_fg_f1413939_filtro_1.xml"))
        assertEquals(PodcastLookup.Apple("1234567890"), PodcastDirectory.classify("https://podcasts.apple.com/es/podcast/dias-extranos/id1234567890?i=1000"))
        assertEquals(PodcastLookup.Spotify("https://open.spotify.com/show/abc123"), PodcastDirectory.classify("open.spotify.com/show/abc123"))
        assertEquals(PodcastLookup.Feed("https://www.youtube.com/@canal/videos"), PodcastDirectory.classify("https://www.youtube.com/@canal/videos"))
        assertEquals(PodcastLookup.Feed("https://example.org/programa/feed/"), PodcastDirectory.classify("https://example.org/programa/feed/"))
        assertEquals(PodcastLookup.Page("https://example.org/programa"), PodcastDirectory.classify("example.org/programa"))
        assertEquals(PodcastLookup.Page("https://www.ivoox.com/episodio_rf_12345_1.html"), PodcastDirectory.classify("https://www.ivoox.com/episodio_rf_12345_1.html"))
        try { PodcastDirectory.classify("https://podcasts.apple.com/es/browse"); fail() } catch (expected: IllegalStateException) { }
    }

    @Test fun appleResultsKeepOnlyEntriesWithAFeedAndUpgradeToHttps() {
        val matches = PodcastDirectory.parseAppleResults(appleJson)
        assertEquals(2, matches.size)
        assertEquals("Días Extraños", matches[0].title); assertEquals("Santiago Camacho", matches[0].author)
        assertEquals("https://feeds.ivoox.com/feed_fg_f1413939_filtro_1.xml", matches[0].feedUrl)
        assertEquals("https://img/600.jpg", matches[0].image); assertEquals(250, matches[0].episodes)
        assertEquals("https://example.org/rss", matches[1].feedUrl)
        assertTrue(PodcastDirectory.parseAppleResults("""{"resultCount":0,"results":[]}""").isEmpty())
        try { PodcastDirectory.parseAppleResults("<html>"); fail() } catch (expected: IllegalStateException) { }
    }

    @Test fun directoryUrlsEncodeAndValidate() {
        assertEquals("https://itunes.apple.com/search?media=podcast&entity=podcast&country=ES&limit=12&term=D%C3%ADas+Extra%C3%B1os", PodcastDirectory.searchUrl("Días Extraños"))
        assertEquals("https://itunes.apple.com/lookup?entity=podcast&id=123", PodcastDirectory.lookupUrl("123"))
        assertEquals("https://feeds.ivoox.com/feed_fg_f1413939_filtro_1.xml", PodcastDirectory.ivooxFeed("413939"))
        try { PodcastDirectory.lookupUrl("12"); fail() } catch (expected: IllegalArgumentException) { }
        try { PodcastDirectory.ivooxFeed("x"); fail() } catch (expected: IllegalArgumentException) { }
    }

    @Test fun pagesExposeTheirFeedOrTheirTitle() {
        val html = """<!doctype html><html><head><title>Mi programa | Podcast on Spotify</title>
            <link rel="stylesheet" href="/a.css"><link rel="alternate" type="application/rss+xml" title="RSS" href="/feed.xml"></head></html>"""
        assertEquals("https://example.org/feed.xml", PodcastDirectory.discoverFeed(html, "https://example.org/programa/pagina"))
        assertNull(PodcastDirectory.discoverFeed("<html><head><link rel='icon' href='/i.png'></head></html>", "https://example.org/"))
        assertEquals("Mi programa", PodcastDirectory.pageTitle(html))
        assertEquals("Otro programa", PodcastDirectory.pageTitle("""<html><head><meta property="og:title" content="Otro programa"><title>x</title></head></html>"""))
        assertNull(PodcastDirectory.pageTitle("<html></html>"))
    }

    @Test fun resolveFollowsLinksDirectlyAndSearchesNames() {
        val fetched = mutableListOf<String>()
        val fetch: (String) -> ByteArray = { url ->
            fetched += url
            when {
                url.startsWith("https://itunes.apple.com/search") -> appleJson.toByteArray()
                url.startsWith("https://itunes.apple.com/lookup") -> appleJson.toByteArray()
                url == "https://open.spotify.com/show/abc" -> "<html><head><title>Días Extraños | Podcast on Spotify</title></head></html>".toByteArray()
                url == "https://example.org/programa" -> "<html><head><link rel=\"alternate\" type=\"application/rss+xml\" href=\"rss.xml\"></head></html>".toByteArray()
                url == "https://example.org/directo.php" -> "<?xml version=\"1.0\"?><rss></rss>".toByteArray()
                url == "https://www.ivoox.com/episodio_rf_1_1.html" -> "<html><a href=\"/podcast-x_sq_f1413939_1.html\">programa</a></html>".toByteArray()
                else -> "<html><head></head></html>".toByteArray()
            }
        }
        assertEquals(PodcastResolution.Feed("https://feeds.ivoox.com/feed_fg_f1413939_filtro_1.xml"), PodcastDirectory.resolve("https://www.ivoox.com/podcast-x_sq_f1413939_1.html", fetch))
        assertTrue(fetched.isEmpty())
        assertEquals(PodcastResolution.Feed("https://feeds.ivoox.com/feed_fg_f1413939_filtro_1.xml"), PodcastDirectory.resolve("https://podcasts.apple.com/es/podcast/x/id1234567890", fetch))
        val search = PodcastDirectory.resolve("Días Extraños", fetch) as PodcastResolution.Matches
        assertEquals("Días Extraños", search.query); assertEquals(2, search.list.size)
        val spotify = PodcastDirectory.resolve("https://open.spotify.com/show/abc", fetch) as PodcastResolution.Matches
        assertEquals("Días Extraños", spotify.query)
        assertEquals(PodcastResolution.Feed("https://example.org/rss.xml"), PodcastDirectory.resolve("https://example.org/programa", fetch))
        assertEquals(PodcastResolution.Feed("https://example.org/directo.php"), PodcastDirectory.resolve("https://example.org/directo.php", fetch))
        assertEquals(PodcastResolution.Feed("https://feeds.ivoox.com/feed_fg_f1413939_filtro_1.xml"), PodcastDirectory.resolve("https://www.ivoox.com/episodio_rf_1_1.html", fetch))
        try { PodcastDirectory.resolve("https://example.org/sin-rss", fetch); fail() } catch (expected: IllegalStateException) {
            assertTrue(expected.message!!.contains("Escribe el nombre"))
        }
    }
}

package org.openplacerules.sample.data

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class RepositoryTest {
    @get:Rule val tmp = TemporaryFolder()

    @Test fun requestsOnlyTileAndPlaceUrls() = runBlocking {
        val api = FixtureApi()
        val r = Repository(api, Cache(tmp.root)).nearby(52.3600, 4.8852)
        val tiles = api.requested.filter { "/near/" in it }
        assertEquals(9, tiles.size)
        assertTrue(tiles.all { Regex("""/api/v1/near/-?\d+/-?\d+\.json$""").containsMatchIn(it) })
        // Precise coordinates never appear in any request.
        assertTrue(api.requested.none { "52.36" in it || "4.88" in it })
        assertEquals("rijksmuseum", r.places.first().place.id)
        assertNull(r.cachedAt)
        assertNotNull(r.places.first().detail?.source?.url)
    }

    @Test fun fallsBackToCacheWhenOffline() = runBlocking {
        val api = FixtureApi()
        val cache = Cache(tmp.root)
        val live = Repository(api, cache).nearby(13.75, 100.49)
        api.offline = true
        val cached = Repository(api, cache).nearby(13.75, 100.49)
        assertNotNull(cached.cachedAt)
        assertEquals(live.places.map { it.place.id }, cached.places.map { it.place.id })
        assertNotNull(cached.places.first().detail?.source?.url)
    }

    @Test fun offlineWithoutCacheThrows() = runBlocking {
        try {
            Repository(FixtureApi(offline = true), Cache(tmp.root)).nearby(13.75, 100.49)
            fail("expected NoDataException")
        } catch (e: NoDataException) {
            // expected
        }
    }

    @Test fun emptyTilesAreCachedAsEmpty() = runBlocking {
        val api = FixtureApi()
        val cache = Cache(tmp.root)
        // Mid-Pacific: every tile is a 404, i.e. no entries.
        val r = Repository(api, cache).nearby(-30.5, -140.5)
        assertTrue(r.places.isEmpty())
        api.offline = true
        val again = Repository(api, cache).nearby(-30.5, -140.5)
        assertTrue(again.places.isEmpty())
        assertNotNull(again.cachedAt)
    }
}

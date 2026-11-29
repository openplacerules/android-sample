package org.openplacerules.sample.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.openplacerules.sample.core.DataMeta
import org.openplacerules.sample.core.Geo
import org.openplacerules.sample.core.NearbyPlace
import org.openplacerules.sample.core.Nearby
import org.openplacerules.sample.core.Parse
import org.openplacerules.sample.core.Tile
import org.openplacerules.sample.core.TileKey
import java.io.IOException

class NoDataException : IOException("No network and nothing cached for this area")

data class NearbyResult(
    val places: List<NearbyPlace>,
    /** Oldest fetch time of any cached tile we had to fall back to; null if all live. */
    val cachedAt: Long?,
    /** Tiles that were neither reachable nor cached. */
    val missingTiles: Int,
    val attribution: String?,
    val licence: String?,
)

/**
 * Nearest places for a point: the 1x1 degree tile holding it plus its 8 neighbours, each read
 * from the network (falling back to the cache), then merged, deduped and sorted on device.
 * Only tile and place URLs are requested; the precise location never leaves the phone.
 */
class Repository(private val api: Api, private val cache: Cache) {
    private sealed interface TileOutcome {
        data class Live(val tile: Tile?) : TileOutcome
        data class Cached(val tile: Tile?, val at: Long) : TileOutcome
        data object Missing : TileOutcome
    }

    suspend fun nearby(lat: Double, lng: Double, detailLimit: Int = 25): NearbyResult = withContext(Dispatchers.IO) {
        val keys = Geo.tileAndNeighbours(Geo.tileOf(lat, lng))
        val outcomes = coroutineScope { keys.map { k -> async { loadTile(k) } }.awaitAll() }
        if (outcomes.all { it is TileOutcome.Missing }) throw NoDataException()

        val tiles = outcomes.mapNotNull {
            when (it) {
                is TileOutcome.Live -> it.tile
                is TileOutcome.Cached -> it.tile
                TileOutcome.Missing -> null
            }
        }
        val cachedAt = outcomes.filterIsInstance<TileOutcome.Cached>().minOfOrNull { it.at }
        val online = outcomes.none { it !is TileOutcome.Live }
        val merged = Nearby.mergeAndSort(tiles, lat, lng)

        // Sources live in the full place files; fetch them for the nearest entries.
        val withDetail = coroutineScope {
            merged.mapIndexed { i, np ->
                async {
                    if (i >= detailLimit) np else np.copy(detail = loadDetail(np.place.id, online))
                }
            }.awaitAll()
        }
        NearbyResult(
            places = withDetail,
            cachedAt = cachedAt,
            missingTiles = outcomes.count { it is TileOutcome.Missing },
            attribution = tiles.firstNotNullOfOrNull { it.attribution },
            licence = tiles.firstNotNullOfOrNull { it.licence },
        )
    }

    /** Licence/attribution header from any cached or live place file, for the About screen. */
    fun metaFrom(result: NearbyResult): DataMeta? = result.places.firstNotNullOfOrNull { it.detail?.meta }

    private fun loadTile(k: TileKey): TileOutcome = try {
        when (val r = api.get(api.tileUrl(k.lat, k.lng))) {
            is Api.Result.Ok -> {
                val tile = Parse.tile(r.body)
                cache.putTile(k.lat, k.lng, r.body)
                TileOutcome.Live(tile)
            }
            Api.Result.NotFound -> {
                cache.putTile(k.lat, k.lng, null)
                TileOutcome.Live(null)
            }
        }
    } catch (e: Exception) {
        val c = cache.getTile(k.lat, k.lng)
        if (c == null) TileOutcome.Missing
        else TileOutcome.Cached(c.body?.let { runCatching { Parse.tile(it) }.getOrNull() }, c.fetchedAt)
    }

    private fun loadDetail(id: String, online: Boolean) = run {
        val live = if (!online) null else try {
            (api.get(api.placeUrl(id)) as? Api.Result.Ok)?.body?.also { cache.putPlace(id, it) }
        } catch (e: Exception) {
            null
        }
        (live ?: cache.getPlace(id)?.body)?.let { runCatching { Parse.placeDetail(it) }.getOrNull() }
    }
}

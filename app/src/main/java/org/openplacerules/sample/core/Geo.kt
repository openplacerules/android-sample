package org.openplacerules.sample.core

import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.sqrt

/** One 1x1 degree near tile: covers [lat, lat+1) x [lng, lng+1). */
data class TileKey(val lat: Int, val lng: Int) {
    /** Path segment used by the API and the cache, e.g. "13/100". */
    val path: String get() = "$lat/$lng"
}

object Geo {
    const val MIN_TILE_LAT = -90
    const val MAX_TILE_LAT = 89
    private const val EARTH_RADIUS_KM = 6371.0088

    /** Wraps an integer tile longitude into -180..179. */
    fun wrapLng(lng: Int): Int = Math.floorMod(lng + 180, 360) - 180

    /** The tile holding a point. lat 90 belongs to tile 89; lng 180 wraps to -180. */
    fun tileOf(lat: Double, lng: Double): TileKey {
        require(lat in -90.0..90.0) { "lat out of range: $lat" }
        require(lng in -180.0..180.0) { "lng out of range: $lng" }
        val y = floor(lat).toInt().coerceIn(MIN_TILE_LAT, MAX_TILE_LAT)
        return TileKey(y, wrapLng(floor(lng).toInt()))
    }

    /**
     * The tile and its 8 neighbours (centre first). Longitude wraps at +/-180; rows beyond the
     * poles do not exist and are dropped, so near a pole fewer than 9 tiles come back.
     */
    fun tileAndNeighbours(center: TileKey): List<TileKey> {
        val out = LinkedHashSet<TileKey>()
        out += center
        for (dy in -1..1) for (dx in -1..1) {
            val y = center.lat + dy
            if (y < MIN_TILE_LAT || y > MAX_TILE_LAT) continue
            out += TileKey(y, wrapLng(center.lng + dx))
        }
        return out.toList()
    }

    /** Great-circle distance in kilometres. */
    fun haversineKm(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
        val r = Math.PI / 180.0
        val dLat = (lat2 - lat1) * r
        val dLng = (lng2 - lng1) * r
        val a = sin(dLat / 2).let { it * it } +
            cos(lat1 * r) * cos(lat2 * r) * sin(dLng / 2).let { it * it }
        return 2 * EARTH_RADIUS_KM * asin(sqrt(a.coerceIn(0.0, 1.0)))
    }

    /** Ray-casting point-in-ring test. Ring points are [lng, lat] pairs, as in GeoJSON. */
    fun inRing(lat: Double, lng: Double, ring: List<DoubleArray>): Boolean {
        var inside = false
        var j = ring.size - 1
        for (i in ring.indices) {
            val xi = ring[i][0]; val yi = ring[i][1]
            val xj = ring[j][0]; val yj = ring[j][1]
            if ((yi > lat) != (yj > lat) && lng < (xj - xi) * (lat - yi) / (yj - yi) + xi) inside = !inside
            j = i
        }
        return inside
    }

    /** True if the point is inside the polygon (outer ring minus holes). */
    fun inPolygon(lat: Double, lng: Double, rings: List<List<DoubleArray>>): Boolean {
        if (rings.isEmpty() || !inRing(lat, lng, rings[0])) return false
        return rings.drop(1).none { inRing(lat, lng, it) }
    }

    fun formatDistance(km: Double): String = when {
        km < 1.0 -> "${(km * 1000).toInt().coerceAtLeast(1)} m"
        km < 10.0 -> String.format(java.util.Locale.US, "%.1f km", km)
        else -> "${km.toInt()} km"
    }
}

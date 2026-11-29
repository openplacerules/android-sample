package org.openplacerules.sample.core

object Nearby {
    /**
     * Merges tiles, dedupes by id, computes distance on device and sorts nearest first.
     * When an entry appears in several tiles, the "point" record wins over an "area" one, since
     * only the tile holding the map point lists it as a point match. Entries without a map point
     * cannot be ranked by distance and are skipped (the API puts those in no tile anyway).
     */
    fun mergeAndSort(tiles: List<Tile>, userLat: Double, userLng: Double): List<NearbyPlace> {
        val byId = LinkedHashMap<String, TilePlace>()
        for (t in tiles) for (p in t.places) {
            val prev = byId[p.id]
            if (prev == null || (prev.match == Match.AREA && p.match == Match.POINT)) byId[p.id] = p
        }
        return byId.values
            .filter { it.lat != null && it.lng != null }
            .map { NearbyPlace(it, Geo.haversineKm(userLat, userLng, it.lat!!, it.lng!!)) }
            .sortedWith(compareBy<NearbyPlace> { it.distanceKm }.thenBy { it.place.name })
    }
}

package org.openplacerules.sample.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NearbyTest {
    private fun place(id: String, lat: Double?, lng: Double?, match: Match = Match.POINT, rules: Map<String, String> = emptyMap()) =
        TilePlace(id, id, "museum", "XX", lat, lng, null, match, rules, "in_force", null, false, "u")

    private fun tile(lat: Int, lng: Int, vararg p: TilePlace) = Tile(TileKey(lat, lng), null, null, null, null, p.toList())

    @Test fun mergeDedupesAndSortsByDistance() {
        val a = tile(13, 100, place("far", 13.9, 100.9), place("near", 13.751, 100.491))
        val b = tile(13, 101, place("far", 13.9, 100.9), place("mid", 13.8, 100.6))
        val out = Nearby.mergeAndSort(listOf(a, b), 13.75, 100.49)
        assertEquals(listOf("near", "mid", "far"), out.map { it.place.id })
        assertTrue(out.zipWithNext().all { (x, y) -> x.distanceKm <= y.distanceKm })
    }

    @Test fun pointRecordWinsOverArea() {
        val areaTile = tile(13, 100, place("th", 14.9, 100.8, Match.AREA))
        val pointTile = tile(14, 100, place("th", 14.9, 100.8, Match.POINT))
        val out = Nearby.mergeAndSort(listOf(areaTile, pointTile), 13.75, 100.49)
        assertEquals(1, out.size)
        assertEquals(Match.POINT, out.single().place.match)
        // Order of tiles must not matter.
        assertEquals(Match.POINT, Nearby.mergeAndSort(listOf(pointTile, areaTile), 13.75, 100.49).single().place.match)
    }

    @Test fun skipsPlacesWithoutPoint() {
        val out = Nearby.mergeAndSort(listOf(tile(0, 0, place("nopoint", null, null), place("p", 0.5, 0.5))), 0.1, 0.1)
        assertEquals(listOf("p"), out.map { it.place.id })
    }

    @Test fun tieBreaksByName() {
        val out = Nearby.mergeAndSort(listOf(tile(0, 0, place("b", 1.0, 1.0), place("a", 1.0, 1.0))), 0.0, 0.0)
        assertEquals(listOf("a", "b"), out.map { it.place.id })
    }

    @Test fun emptyTilesGiveEmptyList() = assertTrue(Nearby.mergeAndSort(emptyList(), 0.0, 0.0).isEmpty())

    @Test fun mergesRealBangkokTiles() {
        val tiles = listOf("tile_13_100.json", "tile_13_99.json", "tile_14_100.json").map { Parse.tile(Fixtures.read(it)) }
        val out = Nearby.mergeAndSort(tiles, 13.75, 100.49)
        assertEquals(out.map { it.place.id }.distinct(), out.map { it.place.id })
        assertEquals("the-grand-palace-and-wat-phra-kaew-temple-of-the-emerald-bud", out.first().place.id)
        assertEquals(Match.POINT, out.first { it.place.id == "thailand-national-drone-rules" }.place.match)
    }

    @Test fun ruleMappingMissingIsNotStatedNeverAllowed() {
        val rows = place("x", 0.0, 0.0, rules = mapOf("drones" to "prohibited", "recording" to "restricted", "robots" to "allowed")).ruleRows()
        assertEquals(Activity.entries.toList(), rows.map { it.activity })
        val byKey = rows.associate { it.activity to it.value }
        assertEquals(RuleValue.NOT_STATED, byKey[Activity.CAMERA_GLASSES])
        assertEquals(RuleValue.RESTRICTED, byKey[Activity.RECORDING])
        assertEquals(RuleValue.NOT_STATED, byKey[Activity.AI_CAPTURE])
        assertEquals(RuleValue.ALLOWED, byKey[Activity.ROBOTS])
        assertEquals(RuleValue.PROHIBITED, byKey[Activity.DRONES])
    }

    @Test fun unknownRuleValuesAreNotStated() {
        assertEquals(RuleValue.NOT_STATED, RuleValue.from("maybe"))
        assertEquals(RuleValue.NOT_STATED, RuleValue.from(null))
        assertEquals(RuleValue.NOT_STATED, RuleValue.from(""))
        assertEquals(RuleValue.PROHIBITED, RuleValue.from(" Prohibited "))
    }
}

package org.openplacerules.sample.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GeoTest {
    @Test fun tileOfPositive() = assertEquals(TileKey(13, 100), Geo.tileOf(13.75, 100.49))

    @Test fun tileOfNegativeFloorsDown() {
        // Sydney: floor(-33.87) = -34, as in the API docs.
        assertEquals(TileKey(-34, 151), Geo.tileOf(-33.87, 151.21))
        assertEquals(TileKey(-1, -1), Geo.tileOf(-0.0001, -0.0001))
        assertEquals(TileKey(40, -74), Geo.tileOf(40.71, -73.99))
    }

    @Test fun tileOfEdges() {
        assertEquals(TileKey(0, 0), Geo.tileOf(0.0, 0.0))
        assertEquals(TileKey(89, -180), Geo.tileOf(90.0, 180.0))
        assertEquals(TileKey(-90, -180), Geo.tileOf(-90.0, -180.0))
    }

    @Test fun wrapLng() {
        assertEquals(-180, Geo.wrapLng(180))
        assertEquals(179, Geo.wrapLng(-181))
        assertEquals(0, Geo.wrapLng(360))
        assertEquals(100, Geo.wrapLng(100))
    }

    @Test fun nineNeighboursCentreFirst() {
        val n = Geo.tileAndNeighbours(TileKey(13, 100))
        assertEquals(9, n.size)
        assertEquals(TileKey(13, 100), n.first())
        val expected = (12..14).flatMap { y -> (99..101).map { x -> TileKey(y, x) } }.toSet()
        assertEquals(expected, n.toSet())
    }

    @Test fun neighboursWrapAtAntimeridian() {
        val east = Geo.tileAndNeighbours(TileKey(-17, 179)).toSet()
        assertTrue(TileKey(-17, -180) in east)
        assertTrue(TileKey(-18, -180) in east)
        assertTrue(TileKey(-16, 178) in east)
        val west = Geo.tileAndNeighbours(TileKey(64, -180)).toSet()
        assertTrue(TileKey(64, 179) in west)
        assertTrue(TileKey(65, -179) in west)
        assertTrue(west.all { it.lng in -180..179 })
    }

    @Test fun neighboursNegativeCoords() {
        val n = Geo.tileAndNeighbours(TileKey(-34, -1)).toSet()
        assertEquals(setOf(-35, -34, -33), n.map { it.lat }.toSet())
        assertEquals(setOf(-2, -1, 0), n.map { it.lng }.toSet())
    }

    @Test fun neighboursAtPolesDropMissingRows() {
        val north = Geo.tileAndNeighbours(TileKey(89, 0))
        assertEquals(6, north.size)
        assertTrue(north.all { it.lat in 88..89 })
        val south = Geo.tileAndNeighbours(TileKey(-90, 10))
        assertEquals(6, south.size)
        assertTrue(south.all { it.lat in -90..-89 })
    }

    @Test fun pathFormat() = assertEquals("-34/151", TileKey(-34, 151).path)

    @Test fun haversineKnownDistances() {
        assertEquals(0.0, Geo.haversineKm(13.75, 100.49, 13.75, 100.49), 1e-9)
        // One degree of latitude is about 111.2 km.
        assertEquals(111.19, Geo.haversineKm(0.0, 0.0, 1.0, 0.0), 0.05)
        // Amsterdam (52.3676, 4.9041) to Bangkok (13.7563, 100.5018): about 9,160 km.
        assertEquals(9160.0, Geo.haversineKm(52.3676, 4.9041, 13.7563, 100.5018), 25.0)
        // Across the antimeridian is short, not half the world.
        assertEquals(22.2, Geo.haversineKm(0.0, 179.9, 0.0, -179.9), 0.1)
    }

    @Test fun haversineSymmetric() {
        val a = Geo.haversineKm(-33.87, 151.21, 40.71, -74.0)
        val b = Geo.haversineKm(40.71, -74.0, -33.87, 151.21)
        assertEquals(a, b, 1e-9)
    }

    @Test fun pointInPolygonWithHole() {
        val outer = listOf(doubleArrayOf(0.0, 0.0), doubleArrayOf(10.0, 0.0), doubleArrayOf(10.0, 10.0), doubleArrayOf(0.0, 10.0), doubleArrayOf(0.0, 0.0))
        val hole = listOf(doubleArrayOf(4.0, 4.0), doubleArrayOf(6.0, 4.0), doubleArrayOf(6.0, 6.0), doubleArrayOf(4.0, 6.0), doubleArrayOf(4.0, 4.0))
        assertTrue(Geo.inPolygon(2.0, 2.0, listOf(outer, hole)))
        assertFalse(Geo.inPolygon(5.0, 5.0, listOf(outer, hole)))
        assertFalse(Geo.inPolygon(11.0, 5.0, listOf(outer, hole)))
    }

    @Test fun formatDistance() {
        assertEquals("850 m", Geo.formatDistance(0.85))
        assertEquals("1.3 km", Geo.formatDistance(1.3))
        assertEquals("42 km", Geo.formatDistance(42.7))
    }
}

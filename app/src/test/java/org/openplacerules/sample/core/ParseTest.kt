package org.openplacerules.sample.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Parses real files saved from https://openplacerules.org/api/v1 (see src/test/resources). */
class ParseTest {
    @Test fun parsesBangkokTile() {
        val t = Parse.tile(Fixtures.read("tile_13_100.json"))
        assertEquals(TileKey(13, 100), t.key)
        assertEquals("ODbL-1.0", t.licence)
        assertTrue(t.attribution!!.contains("OpenPlaceRules contributors"))
        assertTrue(t.places.isNotEmpty())
        val palace = t.places.first { it.id == "the-grand-palace-and-wat-phra-kaew-temple-of-the-emerald-bud" }
        assertEquals("TH", palace.country)
        assertEquals(Match.POINT, palace.match)
        assertEquals(13.74935, palace.lat!!, 1e-6)
        assertEquals(null, palace.geometryType)
        assertEquals("restricted", palace.rules["recording"])
        assertEquals("prohibited", palace.rules["drones"])
        assertFalse(palace.ownerVerified)
        assertTrue(palace.url.endsWith("/api/v1/places/${palace.id}.json"))
    }

    @Test fun parsesAreaMatches() {
        val t = Parse.tile(Fixtures.read("tile_13_99.json"))
        assertTrue(t.places.any { it.match == Match.AREA && it.geometryType == "Polygon" })
    }

    @Test fun everyTilePlaceHasFiveRuleRows() {
        for (f in listOf("tile_13_100.json", "tile_52_4.json", "tile_14_100.json")) {
            for (p in Parse.tile(Fixtures.read(f)).places) {
                assertEquals(Activity.entries.size, p.ruleRows().size)
            }
        }
    }

    @Test fun parsesPlaceDetailWithSourceAndZones() {
        val d = Parse.placeDetail(Fixtures.read("place_grand_palace.json"))
        assertEquals("the-grand-palace-and-wat-phra-kaew-temple-of-the-emerald-bud", d.id)
        assertNotNull(d.source?.url)
        assertEquals("official", d.source?.type)
        assertTrue(d.page!!.startsWith("https://openplacerules.org/p/"))
        assertTrue(d.zones.isNotEmpty())
        assertEquals(null, d.geometry)
        assertEquals("ODbL-1.0", d.meta.licence)
        assertNotNull(d.meta.licenceUrl)
        assertTrue(d.meta.disclaimer!!.contains("not legal advice"))
    }

    @Test fun parsesCircleGeometry() {
        val g = Parse.placeDetail(Fixtures.read("place_suvarnabhumi.json")).geometry
        assertTrue(g is Geometry.Circle)
        g as Geometry.Circle
        assertEquals(9000.0, g.radiusM, 0.0)
        assertEquals(13.685833, g.lat, 1e-6)
    }

    @Test fun parsesPolygonGeometryAndInsideTest() {
        val d = Parse.placeDetail(Fixtures.read("place_thailand_drones.json"))
        val g = d.geometry
        assertTrue(g is Geometry.Polygons)
        val tile = Parse.tile(Fixtures.read("tile_13_100.json"))
        val tp = tile.places.first { it.id == d.id }
        val np = NearbyPlace(tp, 0.0, d)
        assertEquals(true, np.inside(13.75, 100.49)) // Bangkok
        assertEquals(false, np.inside(52.37, 4.89)) // Amsterdam
    }

    @Test fun circleInsideTest() {
        val d = Parse.placeDetail(Fixtures.read("place_suvarnabhumi.json"))
        val tp = Parse.tile(Fixtures.read("tile_13_100.json")).places.first { it.id == d.id }
        assertEquals(true, NearbyPlace(tp, 0.0, d).inside(13.69, 100.75))
        assertEquals(false, NearbyPlace(tp, 0.0, d).inside(13.75, 100.49))
    }
}

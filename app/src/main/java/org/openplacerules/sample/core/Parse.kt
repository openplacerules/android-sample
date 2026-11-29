package org.openplacerules.sample.core

import org.json.JSONArray
import org.json.JSONObject

/** Parses the static API's JSON (org.json, no reflection). */
object Parse {
    private fun JSONObject.str(name: String): String? =
        if (!has(name) || isNull(name)) null else optString(name)

    private fun JSONObject.dbl(name: String): Double? =
        if (!has(name) || isNull(name)) null else optDouble(name).takeUnless { it.isNaN() }

    fun tile(json: String): Tile {
        val o = JSONObject(json)
        val t = o.getJSONObject("tile")
        val arr = o.optJSONArray("places") ?: JSONArray()
        val places = (0 until arr.length()).map { tilePlace(arr.getJSONObject(it)) }
        return Tile(
            key = TileKey(t.getInt("lat"), t.getInt("lng")),
            generatedAt = o.str("generated_at"),
            licence = o.str("licence"),
            attribution = o.str("attribution"),
            terms = o.str("terms"),
            places = places,
        )
    }

    fun tilePlace(p: JSONObject): TilePlace {
        val rulesObj = p.optJSONObject("rules")
        val rules = buildMap {
            rulesObj?.keys()?.forEach { k -> rulesObj.optString(k).takeIf { it.isNotEmpty() }?.let { put(k, it) } }
        }
        return TilePlace(
            id = p.getString("id"),
            name = p.optString("name", p.getString("id")),
            kind = p.optString("kind", ""),
            country = p.optString("country", ""),
            lat = p.dbl("lat"),
            lng = p.dbl("lng"),
            geometryType = p.str("geometry_type"),
            match = if (p.optString("match") == "area") Match.AREA else Match.POINT,
            rules = rules,
            status = p.str("status"),
            expires = p.str("expires"),
            ownerVerified = p.optBoolean("owner_verified", false),
            url = p.optString("url", "https://openplacerules.org/api/v1/places/${p.getString("id")}.json"),
        )
    }

    fun meta(o: JSONObject) = DataMeta(
        licence = o.str("licence"),
        licenceUrl = o.str("licence_url"),
        attribution = o.str("attribution"),
        disclaimer = o.str("disclaimer"),
        terms = o.str("terms"),
        dataGenerated = o.str("data_generated"),
    )

    fun placeDetail(json: String): PlaceDetail {
        val o = JSONObject(json)
        val p = o.getJSONObject("place")
        val src = p.optJSONObject("source")?.let {
            Source(it.str("url"), it.str("publisher"), it.str("type"), it.str("found_via"))
        }
        val zonesArr = p.optJSONArray("zones")
        val zones = (0 until (zonesArr?.length() ?: 0)).mapNotNull { i ->
            val z = zonesArr!!.optJSONObject(i) ?: return@mapNotNull null
            val name = z.optString("zone").ifEmpty { return@mapNotNull null }
            val parts = z.keys().asSequence().filter { it != "zone" }.map { "$it: ${z.optString(it)}" }.toList()
            if (parts.isEmpty()) name else "$name: ${parts.joinToString("; ")}"
        }
        return PlaceDetail(
            id = p.getString("id"),
            summary = p.str("summary"),
            source = src,
            page = p.str("page"),
            retrieved = p.str("retrieved"),
            verification = p.str("verification"),
            geometry = p.optJSONObject("geometry")?.let { geometry(it) },
            zones = zones,
            meta = meta(o),
        )
    }

    fun geometry(g: JSONObject): Geometry? = try {
        when (g.optString("type")) {
            "circle" -> {
                val c = g.getJSONArray("center")
                Geometry.Circle(c.getDouble(0), c.getDouble(1), g.getDouble("radius_m"))
            }
            "Polygon" -> Geometry.Polygons(listOf(rings(g.getJSONArray("coordinates"))))
            "MultiPolygon" -> {
                val c = g.getJSONArray("coordinates")
                Geometry.Polygons((0 until c.length()).map { rings(c.getJSONArray(it)) })
            }
            else -> null
        }
    } catch (e: Exception) {
        null
    }

    private fun rings(a: JSONArray): List<List<DoubleArray>> = (0 until a.length()).map { r ->
        val ring = a.getJSONArray(r)
        (0 until ring.length()).map { i ->
            val pt = ring.getJSONArray(i)
            doubleArrayOf(pt.getDouble(0), pt.getDouble(1))
        }
    }
}

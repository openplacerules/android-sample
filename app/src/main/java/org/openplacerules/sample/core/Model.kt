package org.openplacerules.sample.core

/** The five activities the registry tracks, in display order. JSON keys match the API. */
enum class Activity(val key: String, val label: String) {
    CAMERA_GLASSES("camera_glasses", "Camera glasses"),
    RECORDING("recording", "Recording"),
    AI_CAPTURE("ai_capture", "AI capture"),
    ROBOTS("robots", "Robots"),
    DRONES("drones", "Drones"),
}

/**
 * What a source says about one activity. An activity the entry does not list is NOT_STATED:
 * it never means allowed. Unknown future values also map to NOT_STATED, keeping the raw text.
 */
enum class RuleValue(val label: String) {
    ALLOWED("Allowed"),
    RESTRICTED("Restricted"),
    PROHIBITED("Prohibited"),
    NOT_STATED("Not stated");

    companion object {
        fun from(raw: String?): RuleValue = when (raw?.trim()?.lowercase()) {
            "allowed" -> ALLOWED
            "restricted" -> RESTRICTED
            "prohibited" -> PROHIBITED
            else -> NOT_STATED
        }
    }
}

data class RuleRow(val activity: Activity, val value: RuleValue, val raw: String?)

enum class Match { POINT, AREA }

/** One entry as listed in a near tile (TilePlace in the OpenAPI spec). */
data class TilePlace(
    val id: String,
    val name: String,
    val kind: String,
    val country: String,
    val lat: Double?,
    val lng: Double?,
    val geometryType: String?,
    val match: Match,
    val rules: Map<String, String>,
    val status: String?,
    val expires: String?,
    val ownerVerified: Boolean,
    val url: String,
) {
    /** All five activities, missing ones as NOT_STATED. */
    fun ruleRows(): List<RuleRow> = Activity.entries.map { a ->
        val raw = rules[a.key]
        RuleRow(a, RuleValue.from(raw), raw)
    }

    val pageUrl: String get() = "https://openplacerules.org/p/$id/"
}

data class Tile(
    val key: TileKey,
    val generatedAt: String?,
    val licence: String?,
    val attribution: String?,
    val terms: String?,
    val places: List<TilePlace>,
)

data class Source(val url: String?, val publisher: String?, val type: String?, val foundVia: String?)

sealed interface Geometry {
    data class Circle(val lat: Double, val lng: Double, val radiusM: Double) : Geometry
    /** Polygons as rings of [lng, lat]; a Polygon is one entry, a MultiPolygon several. */
    data class Polygons(val polygons: List<List<List<DoubleArray>>>) : Geometry
}

/** The parts of /api/v1/places/{id}.json this app shows. */
data class PlaceDetail(
    val id: String,
    val summary: String?,
    val source: Source?,
    val page: String?,
    val retrieved: String?,
    val verification: String?,
    val geometry: Geometry?,
    val zones: List<String>,
    val meta: DataMeta,
)

/** Licence and attribution fields from an API file's header. */
data class DataMeta(
    val licence: String?,
    val licenceUrl: String?,
    val attribution: String?,
    val disclaimer: String?,
    val terms: String?,
    val dataGenerated: String?,
)

/** A place ready to show: tile record, distance from the user, and detail when we have it. */
data class NearbyPlace(
    val place: TilePlace,
    val distanceKm: Double,
    val detail: PlaceDetail? = null,
) {
    /** For area entries with geometry: is the user inside? null when unknown. */
    fun inside(userLat: Double, userLng: Double): Boolean? = when (val g = detail?.geometry) {
        is Geometry.Circle -> Geo.haversineKm(userLat, userLng, g.lat, g.lng) * 1000 <= g.radiusM
        is Geometry.Polygons -> g.polygons.any { Geo.inPolygon(userLat, userLng, it) }
        null -> null
    }
}

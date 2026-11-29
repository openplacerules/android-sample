package org.openplacerules.sample.data

import org.json.JSONObject
import java.io.File

/**
 * Last fetched API files, kept in app-private storage with the time they were fetched.
 * A 404 tile is stored as an empty entry so we also know "nothing here" while offline.
 * Nothing about the user's location is stored, only public API responses.
 */
class Cache(root: File) {
    data class Entry(val fetchedAt: Long, val body: String?)

    private val tiles = File(root, "tiles").apply { mkdirs() }
    private val places = File(root, "places").apply { mkdirs() }

    private fun tileFile(lat: Int, lng: Int) = File(tiles, "${lat}_${lng}.json")
    private fun placeFile(id: String) = File(places, "${id.replace(Regex("[^a-z0-9-]"), "_")}.json")

    fun putTile(lat: Int, lng: Int, body: String?, now: Long = System.currentTimeMillis()) = write(tileFile(lat, lng), body, now)
    fun getTile(lat: Int, lng: Int): Entry? = read(tileFile(lat, lng))
    fun putPlace(id: String, body: String, now: Long = System.currentTimeMillis()) = write(placeFile(id), body, now)
    fun getPlace(id: String): Entry? = read(placeFile(id))

    fun clear() {
        tiles.listFiles()?.forEach { it.delete() }
        places.listFiles()?.forEach { it.delete() }
    }

    private fun write(f: File, body: String?, now: Long) {
        val o = JSONObject().put("fetched_at", now).put("empty", body == null)
        if (body != null) o.put("body", body)
        val tmp = File(f.parentFile, f.name + ".tmp")
        tmp.writeText(o.toString())
        tmp.renameTo(f)
    }

    private fun read(f: File): Entry? = try {
        if (!f.exists()) null else {
            val o = JSONObject(f.readText())
            Entry(o.getLong("fetched_at"), if (o.optBoolean("empty")) null else o.getString("body"))
        }
    } catch (e: Exception) {
        null
    }
}

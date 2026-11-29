package org.openplacerules.sample.data

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** Plain GETs against the static API. No keys, no query strings, no identifiers sent. */
open class Api(private val base: String = BASE) {
    sealed interface Result {
        data class Ok(val body: String) : Result
        /** 404: for a tile this simply means "nothing published here". */
        data object NotFound : Result
    }

    fun tileUrl(lat: Int, lng: Int) = "$base/near/$lat/$lng.json"
    fun placeUrl(id: String) = "$base/places/$id.json"

    @Throws(IOException::class)
    open fun get(url: String): Result {
        val conn = URL(url).openConnection() as HttpURLConnection
        try {
            conn.connectTimeout = 8_000
            conn.readTimeout = 12_000
            conn.instanceFollowRedirects = true
            conn.setRequestProperty("Accept", "application/json")
            conn.setRequestProperty("User-Agent", "PlaceRules-android-sample/0.1")
            return when (val code = conn.responseCode) {
                200 -> Result.Ok(conn.inputStream.bufferedReader().use { it.readText() })
                404 -> Result.NotFound
                else -> throw IOException("HTTP $code for $url")
            }
        } finally {
            conn.disconnect()
        }
    }

    companion object {
        const val BASE = "https://openplacerules.org/api/v1"
    }
}

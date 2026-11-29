package org.openplacerules.sample.data

import java.io.IOException

/**
 * Serves files saved from https://openplacerules.org/api/v1 under src/test/resources/api.
 * Missing files are 404s (like unpublished tiles). With [offline] every call fails.
 */
class FixtureApi(var offline: Boolean = false) : Api() {
    val requested = mutableListOf<String>()

    override fun get(url: String): Result {
        requested += url
        if (offline) throw IOException("offline")
        val path = url.removePrefix(BASE).removePrefix("/")
        val res = javaClass.classLoader!!.getResource("api/$path") ?: return Result.NotFound
        return Result.Ok(res.readText())
    }
}

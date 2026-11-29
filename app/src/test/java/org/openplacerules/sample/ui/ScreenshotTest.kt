package org.openplacerules.sample.ui

import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.openplacerules.sample.core.DataMeta
import org.openplacerules.sample.data.Cache
import org.openplacerules.sample.data.FixtureApi
import org.openplacerules.sample.data.Repository

/**
 * README screenshots, rendered on the JVM with Paparazzi from the real screens and real API
 * files saved under src/test/resources/api. Run `./gradlew recordPaparazziDebug` to refresh.
 */
class ScreenshotTest {
    @get:Rule val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_6,
        theme = "android:Theme.Material.Light.NoActionBar",
        maxPercentDifference = 0.5,
    )
    @get:Rule val tmp = TemporaryFolder()

    private val noop = MainActions({}, { _, _, _ -> }, {}, {}, {}, {})

    private fun results(lat: Double, lng: Double, offline: Boolean): NearbyState.Results = runBlocking {
        val api = FixtureApi()
        val cache = Cache(tmp.newFolder())
        val repo = Repository(api, cache)
        var r = repo.nearby(lat, lng)
        if (offline) {
            api.offline = true
            r = repo.nearby(lat, lng)
        }
        NearbyState.Results(r.places, lat, lng, null, r.cachedAt, r.missingTiles)
    }

    @Test fun s1_start() = paparazzi.snapshot { PlaceRulesTheme(dark = false) { MainScreen(NearbyState.Idle, noop) } }

    @Test fun s2_results_amsterdam() = paparazzi.snapshot {
        val s = results(52.3600, 4.8852, offline = false)
        PlaceRulesTheme(dark = false) { MainScreen(s, noop) }
    }

    @Test fun s3_offline_cached_bangkok() = paparazzi.snapshot {
        val s = results(13.7500, 100.4900, offline = true)
        PlaceRulesTheme(dark = false) { MainScreen(s, noop) }
    }

    @Test fun s4_permission_denied() = paparazzi.snapshot {
        PlaceRulesTheme(dark = false) { MainScreen(NearbyState.PermissionDenied, noop) }
    }

    @Test fun s5_about() = paparazzi.snapshot {
        val meta = org.openplacerules.sample.core.Parse.placeDetail(
            javaClass.classLoader!!.getResource("api/places/rijksmuseum.json")!!.readText(),
        ).meta
        PlaceRulesTheme(dark = false) { AboutScreen(meta, {}, {}) }
    }
}

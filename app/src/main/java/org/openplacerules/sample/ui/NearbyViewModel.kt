package org.openplacerules.sample.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.openplacerules.sample.core.DataMeta
import org.openplacerules.sample.core.NearbyPlace
import org.openplacerules.sample.data.Api
import org.openplacerules.sample.data.Cache
import org.openplacerules.sample.data.LocationSource
import org.openplacerules.sample.data.NoDataException
import org.openplacerules.sample.data.Repository
import java.io.File

sealed interface NearbyState {
    data object Idle : NearbyState
    data object Locating : NearbyState
    data object Loading : NearbyState
    data class Results(
        val places: List<NearbyPlace>,
        val userLat: Double,
        val userLng: Double,
        val label: String?,
        val cachedAt: Long?,
        val missingTiles: Int,
    ) : NearbyState
    data class Empty(val cachedAt: Long?, val label: String?) : NearbyState
    data object PermissionDenied : NearbyState
    data object LocationOff : NearbyState
    data object NoFix : NearbyState
    data object OfflineNoCache : NearbyState
    data class Failed(val message: String) : NearbyState
}

class NearbyViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = Repository(Api(), Cache(File(app.filesDir, "opr-cache")))
    private val location = LocationSource(app)
    private val prefs = app.getSharedPreferences("data-meta", Context.MODE_PRIVATE)

    private val _state = MutableStateFlow<NearbyState>(NearbyState.Idle)
    val state: StateFlow<NearbyState> = _state.asStateFlow()

    private val _meta = MutableStateFlow(loadMeta())
    /** Licence and attribution from the last API response (defaults until the first fetch). */
    val meta: StateFlow<DataMeta> = _meta.asStateFlow()

    fun onPermissionDenied() {
        _state.value = NearbyState.PermissionDenied
    }

    /** Permission granted: get one fix and look up nearby rules. */
    fun findNearMe() {
        viewModelScope.launch {
            _state.value = NearbyState.Locating
            when (val fix = location.current()) {
                is LocationSource.Fix.Ok -> lookup(fix.lat, fix.lng, null)
                LocationSource.Fix.Disabled -> _state.value = NearbyState.LocationOff
                LocationSource.Fix.Unavailable -> _state.value = NearbyState.NoFix
            }
        }
    }

    /** Lookup for a fixed sample point; no location permission involved. */
    fun trySample(lat: Double, lng: Double, label: String) {
        viewModelScope.launch { lookup(lat, lng, label) }
    }

    private suspend fun lookup(lat: Double, lng: Double, label: String?) {
        _state.value = NearbyState.Loading
        _state.value = try {
            val r = repo.nearby(lat, lng)
            repo.metaFrom(r)?.let { saveMeta(it) }
            if (r.places.isEmpty()) NearbyState.Empty(r.cachedAt, label)
            else NearbyState.Results(r.places, lat, lng, label, r.cachedAt, r.missingTiles)
        } catch (e: NoDataException) {
            NearbyState.OfflineNoCache
        } catch (e: Exception) {
            NearbyState.Failed(e.message ?: e.javaClass.simpleName)
        }
    }

    private fun loadMeta() = DataMeta(
        licence = prefs.getString("licence", "ODbL-1.0"),
        licenceUrl = prefs.getString("licence_url", "https://opendatacommons.org/licenses/odbl/1-0/"),
        attribution = prefs.getString(
            "attribution",
            "OpenPlaceRules contributors (openplacerules.org); boundaries and geocodes © OpenStreetMap contributors; each entry links its own source.",
        ),
        disclaimer = prefs.getString(
            "disclaimer",
            "Information only, not legal advice or permission. Unknown does not mean allowed. Law and on-site rules prevail.",
        ),
        terms = prefs.getString("terms", "https://openplacerules.org/terms.html"),
        dataGenerated = prefs.getString("data_generated", null),
    )

    private fun saveMeta(m: DataMeta) {
        prefs.edit().apply {
            m.licence?.let { putString("licence", it) }
            m.licenceUrl?.let { putString("licence_url", it) }
            m.attribution?.let { putString("attribution", it) }
            m.disclaimer?.let { putString("disclaimer", it) }
            m.terms?.let { putString("terms", it) }
            m.dataGenerated?.let { putString("data_generated", it) }
        }.apply()
        _meta.value = loadMeta()
    }
}

package org.openplacerules.sample.data

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationManager
import android.os.SystemClock
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import androidx.core.os.CancellationSignal
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

/**
 * One-shot location from the platform LocationManager (no Google Play services).
 * Called only after the user taps "Find rules near me" and has granted coarse location.
 */
class LocationSource(context: Context) {
    sealed interface Fix {
        data class Ok(val lat: Double, val lng: Double) : Fix
        data object Disabled : Fix
        data object Unavailable : Fix
    }

    private val app = context.applicationContext
    private val lm = app.getSystemService(Context.LOCATION_SERVICE) as LocationManager

    @SuppressLint("MissingPermission") // Caller checks ACCESS_COARSE_LOCATION first.
    suspend fun current(timeoutMs: Long = 20_000): Fix {
        if (!LocationManagerCompat.isLocationEnabled(lm)) return Fix.Disabled
        val providers = listOf(LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER, LocationManager.PASSIVE_PROVIDER)
            .filter { runCatching { lm.isProviderEnabled(it) }.getOrDefault(false) }

        // A recent fix (under 2 minutes old) is good enough for a 1 degree tile lookup.
        val recent = providers.mapNotNull { p -> runCatching { lm.getLastKnownLocation(p) }.getOrNull() }
            .filter { ageMs(it) < 120_000 }
            .minByOrNull { ageMs(it) }
        if (recent != null) return Fix.Ok(recent.latitude, recent.longitude)

        for (p in providers.filter { it != LocationManager.PASSIVE_PROVIDER }) {
            val loc = withTimeoutOrNull(timeoutMs) { request(p) }
            if (loc != null) return Fix.Ok(loc.latitude, loc.longitude)
        }
        val stale = providers.mapNotNull { p -> runCatching { lm.getLastKnownLocation(p) }.getOrNull() }
            .minByOrNull { ageMs(it) }
        return stale?.let { Fix.Ok(it.latitude, it.longitude) } ?: Fix.Unavailable
    }

    private fun ageMs(l: Location) = (SystemClock.elapsedRealtimeNanos() - l.elapsedRealtimeNanos) / 1_000_000

    @SuppressLint("MissingPermission")
    private suspend fun request(provider: String): Location? = suspendCancellableCoroutine { cont ->
        val signal = CancellationSignal()
        cont.invokeOnCancellation { signal.cancel() }
        try {
            LocationManagerCompat.getCurrentLocation(lm, provider, signal, ContextCompat.getMainExecutor(app)) { loc ->
                if (cont.isActive) cont.resume(loc)
            }
        } catch (e: SecurityException) {
            // e.g. GPS provider with only coarse permission on Android 11 and older.
            if (cont.isActive) cont.resume(null)
        } catch (e: IllegalArgumentException) {
            if (cont.isActive) cont.resume(null)
        }
    }
}

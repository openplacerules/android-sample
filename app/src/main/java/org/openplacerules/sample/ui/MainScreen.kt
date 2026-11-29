package org.openplacerules.sample.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.openplacerules.sample.R
import org.openplacerules.sample.core.Geo
import org.openplacerules.sample.core.Match
import org.openplacerules.sample.core.NearbyPlace
import org.openplacerules.sample.core.RuleValue
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

const val DISCLAIMER = "Informational only, not legal advice. Check the source."

class MainActions(
    val onFind: () -> Unit,
    val onSample: (Double, Double, String) -> Unit,
    val onAbout: () -> Unit,
    val onOpenUrl: (String) -> Unit,
    val onAppSettings: () -> Unit,
    val onLocationSettings: () -> Unit,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(state: NearbyState, actions: MainActions) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(painterResource(R.drawable.opr_logo), contentDescription = null, modifier = Modifier.size(30.dp))
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("Place Rules", fontWeight = FontWeight.Bold)
                            Text("by OpenPlaceRules", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                },
                actions = {
                    IconButton(onClick = actions.onAbout) { Icon(Icons.Outlined.Info, contentDescription = "About") }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
            )
        },
    ) { inner ->
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = inner.calculateTopPadding() + 4.dp, bottom = inner.calculateBottomPadding() + 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { IntroCard(state, actions) }
            item { DisclaimerBanner() }
            when (state) {
                is NearbyState.Results -> {
                    item { ResultsHeader(state) }
                    items(state.places, key = { it.place.id }) { PlaceCard(it, state.userLat, state.userLng, actions.onOpenUrl) }
                    item { Attribution(actions.onOpenUrl) }
                }
                else -> item { StatusCard(state, actions) }
            }
        }
    }
}

@Composable
private fun IntroCard(state: NearbyState, actions: MainActions) {
    val busy = state is NearbyState.Locating || state is NearbyState.Loading
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
        Column(Modifier.padding(16.dp)) {
            val compact = state is NearbyState.Results
            if (!compact) {
                Text(
                    "Camera glasses, recording, AI capture, robot and drone rules for places around you, each with its public source.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                Spacer(Modifier.height(12.dp))
            }
            Button(onClick = actions.onFind, enabled = !busy, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                if (busy) {
                    CircularProgressIndicator(Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                    Spacer(Modifier.width(10.dp))
                    Text(if (state is NearbyState.Locating) "Getting your location…" else "Loading rules…")
                } else {
                    Text("Find rules near me", style = MaterialTheme.typography.titleMedium)
                }
            }
            Spacer(Modifier.height(8.dp))
            if (compact) {
                Text(
                    "Location stays on this phone. Only public map tiles are downloaded.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                return@Column
            }
            Text(
                "Location is read once, only when you tap, and stays on this phone. The app downloads public 1°×1° map tiles around you and works out distances on the device. No account, no tracking.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Or try:", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                TextButton(onClick = { actions.onSample(52.3600, 4.8852, "Amsterdam") }, enabled = !busy) { Text("Amsterdam") }
                TextButton(onClick = { actions.onSample(13.7500, 100.4900, "Bangkok") }, enabled = !busy) { Text("Bangkok") }
            }
        }
    }
}

@Composable
fun DisclaimerBanner() {
    Surface(color = Color(0xFFFFF7ED), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("⚠", color = BrandOrange)
            Spacer(Modifier.width(8.dp))
            Text(DISCLAIMER, style = MaterialTheme.typography.bodySmall, color = Color(0xFF7C2D12), fontWeight = FontWeight.Medium)
        }
    }
}

private val timeFmt = SimpleDateFormat("d MMM, HH:mm", Locale.getDefault())
fun formatTime(ms: Long): String = timeFmt.format(Date(ms))

@Composable
private fun ResultsHeader(s: NearbyState.Results) {
    Column {
        Text(
            if (s.label != null) "${s.places.size} places near ${s.label} (sample point)" else "${s.places.size} places near you",
            style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
        )
        if (s.cachedAt != null) {
            Spacer(Modifier.height(6.dp))
            Pill("Offline · cached ${formatTime(s.cachedAt)}", Color(0xFF374151))
        }
        if (s.missingTiles > 0) {
            Spacer(Modifier.height(4.dp))
            Text("${s.missingTiles} nearby tile(s) could not be loaded, so the list may be incomplete.", style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun Pill(text: String, color: Color) {
    Text(
        text,
        color = Color.White,
        style = MaterialTheme.typography.labelMedium,
        modifier = Modifier.background(color, RoundedCornerShape(50)).padding(horizontal = 10.dp, vertical = 3.dp),
    )
}

private fun ruleColor(v: RuleValue) = when (v) {
    RuleValue.PROHIBITED -> RuleProhibited
    RuleValue.RESTRICTED -> RuleRestricted
    RuleValue.ALLOWED -> RuleAllowed
    RuleValue.NOT_STATED -> RuleNotStated
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlaceCard(np: NearbyPlace, userLat: Double, userLng: Double, onOpenUrl: (String) -> Unit) {
    val p = np.place
    val inside = if (p.match == Match.AREA || p.geometryType != null) np.inside(userLat, userLng) else null
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Column(Modifier.padding(14.dp)) {
            Text(p.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(
                listOf(Geo.formatDistance(np.distanceKm) + " away", p.kind.replace('_', ' '), p.country).filter { it.isNotBlank() }.joinToString(" · "),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                when {
                    inside == true -> Pill("You are inside this area", BrandOrange)
                    p.match == Match.AREA -> Pill("Area match: may apply here", Color(0xFF9A3412))
                    else -> Pill("Point match", Color(0xFF57534E))
                }
                if (p.ownerVerified) Pill("Owner verified", RuleAllowed)
                if (p.status != null && p.status != "in_force") Pill(p.status.replace('_', ' '), Color(0xFF1D4ED8))
            }
            Spacer(Modifier.height(8.dp))
            p.ruleRows().forEach { r ->
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 2.dp).semantics { contentDescription = "${r.activity.label}: ${r.value.label}" },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(r.activity.label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    Text(
                        r.value.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = ruleColor(r.value),
                        fontWeight = if (r.value == RuleValue.NOT_STATED) FontWeight.Normal else FontWeight.Bold,
                    )
                }
            }
            np.detail?.summary?.let {
                Spacer(Modifier.height(6.dp))
                Text(it, style = MaterialTheme.typography.bodySmall, maxLines = 4, overflow = TextOverflow.Ellipsis)
            }
            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            val src = np.detail?.source
            if (src?.url != null) {
                LinkText("Source: ${src.publisher ?: src.url}", src.url, onOpenUrl)
            } else if (np.detail == null) {
                Text("Source: see the entry page", style = MaterialTheme.typography.bodySmall)
            }
            LinkText("Entry page on openplacerules.org", np.detail?.page ?: p.pageUrl, onOpenUrl)
            np.detail?.retrieved?.let { Text("Source checked $it · ${np.detail.verification ?: ""}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    }
}

@Composable
fun LinkText(text: String, url: String, onOpenUrl: (String) -> Unit) {
    Text(
        "$text ↗",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.Medium,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClickLabel = "Open in browser") { onOpenUrl(url) }
            .padding(vertical = 6.dp),
    )
}

@Composable
private fun Attribution(onOpenUrl: (String) -> Unit) {
    Column {
        Text("Data: OpenPlaceRules contributors, ODbL-1.0. Boundaries and geocodes © OpenStreetMap contributors.", style = MaterialTheme.typography.labelSmall)
        LinkText("Terms", "https://openplacerules.org/terms.html", onOpenUrl)
    }
}

@Composable
private fun StatusCard(state: NearbyState, a: MainActions) {
    val (title, body) = when (state) {
        NearbyState.Idle -> "Ready when you are" to "Tap \"Find rules near me\". Android will ask for approximate location the first time."
        NearbyState.Locating -> "Getting your location…" to "This uses your phone's own location service, no Google Play services."
        NearbyState.Loading -> "Loading nearby tiles…" to "Fetching your tile and its 8 neighbours from openplacerules.org."
        NearbyState.PermissionDenied -> "Location permission denied" to "Without it the app cannot find places near you. You can allow approximate location in app settings, or try a sample city above."
        NearbyState.LocationOff -> "Location is turned off" to "Turn on location services to look up places near you, or try a sample city above."
        NearbyState.NoFix -> "Couldn't get a location" to "Your phone didn't return a position in time. Move near a window or try again."
        NearbyState.OfflineNoCache -> "You're offline" to "There's no connection and nothing cached for this area yet. Connect once and the tiles will be saved for offline use."
        is NearbyState.Empty -> "No entries nearby" to ("Nothing in the registry within your tile and its 8 neighbours (about 300 km)." +
            (state.cachedAt?.let { " Offline: cached ${formatTime(it)}." } ?: "") +
            " Nationwide rules with no map point are listed per country on openplacerules.org.")
        is NearbyState.Failed -> "Something went wrong" to state.message
        is NearbyState.Results -> "" to ""
    }
    Card {
        Column(Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(4.dp))
            Text(body, style = MaterialTheme.typography.bodyMedium)
            when (state) {
                NearbyState.PermissionDenied -> OutlinedButton(onClick = a.onAppSettings, modifier = Modifier.padding(top = 8.dp)) { Text("Open app settings") }
                NearbyState.LocationOff -> OutlinedButton(onClick = a.onLocationSettings, modifier = Modifier.padding(top = 8.dp)) { Text("Open location settings") }
                NearbyState.NoFix, NearbyState.OfflineNoCache, is NearbyState.Failed ->
                    OutlinedButton(onClick = a.onFind, modifier = Modifier.padding(top = 8.dp)) { Text("Try again") }
                is NearbyState.Empty -> LinkText("Browse all places", "https://openplacerules.org/places/", a.onOpenUrl)
                else -> {}
            }
        }
    }
}

package org.openplacerules.sample.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.openplacerules.sample.BuildConfig
import org.openplacerules.sample.R
import org.openplacerules.sample.core.DataMeta

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(meta: DataMeta, onBack: () -> Unit, onOpenUrl: (String) -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("About") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") } },
            )
        },
    ) { inner ->
        Column(
            Modifier.padding(inner).padding(horizontal = 16.dp).verticalScroll(rememberScrollState()),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(painterResource(R.drawable.opr_logo), contentDescription = null, modifier = Modifier.size(44.dp))
                Spacer(Modifier.width(12.dp))
                Column {
                    Text("Place Rules ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("Open-source reference app for the OpenPlaceRules API", style = MaterialTheme.typography.bodySmall)
                }
            }
            Spacer(Modifier.height(12.dp))
            DisclaimerBanner()
            meta.disclaimer?.let { Para(it) }

            Section("Privacy")
            Para("Location is requested only when you tap \"Find rules near me\" and is read once from Android's own location service. Your coordinates never leave the phone: the app downloads the public 1°×1° tile you are in plus its 8 neighbours, then sorts by distance on the device. No analytics, ads, crash reporting or accounts. Downloaded tiles are cached on the phone for offline use.")

            Section("Data")
            Para("Licence: ${meta.licence ?: "ODbL-1.0"}")
            meta.licenceUrl?.let { LinkText("Read the data licence", it, onOpenUrl) }
            meta.attribution?.let { Para("Attribution: $it") }
            meta.dataGenerated?.let { Para("Dataset generated: $it") }
            meta.terms?.let { LinkText("Terms of use", it, onOpenUrl) }

            Section("App")
            Para("Source code licensed under the MIT License. Copyright (c) 2026 OpenPlaceRules contributors.")
            LinkText("github.com/openplacerules/android-sample", "https://github.com/openplacerules/android-sample", onOpenUrl)
            LinkText("Developer docs and API", "https://openplacerules.org/developers/", onOpenUrl)
            LinkText("Validate a place-rules.json", "https://openplacerules.org/validate/", onOpenUrl)
            Para("Built with Kotlin and Jetpack Compose (Apache License 2.0).")
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun Section(title: String) {
    HorizontalDivider(Modifier.padding(top = 16.dp, bottom = 8.dp))
    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
}

@Composable
private fun Para(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 6.dp))
}

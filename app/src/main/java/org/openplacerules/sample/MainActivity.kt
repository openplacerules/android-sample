package org.openplacerules.sample

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import org.openplacerules.sample.ui.AboutScreen
import org.openplacerules.sample.ui.MainActions
import org.openplacerules.sample.ui.MainScreen
import org.openplacerules.sample.ui.NearbyViewModel
import org.openplacerules.sample.ui.PlaceRulesTheme

class MainActivity : ComponentActivity() {
    private val vm: NearbyViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PlaceRulesTheme {
                val state by vm.state.collectAsState()
                val meta by vm.meta.collectAsState()
                var showAbout by rememberSaveable { mutableStateOf(intent?.getBooleanExtra("about", false) == true) }

                val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
                    if (granted) vm.findNearMe() else vm.onPermissionDenied()
                }

                if (showAbout) {
                    BackHandler { showAbout = false }
                    AboutScreen(meta, onBack = { showAbout = false }, onOpenUrl = ::openUrl)
                } else {
                    MainScreen(
                        state,
                        MainActions(
                            onFind = {
                                // Location is requested only here, on an explicit tap.
                                if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                                    vm.findNearMe()
                                } else {
                                    permission.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                                }
                            },
                            onSample = vm::trySample,
                            onAbout = { showAbout = true },
                            onOpenUrl = ::openUrl,
                            onAppSettings = {
                                start(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null)))
                            },
                            onLocationSettings = { start(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)) },
                        ),
                    )
                }
            }
        }
    }

    private fun openUrl(url: String) = start(Intent(Intent.ACTION_VIEW, Uri.parse(url)))

    private fun start(i: Intent) {
        try {
            startActivity(i)
        } catch (e: ActivityNotFoundException) {
            // No browser or settings app; nothing else to do in a sample.
        }
    }
}

package com.hcmus.campusnav

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.view.WindowCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hcmus.campusnav.state.JourneyViewModel
import com.hcmus.campusnav.state.FileJourneyStore
import java.io.File
import com.hcmus.campusnav.ui.CampusNavApp
import com.hcmus.campusnav.ui.VoiceNavigatorTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        // Active VoiceNavigator screens use the navy canvas (#0B1421),
        // so status and navigation bar icons must stay light even in system light mode.
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }

        val container = (application as CampusNavApplication).container
        val journeyStore = FileJourneyStore(File(noBackupFilesDir, "active-journey-v1.json"))
        setContent {
            VoiceNavigatorTheme {
                val journeyViewModel: JourneyViewModel = viewModel(
                    factory = JourneyViewModel.factory(container.navigationEngine, journeyStore),
                )
                CampusNavApp(viewModel = journeyViewModel, onExitApp = { finishAffinity() })
            }
        }
    }
}

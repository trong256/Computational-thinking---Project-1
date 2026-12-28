package com.hcmus.campusnav

import android.os.Bundle
import android.util.AtomicFile
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.view.WindowCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hcmus.campusnav.state.JourneyViewModel
import com.hcmus.campusnav.ui.CampusNavApp
import com.hcmus.campusnav.ui.VoiceNavigatorTheme
import java.io.File

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        // Keep system bar icons legible over the app's dark canvas in either system theme.
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }

        val container = (application as CampusNavApplication).container
        // Retire the pre-0.1.3 snapshot, including any AtomicFile backup.
        // A new task must never inherit the previous task's journey.
        if (savedInstanceState == null) {
            AtomicFile(File(noBackupFilesDir, "active-journey-v1.json")).delete()
        }
        setContent {
            VoiceNavigatorTheme {
                val journeyViewModel: JourneyViewModel = viewModel(
                    factory = JourneyViewModel.factory(container.navigationEngine),
                )
                CampusNavApp(viewModel = journeyViewModel)
            }
        }
    }
}

package com.hcmus.campusnav

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hcmus.campusnav.state.JourneyViewModel
import com.hcmus.campusnav.ui.CampusNavApp
import com.hcmus.campusnav.ui.VoiceNavigatorTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        val container = (application as CampusNavApplication).container
        setContent {
            VoiceNavigatorTheme {
                val journeyViewModel: JourneyViewModel = viewModel(
                    factory = JourneyViewModel.factory(container.navigationEngine),
                )
                CampusNavApp(journeyViewModel)
            }
        }
    }
}

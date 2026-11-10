package com.hcmus.campusnav.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hcmus.campusnav.R
import com.hcmus.campusnav.state.JourneyMode
import com.hcmus.campusnav.state.JourneyViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CampusNavApp(viewModel: JourneyViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val isDark = isSystemInDarkTheme()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground,
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Image(
                            painter = painterResource(
                                if (isDark) R.drawable.ic_brand_symbol_dark
                                else R.drawable.ic_brand_symbol,
                            ),
                            contentDescription = null,
                            modifier = Modifier.size(32.dp),
                        )
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .semantics { heading() },
                        )
                    }
                },
                actions = {
                    ModeSwitcher(
                        mode = state.mode,
                        onModeChange = viewModel::setMode,
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                    actionIconContentColor = MaterialTheme.colorScheme.onSurface,
                ),
                windowInsets = TopAppBarDefaults.windowInsets,
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            ProvenanceBanner(provenance = state.provenance)

            Box(modifier = Modifier.weight(1f)) {
                when (state.mode) {
                    JourneyMode.ACCESSIBILITY -> AccessibilityModeScreen(
                        state = state,
                        onSelectOrigin = viewModel::selectOrigin,
                        onSelectDestination = viewModel::selectDestination,
                        onSwapEndpoints = viewModel::swapEndpoints,
                        onFindRoute = viewModel::findRoute,
                        onPreviousStep = viewModel::previousStep,
                        onNextStep = viewModel::nextStep,
                        onResetRoute = viewModel::resetRoute,
                        onRetry = viewModel::loadCampus,
                    )

                    JourneyMode.DEMO -> DemoModeScreen(
                        state = state,
                        onSelectOrigin = viewModel::selectOrigin,
                        onSelectDestination = viewModel::selectDestination,
                        onSwapEndpoints = viewModel::swapEndpoints,
                        onFindRoute = viewModel::findRoute,
                        onPreviousStep = viewModel::previousStep,
                        onNextStep = viewModel::nextStep,
                        onResetRoute = viewModel::resetRoute,
                        onRetry = viewModel::loadCampus,
                    )
                }
            }
        }
    }
}

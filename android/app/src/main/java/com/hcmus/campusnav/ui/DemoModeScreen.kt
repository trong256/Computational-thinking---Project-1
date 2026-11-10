package com.hcmus.campusnav.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.hcmus.campusnav.R
import com.hcmus.campusnav.state.JourneyState

@Composable
fun DemoModeScreen(
    state: JourneyState,
    onSelectOrigin: (String) -> Unit,
    onSelectDestination: (String) -> Unit,
    onSwapEndpoints: () -> Unit = {},
    onFindRoute: () -> Unit,
    onPreviousStep: () -> Unit,
    onNextStep: () -> Unit,
    onResetRoute: () -> Unit,
    onRetry: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            SectionHeading(stringResource(R.string.demo_mode_heading))
        }
        item {
            Text(
                text = stringResource(R.string.demo_mode_intro),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        item {
            SafetyNoteCard()
        }
        item {
            EngineStatusCard(state = state, onRetry = onRetry)
        }
        item {
            PoiSelectionSection(
                state = state,
                onSelectOrigin = onSelectOrigin,
                onSelectDestination = onSelectDestination,
                onSwapEndpoints = onSwapEndpoints,
            )
        }
        item {
            FindRouteButton(state = state, onFindRoute = onFindRoute)
        }

        state.errorMessage?.let { message ->
            item { ErrorCard(message) }
        }

        state.route?.let { route ->
            item {
                RouteSummaryCard(
                    route = route,
                    state = state,
                    largeText = false,
                )
            }
            if (route.steps.isNotEmpty()) {
                item {
                    StepControls(
                        state = state,
                        onPreviousStep = onPreviousStep,
                        onNextStep = onNextStep,
                        onResetRoute = onResetRoute,
                    )
                }
                item {
                    SectionHeading(stringResource(R.string.route_steps_heading))
                }
                itemsIndexed(
                    items = route.steps,
                    key = { _, step -> step.stepNumber },
                ) { index, step ->
                    StepCard(
                        step = step,
                        selected = index == state.currentStepIndex,
                        largeText = false,
                    )
                }
            }
            item {
                ProvisionalNotesCard(route.provisional)
            }
        }

        item {
            TechnicalDetailsCard(state = state, route = state.route)
        }
    }
}

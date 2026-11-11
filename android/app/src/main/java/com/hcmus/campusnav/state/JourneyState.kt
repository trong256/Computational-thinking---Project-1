package com.hcmus.campusnav.state

import com.hcmus.campusnav.navigation.PoiSummary
import com.hcmus.campusnav.navigation.RouteResultDto
import com.hcmus.campusnav.navigation.RouteStepDto

enum class JourneyMode {
    ACCESSIBILITY,
    DEMO,
}

enum class EngineStatus {
    STARTING,
    READY,
    UNAVAILABLE,
    ERROR,
}

/**
 * One shared state object for both UI modes. Switching modes never creates a
 * second route or a second engine.
 */
data class JourneyState(
    val mode: JourneyMode = JourneyMode.ACCESSIBILITY,
    val engineStatus: EngineStatus = EngineStatus.STARTING,
    val dataLabel: String = "",
    val provenance: String = "",
    val costPolicy: String = "",
    val pois: List<PoiSummary> = emptyList(),
    val originId: String? = null,
    val destinationId: String? = null,
    val route: RouteResultDto? = null,
    val currentStepIndex: Int = 0,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val journeyId: String? = null,
) {
    val currentStep: RouteStepDto?
        get() = route?.steps?.getOrNull(currentStepIndex)

    /**
     * Stable, monotonically distinct identifier for this specific journey instance.
     */
    val stableJourneyId: String
        get() = journeyId ?: if (route != null && originId != null && destinationId != null) {
            "journey_${originId}_${destinationId}_${route.steps.size}"
        } else {
            "journey_none"
        }

    /**
     * Whether a new route calculation may be started from the current endpoints.
     *
     * This intentionally ignores [isLoading]: a new valid request supersedes an
     * in-flight request. [canFindRoute] remains the UI availability flag and is
     * false while loading so the button cannot be pressed repeatedly by accident.
     */
    val canStartRouteCalculation: Boolean
        get() = engineStatus == EngineStatus.READY &&
            originId != null &&
            destinationId != null &&
            originId != destinationId

    val canFindRoute: Boolean
        get() = canStartRouteCalculation && !isLoading

    val isJourneyCompleted: Boolean
        get() {
            val steps = route?.steps ?: return false
            if (!route.ok || steps.isEmpty()) return false
            if (currentStepIndex != steps.lastIndex) return false
            return steps.last().isArrivalCue
        }

    val totalSteps: Int
        get() = route?.steps?.size ?: 0

    val originPoi: PoiSummary?
        get() = pois.firstOrNull { it.id == originId }

    val destinationPoi: PoiSummary?
        get() = pois.firstOrNull { it.id == destinationId }

    /**
     * Atomically swaps origin and destination endpoints.
     *
     * Returns this unchanged if either endpoint is null or if both are identical.
     * When swapped, any active route and error message are cleared, loading is reset,
     * and the step index is reset to 0, while all other state properties remain preserved.
     */
    fun withSwappedEndpoints(): JourneyState {
        if (originId == null || destinationId == null || originId == destinationId) {
            return this
        }
        return copy(
            originId = destinationId,
            destinationId = originId,
            route = null,
            currentStepIndex = 0,
            errorMessage = null,
            isLoading = false,
            journeyId = null,
        )
    }
}

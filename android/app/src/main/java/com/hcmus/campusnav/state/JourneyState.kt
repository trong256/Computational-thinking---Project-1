package com.hcmus.campusnav.state

import com.hcmus.campusnav.navigation.DestinationAvailability
import com.hcmus.campusnav.navigation.PoiSummary
import com.hcmus.campusnav.navigation.RouteResultDto
import com.hcmus.campusnav.navigation.RouteStepDto

enum class BlockagePhase { SEARCHING, CONFIRM_LOCATION, GUIDING, NO_ROUTE, ERROR }

data class BlockageReport(
    val phase: BlockagePhase,
    val landmarkName: String,
    val reportedEdgeId: String,
    val previousRoute: RouteResultDto,
    val previousProgress: Int,
    val requestId: Long,
    val locationConfirmed: Boolean = false,
)

// Count physical traversals, including a repeated edge reached again after a detour.
// Adjacent instructions carrying the same edge ID describe one traversal.
internal fun List<RouteStepDto>.edgeStarts(): List<Int> = indices.filter { i ->
    this[i].edgeId != null && this[i].edgeId != getOrNull(i - 1)?.edgeId
}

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

enum class RouteReadiness {
    IDLE,
    LOADING,
    READY,
    FAILED,
    EMPTY,
    INVALID,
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
    val routeStatus: String? = null,
    val currentStepIndex: Int = 0,
    val progressStepIndex: Int = 0,
    val nodeNames: Map<String, String> = emptyMap(),
    val blockedEdgeIds: Set<String> = emptySet(),
    val blockage: BlockageReport? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val journeyId: String? = null,
    val dataSha256: String = "",
    val destinationAvailability: Map<String, DestinationAvailability> = emptyMap(),
    val destinationAvailabilityOriginId: String? = null,
    val isLoadingDestinationAvailability: Boolean = false,
) {
    val guidancePaused: Boolean
        get() = blockage != null && blockage.phase != BlockagePhase.GUIDING

    val activeEdgeIndex: Int?
        get() {
            val path = route ?: return null
            val step = path.steps.getOrNull(progressStepIndex) ?: return null
            if (step.isArrivalCue || step.action == "arrival") return null
            if (step.isOrientationAnchor) return 0.takeIf { path.edgeIds.isNotEmpty() }
            val index = path.steps.edgeStarts().indexOfLast { it <= progressStepIndex }
            return index.takeIf { step.edgeId != null && path.edgeIds.getOrNull(it) == step.edgeId }
        }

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

    /**
     * A route is usable only when it is successful, belongs to the currently
     * selected endpoints, contains at least one step, and every step has a
     * non-blank instruction. This prevents stale or empty results from being
     * presented as guidance.
     */
    val hasUsableRoute: Boolean
        get() {
            val route = route ?: return false
            return route.ok &&
                originId != null &&
                destinationId != null &&
                originId != destinationId &&
                route.originId == originId &&
                route.destinationId == destinationId &&
                route.steps.isNotEmpty() &&
                route.steps.all { it.instructionVi.isNotBlank() }
        }

    val routeReadiness: RouteReadiness
        get() {
            if (isLoading) return RouteReadiness.LOADING
            if (hasUsableRoute) return RouteReadiness.READY

            val route = route
            return when {
                route == null && !errorMessage.isNullOrBlank() -> RouteReadiness.FAILED
                route == null -> RouteReadiness.IDLE
                !route.ok -> RouteReadiness.FAILED
                route.steps.isEmpty() -> RouteReadiness.EMPTY
                else -> RouteReadiness.INVALID
            }
        }

    val canStartGuidance: Boolean
        get() = !guidancePaused && routeReadiness == RouteReadiness.READY

    val currentOriginDestinationAvailability: Map<String, DestinationAvailability>
        get() {
            val currentOrigin = originId ?: return emptyMap()
            val owner = destinationAvailabilityOriginId
            return if (owner == null || owner == currentOrigin) {
                destinationAvailability
            } else {
                emptyMap()
            }
        }

    fun destinationAvailabilityFor(destinationId: String): DestinationAvailability? =
        currentOriginDestinationAvailability[destinationId]

    val isNoRouteAvailable: Boolean
        get() = routeReadiness == RouteReadiness.FAILED && routeStatus == "NO_ROUTE"

    val canRetryRoute: Boolean
        get() = canStartRouteCalculation &&
            !isLoading &&
            (
                routeReadiness == RouteReadiness.IDLE ||
                    routeReadiness == RouteReadiness.EMPTY ||
                    routeReadiness == RouteReadiness.INVALID ||
                    (routeReadiness == RouteReadiness.FAILED && routeStatus != "NO_ROUTE")
                )

    val hasMatchingEndpointsForRoute: Boolean
        get() = originPoi != null &&
            destinationPoi != null &&
            originId != destinationId &&
            hasUsableRoute

    /**
     * The single predicate used by the UI's route-calculation effect.
     * It is false while a request is pending, after a failure, for an existing
     * route, and whenever either endpoint is missing, so a cleared destination
     * can never trigger a calculation against a stale endpoint.
     */
    val shouldCalculateRoute: Boolean
        get() = canStartRouteCalculation &&
            !isLoading &&
            routeReadiness == RouteReadiness.IDLE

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
            routeStatus = null,
            currentStepIndex = 0,
            progressStepIndex = 0,
            blockage = null,
            blockedEdgeIds = emptySet(),
            errorMessage = null,
            isLoading = false,
            journeyId = null,
            destinationAvailability = emptyMap(),
            destinationAvailabilityOriginId = null,
            isLoadingDestinationAvailability = false,
        )
    }
}

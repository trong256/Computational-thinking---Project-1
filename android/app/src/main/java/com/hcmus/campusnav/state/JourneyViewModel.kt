package com.hcmus.campusnav.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.hcmus.campusnav.navigation.EngineDataException
import com.hcmus.campusnav.navigation.NavigationEngine
import com.hcmus.campusnav.navigation.NavigationEngineException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class JourneyViewModel(
    private val engine: NavigationEngine,
    coroutineScope: CoroutineScope? = null,
) : ViewModel() {

    private val scope: CoroutineScope = coroutineScope ?: viewModelScope

    private val _state = MutableStateFlow(JourneyState())
    val state: StateFlow<JourneyState> = _state.asStateFlow()

    private var calculationJob: Job? = null
    private var reachabilityJob: Job? = null
    private var nextRequestId: Long = 0L
    private var activeRequestId: Long = 0L
    private var nextAvailabilityRequestId: Long = 0L
    private var activeAvailabilityRequestId: Long = 0L

    init {
        loadCampus()
    }

    fun setMode(mode: JourneyMode) {
        _state.update { it.copy(mode = mode) }
    }

    fun loadCampus() {
        if (_state.value.isLoading) return
        activeRequestId = ++nextRequestId
        calculationJob?.cancel()
        activeAvailabilityRequestId = ++nextAvailabilityRequestId
        reachabilityJob?.cancel()

        _state.update {
            it.copy(
                isLoading = true,
                engineStatus = EngineStatus.STARTING,
                route = null,
                routeStatus = null,
                currentStepIndex = 0,
                progressStepIndex = 0,
                blockage = null,
                blockedEdgeIds = emptySet(),
                errorMessage = null,
                destinationAvailability = emptyMap(),
                destinationAvailabilityOriginId = null,
                isLoadingDestinationAvailability = false,
            )
        }

        scope.launch {
            try {
                val campus = engine.loadCampus()
                _state.update {
                    it.copy(
                        engineStatus = EngineStatus.READY,
                        dataLabel = campus.dataLabel,
                        provenance = campus.provenance,
                        costPolicy = campus.costPolicy,
                        pois = campus.pois,
                        nodeNames = campus.nodeNames,
                        dataSha256 = campus.dataSha256,
                        isLoading = false,
                        errorMessage = null,
                        destinationAvailability = emptyMap(),
                        destinationAvailabilityOriginId = null,
                        isLoadingDestinationAvailability = false,
                    )
                }
                _state.value.originId?.let { origin ->
                    refreshDestinationAvailability(origin)
                }
            } catch (error: NavigationEngineException) {
                _state.update {
                    it.copy(
                        engineStatus = if (error is EngineDataException) {
                            EngineStatus.ERROR
                        } else {
                            EngineStatus.UNAVAILABLE
                        },
                        isLoading = false,
                        errorMessage = error.message ?: "Không tải được dữ liệu.",
                        isLoadingDestinationAvailability = false,
                    )
                }
            } catch (error: Exception) {
                _state.update {
                    it.copy(
                        engineStatus = EngineStatus.ERROR,
                        isLoading = false,
                        errorMessage = "Lỗi không xác định khi tải dữ liệu.",
                        isLoadingDestinationAvailability = false,
                    )
                }
            }
        }
    }

    fun selectOrigin(id: String) {
        val originChanged = _state.value.originId != id
        activeRequestId = ++nextRequestId
        calculationJob?.cancel()
        if (originChanged) {
            activeAvailabilityRequestId = ++nextAvailabilityRequestId
            reachabilityJob?.cancel()
        }
        _state.update { current ->
            val keepAvailability = current.originId == id &&
                current.destinationAvailabilityOriginId == id &&
                current.destinationAvailability.isNotEmpty()
            current.copy(
                originId = id,
                destinationId = null,
                route = null,
                routeStatus = null,
                currentStepIndex = 0,
                progressStepIndex = 0,
                blockage = null,
                blockedEdgeIds = emptySet(),
                errorMessage = null,
                isLoading = false,
                journeyId = null,
                destinationAvailability = if (keepAvailability) current.destinationAvailability else emptyMap(),
                destinationAvailabilityOriginId = if (keepAvailability) current.destinationAvailabilityOriginId else null,
                isLoadingDestinationAvailability = false,
            )
        }
        if (
            originChanged ||
            _state.value.destinationAvailabilityOriginId != id ||
            _state.value.destinationAvailability.isEmpty()
        ) {
            refreshDestinationAvailability(id)
        }
    }

    fun selectDestination(id: String) {
        val snapshot = _state.value
        if (
            snapshot.destinationId == id &&
            snapshot.hasUsableRoute &&
            !snapshot.isLoading &&
            snapshot.errorMessage == null
        ) {
            return
        }
        activeRequestId = ++nextRequestId
        calculationJob?.cancel()
        _state.update { current ->
            current.copy(
                destinationId = id,
                route = null,
                routeStatus = null,
                currentStepIndex = 0,
                progressStepIndex = 0,
                blockage = null,
                blockedEdgeIds = emptySet(),
                errorMessage = null,
                isLoading = false,
                journeyId = null,
            )
        }
    }

    /**
     * Atomically exchanges origin and destination in a single state emission.
     * Prevents transient states where originId == destinationId.
     */
    fun swapEndpoints() {
        activeRequestId = ++nextRequestId
        calculationJob?.cancel()
        activeAvailabilityRequestId = ++nextAvailabilityRequestId
        reachabilityJob?.cancel()
        _state.update { it.withSwappedEndpoints() }
        _state.value.originId?.let { swappedOrigin ->
            refreshDestinationAvailability(swappedOrigin)
        }
    }

    fun findRoute() {
        val snapshot = _state.value
        if (snapshot.guidancePaused || snapshot.blockedEdgeIds.isNotEmpty()) return
        if (!snapshot.canStartRouteCalculation) {
            if (snapshot.originId == null || snapshot.destinationId == null) {
                _state.update { it.copy(errorMessage = "Vui lòng chọn cả điểm đi và điểm đến.") }
            } else if (snapshot.originId == snapshot.destinationId) {
                _state.update { it.copy(errorMessage = "Điểm đi và điểm đến phải khác nhau.") }
            }
            return
        }

        val origin = snapshot.originId ?: return
        val destination = snapshot.destinationId ?: return

        val requestId = ++nextRequestId
        activeRequestId = requestId

        calculationJob?.cancel()
        _state.update { it.copy(isLoading = true, errorMessage = null, routeStatus = null) }
        calculationJob = scope.launch {
            try {
                val route = engine.findRoute(origin, destination)
                _state.update { current ->
                    if (
                        requestId != activeRequestId ||
                        current.originId != origin ||
                        current.destinationId != destination
                    ) {
                        current
                    } else if (!route.ok) {
                        current.copy(
                            route = null,
                            routeStatus = route.status.ifBlank { "NO_ROUTE" },
                            currentStepIndex = 0,
                            isLoading = false,
                            errorMessage = route.messageVi.ifBlank { "Không tìm được tuyến phù hợp." },
                            journeyId = null,
                        )
                    } else {
                        current.copy(
                            progressStepIndex = 0,
                            route = route,
                            routeStatus = route.status.ifBlank { "OK" },
                            currentStepIndex = 0,
                            isLoading = false,
                            errorMessage = null,
                            journeyId = "journey_${origin}_${destination}_${requestId}",
                        )
                    }
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: NavigationEngineException) {
                _state.update { current ->
                    if (
                        requestId != activeRequestId ||
                        current.originId != origin ||
                        current.destinationId != destination
                    ) {
                        current
                    } else {
                        // Route-calculation exceptions are treated as route
                        // failures, not campus-data failures. The engine status
                        // is left unchanged so the user can choose another
                        // destination and calculate a new route.
                        current.copy(
                            route = null,
                            routeStatus = "ERROR",
                            currentStepIndex = 0,
                            isLoading = false,
                            errorMessage = error.message ?: "Không tìm được tuyến.",
                        )
                    }
                }
            } catch (error: Exception) {
                _state.update { current ->
                    if (
                        requestId != activeRequestId ||
                        current.originId != origin ||
                        current.destinationId != destination
                    ) {
                        current
                    } else {
                        current.copy(
                            route = null,
                            routeStatus = "ERROR",
                            currentStepIndex = 0,
                            isLoading = false,
                            errorMessage = "Lỗi không xác định khi tìm tuyến.",
                        )
                    }
                }
            }
        }
    }

    /**
     * Cancels any in-flight route calculation without discarding the selected
     * origin or destination, preventing late route responses after Back navigation.
     */
    fun cancelPendingRouteCalculation() {
        activeRequestId = ++nextRequestId
        calculationJob?.cancel()
        _state.update { current ->
            if (!current.isLoading) current else current.copy(isLoading = false)
        }
    }

    /**
     * Read-only gate for entering step guidance. Navigation code must consult
     * this immediately before transitioning so a loading, failed, empty, or
     * stale route can never launch guidance. Repeated calls are side-effect
     * free and never start another route calculation.
     */
    fun canEnterGuidance(): Boolean = _state.value.canStartGuidance

    fun nextStep() {
        _state.update { current ->
            if (current.guidancePaused) return@update current
            val steps = current.route?.steps ?: return@update current
            if (steps.isEmpty()) return@update current
            val next = (current.currentStepIndex + 1).coerceAtMost(steps.lastIndex)
            current.copy(
                currentStepIndex = next,
                progressStepIndex = maxOf(next, current.progressStepIndex),
                blockage = null,
            )
        }
    }

    fun reportBlockedSegment() {
        val snapshot = _state.value
        if (!snapshot.canStartGuidance || snapshot.isLoading) return
        val path = snapshot.route ?: return
        val index = snapshot.activeEdgeIndex ?: return
        val join = path.nodeIds.getOrNull(index) ?: return
        val reported = path.edgeIds[index]
        if (reported in snapshot.blockedEdgeIds) return
        val blocked = snapshot.blockedEdgeIds + reported
        val id = ++nextRequestId
        activeRequestId = id
        calculationJob?.cancel()
        val report = BlockageReport(
            BlockagePhase.SEARCHING, snapshot.nodeNames[join] ?: snapshot.pois.find { it.id == join }?.nameVi ?: join,
            reported, path, snapshot.progressStepIndex, id,
        )
        _state.update { it.copy(blockage = report, blockedEdgeIds = blocked) }
        calculationJob = scope.launch {
            try {
                val result = engine.reroute(join, path.destinationId, path.edgeIds.take(index), blocked)
                if (id != activeRequestId) return@launch
                if (!result.ok) {
                    val phase = if (result.status == "NO_ROUTE") BlockagePhase.NO_ROUTE else BlockagePhase.ERROR
                    _state.update { it.copy(blockage = report.copy(phase = phase)) }
                    return@launch
                }
                val start = result.steps.edgeStarts().getOrNull(index)
                check(result.originId == path.originId && result.destinationId == path.destinationId &&
                    start != null && result.nodeIds.take(index + 1) == path.nodeIds.take(index + 1) &&
                    result.edgeIds.take(index) == path.edgeIds.take(index) &&
                    result.edgeIds.drop(index).none { it in blocked })
                val physicalStep = path.steps[snapshot.progressStepIndex]
                val phase = if (physicalStep.isOrientationAnchor || physicalStep.action == "confirm_direction") {
                    BlockagePhase.GUIDING
                } else {
                    BlockagePhase.CONFIRM_LOCATION
                }
                _state.update { it.copy(
                    route = result, currentStepIndex = start, progressStepIndex = start,
                    blockage = report.copy(phase = phase),
                ) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                if (id == activeRequestId) _state.update { it.copy(blockage = report.copy(phase = BlockagePhase.ERROR)) }
            }
        }
    }

    fun confirmJoinLocation() {
        _state.update { state ->
            val report = state.blockage
            if (report?.phase == BlockagePhase.CONFIRM_LOCATION) {
                state.copy(blockage = report.copy(phase = BlockagePhase.GUIDING, locationConfirmed = true))
            } else state
        }
    }

    fun undoBlockage() {
        val report = _state.value.blockage ?: return
        activeRequestId = ++nextRequestId
        calculationJob?.cancel()
        _state.update { it.copy(
            route = report.previousRoute, progressStepIndex = report.previousProgress,
            currentStepIndex = report.previousProgress, blockage = null,
            blockedEdgeIds = it.blockedEdgeIds - report.reportedEdgeId,
        ) }
    }

    fun previousStep() {
        _state.update { current ->
            if (current.guidancePaused) return@update current
            current.copy(currentStepIndex = (current.currentStepIndex - 1).coerceAtLeast(0), blockage = null)
        }
    }

    /**
     * Full journey reset. Clears both endpoints as well as all route-derived
     * state so a subsequent journey cannot inherit the previous origin,
     * destination, route, or journey identity.
     */
    fun resetRoute() {
        activeRequestId = ++nextRequestId
        calculationJob?.cancel()
        activeAvailabilityRequestId = ++nextAvailabilityRequestId
        reachabilityJob?.cancel()
        _state.update {
            it.copy(
                originId = null,
                destinationId = null,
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

    /**
     * Clears the destination and all route-derived state so the user can choose
     * the route again from the destination selection flow. The origin remains
     * selected, and any in-flight calculation is invalidated so it cannot
     * repopulate an outdated route or journey ID after the reset.
     */
    fun restartRouteSelection() {
        activeRequestId = ++nextRequestId
        calculationJob?.cancel()
        _state.update {
            it.copy(
                destinationId = null,
                route = null,
                routeStatus = null,
                currentStepIndex = 0,
                progressStepIndex = 0,
                blockage = null,
                blockedEdgeIds = emptySet(),
                errorMessage = null,
                isLoading = false,
                journeyId = null,
            )
        }
        val currentState = _state.value
        val currentOrigin = currentState.originId
        if (
            currentOrigin != null &&
            (
                currentState.destinationAvailability.isEmpty() ||
                    currentState.destinationAvailabilityOriginId != currentOrigin
                )
        ) {
            refreshDestinationAvailability(currentOrigin)
        }
    }

    private fun refreshDestinationAvailability(originId: String) {
        val snapshot = _state.value
        if (snapshot.engineStatus != EngineStatus.READY || snapshot.pois.isEmpty() || originId.isBlank()) {
            return
        }
        val destinationIds = snapshot.pois
            .asSequence()
            .map { it.id }
            .filter { it != originId }
            .toList()
        if (destinationIds.isEmpty()) {
            return
        }

        val requestId = ++nextAvailabilityRequestId
        activeAvailabilityRequestId = requestId
        reachabilityJob?.cancel()
        _state.update { current ->
            if (current.originId == originId) {
                current.copy(isLoadingDestinationAvailability = true)
            } else {
                current
            }
        }
        reachabilityJob = scope.launch {
            try {
                val availability = engine.probeReachableDestinations(originId, destinationIds)
                _state.update { current ->
                    if (requestId != activeAvailabilityRequestId || current.originId != originId) {
                        current
                    } else {
                        current.copy(
                            destinationAvailability = availability,
                            destinationAvailabilityOriginId = originId,
                            isLoadingDestinationAvailability = false,
                        )
                    }
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                // Non-fatal reachability metadata failure: leave availability empty so
                // route lookup still runs normally when a destination is confirmed.
                _state.update { current ->
                    if (requestId != activeAvailabilityRequestId || current.originId != originId) {
                        current
                    } else {
                        current.copy(isLoadingDestinationAvailability = false)
                    }
                }
            }
        }
    }

    companion object {
        fun factory(engine: NavigationEngine): ViewModelProvider.Factory = viewModelFactory {
            initializer { JourneyViewModel(engine) }
        }
    }
}

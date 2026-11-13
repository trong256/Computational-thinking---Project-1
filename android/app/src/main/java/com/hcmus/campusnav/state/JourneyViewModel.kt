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
    private var nextRequestId: Long = 0L
    private var activeRequestId: Long = 0L

    init {
        loadCampus()
    }

    fun setMode(mode: JourneyMode) {
        _state.update { it.copy(mode = mode) }
    }

    fun loadCampus() {
        if (_state.value.isLoading) return

        scope.launch {
            _state.update {
                it.copy(
                    isLoading = true,
                    engineStatus = EngineStatus.STARTING,
                    route = null,
                    currentStepIndex = 0,
                    errorMessage = null,
                )
            }
            try {
                val campus = engine.loadCampus()
                _state.update {
                    it.copy(
                        engineStatus = EngineStatus.READY,
                        dataLabel = campus.dataLabel,
                        provenance = campus.provenance,
                        costPolicy = campus.costPolicy,
                        pois = campus.pois,
                        isLoading = false,
                        errorMessage = null,
                    )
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
                    )
                }
            } catch (error: Exception) {
                _state.update {
                    it.copy(
                        engineStatus = EngineStatus.ERROR,
                        isLoading = false,
                        errorMessage = "Lỗi không xác định khi tải dữ liệu.",
                    )
                }
            }
        }
    }

    fun selectOrigin(id: String) {
        if (_state.value.originId != id) {
            activeRequestId = ++nextRequestId
            calculationJob?.cancel()
        }
        _state.update {
            if (it.originId == id) it else it.copy(
                originId = id,
                route = null,
                currentStepIndex = 0,
                errorMessage = null,
                isLoading = false,
                journeyId = null,
            )
        }
    }

    fun selectDestination(id: String) {
        if (_state.value.destinationId != id) {
            activeRequestId = ++nextRequestId
            calculationJob?.cancel()
        }
        _state.update {
            if (it.destinationId == id) it else it.copy(
                destinationId = id,
                route = null,
                currentStepIndex = 0,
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
        _state.update { it.withSwappedEndpoints() }
    }

    fun findRoute() {
        val snapshot = _state.value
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
        calculationJob = scope.launch {
            _state.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val route = engine.findRoute(origin, destination)
                _state.update { current ->
                    if (requestId != activeRequestId) {
                        current
                    } else if (!route.ok) {
                        current.copy(
                            route = null,
                            currentStepIndex = 0,
                            isLoading = false,
                            errorMessage = route.messageVi.ifBlank { "Không tìm được tuyến phù hợp." },
                            journeyId = null,
                        )
                    } else {
                        current.copy(
                            route = route,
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
                    if (requestId != activeRequestId) {
                        current
                    } else {
                        current.copy(
                            engineStatus = if (error is EngineDataException) {
                                EngineStatus.ERROR
                            } else {
                                EngineStatus.UNAVAILABLE
                            },
                            route = null,
                            currentStepIndex = 0,
                            isLoading = false,
                            errorMessage = error.message ?: "Không tìm được tuyến.",
                        )
                    }
                }
            } catch (error: Exception) {
                _state.update { current ->
                    if (requestId != activeRequestId) {
                        current
                    } else {
                        current.copy(
                            engineStatus = EngineStatus.ERROR,
                            route = null,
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
     * Read-only gate for entering step guidance. Navigation code must consult
     * this immediately before transitioning so a loading, failed, empty, or
     * stale route can never launch guidance. Repeated calls are side-effect
     * free and never start another route calculation.
     */
    fun canEnterGuidance(): Boolean = _state.value.canStartGuidance

    fun nextStep() {
        _state.update { current ->
            val steps = current.route?.steps ?: return@update current
            if (steps.isEmpty()) return@update current
            current.copy(currentStepIndex = (current.currentStepIndex + 1).coerceAtMost(steps.lastIndex))
        }
    }

    fun previousStep() {
        _state.update { current ->
            current.copy(currentStepIndex = (current.currentStepIndex - 1).coerceAtLeast(0))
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
        _state.update {
            it.copy(
                originId = null,
                destinationId = null,
                route = null,
                currentStepIndex = 0,
                errorMessage = null,
                isLoading = false,
                journeyId = null,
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
                currentStepIndex = 0,
                errorMessage = null,
                isLoading = false,
                journeyId = null,
            )
        }
    }

    companion object {
        fun factory(engine: NavigationEngine): ViewModelProvider.Factory = viewModelFactory {
            initializer { JourneyViewModel(engine) }
        }
    }
}

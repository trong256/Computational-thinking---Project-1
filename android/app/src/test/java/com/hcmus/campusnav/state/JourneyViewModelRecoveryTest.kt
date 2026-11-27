package com.hcmus.campusnav.state

import com.hcmus.campusnav.navigation.CampusSnapshot
import com.hcmus.campusnav.navigation.EngineDataException
import com.hcmus.campusnav.navigation.EngineUnavailableException
import com.hcmus.campusnav.navigation.NavigationEngine
import com.hcmus.campusnav.navigation.PoiSummary
import com.hcmus.campusnav.navigation.RouteResultDto
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Focused recovery tests for VN-02: campus-data loading failure/retry and
 * route-calculation exception recovery.
 */
class JourneyViewModelRecoveryTest {

    private lateinit var testScope: CoroutineScope
    private lateinit var samplePois: List<PoiSummary>

    @Before
    fun setup() {
        samplePois = listOf(
            PoiSummary("N01", "Cổng", emptyList(), "Khu A", true, null),
            PoiSummary("N02", "Sảnh", emptyList(), "Khu A", true, null),
            PoiSummary("N03", "Phòng A1", emptyList(), "Khu A", true, null),
        )
        testScope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
    }

    private fun createViewModel(engine: NavigationEngine): JourneyViewModel {
        return JourneyViewModel(engine, testScope)
    }

    class FailingThenRecoveringEngine(
        private val failCountBeforeSuccess: Int,
        private val pois: List<PoiSummary>,
    ) : NavigationEngine {
        private var loadAttempts = 0
        private val routeRequests = mutableListOf<CompletableDeferred<RouteResultDto>>()

        override suspend fun loadCampus(): CampusSnapshot {
            loadAttempts++
            if (loadAttempts <= failCountBeforeSuccess) {
                throw EngineDataException("Campus load failed ($loadAttempts)")
            }
            return CampusSnapshot("v1", "surveyed", "standard", pois)
        }

        override suspend fun findRoute(
            originId: String,
            destinationId: String,
        ): RouteResultDto {
            val deferred = CompletableDeferred<RouteResultDto>()
            routeRequests.add(deferred)
            return deferred.await()
        }

        fun completeRoute(route: RouteResultDto) {
            routeRequests.last().complete(route)
        }
    }

    class RouteExceptionEngine(
        private val pois: List<PoiSummary>,
    ) : NavigationEngine {
        override suspend fun loadCampus(): CampusSnapshot {
            return CampusSnapshot("v1", "surveyed", "standard", pois)
        }

        override suspend fun findRoute(
            originId: String,
            destinationId: String,
        ): RouteResultDto {
            throw EngineDataException("Route calculation exception")
        }
    }

    class UnavailableEngine : NavigationEngine {
        override suspend fun loadCampus(): CampusSnapshot {
            throw EngineUnavailableException("Python not available")
        }

        override suspend fun findRoute(
            originId: String,
            destinationId: String,
        ): RouteResultDto {
            throw EngineUnavailableException("Python not available")
        }
    }

    @Test
    fun `initial campus load failure surfaces error and retry succeeds`() {
        val engine = FailingThenRecoveringEngine(failCountBeforeSuccess = 1, pois = samplePois)
        val vm = createViewModel(engine)

        // ViewModel init triggers loadCampus(); it fails.
        assertEquals(EngineStatus.ERROR, vm.state.value.engineStatus)
        assertTrue(vm.state.value.pois.isEmpty())
        assertFalse(vm.state.value.isLoading)

        // User-initiated retry succeeds.
        vm.loadCampus()
        assertEquals(EngineStatus.READY, vm.state.value.engineStatus)
        assertEquals(samplePois, vm.state.value.pois)
        assertEquals("surveyed", vm.state.value.provenance)
    }

    @Test
    fun `route exception with usable POIs keeps engine ready and allows new destination`() {
        val engine = RouteExceptionEngine(pois = samplePois)
        val vm = createViewModel(engine)

        assertEquals(EngineStatus.READY, vm.state.value.engineStatus)
        assertEquals(samplePois, vm.state.value.pois)

        vm.selectOrigin("N01")
        vm.selectDestination("N02")
        vm.findRoute()

        assertFalse(vm.state.value.isLoading)
        assertEquals(EngineStatus.READY, vm.state.value.engineStatus)
        assertEquals("Route calculation exception", vm.state.value.errorMessage)
        assertEquals(RouteReadiness.FAILED, vm.state.value.routeReadiness)

        // User chooses a different destination; route calculation can run again
        // because engine readiness was not poisoned.
        vm.restartRouteSelection()
        assertEquals(EngineStatus.READY, vm.state.value.engineStatus)
        assertNull(vm.state.value.route)
        assertEquals(RouteReadiness.IDLE, vm.state.value.routeReadiness)
    }

    @Test
    fun `persistent campus unavailability keeps retry available and does not fabricate POIs`() {
        val engine = UnavailableEngine()
        val vm = createViewModel(engine)

        assertEquals(EngineStatus.UNAVAILABLE, vm.state.value.engineStatus)
        assertTrue(vm.state.value.pois.isEmpty())
        assertFalse(vm.state.value.isLoading)

        vm.loadCampus()
        assertEquals(EngineStatus.UNAVAILABLE, vm.state.value.engineStatus)
        assertTrue(vm.state.value.pois.isEmpty())
        assertFalse(vm.state.value.isLoading)
    }
}

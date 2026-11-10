package com.hcmus.campusnav.state

import com.hcmus.campusnav.navigation.CampusSnapshot
import com.hcmus.campusnav.navigation.EngineDataException
import com.hcmus.campusnav.navigation.NavigationEngine
import com.hcmus.campusnav.navigation.PoiSummary
import com.hcmus.campusnav.navigation.RouteResultDto
import com.hcmus.campusnav.navigation.RouteStepDto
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
 * Concurrency and race-condition regression tests for JourneyViewModel.
 *
 * Uses a ControllableFakeNavigationEngine with CompletableDeferred to control
 * asynchronous completion order deterministically without arbitrary delays or sleeps.
 */
class JourneyViewModelConcurrencyTest {

    private lateinit var fakeEngine: ControllableFakeNavigationEngine
    private lateinit var testScope: CoroutineScope
    private lateinit var samplePois: List<PoiSummary>

    class ControllableFakeNavigationEngine : NavigationEngine {
        var campusSnapshot = CampusSnapshot("v1", "synthetic", "standard", emptyList())
        val routeRequests = mutableListOf<PendingRouteRequest>()

        data class PendingRouteRequest(
            val originId: String,
            val destinationId: String,
            val deferred: CompletableDeferred<RouteResultDto> = CompletableDeferred(),
        )

        override suspend fun loadCampus(): CampusSnapshot {
            return campusSnapshot
        }

        override suspend fun findRoute(originId: String, destinationId: String): RouteResultDto {
            val request = PendingRouteRequest(originId, destinationId)
            routeRequests.add(request)
            return request.deferred.await()
        }
    }

    @Before
    fun setup() {
        samplePois = listOf(
            PoiSummary("N01", "Cổng", emptyList(), "Khu A", true, null),
            PoiSummary("N02", "Sảnh", emptyList(), "Khu A", true, null),
            PoiSummary("N03", "Phòng A1", emptyList(), "Khu A", true, null),
        )
        fakeEngine = ControllableFakeNavigationEngine()
        fakeEngine.campusSnapshot = CampusSnapshot("v1", "synthetic", "standard", samplePois)
        testScope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
    }

    private fun createViewModel(): JourneyViewModel {
        val vm = JourneyViewModel(fakeEngine, testScope)
        vm.selectOrigin("N01")
        vm.selectDestination("N02")
        return vm
    }

    private fun sampleRoute(originId: String, destinationId: String, tag: String): RouteResultDto {
        val step = RouteStepDto(
            stepNumber = 1,
            instructionVi = "Đến nơi $tag",
            action = "arrival",
            distanceM = 10.0,
            edgeId = "E01",
            fromId = originId,
            toId = destinationId,
            landmarkTexts = emptyList(),
            isOrientationAnchor = false,
            isArrivalCue = true,
            provisionalSemantics = emptyList(),
        )
        return RouteResultDto(
            status = "OK",
            ok = true,
            originId = originId,
            destinationId = destinationId,
            messageVi = "Tuyến $tag",
            nodeIds = listOf(originId, destinationId),
            edgeIds = listOf("E01"),
            totalDistanceM = 10.0,
            totalCost = 10.0,
            costPolicy = "standard",
            steps = listOf(step),
            provisional = emptyList(),
            dataProvenance = "synthetic",
        )
    }

    // --- Task B Required Scenarios ---

    @Test
    fun `test1 new request supersedes old request`() {
        val vm = createViewModel()

        // Start request A
        vm.findRoute()
        assertEquals(1, fakeEngine.routeRequests.size)

        // Start request B (supersedes A)
        vm.findRoute()
        assertEquals(2, fakeEngine.routeRequests.size)

        val routeA = sampleRoute("N01", "N02", "A")
        val routeB = sampleRoute("N01", "N02", "B")

        // Complete B first
        fakeEngine.routeRequests[1].deferred.complete(routeB)
        assertEquals("Tuyến B", vm.state.value.route?.messageVi)
        assertFalse(vm.state.value.isLoading)

        // Complete A afterward
        fakeEngine.routeRequests[0].deferred.complete(routeA)
        // Stale result A must not overwrite newer result B
        assertEquals("Tuyến B", vm.state.value.route?.messageVi)
    }

    @Test
    fun `test2 same endpoints different requests distinguished by request identity`() {
        val vm = createViewModel()

        // Both requests target N01 -> N02
        vm.findRoute() // Request A (reqId = 1)
        vm.findRoute() // Request B (reqId = 2)

        val routeA = sampleRoute("N01", "N02", "First")
        val routeB = sampleRoute("N01", "N02", "Second")

        // B completes first
        fakeEngine.routeRequests[1].deferred.complete(routeB)
        assertEquals("Tuyến Second", vm.state.value.route?.messageVi)

        // A completes later
        fakeEngine.routeRequests[0].deferred.complete(routeA)
        // A cannot overwrite B even though origin and destination match
        assertEquals("Tuyến Second", vm.state.value.route?.messageVi)
    }

    @Test
    fun `test3 stale error isolation`() {
        val vm = createViewModel()

        vm.findRoute() // Request A
        vm.findRoute() // Request B

        val routeB = sampleRoute("N01", "N02", "B")

        // B completes successfully
        fakeEngine.routeRequests[1].deferred.complete(routeB)
        assertEquals("Tuyến B", vm.state.value.route?.messageVi)
        assertNull(vm.state.value.errorMessage)

        // A fails afterward
        fakeEngine.routeRequests[0].deferred.completeExceptionally(EngineDataException("Stale network timeout"))

        // Stale error must not replace active route or set error message
        assertEquals("Tuyến B", vm.state.value.route?.messageVi)
        assertNull(vm.state.value.errorMessage)
    }

    @Test
    fun `test4 loading state isolation`() {
        val vm = createViewModel()

        vm.findRoute() // Request A
        assertTrue(vm.state.value.isLoading)

        vm.findRoute() // Request B
        assertTrue(vm.state.value.isLoading)

        val routeA = sampleRoute("N01", "N02", "A")
        val routeB = sampleRoute("N01", "N02", "B")

        // Complete A while B is active
        fakeEngine.routeRequests[0].deferred.complete(routeA)
        // A is stale, so it must not set isLoading = false for active request B
        assertTrue(vm.state.value.isLoading)

        // Complete active request B
        fakeEngine.routeRequests[1].deferred.complete(routeB)
        // Active request completion clears loading
        assertFalse(vm.state.value.isLoading)
        assertEquals("Tuyến B", vm.state.value.route?.messageVi)
    }

    @Test
    fun `test5 active request exception clears loading and applies error`() {
        val vm = createViewModel()

        vm.findRoute()
        assertTrue(vm.state.value.isLoading)

        // Active request fails with engine exception
        fakeEngine.routeRequests[0].deferred.completeExceptionally(EngineDataException("Graph corrupted"))

        assertFalse(vm.state.value.isLoading)
        assertEquals(EngineStatus.ERROR, vm.state.value.engineStatus)
        assertEquals("Graph corrupted", vm.state.value.errorMessage)
        assertNull(vm.state.value.route)
    }

    @Test
    fun `test6 endpoint change invalidation`() {
        val vm = createViewModel()

        vm.findRoute()
        assertTrue(vm.state.value.isLoading)

        // User changes origin to N03 while calculation is in progress
        vm.selectOrigin("N03")
        assertFalse(vm.state.value.isLoading)
        assertEquals("N03", vm.state.value.originId)

        // Old request A completes
        val routeA = sampleRoute("N01", "N02", "A")
        fakeEngine.routeRequests[0].deferred.complete(routeA)

        // Result must be discarded, route remains null, loading remains false
        assertNull(vm.state.value.route)
        assertFalse(vm.state.value.isLoading)
    }

    @Test
    fun `test7 swap invalidation`() {
        val vm = createViewModel()

        vm.findRoute()
        assertTrue(vm.state.value.isLoading)

        // User swaps endpoints while calculation is in progress
        vm.swapEndpoints()
        assertEquals("N02", vm.state.value.originId)
        assertEquals("N01", vm.state.value.destinationId)
        assertFalse(vm.state.value.isLoading)

        // Old request completes
        val routeA = sampleRoute("N01", "N02", "A")
        fakeEngine.routeRequests[0].deferred.complete(routeA)

        // Swapped state must not receive old route
        assertNull(vm.state.value.route)
        assertFalse(vm.state.value.isLoading)
    }

    @Test
    fun `test8 reset invalidation`() {
        val vm = createViewModel()

        vm.findRoute()
        assertTrue(vm.state.value.isLoading)

        // User resets route while calculation is in progress
        vm.resetRoute()
        assertNull(vm.state.value.route)
        assertFalse(vm.state.value.isLoading)

        // Old request completes
        val routeA = sampleRoute("N01", "N02", "A")
        fakeEngine.routeRequests[0].deferred.complete(routeA)

        // State remains reset
        assertNull(vm.state.value.route)
        assertFalse(vm.state.value.isLoading)
    }
}

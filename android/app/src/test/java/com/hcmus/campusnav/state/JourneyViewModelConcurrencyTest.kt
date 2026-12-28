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
    fun `test5 active request exception clears loading and applies route error without poisoning engine readiness`() {
        val vm = createViewModel()

        vm.findRoute()
        assertTrue(vm.state.value.isLoading)

        // Active request fails with engine exception
        fakeEngine.routeRequests[0].deferred.completeExceptionally(EngineDataException("Graph corrupted"))

        assertFalse(vm.state.value.isLoading)
        assertEquals(EngineStatus.READY, vm.state.value.engineStatus)
        assertEquals("Graph corrupted", vm.state.value.errorMessage)
        assertNull(vm.state.value.route)
        assertEquals(RouteReadiness.FAILED, vm.state.value.routeReadiness)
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

        // User performs a full journey reset while calculation is in progress
        vm.resetRoute()
        assertNull(vm.state.value.originId)
        assertNull(vm.state.value.destinationId)
        assertNull(vm.state.value.route)
        assertFalse(vm.state.value.isLoading)
        assertEquals(RouteReadiness.IDLE, vm.state.value.routeReadiness)

        // Old request completes
        val routeA = sampleRoute("N01", "N02", "A")
        fakeEngine.routeRequests[0].deferred.complete(routeA)

        // State remains reset
        assertNull(vm.state.value.originId)
        assertNull(vm.state.value.destinationId)
        assertNull(vm.state.value.route)
        assertFalse(vm.state.value.isLoading)
    }

    @Test
    fun `test9 restart route selection clears destination and all route state`() {
        val vm = createViewModel()
        vm.findRoute()
        fakeEngine.routeRequests[0].deferred.complete(sampleRoute("N01", "N02", "A"))

        assertTrue(vm.state.value.route != null)
        assertTrue(vm.state.value.journeyId != null)
        assertEquals("N02", vm.state.value.destinationId)

        vm.restartRouteSelection()

        assertEquals("N01", vm.state.value.originId)
        assertNull(vm.state.value.destinationId)
        assertNull(vm.state.value.route)
        assertNull(vm.state.value.journeyId)
        assertFalse(vm.state.value.isLoading)
        assertEquals(0, vm.state.value.currentStepIndex)
        assertNull(vm.state.value.errorMessage)
    }

    @Test
    fun `test10 restart route selection invalidates an in-flight calculation`() {
        val vm = createViewModel()
        vm.findRoute()
        assertTrue(vm.state.value.isLoading)

        vm.restartRouteSelection()
        assertFalse(vm.state.value.isLoading)

        // The stale request completes after the user chose to reset.
        fakeEngine.routeRequests[0].deferred.complete(sampleRoute("N01", "N02", "stale"))

        assertNull(vm.state.value.route)
        assertNull(vm.state.value.journeyId)
        assertNull(vm.state.value.destinationId)
        assertFalse(vm.state.value.isLoading)
    }

    @Test
    fun `test11 full reset clears both endpoints and a completed journey identity`() {
        val vm = createViewModel()
        vm.findRoute()
        fakeEngine.routeRequests[0].deferred.complete(sampleRoute("N01", "N02", "A"))

        assertTrue(vm.state.value.journeyId != null)
        assertEquals(RouteReadiness.READY, vm.state.value.routeReadiness)

        vm.resetRoute()

        assertNull(vm.state.value.originId)
        assertNull(vm.state.value.destinationId)
        assertNull(vm.state.value.route)
        assertNull(vm.state.value.journeyId)
        assertEquals(RouteReadiness.IDLE, vm.state.value.routeReadiness)
        assertFalse(vm.canEnterGuidance())
    }

    @Test
    fun `test12 new journey from previous destination cannot route to old destination`() {
        val vm = createViewModel()
        vm.findRoute()
        fakeEngine.routeRequests[0].deferred.complete(sampleRoute("N01", "N02", "A"))
        vm.resetRoute()

        // The previous journey's destination becomes the new origin.
        vm.selectOrigin("N02")

        assertEquals("N02", vm.state.value.originId)
        assertNull(vm.state.value.destinationId)
        assertFalse(vm.state.value.canStartRouteCalculation)
        assertFalse(vm.state.value.shouldCalculateRoute)
        assertFalse(vm.state.value.canStartGuidance)
        assertEquals(1, fakeEngine.routeRequests.size)
    }

    @Test
    fun `test13 selecting a new origin after route reselection does not keep the old destination`() {
        val vm = createViewModel()
        vm.restartRouteSelection()

        assertEquals("N01", vm.state.value.originId)
        assertNull(vm.state.value.destinationId)

        vm.selectOrigin("N03")

        assertEquals("N03", vm.state.value.originId)
        assertNull(vm.state.value.destinationId)
        assertFalse(vm.state.value.canStartRouteCalculation)
        assertFalse(vm.state.value.shouldCalculateRoute)
        assertFalse(vm.state.value.canStartGuidance)
        assertTrue(fakeEngine.routeRequests.isEmpty())
    }

    @Test
    fun `test14 reselecting destination preserves origin and targets only the new destination`() {
        val vm = createViewModel()
        vm.restartRouteSelection()

        assertEquals("N01", vm.state.value.originId)
        assertNull(vm.state.value.destinationId)

        vm.selectDestination("N03")
        assertTrue(vm.state.value.canStartRouteCalculation)
        assertTrue(vm.state.value.shouldCalculateRoute)
        assertEquals("N01", vm.state.value.originId)
        assertEquals("N03", vm.state.value.destinationId)

        vm.findRoute()

        assertEquals(1, fakeEngine.routeRequests.size)
        assertEquals("N01", fakeEngine.routeRequests[0].originId)
        assertEquals("N03", fakeEngine.routeRequests[0].destinationId)
    }

    @Test
    fun `test15 changing destination while calculating discards the old route response`() {
        val vm = createViewModel()

        vm.findRoute()
        assertEquals(1, fakeEngine.routeRequests.size)
        assertTrue(vm.state.value.isLoading)

        vm.selectDestination("N03")
        assertEquals("N01", vm.state.value.originId)
        assertEquals("N03", vm.state.value.destinationId)
        assertNull(vm.state.value.route)
        assertFalse(vm.state.value.isLoading)

        vm.findRoute()
        assertEquals(2, fakeEngine.routeRequests.size)
        assertEquals("N02", fakeEngine.routeRequests[0].destinationId)
        assertEquals("N03", fakeEngine.routeRequests[1].destinationId)

        fakeEngine.routeRequests[1].deferred.complete(sampleRoute("N01", "N03", "new destination"))
        fakeEngine.routeRequests[0].deferred.complete(sampleRoute("N01", "N02", "stale destination"))

        assertEquals("N03", vm.state.value.route?.destinationId)
        assertEquals("Tuyến new destination", vm.state.value.route?.messageVi)
        assertFalse(vm.state.value.isLoading)
    }

    @Test
    fun `test16 rapid endpoint swaps invalidate an in-flight response and allow a fresh request`() {
        val vm = createViewModel()
        vm.findRoute()

        vm.swapEndpoints()
        vm.swapEndpoints()

        assertEquals("N01", vm.state.value.originId)
        assertEquals("N02", vm.state.value.destinationId)
        assertNull(vm.state.value.route)
        assertFalse(vm.state.value.isLoading)

        vm.findRoute()
        assertEquals(2, fakeEngine.routeRequests.size)
        fakeEngine.routeRequests[1].deferred.complete(sampleRoute("N01", "N02", "fresh"))
        fakeEngine.routeRequests[0].deferred.complete(sampleRoute("N01", "N02", "stale"))

        assertEquals("Tuyến fresh", vm.state.value.route?.messageVi)
        assertFalse(vm.state.value.isLoading)
    }

    @Test
    fun `test17 guidance is blocked while route calculation is delayed`() {
        val vm = createViewModel()
        vm.findRoute()

        assertTrue(vm.state.value.isLoading)
        assertEquals(RouteReadiness.LOADING, vm.state.value.routeReadiness)
        assertFalse(vm.state.value.canStartGuidance)
        assertFalse(vm.canEnterGuidance())
    }

    @Test
    fun `test18 successful route allows guidance and repeated activation is side-effect free`() {
        val vm = createViewModel()
        vm.findRoute()
        fakeEngine.routeRequests[0].deferred.complete(sampleRoute("N01", "N02", "A"))

        assertEquals(RouteReadiness.READY, vm.state.value.routeReadiness)
        assertTrue(vm.state.value.canStartGuidance)
        assertTrue(vm.canEnterGuidance())
        assertTrue(vm.canEnterGuidance())
        assertEquals(1, fakeEngine.routeRequests.size)
    }

    @Test
    fun `test19 failed route blocks guidance and exposes the engine message`() {
        val vm = createViewModel()
        vm.findRoute()
        fakeEngine.routeRequests[0].deferred.complete(
            sampleRoute("N01", "N02", "A").copy(
                status = "NO_ROUTE",
                ok = false,
                messageVi = "Không có tuyến phù hợp.",
                steps = emptyList(),
            ),
        )

        assertEquals(RouteReadiness.FAILED, vm.state.value.routeReadiness)
        assertFalse(vm.state.value.canStartGuidance)
        assertFalse(vm.canEnterGuidance())
        assertNull(vm.state.value.route)
        assertEquals("Không có tuyến phù hợp.", vm.state.value.errorMessage)
    }

    @Test
    fun `test20 empty route cannot produce guidance`() {
        val vm = createViewModel()
        vm.findRoute()
        fakeEngine.routeRequests[0].deferred.complete(
            sampleRoute("N01", "N02", "A").copy(steps = emptyList()),
        )

        assertEquals(RouteReadiness.EMPTY, vm.state.value.routeReadiness)
        assertFalse(vm.state.value.canStartGuidance)
        assertFalse(vm.canEnterGuidance())
        assertEquals(0, vm.state.value.totalSteps)
    }

    @Test
    fun `test21 route with blank step instruction is invalid and cannot produce guidance`() {
        val vm = createViewModel()
        vm.findRoute()
        val route = sampleRoute("N01", "N02", "A")
        fakeEngine.routeRequests[0].deferred.complete(
            route.copy(
                steps = listOf(route.steps.first().copy(instructionVi = "   ")),
            ),
        )

        assertEquals(RouteReadiness.INVALID, vm.state.value.routeReadiness)
        assertFalse(vm.state.value.canStartGuidance)
        assertFalse(vm.canEnterGuidance())
    }
}

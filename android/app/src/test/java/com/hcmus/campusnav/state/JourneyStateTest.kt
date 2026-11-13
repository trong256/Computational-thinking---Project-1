package com.hcmus.campusnav.state

import com.hcmus.campusnav.navigation.PoiSummary
import com.hcmus.campusnav.navigation.RouteResultDto
import com.hcmus.campusnav.navigation.RouteStepDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class JourneyStateTest {

    @Test
    fun `different endpoints are routable when engine is ready`() {
        val state = JourneyState(
            engineStatus = EngineStatus.READY,
            originId = "N001",
            destinationId = "N002",
        )

        assertTrue(state.canFindRoute)
    }

    @Test
    fun `same endpoint is not routable`() {
        val state = JourneyState(
            engineStatus = EngineStatus.READY,
            originId = "N001",
            destinationId = "N001",
        )

        assertFalse(state.canFindRoute)
    }

    @Test
    fun `loading blocks route requests`() {
        val state = JourneyState(
            engineStatus = EngineStatus.READY,
            originId = "N001",
            destinationId = "N002",
            isLoading = true,
        )

        assertFalse(state.canFindRoute)
    }

    @Test
    fun `unavailable engine blocks route requests`() {
        val state = JourneyState(
            engineStatus = EngineStatus.UNAVAILABLE,
            originId = "N001",
            destinationId = "N002",
        )

        assertFalse(state.canFindRoute)
    }

    // --- Atomic Swap Unit Tests ---

    @Test
    fun `swapping endpoints exchanges origin and destination`() {
        val initial = JourneyState(
            originId = "N001",
            destinationId = "N002",
            engineStatus = EngineStatus.READY,
        )

        val swapped = initial.withSwappedEndpoints()

        assertEquals("N002", swapped.originId)
        assertEquals("N001", swapped.destinationId)
    }

    @Test
    fun `swapping endpoints clears route, step index, and error`() {
        val mockRoute = RouteResultDto(
            status = "SUCCESS",
            ok = true,
            originId = "N001",
            destinationId = "N002",
            messageVi = "Route found",
            nodeIds = listOf("N001", "N002"),
            edgeIds = listOf("E01"),
            totalDistanceM = 25.0,
            totalCost = 25.0,
            costPolicy = "standard",
            steps = emptyList(),
            provisional = emptyList(),
            dataProvenance = "test",
        )
        val initial = JourneyState(
            originId = "N001",
            destinationId = "N002",
            route = mockRoute,
            currentStepIndex = 3,
            errorMessage = "Previous transient error",
            engineStatus = EngineStatus.READY,
        )

        val swapped = initial.withSwappedEndpoints()

        assertNull(swapped.route)
        assertEquals(0, swapped.currentStepIndex)
        assertNull(swapped.errorMessage)
        assertEquals("N002", swapped.originId)
        assertEquals("N001", swapped.destinationId)
    }

    @Test
    fun `swapping endpoints preserves all unrelated fields`() {
        val pois = listOf(
            PoiSummary(
                id = "N001",
                nameVi = "Cổng",
                aliases = emptyList(),
                zone = "Khu A",
                isPoi = true,
                arrivalCue = null,
            ),
        )
        val initial = JourneyState(
            mode = JourneyMode.DEMO,
            engineStatus = EngineStatus.READY,
            dataLabel = "v1.0",
            provenance = "synthetic",
            costPolicy = "shortest",
            pois = pois,
            originId = "N001",
            destinationId = "N002",
            isLoading = false,
        )

        val swapped = initial.withSwappedEndpoints()

        assertEquals(JourneyMode.DEMO, swapped.mode)
        assertEquals(EngineStatus.READY, swapped.engineStatus)
        assertEquals("v1.0", swapped.dataLabel)
        assertEquals("synthetic", swapped.provenance)
        assertEquals("shortest", swapped.costPolicy)
        assertEquals(pois, swapped.pois)
        assertEquals(false, swapped.isLoading)
    }

    @Test
    fun `swapping with null origin returns same state unchanged`() {
        val initial = JourneyState(
            originId = null,
            destinationId = "N002",
            engineStatus = EngineStatus.READY,
        )

        val swapped = initial.withSwappedEndpoints()

        assertSame(initial, swapped)
    }

    @Test
    fun `swapping with null destination returns same state unchanged`() {
        val initial = JourneyState(
            originId = "N001",
            destinationId = null,
            engineStatus = EngineStatus.READY,
        )

        val swapped = initial.withSwappedEndpoints()

        assertSame(initial, swapped)
    }

    @Test
    fun `swapping with identical endpoints returns same state unchanged`() {
        val initial = JourneyState(
            originId = "N001",
            destinationId = "N001",
            engineStatus = EngineStatus.READY,
        )

        val swapped = initial.withSwappedEndpoints()

        assertSame(initial, swapped)
    }

    @Test
    fun `swapping twice round-trips endpoints back to original`() {
        val initial = JourneyState(
            originId = "N001",
            destinationId = "N002",
            engineStatus = EngineStatus.READY,
        )

        val firstSwap = initial.withSwappedEndpoints()
        assertEquals("N002", firstSwap.originId)
        assertEquals("N001", firstSwap.destinationId)

        val secondSwap = firstSwap.withSwappedEndpoints()
        assertEquals("N001", secondSwap.originId)
        assertEquals("N002", secondSwap.destinationId)
    }

    // --- Phase 4 Journey Navigation & Completion Tests ---

    private fun sampleRouteWithSteps(count: Int, ok: Boolean = true): RouteResultDto {
        val steps = (1..count).map { stepNum ->
            RouteStepDto(
                stepNumber = stepNum,
                instructionVi = "Đi thẳng bước $stepNum",
                action = "straight",
                distanceM = 10.0,
                edgeId = "E$stepNum",
                fromId = "N$stepNum",
                toId = "N${stepNum + 1}",
                landmarkTexts = if (stepNum == count) listOf("Biển báo") else emptyList(),
                isOrientationAnchor = stepNum == 1,
                isArrivalCue = stepNum == count,
                provisionalSemantics = emptyList(),
            )
        }
        return RouteResultDto(
            status = if (ok) "OK" else "NO_ROUTE",
            ok = ok,
            originId = "N01",
            destinationId = "N02",
            messageVi = if (ok) "Tìm thấy tuyến" else "Không có tuyến",
            nodeIds = listOf("N01", "N02"),
            edgeIds = listOf("E01"),
            totalDistanceM = count * 10.0,
            totalCost = count * 10.0,
            costPolicy = "standard",
            steps = steps,
            provisional = emptyList(),
            dataProvenance = "synthetic",
        )
    }

    @Test
    fun `isJourneyCompleted is false when route is null`() {
        val state = JourneyState(route = null, currentStepIndex = 0)
        assertFalse(state.isJourneyCompleted)
        assertEquals(0, state.totalSteps)
    }

    @Test
    fun `isJourneyCompleted is false when route is not ok`() {
        val failedRoute = sampleRouteWithSteps(3, ok = false)
        val state = JourneyState(route = failedRoute, currentStepIndex = 2)
        assertFalse(state.isJourneyCompleted)
    }

    @Test
    fun `isJourneyCompleted is false when navigation is on intermediate step`() {
        val route = sampleRouteWithSteps(3)
        val state = JourneyState(route = route, currentStepIndex = 1)
        assertFalse(state.isJourneyCompleted)
        assertEquals(3, state.totalSteps)
    }

    @Test
    fun `isJourneyCompleted is true when navigation reaches final step`() {
        val route = sampleRouteWithSteps(3)
        val state = JourneyState(route = route, currentStepIndex = 2)
        assertTrue(state.isJourneyCompleted)
    }

    @Test
    fun `originPoi and destinationPoi resolve correctly from pois list`() {
        val samplePois = listOf(
            PoiSummary("N01", "Cổng", emptyList(), "Khu A", true, null),
            PoiSummary("N02", "Sảnh", emptyList(), "Khu A", true, null),
        )
        val state = JourneyState(
            originId = "N01",
            destinationId = "N02",
            pois = samplePois,
        )
        assertEquals("Cổng", state.originPoi?.nameVi)
        assertEquals("Sảnh", state.destinationPoi?.nameVi)
    }

    @Test
    fun `switching mode strictly preserves active route and navigation progress`() {
        val route = sampleRouteWithSteps(4)
        val initial = JourneyState(
            mode = JourneyMode.ACCESSIBILITY,
            originId = "N01",
            destinationId = "N02",
            route = route,
            currentStepIndex = 2,
        )

        val switched = initial.copy(mode = JourneyMode.DEMO)

        assertEquals(JourneyMode.DEMO, switched.mode)
        assertEquals(route, switched.route)
        assertEquals(2, switched.currentStepIndex)
        assertEquals("N01", switched.originId)
        assertEquals("N02", switched.destinationId)
    }

    // --- Phase 4.1 Invariant Hardening Tests ---

    @Test
    fun `one-step route without arrival cue is not marked completed at step 0`() {
        val nonArrivalStep = RouteStepDto(
            stepNumber = 1,
            instructionVi = "Đứng quay mặt về phía sảnh",
            action = "orientation",
            distanceM = 0.0,
            edgeId = null,
            fromId = "N01",
            toId = "N01",
            landmarkTexts = emptyList(),
            isOrientationAnchor = true,
            isArrivalCue = false, // Not an arrival
            provisionalSemantics = emptyList(),
        )
        val route = RouteResultDto(
            status = "OK",
            ok = true,
            originId = "N01",
            destinationId = "N02",
            messageVi = "Tuyến 1 bước",
            nodeIds = listOf("N01"),
            edgeIds = emptyList(),
            totalDistanceM = 0.0,
            totalCost = 0.0,
            costPolicy = "standard",
            steps = listOf(nonArrivalStep),
            provisional = emptyList(),
            dataProvenance = "synthetic",
        )
        val state = JourneyState(route = route, currentStepIndex = 0)
        assertFalse(state.isJourneyCompleted)
    }

    @Test
    fun `one-step route with arrival cue is marked completed at step 0`() {
        val arrivalStep = RouteStepDto(
            stepNumber = 1,
            instructionVi = "Đã đến phòng thí nghiệm",
            action = "arrival",
            distanceM = 0.0,
            edgeId = null,
            fromId = "N01",
            toId = "N01",
            landmarkTexts = emptyList(),
            isOrientationAnchor = false,
            isArrivalCue = true, // Explicit arrival cue
            provisionalSemantics = emptyList(),
        )
        val route = RouteResultDto(
            status = "OK",
            ok = true,
            originId = "N01",
            destinationId = "N02",
            messageVi = "Tuyến đến ngay",
            nodeIds = listOf("N01"),
            edgeIds = emptyList(),
            totalDistanceM = 0.0,
            totalCost = 0.0,
            costPolicy = "standard",
            steps = listOf(arrivalStep),
            provisional = emptyList(),
            dataProvenance = "synthetic",
        )
        val state = JourneyState(route = route, currentStepIndex = 0)
        assertTrue(state.isJourneyCompleted)
    }

    @Test
    fun `swapping endpoints clears loading state`() {
        val initial = JourneyState(
            originId = "N01",
            destinationId = "N02",
            isLoading = true,
            engineStatus = EngineStatus.READY,
        )

        val swapped = initial.withSwappedEndpoints()

        assertFalse(swapped.isLoading)
        assertEquals("N02", swapped.originId)
        assertEquals("N01", swapped.destinationId)
    }

    @Test
    fun `route step numbers are strictly sequential and unique`() {
        val route = sampleRouteWithSteps(5)
        val stepNumbers = route.steps.map { it.stepNumber }

        assertEquals(5, stepNumbers.size)
        assertEquals(listOf(1, 2, 3, 4, 5), stepNumbers)
        assertEquals(5, stepNumbers.distinct().size)
    }

    @Test
    fun `multi-step route ending in non-arrival step is not completed even at final index`() {
        val stepsWithoutArrivalCue = listOf(
            RouteStepDto(
                stepNumber = 1,
                instructionVi = "Đứng quay mặt về hướng cổng",
                action = "orientation",
                distanceM = 0.0,
                edgeId = null,
                fromId = "N01",
                toId = "N01",
                landmarkTexts = emptyList(),
                isOrientationAnchor = true,
                isArrivalCue = false,
                provisionalSemantics = emptyList(),
            ),
            RouteStepDto(
                stepNumber = 2,
                instructionVi = "Đi thẳng 20 mét qua hành lang",
                action = "straight",
                distanceM = 20.0,
                edgeId = "E01",
                fromId = "N01",
                toId = "N02",
                landmarkTexts = emptyList(),
                isOrientationAnchor = false,
                isArrivalCue = false,
                provisionalSemantics = emptyList(),
            ),
            RouteStepDto(
                stepNumber = 3,
                instructionVi = "Rẽ phải vào sảnh phụ",
                action = "turn_right",
                distanceM = 5.0,
                edgeId = "E02",
                fromId = "N02",
                toId = "N03",
                landmarkTexts = emptyList(),
                isOrientationAnchor = false,
                isArrivalCue = false, // Critical: final step is NOT an arrival cue!
                provisionalSemantics = emptyList(),
            ),
        )
        val route = RouteResultDto(
            status = "OK",
            ok = true,
            originId = "N01",
            destinationId = "N03",
            messageVi = "Tuyến không có điểm kết thúc là arrival cue",
            nodeIds = listOf("N01", "N02", "N03"),
            edgeIds = listOf("E01", "E02"),
            totalDistanceM = 25.0,
            totalCost = 25.0,
            costPolicy = "standard",
            steps = stepsWithoutArrivalCue,
            provisional = emptyList(),
            dataProvenance = "synthetic",
        )
        // User reaches the final step (index 2 of 3 steps)
        val state = JourneyState(route = route, currentStepIndex = 2)

        // Must NOT be marked completed because the step does not semantically represent arrival
        assertFalse(state.isJourneyCompleted)
    }

    @Test
    fun `empty route is never completed`() {
        val emptyRoute = RouteResultDto(
            status = "OK",
            ok = true,
            originId = "N01",
            destinationId = "N02",
            messageVi = "Tuyến rỗng",
            nodeIds = emptyList(),
            edgeIds = emptyList(),
            totalDistanceM = 0.0,
            totalCost = 0.0,
            costPolicy = "standard",
            steps = emptyList(),
            provisional = emptyList(),
            dataProvenance = "synthetic",
        )
        val state = JourneyState(route = emptyRoute, currentStepIndex = 0)
        assertFalse(state.isJourneyCompleted)
    }

    @Test
    fun `unsuccessful route is never completed even with steps`() {
        val arrivalStep = RouteStepDto(
            stepNumber = 1,
            instructionVi = "Đã đến nơi",
            action = "arrival",
            distanceM = 0.0,
            edgeId = null,
            fromId = "N01",
            toId = "N02",
            landmarkTexts = emptyList(),
            isOrientationAnchor = false,
            isArrivalCue = true,
            provisionalSemantics = emptyList(),
        )
        val failedRoute = RouteResultDto(
            status = "NO_ROUTE",
            ok = false,
            originId = "N01",
            destinationId = "N02",
            messageVi = "Không tìm thấy tuyến",
            nodeIds = listOf("N01", "N02"),
            edgeIds = emptyList(),
            totalDistanceM = 0.0,
            totalCost = 0.0,
            costPolicy = "standard",
            steps = listOf(arrivalStep),
            provisional = emptyList(),
            dataProvenance = "synthetic",
        )
        val state = JourneyState(route = failedRoute, currentStepIndex = 0)
        assertFalse(state.isJourneyCompleted)
    }

    @Test
    fun `completion strictly transitions from false to true only at the final arrival step`() {
        val route = sampleRouteWithSteps(3) // 3 steps: step 1 (orientation), step 2 (straight), step 3 (arrival cue)
        
        // At step 1 (index 0)
        val stateStep0 = JourneyState(route = route, currentStepIndex = 0)
        assertFalse(stateStep0.isJourneyCompleted)

        // At step 2 (index 1)
        val stateStep1 = JourneyState(route = route, currentStepIndex = 1)
        assertFalse(stateStep1.isJourneyCompleted)

        // At step 3 (index 2 - lastIndex, ending in arrival cue)
        val stateStep2 = JourneyState(route = route, currentStepIndex = 2)
        assertTrue(stateStep2.isJourneyCompleted)
    }

    // --- Route readiness / guidance gating tests ---

    @Test
    fun `route readiness is idle when no route and no error exist`() {
        val state = JourneyState(originId = "N01", destinationId = "N02")

        assertEquals(RouteReadiness.IDLE, state.routeReadiness)
        assertFalse(state.canStartGuidance)
    }

    @Test
    fun `route readiness is loading while calculation is pending`() {
        val state = JourneyState(
            originId = "N01",
            destinationId = "N02",
            isLoading = true,
        )

        assertEquals(RouteReadiness.LOADING, state.routeReadiness)
        assertFalse(state.canStartGuidance)
    }

    @Test
    fun `route readiness is failed when calculation produced an error`() {
        val state = JourneyState(
            originId = "N01",
            destinationId = "N02",
            errorMessage = "Không tìm thấy tuyến",
        )

        assertEquals(RouteReadiness.FAILED, state.routeReadiness)
        assertFalse(state.canStartGuidance)
    }

    @Test
    fun `route readiness is ready only for a successful non-empty route with matching endpoints`() {
        val route = sampleRouteWithSteps(2)
        val state = JourneyState(
            originId = "N01",
            destinationId = "N02",
            route = route,
        )

        assertTrue(state.hasUsableRoute)
        assertEquals(RouteReadiness.READY, state.routeReadiness)
        assertTrue(state.canStartGuidance)
    }

    @Test
    fun `empty route is blocked from guidance`() {
        val route = sampleRouteWithSteps(0)
        val state = JourneyState(
            originId = "N01",
            destinationId = "N02",
            route = route,
        )

        assertEquals(RouteReadiness.EMPTY, state.routeReadiness)
        assertFalse(state.canStartGuidance)
    }

    @Test
    fun `route with blank instruction is invalid and blocked from guidance`() {
        val route = sampleRouteWithSteps(2)
        val blankRoute = route.copy(
            steps = listOf(route.steps.first().copy(instructionVi = " ")),
        )
        val state = JourneyState(
            originId = "N01",
            destinationId = "N02",
            route = blankRoute,
        )

        assertEquals(RouteReadiness.INVALID, state.routeReadiness)
        assertFalse(state.canStartGuidance)
    }

    @Test
    fun `route belonging to stale endpoints is invalid and blocked from guidance`() {
        val route = sampleRouteWithSteps(2)
        val state = JourneyState(
            originId = "N03",
            destinationId = "N02",
            route = route,
        )

        assertEquals(RouteReadiness.INVALID, state.routeReadiness)
        assertFalse(state.canStartGuidance)
    }

    @Test
    fun `route trigger requires both endpoints and a fresh idle state`() {
        val originOnly = JourneyState(
            engineStatus = EngineStatus.READY,
            originId = "N01",
        )
        assertFalse(originOnly.shouldCalculateRoute)

        val bothEndpoints = originOnly.copy(destinationId = "N02")
        assertTrue(bothEndpoints.shouldCalculateRoute)

        assertFalse(bothEndpoints.copy(destinationId = null).shouldCalculateRoute)
        assertFalse(bothEndpoints.copy(isLoading = true).shouldCalculateRoute)
        assertFalse(bothEndpoints.copy(errorMessage = "Không tìm thấy tuyến").shouldCalculateRoute)
        assertFalse(bothEndpoints.copy(route = sampleRouteWithSteps(1)).shouldCalculateRoute)
    }
}

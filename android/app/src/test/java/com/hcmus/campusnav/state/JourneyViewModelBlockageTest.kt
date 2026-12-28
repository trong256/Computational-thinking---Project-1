package com.hcmus.campusnav.state

import com.hcmus.campusnav.navigation.CampusSnapshot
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
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Regression tests for "Báo đoạn bị chặn" (blocked-segment reporting).
 *
 * The primary case reproduces the UI sequence for N01 → N10 where the user is
 * at node N04 about to walk edge E05, presses **Bước trước** to re-listen to an
 * earlier instruction, and then presses **Báo đoạn bị chặn**. The app must block
 * E05 (the furthest edge the user physically reached), not the edge of the step
 * being reviewed, and must ask the engine to continue from N04 to N10.
 */
class JourneyViewModelBlockageTest {

    private lateinit var testScope: CoroutineScope
    private lateinit var engine: BlockageCapturingEngine

    private class BlockageCapturingEngine(
        val pois: List<PoiSummary>,
        val nodeNames: Map<String, String>,
        val originalRoute: RouteResultDto,
        vararg rerouteResults: RouteResultDto,
    ) : NavigationEngine {
        val rerouteCalls = mutableListOf<RerouteCall>()
        val rerouteQueue = ArrayDeque(rerouteResults.toList())
        var holdReroute = false
        val heldReroutes = mutableListOf<CompletableDeferred<RouteResultDto>>()

        data class RerouteCall(
            val joinId: String,
            val destinationId: String,
            val completed: List<String>,
            val blocked: Set<String>,
        )

        override suspend fun loadCampus(): CampusSnapshot = CampusSnapshot(
            dataLabel = "Bản đồ khảo sát thực địa ĐH Khoa học Tự nhiên",
            provenance = "surveyed",
            costPolicy = "topological_unit_step_count",
            pois = pois,
            nodeNames = nodeNames,
        )

        override suspend fun findRoute(originId: String, destinationId: String): RouteResultDto =
            originalRoute

        override suspend fun reroute(
            joinId: String,
            destinationId: String,
            completed: List<String>,
            blocked: Set<String>,
        ): RouteResultDto {
            rerouteCalls.add(RerouteCall(joinId, destinationId, completed, blocked))
            if (holdReroute) {
                val deferred = CompletableDeferred<RouteResultDto>()
                heldReroutes.add(deferred)
                return deferred.await()
            }
            return rerouteQueue.removeFirst()
        }
    }

    @Before
    fun setup() {
        testScope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        engine = BlockageCapturingEngine(
            pois = listOf(
                PoiSummary("N01", "Cổng phụ trái", emptyList(), "Khu vực cổng phụ", true, null),
                PoiSummary("N10", "Bồn cây trước Tòa B", emptyList(), "Khu vực Tòa B", true, null),
            ),
            nodeNames = mapOf(
                "N01" to "Cổng phụ trái",
                "N03" to "Vỉa hè trái",
                "N04" to "Đầu bồn cây trái",
                "N08" to "Cuối dãy bồn cây",
                "N10" to "Bồn cây trước Tòa B",
            ),
            originalRoute = originalN01ToN10Route,
            detourViaE06Route,
        )
    }

    private fun createViewModel(): JourneyViewModel {
        val vm = JourneyViewModel(engine, testScope)
        vm.selectOrigin("N01")
        vm.selectDestination("N10")
        vm.findRoute()
        return vm
    }

    @Test
    fun `báo chặn sau khi bước trước chặn cạnh đã tiến tới chứ không phải cạnh đang xem lại`() {
        val vm = createViewModel()

        // The user advances to the E05 step: standing at N04, about to walk E05.
        repeat(5) { vm.nextStep() }
        val atE05 = vm.state.value
        assertEquals(5, atE05.currentStepIndex)
        assertEquals("E05", atE05.currentStep?.edgeId)
        assertEquals(5, atE05.progressStepIndex)
        assertEquals(2, atE05.activeEdgeIndex)

        // Bước trước: the screen moves back to a step that belongs to another edge.
        vm.previousStep()
        val reviewing = vm.state.value
        assertEquals(4, reviewing.currentStepIndex)
        assertEquals("E02", reviewing.currentStep?.edgeId)
        assertTrue(
            "Bước trước must move the display to a step of a different edge than E05",
            reviewing.currentStep?.edgeId != "E05",
        )
        // The physical progress stays on E05; the report button must stay enabled.
        assertEquals(5, reviewing.progressStepIndex)
        assertEquals(2, reviewing.activeEdgeIndex)
        assertTrue(reviewing.canStartGuidance)

        vm.reportBlockedSegment()

        // The engine call must keep N04 as the join, N10 as the destination,
        // the walked prefix E01/E02, and block only E05 — the reviewed E02 step
        // must remain allowed.
        assertEquals(1, engine.rerouteCalls.size)
        val call = engine.rerouteCalls.single()
        assertEquals("N04", call.joinId)
        assertEquals("N10", call.destinationId)
        assertEquals(listOf("E01", "E02"), call.completed)
        assertEquals(setOf("E05"), call.blocked)
        assertFalse("E02 was only being reviewed and must stay allowed", "E02" in call.blocked)

        val state = vm.state.value
        assertEquals(setOf("E05"), state.blockedEdgeIds)
        assertEquals("E05", state.blockage?.reportedEdgeId)
        // The user may already have entered E05, so the join landmark must be
        // confirmed before the new guidance is read.
        assertEquals(BlockagePhase.CONFIRM_LOCATION, state.blockage?.phase)
        assertTrue(state.guidancePaused)
        assertEquals(detourViaE06Route, state.route)
        // Guidance jumps to the first sentence of the new continuation edge E06.
        assertEquals(5, state.currentStepIndex)
        assertEquals("E06", state.currentStep?.edgeId)

        // While pending confirmation, walking and reporting stay blocked.
        vm.nextStep()
        assertEquals(5, vm.state.value.currentStepIndex)
        vm.previousStep()
        assertEquals(5, vm.state.value.currentStepIndex)
        val callsBefore = engine.rerouteCalls.size
        vm.reportBlockedSegment()
        assertEquals(callsBefore, engine.rerouteCalls.size)

        vm.confirmJoinLocation()
        val guiding = vm.state.value
        assertEquals(BlockagePhase.GUIDING, guiding.blockage?.phase)
        assertTrue(guiding.blockage?.locationConfirmed == true)
        assertFalse(guiding.guidancePaused)
    }

    @Test
    fun `báo chặn từ bước định hướng chặn cạnh đầu tiên và dẫn tiếp ngay không cần xác nhận`() {
        engine.rerouteQueue.clear()
        engine.rerouteQueue.add(detourFromOriginRoute)
        val vm = createViewModel()

        // Still on the orientation anchor at N01.
        assertEquals(0, vm.state.value.currentStepIndex)
        assertTrue(vm.state.value.currentStep?.isOrientationAnchor == true)

        vm.reportBlockedSegment()

        assertEquals(1, engine.rerouteCalls.size)
        val call = engine.rerouteCalls.single()
        assertEquals("N01", call.joinId)
        assertEquals("N10", call.destinationId)
        assertEquals(emptyList<String>(), call.completed)
        assertEquals(setOf("E01"), call.blocked)

        val state = vm.state.value
        // No segment was entered, so guidance resumes without a location prompt.
        assertEquals(BlockagePhase.GUIDING, state.blockage?.phase)
        assertFalse(state.guidancePaused)
        assertEquals(1, state.currentStepIndex)
        assertEquals(detourFromOriginRoute, state.route)
        assertEquals(setOf("E01"), state.blockedEdgeIds)
    }

    @Test
    fun `hai lần chặn liên tiếp gửi đúng mốc nối và tập cạnh chặn lũy tiến`() {
        engine.rerouteQueue.clear()
        engine.rerouteQueue.add(detourViaE06Route)
        engine.rerouteQueue.add(detourViaE07Route)
        val vm = createViewModel()

        repeat(5) { vm.nextStep() }
        vm.reportBlockedSegment()
        val first = engine.rerouteCalls.single()
        assertEquals("N04", first.joinId)
        assertEquals(listOf("E01", "E02"), first.completed)
        assertEquals(setOf("E05"), first.blocked)

        vm.confirmJoinLocation()
        assertFalse(vm.state.value.guidancePaused)

        // Walk the detour to the E09 step (first sentence of E09 is at index 7).
        repeat(2) { vm.nextStep() }
        val onE09 = vm.state.value
        assertEquals(7, onE09.currentStepIndex)
        assertEquals("E09", onE09.currentStep?.edgeId)
        assertEquals(7, onE09.progressStepIndex)

        vm.reportBlockedSegment()

        assertEquals(2, engine.rerouteCalls.size)
        val second = engine.rerouteCalls[1]
        assertEquals("N08", second.joinId)
        assertEquals("N10", second.destinationId)
        assertEquals(listOf("E01", "E02", "E06"), second.completed)
        assertEquals(setOf("E05", "E09"), second.blocked)

        val state = vm.state.value
        assertEquals(setOf("E05", "E09"), state.blockedEdgeIds)
        assertEquals("E09", state.blockage?.reportedEdgeId)
        assertEquals(detourViaE07Route, state.route)
        assertEquals(7, state.currentStepIndex)
        assertEquals("E07", state.currentStep?.edgeId)
    }

    @Test
    fun `hoàn tác đổi đường khôi phục tuyến cũ và tháo cạnh vừa chặn khỏi tập loại`() {
        val vm = createViewModel()
        repeat(5) { vm.nextStep() }
        vm.reportBlockedSegment()
        assertTrue(vm.state.value.guidancePaused)

        vm.undoBlockage()

        val state = vm.state.value
        assertSame(engine.originalRoute, state.route)
        assertNull(state.blockage)
        assertTrue(state.blockedEdgeIds.isEmpty())
        // Back to the furthest reached step so the user can re-enter the edge.
        assertEquals(5, state.currentStepIndex)
        assertEquals(5, state.progressStepIndex)
        assertTrue(state.canStartGuidance)
        assertFalse(state.guidancePaused)
    }

    @Test
    fun `hết đường sau khi chặn giữ tuyến cũ và dừng ở trạng thái không còn lối`() {
        engine.rerouteQueue.clear()
        engine.rerouteQueue.add(noRouteResult)
        val vm = createViewModel()
        repeat(5) { vm.nextStep() }
        vm.reportBlockedSegment()

        val state = vm.state.value
        assertEquals(BlockagePhase.NO_ROUTE, state.blockage?.phase)
        assertTrue(state.guidancePaused)
        // The old route stays visible for undo; only the block set is retained.
        assertSame(engine.originalRoute, state.route)
        assertEquals(setOf("E05"), state.blockedEdgeIds)
        assertEquals(5, state.currentStepIndex)

        // Undo still recovers the journey.
        vm.undoBlockage()
        assertNull(vm.state.value.blockage)
        assertTrue(vm.state.value.blockedEdgeIds.isEmpty())
        assertTrue(vm.state.value.canStartGuidance)
    }

    @Test
    fun `kết quả đổi đường trả muộn sau khi hoàn tác không ghi đè trạng thái`() {
        engine.holdReroute = true
        val vm = createViewModel()
        repeat(5) { vm.nextStep() }
        vm.reportBlockedSegment()

        // The reroute is still in flight (SEARCHING).
        assertEquals(1, engine.heldReroutes.size)
        assertEquals(BlockagePhase.SEARCHING, vm.state.value.blockage?.phase)

        // The user undoes the report before the engine answers.
        vm.undoBlockage()
        assertSame(engine.originalRoute, vm.state.value.route)
        assertNull(vm.state.value.blockage)
        assertTrue(vm.state.value.blockedEdgeIds.isEmpty())

        // The late result must not resurrect the blockage or replace the route.
        engine.heldReroutes.single().complete(detourViaE06Route)
        assertSame(engine.originalRoute, vm.state.value.route)
        assertNull(vm.state.value.blockage)
        assertTrue(vm.state.value.blockedEdgeIds.isEmpty())
        assertTrue(vm.state.value.canStartGuidance)
    }

    @Test
    fun `xem lại sau khi tới đích không thể báo chặn`() {
        val vm = createViewModel()
        repeat(8) { vm.nextStep() }
        val arrived = vm.state.value
        assertEquals(8, arrived.currentStepIndex)
        assertTrue(arrived.currentStep?.isArrivalCue == true)
        assertTrue(arrived.isJourneyCompleted)

        // Reviewing previous steps after arrival keeps progress on the arrival cue.
        vm.previousStep()
        vm.previousStep()
        val reviewing = vm.state.value
        assertEquals(6, reviewing.currentStepIndex)
        assertEquals("E09", reviewing.currentStep?.edgeId)
        assertEquals(8, reviewing.progressStepIndex)
        assertNull("No reportable edge remains after reaching the destination", reviewing.activeEdgeIndex)

        vm.reportBlockedSegment()
        assertTrue(engine.rerouteCalls.isEmpty())
        assertNull(vm.state.value.blockage)
    }

    private companion object {
        fun routeStep(
            number: Int,
            instruction: String,
            edgeId: String?,
            fromId: String?,
            toId: String?,
            action: String = "go_straight",
            isOrientationAnchor: Boolean = false,
            isArrivalCue: Boolean = false,
        ): RouteStepDto = RouteStepDto(
            stepNumber = number,
            instructionVi = instruction,
            action = action,
            distanceM = 0.0,
            edgeId = edgeId,
            fromId = fromId,
            toId = toId,
            landmarkTexts = emptyList(),
            isOrientationAnchor = isOrientationAnchor,
            isArrivalCue = isArrivalCue,
            provisionalSemantics = emptyList(),
        )

        val originalN01ToN10Route = RouteResultDto(
            status = "OK",
            ok = true,
            originId = "N01",
            destinationId = "N10",
            messageVi = "Tìm thấy tuyến khảo sát.",
            nodeIds = listOf("N01", "N03", "N04", "N08", "N10"),
            edgeIds = listOf("E01", "E02", "E05", "E09"),
            totalDistanceM = 0.0,
            totalCost = 4.0,
            costPolicy = "topological_unit_step_count",
            steps = listOf(
                routeStep(1, "Bạn đang đứng tại Cổng phụ trái, quay mặt vào trong khuôn viên trường.", null, "N01", "N01", action = "orientation", isOrientationAnchor = true),
                routeStep(2, "Vỉa hè có gờ bê tông cao khoảng 15 đến 20 xăng ti mét. Từ cổng, men theo bồn cây bên trái.", "E01", "N01", "N03"),
                routeStep(3, "Qua hết bồn, tiếp tục theo mép vỉa hè bên trái.", "E01", "N01", "N03"),
                routeStep(4, "Sân phẳng, chú ý xe máy qua lại. Từ vỉa hè bên trái, đi qua khoảng sân.", "E02", "N03", "N04"),
                routeStep(5, "Đầu dãy bồn cây là mốc ở cuối đoạn.", "E02", "N03", "N04"),
                routeStep(6, "Đường sân ngoài bằng phẳng. Đi dọc dãy bồn cây bên trái đến hết dãy.", "E05", "N04", "N08"),
                routeStep(7, "Mặt sân nhựa bằng phẳng. Từ cuối dãy bồn cây, đi qua sân nhựa.", "E09", "N08", "N10"),
                routeStep(8, "Đến bồn cây trước tòa nhà là hết đoạn.", "E09", "N08", "N10"),
                routeStep(9, "Bạn đã đến bồn cây trước Tòa B. Hành lang cao hơn mặt sân.", null, "N10", "N10", action = "arrival", isArrivalCue = true),
            ),
            provisional = emptyList(),
            dataProvenance = "surveyed",
        )

        val detourViaE06Route = originalN01ToN10Route.copy(
            nodeIds = listOf("N01", "N03", "N04", "N08", "N10"),
            edgeIds = listOf("E01", "E02", "E06", "E09"),
            totalCost = 4.0,
            steps = listOf(
                originalN01ToN10Route.steps[0],
                originalN01ToN10Route.steps[1],
                originalN01ToN10Route.steps[2],
                originalN01ToN10Route.steps[3],
                originalN01ToN10Route.steps[4],
                routeStep(6, "Vỉa hè cao 15 đến 20 xăng ti mét, không có lối dốc xe lăn. Đi trên vỉa hè sát tường.", "E06", "N04", "N08"),
                routeStep(7, "Mặt sân nhựa bằng phẳng. Từ cuối dãy bồn cây, đi qua sân nhựa.", "E09", "N08", "N10"),
                routeStep(8, "Đến bồn cây trước tòa nhà là hết đoạn.", "E09", "N08", "N10"),
                routeStep(9, "Bạn đã đến bồn cây trước Tòa B. Hành lang cao hơn mặt sân.", null, "N10", "N10", action = "arrival", isArrivalCue = true),
            ),
        )

        val detourViaE07Route = originalN01ToN10Route.copy(
            nodeIds = listOf("N01", "N03", "N04", "N08", "N10"),
            edgeIds = listOf("E01", "E02", "E06", "E07"),
            totalCost = 4.0,
            steps = listOf(
                originalN01ToN10Route.steps[0],
                originalN01ToN10Route.steps[1],
                originalN01ToN10Route.steps[2],
                originalN01ToN10Route.steps[3],
                originalN01ToN10Route.steps[4],
                detourViaE06Route.steps[5],
                routeStep(7, "Giữ vỉa hè sát tường đến cuối dãy bồn cây.", "E06", "N04", "N08"),
                routeStep(8, "Theo lối sân trong đến bồn cây trước Tòa B.", "E07", "N08", "N10"),
                routeStep(9, "Bạn đã đến bồn cây trước Tòa B. Hành lang cao hơn mặt sân.", null, "N10", "N10", action = "arrival", isArrivalCue = true),
            ),
        )

        val detourFromOriginRoute = originalN01ToN10Route.copy(
            nodeIds = listOf("N01", "N03", "N04", "N08", "N10"),
            edgeIds = listOf("E25", "E02", "E06", "E09"),
            totalCost = 4.0,
            steps = listOf(
                originalN01ToN10Route.steps[0],
                routeStep(2, "Theo nhánh sân bên kia về dãy bồn cây.", "E25", "N01", "N03"),
                routeStep(3, "Giữ hướng đi đến đầu dãy bồn cây.", "E25", "N01", "N03"),
                originalN01ToN10Route.steps[3],
                originalN01ToN10Route.steps[4],
                detourViaE06Route.steps[5],
                detourViaE06Route.steps[6],
                originalN01ToN10Route.steps[7],
                originalN01ToN10Route.steps[8],
            ),
        )

        val noRouteResult = RouteResultDto(
            status = "NO_ROUTE",
            ok = false,
            originId = "N01",
            destinationId = "N10",
            messageVi = "Không còn tuyến khảo sát phù hợp sau khi chặn đoạn này.",
            nodeIds = emptyList(),
            edgeIds = emptyList(),
            totalDistanceM = 0.0,
            totalCost = 0.0,
            costPolicy = "topological_unit_step_count",
            steps = emptyList(),
            provisional = emptyList(),
            dataProvenance = "surveyed",
        )
    }
}

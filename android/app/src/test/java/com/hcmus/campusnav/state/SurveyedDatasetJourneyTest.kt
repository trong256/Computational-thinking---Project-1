package com.hcmus.campusnav.state

import com.hcmus.campusnav.navigation.CampusSnapshot
import com.hcmus.campusnav.navigation.DestinationAvailability
import com.hcmus.campusnav.navigation.EngineDataException
import com.hcmus.campusnav.navigation.NavigationEngine
import com.hcmus.campusnav.navigation.PoiSummary
import com.hcmus.campusnav.navigation.RouteResultDto
import com.hcmus.campusnav.navigation.RouteStepDto
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * End-to-end JourneyViewModel contract tests matching the finalized 18-node /
 * 25-edge / 9-POI surveyed dataset and Python bridge outputs (4 OK / 68 NO_ROUTE).
 */
class SurveyedDatasetJourneyTest {

    private class SurveyedBridgeFakeEngine(
        private var failLoadsRemaining: Int = 0,
    ) : NavigationEngine {
        var throwOnRoute: Boolean = false

        override suspend fun loadCampus(): CampusSnapshot {
            if (failLoadsRemaining > 0) {
                failLoadsRemaining--
                throw EngineDataException("Không đọc được danh sách POI từ Python.")
            }
            return CampusSnapshot(
                dataLabel = "Bản đồ khảo sát thực địa ĐH Khoa học Tự nhiên (Cơ sở 1 - Nguyễn Văn Cừ)",
                provenance = "surveyed",
                costPolicy = "topological_unit_step_count",
                pois = finalizedPois,
                dataSha256 = "4d17215b92bfd4f4de439850590d8a4966389ad98b1ab7ee2b865423ac304a74",
            )
        }

        override suspend fun probeReachableDestinations(
            originId: String,
            destinationIds: List<String>,
        ): Map<String, DestinationAvailability> {
            val okMap = mapOf(
                "N01" to mapOf("N11" to 6, "N12" to 7),
                "N02" to mapOf("N13" to 6),
                "N11" to mapOf("N12" to 3),
            )
            val reachableFromOrigin = okMap[originId].orEmpty()
            return destinationIds.associateWith { destId ->
                val steps = reachableFromOrigin[destId]
                DestinationAvailability(
                    destinationId = destId,
                    reachable = steps != null,
                    stepCount = steps ?: 0,
                    status = if (steps != null) "OK" else "NO_ROUTE",
                )
            }
        }

        override suspend fun findRoute(originId: String, destinationId: String): RouteResultDto {
            if (throwOnRoute) {
                throw EngineDataException("Không gọi được Python bridge: route.")
            }
            if (originId == "N01" && destinationId == "N11") {
                return RouteResultDto(
                    status = "OK",
                    ok = true,
                    originId = "N01",
                    destinationId = "N11",
                    messageVi = "Tìm thấy tuyến khảo sát (định tuyến topo).",
                    nodeIds = listOf("N01", "N03", "N04", "N08", "N11"),
                    edgeIds = listOf("E01", "E02", "E05", "E13"),
                    totalDistanceM = 0.0,
                    totalCost = 4.0,
                    costPolicy = "topological_unit_step_count",
                    steps = listOf(
                        RouteStepDto(1, "Bạn đang đứng tại Cổng phụ trái, quay mặt vào khuôn viên trường theo hướng nam.", "orientation", 0.0, null, "N01", "N01", emptyList(), true, false, emptyList()),
                        RouteStepDto(2, "Đi thẳng, dọc theo Dọc bồn cây và vỉa hè bên trái.", "go_straight", 0.0, "E01", "N01", "N03", listOf("Dọc bồn cây và vỉa hè bên trái"), false, false, emptyList()),
                        RouteStepDto(3, "Đi thẳng, dọc theo Vỉa hè trái và bồn cây Tòa I phía trước.", "go_straight", 0.0, "E02", "N03", "N04", listOf("Vỉa hè trái và bồn cây Tòa I phía trước"), false, false, emptyList()),
                        RouteStepDto(4, "Đi thẳng, dọc theo Bồn cây ở hai đầu, bồn cây bên trái.", "go_straight", 0.0, "E05", "N04", "N08", listOf("Bồn cây ở hai đầu, bồn cây bên trái"), false, false, emptyList()),
                        RouteStepDto(5, "Rẽ phải, dọc theo vỉa hè Tòa I đến cửa Tòa I, ghế đá bên trái. Nếu đi nhánh ngoài, tại N08 dùng gậy dò vỉa hè bên phải.", "turn_right_90", 0.0, "E13", "N08", "N11", listOf("vỉa hè Tòa I đến cửa Tòa I, ghế đá bên trái"), false, false, emptyList()),
                        RouteStepDto(6, "Cửa vào Tòa I, dãy ghế đá và hành lang Tòa I.", "arrival", 0.0, null, "N11", "N11", emptyList(), false, true, emptyList()),
                    ),
                    provisional = listOf("topological_routing_unit_edge_cost"),
                    dataProvenance = "surveyed",
                )
            }
            return RouteResultDto(
                status = "NO_ROUTE",
                ok = false,
                originId = originId,
                destinationId = destinationId,
                messageVi = "Tuyến đường giữa hai địa điểm này chưa được khảo sát thực địa đầy đủ hoặc chưa đủ điều kiện an toàn tiếp cận. Vui lòng chọn tuyến khác.",
                nodeIds = emptyList(),
                edgeIds = emptyList(),
                totalDistanceM = 0.0,
                totalCost = 0.0,
                costPolicy = "topological_unit_step_count",
                steps = emptyList(),
                provisional = listOf("topological_routing_unit_edge_cost"),
                dataProvenance = "surveyed",
            )
        }
    }

    private fun testScope(): CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)

    @Test
    fun `finalized surveyed dataset loads all 9 POIs without N17 and preserves provenance`() {
        val vm = JourneyViewModel(SurveyedBridgeFakeEngine(), testScope())
        val state = vm.state.value

        assertEquals(EngineStatus.READY, state.engineStatus)
        assertEquals("surveyed", state.provenance)
        assertEquals("topological_unit_step_count", state.costPolicy)
        assertEquals(9, state.pois.size)
        assertEquals(
            listOf("N01", "N02", "N10", "N11", "N12", "N13", "N14", "N16", "N18"),
            state.pois.map { it.id },
        )
        assertNull(state.pois.firstOrNull { it.id == "N17" })
        assertEquals("Lối vào Giảng đường 1", state.pois.first { it.id == "N18" }.nameVi)
    }

    @Test
    fun `reachable READY route supports forward backward traversal and completes only at arrival cue`() {
        val vm = JourneyViewModel(SurveyedBridgeFakeEngine(), testScope())

        vm.selectOrigin("N01")
        vm.selectDestination("N11")
        vm.findRoute()

        val readyState = vm.state.value
        assertEquals(RouteReadiness.READY, readyState.routeReadiness)
        assertTrue(readyState.canStartGuidance)
        assertTrue(vm.canEnterGuidance())
        assertEquals(6, readyState.totalSteps)
        assertEquals(0, readyState.currentStepIndex)
        assertFalse(readyState.isJourneyCompleted)

        vm.nextStep()
        assertEquals(1, vm.state.value.currentStepIndex)
        vm.previousStep()
        assertEquals(0, vm.state.value.currentStepIndex)

        repeat(5) { vm.nextStep() }
        assertEquals(5, vm.state.value.currentStepIndex)
        assertTrue(vm.state.value.currentStep?.isArrivalCue == true)
        assertTrue(vm.state.value.isJourneyCompleted)

        vm.resetRoute()
        assertNull(vm.state.value.originId)
        assertNull(vm.state.value.destinationId)
        assertNull(vm.state.value.route)
        assertEquals(0, vm.state.value.currentStepIndex)
        assertEquals(RouteReadiness.IDLE, vm.state.value.routeReadiness)
    }

    @Test
    fun `unreachable POI N18 returns NO_ROUTE blocks guidance and recovers when choosing reachable POI`() {
        val engine = SurveyedBridgeFakeEngine()
        val vm = JourneyViewModel(engine, testScope())

        vm.selectOrigin("N02")
        vm.selectDestination("N18")
        vm.findRoute()

        val noRouteState = vm.state.value
        assertEquals(EngineStatus.READY, noRouteState.engineStatus)
        assertEquals(RouteReadiness.FAILED, noRouteState.routeReadiness)
        assertFalse(noRouteState.canStartGuidance)
        assertFalse(vm.canEnterGuidance())
        assertFalse(noRouteState.isJourneyCompleted)
        assertNull(noRouteState.route)
        assertTrue(noRouteState.errorMessage?.contains("chưa được khảo sát thực địa đầy đủ") == true)

        vm.restartRouteSelection()
        assertEquals("N02", vm.state.value.originId)
        assertNull(vm.state.value.destinationId)
        assertEquals(RouteReadiness.IDLE, vm.state.value.routeReadiness)

        vm.selectOrigin("N01")
        vm.selectDestination("N11")
        vm.findRoute()
        assertEquals(RouteReadiness.READY, vm.state.value.routeReadiness)
        assertTrue(vm.canEnterGuidance())
    }

    @Test
    fun `route exception leaves engine ready and recovers on destination reselection`() {
        val engine = SurveyedBridgeFakeEngine().apply { throwOnRoute = true }
        val vm = JourneyViewModel(engine, testScope())

        vm.selectOrigin("N01")
        vm.selectDestination("N11")
        vm.findRoute()

        assertEquals(EngineStatus.READY, vm.state.value.engineStatus)
        assertEquals(RouteReadiness.FAILED, vm.state.value.routeReadiness)
        assertFalse(vm.canEnterGuidance())

        engine.throwOnRoute = false
        vm.restartRouteSelection()
        vm.selectDestination("N11")
        vm.findRoute()

        assertEquals(RouteReadiness.READY, vm.state.value.routeReadiness)
        assertTrue(vm.canEnterGuidance())
    }

    @Test
    fun `campus load failure recovers cleanly on retry`() {
        val vm = JourneyViewModel(SurveyedBridgeFakeEngine(failLoadsRemaining = 1), testScope())

        assertEquals(EngineStatus.ERROR, vm.state.value.engineStatus)
        assertTrue(vm.state.value.pois.isEmpty())

        vm.loadCampus()
        assertEquals(EngineStatus.READY, vm.state.value.engineStatus)
        assertEquals(9, vm.state.value.pois.size)
    }

    @Test
    fun `selecting origin populates destination reachability from engine and resets cleanly`() {
        val vm = JourneyViewModel(SurveyedBridgeFakeEngine(), testScope())

        vm.selectOrigin("N01")
        val afterN01 = vm.state.value.destinationAvailability
        assertEquals(8, afterN01.size)
        assertTrue(afterN01["N11"]?.reachable == true)
        assertEquals(6, afterN01["N11"]?.stepCount)
        assertTrue(afterN01["N12"]?.reachable == true)
        assertFalse(afterN01["N18"]?.reachable == true)

        vm.selectDestination("N11")
        vm.swapEndpoints()
        val afterSwap = vm.state.value.destinationAvailability
        assertEquals("N11", vm.state.value.originId)
        assertTrue(afterSwap["N12"]?.reachable == true)
        assertFalse(afterSwap["N01"]?.reachable == true)

        vm.resetRoute()
        assertTrue(vm.state.value.destinationAvailability.isEmpty())
    }

    companion object {
        private val finalizedPois = listOf(
            PoiSummary("N01", "Cổng phụ trái", listOf("cổng phụ trái", "cổng phụ 1", "cổng bên trái"), "Khu vực cổng phụ", true, "Trụ cổng sơn trắng và thanh chắn barrier tự động của Cổng phụ 1."),
            PoiSummary("N02", "Cổng phụ phải", listOf("cổng phụ phải", "cổng phụ 2", "cổng bên phải"), "Khu vực cổng phụ", true, "Trụ cổng sơn trắng có đèn cầu và gờ tường của Cổng phụ 2."),
            PoiSummary("N10", "Bồn cây trước Tòa B", listOf("bồn cây trước tòa b", "lối vào tòa b"), "Khu vực Tòa B", true, "Bồn cây trước Tòa B, tường Tòa B phía sau."),
            PoiSummary("N11", "Lối vào Tòa I gần Tòa C", listOf("lối vào tòa i gần tòa c", "sảnh tòa i", "tòa i"), "Khu vực Tòa I", true, "Cửa vào Tòa I, dãy ghế đá và hành lang Tòa I."),
            PoiSummary("N12", "Lối vào Tòa C", listOf("lối vào tòa c", "sảnh tòa c", "tòa c"), "Khu vực Tòa C", true, "Cửa vào hành lang Tòa C, đối diện Tòa I; bậc thang Tòa C ở phía trước."),
            PoiSummary("N13", "Lối vào hành lang Tòa A", listOf("lối vào tòa a", "hành lang tòa a", "sảnh tòa a", "tòa a"), "Khu vực Tòa A", true, "Hàng cột chắn inox giữa bãi xe và lối vào hành lang mái vòm kiểu Pháp của Tòa A."),
            PoiSummary("N14", "Giao Tòa B và Tòa F", listOf("giao tòa b và f", "ngã ba b f", "điểm nối b f"), "Khu vực Tòa B-F", true, "Điểm giao Tòa B và Tòa F trong hành lang, tường gạch và cột tròn."),
            PoiSummary("N16", "Giao Tòa C và Tòa F", listOf("giao tòa c và f", "ngã ba c f", "điểm nối c f"), "Khu vực Tòa C-F", true, "Giao Tòa C và Tòa F, hai cột bê tông hai bên khi đi từ Tòa C."),
            PoiSummary("N18", "Lối vào Giảng đường 1", listOf("lối vào giảng đường 1", "cửa giảng đường 1", "gd1"), "Khu vực Giảng đường 1", true, "Cửa chính Giảng đường 1 phía trước, tiếp cận thẳng từ lối rẽ ngang."),
        )
    }
}

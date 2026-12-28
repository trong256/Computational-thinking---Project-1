package com.hcmus.campusnav.state

import android.app.Application
import com.hcmus.campusnav.navigation.*
import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class JourneyPersistenceTest {
    private val handle = SavedStateHandle()

    private class Engine(var sha: String = "survey-v1") : NavigationEngine {
        var failLoad = false
        var routeCalls = 0
        var held: CompletableDeferred<RouteResultDto>? = null
        var rerouteArgs: List<Any>? = null
        override suspend fun loadCampus(): CampusSnapshot {
            if (failLoad) throw EngineDataException("load failed")
            return CampusSnapshot("Survey", "surveyed", "unit", listOf(
                PoiSummary("A", "Tòa A", emptyList(), "", true, null),
                PoiSummary("C", "Tòa B", emptyList(), "", true, null)), sha, mapOf("B" to "Đầu bồn cây"))
        }
        override suspend fun findRoute(originId: String, destinationId: String): RouteResultDto {
            routeCalls++
            return path()
        }
        override suspend fun reroute(joinId: String, destinationId: String, completed: List<String>, blocked: Set<String>): RouteResultDto {
            rerouteArgs = listOf(joinId, destinationId, completed, blocked)
            return held?.await() ?: path("E03")
        }
    }

    private fun vm(engine: Engine = Engine(), store: JourneyStore = TaskJourneyStore(handle)) =
        JourneyViewModel(engine, CoroutineScope(SupervisorJob() + Dispatchers.Unconfined), store)

    private fun started(engine: Engine = Engine()): JourneyViewModel = vm(engine).apply {
        selectOrigin("A"); selectDestination("C"); findRoute(); startGuidance()
    }

    @Test fun `same task restores reviewed step and physical progress without recalculation`() {
        val first = started()
        repeat(2) { first.nextStep() }
        first.previousStep()
        val freshEngine = Engine()
        val second = vm(freshEngine)
        assertEquals(1, second.state.value.currentStepIndex)
        assertEquals(2, second.state.value.progressStepIndex)
        assertEquals(first.state.value.route, second.state.value.route)
        assertEquals(0, freshEngine.routeCalls)
        assertTrue(second.state.value.restoredJourney)
        assertEquals(JourneyResumeScreen.GUIDANCE, second.state.value.resumeScreen)
        second.reportBlockedSegment()
        assertEquals(listOf("B", "C", listOf("E01"), setOf("E02")), freshEngine.rerouteArgs)
    }

    @Test fun `reroute confirmation survives task recreation and can be confirmed`() {
        val first = started().apply { repeat(2) { nextStep() }; reportBlockedSegment() }
        val second = vm()
        assertEquals(first.state.value.route, second.state.value.route)
        assertEquals(BlockagePhase.CONFIRM_LOCATION, second.state.value.blockage?.phase)
        assertEquals(setOf("E02"), second.state.value.blockedEdgeIds)
        second.nextStep()
        assertEquals(2, second.state.value.currentStepIndex)
        second.confirmJoinLocation()
        assertFalse(vm().state.value.guidancePaused)
        assertTrue(vm().state.value.blockage?.locationConfirmed == true)
    }

    @Test fun `undo after task recreation restores previous route and removes reported block`() {
        started().apply { repeat(2) { nextStep() }; reportBlockedSegment() }
        vm().undoBlockage()
        val reopened = vm().state.value
        assertEquals(path(), reopened.route)
        assertTrue(reopened.blockedEdgeIds.isEmpty())
        assertNull(reopened.blockage)
        assertEquals(2, reopened.progressStepIndex)
    }

    @Test fun `interrupted reroute stays paused and can be undone rather than hanging in SEARCHING`() {
        val engine = Engine().apply { held = CompletableDeferred() }
        started(engine).apply { repeat(2) { nextStep() }; reportBlockedSegment() }
        val second = vm()
        assertEquals(BlockagePhase.ERROR, second.state.value.blockage?.phase)
        assertTrue(second.state.value.guidancePaused)
        assertEquals(setOf("E02"), second.state.value.blockedEdgeIds)
        second.undoBlockage()
        assertFalse(second.state.value.guidancePaused)
    }

    @Test fun `NO_ROUTE and ERROR blockage states retain undo information`() {
        for (phase in listOf(BlockagePhase.NO_ROUTE, BlockagePhase.ERROR)) {
            val first = started().apply { repeat(2) { nextStep() }; reportBlockedSegment() }
            val saved = checkNotNull(JourneyCheckpoint.from(first.state.value))
            TaskJourneyStore(handle).write(saved.copy(route = path(), blockage = saved.blockage!!.copy(phase = phase)))
            val second = vm()
            assertEquals(phase, second.state.value.blockage?.phase)
            second.undoBlockage()
            assertEquals(path(), second.state.value.route)
            second.resetRoute()
        }
    }

    @Test fun `arrival step and completed screen are distinct after task recreation`() {
        val first = started().apply { repeat(3) { nextStep() } }
        assertEquals(JourneyResumeScreen.GUIDANCE, vm().state.value.resumeScreen)
        first.completeJourney()
        val completed = vm().state.value
        assertEquals(JourneyResumeScreen.COMPLETED, completed.resumeScreen)
        assertTrue(completed.isJourneyCompleted)
    }

    @Test fun `route prepared before start resumes at confirmation`() {
        vm().apply { selectOrigin("A"); selectDestination("C"); findRoute() }
        assertEquals(JourneyResumeScreen.CONFIRMATION, vm().state.value.resumeScreen)
        val active = vm().apply { startGuidance(); nextStep(); showRouteConfirmation() }
        val reopened = vm().state.value
        assertEquals(JourneyResumeScreen.CONFIRMATION, reopened.resumeScreen)
        assertEquals(active.state.value.currentStepIndex, reopened.currentStepIndex)
    }

    @Test fun `reset and change destination never resurrect the old journey`() {
        started().apply { nextStep(); resetRoute() }
        assertNull(vm().state.value.route)
        started().restartRouteSelection()
        assertNull(vm().state.value.route)
        started().selectDestination("B")
        assertNull(vm().state.value.route)
    }

    @Test fun `changed survey checksum discards saved route and explains why`() {
        started().nextStep()
        val state = vm(Engine("survey-v2")).state.value
        assertNull(state.route)
        assertNotNull(state.persistenceNotice)
        assertNull(TaskJourneyStore(handle).read())
    }

    @Test fun `corrupt JSON and unsupported schema do not crash or restore a route`() {
        for (raw in listOf("{broken", "{\"version\":99,\"checkpoint\":{}}")) {
            handle[TaskJourneyStore.KEY] = raw
            val state = vm().state.value
            assertEquals(EngineStatus.READY, state.engineStatus)
            assertNull(state.route)
            assertNotNull(state.persistenceNotice)
        }
    }

    @Test fun `out of bounds and reversed progress are rejected`() {
        for ((current, progress) in listOf(99 to 99, -1 to 2, 2 to 1)) {
            val first = started()
            val saved = checkNotNull(JourneyCheckpoint.from(first.state.value))
            TaskJourneyStore(handle).write(saved.copy(currentStepIndex = current, progressStepIndex = progress))
            val state = vm().state.value
            assertNull(state.route)
            assertNotNull(state.persistenceNotice)
        }
    }

    @Test fun `temporary campus load failure preserves checkpoint for retry`() {
        started().nextStep()
        val engine = Engine().apply { failLoad = true }
        val second = vm(engine)
        assertEquals(EngineStatus.ERROR, second.state.value.engineStatus)
        assertNotNull(TaskJourneyStore(handle).read())
        engine.failLoad = false
        second.loadCampus()
        assertEquals(1, second.state.value.currentStepIndex)
        assertTrue(second.state.value.restoredJourney)
    }

    @Test fun `save failure does not crash guidance and reports inability to persist`() {
        val failingStore = object : JourneyStore {
            override fun read(): JourneyCheckpoint? = null
            override fun write(checkpoint: JourneyCheckpoint?) { throw IllegalStateException("saved state unavailable") }
        }
        val vm = vm(store = failingStore)
        vm.selectOrigin("A"); vm.selectDestination("C"); vm.findRoute(); vm.startGuidance(); vm.nextStep()
        assertEquals(1, vm.state.value.currentStepIndex)
        assertNotNull(vm.state.value.persistenceNotice)
    }

    @Test fun `new task starts at origin even if a previous task had an active route`() {
        val first = started().apply { nextStep() }
        val newTask = vm(store = TaskJourneyStore(SavedStateHandle())).state.value

        assertNull(newTask.route)
        assertNull(newTask.originId)
        assertNull(newTask.destinationId)
        assertEquals(0, newTask.currentStepIndex)
        assertFalse(newTask.restoredJourney)
        assertEquals(1, first.state.value.currentStepIndex)
    }

    @Test fun `Android restoring a background task can resume using only its saved state`() {
        val first = started().apply { nextStep() }
        val saved = checkNotNull(handle.get<String>(TaskJourneyStore.KEY))
        val restoredHandle = SavedStateHandle(mapOf(TaskJourneyStore.KEY to saved))
        val restored = vm(store = TaskJourneyStore(restoredHandle))

        assertEquals(first.state.value.route, restored.state.value.route)
        assertEquals(1, restored.state.value.currentStepIndex)
        assertEquals(JourneyResumeScreen.GUIDANCE, restored.state.value.resumeScreen)
        restored.resetRoute()
        assertFalse(restoredHandle.contains(TaskJourneyStore.KEY))
    }

    companion object {
        private fun step(number: Int, edge: String?, from: String, to: String, arrival: Boolean = false) =
            RouteStepDto(number, "Chỉ dẫn $number", if (arrival) "arrival" else "go_straight", 0.0,
                edge, from, to, listOf("Mốc $to"), number == 1, arrival, emptyList())
        private fun path(lastEdge: String = "E02") = RouteResultDto("OK", true, "A", "C", "", listOf("A", "B", "C"),
            listOf("E01", lastEdge), 0.0, 2.0, "unit", listOf(step(1, null, "A", "A"),
                step(2, "E01", "A", "B"), step(3, lastEdge, "B", "C"), step(4, null, "C", "C", true)), emptyList(), "surveyed")
    }
}

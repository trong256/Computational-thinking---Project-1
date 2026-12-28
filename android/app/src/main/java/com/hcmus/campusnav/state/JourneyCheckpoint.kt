package com.hcmus.campusnav.state

import com.hcmus.campusnav.navigation.RouteResultDto

enum class JourneyResumeScreen { CONFIRMATION, GUIDANCE, COMPLETED }

/** Navigation state for the current task only; microphone sessions and asynchronous jobs are never restored. */
data class JourneyCheckpoint(
    val dataSha256: String,
    val route: RouteResultDto,
    val currentStepIndex: Int,
    val progressStepIndex: Int,
    val blockedEdgeIds: Set<String>,
    val blockage: BlockageReport?,
    val journeyId: String?,
    val mode: JourneyMode,
    val screen: JourneyResumeScreen,
) {
    fun restoreInto(campus: JourneyState): JourneyState {
        require(dataSha256.isNotBlank() && dataSha256 == campus.dataSha256)
        require(campus.pois.any { it.id == route.originId } && campus.pois.any { it.id == route.destinationId })
        validateRoute(route)
        require(currentStepIndex in route.steps.indices && progressStepIndex in route.steps.indices)
        require(currentStepIndex <= progressStepIndex)
        blockage?.let {
            validateRoute(it.previousRoute)
            require(it.previousRoute.originId == route.originId && it.previousRoute.destinationId == route.destinationId)
            require(it.previousProgress in it.previousRoute.steps.indices)
            require(it.reportedEdgeId in blockedEdgeIds && it.reportedEdgeId in it.previousRoute.edgeIds)
        }
        val restored = campus.copy(
            originId = route.originId, destinationId = route.destinationId,
            route = route, routeStatus = route.status,
            currentStepIndex = currentStepIndex, progressStepIndex = progressStepIndex,
            blockedEdgeIds = blockedEdgeIds,
            // A killed reroute job cannot resume. Keep it paused with the existing undo action.
            blockage = blockage?.let { if (it.phase == BlockagePhase.SEARCHING) it.copy(phase = BlockagePhase.ERROR) else it },
            journeyId = journeyId, mode = mode, resumeScreen = screen, restoredJourney = true,
        )
        require(restored.hasUsableRoute)
        require(screen != JourneyResumeScreen.COMPLETED || restored.isJourneyCompleted)
        return restored
    }

    private fun validateRoute(route: RouteResultDto) {
        require(route.ok && route.originId != route.destinationId && route.steps.isNotEmpty())
        require(route.steps.all { it.instructionVi.isNotBlank() })
        require(route.nodeIds.size == route.edgeIds.size + 1)
        require(route.nodeIds.first() == route.originId && route.nodeIds.last() == route.destinationId)
    }

    companion object {
        fun from(state: JourneyState): JourneyCheckpoint? = if (state.hasUsableRoute) {
            JourneyCheckpoint(state.dataSha256, checkNotNull(state.route), state.currentStepIndex,
                state.progressStepIndex, state.blockedEdgeIds, state.blockage, state.journeyId,
                state.mode, state.resumeScreen)
        } else null
    }
}

interface JourneyStore {
    fun read(): JourneyCheckpoint?
    fun write(checkpoint: JourneyCheckpoint?)

    object None : JourneyStore {
        override fun read(): JourneyCheckpoint? = null
        override fun write(checkpoint: JourneyCheckpoint?) = Unit
    }
}

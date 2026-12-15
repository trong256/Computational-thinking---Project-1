package com.hcmus.campusnav.state

import androidx.lifecycle.SavedStateHandle
import com.hcmus.campusnav.navigation.RouteResultDto
import com.hcmus.campusnav.navigation.RouteStepDto
import org.json.JSONArray
import org.json.JSONObject

/** Android restores this handle only when recreating the same task.
 * Leaving the app in the background keeps the route. Dismissing it discards the handle.
 */
internal class TaskJourneyStore(private val state: SavedStateHandle) : JourneyStore {
    override fun read(): JourneyCheckpoint? {
        val root = JSONObject(state.get<String>(KEY) ?: return null)
        require(root.getInt("version") == 1) { "Unsupported journey version" }
        if (root.isNull("checkpoint")) return null
        return root.getJSONObject("checkpoint").let { json ->
            JourneyCheckpoint(
                json.getString("dataSha256"), decodeRoute(json.getJSONObject("route")),
                json.getInt("currentStepIndex"), json.getInt("progressStepIndex"),
                json.getJSONArray("blockedEdgeIds").strings().toSet(),
                json.optJSONObject("blockage")?.let { b ->
                    BlockageReport(BlockagePhase.valueOf(b.getString("phase")), b.getString("landmarkName"),
                        b.getString("reportedEdgeId"), decodeRoute(b.getJSONObject("previousRoute")),
                        b.getInt("previousProgress"), b.getLong("requestId"), b.getBoolean("locationConfirmed"))
                },
                json.nullableString("journeyId"), JourneyMode.valueOf(json.getString("mode")),
                JourneyResumeScreen.valueOf(json.getString("screen")),
            )
        }
    }

    override fun write(checkpoint: JourneyCheckpoint?) {
        if (checkpoint == null) {
            state.remove<String>(KEY)
            return
        }
        state[KEY] = JSONObject().put("version", 1).put("checkpoint", checkpoint.let { c ->
            JSONObject().put("dataSha256", c.dataSha256).put("route", encodeRoute(c.route))
                .put("currentStepIndex", c.currentStepIndex).put("progressStepIndex", c.progressStepIndex)
                .put("blockedEdgeIds", JSONArray(c.blockedEdgeIds.toList()))
                .put("journeyId", c.journeyId ?: JSONObject.NULL).put("mode", c.mode.name).put("screen", c.screen.name)
                .put("blockage", c.blockage?.let { b ->
                    JSONObject().put("phase", b.phase.name).put("landmarkName", b.landmarkName)
                        .put("reportedEdgeId", b.reportedEdgeId).put("previousRoute", encodeRoute(b.previousRoute))
                        .put("previousProgress", b.previousProgress).put("requestId", b.requestId)
                        .put("locationConfirmed", b.locationConfirmed)
                } ?: JSONObject.NULL)
        }).toString()
    }

    internal companion object {
        const val KEY = "active_journey"
    }

    private fun encodeRoute(r: RouteResultDto): JSONObject = JSONObject()
        .put("status", r.status).put("ok", r.ok).put("originId", r.originId).put("destinationId", r.destinationId)
        .put("messageVi", r.messageVi).put("nodeIds", JSONArray(r.nodeIds)).put("edgeIds", JSONArray(r.edgeIds))
        .put("totalDistanceM", r.totalDistanceM).put("totalCost", r.totalCost).put("costPolicy", r.costPolicy)
        .put("provisional", JSONArray(r.provisional)).put("dataProvenance", r.dataProvenance)
        .put("steps", JSONArray(r.steps.map { s ->
            JSONObject().put("stepNumber", s.stepNumber).put("instructionVi", s.instructionVi)
                .put("action", s.action).put("distanceM", s.distanceM).put("edgeId", s.edgeId ?: JSONObject.NULL)
                .put("fromId", s.fromId ?: JSONObject.NULL).put("toId", s.toId ?: JSONObject.NULL)
                .put("landmarkTexts", JSONArray(s.landmarkTexts)).put("isOrientationAnchor", s.isOrientationAnchor)
                .put("isArrivalCue", s.isArrivalCue).put("provisionalSemantics", JSONArray(s.provisionalSemantics))
        }))

    private fun decodeRoute(r: JSONObject): RouteResultDto = RouteResultDto(
        r.getString("status"), r.getBoolean("ok"), r.getString("originId"), r.getString("destinationId"),
        r.getString("messageVi"), r.getJSONArray("nodeIds").strings(), r.getJSONArray("edgeIds").strings(),
        r.getDouble("totalDistanceM"), r.getDouble("totalCost"), r.getString("costPolicy"),
        r.getJSONArray("steps").let { steps -> (0 until steps.length()).map { i ->
            val s = steps.getJSONObject(i)
            RouteStepDto(s.getInt("stepNumber"), s.getString("instructionVi"), s.getString("action"),
                s.getDouble("distanceM"), s.nullableString("edgeId"), s.nullableString("fromId"), s.nullableString("toId"),
                s.getJSONArray("landmarkTexts").strings(), s.getBoolean("isOrientationAnchor"),
                s.getBoolean("isArrivalCue"), s.getJSONArray("provisionalSemantics").strings())
        } }, r.getJSONArray("provisional").strings(), r.getString("dataProvenance"),
    )

    private fun JSONArray.strings(): List<String> = (0 until length()).map { getString(it) }
    private fun JSONObject.nullableString(key: String): String? = if (isNull(key)) null else getString(key)
}

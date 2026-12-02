package com.hcmus.campusnav.state

import android.util.AtomicFile
import com.hcmus.campusnav.navigation.RouteResultDto
import com.hcmus.campusnav.navigation.RouteStepDto
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException
import org.json.JSONArray
import org.json.JSONObject

/** Small, private, versioned snapshot. Atomic replacement also protects reset tombstones.
 * Writes finish before a navigation action returns, rather than waiting for onStop/onDestroy.
 */
class FileJourneyStore(file: File) : JourneyStore {
    private val atomicFile = AtomicFile(file)

    @Synchronized
    override fun read(): JourneyCheckpoint? {
        val bytes = try { atomicFile.readFully() } catch (_: FileNotFoundException) { return null }
        val root = JSONObject(bytes.toString(Charsets.UTF_8))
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

    @Synchronized
    override fun write(checkpoint: JourneyCheckpoint?) {
        val json = JSONObject().put("version", 1).put("checkpoint", checkpoint?.let { c ->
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
        } ?: JSONObject.NULL).toString().toByteArray(Charsets.UTF_8)
        val stream = atomicFile.startWrite()
        try {
            stream.write(json)
            atomicFile.finishWrite(stream)
            // AtomicFile may log a rename failure without throwing it to the caller.
            if (!atomicFile.readFully().contentEquals(json)) throw IOException("Journey snapshot was not committed")
        } catch (error: Exception) {
            atomicFile.failWrite(stream)
            throw error
        }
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

package com.hcmus.campusnav.navigation

import com.chaquo.python.Python
import com.hcmus.campusnav.data.CampusDataFiles
import com.hcmus.campusnav.data.CampusDataSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * Chaquopy adapter for the existing Python Navigation Core.
 *
 * This class contains transport and JSON conversion only. Route selection and
 * instruction generation remain in Python.
 */
class PythonNavigationEngine(
    private val dataSource: CampusDataSource,
    private val pythonAvailable: Boolean,
) : NavigationEngine {

    private val prepareMutex = Mutex()
    private var preparedFiles: CampusDataFiles? = null

    override suspend fun loadCampus(): CampusSnapshot = withContext(Dispatchers.IO) {
        ensurePython()
        val files = prepare()
        val raw = callBridge("list_pois", files.dataPath, files.configPath, files.provenance)
        parseCampus(raw, files)
    }

    override suspend fun findRoute(
        originId: String,
        destinationId: String,
    ): RouteResultDto = withContext(Dispatchers.IO) {
        ensurePython()
        val files = prepare()
        val raw = callBridge(
            "route",
            files.dataPath,
            files.configPath,
            originId,
            destinationId,
            files.provenance,
        )
        parseRoute(raw)
    }

    private suspend fun prepare(): CampusDataFiles = prepareMutex.withLock {
        preparedFiles ?: dataSource.prepare().also { preparedFiles = it }
    }

    private fun ensurePython() {
        if (!pythonAvailable || !Python.isStarted()) {
            throw EngineUnavailableException(
                "Python core chưa được khởi động. Kiểm tra Chaquopy và Python 3.13 trên thiết bị.",
            )
        }
    }

    private fun callBridge(function: String, vararg args: String): String {
        return try {
            val module = Python.getInstance().getModule(BRIDGE_MODULE)
            module.callAttr(function, *args).toString()
        } catch (error: Exception) {
            throw EngineDataException(
                "Không gọi được Python bridge: $function.",
                error,
            )
        }
    }

    private fun parseCampus(raw: String, files: CampusDataFiles): CampusSnapshot {
        return try {
            val root = JSONObject(raw)
            val array = root.optJSONArray("pois") ?: JSONArray()
            val pois = buildList {
                for (index in 0 until array.length()) {
                    val item = array.getJSONObject(index)
                    add(
                        PoiSummary(
                            id = item.getString("id"),
                            nameVi = item.getString("name_vi"),
                            aliases = item.optJSONArray("aliases").toStringList(),
                            zone = item.optString("zone"),
                            isPoi = item.optBoolean("is_poi", false),
                            arrivalCue = item.stringOrNull("arrival_cue"),
                        ),
                    )
                }
            }
            CampusSnapshot(
                dataLabel = files.label,
                provenance = root.optString("provenance", files.provenance),
                costPolicy = root.optString("cost_policy", "unknown"),
                pois = pois,
            )
        } catch (error: Exception) {
            throw EngineDataException(
                "Không đọc được danh sách POI từ Python.",
                error,
            )
        }
    }

    private fun parseRoute(raw: String): RouteResultDto {
        return try {
            val root = JSONObject(raw)
            val stepsArray = root.optJSONArray("steps") ?: JSONArray()
            val steps = buildList {
                for (index in 0 until stepsArray.length()) {
                    val step = stepsArray.getJSONObject(index)
                    add(
                        RouteStepDto(
                            stepNumber = step.optInt("step_number", index + 1),
                            instructionVi = step.optString("instruction_vi"),
                            action = step.optString("action"),
                            distanceM = step.optDouble("distance_m", 0.0),
                            edgeId = step.stringOrNull("edge_id"),
                            fromId = step.stringOrNull("from_id"),
                            toId = step.stringOrNull("to_id"),
                            landmarkTexts = step.optJSONArray("landmark_texts").toStringList(),
                            isOrientationAnchor = step.optBoolean("is_orientation_anchor", false),
                            isArrivalCue = step.optBoolean("is_arrival_cue", false),
                            provisionalSemantics = step
                                .optJSONArray("provisional_semantics")
                                .toStringList(),
                        ),
                    )
                }
            }
            RouteResultDto(
                status = root.optString("status"),
                ok = root.optBoolean("ok", false),
                originId = root.optString("origin_id"),
                destinationId = root.optString("destination_id"),
                messageVi = root.optString("message_vi"),
                nodeIds = root.optJSONArray("node_ids").toStringList(),
                edgeIds = root.optJSONArray("edge_ids").toStringList(),
                totalDistanceM = root.optDouble("total_distance_m", 0.0),
                totalCost = root.optDouble("total_cost", 0.0),
                costPolicy = root.optString("cost_policy", "unknown"),
                steps = steps,
                provisional = root.optJSONArray("provisional").toStringList(),
                dataProvenance = root.optString("data_provenance", "unknown"),
            )
        } catch (error: Exception) {
            throw EngineDataException(
                "Không đọc được kết quả tuyến đường từ Python.",
                error,
            )
        }
    }

    private fun JSONArray?.toStringList(): List<String> {
        if (this == null) return emptyList()
        return buildList {
            for (index in 0 until length()) {
                add(optString(index))
            }
        }
    }

    private fun JSONObject.stringOrNull(name: String): String? {
        return if (isNull(name)) null else optString(name)
    }

    companion object {
        private const val BRIDGE_MODULE = "campus_nav_android_bridge"
    }
}

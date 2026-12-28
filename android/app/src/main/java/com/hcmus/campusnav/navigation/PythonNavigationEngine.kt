package com.hcmus.campusnav.navigation

import android.util.Log
import com.chaquo.python.Python
import com.hcmus.campusnav.PythonStartupGate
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
class PythonNavigationEngine internal constructor(
    private val dataSource: CampusDataSource,
    private val pythonStartupGate: PythonStartupGate,
) : NavigationEngine {

    private val prepareMutex = Mutex()
    private var preparedFiles: CampusDataFiles? = null

    override suspend fun loadCampus(): CampusSnapshot = withContext(Dispatchers.IO) {
        ensurePython()
        val files = prepare(forceRefresh = true)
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

    override suspend fun reroute(
        joinId: String, destinationId: String, completed: List<String>, blocked: Set<String>,
    ): RouteResultDto = withContext(Dispatchers.IO) {
        ensurePython()
        val files = prepare()
        parseRoute(callBridge(
            "reroute", files.dataPath, files.configPath, joinId, destinationId, files.provenance,
            JSONArray(completed).toString(), JSONArray(blocked).toString(),
        ))
    }

    override suspend fun probeReachableDestinations(
        originId: String,
        destinationIds: List<String>,
    ): Map<String, DestinationAvailability> = withContext(Dispatchers.IO) {
        if (originId.isBlank() || destinationIds.isEmpty()) {
            return@withContext emptyMap()
        }
        ensurePython()
        val files = prepare()
        val raw = callBridge(
            "reachable_destinations",
            files.dataPath,
            files.configPath,
            originId,
            files.provenance,
        )
        parseReachability(raw, destinationIds)
    }

    private suspend fun prepare(forceRefresh: Boolean = false): CampusDataFiles =
        prepareMutex.withLock {
            if (!forceRefresh) {
                preparedFiles?.let { return@withLock it }
            }
            dataSource.prepare().also { preparedFiles = it }
        }

    private fun ensurePython() {
        if (!pythonStartupGate.ensureStarted()) {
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
            val bridgeDataSha = root.optString("data_sha256", "")
            if (
                files.dataSha256.isNotBlank() &&
                bridgeDataSha.isNotBlank() &&
                files.dataSha256 != bridgeDataSha
            ) {
                throw EngineDataException(
                    "Dữ liệu bản đồ không khớp checksum giữa bộ nhớ ứng dụng và Python core.",
                )
            }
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
            val provenance = root.optString("provenance", files.provenance)
            val costPolicy = root.optString("cost_policy", "unknown")
            val effectiveSha = bridgeDataSha.ifBlank { files.dataSha256 }
            runCatching {
                Log.d(
                    TAG,
                    "Loaded campus provenance=$provenance pois=${pois.size} " +
                        "policy=$costPolicy sha=${effectiveSha.take(12)}",
                )
            }
            CampusSnapshot(
                dataLabel = files.label,
                provenance = provenance,
                costPolicy = costPolicy,
                pois = pois,
                dataSha256 = effectiveSha,
                nodeNames = root.getJSONObject("node_names").let { names ->
                    names.keys().asSequence().associateWith { names.getString(it) }
                },
            )
        } catch (error: EngineDataException) {
            throw error
        } catch (error: Exception) {
            throw EngineDataException(
                "Không đọc được danh sách POI từ Python.",
                error,
            )
        }
    }

    private fun parseReachability(
        raw: String,
        requestedDestinationIds: List<String>,
    ): Map<String, DestinationAvailability> {
        return try {
            val root = JSONObject(raw)
            val requested = requestedDestinationIds.toSet()
            val array = root.optJSONArray("destinations") ?: JSONArray()
            buildMap {
                for (index in 0 until array.length()) {
                    val item = array.getJSONObject(index)
                    val destId = item.optString("id")
                    if (destId.isNotBlank() && destId in requested) {
                        put(
                            destId,
                            DestinationAvailability(
                                destinationId = destId,
                                reachable = item.optBoolean("reachable", false),
                                stepCount = item.optInt("step_count", 0),
                                status = item.optString("status", "NO_ROUTE"),
                            ),
                        )
                    }
                }
            }
        } catch (error: Exception) {
            throw EngineDataException(
                "Không đọc được khả năng kết nối điểm đến từ Python.",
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
        private const val TAG = "PythonNavigationEngine"
        private const val BRIDGE_MODULE = "campus_nav_android_bridge"
    }
}

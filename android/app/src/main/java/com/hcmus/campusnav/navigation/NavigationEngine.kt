package com.hcmus.campusnav.navigation

/**
 * The UI depends only on this interface. The production implementation delegates
 * to the existing Python Navigation Core; no routing algorithm is reimplemented
 * in Kotlin.
 */
interface NavigationEngine {
    suspend fun loadCampus(): CampusSnapshot

    suspend fun findRoute(originId: String, destinationId: String): RouteResultDto

    suspend fun reroute(joinId: String, destinationId: String, completed: List<String>, blocked: Set<String>): RouteResultDto =
        throw EngineDataException("Bộ định tuyến chưa hỗ trợ đổi đường.")

    suspend fun probeReachableDestinations(
        originId: String,
        destinationIds: List<String>,
    ): Map<String, DestinationAvailability> = emptyMap()
}

sealed class NavigationEngineException(
    message: String,
    cause: Throwable? = null,
) : Exception(message, cause)

class EngineUnavailableException(
    message: String,
    cause: Throwable? = null,
) : NavigationEngineException(message, cause)

class EngineDataException(
    message: String,
    cause: Throwable? = null,
) : NavigationEngineException(message, cause)

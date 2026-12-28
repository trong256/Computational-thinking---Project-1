package com.hcmus.campusnav.navigation

data class PoiSummary(
    val id: String,
    val nameVi: String,
    val aliases: List<String>,
    val zone: String,
    val isPoi: Boolean,
    val arrivalCue: String?,
)

data class CampusSnapshot(
    val dataLabel: String,
    val provenance: String,
    val costPolicy: String,
    val pois: List<PoiSummary>,
    val dataSha256: String = "",
    val nodeNames: Map<String, String> = emptyMap(),
)

data class DestinationAvailability(
    val destinationId: String,
    val reachable: Boolean,
    val stepCount: Int,
    val status: String,
)

data class RouteStepDto(
    val stepNumber: Int,
    val instructionVi: String,
    val action: String,
    val distanceM: Double,
    val edgeId: String?,
    val fromId: String?,
    val toId: String?,
    val landmarkTexts: List<String>,
    val isOrientationAnchor: Boolean,
    val isArrivalCue: Boolean,
    val provisionalSemantics: List<String>,
)

data class RouteResultDto(
    val status: String,
    val ok: Boolean,
    val originId: String,
    val destinationId: String,
    val messageVi: String,
    val nodeIds: List<String>,
    val edgeIds: List<String>,
    val totalDistanceM: Double,
    val totalCost: Double,
    val costPolicy: String,
    val steps: List<RouteStepDto>,
    val provisional: List<String>,
    val dataProvenance: String,
)

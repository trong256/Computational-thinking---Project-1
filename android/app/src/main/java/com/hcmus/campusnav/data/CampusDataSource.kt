package com.hcmus.campusnav.data

/**
 * Explicit boundary between Android and the bundled graph data.
 *
 * The current implementation is synthetic-only. A future surveyed dataset should
 * implement this interface (for example by copying a verified import into app
 * storage) without changing the Compose UI.
 */
data class CampusDataFiles(
    val dataPath: String,
    val configPath: String,
    val provenance: String,
    val label: String,
)

interface CampusDataSource {
    suspend fun prepare(): CampusDataFiles
}

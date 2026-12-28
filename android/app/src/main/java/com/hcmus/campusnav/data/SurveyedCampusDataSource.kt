package com.hcmus.campusnav.data

import android.content.Context

/**
 * Copies the real surveyed campus dataset from APK assets into app-private storage,
 * using SHA-256 content verification so APK updates refresh stale local copies.
 *
 * Real surveyed map data represents the validated physical campus survey of HCMUS (Cơ sở 1).
 * Unmeasured distances remain null in the data source, and topological routing
 * is applied for READY branches.
 */
class SurveyedCampusDataSource(
    private val context: Context,
) : CampusDataSource {

    override suspend fun prepare(): CampusDataFiles = AssetDatasetSync.prepare(
        context = context,
        provenance = PROVENANCE,
        label = LABEL,
        dataAssetName = DATA_FILE,
        configAssetName = CONFIG_FILE,
    )

    companion object {
        const val PROVENANCE = "surveyed"
        const val LABEL = "Bản đồ khảo sát thực địa ĐH Khoa học Tự nhiên (Cơ sở 1 - Nguyễn Văn Cừ)"
        const val DATA_FILE = "campus.surveyed.json"
        const val CONFIG_FILE = "routing_config.surveyed.json"
    }
}

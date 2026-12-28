package com.hcmus.campusnav.data

import android.content.Context

/**
 * Copies the synthetic fixture from APK assets into isolated app-private storage
 * using SHA-256 verification.
 *
 * The fixture is intentionally labelled as synthetic. No real campus paths,
 * distances, entrances, or accessibility facts are created here.
 */
class SyntheticCampusDataSource(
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
        const val PROVENANCE = "synthetic"
        const val LABEL = "Synthetic M1 fixture — NOT REAL CAMPUS DATA"
        const val DATA_FILE = "campus.navigation.synthetic.json"
        const val CONFIG_FILE = "routing_config.synthetic.json"
    }
}

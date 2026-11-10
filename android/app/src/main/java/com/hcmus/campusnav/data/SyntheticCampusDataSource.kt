package com.hcmus.campusnav.data

import android.content.Context
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Copies the existing synthetic fixture from APK assets into app-private storage.
 *
 * The fixture is intentionally labelled as synthetic. No real campus paths,
 * distances, entrances, or accessibility facts are created here.
 */
class SyntheticCampusDataSource(
    private val context: Context,
) : CampusDataSource {

    override suspend fun prepare(): CampusDataFiles = withContext(Dispatchers.IO) {
        val directory = File(context.filesDir, "campus/synthetic").apply { mkdirs() }
        val dataFile = File(directory, DATA_FILE)
        val configFile = File(directory, CONFIG_FILE)

        copyAsset(DATA_FILE, dataFile)
        copyAsset(CONFIG_FILE, configFile)

        CampusDataFiles(
            dataPath = dataFile.absolutePath,
            configPath = configFile.absolutePath,
            provenance = "synthetic",
            label = "Synthetic M1 fixture — NOT REAL CAMPUS DATA",
        )
    }

    private fun copyAsset(assetName: String, target: File) {
        context.assets.open(assetName).use { input ->
            target.outputStream().use { output ->
                input.copyTo(output)
            }
        }
    }

    companion object {
        const val DATA_FILE = "campus.navigation.synthetic.json"
        const val CONFIG_FILE = "routing_config.synthetic.json"
    }
}

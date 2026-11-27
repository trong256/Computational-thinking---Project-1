package com.hcmus.campusnav.data

import android.content.Context
import android.util.Log
import java.io.File
import java.io.InputStream
import java.security.MessageDigest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Explicit boundary between Android and bundled campus datasets (surveyed and synthetic).
 *
 * Each dataset variant is extracted into its own private storage directory and
 * synchronized via SHA-256 content verification so APK updates replace stale data
 * atomically without affecting user preferences or isolating boundaries.
 */
data class CampusDataFiles(
    val dataPath: String,
    val configPath: String,
    val provenance: String,
    val label: String,
    val dataSha256: String = "",
    val configSha256: String = "",
)

interface CampusDataSource {
    suspend fun prepare(): CampusDataFiles
}

internal object AssetDatasetSync {
    private const val TAG = "CampusNavDatasetSync"
    private const val SYNC_MANIFEST_FILE = ".dataset_sync.sha256"
    private val syncMutex = Mutex()

    suspend fun prepare(
        context: Context,
        provenance: String,
        label: String,
        dataAssetName: String,
        configAssetName: String,
    ): CampusDataFiles = withContext(Dispatchers.IO) {
        syncMutex.withLock {
            val directory = File(context.filesDir, "campus/$provenance").apply { mkdirs() }
            val dataFile = File(directory, dataAssetName)
            val configFile = File(directory, configAssetName)
            val manifestFile = File(directory, SYNC_MANIFEST_FILE)

            val expectedDataSha = sha256Asset(context, dataAssetName)
            val expectedConfigSha = sha256Asset(context, configAssetName)
            val expectedManifest = formatManifest(
                dataAssetName = dataAssetName,
                dataSha256 = expectedDataSha,
                configAssetName = configAssetName,
                configSha256 = expectedConfigSha,
            )

            val upToDate =
                dataFile.isFile &&
                    configFile.isFile &&
                    manifestFile.isFile &&
                    runCatching { manifestFile.readText(Charsets.UTF_8) }.getOrNull() == expectedManifest &&
                    sha256File(dataFile) == expectedDataSha &&
                    sha256File(configFile) == expectedConfigSha

            if (!upToDate) {
                syncAssetAtomically(context, dataAssetName, dataFile, expectedDataSha)
                syncAssetAtomically(context, configAssetName, configFile, expectedConfigSha)
                writeTextAtomically(manifestFile, expectedManifest)
            }

            runCatching {
                Log.d(
                    TAG,
                    "Prepared $provenance dataset (updatedFromApk=${!upToDate}, " +
                        "dataSha256=${expectedDataSha.take(12)}, " +
                        "configSha256=${expectedConfigSha.take(12)}, path=${dataFile.absolutePath})",
                )
            }

            CampusDataFiles(
                dataPath = dataFile.absolutePath,
                configPath = configFile.absolutePath,
                provenance = provenance,
                label = label,
                dataSha256 = expectedDataSha,
                configSha256 = expectedConfigSha,
            )
        }
    }

    private fun syncAssetAtomically(
        context: Context,
        assetName: String,
        target: File,
        expectedSha256: String,
    ) {
        val parent = target.parentFile ?: error("Missing parent directory for ${target.path}")
        parent.mkdirs()
        val tempFile = File(parent, "${target.name}.tmp")
        if (tempFile.exists()) {
            tempFile.delete()
        }

        val actualSha256 = try {
            val digest = MessageDigest.getInstance("SHA-256")
            context.assets.open(assetName).use { input ->
                tempFile.outputStream().use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        if (read > 0) {
                            digest.update(buffer, 0, read)
                            output.write(buffer, 0, read)
                        }
                    }
                    output.flush()
                    runCatching { output.fd.sync() }
                }
            }
            digest.toHex()
        } catch (error: Exception) {
            tempFile.delete()
            throw error
        }

        if (actualSha256 != expectedSha256) {
            tempFile.delete()
            error("Checksum mismatch while copying asset $assetName")
        }

        replaceTargetAtomically(tempFile, target)
        val persistedSha256 = sha256File(target)
        if (persistedSha256 != expectedSha256) {
            error("Persisted dataset checksum mismatch for ${target.name}")
        }
    }

    private fun writeTextAtomically(target: File, content: String) {
        val parent = target.parentFile ?: error("Missing parent directory for ${target.path}")
        parent.mkdirs()
        val tempFile = File(parent, "${target.name}.tmp")
        if (tempFile.exists()) {
            tempFile.delete()
        }
        try {
            tempFile.outputStream().use { output ->
                output.write(content.toByteArray(Charsets.UTF_8))
                output.flush()
                runCatching { output.fd.sync() }
            }
            replaceTargetAtomically(tempFile, target)
        } catch (error: Exception) {
            tempFile.delete()
            throw error
        }
    }

    private fun replaceTargetAtomically(tempFile: File, target: File) {
        if (tempFile.renameTo(target)) {
            return
        }
        if (target.exists() && target.delete() && tempFile.renameTo(target)) {
            return
        }
        tempFile.inputStream().use { input ->
            target.outputStream().use { output ->
                input.copyTo(output)
                output.flush()
                runCatching { output.fd.sync() }
            }
        }
        tempFile.delete()
    }

    private fun sha256Asset(context: Context, assetName: String): String {
        return context.assets.open(assetName).use { it.sha256Hex() }
    }

    private fun sha256File(file: File): String {
        return file.inputStream().use { it.sha256Hex() }
    }

    private fun InputStream.sha256Hex(): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(16 * 1024)
        while (true) {
            val read = read(buffer)
            if (read < 0) break
            if (read > 0) {
                digest.update(buffer, 0, read)
            }
        }
        return digest.toHex()
    }

    private fun MessageDigest.toHex(): String {
        return digest().joinToString("") { byte -> "%02x".format(byte) }
    }

    private fun formatManifest(
        dataAssetName: String,
        dataSha256: String,
        configAssetName: String,
        configSha256: String,
    ): String = "$dataAssetName=$dataSha256\n$configAssetName=$configSha256\n"
}

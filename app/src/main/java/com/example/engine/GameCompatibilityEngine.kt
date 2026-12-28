package com.example.engine

import android.os.Build
import com.example.data.local.CompatibilityReportEntity
import com.example.data.local.ImportedAssetEntity

/**
 * Genuine Free Fire & Free Fire MAX compatibility evaluator based on real device hardware,
 * PackageManager inspection, imported OBB/APK vault records, and Google Services status.
 */
class GameCompatibilityEngine(
    private val packageDiscovery: PackageDiscoveryEngine,
    private val googleServices: GoogleServicesCompatLayer,
    private val resourceEngine: ResourceOptimizationEngine,
    private val storageManager: VirtualStorageManager
) {
    data class GameTarget(
        val packageName: String,
        val displayName: String,
        val minRamBytes: Long,
        val recommendedFreeStorageBytes: Long
    )

    val primaryTargets = listOf(
        GameTarget(
            packageName = "com.dts.freefireth",
            displayName = "Free Fire",
            minRamBytes = 2L * 1024 * 1024 * 1024,
            recommendedFreeStorageBytes = 3L * 1024 * 1024 * 1024
        ),
        GameTarget(
            packageName = "com.dts.freefiremax",
            displayName = "Free Fire MAX",
            minRamBytes = 4L * 1024 * 1024 * 1024,
            recommendedFreeStorageBytes = 5L * 1024 * 1024 * 1024
        )
    )

    fun evaluateTarget(
        target: GameTarget,
        importedAssets: List<ImportedAssetEntity>
    ): CompatibilityReportEntity {
        val hostInfo = packageDiscovery.getAppInfo(target.packageName)
        val gmsReport = googleServices.inspect()
        val resources = resourceEngine.captureSnapshot(storageManager.workspaceRoot)

        val matchingMainObb = importedAssets.firstOrNull {
            it.assetType == "OBB_MAIN" && it.packageName.equals(target.packageName, ignoreCase = true)
        }
        val matchingPatchObb = importedAssets.firstOrNull {
            it.assetType == "OBB_PATCH" && it.packageName.equals(target.packageName, ignoreCase = true)
        }
        val matchingApk = importedAssets.firstOrNull {
            it.assetType == "APK" && it.packageName.equals(target.packageName, ignoreCase = true)
        }

        val deviceAbis = Build.SUPPORTED_ABIS.toList()
        val abiMatch = when {
            matchingApk != null && matchingApk.detectedAbis.isNotBlank() ->
                matchingApk.detectedAbis.split(",").map { it.trim() }.any { it in deviceAbis }
            else -> deviceAbis.any { it == "arm64-v8a" || it == "armeabi-v7a" }
        }

        val ramStatus = when {
            resources.totalRamBytes <= 0L -> "Unable to read RAM"
            resources.isLowMemory -> "Low memory warning active"
            resources.totalRamBytes >= target.minRamBytes -> "PASS (${resources.totalRamBytes / (1024 * 1024)} MB total)"
            else -> "LOW (${resources.totalRamBytes / (1024 * 1024)} MB < recommended ${target.minRamBytes / (1024 * 1024)} MB)"
        }

        val storageStatus = when {
            resources.internalStorageFreeBytes >= target.recommendedFreeStorageBytes ->
                "PASS (${resources.internalStorageFreeBytes / (1024 * 1024 * 1024)} GB free)"
            else ->
                "LOW (${resources.internalStorageFreeBytes / (1024 * 1024)} MB free)"
        }

        val gmsStatus = when {
            gmsReport.playServices.installed && gmsReport.playServices.enabled ->
                "READY (v${gmsReport.playServices.versionName ?: "installed"})"
            gmsReport.playServices.installed ->
                "DISABLED"
            else ->
                "UNAVAILABLE"
        }

        val obbMainStatus = when {
            matchingMainObb != null -> "IMPORTED (${matchingMainObb.validationStatus})"
            hostInfo != null -> "Managed by host installation"
            else -> "Not imported in vault"
        }

        val obbPatchStatus = when {
            matchingPatchObb != null -> "IMPORTED (${matchingPatchObb.validationStatus})"
            hostInfo != null -> "Managed by host installation"
            else -> "Optional / Not imported"
        }

        val overall = when {
            !abiMatch -> "UNSUPPORTED"
            hostInfo != null && gmsReport.playServices.installed && gmsReport.playServices.enabled &&
                !resources.isLowMemory && resources.internalStorageFreeBytes >= target.recommendedFreeStorageBytes -> "READY"
            hostInfo != null || matchingApk != null -> "PARTIAL"
            else -> "MISSING"
        }

        val notes = buildList {
            if (hostInfo != null) {
                add("Host install detected: v${hostInfo.versionName} (${hostInfo.versionCode}). Safe direct launch available.")
            } else {
                add("${target.displayName} is not currently installed on this host device.")
            }
            if (matchingApk != null) {
                add("Vault APK detected: ${matchingApk.fileName} (${matchingApk.validationStatus}).")
            }
            if (!abiMatch) {
                add("Device ABIs (${deviceAbis.joinToString()}) do not match game binaries.")
            }
            add("Anti-cheat policy: in-process repackaged cloning is unsupported; use host install or OS Work Profile for safe play.")
        }.joinToString(" ")

        return CompatibilityReportEntity(
            targetPackage = target.packageName,
            targetLabel = target.displayName,
            overallStatus = overall,
            hostInstalled = hostInfo != null,
            detectedVersion = hostInfo?.versionName ?: matchingApk?.versionName,
            obbMainStatus = obbMainStatus,
            obbPatchStatus = obbPatchStatus,
            abiMatch = abiMatch,
            gmsStatus = gmsStatus,
            ramStatus = ramStatus,
            storageStatus = storageStatus,
            openglEsVersion = resources.openglEsVersion,
            summaryNotes = notes,
            scannedAt = System.currentTimeMillis()
        )
    }
}

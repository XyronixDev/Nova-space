package com.example.data.repository

import android.net.Uri
import com.example.data.local.ActivityEventEntity
import com.example.data.local.AuthorizedFolderEntity
import com.example.data.local.CompatibilityReportEntity
import com.example.data.local.CrashLogEntity
import com.example.data.local.ImportedAssetEntity
import com.example.data.local.NexusDatabase
import com.example.data.local.PerformanceProfile
import com.example.data.local.PreferencesStore
import com.example.data.local.ThemeMode
import com.example.data.local.UserPreferences
import com.example.data.local.VirtualInstanceEntity
import com.example.engine.ApkInspectorEngine
import com.example.engine.DeviceResourceSnapshot
import com.example.engine.GameCompatibilityEngine
import com.example.engine.GoogleServicesCompatLayer
import com.example.engine.GoogleServicesReport
import com.example.engine.HostAppInfo
import com.example.engine.KeystoreVaultManager
import com.example.engine.PackageDiscoveryEngine
import com.example.engine.ResourceOptimizationEngine
import com.example.engine.VirtualStorageManager
import com.example.engine.VirtualizationCapabilityReport
import com.example.engine.VirtualizationCore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

class NexusRepository(
    private val database: NexusDatabase,
    private val preferencesStore: PreferencesStore,
    private val storageManager: VirtualStorageManager,
    private val apkInspector: ApkInspectorEngine,
    private val packageDiscovery: PackageDiscoveryEngine,
    private val keystoreVault: KeystoreVaultManager,
    private val virtualizationCore: VirtualizationCore,
    private val gameCompatibility: GameCompatibilityEngine,
    private val googleServices: GoogleServicesCompatLayer,
    private val resourceEngine: ResourceOptimizationEngine,
    private val deviceInfoHelper: com.example.engine.DeviceInfoHelper
) {
    val instances: Flow<List<VirtualInstanceEntity>> = database.virtualInstanceDao().observeAll()
    val importedAssets: Flow<List<ImportedAssetEntity>> = database.importedAssetDao().observeAll()
    val authorizedFolders: Flow<List<AuthorizedFolderEntity>> = database.authorizedFolderDao().observeAll()
    val recentActivity: Flow<List<ActivityEventEntity>> = database.activityEventDao().observeRecent()
    val crashLogs: Flow<List<CrashLogEntity>> = database.crashLogDao().observeAll()
    val compatibilityReports: Flow<List<CompatibilityReportEntity>> = database.compatibilityReportDao().observeAll()
    val userPreferences: Flow<UserPreferences> = preferencesStore.preferencesFlow

    suspend fun logEvent(category: String, title: String, detail: String, severity: String = "INFO") {
        database.activityEventDao().insert(
            ActivityEventEntity(
                category = category,
                title = title,
                detail = detail,
                severity = severity,
                timestamp = System.currentTimeMillis()
            )
        )
    }

    suspend fun createWorkspaceInstance(
        hostApp: HostAppInfo,
        isLandscapePreferred: Boolean
    ): Result<VirtualInstanceEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val prefs = preferencesStore.preferencesFlow.first()
            val nextIdx = database.virtualInstanceDao().getMaxIndex(hostApp.packageName) + 1
            val instanceId = UUID.randomUUID().toString()
            val sandboxDir = storageManager.createInstanceSandbox(instanceId)
            val caps = virtualizationCore.probeCapabilities()
            val isolationMode = if (caps.isWorkProfileActive) {
                "OS Work Profile + App Sandbox"
            } else {
                "App-Private Isolated Workspace"
            }

            val manifestJson = virtualizationCore.buildManifestJson(
                instanceId = instanceId,
                displayName = hostApp.label,
                packageName = hostApp.packageName,
                instanceIndex = nextIdx,
                isolationMode = isolationMode,
                isGame = hostApp.isGame
            )
            val sealed = keystoreVault.seal(manifestJson, prefs.encryptManifests)
            storageManager.writeManifestFile(sandboxDir, sealed.encoded)
            val usedBytes = storageManager.calculateDirectoryBytes(sandboxDir.absolutePath)

            val compatStatus = when {
                hostApp.packageName in PackageDiscoveryEngine.FREE_FIRE_PACKAGES -> "HOST_LAUNCH_ONLY"
                hostApp.canLaunch -> "HOST_READY"
                else -> "METADATA_ONLY"
            }
            val compatNotes = when {
                hostApp.packageName in PackageDiscoveryEngine.FREE_FIRE_PACKAGES ->
                    "Isolated config workspace created. Game launches directly via host install to satisfy anti-cheat & Play Integrity."
                hostApp.canLaunch ->
                    "Isolated data/config container provisioned with manifest sealing. Launches host Activity safely."
                else ->
                    "No launchable Activity reported by PackageManager."
            }

            val entity = VirtualInstanceEntity(
                id = instanceId,
                displayName = hostApp.label,
                packageName = hostApp.packageName,
                instanceIndex = nextIdx,
                versionName = hostApp.versionName,
                versionCode = hostApp.versionCode,
                isGame = hostApp.isGame,
                sandboxPath = sandboxDir.absolutePath,
                hostInstalled = true,
                isolationMode = isolationMode,
                compatibilityStatus = compatStatus,
                compatibilityNotes = compatNotes,
                storageUsedBytes = usedBytes,
                isLandscapePreferred = isLandscapePreferred || hostApp.isGame,
                isManifestEncrypted = sealed.encryptedWithKeystore,
                lastLaunchedAt = null,
                createdAt = System.currentTimeMillis()
            )
            database.virtualInstanceDao().upsert(entity)
            logEvent(
                category = if (hostApp.isGame) "GAME" else "WORKSPACE",
                title = "Workspace #${nextIdx} created for ${hostApp.label}",
                detail = "${hostApp.packageName} • Keystore sealed: ${sealed.encryptedWithKeystore}",
                severity = "SUCCESS"
            )
            entity
        }
    }

    suspend fun deleteInstance(instance: VirtualInstanceEntity): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            storageManager.deleteInstanceSandbox(instance.id)
            database.virtualInstanceDao().deleteById(instance.id)
            logEvent(
                category = "WORKSPACE",
                title = "Removed ${instance.displayName} #${instance.instanceIndex}",
                detail = "Sandbox directory deleted and registry updated.",
                severity = "INFO"
            )
        }
    }

    suspend fun launchInstance(instance: VirtualInstanceEntity): Result<Unit> = withContext(Dispatchers.IO) {
        val launchResult = packageDiscovery.launchHostApp(instance.packageName)
        if (launchResult.isSuccess) {
            database.virtualInstanceDao().markLaunched(instance.id, System.currentTimeMillis())
            logEvent(
                category = if (instance.isGame) "GAME" else "WORKSPACE",
                title = "Launched ${instance.displayName}",
                detail = "Opened via host PackageManager intent (${instance.packageName}).",
                severity = "SUCCESS"
            )
        } else {
            val reason = launchResult.exceptionOrNull()?.message ?: "Package unavailable"
            logEvent(
                category = "SYSTEM",
                title = "Launch failed: ${instance.displayName}",
                detail = reason,
                severity = "ERROR"
            )
        }
        launchResult
    }

    suspend fun importAssetFromUri(
        uri: Uri,
        onProgress: (Float) -> Unit
    ): Result<ImportedAssetEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val prefs = preferencesStore.preferencesFlow.first()
            val imported = storageManager.importDocumentFromSaf(uri, onProgress).getOrThrow()
            val hash = if (prefs.autoVerifySha256) apkInspector.computeSha256(imported.localFile) else ""
            val existingDup = if (hash.isNotBlank()) database.importedAssetDao().findByHash(hash) else null
            val inspection = apkInspector.inspectLocalFile(imported.localFile, imported.fileName)

            val entity = ImportedAssetEntity(
                id = imported.id,
                fileName = imported.fileName,
                assetType = inspection.assetType,
                sourceUri = imported.sourceUri,
                localPath = imported.localFile.absolutePath,
                sizeBytes = imported.sizeBytes,
                sha256Hash = hash,
                packageName = inspection.packageName,
                versionName = inspection.versionName,
                versionCode = inspection.versionCode,
                detectedAbis = inspection.detectedAbis.joinToString(", "),
                hasUnityEngine = inspection.hasUnityEngine,
                hasIl2CppMetadata = inspection.hasIl2CppMetadata,
                validationStatus = if (existingDup != null) "DUPLICATE" else inspection.validationStatus,
                validationDetails = if (existingDup != null) {
                    "Matches SHA-256 of existing asset '${existingDup.fileName}'. ${inspection.validationDetails}"
                } else {
                    inspection.validationDetails
                },
                isDuplicate = existingDup != null,
                importedAt = System.currentTimeMillis()
            )
            database.importedAssetDao().upsert(entity)
            logEvent(
                category = "STORAGE",
                title = "Imported ${imported.fileName}",
                detail = "${inspection.assetType} • ${entity.validationStatus}",
                severity = when (entity.validationStatus) {
                    "VALID" -> "SUCCESS"
                    "INVALID" -> "ERROR"
                    else -> "WARNING"
                }
            )
            entity
        }
    }

    suspend fun verifyAssetIntegrity(asset: ImportedAssetEntity): Result<ImportedAssetEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val file = File(asset.localPath)
            if (!file.exists()) {
                val broken = asset.copy(
                    validationStatus = "INVALID",
                    validationDetails = "File missing from app-private vault."
                )
                database.importedAssetDao().upsert(broken)
                error("File no longer exists in vault.")
            }
            val recomputed = apkInspector.computeSha256(file)
            val hashMatched = asset.sha256Hash.isBlank() || asset.sha256Hash == recomputed
            val inspection = apkInspector.inspectLocalFile(file, asset.fileName)
            val updated = asset.copy(
                sha256Hash = recomputed,
                validationStatus = if (hashMatched) inspection.validationStatus else "INVALID",
                validationDetails = if (hashMatched) {
                    "SHA-256 verified OK. ${inspection.validationDetails}"
                } else {
                    "Hash mismatch detected! File contents changed since import."
                }
            )
            database.importedAssetDao().upsert(updated)
            logEvent(
                category = "STORAGE",
                title = "Verified ${asset.fileName}",
                detail = if (hashMatched) "SHA-256 integrity intact." else "SHA-256 mismatch detected!",
                severity = if (hashMatched) "SUCCESS" else "ERROR"
            )
            updated
        }
    }

    suspend fun deleteAsset(asset: ImportedAssetEntity): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            storageManager.deleteLocalAssetFile(asset.localPath)
            database.importedAssetDao().deleteById(asset.id)
            logEvent(
                category = "STORAGE",
                title = "Deleted ${asset.fileName}",
                detail = "Removed from local asset vault.",
                severity = "INFO"
            )
        }
    }

    suspend fun purgeDuplicateAssets(): Int = withContext(Dispatchers.IO) {
        val dupes = database.importedAssetDao().getDuplicates()
        dupes.forEach {
            storageManager.deleteLocalAssetFile(it.localPath)
            database.importedAssetDao().deleteById(it.id)
        }
        if (dupes.isNotEmpty()) {
            logEvent(
                category = "STORAGE",
                title = "Purged ${dupes.size} duplicate file(s)",
                detail = "Reclaimed duplicate vault entries identified by SHA-256.",
                severity = "SUCCESS"
            )
        }
        dupes.size
    }

    suspend fun authorizeAndScanFolder(treeUri: Uri): Result<AuthorizedFolderEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val summary = storageManager.scanAuthorizedTree(treeUri).getOrThrow()
            val entity = AuthorizedFolderEntity(
                uri = treeUri.toString(),
                displayName = summary.displayName,
                detectedApkCount = summary.apkCount,
                detectedObbCount = summary.obbCount,
                totalFileCount = summary.totalFiles,
                lastScannedAt = System.currentTimeMillis()
            )
            database.authorizedFolderDao().upsert(entity)
            logEvent(
                category = "STORAGE",
                title = "Authorized folder: ${summary.displayName}",
                detail = "${summary.apkCount} APK, ${summary.obbCount} OBB, ${summary.totalFiles} total entries.",
                severity = "SUCCESS"
            )
            entity
        }
    }

    suspend fun removeAuthorizedFolder(uri: String) = withContext(Dispatchers.IO) {
        database.authorizedFolderDao().deleteByUri(uri)
    }

    suspend fun refreshGameCompatibilityReports(): List<CompatibilityReportEntity> = withContext(Dispatchers.IO) {
        val assets = database.importedAssetDao().observeAll().first()
        val reports = gameCompatibility.primaryTargets.map { target ->
            gameCompatibility.evaluateTarget(target, assets).also {
                database.compatibilityReportDao().upsert(it)
            }
        }
        logEvent(
            category = "GAME",
            title = "Compatibility scan completed",
            detail = reports.joinToString(" • ") { "${it.targetLabel}: ${it.overallStatus}" },
            severity = "INFO"
        )
        reports
    }

    suspend fun discoverHostApps(): List<HostAppInfo> = withContext(Dispatchers.IO) {
        packageDiscovery.getLaunchableApps()
    }

    suspend fun launchHostPackage(packageName: String): Result<Unit> = withContext(Dispatchers.IO) {
        val res = packageDiscovery.launchHostApp(packageName)
        if (res.isSuccess) {
            logEvent("GAME", "Direct host launch", "Started $packageName", "SUCCESS")
        } else {
            logEvent("GAME", "Direct launch unavailable", res.exceptionOrNull()?.message ?: packageName, "WARNING")
        }
        res
    }

    fun openSystemAppInfo(packageName: String): Result<Unit> = packageDiscovery.openAppSettings(packageName)

    suspend fun captureResources(): DeviceResourceSnapshot = withContext(Dispatchers.IO) {
        resourceEngine.captureSnapshot(storageManager.workspaceRoot)
    }

    suspend fun reclaimCache(): Long = withContext(Dispatchers.IO) {
        val freed = resourceEngine.reclaimAppCache()
        logEvent(
            category = "SYSTEM",
            title = "Cache cleanup completed",
            detail = "Reclaimed $freed bytes from in-app cache directory.",
            severity = "SUCCESS"
        )
        freed
    }

    fun inspectGoogleServices(): GoogleServicesReport = googleServices.inspect()

    fun probeVirtualizationCapabilities(): VirtualizationCapabilityReport = virtualizationCore.probeCapabilities()

    fun getPersistedSafGrantCount(): Int = storageManager.persistedReadPermissionCount()

    suspend fun clearActivityLogs() = database.activityEventDao().clearAll()

    suspend fun clearCrashLogs() = database.crashLogDao().clearAll()

    suspend fun setThemeMode(mode: ThemeMode) = preferencesStore.setThemeMode(mode)
    suspend fun setPerformanceProfile(profile: PerformanceProfile) = preferencesStore.setPerformanceProfile(profile)
    suspend fun setAutoVerifySha256(enabled: Boolean) = preferencesStore.setAutoVerifySha256(enabled)
    suspend fun setEncryptManifests(enabled: Boolean) = preferencesStore.setEncryptManifests(enabled)
    suspend fun setPreferLandscape(enabled: Boolean) = preferencesStore.setPreferLandscape(enabled)
    suspend fun setShowTechnicalNotices(enabled: Boolean) = preferencesStore.setShowTechnicalNotices(enabled)
    suspend fun setShowGoogleSuiteCard(enabled: Boolean) = preferencesStore.setShowGoogleSuiteCard(enabled)

    suspend fun setSecretInstance(instanceId: String, hidden: Boolean) {
        preferencesStore.setSecretInstance(instanceId, hidden)
        logEvent(
            category = "WORKSPACE",
            title = if (hidden) "Moved clone to Secret Zone" else "Restored clone from Secret Zone",
            detail = "Workspace ID ${instanceId.take(8)}… updated.",
            severity = "INFO"
        )
    }

    suspend fun setSecretPin(pin: String) {
        preferencesStore.setSecretPin(pin)
        logEvent(
            category = "SYSTEM",
            title = "Secret Zone PIN updated",
            detail = "Salted SHA-256 PIN digest saved locally in DataStore.",
            severity = "SUCCESS"
        )
    }

    fun verifySecretPin(pin: String, prefs: UserPreferences): Boolean = preferencesStore.verifyPin(pin, prefs)

    fun getDeviceSpecs(
        resources: DeviceResourceSnapshot?,
        capabilities: VirtualizationCapabilityReport?
    ): List<com.example.engine.RealDeviceSpec> = deviceInfoHelper.collectSpecs(resources, capabilities)

    fun openSystemAddGoogleAccount(): Result<Unit> = deviceInfoHelper.openSystemAddGoogleAccount()

    fun openGooglePlayStore(): Result<Unit> = deviceInfoHelper.openGooglePlayStore()

    suspend fun killAllCloneCaches(): Long = withContext(Dispatchers.IO) {
        val freed = resourceEngine.reclaimAppCache()
        logEvent(
            category = "SYSTEM",
            title = "Killed clone caches & refreshed spaces",
            detail = "Reclaimed $freed bytes from in-app cache.",
            severity = "SUCCESS"
        )
        freed
    }
}

package com.example.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.Formatters
import com.example.data.local.ActivityEventEntity
import com.example.data.local.AuthorizedFolderEntity
import com.example.data.local.CompatibilityReportEntity
import com.example.data.local.CrashLogEntity
import com.example.data.local.ImportedAssetEntity
import com.example.data.local.PerformanceProfile
import com.example.data.local.ThemeMode
import com.example.data.local.UserPreferences
import com.example.data.local.VirtualInstanceEntity
import com.example.data.repository.NexusRepository
import com.example.engine.DeviceResourceSnapshot
import com.example.engine.GoogleServicesReport
import com.example.engine.HostAppInfo
import com.example.engine.VirtualizationCapabilityReport
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ImportProgressState(
    val isImporting: Boolean = false,
    val currentFileName: String = "",
    val progress: Float = 0f
)

class NexusViewModel(
    private val repository: NexusRepository
) : ViewModel() {

    private val _toastMessage = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastMessage: SharedFlow<String> = _toastMessage.asSharedFlow()

    private val safeHandler = CoroutineExceptionHandler { _, throwable ->
        _toastMessage.tryEmit(throwable.message ?: "Unexpected error handled safely")
    }

    val instances: StateFlow<List<VirtualInstanceEntity>> = repository.instances
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val importedAssets: StateFlow<List<ImportedAssetEntity>> = repository.importedAssets
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val authorizedFolders: StateFlow<List<AuthorizedFolderEntity>> = repository.authorizedFolders
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentActivity: StateFlow<List<ActivityEventEntity>> = repository.recentActivity
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val crashLogs: StateFlow<List<CrashLogEntity>> = repository.crashLogs
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val compatibilityReports: StateFlow<List<CompatibilityReportEntity>> = repository.compatibilityReports
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val preferences: StateFlow<UserPreferences> = repository.userPreferences
        .catch { emit(UserPreferences()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPreferences())

    private val _resources = MutableStateFlow<DeviceResourceSnapshot?>(null)
    val resources: StateFlow<DeviceResourceSnapshot?> = _resources.asStateFlow()

    private val _hostApps = MutableStateFlow<List<HostAppInfo>>(emptyList())
    val hostApps: StateFlow<List<HostAppInfo>> = _hostApps.asStateFlow()

    private val _isScanningHostApps = MutableStateFlow(false)
    val isScanningHostApps: StateFlow<Boolean> = _isScanningHostApps.asStateFlow()

    private val _googleServicesReport = MutableStateFlow<GoogleServicesReport?>(null)
    val googleServicesReport: StateFlow<GoogleServicesReport?> = _googleServicesReport.asStateFlow()

    private val _capabilities = MutableStateFlow<VirtualizationCapabilityReport?>(null)
    val capabilities: StateFlow<VirtualizationCapabilityReport?> = _capabilities.asStateFlow()

    private val _importState = MutableStateFlow(ImportProgressState())
    val importState: StateFlow<ImportProgressState> = _importState.asStateFlow()

    private val _isScanningGames = MutableStateFlow(false)
    val isScanningGames: StateFlow<Boolean> = _isScanningGames.asStateFlow()

    private val _persistedSafCount = MutableStateFlow(0)
    val persistedSafCount: StateFlow<Int> = _persistedSafCount.asStateFlow()

    init {
        refreshSystemDiagnostics()
        runGameCompatibilityScan()
        refreshHostApps()
    }

    private fun safeLaunch(block: suspend () -> Unit) {
        viewModelScope.launch(safeHandler) { block() }
    }

    fun refreshSystemDiagnostics() {
        safeLaunch {
            runCatching {
                _resources.value = repository.captureResources()
                _googleServicesReport.value = repository.inspectGoogleServices()
                _capabilities.value = repository.probeVirtualizationCapabilities()
                _persistedSafCount.value = repository.getPersistedSafGrantCount()
            }.onFailure {
                _toastMessage.tryEmit("Diagnostics refresh error: ${it.message}")
            }
        }
    }

    fun refreshHostApps() {
        safeLaunch {
            _isScanningHostApps.value = true
            try {
                _hostApps.value = repository.discoverHostApps()
            } catch (t: Throwable) {
                _toastMessage.tryEmit("App scan failed: ${t.message}")
            } finally {
                _isScanningHostApps.value = false
            }
        }
    }

    fun createInstance(hostApp: HostAppInfo) {
        safeLaunch {
            val landscape = preferences.value.preferLandscapeForGames && hostApp.isGame
            repository.createWorkspaceInstance(hostApp, landscape)
                .onSuccess {
                    runCatching { _resources.value = repository.captureResources() }
                    _toastMessage.tryEmit("Created ${it.displayName} #${it.instanceIndex} workspace")
                }
                .onFailure {
                    _toastMessage.tryEmit("Failed to create workspace: ${it.message}")
                }
        }
    }

    fun deleteInstance(instance: VirtualInstanceEntity) {
        safeLaunch {
            repository.deleteInstance(instance)
                .onSuccess {
                    runCatching { _resources.value = repository.captureResources() }
                    _toastMessage.tryEmit("Deleted ${instance.displayName} #${instance.instanceIndex}")
                }
                .onFailure {
                    _toastMessage.tryEmit("Delete failed: ${it.message}")
                }
        }
    }

    fun launchInstance(instance: VirtualInstanceEntity) {
        safeLaunch {
            repository.launchInstance(instance)
                .onSuccess { _toastMessage.tryEmit("Launching ${instance.displayName}…") }
                .onFailure { _toastMessage.tryEmit(it.message ?: "Unable to launch app") }
        }
    }

    fun launchHostPackage(packageName: String, label: String) {
        safeLaunch {
            repository.launchHostPackage(packageName)
                .onSuccess { _toastMessage.tryEmit("Launching $label…") }
                .onFailure { _toastMessage.tryEmit("$label is not installed on this device.") }
        }
    }

    fun openSystemAppInfo(packageName: String) {
        repository.openSystemAppInfo(packageName)
            .onFailure { _toastMessage.tryEmit("Cannot open app details: ${it.message}") }
    }

    fun importSafDocument(uri: Uri) {
        safeLaunch {
            _importState.value = ImportProgressState(isImporting = true, currentFileName = "Importing…", progress = 0.05f)
            val result = try {
                repository.importAssetFromUri(uri) { progress ->
                    _importState.value = _importState.value.copy(progress = progress)
                }
            } finally {
                _importState.value = ImportProgressState()
            }
            runCatching {
                _persistedSafCount.value = repository.getPersistedSafGrantCount()
                _resources.value = repository.captureResources()
            }
            result.onSuccess { asset ->
                val statusMsg = if (asset.isDuplicate) "Duplicate detected" else asset.validationStatus
                _toastMessage.tryEmit("Imported ${asset.fileName} ($statusMsg)")
                runGameCompatibilityScan()
            }.onFailure {
                _toastMessage.tryEmit("Import failed: ${it.message}")
            }
        }
    }

    fun authorizeSafFolder(treeUri: Uri) {
        safeLaunch {
            repository.authorizeAndScanFolder(treeUri)
                .onSuccess { folder ->
                    runCatching { _persistedSafCount.value = repository.getPersistedSafGrantCount() }
                    _toastMessage.tryEmit("Scanned ${folder.displayName}: ${folder.detectedApkCount} APK, ${folder.detectedObbCount} OBB")
                }
                .onFailure {
                    _toastMessage.tryEmit("Folder scan failed: ${it.message}")
                }
        }
    }

    fun removeAuthorizedFolder(uri: String) {
        safeLaunch {
            runCatching { repository.removeAuthorizedFolder(uri) }
                .onSuccess { _toastMessage.tryEmit("Folder removed from registry") }
                .onFailure { _toastMessage.tryEmit("Failed to remove folder: ${it.message}") }
        }
    }

    fun verifyAsset(asset: ImportedAssetEntity) {
        safeLaunch {
            repository.verifyAssetIntegrity(asset)
                .onSuccess { _toastMessage.tryEmit("${it.fileName}: ${it.validationStatus}") }
                .onFailure { _toastMessage.tryEmit("Verification failed: ${it.message}") }
        }
    }

    fun deleteAsset(asset: ImportedAssetEntity) {
        safeLaunch {
            repository.deleteAsset(asset)
                .onSuccess {
                    runCatching { _resources.value = repository.captureResources() }
                    _toastMessage.tryEmit("Removed ${asset.fileName}")
                    runGameCompatibilityScan()
                }
                .onFailure { _toastMessage.tryEmit("Delete failed: ${it.message}") }
        }
    }

    fun purgeDuplicates() {
        safeLaunch {
            runCatching { repository.purgeDuplicateAssets() }
                .onSuccess { count ->
                    runCatching { _resources.value = repository.captureResources() }
                    _toastMessage.tryEmit(
                        if (count > 0) "Purged $count duplicate file(s)" else "No duplicate files found"
                    )
                }
                .onFailure { _toastMessage.tryEmit("Purge failed: ${it.message}") }
        }
    }

    fun runGameCompatibilityScan() {
        safeLaunch {
            _isScanningGames.value = true
            try {
                repository.refreshGameCompatibilityReports()
                _googleServicesReport.value = repository.inspectGoogleServices()
                _resources.value = repository.captureResources()
            } catch (t: Throwable) {
                _toastMessage.tryEmit("Compatibility scan error: ${t.message}")
            } finally {
                _isScanningGames.value = false
            }
        }
    }

    fun reclaimCache() {
        safeLaunch {
            runCatching { repository.reclaimCache() }
                .onSuccess { freed ->
                    runCatching { _resources.value = repository.captureResources() }
                    _toastMessage.tryEmit("Reclaimed ${Formatters.formatBytes(freed)} cache")
                }
                .onFailure { _toastMessage.tryEmit("Cache cleanup failed: ${it.message}") }
        }
    }

    fun clearActivityLogs() {
        safeLaunch {
            runCatching { repository.clearActivityLogs() }
                .onSuccess { _toastMessage.tryEmit("Activity log cleared") }
                .onFailure { _toastMessage.tryEmit("Could not clear logs: ${it.message}") }
        }
    }

    fun clearCrashLogs() {
        safeLaunch {
            runCatching { repository.clearCrashLogs() }
                .onSuccess { _toastMessage.tryEmit("Crash logs cleared") }
                .onFailure { _toastMessage.tryEmit("Could not clear crash logs: ${it.message}") }
        }
    }

    fun setThemeMode(mode: ThemeMode) = safeLaunch { runCatching { repository.setThemeMode(mode) } }
    fun setPerformanceProfile(profile: PerformanceProfile) = safeLaunch { runCatching { repository.setPerformanceProfile(profile) } }
    fun setAutoVerifySha256(enabled: Boolean) = safeLaunch { runCatching { repository.setAutoVerifySha256(enabled) } }
    fun setEncryptManifests(enabled: Boolean) = safeLaunch { runCatching { repository.setEncryptManifests(enabled) } }
    fun setPreferLandscape(enabled: Boolean) = safeLaunch { runCatching { repository.setPreferLandscape(enabled) } }
    fun setShowTechnicalNotices(enabled: Boolean) = safeLaunch { runCatching { repository.setShowTechnicalNotices(enabled) } }

    fun toggleGoogleSuiteCard() = safeLaunch {
        val next = !preferences.value.showGoogleSuiteCard
        runCatching { repository.setShowGoogleSuiteCard(next) }
            .onSuccess {
                _toastMessage.tryEmit(
                    if (next) "Google Suite tile restored to CloneX space"
                    else "Google Suite tile hidden from home grid"
                )
            }
    }

    fun openAddGoogleAccount() {
        repository.openSystemAddGoogleAccount()
            .onFailure { _toastMessage.tryEmit("Unable to open system account settings: ${it.message}") }
    }

    fun openGooglePlayStore() {
        repository.openGooglePlayStore()
            .onFailure { _toastMessage.tryEmit("Google Play Store is not installed on this device.") }
    }

    fun getDeviceSpecs() = repository.getDeviceSpecs(_resources.value, _capabilities.value)

    fun setSecretInstance(instanceId: String, hidden: Boolean) = safeLaunch {
        runCatching { repository.setSecretInstance(instanceId, hidden) }
            .onSuccess {
                _toastMessage.tryEmit(
                    if (hidden) "Moved clone to Secret Zone" else "Restored clone to main space"
                )
            }
    }

    fun setSecretPin(pin: String) = safeLaunch {
        if (pin.length < 4) {
            _toastMessage.tryEmit("PIN must be at least 4 digits")
            return@safeLaunch
        }
        runCatching { repository.setSecretPin(pin) }
            .onSuccess { _toastMessage.tryEmit("Secret Zone PIN saved") }
    }

    fun verifySecretPin(pin: String): Boolean = repository.verifySecretPin(pin, preferences.value)

    fun killAllClones() = safeLaunch {
        runCatching { repository.killAllCloneCaches() }
            .onSuccess { freed ->
                runCatching { _resources.value = repository.captureResources() }
                _toastMessage.tryEmit("Stopped workspace caches • Freed ${Formatters.formatBytes(freed)}")
            }
            .onFailure { _toastMessage.tryEmit("Cleanup failed: ${it.message}") }
    }

    class Factory(private val repository: NexusRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return NexusViewModel(repository) as T
        }
    }
}

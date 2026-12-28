package com.example.core

import android.content.Context
import com.example.data.local.NexusDatabase
import com.example.data.local.PreferencesStore
import com.example.data.repository.NexusRepository
import com.example.engine.ApkInspectorEngine
import com.example.engine.CrashRecoveryManager
import com.example.engine.GameCompatibilityEngine
import com.example.engine.GoogleServicesCompatLayer
import com.example.engine.KeystoreVaultManager
import com.example.engine.PackageDiscoveryEngine
import com.example.engine.ResourceOptimizationEngine
import com.example.engine.VirtualStorageManager
import com.example.engine.VirtualizationCore

/**
 * Clean manual dependency injection container providing single-instance engines,
 * database, preferences, and repository without annotation-processor fragility.
 */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: NexusDatabase = NexusDatabase.create(appContext)
    val preferencesStore: PreferencesStore = PreferencesStore(appContext)
    val keystoreVaultManager: KeystoreVaultManager = KeystoreVaultManager()
    val storageManager: VirtualStorageManager = VirtualStorageManager(appContext)
    val apkInspectorEngine: ApkInspectorEngine = ApkInspectorEngine(appContext)
    val packageDiscoveryEngine: PackageDiscoveryEngine = PackageDiscoveryEngine(appContext)
    val googleServicesCompatLayer: GoogleServicesCompatLayer = GoogleServicesCompatLayer(appContext)
    val resourceOptimizationEngine: ResourceOptimizationEngine = ResourceOptimizationEngine(appContext)
    val crashRecoveryManager: CrashRecoveryManager = CrashRecoveryManager(appContext)
    val virtualizationCore: VirtualizationCore = VirtualizationCore(appContext, keystoreVaultManager)
    val deviceInfoHelper: com.example.engine.DeviceInfoHelper = com.example.engine.DeviceInfoHelper(appContext)
    val gameCompatibilityEngine: GameCompatibilityEngine = GameCompatibilityEngine(
        packageDiscovery = packageDiscoveryEngine,
        googleServices = googleServicesCompatLayer,
        resourceEngine = resourceOptimizationEngine,
        storageManager = storageManager
    )

    val repository: NexusRepository = NexusRepository(
        database = database,
        preferencesStore = preferencesStore,
        storageManager = storageManager,
        apkInspector = apkInspectorEngine,
        packageDiscovery = packageDiscoveryEngine,
        keystoreVault = keystoreVaultManager,
        virtualizationCore = virtualizationCore,
        gameCompatibility = gameCompatibilityEngine,
        googleServices = googleServicesCompatLayer,
        resourceEngine = resourceOptimizationEngine,
        deviceInfoHelper = deviceInfoHelper
    )
}

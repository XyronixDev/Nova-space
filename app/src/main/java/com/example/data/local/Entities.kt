package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "virtual_instances",
    indices = [Index(value = ["packageName", "instanceIndex"], unique = true)]
)
data class VirtualInstanceEntity(
    @PrimaryKey val id: String,
    val displayName: String,
    val packageName: String,
    val instanceIndex: Int,
    val versionName: String,
    val versionCode: Long,
    val isGame: Boolean,
    val sandboxPath: String,
    val hostInstalled: Boolean,
    val isolationMode: String,
    val compatibilityStatus: String,
    val compatibilityNotes: String,
    val storageUsedBytes: Long,
    val isLandscapePreferred: Boolean,
    val isManifestEncrypted: Boolean,
    val lastLaunchedAt: Long?,
    val createdAt: Long
)

@Entity(
    tableName = "imported_assets",
    indices = [Index(value = ["sha256Hash"])]
)
data class ImportedAssetEntity(
    @PrimaryKey val id: String,
    val fileName: String,
    val assetType: String, // APK, XAPK, OBB_MAIN, OBB_PATCH, OTHER
    val sourceUri: String,
    val localPath: String,
    val sizeBytes: Long,
    val sha256Hash: String,
    val packageName: String?,
    val versionName: String?,
    val versionCode: Long?,
    val detectedAbis: String,
    val hasUnityEngine: Boolean,
    val hasIl2CppMetadata: Boolean,
    val validationStatus: String, // VALID, WARNING, INVALID, DUPLICATE
    val validationDetails: String,
    val isDuplicate: Boolean,
    val importedAt: Long
)

@Entity(tableName = "authorized_folders")
data class AuthorizedFolderEntity(
    @PrimaryKey val uri: String,
    val displayName: String,
    val detectedApkCount: Int,
    val detectedObbCount: Int,
    val totalFileCount: Int,
    val lastScannedAt: Long
)

@Entity(tableName = "activity_events")
data class ActivityEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val category: String, // WORKSPACE, STORAGE, GAME, SYSTEM, CRASH
    val title: String,
    val detail: String,
    val severity: String, // INFO, SUCCESS, WARNING, ERROR
    val timestamp: Long
)

@Entity(tableName = "crash_logs")
data class CrashLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val threadName: String,
    val exceptionType: String,
    val message: String,
    val stackTrace: String,
    val androidVersion: String,
    val deviceModel: String,
    val timestamp: Long
)

@Entity(tableName = "compatibility_reports")
data class CompatibilityReportEntity(
    @PrimaryKey val targetPackage: String,
    val targetLabel: String,
    val overallStatus: String, // READY, PARTIAL, MISSING, UNSUPPORTED
    val hostInstalled: Boolean,
    val detectedVersion: String?,
    val obbMainStatus: String,
    val obbPatchStatus: String,
    val abiMatch: Boolean,
    val gmsStatus: String,
    val ramStatus: String,
    val storageStatus: String,
    val openglEsVersion: String,
    val summaryNotes: String,
    val scannedAt: Long
)

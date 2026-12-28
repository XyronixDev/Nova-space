package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface VirtualInstanceDao {
    @Query("SELECT * FROM virtual_instances ORDER BY isGame DESC, createdAt DESC")
    fun observeAll(): Flow<List<VirtualInstanceEntity>>

    @Query("SELECT * FROM virtual_instances WHERE packageName = :packageName")
    suspend fun getByPackage(packageName: String): List<VirtualInstanceEntity>

    @Query("SELECT * FROM virtual_instances WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): VirtualInstanceEntity?

    @Query("SELECT COALESCE(MAX(instanceIndex), 0) FROM virtual_instances WHERE packageName = :packageName")
    suspend fun getMaxIndex(packageName: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(instance: VirtualInstanceEntity)

    @Update
    suspend fun update(instance: VirtualInstanceEntity)

    @Query("DELETE FROM virtual_instances WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("UPDATE virtual_instances SET lastLaunchedAt = :timestamp WHERE id = :id")
    suspend fun markLaunched(id: String, timestamp: Long)

    @Query("UPDATE virtual_instances SET storageUsedBytes = :bytes WHERE id = :id")
    suspend fun updateStorageBytes(id: String, bytes: Long)
}

@Dao
interface ImportedAssetDao {
    @Query("SELECT * FROM imported_assets ORDER BY importedAt DESC")
    fun observeAll(): Flow<List<ImportedAssetEntity>>

    @Query("SELECT * FROM imported_assets WHERE sha256Hash = :hash LIMIT 1")
    suspend fun findByHash(hash: String): ImportedAssetEntity?

    @Query("SELECT * FROM imported_assets WHERE assetType IN ('OBB_MAIN', 'OBB_PATCH')")
    suspend fun getObbAssets(): List<ImportedAssetEntity>

    @Query("SELECT * FROM imported_assets WHERE isDuplicate = 1")
    suspend fun getDuplicates(): List<ImportedAssetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(asset: ImportedAssetEntity)

    @Query("DELETE FROM imported_assets WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface AuthorizedFolderDao {
    @Query("SELECT * FROM authorized_folders ORDER BY lastScannedAt DESC")
    fun observeAll(): Flow<List<AuthorizedFolderEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(folder: AuthorizedFolderEntity)

    @Query("DELETE FROM authorized_folders WHERE uri = :uri")
    suspend fun deleteByUri(uri: String)
}

@Dao
interface ActivityEventDao {
    @Query("SELECT * FROM activity_events ORDER BY timestamp DESC LIMIT 100")
    fun observeRecent(): Flow<List<ActivityEventEntity>>

    @Insert
    suspend fun insert(event: ActivityEventEntity)

    @Query("DELETE FROM activity_events")
    suspend fun clearAll()
}

@Dao
interface CrashLogDao {
    @Query("SELECT * FROM crash_logs ORDER BY timestamp DESC LIMIT 50")
    fun observeAll(): Flow<List<CrashLogEntity>>

    @Insert
    suspend fun insert(crash: CrashLogEntity)

    @Query("DELETE FROM crash_logs")
    suspend fun clearAll()
}

@Dao
interface CompatibilityReportDao {
    @Query("SELECT * FROM compatibility_reports ORDER BY scannedAt DESC")
    fun observeAll(): Flow<List<CompatibilityReportEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(report: CompatibilityReportEntity)
}

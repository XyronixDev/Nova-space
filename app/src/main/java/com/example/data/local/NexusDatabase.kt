package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        VirtualInstanceEntity::class,
        ImportedAssetEntity::class,
        AuthorizedFolderEntity::class,
        ActivityEventEntity::class,
        CrashLogEntity::class,
        CompatibilityReportEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class NexusDatabase : RoomDatabase() {
    abstract fun virtualInstanceDao(): VirtualInstanceDao
    abstract fun importedAssetDao(): ImportedAssetDao
    abstract fun authorizedFolderDao(): AuthorizedFolderDao
    abstract fun activityEventDao(): ActivityEventDao
    abstract fun crashLogDao(): CrashLogDao
    abstract fun compatibilityReportDao(): CompatibilityReportDao

    companion object {
        const val DB_NAME = "nexus_space.db"

        fun create(context: Context): NexusDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                NexusDatabase::class.java,
                DB_NAME
            ).fallbackToDestructiveMigration(dropAllTables = true)
                .build()
        }
    }
}

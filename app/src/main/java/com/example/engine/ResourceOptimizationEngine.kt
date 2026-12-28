package com.example.engine

import android.app.ActivityManager
import android.content.Context
import android.os.Environment
import android.os.StatFs
import java.io.File

data class DeviceResourceSnapshot(
    val totalRamBytes: Long,
    val availableRamBytes: Long,
    val lowMemoryThresholdBytes: Long,
    val isLowMemory: Boolean,
    val jvmHeapUsedBytes: Long,
    val jvmHeapMaxBytes: Long,
    val internalStorageTotalBytes: Long,
    val internalStorageFreeBytes: Long,
    val workspaceUsedBytes: Long,
    val cacheBytes: Long,
    val openglEsVersion: String,
    val capturedAt: Long
)

/**
 * Collects genuine device RAM, JVM heap, OpenGL ES, and StatFs storage telemetry.
 * Performs safe in-app cache reclamation without misleading "RAM booster" claims.
 */
class ResourceOptimizationEngine(private val context: Context) {

    fun captureSnapshot(workspaceRoot: File): DeviceResourceSnapshot {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        runCatching { am?.getMemoryInfo(memInfo) }

        val runtime = Runtime.getRuntime()
        val heapUsed = (runtime.totalMemory() - runtime.freeMemory()).coerceAtLeast(0L)
        val heapMax = runtime.maxMemory().coerceAtLeast(1L)

        val statFs = runCatching { StatFs(Environment.getDataDirectory().path) }.getOrNull()
        val storageTotal = runCatching { statFs?.totalBytes ?: 0L }.getOrDefault(0L)
        val storageFree = runCatching { statFs?.availableBytes ?: 0L }.getOrDefault(0L)

        val workspaceBytes = folderSize(workspaceRoot)
        val cacheBytes = folderSize(context.cacheDir)
        val glVersion = runCatching {
            am?.deviceConfigurationInfo?.glEsVersion ?: "Unknown"
        }.getOrDefault("Unknown")

        return DeviceResourceSnapshot(
            totalRamBytes = memInfo.totalMem,
            availableRamBytes = memInfo.availMem,
            lowMemoryThresholdBytes = memInfo.threshold,
            isLowMemory = memInfo.lowMemory,
            jvmHeapUsedBytes = heapUsed,
            jvmHeapMaxBytes = heapMax,
            internalStorageTotalBytes = storageTotal,
            internalStorageFreeBytes = storageFree,
            workspaceUsedBytes = workspaceBytes,
            cacheBytes = cacheBytes,
            openglEsVersion = glVersion,
            capturedAt = System.currentTimeMillis()
        )
    }

    fun reclaimAppCache(): Long {
        val before = folderSize(context.cacheDir)
        runCatching {
            context.cacheDir.listFiles()?.forEach { child ->
                // Preserve active datastore/coil lock folders if in use
                if (child.name != "image_cache" && child.name != "datastore") {
                    runCatching { child.deleteRecursively() }
                }
            }
        }
        val after = folderSize(context.cacheDir)
        return (before - after).coerceAtLeast(0L)
    }

    fun folderSize(dir: File): Long {
        return runCatching {
            if (!dir.exists()) return 0L
            var total = 0L
            dir.walkTopDown().onFail { _, _ -> }.forEach { f ->
                if (f.isFile) total += f.length()
            }
            total
        }.getOrDefault(0L)
    }
}

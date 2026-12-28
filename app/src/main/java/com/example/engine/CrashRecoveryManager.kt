package com.example.engine

import android.content.Context
import android.os.Build
import com.example.data.local.CrashLogDao
import com.example.data.local.CrashLogEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter

/**
 * Installs a real UncaughtExceptionHandler that writes crash records to a local spool file
 * synchronously, then drains them into Room on the next application startup so the UI
 * displays authentic crash recovery diagnostics without risking DB locks inside the crashing thread.
 */
class CrashRecoveryManager(private val context: Context) {

    private val spoolDir: File
        get() = File(context.filesDir, "crash_spool").apply { mkdirs() }

    private var defaultHandler: Thread.UncaughtExceptionHandler? = null
    private var installed = false

    fun install() {
        if (installed) return
        defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching { persistToSpool(thread.name, throwable) }
            defaultHandler?.uncaughtException(thread, throwable)
        }
        installed = true
    }

    private fun persistToSpool(threadName: String, throwable: Throwable) {
        val sw = StringWriter()
        throwable.printStackTrace(PrintWriter(sw))
        val payload = listOf(
            threadName,
            throwable::class.java.simpleName.ifBlank { "Throwable" },
            (throwable.message ?: "No message").replace("\n", " "),
            System.currentTimeMillis().toString(),
            "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
            "${Build.MANUFACTURER} ${Build.MODEL}",
            sw.toString().take(4000)
        ).joinToString("\u001E")
        val file = File(spoolDir, "crash_${System.currentTimeMillis()}.log")
        file.writeText(payload, Charsets.UTF_8)
    }

    suspend fun drainPendingIntoDatabase(crashLogDao: CrashLogDao): Int = withContext(Dispatchers.IO) {
        val files = spoolDir.listFiles { f -> f.isFile && f.name.endsWith(".log") } ?: return@withContext 0
        var drained = 0
        files.forEach { file ->
            runCatching {
                val parts = file.readText(Charsets.UTF_8).split("\u001E")
                if (parts.size >= 7) {
                    crashLogDao.insert(
                        CrashLogEntity(
                            threadName = parts[0],
                            exceptionType = parts[1],
                            message = parts[2],
                            timestamp = parts[3].toLongOrNull() ?: System.currentTimeMillis(),
                            androidVersion = parts[4],
                            deviceModel = parts[5],
                            stackTrace = parts[6]
                        )
                    )
                    drained++
                }
                file.delete()
            }
        }
        drained
    }
}

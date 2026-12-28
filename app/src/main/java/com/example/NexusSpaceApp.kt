package com.example

import android.app.Application
import com.example.core.AppContainer
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class NexusSpaceApp : Application() {
    lateinit var container: AppContainer
        private set

    private val exceptionHandler = CoroutineExceptionHandler { _, _ -> }
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO + exceptionHandler)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.crashRecoveryManager.install()

        appScope.launch {
            runCatching {
                val drained = container.crashRecoveryManager.drainPendingIntoDatabase(
                    container.database.crashLogDao()
                )
                if (drained > 0) {
                    container.repository.logEvent(
                        category = "CRASH",
                        title = "Recovered $drained crash report(s)",
                        detail = "Previous uncaught exception(s) were logged to Diagnostics.",
                        severity = "ERROR"
                    )
                }
            }
        }
    }
}

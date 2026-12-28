package com.example.engine

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build

data class ServiceComponentStatus(
    val packageName: String,
    val displayName: String,
    val installed: Boolean,
    val enabled: Boolean,
    val versionName: String?,
    val versionCode: Long?
)

data class GoogleServicesReport(
    val playServices: ServiceComponentStatus,
    val playGames: ServiceComponentStatus,
    val playStore: ServiceComponentStatus,
    val authCompatibility: String,
    val honestDisclaimer: String
)

/**
 * Inspects real Google Play Services, Play Games, and Play Store availability.
 * Never simulates authentication or fakes GMS availability.
 */
class GoogleServicesCompatLayer(private val context: Context) {

    fun inspect(): GoogleServicesReport {
        val gms = checkPackage("com.google.android.gms", "Google Play Services")
        val games = checkPackage("com.google.android.play.games", "Google Play Games")
        val store = checkPackage("com.android.vending", "Google Play Store")

        val authCompat = when {
            gms.installed && gms.enabled && store.installed ->
                "Host GMS ready — official OAuth/Play Games sign-in works in host-installed apps. Third-party cloned sandboxes cannot pass Play Integrity without OS-level Work Profile or native multi-user."
            gms.installed && !gms.enabled ->
                "Google Play Services is installed but disabled on this device."
            else ->
                "Google Play Services is unavailable on this device/ROM. Apps requiring Google Sign-In or Play Integrity cannot authenticate here."
        }

        val disclaimer = "Nexus Space never proxies, spoofs, or simulates Google authentication tokens. " +
            "Sign-in relies exclusively on genuine host Google Play Services and Play Integrity."

        return GoogleServicesReport(
            playServices = gms,
            playGames = games,
            playStore = store,
            authCompatibility = authCompat,
            honestDisclaimer = disclaimer
        )
    }

    @Suppress("DEPRECATION")
    private fun checkPackage(pkg: String, displayName: String): ServiceComponentStatus {
        val pm = context.packageManager
        return runCatching {
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0))
            } else {
                pm.getPackageInfo(pkg, 0)
            }
            val enabled = info.applicationInfo?.enabled ?: false
            val verCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                info.longVersionCode
            } else {
                info.versionCode.toLong()
            }
            ServiceComponentStatus(
                packageName = pkg,
                displayName = displayName,
                installed = true,
                enabled = enabled,
                versionName = info.versionName,
                versionCode = verCode
            )
        }.getOrElse {
            ServiceComponentStatus(
                packageName = pkg,
                displayName = displayName,
                installed = false,
                enabled = false,
                versionName = null,
                versionCode = null
            )
        }
    }
}

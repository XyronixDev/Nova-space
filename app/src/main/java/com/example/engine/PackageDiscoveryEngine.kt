package com.example.engine

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.provider.Settings

data class HostAppInfo(
    val packageName: String,
    val label: String,
    val versionName: String,
    val versionCode: Long,
    val isGame: Boolean,
    val isSystemApp: Boolean,
    val targetSdk: Int,
    val nativeLibDir: String?,
    val splitApkCount: Int,
    val canLaunch: Boolean,
    val icon: Drawable? = null
)

/**
 * Policy-compliant PackageManager discovery using explicit manifest <queries>.
 * Never requests QUERY_ALL_PACKAGES.
 */
class PackageDiscoveryEngine(private val context: Context) {

    companion object {
        val FREE_FIRE_PACKAGES = setOf(
            "com.dts.freefireth",
            "com.dts.freefiremax"
        )
    }

    @Suppress("DEPRECATION")
    fun getLaunchableApps(): List<HostAppInfo> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
        } else {
            pm.queryIntentActivities(intent, 0)
        }

        val seen = mutableSetOf<String>()
        return resolved.mapNotNull { resolveInfo ->
            val pkg = resolveInfo.activityInfo?.packageName ?: return@mapNotNull null
            if (pkg == context.packageName || !seen.add(pkg)) return@mapNotNull null
            getAppInfo(pkg)
        }.sortedWith(
            compareByDescending<HostAppInfo> { it.packageName in FREE_FIRE_PACKAGES }
                .thenByDescending { it.isGame }
                .thenBy { it.label.lowercase() }
        )
    }

    @Suppress("DEPRECATION")
    fun getAppInfo(packageName: String): HostAppInfo? {
        val pm = context.packageManager
        return runCatching {
            val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0))
            } else {
                pm.getPackageInfo(packageName, 0)
            }
            val appInfo = pkgInfo.applicationInfo ?: return null
            val label = pm.getApplicationLabel(appInfo).toString()
            val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                pkgInfo.longVersionCode
            } else {
                pkgInfo.versionCode.toLong()
            }
            val isGame = (packageName in FREE_FIRE_PACKAGES) ||
                (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && appInfo.category == ApplicationInfo.CATEGORY_GAME) ||
                ((appInfo.flags and ApplicationInfo.FLAG_IS_GAME) != 0)
            val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            val splitCount = appInfo.splitSourceDirs?.size ?: 0
            val launchIntent = pm.getLaunchIntentForPackage(packageName)

            HostAppInfo(
                packageName = packageName,
                label = label,
                versionName = pkgInfo.versionName ?: "Unknown",
                versionCode = versionCode,
                isGame = isGame,
                isSystemApp = isSystem,
                targetSdk = appInfo.targetSdkVersion,
                nativeLibDir = appInfo.nativeLibraryDir,
                splitApkCount = splitCount,
                canLaunch = launchIntent != null,
                icon = runCatching { pm.getApplicationIcon(appInfo) }.getOrNull()
            )
        }.getOrNull()
    }

    fun launchHostApp(packageName: String): Result<Unit> {
        return runCatching {
            val intent = context.packageManager.getLaunchIntentForPackage(packageName)
                ?: error("No launchable Activity found for $packageName.")
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
    }

    fun openAppSettings(packageName: String): Result<Unit> {
        return runCatching {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }
}

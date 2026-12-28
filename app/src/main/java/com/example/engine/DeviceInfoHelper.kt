package com.example.engine

import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings

data class RealDeviceSpec(
    val label: String,
    val value: String
)

/**
 * Genuine read-only Android hardware & OS info inspector.
 * Never spoofs device identifiers or modifies Build properties.
 */
class DeviceInfoHelper(private val context: Context) {

    fun collectSpecs(
        resources: DeviceResourceSnapshot?,
        capabilities: VirtualizationCapabilityReport?
    ): List<RealDeviceSpec> {
        val dm = context.resources.displayMetrics
        return listOf(
            RealDeviceSpec("Manufacturer", Build.MANUFACTURER.replaceFirstChar { it.uppercase() }),
            RealDeviceSpec("Model", Build.MODEL),
            RealDeviceSpec("Device / Board", "${Build.DEVICE} / ${Build.BOARD}"),
            RealDeviceSpec("Android Version", "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"),
            RealDeviceSpec("Security Patch", if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) Build.VERSION.SECURITY_PATCH else "Unknown"),
            RealDeviceSpec("CPU ABIs", Build.SUPPORTED_ABIS.joinToString(", ")),
            RealDeviceSpec("Display", "${dm.widthPixels} × ${dm.heightPixels} px (${dm.densityDpi} dpi)"),
            RealDeviceSpec("OpenGL ES", "v${resources?.openglEsVersion ?: "Unknown"}"),
            RealDeviceSpec("Multi-User / Dual OS", if (capabilities?.deviceSupportsMultipleUsers == true) "Supported" else "Not reported"),
            RealDeviceSpec("Work Profile", if (capabilities?.isWorkProfileActive == true) "Active" else "Inactive"),
            RealDeviceSpec("Keystore AES-256", if (capabilities?.keystoreActive == true) "Ready" else "Unavailable")
        )
    }

    fun openSystemAddGoogleAccount(): Result<Unit> {
        return runCatching {
            val intent = Intent(Settings.ACTION_ADD_ACCOUNT).apply {
                putExtra(Settings.EXTRA_ACCOUNT_TYPES, arrayOf("com.google"))
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }.recoverCatching {
            val fallback = Intent(Settings.ACTION_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(fallback)
        }
    }

    fun openGooglePlayStore(): Result<Unit> {
        return runCatching {
            val intent = context.packageManager.getLaunchIntentForPackage("com.android.vending")
                ?: error("Google Play Store is not installed on this device.")
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
    }
}

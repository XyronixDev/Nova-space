package com.example.engine

import android.app.admin.DevicePolicyManager
import android.content.Context
import android.os.Build
import android.os.UserManager

data class VirtualizationCapabilityReport(
    val deviceSupportsMultipleUsers: Boolean,
    val isWorkProfileActive: Boolean,
    val isDeviceOwner: Boolean,
    val hostAbiList: List<String>,
    val keystoreActive: Boolean,
    val appPrivateSandboxPath: String,
    val supportedModeSummary: String,
    val unsupportedLimitations: List<String>
)

/**
 * Probes genuine OS virtualization capabilities (UserManager, DevicePolicyManager, Keystore)
 * and transparently distinguishes legitimate Android capabilities from features requiring
 * root, system privileges, or a separate guest VM kernel.
 */
class VirtualizationCore(
    private val context: Context,
    private val keystoreVaultManager: KeystoreVaultManager
) {
    fun probeCapabilities(): VirtualizationCapabilityReport {
        val userManager = context.getSystemService(Context.USER_SERVICE) as? UserManager
        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager

        val supportsMultiUser = runCatching {
            val method = UserManager::class.java.getMethod("supportsMultipleUsers")
            (method.invoke(null) as? Boolean) ?: false
        }.getOrElse {
            runCatching {
                (userManager?.userProfiles?.size ?: 1) > 1
            }.getOrDefault(false)
        }

        val isWorkProfile = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                userManager?.isManagedProfile ?: false
            } else {
                false
            }
        }.getOrDefault(false)

        val isDeviceOwner = runCatching {
            dpm?.isDeviceOwnerApp(context.packageName) ?: false
        }.getOrDefault(false)

        val supportedSummary = buildString {
            append("App-private sandbox workspaces, Keystore AES-256-GCM manifests, SAF APK/OBB inspection, and scoped host app launching are fully active.")
            if (supportsMultiUser) {
                append(" Host OS supports Android Multi-User/Work Profiles for genuine second-instance isolation via system settings.")
            }
        }

        val limitations = listOf(
            "In-process APK cloning (running arbitrary third-party APKs inside this app's PID via Binder/ActivityManager hooks) is restricted on modern Android 10–16+, violates Play integrity, and triggers game anti-cheat bans.",
            "Direct access to /Android/data/<pkg> and /Android/obb/<pkg> of other apps is blocked by Scoped Storage without user-granted SAF authorization or OS privileges.",
            "Full guest Android OS virtualization (VMOS Pro style) requires either a complete guest ROM + kernel/KVM or privileged runtime services.",
            "Free Fire / Free Fire MAX anti-cheat and Play Integrity reject unsigned/repackaged APKs and spoofed device identities; Nexus Space only validates and launches legitimately installed instances."
        )

        return VirtualizationCapabilityReport(
            deviceSupportsMultipleUsers = supportsMultiUser,
            isWorkProfileActive = isWorkProfile,
            isDeviceOwner = isDeviceOwner,
            hostAbiList = Build.SUPPORTED_ABIS.toList(),
            keystoreActive = keystoreVaultManager.isKeystoreAvailable(),
            appPrivateSandboxPath = "${context.filesDir.absolutePath}/virtual_spaces",
            supportedModeSummary = supportedSummary,
            unsupportedLimitations = limitations
        )
    }

    fun buildManifestJson(
        instanceId: String,
        displayName: String,
        packageName: String,
        instanceIndex: Int,
        isolationMode: String,
        isGame: Boolean
    ): String {
        return """
            {
              "schema": 1,
              "instanceId": "$instanceId",
              "displayName": "${displayName.replace("\"", "'")}",
              "packageName": "$packageName",
              "instanceIndex": $instanceIndex,
              "isolationMode": "$isolationMode",
              "isGame": $isGame,
              "createdAt": ${System.currentTimeMillis()}
            }
        """.trimIndent()
    }
}

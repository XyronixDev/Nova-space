package com.example.engine

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import java.io.File
import java.io.FileInputStream
import java.security.MessageDigest
import java.util.zip.ZipInputStream

data class AssetInspectionResult(
    val assetType: String, // APK, XAPK, OBB_MAIN, OBB_PATCH, OTHER
    val packageName: String?,
    val versionName: String?,
    val versionCode: Long?,
    val detectedAbis: List<String>,
    val hasUnityEngine: Boolean,
    val hasIl2CppMetadata: Boolean,
    val hasNativeLibraries: Boolean,
    val obbExpansionType: String?,
    val validationStatus: String, // VALID, WARNING, INVALID
    val validationDetails: String
)

/**
 * Genuine static APK/XAPK/OBB analyzer using Android PackageManager archive parsing
 * and streaming ZIP central entry inspection.
 */
class ApkInspectorEngine(private val context: Context) {

    private val obbPattern = Regex("""^(main|patch)\.(\d+)\.([a-zA-Z0-9_.]+)\.obb$""", RegexOption.IGNORE_CASE)

    fun inspectLocalFile(file: File, originalFileName: String): AssetInspectionResult {
        if (!file.exists() || file.length() == 0L) {
            return AssetInspectionResult(
                assetType = "OTHER",
                packageName = null,
                versionName = null,
                versionCode = null,
                detectedAbis = emptyList(),
                hasUnityEngine = false,
                hasIl2CppMetadata = false,
                hasNativeLibraries = false,
                obbExpansionType = null,
                validationStatus = "INVALID",
                validationDetails = "File is missing or empty (0 bytes)."
            )
        }

        val lowerName = originalFileName.lowercase()
        val obbMatch = obbPattern.matchEntire(originalFileName)
        if (lowerName.endsWith(".obb")) {
            return inspectObbFile(file, originalFileName, obbMatch)
        }
        if (lowerName.endsWith(".apk")) {
            return inspectApkFile(file)
        }
        if (lowerName.endsWith(".xapk") || lowerName.endsWith(".apks") || lowerName.endsWith(".zip")) {
            return inspectBundleArchive(file, lowerName)
        }

        return AssetInspectionResult(
            assetType = "OTHER",
            packageName = null,
            versionName = null,
            versionCode = null,
            detectedAbis = emptyList(),
            hasUnityEngine = false,
            hasIl2CppMetadata = false,
            hasNativeLibraries = false,
            obbExpansionType = null,
            validationStatus = "WARNING",
            validationDetails = "Unrecognized extension. Supported formats: .apk, .xapk, .apks, .obb."
        )
    }

    private fun inspectObbFile(
        file: File,
        fileName: String,
        match: MatchResult?
    ): AssetInspectionResult {
        val headerValid = isZipOrObbReadable(file)
        if (match != null) {
            val type = match.groupValues[1].uppercase() // MAIN or PATCH
            val version = match.groupValues[2].toLongOrNull()
            val pkg = match.groupValues[3]
            val assetType = if (type == "MAIN") "OBB_MAIN" else "OBB_PATCH"
            val details = buildString {
                append("Standard Android $type expansion for $pkg (v$version).")
                if (headerValid) {
                    append(" ZIP/mount container header verified.")
                } else {
                    append(" Non-ZIP binary expansion (may be encrypted or Unity/custom container).")
                }
            }
            return AssetInspectionResult(
                assetType = assetType,
                packageName = pkg,
                versionName = version?.toString(),
                versionCode = version,
                detectedAbis = emptyList(),
                hasUnityEngine = false,
                hasIl2CppMetadata = false,
                hasNativeLibraries = false,
                obbExpansionType = type,
                validationStatus = if (headerValid) "VALID" else "WARNING",
                validationDetails = details
            )
        }

        return AssetInspectionResult(
            assetType = "OBB_MAIN",
            packageName = null,
            versionName = null,
            versionCode = null,
            detectedAbis = emptyList(),
            hasUnityEngine = false,
            hasIl2CppMetadata = false,
            hasNativeLibraries = false,
            obbExpansionType = "UNKNOWN",
            validationStatus = "WARNING",
            validationDetails = "Filename '$fileName' does not match standard format: main.<ver>.<package>.obb or patch.<ver>.<package>.obb."
        )
    }

    @Suppress("DEPRECATION")
    private fun inspectApkFile(file: File): AssetInspectionResult {
        val pm = context.packageManager
        val archiveInfo = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageArchiveInfo(
                    file.absolutePath,
                    PackageManager.PackageInfoFlags.of(PackageManager.GET_PERMISSIONS.toLong())
                )
            } else {
                pm.getPackageArchiveInfo(file.absolutePath, PackageManager.GET_PERMISSIONS)
            }
        }.getOrNull()

        val zipScan = scanZipContents(file)
        val pkg = archiveInfo?.packageName
        val verName = archiveInfo?.versionName
        val verCode = archiveInfo?.let {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) it.longVersionCode else it.versionCode.toLong()
        }

        val deviceAbis = Build.SUPPORTED_ABIS.toList()
        val abiCompatible = zipScan.abis.isEmpty() || zipScan.abis.any { it in deviceAbis }

        val status: String
        val details: String
        when {
            !zipScan.isValidZip -> {
                status = "INVALID"
                details = "Corrupt or truncated APK archive (ZIP header failed)."
            }
            pkg == null -> {
                status = "WARNING"
                details = "ZIP archive readable, but AndroidManifest could not be parsed (may be split config APK or non-standard package)."
            }
            !abiCompatible -> {
                status = "WARNING"
                details = "ABI mismatch: APK ships ${zipScan.abis.joinToString()} but device supports ${deviceAbis.joinToString()}."
            }
            else -> {
                status = "VALID"
                details = buildString {
                    append("Parsed manifest: $pkg ($verName / $verCode).")
                    if (zipScan.abis.isNotEmpty()) append(" ABIs: ${zipScan.abis.joinToString()}.")
                    if (zipScan.hasIl2CppMetadata) append(" Unity IL2CPP metadata detected.")
                    else if (zipScan.hasUnity) append(" Unity engine library detected.")
                }
            }
        }

        return AssetInspectionResult(
            assetType = "APK",
            packageName = pkg,
            versionName = verName,
            versionCode = verCode,
            detectedAbis = zipScan.abis,
            hasUnityEngine = zipScan.hasUnity,
            hasIl2CppMetadata = zipScan.hasIl2CppMetadata,
            hasNativeLibraries = zipScan.hasNativeLibs,
            obbExpansionType = null,
            validationStatus = status,
            validationDetails = details
        )
    }

    private fun inspectBundleArchive(file: File, lowerName: String): AssetInspectionResult {
        val scan = scanZipContents(file)
        val hasApk = scan.containsApkEntries
        val hasObb = scan.containsObbEntries
        val status = when {
            !scan.isValidZip -> "INVALID"
            hasApk -> "VALID"
            else -> "WARNING"
        }
        val details = when {
            !scan.isValidZip -> "Corrupt archive: unable to read ZIP structure."
            hasApk && hasObb -> "Bundle contains APK split(s) and OBB expansion(s). Requires extraction or split-aware installer."
            hasApk -> "Split APK bundle detected. Android normally installs split bundles via PackageInstaller session or Play Store."
            else -> "Archive contains ${scan.entryCount} entries; no embedded APK detected."
        }
        return AssetInspectionResult(
            assetType = if (lowerName.endsWith(".xapk") || lowerName.endsWith(".apks")) "XAPK" else "OTHER",
            packageName = null,
            versionName = null,
            versionCode = null,
            detectedAbis = scan.abis,
            hasUnityEngine = scan.hasUnity,
            hasIl2CppMetadata = scan.hasIl2CppMetadata,
            hasNativeLibraries = scan.hasNativeLibs,
            obbExpansionType = if (hasObb) "BUNDLED" else null,
            validationStatus = status,
            validationDetails = details
        )
    }

    private data class ZipScanResult(
        val isValidZip: Boolean,
        val entryCount: Int,
        val abis: List<String>,
        val hasUnity: Boolean,
        val hasIl2CppMetadata: Boolean,
        val hasNativeLibs: Boolean,
        val containsApkEntries: Boolean,
        val containsObbEntries: Boolean
    )

    private fun scanZipContents(file: File): ZipScanResult {
        val abis = linkedSetOf<String>()
        var hasUnity = false
        var hasIl2Cpp = false
        var hasNative = false
        var hasApk = false
        var hasObb = false
        var count = 0
        val maxEntries = 20_000

        return runCatching {
            ZipInputStream(FileInputStream(file).buffered(16 * 1024)).use { zis ->
                var entry = runCatching { zis.nextEntry }.getOrNull()
                while (entry != null && count < maxEntries) {
                    val name = entry.name ?: ""
                    count++
                    if (name.startsWith("lib/") && name.endsWith(".so")) {
                        hasNative = true
                        val parts = name.split("/")
                        if (parts.size >= 3) abis.add(parts[1])
                        if (parts.last().equals("libunity.so", ignoreCase = true) ||
                            parts.last().equals("libil2cpp.so", ignoreCase = true)
                        ) {
                            hasUnity = true
                        }
                    }
                    if (name.endsWith("global-metadata.dat", ignoreCase = true)) {
                        hasIl2Cpp = true
                        hasUnity = true
                    }
                    if (name.endsWith(".apk", ignoreCase = true)) hasApk = true
                    if (name.endsWith(".obb", ignoreCase = true)) hasObb = true
                    runCatching { zis.closeEntry() }
                    entry = runCatching { zis.nextEntry }.getOrNull()
                }
            }
            ZipScanResult(
                isValidZip = count > 0,
                entryCount = count,
                abis = abis.toList(),
                hasUnity = hasUnity,
                hasIl2CppMetadata = hasIl2Cpp,
                hasNativeLibs = hasNative,
                containsApkEntries = hasApk,
                containsObbEntries = hasObb
            )
        }.getOrElse {
            ZipScanResult(false, 0, emptyList(), false, false, false, false, false)
        }
    }

    private fun isZipOrObbReadable(file: File): Boolean {
        return runCatching {
            FileInputStream(file).use { fis ->
                val header = ByteArray(4)
                val read = fis.read(header)
                read == 4 && header[0] == 0x50.toByte() && header[1] == 0x4B.toByte()
            }
        }.getOrDefault(false)
    }

    fun computeSha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        FileInputStream(file).buffered(64 * 1024).use { input ->
            val buffer = ByteArray(64 * 1024)
            var bytesRead = input.read(buffer)
            while (bytesRead >= 0) {
                if (bytesRead > 0) digest.update(buffer, 0, bytesRead)
                bytesRead = input.read(buffer)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
}

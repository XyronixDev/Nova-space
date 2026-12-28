package com.example.engine

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

data class ImportedFileResult(
    val id: String,
    val fileName: String,
    val localFile: File,
    val sizeBytes: Long,
    val sourceUri: String
)

data class FolderScanSummary(
    val displayName: String,
    val apkCount: Int,
    val obbCount: Int,
    val totalFiles: Int,
    val sampleEntries: List<String>
)

/**
 * Manages strictly isolated app-private workspace sandboxes and zero-permission
 * Storage Access Framework (SAF) document/tree imports.
 * Never requests READ_EXTERNAL_STORAGE or accesses other apps' private /Android/data or /Android/obb directly.
 */
class VirtualStorageManager(private val context: Context) {

    val workspaceRoot: File
        get() = File(context.filesDir, "virtual_spaces").apply { mkdirs() }

    val vaultImportsDir: File
        get() = File(context.filesDir, "asset_vault").apply { mkdirs() }

    fun createInstanceSandbox(instanceId: String): File {
        val base = File(workspaceRoot, instanceId)
        File(base, "data").mkdirs()
        File(base, "cache").mkdirs()
        File(base, "obb_staging").mkdirs()
        File(base, "config").mkdirs()
        return base
    }

    fun deleteInstanceSandbox(instanceId: String): Boolean {
        val safeId = instanceId.replace(Regex("[^a-zA-Z0-9._-]"), "")
        if (safeId.isBlank()) return false
        val base = File(workspaceRoot, safeId)
        return runCatching {
            val rootCanon = workspaceRoot.canonicalPath
            val baseCanon = base.canonicalPath
            if (!baseCanon.startsWith(rootCanon + File.separator)) return false
            if (base.exists()) base.deleteRecursively() else true
        }.getOrDefault(false)
    }

    fun calculateDirectoryBytes(path: String): Long {
        return runCatching {
            val dir = File(path)
            if (!dir.exists()) return 0L
            var sum = 0L
            dir.walkTopDown().onFail { _, _ -> }.forEach { if (it.isFile) sum += it.length() }
            sum
        }.getOrDefault(0L)
    }

    fun writeManifestFile(sandboxDir: File, content: String): File {
        val configDir = File(sandboxDir, "config").apply { mkdirs() }
        return File(configDir, "workspace_manifest.nxs").apply {
            writeText(content, Charsets.UTF_8)
        }
    }

    fun readManifestFile(sandboxDir: File): String? {
        val file = File(File(sandboxDir, "config"), "workspace_manifest.nxs")
        return if (file.exists()) runCatching { file.readText(Charsets.UTF_8) }.getOrNull() else null
    }

    fun resolveDisplayName(uri: Uri): String {
        val queried = runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull()
        return queried?.takeIf { it.isNotBlank() }
            ?: uri.lastPathSegment?.substringAfterLast('/')
            ?: "imported_${System.currentTimeMillis()}"
    }

    fun importDocumentFromSaf(
        uri: Uri,
        onProgress: (Float) -> Unit = {}
    ): Result<ImportedFileResult> = runCatching {
        runCatching {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }
        val originalName = resolveDisplayName(uri)
        val safeName = originalName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val assetId = UUID.randomUUID().toString()
        val destFile = File(vaultImportsDir, "${assetId}_$safeName")

        try {
            val expectedSize = runCatching {
                context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { c ->
                    if (c.moveToFirst() && !c.isNull(0)) c.getLong(0) else -1L
                } ?: -1L
            }.getOrDefault(-1L)

            val inputStream = context.contentResolver.openInputStream(uri)
                ?: error("Android denied read access to selected URI.")

            var copied = 0L
            inputStream.buffered(64 * 1024).use { input ->
                FileOutputStream(destFile).buffered(64 * 1024).use { output ->
                    val buffer = ByteArray(64 * 1024)
                    var read = input.read(buffer)
                    while (read >= 0) {
                        if (read > 0) {
                            output.write(buffer, 0, read)
                            copied += read
                            if (expectedSize > 0L) {
                                onProgress((copied.toFloat() / expectedSize.toFloat()).coerceIn(0f, 1f))
                            }
                        }
                        read = input.read(buffer)
                    }
                    output.flush()
                }
            }
            onProgress(1f)

            ImportedFileResult(
                id = assetId,
                fileName = originalName,
                localFile = destFile,
                sizeBytes = destFile.length(),
                sourceUri = uri.toString()
            )
        } catch (t: Throwable) {
            runCatching { if (destFile.exists()) destFile.delete() }
            throw t
        }
    }

    fun scanAuthorizedTree(treeUri: Uri): Result<FolderScanSummary> = runCatching {
        runCatching {
            context.contentResolver.takePersistableUriPermission(
                treeUri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }
        val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, rootDocId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE
        )

        var apkCount = 0
        var obbCount = 0
        var total = 0
        val samples = mutableListOf<String>()

        context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
            val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
            while (cursor.moveToNext()) {
                val name = if (nameIdx >= 0) cursor.getString(nameIdx) ?: "unnamed" else "unnamed"
                total++
                val lower = name.lowercase()
                if (lower.endsWith(".apk") || lower.endsWith(".xapk") || lower.endsWith(".apks")) apkCount++
                if (lower.endsWith(".obb")) obbCount++
                if (samples.size < 8) samples.add(name)
            }
        }

        val folderLabel = rootDocId.substringAfterLast(':').ifBlank { "Authorized Folder" }
        FolderScanSummary(
            displayName = folderLabel,
            apkCount = apkCount,
            obbCount = obbCount,
            totalFiles = total,
            sampleEntries = samples
        )
    }

    fun deleteLocalAssetFile(localPath: String): Boolean {
        return runCatching {
            val f = File(localPath)
            val rootCanon = vaultImportsDir.canonicalPath
            val fileCanon = f.canonicalPath
            if (!fileCanon.startsWith(rootCanon + File.separator)) return false
            if (f.exists()) f.delete() else true
        }.getOrDefault(false)
    }

    fun hasPersistedPermission(uriString: String): Boolean {
        return runCatching {
            context.contentResolver.persistedUriPermissions.any {
                it.uri.toString() == uriString && it.isReadPermission
            }
        }.getOrDefault(false)
    }

    fun persistedReadPermissionCount(): Int {
        return runCatching {
            context.contentResolver.persistedUriPermissions.count { it.isReadPermission }
        }.getOrDefault(0)
    }
}

package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.Formatters
import com.example.data.local.AuthorizedFolderEntity
import com.example.data.local.ImportedAssetEntity
import com.example.engine.DeviceResourceSnapshot
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.GlassCard
import com.example.ui.components.HeroBanner
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.TechnicalNoticeBanner
import com.example.ui.components.statusColorFor
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.viewmodel.ImportProgressState

@Composable
fun StorageManagerScreen(
    assets: List<ImportedAssetEntity>,
    folders: List<AuthorizedFolderEntity>,
    resources: DeviceResourceSnapshot?,
    importState: ImportProgressState,
    persistedSafCount: Int,
    onImportDocument: (android.net.Uri) -> Unit,
    onAuthorizeFolder: (android.net.Uri) -> Unit,
    onRemoveFolder: (String) -> Unit,
    onVerifyAsset: (ImportedAssetEntity) -> Unit,
    onDeleteAsset: (ImportedAssetEntity) -> Unit,
    onPurgeDuplicates: () -> Unit,
    onReclaimCache: () -> Unit,
    modifier: Modifier = Modifier
) {
    val openDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImportDocument(uri)
    }

    val openFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) onAuthorizeFolder(uri)
    }

    val duplicateCount = assets.count { it.isDuplicate }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp)
                .testTag("storage_manager_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                SectionHeader(
                    title = "Storage & Asset Vault",
                    subtitle = "SAF imports • SHA-256 verification • $persistedSafCount persistent grant${if (persistedSafCount == 1) "" else "s"}"
                )
            }

            item {
                HeroBanner(
                    drawableRes = R.drawable.img_storage_vault_1798392631021,
                    eyebrow = "SCOPED STORAGE SAFE",
                    title = "${assets.size} Vault Asset${if (assets.size == 1) "" else "s"}",
                    subtitle = "Workspace: ${Formatters.formatBytes(resources?.workspaceUsedBytes ?: 0L)} • Free Disk: ${Formatters.formatBytes(resources?.internalStorageFreeBytes ?: 0L)}",
                    accentColor = MaterialTheme.colorScheme.tertiary,
                    contentDescription = "Encrypted storage vault banner",
                    trailingBadge = {
                        if (duplicateCount > 0) {
                            StatusPill(
                                text = "$duplicateCount DUP",
                                color = MaterialTheme.colorScheme.secondary
                            )
                        } else {
                            StatusPill(
                                text = "SAF ONLY",
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }
                    }
                )
            }

            item {
                AnimatedVisibility(visible = importState.isImporting) {
                    GlassCard(
                        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Text(
                            text = "Importing & analyzing package…",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { importState.progress.coerceIn(0.05f, 1f) },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${(importState.progress * 100).toInt()}% streamed into isolated vault",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { openDocumentLauncher.launch(arrayOf("*/*")) },
                        enabled = !importState.isImporting,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("storage_import_file_button"),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Icon(Icons.Outlined.FileOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Import APK/OBB", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    FilledTonalButton(
                        onClick = { openFolderLauncher.launch(null) },
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("storage_select_folder_button"),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Icon(Icons.Outlined.CreateNewFolder, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Scan Folder", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onReclaimCache,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("storage_reclaim_cache_button"),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Icon(Icons.Outlined.CleaningServices, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Clear Cache (${Formatters.formatBytes(resources?.cacheBytes ?: 0L)})", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (duplicateCount > 0) {
                        OutlinedButton(
                            onClick = onPurgeDuplicates,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("storage_purge_dupes_button"),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Text("Purge $duplicateCount Dup")
                        }
                    }
                }
            }

            item {
                TechnicalNoticeBanner(
                    title = "Scoped Storage Boundary",
                    message = "Android blocks arbitrary access to other apps' private /Android/data and /Android/obb folders. Only files and folders you explicitly grant via SAF are imported or scanned.",
                    accentColor = MaterialTheme.colorScheme.primary
                )
            }

            if (folders.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = "Authorized Folders",
                        subtitle = "User-granted Storage Access Framework directories"
                    )
                }
                items(folders, key = { it.uri }) { folder ->
                    GlassCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Folder,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = folder.displayName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${folder.detectedApkCount} APK • ${folder.detectedObbCount} OBB • ${folder.totalFileCount} entries",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(onClick = { onRemoveFolder(folder.uri) }) {
                                Text("Remove")
                            }
                        }
                    }
                }
            }

            item {
                SectionHeader(
                    title = "Imported Assets",
                    subtitle = "Statically inspected APK, XAPK, and OBB files"
                )
            }

            if (assets.isEmpty()) {
                item {
                    EmptyStatePanel(
                        icon = Icons.Outlined.Inventory2,
                        title = stringResource(R.string.empty_assets_title),
                        description = stringResource(R.string.empty_assets_body),
                        actionLabel = "Select APK or OBB",
                        onAction = { openDocumentLauncher.launch(arrayOf("*/*")) }
                    )
                }
            } else {
                items(assets, key = { it.id }) { asset ->
                    AssetCard(
                        asset = asset,
                        onVerify = { onVerifyAsset(asset) },
                        onDelete = { onDeleteAsset(asset) }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun AssetCard(
    asset: ImportedAssetEntity,
    onVerify: () -> Unit,
    onDelete: () -> Unit
) {
    val badgeColor = statusColorFor(asset.validationStatus)
    GlassCard(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        borderColor = badgeColor.copy(alpha = 0.35f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Storage,
                contentDescription = null,
                tint = badgeColor
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = asset.fileName,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${asset.assetType} • ${Formatters.formatBytes(asset.sizeBytes)}" +
                        (asset.packageName?.let { " • $it" } ?: ""),
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            StatusPill(text = asset.validationStatus, color = badgeColor)
        }

        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = asset.validationDetails,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (asset.detectedAbis.isNotBlank()) {
                StatusPill(text = asset.detectedAbis, color = MaterialTheme.colorScheme.primary)
            }
            if (asset.hasIl2CppMetadata) {
                StatusPill(text = "IL2CPP", color = MaterialTheme.colorScheme.secondary)
            } else if (asset.hasUnityEngine) {
                StatusPill(text = "UNITY", color = MaterialTheme.colorScheme.secondary)
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "SHA-256: ${Formatters.shortHash(asset.sha256Hash)}",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onVerify,
                    modifier = Modifier.testTag("verify_asset_${asset.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.VerifiedUser,
                        contentDescription = stringResource(R.string.cd_verify_hash),
                        tint = MaterialTheme.colorScheme.tertiary
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("delete_asset_${asset.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Delete imported asset",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

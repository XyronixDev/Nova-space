package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.Formatters
import com.example.data.local.VirtualInstanceEntity
import com.example.engine.HostAppInfo
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.statusColorFor
import com.example.ui.theme.JetBrainsMonoFontFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VirtualAppsScreen(
    instances: List<VirtualInstanceEntity>,
    hostApps: List<HostAppInfo>,
    isScanningHostApps: Boolean,
    openPickerInitially: Boolean = false,
    onPickerConsumed: () -> Unit = {},
    onRefreshHostApps: () -> Unit,
    onCreateInstance: (HostAppInfo) -> Unit,
    onLaunchInstance: (VirtualInstanceEntity) -> Unit,
    onOpenSystemInfo: (String) -> Unit,
    onDeleteInstance: (VirtualInstanceEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedFilter by remember { mutableStateOf("ALL") }
    var showAddSheet by remember(openPickerInitially) { mutableStateOf(openPickerInitially) }
    var pendingDelete by remember { mutableStateOf<VirtualInstanceEntity?>(null) }
    var searchQuery by remember { mutableStateOf("") }

    val filteredInstances = remember(instances, selectedFilter) {
        when (selectedFilter) {
            "GAMES" -> instances.filter { it.isGame }
            "APPS" -> instances.filter { !it.isGame }
            else -> instances
        }
    }

    val filteredHostApps = remember(hostApps, searchQuery) {
        if (searchQuery.isBlank()) hostApps
        else hostApps.filter {
            it.label.contains(searchQuery, ignoreCase = true) ||
                it.packageName.contains(searchQuery, ignoreCase = true)
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    onRefreshHostApps()
                    showAddSheet = true
                },
                modifier = Modifier.testTag("apps_add_fab"),
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = stringResource(R.string.cd_add_app)
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 840.dp)
                    .testTag("virtual_apps_list"),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    SectionHeader(
                        title = "Virtual App Manager",
                        subtitle = "${instances.size} isolated workspace${if (instances.size == 1) "" else "s"} • ${hostApps.size} host apps visible",
                        action = {
                            IconButton(onClick = onRefreshHostApps) {
                                Icon(
                                    imageVector = Icons.Outlined.Refresh,
                                    contentDescription = stringResource(R.string.cd_refresh)
                                )
                            }
                        }
                    )
                }

                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("ALL" to "All (${instances.size})", "APPS" to "Apps", "GAMES" to "Games").forEach { (key, label) ->
                            FilterChip(
                                selected = selectedFilter == key,
                                onClick = { selectedFilter = key },
                                label = { Text(label, maxLines = 1) },
                                modifier = Modifier.testTag("apps_filter_$key")
                            )
                        }
                    }
                }

                if (filteredInstances.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            icon = Icons.Outlined.Apps,
                            title = stringResource(R.string.empty_instances_title),
                            description = "Tap Add to inspect installed host apps and provision an isolated configuration workspace with Keystore sealing.",
                            actionLabel = "Browse Installed Apps",
                            onAction = {
                                onRefreshHostApps()
                                showAddSheet = true
                            }
                        )
                    }
                } else {
                    items(filteredInstances, key = { it.id }) { instance ->
                        VirtualInstanceCard(
                            instance = instance,
                            onLaunch = { onLaunchInstance(instance) },
                            onOpenInfo = { onOpenSystemInfo(instance.packageName) },
                            onDelete = { pendingDelete = instance }
                        )
                    }
                }
            }
        }
    }

    if (showAddSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = {
                showAddSheet = false
                onPickerConsumed()
            },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp)
            ) {
                Text(
                    text = "Add Virtual Workspace",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Discovered via scoped PackageManager <queries> (no QUERY_ALL_PACKAGES).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("apps_picker_search"),
                    placeholder = { Text("Filter apps or package name…") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium
                )
                Spacer(modifier = Modifier.height(12.dp))

                if (isScanningHostApps) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                } else if (filteredHostApps.isEmpty()) {
                    EmptyStatePanel(
                        icon = Icons.Outlined.Apps,
                        title = "No matching host apps",
                        description = "Install apps on the host device or clear your search filter."
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 120.dp, max = 360.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(filteredHostApps, key = { it.packageName }) { app ->
                            HostAppRow(
                                app = app,
                                onAdd = {
                                    onCreateInstance(app)
                                    showAddSheet = false
                                    onPickerConsumed()
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    pendingDelete?.let { instance ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete Workspace?") },
            text = {
                Text("Remove ${instance.displayName} #${instance.instanceIndex} and permanently delete its isolated sandbox directory? The host app itself is not uninstalled.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteInstance(instance)
                        pendingDelete = null
                    },
                    modifier = Modifier.testTag("confirm_delete_instance")
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun VirtualInstanceCard(
    instance: VirtualInstanceEntity,
    onLaunch: () -> Unit,
    onOpenInfo: () -> Unit,
    onDelete: () -> Unit
) {
    GlassCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        if (instance.isGame) MaterialTheme.colorScheme.secondaryContainer
                        else MaterialTheme.colorScheme.primaryContainer
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (instance.isGame) Icons.Filled.SportsEsports else Icons.Outlined.Apps,
                    contentDescription = null,
                    tint = if (instance.isGame) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${instance.displayName} #${instance.instanceIndex}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = instance.packageName,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            StatusPill(
                text = instance.compatibilityStatus.replace("_", " "),
                color = statusColorFor(instance.compatibilityStatus)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = instance.compatibilityNotes,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StatusPill(
                text = "v${instance.versionName}",
                color = MaterialTheme.colorScheme.primary
            )
            StatusPill(
                text = Formatters.formatBytes(instance.storageUsedBytes),
                color = MaterialTheme.colorScheme.tertiary
            )
            if (instance.isManifestEncrypted) {
                StatusPill(
                    text = "Sealed",
                    color = MaterialTheme.colorScheme.tertiary,
                    icon = Icons.Outlined.Lock
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = onLaunch,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("launch_instance_${instance.id}"),
                shape = MaterialTheme.shapes.medium
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Launch")
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onOpenInfo) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                        contentDescription = "Open Android app settings",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("delete_instance_${instance.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = stringResource(R.string.cd_delete_instance),
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
private fun HostAppRow(
    app: HostAppInfo,
    onAdd: () -> Unit
) {
    val iconBitmap = remember(app.packageName) {
        app.icon?.let { drawableToBitmap(it, 96)?.asImageBitmap() }
    }
    GlassCard(
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        onClick = onAdd
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (iconBitmap != null) {
                Image(
                    bitmap = iconBitmap,
                    contentDescription = "${app.label} icon",
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (app.isGame) Icons.Filled.SportsEsports else Icons.Outlined.Apps,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = app.label,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${app.packageName} • v${app.versionName}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (app.isGame) {
                StatusPill(text = "GAME", color = MaterialTheme.colorScheme.secondary)
            }
        }
    }
}

private fun drawableToBitmap(drawable: Drawable, sizePx: Int): Bitmap? {
    val safeSize = sizePx.coerceIn(1, 256)
    return runCatching {
        val bitmap = Bitmap.createBitmap(safeSize, safeSize, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        bitmap
    }.getOrNull()
}

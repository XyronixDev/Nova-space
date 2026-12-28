package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.Formatters
import com.example.data.local.ActivityEventEntity
import com.example.data.local.ImportedAssetEntity
import com.example.data.local.VirtualInstanceEntity
import com.example.engine.DeviceResourceSnapshot
import com.example.engine.VirtualizationCapabilityReport
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.GlassCard
import com.example.ui.components.HeroBanner
import com.example.ui.components.MetricProgressCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.TechnicalNoticeBanner
import com.example.ui.components.statusColorFor
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun HomeDashboardScreen(
    instances: List<VirtualInstanceEntity>,
    assets: List<ImportedAssetEntity>,
    recentActivity: List<ActivityEventEntity>,
    resources: DeviceResourceSnapshot?,
    capabilities: VirtualizationCapabilityReport?,
    showTechnicalNotices: Boolean,
    onAddAppClick: () -> Unit,
    onOpenGamesClick: () -> Unit,
    onOpenStorageClick: () -> Unit,
    onOpenSettingsClick: () -> Unit,
    onRefreshClick: () -> Unit,
    onLaunchInstance: (VirtualInstanceEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val totalRam = resources?.totalRamBytes ?: 0L
    val usedRam = (totalRam - (resources?.availableRamBytes ?: 0L)).coerceAtLeast(0L)
    val ramProgress = Formatters.percent(usedRam, totalRam)

    val totalDisk = resources?.internalStorageTotalBytes ?: 0L
    val usedDisk = (totalDisk - (resources?.internalStorageFreeBytes ?: 0L)).coerceAtLeast(0L)
    val diskProgress = Formatters.percent(usedDisk, totalDisk)

    val gameCount = instances.count { it.isGame }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp)
                .testTag("home_dashboard_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Layers,
                                contentDescription = stringResource(R.string.cd_app_logo),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "Isolated Workspace Engine",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onRefreshClick,
                            modifier = Modifier.testTag("home_refresh_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = stringResource(R.string.cd_refresh),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = onOpenSettingsClick,
                            modifier = Modifier.testTag("home_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Settings,
                                contentDescription = stringResource(R.string.cd_settings),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item {
                HeroBanner(
                    drawableRes = R.drawable.img_dashboard_hero_1798392629391,
                    eyebrow = if (capabilities?.keystoreActive == true) "KEYSTORE SEALED" else "SANDBOX ACTIVE",
                    title = "${instances.size} Virtual Space${if (instances.size == 1) "" else "s"}",
                    subtitle = "$gameCount game workspace${if (gameCount == 1) "" else "s"} • ${assets.size} verified vault asset${if (assets.size == 1) "" else "s"} • GL ES ${resources?.openglEsVersion ?: "—"}",
                    accentColor = MaterialTheme.colorScheme.primary,
                    contentDescription = "Nexus Space virtual architecture banner",
                    trailingBadge = {
                        StatusPill(
                            text = if (capabilities?.deviceSupportsMultipleUsers == true) "MULTI-USER OK" else "HOST SANDBOX",
                            color = if (capabilities?.deviceSupportsMultipleUsers == true) {
                                MaterialTheme.colorScheme.tertiary
                            } else {
                                MaterialTheme.colorScheme.secondary
                            }
                        )
                    }
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MetricProgressCard(
                        label = "HOST MEMORY",
                        valueText = if (totalRam > 0) Formatters.formatBytes(usedRam) else "—",
                        caption = if (totalRam > 0) {
                            "${Formatters.formatBytes(resources?.availableRamBytes ?: 0L)} free"
                        } else {
                            "Reading ActivityManager…"
                        },
                        progress = ramProgress,
                        accentColor = if (resources?.isLowMemory == true) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        icon = Icons.Outlined.Memory,
                        modifier = Modifier.weight(1f)
                    )
                    MetricProgressCard(
                        label = "STORAGE",
                        valueText = if (totalDisk > 0) Formatters.formatBytes(resources?.internalStorageFreeBytes ?: 0L) else "—",
                        caption = "Vault: ${Formatters.formatBytes(resources?.workspaceUsedBytes ?: 0L)}",
                        progress = diskProgress,
                        accentColor = MaterialTheme.colorScheme.tertiary,
                        icon = Icons.Outlined.Storage,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = onAddAppClick,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("home_add_app_button"),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Add App",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    FilledTonalButton(
                        onClick = onOpenGamesClick,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("home_add_game_button"),
                        shape = MaterialTheme.shapes.medium,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SportsEsports,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Game Hub",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            item {
                AnimatedVisibility(visible = showTechnicalNotices) {
                    TechnicalNoticeBanner(
                        title = "Genuine Android Isolation Architecture",
                        message = capabilities?.supportedModeSummary
                            ?: "Using app-private sandbox storage, Keystore manifest sealing, and SAF document permissions. In-process APK hooking is intentionally omitted for OS integrity and anti-cheat safety.",
                        accentColor = MaterialTheme.colorScheme.primary
                    )
                }
            }

            item {
                SectionHeader(
                    title = "Active Workspaces",
                    subtitle = "Provisioned app-private isolated containers",
                    action = {
                        TextButton(onClick = onAddAppClick) {
                            Text("Manage")
                        }
                    }
                )
            }

            if (instances.isEmpty()) {
                item {
                    EmptyStatePanel(
                        icon = Icons.Outlined.Layers,
                        title = stringResource(R.string.empty_instances_title),
                        description = stringResource(R.string.empty_instances_body),
                        actionLabel = "Create First Workspace",
                        onAction = onAddAppClick
                    )
                }
            } else {
                items(instances.take(4), key = { it.id }) { instance ->
                    GlassCard(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (instance.isGame) {
                                            MaterialTheme.colorScheme.secondaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.primaryContainer
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (instance.isGame) Icons.Filled.SportsEsports else Icons.Outlined.Security,
                                    contentDescription = null,
                                    tint = if (instance.isGame) {
                                        MaterialTheme.colorScheme.secondary
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    },
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "${instance.displayName} #${instance.instanceIndex}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (instance.isManifestEncrypted) {
                                        StatusPill(
                                            text = "AES-256",
                                            color = MaterialTheme.colorScheme.tertiary
                                        )
                                    }
                                }
                                Text(
                                    text = instance.packageName,
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = { onLaunchInstance(instance) },
                                modifier = Modifier.testTag("home_launch_${instance.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PlayArrow,
                                    contentDescription = stringResource(R.string.cd_launch_instance),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            item {
                SectionHeader(
                    title = "Recent Activity",
                    subtitle = "Live Room-persisted diagnostics & workspace events",
                    action = {
                        TextButton(onClick = onOpenStorageClick) {
                            Text("Vault")
                        }
                    }
                )
            }

            if (recentActivity.isEmpty()) {
                item {
                    EmptyStatePanel(
                        icon = Icons.Outlined.History,
                        title = stringResource(R.string.empty_activity_title),
                        description = stringResource(R.string.empty_activity_body)
                    )
                }
            } else {
                items(recentActivity.take(6), key = { it.id }) { event ->
                    val color = statusColorFor(event.severity)
                    GlassCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Box(
                                modifier = Modifier
                                    .padding(top = 5.dp)
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(color)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = event.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = Formatters.formatTimestamp(event.timestamp),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = event.detail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

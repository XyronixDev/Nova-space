package com.example.ui.screens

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
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.ScreenRotation
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.Formatters
import com.example.data.local.CompatibilityReportEntity
import com.example.engine.GoogleServicesReport
import com.example.engine.ServiceComponentStatus
import com.example.ui.components.GlassCard
import com.example.ui.components.HeroBanner
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.TechnicalNoticeBanner
import com.example.ui.components.statusColorFor
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun GameManagerScreen(
    reports: List<CompatibilityReportEntity>,
    googleServicesReport: GoogleServicesReport?,
    isScanning: Boolean,
    onRescanClick: () -> Unit,
    onLaunchGame: (packageName: String, label: String) -> Unit,
    onOpenStorageClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp)
                .testTag("game_manager_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                SectionHeader(
                    title = "Game Compatibility Hub",
                    subtitle = "Free Fire & Google Play Services diagnostics",
                    action = {
                        IconButton(
                            onClick = onRescanClick,
                            enabled = !isScanning,
                            modifier = Modifier.testTag("game_rescan_button")
                        ) {
                            if (isScanning) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.Refresh,
                                    contentDescription = stringResource(R.string.cd_refresh)
                                )
                            }
                        }
                    }
                )
            }

            item {
                HeroBanner(
                    drawableRes = R.drawable.img_game_arena_1798392629894,
                    eyebrow = "PRIMARY TARGET",
                    title = "Free Fire Engine Diagnostics",
                    subtitle = "Hardware ABI, RAM headroom, OBB expansion checks, and Play Integrity readiness — strictly live device data.",
                    accentColor = MaterialTheme.colorScheme.secondary,
                    contentDescription = "Free Fire compatibility diagnostics banner",
                    trailingBadge = {
                        StatusPill(
                            text = "LIVE SCAN",
                            color = MaterialTheme.colorScheme.secondary,
                            icon = Icons.Filled.SportsEsports
                        )
                    }
                )
            }

            item {
                TechnicalNoticeBanner(
                    title = "Honest Anti-Cheat & Play Integrity Policy",
                    message = "Nexus Space never bypasses anti-cheat, spoofs device identities, or repackages signed Free Fire binaries. Game launches run the legitimate host installation or OS Work Profile.",
                    accentColor = MaterialTheme.colorScheme.secondary
                )
            }

            items(reports, key = { it.targetPackage }) { report ->
                GameCompatibilityCard(
                    report = report,
                    onLaunch = { onLaunchGame(report.targetPackage, report.targetLabel) },
                    onImportAssets = onOpenStorageClick
                )
            }

            if (googleServicesReport != null) {
                item {
                    SectionHeader(
                        title = "Google Services Compatibility",
                        subtitle = "Live PackageManager inspection (never simulated)"
                    )
                }
                item {
                    GlassCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                        ServiceRow(googleServicesReport.playServices)
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 10.dp),
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
                        ServiceRow(googleServicesReport.playGames)
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 10.dp),
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
                        ServiceRow(googleServicesReport.playStore)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = googleServicesReport.authCompatibility,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = googleServicesReport.honestDisclaimer,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }

            item {
                GlassCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ScreenRotation,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Adaptive Landscape & Touch Support",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "All diagnostic dashboards adapt cleanly to portrait, landscape, foldable, and tablet windows with native Android touch dispatch.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun GameCompatibilityCard(
    report: CompatibilityReportEntity,
    onLaunch: () -> Unit,
    onImportAssets: () -> Unit
) {
    val statusColor = statusColorFor(report.overallStatus)
    GlassCard(
        borderColor = statusColor.copy(alpha = 0.35f),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = report.targetLabel,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = report.targetPackage,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            StatusPill(text = report.overallStatus, color = statusColor)
        }

        Spacer(modifier = Modifier.height(12.dp))
        DiagnosticLine("Host Install", if (report.hostInstalled) "Installed (v${report.detectedVersion ?: "?"})" else "Not installed", report.hostInstalled)
        DiagnosticLine("ABI Match", if (report.abiMatch) "Compatible CPU ABI" else "ABI Mismatch", report.abiMatch)
        DiagnosticLine("Main OBB", report.obbMainStatus, report.obbMainStatus.contains("VALID") || report.obbMainStatus.contains("host"))
        DiagnosticLine("Patch OBB", report.obbPatchStatus, !report.obbPatchStatus.contains("INVALID"))
        DiagnosticLine("Google Services", report.gmsStatus, report.gmsStatus.startsWith("READY"))
        DiagnosticLine("Memory (RAM)", report.ramStatus, report.ramStatus.startsWith("PASS"))
        DiagnosticLine("Free Storage", report.storageStatus, report.storageStatus.startsWith("PASS"))
        DiagnosticLine("OpenGL ES", "v${report.openglEsVersion}", report.openglEsVersion != "Unknown")

        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = report.summaryNotes,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Last scanned: ${Formatters.formatFullTimestamp(report.scannedAt)}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = onLaunch,
                enabled = report.hostInstalled,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("launch_game_${report.targetPackage}"),
                shape = MaterialTheme.shapes.medium,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary
                )
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (report.hostInstalled) "Launch Game" else "Not Installed",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            OutlinedButton(
                onClick = onImportAssets,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("game_vault_${report.targetPackage}"),
                shape = MaterialTheme.shapes.medium
            ) {
                Icon(Icons.Outlined.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("OBB Vault")
            }
        }
    }
}

@Composable
private fun DiagnosticLine(label: String, value: String, healthy: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(end = 8.dp)
        )
        Row(
            modifier = Modifier.weight(1f, fill = false),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End)
        ) {
            Icon(
                imageVector = if (healthy) Icons.Outlined.CheckCircle else Icons.Outlined.ErrorOutline,
                contentDescription = null,
                tint = if (healthy) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ServiceRow(component: ServiceComponentStatus) {
    val ok = component.installed && component.enabled
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Security,
                contentDescription = null,
                tint = if (ok) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error,
                modifier = Modifier.size(20.dp)
            )
            Column {
                Text(
                    text = component.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (component.installed) "v${component.versionName ?: "unknown"} (${component.packageName})" else component.packageName,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        StatusPill(
            text = when {
                ok -> "ACTIVE"
                component.installed -> "DISABLED"
                else -> "MISSING"
            },
            color = if (ok) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error
        )
    }
}

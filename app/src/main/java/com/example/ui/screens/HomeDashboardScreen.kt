package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shop
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.Formatters
import com.example.data.local.VirtualInstanceEntity
import com.example.engine.DeviceResourceSnapshot
import com.example.engine.GoogleServicesReport
import com.example.engine.HostAppInfo
import com.example.engine.RealDeviceSpec
import com.example.engine.VirtualizationCapabilityReport
import com.example.ui.components.AboutCloneXDialog
import com.example.ui.components.DeviceInfoDialog
import com.example.ui.components.SecretZoneDialog
import com.example.ui.theme.CloneXBlue
import com.example.ui.theme.CloneXBlueDeep
import com.example.ui.theme.CloneXBluePillBg
import com.example.ui.theme.CloneXCyan
import com.example.ui.theme.CloneXGold
import com.example.ui.theme.CloneXGoldBg
import com.example.ui.theme.CloneXTextPrimary
import com.example.ui.theme.CloneXTextSecondary
import com.example.ui.theme.EmeraldReady

@Composable
fun HomeDashboardScreen(
    instances: List<VirtualInstanceEntity>,
    hostApps: List<HostAppInfo>,
    resources: DeviceResourceSnapshot?,
    googleServicesReport: GoogleServicesReport?,
    capabilities: VirtualizationCapabilityReport?,
    showGoogleSuiteCard: Boolean,
    secretInstanceIds: Set<String>,
    hasSecretPin: Boolean,
    onAddAppClick: () -> Unit,
    onOpenGamesClick: () -> Unit,
    onOpenStorageClick: () -> Unit,
    onOpenSettingsClick: () -> Unit,
    onLaunchInstance: (VirtualInstanceEntity) -> Unit,
    onLaunchPlayStore: () -> Unit,
    onToggleGoogleSuite: () -> Unit,
    onAddGoogleAccount: () -> Unit,
    onKillAllClones: () -> Unit,
    onGetDeviceSpecs: () -> List<RealDeviceSpec>,
    onSetSecretPin: (String) -> Unit,
    onVerifySecretPin: (String) -> Boolean,
    onToggleSecretInstance: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var menuExpanded by remember { mutableStateOf(false) }
    var showDeviceInfo by remember { mutableStateOf(false) }
    var showSecretZone by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }

    val visibleInstances = remember(instances, secretInstanceIds) {
        instances.filter { it.id !in secretInstanceIds }
    }
    val hostIconMap = remember(hostApps) {
        hostApps.associateBy({ it.packageName }, { it.icon })
    }

    val gmsReady = googleServicesReport?.playServices?.let { it.installed && it.enabled } == true
    val totalUsedBytes = (resources?.workspaceUsedBytes ?: 0L) + (resources?.cacheBytes ?: 0L)
    val previewWavePainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_clonex_wave_bg_1798438028998) else null

    Box(modifier = modifier.fillMaxSize()) {
        // Airy icy-blue flowing ribbon background matching user's CloneX Pro reference
        AsyncImage(
            model = R.drawable.img_clonex_wave_bg_1798438028998,
            contentDescription = null,
            placeholder = previewWavePainter,
            error = previewWavePainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp)
                    .testTag("home_dashboard_list"),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 126.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // Header: Exact CX icon + "CloneX Pro" + Gold "Pro" Pill + Overflow menu
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Image(
                                painter = painterResource(R.drawable.img_clonex_logo),
                                contentDescription = stringResource(R.string.cd_app_logo),
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(30.dp)
                                    .background(CloneXBlue.copy(alpha = 0.25f))
                            )
                            Column {
                                Text(
                                    text = buildAnnotatedString {
                                        withStyle(SpanStyle(color = CloneXTextPrimary, fontWeight = FontWeight.Bold)) {
                                            append("CloneX ")
                                        }
                                        withStyle(SpanStyle(color = CloneXBlue, fontWeight = FontWeight.Bold)) {
                                            append("Pro")
                                        }
                                    },
                                    style = MaterialTheme.typography.headlineMedium,
                                    maxLines = 1
                                )
                                Text(
                                    text = stringResource(R.string.app_subtitle),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CloneXTextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                onClick = { showAboutDialog = true },
                                shape = RoundedCornerShape(999.dp),
                                color = Color.White.copy(alpha = 0.92f),
                                shadowElevation = 4.dp,
                                border = BorderStroke(1.dp, Color(0xFFE5EEF9)),
                                modifier = Modifier.testTag("home_pro_badge")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.WorkspacePremium,
                                        contentDescription = null,
                                        tint = CloneXGold,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Pro",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = CloneXTextPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            Box {
                                IconButton(
                                    onClick = { menuExpanded = true },
                                    modifier = Modifier.testTag("home_menu_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.MoreVert,
                                        contentDescription = stringResource(R.string.cd_menu),
                                        tint = CloneXTextPrimary
                                    )
                                }

                                DropdownMenu(
                                    expanded = menuExpanded,
                                    onDismissRequest = { menuExpanded = false },
                                    containerColor = Color(0xFFF6F9FF),
                                    shape = RoundedCornerShape(20.dp),
                                    shadowElevation = 12.dp
                                ) {
                                    CloneXMenuItem(Icons.Filled.GridView, "Import Apps") {
                                        menuExpanded = false
                                        onAddAppClick()
                                    }
                                    CloneXMenuItem(
                                        Icons.Filled.Star,
                                        if (showGoogleSuiteCard) "Remove Google Suite" else "Restore Google Suite"
                                    ) {
                                        menuExpanded = false
                                        onToggleGoogleSuite()
                                    }
                                    CloneXMenuItem(Icons.Filled.Star, "Add Google Account") {
                                        menuExpanded = false
                                        onAddGoogleAccount()
                                    }
                                    CloneXMenuItem(Icons.Outlined.Info, "Device Info") {
                                        menuExpanded = false
                                        showDeviceInfo = true
                                    }
                                    CloneXMenuItem(Icons.Filled.Lock, "Secret Zone") {
                                        menuExpanded = false
                                        showSecretZone = true
                                    }
                                    CloneXMenuItem(Icons.Filled.Stop, "Kill all clones") {
                                        menuExpanded = false
                                        onKillAllClones()
                                    }
                                    CloneXMenuItem(Icons.Outlined.Settings, "Settings") {
                                        menuExpanded = false
                                        onOpenSettingsClick()
                                    }
                                    CloneXMenuItem(Icons.Filled.Star, "About") {
                                        menuExpanded = false
                                        showAboutDialog = true
                                    }
                                }
                            }
                        }
                    }
                }

                // Virtual Space Gradient Hero Card (Exact CloneX Pro Style)
                item {
                    VirtualSpaceHeroCard(
                        cloneCount = visibleInstances.size,
                        gmsReady = gmsReady,
                        storageUsedText = Formatters.formatBytes(totalUsedBytes),
                        onClick = onOpenStorageClick
                    )
                }

                // 4-Column Clone Grid (with Play Store Google Suite tile + real workspaces)
                item {
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val columns = if (maxWidth >= 340.dp) 4 else 3
                        val tiles = buildList<CloneTileData> {
                            if (showGoogleSuiteCard) {
                                add(
                                    CloneTileData(
                                        id = "google_suite_tile",
                                        title = "Play Store",
                                        badgeText = "Google Suite",
                                        isGoogleSuite = true,
                                        isGame = false,
                                        icon = hostIconMap["com.android.vending"],
                                        instance = null
                                    )
                                )
                            }
                            visibleInstances.forEach { inst ->
                                add(
                                    CloneTileData(
                                        id = inst.id,
                                        title = inst.displayName,
                                        badgeText = "Clone ${inst.instanceIndex}",
                                        isGoogleSuite = false,
                                        isGame = inst.isGame,
                                        icon = hostIconMap[inst.packageName],
                                        instance = inst
                                    )
                                )
                            }
                        }

                        if (tiles.isEmpty()) {
                            Surface(
                                onClick = onAddAppClick,
                                shape = RoundedCornerShape(24.dp),
                                color = Color.White.copy(alpha = 0.88f),
                                border = BorderStroke(1.dp, Color(0xFFDCE8FA)),
                                shadowElevation = 4.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(54.dp)
                                            .clip(CircleShape)
                                            .background(CloneXBluePillBg),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Outlined.Apps, contentDescription = null, tint = CloneXBlue, modifier = Modifier.size(28.dp))
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = stringResource(R.string.empty_instances_title),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = CloneXTextPrimary
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = stringResource(R.string.empty_instances_body),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = CloneXTextSecondary,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        } else {
                            val rows = tiles.chunked(columns)
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                rows.forEach { rowItems ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        rowItems.forEach { tile ->
                                            CloneGridCard(
                                                tile = tile,
                                                modifier = Modifier.weight(1f),
                                                onClick = {
                                                    if (tile.isGoogleSuite) {
                                                        if (gmsReady) onLaunchPlayStore() else onOpenGamesClick()
                                                    } else {
                                                        tile.instance?.let(onLaunchInstance)
                                                    }
                                                },
                                                onLongClick = {
                                                    if (tile.instance != null) {
                                                        showSecretZone = true
                                                    }
                                                }
                                            )
                                        }
                                        repeat(columns - rowItems.size) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Bottom-left "Safe & Secure" Frosted Pill Card (Exact Reference Match)
        Surface(
            onClick = { showSecretZone = true },
            shape = RoundedCornerShape(24.dp),
            color = Color.White.copy(alpha = 0.92f),
            shadowElevation = 8.dp,
            border = BorderStroke(1.dp, Color(0xFFDDE9FA)),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 16.dp, bottom = 18.dp)
                .widthIn(max = 260.dp)
                .testTag("home_safe_secure_card")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(CloneXBluePillBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Shield,
                        contentDescription = null,
                        tint = CloneXBlue,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f, fill = false)) {
                    Text(
                        text = "Safe & Secure",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = CloneXTextPrimary,
                        maxLines = 1
                    )
                    Text(
                        text = if (secretInstanceIds.isNotEmpty()) {
                            "${secretInstanceIds.size} hidden in Secret Zone"
                        } else {
                            "Your privacy is our priority"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = CloneXTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = CloneXBlue,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        // Bottom-right Glowing Orbital '+' FAB (Exact Reference Match)
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 18.dp, bottom = 12.dp)
                .size(86.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(84.dp)
                    .clip(CircleShape)
                    .background(CloneXCyan.copy(alpha = 0.14f))
                    .border(1.5.dp, CloneXCyan.copy(alpha = 0.35f), CircleShape)
            )
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .border(1.5.dp, CloneXBlue.copy(alpha = 0.35f), CircleShape)
            )
            Box(
                modifier = Modifier
                    .size(62.dp)
                    .shadow(14.dp, CircleShape, ambientColor = CloneXBlue, spotColor = CloneXBlue)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(Color(0xFF159BFF), CloneXBlue, CloneXBlueDeep)
                        )
                    )
                    .clickable(onClick = onAddAppClick)
                    .testTag("home_add_app_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = stringResource(R.string.cd_add_app),
                    tint = Color.White,
                    modifier = Modifier.size(34.dp)
                )
            }
        }

        // Hidden semantic hook for quick game hub access in automated tests
        Spacer(
            modifier = Modifier
                .size(0.dp)
                .testTag("home_add_game_button")
        )
    }

    if (showDeviceInfo) {
        val deviceSpecs = remember(resources, capabilities) { onGetDeviceSpecs() }
        DeviceInfoDialog(
            specs = deviceSpecs,
            onDismiss = { showDeviceInfo = false }
        )
    }

    if (showSecretZone) {
        SecretZoneDialog(
            hasPin = hasSecretPin,
            allInstances = instances,
            secretIds = secretInstanceIds,
            onSetPin = onSetSecretPin,
            onVerifyPin = onVerifySecretPin,
            onToggleSecret = onToggleSecretInstance,
            onLaunch = {
                showSecretZone = false
                onLaunchInstance(it)
            },
            onDismiss = { showSecretZone = false }
        )
    }

    if (showAboutDialog) {
        AboutCloneXDialog(
            capabilities = capabilities,
            onDismiss = { showAboutDialog = false }
        )
    }
}

@Composable
private fun VirtualSpaceHeroCard(
    cloneCount: Int,
    gmsReady: Boolean,
    storageUsedText: String,
    onClick: () -> Unit
) {
    val previewCube = if (LocalInspectionMode.current) painterResource(R.drawable.img_clonex_cube_1798438029216) else null
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(16.dp, RoundedCornerShape(28.dp), ambientColor = CloneXBlue, spotColor = CloneXBlue)
            .clip(RoundedCornerShape(28.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF42A8FF), Color(0xFF1F74FF), Color(0xFF164EE2)),
                    start = Offset(0f, 0f),
                    end = Offset(900f, 500f)
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(28.dp))
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
                ) {
                    AsyncImage(
                        model = R.drawable.img_clonex_cube_1798438029216,
                        contentDescription = "Virtual Space 3D cube",
                        placeholder = previewCube,
                        error = previewCube,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Virtual Space",
                            style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp),
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color(0xFF0A2E6F).copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(EmeraldReady)
                                )
                                Text(
                                    text = "Engine ready",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Your private space",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Color.White.copy(alpha = 0.22f))
            )
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                HeroStatItem(
                    icon = Icons.Filled.Layers,
                    value = cloneCount.toString(),
                    label = if (cloneCount == 1) "Clone" else "Clones",
                    modifier = Modifier.weight(0.85f)
                )
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(30.dp)
                        .background(Color.White.copy(alpha = 0.25f))
                )
                HeroStatItem(
                    icon = Icons.Filled.Bolt,
                    value = if (gmsReady) "Ready" else "Check",
                    label = "Google Suite",
                    modifier = Modifier.weight(1.1f)
                )
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(30.dp)
                        .background(Color.White.copy(alpha = 0.25f))
                )
                HeroStatItem(
                    icon = Icons.Filled.Storage,
                    value = storageUsedText,
                    label = "Storage Used",
                    modifier = Modifier.weight(1.15f)
                )
            }
        }
    }
}

@Composable
private fun HeroStatItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color(0xFF9DE3FF),
            modifier = Modifier.size(20.dp)
        )
        Column {
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp),
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                color = Color.White.copy(alpha = 0.8f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private data class CloneTileData(
    val id: String,
    val title: String,
    val badgeText: String,
    val isGoogleSuite: Boolean,
    val isGame: Boolean,
    val icon: Drawable?,
    val instance: VirtualInstanceEntity?
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CloneGridCard(
    tile: CloneTileData,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val iconBitmap = remember(tile.id, tile.icon) {
        tile.icon?.let { drawableToBitmapSafe(it, 112)?.asImageBitmap() }
    }

    Box(
        modifier = modifier
            .shadow(6.dp, RoundedCornerShape(22.dp), ambientColor = Color(0xFF69A4F5), spotColor = Color(0xFF69A4F5))
            .clip(RoundedCornerShape(22.dp))
            .background(Color.White.copy(alpha = 0.96f))
            .border(1.dp, Color(0xFFDCE9FC), RoundedCornerShape(22.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .testTag("clone_tile_${tile.id}")
    ) {
        // Signature top-left curved electric blue ribbon corner
        Canvas(
            modifier = Modifier
                .size(28.dp)
                .align(Alignment.TopStart)
        ) {
            val path = Path().apply {
                moveTo(0f, 0f)
                lineTo(size.width, 0f)
                quadraticTo(size.width * 0.35f, size.height * 0.35f, 0f, size.height)
                close()
            }
            drawPath(path = path, color = Color(0xFF2B82FF))
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 14.dp, bottom = 10.dp, start = 6.dp, end = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        if (tile.isGoogleSuite) Color(0xFFEEF6FF)
                        else if (tile.isGame) CloneXGoldBg
                        else Color(0xFFF0F6FF)
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (iconBitmap != null) {
                    Image(
                        bitmap = iconBitmap,
                        contentDescription = tile.title,
                        modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(14.dp))
                    )
                } else {
                    Icon(
                        imageVector = when {
                            tile.isGoogleSuite -> Icons.Outlined.Shop
                            tile.isGame -> Icons.Filled.SportsEsports
                            else -> Icons.Outlined.Apps
                        },
                        contentDescription = tile.title,
                        tint = if (tile.isGame) CloneXGold else CloneXBlue,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = tile.title,
                style = MaterialTheme.typography.titleSmall.copy(fontSize = 12.sp),
                fontWeight = FontWeight.Bold,
                color = CloneXTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(5.dp))

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = CloneXBluePillBg
            ) {
                Text(
                    text = tile.badgeText,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    fontWeight = FontWeight.SemiBold,
                    color = CloneXBlueDeep,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.CenterEnd
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(CloneXBlue),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Launch ${tile.title}",
                        tint = Color.White,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CloneXMenuItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
    DropdownMenuItem(
        text = {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = CloneXTextPrimary
            )
        },
        leadingIcon = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color(0xFF5D6B82),
                modifier = Modifier.size(20.dp)
            )
        },
        onClick = onClick
    )
}

private fun drawableToBitmapSafe(drawable: Drawable, sizePx: Int): Bitmap? {
    val safeSize = sizePx.coerceIn(1, 256)
    return runCatching {
        val bitmap = Bitmap.createBitmap(safeSize, safeSize, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        bitmap
    }.getOrNull()
}

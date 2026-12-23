package com.smarak.uniland.feature.settings

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smarak.core.common.EcoAccentColor
import com.smarak.core.common.IslandActivityItem
import com.smarak.core.common.IslandActivityType
import com.smarak.core.common.IslandThemeMode
import com.smarak.core.common.UnilandSettings
import com.smarak.core.communication.EcosystemContract
import com.smarak.core.datastore.UnilandPreferences
import com.smarak.core.design.UniCard
import com.smarak.core.design.UniDesign
import com.smarak.core.design.UniPermissionCard
import com.smarak.core.design.UniSectionHeader
import com.smarak.core.design.UniSliderRow
import com.smarak.core.design.UniStatusChip
import com.smarak.core.design.UniToggleRow
import com.smarak.core.permissions.PermissionUtils
import com.smarak.core.rust.UnilandNative
import com.smarak.uniland.feature.notifications.IslandActivityHub
import com.smarak.uniland.feature.notifications.UnilandNotificationListenerService
import com.smarak.uniland.feature.overlay.UnilandOverlayService
import kotlinx.coroutines.launch

@Composable
fun UnilandHomeScreen(
    prefs: UnilandPreferences,
    onNavigateCalibration: () -> Unit,
    onNavigateShare: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings by prefs.settingsFlow.collectAsState(initial = UnilandSettings())
    val activities by IslandActivityHub.activities.collectAsState()

    var hasOverlay by remember { mutableStateOf(PermissionUtils.canDrawOverlays(context)) }
    var hasNotifAccess by remember {
        mutableStateOf(PermissionUtils.isNotificationListenerEnabled(context, UnilandNotificationListenerService::class.java))
    }
    var hasPostNotif by remember { mutableStateOf(PermissionUtils.hasPostNotifications(context)) }
    var ignoresBattery by remember { mutableStateOf(PermissionUtils.isIgnoringBatteryOptimizations(context)) }

    val postNotifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted -> hasPostNotif = granted }

    LaunchedEffect(Unit) {
        hasOverlay = PermissionUtils.canDrawOverlays(context)
        hasNotifAccess = PermissionUtils.isNotificationListenerEnabled(context, UnilandNotificationListenerService::class.java)
        hasPostNotif = PermissionUtils.hasPostNotifications(context)
        ignoresBattery = PermissionUtils.isIgnoringBatteryOptimizations(context)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Hero Header
        item {
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column {
                        Text(
                            text = "Uniland",
                            style = MaterialTheme.typography.displaySmall,
                            color = UniDesign.colors.textPrimary,
                        )
                        Text(
                            text = "Origin Island Activity Hub · V2338 Ready",
                            style = MaterialTheme.typography.bodySmall,
                            color = UniDesign.colors.textSecondary,
                        )
                    }
                    UniStatusChip(
                        label = if (UnilandNative.isNativeLoaded) "Rust Active" else "Fallback",
                        active = UnilandNative.isNativeLoaded,
                    )
                }
            }
        }

        // Master Island Control Card
        item {
            UniCard(
                containerColor = UniDesign.colors.cardElevated,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFF0A0E17), Color(0xFF141B2D), Color(0xFF0A0E17)),
                            ),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    // Simulated live pill preview
                    Surface(
                        color = Color.Black,
                        border = BorderStroke(1.dp, UniDesign.colors.accent.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(settings.cornerRadiusDp.dp),
                        modifier = Modifier
                            .width(settings.pillWidthDp.dp.coerceIn(120.dp, 220.dp))
                            .height(settings.pillHeightDp.dp.coerceIn(30.dp, 42.dp)),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.padding(horizontal = 12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(UniDesign.colors.accent),
                            )
                            Text(
                                text = if (UnilandOverlayService.isRunning) "${activities.size} active" else "Standby",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (UnilandOverlayService.isRunning) UniDesign.colors.success
                                        else UniDesign.colors.textSecondary,
                                    ),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            if (!hasOverlay) {
                                PermissionUtils.openOverlaySettings(context)
                            } else if (UnilandOverlayService.isRunning) {
                                UnilandOverlayService.stop(context)
                            } else {
                                UnilandOverlayService.start(context)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = UniDesign.colors.accent),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (UnilandOverlayService.isRunning) "Stop Island" else "Start Island")
                    }
                    OutlinedButton(
                        onClick = onNavigateCalibration,
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Rounded.Tune, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Calibrate")
                    }
                }
            }
        }

        // Quick Demo Activity Triggers (verify real overlay pill states immediately!)
        item {
            UniSectionHeader("Live Activity Preview")
            UniCard {
                Text(
                    text = "Trigger a real activity inside the overlay to test Dual-Island pairing, expansion, and cutout alignment.",
                    style = MaterialTheme.typography.bodySmall,
                    color = UniDesign.colors.textSecondary,
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            IslandActivityHub.putEcosystemActivity(
                                IslandActivityItem(
                                    id = "demo_timer",
                                    type = IslandActivityType.TIMER,
                                    sourcePackage = context.packageName,
                                    title = "Focus Timer",
                                    subtitle = "14:59 remaining",
                                    isUrgent = true,
                                    progress = 0.65f,
                                    startTimeMs = System.currentTimeMillis(),
                                ),
                            )
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Rounded.Timer, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Timer", fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = {
                            IslandActivityHub.putEcosystemActivity(
                                IslandActivityItem(
                                    id = "demo_download",
                                    type = IslandActivityType.DOWNLOAD,
                                    sourcePackage = context.packageName,
                                    title = "Update",
                                    subtitle = "Downloading package 72%",
                                    progress = 0.72f,
                                ),
                            )
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Rounded.Download, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Download", fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = {
                            IslandActivityHub.removeEcosystemActivity("demo_timer")
                            IslandActivityHub.removeEcosystemActivity("demo_download")
                            IslandActivityHub.clearDeviceStatus()
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Clear", fontSize = 12.sp)
                    }
                }
            }
        }

        // Permission Onboarding Checklist
        item { UniSectionHeader("Permission Checklist") }
        item {
            UniPermissionCard(
                title = "Display over other apps",
                description = "Required to render the floating Origin Island pill above apps.",
                granted = hasOverlay,
                icon = Icons.Rounded.Layers,
                onAction = { PermissionUtils.openOverlaySettings(context) },
            )
        }
        item {
            UniPermissionCard(
                title = "Notification access",
                description = "Enables live notifications, quick replies, and MediaSession playback controls.",
                granted = hasNotifAccess,
                optional = true,
                icon = Icons.Rounded.NotificationsActive,
                onAction = { PermissionUtils.openNotificationListenerSettings(context) },
            )
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            item {
                UniPermissionCard(
                    title = "Foreground notifications",
                    description = "Required on Android 13–16 to keep the overlay service reliable.",
                    granted = hasPostNotif,
                    icon = Icons.Rounded.NotificationsActive,
                    onAction = { postNotifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                )
            }
        }
        item {
            UniPermissionCard(
                title = "Battery unrestricted",
                description = "Prevents OriginOS from suspending the island service while multitasking.",
                granted = ignoresBattery,
                optional = true,
                icon = Icons.Rounded.BatteryChargingFull,
                onAction = { PermissionUtils.openBatteryOptimizationSettings(context) },
            )
        }

        // Ecosystem Launcher Strip
        item { UniSectionHeader("Uni Ecosystem Apps") }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                EcosystemAppTile(
                    label = "Unigal",
                    icon = Icons.Rounded.PhotoLibrary,
                    installed = EcosystemContract.isPackageInstalled(context, EcosystemContract.PKG_UNIGAL),
                    modifier = Modifier.weight(1f),
                ) { EcosystemContract.launchEcosystemApp(context, EcosystemContract.PKG_UNIGAL, "Unigal") }
                EcosystemAppTile(
                    label = "Unicam",
                    icon = Icons.Rounded.CameraAlt,
                    installed = EcosystemContract.isPackageInstalled(context, EcosystemContract.PKG_UNICAM),
                    modifier = Modifier.weight(1f),
                ) { EcosystemContract.launchEcosystemApp(context, EcosystemContract.PKG_UNICAM, "Unicam") }
                EcosystemAppTile(
                    label = "Unicall",
                    icon = Icons.Rounded.Call,
                    installed = EcosystemContract.isPackageInstalled(context, EcosystemContract.PKG_UNICALL),
                    modifier = Modifier.weight(1f),
                ) { EcosystemContract.launchEcosystemApp(context, EcosystemContract.PKG_UNICALL, "Unicall") }
            }
        }

        item { Spacer(Modifier.height(92.dp)) }
    }
}

@Composable
private fun EcosystemAppTile(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    installed: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    UniCard(modifier = modifier, onClick = onClick) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (installed) UniDesign.colors.accent else UniDesign.colors.textSecondary,
                modifier = Modifier.size(24.dp),
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = UniDesign.colors.textPrimary,
            )
            Text(
                text = if (installed) "Installed" else "Not found",
                style = MaterialTheme.typography.labelSmall,
                color = UniDesign.colors.textSecondary,
            )
        }
    }
}

@Composable
fun CalibrationScreen(prefs: UnilandPreferences) {
    val scope = rememberCoroutineScope()
    val settings by prefs.settingsFlow.collectAsState(initial = UnilandSettings())

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "Calibration",
                        style = MaterialTheme.typography.headlineMedium,
                        color = UniDesign.colors.textPrimary,
                    )
                    Text(
                        text = "Live preview calibrated for Vivo V2338 punch-hole",
                        style = MaterialTheme.typography.bodySmall,
                        color = UniDesign.colors.textSecondary,
                    )
                }
                OutlinedButton(onClick = { scope.launch { prefs.resetCalibration() } }) {
                    Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Reset")
                }
            }
        }

        // Interactive Cutout Preview Frame
        item {
            UniCard(containerColor = Color(0xFF0A0C12)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(104.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0xFF151924))
                        .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(20.dp)),
                ) {
                    // Display cutout indicator (V2338: 64px / 23dp centered)
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .offset(y = 10.dp)
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF2E374A))
                            .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape),
                    )
                    // Calibrated Island Pill Overlay
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .offset(
                                x = settings.horizontalOffsetDp.dp * 0.6f,
                                y = settings.verticalOffsetDp.dp,
                            ),
                    ) {
                        Surface(
                            color = when (settings.themeMode) {
                                IslandThemeMode.RETRO_DARK -> Color(0xFF17130E)
                                IslandThemeMode.FROSTED_GLASS -> Color(0xCC1E2430)
                                else -> Color.Black
                            },
                            border = BorderStroke(1.dp, UniDesign.colors.accent.copy(alpha = 0.6f)),
                            shape = RoundedCornerShape(settings.cornerRadiusDp.dp),
                            modifier = Modifier
                                .width(settings.pillWidthDp.dp.coerceIn(112.dp, 240.dp))
                                .height(settings.pillHeightDp.dp.coerceIn(28.dp, 46.dp)),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.padding(horizontal = 12.dp),
                            ) {
                                Icon(Icons.Rounded.GraphicEq, null, tint = UniDesign.colors.accent, modifier = Modifier.size(16.dp))
                                Text("Uniland", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                Box(Modifier.size(8.dp).clip(CircleShape).background(Color(0xFF10B981)))
                            }
                        }
                        Spacer(Modifier.width(settings.secondaryBubbleOffsetDp.dp))
                        Surface(
                            color = Color.Black,
                            border = BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.7f)),
                            shape = CircleShape,
                            modifier = Modifier.size(settings.pillHeightDp.dp.coerceIn(28.dp, 46.dp)),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Timer, null, tint = Color(0xFFF59E0B), modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }

        // Dimensions Sliders
        item {
            UniSectionHeader("Position & Geometry")
            UniCard {
                UniSliderRow(
                    label = "Horizontal Offset",
                    value = settings.horizontalOffsetDp,
                    valueRange = -80f..80f,
                    displayValue = "${settings.horizontalOffsetDp.toInt()} dp",
                    onValueChange = { v -> scope.launch { prefs.update { it.copy(horizontalOffsetDp = v) } } },
                )
                UniSliderRow(
                    label = "Vertical Offset",
                    value = settings.verticalOffsetDp,
                    valueRange = 0f..56f,
                    displayValue = "${settings.verticalOffsetDp.toInt()} dp",
                    onValueChange = { v -> scope.launch { prefs.update { it.copy(verticalOffsetDp = v) } } },
                )
                UniSliderRow(
                    label = "Pill Width",
                    value = settings.pillWidthDp,
                    valueRange = 112f..250f,
                    displayValue = "${settings.pillWidthDp.toInt()} dp",
                    onValueChange = { v -> scope.launch { prefs.update { it.copy(pillWidthDp = v) } } },
                )
                UniSliderRow(
                    label = "Pill Height",
                    value = settings.pillHeightDp,
                    valueRange = 28f..48f,
                    displayValue = "${settings.pillHeightDp.toInt()} dp",
                    onValueChange = { v -> scope.launch { prefs.update { it.copy(pillHeightDp = v) } } },
                )
                UniSliderRow(
                    label = "Corner Radius",
                    value = settings.cornerRadiusDp,
                    valueRange = 8f..32f,
                    displayValue = "${settings.cornerRadiusDp.toInt()} dp",
                    onValueChange = { v -> scope.launch { prefs.update { it.copy(cornerRadiusDp = v) } } },
                )
                UniSliderRow(
                    label = "Secondary Bubble Gap",
                    value = settings.secondaryBubbleOffsetDp,
                    valueRange = 2f..24f,
                    displayValue = "${settings.secondaryBubbleOffsetDp.toInt()} dp",
                    onValueChange = { v -> scope.launch { prefs.update { it.copy(secondaryBubbleOffsetDp = v) } } },
                )
            }
        }

        // Themes & Opacity
        item {
            UniSectionHeader("Island Theme")
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(IslandThemeMode.entries) { mode ->
                    val selected = settings.themeMode == mode
                    Surface(
                        color = if (selected) UniDesign.colors.accentSoft else UniDesign.colors.card,
                        border = BorderStroke(
                            1.dp,
                            if (selected) UniDesign.colors.accent else UniDesign.colors.border,
                        ),
                        shape = RoundedCornerShape(16.dp),
                        onClick = { scope.launch { prefs.update { it.copy(themeMode = mode) } } },
                    ) {
                        Text(
                            text = mode.label,
                            color = if (selected) UniDesign.colors.accent else UniDesign.colors.textPrimary,
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        )
                    }
                }
            }
        }

        item {
            UniCard {
                UniSliderRow(
                    label = "Overlay Opacity",
                    value = settings.customOpacity,
                    valueRange = 0.55f..1.0f,
                    displayValue = "${(settings.customOpacity * 100).toInt()}%",
                    onValueChange = { v -> scope.launch { prefs.update { it.copy(customOpacity = v) } } },
                )
                UniSliderRow(
                    label = "Auto-Hide Delay",
                    value = settings.autoHideDelaySeconds.toFloat(),
                    valueRange = 2f..20f,
                    displayValue = "${settings.autoHideDelaySeconds}s",
                    onValueChange = { v -> scope.launch { prefs.update { it.copy(autoHideDelaySeconds = v.toInt()) } } },
                )
                UniSliderRow(
                    label = "Animation Speed",
                    value = settings.shared.animationSpeed,
                    valueRange = 0.6f..1.6f,
                    displayValue = "%.1fx".format(settings.shared.animationSpeed),
                    onValueChange = { v ->
                        scope.launch { prefs.update { it.copy(shared = it.shared.copy(animationSpeed = v)) } }
                    },
                )
            }
        }

        item { Spacer(Modifier.height(92.dp)) }
    }
}

@Composable
fun UnilandSettingsScreen(prefs: UnilandPreferences) {
    val scope = rememberCoroutineScope()
    val settings by prefs.settingsFlow.collectAsState(initial = UnilandSettings())

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Text(
                text = "Settings",
                style = MaterialTheme.typography.headlineMedium,
                color = UniDesign.colors.textPrimary,
            )
        }

        item {
            UniSectionHeader("Shared Ecosystem Theme")
            UniCard {
                UniToggleRow(
                    title = "Dark Mode (OLED)",
                    subtitle = "Optimized dark surface matching OriginOS night aesthetic.",
                    checked = settings.shared.darkTheme,
                    icon = Icons.Rounded.Palette,
                    onCheckedChange = { v ->
                        scope.launch { prefs.update { it.copy(shared = it.shared.copy(darkTheme = v)) } }
                    },
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    EcoAccentColor.entries.forEach { accent ->
                        val selected = settings.shared.accentId == accent.id
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color(accent.hex))
                                .border(
                                    width = if (selected) 3.dp else 1.dp,
                                    color = if (selected) Color.White else Color.Transparent,
                                    shape = CircleShape,
                                )
                                .clickable {
                                    scope.launch {
                                        prefs.update { it.copy(shared = it.shared.copy(accentId = accent.id)) }
                                    }
                                },
                        )
                    }
                }
            }
        }

        item {
            UniSectionHeader("Activity Visibility & Behaviour")
            UniCard {
                UniToggleRow(
                    title = "Media Activities",
                    subtitle = "Spotify, YouTube, Watchkitty, podcasts, and players",
                    checked = settings.showMedia,
                    onCheckedChange = { v -> scope.launch { prefs.update { it.copy(showMedia = v) } } },
                )
                UniToggleRow(
                    title = "Notifications & Quick Reply",
                    subtitle = "Message previews and inline RemoteInput responses",
                    checked = settings.showNotifications,
                    onCheckedChange = { v -> scope.launch { prefs.update { it.copy(showNotifications = v) } } },
                )
                UniToggleRow(
                    title = "Calls",
                    subtitle = "Notification calls and explicit Unicall live status",
                    checked = settings.showCalls,
                    onCheckedChange = { v -> scope.launch { prefs.update { it.copy(showCalls = v) } } },
                )
                UniToggleRow(
                    title = "Timers & Downloads",
                    subtitle = "Progress bars and countdown indicators",
                    checked = settings.showTimersAndDownloads,
                    onCheckedChange = { v -> scope.launch { prefs.update { it.copy(showTimersAndDownloads = v) } } },
                )
                UniToggleRow(
                    title = "Charging Indicator",
                    subtitle = "Show live charging percentage on plug-in",
                    checked = settings.showCharging,
                    onCheckedChange = { v -> scope.launch { prefs.update { it.copy(showCharging = v) } } },
                )
                UniToggleRow(
                    title = "Show in Landscape",
                    subtitle = "Adapt pill alignment when display rotates",
                    checked = settings.showInLandscape,
                    onCheckedChange = { v -> scope.launch { prefs.update { it.copy(showInLandscape = v) } } },
                )
                UniToggleRow(
                    title = "Drag to Reposition",
                    subtitle = "Unlock horizontal dragging directly on the overlay pill",
                    checked = settings.dragToReposition,
                    icon = Icons.Rounded.OpenWith,
                    onCheckedChange = { v -> scope.launch { prefs.update { it.copy(dragToReposition = v) } } },
                )
                UniToggleRow(
                    title = "Battery-Saving Animations",
                    subtitle = "Freeze waveform & simplify transitions on low battery",
                    checked = settings.batterySaverAnimations,
                    icon = Icons.Rounded.Speed,
                    onCheckedChange = { v -> scope.launch { prefs.update { it.copy(batterySaverAnimations = v) } } },
                )
            }
        }

        item {
            UniSectionHeader("Vivo OriginOS Battery Guide")
            UniCard {
                Text(
                    text = "For uninterrupted Origin Island updates on OriginOS 6:\n" +
                        "1. Open Settings → Battery → Background power consumption management.\n" +
                        "2. Select Uniland → Allow high background power usage.\n" +
                        "3. In Recents, pull down on Uniland and tap Lock.\n" +
                        "4. Enable Autostart in iManager if desired.",
                    style = MaterialTheme.typography.bodySmall,
                    color = UniDesign.colors.textSecondary,
                    lineHeight = 19.sp,
                )
            }
        }

        item { Spacer(Modifier.height(92.dp)) }
    }
}

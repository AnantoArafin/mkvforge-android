// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 AnantoArafin

package org.mkvforge.mobile.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import org.mkvforge.mobile.BuildConfig
import org.mkvforge.mobile.R
import org.mkvforge.mobile.engine.CommandBuilder
import org.mkvforge.mobile.engine.EngineStatus
import org.mkvforge.mobile.model.ThemeMode
import org.mkvforge.mobile.model.ThemePalette
import org.mkvforge.mobile.model.formatBytes
import org.mkvforge.mobile.ui.AppUpdateUiState
import org.mkvforge.mobile.updates.AppUpdateInstaller
import org.mkvforge.mobile.ui.CoreUpdateUiState
import org.mkvforge.mobile.ui.LogRecorderUiState
import org.mkvforge.mobile.ui.StorageUiState
import org.mkvforge.mobile.ui.StressUiState
import org.mkvforge.mobile.ui.components.Banner
import org.mkvforge.mobile.ui.components.DestinationRow
import org.mkvforge.mobile.ui.components.LocalBottomDockInset
import org.mkvforge.mobile.ui.components.ScreenHeader
import org.mkvforge.mobile.ui.components.ScreenHorizontalPadding
import org.mkvforge.mobile.ui.components.SectionHeader
import org.mkvforge.mobile.ui.components.ToggleRow
import org.mkvforge.mobile.ui.components.WorkbenchCard
import org.mkvforge.mobile.ui.theme.Tangerine
import org.mkvforge.mobile.updates.AppUpdateChecker
import org.mkvforge.mobile.updates.CoreUpdateChecker

private data class SettingsSection(val title: String, val summary: String, val icon: ImageVector)

private val SETTINGS_SECTIONS = listOf(
    SettingsSection("Appearance", "Theme, palette and lite mode", Icons.Rounded.Palette),
    SettingsSection("Storage", "Storage use, output folder and cache", Icons.Rounded.Storage),
    SettingsSection("Notifications", "Job results and background work", Icons.Rounded.Notifications),
    SettingsSection("Updates", "App version and new releases", Icons.Rounded.SystemUpdate),
    SettingsSection("Engine", "Native tools, stress test and logs", Icons.Rounded.Bolt),
    SettingsSection("About", "Version, licenses and developer mode", Icons.Rounded.CheckCircle),
)
private const val DEVELOPER_MODE_TAPS = 7
private const val OWNER_NAME = "AnantoArafin"
private const val OWNER_URL = "https://github.com/AnantoArafin"

@Composable
fun SettingsScreen(
    tab: Int,
    onSetTab: (Int) -> Unit,
    engine: EngineStatus,
    stress: StressUiState,
    logRecorder: LogRecorderUiState,
    themeMode: ThemeMode,
    palette: ThemePalette,
    dynamicColor: Boolean,
    liteMode: Boolean,
    destinationSet: Boolean,
    destinationLabel: String,
    defaultFolderEnabled: Boolean,
    notificationsAllowed: Boolean,
    notificationsEnabled: Boolean,
    batteryOptimized: Boolean,
    developerMode: Boolean,
    coreUpdate: CoreUpdateUiState,
    appUpdate: AppUpdateUiState,
    autoCheckAppUpdates: Boolean,
    storage: StorageUiState,
    onRefreshStorage: () -> Unit,
    onClearCache: () -> Unit,
    onNotify: (String) -> Unit,
    onSetTheme: (ThemeMode) -> Unit,
    onSetPalette: (ThemePalette) -> Unit,
    onSetDynamicColor: (Boolean) -> Unit,
    onSetLiteMode: (Boolean) -> Unit,
    onSetDefaultFolder: (Boolean) -> Unit,
    onChooseDestination: () -> Unit,
    onClearStaging: () -> Unit,
    onSetNotificationsEnabled: (Boolean) -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onDisableBatteryOptimization: () -> Unit,
    onCheckAppUpdates: () -> Unit,
    onStartAppUpdate: () -> Unit,
    onSetAutoCheckAppUpdates: (Boolean) -> Unit,
    onSetPreferredInstaller: (String?) -> Unit,
    onRefreshEngine: () -> Unit,
    onRunStressTest: () -> Unit,
    onEnableDeveloperMode: () -> Unit,
    onDisableDeveloperMode: () -> Unit,
    onCheckCoreUpdates: () -> Unit,
    onSendTestNotification: () -> Unit,
    onStartLogRecording: () -> Unit,
    onStopLogRecording: () -> Unit,
    onSaveLogTxt: () -> Unit,
) {
    val bottomInset = LocalBottomDockInset.current
    LaunchedEffect(tab) {
        if (tab == 1) onRefreshStorage()
    }
    // A plain scroll column keeps section open/close swaps out of LazyColumn subcomposition,
    // which could hit a Compose runtime crash when the big About tree closes.
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(top = 20.dp, bottom = bottomInset + 28.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp),
    ) {
        Column(modifier = Modifier.padding(horizontal = ScreenHorizontalPadding)) {
            ScreenHeader(title = "Settings", subtitle = "Theme, output, notifications, updates and engine.")
            Spacer(Modifier.height(14.dp))
        }
        Column(
            modifier = Modifier.padding(horizontal = ScreenHorizontalPadding),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SETTINGS_SECTIONS.forEachIndexed { index, section ->
                SettingsSectionHeader(
                    section = section,
                    expanded = tab == index,
                    onClick = { onSetTab(if (tab == index) -1 else index) },
                )
                if (tab != index) return@forEachIndexed
                key(index) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        SettingsSectionContent(
                            index = index,
                            engine = engine,
                            stress = stress,
                            logRecorder = logRecorder,
                            themeMode = themeMode,
                            palette = palette,
                            dynamicColor = dynamicColor,
                            liteMode = liteMode,
                            destinationSet = destinationSet,
                            destinationLabel = destinationLabel,
                            defaultFolderEnabled = defaultFolderEnabled,
                            notificationsAllowed = notificationsAllowed,
                            notificationsEnabled = notificationsEnabled,
                            batteryOptimized = batteryOptimized,
                            developerMode = developerMode,
                            coreUpdate = coreUpdate,
                            appUpdate = appUpdate,
                            autoCheckAppUpdates = autoCheckAppUpdates,
                            storage = storage,
                            onRefreshStorage = onRefreshStorage,
                            onClearCache = onClearCache,
                            onNotify = onNotify,
                            onSetTheme = onSetTheme,
                            onSetPalette = onSetPalette,
                            onSetDynamicColor = onSetDynamicColor,
                            onSetLiteMode = onSetLiteMode,
                            onSetDefaultFolder = onSetDefaultFolder,
                            onChooseDestination = onChooseDestination,
                            onClearStaging = onClearStaging,
                            onSetNotificationsEnabled = onSetNotificationsEnabled,
                            onOpenNotificationSettings = onOpenNotificationSettings,
                            onDisableBatteryOptimization = onDisableBatteryOptimization,
                            onCheckAppUpdates = onCheckAppUpdates,
                            onStartAppUpdate = onStartAppUpdate,
                            onSetAutoCheckAppUpdates = onSetAutoCheckAppUpdates,
                            onSetPreferredInstaller = onSetPreferredInstaller,
                            onRefreshEngine = onRefreshEngine,
                            onRunStressTest = onRunStressTest,
                            onEnableDeveloperMode = onEnableDeveloperMode,
                            onDisableDeveloperMode = onDisableDeveloperMode,
                            onCheckCoreUpdates = onCheckCoreUpdates,
                            onSendTestNotification = onSendTestNotification,
                            onStartLogRecording = onStartLogRecording,
                            onStopLogRecording = onStopLogRecording,
                            onSaveLogTxt = onSaveLogTxt,
                        )
                        Spacer(Modifier.height(6.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionHeader(
    section: SettingsSection,
    expanded: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = if (expanded) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
        contentColor = if (expanded) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (expanded) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceContainerHigh),
                contentAlignment = Alignment.Center,
            ) {
                Icon(section.icon, contentDescription = null, modifier = Modifier.size(19.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(section.title, style = MaterialTheme.typography.titleSmall)
                Text(
                    section.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (expanded) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f) else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                imageVector = Icons.Rounded.ExpandMore,
                contentDescription = if (expanded) "Collapse ${section.title}" else "Open ${section.title}",
                modifier = Modifier.size(22.dp).rotate(if (expanded) 180f else 0f),
            )
        }
    }
}

@Composable
private fun SettingsSectionContent(
    index: Int,
    engine: EngineStatus,
    stress: StressUiState,
    logRecorder: LogRecorderUiState,
    themeMode: ThemeMode,
    palette: ThemePalette,
    dynamicColor: Boolean,
    liteMode: Boolean,
    destinationSet: Boolean,
    destinationLabel: String,
    defaultFolderEnabled: Boolean,
    notificationsAllowed: Boolean,
    notificationsEnabled: Boolean,
    batteryOptimized: Boolean,
    developerMode: Boolean,
    coreUpdate: CoreUpdateUiState,
    appUpdate: AppUpdateUiState,
    autoCheckAppUpdates: Boolean,
    storage: StorageUiState,
    onRefreshStorage: () -> Unit,
    onClearCache: () -> Unit,
    onNotify: (String) -> Unit,
    onSetTheme: (ThemeMode) -> Unit,
    onSetPalette: (ThemePalette) -> Unit,
    onSetDynamicColor: (Boolean) -> Unit,
    onSetLiteMode: (Boolean) -> Unit,
    onSetDefaultFolder: (Boolean) -> Unit,
    onChooseDestination: () -> Unit,
    onClearStaging: () -> Unit,
    onSetNotificationsEnabled: (Boolean) -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onDisableBatteryOptimization: () -> Unit,
    onCheckAppUpdates: () -> Unit,
    onStartAppUpdate: () -> Unit,
    onSetAutoCheckAppUpdates: (Boolean) -> Unit,
    onSetPreferredInstaller: (String?) -> Unit,
    onRefreshEngine: () -> Unit,
    onRunStressTest: () -> Unit,
    onEnableDeveloperMode: () -> Unit,
    onDisableDeveloperMode: () -> Unit,
    onCheckCoreUpdates: () -> Unit,
    onSendTestNotification: () -> Unit,
    onStartLogRecording: () -> Unit,
    onStopLogRecording: () -> Unit,
    onSaveLogTxt: () -> Unit,
) {
    when (index) {
        0 -> AppearanceTab(
            themeMode = themeMode,
            palette = palette,
            dynamicColor = dynamicColor,
            liteMode = liteMode,
            onSetTheme = onSetTheme,
            onSetPalette = onSetPalette,
            onSetDynamicColor = onSetDynamicColor,
            onSetLiteMode = onSetLiteMode,
        )
        1 -> StorageTab(
            destinationSet = destinationSet,
            destinationLabel = destinationLabel,
            defaultFolderEnabled = defaultFolderEnabled,
            onSetDefaultFolder = onSetDefaultFolder,
            onChooseDestination = onChooseDestination,
            storage = storage,
            onRefreshStorage = onRefreshStorage,
            onClearStaging = onClearStaging,
            onClearCache = onClearCache,
        )
        2 -> NotificationsTab(
            notificationsAllowed = notificationsAllowed,
            notificationsEnabled = notificationsEnabled,
            batteryOptimized = batteryOptimized,
            onSetNotificationsEnabled = onSetNotificationsEnabled,
            onOpenNotificationSettings = onOpenNotificationSettings,
            onDisableBatteryOptimization = onDisableBatteryOptimization,
        )
        3 -> UpdatesTab(
            appUpdate = appUpdate,
            autoCheckAppUpdates = autoCheckAppUpdates,
            onCheckAppUpdates = onCheckAppUpdates,
            onStartAppUpdate = onStartAppUpdate,
            onSetAutoCheckAppUpdates = onSetAutoCheckAppUpdates,
            onSetPreferredInstaller = onSetPreferredInstaller,
        )
        4 -> EngineTab(
            engine = engine,
            stress = stress,
            logRecorder = logRecorder,
            onRefreshEngine = onRefreshEngine,
            onRunStressTest = onRunStressTest,
            onStartLogRecording = onStartLogRecording,
            onStopLogRecording = onStopLogRecording,
            onSaveLogTxt = onSaveLogTxt,
        )
        else -> AboutTab(
            developerMode = developerMode,
            coreUpdate = coreUpdate,
            notificationsAllowed = notificationsAllowed,
            onEnableDeveloperMode = onEnableDeveloperMode,
            onDisableDeveloperMode = onDisableDeveloperMode,
            onCheckCoreUpdates = onCheckCoreUpdates,
            onSendTestNotification = onSendTestNotification,
            onNotify = onNotify,
        )
    }
}

// ---------------------------------------------------------------------------------------------
// Appearance
// ---------------------------------------------------------------------------------------------

@Composable
private fun AppearanceTab(
    themeMode: ThemeMode,
    palette: ThemePalette,
    dynamicColor: Boolean,
    liteMode: Boolean,
    onSetTheme: (ThemeMode) -> Unit,
    onSetPalette: (ThemePalette) -> Unit,
    onSetDynamicColor: (Boolean) -> Unit,
    onSetLiteMode: (Boolean) -> Unit,
) {
    WorkbenchCard {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionHeader(title = "Theme mode", subtitle = "System follows your device light or dark setting")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                ThemeMode.entries.forEach { mode ->
                    val selected = mode == themeMode
                    Surface(
                        onClick = { onSetTheme(mode) },
                        modifier = Modifier.weight(1f),
                        shape = CircleShape,
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest,
                        contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 11.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = when (mode) {
                                    ThemeMode.System -> Icons.Rounded.Speed
                                    ThemeMode.Light -> Icons.Rounded.LightMode
                                    ThemeMode.Dark -> Icons.Rounded.DarkMode
                                },
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(mode.label, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
    WorkbenchCard {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionHeader(title = "Material theme", subtitle = "Colors for Material 3 components")
            ToggleRow(
                title = "Material You colors",
                subtitle = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    "Use colors from your wallpaper (Android 12 and newer)"
                } else {
                    "Needs Android 12 or newer"
                },
                icon = Icons.Rounded.ColorLens,
                checked = dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
                enabled = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
                onChange = onSetDynamicColor,
            )
            Text("Palette", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ThemePalette.entries.forEach { item ->
                    val selected = !dynamicColor && item == palette
                    Surface(
                        onClick = {
                            if (dynamicColor) onSetDynamicColor(false)
                            onSetPalette(item)
                        },
                        shape = CircleShape,
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest,
                        contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.Palette, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(item.label, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
            if (dynamicColor) {
                Text(
                    "Palette colors are paused while Material You colors are on.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
    WorkbenchCard {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            ToggleRow(
                title = "Lite mode",
                subtitle = "Fewer visual effects and simpler animations for a lighter load",
                icon = Icons.Rounded.Bolt,
                checked = liteMode,
                onChange = onSetLiteMode,
            )
            Text(
                "Lite mode turns off the background glow, gradient hero, card colour fades and screen slide animations.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Storage
// ---------------------------------------------------------------------------------------------

@Composable
private fun StorageTab(
    destinationSet: Boolean,
    destinationLabel: String,
    defaultFolderEnabled: Boolean,
    onSetDefaultFolder: (Boolean) -> Unit,
    onChooseDestination: () -> Unit,
    storage: StorageUiState,
    onRefreshStorage: () -> Unit,
    onClearStaging: () -> Unit,
    onClearCache: () -> Unit,
) {
    WorkbenchCard {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("App storage", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    Text(
                        "What MKV Forge keeps on this device",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                TextButton(onClick = onRefreshStorage, enabled = !storage.loading) {
                    Text(if (storage.loading) "Checking…" else "Refresh")
                }
            }
            StorageRow(
                label = "Staged files",
                detail = "Temporary copies of picked files. They let the native tools read the file.",
                bytes = storage.stagedBytes,
            )
            StorageRow(
                label = "App cache",
                detail = "Temporary job files and downloaded update files.",
                bytes = storage.cacheBytes,
            )
            StorageRow(
                label = "Other app data",
                detail = "Settings, databases and small app files.",
                bytes = storage.otherBytes,
            )
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Total app storage", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                    Text(formatBytes(storage.totalBytes), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                }
            }
            Text(
                "Staged files are temporary. The app deletes them when a job is saved or a session ends. Clear them now to free space at once.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(
                    onClick = onClearStaging,
                    modifier = Modifier.weight(1f).heightIn(min = 46.dp),
                    shape = RoundedCornerShape(16.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                ) {
                    Text("Clear staged files", maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = onClearCache,
                    modifier = Modifier.weight(1f).heightIn(min = 46.dp),
                    shape = RoundedCornerShape(16.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                ) {
                    Text("Clear cache", maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
    WorkbenchCard {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ToggleRow(
                title = "Use this folder as default",
                subtitle = "Save every export here and skip the folder question",
                icon = Icons.Rounded.Folder,
                checked = defaultFolderEnabled,
                onChange = onSetDefaultFolder,
            )
            DestinationRow(
                label = if (destinationSet) "Output folder · $destinationLabel" else "Choose output folder",
                sublabel = if (destinationSet) {
                    if (defaultFolderEnabled) "Exports go straight here. Tap to change the folder." else "Tap to change the folder. You will be asked where to save on export."
                } else {
                    "No folder chosen yet"
                },
                isSet = destinationSet,
                onClick = onChooseDestination,
                tag = "settings_destination",
            )
        }
    }
}

@Composable
private fun StorageRow(label: String, detail: String, bytes: Long) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(10.dp))
        Text(formatBytes(bytes), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
    }
}

// ---------------------------------------------------------------------------------------------
// Notifications
// ---------------------------------------------------------------------------------------------

@Composable
private fun NotificationsTab(
    notificationsAllowed: Boolean,
    notificationsEnabled: Boolean,
    batteryOptimized: Boolean,
    onSetNotificationsEnabled: (Boolean) -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onDisableBatteryOptimization: () -> Unit,
) {
    WorkbenchCard {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            ToggleRow(
                title = "Push notifications",
                subtitle = when {
                    !notificationsAllowed -> "Blocked in Android settings. Tap the switch to open them."
                    notificationsEnabled -> "The system shows a pop-up when a job finishes"
                    else -> "Job result pop-ups are off"
                },
                icon = Icons.Rounded.Notifications,
                checked = notificationsAllowed && notificationsEnabled,
                onChange = { wanted ->
                    if (!notificationsAllowed) onOpenNotificationSettings() else onSetNotificationsEnabled(wanted)
                },
            )
            Text(
                "MKV Forge asks Android directly when a job needs notification permission. It never shows its own permission dialog.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (!notificationsAllowed) {
                FilledTonalButton(
                    onClick = onOpenNotificationSettings,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp),
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Text("Open Android notification settings")
                }
            }
        }
    }
    WorkbenchCard {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Run jobs with the screen off", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(
                if (batteryOptimized) {
                    "Android may stop long jobs when the screen is off. Turn off battery optimization for MKV Forge so jobs can finish in the background."
                } else {
                    "Battery optimization is off for MKV Forge. Jobs keep running while the screen is off."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (batteryOptimized) {
                FilledTonalButton(
                    onClick = onDisableBatteryOptimization,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp),
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Icon(Icons.Rounded.BatteryChargingFull, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Disable battery optimization")
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Updates
// ---------------------------------------------------------------------------------------------

@Composable
private fun UpdatesTab(
    appUpdate: AppUpdateUiState,
    autoCheckAppUpdates: Boolean,
    onCheckAppUpdates: () -> Unit,
    onStartAppUpdate: () -> Unit,
    onSetAutoCheckAppUpdates: (Boolean) -> Unit,
    onSetPreferredInstaller: (String?) -> Unit,
) {
    val context = LocalContext.current
    WorkbenchCard {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionHeader(title = "App updates", subtitle = "Download and install the update inside the app")
            Text(
                "Installed version: ${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE})",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            val status = when {
                appUpdate.checking -> "Checking the latest version…"
                appUpdate.error != null -> "Check failed: ${appUpdate.error}"
                appUpdate.downloading -> if (appUpdate.downloadProgress in 0..100) {
                    "Downloading v${appUpdate.latestVersion}… ${appUpdate.downloadProgress}%"
                } else {
                    "Downloading v${appUpdate.latestVersion}…"
                }
                appUpdate.latestVersion != null && appUpdate.updateAvailable -> "New version available: v${appUpdate.latestVersion}"
                appUpdate.latestVersion != null -> "You have the latest version."
                else -> "Not checked yet."
            }
            Text(
                status,
                style = MaterialTheme.typography.bodySmall,
                color = when {
                    appUpdate.error != null || appUpdate.installError != null -> Tangerine
                    appUpdate.updateAvailable -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
            if (appUpdate.downloading) {
                if (appUpdate.downloadProgress in 0..100) {
                    LinearProgressIndicator(
                        progress = { appUpdate.downloadProgress / 100f },
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
            }
            if (appUpdate.updateAvailable && appUpdate.latestVersion != null && !appUpdate.downloading) {
                val cached = appUpdate.downloadedVersion == appUpdate.latestVersion
                if (cached || appUpdate.apkUrl != null) {
                    FilledTonalButton(
                        onClick = onStartAppUpdate,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp),
                        shape = RoundedCornerShape(16.dp),
                    ) {
                        Icon(Icons.Rounded.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (cached) "Install v${appUpdate.latestVersion}" else "Update to v${appUpdate.latestVersion}")
                    }
                }
                if (cached) {
                    Text(
                        "The update file is saved on the phone. Install it now, or later without downloading it again.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else if (!appUpdate.installAllowed || appUpdate.awaitingInstallPermission) {
                    Text(
                        "Android needs your permission one time to install this update. Turn on \"Allow from this source\" on the Settings screen, then come back.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                appUpdate.installError?.let { message ->
                    Text(
                        message,
                        style = MaterialTheme.typography.bodySmall,
                        color = Tangerine,
                    )
                }
                TextButton(
                    onClick = { openExternalUrl(context, appUpdate.releaseUrl ?: AppUpdateChecker.RELEASES_PAGE) },
                ) {
                    Text("Open the release page")
                }
            }
            // Installer selection
            val installers = remember { AppUpdateInstaller.availableInstallers(context) }
            var showInstallerPicker by remember { mutableStateOf(false) }
            val currentInstallerLabel = when (appUpdate.installerPackage) {
                null -> "System installer"
                else -> installers.firstOrNull { it.first == appUpdate.installerPackage }?.second
                    ?: appUpdate.installerPackage
            }
            Text(
                "Installer: $currentInstallerLabel",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TextButton(onClick = { showInstallerPicker = true }) {
                Text("Choose installer")
            }
            if (AppUpdateInstaller.isShizukuInstalled(context) || AppUpdateInstaller.isDhizukuInstalled(context)) {
                Text(
                    "Shizuku${if (AppUpdateInstaller.isShizukuInstalled(context)) " installed" else ""}" +
                        " · Dhizuku${if (AppUpdateInstaller.isDhizukuInstalled(context)) " installed" else ""}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (showInstallerPicker) {
                androidx.compose.material3.AlertDialog(
                    onDismissRequest = { showInstallerPicker = false },
                    title = { Text("Choose installer") },
                    text = {
                        Column {
                            TextButton(onClick = {
                                onSetPreferredInstaller(null)
                                showInstallerPicker = false
                            }) { Text("System installer") }
                            for ((pkg, label) in installers) {
                                TextButton(onClick = {
                                    onSetPreferredInstaller(pkg)
                                    showInstallerPicker = false
                                }) { Text(label) }
                            }
                            if (installers.isEmpty()) {
                                Text(
                                    "No third-party installers found. Install one (for example InstallerX) and it will appear here.",
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = { showInstallerPicker = false }) { Text("Close") }
                    },
                )
            }
            FilledTonalButton(
                onClick = onCheckAppUpdates,
                enabled = !appUpdate.checking,
                modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp),
                shape = RoundedCornerShape(16.dp),
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (appUpdate.checking) "Checking…" else "Check for updates")
            }
            ToggleRow(
                title = "Check at start",
                subtitle = "Look for a new app version when the app opens",
                icon = Icons.Rounded.SystemUpdate,
                checked = autoCheckAppUpdates,
                onChange = onSetAutoCheckAppUpdates,
            )
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Engine
// ---------------------------------------------------------------------------------------------

@Composable
private fun EngineTab(
    engine: EngineStatus,
    stress: StressUiState,
    logRecorder: LogRecorderUiState,
    onRefreshEngine: () -> Unit,
    onRunStressTest: () -> Unit,
    onStartLogRecording: () -> Unit,
    onStopLogRecording: () -> Unit,
    onSaveLogTxt: () -> Unit,
) {
    val context = LocalContext.current
    WorkbenchCard {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Native engine", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    Text(
                        when {
                            engine.ready -> "Ready · ${engine.toolCount} tools · ${engine.abi}"
                            !engine.checked -> "Checking…"
                            else -> "Not ready · ${engine.abi}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (engine.ready) MaterialTheme.colorScheme.primary else Tangerine,
                    )
                }
                IconButton(onClick = onRefreshEngine) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Re-check native engine", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            val toolLabels = listOf(
                CommandBuilder.MKVMERGE to "mkvmerge · mux and identify",
                CommandBuilder.MKVINFO to "mkvinfo · element tree",
                CommandBuilder.MKVEXTRACT to "mkvextract · demux",
                CommandBuilder.MKVPROPEDIT to "mkvpropedit · edit headers",
            )
            toolLabels.forEach { (tool, label) ->
                val version = engine.tools[tool]
                EngineToolRow(label = label, version = version)
            }
            EngineToolRow(
                label = "ffmpeg · container convert (stream copy)",
                version = engine.ffmpegVersion,
                missing = when {
                    engine.ffmpegVersion != null -> null
                    !engine.checked -> "Checking…"
                    engine.ffmpegError != null -> engine.ffmpegError
                    else -> "Not available on this device"
                },
            )
            EngineToolRow(
                label = "mediainfo · Inspect file details",
                version = engine.mediaInfoVersion,
                missing = when {
                    engine.mediaInfoVersion != null -> null
                    !engine.checked -> "Checking…"
                    engine.mediaInfoError != null -> engine.mediaInfoError
                    else -> "Not available on this device"
                },
            )
            if (engine.checked && !engine.ready && engine.message != null) {
                var copied by remember { mutableStateOf(false) }
                Banner(engine.message, isError = true)
                TextButton(onClick = {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("MKV Forge engine error", engine.message))
                    copied = true
                }) {
                    Text(if (copied) "Error message copied" else "Copy error message")
                }
            }
            TextButton(onClick = onRunStressTest, enabled = engine.ready && !stress.running) {
                Text(
                    if (stress.running) {
                        val progress = stress.progress
                        if (progress.isNotBlank()) "Running stress test… $progress" else "Running stress test…"
                    } else {
                        "Run stress test"
                    },
                )
            }
            val report = stress.report
            if (report != null) {
                var copied by remember { mutableStateOf(false) }
                Banner(report.asText(), isError = !report.ok)
                TextButton(onClick = {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("MKV Forge stress test", report.asText()))
                    copied = true
                }) {
                    Text(if (copied) "Stress result copied" else "Copy stress result")
                }
            }
        }
    }
    BugLogSection(
        log = logRecorder,
        onStart = onStartLogRecording,
        onStop = onStopLogRecording,
        onSaveTxt = onSaveLogTxt,
    )
}

@Composable
private fun EngineToolRow(label: String, version: String?, missing: String? = null) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .size(9.dp)
                .clip(CircleShape)
                .background(if (version != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
            if (version != null) {
                Text(version, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            } else if (missing != null) {
                Text(missing, style = MaterialTheme.typography.labelSmall, color = Tangerine, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
        if (version != null) {
            Icon(Icons.Rounded.CheckCircle, contentDescription = "Working", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun BugLogSection(
    log: LogRecorderUiState,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onSaveTxt: () -> Unit,
) {
    WorkbenchCard {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Bug report log", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(
                "Records app activity for 60 seconds. Start a recording, repeat the problem, then copy the log text or save it as a .txt file.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (log.recording) {
                Text(
                    "Recording… ${log.secondsLeft} s left · ${log.lineCount} lines",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                TextButton(onClick = onStop) { Text("Stop recording now") }
            } else {
                TextButton(onClick = onStart) {
                    Text(if (log.finished) "Start a new 60-second recording" else "Start 60-second recording")
                }
            }
            if (log.finished && log.text.isNotBlank()) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = log.text,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .heightIn(max = 180.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(12.dp),
                    )
                }
                val context = LocalContext.current
                var copied by remember { mutableStateOf(false) }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText("MKV Forge log", log.text))
                        copied = true
                    }) {
                        Text(if (copied) "Log text copied" else "Copy log text")
                    }
                    TextButton(onClick = onSaveTxt) { Text("Save as TXT file") }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// About
// ---------------------------------------------------------------------------------------------

@Composable
private fun OwnerRow() {
    val context = LocalContext.current
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
            onClick = { openExternalUrl(context, OWNER_URL) },
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHighest,
            modifier = Modifier
                .size(56.dp)
                .semantics { contentDescription = "Open $OWNER_NAME on GitHub" },
        ) {
            Image(
                painter = painterResource(R.drawable.owner_avatar),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .clip(MaterialTheme.shapes.small)
                .clickable(role = Role.Button) { openExternalUrl(context, OWNER_URL) }
                .padding(vertical = 2.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(OWNER_NAME, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(
                "Project owner · ideas, direction and bug reports",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AboutTab(
    developerMode: Boolean,
    coreUpdate: CoreUpdateUiState,
    notificationsAllowed: Boolean,
    onEnableDeveloperMode: () -> Unit,
    onDisableDeveloperMode: () -> Unit,
    onCheckCoreUpdates: () -> Unit,
    onSendTestNotification: () -> Unit,
    onNotify: (String) -> Unit,
) {
    val context = LocalContext.current
    var versionTaps by remember(developerMode) { mutableIntStateOf(0) }
    var showLicenses by remember { mutableStateOf(false) }
    var linkCopied by remember { mutableStateOf(false) }
    WorkbenchCard {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("About", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            OwnerRow()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.small)
                    .clickable(enabled = !developerMode) {
                        versionTaps += 1
                        if (versionTaps >= DEVELOPER_MODE_TAPS) {
                            versionTaps = 0
                            onEnableDeveloperMode()
                        }
                    }
                    .padding(vertical = 2.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    "MKV Forge ${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE})",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (!developerMode && versionTaps >= 3) {
                    Text(
                        "Tap ${DEVELOPER_MODE_TAPS - versionTaps} more times to enable developer mode.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Text(
                    "MKV Forge is an independent app. It runs the MKVToolNix command line tools and is not affiliated with or endorsed by the MKVToolNix project. Built with AI tools.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    "Engine: MKVToolNix ${CoreUpdateChecker.BUNDLED_CORE_VERSION} (GPL-2.0), FFmpeg ${CoreUpdateChecker.BUNDLED_FFMPEG_VERSION} (LGPL-2.1-or-later) and MediaInfo ${CoreUpdateChecker.BUNDLED_MEDIAINFO_VERSION} (BSD-2-Clause), stream copy only.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    "App code: GNU GPL v2 or later. No ads, no analytics, no tracking.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                        .combinedClickable(
                            onClick = { openExternalUrl(context, AppUpdateChecker.ISSUES_PAGE) },
                            onLongClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText("MKV Forge repository", AppUpdateChecker.SOURCE_PAGE))
                                linkCopied = true
                                onNotify("GitHub link copied: ${AppUpdateChecker.SOURCE_PAGE}")
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("Report issue", maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                    onClick = { showLicenses = true },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                ) {
                    Text("Licenses", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            if (linkCopied) {
                Text(
                    "Link copied: ${AppUpdateChecker.SOURCE_PAGE}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .clip(MaterialTheme.shapes.small)
                        .clickable(role = Role.Button) {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("MKV Forge repository", AppUpdateChecker.SOURCE_PAGE))
                            onNotify("GitHub link copied: ${AppUpdateChecker.SOURCE_PAGE}")
                        },
                )
            }
        }
    }
    if (developerMode) {
        WorkbenchCard {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Developer mode", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                        Text("Core library update alerts", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    TextButton(onClick = onDisableDeveloperMode) { Text("Turn off") }
                }
                Text(
                    "Bundled core · MKVToolNix ${CoreUpdateChecker.BUNDLED_CORE_VERSION} · FFmpeg ${CoreUpdateChecker.BUNDLED_FFMPEG_VERSION} · MediaInfo ${CoreUpdateChecker.BUNDLED_MEDIAINFO_VERSION}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                val coreStatus = when {
                    coreUpdate.checking -> "Checking the latest core version…"
                    coreUpdate.error != null -> "Check failed: ${coreUpdate.error}"
                    coreUpdate.latestVersion != null -> "Latest MKVToolNix · v${coreUpdate.latestVersion}"
                    else -> "Latest MKVToolNix · not checked yet"
                }
                Text(
                    coreStatus,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (coreUpdate.error != null) Tangerine else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                val ffmpegStatus = when {
                    coreUpdate.checking -> "Checking the latest FFmpeg version…"
                    coreUpdate.ffmpegError != null -> "FFmpeg check failed: ${coreUpdate.ffmpegError}"
                    coreUpdate.ffmpegLatestVersion != null -> "Latest FFmpeg · v${coreUpdate.ffmpegLatestVersion}"
                    else -> "Latest FFmpeg · not checked yet"
                }
                Text(
                    ffmpegStatus,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (coreUpdate.ffmpegError != null) Tangerine else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                val mediaInfoStatus = when {
                    coreUpdate.checking -> "Checking the latest MediaInfo version…"
                    coreUpdate.mediaInfoError != null -> "MediaInfo check failed: ${coreUpdate.mediaInfoError}"
                    coreUpdate.mediaInfoLatestVersion != null -> "Latest MediaInfo (Android) · v${coreUpdate.mediaInfoLatestVersion}"
                    else -> "Latest MediaInfo · not checked yet"
                }
                Text(
                    mediaInfoStatus,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (coreUpdate.mediaInfoError != null) Tangerine else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (coreUpdate.updateAvailable && coreUpdate.latestVersion != null) {
                    Banner(
                        "New MKVToolNix core libraries are available: v${coreUpdate.latestVersion}. The app needs a new build with the updated tools and libraries.",
                        isWarning = false,
                    )
                    TextButton(onClick = { openExternalUrl(context, coreUpdate.releaseUrl ?: CoreUpdateChecker.RELEASES_PAGE) }) {
                        Text("Open MKVToolNix release page")
                    }
                }
                if (coreUpdate.ffmpegUpdateAvailable && coreUpdate.ffmpegLatestVersion != null) {
                    Banner(
                        "A new FFmpeg release is available: v${coreUpdate.ffmpegLatestVersion}. The app needs a new build with the newer FFmpeg binary.",
                        isWarning = false,
                    )
                    TextButton(onClick = { openExternalUrl(context, coreUpdate.ffmpegReleaseUrl ?: CoreUpdateChecker.FFMPEG_RELEASES_PAGE) }) {
                        Text("Open FFmpeg release page")
                    }
                }
                if (coreUpdate.mediaInfoUpdateAvailable && coreUpdate.mediaInfoLatestVersion != null) {
                    Banner(
                        "A new MediaInfo library is available: v${coreUpdate.mediaInfoLatestVersion}. The app needs a new build with the newer MediaInfo library.",
                        isWarning = false,
                    )
                    TextButton(onClick = { openExternalUrl(context, coreUpdate.mediaInfoReleaseUrl ?: CoreUpdateChecker.MEDIAINFO_RELEASES_PAGE) }) {
                        Text("Open MediaInfo release page")
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onCheckCoreUpdates, enabled = !coreUpdate.checking) {
                        Text(if (coreUpdate.checking) "Checking…" else "Check for core updates")
                    }
                    TextButton(onClick = onSendTestNotification) { Text("Test notification") }
                }
                if (!notificationsAllowed) {
                    Text(
                        "Notifications are blocked for this app. Allow them so job results and core update alerts can show.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Tangerine,
                    )
                }
            }
        }
    }
    Banner(
        "MKV Forge is an independent app. It runs the MKVToolNix command line tools and is not affiliated with or endorsed by the MKVToolNix project. The app is built with AI tools; the project owner provides ideas, direction and bug reports.",
        isWarning = true,
    )
    if (showLicenses) {
        LicensesDialog(onClose = { showLicenses = false })
    }
}

@Composable
private fun LicensesDialog(onClose: () -> Unit) {
    val context = LocalContext.current
    val notice = remember {
        runCatching {
            val text = context.assets.open("NOTICE.md").bufferedReader(Charsets.UTF_8).use { it.readText() }
            val gpl = context.assets.open("LICENSE").bufferedReader(Charsets.UTF_8).use { it.readText() }
            text + "\n\n" + gpl
        }.getOrElse { "The license text could not be read. Open the project repository to read it." }
    }
    val licenseNames = remember {
        runCatching { context.assets.list("licenses")?.sorted().orEmpty() }.getOrDefault(emptyList())
    }
    var openLicense by remember { mutableStateOf<String?>(null) }
    val openText = remember(openLicense) {
        openLicense?.let { name ->
            runCatching {
                context.assets.open("licenses/$name").bufferedReader(Charsets.UTF_8).use { it.readText() }
            }.getOrElse { "The license text could not be read." }
        }
    }
    Dialog(onDismissRequest = onClose) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth().heightIn(max = 560.dp),
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    if (openLicense == null) "Licenses and source" else openLicense!!.removeSuffix(".txt"),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(10.dp))
                Column(modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                    if (openLicense == null) {
                        Text(
                            notice,
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (licenseNames.isNotEmpty()) {
                            Spacer(Modifier.height(12.dp))
                            Text("Full license texts", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                            licenseNames.forEach { name ->
                                TextButton(onClick = { openLicense = name }) { Text(name.removeSuffix(".txt")) }
                            }
                        }
                    } else {
                        Text(
                            openText.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (openLicense != null) {
                        TextButton(onClick = { openLicense = null }) { Text("Back") }
                    }
                    TextButton(onClick = onClose) { Text("Close") }
                }
            }
        }
    }
}

private fun openExternalUrl(context: Context, url: String) {
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}

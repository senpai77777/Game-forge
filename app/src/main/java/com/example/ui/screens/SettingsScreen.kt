package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.app.AppCheckStatus
import com.example.app.NetworkStatus
import com.example.ui.components.StudioBadge
import com.example.ui.components.formatBytes
import com.example.ui.theme.AmberForge
import com.example.ui.theme.CoralError
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.NeonMint
import com.example.ui.theme.StudioThemeMode
import com.example.viewmodel.StorageStats

@Composable
fun SettingsScreen(
    themeMode: StudioThemeMode,
    autosaveEnabled: Boolean,
    networkStatus: NetworkStatus,
    appCheckStatus: AppCheckStatus,
    storageStats: StorageStats,
    onSetTheme: (StudioThemeMode) -> Unit,
    onSetAutosave: (Boolean) -> Unit,
    onRefreshStatus: () -> Unit,
    onClearCache: () -> Unit,
    onRestoreDemo: () -> Unit,
    onDeleteAllData: () -> Unit,
) {
    var confirmWipe by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { onRefreshStatus() }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("settings_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text("Settings", style = MaterialTheme.typography.headlineLarge)
                Text(
                    "GameForge Studio v1.0 · com.gameforge.studio",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Theme & Workspace
        item {
            SettingsCard(title = "Appearance & Editor", icon = Icons.Rounded.Info, accent = ElectricPurple) {
                Text("Studio Theme", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StudioThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = mode == themeMode,
                            onClick = { onSetTheme(mode) },
                            label = { Text(mode.label.substringBefore(" ")) }
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Autosave Projects", style = MaterialTheme.typography.titleSmall)
                        Text("Persist scene & script edits locally after 1.6s idle", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = autosaveEnabled, onCheckedChange = onSetAutosave)
                }
            }
        }

        // AI Service Status
        item {
            SettingsCard(title = "Gemini AI Service Status", icon = Icons.Rounded.AutoAwesome, accent = ElectricPurple) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Firebase AI Logic", style = MaterialTheme.typography.titleSmall)
                    StudioBadge(
                        if (appCheckStatus.initialized) "READY" else appCheckStatus.mode.uppercase(),
                        if (appCheckStatus.initialized) NeonMint else AmberForge
                    )
                }
                Text(
                    "Primary model: gemini-4-hydrogen (LOW thinking)\nFallback model: gemini-3.5-flash-lite (MINIMAL thinking)\nApp Check: ${appCheckStatus.mode} — ${appCheckStatus.detail}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "No private API key is packaged in this APK. Basic local editing, demo projects, 3D/2D previews, and ZIP export work completely free and offline.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Network Status
        item {
            SettingsCard(title = "Network Status", icon = Icons.Rounded.Wifi, accent = ElectricBlue) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(networkStatus.transportLabel, style = MaterialTheme.typography.titleSmall)
                    StudioBadge(
                        if (networkStatus.isConnected) "CONNECTED" else "OFFLINE",
                        if (networkStatus.isConnected) NeonMint else AmberForge
                    )
                }
                Text(
                    "Internet is only used when you explicitly trigger Gemini AI actions.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Local Storage Usage
        item {
            SettingsCard(title = "Local Storage", icon = Icons.Rounded.Storage, accent = NeonMint) {
                StorageRow("Projects & Chat DB", storageStats.databaseBytes)
                StorageRow("Imported Assets", storageStats.assetsBytes)
                StorageRow("Temporary Cache", storageStats.cacheBytes)
                StorageRow("Total Used", storageStats.totalBytes, bold = true)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onClearCache, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.CleaningServices, contentDescription = null)
                        Spacer(Modifier.padding(2.dp))
                        Text("Clear Cache")
                    }
                    OutlinedButton(onClick = onRestoreDemo, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Restore, contentDescription = null)
                        Spacer(Modifier.padding(2.dp))
                        Text("Reset Demo")
                    }
                }
                OutlinedButton(
                    onClick = { confirmWipe = true },
                    border = BorderStroke(1.dp, CoralError.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.DeleteForever, contentDescription = null, tint = CoralError)
                    Spacer(Modifier.padding(4.dp))
                    Text("Delete All Local Data", color = CoralError)
                }
            }
        }

        // Privacy & Safety
        item {
            SettingsCard(title = "Privacy & Security", icon = Icons.Rounded.Security, accent = ElectricBlue) {
                Text(
                    "• Untrusted generated scripts are stored as editable text and never executed natively.\n" +
                        "• The bundled WebGL 3D preview runs inside a restricted WebView sandbox (no file/content access, no popups, minimal bridge).\n" +
                        "• No user files or assets are uploaded automatically.\n" +
                        "• No subscriptions, ads, or fake premium gates are included.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item { Spacer(Modifier.height(20.dp)) }
    }

    if (confirmWipe) {
        AlertDialog(
            onDismissRequest = { confirmWipe = false },
            title = { Text("Delete All Local Data?") },
            text = { Text("This deletes all saved projects, AI conversation history, activity logs, and imported assets on this device. The Forest Adventure Demo will be restored.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmWipe = false
                    onDeleteAllData()
                }) { Text("Delete Everything", color = CoralError) }
            },
            dismissButton = {
                TextButton(onClick = { confirmWipe = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SettingsCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: androidx.compose.ui.graphics.Color,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(icon, contentDescription = null, tint = accent)
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            content()
        }
    }
}

@Composable
private fun StorageRow(label: String, bytes: Long, bold: Boolean = false) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            color = if (bold) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            formatBytes(bytes),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium
        )
    }
}

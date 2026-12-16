package com.pulsebento.monitor.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.pulsebento.monitor.data.model.NetworkUnit
import com.pulsebento.monitor.data.model.SparklineScaleMode
import com.pulsebento.monitor.data.model.StatusLevel
import com.pulsebento.monitor.data.model.TempUnit
import com.pulsebento.monitor.data.model.ThemeMode
import com.pulsebento.monitor.data.preferences.UserSettings
import com.pulsebento.monitor.ui.components.BentoCard
import com.pulsebento.monitor.ui.components.StatusBadge
import com.pulsebento.monitor.ui.theme.PulseTheme
import com.pulsebento.monitor.ui.theme.PulseTypography
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun SettingsScreen(
    settings: UserSettings,
    onThemeModeChange: (ThemeMode) -> Unit,
    onSamplingIntervalChange: (Int) -> Unit,
    onTempUnitChange: (TempUnit) -> Unit,
    onNetworkUnitChange: (NetworkUnit) -> Unit,
    onSparklineScaleModeChange: (SparklineScaleMode) -> Unit,
    onExportBackup: suspend () -> String,
    onImportBackup: suspend (String) -> Boolean,
    modifier: Modifier = Modifier
) {
    val palette = PulseTheme.colors
    val context = LocalContext.current
    var permissionRefreshTrigger by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = runCatching {
                    val json = onExportBackup()
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(json.toByteArray(Charsets.UTF_8))
                        }
                    }
                    true
                }.getOrDefault(false)
                Toast.makeText(
                    context,
                    if (ok) "Backup exported" else "Failed to export backup",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = runCatching {
                    val text = withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    }
                    if (text.isNullOrBlank()) false else onImportBackup(text)
                }.getOrDefault(false)
                Toast.makeText(
                    context,
                    if (ok) "Setup restored from backup" else "Invalid backup file",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        permissionRefreshTrigger++
    }

    val locationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        permissionRefreshTrigger++
    }

    val notificationsGranted = remember(permissionRefreshTrigger) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    val locationGranted = remember(permissionRefreshTrigger) {
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }

    val batteryOptimizedIgnored = remember(permissionRefreshTrigger) {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        pm?.isIgnoringBatteryOptimizations(context.packageName) == true
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Settings",
                    style = PulseTypography.ScreenTitle,
                    color = palette.textPrimary
                )
                Text(
                    text = "Appearance, telemetry sampling, and device permissions",
                    style = PulseTypography.Subtitle,
                    color = palette.textSecondary
                )
            }
        }

        // Appearance
        item {
            BentoCard(modifier = Modifier.fillMaxWidth()) {
                Text(text = "APPEARANCE", style = PulseTypography.CardTitle, color = palette.textSecondary)
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.themeMode == mode,
                            onClick = { onThemeModeChange(mode) },
                            label = { Text(mode.label, style = PulseTypography.MicroBadge) }
                        )
                    }
                }
            }
        }

        // Telemetry & Units
        item {
            BentoCard(modifier = Modifier.fillMaxWidth()) {
                Text(text = "TELEMETRY & UNITS", style = PulseTypography.CardTitle, color = palette.textSecondary)
                Spacer(modifier = Modifier.height(10.dp))

                Text(text = "Live Sampling Interval", style = PulseTypography.Subtitle, color = palette.textPrimary)
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(1, 2, 5, 10).forEach { sec ->
                        FilterChip(
                            selected = settings.samplingIntervalSeconds == sec,
                            onClick = { onSamplingIntervalChange(sec) },
                            label = { Text("${sec}s", style = PulseTypography.MicroBadge) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(text = "Temperature Unit", style = PulseTypography.Subtitle, color = palette.textPrimary)
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TempUnit.entries.forEach { unit ->
                        FilterChip(
                            selected = settings.tempUnit == unit,
                            onClick = { onTempUnitChange(unit) },
                            label = { Text(unit.symbol, style = PulseTypography.MicroBadge) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(text = "Network Speed Unit", style = PulseTypography.Subtitle, color = palette.textPrimary)
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NetworkUnit.entries.forEach { unit ->
                        FilterChip(
                            selected = settings.networkUnit == unit,
                            onClick = { onNetworkUnitChange(unit) },
                            label = { Text(unit.label, style = PulseTypography.MicroBadge) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(text = "Wi-Fi Sparkline Scale", style = PulseTypography.Subtitle, color = palette.textPrimary)
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SparklineScaleMode.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.sparklineScaleMode == mode,
                            onClick = { onSparklineScaleModeChange(mode) },
                            label = { Text(mode.label, style = PulseTypography.MicroBadge) }
                        )
                    }
                }
            }
        }

        // Permissions & Battery Optimization Helper
        item {
            BentoCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "PERMISSIONS & BACKGROUND REFRESH",
                    style = PulseTypography.CardTitle,
                    color = palette.textSecondary
                )
                Spacer(modifier = Modifier.height(10.dp))

                PermissionRow(
                    icon = Icons.Rounded.Notifications,
                    title = "Alert Notifications",
                    subtitle = if (notificationsGranted) "Granted for threshold alerts" else "Required on Android 13+ for alert notifications",
                    granted = notificationsGranted,
                    actionLabel = if (notificationsGranted) "Granted" else "Allow",
                    onAction = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notificationsGranted) {
                            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }
                )

                Spacer(modifier = Modifier.height(10.dp))

                PermissionRow(
                    icon = Icons.Rounded.Wifi,
                    title = "Wi-Fi SSID Access",
                    subtitle = if (locationGranted) "Granted for network name readout" else "Optional: enables SSID display in Wi-Fi card",
                    granted = locationGranted,
                    actionLabel = if (locationGranted) "Granted" else "Allow",
                    onAction = {
                        if (!locationGranted) {
                            locationLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                        }
                    }
                )

                Spacer(modifier = Modifier.height(10.dp))

                PermissionRow(
                    icon = Icons.Rounded.BatteryChargingFull,
                    title = "Battery Optimization",
                    subtitle = if (batteryOptimizedIgnored) "Unrestricted background widget updates" else "Allow unrestricted mode for reliable widget updates",
                    granted = batteryOptimizedIgnored,
                    actionLabel = if (batteryOptimizedIgnored) "Unrestricted" else "Configure",
                    onAction = {
                        runCatching {
                            context.startActivity(
                                Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
                                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                                }
                            )
                        }
                    }
                )
            }
        }

        // Backup & Restore
        item {
            BentoCard(modifier = Modifier.fillMaxWidth()) {
                Text(text = "BACKUP & RESTORE", style = PulseTypography.CardTitle, color = palette.textSecondary)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Export or import your global preferences and per-widget layouts as JSON.",
                    style = PulseTypography.Subtitle,
                    color = palette.textMuted
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { exportLauncher.launch("pulse-bento-backup.json") },
                        modifier = Modifier.weight(1f),
                        border = BorderStroke(1.dp, palette.borderSubtle)
                    ) {
                        Icon(Icons.Rounded.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Export JSON", style = PulseTypography.MicroBadge, color = palette.textPrimary)
                    }
                    OutlinedButton(
                        onClick = { importLauncher.launch(arrayOf("application/json", "text/plain")) },
                        modifier = Modifier.weight(1f),
                        border = BorderStroke(1.dp, palette.borderSubtle)
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Import JSON", style = PulseTypography.MicroBadge, color = palette.textPrimary)
                    }
                }
            }
        }

        // About
        item {
            BentoCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Security,
                        contentDescription = null,
                        tint = palette.accentPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(text = "ABOUT PULSE BENTO", style = PulseTypography.CardTitle, color = palette.textSecondary)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "100% local telemetry — zero ads, zero analytics",
                    style = PulseTypography.CardTitle,
                    color = palette.textPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "All CPU, memory, thermal, Wi-Fi, storage, and battery metrics are sampled directly on-device and never leave your phone.",
                    style = PulseTypography.Subtitle,
                    color = palette.textMuted
                )
            }
        }
    }
}

@Composable
private fun PermissionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    granted: Boolean,
    actionLabel: String,
    onAction: () -> Unit
) {
    val palette = PulseTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(icon, contentDescription = null, tint = palette.accentPrimary, modifier = Modifier.size(20.dp))
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(text = title, style = PulseTypography.CardTitle, color = palette.textPrimary)
                    StatusBadge(
                        status = if (granted) StatusLevel.NOMINAL else StatusLevel.WARNING,
                        customLabel = if (granted) "OK" else "OPT"
                    )
                }
                Text(text = subtitle, style = PulseTypography.Subtitle, color = palette.textMuted)
            }
        }
        OutlinedButton(
            onClick = onAction,
            enabled = !granted,
            border = BorderStroke(1.dp, palette.borderSubtle)
        ) {
            Text(text = actionLabel, style = PulseTypography.MicroBadge, color = palette.textPrimary)
        }
    }
}

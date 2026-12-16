package com.pulsebento.monitor.ui.screens

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddToHomeScreen
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pulsebento.monitor.data.model.CornerStyle
import com.pulsebento.monitor.data.model.TelemetrySnapshot
import com.pulsebento.monitor.data.model.ThemeMode
import com.pulsebento.monitor.data.model.WallpaperBackdrop
import com.pulsebento.monitor.data.model.WidgetSizeClass
import com.pulsebento.monitor.data.model.WidgetType
import com.pulsebento.monitor.data.preferences.UserSettings
import com.pulsebento.monitor.data.telemetry.TelemetryFormatters
import com.pulsebento.monitor.ui.components.BentoCard
import com.pulsebento.monitor.ui.components.DualStreamSparkline
import com.pulsebento.monitor.ui.components.RadialArcGauge
import com.pulsebento.monitor.ui.components.SegmentedCapsuleMeter
import com.pulsebento.monitor.ui.components.StatusBadge
import com.pulsebento.monitor.ui.components.ThermalSpectrumBar
import com.pulsebento.monitor.ui.theme.ObsidianPalette
import com.pulsebento.monitor.ui.theme.OledPalette
import com.pulsebento.monitor.ui.theme.PulseSemanticColors
import com.pulsebento.monitor.ui.theme.PulseTheme
import com.pulsebento.monitor.ui.theme.PulseTypography
import com.pulsebento.monitor.widget.BatteryWidgetReceiver
import com.pulsebento.monitor.widget.BentoDashboardWidgetReceiver
import com.pulsebento.monitor.widget.CpuWidgetReceiver
import com.pulsebento.monitor.widget.RamWidgetReceiver
import com.pulsebento.monitor.widget.StorageWidgetReceiver
import com.pulsebento.monitor.widget.TempWidgetReceiver
import com.pulsebento.monitor.widget.WifiWidgetReceiver

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WidgetsStudioScreen(
    snapshot: TelemetrySnapshot,
    settings: UserSettings,
    initialWidgetType: WidgetType,
    onThemeModeChange: (ThemeMode) -> Unit,
    onOpacityChange: (Float) -> Unit,
    onCornerStyleChange: (CornerStyle) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = PulseTheme.colors
    val context = LocalContext.current

    var selectedWidget by remember(initialWidgetType) { mutableStateOf(initialWidgetType) }
    var selectedSize by remember { mutableStateOf(WidgetSizeClass.SQUARE_2X2) }
    var backdrop by remember { mutableStateOf(WallpaperBackdrop.DARK_ABSTRACT) }
    var sliderOpacity by remember(settings.widgetOpacity) { mutableFloatStateOf(settings.widgetOpacity) }

    val studioSizes = listOf(
        WidgetSizeClass.SMALL_2X1,
        WidgetSizeClass.SQUARE_2X2,
        WidgetSizeClass.WIDE_4X2
    )

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Widget Studio",
                    style = PulseTypography.ScreenTitle,
                    color = palette.textPrimary
                )
                Text(
                    text = "Customize style and pin Glance widgets to your home screen",
                    style = PulseTypography.Subtitle,
                    color = palette.textSecondary
                )
            }
        }

        // Widget Type FilterChip Row
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WidgetType.entries.forEach { type ->
                    val selected = selectedWidget == type
                    FilterChip(
                        selected = selected,
                        onClick = { selectedWidget = type },
                        label = { Text(type.label, style = PulseTypography.Subtitle) },
                        leadingIcon = if (selected) {
                            { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        } else null,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = palette.accentContainer,
                            selectedLabelColor = palette.accentPrimary,
                            selectedLeadingIconColor = palette.accentPrimary
                        )
                    )
                }
            }
        }

        // Live Preview Stage with Simulated Wallpaper Backdrop
        item {
            val stageBrush = when (backdrop) {
                WallpaperBackdrop.DARK_ABSTRACT -> Brush.linearGradient(
                    listOf(Color(0xFF0F172A), Color(0xFF1E1B4B), Color(0xFF090D16))
                )
                WallpaperBackdrop.LIGHT_PASTEL -> Brush.linearGradient(
                    listOf(Color(0xFFE0E7FF), Color(0xFFFCE7F3), Color(0xFFD1FAE5))
                )
                WallpaperBackdrop.SOLID -> Brush.linearGradient(
                    listOf(Color(0xFF181C24), Color(0xFF181C24))
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "LIVE PREVIEW", style = PulseTypography.CardTitle, color = palette.textSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        WallpaperBackdrop.entries.forEach { bg ->
                            FilterChip(
                                selected = backdrop == bg,
                                onClick = { backdrop = bg },
                                label = { Text(bg.label, style = PulseTypography.MicroBadge) }
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(stageBrush)
                        .border(1.dp, palette.borderSubtle, RoundedCornerShape(24.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    WidgetPreviewCard(
                        widgetType = selectedWidget,
                        sizeClass = selectedSize,
                        snapshot = snapshot,
                        settings = settings,
                        previewOpacity = sliderOpacity
                    )
                }
            }
        }

        // Size Class SingleChoiceSegmentedButtonRow
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(text = "SIZE CLASS", style = PulseTypography.CardTitle, color = palette.textSecondary)
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    studioSizes.forEachIndexed { index, sizeClass ->
                        SegmentedButton(
                            selected = selectedSize == sizeClass,
                            onClick = { selectedSize = sizeClass },
                            shape = SegmentedButtonDefaults.itemShape(index = index, count = studioSizes.size),
                            label = { Text(sizeClass.label, style = PulseTypography.CardTitle) }
                        )
                    }
                }
            }
        }

        // Appearance Controls (Theme, Opacity, Corner Style)
        item {
            BentoCard(modifier = Modifier.fillMaxWidth()) {
                Text(text = "WIDGET STYLING", style = PulseTypography.CardTitle, color = palette.textSecondary)
                Spacer(modifier = Modifier.height(10.dp))

                Text(text = "Theme Palette", style = PulseTypography.Subtitle, color = palette.textPrimary)
                Spacer(modifier = Modifier.height(6.dp))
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

                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(text = "Surface Opacity", style = PulseTypography.Subtitle, color = palette.textPrimary)
                    Text(
                        text = "${(sliderOpacity * 100).toInt()}%",
                        style = PulseTypography.CardTitle,
                        color = palette.accentPrimary
                    )
                }
                Slider(
                    value = sliderOpacity,
                    onValueChange = { sliderOpacity = it },
                    onValueChangeFinished = { onOpacityChange(sliderOpacity) },
                    valueRange = 0.50f..1.0f,
                    colors = SliderDefaults.colors(
                        thumbColor = palette.accentPrimary,
                        activeTrackColor = palette.accentPrimary
                    )
                )

                Spacer(modifier = Modifier.height(6.dp))
                Text(text = "Corner Geometry", style = PulseTypography.Subtitle, color = palette.textPrimary)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CornerStyle.entries.forEach { style ->
                        FilterChip(
                            selected = settings.cornerStyle == style,
                            onClick = { onCornerStyleChange(style) },
                            label = { Text("${style.label} (${style.radiusDp}dp)", style = PulseTypography.MicroBadge) }
                        )
                    }
                }
            }
        }

        // Pin Widget CTA
        item {
            Button(
                onClick = { pinWidgetToHomeScreen(context, selectedWidget) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.accentPrimary,
                    contentColor = Color.White
                )
            ) {
                Icon(Icons.Rounded.AddToHomeScreen, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Pin ${selectedWidget.label} Widget to Home Screen",
                    style = PulseTypography.CardTitle
                )
            }
        }
    }
}

@Composable
private fun WidgetPreviewCard(
    widgetType: WidgetType,
    sizeClass: WidgetSizeClass,
    snapshot: TelemetrySnapshot,
    settings: UserSettings,
    previewOpacity: Float
) {
    val activePalette = when (settings.themeMode) {
        ThemeMode.OLED -> OledPalette
        ThemeMode.OBSIDIAN -> ObsidianPalette
        ThemeMode.MATERIAL_YOU -> PulseTheme.colors
    }
    val cardColor = activePalette.surfaceCard.copy(alpha = previewOpacity)
    val shape = RoundedCornerShape(settings.cornerStyle.radiusDp.dp)

    val previewWidth = when (sizeClass) {
        WidgetSizeClass.SMALL_2X1 -> 156.dp
        WidgetSizeClass.SQUARE_2X2 -> 164.dp
        WidgetSizeClass.WIDE_4X2 -> 300.dp
        WidgetSizeClass.LARGE_4X3 -> 300.dp
    }
    val previewHeight = when (sizeClass) {
        WidgetSizeClass.SMALL_2X1 -> 74.dp
        WidgetSizeClass.SQUARE_2X2 -> 164.dp
        WidgetSizeClass.WIDE_4X2 -> 154.dp
        WidgetSizeClass.LARGE_4X3 -> 185.dp
    }

    Surface(
        modifier = Modifier.size(width = previewWidth, height = previewHeight),
        shape = shape,
        color = cardColor,
        border = BorderStroke(1.dp, activePalette.borderSubtle)
    ) {
        if (sizeClass == WidgetSizeClass.SMALL_2X1) {
            Compact2x1Preview(widgetType, snapshot, settings, activePalette.textPrimary, activePalette.textSecondary)
        } else {
            StandardPreview(widgetType, sizeClass, snapshot, settings, activePalette.textPrimary, activePalette.textSecondary)
        }
    }
}

@Composable
private fun Compact2x1Preview(
    widgetType: WidgetType,
    snapshot: TelemetrySnapshot,
    settings: UserSettings,
    textPrimary: Color,
    textSecondary: Color
) {
    val (label, value, accent) = when (widgetType) {
        WidgetType.CPU -> Triple("CPU", TelemetryFormatters.formatPercent(snapshot.cpu.usagePercent), PulseSemanticColors.statusColor(snapshot.cpu.status))
        WidgetType.RAM -> Triple("RAM", TelemetryFormatters.formatPercent(snapshot.ram.usagePercent), PulseSemanticColors.statusColor(snapshot.ram.status))
        WidgetType.TEMP -> Triple("TEMP", TelemetryFormatters.formatTemperature(snapshot.temp.celsius, settings.tempUnit), PulseSemanticColors.statusColor(snapshot.temp.status))
        WidgetType.WIFI -> Triple("WI-FI", TelemetryFormatters.formatNetworkSpeedCompact(snapshot.wifi.downloadBytesPerSec, settings.networkUnit), PulseSemanticColors.wifiDownload)
        WidgetType.STORAGE -> Triple("STORAGE", TelemetryFormatters.formatPercent(snapshot.storage.usagePercent), PulseSemanticColors.statusColor(snapshot.storage.status))
        WidgetType.BATTERY -> Triple("BATTERY", "${snapshot.battery.levelPercent}%", PulseSemanticColors.statusColor(snapshot.battery.status))
        WidgetType.BENTO -> Triple("PULSE", "${snapshot.healthScore} pts", PulseSemanticColors.statusColor(snapshot.overallStatus))
    }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(text = label, style = PulseTypography.MicroBadge, color = textSecondary, maxLines = 1)
            Text(text = value, style = PulseTypography.MetricCompact, color = textPrimary, maxLines = 1)
        }
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(RoundedCornerShape(50))
                .background(accent)
        )
    }
}

@Composable
private fun StandardPreview(
    widgetType: WidgetType,
    sizeClass: WidgetSizeClass,
    snapshot: TelemetrySnapshot,
    settings: UserSettings,
    textPrimary: Color,
    textSecondary: Color
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        when (widgetType) {
            WidgetType.CPU -> {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("CPU", style = PulseTypography.CardTitle, color = textSecondary, maxLines = 1)
                    StatusBadge(snapshot.cpu.status)
                }
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    RadialArcGauge(
                        progress = snapshot.cpu.usagePercent / 100f,
                        accentColor = PulseSemanticColors.statusColor(snapshot.cpu.status),
                        modifier = Modifier.size(66.dp),
                        strokeWidth = 7.dp
                    )
                    Text(TelemetryFormatters.formatPercent(snapshot.cpu.usagePercent), style = PulseTypography.CardTitle, color = textPrimary, maxLines = 1)
                }
                Text(
                    text = if (snapshot.cpu.currentFreqMhz > 0) "${snapshot.cpu.currentFreqMhz} MHz" else "${snapshot.cpu.coreCount} cores",
                    style = PulseTypography.MicroBadge,
                    color = textSecondary,
                    maxLines = 1
                )
            }

            WidgetType.RAM -> {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("RAM", style = PulseTypography.CardTitle, color = textSecondary, maxLines = 1)
                    StatusBadge(snapshot.ram.status)
                }
                Text(TelemetryFormatters.formatPercent(snapshot.ram.usagePercent), style = PulseTypography.MetricStandard, color = textPrimary, maxLines = 1)
                SegmentedCapsuleMeter(
                    progress = snapshot.ram.usagePercent / 100f,
                    accentColor = PulseSemanticColors.statusColor(snapshot.ram.status)
                )
                Text(TelemetryFormatters.formatBytes(snapshot.ram.usedBytes), style = PulseTypography.MicroBadge, color = textSecondary, maxLines = 1)
            }

            WidgetType.TEMP -> {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("TEMP", style = PulseTypography.CardTitle, color = textSecondary, maxLines = 1)
                    StatusBadge(snapshot.temp.status)
                }
                Text(TelemetryFormatters.formatTemperature(snapshot.temp.celsius, settings.tempUnit), style = PulseTypography.MetricStandard, color = textPrimary, maxLines = 1)
                ThermalSpectrumBar(celsius = snapshot.temp.celsius)
                Text(snapshot.temp.sourceLabel, style = PulseTypography.MicroBadge, color = textSecondary, maxLines = 1)
            }

            WidgetType.WIFI -> {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("WI-FI", style = PulseTypography.CardTitle, color = textSecondary, maxLines = 1)
                    Text(
                        text = snapshot.wifi.ssid,
                        style = PulseTypography.MicroBadge,
                        color = textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                DualStreamSparkline(
                    downloadHistory = snapshot.wifi.downloadHistoryMbps,
                    uploadHistory = snapshot.wifi.uploadHistoryMbps,
                    modifier = Modifier.height(54.dp)
                )
                val downLabel = if (sizeClass == WidgetSizeClass.SQUARE_2X2) {
                    "↓${TelemetryFormatters.formatNetworkSpeedCompact(snapshot.wifi.downloadBytesPerSec, settings.networkUnit)}"
                } else {
                    "↓ ${TelemetryFormatters.formatNetworkSpeed(snapshot.wifi.downloadBytesPerSec, settings.networkUnit)}"
                }
                val upLabel = if (sizeClass == WidgetSizeClass.SQUARE_2X2) {
                    "↑${TelemetryFormatters.formatNetworkSpeedCompact(snapshot.wifi.uploadBytesPerSec, settings.networkUnit)}"
                } else {
                    "↑ ${TelemetryFormatters.formatNetworkSpeed(snapshot.wifi.uploadBytesPerSec, settings.networkUnit)}"
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(downLabel, style = PulseTypography.MicroBadge, color = PulseSemanticColors.wifiDownload, maxLines = 1)
                    Text(upLabel, style = PulseTypography.MicroBadge, color = PulseSemanticColors.wifiUpload, maxLines = 1)
                }
            }

            WidgetType.STORAGE -> {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("STORAGE", style = PulseTypography.CardTitle, color = textSecondary, maxLines = 1)
                    StatusBadge(snapshot.storage.status)
                }
                Text(TelemetryFormatters.formatPercent(snapshot.storage.usagePercent), style = PulseTypography.MetricStandard, color = textPrimary, maxLines = 1)
                SegmentedCapsuleMeter(
                    progress = snapshot.storage.usagePercent / 100f,
                    accentColor = PulseSemanticColors.statusColor(snapshot.storage.status)
                )
                Text("${TelemetryFormatters.formatBytes(snapshot.storage.freeBytes)} free", style = PulseTypography.MicroBadge, color = textSecondary, maxLines = 1)
            }

            WidgetType.BATTERY -> {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("BATTERY", style = PulseTypography.CardTitle, color = textSecondary, maxLines = 1)
                    StatusBadge(snapshot.battery.status)
                }
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    RadialArcGauge(
                        progress = snapshot.battery.levelPercent / 100f,
                        accentColor = if (snapshot.battery.isCharging) PulseSemanticColors.batteryCharging else PulseSemanticColors.statusColor(snapshot.battery.status),
                        modifier = Modifier.size(66.dp),
                        strokeWidth = 7.dp
                    )
                    Text("${snapshot.battery.levelPercent}%", style = PulseTypography.CardTitle, color = textPrimary, maxLines = 1)
                }
                Text(snapshot.battery.chargeType, style = PulseTypography.MicroBadge, color = textSecondary, maxLines = 1)
            }

            WidgetType.BENTO -> {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("PULSE BENTO", style = PulseTypography.CardTitle, color = textSecondary, maxLines = 1)
                    StatusBadge(snapshot.overallStatus)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("CPU", style = PulseTypography.MicroBadge, color = textSecondary, maxLines = 1)
                        Text(TelemetryFormatters.formatPercent(snapshot.cpu.usagePercent), style = PulseTypography.MetricCompact, color = textPrimary, maxLines = 1)
                    }
                    Column {
                        Text("RAM", style = PulseTypography.MicroBadge, color = textSecondary, maxLines = 1)
                        Text(TelemetryFormatters.formatPercent(snapshot.ram.usagePercent), style = PulseTypography.MetricCompact, color = textPrimary, maxLines = 1)
                    }
                    if (sizeClass == WidgetSizeClass.WIDE_4X2) {
                        Column {
                            Text("TEMP", style = PulseTypography.MicroBadge, color = textSecondary, maxLines = 1)
                            Text(TelemetryFormatters.formatTemperature(snapshot.temp.celsius, settings.tempUnit), style = PulseTypography.MetricCompact, color = textPrimary, maxLines = 1)
                        }
                    }
                    Column {
                        Text("BAT", style = PulseTypography.MicroBadge, color = textSecondary, maxLines = 1)
                        Text("${snapshot.battery.levelPercent}%", style = PulseTypography.MetricCompact, color = textPrimary, maxLines = 1)
                    }
                }
                SegmentedCapsuleMeter(
                    progress = snapshot.healthScore / 100f,
                    accentColor = PulseSemanticColors.statusColor(snapshot.overallStatus)
                )
            }
        }
    }
}

fun pinWidgetToHomeScreen(context: Context, widgetType: WidgetType) {
    val receiverClass = when (widgetType) {
        WidgetType.CPU -> CpuWidgetReceiver::class.java
        WidgetType.RAM -> RamWidgetReceiver::class.java
        WidgetType.TEMP -> TempWidgetReceiver::class.java
        WidgetType.WIFI -> WifiWidgetReceiver::class.java
        WidgetType.STORAGE -> StorageWidgetReceiver::class.java
        WidgetType.BATTERY -> BatteryWidgetReceiver::class.java
        WidgetType.BENTO -> BentoDashboardWidgetReceiver::class.java
    }

    val manager = AppWidgetManager.getInstance(context)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && manager.isRequestPinAppWidgetSupported) {
        val provider = ComponentName(context, receiverClass)
        val requested = manager.requestPinAppWidget(provider, null, null)
        if (!requested) {
            Toast.makeText(context, "Launcher declined widget pin request", Toast.LENGTH_SHORT).show()
        }
    } else {
        Toast.makeText(context, "Add Pulse Bento from your launcher's widget drawer", Toast.LENGTH_LONG).show()
    }
}

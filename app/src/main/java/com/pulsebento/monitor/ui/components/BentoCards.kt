package com.pulsebento.monitor.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddToHomeScreen
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.pulsebento.monitor.data.model.MetricType
import com.pulsebento.monitor.data.model.NetworkUnit
import com.pulsebento.monitor.data.model.SparklineScaleMode
import com.pulsebento.monitor.data.model.StatusLevel
import com.pulsebento.monitor.data.model.TelemetrySnapshot
import com.pulsebento.monitor.data.model.TempUnit
import com.pulsebento.monitor.data.telemetry.TelemetryFormatters
import com.pulsebento.monitor.ui.theme.PulseSemanticColors
import com.pulsebento.monitor.ui.theme.PulseTheme
import com.pulsebento.monitor.ui.theme.PulseTypography

@Composable
fun LiveStatusPill(
    isLive: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dotColor by animateColorAsState(
        targetValue = if (isLive) PulseSemanticColors.statusNominal else PulseTheme.colors.textMuted,
        label = "LiveDotColor"
    )
    val containerColor = if (isLive) {
        PulseSemanticColors.statusNominalContainer
    } else {
        PulseTheme.colors.surfaceCardElevated
    }

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onToggle),
        shape = RoundedCornerShape(50),
        color = containerColor,
        border = BorderStroke(1.dp, PulseTheme.colors.borderSubtle)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(
                text = if (isLive) "LIVE" else "PAUSED",
                style = PulseTypography.MicroBadge,
                color = if (isLive) PulseSemanticColors.statusNominal else PulseTheme.colors.textSecondary
            )
        }
    }
}

@Composable
fun StatusBadge(
    status: StatusLevel,
    modifier: Modifier = Modifier,
    customLabel: String? = null
) {
    val color = PulseSemanticColors.statusColor(status)
    val bg = PulseSemanticColors.statusContainer(status)

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = (customLabel ?: status.label).uppercase(),
            style = PulseTypography.MicroBadge,
            color = color
        )
    }
}

@Composable
fun BentoCard(
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    elevated: Boolean = false,
    status: StatusLevel? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = PulseTheme.colors
    val shape = RoundedCornerShape(24.dp)
    val bg = if (elevated) palette.surfaceCardElevated else palette.surfaceCard
    val isCritical = status == StatusLevel.CRITICAL
    val borderColor = if (isCritical) {
        PulseSemanticColors.statusCritical.copy(alpha = 0.45f)
    } else {
        palette.borderSubtle
    }

    Surface(
        modifier = modifier
            .clip(shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = shape,
        color = bg,
        border = BorderStroke(1.dp, borderColor)
    ) {
        val washModifier = if (isCritical) {
            Modifier.background(
                Brush.verticalGradient(
                    colors = listOf(
                        PulseSemanticColors.statusCritical.copy(alpha = 0.08f),
                        Color.Transparent
                    )
                )
            )
        } else {
            Modifier
        }

        Column(
            modifier = washModifier.padding(16.dp),
            content = content
        )
    }
}

@Composable
fun SystemHealthBanner(
    snapshot: TelemetrySnapshot,
    tempUnit: TempUnit,
    modifier: Modifier = Modifier
) {
    val palette = PulseTheme.colors
    val statusColor = PulseSemanticColors.statusColor(snapshot.overallStatus)
    val statusContainer = PulseSemanticColors.statusContainer(snapshot.overallStatus)
    val isCritical = snapshot.overallStatus == StatusLevel.CRITICAL
    val borderColor = if (isCritical) {
        PulseSemanticColors.statusCritical.copy(alpha = 0.45f)
    } else {
        palette.borderSubtle
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = palette.surfaceCardElevated,
        border = BorderStroke(1.dp, borderColor)
    ) {
        val washModifier = if (isCritical) {
            Modifier.background(
                Brush.verticalGradient(
                    colors = listOf(
                        PulseSemanticColors.statusCritical.copy(alpha = 0.08f),
                        Color.Transparent
                    )
                )
            )
        } else {
            Modifier
        }

        Row(
            modifier = washModifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "SYSTEM HEALTH",
                        style = PulseTypography.CardTitle,
                        color = palette.textSecondary
                    )
                    StatusBadge(status = snapshot.overallStatus)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "${snapshot.cpu.coreCount} cores · ${
                        TelemetryFormatters.formatTemperature(snapshot.temp.celsius, tempUnit)
                    } · ${snapshot.battery.levelPercent}% bat",
                    style = PulseTypography.Subtitle,
                    color = palette.textMuted
                )
            }

            Box(
                modifier = Modifier
                    .size(60.dp)
                    .clip(CircleShape)
                    .background(statusContainer)
                    .border(1.5.dp, statusColor.copy(alpha = 0.55f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "${snapshot.healthScore}",
                    style = PulseTypography.MetricCompact,
                    color = statusColor
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MetricDetailBottomSheet(
    metricType: MetricType,
    snapshot: TelemetrySnapshot,
    tempUnit: TempUnit,
    networkUnit: NetworkUnit,
    onDismiss: () -> Unit,
    onPinWidget: ((MetricType) -> Unit)? = null,
    onOpenAlerts: ((MetricType) -> Unit)? = null,
    onOpenApp: (() -> Unit)? = null,
    onPinAnother: (() -> Unit)? = null,
    onOpenSystemSettings: (() -> Unit)? = null,
    systemSettingsLabel: String = "System Settings",
    sparklineScaleMode: SparklineScaleMode = SparklineScaleMode.AUTO_SCALE
) {
    val palette = PulseTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.surfaceCardElevated,
        contentColor = palette.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (metricType) {
                MetricType.CPU -> {
                    SheetHeader(
                        title = "CPU Telemetry",
                        value = TelemetryFormatters.formatPercent(snapshot.cpu.usagePercent),
                        status = snapshot.cpu.status
                    )
                    DetailRow("Active Cores", "${snapshot.cpu.coreCount} cores")
                    if (snapshot.cpu.clusterSummary.isNotBlank()) {
                        DetailRow("Core Clusters", snapshot.cpu.clusterSummary)
                    }
                    DetailRow(
                        "Current Clock",
                        if (snapshot.cpu.currentFreqMhz > 0) TelemetryFormatters.formatFrequencyMhz(snapshot.cpu.currentFreqMhz) else "SELinux Restricted"
                    )
                    DetailRow(
                        "Peak Clock",
                        if (snapshot.cpu.maxFreqMhz > 0) TelemetryFormatters.formatFrequencyMhz(snapshot.cpu.maxFreqMhz) else "Unavailable"
                    )
                    DetailRow(
                        "Thermal Throttling",
                        if (snapshot.cpu.isThrottled) "Active (Frequency Capped)" else "None"
                    )
                    if (snapshot.cpu.perCoreFreqMhz.isNotEmpty()) {
                        DetailRow(
                            "Per-Core MHz",
                            snapshot.cpu.perCoreFreqMhz.take(8).joinToString(" · ") { "$it" }
                        )
                    }
                    val peakHistory = snapshot.cpu.history.maxOrNull() ?: snapshot.cpu.usagePercent
                    DetailRow("20-Sample Peak", TelemetryFormatters.formatPercent(peakHistory))
                }

                MetricType.RAM -> {
                    SheetHeader(
                        title = "Memory (RAM)",
                        value = TelemetryFormatters.formatPercent(snapshot.ram.usagePercent),
                        status = snapshot.ram.status
                    )
                    GradientCapsuleBar(
                        progress = snapshot.ram.usagePercent / 100f,
                        startColor = PulseSemanticColors.statusNominal,
                        endColor = PulseSemanticColors.statusColor(snapshot.ram.status)
                    )
                    DetailRow("Used Memory", TelemetryFormatters.formatBytes(snapshot.ram.usedBytes))
                    DetailRow("Available", TelemetryFormatters.formatBytes(snapshot.ram.availableBytes))
                    DetailRow("Total Installed", TelemetryFormatters.formatBytes(snapshot.ram.totalBytes))
                }

                MetricType.TEMPERATURE -> {
                    SheetHeader(
                        title = "Thermal Monitor",
                        value = TelemetryFormatters.formatTemperature(snapshot.temp.celsius, tempUnit),
                        status = snapshot.temp.status
                    )
                    ThermalSpectrumBar(celsius = snapshot.temp.celsius)
                    DetailRow("Sensor Source", snapshot.temp.sourceLabel)
                    val peakC = snapshot.temp.history.maxOrNull() ?: snapshot.temp.celsius
                    DetailRow("Session Peak", TelemetryFormatters.formatTemperature(peakC, tempUnit))
                }

                MetricType.WIFI -> {
                    SheetHeader(
                        title = "Network & Wi-Fi",
                        value = if (snapshot.wifi.isConnected) snapshot.wifi.connectionType else "Offline",
                        status = snapshot.wifi.status
                    )
                    DualStreamSparkline(
                        downloadHistory = snapshot.wifi.downloadHistoryMbps,
                        uploadHistory = snapshot.wifi.uploadHistoryMbps,
                        scaleMode = sparklineScaleMode
                    )
                    DetailRow("SSID / Network", snapshot.wifi.ssid)
                    if (snapshot.wifi.wifiStandard.isNotBlank()) {
                        DetailRow("Wi-Fi Standard", snapshot.wifi.wifiStandard)
                    }
                    if (snapshot.wifi.signalQuality.isNotBlank()) {
                        DetailRow("Signal Quality", "${snapshot.wifi.signalQuality} (${snapshot.wifi.rssiDbm} dBm)")
                    }
                    DetailRow(
                        "Download",
                        TelemetryFormatters.formatNetworkSpeed(snapshot.wifi.downloadBytesPerSec, networkUnit)
                    )
                    DetailRow(
                        "Upload",
                        TelemetryFormatters.formatNetworkSpeed(snapshot.wifi.uploadBytesPerSec, networkUnit)
                    )
                    if (snapshot.wifi.linkSpeedMbps > 0) {
                        DetailRow("Link Speed", "${snapshot.wifi.linkSpeedMbps} Mbps")
                    }
                    if (snapshot.wifi.localIpAddress.isNotBlank()) {
                        DetailRow("Local IPv4", snapshot.wifi.localIpAddress)
                    }
                }

                MetricType.STORAGE -> {
                    SheetHeader(
                        title = "Internal Storage",
                        value = TelemetryFormatters.formatPercent(snapshot.storage.usagePercent),
                        status = snapshot.storage.status
                    )
                    GradientCapsuleBar(
                        progress = snapshot.storage.usagePercent / 100f,
                        startColor = PulseSemanticColors.statusNominal,
                        endColor = PulseSemanticColors.statusColor(snapshot.storage.status)
                    )
                    DetailRow("Used Space", TelemetryFormatters.formatBytes(snapshot.storage.usedBytes))
                    DetailRow("Free Space", TelemetryFormatters.formatBytes(snapshot.storage.freeBytes))
                    DetailRow("Total Capacity", TelemetryFormatters.formatBytes(snapshot.storage.totalBytes))
                }

                MetricType.BATTERY -> {
                    SheetHeader(
                        title = "Battery & Power",
                        value = "${snapshot.battery.levelPercent}%",
                        status = snapshot.battery.status
                    )
                    DetailRow("State", snapshot.battery.chargeType)
                    if (snapshot.battery.isCharging) {
                        DetailRow("Charging Tier", snapshot.battery.chargingTier.label)
                    }
                    if (snapshot.battery.peakChargeWatts > 0f) {
                        DetailRow("Peak Recorded", String.format("%.1f W", snapshot.battery.peakChargeWatts))
                    }
                    if (snapshot.battery.cableQualityNote.isNotBlank()) {
                        DetailRow("Cable / Brick", snapshot.battery.cableQualityNote)
                    }
                    DetailRow("Health", snapshot.battery.healthLabel)
                    snapshot.battery.cycleCount?.let { cycles ->
                        DetailRow("Cycle Count", "$cycles cycles")
                    }
                    snapshot.battery.ratePercentPerHour?.let { rate ->
                        val prefix = if (rate >= 0f) "+" else ""
                        DetailRow("Charge / Drain Rate", String.format("%s%.1f%%/hr", prefix, rate))
                    }
                    snapshot.battery.estimatedRemainingLabel?.let { est ->
                        DetailRow("Est. Remaining", est)
                    }
                    DetailRow("Voltage", "${snapshot.battery.voltageMv} mV")
                    DetailRow(
                        "Power Draw",
                        if (snapshot.battery.wattageWatts > 0f) String.format("%.1f W (%d mA)", snapshot.battery.wattageWatts, snapshot.battery.currentMa) else "Unavailable"
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (onOpenApp != null) {
                    Button(
                        onClick = onOpenApp,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accentPrimary,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Open App")
                    }
                } else if (onPinWidget != null) {
                    Button(
                        onClick = { onPinWidget(metricType) },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accentPrimary,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(Icons.Rounded.Widgets, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Pin Widget")
                    }
                }

                if (onOpenAlerts != null && metricType != MetricType.WIFI) {
                    OutlinedButton(
                        onClick = { onOpenAlerts(metricType) },
                        modifier = Modifier.weight(1f),
                        border = BorderStroke(1.dp, palette.borderSubtle)
                    ) {
                        Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Set Alert", color = palette.textPrimary)
                    }
                }
            }

            if (onPinAnother != null || onOpenSystemSettings != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (onPinAnother != null) {
                        OutlinedButton(
                            onClick = onPinAnother,
                            modifier = Modifier.weight(1f),
                            border = BorderStroke(1.dp, palette.borderSubtle)
                        ) {
                            Icon(Icons.Rounded.AddToHomeScreen, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("+ Pin", color = palette.textPrimary)
                        }
                    }
                    if (onOpenSystemSettings != null) {
                        OutlinedButton(
                            onClick = onOpenSystemSettings,
                            modifier = Modifier.weight(1f),
                            border = BorderStroke(1.dp, palette.borderSubtle)
                        ) {
                            Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(systemSettingsLabel, color = palette.textPrimary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SheetHeader(
    title: String,
    value: String,
    status: StatusLevel
) {
    val palette = PulseTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(text = title, style = PulseTypography.CardTitle, color = palette.textSecondary)
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = value, style = PulseTypography.MetricHero, color = palette.textPrimary)
        }
        StatusBadge(status = status)
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    val palette = PulseTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(palette.surfaceCard)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, style = PulseTypography.Subtitle, color = palette.textSecondary)
        Text(text = value, style = PulseTypography.CardTitle, color = palette.textPrimary)
    }
}

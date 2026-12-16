package com.pulsebento.monitor.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.pulsebento.monitor.data.model.MetricType
import com.pulsebento.monitor.data.model.NetworkUnit
import com.pulsebento.monitor.data.model.SparklineScaleMode
import com.pulsebento.monitor.data.model.TelemetrySnapshot
import com.pulsebento.monitor.data.model.TempUnit
import com.pulsebento.monitor.data.telemetry.TelemetryFormatters
import com.pulsebento.monitor.ui.components.BentoCard
import com.pulsebento.monitor.ui.components.DualStreamSparkline
import com.pulsebento.monitor.ui.components.LiveStatusPill
import com.pulsebento.monitor.ui.components.MetricDetailBottomSheet
import com.pulsebento.monitor.ui.components.RadialArcGauge
import com.pulsebento.monitor.ui.components.SegmentedCapsuleMeter
import com.pulsebento.monitor.ui.components.StatusBadge
import com.pulsebento.monitor.ui.components.SystemHealthBanner
import com.pulsebento.monitor.ui.components.ThermalSpectrumBar
import com.pulsebento.monitor.ui.theme.PulseSemanticColors
import com.pulsebento.monitor.ui.theme.PulseTheme
import com.pulsebento.monitor.ui.theme.PulseTypography

@Composable
fun MonitorScreen(
    snapshot: TelemetrySnapshot,
    isLive: Boolean,
    tempUnit: TempUnit,
    networkUnit: NetworkUnit,
    sparklineScaleMode: SparklineScaleMode = SparklineScaleMode.AUTO_SCALE,
    selectedMetric: MetricType?,
    onToggleLive: () -> Unit,
    onSelectMetric: (MetricType?) -> Unit,
    onPinWidget: (MetricType) -> Unit,
    onOpenAlerts: (MetricType) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = PulseTheme.colors

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Top Header Bar
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "PulseGrid",
                        style = PulseTypography.ScreenTitle,
                        color = palette.textPrimary
                    )
                    Text(
                        text = "Real-time hardware telemetry",
                        style = PulseTypography.Subtitle,
                        color = palette.textSecondary
                    )
                }
                LiveStatusPill(isLive = isLive, onToggle = onToggleLive)
            }
        }

        // System Health Hero Banner
        item {
            SystemHealthBanner(snapshot = snapshot, tempUnit = tempUnit)
        }

        // Row 1: CPU + Battery
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // CPU Card
                val cpuColor = PulseSemanticColors.statusColor(snapshot.cpu.status)
                BentoCard(
                    onClick = { onSelectMetric(MetricType.CPU) },
                    status = snapshot.cpu.status,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = "CPU", style = PulseTypography.CardTitle, color = palette.textSecondary)
                        StatusBadge(status = snapshot.cpu.status)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(92.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        RadialArcGauge(
                            progress = snapshot.cpu.usagePercent / 100f,
                            accentColor = cpuColor,
                            modifier = Modifier.size(92.dp),
                            strokeWidth = 9.dp
                        )
                        Text(
                            text = TelemetryFormatters.formatPercent(snapshot.cpu.usagePercent),
                            style = PulseTypography.MetricCompact,
                            color = palette.textPrimary
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (snapshot.cpu.currentFreqMhz > 0) {
                            "${snapshot.cpu.coreCount} cores · ${TelemetryFormatters.formatFrequencyMhz(snapshot.cpu.currentFreqMhz)}"
                        } else {
                            "${snapshot.cpu.coreCount} active cores"
                        },
                        style = PulseTypography.Subtitle,
                        color = palette.textMuted
                    )
                }

                // Battery Card
                val batColor = if (snapshot.battery.isCharging) {
                    PulseSemanticColors.batteryCharging
                } else {
                    PulseSemanticColors.statusColor(snapshot.battery.status)
                }
                BentoCard(
                    onClick = { onSelectMetric(MetricType.BATTERY) },
                    status = snapshot.battery.status,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = "BATTERY", style = PulseTypography.CardTitle, color = palette.textSecondary)
                        if (snapshot.battery.isCharging) {
                            Icon(
                                imageVector = Icons.Rounded.Bolt,
                                contentDescription = "Charging",
                                tint = PulseSemanticColors.batteryCharging,
                                modifier = Modifier.size(16.dp)
                            )
                        } else {
                            StatusBadge(status = snapshot.battery.status)
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(92.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        RadialArcGauge(
                            progress = snapshot.battery.levelPercent / 100f,
                            accentColor = batColor,
                            modifier = Modifier.size(92.dp),
                            strokeWidth = 9.dp
                        )
                        Text(
                            text = "${snapshot.battery.levelPercent}%",
                            style = PulseTypography.MetricCompact,
                            color = palette.textPrimary
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = when {
                            snapshot.battery.isCharging && snapshot.battery.wattageWatts > 0f ->
                                "${snapshot.battery.chargingTier.label} · ${String.format("%.1fW", snapshot.battery.wattageWatts)}"
                            snapshot.battery.isCharging ->
                                "${snapshot.battery.chargeType} · ${snapshot.battery.chargingTier.label}"
                            else -> snapshot.battery.chargeType
                        },
                        style = PulseTypography.Subtitle,
                        color = palette.textMuted
                    )
                }
            }
        }

        // Row 2: Wi-Fi Full-Width Card
        item {
            BentoCard(
                onClick = { onSelectMetric(MetricType.WIFI) },
                status = snapshot.wifi.status,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(text = "WI-FI THROUGHPUT", style = PulseTypography.CardTitle, color = palette.textSecondary)
                        Text(
                            text = snapshot.wifi.ssid,
                            style = PulseTypography.Subtitle,
                            color = palette.textMuted
                        )
                    }
                    StatusBadge(
                        status = snapshot.wifi.status,
                        customLabel = if (snapshot.wifi.isConnected) "ONLINE" else "OFFLINE"
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                DualStreamSparkline(
                    downloadHistory = snapshot.wifi.downloadHistoryMbps,
                    uploadHistory = snapshot.wifi.uploadHistoryMbps,
                    scaleMode = sparklineScaleMode
                )
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ArrowDownward,
                            contentDescription = "Download",
                            tint = PulseSemanticColors.wifiDownload,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = TelemetryFormatters.formatNetworkSpeed(snapshot.wifi.downloadBytesPerSec, networkUnit),
                            style = PulseTypography.CardTitle,
                            color = PulseSemanticColors.wifiDownload
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ArrowUpward,
                            contentDescription = "Upload",
                            tint = PulseSemanticColors.wifiUpload,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = TelemetryFormatters.formatNetworkSpeed(snapshot.wifi.uploadBytesPerSec, networkUnit),
                            style = PulseTypography.CardTitle,
                            color = PulseSemanticColors.wifiUpload
                        )
                    }
                }
            }
        }

        // Row 3: RAM + Temperature
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // RAM Card
                val ramColor = PulseSemanticColors.statusColor(snapshot.ram.status)
                BentoCard(
                    onClick = { onSelectMetric(MetricType.RAM) },
                    status = snapshot.ram.status,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = "RAM", style = PulseTypography.CardTitle, color = palette.textSecondary)
                        StatusBadge(status = snapshot.ram.status)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = TelemetryFormatters.formatPercent(snapshot.ram.usagePercent),
                        style = PulseTypography.MetricStandard,
                        color = palette.textPrimary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    SegmentedCapsuleMeter(
                        progress = snapshot.ram.usagePercent / 100f,
                        accentColor = ramColor
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "${TelemetryFormatters.formatBytes(snapshot.ram.usedBytes)} / ${
                            TelemetryFormatters.formatBytes(snapshot.ram.totalBytes)
                        }",
                        style = PulseTypography.Subtitle,
                        color = palette.textMuted
                    )
                }

                // Temp Card
                BentoCard(
                    onClick = { onSelectMetric(MetricType.TEMPERATURE) },
                    status = snapshot.temp.status,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = "TEMP", style = PulseTypography.CardTitle, color = palette.textSecondary)
                        StatusBadge(status = snapshot.temp.status)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = TelemetryFormatters.formatTemperature(snapshot.temp.celsius, tempUnit),
                        style = PulseTypography.MetricStandard,
                        color = palette.textPrimary
                    )
                    Spacer(modifier = Modifier.height(7.dp))
                    ThermalSpectrumBar(celsius = snapshot.temp.celsius)
                    Spacer(modifier = Modifier.height(5.dp))
                    Text(
                        text = snapshot.temp.sourceLabel,
                        style = PulseTypography.Subtitle,
                        color = palette.textMuted
                    )
                }
            }
        }

        // Row 4: Storage Full-Width Card
        item {
            val storageColor = PulseSemanticColors.statusColor(snapshot.storage.status)
            BentoCard(
                onClick = { onSelectMetric(MetricType.STORAGE) },
                status = snapshot.storage.status,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(text = "INTERNAL STORAGE", style = PulseTypography.CardTitle, color = palette.textSecondary)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "${TelemetryFormatters.formatBytes(snapshot.storage.freeBytes)} free of ${
                                TelemetryFormatters.formatBytes(snapshot.storage.totalBytes)
                            }",
                            style = PulseTypography.Subtitle,
                            color = palette.textMuted
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = TelemetryFormatters.formatPercent(snapshot.storage.usagePercent),
                            style = PulseTypography.MetricCompact,
                            color = palette.textPrimary
                        )
                        StatusBadge(status = snapshot.storage.status)
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                SegmentedCapsuleMeter(
                    progress = snapshot.storage.usagePercent / 100f,
                    accentColor = storageColor
                )
            }
        }
    }

    if (selectedMetric != null) {
        MetricDetailBottomSheet(
            metricType = selectedMetric,
            snapshot = snapshot,
            tempUnit = tempUnit,
            networkUnit = networkUnit,
            sparklineScaleMode = sparklineScaleMode,
            onDismiss = { onSelectMetric(null) },
            onPinWidget = { metric ->
                onSelectMetric(null)
                onPinWidget(metric)
            },
            onOpenAlerts = { metric ->
                onSelectMetric(null)
                onOpenAlerts(metric)
            }
        )
    }
}

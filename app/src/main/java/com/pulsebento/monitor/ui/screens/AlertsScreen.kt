package com.pulsebento.monitor.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.pulsebento.monitor.data.model.AlertEvent
import com.pulsebento.monitor.data.model.AlertRule
import com.pulsebento.monitor.data.model.MetricType
import com.pulsebento.monitor.data.model.TempUnit
import com.pulsebento.monitor.data.telemetry.TelemetryFormatters
import com.pulsebento.monitor.ui.components.BentoCard
import com.pulsebento.monitor.ui.components.StatusBadge
import com.pulsebento.monitor.ui.theme.PulseSemanticColors
import com.pulsebento.monitor.ui.theme.PulseTheme
import com.pulsebento.monitor.ui.theme.PulseTypography
import kotlin.math.roundToInt

@Composable
fun AlertsScreen(
    rules: List<AlertRule>,
    events: List<AlertEvent>,
    tempUnit: TempUnit,
    focusedMetric: MetricType?,
    onUpdateRule: (AlertRule) -> Unit,
    onClearHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = PulseTheme.colors
    val cooldownOptions = listOf(5 to "5m", 15 to "15m", 60 to "1h")

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Threshold Alerts",
                    style = PulseTypography.ScreenTitle,
                    color = palette.textPrimary
                )
                Text(
                    text = "Local threshold triggers with configurable cooldowns",
                    style = PulseTypography.Subtitle,
                    color = palette.textSecondary
                )
            }
        }

        items(rules, key = { it.metricType.name }) { rule ->
            val isFocused = focusedMetric == rule.metricType
            val range = when (rule.metricType) {
                MetricType.CPU -> 40f..98f
                MetricType.RAM -> 50f..98f
                MetricType.TEMPERATURE -> 32f..55f
                MetricType.STORAGE -> 60f..98f
                MetricType.BATTERY -> 5f..40f
                MetricType.WIFI -> 0f..100f
            }

            val thresholdDisplay = when (rule.metricType) {
                MetricType.TEMPERATURE -> TelemetryFormatters.formatTemperature(rule.threshold, tempUnit)
                else -> "${rule.threshold.roundToInt()}%"
            }

            BentoCard(
                modifier = Modifier.fillMaxWidth(),
                elevated = isFocused
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = rule.metricType.title.uppercase(),
                            style = PulseTypography.CardTitle,
                            color = palette.textSecondary
                        )
                        Text(
                            text = if (rule.isBelowThreshold) {
                                "Alert when ≤ $thresholdDisplay"
                            } else {
                                "Alert when ≥ $thresholdDisplay"
                            },
                            style = PulseTypography.MetricCompact,
                            color = palette.textPrimary
                        )
                    }
                    Switch(
                        checked = rule.enabled,
                        onCheckedChange = { enabled ->
                            onUpdateRule(rule.copy(enabled = enabled))
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = palette.bgCanvas,
                            checkedTrackColor = palette.accentPrimary
                        )
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))
                Slider(
                    value = rule.threshold.coerceIn(range.start, range.endInclusive),
                    onValueChange = { value ->
                        onUpdateRule(rule.copy(threshold = value.roundToInt().toFloat()))
                    },
                    valueRange = range,
                    enabled = rule.enabled,
                    colors = SliderDefaults.colors(
                        thumbColor = palette.accentPrimary,
                        activeTrackColor = palette.accentPrimary
                    )
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Cooldown",
                        style = PulseTypography.Subtitle,
                        color = palette.textMuted
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        cooldownOptions.forEach { (minutes, label) ->
                            FilterChip(
                                selected = rule.cooldownMinutes == minutes,
                                onClick = {
                                    onUpdateRule(rule.copy(cooldownMinutes = minutes))
                                },
                                enabled = rule.enabled,
                                label = { Text(label, style = PulseTypography.MicroBadge) }
                            )
                        }
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "RECENT ALERTS",
                    style = PulseTypography.CardTitle,
                    color = palette.textSecondary
                )
                if (events.isNotEmpty()) {
                    TextButton(onClick = onClearHistory) {
                        Text("Clear", style = PulseTypography.Subtitle, color = palette.accentPrimary)
                    }
                }
            }
        }

        if (events.isEmpty()) {
            item {
                BentoCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "No threshold breaches recorded yet",
                        style = PulseTypography.CardTitle,
                        color = palette.textPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "All monitored metrics are within your configured thresholds.",
                        style = PulseTypography.Subtitle,
                        color = palette.textMuted
                    )
                }
            }
        } else {
            items(events, key = { it.id }) { event ->
                BentoCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(PulseSemanticColors.statusColor(event.severity))
                            )
                            Text(
                                text = event.title,
                                style = PulseTypography.CardTitle,
                                color = palette.textPrimary
                            )
                        }
                        StatusBadge(
                            status = event.severity,
                            customLabel = TelemetryFormatters.formatRelativeTime(event.timestampMillis)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = event.detail,
                        style = PulseTypography.Subtitle,
                        color = palette.textSecondary
                    )
                }
            }
        }
    }
}

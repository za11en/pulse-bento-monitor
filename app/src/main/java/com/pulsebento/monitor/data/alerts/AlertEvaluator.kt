package com.pulsebento.monitor.data.alerts

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.pulsebento.monitor.MainActivity
import com.pulsebento.monitor.data.model.AlertEvent
import com.pulsebento.monitor.data.model.MetricType
import com.pulsebento.monitor.data.model.StatusLevel
import com.pulsebento.monitor.data.model.TelemetrySnapshot
import com.pulsebento.monitor.data.preferences.AppPreferences
import com.pulsebento.monitor.data.preferences.UserSettings
import com.pulsebento.monitor.data.telemetry.TelemetryFormatters
import java.util.UUID

class AlertEvaluator(
    private val context: Context,
    private val preferences: AppPreferences
) {
    companion object {
        const val CHANNEL_ID = "pulse_bento_alerts"
    }

    fun ensureChannel() {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Telemetry Threshold Alerts",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Local threshold alerts for CPU, RAM, Temperature, Storage, and Battery"
        }
        manager.createNotificationChannel(channel)
    }

    suspend fun evaluate(snapshot: TelemetrySnapshot, settings: UserSettings) {
        val now = snapshot.timestampMillis
        for (rule in settings.alertRules) {
            if (!rule.enabled) continue
            val currentValue = when (rule.metricType) {
                MetricType.CPU -> snapshot.cpu.usagePercent
                MetricType.RAM -> snapshot.ram.usagePercent
                MetricType.TEMPERATURE -> snapshot.temp.celsius
                MetricType.STORAGE -> snapshot.storage.usagePercent
                MetricType.BATTERY -> snapshot.battery.levelPercent.toFloat()
                MetricType.WIFI -> continue
            }

            val triggered = if (rule.isBelowThreshold) {
                currentValue <= rule.threshold && !snapshot.battery.isCharging
            } else {
                currentValue >= rule.threshold
            }
            if (!triggered) continue

            val lastTs = preferences.getLastTriggeredMillis(rule.metricType)
            val cooldownMs = rule.cooldownMinutes * 60_000L
            if (lastTs > 0L && (now - lastTs) < cooldownMs) continue

            val formattedValue = when (rule.metricType) {
                MetricType.TEMPERATURE -> TelemetryFormatters.formatTemperature(currentValue, settings.tempUnit)
                else -> "${currentValue.toInt()}%"
            }
            val title = "${rule.metricType.title} Threshold Alert"
            val detail = if (rule.isBelowThreshold) {
                "${rule.metricType.title} dropped to $formattedValue (rule ≤ ${rule.threshold.toInt()}%)"
            } else {
                val thresholdLabel = if (rule.metricType == MetricType.TEMPERATURE) {
                    TelemetryFormatters.formatTemperature(rule.threshold, settings.tempUnit)
                } else {
                    "${rule.threshold.toInt()}%"
                }
                "${rule.metricType.title} reached $formattedValue (rule ≥ $thresholdLabel)"
            }

            val event = AlertEvent(
                id = UUID.randomUUID().toString(),
                metricType = rule.metricType,
                title = title,
                detail = detail,
                timestampMillis = now,
                severity = StatusLevel.CRITICAL
            )
            preferences.recordAlertEvent(event)
            postNotification(event)
        }
    }

    private fun postNotification(event: AlertEvent) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_METRIC, event.metricType.name)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            event.metricType.ordinal,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_warning)
            .setContentTitle(event.title)
            .setContentText(event.detail)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(event.metricType.ordinal + 100, notification)
        }
    }
}

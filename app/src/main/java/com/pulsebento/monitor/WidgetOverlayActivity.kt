package com.pulsebento.monitor

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pulsebento.monitor.data.model.MetricType
import com.pulsebento.monitor.data.model.WidgetType
import com.pulsebento.monitor.data.preferences.AppPreferences
import com.pulsebento.monitor.data.preferences.UserSettings
import com.pulsebento.monitor.data.telemetry.TelemetryCollector
import com.pulsebento.monitor.ui.components.MetricDetailBottomSheet
import com.pulsebento.monitor.ui.screens.pinWidgetToHomeScreen
import com.pulsebento.monitor.ui.theme.PulseBentoTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

class WidgetOverlayActivity : ComponentActivity() {

    private var activeMetric by mutableStateOf(MetricType.CPU)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        parseMetric(intent)

        setContent {
            val app = applicationContext as? PulseBentoApp
            val preferences = remember(app) { app?.preferences ?: AppPreferences(applicationContext) }
            val collector = remember(app) { app?.telemetryCollector ?: TelemetryCollector(applicationContext) }

            val settings by preferences.settingsFlow.collectAsStateWithLifecycle(initialValue = UserSettings())
            var snapshot by remember { mutableStateOf(collector.latestSnapshot()) }

            LaunchedEffect(Unit) {
                while (isActive) {
                    snapshot = collector.collect()
                    delay(1000L)
                }
            }

            PulseBentoTheme(themeMode = settings.themeMode) {
                MetricDetailBottomSheet(
                    metricType = activeMetric,
                    snapshot = snapshot,
                    tempUnit = settings.tempUnit,
                    networkUnit = settings.networkUnit,
                    sparklineScaleMode = settings.sparklineScaleMode,
                    onDismiss = { finish() },
                    onOpenApp = {
                        val mainIntent = Intent(this@WidgetOverlayActivity, MainActivity::class.java).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                            putExtra(MainActivity.EXTRA_METRIC, activeMetric.name)
                        }
                        startActivity(mainIntent)
                        finish()
                    },
                    onPinAnother = {
                        val widgetType = WidgetType.entries.firstOrNull { it.metricType == activeMetric }
                            ?: WidgetType.BENTO
                        pinWidgetToHomeScreen(this@WidgetOverlayActivity, widgetType)
                    },
                    systemSettingsLabel = systemSettingsLabelFor(activeMetric),
                    onOpenSystemSettings = {
                        launchSystemSettingsFor(activeMetric)
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        parseMetric(intent)
    }

    private fun parseMetric(intent: Intent?) {
        val raw = intent?.getStringExtra(MainActivity.EXTRA_METRIC)
        activeMetric = raw?.let { runCatching { MetricType.valueOf(it) }.getOrNull() } ?: MetricType.CPU
    }

    private fun systemSettingsLabelFor(metric: MetricType): String = when (metric) {
        MetricType.WIFI -> "Wi-Fi Panel"
        MetricType.STORAGE -> "Storage"
        MetricType.BATTERY -> "Battery Usage"
        MetricType.CPU, MetricType.RAM, MetricType.TEMPERATURE -> "Device Info"
    }

    private fun launchSystemSettingsFor(metric: MetricType) {
        val primaryIntent = when (metric) {
            MetricType.WIFI -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY)
                } else {
                    Intent(Settings.ACTION_WIFI_SETTINGS)
                }
            }
            MetricType.STORAGE -> Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS)
            MetricType.BATTERY -> Intent(Intent.ACTION_POWER_USAGE_SUMMARY)
            MetricType.CPU, MetricType.RAM, MetricType.TEMPERATURE -> Intent(Settings.ACTION_DEVICE_INFO_SETTINGS)
        }

        val fallbackIntent = Intent(Settings.ACTION_SETTINGS)
        try {
            if (primaryIntent.resolveActivity(packageManager) != null) {
                startActivity(primaryIntent)
            } else {
                startActivity(fallbackIntent)
            }
        } catch (_: Exception) {
            runCatching { startActivity(fallbackIntent) }
        }
    }
}

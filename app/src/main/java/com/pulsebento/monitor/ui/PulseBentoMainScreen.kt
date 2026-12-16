package com.pulsebento.monitor.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pulsebento.monitor.PulseBentoApp
import com.pulsebento.monitor.data.alerts.AlertEvaluator
import com.pulsebento.monitor.data.model.MetricType
import com.pulsebento.monitor.data.model.WidgetType
import com.pulsebento.monitor.data.preferences.AppPreferences
import com.pulsebento.monitor.data.preferences.SettingsBackupManager
import com.pulsebento.monitor.data.preferences.UserSettings
import com.pulsebento.monitor.data.telemetry.TelemetryCollector
import com.pulsebento.monitor.ui.screens.AlertsScreen
import com.pulsebento.monitor.ui.screens.MonitorScreen
import com.pulsebento.monitor.ui.screens.SettingsScreen
import com.pulsebento.monitor.ui.screens.WidgetsStudioScreen
import com.pulsebento.monitor.ui.theme.PulseBentoTheme
import com.pulsebento.monitor.ui.theme.PulseTheme
import com.pulsebento.monitor.ui.theme.PulseTypography
import com.pulsebento.monitor.widget.updateAllPulseWidgets
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class PulseTab(val label: String, val icon: ImageVector) {
    MONITOR("Monitor", Icons.Rounded.MonitorHeart),
    WIDGETS("Widgets", Icons.Rounded.Widgets),
    ALERTS("Alerts", Icons.Rounded.NotificationsActive),
    SETTINGS("Settings", Icons.Rounded.Settings)
}

@Composable
fun PulseBentoMainScreen(
    deepLinkMetric: MetricType?,
    onClearDeepLink: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val app = context.applicationContext as? PulseBentoApp
    val preferences = remember(app) { app?.preferences ?: AppPreferences(context.applicationContext) }
    val collector = remember(app) { app?.telemetryCollector ?: TelemetryCollector(context.applicationContext) }
    val alertEvaluator = remember(preferences) { AlertEvaluator(context.applicationContext, preferences) }

    val settings by preferences.settingsFlow.collectAsStateWithLifecycle(initialValue = UserSettings())
    val alertHistory by preferences.alertHistoryFlow.collectAsStateWithLifecycle(initialValue = emptyList())

    var currentTab by remember { mutableStateOf(PulseTab.MONITOR) }
    var isLive by remember { mutableStateOf(true) }
    var snapshot by remember { mutableStateOf(collector.latestSnapshot()) }
    var selectedMetric by remember { mutableStateOf<MetricType?>(null) }
    var studioWidgetType by remember { mutableStateOf(WidgetType.BENTO) }
    var focusedAlertMetric by remember { mutableStateOf<MetricType?>(null) }

    LaunchedEffect(deepLinkMetric) {
        if (deepLinkMetric != null) {
            currentTab = PulseTab.MONITOR
            selectedMetric = deepLinkMetric
            onClearDeepLink()
        }
    }

    LaunchedEffect(isLive, settings.samplingIntervalSeconds) {
        while (isActive) {
            if (isLive) {
                val sample = collector.collect()
                snapshot = sample
                alertEvaluator.evaluate(sample, settings)
            }
            delay(settings.samplingIntervalSeconds * 1000L)
        }
    }

    PulseBentoTheme(themeMode = settings.themeMode) {
        val palette = PulseTheme.colors
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = palette.bgCanvas,
            bottomBar = {
                NavigationBar(
                    containerColor = palette.surfaceCard,
                    contentColor = palette.textPrimary
                ) {
                    PulseTab.entries.forEach { tab ->
                        val selected = currentTab == tab
                        NavigationBarItem(
                            selected = selected,
                            onClick = { currentTab = tab },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label, style = PulseTypography.MicroBadge) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = palette.accentPrimary,
                                selectedTextColor = palette.accentPrimary,
                                indicatorColor = palette.accentContainer,
                                unselectedIconColor = palette.textMuted,
                                unselectedTextColor = palette.textMuted
                            )
                        )
                    }
                }
            }
        ) { innerPadding ->
            val contentModifier = Modifier.padding(innerPadding)
            when (currentTab) {
                PulseTab.MONITOR -> MonitorScreen(
                    snapshot = snapshot,
                    isLive = isLive,
                    tempUnit = settings.tempUnit,
                    networkUnit = settings.networkUnit,
                    sparklineScaleMode = settings.sparklineScaleMode,
                    selectedMetric = selectedMetric,
                    onToggleLive = { isLive = !isLive },
                    onSelectMetric = { selectedMetric = it },
                    onPinWidget = { metric ->
                        studioWidgetType = WidgetType.entries.firstOrNull { it.metricType == metric } ?: WidgetType.BENTO
                        currentTab = PulseTab.WIDGETS
                    },
                    onOpenAlerts = { metric ->
                        focusedAlertMetric = metric
                        currentTab = PulseTab.ALERTS
                    },
                    modifier = contentModifier
                )

                PulseTab.WIDGETS -> WidgetsStudioScreen(
                    snapshot = snapshot,
                    settings = settings,
                    initialWidgetType = studioWidgetType,
                    onApplyStylePreset = { preset ->
                        scope.launch {
                            preferences.applyStylePreset(preset)
                            updateAllPulseWidgets(context)
                        }
                    },
                    onThemeModeChange = { mode ->
                        scope.launch {
                            preferences.setThemeMode(mode)
                            updateAllPulseWidgets(context)
                        }
                    },
                    onOpacityChange = { opacity ->
                        scope.launch {
                            preferences.setWidgetOpacity(opacity)
                            updateAllPulseWidgets(context)
                        }
                    },
                    onCornerStyleChange = { style ->
                        scope.launch {
                            preferences.setCornerStyle(style)
                            updateAllPulseWidgets(context)
                        }
                    },
                    onBackgroundStyleChange = { bg ->
                        scope.launch {
                            preferences.setBackgroundStyle(bg)
                            updateAllPulseWidgets(context)
                        }
                    },
                    onBorderWidthChange = { widthDp ->
                        scope.launch {
                            preferences.setBorderWidthDp(widthDp)
                            updateAllPulseWidgets(context)
                        }
                    },
                    onSparklineScaleModeChange = { mode ->
                        scope.launch {
                            preferences.setSparklineScaleMode(mode)
                            updateAllPulseWidgets(context)
                        }
                    },
                    onIndicatorStyleChange = { style ->
                        scope.launch {
                            preferences.setIndicatorStyle(style)
                            updateAllPulseWidgets(context)
                        }
                    },
                    onColorModeChange = { mode ->
                        scope.launch {
                            preferences.setWidgetColorMode(mode)
                            updateAllPulseWidgets(context)
                        }
                    },
                    onAccentPresetChange = { preset ->
                        scope.launch {
                            preferences.setAccentPreset(preset)
                            updateAllPulseWidgets(context)
                        }
                    },
                    onCombinedPresetChange = { preset ->
                        scope.launch {
                            preferences.setCombinedPreset(preset)
                            updateAllPulseWidgets(context)
                        }
                    },
                    onLayoutOrientationChange = { orientation ->
                        scope.launch {
                            preferences.setLayoutOrientation(orientation)
                            updateAllPulseWidgets(context)
                        }
                    },
                    onToggleExtraFlag = { key, enabled ->
                        scope.launch {
                            when (key) {
                                "cpu_freq" -> preferences.setShowCpuFreq(enabled)
                                "cpu_cores" -> preferences.setShowCpuCores(enabled)
                                "ram_gb" -> preferences.setShowRamGb(enabled)
                                "wifi_ssid" -> preferences.setShowWifiSsid(enabled)
                                "wifi_link" -> preferences.setShowWifiLinkSpeed(enabled)
                                "bat_watt" -> preferences.setShowBatteryWattage(enabled)
                                "storage_gb" -> preferences.setShowStorageGb(enabled)
                            }
                            updateAllPulseWidgets(context)
                        }
                    },
                    modifier = contentModifier
                )

                PulseTab.ALERTS -> AlertsScreen(
                    rules = settings.alertRules,
                    events = alertHistory,
                    tempUnit = settings.tempUnit,
                    focusedMetric = focusedAlertMetric,
                    onUpdateRule = { rule ->
                        scope.launch { preferences.updateAlertRule(rule) }
                    },
                    onClearHistory = {
                        scope.launch { preferences.clearAlertHistory() }
                    },
                    modifier = contentModifier
                )

                PulseTab.SETTINGS -> SettingsScreen(
                    settings = settings,
                    onThemeModeChange = { mode ->
                        scope.launch {
                            preferences.setThemeMode(mode)
                            updateAllPulseWidgets(context)
                        }
                    },
                    onSamplingIntervalChange = { sec ->
                        scope.launch { preferences.setSamplingInterval(sec) }
                    },
                    onTempUnitChange = { unit ->
                        scope.launch {
                            preferences.setTempUnit(unit)
                            updateAllPulseWidgets(context)
                        }
                    },
                    onNetworkUnitChange = { unit ->
                        scope.launch {
                            preferences.setNetworkUnit(unit)
                            updateAllPulseWidgets(context)
                        }
                    },
                    onSparklineScaleModeChange = { mode ->
                        scope.launch {
                            preferences.setSparklineScaleMode(mode)
                            updateAllPulseWidgets(context)
                        }
                    },
                    onExportBackup = {
                        val current = preferences.currentSettings()
                        val widgets = preferences.getAllWidgetConfigs()
                        SettingsBackupManager.exportToJson(current, widgets)
                    },
                    onImportBackup = { json ->
                        runCatching {
                            val payload = SettingsBackupManager.importFromJson(json)
                            preferences.restoreBackup(payload.settings, payload.widgetConfigs)
                            updateAllPulseWidgets(context)
                            true
                        }.getOrDefault(false)
                    },
                    modifier = contentModifier
                )
            }
        }
    }
}

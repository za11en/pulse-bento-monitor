package com.pulsebento.monitor.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.pulsebento.monitor.data.model.AccentPreset
import com.pulsebento.monitor.data.model.AlertEvent
import com.pulsebento.monitor.data.model.AlertRule
import com.pulsebento.monitor.data.model.CombinedPreset
import com.pulsebento.monitor.data.model.CornerStyle
import com.pulsebento.monitor.data.model.IndicatorStyle
import com.pulsebento.monitor.data.model.LayoutOrientation
import com.pulsebento.monitor.data.model.MetricType
import com.pulsebento.monitor.data.model.NetworkUnit
import com.pulsebento.monitor.data.model.SparklineScaleMode
import com.pulsebento.monitor.data.model.StatusLevel
import com.pulsebento.monitor.data.model.TempUnit
import com.pulsebento.monitor.data.model.ThemeMode
import com.pulsebento.monitor.data.model.WidgetBackgroundStyle
import com.pulsebento.monitor.data.model.WidgetColorMode
import com.pulsebento.monitor.data.model.WidgetStylePreset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "pulse_bento_prefs")

data class UserSettings(
    val themeMode: ThemeMode = ThemeMode.OBSIDIAN,
    val samplingIntervalSeconds: Int = 2,
    val tempUnit: TempUnit = TempUnit.CELSIUS,
    val networkUnit: NetworkUnit = NetworkUnit.MBPS,
    val widgetOpacity: Float = 0.96f,
    val cornerStyle: CornerStyle = CornerStyle.ROUNDED,
    val backgroundStyle: WidgetBackgroundStyle = WidgetBackgroundStyle.SOLID,
    val borderWidthDp: Float = 0f,
    val sparklineScaleMode: SparklineScaleMode = SparklineScaleMode.AUTO_SCALE,
    val indicatorStyle: IndicatorStyle = IndicatorStyle.GRADIENT_BAR,
    val widgetColorMode: WidgetColorMode = WidgetColorMode.SEMANTIC,
    val accentPreset: AccentPreset = AccentPreset.OCEAN,
    val combinedPreset: CombinedPreset = CombinedPreset.ALL_BENTO,
    val layoutOrientation: LayoutOrientation = LayoutOrientation.AUTO,
    val showCpuFreq: Boolean = true,
    val showCpuCores: Boolean = true,
    val showRamGb: Boolean = true,
    val showWifiSsid: Boolean = true,
    val showWifiLinkSpeed: Boolean = false,
    val showBatteryWattage: Boolean = true,
    val showStorageGb: Boolean = true,
    val alertRules: List<AlertRule> = defaultAlertRules()
)

fun UserSettings.withStylePreset(preset: WidgetStylePreset): UserSettings = when (preset) {
    WidgetStylePreset.OCEAN_GRADIENT -> copy(
        themeMode = ThemeMode.OBSIDIAN,
        backgroundStyle = WidgetBackgroundStyle.SOLID,
        borderWidthDp = 0f,
        indicatorStyle = IndicatorStyle.GRADIENT_BAR,
        widgetColorMode = WidgetColorMode.SMOOTH_GRADIENT,
        accentPreset = AccentPreset.OCEAN,
        cornerStyle = CornerStyle.ROUNDED,
        widgetOpacity = 0.96f,
        showCpuFreq = true,
        showRamGb = true
    )
    WidgetStylePreset.PIXEL_MINIMAL -> copy(
        themeMode = ThemeMode.MATERIAL_YOU,
        backgroundStyle = WidgetBackgroundStyle.TRANSLUCENT_GLASS,
        borderWidthDp = 1f,
        indicatorStyle = IndicatorStyle.RADIAL_ARC,
        widgetColorMode = WidgetColorMode.MATERIAL_YOU,
        cornerStyle = CornerStyle.PILL,
        widgetOpacity = 0.72f,
        showCpuFreq = false,
        showWifiLinkSpeed = false
    )
    WidgetStylePreset.OLED_PRO -> copy(
        themeMode = ThemeMode.OLED,
        backgroundStyle = WidgetBackgroundStyle.SOLID,
        borderWidthDp = 1f,
        indicatorStyle = IndicatorStyle.HALF_CIRCLE,
        widgetColorMode = WidgetColorMode.CUSTOM_ACCENT,
        accentPreset = AccentPreset.MINT,
        cornerStyle = CornerStyle.SHARP,
        widgetOpacity = 1.0f,
        showCpuFreq = true,
        showCpuCores = true,
        showBatteryWattage = true
    )
    WidgetStylePreset.THERMAL_STRIP -> copy(
        themeMode = ThemeMode.OBSIDIAN,
        backgroundStyle = WidgetBackgroundStyle.SOLID,
        borderWidthDp = 0f,
        indicatorStyle = IndicatorStyle.SEGMENTED,
        widgetColorMode = WidgetColorMode.SEMANTIC,
        accentPreset = AccentPreset.AMBER,
        cornerStyle = CornerStyle.ROUNDED,
        widgetOpacity = 0.95f
    )
}

fun defaultAlertRules(): List<AlertRule> = listOf(
    AlertRule(MetricType.CPU, enabled = true, threshold = 85f, cooldownMinutes = 15),
    AlertRule(MetricType.RAM, enabled = true, threshold = 86f, cooldownMinutes = 15),
    AlertRule(MetricType.TEMPERATURE, enabled = true, threshold = 45f, cooldownMinutes = 15),
    AlertRule(MetricType.STORAGE, enabled = true, threshold = 91f, cooldownMinutes = 60),
    AlertRule(MetricType.BATTERY, enabled = true, threshold = 15f, cooldownMinutes = 15, isBelowThreshold = true)
)

class AppPreferences(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val SAMPLING_INTERVAL = intPreferencesKey("sampling_interval_sec")
        val TEMP_UNIT = stringPreferencesKey("temp_unit")
        val NETWORK_UNIT = stringPreferencesKey("network_unit")
        val WIDGET_OPACITY = floatPreferencesKey("widget_opacity")
        val CORNER_STYLE = stringPreferencesKey("corner_style")
        val BACKGROUND_STYLE = stringPreferencesKey("background_style")
        val BORDER_WIDTH_DP = floatPreferencesKey("border_width_dp")
        val SPARKLINE_SCALE_MODE = stringPreferencesKey("sparkline_scale_mode")
        val INDICATOR_STYLE = stringPreferencesKey("indicator_style")
        val WIDGET_COLOR_MODE = stringPreferencesKey("widget_color_mode")
        val ACCENT_PRESET = stringPreferencesKey("accent_preset")
        val COMBINED_PRESET = stringPreferencesKey("combined_preset")
        val LAYOUT_ORIENTATION = stringPreferencesKey("layout_orientation")
        val PEAK_CHARGE_WATTS = floatPreferencesKey("peak_charge_watts")

        val SHOW_CPU_FREQ = booleanPreferencesKey("show_cpu_freq")
        val SHOW_CPU_CORES = booleanPreferencesKey("show_cpu_cores")
        val SHOW_RAM_GB = booleanPreferencesKey("show_ram_gb")
        val SHOW_WIFI_SSID = booleanPreferencesKey("show_wifi_ssid")
        val SHOW_WIFI_LINK_SPEED = booleanPreferencesKey("show_wifi_link_speed")
        val SHOW_BATTERY_WATTAGE = booleanPreferencesKey("show_battery_wattage")
        val SHOW_STORAGE_GB = booleanPreferencesKey("show_storage_gb")

        val ALERT_HISTORY = stringPreferencesKey("alert_history")

        fun ruleEnabled(metric: MetricType) = booleanPreferencesKey("alert_enabled_${metric.name}")
        fun ruleThreshold(metric: MetricType) = floatPreferencesKey("alert_threshold_${metric.name}")
        fun ruleCooldown(metric: MetricType) = intPreferencesKey("alert_cooldown_${metric.name}")
        fun lastTriggered(metric: MetricType) = longPreferencesKey("alert_last_${metric.name}")

        // Per-widget instance overrides
        fun wTheme(id: Int) = stringPreferencesKey("w_${id}_theme")
        fun wOpacity(id: Int) = floatPreferencesKey("w_${id}_opacity")
        fun wCorner(id: Int) = stringPreferencesKey("w_${id}_corner")
        fun wBgStyle(id: Int) = stringPreferencesKey("w_${id}_bg_style")
        fun wBorderWidth(id: Int) = floatPreferencesKey("w_${id}_border_width")
        fun wIndicator(id: Int) = stringPreferencesKey("w_${id}_indicator")
        fun wColorMode(id: Int) = stringPreferencesKey("w_${id}_color_mode")
        fun wAccent(id: Int) = stringPreferencesKey("w_${id}_accent")
        fun wCombined(id: Int) = stringPreferencesKey("w_${id}_combined")
        fun wOrientation(id: Int) = stringPreferencesKey("w_${id}_orientation")
    }

    val settingsFlow: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        parseUserSettings(prefs)
    }

    val alertHistoryFlow: Flow<List<AlertEvent>> = context.dataStore.data.map { prefs ->
        decodeHistory(prefs[Keys.ALERT_HISTORY].orEmpty())
    }

    val peakChargeWattsFlow: Flow<Float> = context.dataStore.data.map { prefs ->
        prefs[Keys.PEAK_CHARGE_WATTS] ?: 0f
    }

    private fun parseUserSettings(prefs: Preferences): UserSettings {
        val theme = prefs[Keys.THEME_MODE]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
            ?: ThemeMode.OBSIDIAN
        val interval = prefs[Keys.SAMPLING_INTERVAL] ?: 2
        val tempUnit = prefs[Keys.TEMP_UNIT]?.let { runCatching { TempUnit.valueOf(it) }.getOrNull() }
            ?: TempUnit.CELSIUS
        val netUnit = prefs[Keys.NETWORK_UNIT]?.let { runCatching { NetworkUnit.valueOf(it) }.getOrNull() }
            ?: NetworkUnit.MBPS
        val opacity = prefs[Keys.WIDGET_OPACITY] ?: 0.96f
        val corner = prefs[Keys.CORNER_STYLE]?.let { runCatching { CornerStyle.valueOf(it) }.getOrNull() }
            ?: CornerStyle.ROUNDED
        val bgStyle = prefs[Keys.BACKGROUND_STYLE]?.let { runCatching { WidgetBackgroundStyle.valueOf(it) }.getOrNull() }
            ?: WidgetBackgroundStyle.SOLID
        val borderWidth = prefs[Keys.BORDER_WIDTH_DP] ?: 0f
        val sparkScale = prefs[Keys.SPARKLINE_SCALE_MODE]?.let { runCatching { SparklineScaleMode.valueOf(it) }.getOrNull() }
            ?: SparklineScaleMode.AUTO_SCALE
        val indicator = prefs[Keys.INDICATOR_STYLE]?.let { runCatching { IndicatorStyle.valueOf(it) }.getOrNull() }
            ?: IndicatorStyle.GRADIENT_BAR
        val colorMode = prefs[Keys.WIDGET_COLOR_MODE]?.let { runCatching { WidgetColorMode.valueOf(it) }.getOrNull() }
            ?: WidgetColorMode.SEMANTIC
        val accent = prefs[Keys.ACCENT_PRESET]?.let { runCatching { AccentPreset.valueOf(it) }.getOrNull() }
            ?: AccentPreset.OCEAN
        val combined = prefs[Keys.COMBINED_PRESET]?.let { runCatching { CombinedPreset.valueOf(it) }.getOrNull() }
            ?: CombinedPreset.ALL_BENTO
        val orientation = prefs[Keys.LAYOUT_ORIENTATION]?.let { runCatching { LayoutOrientation.valueOf(it) }.getOrNull() }
            ?: LayoutOrientation.AUTO

        val defaults = defaultAlertRules()
        val rules = defaults.map { def ->
            AlertRule(
                metricType = def.metricType,
                enabled = prefs[Keys.ruleEnabled(def.metricType)] ?: def.enabled,
                threshold = prefs[Keys.ruleThreshold(def.metricType)] ?: def.threshold,
                cooldownMinutes = prefs[Keys.ruleCooldown(def.metricType)] ?: def.cooldownMinutes,
                isBelowThreshold = def.isBelowThreshold
            )
        }

        return UserSettings(
            themeMode = theme,
            samplingIntervalSeconds = interval,
            tempUnit = tempUnit,
            networkUnit = netUnit,
            widgetOpacity = opacity,
            cornerStyle = corner,
            backgroundStyle = bgStyle,
            borderWidthDp = borderWidth,
            sparklineScaleMode = sparkScale,
            indicatorStyle = indicator,
            widgetColorMode = colorMode,
            accentPreset = accent,
            combinedPreset = combined,
            layoutOrientation = orientation,
            showCpuFreq = prefs[Keys.SHOW_CPU_FREQ] ?: true,
            showCpuCores = prefs[Keys.SHOW_CPU_CORES] ?: true,
            showRamGb = prefs[Keys.SHOW_RAM_GB] ?: true,
            showWifiSsid = prefs[Keys.SHOW_WIFI_SSID] ?: true,
            showWifiLinkSpeed = prefs[Keys.SHOW_WIFI_LINK_SPEED] ?: false,
            showBatteryWattage = prefs[Keys.SHOW_BATTERY_WATTAGE] ?: true,
            showStorageGb = prefs[Keys.SHOW_STORAGE_GB] ?: true,
            alertRules = rules
        )
    }

    suspend fun currentSettings(): UserSettings = settingsFlow.first()

    suspend fun settingsForWidget(appWidgetId: Int): UserSettings {
        val prefs = context.dataStore.data.first()
        val base = parseUserSettings(prefs)
        return resolveWidgetSettings(prefs, base, appWidgetId)
    }

    private fun resolveWidgetSettings(prefs: Preferences, base: UserSettings, appWidgetId: Int): UserSettings {
        if (appWidgetId <= 0) return base
        return base.copy(
            themeMode = prefs[Keys.wTheme(appWidgetId)]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: base.themeMode,
            widgetOpacity = prefs[Keys.wOpacity(appWidgetId)] ?: base.widgetOpacity,
            cornerStyle = prefs[Keys.wCorner(appWidgetId)]?.let { runCatching { CornerStyle.valueOf(it) }.getOrNull() } ?: base.cornerStyle,
            backgroundStyle = prefs[Keys.wBgStyle(appWidgetId)]?.let { runCatching { WidgetBackgroundStyle.valueOf(it) }.getOrNull() } ?: base.backgroundStyle,
            borderWidthDp = prefs[Keys.wBorderWidth(appWidgetId)] ?: base.borderWidthDp,
            indicatorStyle = prefs[Keys.wIndicator(appWidgetId)]?.let { runCatching { IndicatorStyle.valueOf(it) }.getOrNull() } ?: base.indicatorStyle,
            widgetColorMode = prefs[Keys.wColorMode(appWidgetId)]?.let { runCatching { WidgetColorMode.valueOf(it) }.getOrNull() } ?: base.widgetColorMode,
            accentPreset = prefs[Keys.wAccent(appWidgetId)]?.let { runCatching { AccentPreset.valueOf(it) }.getOrNull() } ?: base.accentPreset,
            combinedPreset = prefs[Keys.wCombined(appWidgetId)]?.let { runCatching { CombinedPreset.valueOf(it) }.getOrNull() } ?: base.combinedPreset,
            layoutOrientation = prefs[Keys.wOrientation(appWidgetId)]?.let { runCatching { LayoutOrientation.valueOf(it) }.getOrNull() } ?: base.layoutOrientation
        )
    }

    suspend fun saveWidgetConfig(appWidgetId: Int, config: UserSettings) {
        if (appWidgetId <= 0) return
        context.dataStore.edit { prefs ->
            prefs[Keys.wTheme(appWidgetId)] = config.themeMode.name
            prefs[Keys.wOpacity(appWidgetId)] = config.widgetOpacity
            prefs[Keys.wCorner(appWidgetId)] = config.cornerStyle.name
            prefs[Keys.wBgStyle(appWidgetId)] = config.backgroundStyle.name
            prefs[Keys.wBorderWidth(appWidgetId)] = config.borderWidthDp
            prefs[Keys.wIndicator(appWidgetId)] = config.indicatorStyle.name
            prefs[Keys.wColorMode(appWidgetId)] = config.widgetColorMode.name
            prefs[Keys.wAccent(appWidgetId)] = config.accentPreset.name
            prefs[Keys.wCombined(appWidgetId)] = config.combinedPreset.name
            prefs[Keys.wOrientation(appWidgetId)] = config.layoutOrientation.name
        }
    }

    suspend fun getAllWidgetConfigs(): Map<Int, UserSettings> {
        val prefs = context.dataStore.data.first()
        val base = parseUserSettings(prefs)
        val ids = prefs.asMap().keys.mapNotNull { key ->
            val name = key.name
            if (name.startsWith("w_")) {
                name.removePrefix("w_").substringBefore('_').toIntOrNull()
            } else {
                null
            }
        }.toSet()
        return ids.associateWith { id -> resolveWidgetSettings(prefs, base, id) }
    }

    suspend fun restoreBackup(settings: UserSettings, widgetConfigs: Map<Int, UserSettings>) {
        context.dataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = settings.themeMode.name
            prefs[Keys.SAMPLING_INTERVAL] = settings.samplingIntervalSeconds.coerceIn(1, 30)
            prefs[Keys.TEMP_UNIT] = settings.tempUnit.name
            prefs[Keys.NETWORK_UNIT] = settings.networkUnit.name
            prefs[Keys.WIDGET_OPACITY] = settings.widgetOpacity.coerceIn(0.45f, 1.0f)
            prefs[Keys.CORNER_STYLE] = settings.cornerStyle.name
            prefs[Keys.BACKGROUND_STYLE] = settings.backgroundStyle.name
            prefs[Keys.BORDER_WIDTH_DP] = settings.borderWidthDp.coerceIn(0f, 2f)
            prefs[Keys.SPARKLINE_SCALE_MODE] = settings.sparklineScaleMode.name
            prefs[Keys.INDICATOR_STYLE] = settings.indicatorStyle.name
            prefs[Keys.WIDGET_COLOR_MODE] = settings.widgetColorMode.name
            prefs[Keys.ACCENT_PRESET] = settings.accentPreset.name
            prefs[Keys.COMBINED_PRESET] = settings.combinedPreset.name
            prefs[Keys.LAYOUT_ORIENTATION] = settings.layoutOrientation.name
            prefs[Keys.SHOW_CPU_FREQ] = settings.showCpuFreq
            prefs[Keys.SHOW_CPU_CORES] = settings.showCpuCores
            prefs[Keys.SHOW_RAM_GB] = settings.showRamGb
            prefs[Keys.SHOW_WIFI_SSID] = settings.showWifiSsid
            prefs[Keys.SHOW_WIFI_LINK_SPEED] = settings.showWifiLinkSpeed
            prefs[Keys.SHOW_BATTERY_WATTAGE] = settings.showBatteryWattage
            prefs[Keys.SHOW_STORAGE_GB] = settings.showStorageGb

            settings.alertRules.forEach { rule ->
                prefs[Keys.ruleEnabled(rule.metricType)] = rule.enabled
                prefs[Keys.ruleThreshold(rule.metricType)] = rule.threshold
                prefs[Keys.ruleCooldown(rule.metricType)] = rule.cooldownMinutes
            }

            widgetConfigs.forEach { (id, wCfg) ->
                if (id > 0) {
                    prefs[Keys.wTheme(id)] = wCfg.themeMode.name
                    prefs[Keys.wOpacity(id)] = wCfg.widgetOpacity
                    prefs[Keys.wCorner(id)] = wCfg.cornerStyle.name
                    prefs[Keys.wBgStyle(id)] = wCfg.backgroundStyle.name
                    prefs[Keys.wBorderWidth(id)] = wCfg.borderWidthDp
                    prefs[Keys.wIndicator(id)] = wCfg.indicatorStyle.name
                    prefs[Keys.wColorMode(id)] = wCfg.widgetColorMode.name
                    prefs[Keys.wAccent(id)] = wCfg.accentPreset.name
                    prefs[Keys.wCombined(id)] = wCfg.combinedPreset.name
                    prefs[Keys.wOrientation(id)] = wCfg.layoutOrientation.name
                }
            }
        }
    }

    suspend fun applyStylePreset(preset: WidgetStylePreset) {
        val updated = currentSettings().withStylePreset(preset)
        context.dataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = updated.themeMode.name
            prefs[Keys.BACKGROUND_STYLE] = updated.backgroundStyle.name
            prefs[Keys.BORDER_WIDTH_DP] = updated.borderWidthDp
            prefs[Keys.INDICATOR_STYLE] = updated.indicatorStyle.name
            prefs[Keys.WIDGET_COLOR_MODE] = updated.widgetColorMode.name
            prefs[Keys.ACCENT_PRESET] = updated.accentPreset.name
            prefs[Keys.CORNER_STYLE] = updated.cornerStyle.name
            prefs[Keys.WIDGET_OPACITY] = updated.widgetOpacity
            prefs[Keys.SHOW_CPU_FREQ] = updated.showCpuFreq
            prefs[Keys.SHOW_CPU_CORES] = updated.showCpuCores
            prefs[Keys.SHOW_RAM_GB] = updated.showRamGb
            prefs[Keys.SHOW_WIFI_LINK_SPEED] = updated.showWifiLinkSpeed
            prefs[Keys.SHOW_BATTERY_WATTAGE] = updated.showBatteryWattage
        }
    }

    suspend fun getPeakChargeWatts(): Float {
        return context.dataStore.data.first()[Keys.PEAK_CHARGE_WATTS] ?: 0f
    }

    suspend fun updatePeakChargeWattsIfHigher(watts: Float): Float {
        if (watts <= 0f) return getPeakChargeWatts()
        var result = watts
        context.dataStore.edit { prefs ->
            val currentPeak = prefs[Keys.PEAK_CHARGE_WATTS] ?: 0f
            if (watts > currentPeak) {
                prefs[Keys.PEAK_CHARGE_WATTS] = watts
                result = watts
            } else {
                result = currentPeak
            }
        }
        return result
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setSamplingInterval(seconds: Int) {
        context.dataStore.edit { it[Keys.SAMPLING_INTERVAL] = seconds.coerceIn(1, 30) }
    }

    suspend fun setTempUnit(unit: TempUnit) {
        context.dataStore.edit { it[Keys.TEMP_UNIT] = unit.name }
    }

    suspend fun setNetworkUnit(unit: NetworkUnit) {
        context.dataStore.edit { it[Keys.NETWORK_UNIT] = unit.name }
    }

    suspend fun setWidgetOpacity(opacity: Float) {
        context.dataStore.edit { it[Keys.WIDGET_OPACITY] = opacity.coerceIn(0.45f, 1.0f) }
    }

    suspend fun setCornerStyle(style: CornerStyle) {
        context.dataStore.edit { it[Keys.CORNER_STYLE] = style.name }
    }

    suspend fun setBackgroundStyle(style: WidgetBackgroundStyle) {
        context.dataStore.edit { it[Keys.BACKGROUND_STYLE] = style.name }
    }

    suspend fun setBorderWidthDp(widthDp: Float) {
        context.dataStore.edit { it[Keys.BORDER_WIDTH_DP] = widthDp.coerceIn(0f, 2f) }
    }

    suspend fun setSparklineScaleMode(mode: SparklineScaleMode) {
        context.dataStore.edit { it[Keys.SPARKLINE_SCALE_MODE] = mode.name }
    }

    suspend fun setIndicatorStyle(style: IndicatorStyle) {
        context.dataStore.edit { it[Keys.INDICATOR_STYLE] = style.name }
    }

    suspend fun setWidgetColorMode(mode: WidgetColorMode) {
        context.dataStore.edit { it[Keys.WIDGET_COLOR_MODE] = mode.name }
    }

    suspend fun setAccentPreset(preset: AccentPreset) {
        context.dataStore.edit { it[Keys.ACCENT_PRESET] = preset.name }
    }

    suspend fun setCombinedPreset(preset: CombinedPreset) {
        context.dataStore.edit { it[Keys.COMBINED_PRESET] = preset.name }
    }

    suspend fun setLayoutOrientation(orientation: LayoutOrientation) {
        context.dataStore.edit { it[Keys.LAYOUT_ORIENTATION] = orientation.name }
    }

    suspend fun setShowCpuFreq(show: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_CPU_FREQ] = show }
    }

    suspend fun setShowCpuCores(show: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_CPU_CORES] = show }
    }

    suspend fun setShowRamGb(show: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_RAM_GB] = show }
    }

    suspend fun setShowWifiSsid(show: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_WIFI_SSID] = show }
    }

    suspend fun setShowWifiLinkSpeed(show: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_WIFI_LINK_SPEED] = show }
    }

    suspend fun setShowBatteryWattage(show: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_BATTERY_WATTAGE] = show }
    }

    suspend fun setShowStorageGb(show: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_STORAGE_GB] = show }
    }

    suspend fun updateAlertRule(rule: AlertRule) {
        context.dataStore.edit { prefs ->
            prefs[Keys.ruleEnabled(rule.metricType)] = rule.enabled
            prefs[Keys.ruleThreshold(rule.metricType)] = rule.threshold
            prefs[Keys.ruleCooldown(rule.metricType)] = rule.cooldownMinutes
        }
    }

    suspend fun getLastTriggeredMillis(metricType: MetricType): Long {
        return context.dataStore.data.first()[Keys.lastTriggered(metricType)] ?: 0L
    }

    suspend fun recordAlertEvent(event: AlertEvent) {
        context.dataStore.edit { prefs ->
            prefs[Keys.lastTriggered(event.metricType)] = event.timestampMillis
            val existing = decodeHistory(prefs[Keys.ALERT_HISTORY].orEmpty())
            val updated = (listOf(event) + existing).take(25)
            prefs[Keys.ALERT_HISTORY] = encodeHistory(updated)
        }
    }

    suspend fun clearAlertHistory() {
        context.dataStore.edit { it.remove(Keys.ALERT_HISTORY) }
    }

    private fun encodeHistory(events: List<AlertEvent>): String {
        return events.joinToString("\n") { e ->
            listOf(
                e.id,
                e.metricType.name,
                e.title.replace("|", " "),
                e.detail.replace("|", " "),
                e.timestampMillis.toString(),
                e.severity.name
            ).joinToString("|")
        }
    }

    private fun decodeHistory(raw: String): List<AlertEvent> {
        if (raw.isBlank()) return emptyList()
        return raw.lines().mapNotNull { line ->
            val parts = line.split("|")
            if (parts.size < 6) return@mapNotNull null
            val metric = runCatching { MetricType.valueOf(parts[1]) }.getOrNull() ?: return@mapNotNull null
            val severity = runCatching { StatusLevel.valueOf(parts[5]) }.getOrNull() ?: StatusLevel.WARNING
            val ts = parts[4].toLongOrNull() ?: return@mapNotNull null
            AlertEvent(
                id = parts[0],
                metricType = metric,
                title = parts[2],
                detail = parts[3],
                timestampMillis = ts,
                severity = severity
            )
        }
    }
}

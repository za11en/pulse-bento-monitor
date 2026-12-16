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
import com.pulsebento.monitor.data.model.AlertEvent
import com.pulsebento.monitor.data.model.AlertRule
import com.pulsebento.monitor.data.model.CornerStyle
import com.pulsebento.monitor.data.model.MetricType
import com.pulsebento.monitor.data.model.NetworkUnit
import com.pulsebento.monitor.data.model.StatusLevel
import com.pulsebento.monitor.data.model.TempUnit
import com.pulsebento.monitor.data.model.ThemeMode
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
    val alertRules: List<AlertRule> = defaultAlertRules()
)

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
        val ALERT_HISTORY = stringPreferencesKey("alert_history")

        fun ruleEnabled(metric: MetricType) = booleanPreferencesKey("alert_enabled_${metric.name}")
        fun ruleThreshold(metric: MetricType) = floatPreferencesKey("alert_threshold_${metric.name}")
        fun ruleCooldown(metric: MetricType) = intPreferencesKey("alert_cooldown_${metric.name}")
        fun lastTriggered(metric: MetricType) = longPreferencesKey("alert_last_${metric.name}")
    }

    val settingsFlow: Flow<UserSettings> = context.dataStore.data.map { prefs ->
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

        UserSettings(
            themeMode = theme,
            samplingIntervalSeconds = interval,
            tempUnit = tempUnit,
            networkUnit = netUnit,
            widgetOpacity = opacity,
            cornerStyle = corner,
            alertRules = rules
        )
    }

    val alertHistoryFlow: Flow<List<AlertEvent>> = context.dataStore.data.map { prefs ->
        decodeHistory(prefs[Keys.ALERT_HISTORY].orEmpty())
    }

    suspend fun currentSettings(): UserSettings = settingsFlow.first()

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

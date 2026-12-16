package com.pulsebento.monitor.data.preferences

import com.pulsebento.monitor.data.model.AccentPreset
import com.pulsebento.monitor.data.model.AlertRule
import com.pulsebento.monitor.data.model.CombinedPreset
import com.pulsebento.monitor.data.model.CornerStyle
import com.pulsebento.monitor.data.model.IndicatorStyle
import com.pulsebento.monitor.data.model.LayoutOrientation
import com.pulsebento.monitor.data.model.MetricType
import com.pulsebento.monitor.data.model.NetworkUnit
import com.pulsebento.monitor.data.model.SparklineScaleMode
import com.pulsebento.monitor.data.model.TempUnit
import com.pulsebento.monitor.data.model.ThemeMode
import com.pulsebento.monitor.data.model.WidgetBackgroundStyle
import com.pulsebento.monitor.data.model.WidgetColorMode
import org.json.JSONArray
import org.json.JSONObject

data class BackupPayload(
    val settings: UserSettings,
    val widgetConfigs: Map<Int, UserSettings>
)

object SettingsBackupManager {

    private const val SCHEMA_VERSION = 1

    fun exportToJson(settings: UserSettings, widgetConfigs: Map<Int, UserSettings>): String {
        val root = JSONObject()
        root.put("schemaVersion", SCHEMA_VERSION)
        root.put("exportedAtMillis", System.currentTimeMillis())
        root.put("settings", encodeSettings(settings, includeGlobals = true))

        val widgetsJson = JSONObject()
        widgetConfigs.forEach { (id, wCfg) ->
            widgetsJson.put(id.toString(), encodeSettings(wCfg, includeGlobals = false))
        }
        root.put("widgets", widgetsJson)
        return root.toString(2)
    }

    fun importFromJson(jsonString: String): BackupPayload {
        val root = JSONObject(jsonString)
        val settingsObj = root.optJSONObject("settings") ?: JSONObject()
        val baseSettings = decodeSettings(settingsObj, UserSettings(), includeGlobals = true)

        val widgetsObj = root.optJSONObject("widgets")
        val widgetMap = LinkedHashMap<Int, UserSettings>()
        if (widgetsObj != null) {
            val keys = widgetsObj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val id = key.toIntOrNull() ?: continue
                val wObj = widgetsObj.optJSONObject(key) ?: continue
                widgetMap[id] = decodeSettings(wObj, baseSettings, includeGlobals = false)
            }
        }
        return BackupPayload(settings = baseSettings, widgetConfigs = widgetMap)
    }

    private fun encodeSettings(s: UserSettings, includeGlobals: Boolean): JSONObject {
        return JSONObject().apply {
            put("themeMode", s.themeMode.name)
            put("widgetOpacity", s.widgetOpacity.toDouble())
            put("cornerStyle", s.cornerStyle.name)
            put("backgroundStyle", s.backgroundStyle.name)
            put("borderWidthDp", s.borderWidthDp.toDouble())
            put("indicatorStyle", s.indicatorStyle.name)
            put("widgetColorMode", s.widgetColorMode.name)
            put("accentPreset", s.accentPreset.name)
            put("combinedPreset", s.combinedPreset.name)
            put("layoutOrientation", s.layoutOrientation.name)

            if (includeGlobals) {
                put("samplingIntervalSeconds", s.samplingIntervalSeconds)
                put("tempUnit", s.tempUnit.name)
                put("networkUnit", s.networkUnit.name)
                put("sparklineScaleMode", s.sparklineScaleMode.name)
                put("showCpuFreq", s.showCpuFreq)
                put("showCpuCores", s.showCpuCores)
                put("showRamGb", s.showRamGb)
                put("showWifiSsid", s.showWifiSsid)
                put("showWifiLinkSpeed", s.showWifiLinkSpeed)
                put("showBatteryWattage", s.showBatteryWattage)
                put("showStorageGb", s.showStorageGb)

                val rulesArray = JSONArray()
                s.alertRules.forEach { rule ->
                    rulesArray.put(
                        JSONObject().apply {
                            put("metricType", rule.metricType.name)
                            put("enabled", rule.enabled)
                            put("threshold", rule.threshold.toDouble())
                            put("cooldownMinutes", rule.cooldownMinutes)
                            put("isBelowThreshold", rule.isBelowThreshold)
                        }
                    )
                }
                put("alertRules", rulesArray)
            }
        }
    }

    private fun decodeSettings(
        obj: JSONObject,
        fallback: UserSettings,
        includeGlobals: Boolean
    ): UserSettings {
        val themeMode = enumOrDefault(obj.optString("themeMode"), fallback.themeMode)
        val opacity = if (obj.has("widgetOpacity")) {
            obj.optDouble("widgetOpacity", fallback.widgetOpacity.toDouble()).toFloat().coerceIn(0.45f, 1.0f)
        } else fallback.widgetOpacity
        val cornerStyle = enumOrDefault(obj.optString("cornerStyle"), fallback.cornerStyle)
        val bgStyle = enumOrDefault(obj.optString("backgroundStyle"), fallback.backgroundStyle)
        val borderWidth = if (obj.has("borderWidthDp")) {
            obj.optDouble("borderWidthDp", fallback.borderWidthDp.toDouble()).toFloat().coerceIn(0f, 2f)
        } else fallback.borderWidthDp
        val indicatorStyle = enumOrDefault(obj.optString("indicatorStyle"), fallback.indicatorStyle)
        val colorMode = enumOrDefault(obj.optString("widgetColorMode"), fallback.widgetColorMode)
        val accentPreset = enumOrDefault(obj.optString("accentPreset"), fallback.accentPreset)
        val combinedPreset = enumOrDefault(obj.optString("combinedPreset"), fallback.combinedPreset)
        val orientation = enumOrDefault(obj.optString("layoutOrientation"), fallback.layoutOrientation)

        if (!includeGlobals) {
            return fallback.copy(
                themeMode = themeMode,
                widgetOpacity = opacity,
                cornerStyle = cornerStyle,
                backgroundStyle = bgStyle,
                borderWidthDp = borderWidth,
                indicatorStyle = indicatorStyle,
                widgetColorMode = colorMode,
                accentPreset = accentPreset,
                combinedPreset = combinedPreset,
                layoutOrientation = orientation
            )
        }

        val rulesArr = obj.optJSONArray("alertRules")
        val decodedRules = if (rulesArr != null && rulesArr.length() > 0) {
            val map = fallback.alertRules.associateBy { it.metricType }.toMutableMap()
            for (i in 0 until rulesArr.length()) {
                val rObj = rulesArr.optJSONObject(i) ?: continue
                val metric = runCatching { MetricType.valueOf(rObj.optString("metricType")) }.getOrNull() ?: continue
                val def = map[metric] ?: continue
                map[metric] = AlertRule(
                    metricType = metric,
                    enabled = rObj.optBoolean("enabled", def.enabled),
                    threshold = rObj.optDouble("threshold", def.threshold.toDouble()).toFloat(),
                    cooldownMinutes = rObj.optInt("cooldownMinutes", def.cooldownMinutes),
                    isBelowThreshold = rObj.optBoolean("isBelowThreshold", def.isBelowThreshold)
                )
            }
            fallback.alertRules.map { map[it.metricType] ?: it }
        } else {
            fallback.alertRules
        }

        return fallback.copy(
            themeMode = themeMode,
            samplingIntervalSeconds = obj.optInt("samplingIntervalSeconds", fallback.samplingIntervalSeconds).coerceIn(1, 30),
            tempUnit = enumOrDefault(obj.optString("tempUnit"), fallback.tempUnit),
            networkUnit = enumOrDefault(obj.optString("networkUnit"), fallback.networkUnit),
            widgetOpacity = opacity,
            cornerStyle = cornerStyle,
            backgroundStyle = bgStyle,
            borderWidthDp = borderWidth,
            sparklineScaleMode = enumOrDefault(obj.optString("sparklineScaleMode"), fallback.sparklineScaleMode),
            indicatorStyle = indicatorStyle,
            widgetColorMode = colorMode,
            accentPreset = accentPreset,
            combinedPreset = combinedPreset,
            layoutOrientation = orientation,
            showCpuFreq = obj.optBoolean("showCpuFreq", fallback.showCpuFreq),
            showCpuCores = obj.optBoolean("showCpuCores", fallback.showCpuCores),
            showRamGb = obj.optBoolean("showRamGb", fallback.showRamGb),
            showWifiSsid = obj.optBoolean("showWifiSsid", fallback.showWifiSsid),
            showWifiLinkSpeed = obj.optBoolean("showWifiLinkSpeed", fallback.showWifiLinkSpeed),
            showBatteryWattage = obj.optBoolean("showBatteryWattage", fallback.showBatteryWattage),
            showStorageGb = obj.optBoolean("showStorageGb", fallback.showStorageGb),
            alertRules = decodedRules
        )
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(raw: String?, default: T): T {
        if (raw.isNullOrBlank()) return default
        return runCatching { enumValueOf<T>(raw) }.getOrDefault(default)
    }
}

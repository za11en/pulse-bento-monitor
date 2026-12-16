package com.pulsebento.monitor

import com.pulsebento.monitor.data.model.AccentPreset
import com.pulsebento.monitor.data.model.CombinedPreset
import com.pulsebento.monitor.data.model.CornerStyle
import com.pulsebento.monitor.data.model.IndicatorStyle
import com.pulsebento.monitor.data.model.LayoutOrientation
import com.pulsebento.monitor.data.model.NetworkUnit
import com.pulsebento.monitor.data.model.SparklineScaleMode
import com.pulsebento.monitor.data.model.TempUnit
import com.pulsebento.monitor.data.model.ThemeMode
import com.pulsebento.monitor.data.model.WidgetBackgroundStyle
import com.pulsebento.monitor.data.model.WidgetColorMode
import com.pulsebento.monitor.data.preferences.SettingsBackupManager
import com.pulsebento.monitor.data.preferences.UserSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsBackupManagerTest {

    @Test
    fun roundTripSerializationPreservesSettingsAndWidgetOverrides() {
        val originalSettings = UserSettings(
            themeMode = ThemeMode.OLED,
            samplingIntervalSeconds = 5,
            tempUnit = TempUnit.FAHRENHEIT,
            networkUnit = NetworkUnit.MB_PER_SEC,
            widgetOpacity = 0.75f,
            cornerStyle = CornerStyle.PILL,
            backgroundStyle = WidgetBackgroundStyle.TRANSLUCENT_GLASS,
            borderWidthDp = 2f,
            sparklineScaleMode = SparklineScaleMode.FIXED_100,
            indicatorStyle = IndicatorStyle.HALF_CIRCLE,
            widgetColorMode = WidgetColorMode.SMOOTH_GRADIENT,
            accentPreset = AccentPreset.VIOLET,
            combinedPreset = CombinedPreset.CPU_TEMP,
            layoutOrientation = LayoutOrientation.HORIZONTAL,
            showCpuFreq = false,
            showWifiLinkSpeed = true
        )

        val widget42 = originalSettings.copy(
            backgroundStyle = WidgetBackgroundStyle.TRANSPARENT,
            borderWidthDp = 1f,
            indicatorStyle = IndicatorStyle.RADIAL_ARC,
            accentPreset = AccentPreset.MINT
        )

        val json = SettingsBackupManager.exportToJson(
            settings = originalSettings,
            widgetConfigs = mapOf(42 to widget42)
        )

        assertTrue(json.contains("\"schemaVersion\""))
        val restored = SettingsBackupManager.importFromJson(json)

        assertEquals(ThemeMode.OLED, restored.settings.themeMode)
        assertEquals(5, restored.settings.samplingIntervalSeconds)
        assertEquals(TempUnit.FAHRENHEIT, restored.settings.tempUnit)
        assertEquals(NetworkUnit.MB_PER_SEC, restored.settings.networkUnit)
        assertEquals(0.75f, restored.settings.widgetOpacity, 0.001f)
        assertEquals(CornerStyle.PILL, restored.settings.cornerStyle)
        assertEquals(WidgetBackgroundStyle.TRANSLUCENT_GLASS, restored.settings.backgroundStyle)
        assertEquals(2f, restored.settings.borderWidthDp, 0.001f)
        assertEquals(SparklineScaleMode.FIXED_100, restored.settings.sparklineScaleMode)
        assertEquals(IndicatorStyle.HALF_CIRCLE, restored.settings.indicatorStyle)
        assertEquals(WidgetColorMode.SMOOTH_GRADIENT, restored.settings.widgetColorMode)
        assertEquals(AccentPreset.VIOLET, restored.settings.accentPreset)
        assertEquals(CombinedPreset.CPU_TEMP, restored.settings.combinedPreset)
        assertEquals(LayoutOrientation.HORIZONTAL, restored.settings.layoutOrientation)
        assertEquals(false, restored.settings.showCpuFreq)
        assertEquals(true, restored.settings.showWifiLinkSpeed)

        val restoredWidget42 = restored.widgetConfigs[42]!!
        assertEquals(WidgetBackgroundStyle.TRANSPARENT, restoredWidget42.backgroundStyle)
        assertEquals(1f, restoredWidget42.borderWidthDp, 0.001f)
        assertEquals(IndicatorStyle.RADIAL_ARC, restoredWidget42.indicatorStyle)
        assertEquals(AccentPreset.MINT, restoredWidget42.accentPreset)
    }
}

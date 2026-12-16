package com.pulsebento.monitor

import android.app.Application
import com.pulsebento.monitor.data.alerts.AlertEvaluator
import com.pulsebento.monitor.data.preferences.AppPreferences
import com.pulsebento.monitor.data.telemetry.TelemetryCollector
import com.pulsebento.monitor.widget.WidgetUpdateWorker

class PulseBentoApp : Application() {

    val preferences: AppPreferences by lazy { AppPreferences(this) }
    val telemetryCollector: TelemetryCollector by lazy { TelemetryCollector(this) }

    override fun onCreate() {
        super.onCreate()
        AlertEvaluator(this, preferences).ensureChannel()
        WidgetUpdateWorker.schedule(this)
    }
}

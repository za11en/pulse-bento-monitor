package com.pulsebento.monitor.data.telemetry

import com.pulsebento.monitor.data.model.StatusLevel

object StatusEvaluator {

    fun evaluateCpu(usagePercent: Float): StatusLevel = when {
        usagePercent >= 85f -> StatusLevel.CRITICAL
        usagePercent >= 60f -> StatusLevel.WARNING
        else -> StatusLevel.NOMINAL
    }

    fun evaluateRam(usagePercent: Float): StatusLevel = when {
        usagePercent >= 86f -> StatusLevel.CRITICAL
        usagePercent >= 70f -> StatusLevel.WARNING
        else -> StatusLevel.NOMINAL
    }

    fun evaluateTemp(celsius: Float): StatusLevel = when {
        celsius >= 45f -> StatusLevel.CRITICAL
        celsius >= 38f -> StatusLevel.WARNING
        else -> StatusLevel.NOMINAL
    }

    fun evaluateStorage(usagePercent: Float): StatusLevel = when {
        usagePercent >= 91f -> StatusLevel.CRITICAL
        usagePercent >= 80f -> StatusLevel.WARNING
        else -> StatusLevel.NOMINAL
    }

    fun evaluateBattery(levelPercent: Int, isCharging: Boolean = false): StatusLevel = when {
        isCharging && levelPercent <= 15 -> StatusLevel.WARNING
        levelPercent <= 15 -> StatusLevel.CRITICAL
        levelPercent <= 30 -> StatusLevel.WARNING
        else -> StatusLevel.NOMINAL
    }

    fun overallStatus(vararg statuses: StatusLevel): StatusLevel {
        if (statuses.any { it == StatusLevel.CRITICAL }) return StatusLevel.CRITICAL
        if (statuses.any { it == StatusLevel.WARNING }) return StatusLevel.WARNING
        return StatusLevel.NOMINAL
    }

    fun computeHealthScore(
        cpuPercent: Float,
        ramPercent: Float,
        tempCelsius: Float,
        storagePercent: Float,
        batteryPercent: Int
    ): Int {
        var score = 100
        if (cpuPercent >= 85f) score -= 22 else if (cpuPercent >= 60f) score -= 10
        if (ramPercent >= 86f) score -= 20 else if (ramPercent >= 70f) score -= 8
        if (tempCelsius >= 45f) score -= 25 else if (tempCelsius >= 38f) score -= 10
        if (storagePercent >= 91f) score -= 18 else if (storagePercent >= 80f) score -= 7
        if (batteryPercent <= 15) score -= 15 else if (batteryPercent <= 30) score -= 6
        return score.coerceIn(0, 100)
    }
}

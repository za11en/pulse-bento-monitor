package com.pulsebento.monitor

import com.pulsebento.monitor.data.model.StatusLevel
import com.pulsebento.monitor.data.telemetry.StatusEvaluator
import org.junit.Assert.assertEquals
import org.junit.Test

class StatusEvaluatorTest {

    @Test
    fun cpuThresholds_matchSpec() {
        assertEquals(StatusLevel.NOMINAL, StatusEvaluator.evaluateCpu(59.9f))
        assertEquals(StatusLevel.WARNING, StatusEvaluator.evaluateCpu(60f))
        assertEquals(StatusLevel.WARNING, StatusEvaluator.evaluateCpu(84.9f))
        assertEquals(StatusLevel.CRITICAL, StatusEvaluator.evaluateCpu(85f))
    }

    @Test
    fun ramThresholds_matchSpec() {
        assertEquals(StatusLevel.NOMINAL, StatusEvaluator.evaluateRam(69.9f))
        assertEquals(StatusLevel.WARNING, StatusEvaluator.evaluateRam(70f))
        assertEquals(StatusLevel.WARNING, StatusEvaluator.evaluateRam(85.9f))
        assertEquals(StatusLevel.CRITICAL, StatusEvaluator.evaluateRam(86f))
    }

    @Test
    fun tempThresholds_matchSpec() {
        assertEquals(StatusLevel.NOMINAL, StatusEvaluator.evaluateTemp(37.9f))
        assertEquals(StatusLevel.WARNING, StatusEvaluator.evaluateTemp(38f))
        assertEquals(StatusLevel.WARNING, StatusEvaluator.evaluateTemp(44.9f))
        assertEquals(StatusLevel.CRITICAL, StatusEvaluator.evaluateTemp(45f))
    }

    @Test
    fun storageThresholds_matchSpec() {
        assertEquals(StatusLevel.NOMINAL, StatusEvaluator.evaluateStorage(79.9f))
        assertEquals(StatusLevel.WARNING, StatusEvaluator.evaluateStorage(80f))
        assertEquals(StatusLevel.WARNING, StatusEvaluator.evaluateStorage(90.9f))
        assertEquals(StatusLevel.CRITICAL, StatusEvaluator.evaluateStorage(91f))
    }

    @Test
    fun batteryThresholds_matchSpec() {
        assertEquals(StatusLevel.NOMINAL, StatusEvaluator.evaluateBattery(31))
        assertEquals(StatusLevel.WARNING, StatusEvaluator.evaluateBattery(30))
        assertEquals(StatusLevel.WARNING, StatusEvaluator.evaluateBattery(16))
        assertEquals(StatusLevel.CRITICAL, StatusEvaluator.evaluateBattery(15))
        assertEquals(StatusLevel.WARNING, StatusEvaluator.evaluateBattery(10, isCharging = true))
    }
}

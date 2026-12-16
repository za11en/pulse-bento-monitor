package com.pulsebento.monitor

import com.pulsebento.monitor.data.model.ChargingTier
import org.junit.Assert.assertEquals
import org.junit.Test

class ChargingTierTest {

    @Test
    fun classifiesChargingTiersAcrossWattageBands() {
        assertEquals(ChargingTier.NOT_CHARGING, ChargingTier.classify(isCharging = false, watts = 25f))
        assertEquals(ChargingTier.SLOW, ChargingTier.classify(isCharging = true, watts = 3.5f))
        assertEquals(ChargingTier.STANDARD, ChargingTier.classify(isCharging = true, watts = 5.0f))
        assertEquals(ChargingTier.STANDARD, ChargingTier.classify(isCharging = true, watts = 11.9f))
        assertEquals(ChargingTier.FAST, ChargingTier.classify(isCharging = true, watts = 12.0f))
        assertEquals(ChargingTier.FAST, ChargingTier.classify(isCharging = true, watts = 21.9f))
        assertEquals(ChargingTier.RAPID_PD, ChargingTier.classify(isCharging = true, watts = 22.0f))
        assertEquals(ChargingTier.RAPID_PD, ChargingTier.classify(isCharging = true, watts = 45.0f))
    }

    @Test
    fun classifiesZeroWattageFallbackByChargeType() {
        assertEquals(ChargingTier.STANDARD, ChargingTier.classify(isCharging = true, watts = 0f, chargeType = "AC Fast"))
        assertEquals(ChargingTier.SLOW, ChargingTier.classify(isCharging = true, watts = 0f, chargeType = "USB"))
    }
}

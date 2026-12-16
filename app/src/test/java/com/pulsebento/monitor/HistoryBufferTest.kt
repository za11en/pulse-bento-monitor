package com.pulsebento.monitor

import com.pulsebento.monitor.data.telemetry.HistoryBuffer
import org.junit.Assert.assertEquals
import org.junit.Test

class HistoryBufferTest {

    @Test
    fun ringBuffer_retainsLastTwentySamplesInOrder() {
        val buffer = HistoryBuffer(capacity = 20)
        for (i in 1..25) {
            buffer.add(i.toFloat())
        }

        val snap = buffer.snapshot()
        assertEquals(20, snap.size)
        assertEquals(6f, snap.first(), 0.001f)
        assertEquals(25f, snap.last(), 0.001f)
        assertEquals(25f, buffer.latest() ?: 0f, 0.001f)
    }

    @Test
    fun ringBuffer_calculatesPeakAndAverage() {
        val buffer = HistoryBuffer(capacity = 20)
        buffer.add(10f)
        buffer.add(20f)
        buffer.add(30f)
        buffer.add(40f)

        assertEquals(40f, buffer.peak(), 0.001f)
        assertEquals(25f, buffer.average(), 0.001f)
    }
}

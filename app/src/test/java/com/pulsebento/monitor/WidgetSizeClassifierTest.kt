package com.pulsebento.monitor

import com.pulsebento.monitor.data.model.WidgetSizeClass
import com.pulsebento.monitor.widget.WidgetSizeClassifier
import org.junit.Assert.assertEquals
import org.junit.Test

class WidgetSizeClassifierTest {

    @Test
    fun classifySize_mapsResponsiveBreakpointsAccurately() {
        assertEquals(WidgetSizeClass.SMALL_2X1, WidgetSizeClassifier.classifySize(110f, 56f))
        assertEquals(WidgetSizeClass.SQUARE_2X2, WidgetSizeClassifier.classifySize(130f, 130f))
        assertEquals(WidgetSizeClass.WIDE_4X2, WidgetSizeClassifier.classifySize(260f, 130f))
        assertEquals(WidgetSizeClass.LARGE_4X3, WidgetSizeClassifier.classifySize(260f, 210f))
    }
}

package com.pulsebento.monitor.widget

import com.pulsebento.monitor.data.model.WidgetSizeClass

object WidgetSizeClassifier {
    const val WIDTH_2X1_DP = 110f
    const val HEIGHT_2X1_DP = 56f

    const val WIDTH_2X2_DP = 130f
    const val HEIGHT_2X2_DP = 130f

    const val WIDTH_4X2_DP = 260f
    const val HEIGHT_4X2_DP = 130f

    const val WIDTH_4X3_DP = 260f
    const val HEIGHT_4X3_DP = 210f

    fun classifySize(widthDp: Float, heightDp: Float): WidgetSizeClass {
        return when {
            widthDp >= 220f && heightDp >= 185f -> WidgetSizeClass.LARGE_4X3
            widthDp >= 220f && heightDp >= 105f -> WidgetSizeClass.WIDE_4X2
            heightDp < 105f -> WidgetSizeClass.SMALL_2X1
            else -> WidgetSizeClass.SQUARE_2X2
        }
    }
}

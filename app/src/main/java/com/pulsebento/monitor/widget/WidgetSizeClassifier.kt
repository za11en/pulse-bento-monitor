package com.pulsebento.monitor.widget

import com.pulsebento.monitor.data.model.WidgetSizeClass

object WidgetSizeClassifier {
    const val WIDTH_1X2_DP = 56f
    const val HEIGHT_1X2_DP = 120f

    const val WIDTH_1X5_DP = 56f
    const val HEIGHT_1X5_DP = 280f

    const val WIDTH_2X1_DP = 110f
    const val HEIGHT_2X1_DP = 56f

    const val WIDTH_2X2_DP = 130f
    const val HEIGHT_2X2_DP = 130f

    const val WIDTH_4X1_DP = 260f
    const val HEIGHT_4X1_DP = 56f

    const val WIDTH_4X2_DP = 260f
    const val HEIGHT_4X2_DP = 130f

    const val WIDTH_4X3_DP = 260f
    const val HEIGHT_4X3_DP = 210f

    fun classifySize(widthDp: Float, heightDp: Float): WidgetSizeClass {
        return when {
            widthDp < 100f && heightDp >= 220f -> WidgetSizeClass.STRIP_1X5
            widthDp < 100f -> WidgetSizeClass.TALL_1X2
            widthDp >= 220f && heightDp < 105f -> WidgetSizeClass.WIDE_4X1
            widthDp >= 220f && heightDp >= 185f -> WidgetSizeClass.LARGE_4X3
            widthDp >= 220f -> WidgetSizeClass.WIDE_4X2
            heightDp < 105f -> WidgetSizeClass.COMPACT_2X1
            else -> WidgetSizeClass.SQUARE_2X2
        }
    }
}

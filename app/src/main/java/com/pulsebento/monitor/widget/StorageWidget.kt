package com.pulsebento.monitor.widget

import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.GlanceTheme
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.provideContent
import com.pulsebento.monitor.data.model.WidgetType

class StorageWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Responsive(GlanceSizes.SINGLE_METRIC_SET)

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val data = loadWidgetData(context)
        provideContent {
            GlanceTheme {
                PulseGlanceWidgetContent(
                    context = context,
                    widgetType = WidgetType.STORAGE,
                    data = data
                )
            }
        }
    }
}

class StorageWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = StorageWidget()
}

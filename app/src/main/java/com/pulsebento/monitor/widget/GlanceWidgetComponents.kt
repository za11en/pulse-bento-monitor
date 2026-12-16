package com.pulsebento.monitor.widget

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.PowerManager
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.pulsebento.monitor.MainActivity
import com.pulsebento.monitor.PulseBentoApp
import com.pulsebento.monitor.WidgetOverlayActivity
import com.pulsebento.monitor.data.model.CombinedPreset
import com.pulsebento.monitor.data.model.IndicatorStyle
import com.pulsebento.monitor.data.model.LayoutOrientation
import com.pulsebento.monitor.data.model.MetricType
import com.pulsebento.monitor.data.model.StatusLevel
import com.pulsebento.monitor.data.model.TelemetrySnapshot
import com.pulsebento.monitor.data.model.NetworkUnit
import com.pulsebento.monitor.data.model.TempUnit
import com.pulsebento.monitor.data.model.ThemeMode
import com.pulsebento.monitor.data.model.WidgetBackgroundStyle
import com.pulsebento.monitor.data.model.WidgetColorMode
import com.pulsebento.monitor.data.model.WidgetSizeClass
import com.pulsebento.monitor.data.model.WidgetType
import com.pulsebento.monitor.data.preferences.AppPreferences
import com.pulsebento.monitor.data.preferences.UserSettings
import com.pulsebento.monitor.data.telemetry.TelemetryCollector
import com.pulsebento.monitor.data.telemetry.TelemetryFormatters
import com.pulsebento.monitor.ui.theme.ObsidianPalette
import com.pulsebento.monitor.ui.theme.OledPalette
import com.pulsebento.monitor.ui.theme.PulseColorPalette
import com.pulsebento.monitor.ui.theme.PulseSemanticColors
import java.util.concurrent.TimeUnit
import kotlin.math.min

object GlanceSizes {
    val SIZE_1X2 = DpSize(WidgetSizeClassifier.WIDTH_1X2_DP.dp, WidgetSizeClassifier.HEIGHT_1X2_DP.dp)
    val SIZE_1X5 = DpSize(WidgetSizeClassifier.WIDTH_1X5_DP.dp, WidgetSizeClassifier.HEIGHT_1X5_DP.dp)
    val SIZE_2X1 = DpSize(WidgetSizeClassifier.WIDTH_2X1_DP.dp, WidgetSizeClassifier.HEIGHT_2X1_DP.dp)
    val SIZE_2X2 = DpSize(WidgetSizeClassifier.WIDTH_2X2_DP.dp, WidgetSizeClassifier.HEIGHT_2X2_DP.dp)
    val SIZE_4X1 = DpSize(WidgetSizeClassifier.WIDTH_4X1_DP.dp, WidgetSizeClassifier.HEIGHT_4X1_DP.dp)
    val SIZE_4X2 = DpSize(WidgetSizeClassifier.WIDTH_4X2_DP.dp, WidgetSizeClassifier.HEIGHT_4X2_DP.dp)
    val SIZE_4X3 = DpSize(WidgetSizeClassifier.WIDTH_4X3_DP.dp, WidgetSizeClassifier.HEIGHT_4X3_DP.dp)

    val SINGLE_METRIC_SET = setOf(SIZE_1X2, SIZE_1X5, SIZE_2X1, SIZE_2X2, SIZE_4X1, SIZE_4X2)
    val BENTO_SET = setOf(SIZE_1X2, SIZE_1X5, SIZE_2X1, SIZE_2X2, SIZE_4X1, SIZE_4X2, SIZE_4X3)
}

class RefreshWidgetAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        updateAllPulseWidgets(context)
    }
}

class ToggleTempUnitAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val app = context.applicationContext as? PulseBentoApp
        val prefs = app?.preferences ?: AppPreferences(context.applicationContext)
        val current = prefs.currentSettings().tempUnit
        val next = if (current == TempUnit.CELSIUS) TempUnit.FAHRENHEIT else TempUnit.CELSIUS
        prefs.setTempUnit(next)
        updateAllPulseWidgets(context)
    }
}

class ToggleNetworkUnitAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val app = context.applicationContext as? PulseBentoApp
        val prefs = app?.preferences ?: AppPreferences(context.applicationContext)
        val current = prefs.currentSettings().networkUnit
        val next = if (current == NetworkUnit.MBPS) NetworkUnit.MB_PER_SEC else NetworkUnit.MBPS
        prefs.setNetworkUnit(next)
        updateAllPulseWidgets(context)
    }
}

class WidgetUpdateWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val pm = applicationContext.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val isInteractive = pm?.isInteractive ?: true
        if (!isInteractive && !isDeviceCharging(applicationContext)) {
            return Result.success()
        }
        updateAllPulseWidgets(applicationContext)
        return Result.success()
    }

    private fun isDeviceCharging(context: Context): Boolean {
        val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        if (bm != null && bm.isCharging) return true
        val intent = runCatching {
            context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull()
        val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        return status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "pulse_bento_periodic_widget_refresh"

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<WidgetUpdateWorker>(15, TimeUnit.MINUTES)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}

suspend fun updateAllPulseWidgets(context: Context) {
    CpuWidget().updateAll(context)
    RamWidget().updateAll(context)
    TempWidget().updateAll(context)
    WifiWidget().updateAll(context)
    StorageWidget().updateAll(context)
    BatteryWidget().updateAll(context)
    BentoDashboardWidget().updateAll(context)
}

data class WidgetDataBundle(
    val snapshot: TelemetrySnapshot,
    val settings: UserSettings
)

suspend fun loadWidgetData(context: Context, glanceId: GlanceId): WidgetDataBundle {
    val app = context.applicationContext as? PulseBentoApp
    val collector = app?.telemetryCollector ?: TelemetryCollector(context.applicationContext)
    val prefs = app?.preferences ?: AppPreferences(context.applicationContext)
    val snapshot = collector.collectCached(maxAgeMs = 2000L)
    val appWidgetId = runCatching {
        GlanceAppWidgetManager(context).getAppWidgetId(glanceId)
    }.getOrDefault(-1)
    val settings = prefs.settingsForWidget(appWidgetId)
    return WidgetDataBundle(snapshot, settings)
}

@Composable
private fun resolveWidgetPalette(context: Context, settings: UserSettings): PulseColorPalette {
    val useMaterialYou = settings.themeMode == ThemeMode.MATERIAL_YOU ||
        settings.widgetColorMode == WidgetColorMode.MATERIAL_YOU
    return when {
        useMaterialYou -> {
            val colors = GlanceTheme.colors
            val surface = colors.surface.getColor(context)
            val surfaceVariant = colors.surfaceVariant.getColor(context)
            val onSurface = colors.onSurface.getColor(context)
            val onSurfaceVariant = colors.onSurfaceVariant.getColor(context)
            val primary = colors.primary.getColor(context)
            val primaryContainer = colors.primaryContainer.getColor(context)
            val outline = colors.outline.getColor(context)
            PulseColorPalette(
                bgCanvas = colors.background.getColor(context),
                surfaceCard = surface,
                surfaceCardElevated = surfaceVariant,
                surfaceTrack = surfaceVariant,
                borderSubtle = outline.copy(alpha = 0.45f),
                textPrimary = onSurface,
                textSecondary = onSurfaceVariant,
                textMuted = onSurfaceVariant.copy(alpha = 0.78f),
                accentPrimary = primary,
                accentContainer = primaryContainer,
                isDark = true
            )
        }
        settings.themeMode == ThemeMode.OLED -> OledPalette
        else -> ObsidianPalette
    }
}

private fun resolveMetricColors(
    status: StatusLevel,
    settings: UserSettings,
    palette: PulseColorPalette,
    isCharging: Boolean = false
): Pair<Color, Color?> {
    return when (settings.widgetColorMode) {
        WidgetColorMode.SEMANTIC -> {
            val primary = if (isCharging) PulseSemanticColors.batteryCharging else PulseSemanticColors.statusColor(status)
            primary to null
        }
        WidgetColorMode.SMOOTH_GRADIENT -> {
            Color(settings.accentPreset.startHex) to Color(settings.accentPreset.endHex)
        }
        WidgetColorMode.CUSTOM_ACCENT -> {
            Color(settings.accentPreset.startHex) to null
        }
        WidgetColorMode.MATERIAL_YOU -> {
            palette.accentPrimary to null
        }
    }
}

@Composable
fun PulseGlanceWidgetContent(
    context: Context,
    widgetType: WidgetType,
    data: WidgetDataBundle
) {
    val size = LocalSize.current
    val sizeClass = WidgetSizeClassifier.classifySize(size.width.value, size.height.value)

    val palette = resolveWidgetPalette(context, data.settings)
    val bgColor = when (data.settings.backgroundStyle) {
        WidgetBackgroundStyle.SOLID -> palette.surfaceCard.copy(alpha = data.settings.widgetOpacity)
        WidgetBackgroundStyle.TRANSLUCENT_GLASS -> palette.surfaceCard.copy(alpha = (data.settings.widgetOpacity * 0.55f).coerceIn(0.25f, 0.72f))
        WidgetBackgroundStyle.TRANSPARENT -> Color.Transparent
    }
    val cornerDp = data.settings.cornerStyle.radiusDp.dp
    val borderDp = data.settings.borderWidthDp.coerceIn(0f, 2f)
    val borderColor = if (data.settings.widgetColorMode == WidgetColorMode.CUSTOM_ACCENT) {
        Color(data.settings.accentPreset.startHex).copy(alpha = 0.70f)
    } else {
        palette.borderSubtle.copy(alpha = 0.85f)
    }

    val overlayIntent = Intent(context, WidgetOverlayActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        val metric = widgetType.metricType ?: when (data.settings.combinedPreset) {
            CombinedPreset.ALL_BENTO, CombinedPreset.CPU_RAM, CombinedPreset.CPU_TEMP -> MetricType.CPU
            CombinedPreset.WIFI_BATTERY -> MetricType.WIFI
            CombinedPreset.RAM_STORAGE -> MetricType.RAM
        }
        putExtra(MainActivity.EXTRA_METRIC, metric.name)
    }

    val innerContent: @Composable () -> Unit = {
        Box(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(ColorProvider(bgColor))
                .cornerRadius(cornerDp)
                .clickable(actionStartActivity(overlayIntent))
                .padding(if (sizeClass == WidgetSizeClass.TALL_1X2 || sizeClass == WidgetSizeClass.STRIP_1X5) 8.dp else 12.dp)
        ) {
        when (sizeClass) {
            WidgetSizeClass.COMPACT_2X1 -> Compact2x1WidgetLayout(widgetType, data, palette)
            WidgetSizeClass.TALL_1X2 -> Tall1x2WidgetLayout(widgetType, data, palette)
            WidgetSizeClass.STRIP_1X5 -> Strip1x5WidgetLayout(data, palette)
            WidgetSizeClass.WIDE_4X1 -> Wide4x1WidgetLayout(data, palette)
            WidgetSizeClass.SQUARE_2X2,
            WidgetSizeClass.WIDE_4X2,
            WidgetSizeClass.LARGE_4X3 -> StandardWidgetLayout(
                context = context,
                widgetType = widgetType,
                sizeClass = sizeClass,
                widthDp = size.width.value,
                heightDp = size.height.value,
                data = data,
                palette = palette
            )
        }
        }
    }

    if (borderDp > 0f) {
        Box(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(ColorProvider(borderColor))
                .cornerRadius(cornerDp)
                .padding(borderDp.dp)
        ) {
            innerContent()
        }
    } else {
        innerContent()
    }
}

@Composable
private fun RefreshHitTarget(accentColor: Color) {
    Box(
        modifier = GlanceModifier
            .size(48.dp)
            .clickable(actionRunCallback<RefreshWidgetAction>()),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = GlanceModifier
                .size(28.dp)
                .cornerRadius(14.dp)
                .background(ColorProvider(accentColor.copy(alpha = 0.20f))),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "↻",
                style = TextStyle(
                    color = ColorProvider(accentColor),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            )
        }
    }
}

@Composable
private fun Compact2x1WidgetLayout(
    widgetType: WidgetType,
    data: WidgetDataBundle,
    palette: PulseColorPalette
) {
    val s = data.snapshot
    val (title, value, statusColor) = when (widgetType) {
        WidgetType.CPU -> Triple("CPU", TelemetryFormatters.formatPercent(s.cpu.usagePercent), resolveMetricColors(s.cpu.status, data.settings, palette).first)
        WidgetType.RAM -> Triple("RAM", TelemetryFormatters.formatPercent(s.ram.usagePercent), resolveMetricColors(s.ram.status, data.settings, palette).first)
        WidgetType.TEMP -> Triple("TEMP", TelemetryFormatters.formatTemperature(s.temp.celsius, data.settings.tempUnit), resolveMetricColors(s.temp.status, data.settings, palette).first)
        WidgetType.WIFI -> Triple("WI-FI", TelemetryFormatters.formatNetworkSpeedCompact(s.wifi.downloadBytesPerSec, data.settings.networkUnit), PulseSemanticColors.wifiDownload)
        WidgetType.STORAGE -> Triple("STORAGE", TelemetryFormatters.formatPercent(s.storage.usagePercent), resolveMetricColors(s.storage.status, data.settings, palette).first)
        WidgetType.BATTERY -> Triple("BATTERY", "${s.battery.levelPercent}%", resolveMetricColors(s.battery.status, data.settings, palette, s.battery.isCharging).first)
        WidgetType.BENTO -> Triple("PULSE", "${s.healthScore} pts", resolveMetricColors(s.overallStatus, data.settings, palette).first)
    }

    Row(
        modifier = GlanceModifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalAlignment = Alignment.Start
    ) {
        Column(modifier = GlanceModifier.defaultWeight()) {
            Text(
                text = title,
                style = TextStyle(color = ColorProvider(palette.textSecondary), fontSize = 10.sp, fontWeight = FontWeight.Medium),
                maxLines = 1
            )
            Text(
                text = value,
                style = TextStyle(color = ColorProvider(palette.textPrimary), fontSize = 18.sp, fontWeight = FontWeight.Bold),
                maxLines = 1
            )
        }
        RefreshHitTarget(accentColor = statusColor)
    }
}

@Composable
private fun Tall1x2WidgetLayout(
    widgetType: WidgetType,
    data: WidgetDataBundle,
    palette: PulseColorPalette
) {
    val s = data.snapshot
    val (title, value, statusColor) = when (widgetType) {
        WidgetType.CPU -> Triple("CPU", TelemetryFormatters.formatPercent(s.cpu.usagePercent), resolveMetricColors(s.cpu.status, data.settings, palette).first)
        WidgetType.RAM -> Triple("RAM", TelemetryFormatters.formatPercent(s.ram.usagePercent), resolveMetricColors(s.ram.status, data.settings, palette).first)
        WidgetType.TEMP -> Triple("TEMP", TelemetryFormatters.formatTemperature(s.temp.celsius, data.settings.tempUnit), resolveMetricColors(s.temp.status, data.settings, palette).first)
        WidgetType.WIFI -> Triple("WI-FI", TelemetryFormatters.formatNetworkSpeedCompact(s.wifi.downloadBytesPerSec, data.settings.networkUnit), PulseSemanticColors.wifiDownload)
        WidgetType.STORAGE -> Triple("DISK", TelemetryFormatters.formatPercent(s.storage.usagePercent), resolveMetricColors(s.storage.status, data.settings, palette).first)
        WidgetType.BATTERY -> Triple("BAT", "${s.battery.levelPercent}%", resolveMetricColors(s.battery.status, data.settings, palette, s.battery.isCharging).first)
        WidgetType.BENTO -> Triple("PULSE", "${s.healthScore}", resolveMetricColors(s.overallStatus, data.settings, palette).first)
    }

    Column(
        modifier = GlanceModifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = TextStyle(color = ColorProvider(palette.textSecondary), fontSize = 10.sp, fontWeight = FontWeight.Bold),
            maxLines = 1
        )
        Spacer(GlanceModifier.height(4.dp))
        Text(
            text = value,
            style = TextStyle(color = ColorProvider(palette.textPrimary), fontSize = 17.sp, fontWeight = FontWeight.Bold),
            maxLines = 1
        )
        Spacer(GlanceModifier.defaultWeight())
        RefreshHitTarget(accentColor = statusColor)
    }
}

@Composable
private fun Strip1x5WidgetLayout(
    data: WidgetDataBundle,
    palette: PulseColorPalette
) {
    val s = data.snapshot
    Column(
        modifier = GlanceModifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalAlignment = Alignment.CenterVertically
    ) {
        StripItem("CPU", TelemetryFormatters.formatPercent(s.cpu.usagePercent), resolveMetricColors(s.cpu.status, data.settings, palette).first, palette)
        Spacer(GlanceModifier.defaultWeight())
        StripItem("RAM", TelemetryFormatters.formatPercent(s.ram.usagePercent), resolveMetricColors(s.ram.status, data.settings, palette).first, palette)
        Spacer(GlanceModifier.defaultWeight())
        StripItem("TMP", TelemetryFormatters.formatTemperature(s.temp.celsius, data.settings.tempUnit), resolveMetricColors(s.temp.status, data.settings, palette).first, palette, onClick = actionRunCallback<ToggleTempUnitAction>())
        Spacer(GlanceModifier.defaultWeight())
        StripItem("DSK", TelemetryFormatters.formatPercent(s.storage.usagePercent), resolveMetricColors(s.storage.status, data.settings, palette).first, palette)
        Spacer(GlanceModifier.defaultWeight())
        StripItem("BAT", "${s.battery.levelPercent}%", resolveMetricColors(s.battery.status, data.settings, palette, s.battery.isCharging).first, palette)
    }
}

@Composable
private fun StripItem(
    label: String,
    value: String,
    accent: Color,
    palette: PulseColorPalette,
    onClick: androidx.glance.action.Action? = null
) {
    val mod = if (onClick != null) GlanceModifier.clickable(onClick) else GlanceModifier
    Column(modifier = mod, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = label, style = TextStyle(color = ColorProvider(palette.textMuted), fontSize = 9.sp, fontWeight = FontWeight.Bold), maxLines = 1)
        Text(text = value, style = TextStyle(color = ColorProvider(accent), fontSize = 13.sp, fontWeight = FontWeight.Bold), maxLines = 1)
    }
}

@Composable
private fun Wide4x1WidgetLayout(
    data: WidgetDataBundle,
    palette: PulseColorPalette
) {
    val s = data.snapshot
    Row(
        modifier = GlanceModifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        WideToolbarCell("CPU", TelemetryFormatters.formatPercent(s.cpu.usagePercent), resolveMetricColors(s.cpu.status, data.settings, palette).first, palette, GlanceModifier.defaultWeight())
        WideToolbarCell("RAM", TelemetryFormatters.formatPercent(s.ram.usagePercent), resolveMetricColors(s.ram.status, data.settings, palette).first, palette, GlanceModifier.defaultWeight())
        WideToolbarCell("TEMP", TelemetryFormatters.formatTemperature(s.temp.celsius, data.settings.tempUnit), resolveMetricColors(s.temp.status, data.settings, palette).first, palette, GlanceModifier.defaultWeight().clickable(actionRunCallback<ToggleTempUnitAction>()))
        WideToolbarCell("BAT", "${s.battery.levelPercent}%", resolveMetricColors(s.battery.status, data.settings, palette, s.battery.isCharging).first, palette, GlanceModifier.defaultWeight())
    }
}

@Composable
private fun WideToolbarCell(
    label: String,
    value: String,
    accent: Color,
    palette: PulseColorPalette,
    modifier: GlanceModifier
) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = label, style = TextStyle(color = ColorProvider(palette.textMuted), fontSize = 9.sp, fontWeight = FontWeight.Bold), maxLines = 1)
        Text(text = value, style = TextStyle(color = ColorProvider(accent), fontSize = 15.sp, fontWeight = FontWeight.Bold), maxLines = 1)
    }
}

@Composable
private fun StandardWidgetLayout(
    context: Context,
    widgetType: WidgetType,
    sizeClass: WidgetSizeClass,
    widthDp: Float,
    heightDp: Float,
    data: WidgetDataBundle,
    palette: PulseColorPalette
) {
    val s = data.snapshot
    val settings = data.settings
    val trackArgb = palette.surfaceTrack.toArgb()
    val surfaceArgb = palette.surfaceCard.toArgb()
    val borderArgb = palette.borderSubtle.toArgb()

    val arcSizeDp = min(widthDp - 36f, heightDp - 68f).coerceIn(84f, 128f)
    val sparkHeightDp = (heightDp - 72f).coerceIn(56f, 124f)

    Column(
        modifier = GlanceModifier.fillMaxSize(),
        verticalAlignment = Alignment.Top
    ) {
        when (widgetType) {
            WidgetType.CPU -> {
                val (primaryColor, secondaryColor) = resolveMetricColors(s.cpu.status, settings, palette)
                WidgetHeader("CPU", s.cpu.status, palette)
                val subtitle = buildString {
                    if (settings.showCpuCores) append("${s.cpu.coreCount}c")
                    if (settings.showCpuFreq && s.cpu.currentFreqMhz > 0) {
                        if (isNotEmpty()) append(" · ")
                        append("${s.cpu.currentFreqMhz} MHz")
                    }
                    if (s.cpu.isThrottled) append(" · Throttled")
                    if (isEmpty()) append("Active")
                }
                RenderCircularOrBarMetric(
                    context = context,
                    progress = s.cpu.usagePercent / 100f,
                    valueLabel = TelemetryFormatters.formatPercent(s.cpu.usagePercent),
                    subtitle = subtitle,
                    indicatorStyle = settings.indicatorStyle,
                    defaultCircular = true,
                    primaryColor = primaryColor,
                    secondaryColor = secondaryColor,
                    trackArgb = trackArgb,
                    arcSizeDp = arcSizeDp,
                    widthDp = widthDp,
                    palette = palette
                )
            }

            WidgetType.RAM -> {
                val (primaryColor, secondaryColor) = resolveMetricColors(s.ram.status, settings, palette)
                WidgetHeader("RAM", s.ram.status, palette)
                val subtitle = if (settings.showRamGb) {
                    "${TelemetryFormatters.formatBytes(s.ram.usedBytes)} / ${TelemetryFormatters.formatBytes(s.ram.totalBytes)}"
                } else {
                    "Memory Used"
                }
                RenderCircularOrBarMetric(
                    context = context,
                    progress = s.ram.usagePercent / 100f,
                    valueLabel = TelemetryFormatters.formatPercent(s.ram.usagePercent),
                    subtitle = subtitle,
                    indicatorStyle = settings.indicatorStyle,
                    defaultCircular = false,
                    primaryColor = primaryColor,
                    secondaryColor = secondaryColor,
                    trackArgb = trackArgb,
                    arcSizeDp = arcSizeDp,
                    widthDp = widthDp,
                    palette = palette
                )
            }

            WidgetType.TEMP -> {
                WidgetHeader("TEMP", s.temp.status, palette)
                Spacer(GlanceModifier.height(4.dp))
                Text(
                    text = TelemetryFormatters.formatTemperature(s.temp.celsius, settings.tempUnit),
                    style = TextStyle(color = ColorProvider(palette.textPrimary), fontSize = 24.sp, fontWeight = FontWeight.Bold),
                    modifier = GlanceModifier.clickable(actionRunCallback<ToggleTempUnitAction>()),
                    maxLines = 1
                )
                Box(
                    modifier = GlanceModifier.defaultWeight().fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    val bmp = TelemetryChartRenderer.renderThermalSpectrumBar(
                        context = context,
                        celsius = s.temp.celsius,
                        surfaceColorInt = surfaceArgb,
                        widthDp = (widthDp - 28f).coerceAtLeast(96f)
                    )
                    Image(
                        provider = ImageProvider(bmp),
                        contentDescription = "Thermal spectrum",
                        modifier = GlanceModifier.fillMaxWidth().height(18.dp)
                    )
                }
                Text(
                    text = s.temp.sourceLabel,
                    style = TextStyle(color = ColorProvider(palette.textMuted), fontSize = 11.sp),
                    maxLines = 1
                )
            }

            WidgetType.WIFI -> {
                val headerRight = when {
                    settings.showWifiSsid && s.wifi.wifiStandard.isNotBlank() && sizeClass != WidgetSizeClass.SQUARE_2X2 ->
                        "${s.wifi.ssid} · ${s.wifi.wifiStandard}"
                    settings.showWifiSsid -> s.wifi.ssid
                    s.wifi.isConnected -> s.wifi.connectionType.uppercase()
                    else -> "OFF"
                }
                WidgetHeader("WI-FI", s.wifi.status, palette, customBadge = headerRight)
                Box(
                    modifier = GlanceModifier.defaultWeight().fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    val bmp = TelemetryChartRenderer.renderDualStreamSparkline(
                        context = context,
                        downloadHistory = s.wifi.downloadHistoryMbps,
                        uploadHistory = s.wifi.uploadHistoryMbps,
                        dividerColorInt = borderArgb,
                        widthDp = (widthDp - 24f).coerceAtLeast(96f),
                        heightDp = sparkHeightDp,
                        scaleMode = settings.sparklineScaleMode
                    )
                    Image(
                        provider = ImageProvider(bmp),
                        contentDescription = "Wi-Fi sparkline",
                        modifier = GlanceModifier.fillMaxWidth().height(sparkHeightDp.dp)
                    )
                }
                val downLabel = if (sizeClass == WidgetSizeClass.SQUARE_2X2) {
                    "↓${TelemetryFormatters.formatNetworkSpeedCompact(s.wifi.downloadBytesPerSec, settings.networkUnit)}"
                } else {
                    "↓ ${TelemetryFormatters.formatNetworkSpeed(s.wifi.downloadBytesPerSec, settings.networkUnit)}"
                }
                val upLabel = if (sizeClass == WidgetSizeClass.SQUARE_2X2) {
                    "↑${TelemetryFormatters.formatNetworkSpeedCompact(s.wifi.uploadBytesPerSec, settings.networkUnit)}"
                } else {
                    "↑ ${TelemetryFormatters.formatNetworkSpeed(s.wifi.uploadBytesPerSec, settings.networkUnit)}"
                }
                Row(modifier = GlanceModifier.fillMaxWidth().clickable(actionRunCallback<ToggleNetworkUnitAction>())) {
                    Text(
                        text = downLabel,
                        style = TextStyle(
                            color = ColorProvider(PulseSemanticColors.wifiDownload),
                            fontSize = if (sizeClass == WidgetSizeClass.SQUARE_2X2) 10.sp else 11.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1,
                        modifier = GlanceModifier.defaultWeight()
                    )
                    if (settings.showWifiLinkSpeed && s.wifi.linkSpeedMbps > 0 && sizeClass != WidgetSizeClass.SQUARE_2X2) {
                        Text(
                            text = "${s.wifi.linkSpeedMbps}M ",
                            style = TextStyle(color = ColorProvider(palette.textMuted), fontSize = 10.sp),
                            maxLines = 1
                        )
                    }
                    Text(
                        text = upLabel,
                        style = TextStyle(
                            color = ColorProvider(PulseSemanticColors.wifiUpload),
                            fontSize = if (sizeClass == WidgetSizeClass.SQUARE_2X2) 10.sp else 11.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1
                    )
                }
            }

            WidgetType.STORAGE -> {
                val (primaryColor, secondaryColor) = resolveMetricColors(s.storage.status, settings, palette)
                WidgetHeader("STORAGE", s.storage.status, palette)
                val subtitle = if (settings.showStorageGb) {
                    "${TelemetryFormatters.formatBytes(s.storage.freeBytes)} free"
                } else {
                    "Internal Disk"
                }
                RenderCircularOrBarMetric(
                    context = context,
                    progress = s.storage.usagePercent / 100f,
                    valueLabel = TelemetryFormatters.formatPercent(s.storage.usagePercent),
                    subtitle = subtitle,
                    indicatorStyle = settings.indicatorStyle,
                    defaultCircular = false,
                    primaryColor = primaryColor,
                    secondaryColor = secondaryColor,
                    trackArgb = trackArgb,
                    arcSizeDp = arcSizeDp,
                    widthDp = widthDp,
                    palette = palette
                )
            }

            WidgetType.BATTERY -> {
                val (primaryColor, secondaryColor) = resolveMetricColors(
                    s.battery.status,
                    settings,
                    palette,
                    isCharging = s.battery.isCharging
                )
                WidgetHeader("BATTERY", s.battery.status, palette)
                val subtitle = buildString {
                    if (s.battery.isCharging) {
                        append(s.battery.chargingTier.label)
                        if (settings.showBatteryWattage && s.battery.wattageWatts > 0f) {
                            append(" · ${String.format("%.1fW", s.battery.wattageWatts)}")
                        }
                    } else {
                        append(s.battery.chargeType)
                    }
                }
                RenderCircularOrBarMetric(
                    context = context,
                    progress = s.battery.levelPercent / 100f,
                    valueLabel = "${s.battery.levelPercent}%",
                    subtitle = subtitle,
                    indicatorStyle = settings.indicatorStyle,
                    defaultCircular = true,
                    primaryColor = primaryColor,
                    secondaryColor = secondaryColor,
                    trackArgb = trackArgb,
                    arcSizeDp = arcSizeDp,
                    widthDp = widthDp,
                    palette = palette
                )
            }

            WidgetType.BENTO -> {
                when {
                    settings.combinedPreset != CombinedPreset.ALL_BENTO -> {
                        TwoSensorCombinedLayout(
                            context = context,
                            data = data,
                            palette = palette,
                            sizeClass = sizeClass,
                            widthDp = widthDp,
                            heightDp = heightDp
                        )
                    }
                    sizeClass == WidgetSizeClass.SQUARE_2X2 -> {
                        WidgetHeader("PULSE", s.overallStatus, palette, customBadge = "${s.healthScore}")
                        Spacer(GlanceModifier.height(8.dp))
                        Row(modifier = GlanceModifier.fillMaxWidth().clickable(actionRunCallback<ToggleNetworkUnitAction>())) {
                            BentoCell("CPU", TelemetryFormatters.formatPercent(s.cpu.usagePercent), palette, GlanceModifier.defaultWeight())
                            BentoCell("RAM", TelemetryFormatters.formatPercent(s.ram.usagePercent), palette, GlanceModifier.defaultWeight())
                        }
                        Spacer(GlanceModifier.height(6.dp))
                        Row(modifier = GlanceModifier.fillMaxWidth().clickable(actionRunCallback<ToggleNetworkUnitAction>())) {
                            BentoCell("TEMP", TelemetryFormatters.formatTemperature(s.temp.celsius, settings.tempUnit), palette, GlanceModifier.defaultWeight())
                            BentoCell("BAT", "${s.battery.levelPercent}%", palette, GlanceModifier.defaultWeight())
                        }
                    }
                    else -> {
                        BentoThreeColumnLayout(
                            context = context,
                            data = data,
                            palette = palette,
                            isLarge = sizeClass == WidgetSizeClass.LARGE_4X3
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun androidx.glance.layout.ColumnScope.RenderCircularOrBarMetric(
    context: Context,
    progress: Float,
    valueLabel: String,
    subtitle: String,
    indicatorStyle: IndicatorStyle,
    defaultCircular: Boolean,
    primaryColor: Color,
    secondaryColor: Color?,
    trackArgb: Int,
    arcSizeDp: Float,
    widthDp: Float,
    palette: PulseColorPalette
) {
    val effectiveStyle = when {
        defaultCircular && indicatorStyle == IndicatorStyle.GRADIENT_BAR -> IndicatorStyle.RADIAL_ARC
        else -> indicatorStyle
    }

    when (effectiveStyle) {
        IndicatorStyle.RADIAL_ARC -> {
            val bmp = TelemetryChartRenderer.renderRadialArcGauge(
                context = context,
                progress = progress,
                accentColorInt = primaryColor.toArgb(),
                trackColorInt = trackArgb,
                secondaryColorInt = secondaryColor?.toArgb(),
                sizeDp = arcSizeDp
            )
            Box(
                modifier = GlanceModifier.defaultWeight().fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = GlanceModifier.size(arcSizeDp.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        provider = ImageProvider(bmp),
                        contentDescription = "Radial gauge",
                        modifier = GlanceModifier.size(arcSizeDp.dp)
                    )
                    Text(
                        text = valueLabel,
                        style = TextStyle(color = ColorProvider(palette.textPrimary), fontSize = 18.sp, fontWeight = FontWeight.Bold),
                        maxLines = 1
                    )
                }
            }
            Box(modifier = GlanceModifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(
                    text = subtitle,
                    style = TextStyle(color = ColorProvider(palette.textMuted), fontSize = 10.sp),
                    maxLines = 1
                )
            }
        }

        IndicatorStyle.HALF_CIRCLE -> {
            val bmp = TelemetryChartRenderer.renderHalfCircleGauge(
                context = context,
                progress = progress,
                accentColorInt = primaryColor.toArgb(),
                trackColorInt = trackArgb,
                secondaryColorInt = secondaryColor?.toArgb(),
                widthDp = arcSizeDp
            )
            Box(
                modifier = GlanceModifier.defaultWeight().fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Image(
                        provider = ImageProvider(bmp),
                        contentDescription = "Half-circle gauge",
                        modifier = GlanceModifier.width(arcSizeDp.dp).height((arcSizeDp * 0.56f).dp)
                    )
                    Text(
                        text = valueLabel,
                        style = TextStyle(color = ColorProvider(palette.textPrimary), fontSize = 18.sp, fontWeight = FontWeight.Bold),
                        maxLines = 1
                    )
                }
            }
            Box(modifier = GlanceModifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(
                    text = subtitle,
                    style = TextStyle(color = ColorProvider(palette.textMuted), fontSize = 10.sp),
                    maxLines = 1
                )
            }
        }

        IndicatorStyle.GRADIENT_BAR -> {
            Spacer(GlanceModifier.height(4.dp))
            Text(
                text = valueLabel,
                style = TextStyle(color = ColorProvider(palette.textPrimary), fontSize = 24.sp, fontWeight = FontWeight.Bold),
                maxLines = 1
            )
            Box(
                modifier = GlanceModifier.defaultWeight().fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                val bmp = TelemetryChartRenderer.renderGradientBar(
                    context = context,
                    progress = progress,
                    startColorInt = primaryColor.toArgb(),
                    endColorInt = (secondaryColor ?: primaryColor).toArgb(),
                    trackColorInt = trackArgb,
                    widthDp = (widthDp - 28f).coerceAtLeast(96f)
                )
                Image(
                    provider = ImageProvider(bmp),
                    contentDescription = "Gradient bar",
                    modifier = GlanceModifier.fillMaxWidth().height(12.dp)
                )
            }
            Text(
                text = subtitle,
                style = TextStyle(color = ColorProvider(palette.textMuted), fontSize = 11.sp),
                maxLines = 1
            )
        }

        IndicatorStyle.SEGMENTED -> {
            Spacer(GlanceModifier.height(4.dp))
            Text(
                text = valueLabel,
                style = TextStyle(color = ColorProvider(palette.textPrimary), fontSize = 24.sp, fontWeight = FontWeight.Bold),
                maxLines = 1
            )
            Box(
                modifier = GlanceModifier.defaultWeight().fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                val bmp = TelemetryChartRenderer.renderSegmentedCapsuleMeter(
                    context = context,
                    progress = progress,
                    accentColorInt = primaryColor.toArgb(),
                    trackColorInt = trackArgb,
                    secondaryColorInt = secondaryColor?.toArgb(),
                    widthDp = (widthDp - 28f).coerceAtLeast(96f)
                )
                Image(
                    provider = ImageProvider(bmp),
                    contentDescription = "Segmented meter",
                    modifier = GlanceModifier.fillMaxWidth().height(12.dp)
                )
            }
            Text(
                text = subtitle,
                style = TextStyle(color = ColorProvider(palette.textMuted), fontSize = 11.sp),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun TwoSensorCombinedLayout(
    context: Context,
    data: WidgetDataBundle,
    palette: PulseColorPalette,
    sizeClass: WidgetSizeClass,
    widthDp: Float,
    heightDp: Float
) {
    val s = data.snapshot
    val settings = data.settings
    val isHorizontal = when (settings.layoutOrientation) {
        LayoutOrientation.HORIZONTAL -> true
        LayoutOrientation.VERTICAL -> false
        LayoutOrientation.AUTO -> widthDp > heightDp * 1.15f || sizeClass == WidgetSizeClass.WIDE_4X2
    }

    val (m1Title, m1Value, m1Prog, m1Colors) = when (settings.combinedPreset) {
        CombinedPreset.CPU_RAM -> Quad("CPU", TelemetryFormatters.formatPercent(s.cpu.usagePercent), s.cpu.usagePercent / 100f, resolveMetricColors(s.cpu.status, settings, palette))
        CombinedPreset.CPU_TEMP -> Quad("CPU", TelemetryFormatters.formatPercent(s.cpu.usagePercent), s.cpu.usagePercent / 100f, resolveMetricColors(s.cpu.status, settings, palette))
        CombinedPreset.WIFI_BATTERY -> Quad("WI-FI", TelemetryFormatters.formatNetworkSpeedCompact(s.wifi.downloadBytesPerSec, settings.networkUnit), 0.6f, PulseSemanticColors.wifiDownload to null)
        CombinedPreset.RAM_STORAGE -> Quad("RAM", TelemetryFormatters.formatPercent(s.ram.usagePercent), s.ram.usagePercent / 100f, resolveMetricColors(s.ram.status, settings, palette))
        CombinedPreset.ALL_BENTO -> Quad("CPU", TelemetryFormatters.formatPercent(s.cpu.usagePercent), s.cpu.usagePercent / 100f, resolveMetricColors(s.cpu.status, settings, palette))
    }

    val (m2Title, m2Value, m2Prog, m2Colors) = when (settings.combinedPreset) {
        CombinedPreset.CPU_RAM -> Quad("RAM", TelemetryFormatters.formatPercent(s.ram.usagePercent), s.ram.usagePercent / 100f, resolveMetricColors(s.ram.status, settings, palette))
        CombinedPreset.CPU_TEMP -> Quad("TEMP", TelemetryFormatters.formatTemperature(s.temp.celsius, settings.tempUnit), ((s.temp.celsius - 20f) / 35f).coerceIn(0f, 1f), resolveMetricColors(s.temp.status, settings, palette))
        CombinedPreset.WIFI_BATTERY -> Quad("BATTERY", "${s.battery.levelPercent}%", s.battery.levelPercent / 100f, resolveMetricColors(s.battery.status, settings, palette, s.battery.isCharging))
        CombinedPreset.RAM_STORAGE -> Quad("DISK", TelemetryFormatters.formatPercent(s.storage.usagePercent), s.storage.usagePercent / 100f, resolveMetricColors(s.storage.status, settings, palette))
        CombinedPreset.ALL_BENTO -> Quad("RAM", TelemetryFormatters.formatPercent(s.ram.usagePercent), s.ram.usagePercent / 100f, resolveMetricColors(s.ram.status, settings, palette))
    }

    val trackArgb = palette.surfaceTrack.toArgb()

    if (isHorizontal) {
        Row(modifier = GlanceModifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
            CombinedMetricTile(context, m1Title, m1Value, m1Prog, m1Colors.first, m1Colors.second, trackArgb, palette, GlanceModifier.defaultWeight().fillMaxHeight())
            Box(modifier = GlanceModifier.width(1.dp).fillMaxHeight().background(ColorProvider(palette.borderSubtle))) {}
            CombinedMetricTile(context, m2Title, m2Value, m2Prog, m2Colors.first, m2Colors.second, trackArgb, palette, GlanceModifier.defaultWeight().fillMaxHeight())
        }
    } else {
        Column(modifier = GlanceModifier.fillMaxSize()) {
            CombinedMetricTile(context, m1Title, m1Value, m1Prog, m1Colors.first, m1Colors.second, trackArgb, palette, GlanceModifier.fillMaxWidth().defaultWeight())
            Box(modifier = GlanceModifier.height(1.dp).fillMaxWidth().background(ColorProvider(palette.borderSubtle))) {}
            CombinedMetricTile(context, m2Title, m2Value, m2Prog, m2Colors.first, m2Colors.second, trackArgb, palette, GlanceModifier.fillMaxWidth().defaultWeight())
        }
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

@Composable
private fun CombinedMetricTile(
    context: Context,
    title: String,
    value: String,
    progress: Float,
    primary: Color,
    secondary: Color?,
    trackArgb: Int,
    palette: PulseColorPalette,
    modifier: GlanceModifier
) {
    val barBmp = TelemetryChartRenderer.renderGradientBar(
        context = context,
        progress = progress,
        startColorInt = primary.toArgb(),
        endColorInt = (secondary ?: primary).toArgb(),
        trackColorInt = trackArgb,
        widthDp = 100f,
        heightDp = 10f
    )
    Column(
        modifier = modifier.padding(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = title, style = TextStyle(color = ColorProvider(palette.textSecondary), fontSize = 10.sp, fontWeight = FontWeight.Bold), maxLines = 1)
        Spacer(GlanceModifier.height(2.dp))
        Text(text = value, style = TextStyle(color = ColorProvider(palette.textPrimary), fontSize = 20.sp, fontWeight = FontWeight.Bold), maxLines = 1)
        Spacer(GlanceModifier.height(6.dp))
        Image(provider = ImageProvider(barBmp), contentDescription = title, modifier = GlanceModifier.fillMaxWidth().height(10.dp))
    }
}

@Composable
private fun BentoThreeColumnLayout(
    context: Context,
    data: WidgetDataBundle,
    palette: PulseColorPalette,
    isLarge: Boolean
) {
    val s = data.snapshot
    val settings = data.settings
    val trackArgb = palette.surfaceTrack.toArgb()
    val borderArgb = palette.borderSubtle.toArgb()
    val tileBg = palette.surfaceCardElevated
    val tileCorner = 14.dp

    Row(
        modifier = GlanceModifier.fillMaxSize(),
        horizontalAlignment = Alignment.Start
    ) {
        val (cpuPrimary, cpuSecondary) = resolveMetricColors(s.cpu.status, settings, palette)
        val cpuArcBmp = TelemetryChartRenderer.renderRadialArcGauge(
            context = context,
            progress = s.cpu.usagePercent / 100f,
            accentColorInt = cpuPrimary.toArgb(),
            trackColorInt = trackArgb,
            secondaryColorInt = cpuSecondary?.toArgb(),
            sizeDp = if (isLarge) 68f else 56f,
            strokeDp = 6.5f
        )
        Column(
            modifier = GlanceModifier
                .defaultWeight()
                .fillMaxHeight()
                .cornerRadius(tileCorner)
                .background(ColorProvider(tileBg))
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "CPU",
                style = TextStyle(color = ColorProvider(palette.textSecondary), fontSize = 10.sp, fontWeight = FontWeight.Bold),
                maxLines = 1
            )
            Spacer(GlanceModifier.defaultWeight())
            Box(
                modifier = GlanceModifier.size(if (isLarge) 68.dp else 56.dp),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    provider = ImageProvider(cpuArcBmp),
                    contentDescription = "CPU arc",
                    modifier = GlanceModifier.size(if (isLarge) 68.dp else 56.dp)
                )
                Text(
                    text = TelemetryFormatters.formatPercent(s.cpu.usagePercent),
                    style = TextStyle(color = ColorProvider(palette.textPrimary), fontSize = 13.sp, fontWeight = FontWeight.Bold),
                    maxLines = 1
                )
            }
            Spacer(GlanceModifier.defaultWeight())
            Text(
                text = if (s.cpu.currentFreqMhz > 0) "${s.cpu.currentFreqMhz}MHz" else "${s.cpu.coreCount}c",
                style = TextStyle(color = ColorProvider(palette.textMuted), fontSize = 9.sp),
                maxLines = 1
            )
        }

        Spacer(GlanceModifier.width(6.dp))

        Column(
            modifier = GlanceModifier
                .defaultWeight()
                .fillMaxHeight()
        ) {
            val (ramPrimary, ramSecondary) = resolveMetricColors(s.ram.status, settings, palette)
            val ramBmp = if (settings.indicatorStyle == IndicatorStyle.SEGMENTED) {
                TelemetryChartRenderer.renderSegmentedCapsuleMeter(
                    context = context,
                    progress = s.ram.usagePercent / 100f,
                    accentColorInt = ramPrimary.toArgb(),
                    trackColorInt = trackArgb,
                    secondaryColorInt = ramSecondary?.toArgb(),
                    widthDp = 76f,
                    heightDp = 8f,
                    segmentCount = 8
                )
            } else {
                TelemetryChartRenderer.renderGradientBar(
                    context = context,
                    progress = s.ram.usagePercent / 100f,
                    startColorInt = ramPrimary.toArgb(),
                    endColorInt = (ramSecondary ?: ramPrimary).toArgb(),
                    trackColorInt = trackArgb,
                    widthDp = 76f,
                    heightDp = 8f
                )
            }
            Column(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .defaultWeight()
                    .cornerRadius(tileCorner)
                    .background(ColorProvider(tileBg))
                    .padding(7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(modifier = GlanceModifier.fillMaxWidth().clickable(actionRunCallback<ToggleNetworkUnitAction>())) {
                    Text(
                        text = "RAM",
                        style = TextStyle(color = ColorProvider(palette.textSecondary), fontSize = 9.sp, fontWeight = FontWeight.Bold),
                        modifier = GlanceModifier.defaultWeight(),
                        maxLines = 1
                    )
                    Text(
                        text = TelemetryFormatters.formatPercent(s.ram.usagePercent),
                        style = TextStyle(color = ColorProvider(palette.textPrimary), fontSize = 11.sp, fontWeight = FontWeight.Bold),
                        maxLines = 1
                    )
                }
                Spacer(GlanceModifier.height(4.dp))
                Image(
                    provider = ImageProvider(ramBmp),
                    contentDescription = "RAM bar",
                    modifier = GlanceModifier.fillMaxWidth().height(8.dp)
                )
            }

            Spacer(GlanceModifier.height(6.dp))

            val (storagePrimary, storageSecondary) = resolveMetricColors(s.storage.status, settings, palette)
            val storageCritical = s.storage.status == StatusLevel.CRITICAL
            val storageBmp = if (settings.indicatorStyle == IndicatorStyle.SEGMENTED) {
                TelemetryChartRenderer.renderSegmentedCapsuleMeter(
                    context = context,
                    progress = s.storage.usagePercent / 100f,
                    accentColorInt = storagePrimary.toArgb(),
                    trackColorInt = trackArgb,
                    secondaryColorInt = storageSecondary?.toArgb(),
                    widthDp = 76f,
                    heightDp = 8f,
                    segmentCount = 8
                )
            } else {
                TelemetryChartRenderer.renderGradientBar(
                    context = context,
                    progress = s.storage.usagePercent / 100f,
                    startColorInt = storagePrimary.toArgb(),
                    endColorInt = (storageSecondary ?: storagePrimary).toArgb(),
                    trackColorInt = trackArgb,
                    widthDp = 76f,
                    heightDp = 8f
                )
            }
            Box(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .defaultWeight()
                    .cornerRadius(tileCorner)
                    .background(
                        ColorProvider(
                            if (storageCritical) PulseSemanticColors.statusCritical.copy(alpha = 0.45f) else tileBg
                        )
                    )
                    .padding(if (storageCritical) 1.dp else 0.dp)
            ) {
                Column(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .cornerRadius(tileCorner)
                        .background(ColorProvider(tileBg))
                        .padding(7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(modifier = GlanceModifier.fillMaxWidth().clickable(actionRunCallback<ToggleNetworkUnitAction>())) {
                        Text(
                            text = "DISK",
                            style = TextStyle(color = ColorProvider(palette.textSecondary), fontSize = 9.sp, fontWeight = FontWeight.Bold),
                            modifier = GlanceModifier.defaultWeight(),
                            maxLines = 1
                        )
                        Text(
                            text = TelemetryFormatters.formatPercent(s.storage.usagePercent),
                            style = TextStyle(
                                color = ColorProvider(if (storageCritical) PulseSemanticColors.statusCritical else palette.textPrimary),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1
                        )
                    }
                    Spacer(GlanceModifier.height(4.dp))
                    Image(
                        provider = ImageProvider(storageBmp),
                        contentDescription = "Storage bar",
                        modifier = GlanceModifier.fillMaxWidth().height(8.dp)
                    )
                }
            }
        }

        Spacer(GlanceModifier.width(6.dp))

        Column(
            modifier = GlanceModifier
                .defaultWeight()
                .fillMaxHeight()
        ) {
            val sparkBmp = TelemetryChartRenderer.renderDualStreamSparkline(
                context = context,
                downloadHistory = s.wifi.downloadHistoryMbps,
                uploadHistory = s.wifi.uploadHistoryMbps,
                dividerColorInt = borderArgb,
                widthDp = 76f,
                heightDp = if (isLarge) 38f else 28f
            )
            Column(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .defaultWeight()
                    .cornerRadius(tileCorner)
                    .background(ColorProvider(tileBg))
                    .padding(7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(modifier = GlanceModifier.fillMaxWidth().clickable(actionRunCallback<ToggleNetworkUnitAction>())) {
                    Text(
                        text = "↓${TelemetryFormatters.formatNetworkSpeedCompact(s.wifi.downloadBytesPerSec, settings.networkUnit)}",
                        style = TextStyle(color = ColorProvider(PulseSemanticColors.wifiDownload), fontSize = 9.sp, fontWeight = FontWeight.Bold),
                        modifier = GlanceModifier.defaultWeight(),
                        maxLines = 1
                    )
                    Text(
                        text = "↑${TelemetryFormatters.formatNetworkSpeedCompact(s.wifi.uploadBytesPerSec, settings.networkUnit)}",
                        style = TextStyle(color = ColorProvider(PulseSemanticColors.wifiUpload), fontSize = 9.sp, fontWeight = FontWeight.Bold),
                        maxLines = 1
                    )
                }
                Spacer(GlanceModifier.height(3.dp))
                Image(
                    provider = ImageProvider(sparkBmp),
                    contentDescription = "Wi-Fi sparkline",
                    modifier = GlanceModifier.fillMaxWidth().height(if (isLarge) 34.dp else 26.dp)
                )
            }

            Spacer(GlanceModifier.height(6.dp))

            Row(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .cornerRadius(tileCorner)
                    .background(ColorProvider(tileBg))
                    .padding(horizontal = 7.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val batColor = resolveMetricColors(s.battery.status, settings, palette, s.battery.isCharging).first
                val tempColor = resolveMetricColors(s.temp.status, settings, palette).first
                Text(
                    text = "${s.battery.levelPercent}%",
                    style = TextStyle(color = ColorProvider(batColor), fontSize = 11.sp, fontWeight = FontWeight.Bold),
                    modifier = GlanceModifier.defaultWeight(),
                    maxLines = 1
                )
                Text(
                    text = TelemetryFormatters.formatTemperature(s.temp.celsius, settings.tempUnit),
                    style = TextStyle(color = ColorProvider(tempColor), fontSize = 11.sp, fontWeight = FontWeight.Bold),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun WidgetHeader(
    title: String,
    status: StatusLevel,
    palette: PulseColorPalette,
    customBadge: String? = null
) {
    val badgeColor = PulseSemanticColors.statusColor(status)
    Row(
        modifier = GlanceModifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = TextStyle(
                color = ColorProvider(palette.textSecondary),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            ),
            modifier = GlanceModifier.defaultWeight(),
            maxLines = 1
        )
        Box(
            modifier = GlanceModifier
                .cornerRadius(8.dp)
                .background(ColorProvider(badgeColor.copy(alpha = 0.16f)))
                .clickable(actionRunCallback<RefreshWidgetAction>())
                .padding(horizontal = 6.dp, vertical = 2.dp)
        ) {
            Text(
                text = (customBadge ?: status.label).uppercase(),
                style = TextStyle(
                    color = ColorProvider(badgeColor),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun BentoCell(
    label: String,
    value: String,
    palette: PulseColorPalette,
    modifier: GlanceModifier = GlanceModifier
) {
    Column(modifier = modifier.padding(end = 6.dp)) {
        Text(
            text = label,
            style = TextStyle(color = ColorProvider(palette.textMuted), fontSize = 10.sp),
            maxLines = 1
        )
        Text(
            text = value,
            style = TextStyle(color = ColorProvider(palette.textPrimary), fontSize = 16.sp, fontWeight = FontWeight.Bold),
            maxLines = 1
        )
    }
}

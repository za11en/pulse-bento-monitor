package com.pulsebento.monitor.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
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
import com.pulsebento.monitor.data.model.StatusLevel
import com.pulsebento.monitor.data.model.TelemetrySnapshot
import com.pulsebento.monitor.data.model.ThemeMode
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

object GlanceSizes {
    val SIZE_2X1 = DpSize(WidgetSizeClassifier.WIDTH_2X1_DP.dp, WidgetSizeClassifier.HEIGHT_2X1_DP.dp)
    val SIZE_2X2 = DpSize(WidgetSizeClassifier.WIDTH_2X2_DP.dp, WidgetSizeClassifier.HEIGHT_2X2_DP.dp)
    val SIZE_4X2 = DpSize(WidgetSizeClassifier.WIDTH_4X2_DP.dp, WidgetSizeClassifier.HEIGHT_4X2_DP.dp)
    val SIZE_4X3 = DpSize(WidgetSizeClassifier.WIDTH_4X3_DP.dp, WidgetSizeClassifier.HEIGHT_4X3_DP.dp)

    val SINGLE_METRIC_SET = setOf(SIZE_2X1, SIZE_2X2, SIZE_4X2)
    val BENTO_SET = setOf(SIZE_2X1, SIZE_2X2, SIZE_4X2, SIZE_4X3)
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

class WidgetUpdateWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        updateAllPulseWidgets(applicationContext)
        return Result.success()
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

suspend fun loadWidgetData(context: Context): WidgetDataBundle {
    val app = context.applicationContext as? PulseBentoApp
    val collector = app?.telemetryCollector ?: TelemetryCollector(context.applicationContext)
    val prefs = app?.preferences ?: AppPreferences(context.applicationContext)
    val snapshot = collector.collectCached(maxAgeMs = 2000L)
    val settings = prefs.currentSettings()
    return WidgetDataBundle(snapshot, settings)
}

@Composable
private fun resolveWidgetPalette(context: Context, themeMode: ThemeMode): PulseColorPalette {
    return when (themeMode) {
        ThemeMode.OLED -> OledPalette
        ThemeMode.OBSIDIAN -> ObsidianPalette
        ThemeMode.MATERIAL_YOU -> {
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

    val palette = resolveWidgetPalette(context, data.settings.themeMode)
    val bgColor = palette.surfaceCard.copy(alpha = data.settings.widgetOpacity)
    val cornerDp = data.settings.cornerStyle.radiusDp.dp

    val deepLinkIntent = Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        widgetType.metricType?.let { putExtra(MainActivity.EXTRA_METRIC, it.name) }
    }

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ColorProvider(bgColor))
            .cornerRadius(cornerDp)
            .clickable(actionStartActivity(deepLinkIntent))
            .padding(12.dp)
    ) {
        when (sizeClass) {
            WidgetSizeClass.SMALL_2X1 -> Compact2x1WidgetLayout(widgetType, data, palette)
            WidgetSizeClass.SQUARE_2X2,
            WidgetSizeClass.WIDE_4X2,
            WidgetSizeClass.LARGE_4X3 -> StandardWidgetLayout(context, widgetType, sizeClass, data, palette)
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
        WidgetType.CPU -> Triple("CPU", TelemetryFormatters.formatPercent(s.cpu.usagePercent), PulseSemanticColors.statusColor(s.cpu.status))
        WidgetType.RAM -> Triple("RAM", TelemetryFormatters.formatPercent(s.ram.usagePercent), PulseSemanticColors.statusColor(s.ram.status))
        WidgetType.TEMP -> Triple("TEMP", TelemetryFormatters.formatTemperature(s.temp.celsius, data.settings.tempUnit), PulseSemanticColors.statusColor(s.temp.status))
        WidgetType.WIFI -> Triple("WI-FI", TelemetryFormatters.formatNetworkSpeedCompact(s.wifi.downloadBytesPerSec, data.settings.networkUnit), PulseSemanticColors.wifiDownload)
        WidgetType.STORAGE -> Triple("STORAGE", TelemetryFormatters.formatPercent(s.storage.usagePercent), PulseSemanticColors.statusColor(s.storage.status))
        WidgetType.BATTERY -> Triple("BATTERY", "${s.battery.levelPercent}%", PulseSemanticColors.statusColor(s.battery.status))
        WidgetType.BENTO -> Triple("PULSE", "${s.healthScore} pts", PulseSemanticColors.statusColor(s.overallStatus))
    }

    Row(
        modifier = GlanceModifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalAlignment = Alignment.Start
    ) {
        Column(modifier = GlanceModifier.defaultWeight()) {
            Text(
                text = title,
                style = TextStyle(
                    color = ColorProvider(palette.textSecondary),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium
                ),
                maxLines = 1
            )
            Text(
                text = value,
                style = TextStyle(
                    color = ColorProvider(palette.textPrimary),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1
            )
        }
        Box(
            modifier = GlanceModifier
                .size(22.dp)
                .cornerRadius(11.dp)
                .background(ColorProvider(statusColor.copy(alpha = 0.20f)))
                .clickable(actionRunCallback<RefreshWidgetAction>()),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "↻",
                style = TextStyle(
                    color = ColorProvider(statusColor),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            )
        }
    }
}

@Composable
private fun StandardWidgetLayout(
    context: Context,
    widgetType: WidgetType,
    sizeClass: WidgetSizeClass,
    data: WidgetDataBundle,
    palette: PulseColorPalette
) {
    val s = data.snapshot
    val trackArgb = palette.surfaceTrack.toArgb()
    val surfaceArgb = palette.surfaceCard.toArgb()
    val borderArgb = palette.borderSubtle.toArgb()

    Column(
        modifier = GlanceModifier.fillMaxSize(),
        verticalAlignment = Alignment.Top
    ) {
        when (widgetType) {
            WidgetType.CPU -> {
                val accent = PulseSemanticColors.statusColor(s.cpu.status)
                WidgetHeader("CPU", s.cpu.status, palette)
                Spacer(GlanceModifier.defaultWeight())
                val clockText = if (s.cpu.currentFreqMhz > 0) {
                    "${s.cpu.currentFreqMhz} MHz"
                } else {
                    "${s.cpu.coreCount} cores"
                }
                val bmp = TelemetryChartRenderer.renderRadialArcGauge(
                    context = context,
                    progress = s.cpu.usagePercent / 100f,
                    accentColorInt = accent.toArgb(),
                    trackColorInt = trackArgb,
                    sizeDp = if (sizeClass == WidgetSizeClass.WIDE_4X2) 76f else 68f
                )
                if (sizeClass == WidgetSizeClass.SQUARE_2X2) {
                    Column(
                        modifier = GlanceModifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = GlanceModifier.size(68.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                provider = ImageProvider(bmp),
                                contentDescription = "CPU gauge",
                                modifier = GlanceModifier.size(68.dp)
                            )
                            Text(
                                text = TelemetryFormatters.formatPercent(s.cpu.usagePercent),
                                style = TextStyle(
                                    color = ColorProvider(palette.textPrimary),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                maxLines = 1
                            )
                        }
                        Spacer(GlanceModifier.height(2.dp))
                        Text(
                            text = clockText,
                            style = TextStyle(color = ColorProvider(palette.textMuted), fontSize = 10.sp),
                            maxLines = 1
                        )
                    }
                } else {
                    Row(
                        modifier = GlanceModifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = GlanceModifier.size(72.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                provider = ImageProvider(bmp),
                                contentDescription = "CPU gauge",
                                modifier = GlanceModifier.size(72.dp)
                            )
                            Text(
                                text = TelemetryFormatters.formatPercent(s.cpu.usagePercent),
                                style = TextStyle(
                                    color = ColorProvider(palette.textPrimary),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                maxLines = 1
                            )
                        }
                        Spacer(GlanceModifier.width(12.dp))
                        Column {
                            Text(
                                text = "${s.cpu.coreCount} Active Cores",
                                style = TextStyle(
                                    color = ColorProvider(palette.textPrimary),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                maxLines = 1
                            )
                            Text(
                                text = clockText,
                                style = TextStyle(color = ColorProvider(palette.textMuted), fontSize = 11.sp),
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            WidgetType.RAM -> {
                val accent = PulseSemanticColors.statusColor(s.ram.status)
                WidgetHeader("RAM", s.ram.status, palette)
                Spacer(GlanceModifier.height(6.dp))
                Text(
                    text = TelemetryFormatters.formatPercent(s.ram.usagePercent),
                    style = TextStyle(color = ColorProvider(palette.textPrimary), fontSize = 24.sp, fontWeight = FontWeight.Bold),
                    maxLines = 1
                )
                Spacer(GlanceModifier.defaultWeight())
                val bmp = TelemetryChartRenderer.renderSegmentedCapsuleMeter(
                    context = context,
                    progress = s.ram.usagePercent / 100f,
                    accentColorInt = accent.toArgb(),
                    trackColorInt = trackArgb,
                    widthDp = if (sizeClass == WidgetSizeClass.WIDE_4X2) 220f else 110f
                )
                Image(
                    provider = ImageProvider(bmp),
                    contentDescription = "RAM meter",
                    modifier = GlanceModifier.fillMaxWidth().height(12.dp)
                )
                Spacer(GlanceModifier.height(6.dp))
                Text(
                    text = "${TelemetryFormatters.formatBytes(s.ram.usedBytes)} / ${TelemetryFormatters.formatBytes(s.ram.totalBytes)}",
                    style = TextStyle(color = ColorProvider(palette.textMuted), fontSize = 11.sp),
                    maxLines = 1
                )
            }

            WidgetType.TEMP -> {
                WidgetHeader("TEMP", s.temp.status, palette)
                Spacer(GlanceModifier.height(6.dp))
                Text(
                    text = TelemetryFormatters.formatTemperature(s.temp.celsius, data.settings.tempUnit),
                    style = TextStyle(color = ColorProvider(palette.textPrimary), fontSize = 24.sp, fontWeight = FontWeight.Bold),
                    maxLines = 1
                )
                Spacer(GlanceModifier.defaultWeight())
                val bmp = TelemetryChartRenderer.renderThermalSpectrumBar(
                    context = context,
                    celsius = s.temp.celsius,
                    surfaceColorInt = surfaceArgb,
                    widthDp = if (sizeClass == WidgetSizeClass.WIDE_4X2) 220f else 110f
                )
                Image(
                    provider = ImageProvider(bmp),
                    contentDescription = "Thermal spectrum",
                    modifier = GlanceModifier.fillMaxWidth().height(16.dp)
                )
                Spacer(GlanceModifier.height(6.dp))
                Text(
                    text = s.temp.sourceLabel,
                    style = TextStyle(color = ColorProvider(palette.textMuted), fontSize = 11.sp),
                    maxLines = 1
                )
            }

            WidgetType.WIFI -> {
                WidgetHeader("WI-FI", s.wifi.status, palette, customBadge = if (s.wifi.isConnected) "ON" else "OFF")
                Spacer(GlanceModifier.height(4.dp))
                val bmp = TelemetryChartRenderer.renderDualStreamSparkline(
                    context = context,
                    downloadHistory = s.wifi.downloadHistoryMbps,
                    uploadHistory = s.wifi.uploadHistoryMbps,
                    dividerColorInt = borderArgb,
                    widthDp = if (sizeClass == WidgetSizeClass.WIDE_4X2) 220f else 110f,
                    heightDp = 46f
                )
                Image(
                    provider = ImageProvider(bmp),
                    contentDescription = "Wi-Fi sparkline",
                    modifier = GlanceModifier.fillMaxWidth().height(46.dp)
                )
                Spacer(GlanceModifier.defaultWeight())
                val downLabel = if (sizeClass == WidgetSizeClass.SQUARE_2X2) {
                    "↓${TelemetryFormatters.formatNetworkSpeedCompact(s.wifi.downloadBytesPerSec, data.settings.networkUnit)}"
                } else {
                    "↓ ${TelemetryFormatters.formatNetworkSpeed(s.wifi.downloadBytesPerSec, data.settings.networkUnit)}"
                }
                val upLabel = if (sizeClass == WidgetSizeClass.SQUARE_2X2) {
                    "↑${TelemetryFormatters.formatNetworkSpeedCompact(s.wifi.uploadBytesPerSec, data.settings.networkUnit)}"
                } else {
                    "↑ ${TelemetryFormatters.formatNetworkSpeed(s.wifi.uploadBytesPerSec, data.settings.networkUnit)}"
                }
                Row(modifier = GlanceModifier.fillMaxWidth()) {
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
                val accent = PulseSemanticColors.statusColor(s.storage.status)
                WidgetHeader("STORAGE", s.storage.status, palette)
                Spacer(GlanceModifier.height(6.dp))
                Text(
                    text = TelemetryFormatters.formatPercent(s.storage.usagePercent),
                    style = TextStyle(color = ColorProvider(palette.textPrimary), fontSize = 24.sp, fontWeight = FontWeight.Bold),
                    maxLines = 1
                )
                Spacer(GlanceModifier.defaultWeight())
                val bmp = TelemetryChartRenderer.renderSegmentedCapsuleMeter(
                    context = context,
                    progress = s.storage.usagePercent / 100f,
                    accentColorInt = accent.toArgb(),
                    trackColorInt = trackArgb,
                    widthDp = if (sizeClass == WidgetSizeClass.WIDE_4X2) 220f else 110f
                )
                Image(
                    provider = ImageProvider(bmp),
                    contentDescription = "Storage meter",
                    modifier = GlanceModifier.fillMaxWidth().height(12.dp)
                )
                Spacer(GlanceModifier.height(6.dp))
                Text(
                    text = "${TelemetryFormatters.formatBytes(s.storage.freeBytes)} free",
                    style = TextStyle(color = ColorProvider(palette.textMuted), fontSize = 11.sp),
                    maxLines = 1
                )
            }

            WidgetType.BATTERY -> {
                val accent = if (s.battery.isCharging) {
                    PulseSemanticColors.batteryCharging
                } else {
                    PulseSemanticColors.statusColor(s.battery.status)
                }
                WidgetHeader("BATTERY", s.battery.status, palette)
                Spacer(GlanceModifier.defaultWeight())
                val bmp = TelemetryChartRenderer.renderRadialArcGauge(
                    context = context,
                    progress = s.battery.levelPercent / 100f,
                    accentColorInt = accent.toArgb(),
                    trackColorInt = trackArgb,
                    sizeDp = if (sizeClass == WidgetSizeClass.WIDE_4X2) 76f else 68f
                )
                if (sizeClass == WidgetSizeClass.SQUARE_2X2) {
                    Column(
                        modifier = GlanceModifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = GlanceModifier.size(68.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                provider = ImageProvider(bmp),
                                contentDescription = "Battery gauge",
                                modifier = GlanceModifier.size(68.dp)
                            )
                            Text(
                                text = "${s.battery.levelPercent}%",
                                style = TextStyle(
                                    color = ColorProvider(palette.textPrimary),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                maxLines = 1
                            )
                        }
                        Spacer(GlanceModifier.height(2.dp))
                        Text(
                            text = s.battery.chargeType,
                            style = TextStyle(color = ColorProvider(palette.textMuted), fontSize = 10.sp),
                            maxLines = 1
                        )
                    }
                } else {
                    Row(
                        modifier = GlanceModifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = GlanceModifier.size(72.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                provider = ImageProvider(bmp),
                                contentDescription = "Battery gauge",
                                modifier = GlanceModifier.size(72.dp)
                            )
                            Text(
                                text = "${s.battery.levelPercent}%",
                                style = TextStyle(
                                    color = ColorProvider(palette.textPrimary),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                maxLines = 1
                            )
                        }
                        Spacer(GlanceModifier.width(12.dp))
                        Column {
                            Text(
                                text = s.battery.chargeType,
                                style = TextStyle(
                                    color = ColorProvider(palette.textPrimary),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                maxLines = 1
                            )
                            Text(
                                text = if (s.battery.wattageWatts > 0f) {
                                    String.format("%.1f W · %s", s.battery.wattageWatts, s.battery.healthLabel)
                                } else {
                                    s.battery.healthLabel
                                },
                                style = TextStyle(color = ColorProvider(palette.textMuted), fontSize = 11.sp),
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            WidgetType.BENTO -> {
                if (sizeClass == WidgetSizeClass.SQUARE_2X2) {
                    WidgetHeader("PULSE", s.overallStatus, palette, customBadge = "${s.healthScore}")
                    Spacer(GlanceModifier.height(8.dp))
                    Row(modifier = GlanceModifier.fillMaxWidth()) {
                        BentoCell("CPU", TelemetryFormatters.formatPercent(s.cpu.usagePercent), palette, GlanceModifier.defaultWeight())
                        BentoCell("RAM", TelemetryFormatters.formatPercent(s.ram.usagePercent), palette, GlanceModifier.defaultWeight())
                    }
                    Spacer(GlanceModifier.height(6.dp))
                    Row(modifier = GlanceModifier.fillMaxWidth()) {
                        BentoCell("TEMP", TelemetryFormatters.formatTemperature(s.temp.celsius, data.settings.tempUnit), palette, GlanceModifier.defaultWeight())
                        BentoCell("BAT", "${s.battery.levelPercent}%", palette, GlanceModifier.defaultWeight())
                    }
                } else {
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

@Composable
private fun BentoThreeColumnLayout(
    context: Context,
    data: WidgetDataBundle,
    palette: PulseColorPalette,
    isLarge: Boolean
) {
    val s = data.snapshot
    val trackArgb = palette.surfaceTrack.toArgb()
    val borderArgb = palette.borderSubtle.toArgb()
    val tileBg = palette.surfaceCardElevated
    val tileCorner = 14.dp

    Row(
        modifier = GlanceModifier.fillMaxSize(),
        horizontalAlignment = Alignment.Start
    ) {
        // Left Column: Tall CPU tile with 240° radial arc + clock speed
        val cpuAccent = PulseSemanticColors.statusColor(s.cpu.status)
        val cpuArcBmp = TelemetryChartRenderer.renderRadialArcGauge(
            context = context,
            progress = s.cpu.usagePercent / 100f,
            accentColorInt = cpuAccent.toArgb(),
            trackColorInt = trackArgb,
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

        // Middle Column: Stacked RAM + Storage with mini segmented bars (coral border if critical)
        Column(
            modifier = GlanceModifier
                .defaultWeight()
                .fillMaxHeight()
        ) {
            val ramAccent = PulseSemanticColors.statusColor(s.ram.status)
            val ramBmp = TelemetryChartRenderer.renderSegmentedCapsuleMeter(
                context = context,
                progress = s.ram.usagePercent / 100f,
                accentColorInt = ramAccent.toArgb(),
                trackColorInt = trackArgb,
                widthDp = 76f,
                heightDp = 8f,
                segmentCount = 8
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
                Row(modifier = GlanceModifier.fillMaxWidth()) {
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

            val storageAccent = PulseSemanticColors.statusColor(s.storage.status)
            val storageCritical = s.storage.status == StatusLevel.CRITICAL
            val storageBmp = TelemetryChartRenderer.renderSegmentedCapsuleMeter(
                context = context,
                progress = s.storage.usagePercent / 100f,
                accentColorInt = storageAccent.toArgb(),
                trackColorInt = trackArgb,
                widthDp = 76f,
                heightDp = 8f,
                segmentCount = 8
            )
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
                    Row(modifier = GlanceModifier.fillMaxWidth()) {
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

        // Right Column: Stacked Wi-Fi dual sparkline + Battery/Temp split pill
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
                Row(modifier = GlanceModifier.fillMaxWidth()) {
                    Text(
                        text = "↓${TelemetryFormatters.formatNetworkSpeedCompact(s.wifi.downloadBytesPerSec, data.settings.networkUnit)}",
                        style = TextStyle(color = ColorProvider(PulseSemanticColors.wifiDownload), fontSize = 9.sp, fontWeight = FontWeight.Bold),
                        modifier = GlanceModifier.defaultWeight(),
                        maxLines = 1
                    )
                    Text(
                        text = "↑${TelemetryFormatters.formatNetworkSpeedCompact(s.wifi.uploadBytesPerSec, data.settings.networkUnit)}",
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
                val batColor = if (s.battery.isCharging) {
                    PulseSemanticColors.batteryCharging
                } else {
                    PulseSemanticColors.statusColor(s.battery.status)
                }
                Text(
                    text = "${s.battery.levelPercent}%",
                    style = TextStyle(color = ColorProvider(batColor), fontSize = 11.sp, fontWeight = FontWeight.Bold),
                    modifier = GlanceModifier.defaultWeight(),
                    maxLines = 1
                )
                Text(
                    text = TelemetryFormatters.formatTemperature(s.temp.celsius, data.settings.tempUnit),
                    style = TextStyle(color = ColorProvider(PulseSemanticColors.statusColor(s.temp.status)), fontSize = 11.sp, fontWeight = FontWeight.Bold),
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

package com.pulsebento.monitor.ui.screens

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddToHomeScreen
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pulsebento.monitor.data.model.AccentPreset
import com.pulsebento.monitor.data.model.CombinedPreset
import com.pulsebento.monitor.data.model.CornerStyle
import com.pulsebento.monitor.data.model.IndicatorStyle
import com.pulsebento.monitor.data.model.LayoutOrientation
import com.pulsebento.monitor.data.model.SparklineScaleMode
import com.pulsebento.monitor.data.model.StatusLevel
import com.pulsebento.monitor.data.model.TelemetrySnapshot
import com.pulsebento.monitor.data.model.ThemeMode
import com.pulsebento.monitor.data.model.WallpaperBackdrop
import com.pulsebento.monitor.data.model.WidgetBackgroundStyle
import com.pulsebento.monitor.data.model.WidgetColorMode
import com.pulsebento.monitor.data.model.WidgetStylePreset
import com.pulsebento.monitor.data.model.WidgetSizeClass
import com.pulsebento.monitor.data.model.WidgetType
import com.pulsebento.monitor.data.preferences.UserSettings
import com.pulsebento.monitor.data.telemetry.TelemetryFormatters
import com.pulsebento.monitor.ui.components.BentoCard
import com.pulsebento.monitor.ui.components.DualStreamSparkline
import com.pulsebento.monitor.ui.components.GradientCapsuleBar
import com.pulsebento.monitor.ui.components.HalfCircleGauge
import com.pulsebento.monitor.ui.components.RadialArcGauge
import com.pulsebento.monitor.ui.components.SegmentedCapsuleMeter
import com.pulsebento.monitor.ui.components.StatusBadge
import com.pulsebento.monitor.ui.components.ThermalSpectrumBar
import com.pulsebento.monitor.ui.theme.ObsidianPalette
import com.pulsebento.monitor.ui.theme.OledPalette
import com.pulsebento.monitor.ui.theme.PulseSemanticColors
import com.pulsebento.monitor.ui.theme.PulseTheme
import com.pulsebento.monitor.ui.theme.PulseTypography
import com.pulsebento.monitor.widget.BatteryWidgetReceiver
import com.pulsebento.monitor.widget.BentoDashboardWidgetReceiver
import com.pulsebento.monitor.widget.CpuWidgetReceiver
import com.pulsebento.monitor.widget.RamWidgetReceiver
import com.pulsebento.monitor.widget.StorageWidgetReceiver
import com.pulsebento.monitor.widget.TempWidgetReceiver
import com.pulsebento.monitor.widget.WifiWidgetReceiver

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun WidgetsStudioScreen(
    snapshot: TelemetrySnapshot,
    settings: UserSettings,
    initialWidgetType: WidgetType,
    onApplyStylePreset: (WidgetStylePreset) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onOpacityChange: (Float) -> Unit,
    onCornerStyleChange: (CornerStyle) -> Unit,
    onBackgroundStyleChange: (WidgetBackgroundStyle) -> Unit,
    onBorderWidthChange: (Float) -> Unit,
    onSparklineScaleModeChange: (SparklineScaleMode) -> Unit,
    onIndicatorStyleChange: (IndicatorStyle) -> Unit,
    onColorModeChange: (WidgetColorMode) -> Unit,
    onAccentPresetChange: (AccentPreset) -> Unit,
    onCombinedPresetChange: (CombinedPreset) -> Unit,
    onLayoutOrientationChange: (LayoutOrientation) -> Unit,
    onToggleExtraFlag: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = PulseTheme.colors
    val context = LocalContext.current

    var selectedWidget by remember(initialWidgetType) { mutableStateOf(initialWidgetType) }
    var selectedSize by remember { mutableStateOf(WidgetSizeClass.SQUARE_2X2) }
    var backdrop by remember { mutableStateOf(WallpaperBackdrop.DARK_ABSTRACT) }
    var sliderOpacity by remember(settings.widgetOpacity) { mutableFloatStateOf(settings.widgetOpacity) }

    val studioSizes = listOf(
        WidgetSizeClass.TALL_1X2,
        WidgetSizeClass.STRIP_1X5,
        WidgetSizeClass.COMPACT_2X1,
        WidgetSizeClass.SQUARE_2X2,
        WidgetSizeClass.WIDE_4X1,
        WidgetSizeClass.WIDE_4X2
    )

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Widget Studio",
                    style = PulseTypography.ScreenTitle,
                    color = palette.textPrimary
                )
                Text(
                    text = "Customize indicators, colors, layout, and pin Glance widgets",
                    style = PulseTypography.Subtitle,
                    color = palette.textSecondary
                )
            }
        }

        // Widget Type FilterChip Row
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WidgetType.entries.forEach { type ->
                    val selected = selectedWidget == type
                    FilterChip(
                        selected = selected,
                        onClick = { selectedWidget = type },
                        label = { Text(type.label, style = PulseTypography.Subtitle) },
                        leadingIcon = if (selected) {
                            { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        } else null,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = palette.accentContainer,
                            selectedLabelColor = palette.accentPrimary,
                            selectedLeadingIconColor = palette.accentPrimary
                        )
                    )
                }
            }
        }

        // 1-Tap Style Presets
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(text = "1-TAP STYLE PRESETS", style = PulseTypography.CardTitle, color = palette.textSecondary)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WidgetStylePreset.entries.forEach { preset ->
                        FilterChip(
                            selected = false,
                            onClick = { onApplyStylePreset(preset) },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = palette.accentPrimary
                                )
                            },
                            label = { Text(preset.label, style = PulseTypography.MicroBadge) }
                        )
                    }
                }
            }
        }

        // Live Preview Stage
        item {
            val stageBrush = when (backdrop) {
                WallpaperBackdrop.DARK_ABSTRACT -> Brush.linearGradient(
                    listOf(Color(0xFF0F172A), Color(0xFF1E1B4B), Color(0xFF090D16))
                )
                WallpaperBackdrop.LIGHT_PASTEL -> Brush.linearGradient(
                    listOf(Color(0xFFE0E7FF), Color(0xFFFCE7F3), Color(0xFFD1FAE5))
                )
                WallpaperBackdrop.SOLID -> Brush.linearGradient(
                    listOf(Color(0xFF181C24), Color(0xFF181C24))
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "LIVE PREVIEW", style = PulseTypography.CardTitle, color = palette.textSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        WallpaperBackdrop.entries.forEach { bg ->
                            FilterChip(
                                selected = backdrop == bg,
                                onClick = { backdrop = bg },
                                label = { Text(bg.label, style = PulseTypography.MicroBadge) }
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (selectedSize == WidgetSizeClass.STRIP_1X5) 260.dp else 210.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(stageBrush)
                        .border(1.dp, palette.borderSubtle, RoundedCornerShape(24.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    WidgetPreviewCard(
                        widgetType = selectedWidget,
                        sizeClass = selectedSize,
                        snapshot = snapshot,
                        settings = settings,
                        previewOpacity = sliderOpacity
                    )
                }
            }
        }

        // Sticky Quick-Pin Bar
        stickyHeader {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = palette.surfaceCardElevated,
                border = BorderStroke(1.dp, palette.borderSubtle)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${selectedWidget.label} · ${selectedSize.label}",
                            style = PulseTypography.CardTitle,
                            color = palette.textPrimary,
                            maxLines = 1
                        )
                        Text(
                            text = "${settings.indicatorStyle.label} · ${settings.backgroundStyle.label}",
                            style = PulseTypography.MicroBadge,
                            color = palette.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { pinWidgetToHomeScreen(context, selectedWidget) },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accentPrimary,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(Icons.Rounded.AddToHomeScreen, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Pin ${selectedWidget.label}", style = PulseTypography.MicroBadge)
                    }
                }
            }
        }

        // Size Class Row (1x2, 1x5, 2x1, 2x2, 4x1, 4x2)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(text = "SIZE CLASS", style = PulseTypography.CardTitle, color = palette.textSecondary)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    studioSizes.forEach { sizeClass ->
                        FilterChip(
                            selected = selectedSize == sizeClass,
                            onClick = { selectedSize = sizeClass },
                            label = { Text(sizeClass.label, style = PulseTypography.CardTitle) }
                        )
                    }
                }
            }
        }

        // Indicator Style & Color/Gradient Modes
        item {
            BentoCard(modifier = Modifier.fillMaxWidth()) {
                Text(text = "INDICATOR & COLOR", style = PulseTypography.CardTitle, color = palette.textSecondary)
                Spacer(modifier = Modifier.height(10.dp))

                Text(text = "Indicator Style", style = PulseTypography.Subtitle, color = palette.textPrimary)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IndicatorStyle.entries.forEach { style ->
                        FilterChip(
                            selected = settings.indicatorStyle == style,
                            onClick = { onIndicatorStyleChange(style) },
                            label = { Text(style.label, style = PulseTypography.MicroBadge) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(text = "Color Mode", style = PulseTypography.Subtitle, color = palette.textPrimary)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WidgetColorMode.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.widgetColorMode == mode,
                            onClick = { onColorModeChange(mode) },
                            label = { Text(mode.label, style = PulseTypography.MicroBadge) }
                        )
                    }
                }

                if (settings.widgetColorMode == WidgetColorMode.SMOOTH_GRADIENT ||
                    settings.widgetColorMode == WidgetColorMode.CUSTOM_ACCENT
                ) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(text = "Accent Preset", style = PulseTypography.Subtitle, color = palette.textPrimary)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AccentPreset.entries.forEach { preset ->
                            val isSelected = settings.accentPreset == preset
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(Brush.linearGradient(listOf(Color(preset.startHex), Color(preset.endHex))))
                                    .border(
                                        width = if (isSelected) 2.5.dp else 1.dp,
                                        color = if (isSelected) Color.White else palette.borderSubtle,
                                        shape = CircleShape
                                    )
                                    .clickable { onAccentPresetChange(preset) }
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(text = "Wi-Fi Sparkline Scale", style = PulseTypography.Subtitle, color = palette.textPrimary)
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SparklineScaleMode.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.sparklineScaleMode == mode,
                            onClick = { onSparklineScaleModeChange(mode) },
                            label = { Text(mode.label, style = PulseTypography.MicroBadge) }
                        )
                    }
                }
            }
        }

        // Combined Sensor Presets & Orientation (Bento)
        if (selectedWidget == WidgetType.BENTO) {
            item {
                BentoCard(modifier = Modifier.fillMaxWidth()) {
                    Text(text = "COMBINED LAYOUT", style = PulseTypography.CardTitle, color = palette.textSecondary)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CombinedPreset.entries.forEach { preset ->
                            FilterChip(
                                selected = settings.combinedPreset == preset,
                                onClick = { onCombinedPresetChange(preset) },
                                label = { Text(preset.label, style = PulseTypography.MicroBadge) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(text = "Orientation", style = PulseTypography.Subtitle, color = palette.textPrimary)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        LayoutOrientation.entries.forEach { orientation ->
                            FilterChip(
                                selected = settings.layoutOrientation == orientation,
                                onClick = { onLayoutOrientationChange(orientation) },
                                label = { Text(orientation.label, style = PulseTypography.MicroBadge) }
                            )
                        }
                    }
                }
            }
        }

        // Surface Styling (Theme, Opacity, Corner)
        item {
            BentoCard(modifier = Modifier.fillMaxWidth()) {
                Text(text = "SURFACE STYLING", style = PulseTypography.CardTitle, color = palette.textSecondary)
                Spacer(modifier = Modifier.height(10.dp))

                Text(text = "Theme Palette", style = PulseTypography.Subtitle, color = palette.textPrimary)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.themeMode == mode,
                            onClick = { onThemeModeChange(mode) },
                            label = { Text(mode.label, style = PulseTypography.MicroBadge) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(text = "Surface Opacity", style = PulseTypography.Subtitle, color = palette.textPrimary)
                    Text(
                        text = "${(sliderOpacity * 100).toInt()}%",
                        style = PulseTypography.CardTitle,
                        color = palette.accentPrimary
                    )
                }
                Slider(
                    value = sliderOpacity,
                    onValueChange = { sliderOpacity = it },
                    onValueChangeFinished = { onOpacityChange(sliderOpacity) },
                    valueRange = 0.50f..1.0f,
                    colors = SliderDefaults.colors(
                        thumbColor = palette.accentPrimary,
                        activeTrackColor = palette.accentPrimary
                    )
                )

                Spacer(modifier = Modifier.height(6.dp))
                Text(text = "Corner Geometry", style = PulseTypography.Subtitle, color = palette.textPrimary)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CornerStyle.entries.forEach { style ->
                        FilterChip(
                            selected = settings.cornerStyle == style,
                            onClick = { onCornerStyleChange(style) },
                            label = { Text("${style.label} (${style.radiusDp}dp)", style = PulseTypography.MicroBadge) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(text = "Background Style", style = PulseTypography.Subtitle, color = palette.textPrimary)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WidgetBackgroundStyle.entries.forEach { bg ->
                        FilterChip(
                            selected = settings.backgroundStyle == bg,
                            onClick = { onBackgroundStyleChange(bg) },
                            label = { Text(bg.label, style = PulseTypography.MicroBadge) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(text = "Border Width", style = PulseTypography.Subtitle, color = palette.textPrimary)
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0f to "None", 1f to "1dp", 2f to "2dp").forEach { (bw, lbl) ->
                        FilterChip(
                            selected = settings.borderWidthDp == bw,
                            onClick = { onBorderWidthChange(bw) },
                            label = { Text(lbl, style = PulseTypography.MicroBadge) }
                        )
                    }
                }
            }
        }

        // Extra Data Toggles
        item {
            BentoCard(modifier = Modifier.fillMaxWidth()) {
                Text(text = "EXTRA DATA READOUTS", style = PulseTypography.CardTitle, color = palette.textSecondary)
                Spacer(modifier = Modifier.height(8.dp))
                ToggleRow("CPU Clock Frequency", settings.showCpuFreq) { onToggleExtraFlag("cpu_freq", it) }
                ToggleRow("CPU Core Count", settings.showCpuCores) { onToggleExtraFlag("cpu_cores", it) }
                ToggleRow("RAM Used / Total GB", settings.showRamGb) { onToggleExtraFlag("ram_gb", it) }
                ToggleRow("Wi-Fi Network SSID", settings.showWifiSsid) { onToggleExtraFlag("wifi_ssid", it) }
                ToggleRow("Wi-Fi Link Speed", settings.showWifiLinkSpeed) { onToggleExtraFlag("wifi_link", it) }
                ToggleRow("Battery Wattage", settings.showBatteryWattage) { onToggleExtraFlag("bat_watt", it) }
                ToggleRow("Storage Free GB", settings.showStorageGb) { onToggleExtraFlag("storage_gb", it) }
            }
        }

        // Pin Widget CTA
        item {
            Button(
                onClick = { pinWidgetToHomeScreen(context, selectedWidget) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.accentPrimary,
                    contentColor = Color.White
                )
            ) {
                Icon(Icons.Rounded.AddToHomeScreen, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Pin ${selectedWidget.label} Widget to Home Screen",
                    style = PulseTypography.CardTitle
                )
            }
        }
    }
}

@Composable
private fun ToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val palette = PulseTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, style = PulseTypography.Subtitle, color = palette.textPrimary)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = palette.bgCanvas,
                checkedTrackColor = palette.accentPrimary
            )
        )
    }
}

@Composable
private fun WidgetPreviewCard(
    widgetType: WidgetType,
    sizeClass: WidgetSizeClass,
    snapshot: TelemetrySnapshot,
    settings: UserSettings,
    previewOpacity: Float
) {
    val activePalette = when (settings.themeMode) {
        ThemeMode.OLED -> OledPalette
        ThemeMode.OBSIDIAN -> ObsidianPalette
        ThemeMode.MATERIAL_YOU -> PulseTheme.colors
    }
    val cardColor = when (settings.backgroundStyle) {
        WidgetBackgroundStyle.SOLID -> activePalette.surfaceCard.copy(alpha = previewOpacity)
        WidgetBackgroundStyle.TRANSLUCENT_GLASS -> activePalette.surfaceCard.copy(alpha = (previewOpacity * 0.55f).coerceIn(0.25f, 0.72f))
        WidgetBackgroundStyle.TRANSPARENT -> Color.Transparent
    }
    val previewBorderColor = if (settings.borderWidthDp > 0f && settings.widgetColorMode == WidgetColorMode.CUSTOM_ACCENT) {
        Color(settings.accentPreset.startHex).copy(alpha = 0.70f)
    } else {
        activePalette.borderSubtle
    }
    val previewBorderWidth = if (settings.borderWidthDp > 0f) settings.borderWidthDp.dp else 1.dp
    val shape = RoundedCornerShape(settings.cornerStyle.radiusDp.dp)

    val previewWidth = when (sizeClass) {
        WidgetSizeClass.TALL_1X2 -> 86.dp
        WidgetSizeClass.STRIP_1X5 -> 84.dp
        WidgetSizeClass.COMPACT_2X1 -> 156.dp
        WidgetSizeClass.SQUARE_2X2 -> 164.dp
        WidgetSizeClass.WIDE_4X1 -> 300.dp
        WidgetSizeClass.WIDE_4X2 -> 300.dp
        WidgetSizeClass.LARGE_4X3 -> 300.dp
    }
    val previewHeight = when (sizeClass) {
        WidgetSizeClass.TALL_1X2 -> 150.dp
        WidgetSizeClass.STRIP_1X5 -> 236.dp
        WidgetSizeClass.COMPACT_2X1 -> 74.dp
        WidgetSizeClass.SQUARE_2X2 -> 164.dp
        WidgetSizeClass.WIDE_4X1 -> 72.dp
        WidgetSizeClass.WIDE_4X2 -> 154.dp
        WidgetSizeClass.LARGE_4X3 -> 185.dp
    }

    Surface(
        modifier = Modifier.size(width = previewWidth, height = previewHeight),
        shape = shape,
        color = cardColor,
        border = BorderStroke(previewBorderWidth, previewBorderColor)
    ) {
        when (sizeClass) {
            WidgetSizeClass.COMPACT_2X1 -> Compact2x1Preview(widgetType, snapshot, settings, activePalette.textPrimary, activePalette.textSecondary)
            WidgetSizeClass.TALL_1X2 -> Tall1x2Preview(widgetType, snapshot, settings, activePalette.textPrimary, activePalette.textSecondary)
            WidgetSizeClass.STRIP_1X5 -> Strip1x5Preview(snapshot, settings, activePalette.textMuted)
            WidgetSizeClass.WIDE_4X1 -> Wide4x1Preview(snapshot, settings, activePalette.textMuted)
            else -> StandardPreview(widgetType, sizeClass, snapshot, settings, activePalette.textPrimary, activePalette.textSecondary)
        }
    }
}

private fun previewMetricColors(
    status: StatusLevel,
    settings: UserSettings,
    primaryFallback: Color,
    isCharging: Boolean = false
): Pair<Color, Color?> {
    return when (settings.widgetColorMode) {
        WidgetColorMode.SEMANTIC -> (if (isCharging) PulseSemanticColors.batteryCharging else PulseSemanticColors.statusColor(status)) to null
        WidgetColorMode.SMOOTH_GRADIENT -> Color(settings.accentPreset.startHex) to Color(settings.accentPreset.endHex)
        WidgetColorMode.CUSTOM_ACCENT -> Color(settings.accentPreset.startHex) to null
        WidgetColorMode.MATERIAL_YOU -> primaryFallback to null
    }
}

@Composable
private fun Compact2x1Preview(
    widgetType: WidgetType,
    snapshot: TelemetrySnapshot,
    settings: UserSettings,
    textPrimary: Color,
    textSecondary: Color
) {
    val accentFallback = PulseTheme.colors.accentPrimary
    val (label, value, accent) = when (widgetType) {
        WidgetType.CPU -> Triple("CPU", TelemetryFormatters.formatPercent(snapshot.cpu.usagePercent), previewMetricColors(snapshot.cpu.status, settings, accentFallback).first)
        WidgetType.RAM -> Triple("RAM", TelemetryFormatters.formatPercent(snapshot.ram.usagePercent), previewMetricColors(snapshot.ram.status, settings, accentFallback).first)
        WidgetType.TEMP -> Triple("TEMP", TelemetryFormatters.formatTemperature(snapshot.temp.celsius, settings.tempUnit), previewMetricColors(snapshot.temp.status, settings, accentFallback).first)
        WidgetType.WIFI -> Triple("WI-FI", TelemetryFormatters.formatNetworkSpeedCompact(snapshot.wifi.downloadBytesPerSec, settings.networkUnit), PulseSemanticColors.wifiDownload)
        WidgetType.STORAGE -> Triple("STORAGE", TelemetryFormatters.formatPercent(snapshot.storage.usagePercent), previewMetricColors(snapshot.storage.status, settings, accentFallback).first)
        WidgetType.BATTERY -> Triple("BATTERY", "${snapshot.battery.levelPercent}%", previewMetricColors(snapshot.battery.status, settings, accentFallback, snapshot.battery.isCharging).first)
        WidgetType.BENTO -> Triple("PULSE", "${snapshot.healthScore} pts", previewMetricColors(snapshot.overallStatus, settings, accentFallback).first)
    }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(text = label, style = PulseTypography.MicroBadge, color = textSecondary, maxLines = 1)
            Text(text = value, style = PulseTypography.MetricCompact, color = textPrimary, maxLines = 1)
        }
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.2f)),
            contentAlignment = Alignment.Center
        ) {
            Text("↻", style = PulseTypography.MicroBadge, color = accent)
        }
    }
}

@Composable
private fun Tall1x2Preview(
    widgetType: WidgetType,
    snapshot: TelemetrySnapshot,
    settings: UserSettings,
    textPrimary: Color,
    textSecondary: Color
) {
    val accentFallback = PulseTheme.colors.accentPrimary
    val (label, value, accent) = when (widgetType) {
        WidgetType.CPU -> Triple("CPU", TelemetryFormatters.formatPercent(snapshot.cpu.usagePercent), previewMetricColors(snapshot.cpu.status, settings, accentFallback).first)
        WidgetType.RAM -> Triple("RAM", TelemetryFormatters.formatPercent(snapshot.ram.usagePercent), previewMetricColors(snapshot.ram.status, settings, accentFallback).first)
        WidgetType.TEMP -> Triple("TEMP", TelemetryFormatters.formatTemperature(snapshot.temp.celsius, settings.tempUnit), previewMetricColors(snapshot.temp.status, settings, accentFallback).first)
        WidgetType.WIFI -> Triple("WI-FI", TelemetryFormatters.formatNetworkSpeedCompact(snapshot.wifi.downloadBytesPerSec, settings.networkUnit), PulseSemanticColors.wifiDownload)
        WidgetType.STORAGE -> Triple("DISK", TelemetryFormatters.formatPercent(snapshot.storage.usagePercent), previewMetricColors(snapshot.storage.status, settings, accentFallback).first)
        WidgetType.BATTERY -> Triple("BAT", "${snapshot.battery.levelPercent}%", previewMetricColors(snapshot.battery.status, settings, accentFallback, snapshot.battery.isCharging).first)
        WidgetType.BENTO -> Triple("PULSE", "${snapshot.healthScore}", previewMetricColors(snapshot.overallStatus, settings, accentFallback).first)
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = PulseTypography.MicroBadge, color = textSecondary, maxLines = 1)
        Text(text = value, style = PulseTypography.MetricCompact, color = textPrimary, maxLines = 1)
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.2f)),
            contentAlignment = Alignment.Center
        ) {
            Text("↻", style = PulseTypography.MicroBadge, color = accent)
        }
    }
}

@Composable
private fun Strip1x5Preview(
    snapshot: TelemetrySnapshot,
    settings: UserSettings,
    textMuted: Color
) {
    val accentFallback = PulseTheme.colors.accentPrimary
    Column(
        modifier = Modifier.fillMaxSize().padding(vertical = 10.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        listOf(
            "CPU" to (TelemetryFormatters.formatPercent(snapshot.cpu.usagePercent) to previewMetricColors(snapshot.cpu.status, settings, accentFallback).first),
            "RAM" to (TelemetryFormatters.formatPercent(snapshot.ram.usagePercent) to previewMetricColors(snapshot.ram.status, settings, accentFallback).first),
            "TMP" to (TelemetryFormatters.formatTemperature(snapshot.temp.celsius, settings.tempUnit) to previewMetricColors(snapshot.temp.status, settings, accentFallback).first),
            "DSK" to (TelemetryFormatters.formatPercent(snapshot.storage.usagePercent) to previewMetricColors(snapshot.storage.status, settings, accentFallback).first),
            "BAT" to ("${snapshot.battery.levelPercent}%" to previewMetricColors(snapshot.battery.status, settings, accentFallback, snapshot.battery.isCharging).first)
        ).forEach { (lbl, pair) ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(lbl, style = PulseTypography.MicroBadge, color = textMuted, maxLines = 1)
                Text(pair.first, style = PulseTypography.CardTitle, color = pair.second, maxLines = 1)
            }
        }
    }
}

@Composable
private fun Wide4x1Preview(
    snapshot: TelemetrySnapshot,
    settings: UserSettings,
    textMuted: Color
) {
    val accentFallback = PulseTheme.colors.accentPrimary
    Row(
        modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        listOf(
            "CPU" to (TelemetryFormatters.formatPercent(snapshot.cpu.usagePercent) to previewMetricColors(snapshot.cpu.status, settings, accentFallback).first),
            "RAM" to (TelemetryFormatters.formatPercent(snapshot.ram.usagePercent) to previewMetricColors(snapshot.ram.status, settings, accentFallback).first),
            "TEMP" to (TelemetryFormatters.formatTemperature(snapshot.temp.celsius, settings.tempUnit) to previewMetricColors(snapshot.temp.status, settings, accentFallback).first),
            "BAT" to ("${snapshot.battery.levelPercent}%" to previewMetricColors(snapshot.battery.status, settings, accentFallback, snapshot.battery.isCharging).first)
        ).forEach { (lbl, pair) ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(lbl, style = PulseTypography.MicroBadge, color = textMuted, maxLines = 1)
                Text(pair.first, style = PulseTypography.CardTitle, color = pair.second, maxLines = 1)
            }
        }
    }
}

@Composable
private fun StandardPreview(
    widgetType: WidgetType,
    sizeClass: WidgetSizeClass,
    snapshot: TelemetrySnapshot,
    settings: UserSettings,
    textPrimary: Color,
    textSecondary: Color
) {
    val accentFallback = PulseTheme.colors.accentPrimary
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        when (widgetType) {
            WidgetType.CPU -> {
                val (c1, c2) = previewMetricColors(snapshot.cpu.status, settings, accentFallback)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("CPU", style = PulseTypography.CardTitle, color = textSecondary, maxLines = 1)
                    StatusBadge(snapshot.cpu.status)
                }
                PreviewIndicator(
                    progress = snapshot.cpu.usagePercent / 100f,
                    valueLabel = TelemetryFormatters.formatPercent(snapshot.cpu.usagePercent),
                    indicatorStyle = settings.indicatorStyle,
                    defaultCircular = true,
                    primary = c1,
                    secondary = c2,
                    textPrimary = textPrimary
                )
                Text(
                    text = if (settings.showCpuFreq && snapshot.cpu.currentFreqMhz > 0) "${snapshot.cpu.currentFreqMhz} MHz" else "${snapshot.cpu.coreCount} cores",
                    style = PulseTypography.MicroBadge,
                    color = textSecondary,
                    maxLines = 1
                )
            }

            WidgetType.RAM -> {
                val (c1, c2) = previewMetricColors(snapshot.ram.status, settings, accentFallback)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("RAM", style = PulseTypography.CardTitle, color = textSecondary, maxLines = 1)
                    StatusBadge(snapshot.ram.status)
                }
                PreviewIndicator(
                    progress = snapshot.ram.usagePercent / 100f,
                    valueLabel = TelemetryFormatters.formatPercent(snapshot.ram.usagePercent),
                    indicatorStyle = settings.indicatorStyle,
                    defaultCircular = false,
                    primary = c1,
                    secondary = c2,
                    textPrimary = textPrimary
                )
                Text(
                    text = if (settings.showRamGb) TelemetryFormatters.formatBytes(snapshot.ram.usedBytes) else "Memory",
                    style = PulseTypography.MicroBadge,
                    color = textSecondary,
                    maxLines = 1
                )
            }

            WidgetType.TEMP -> {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("TEMP", style = PulseTypography.CardTitle, color = textSecondary, maxLines = 1)
                    StatusBadge(snapshot.temp.status)
                }
                Text(TelemetryFormatters.formatTemperature(snapshot.temp.celsius, settings.tempUnit), style = PulseTypography.MetricStandard, color = textPrimary, maxLines = 1)
                ThermalSpectrumBar(celsius = snapshot.temp.celsius)
                Text(snapshot.temp.sourceLabel, style = PulseTypography.MicroBadge, color = textSecondary, maxLines = 1)
            }

            WidgetType.WIFI -> {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("WI-FI", style = PulseTypography.CardTitle, color = textSecondary, maxLines = 1)
                    if (settings.showWifiSsid) {
                        Text(
                            text = snapshot.wifi.ssid,
                            style = PulseTypography.MicroBadge,
                            color = textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                DualStreamSparkline(
                    downloadHistory = snapshot.wifi.downloadHistoryMbps,
                    uploadHistory = snapshot.wifi.uploadHistoryMbps,
                    modifier = Modifier.height(54.dp),
                    scaleMode = settings.sparklineScaleMode
                )
                val downLabel = if (sizeClass == WidgetSizeClass.SQUARE_2X2) {
                    "↓${TelemetryFormatters.formatNetworkSpeedCompact(snapshot.wifi.downloadBytesPerSec, settings.networkUnit)}"
                } else {
                    "↓ ${TelemetryFormatters.formatNetworkSpeed(snapshot.wifi.downloadBytesPerSec, settings.networkUnit)}"
                }
                val upLabel = if (sizeClass == WidgetSizeClass.SQUARE_2X2) {
                    "↑${TelemetryFormatters.formatNetworkSpeedCompact(snapshot.wifi.uploadBytesPerSec, settings.networkUnit)}"
                } else {
                    "↑ ${TelemetryFormatters.formatNetworkSpeed(snapshot.wifi.uploadBytesPerSec, settings.networkUnit)}"
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(downLabel, style = PulseTypography.MicroBadge, color = PulseSemanticColors.wifiDownload, maxLines = 1)
                    Text(upLabel, style = PulseTypography.MicroBadge, color = PulseSemanticColors.wifiUpload, maxLines = 1)
                }
            }

            WidgetType.STORAGE -> {
                val (c1, c2) = previewMetricColors(snapshot.storage.status, settings, accentFallback)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("STORAGE", style = PulseTypography.CardTitle, color = textSecondary, maxLines = 1)
                    StatusBadge(snapshot.storage.status)
                }
                PreviewIndicator(
                    progress = snapshot.storage.usagePercent / 100f,
                    valueLabel = TelemetryFormatters.formatPercent(snapshot.storage.usagePercent),
                    indicatorStyle = settings.indicatorStyle,
                    defaultCircular = false,
                    primary = c1,
                    secondary = c2,
                    textPrimary = textPrimary
                )
                Text(
                    text = if (settings.showStorageGb) "${TelemetryFormatters.formatBytes(snapshot.storage.freeBytes)} free" else "Internal Disk",
                    style = PulseTypography.MicroBadge,
                    color = textSecondary,
                    maxLines = 1
                )
            }

            WidgetType.BATTERY -> {
                val (c1, c2) = previewMetricColors(snapshot.battery.status, settings, accentFallback, snapshot.battery.isCharging)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("BATTERY", style = PulseTypography.CardTitle, color = textSecondary, maxLines = 1)
                    StatusBadge(snapshot.battery.status)
                }
                PreviewIndicator(
                    progress = snapshot.battery.levelPercent / 100f,
                    valueLabel = "${snapshot.battery.levelPercent}%",
                    indicatorStyle = settings.indicatorStyle,
                    defaultCircular = true,
                    primary = c1,
                    secondary = c2,
                    textPrimary = textPrimary
                )
                Text(snapshot.battery.chargeType, style = PulseTypography.MicroBadge, color = textSecondary, maxLines = 1)
            }

            WidgetType.BENTO -> {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(settings.combinedPreset.label.uppercase(), style = PulseTypography.CardTitle, color = textSecondary, maxLines = 1)
                    StatusBadge(snapshot.overallStatus)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("CPU", style = PulseTypography.MicroBadge, color = textSecondary, maxLines = 1)
                        Text(TelemetryFormatters.formatPercent(snapshot.cpu.usagePercent), style = PulseTypography.MetricCompact, color = textPrimary, maxLines = 1)
                    }
                    Column {
                        Text("RAM", style = PulseTypography.MicroBadge, color = textSecondary, maxLines = 1)
                        Text(TelemetryFormatters.formatPercent(snapshot.ram.usagePercent), style = PulseTypography.MetricCompact, color = textPrimary, maxLines = 1)
                    }
                    if (sizeClass == WidgetSizeClass.WIDE_4X2) {
                        Column {
                            Text("TEMP", style = PulseTypography.MicroBadge, color = textSecondary, maxLines = 1)
                            Text(TelemetryFormatters.formatTemperature(snapshot.temp.celsius, settings.tempUnit), style = PulseTypography.MetricCompact, color = textPrimary, maxLines = 1)
                        }
                    }
                    Column {
                        Text("BAT", style = PulseTypography.MicroBadge, color = textSecondary, maxLines = 1)
                        Text("${snapshot.battery.levelPercent}%", style = PulseTypography.MetricCompact, color = textPrimary, maxLines = 1)
                    }
                }
                GradientCapsuleBar(
                    progress = snapshot.healthScore / 100f,
                    startColor = Color(settings.accentPreset.startHex),
                    endColor = Color(settings.accentPreset.endHex)
                )
            }
        }
    }
}

@Composable
private fun PreviewIndicator(
    progress: Float,
    valueLabel: String,
    indicatorStyle: IndicatorStyle,
    defaultCircular: Boolean,
    primary: Color,
    secondary: Color?,
    textPrimary: Color
) {
    val effective = if (defaultCircular && indicatorStyle == IndicatorStyle.GRADIENT_BAR) {
        IndicatorStyle.RADIAL_ARC
    } else {
        indicatorStyle
    }

    when (effective) {
        IndicatorStyle.RADIAL_ARC -> {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                RadialArcGauge(
                    progress = progress,
                    accentColor = primary,
                    secondaryColor = secondary,
                    modifier = Modifier.size(66.dp),
                    strokeWidth = 7.dp
                )
                Text(valueLabel, style = PulseTypography.CardTitle, color = textPrimary, maxLines = 1)
            }
        }
        IndicatorStyle.HALF_CIRCLE -> {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                HalfCircleGauge(
                    progress = progress,
                    accentColor = primary,
                    secondaryColor = secondary,
                    modifier = Modifier.size(width = 78.dp, height = 42.dp),
                    strokeWidth = 7.dp
                )
                Text(valueLabel, style = PulseTypography.CardTitle, color = textPrimary, maxLines = 1)
            }
        }
        IndicatorStyle.GRADIENT_BAR -> {
            Text(valueLabel, style = PulseTypography.MetricStandard, color = textPrimary, maxLines = 1)
            GradientCapsuleBar(
                progress = progress,
                startColor = primary,
                endColor = secondary ?: primary
            )
        }
        IndicatorStyle.SEGMENTED -> {
            Text(valueLabel, style = PulseTypography.MetricStandard, color = textPrimary, maxLines = 1)
            SegmentedCapsuleMeter(
                progress = progress,
                accentColor = primary,
                secondaryColor = secondary
            )
        }
    }
}

fun pinWidgetToHomeScreen(context: Context, widgetType: WidgetType) {
    val receiverClass = when (widgetType) {
        WidgetType.CPU -> CpuWidgetReceiver::class.java
        WidgetType.RAM -> RamWidgetReceiver::class.java
        WidgetType.TEMP -> TempWidgetReceiver::class.java
        WidgetType.WIFI -> WifiWidgetReceiver::class.java
        WidgetType.STORAGE -> StorageWidgetReceiver::class.java
        WidgetType.BATTERY -> BatteryWidgetReceiver::class.java
        WidgetType.BENTO -> BentoDashboardWidgetReceiver::class.java
    }

    val manager = AppWidgetManager.getInstance(context)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && manager.isRequestPinAppWidgetSupported) {
        val provider = ComponentName(context, receiverClass)
        val requested = manager.requestPinAppWidget(provider, null, null)
        if (!requested) {
            Toast.makeText(context, "Launcher declined widget pin request", Toast.LENGTH_SHORT).show()
        }
    } else {
        Toast.makeText(context, "Add PulseGrid from your launcher's widget drawer", Toast.LENGTH_LONG).show()
    }
}

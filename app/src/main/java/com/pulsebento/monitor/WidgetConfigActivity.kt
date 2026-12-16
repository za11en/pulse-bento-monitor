package com.pulsebento.monitor

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.pulsebento.monitor.data.model.AccentPreset
import com.pulsebento.monitor.data.model.CombinedPreset
import com.pulsebento.monitor.data.model.IndicatorStyle
import com.pulsebento.monitor.data.model.LayoutOrientation
import com.pulsebento.monitor.data.model.WidgetBackgroundStyle
import com.pulsebento.monitor.data.model.WidgetColorMode
import com.pulsebento.monitor.data.model.WidgetStylePreset
import com.pulsebento.monitor.data.model.WidgetType
import com.pulsebento.monitor.data.preferences.AppPreferences
import com.pulsebento.monitor.data.preferences.UserSettings
import com.pulsebento.monitor.data.preferences.withStylePreset
import com.pulsebento.monitor.ui.theme.PulseBentoTheme
import com.pulsebento.monitor.ui.theme.PulseTheme
import com.pulsebento.monitor.ui.theme.PulseTypography
import com.pulsebento.monitor.widget.BatteryWidgetReceiver
import com.pulsebento.monitor.widget.BentoDashboardWidgetReceiver
import com.pulsebento.monitor.widget.CpuWidgetReceiver
import com.pulsebento.monitor.widget.RamWidgetReceiver
import com.pulsebento.monitor.widget.StorageWidgetReceiver
import com.pulsebento.monitor.widget.TempWidgetReceiver
import com.pulsebento.monitor.widget.WifiWidgetReceiver
import com.pulsebento.monitor.widget.updateAllPulseWidgets
import kotlinx.coroutines.launch

class WidgetConfigActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setResult(RESULT_CANCELED)
        enableEdgeToEdge()

        val appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        val widgetType = resolveWidgetType(appWidgetId)

        setContent {
            val app = applicationContext as? PulseBentoApp
            val preferences = remember(app) { app?.preferences ?: AppPreferences(applicationContext) }
            val scope = rememberCoroutineScope()

            var config by remember { mutableStateOf(UserSettings()) }
            var loaded by remember { mutableStateOf(false) }

            LaunchedEffect(appWidgetId) {
                config = preferences.settingsForWidget(appWidgetId)
                loaded = true
            }

            if (loaded) {
                PulseBentoTheme(themeMode = config.themeMode) {
                    WidgetConfigSheet(
                        widgetType = widgetType,
                        config = config,
                        onConfigChange = { config = it },
                        onDismiss = { finish() },
                        onDone = {
                            scope.launch {
                                preferences.saveWidgetConfig(appWidgetId, config)
                                updateAllPulseWidgets(applicationContext)
                                val resultValue = Intent().putExtra(
                                    AppWidgetManager.EXTRA_APPWIDGET_ID,
                                    appWidgetId
                                )
                                setResult(RESULT_OK, resultValue)
                                finish()
                            }
                        }
                    )
                }
            }
        }
    }

    private fun resolveWidgetType(appWidgetId: Int): WidgetType {
        val providerClass = runCatching {
            AppWidgetManager.getInstance(this).getAppWidgetInfo(appWidgetId)?.provider?.className
        }.getOrNull() ?: return WidgetType.BENTO

        return when (providerClass) {
            CpuWidgetReceiver::class.java.name -> WidgetType.CPU
            RamWidgetReceiver::class.java.name -> WidgetType.RAM
            TempWidgetReceiver::class.java.name -> WidgetType.TEMP
            WifiWidgetReceiver::class.java.name -> WidgetType.WIFI
            StorageWidgetReceiver::class.java.name -> WidgetType.STORAGE
            BatteryWidgetReceiver::class.java.name -> WidgetType.BATTERY
            BentoDashboardWidgetReceiver::class.java.name -> WidgetType.BENTO
            else -> WidgetType.BENTO
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WidgetConfigSheet(
    widgetType: WidgetType,
    config: UserSettings,
    onConfigChange: (UserSettings) -> Unit,
    onDismiss: () -> Unit,
    onDone: () -> Unit
) {
    val palette = PulseTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedPreset by remember { mutableStateOf<WidgetStylePreset?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.surfaceCardElevated,
        contentColor = palette.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Configure ${widgetType.label} Widget",
                        style = PulseTypography.ScreenTitle,
                        color = palette.textPrimary
                    )
                    Text(
                        text = "Applies only to this widget instance",
                        style = PulseTypography.Subtitle,
                        color = palette.textSecondary
                    )
                }
            }

            // 1-Tap Style Presets
            Text(text = "1-TAP PRESETS", style = PulseTypography.CardTitle, color = palette.textSecondary)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WidgetStylePreset.entries.forEach { preset ->
                    val isSelected = selectedPreset == preset
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            selectedPreset = preset
                            onConfigChange(config.withStylePreset(preset))
                        },
                        leadingIcon = {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = { Text(preset.label, style = PulseTypography.MicroBadge) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = palette.accentContainer,
                            selectedLabelColor = palette.accentPrimary,
                            selectedLeadingIconColor = palette.accentPrimary
                        )
                    )
                }
            }

            // Indicator Style
            Text(text = "INDICATOR STYLE", style = PulseTypography.CardTitle, color = palette.textSecondary)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IndicatorStyle.entries.forEach { style ->
                    FilterChip(
                        selected = config.indicatorStyle == style,
                        onClick = {
                            selectedPreset = null
                            onConfigChange(config.copy(indicatorStyle = style))
                        },
                        label = { Text(style.label, style = PulseTypography.MicroBadge) }
                    )
                }
            }

            // Color Mode
            Text(text = "COLOR & GRADIENT", style = PulseTypography.CardTitle, color = palette.textSecondary)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WidgetColorMode.entries.forEach { mode ->
                    FilterChip(
                        selected = config.widgetColorMode == mode,
                        onClick = {
                            selectedPreset = null
                            onConfigChange(config.copy(widgetColorMode = mode))
                        },
                        label = { Text(mode.label, style = PulseTypography.MicroBadge) }
                    )
                }
            }

            if (config.widgetColorMode == WidgetColorMode.SMOOTH_GRADIENT ||
                config.widgetColorMode == WidgetColorMode.CUSTOM_ACCENT
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AccentPreset.entries.forEach { preset ->
                        val isSelected = config.accentPreset == preset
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
                                .clickable {
                                    selectedPreset = null
                                    onConfigChange(config.copy(accentPreset = preset))
                                }
                        )
                    }
                }
            }

            // Background & Border
            Text(text = "BACKGROUND & BORDER", style = PulseTypography.CardTitle, color = palette.textSecondary)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WidgetBackgroundStyle.entries.forEach { bg ->
                    FilterChip(
                        selected = config.backgroundStyle == bg,
                        onClick = {
                            selectedPreset = null
                            onConfigChange(config.copy(backgroundStyle = bg))
                        },
                        label = { Text(bg.label, style = PulseTypography.MicroBadge) }
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0f to "No Border", 1f to "1dp Border", 2f to "2dp Border").forEach { (bw, lbl) ->
                    FilterChip(
                        selected = config.borderWidthDp == bw,
                        onClick = {
                            selectedPreset = null
                            onConfigChange(config.copy(borderWidthDp = bw))
                        },
                        label = { Text(lbl, style = PulseTypography.MicroBadge) }
                    )
                }
            }

            // Bento Combined Options
            if (widgetType == WidgetType.BENTO) {
                Text(text = "COMBINED SENSORS", style = PulseTypography.CardTitle, color = palette.textSecondary)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CombinedPreset.entries.forEach { preset ->
                        FilterChip(
                            selected = config.combinedPreset == preset,
                            onClick = { onConfigChange(config.copy(combinedPreset = preset)) },
                            label = { Text(preset.label, style = PulseTypography.MicroBadge) }
                        )
                    }
                }

                Text(text = "ORIENTATION", style = PulseTypography.CardTitle, color = palette.textSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LayoutOrientation.entries.forEach { orientation ->
                        FilterChip(
                            selected = config.layoutOrientation == orientation,
                            onClick = { onConfigChange(config.copy(layoutOrientation = orientation)) },
                            label = { Text(orientation.label, style = PulseTypography.MicroBadge) }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Button(
                onClick = onDone,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.accentPrimary,
                    contentColor = Color.White
                )
            ) {
                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Done", style = PulseTypography.CardTitle)
            }
        }
    }
}

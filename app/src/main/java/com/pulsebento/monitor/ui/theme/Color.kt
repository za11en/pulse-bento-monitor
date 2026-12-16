package com.pulsebento.monitor.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.pulsebento.monitor.data.model.StatusLevel

object PulseSemanticColors {
    val statusNominal = Color(0xFF2DD4BF)
    val statusNominalContainer = Color(0xFF2DD4BF).copy(alpha = 0.14f)

    val statusWarning = Color(0xFFFBBF24)
    val statusWarningContainer = Color(0xFFFBBF24).copy(alpha = 0.14f)

    val statusCritical = Color(0xFFFB7185)
    val statusCriticalContainer = Color(0xFFFB7185).copy(alpha = 0.14f)

    val wifiDownload = Color(0xFF38BDF8)
    val wifiDownloadContainer = Color(0xFF38BDF8).copy(alpha = 0.14f)

    val wifiUpload = Color(0xFFA78BFA)
    val wifiUploadContainer = Color(0xFFA78BFA).copy(alpha = 0.14f)

    val batteryCharging = Color(0xFF4ADE80)
    val batteryChargingContainer = Color(0xFF4ADE80).copy(alpha = 0.14f)

    fun statusColor(level: StatusLevel): Color = when (level) {
        StatusLevel.NOMINAL -> statusNominal
        StatusLevel.WARNING -> statusWarning
        StatusLevel.CRITICAL -> statusCritical
    }

    fun statusContainer(level: StatusLevel): Color = when (level) {
        StatusLevel.NOMINAL -> statusNominalContainer
        StatusLevel.WARNING -> statusWarningContainer
        StatusLevel.CRITICAL -> statusCriticalContainer
    }
}

@Immutable
data class PulseColorPalette(
    val bgCanvas: Color,
    val surfaceCard: Color,
    val surfaceCardElevated: Color,
    val surfaceTrack: Color,
    val borderSubtle: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val accentPrimary: Color,
    val accentContainer: Color,
    val isDark: Boolean = true
)

val ObsidianPalette = PulseColorPalette(
    bgCanvas = Color(0xFF0B0E14),
    surfaceCard = Color(0xFF141923),
    surfaceCardElevated = Color(0xFF1C2331),
    surfaceTrack = Color(0xFF252E3F),
    borderSubtle = Color(0xFF2A3447).copy(alpha = 0.40f),
    textPrimary = Color(0xFFF3F6FC),
    textSecondary = Color(0xFF94A3B8),
    textMuted = Color(0xFF64748B),
    accentPrimary = Color(0xFF5B9BFF),
    accentContainer = Color(0xFF1B2D4F),
    isDark = true
)

val OledPalette = PulseColorPalette(
    bgCanvas = Color(0xFF000000),
    surfaceCard = Color(0xFF0C0E12),
    surfaceCardElevated = Color(0xFF141820),
    surfaceTrack = Color(0xFF1E2430),
    borderSubtle = Color(0xFF2A3447).copy(alpha = 0.55f),
    textPrimary = Color(0xFFFFFFFF),
    textSecondary = Color(0xFF9CA3AF),
    textMuted = Color(0xFF6B7280),
    accentPrimary = Color(0xFF5B9BFF),
    accentContainer = Color(0xFF162440),
    isDark = true
)

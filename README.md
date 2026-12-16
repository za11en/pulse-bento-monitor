# Pulse Bento Monitor

A 100% local, zero-ad Android system telemetry monitor and home-screen widget suite built with Kotlin, Jetpack Compose, Material 3, and Jetpack Glance.

## Features
- **Live Telemetry Engine:** CPU load & clock frequency, RAM usage, device/battery temperature, Wi-Fi upload/download throughput & link stats, internal storage utilization, and battery level/charging/wattage.
- **Micro-Data Visualizations:** Custom Compose Canvas charts (`RadialArcGauge`, `SegmentedCapsuleMeter`, `DualStreamSparkline`, `ThermalSpectrumBar`) mirrored pixel-for-pixel in Jetpack Glance widgets via `TelemetryChartRenderer`.
- **7 Responsive Glance Widgets:** CPU, RAM, Temperature, Wi-Fi, Storage, Battery, and a combined Bento Dashboard (`2x1`, `2x2`, `4x2`, and `4x3` responsive breakpoints).
- **4-Tab Material 3 Companion App:** Monitor, Widget Studio (live preview stage + one-tap pinning), Alerts (threshold rules + cooldowns), and Settings (Obsidian Dark, True OLED, Dynamic Material You).

## Build & Test
```bash
gradle testDebugUnitTest assembleDebug
```
- `compileSdk = 35`, `minSdk = 26`, `targetSdk = 35`
- Kotlin `2.0.21`, AGP `8.7.3`, Gradle `8.11.1`

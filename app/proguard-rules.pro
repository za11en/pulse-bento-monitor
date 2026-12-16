# Add project specific ProGuard rules here.
-keepattributes *Annotation*
-keepclassmembers class * extends androidx.glance.appwidget.GlanceAppWidgetReceiver {
    public <init>();
}
-keepclassmembers class * implements androidx.glance.appwidget.action.ActionCallback {
    public <init>();
}

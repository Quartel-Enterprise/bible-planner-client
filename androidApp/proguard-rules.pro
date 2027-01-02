-dontwarn com.google.android.gms.common.annotation.NoNullnessRewrite

# Glance creates the action of a widget's button by its name, and its own rule keeps the class without its constructor.
-keep class * extends androidx.glance.appwidget.action.ActionCallback {
    <init>();
}

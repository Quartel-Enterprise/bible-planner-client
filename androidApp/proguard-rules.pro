-dontwarn com.google.android.gms.common.annotation.NoNullnessRewrite

# kotlinx-datetime 0.9.0 reads the time zone database version in TimeZone.toString() through a class
# that Android's SDK doesn't have (Kotlin/kotlinx-datetime#700, fixed by its #701, not released yet).
# The app never turns a TimeZone into text. Remove this rule with the release that carries the fix.
-dontwarn java.time.zone.ZoneRulesProvider

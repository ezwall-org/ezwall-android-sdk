# Preserve Ezwall SDK public API for Java and Unity callers
-keep class gg.ezwall.sdk.Ezwall { public *; }
-keep class gg.ezwall.sdk.EzwallConfig { public *; }
-keep class gg.ezwall.sdk.EzwallOptions { public *; }
-keep class gg.ezwall.sdk.EzwallView { public *; }
-keep class gg.ezwall.sdk.EzwallError { public *; }
-keep class gg.ezwall.sdk.EzwallErrorCode { public *; }
-keep interface gg.ezwall.sdk.EzwallListener { public *; }

# Preserve JavascriptInterface bridge methods under R8/ProGuard
-keepclassmembers class gg.ezwall.sdk.internal.EzwallWallActivity$AndroidBridge {
    @android.webkit.JavascriptInterface <methods>;
}
-keepattributes *Annotation*

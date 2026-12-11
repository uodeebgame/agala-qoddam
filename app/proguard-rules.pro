# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# http://developer.android.com/guide/developing/tools/proguard.html

# If your project uses WebView with JS, uncomment the following
# and configure the fully qualified class name of the JavaScript interface:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

# Uncomment this to preserve line number info for debugging stack traces.
#-keepattributes SourceFile,LineNumberTable

# If you keep line number info, uncomment to hide original source file names.
#-renamesourcefileattribute SourceFile

# ---------------------------------------------------------------------------
# Google Mobile Ads SDK (AdMob) — required keep rules so minified release
# builds don't break ad initialization / loading.
# ---------------------------------------------------------------------------
-keep class com.google.android.gms.ads.** { *; }
-dontwarn com.google.android.gms.ads.**
-keep class com.google.android.ump.** { *; }
-dontwarn com.google.android.ump.**

# ---------------------------------------------------------------------------
# Jetpack Compose — keep all Compose runtime/classes so R8 minification
# doesn't strip reflection-dependent UI code.
# ---------------------------------------------------------------------------
-keep class androidx.compose.** { *; }
-keep interface androidx.compose.** { *; }
-dontwarn androidx.compose.**

# ---------------------------------------------------------------------------
# Firebase / Google Services — keep for Crashlytics & Analytics if enabled.
# ---------------------------------------------------------------------------
-keep class com.google.firebase.** { *; }
-dontwarn com.google.firebase.**

# ---------------------------------------------------------------------------
# AndroidX lifecycle / ViewModel — keep for state restoration.
# ---------------------------------------------------------------------------
-keep class androidx.lifecycle.** { *; }
-dontwarn androidx.lifecycle.**

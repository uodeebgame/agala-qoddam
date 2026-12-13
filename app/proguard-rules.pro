# R8 / ProGuard rules for the release build (minifyEnabled + shrinkResources).
#
# Play Console -> Android vitals flagged this app's release for
# "DEX code optimization is below our threshold — Obfuscation (0%)", fix by Feb 2027,
# because the release build ran with minifyEnabled = false and these rules kept whole
# packages intact. Keep this file narrow: AndroidX, Compose, Firebase, Google Mobile Ads
# and Play Billing each ship their own consumer rules inside the AAR, and R8 keeps
# anything the manifest, a layout or a navigation graph names.
#
# Do NOT re-add package-wide "-keep class ... { *; }" rules. A blanket keep over
# androidx.compose.** / com.google.firebase.** is exactly what pins obfuscation at 0%
# and leaves the DEX at its full size. If a minified build crashes, add a narrow keep
# for the one class named in the stack trace (after deobfuscating it with mapping.txt).

# Readable crash reports: keep line numbers, hide the original file names.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
-keepattributes Signature,InnerClasses,EnclosingMethod,*Annotation*

# Libraries whose optional code paths reference classes R8 cannot resolve.
-dontwarn com.google.android.gms.**
-dontwarn com.google.firebase.**
-dontwarn com.android.billingclient.**
-dontwarn androidx.compose.**
-dontwarn kotlinx.coroutines.**
-dontwarn org.jetbrains.annotations.**

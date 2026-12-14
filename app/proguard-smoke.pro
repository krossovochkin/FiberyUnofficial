# Smoke build only. The test APK runs inside the app process and expects the Kotlin stdlib
# (e.g. kotlin.jvm.internal.Intrinsics) to be provided by the app, but R8 strips it.
-keep class kotlin.** { *; }
-dontwarn kotlin.**

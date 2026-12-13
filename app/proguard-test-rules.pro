# Rules for the androidTest APK when the debug build is minified (-Pfibery.minifyDebug=true)

# Hilt testing references AutoValue, which is not on the classpath
-dontwarn com.google.auto.value.**

# R8 would remove the test classes, as nothing in the test APK refers to them directly:
# JUnit finds them by scanning, and Hilt wires them by reflection.
# Only classes of the test APK are affected, the app is shrunk by its own rules.
-keep class com.krossovochkin.** { *; }
-keepclasseswithmembers class * {
    @org.junit.Test <methods>;
}
-keep @dagger.hilt.android.testing.HiltAndroidTest class * { *; }

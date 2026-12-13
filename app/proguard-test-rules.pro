# Rules for the androidTest APK when the debug build is minified (-Pfibery.minifyDebug=true)

# Hilt testing references AutoValue, which is not on the classpath
-dontwarn com.google.auto.value.**

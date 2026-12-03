# R8 / ProGuard rules for DokoDocs Native Android (Compose + Room + CameraX + Biometric)
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# Keep Room database, DAOs, and entity data classes
-keep class com.bhrikuty.dokodocs.data.** { *; }
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-dontwarn androidx.room.paging.**

# Strip debug/verbose logs in production release builds
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
}

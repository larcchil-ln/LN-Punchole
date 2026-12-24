# LN Island ProGuard / R8 Keep Rules

# Preserve Android entry points & system services
-keep public class com.example.LnIslandApp { *; }
-keep public class com.example.MainActivity { *; }
-keep public class com.example.service.IslandAccessibilityService { *; }
-keep public class com.example.service.IslandNotificationListenerService { *; }

# Keep Lifecycle / SavedState reflection safety for ComposeView in AccessibilityService
-keep class androidx.lifecycle.** { *; }
-keep class androidx.savedstate.** { *; }
-keep class com.example.service.OverlayLifecycleOwner { *; }

# Keep Kotlin enums used for SharedPreferences persistence
-keepclassmembers enum com.example.data.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Keep org.json safely used by SettingsRepository
-keep class org.json.** { *; }

# Keep Android Media / Visualizer callbacks
-keepclassmembers class * extends android.media.session.MediaController$Callback { *; }
-keepclassmembers class * implements android.media.audiofx.Visualizer$OnDataCaptureListener { *; }
-keepclassmembers class * extends android.hardware.camera2.CameraManager$TorchCallback { *; }

# Keep source line numbers for cleaner local diagnostics
-keepattributes SourceFile,LineNumberTable
-dontwarn kotlin.**

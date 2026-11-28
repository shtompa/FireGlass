# ==============================================================================
# FireGlass ProGuard / R8 Optimization & Shrinking Rules
# Target: Fire OS 5.2.9.5 (Android 5.1.1, API 22)
# ==============================================================================

# General Optimization
-repackageclasses ''
-allowaccessmodification
-dontusemixedcaseclassnames
-dontskipnonpubliclibraryclasses
-verbose

# Preserve Android Components declared in AndroidManifest.xml
-keep public class * extends android.app.Activity
-keep public class * extends android.app.Application
-keep public class * extends android.app.Service
-keep public class * extends android.content.BroadcastReceiver
-keep public class * extends android.content.ContentProvider

# Preserve FireGlass Activities, Receivers & Services
-keep class com.firetv.fireglass.HomeActivity { *; }
-keep class com.firetv.fireglass.SettingsActivity { *; }
-keep class com.firetv.fireglass.HomeWatcherService { *; }
-keep class com.firetv.fireglass.HomeButtonService { *; }
-keep class com.firetv.fireglass.BootReceiver { *; }
-keep class com.firetv.fireglass.AppActionsDialog { *; }

# Preserve Custom Views Inflated via XML Layouts
-keep public class com.firetv.fireglass.RoundedTileLayout {
    public <init>(android.content.Context);
    public <init>(android.content.Context, android.util.AttributeSet);
    public <init>(android.content.Context, android.util.AttributeSet, int);
}

-keep public class com.firetv.fireglass.GlassHighlight {
    public <init>(android.content.Context);
    public <init>(android.content.Context, android.util.AttributeSet);
    public <init>(android.content.Context, android.util.AttributeSet, int);
}

-keepclassmembers class * extends android.view.View {
    public <init>(android.content.Context);
    public <init>(android.content.Context, android.util.AttributeSet);
    public <init>(android.content.Context, android.util.AttributeSet, int);
    public void set*(...);
}

# Preserve AndroidX RecyclerView & Support Components
-keep class androidx.recyclerview.widget.** { *; }
-keep class androidx.core.** { *; }
-keep class androidx.customview.** { *; }

# Preserve Native Methods
-keepclasseswithmembernames class * {
    native <methods>;
}

# Preserve Serializable & Parcelable Creators
-keepclassmembers class * implements android.os.Parcelable {
    public static final android.os.Parcelable$Creator *;
}

-keepclassmembers class **.R$* {
    public static <fields>;
}

# Preserve Attributes
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod,SourceFile,LineNumberTable

# Strip Debug Logging in Production for Zero CPU Overhead
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
}

# Suppress Platform & Library Warnings
-dontwarn android.**
-dontwarn androidx.**
-dontwarn javax.annotation.**
-dontwarn org.jetbrains.annotations.**
-ignorewarnings

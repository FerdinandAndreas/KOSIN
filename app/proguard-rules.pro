# ==============================================================================
# ProGuard / R8 Rules — KOSIN Android Application
# ==============================================================================

# Pertahankan nama file & nomor baris untuk pelacakan stacktrace
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Model UI & DTO Firebase Firestore / Kotlin Serialization
-keep class com.kosin.app.data.model.** { *; }
-keep class com.kosin.app.data.remote.dto.** { *; }
-keepclassmembers class com.kosin.app.data.model.** { *; }
-keepclassmembers class com.kosin.app.data.remote.dto.** { *; }

# Keep @Serializable & Companion serializers
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Firebase Auth & Firestore
-keepattributes Signature
-keepclassmembers class * {
    @com.google.firebase.firestore.PropertyName <fields>;
    @com.google.firebase.firestore.PropertyName <methods>;
}
-dontwarn com.google.firebase.**

# OSMDroid & Android Map Views
-keep class org.osmdroid.** { *; }
-dontwarn org.osmdroid.**

# Coil
-dontwarn coil.**

# Strip android.util.Log calls from Release builds (SEC-10)
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int i(...);
    public static int d(...);
    public static int w(...);
    public static int e(...);
    public static int wtf(...);
}

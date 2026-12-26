# Neuro NetWorks Release R8 / ProGuard Rules

# Preserve line numbers for readable crash stack traces
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Preserve annotations and generic signatures (Firestore, Room, Compose, Reflection)
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# Keep @Keep annotated Firestore models and their members
-keep @androidx.annotation.Keep class * { *; }
-keepclassmembers class com.example.data.model.** {
    public <init>(...);
    <fields>;
    <methods>;
}

# Room database & generated implementations
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }

# Firebase & Google Play Services
-dontwarn com.google.firebase.**
-keepclassmembers class com.google.firebase.firestore.** { *; }
-dontwarn com.google.android.gms.**

# ZXing QR Code
-dontwarn com.google.zxing.**

# Coil
-dontwarn coil.**

# Coroutines & Kotlin
-dontwarn kotlinx.coroutines.**
-keepclassmembers class kotlinx.coroutines.android.AndroidExceptionPreHandler { *; }

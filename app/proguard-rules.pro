# Room entities & DAOs
-keep class com.bhopala.hishob.data.CropBatch { *; }
-keep class com.bhopala.hishob.data.LedgerEntry { *; }
-keep class com.bhopala.hishob.data.LilavSlipRecord { *; }

# Keep AndroidX Room generated impls
-keep class * extends androidx.room.RoomDatabase { *; }

# Firebase & Google Sign-In warnings / keep rules for minified release builds
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
-keep class com.google.firebase.** { *; }
-keep class com.google.android.gms.auth.** { *; }
-dontwarn kotlin.reflect.**
-dontwarn org.slf4j.**
-dontwarn com.google.errorprone.annotations.**
-dontwarn javax.annotation.**

# Remove debug logging in release builds
-assumenosideeffects class android.util.Log {
    public static int d(...);
    public static int v(...);
    public static int i(...);
}

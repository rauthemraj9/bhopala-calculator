# Room entities & DAOs
-keep class com.bhopala.hishob.data.CropBatch { *; }
-keep class com.bhopala.hishob.data.LedgerEntry { *; }
-keep class com.bhopala.hishob.data.LilavSlipRecord { *; }

# Keep AndroidX Room generated impls
-keep class * extends androidx.room.RoomDatabase { *; }
-dontwarn kotlin.reflect.**
-dontwarn org.slf4j.**

# Remove debug logging in release builds
-assumenosideeffects class android.util.Log {
    public static int d(...);
    public static int v(...);
    public static int i(...);
}

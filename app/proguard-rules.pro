# Keep Room entities & DAOs
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }

# Keep Moshi adapters
-keepclassmembers class * {
    @com.squareup.moshi.Json <fields>;
}
-keep @com.squareup.moshi.JsonClass class * { *; }

# Keep Firebase AI & App Check
-keep class com.google.firebase.** { *; }
-dontwarn com.google.firebase.**

# Enum valueOf safety (Room converters / domain enums survive R8 optimize)
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# OkHttp consumer rules are shipped with the library; silence reflective warnings.
-dontwarn okhttp3.**
-keepattributes Signature, InnerClasses, EnclosingMethod

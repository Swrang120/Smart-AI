# ProGuard / R8 Rules for Aura

# Preserve Room database entities, DAOs, and migrations
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }

# Preserve Data Models and Enums
-keep class com.example.data.model.** { *; }
-keep class com.example.data.network.** { *; }

# OkHttp and Retrofit
-dontwarn okhttp3.**
-dontwarn okio.**
-keep class okhttp3.** { *; }

# Coroutines
-keep class kotlinx.coroutines.** { *; }

# Coil image loading
-keep class coil.** { *; }

# Preserve line numbers for stack traces
-keepattributes SourceFile,LineNumberTable

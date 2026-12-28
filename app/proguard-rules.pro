# Keep Room entities & DAOs for minified builds
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }

# Keep stack trace line numbers for CrashRecoveryManager
-keepattributes SourceFile,LineNumberTable
-keepattributes *Annotation*

# Protect Android reflection calls (UserManager.supportsMultipleUsers)
-keep class android.os.UserManager { *; }

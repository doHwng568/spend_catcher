# SpendCatcher ProGuard / R8 Rules
-keep class com.spendcatcher.app.data.db.** { *; }
-keep class com.spendcatcher.app.parser.** { *; }
-keep class com.spendcatcher.app.sync.** { *; }
-keepclassmembers class * extends androidx.room.RoomDatabase {
    public <init>();
}
-dontwarn com.google.errorprone.annotations.**
-dontwarn javax.annotation.Nullable
-dontwarn javax.annotation.concurrent.GuardedBy

# Room & Entities protection for R8 Release Minification
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class * { *; }
-keep class com.wuwangwo.app.data.** { *; }
-dontwarn androidx.room.paging.**
-keepattributes *Annotation*, InnerClasses, Signature
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class ** {
    @kotlinx.serialization.Serializable <fields>;
    public static ** Companion;
}

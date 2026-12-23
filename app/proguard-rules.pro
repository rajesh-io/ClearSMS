# Keep Room entities & kotlinx.serialization models
-keepclassmembers class * extends androidx.room.RoomDatabase {
    <init>();
}
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep @kotlinx.serialization.Serializable class com.clearsms.app.** { *; }

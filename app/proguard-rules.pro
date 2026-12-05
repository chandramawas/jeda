# ProGuard rules for Jeda (com.chandramawas.jeda)
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt

# Keep kotlinx.serialization DTOs
-keepclassmembers class com.chandramawas.jeda.data.remote.dto.** {
    *** Companion;
}
-keepclasseswithmembers class com.chandramawas.jeda.data.remote.dto.** {
    kotlinx.serialization.KSerializer serializer(...);
}

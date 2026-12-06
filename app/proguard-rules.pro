# ProGuard / R8 rules for Falarmy (com.foss.clock)

# Keep Kotlinx Serialization generated serializers
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.foss.clock.**$$serializer { *; }
-keepclassmembers class com.foss.clock.** {
    *** Companion;
}
-keepclasseswithmembers class com.foss.clock.** {
    kotlinx.serialization.KSerializer serializer(...);
}

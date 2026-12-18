# Keep Kotlinx Serialization models & serializers intact
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}

-keep,includedescriptorclasses class me.mytkyaw.markit.model.**$$serializer { *; }
-keepclassmembers class me.mytkyaw.markit.model.** {
    *** Companion;
}
-keepclasseswithmembers class me.mytkyaw.markit.model.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Supabase Kotlin SDK & Ktor / OkHttp
-keep class io.github.jan.supabase.** { *; }
-keep class io.ktor.** { *; }
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn io.ktor.**
-dontwarn org.slf4j.**

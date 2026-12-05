# Auria release shrinking rules. Library consumer rules (Retrofit, Room, Hilt,
# Media3, Coil) are applied automatically; only app-specific rules go here.

# kotlinx.serialization: keep generated serializers for our DTOs.
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers class com.auria.music.data.remote.** {
    *** Companion;
}
-keepclasseswithmembers class com.auria.music.data.remote.** {
    kotlinx.serialization.KSerializer serializer(...);
}

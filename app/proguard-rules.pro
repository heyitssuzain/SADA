# SADA release rules.
# Media3 and Room ship consumer rules; these keep the serialized registry model intact.

-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**

-keepclassmembers class com.sada.audio.content.** {
    *** Companion;
}
-keepclasseswithmembers class com.sada.audio.content.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.sada.audio.content.**$$serializer { *; }

-keep class com.sada.audio.data.remote.innertube.** { *; }
-dontwarn org.jspecify.annotations.**

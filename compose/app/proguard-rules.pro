# Keep kotlinx.serialization generated serializers and companions for all
# app models. R8 handles most of this itself, but keeping them explicitly
# protects reflection-based serializer lookup and future data classes.
-keepattributes *Annotation*, InnerClasses, EnclosingMethod, Signature
-keep,includedescriptorclasses class com.yuzuriha.inori.comics.**$$serializer { *; }
-keepclassmembers class com.yuzuriha.inori.comics.** {
    *** Companion;
}
-keepclasseswithmembers class com.yuzuriha.inori.comics.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# OkHttp references optional JDK/Conscrypt integrations that are not present
# on Android; silence missing-class warnings for them.
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
-dontwarn org.conscrypt.**

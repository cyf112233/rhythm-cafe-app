# Keep kotlinx.serialization models and generated serializers used across :core and navigation routes.
-keepattributes *Annotation*, InnerClasses, Signature, Exceptions

-keep class cafe.rdcafe.core.model.** { *; }
-keep class io.github.cyf112233.rdcafe.ui.navigation.** { *; }

-keep,includedescriptorclasses class cafe.rdcafe.core.model.**$$serializer { *; }
-keepclassmembers class cafe.rdcafe.core.model.** {
    *** Companion;
}
-keepclasseswithmembers class cafe.rdcafe.core.model.** {
    kotlinx.serialization.KSerializer serializer(...);
}

-keep,includedescriptorclasses class io.github.cyf112233.rdcafe.ui.navigation.**$$serializer { *; }
-keepclassmembers class io.github.cyf112233.rdcafe.ui.navigation.** {
    *** Companion;
}
-keepclasseswithmembers class io.github.cyf112233.rdcafe.ui.navigation.** {
    kotlinx.serialization.KSerializer serializer(...);
}

-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

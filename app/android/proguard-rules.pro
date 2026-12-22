# Kard Workbench Android release rules.
#
# The app reads JSON assets (stored APDUs, AboutLibraries) and uses
# kotlinx.serialization in core/common. Keep serialized model members and
# names so reflection/serialization keeps working under R8.

-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# kotlinx.serialization generated serializers and descriptor holders.
-if @kotlinx.serialization.Serializable class **
-keepclassmembers class <1> {
    static <1>$Companion Companion;
}
-if @kotlinx.serialization.Serializable class ** {
    static **$* *;
}
-keepclassmembers class <2>$<3> {
    kotlinx.serialization.KSerializer serializer(...);
}
-keepclassmembers class **$Companion {
    kotlinx.serialization.KSerializer serializer(...);
}

# Keep @Serializable model fields used by JSON decoding.
-keepclassmembers @kotlinx.serialization.Serializable class ** {
    <fields>;
}

# Logback ships an optional Jakarta Servlet initializer; Android has no servlet API.
-dontwarn jakarta.servlet.**

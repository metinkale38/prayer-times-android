# Keep kotlinx.serialization serializers used by the shared sync payloads.
-keepattributes *Annotation*, InnerClasses

-if @kotlinx.serialization.Serializable class ** {
    static <1>$Companion Companion;
}
-keepclassmembers class <1>$Companion {
    kotlinx.serialization.KSerializer serializer(...);
}

# Keep serializer instances for classes accessed via generated serializers.
-if @kotlinx.serialization.Serializable class ** {
    public static ** INSTANCE;
}
-keepclassmembers class <1> {
    public static <1> INSTANCE;
    kotlinx.serialization.KSerializer serializer(...);
}

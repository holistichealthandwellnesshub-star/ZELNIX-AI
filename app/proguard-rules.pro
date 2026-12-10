# ZELNIX AI - Phase 2
-keepattributes SourceFile,LineNumberTable,*Annotation*,Signature,InnerClasses,EnclosingMethod

# kotlinx.serialization: keep generated serializers
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class kotlinx.serialization.json.** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class com.zelnix.ai.**$$serializer { *; }
-keepclassmembers class com.zelnix.ai.** {
    *** Companion;
}
-keepclasseswithmembers class com.zelnix.ai.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Retrofit service interfaces
-keep,allowobfuscation interface com.zelnix.ai.data.remote.**
-dontwarn javax.annotation.**
-dontwarn org.codehaus.mojo.animal_sniffer.IgnoreJRERequirement

-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keep,includedescriptorclasses class com.libuy.osshub.**$$serializer { *; }
-keepclassmembers class com.libuy.osshub.** {
    *** Companion;
}

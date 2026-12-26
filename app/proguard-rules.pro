# Nazzil release builds use R8 (minify + resource shrinking).
# youtubedl-android loads engine classes and Jackson (de)serializers reflectively.
-keep class com.yausername.** { *; }
-keep class com.fasterxml.jackson.** { *; }

# kotlinx.serialization keeps @Serializable serializers through its bundled consumer rules.
-keepattributes *Annotation*, InnerClasses, Signature

# Desktop-only Jackson extensions reference Java SE classes that do not exist on Android.
-dontwarn java.beans.ConstructorProperties
-dontwarn java.beans.Transient
-dontwarn org.w3c.dom.bootstrap.DOMImplementationRegistry

# commons-compress builds its extra-field parsers via reflection while unzipping the Python payload.
-keep class org.apache.commons.compress.archivers.zip.** { *; }
-dontwarn org.tukaani.xz.**

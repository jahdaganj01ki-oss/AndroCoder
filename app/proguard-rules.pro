# AndroCoder ProGuard / R8 rules

# Keep kotlinx.serialization generated serializers
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.androcoder.**$$serializer { *; }
-keepclassmembers class com.androcoder.** {
    *** Companion;
    *** INSTANCE;
}

# Ktor / OkHttp
-dontwarn org.slf4j.**
-dontwarn org.apache.**
-keep class io.ktor.** { *; }
-dontwarn io.ktor.**

# Room
-keep class * extends androidx.room.RoomDatabase { <init>(); }

# Keep line numbers for readable crash reports
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
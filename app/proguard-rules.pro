# Add project specific ProGuard rules here.
# By default, the flags in this file are appended to flags specified
# in the Gradle build file.

# ---------- kotlinx.serialization ----------
-keepattributes *Annotation*, InnerClasses, Signature, Exceptions
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
# 保留本项目 @Serializable 生成的 serializer 及 Companion
-keep,includedescriptorclasses class com.example.bookmarks.**$$serializer { *; }
-keepclassmembers class com.example.bookmarks.** {
    *** Companion;
}
-keepclasseswithmembers class com.example.bookmarks.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# WebDAV DTO 与同步模型按字段名序列化，整体保留
-keep class com.example.bookmarks.data.remote.** { *; }
-keep class com.example.bookmarks.domain.sync.** { *; }

# ---------- Room ----------
-keep class com.example.bookmarks.data.local.** { *; }

# ---------- Hilt / Dagger / WorkManager ----------
-keep class * extends androidx.work.ListenableWorker { *; }
-keep class com.example.bookmarks.di.** { *; }
-keep class com.example.bookmarks.BookmarksApp { *; }
-dontwarn androidx.work.**

# security-crypto / Tink 引用的 errorprone 注解类不在运行时依赖中
-dontwarn com.google.errorprone.annotations.CanIgnoreReturnValue
-dontwarn com.google.errorprone.annotations.CheckReturnValue
-dontwarn com.google.errorprone.annotations.Immutable
-dontwarn com.google.errorprone.annotations.RestrictedApi

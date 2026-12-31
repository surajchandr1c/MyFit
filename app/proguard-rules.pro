-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
-keep class kotlinx.serialization.** { *; }
-keepclassmembers class * {
    @kotlinx.serialization.SerialName <fields>;
}
-keep class com.myfitroutine.core.network.** { *; }
-keep class com.myfitroutine.domain.model.** { *; }
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn com.google.errorprone.annotations.**
-keep class org.mindrot.jbcrypt.** { *; }

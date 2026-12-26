# MediaPipe Tasks Decision Maker JNI & native bindings
-keep class com.google.mediapipe.tasks.decision.** { *; }
-keep class com.google.mediapipe.tasks.core.** { *; }

# Keep Kotlinx Serialization models
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.agnanp.tono.**$$serializer { *; }
-keepclassmembers class com.agnanp.tono.** {
    *** Companion;
}
-keepclasseswithmembers class com.agnanp.tono.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Room entities
-keep class com.agnanp.tono.data.MemoEntity { *; }

# OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**

# Optional Play AI Delivery classes excluded for zero-Play-Services AOSP / apksim.dev support
-dontwarn com.google.android.gms.**
-dontwarn com.google.android.play.**

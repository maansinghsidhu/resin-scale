# ResinScale ProGuard / R8 Full-Mode Rules

# Keep kotlinx.serialization serializers & @Serializable models
-keepattributes *Annotation*,InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.northfield.resinscale.**$$serializer { *; }
-keepclassmembers class com.northfield.resinscale.** {
    *** Companion;
}
-keepclasseswithmembers class com.northfield.resinscale.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Room entities and database
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class com.northfield.resinscale.** { *; }
-keep class com.northfield.resinscale.data.local.** { *; }

# Google Play Billing Library v8
-keep class com.android.billingclient.api.** { *; }

# Firebase AI Logic, Auth & Firestore
-keep class com.google.firebase.ai.** { *; }
-keep class com.google.firebase.auth.** { *; }
-keep class com.google.firebase.firestore.** { *; }
-keepattributes Signature,Exceptions

# Jetpack Glance
-keep class com.northfield.resinscale.widget.** { *; }

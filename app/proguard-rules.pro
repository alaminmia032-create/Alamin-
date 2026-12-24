# Keep Firestore / reflection models & @Keep annotations
-keep class androidx.annotation.Keep
-keep @androidx.annotation.Keep class * { *; }
-keepclasseswithmembers class * {
    @com.google.firebase.firestore.DocumentId <fields>;
}
-keepclasseswithmembers class * {
    @com.google.firebase.firestore.ServerTimestamp <fields>;
}
-keep class com.example.data.model.** { *; }

# Keep Room database & entities
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }

# Keep Credentials & Google Sign-In classes
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }

# Keep Media3 session service
-keep class com.example.audio.QuranPlaybackService { *; }
-keep class androidx.media3.** { *; }

# Keep OkHttp / Retrofit / Moshi safe
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn retrofit2.**
-keepattributes Signature,InnerClasses,EnclosingMethod,AnnotationDefault,*Annotation*

# Preserve line numbers for crash debugging
-keepattributes SourceFile,LineNumberTable

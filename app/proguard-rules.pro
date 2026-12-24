# Keep rules for Fajr Alarm R8 minification & resource shrinking

# Keep @Keep annotated Firestore POJOs & data classes
-keep @androidx.annotation.Keep class * { *; }
-keepclassmembers class com.example.data.Firestore* { *; }
-keepclassmembers class com.example.data.LeaderboardEntry { *; }

# Keep Kotlin Metadata & Coroutines
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}

# Keep Room database, entities, and generated DAOs
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-keep @androidx.room.Dao interface *

# Keep Android components declared in AndroidManifest.xml
-keep public class com.example.MainActivity
-keep public class com.example.alarm.** { *; }
-keep public class com.example.widget.FajrWidgetProvider { *; }

# Keep Google Credential Manager & Identity Services
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }

# Keep OkHttp optional platform annotations clean
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

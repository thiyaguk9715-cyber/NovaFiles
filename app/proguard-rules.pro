# Keep NovaFiles model classes and Media3 safe under R8
-keepattributes *Annotation*
-keepclassmembers class app.novafiles.core.model.** { *; }
-dontwarn androidx.media3.**

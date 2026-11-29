# ML Kit and Play services ship their own consumer rules.

# ML Kit finds its components by reflection. R8 full mode (AGP 9) strips or merges them,
# and the document scanner then crashes with a NullPointerException as soon as it opens.
-keep class com.google.mlkit.** { *; }
-keep class com.google.android.gms.internal.mlkit_vision_** { *; }
-keep class com.google.android.gms.internal.mlkit_common.** { *; }
-keep class * implements com.google.firebase.components.ComponentRegistrar { *; }
-dontwarn com.google.mlkit.**

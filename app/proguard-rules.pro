# PyLauncher ProGuard Rules
-keepattributes *Annotation*
-keepattributes SourceFile,LineNumberTable

# Termux
-keep class com.termux.** { *; }

# JSON
-keep class org.json.** { *; }

# AndroidX
-keep class androidx.** { *; }
-keep interface androidx.** { *; }

# Material
-keep class com.google.android.material.** { *; }

# Keep plugin SDK classes (accessed via reflection by Kvaesitso)
-keep class de.mm20.launcher2.sdk.** { *; }
-keep class de.mm20.launcher2.plugin.** { *; }

# Keep Termux RUN_COMMAND intent constants
-keep class com.termux.** { *; }

# Kotlin metadata
-keepattributes *Annotation*, SourceFile,LineNumberTable
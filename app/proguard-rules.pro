# ProGuard rules for Termux Kvaesitso Plugin
# Keep plugin SDK classes (don't strip, they come from a dependency)
-keep class de.mm20.launcher2.sdk.** { *; }
-keep class de.mm20.launcher2.plugin.config.** { *; }

# Keep the ContentProvider and Activity (accessed by name from manifest)
-keep class de.mm20.launcher2.plugin.termux.TermuxCommandProvider { *; }
-keep class de.mm20.launcher2.plugin.termux.SettingsActivity { *; }
-keep class de.mm20.launcher2.plugin.termux.BuiltinCommands { *; }
-keep class de.mm20.launcher2.plugin.termux.TermuxCommand { *; }
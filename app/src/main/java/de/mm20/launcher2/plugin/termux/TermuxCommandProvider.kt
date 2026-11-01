package de.mm20.launcher2.plugin.termux

import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.util.Log
import de.mm20.launcher2.plugin.config.QueryPluginConfig
import de.mm20.launcher2.plugin.config.StorageStrategy
import de.mm20.launcher2.sdk.PluginState
import de.mm20.launcher2.sdk.base.SearchParams
import de.mm20.launcher2.sdk.files.File
import de.mm20.launcher2.sdk.files.FileProvider

/**
 * FileSearch plugin that returns Termux shell commands as searchable "files".
 *
 * When the user types a query in Kvaesitso's search bar, this plugin returns
 * matching quick commands. Tapping a result launches the command in Termux
 * via the RUN_COMMAND intent.
 *
 * Quick commands are stored as a simple text file in the plugin's data dir:
 * one command per line, format: "label::command"
 *
 * Built-in commands (pkg update, df, top, etc.) are always available
 * unless individually disabled by the user.
 * User-defined commands from settings are merged in.
 */
class TermuxCommandProvider : FileProvider(
    QueryPluginConfig(
        storageStrategy = StorageStrategy.StoreReference,
    )
) {
    companion object {
        private const val TAG = "TermuxPlugin"
        private const val TERMUX_PACKAGE = "com.termux"
    }

    override suspend fun search(query: String, params: SearchParams): List<File> {
        // Read prefs fresh each search so settings changes (toggles, user commands)
        // are reflected immediately without restarting Kvaesitso.
        val ctx = context ?: return emptyList()
        val prefs = ctx.getSharedPreferences("termux_commands", android.content.Context.MODE_PRIVATE)
        val disabledBuiltin = BuiltinCommands.loadDisabled(prefs)
        val userCommands = loadUserCommands(prefs)

        val activeBuiltin = BuiltinCommands.commands.filter { it.label !in disabledBuiltin }
        val allCommands = activeBuiltin + userCommands
        val q = query.lowercase().trim()

        val matches = if (q.isEmpty()) {
            allCommands.take(5)
        } else {
            allCommands.filter { cmd ->
                val label = cmd.label.lowercase()
                val command = cmd.command.lowercase()
                // Prefix match gets priority, then contains, then word-boundary
                label.startsWith(q) ||
                    command.startsWith(q) ||
                    label.contains(q) ||
                    command.contains(q) ||
                    matchesWordStart(label, q)
            }.sortedBy { cmd ->
                // Sort: prefix matches first, then word-start, then contains
                val label = cmd.label.lowercase()
                when {
                    label.startsWith(q) -> 0
                    matchesWordStart(label, q) -> 1
                    label.contains(q) -> 2
                    else -> 3
                }
            }
        }

        return matches.map { cmd ->
            val launchUri = Uri.Builder()
                .scheme("termux-cmd")
                .authority("run")
                .appendQueryParameter("cmd", cmd.command)
                .build()

            File(
                id = "termux::${cmd.label}",
                uri = launchUri,
                displayName = cmd.label,
                mimeType = "text/x-shellscript",
                size = cmd.command.encodeToByteArray().size.toLong(),
                path = "~/# ${cmd.command}",
                isDirectory = false,
            )
        }
    }

    override suspend fun getPluginState(): PluginState {
        val context = context ?: return PluginState.Ready()
        val termuxInstalled = try {
            context.packageManager.getApplicationInfo(TERMUX_PACKAGE, 0)
            true
        } catch (e: Exception) {
            false
        }
        if (!termuxInstalled) {
            return PluginState.SetupRequired(
                Intent(context, SettingsActivity::class.java),
                context.getString(R.string.plugin_state_setup_required)
            )
        }

        // RUN_COMMAND is a signature-level permission of Termux and must be granted
        // once via adb; there is no runtime dialog. Show setup hint until granted.
        if (context.checkSelfPermission("com.termux.permission.RUN_COMMAND") != PackageManager.PERMISSION_GRANTED) {
            return PluginState.SetupRequired(
                Intent(context, SettingsActivity::class.java),
                context.getString(R.string.plugin_state_permission_required)
            )
        }

        return PluginState.Ready()
    }

    private fun loadUserCommands(prefs: android.content.SharedPreferences): List<TermuxCommand> {
        return try {
            val raw = prefs.getString("commands", "") ?: ""
            raw.lines()
                .mapNotNull { line ->
                    val parts = line.split("::", limit = 2)
                    if (parts.size == 2 && parts[0].isNotBlank() && parts[1].isNotBlank()) {
                        TermuxCommand(parts[0].trim(), parts[1].trim())
                    } else null
                }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load user commands", e)
            emptyList()
        }
    }

    /**
     * Check if query matches the start of any word in the label.
     * e.g. "pu" matches "pkg update" (word "update" starts with "pu").
     */
    private fun matchesWordStart(label: String, query: String): Boolean {
        return label.split(" ").any { it.startsWith(query) }
    }
}

data class TermuxCommand(
    val label: String,
    val command: String,
)
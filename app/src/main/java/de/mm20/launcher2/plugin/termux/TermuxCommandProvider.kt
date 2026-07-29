package de.mm20.launcher2.plugin.termux

import android.content.Intent
import android.net.Uri
import android.util.Log
import de.mm20.launcher2.plugin.config.QueryPluginConfig
import de.mm20.launcher2.plugin.config.StorageStrategy
import de.mm20.launcher2.sdk.PluginState
import de.mm20.launcher2.sdk.base.StringPluginProvider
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
 * Built-in commands (pkg update, df, top, etc.) are always available.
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
        private const val TERMUX_RUN_COMMAND = "com.termux.RUN_COMMAND"
    }

    /**
     * Built-in quick commands always available.
     */
    private val builtinCommands = listOf(
        TermuxCommand("pkg update", "pkg update -y && pkg upgrade -y"),
        TermuxCommand("pkg install", "pkg install "),
        TermuxCommand("df", "df -h"),
        TermuxCommand("free", "free -h"),
        TermuxCommand("top", "top -n 1"),
        TermuxCommand("uptime", "uptime"),
        TermuxCommand("ls home", "ls -la ~"),
        TermuxCommand("whoami", "whoami"),
        TermuxCommand("uname", "uname -a"),
        TermuxCommand("date", "date"),
        TermuxCommand("ping google", "ping -c 4 8.8.8.8"),
        TermuxCommand("ifconfig", "ifconfig"),
        TermuxCommand("curl ip", "curl -s ifconfig.me"),
        TermuxCommand("battery", "cat /sys/class/power_supply/battery/capacity"),
        TermuxCommand("ollama list", "ollama list"),
        TermuxCommand("ollama ps", "ollama ps"),
    )

    private var userCommands: List<TermuxCommand> = emptyList()

    override fun onCreate(): Boolean {
        userCommands = loadUserCommands()
        return super.onCreate()
    }

    override suspend fun search(query: String, params: de.mm20.launcher2.sdk.base.SearchParams): List<File> {
        val allCommands = builtinCommands + userCommands
        val q = query.lowercase().trim()

        val matches = if (q.isEmpty()) {
            // No query: return a few suggestions
            allCommands.take(5)
        } else {
            allCommands.filter { cmd ->
                cmd.label.lowercase().contains(q) || cmd.command.lowercase().contains(q)
            }
        }

        return matches.map { cmd ->
            val intent = Intent(TERMUX_RUN_COMMAND).apply {
                setClassName(TERMUX_PACKAGE, "com.termux.app.RunCommandService")
                putExtra("com.termux.RUN_COMMAND_PATH", "/data/data/com.termux/files/usr/bin/sh")
                putExtra("com.termux.RUN_COMMAND_ARGUMENTS", arrayOf("-c", cmd.command))
                putExtra("com.termux.RUN_COMMAND_BACKGROUND", false)
                putExtra("com.termux.RUN_COMMAND_SESSION_ACTION", "0")
            }

            // We encode the launch intent as a URI string.
            // Kvaesitso will use ACTION_VIEW with this URI to open the result.
            // Since Termux uses a service intent (not a data URI), we use a
            // custom scheme and launch via the settings activity as trampoline.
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
        return PluginState.Ready()
    }

    private fun loadUserCommands(): List<TermuxCommand> {
        val context = context ?: return emptyList()
        return try {
            val prefs = context.getSharedPreferences("termux_commands", android.content.Context.MODE_PRIVATE)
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
}

data class TermuxCommand(
    val label: String,
    val command: String,
)
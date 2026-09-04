package de.mm20.launcher2.plugin.termux

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

class SettingsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val prefs = getSharedPreferences("termux_commands", MODE_PRIVATE)

        // Check if launched from our custom URI (termux-cmd://run?cmd=...)
        intent?.data?.let { uri ->
            if (uri.scheme == "termux-cmd" && uri.host == "run") {
                val cmd = uri.getQueryParameter("cmd")
                if (cmd != null) {
                    launchTermuxCommand(cmd)
                    finish()
                    return
                }
            }
        }

        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    val currentCommands = prefs.getString("commands", "") ?: ""
                    var commandsText by remember { mutableStateOf(currentCommands) }
                    var saved by remember { mutableStateOf(false) }
                    var validationErrors by remember { mutableStateOf<List<String>>(emptyList()) }

                    val disabledBuiltin = remember { BuiltinCommands.loadDisabled(prefs) }
                    var disabledState by remember { mutableStateOf(disabledBuiltin) }

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = getString(R.string.settings_title),
                            style = MaterialTheme.typography.headlineSmall
                        )

                        HorizontalDivider()

                        // --- User commands section ---
                        Text(
                            text = getString(R.string.settings_commands),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = getString(R.string.settings_commands_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        OutlinedTextField(
                            value = commandsText,
                            onValueChange = {
                                commandsText = it
                                saved = false
                                validationErrors = validateCommands(it)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 120.dp),
                            placeholder = {
                                Text("df::df -h\npkg i::pkg install neovim")
                            },
                            minLines = 4,
                            isError = validationErrors.isNotEmpty(),
                            supportingText = {
                                if (validationErrors.isNotEmpty()) {
                                    Text(
                                        text = validationErrors.joinToString("\n"),
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        )

                        Button(
                            onClick = {
                                val errors = validateCommands(commandsText)
                                validationErrors = errors
                                if (errors.isEmpty()) {
                                    prefs.edit().putString("commands", commandsText).apply()
                                    saved = true
                                }
                            }
                        ) {
                            Text(getString(R.string.settings_save))
                        }

                        if (saved) {
                            Text(
                                text = getString(R.string.settings_saved),
                                color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }

                        HorizontalDivider()

                        // --- Shell selector ---
                        Text(
                            text = getString(R.string.settings_shell),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = getString(R.string.settings_shell_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        val shells = listOf("sh", "bash", "zsh", "fish")
                        val currentShell = prefs.getString("shell", "sh") ?: "sh"
                        var selectedShell by remember { mutableStateOf(currentShell) }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            shells.forEach { sh ->
                                FilterChip(
                                    selected = selectedShell == sh,
                                    onClick = {
                                        selectedShell = sh
                                        prefs.edit().putString("shell", sh).apply()
                                    },
                                    label = { Text(sh) }
                                )
                            }
                        }

                        // Stay in shell toggle
                        val stayInShell = prefs.getBoolean("stay_in_shell", true)
                        var stayState by remember { mutableStateOf(stayInShell) }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = getString(R.string.settings_stay_in_shell),
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            Switch(
                                checked = stayState,
                                onCheckedChange = {
                                    stayState = it
                                    prefs.edit().putBoolean("stay_in_shell", it).apply()
                                }
                            )
                        }
                        Text(
                            text = getString(R.string.settings_stay_in_shell_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        HorizontalDivider()

                        // --- Built-in commands toggles ---
                        Text(
                            text = getString(R.string.settings_builtin),
                            style = MaterialTheme.typography.titleMedium
                        )

                        BuiltinCommands.commands.forEach { cmd ->
                            val isEnabled = cmd.label !in disabledState
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = cmd.label,
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                                Switch(
                                    checked = isEnabled,
                                    onCheckedChange = { checked ->
                                        disabledState = if (checked) {
                                            disabledState - cmd.label
                                        } else {
                                            disabledState + cmd.label
                                        }
                                        BuiltinCommands.saveDisabled(prefs, disabledState)
                                    }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(24.dp))
                    }
                }
            }
        }
    }

    /**
     * Validate user command format. Returns list of error messages (empty if OK).
     */
    private fun validateCommands(text: String): List<String> {
        val errors = mutableListOf<String>()
        if (text.isBlank()) return errors

        text.lines().forEachIndexed { index, line ->
            if (line.isBlank()) return@forEachIndexed
            val parts = line.split("::", limit = 2)
            if (parts.size != 2) {
                errors.add("Line ${index + 1}: missing '::' separator")
            } else if (parts[0].isBlank()) {
                errors.add("Line ${index + 1}: empty label")
            } else if (parts[1].isBlank()) {
                errors.add("Line ${index + 1}: empty command")
            }
        }
        return errors
    }

    private fun launchTermuxCommand(command: String) {
        val prefs = getSharedPreferences("termux_commands", MODE_PRIVATE)
        val shell = prefs.getString("shell", "sh") ?: "sh"
        val stayInShell = prefs.getBoolean("stay_in_shell", true)
        val shellPath = "/data/data/com.termux/files/usr/bin/$shell"
        val shellArgs = if (stayInShell) {
            arrayOf("-c", "$command; exec $shell")
        } else {
            arrayOf("-c", command)
        }
        val intent = Intent("com.termux.RUN_COMMAND").apply {
            setClassName("com.termux", "com.termux.app.RunCommandService")
            putExtra("com.termux.RUN_COMMAND_PATH", shellPath)
            putExtra("com.termux.RUN_COMMAND_ARGUMENTS", shellArgs)
            putExtra("com.termux.RUN_COMMAND_BACKGROUND", false)
            putExtra("com.termux.RUN_COMMAND_SESSION_ACTION", "0")
        }
        try {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                startForegroundService(intent)
            } else {
                startService(intent)
            }
        } catch (e: Exception) {
            Log.e("TermuxPlugin", "Failed to launch Termux command", e)
            Toast.makeText(this, getString(R.string.error_launch_failed, e.message), Toast.LENGTH_LONG).show()
        }
    }
}
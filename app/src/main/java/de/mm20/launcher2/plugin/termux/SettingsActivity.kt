package de.mm20.launcher2.plugin.termux

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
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
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 120.dp),
                            placeholder = {
                                Text("df:::df -h\npkg i:::pkg install ")
                            },
                            minLines = 4
                        )

                        Button(
                            onClick = {
                                prefs.edit().putString("commands", commandsText).apply()
                                saved = true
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

                        Text(
                            text = "Built-in commands:\n" +
                                "pkg update, df, free, top, uptime, ls home, whoami, uname, date, ping google, ifconfig, curl ip, battery, ollama list, ollama ps",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(24.dp))
                    }
                }
            }
        }
    }

    private fun launchTermuxCommand(command: String) {
        val intent = Intent("com.termux.RUN_COMMAND").apply {
            setClassName("com.termux", "com.termux.app.RunCommandService")
            putExtra("com.termux.RUN_COMMAND_PATH", "/data/data/com.termux/files/usr/bin/sh")
            putExtra("com.termux.RUN_COMMAND_ARGUMENTS", arrayOf("-c", "$command; exec sh"))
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
        }
    }
}
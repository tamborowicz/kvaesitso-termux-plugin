package de.mm20.launcher2.plugin.termux

/**
 * Single source of truth for built-in quick commands.
 * Both TermuxCommandProvider and SettingsActivity reference this.
 */
object BuiltinCommands {

    val commands: List<TermuxCommand> = listOf(
        // `pkg` does not accept -y for update; pass it only to upgrade.
        TermuxCommand("pkg update", "pkg update && pkg upgrade -y"),
        TermuxCommand("df", "df -h"),
        TermuxCommand("free", "free -h"),
        TermuxCommand("top", "top -n 1"),
        TermuxCommand("uptime", "uptime"),
        TermuxCommand("ls home", "ls -la ~"),
        TermuxCommand("whoami", "whoami"),
        TermuxCommand("uname", "uname -a"),
        TermuxCommand("date", "date"),
        TermuxCommand("ping google", "ping -c 4 8.8.8.8"),
        TermuxCommand("ip addr", "ip addr"),
        TermuxCommand("curl ip", "curl -s ifconfig.me"),
        // Extract just the numeric percentage (termux-battery-status JSON or sysfs fallback).
        TermuxCommand("battery", "termux-battery-status 2>/dev/null | grep -o '\"percentage\":[0-9]*' | grep -o '[0-9]*' || cat /sys/class/power_supply/battery/capacity 2>/dev/null"),
        TermuxCommand("ollama list", "ollama list"),
        TermuxCommand("ollama ps", "ollama ps"),
    )

    /**
     * Labels of built-in commands that the user has disabled.
     * Stored in SharedPreferences as a comma-separated set.
     */
    fun loadDisabled(prefs: android.content.SharedPreferences): Set<String> {
        val raw = prefs.getString("disabled_builtin", "") ?: ""
        return if (raw.isBlank()) emptySet() else raw.split(",").toSet()
    }

    fun saveDisabled(prefs: android.content.SharedPreferences, disabled: Set<String>) {
        prefs.edit().putString("disabled_builtin", disabled.joinToString(",")).apply()
    }
}
# Kvaesitso Termux Plugin

A [Kvaesitso](https://github.com/MM2-0/Kvaesitso) launcher plugin that integrates
with [Termux](https://github.com/termux/termux) -- search and run shell commands
directly from the launcher's search bar.

## What it does

- Adds a **FileSearch** plugin that returns shell commands as search results
- Type "df", "top", "pkg update", "ollama list" etc. in Kvaesitso's search bar
- Tap a result to execute the command in Termux
- 16 built-in quick commands
- Add your own custom commands in the plugin settings
- Toggle individual built-in commands on/off
- Smart search: prefix match > word-start match > contains match

## Built-in commands

```
pkg update, pkg install, df, free, top, uptime, ls home,
whoami, uname, date, ping google, ifconfig, curl ip,
battery, ollama list, ollama ps
```

Each built-in command can be individually enabled or disabled in the plugin settings.

## Requirements

- [Kvaesitso](https://github.com/MM2-0/Kvaesitso) launcher (F-Droid or MM20 repo version)
- [Termux](https://github.com/termux/termux) installed
- Android 8.0+ (API 26+)

## Build

```bash
./gradlew assembleDebug
```

Output: `app/build/outputs/apk/debug/app-debug.apk`

Or build via GitHub Actions (fork this repo, push, download the artifact).

## Install

1. Build or download the APK
2. Install it: `pm install -r app-debug.apk` or tap the APK
3. Open Kvaesitso Settings > Plugins
4. Find "Termux integration" and enable it
5. Grant the permission when prompted
6. Enable "File search" in search settings if not already enabled
7. Type a command name in the search bar

## Custom commands

Open the plugin settings (Settings > Plugins > Termux integration > gear icon)
and add commands, one per line, in format:

```
label::command
```

Examples:
```
myip::curl -s ifconfig.me
git pull::cd ~/projects/myrepo && git pull
backup::tar czf ~/backup.tar.gz ~/.config
```

The settings screen validates the format as you type and shows error messages
for lines with missing `::` separators or empty labels/commands.

## How it works

The plugin registers as a `FileSearch` ContentProvider with Kvaesitso's plugin
system. When the launcher queries for search results, the plugin returns matching
commands as `File` objects with a custom `termux-cmd://` URI scheme. Tapping a
result opens the plugin's SettingsActivity as a trampoline, which forwards the
command to Termux via the `RUN_COMMAND` service intent.

If the Termux launch fails (e.g. missing permission, Termux uninstalled), a toast
message is shown with the error details.

## License

Apache License 2.0
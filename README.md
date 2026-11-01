# Kvaesitso Termux Plugin

A [Kvaesitso](https://github.com/MM2-0/Kvaesitso) launcher plugin that integrates
with [Termux](https://github.com/termux/termux) -- search and run shell commands
directly from the launcher's search bar.

## What it does

- Adds a **FileSearch** plugin that returns shell commands as search results
- Type "df", "top", "pkg update", "ollama list" etc. in Kvaesitso's search bar
- Tap a result to execute the command in Termux
- 15 built-in quick commands
- Add your own custom commands in the plugin settings
- Toggle individual built-in commands on/off
- Smart search: prefix match > word-start match > contains match

## Built-in commands

```
pkg update, df, free, top, uptime, ls home,
whoami, uname, date, ping google, ip addr, curl ip,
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

1. Build or download the APK.
2. Install it via `adb` or by tapping the APK in a file manager:
   ```bash
   adb install -r app-debug.apk
   ```
3. Open Kvaesitso Settings > Plugins.
4. Find "Termux integration" and enable it.
5. Enable "File search" in search settings if it is not already enabled.
6. Type a command name in the search bar.

### Termux permission setup

The plugin needs the `com.termux.permission.RUN_COMMAND` permission to start commands in Termux. Termux does **not** show a runtime permission dialog for this permission.

1. In Termux, ensure `~/.termux/termux.properties` contains:
   ```properties
   allow-external-apps=true
   ```
   Then restart Termux.
2. Grant the permission once from a PC connected via USB debugging:
   ```bash
   adb shell pm grant de.mm20.launcher2.plugin.termux com.termux.permission.RUN_COMMAND
   ```
   The grant survives reinstalls of the plugin.

### Updating the plugin

APKs built by GitHub Actions are signed with an ephemeral debug key that changes every run. If you installed a locally signed build, updating from a CI artifact will fail with `INSTALL_FAILED_UPDATE_INCOMPATIBLE`. To update:

- uninstall the old plugin and install the new one, or
- keep a single local `debug.keystore` and build locally.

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

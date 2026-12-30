<p align="center"><img src="docs/brand/repeato-logo.svg" width="96" alt="Repeato logo"></p>

# Repeato

A desktop macro recorder and player for Windows (and Linux/X11) — record mouse and keyboard
input once, replay it as many times as you like.

![Tests](https://github.com/Danielos-code/repeato/actions/workflows/test.yml/badge.svg)
![License](https://img.shields.io/badge/license-MIT-blue.svg)
![Java](https://img.shields.io/badge/java-21-orange.svg)
![Platform](https://img.shields.io/badge/platform-Windows%20%7C%20Linux%20(X11)-lightgrey.svg)

<p align="center"><img src="docs/screenshots/demo.gif" alt="Recording and replaying a macro with Repeato"></p>

## Features

- **Record & replay** mouse movement, clicks (incl. double-click and drag), scrolling, and
  keyboard input (single keys, held keys, key combinations, and raw text) — captured with
  global input hooks, so the window doesn't need focus.
- **Playback control** — adjustable speed (0.25x–5x), fixed or infinite repeat count, pause
  between runs, global pause/resume and emergency-stop hotkeys, dry-run mode, and a start
  countdown.
- **Emergency-stop with cleanup** — held keys and mouse buttons are always released on stop,
  on error, and via a shutdown hook, so a macro can never leave `Ctrl` or a mouse button stuck
  system-wide.
- **Step editor** — inspect, edit, reorder, or delete individual recorded steps before saving.
- **Click screenshots** — an optional thumbnail captured right before each click, so you can
  see what a step actually clicked on.
- **Scheduling** — run a macro once, daily, or weekly, with a warning window before it fires
  and safe handling of missed runs.
- **Autostart** — register Repeato to start with Windows or Linux, optionally minimized to
  the system tray.
- **Human-editable storage** — every macro is a plain JSON file under `~/.repeato/macros/`,
  organized into folders as categories. No database, no index file — the filesystem is the
  single source of truth, and files can be hand-edited.

## Screenshots

The user interface is in German.

![Main window: macro tree by category, recorded steps, and playback controls](docs/screenshots/main-window.png)
*Main window — macros grouped by category on the left, the recorded steps of the selected
macro on the right, playback controls (speed, repeats, dry-run, screenshots) on top.*

| Step editor | Scheduling | Settings (dark theme) |
|---|---|---|
| [![Editing a single recorded step](docs/screenshots/step-editor.png)](docs/screenshots/step-editor.png) | [![Schedule overview with planned macros](docs/screenshots/schedule.png)](docs/screenshots/schedule.png) | [![Settings dialog with hotkeys in the dark theme](docs/screenshots/settings-dark.png)](docs/screenshots/settings-dark.png) |
| Edit, duplicate, reorder, or delete individual steps. | Run macros once, daily, or weekly; optionally start with Windows. | Configurable global hotkeys for record, play, and stop. |

## Installation

### Windows

Download the latest installer (`Repeato-<version>.exe`) from the
[Releases page](https://github.com/Danielos-code/repeato/releases), double-click, and follow
the installer. It bundles its own Java runtime, so no separate Java installation is required.

> Windows SmartScreen may warn about the installer because it isn't code-signed. Click
> "More info" → "Run anyway" to proceed.

### Linux (Ubuntu/Debian)

Download `repeato_<version>_amd64.deb` from the
[Releases page](https://github.com/Danielos-code/repeato/releases) and install it:

```bash
sudo apt install ./repeato_<version>_amd64.deb
```

Repeato then appears in the application menu. Like the Windows installer, the package
bundles its own Java runtime. Uninstall with `sudo apt remove repeato`; your macros in
`~/.repeato/` are kept.

> Recording and playback need an **Xorg session**. Wayland blocks global input for other
> programs, so under Wayland the window opens but cannot record or play back (Repeato shows a
> warning on startup). On Ubuntu, log out and pick "Ubuntu on Xorg" via the gear icon on the
> login screen.

### From source

Requires JDK 21+ and Maven.

```bash
mvn package
java -jar target/repeato-*.jar
```

To build a Windows installer yourself (on Windows, with the
[WiX Toolset v3](https://wixtoolset.org/) installed):

```powershell
mvn -DskipTests package
# only the fat JAR goes into the package, not the rest of target/
New-Item -ItemType Directory -Force target\jpackage-input | Out-Null
Copy-Item target\repeato-0.4.0.jar target\jpackage-input\
# slim runtime: only the JDK modules listed in packaging/runtime-modules.txt
$modules = ((Get-Content packaging\runtime-modules.txt) -notmatch '^\s*(#|$)') -join ','
jpackage --type exe --input target\jpackage-input --main-jar repeato-0.4.0.jar `
  --add-modules $modules `
  --jlink-options "--strip-native-commands --strip-debug --no-man-pages --no-header-files --include-locales=de,en" `
  --main-class org.repeato.Main --name Repeato --app-version 0.4.0 `
  --vendor "Repeato" --description "Macro recorder and player" `
  --dest target\installer --win-shortcut --win-menu --win-menu-group "Repeato" `
  --win-dir-chooser --win-per-user-install --license-file LICENSE `
  --icon packaging\repeato.ico
```

To build the Linux `.deb` yourself (needs `dpkg-deb` and `fakeroot`, both part of a
standard Ubuntu install):

```bash
packaging/build-deb.sh    # → target/installer/repeato_<version>_amd64.deb
```

`jpackage` always builds for the OS it runs on, so the Windows installer must be built on
Windows and the `.deb` on Linux.

Both packages bundle a trimmed Java runtime with only the modules listed in
`packaging/runtime-modules.txt`. CI and `build-deb.sh` run `packaging/check-modules.sh`, which
fails if the code starts using a JDK module that is missing from that list.

### Creating a release

1. Set the new version in `pom.xml` (and in the Windows command above) and merge to `master`.
2. Tag that commit and push the tag:

   ```bash
   git tag v<version> && git push origin v<version>
   ```

3. `.github/workflows/release.yml` runs the tests, builds the `.deb` and creates a **draft**
   release with the package attached. It fails if the tag doesn't match the version in `pom.xml`.
4. Test the package, attach the Windows installer by hand, then publish the draft on GitHub.

## Architecture

The core has no dependency on Swing, JNativeHook, or `java.awt.Robot` — those live entirely
behind two small interfaces, `InputSource` (recording) and `InputSink` (playback), each with
exactly one platform-specific implementation. This keeps the recorder, compactor, store,
player, and scheduler testable with plain JUnit, with no display or OS input hooks required —
`mvn test` runs headless in CI-style environments.

A few decisions that keep the core correct and testable:

- **Action types are an open registry, not a fixed enum.** Jackson resolves new action types
  polymorphically via a `type` field, so the JSON format stays backward-compatible as new
  action types are added.
- **Adapters translate, they don't decide.** Every decision (what counts as a click, when to
  suppress an echoed event, when to release a stuck modifier) lives in the core; adapters
  (Swing UI, JNativeHook, Robot) only translate between the core and the OS.
- **Time is injectable.** The player and scheduler run against a pluggable clock, so tests
  don't have to wait out real macro delays or scheduled times.
- **Self-echo suppression.** The recording hook also sees the events the player itself sends
  during a run — those are filtered out so a macro can't trigger its own emergency-stop or
  record itself.

## Tech stack

| | |
|---|---|
| Language | Java 21 |
| Build | Maven |
| UI | Swing + [FlatLaf](https://www.formdev.com/flatlaf/) |
| Global input hooks | [JNativeHook](https://github.com/kwhat/jnativehook) |
| Native monitor geometry (Windows) | [JNA](https://github.com/java-native-access/jna) |
| UI element recognition (Linux, AT-SPI) | [dbus-java](https://github.com/hypfvieh/dbus-java) |
| Serialization | Jackson (`jackson-databind`, `jackson-datatype-jsr310`) |
| Logging | SLF4J + Logback |
| Testing | JUnit 5, JaCoCo (branch coverage) |
| Packaging | Maven Shade (fat JAR), `jpackage` + WiX (Windows installer), `jpackage` (Linux `.deb`) |

## Development

```bash
mvn test                                   # all tests
mvn test -Dtest=CompactorTest              # a single test class
mvn package                                # build the executable fat JAR
mvn verify                                 # tests, JAR and PMD lint (same as CI)
```

Development follows TDD with branch-coverage tracking (`target/site/jacoco/index.html` after
`mvn test`). Code that talks to real OS input, a real screen, or a real filesystem clock is
covered by fake/logging implementations wherever practical; the handful of adapters that
genuinely need a live graphical session or real hardware (global hooks, `Robot`) are verified
manually — see `docs/PROGRESS.md` for the manual acceptance checklist.

## Data storage

Macros live as JSON files under `~/.repeato/macros/`. Subfolders are categories. The file
name is the macro's identity — there's no separate `name` field and no index to keep in
sync — so macros can be renamed, moved, or edited directly in a text editor without breaking
anything.

## License

[MIT](LICENSE)

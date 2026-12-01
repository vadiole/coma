Coma: locks the whole phone for a chosen time through the system lock screen; a lock can be paused for a few minutes behind a 3 s hold and ended early after a wait, unless Strict locks is on. Spec: [docs/SPEC.md](docs/SPEC.md); the product doc it derives from wins where they disagree.

Main features:
- Welcome: one value screen on first run. Setup is not a screen of its own: the first Lock tap walks only the missing blocking requirements from `session/Readiness.kt` (screen lock, device admin, notifications, notifications on the lock screen, background use), "1 of 2", then goes straight to Undo. Every return from Settings or a dialog re-routes.
- Start: total time locked as the title (counts up after a lock with a "+1 h 35 min" pill), pause level as a connected button group (Any time, Hourly, 3 times, None; levels are data in `session/Presets.kt`), duration on the `DurationRoller`, and one card at most (the last lock was off or ended early, locking turned off, the full-screen timer offer). Settings: Strict locks, Full-screen timer, Uninstall app, Privacy policy, Rate, Send feedback.
- Undo: a 5 s countdown after Lock (10 s for None or 8 h and longer, longer when the system's "Time to take action" asks), from Start or a widget; "Locking until 07:00" for a lock until a time.
- The lock: Device Admin `lockNow()` plus a foreground service that relocks every unlock outside a pause. The lock UI is always dark: emergency pause (sheet with a 3 s hold, then the PIN), Pause ready, Paused with Lock now, End early with a wait (removed by Strict locks), and the end screen (cookie shape with the time locked and Done).
- Notification and widgets: `SessionNotification` mirrors the lock screen (MetricStyle Live Update on 37+, promoted standard template on 36.1, custom RemoteViews on 31–36). Widgets in `widget/`: Lock (one resizable widget, forms by size, configurable for the last used time, a set time or until a time), Presets (up to four locks) and Total; every number is a `TextClock` or `Chronometer`. A widget start opens Undo; during a lock every tap opens the lock screen. Quick Settings tile in `session/LockTile.kt`.
- Design: the HTML prototype `docs/ui-draft/index.html` (v4) is the truth for every screen, string and motion; [docs/DESIGN.md](docs/DESIGN.md) says how to read it, the decisions, platform facts and the "Deviations" of the build. Product rules: [docs/SPEC.md](docs/SPEC.md). Engine decisions: [docs/ENGINE.md](docs/ENGINE.md).

## Project

- UI: Views in Kotlin, no XML layouts except widget and notification `RemoteViews`, no AppCompat, no Material library, no Compose. One component kit, `ui/kit`, Material 3 Expressive values brought over from bugged (`~/Projects/bugged/app/src/main/kotlin/vadiole/bugged/ui/`): tokens `Colors` (dynamic, plus `Colors.lock` for the always-dark lock), `Type`, `Shapes`, `Motion`; `Nav`/`Back`/`Destination` (back stack with predictive back; sheets are routes), `Screen`, `Scaffold`/`Actions`, `Sheet`, `TopBar`, `ActionButton`, `IconButton`, `ListGroup`/`ListRow`, `Toggle`, `ButtonGroup`, `Card`, `StepList`, `Link`, `HoldButton`, `Badge` (cookie shapes), `FitText`, `DurationRoller` (+ flick rounding and accessible steps in `DurationSteps`, unit tested) and `Haptics`. Build screens only from kit components; fix or extend the kit rather than adding a one-off in a screen. `ui/common` holds only `Format` (times, durations, spoken text), `Copy.endCause` and the activity transitions (`startCut`, `finishWith`).
- Screens: `ui/welcome`, `ui/setup` (steps and per-maker `Guides`), `ui/start` (Start, the Keep the app running and Full-screen timer sheets), `ui/settings`, `ui/undo`, `ui/lock` (lock screen, its sheets, `HeroText`, the end shape `KeptShape`, and `LockHost`, the controller both activities share). Two activities, split by phone state: `MainActivity` is the app whenever the phone is unlocked, Welcome, Setup, Start, Settings, Undo and their sheets on one `Nav`, plus the lock UI as a `LockHost` layer on top during a lock, pause, end-early wait or end screen (200 ms fade in, 300 ms out, window and bar colours switch at the midpoint); `LockActivity` hosts the same `LockHost` only over the keyguard (showWhenLocked), started by the engine, notification, keyguard widgets or the tile while the keyguard is up. No trampolines: unlocked entries land in `MainActivity`'s own window. `WidgetConfigActivity` configures the Lock and Presets widgets with the same kit.
- Placeholder links the owner must confirm (privacy policy, Play listing, feedback email) are constants in `ui/settings/SettingsScreen.kt`.
- Screens read the engine and never recompute rules: `ComaApp.engine.route()` decides what to show (`Route`: Welcome, Start, Undo, Lock, Ended; `showsLock` means the lock UI: `LockActivity` over the keyguard, `MainActivity`'s lock layer otherwise), `engine.state()` is the `LockState` read model, listeners via `SessionStore.Listener`. Every entry point (launcher, notification, widgets, tile) goes through `route()`. Intent extras between surfaces: `SessionNotification.EXTRA_PAUSE` (lock screen opens with the pause sheet), `SessionNotification.EXTRA_GUIDE` (Keep the app running sheet), `WidgetViews.EXTRA_PLAN` (arm that plan and show Undo), `MainActivity.EXTRA_FROM_LOCK` (Done over the keyguard, no splash exit).
- Modules: single `:app`. minSdk 31, targetSdk 37.
- Architecture: `SessionEngine` and `SessionStore` are app-scoped singletons on `ComaApp`; `Session.resolve` is the single source of truth for time and is unit tested in `SessionTest`, routing in `RouteTest`.
- State lives in device-protected storage; the app is `directBootAware`.
- `Tuning.kt` exists per build type: debug has a 1 min minimum lock, a 5 minute hour window, 1 min pauses as in release and a 1 min end-early wait (release: 5 min, 1 h, 1 min, 5 min).
- `CrashGuard` ends a lock after 3 crashes in 10 minutes; `Session` counts the time the phone was off from the last checkpoint's wall clock, takes the earlier end when the clock changed during the lock (a lock errs early, never late), and keeps the end trusted before a reboot when the clock comes back behind the last checkpoint. Gaps when Android stopped Coma come from `getHistoricalProcessExitReasons` (`Interruptions`); on 35+ a force stop ends the lock.
- Debug hooks (src/debug; no-ops in release):
  - Catalog of every kit component and state: `adb shell am start -n vadiole.coma.debug/vadiole.coma.catalog.CatalogActivity` (`--ez lock true` for the lock scheme). `WidgetGallery` renders the real widget RemoteViews on a home grid.
  - Force any engine state: `adb shell am broadcast -a vadiole.coma.debug.STATE -p vadiole.coma.debug --es state <name>`; names and extras in docs/ENGINE.md §4.
  - `DebugGestures` while MainActivity is open: `adb shell am broadcast -a vadiole.coma.debug.GESTURE --ei set 60 --es g "-160:120:fling"` sets the roller and plays a synthetic drag (a spec starting with a negative number is parsed by `am` as an option, so prefix it with `0:8:linear,`; segments `dp:ms:shape`, shape `ease`, `fling`, `linear` or `rest`; negative dp moves the finger toward the start edge, raising the value). `adb shell input swipe` is a poor proxy: its events arrive in bursts, so the release speed reads 0. `--es step Admin` (a blocking `Requirement` name), `KeepRunning`, `FullScreenTimer`, `Settings` or `maker:samsung` shows that screen; `--ez catalog true` opens the catalog.
- Lint runs with warnings as errors. Disabled globally: `ViewConstructor`, because every view is built in code and none is inflated from XML, and `StaticFieldLeak`, because `ComaApp.engine` holds only the application context. Version checks (`GradleDependency`, `NewerVersionAvailable`, `AndroidGradlePluginVersion`, `OldTargetApi`) are off so a build never fails on a release elsewhere.
- Dependencies: none at runtime; JUnit for tests. Inline in `app/build.gradle.kts`.
- No comments or docs in code. Exception: critical info with a link to an issue or source.
- User-visible text in `strings.xml`.

## Commands

```
./gradlew assembleDebug lintDebug testDebugUnitTest testReleaseUnitTest 2>&1 | tee /tmp/gradle-build.log | tail -40
ANDROID_SERIAL=emulator-5554 ./gradlew installDebug && adb -s emulator-5554 shell am start -n vadiole.coma.debug/vadiole.coma.ui.MainActivity
./gradlew assembleAlpha 2>&1 | tee /tmp/gradle-alpha.log | tail -40
```

- The alpha build is the one to share or to test on a phone: release code and timings with R8, installed as `vadiole.coma.alpha`. It shares `src/release/kotlin`.

- After a task or fix, build, install and launch the app, then check `adb logcat` for crashes.
- Test only on an emulator: this app locks the phone it runs on. Pass `-s <emulator-serial>` to every adb command and `ANDROID_SERIAL` to Gradle install tasks. Set a PIN first: `adb -s <serial> shell locksettings set-pin 1111`.
- `adb root` is needed on the emulator for `kill` and `date`. Device Admin can only be turned off in Settings > Security > More security settings > Device admin apps; `dpm remove-active-admin` refuses non-test admins.

## Git

- Work on `develop` and commit to it directly; `master` only receives releases.
- Commit finished, verified work, scoped so the history reads like a changelog. Messages are one line, lowercase, high-level outcome, e.g. `add the settings screen`, `fix crash on rotation`.
- Stage explicit paths; never `git add .` or `git add -A`; don't commit unrelated changes.
- Push or open PRs only on explicit request, or with an explicit ok when it's the only step left.
- PR description: one-sentence outcome, plus risks or critical info.

## Meta

- Suggest reasonable updates to AGENTS.md as the project evolves.

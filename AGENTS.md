Brick: locks the whole phone for a chosen time through the system lock screen; a session can't be ended early, only paused for a few minutes behind a long press. Spec: [docs/SPEC.md](docs/SPEC.md); the product doc it derives from wins where they disagree.

Main features:
- Setup: one step at a time from `session/Readiness.kt` (`Requirement`, read live): blocking steps for each requirement below, then optional steps shown once with "Not now" (Display over other apps, Quick Settings tile, battery optimisation exemption by the direct dialog); skips are remembered, and an interruption brings a skipped battery step back once. Every return from Settings or a dialog re-routes in `onResume`, the result callbacks or window focus.
- Start: duration on the `DurationRoller`, a pause level (Any time, Hourly, 3 times, None) and the rules shown before the first lock. Needs Device Admin, a secure lock screen, notifications shown on the lock screen (the notification is the only way back to the pause control after a relock) and background use not restricted by battery settings.
- Undo: a 5 second window after Start, 10 s for None or 8 h and longer.
- The lock: Device Admin `lockNow()` plus a foreground service that relocks every unlock outside a pause.
- Pause: a 3 second hold on `LockActivity` (shown over the keyguard), then the user's own PIN; levels are a data list in `session/Presets.kt` (code calls a level a preset).
- Home screen widget and notification: built from [docs/SURFACES.md](docs/SURFACES.md). `widget/BrickWidget.kt` builds one `RemoteViews` per reported size (Compact, Row, Tall layouts) from `WidgetFace` (the state to show) and pushes only when that changes; `widget/IdleClock.kt` (pure, unit tested) gives the idle `TextClock` its `GMT±hh:mm` zone and the next refresh. Every number is a `TextClock` or `Chronometer`; idle opens Start, active opens Lock. `SessionNotification` posts the lock notification, the Live Update on 36.1+ and the silent ended-early notice.
- Design: [docs/DESIGN.md](docs/DESIGN.md) defines every screen, value and string; its "Deviations" list records where the build differs. Engine decisions: [docs/ENGINE.md](docs/ENGINE.md).

## Project

- UI: Views in Kotlin, no XML layouts except the widget's `RemoteViews`, no AppCompat, no Compose. `ui/common` holds the kit copied from boing (`Palette`, `Kit`, `Metrics`, `Squircle`, `SpringAnimator`, `PrimaryButton`, `TextButton`, `SegmentedControl`, `SwapText`; keep them diffable against `~/Projects/boing/app/src/main/java/vadiole/boing/ui/common/`) plus Brick's own `DurationRoller` (+ flick rounding and accessible steps in `DurationSteps`, unit tested), `Haptics`, `Text` (a `TextView` that keeps single words off the last line), `Screen`/`Column` (edge-to-edge page: scrolling content, pinned bottom block, inset handling), `Copy` (allowance sentences and lock lines) and `Format` (times, durations, spoken text). Screens live in `ui/setup`, `ui/start`, `ui/undo`, `ui/lock`.
- `ui/kit` is the Material 3 Expressive kit that replaces the boing kit, brought over from bugged (keep the shared files diffable against `~/Projects/bugged/app/src/main/kotlin/vadiole/bugged/ui/`): `Colors` (dynamic, plus `Colors.lock` for the always-dark lock), `Type`, `Shapes`, `Motion`, `Nav`/`Back`/`Destination` (back stack with predictive back), `Sheet`, `Scaffold`/`Actions`, `TopBar`, `ActionButton`, `IconButton`, `ListGroup`/`ListRow`, `Toggle`, `ButtonGroup`, `Card`, `StepList`, `Link`, `HoldButton`. Debug builds have a catalog of every component and state: `adb shell am start -n vadiole.brick.debug/vadiole.brick.catalog.CatalogActivity` (`--ez lock true` for the lock scheme), or `--ez catalog true` on the debug broadcast.
- Two activities: `MainActivity` hosts Setup, Start and Undo, swapping screens with a crossfade and no back stack; `LockActivity` shows over the keyguard and is always dark. Both draw edge to edge and pad by insets themselves (the API 33 emulator does not force edge-to-edge).
- Screens read `BrickApp.engine.state()` (the `LockState` read model) and listen through `SessionStore.Listener`; they never recompute pause rules.
- Modules: single `:app`. minSdk 31, targetSdk 37.
- Architecture: `SessionEngine` and `SessionStore` are app-scoped singletons on `BrickApp`; `Session.resolve` is the single source of truth for time and is unit tested in `SessionTest`.
- State lives in device-protected storage; the app is `directBootAware`.
- `Tuning.kt` exists per build type: debug has a 2 minute hour window and `LONG_PAUSE_MS` / `SHORT_PAUSE_MS` of 45 s / 30 s (release: 5 min / 1 min). The SURFACES open calls are one constant each (`IDLE_WIDGET`, `WIDGET_COLOUR`, `CHIP`, `END_NOTICE`, enums in `Variants.kt`): change the debug value to compare a variant on a device.
- After a lock, Lock Finished and Start show a line for each time Android stopped Brick during it (`Interruptions`, from `getHistoricalProcessExitReasons`, kept in `SessionStore.interruptions` until the next start). Test it with `am force-stop`, a wait over 1 min and opening the app: below 35 it reads as a stop, on 35+ as a force stop that ended the lock.
- `CrashGuard` ends a lock after 3 crashes in 10 minutes; `Session` counts the time the phone was off from the last checkpoint's wall clock, takes the earlier end when the clock changed during the lock (a lock errs early, never late), and keeps the end trusted before a reboot when the clock comes back behind the last checkpoint.
- Debug builds have `DebugGestures` (src/debug; a no-op in release): `adb shell am broadcast -a vadiole.brick.debug.GESTURE --ei set 60 --es g "-160:120:fling"` sets the roller and plays a synthetic drag (a spec starting with a negative number is parsed by `am` as an option, so prefix it with `0:8:linear,`; segments `dp:ms:shape`, shape `ease`, `fling`, `linear` or `rest`; negative dp moves the finger toward the start edge, raising the value). `adb shell input swipe` is a poor proxy: its events arrive in bursts, so the release speed reads 0. `--es step Overlay` (any `SetupStep` name) shows that Setup step, and any other value shows Start.
- Lint runs with warnings as errors. Disabled globally: `ViewConstructor`, because every view is built in code and none is inflated from XML, and `StaticFieldLeak`, because `BrickApp.engine` holds only the application context. Version checks (`GradleDependency`, `NewerVersionAvailable`, `AndroidGradlePluginVersion`, `OldTargetApi`) are off so a build never fails on a release elsewhere.
- Dependencies: none at runtime; JUnit for tests. Inline in `app/build.gradle.kts`.
- No comments or docs in code. Exception: critical info with a link to an issue or source.
- User-visible text in `strings.xml`.

## Commands

```
./gradlew assembleDebug lintDebug testDebugUnitTest testReleaseUnitTest 2>&1 | tee /tmp/gradle-build.log | tail -40
ANDROID_SERIAL=emulator-5554 ./gradlew installDebug && adb -s emulator-5554 shell am start -n vadiole.brick.debug/vadiole.brick.ui.MainActivity
```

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

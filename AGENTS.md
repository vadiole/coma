Brick: locks the whole phone for a chosen time through the system lock screen; a session can't be ended early, only paused for a few minutes behind a long press. Spec: [docs/SPEC.md](docs/SPEC.md); the product doc it derives from wins where they disagree.

Main features:
- Start a session: duration, a preset that sets the pause allowance, and the rules shown before the first lock. Needs Device Admin, a secure lock screen and notifications (the notification is the only way back to the pause control after a relock).
- Undo: a 5 second window after Start.
- The lock: Device Admin `lockNow()` plus a foreground service that relocks every unlock outside a pause.
- Pause: a 3 second hold on `LockActivity` (shown over the keyguard), then the user's own PIN; presets are a data list in `session/Presets.kt`.
- Home screen widget: idle opens Start, active opens the session.

## Project

- UI: placeholder stock UI until the new design lands: platform widgets (`TextView`, `Button`, `NumberPicker`, `RadioGroup`, `ProgressBar`) built in Kotlin on `Theme.DeviceDefault(.Light).NoActionBar`, default sizes and colours, no custom drawing, animation or haptics. Each screen is a `ui.common.Page` (vertical `LinearLayout` in a `ScrollView` padded by system-bar insets). Two activities (`MainActivity`: setup, start, undo screens; `LockActivity`: over the keyguard); no XML layouts except the widget's `RemoteViews`, no AppCompat, no Compose.
- Modules: single `:app`. minSdk 31, targetSdk 37.
- Architecture: `SessionEngine` and `SessionStore` are app-scoped singletons on `BrickApp`; `Session.resolve` is the single source of truth for time and is unit tested in `SessionTest`.
- State lives in device-protected storage; the app is `directBootAware`.
- Debug-only timings (1 minute duration, short pauses, a 2 minute Hourly window) live in `src/debug/.../Tuning.kt`; release values in `src/release/.../Tuning.kt`.
- Dependencies: none at runtime; JUnit for tests. Inline in `app/build.gradle.kts`.
- No comments or docs in code. Exception: critical info with a link to an issue or source.
- User-visible text in `strings.xml`.

## Commands

```
./gradlew assembleDebug lintDebug testDebugUnitTest 2>&1 | tee /tmp/gradle-build.log | tail -40
ANDROID_SERIAL=emulator-5554 ./gradlew installDebug && adb -s emulator-5554 shell am start -n vadiole.brick.debug/vadiole.brick.ui.MainActivity
```

- After a task or fix, build, install and launch the app, then check `adb logcat` for crashes.
- Test only on an emulator: this app locks the phone it runs on. Pass `-s <emulator-serial>` to every adb command and `ANDROID_SERIAL` to Gradle install tasks. Set a PIN first: `adb -s <serial> shell locksettings set-pin 1111`.

## Git

- `develop` is the integration branch; never commit to it directly. Branch from an up-to-date `develop`, one branch per scope, named after the request; agree on the name with the user first.
- Commit finished, verified work, scoped so the history reads like a changelog. Messages are one line, lowercase, high-level outcome, e.g. `add the settings screen`, `fix crash on rotation`.
- Stage explicit paths; never `git add .` or `git add -A`; don't commit unrelated changes.
- Push or open PRs only on explicit request, or with an explicit ok when it's the only step left.
- PR description: one-sentence outcome, plus risks or critical info.

## Meta

- Suggest reasonable updates to AGENTS.md as the project evolves.

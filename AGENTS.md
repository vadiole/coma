Coma: an open source Android app that locks the whole phone for a chosen time through the system lock screen.

How a lock goes: Start (choose a duration and an emergency pause level) → Undo (a short countdown with Cancel) → the lock (Device Admin `lockNow()`, and a foreground service that locks again after every unlock outside a pause) → the end screen. A notification, widgets and a Quick Settings tile mirror the lock and start one.

## Code

```
vadiole.coma        ComaApp, MainActivity, LockActivity
  session/          the lock itself: engine, store, service, notification, receivers
  ui/               screens and sheets
  ui/common/        components, tokens (Colors, Type, Shapes, Motion), extensions
  widget/           the Lock, Presets and Total widgets
```

- `session/` owns every rule, in one place. Every way in (launcher, notification, widget, tile) and every screen asks `ComaApp.engine`: `route()` for what to show, `state()` for the lock as it is now.
- `Session.resolve` computes all time and `route()` all routing. A change to either comes with a test in `SessionTest` or `RouteTest`.
- `MainActivity` shows everything while the phone is unlocked, the lock screen included. `LockActivity` shows the lock screen over the keyguard. Both host the lock screen through `LockHost`, so a lock screen change goes there.
- Build screens from `ui/common` components. A missing piece is added there, then used.
- Views in Kotlin. XML layouts only for widget and notification `RemoteViews`.
- Runtime dependencies: none, and no `INTERNET` permission. Both stay that way.
- User-visible text lives in `strings.xml`.
- No comments, except critical info with a link to an issue or source.
- The app is `directBootAware`: state lives in device-protected storage, and code can run before the first unlock.
- `src/debug` holds the debug commands, the catalog and the short `Tuning`. `src/release`, shared by `alpha`, holds the release `Tuning` and a no-op `DebugGestures` with the same API. Change both together.

## Commands

```
./gradlew assembleDebug lintDebug testDebugUnitTest testReleaseUnitTest 2>&1 | tee /tmp/gradle-build.log | tail -40
./gradlew installDebug && adb shell am start -n vadiole.coma.debug/vadiole.coma.MainActivity
./gradlew assembleAlpha 2>&1 | tee /tmp/gradle-alpha.log | tail -40
```

- After a change, build, install and launch the app, then check `adb logcat` for crashes.
- Lint fails the build on a warning.
- Debug timings are short (`Tuning.kt` per build type): a 1 min lock, a 5 min hour window, a 1 min end-early wait.
- `alpha` is the release build (R8, release `Tuning`) installed as `vadiole.coma.alpha`: the build to share.
- `release` signs with `keystore.properties` at the repo root, and with the debug key without it. `alpha` always signs with the debug key.
- Device admin is turned off in Settings > Security > More security settings > Device admin apps; `dpm remove-active-admin` refuses it.

## Debug commands

Debug builds only.

- Every component and state: `adb shell am start -n vadiole.coma.debug/vadiole.coma.catalog.CatalogActivity` (`--ez lock true` for the lock colours).
- Force a lock state: `adb shell am broadcast -a vadiole.coma.debug.STATE -p vadiole.coma.debug --es state <name>`; names in `DebugState.kt`.
- While `MainActivity` is open, open a screen: `adb shell am broadcast -a vadiole.coma.debug.GESTURE --es step <Admin|KeepRunning|FullScreenTimer|Settings>`.
- Drag the duration roller: the same broadcast with `--ei set 60 --es g "0:8:linear,-160:120:fling"`. Segments are `dp:ms:shape`. Start with `0:8:linear,` because `am` reads a spec starting with `-` as an option. Use this instead of `adb shell input swipe`, whose events arrive in bursts, so the release speed reads 0.

## Git

- Work on `develop` and commit to it directly; `master` only receives releases.
- Commit finished, verified work, scoped so the history reads like a changelog. Messages are one line, lowercase, high-level outcome, e.g. `add the settings screen`, `fix crash on rotation`.
- Stage explicit paths.
- Push or open PRs only on explicit request.
- PR description: one-sentence outcome, plus risks or critical info.

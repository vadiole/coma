# Lock engine

Decisions on how Brick keeps the phone locked, from a round of research, two emulator runs (API 31 `sdk_gphone64` on emulator-5556, API 37 `CE2A.260420.019` on emulator-5558) and a documentation and AOSP source review, November 2026. Lab code: branches `lab-api31` and `lab-api37` (`brick-lab-api31/.../Lab.kt`, `brick-lab-api37/.../lab/`). "31" and "37" below mean observed on that emulator; "src" means AOSP main.

Allowed: any normal app API. Out: AccessibilityService, root, adb or Shizuku, Device Owner. Binding: no internet or accounts, the system keyguard stays the lock, calls keep working, faults fail open.

## 1. Target architecture

| Layer | Mechanism |
|---|---|
| Lock | `DevicePolicyManager.lockNow()`, `<force-lock/>` only. Forces PIN, pattern or password on the next unlock (src: `STRONG_AUTH_REQUIRED_AFTER_DPM_LOCK_NOW`), so biometrics and trust agents can't skip a relock. No persistent DPM policy, ever. |
| Detect an unlock | Three triggers into one `enforce()`: `ACTION_USER_PRESENT`; `ACTION_USER_UNLOCKED` (first unlock after boot, where USER_PRESENT lags about 6 s behind the boot broadcasts); and a 200 ms `KeyguardManager.isDeviceLocked()` poll while the screen is on and no pause runs. Going-away to `lockNow` falls from about 620 ms to about 170 ms (37). `enforce()` also runs from `BrickApp.onCreate`, so any process start relocks. |
| Bring Brick's screen in front | 1) Ongoing notification on a silent `IMPORTANCE_DEFAULT` channel, so the default "hide silent notifications" doesn't hide it (src, 31, 37); a promoted Live Update on 36.1+. 2) Quick Settings tile opening `LockActivity` with no bouncer (31, 37). 3) With `SYSTEM_ALERT_WINDOW`: `startActivity(LockActivity)` just before `lockNow()` on every relock, when a pause runs out while the phone is locked (screen off or on the keyguard), once after boot and whenever Brick's process starts behind the lock screen (Android restarting it after a kill), so waking lands on the timer (31, 33, 37). Each path works alone. |
| Stay alive | `specialUse` foreground service, `START_STICKY` (a sticky restart after SIGKILL is allowed to call `startForeground`: 31, 37). Device Admin gives the EXEMPTED standby bucket, a disabled Force stop, no Task Manager Stop and refused `pm suspend` (37). Optional: battery Unrestricted, which exempts background FGS starts (31, 37). |
| Wake on time | `setExactAndAllowWhileIdle(ELAPSED_REALTIME_WAKEUP)` every 10 min and at the end, allowed by `USE_EXACT_ALARM` on 33+ (granted at install, no user toggle) and `SCHEDULE_EXACT_ALARM` on 31–32 (granted by default); it fires in deep Doze within 0.4 s and may start the FGS (31, 37). A live service re-arms it on every tick, so it only fires once the service is gone. If the grant is missing, `setAndAllowWhileIdle`. Every decision is recomputed from `elapsedRealtime` on each event, never from a Handler's uptime. |
| Restore after reboot or kill | Direct-boot-aware receiver: `LOCKED_BOOT_COMPLETED` (FGS up before the first unlock: 31, 37), `BOOT_COMPLETED`, `MY_PACKAGE_REPLACED`, `TIME_SET`, `TIMEZONE_CHANGED`, `LOCALE_CHANGED`, all FGS-start exempt (doc). Plus the watchdog alarm, the tile bind and `LockActivity` restore. |
| Time across a reboot | Wall clock clamped by the last checkpoint, now written also on `SCREEN_OFF`, `ACTION_SHUTDOWN` and each watchdog alarm, and on 33+ bounded by `SystemClock.currentNetworkTimeClock()` stored at start (37: no permission, ignores a faked clock). The off time counts from the checkpoint's wall clock; where the clock was changed during the lock, the earlier end wins, so a lock errs early, never late. A backwards clock alone never ends a lock. |
| Detect damage, tell the person | Before start: block on admin, secure lock, notifications, lock-screen notifications hidden, `isBackgroundRestricted()`. During: crash counter, `getHistoricalProcessExitReasons` plus `setProcessStateSummary`, `ApplicationStartInfo.wasForceStopped()` (35+). After: "Android stopped Brick at 14:32 for 3 min". |
| Always fail open | Session ends on: time, admin lost, screen lock removed, notifications off or hidden from the lock screen, background restriction, 3 crashes in 10 min, corrupt state, `startForeground` throwing anything but the background refusal. During a pause the service checks every 5 s instead of every minute, so a screen lock removed mid-pause ends the lock at once rather than when the pause ends. A force stop on 15+ cancels every alarm (doc) and nothing relocks: accepted. |

## 2. Decision log

| Idea | Verdict | Reason | Evidence |
|---|---|---|---|
| A1 Checkpoint on SCREEN_OFF, SHUTDOWN, watchdog; network-time bound | adopt | Stale `remaining` lets a backwards clock plus reboot run long; network time closes it on 33+ | 37: network clock right with faked wall; 31: SHUTDOWN on `svc power reboot`, not `adb reboot` |
| A1 End the lock on any backwards clock | reject | A free exit during a pause: auto time off, clock back, reboot | skeptic |
| A1 Err early after a reboot when the clock changed during the lock | adopt | The later of the two ends with the checkpoint's `remaining` as the clamp skipped the time the phone was off: with the clock set back and kept across a reboot, a lock ended 18 s late on 31 once the right time returned. Taking the earlier end counts the off time; the cost is that a clock change made during a pause can end the lock early by the shift, which turning off Device Admin in that pause allows anyway | 31; `SessionTest` |
| A2 Re-derive state on every event, not Handler uptime | adopt (mostly in place) | Handler runs on uptime | [Alarms](https://developer.android.com/develop/background-work/services/alarms); emulator never deep-sleeps |
| A3/D3 Exact-alarm watchdog, 10 min, plus at the end | adopt | Restarts a dead service from Doze; current `set` backstop never fires in Doze | 31: 337 ms late; 37: 26 ms, 219 ms after `stop-app`; `set` 163 s late. Engine: 31, forced deep idle, service dead with its restart backed off 30 min after two crashes: alarm 115 ms late, FGS back; grant denied: `setAndAllowWhileIdle` with a 7.5 min window |
| D3 5 min interval | reject | While-idle alarms limited to one per 9 min | [Doze](https://developer.android.com/training/monitoring-device-state/doze-standby) |
| `USE_EXACT_ALARM` on 33+ | adopt, replaces the exact-alarm Setup step | Granted at install, can't be revoked, so the watchdog always works; `SCHEDULE_EXACT_ALARM` stays for 31–32 with `maxSdkVersion=32`, where it is granted by default | 37 at target 37: `granted=true` at install, `canScheduleExactAlarms` true with no user action, `exactAllowReason=policy_permission` |
| `setAlarmClock` | reject | Shows an alarm icon and a fake next alarm in the status bar and on the lock screen, hiding the real one | skeptic |
| A4 Crash-loop failsafe, 3 in 10 min | adopt | After 2 crashes restart waits 30-60 min, session stays stored, unlock stays open | 31: 1 s, 30 min, 60 min; 37: +60 m at 3 |
| A5 Exclude session from backup and device transfer | adopt | `allowBackup=false` alone doesn't stop device transfer at target 31+: it copied the device-protected `session.xml` and `settings.xml`. `dataExtractionRules` excluding `device_sharedpref` from both stops it | 37, local transport with `is_device_transfer=true`: without rules both files measured, with rules none; cloud mode copies nothing |
| A6/D2 `systemExempted` FGS type | reject | The platform accepts it for Brick on 34+, but it buys nothing: background restriction demotes and stops it exactly like `specialUse`, and it has no boot-ban advantage; the type doesn't exist on 31–33 | 37: `startForeground` with the type succeeds (admin, `USE_EXACT_ALARM`, `FOREGROUND_SERVICE_SYSTEM_EXEMPTED`); with `RUN_ANY_IN_BACKGROUND ignore` both a `systemExempted` and the `specialUse` service lost foreground within 10 s and were stopped at 60 s |
| A7 Admin reconcile on start | in place | `settle()` checks `isAdminActive` on every read | code |
| A8 Force stop on 15+ fails open | accept | No API recovers; Force stop is disabled for an admin anyway | 37: `wasForceStopped` true, button greyed |
| A9 `setMaximumTimeToLock`, blocking `onDisableRequested` | reject | A persistent policy outlives a crash or uninstall race and keeps locking; a blocked disable request traps the person | code calls only `lockNow` |
| A10 Pay to quit | reject | Needs payments and accounts, which the product rules out, and makes leaving a lock depend on money | product doc |
| B1 `isDeviceLocked` instead of `isKeyguardLocked` | adopt | `isKeyguardLocked` is true 0.5 s before the device locks | 37 |
| B2 Retry a debounced `lockNow` | adopt | A second request within 1 s is dropped today | code |
| B3 `enforce()` from `BrickApp.onCreate` | adopt | A broadcast-started process can't start the FGS and nothing relocks | 31: phone stayed open with process alive |
| `ACTION_USER_UNLOCKED` relock | adopt | First unlock after boot left the phone open 6.3 s | 37; engine: first unlock after reboot, `lockNow` 362 ms (31) and 199 ms (37) after going-away |
| `isDeviceLocked` poll at 200 ms while screen on | adopt | Cuts the unlock window on 37; a cheap backup on 31, where `USER_PRESENT` already lands first; idle while screen off or paused | 37: 140-205 ms; engine, going-away to `lockNow`: 37 102-268 ms by the poll (`USER_PRESENT` at ~600 ms); 31 200-249 ms by `USER_PRESENT`, 5-15 ms after the keyguard hides; 31 with `USER_PRESENT` ignored, the poll relocks 230-275 ms after the keyguard hides |
| B4 Biometrics off after `lockNow` | accept, stated | No flag avoids strong auth for a plain admin | src DPMS |
| B6 Turn off notifications from the keyguard | not a hole on AOSP | Long-press raises the bouncer | 31, 37; One UI unverified |
| B7/D1 Admin as background shield | in place | Bucket 5, Force stop and Stop hidden; not an FGS-start exemption | 31, 37, src ActiveServices |
| B8 Safe mode, Guest, user switcher | accept, stated | Only a Device Owner blocks them; switcher opens from locked QS | 37 |
| B10 Brick Mode / `AutomaticZenRule` | reject | A rule left by a crash is residue; risks calls | skeptic |
| B11 NotificationListener, usage access | reject | Scary grant, detects but can't act | review |
| B14 Opaque SAW overlay over the unlock gap | defer | Blocks the launcher at unlock, but a stuck overlay traps; poll already shrinks the gap | 31 only |
| B15 KeyguardLock, pinning, DO-only DPM, keyguard listeners | reject | Deprecated, exitable or not grantable | 37 permission table |
| C1 Silent `IMPORTANCE_DEFAULT` channel | adopt | LOW is hidden on the keyguard by default; the channel's lock-screen visibility can't be set by the app (37 stores no override), so the content shows through each notification's `VISIBILITY_PUBLIC` | src, 31, 37 |
| C2 Read `lock_screen_show_notifications` in Setup | adopt, plus the channel's own lock-screen visibility | Readable at target 37, follows the setting | 31, 37; engine: 0 blocks start and ends a running lock with `Notifications` on both |
| C4/C5 Immediate FGS display, repost on dismiss | in place | Can't be swiped on the keyguard; repost works | 37 |
| C6 Live Update (promoted ongoing), 36.1+ | adopt, without a short critical text | Pinned and expanded at the keyguard top, status chip; normal permission. The chip already counts down from the notification's chronometer, so no critical text and no per-minute reposts | 37: `PROMOTED_ONGOING`, chip shows a live countdown during a pause; with the promotion appop set to `ignore` (the shade's demote) the next post is plain; `setRequestPromotedOngoing` is 36.1 API (`SDK_INT_FULL`) |
| C7 SAW launch of `LockActivity` on relock and after boot | adopt as optional | Waking lands on the timer; PIN still needed to leave | 31, 37: `BAL_ALLOW_SAW_PERMISSION`; engine: after a relock and after `LOCKED_BOOT_COMPLETED` waking shows `LockActivity` (31, 37); revoked, the plain keyguard shows (31, 37) |
| C7 Relaunch on every `SCREEN_ON` | reject | Makes Brick the face of the keyguard, buries emergency and camera | skeptic |
| C8 `setTurnScreenOn` | reject | Undoes `lockNow`'s screen-off; wake loops | src DPMS |
| C9 `FLAG_KEEP_SCREEN_ON` during hold | reject | Occluding activity already gets the 60 s user timeout | 31, 37 |
| C10 Full-screen intent per relock | reject | On current Android SystemUI wakes the screen for every full-screen intent, so each relock would turn the screen back on; SAW lands on the same timer without waking it. On 31 it doesn't wake, but one path for all levels is simpler | 37: `Waking up ... full_screen_intent` 0.4 s after posting; 31: `LockActivity` launched, screen stayed off |
| C11 Quick Settings tile | adopt | Opens `LockActivity` with no bouncer, no permission | 31, 37; engine: a real tap in the locked shade opens `LockActivity` over the keyguard (31, 37); idle, it opens Start |
| C12 Keyguard widget category | adopt, verify on a device | One attribute; Pixel 16 QPR2+ | [FAQ](https://android-developers.googleblog.com/2025/03/widgets-on-lock-screen-faq.html); 37: provider registered with `widgetCategory=3`, but the phone emulator has no lock-screen widget host, so display and what a tap opens are unverified |
| C13 Unauthenticated notification action | reject | Raises the bouncer | 31, 37 |
| C14 System-sent PendingIntents only | in place | No `MODE_BACKGROUND_ACTIVITY_START_ALLOWED` | 37 |
| C15 Task-hijack opt-in | reject | May break dialer and assistant | BAL doc |
| C16 Overlay showing the countdown on the keyguard | reject | Never visible over the keyguard | 31, 37 |
| D4 Battery Unrestricted | adopt as optional | FGS-start exemption, first step on OEM skins | 31, 37 |
| D4 Direct `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` dialog | adopt as the battery fix, the settings list as fallback | One tap instead of a hunt through settings; the check is `isIgnoringBatteryOptimizations`, read live | 31, 37: the dialog and `IGNORE_BATTERY_OPTIMIZATION_SETTINGS` both resolve and open from outside Settings; allowlisting flips the check on the next read |
| D5 `TIME_SET`, `TIMEZONE_CHANGED`, `LOCALE_CHANGED` in manifest | adopt | Exempt restart points | 37; doc |
| D5 `QUICKBOOT_POWERON` | defer | Unverified OEM action | none |
| D6 Separate service process | reject | Complicates shared storage; service already survives Recents swipe | 37 |
| D9 `isBackgroundRestricted` | adopt: blocks start, ends a lock | Beats admin: FGS demoted, stopped about 70 s later | 31, 37; engine: the service tick ends the lock with `Restricted` 53–57 s after the appop flips (31, 37) |
| D10 Standby bucket warning | defer | Always 5 with admin on AOSP; only useful on OEMs | 31, 37 |
| D11/D12 OEM deep links (Samsung, AutoStarter table) | defer | Unverified per build; ship text hints first | device check |
| D13 Lock in Recents hint | adopt as text | Only user-side fix on Xiaomi, Vivo, Oppo | dontkillmyapp |
| D14 Battery Saver warning | reject | Harmless | 31: alarm 8 ms late |
| D15 Periodic job / WorkManager | reject | Not an FGS exemption, paused in Doze | doc |
| D16 Wake locks, other FGS types, FCM, persistent | reject | Ignored, limited, or not allowed | review |
| D17 Memory limits on 17 | note | 33.5 MB PSS | 37 |
| E1/E4 Exit-reason forensics and honest message | adopt, read on every process start (`BrickApp`), not only the service | Tells a system kill from a user stop; the process summary names the lock, so only exits during it count; gaps under 1 min (sticky restarts) are dropped | 31, 37: reasons 2, 4, 10; engine: a kill with no restart for 2 min records a 131 s gap (31, 37); on 31 the tile bind revived the process in 1 s, so no gap |
| E2 `wasForceStopped` | adopt on 35+, ends the lock as `Stopped` | A force stop cancels alarms, so nothing relocks until the app opens; resuming then would lock a phone the person already freed. Below 35 no force stop is inferred: exit reason 10 also covers app updates and Task Manager Stop | 37: `am force-stop` then opening Brick ends the lock with an 8.8 s record; `am stop-app` (subreason 23) and an update keep it |
| E5 One-minute self-test | defer | Can't catch overnight kills | none |
| E7 Emergency info link | defer | No public intent found | none |
| E8 `BOOT_COUNT` jump logging | reject | Safe-mode boot behaviour untested, log-only | 31 |
| Gap 2, 3 Work profile, Private Space, Find My Device, Auto, watch | defer | Need real devices | none |

## 3. Permissions and Setup impact

The product doc allowed Device Admin only. The owner has since allowed more. Every addition below is optional, and a lock without it is exactly today's lock plus the free fixes.

| Access | Why, for the user | Required | Without it |
|---|---|---|---|
| `SYSTEM_ALERT_WINDOW` ("Display over other apps") | So the timer and the pause show when the phone locks again, not only in the notification. Brick draws nothing over apps. | optional, recommended | Notification and tile remain the ways back |
| `USE_EXACT_ALARM` (33+), `SCHEDULE_EXACT_ALARM` (31–32) | So Brick can restart itself within 10 minutes if Android stops it while the phone sleeps. | automatic, no Setup step | On 31–32 only if the user turns "Alarms & reminders" off: inexact `setAndAllowWhileIdle`, sticky restart, gap until the next wake |
| Battery Unrestricted (`REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` dialog, settings list as fallback) | So battery savers don't stop Brick in the middle of a lock. | optional | Background service starts can be refused |
| `POST_PROMOTED_NOTIFICATIONS` (normal) | Pins the timer at the top of the lock screen on Android 16+. | automatic | Plain DEFAULT notification |
| Quick Settings tile (`BIND_QUICK_SETTINGS_TILE` on our service) | A second way to the timer from the lock screen. | optional, user adds it | Notification only |

Revoking the exact-alarm grant on 31–32 kills the app (doc), and revoking SAW or the battery setting only weakens recovery. None of them can trap anyone. Each is reachable only during a pause, like admin revocation, which already ends the lock.

## 4. Implementation plan

Built: all 13 steps. Setup asks for every requirement through `Readiness`: the blocking checks, then the optional steps 4, 5 and 7 below (step 6 is dropped: `USE_EXACT_ALARM` is granted at install); "Not now" is stored in `skipped`, and an interruption brings a skipped battery step back once (`revived`). Lock Finished and Start show the interruption line from `SessionStore.interruptions`.

Each step is one commit, builds, and runs `assembleDebug lintDebug testDebugUnitTest`. Emulator checks run on API 31 and 37 AVDs with PIN 1111, never emulator-5554 while another workflow holds it.

1. **DEFAULT channel.** `BrickApp.kt` creates a new channel `lock` at `IMPORTANCE_DEFAULT`, silent with no vibration, and deletes `session`. `SessionNotification.kt` uses the new id and posts only when the title, text or chronometer target changes (today it posts about 10 times per relock). Check: run `settings put secure lock_screen_show_silent_notifications 0`, relock, and `uiautomator dump` shows Brick's notification on the keyguard. DESIGN Notification: replace "`IMPORTANCE_LOW`, silent" with "`IMPORTANCE_DEFAULT` with no sound or vibration (LOW is hidden on the keyguard by default)".
2. **Lock-screen notification setting.** `SessionEngine.kt` reads `Settings.Secure` `lock_screen_show_notifications` and treats 0 as hidden. `SetupScreen.kt` uses it to trigger the existing "Hidden on the lock screen" text of step 3. Check: set the key to 0 and Setup shows step 3. Shipped on develop before the engine branch, which also ends a running lock on 0, like notifications turned off.
3. **Time.** `Session.kt` gets `Clock.network: Long?` and `Session.networkEnd`, set at start, with `left = min(…, networkEnd − network)` when both exist. `SessionStore.kt` persists it. `SessionService.kt` checkpoints on `SCREEN_OFF` and `ACTION_SHUTDOWN`. `SessionEngine.now()` catches `DateTimeException`. `SessionTest`: a reboot with the wall clock 2 h back and `remaining` 6 h stale ends at the original end when network time exists, and `left` never exceeds `remaining` without it. SPEC Time: replace the checkpoint list with "…at start, at every pause change, on each service start, `ACTION_SCREEN_ON`, `ACTION_SCREEN_OFF`, `ACTION_SHUTDOWN` and each watchdog alarm" and add "On Android 13+, network time from `SystemClock.currentNetworkTimeClock()` at start bounds the end across reboots."
4. **Relock triggers.** In `SessionEngine.kt`, `isDeviceLocked` replaces `isKeyguardLocked` in `enforce()`, and a dropped debounce posts a retry at `lastLock + 1 s`. `SessionService.kt` adds an `ACTION_USER_UNLOCKED` receiver and a 200 ms poll between `SCREEN_ON` and `SCREEN_OFF` while not paused, calling `enforce(present = true)` when `!isDeviceLocked` and more than 1 s has passed since `lockNow`. `BrickApp.kt` calls `engine.enforce()`. Checks: `logcat` going-away to `lockNow` under 250 ms; the first unlock after `adb reboot` relocks in under 0.5 s; kill the process, send a widget update, and it relocks. SPEC How the lock works step 2: "…listens for `ACTION_USER_PRESENT`, `ACTION_USER_UNLOCKED` and `ACTION_SCREEN_ON`, and while the screen is on and no pause runs polls `isDeviceLocked()` every 200 ms."
5. **Crash guard.** New `session/CrashGuard.kt`, pure: timestamps in, verdict out. `CrashGuardTest` covers it. `BrickApp.kt` installs the uncaught handler, which records crashes as `elapsedRealtime` per boot to device-protected prefs with a synchronous commit; times ahead of now still count, so a clock oddity can only end a lock early. The crash that reaches 3 in 10 min ends the lock with `Fault` itself, since on 31 the system stops restarting the app after 2 quick crashes and `settle()` would not run; `settle()` checks too. The service tick is wrapped and ends with `Fault` on throw. Check: `am crash vadiole.brick.debug` 3 times; the session ends, the notification is gone, Lock shows Finished.
6. **Watchdog and broadcasts.** `AndroidManifest.xml` adds `SCHEDULE_EXACT_ALARM`, and the `EventReceiver` filter adds `TIME_SET`, `TIMEZONE_CHANGED`, `LOCALE_CHANGED` and `SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED`. `SessionEngine.scheduleWake` uses exact while-idle when `canScheduleExactAlarms()`, otherwise `setAndAllowWhileIdle`, every 10 min and at the end, and `onWake()` checkpoints. Check: `appops set … SCHEDULE_EXACT_ALARM allow`, `dumpsys deviceidle force-idle`, `am stop-app`; the service is back and relocks within 10 min. Deny the grant and `dumpsys alarm` shows the fallback. SPEC Permissions: replace the list with "`FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE`, `POST_NOTIFICATIONS`, `POST_PROMOTED_NOTIFICATIONS`, `RECEIVE_BOOT_COMPLETED`, `SCHEDULE_EXACT_ALARM`, `SYSTEM_ALERT_WINDOW`, Device Admin with `<force-lock/>` only. No `INTERNET`, accessibility, usage access, full-screen intents or battery-optimisation request. See docs/ENGINE.md."
7. **Background restriction.** `Session.kt` adds `EndReason.Restricted`. `SessionEngine` adds it to `canStart` and `settle()`. `SetupScreen.kt` gets a blocking step. Check: `cmd appops set vadiole.brick.debug RUN_ANY_IN_BACKGROUND ignore` shows the step, and mid-lock it ends the lock. DESIGN Setup, new step 3b: title "Let Brick run in the background", body "Battery settings restrict Brick, so Android would stop the lock partway. Allow background use to start a lock.", button "Open settings" (App info). SPEC Nobody is ever stuck, add: "Restricting Brick's background use, or three crashes within 10 minutes, ends the session."
8. **SAW relaunch.** `SessionEngine.kt` adds `showLock()`, which calls `startActivity(LockActivity, NEW_TASK)` when `Settings.canDrawOverlays`, before `lockNow()` on unlock-triggered relocks and once on a boot-started service. `SessionService.kt` is touched. Check: `appops set … SYSTEM_ALERT_WINDOW allow`; unlock outside a pause; wake; `dumpsys window | rg mCurrentFocus` shows LockActivity; logcat shows `BAL_ALLOW_SAW_PERMISSION`. Revoke it and the plain keyguard shows with no crash. SPEC step 3: replace "background activity launches are not relied on" with "with Display over other apps granted, every relock and boot also brings `LockActivity` to the front; no path is the only one".
9. **Tile.** New `session/LockTile.kt`, a `TileService` declared in the manifest. Active: `startActivityAndCollapse(PendingIntent)` on 34+, the Intent overload on 31–33. Idle: `unlockAndRun` to Start. `SetupScreen.kt` asks with `requestAddTileService` on 33+. Check: `cmd statusbar add-tile`, a real tap in the locked QS, LockActivity with no bouncer.
10. **Live Update.** On 36+, `SessionNotification.kt` requests promotion with a short critical text of the time left, as in `brick-lab-api37`, plus the manifest permission. Check: `dumpsys notification` shows `FLAG_PROMOTED_ONGOING`; demote it from the shade and the next post is plain.
11. **Optional Setup steps** (exact text below) in `SetupScreen.kt`, `MainActivity.kt` and `strings.xml`. A "Not now" is remembered.
12. **Forensics.** New `session/Interruptions.kt`, pure, turns exit and start records into gaps, tested in `InterruptionsTest`. `SessionService` calls `setProcessStateSummary` and reads AEI and `wasForceStopped` on start. `LockScreen.kt` Finished and `StartScreen.kt` show the line. Check: `kill -9` the pid, wait 2 min, restart, and the line reads the gap.
13. **Backup and widget.** New `res/xml/data_extraction_rules.xml` excludes `device_sharedpref` from cloud backup and device transfer, and the manifest drops `tools:ignore`. `widget_info.xml` gets `widgetCategory="home_screen|keyguard"`.

**DESIGN Setup, optional steps after step 3,** each with PrimaryButton and TextButton "Not now":
- 4 (SAW): "Show the timer when the phone locks again" / "Then the timer and the pause are the first thing you see after every relock, not only in the notification. Android calls this \"Display over other apps\". Brick never draws over your apps." / "Open settings".
- 5 (tile): "Add Brick to Quick Settings" / "Another way to the timer from the lock screen: swipe down and tap Brick." / "Add tile". On 31–32 append "Edit Quick Settings and drag Brick in." and use "Done".
- 6 (alarms): "Let Brick check on itself" / "If Android stops Brick during a lock, it comes back within 10 minutes, even while the phone sleeps. Android lists this as \"Alarms & reminders\". You won't see or hear any alarm." / "Open settings".
- 7 (battery): "Keep Brick running" / "Some phones stop apps to save battery, which can leave the phone unlocked during a lock. Set Brick's battery use to Unrestricted." plus, by manufacturer, "On Samsung, also add Brick to Never sleeping apps." or "On Xiaomi, also turn on Autostart and lock Brick in Recents." / "Open settings".

**Interruption line** (DESIGN Lock Finished and Start, `TEXT_SECONDARY`): "Android stopped Brick at 14:32 for 3 min, so the phone wasn't locked then." When Brick was force stopped: "Brick was force stopped at 14:32, which ended the lock."

## 5. Checked with real-phone defaults

Both emulators set to a Pixel's defaults: `lock_screen_show_silent_notifications=0`, `lock_screen_allow_private_notifications=0`, `doze_always_on=1`, compact lock-screen style (`lock_screen_notification_minimalism=1`, 37), dark and light, and after a reboot before the first unlock. 31 and 37 behaved the same unless noted.

| Integration point | Result |
|---|---|
| Lock notification on the keyguard | Shown in full in dark and light, while other apps' content is redacted; a tap opens `LockActivity` with no PIN, also before the first unlock |
| Live Update (37) | Pinned and expanded at the keyguard top; demoted, it still gets its own row while compact style folds other notifications into the icon pill; status chip counts down during a pause |
| Quick Settings tile | Opens `LockActivity` from the locked shade with no PIN, also before the first unlock (37); idle, it opens Start |
| Overlay launch (SAW) | Relock and boot land on `LockActivity`; without the grant the plain keyguard shows, no crash |
| Boot | Service up before the first unlock; first unlock relocks within 0.4 s |
| Readiness after a grant changes in the background | Every check reads live, so the next read after returning from Settings is current: overlay, battery allowlist, lock-screen setting, background restriction, notifications, tile; "Not now" survives a force stop and is ignored for blocking steps |
| Widget | Provider registered for home and keyguard; not placed on a host here |

Always-on display didn't render on the emulators, so whether the notification shows on AOD is unverified.

## 6. Not verified

- Emulators can't show OEM skins, real deep sleep (A2, stale checkpoints), biometrics after `lockNow`, Guest, safe mode, the keyguard widget host, always-on display, the shade's own Live Update demote toggle (only its appop was set), Pixel's sensitive-content detection, or battery cost.
- Owner device checks, on a Samsung One UI 7/8 and a Xiaomi HyperOS 2/3 phone with a spare PIN, during a 30 min lock:
  1. Notification shows on the keyguard with each lock-screen notification style; long-press asks for the PIN.
  2. Tile opens the timer without the PIN.
  3. With SAW, waking after a relock shows the timer.
  4. Overnight lock: the next morning's interruption line is empty, or names the battery manager.
  5. Force stop and Clear storage are disabled in App info, and the Running services Stop recovers within 10 min.
  6. Fingerprint after a relock, and the time from unlock to relock.
  7. Maximum power saving and Extreme Battery Saver from the locked shade: the lock holds.
  8. Samsung Never sleeping apps and Xiaomi Autostart intents resolve.
  9. Cover screen on a foldable, DeX and Phone Link while locked.
  10. Other apps' keyguard widgets on Pixel 16 QPR2+ and what they open.
- Play: `specialUse` with the video, SAW, exact alarm and Device Admin together on an internal track before release. The malware policy's "don't lock them out" has no consent carve-out, so None for 24 h is the most exposed level.

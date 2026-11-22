# Brick: first release spec

Product doc: `~/Documents/projects-metadata/brick/product.md`. This file resolves its open questions into something buildable. Where the two disagree, the product doc wins and this file is wrong.

## Project

- `vadiole.brick`, single `:app` module, minimal profile: Views written in Kotlin, no XML layouts, no Compose, no AppCompat.
- minSdk 31 (Android 12): widget APIs, system splash, one behaviour set for foreground services and exact alarms. targetSdk and compileSdk are the latest stable.
- Dependencies: none unless one clearly beats writing the code. No coroutines needed; the app is event driven.
- Permissions: `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE`, `POST_NOTIFICATIONS`, `RECEIVE_BOOT_COMPLETED`, plus Device Admin with `<force-lock/>` only. No `INTERNET`, no overlay, no accessibility, no usage access, no exact alarms.
- Locale: English only for now, all text in `strings.xml`.

## How the lock works

The system lock screen is the lock. Brick never replaces it.

1. Starting a session calls `DevicePolicyManager.lockNow()`.
2. A foreground service (`specialUse`) lives for the whole session and listens for `ACTION_USER_PRESENT` and `ACTION_SCREEN_ON`. Every time the phone is unlocked while the session is active and not paused, it calls `lockNow()` again. The check is always "what does the clock say the state is", never a remembered flag.
3. `LockActivity` shows over the keyguard (`showWhenLocked`, declared in the manifest so SystemUI opens it from the lock screen without asking for the PIN). It holds the countdown and the pause control. It is the top activity when the session locks, so waking the phone lands on it. The ongoing notification on the lock screen is the second way in: tapping it opens `LockActivity`. Both must work; background activity launches are not relied on.
4. Pause: completing the long press in `LockActivity` reserves a pause and, 400ms later, calls `requestDismissKeyguard`. The user unlocks with their own PIN, pattern or password. The pause is used up, and runs until `min(unlock + pauseLength, session end)`, only from `ACTION_USER_PRESENT`; if nobody unlocks within 60 s of completion the reservation lapses and the pause is returned. An Hourly pause counts in the hour where the hold completed. When the pause ends the service locks again. The session end never moves.
5. End: the service stops, the notification goes, nothing locks any more. If the user is on `LockActivity` at that moment it shows a quiet finished state.
6. The notification is reposted whenever it is dismissed (`setDeleteIntent`), since foreground-service notifications can be swiped away on Android 14+.

Calls, emergency calls, alarms and whatever else the keyguard offers keep working because nothing covers the keyguard except our own activity, which the user can leave with Home or Back to reach the plain lock screen.

### Observed on the emulator (API 33), overriding the assumptions above

- Only the lock at session start lands on `LockActivity`. After any relock the plain keyguard shows, and the notification is the only way back to the pause control. Notifications are therefore required to start a session, not optional.
- After `lockNow()` the bouncer says "Device locked by admin" and takes only the PIN, pattern or password. Biometrics do not unlock for a pause; the rules must say so.
- A session needs a PIN, pattern or password. Starting is blocked without one, with a link to security settings.
- Leaving the Undo screen counts as Cancel.
- `directBootAware` must be set on each component; on `<application>` alone the boot receiver is not registered.

### Nobody is ever stuck

- The pause allowance is the person's own choice, made before starting and stated in numbers on Start. Within that allowance pause always works. Outside it (Three used up, Sealed, between Hourly windows) the phone stays locked until the end time; calls and emergency calls still work.
- Deactivating Device Admin (possible during a pause) ends the session cleanly. `onDisableRequested` says so in one sentence.
- Turning off Brick's notifications (permission revoked or channel blocked) ends the session, since without them there is no way back to the pause.
- Removing the screen lock or setting it to None or Swipe during a session ends the session, since `lockNow()` would then lock nothing. Opening Brick afterwards shows the missing Setup step.
- Any internal fault (service cannot start, admin missing, corrupt state) fails open: the session ends.
- A session cannot start unless Device Admin is active.

### Time

- A session stores: end as wall clock, end as `elapsedRealtime`, `Settings.Global.BOOT_COUNT` at start, and a checkpoint (wall clock and remaining time) written at start, at every pause change and on each service start and `ACTION_SCREEN_ON`.
- Same boot: `elapsedRealtime` decides. Clock changes do nothing; on `ACTION_TIME_CHANGED` / `ACTION_TIMEZONE_CHANGED` the stored wall-clock end is rewritten from the elapsed one so the shown end time stays true.
- After a reboot: wall clock decides, clamped so the remaining time is never longer than what was remaining at the last persisted checkpoint. A session can end early after clock tampering plus reboot; it can never run long.
- The same rule applies to the pause end.

### Reboot

- State lives in device-protected storage. A direct-boot-aware receiver for `LOCKED_BOOT_COMPLETED` and `BOOT_COMPLETED` restarts the service, so it is already listening when the first unlock happens.
- The service is `START_STICKY` and re-reads state on every start. The app also re-syncs the service whenever any of its components wake (activity, widget update, receiver). Where Android refuses a foreground-service start from the background (`ForegroundServiceStartNotAllowedException`, e.g. a widget update), that is not a fault: it is caught and left to `START_STICKY` and the next allowed wake.
- On every service start, if the session is active, not paused and the keyguard is not locked, it calls `lockNow()` at once, so a late boot receiver or a restart after the service was killed doesn't leave the phone open until the next unlock.

### Edge cases to verify on the emulator, not assume

- An incoming call during a session, and the return to the lock screen after it.
- Whether the global "notifications on lock screen" setting can be read, so Setup can catch it; the channel's own lock-screen visibility can.
- Process death during a session, during a pause, and during Undo.
- Tapping the widget while a session is active opens the session, not Start.

## Product decisions

### Durations

5 minutes to 24 hours. Quick choices: 15 min, 30 min, 1 h, 2 h, 4 h, 8 h, plus a custom control in 5 minute steps. The last used duration and preset are remembered; the first run starts at 15 min and Open. The 24 hour cap is what stops the "21-day session" mistake.

### Presets

A preset is how strong the lock is: how much pausing the person allows themselves. It is a progression, chosen before starting and described on Start in numbers. The hold is the same in every preset, 3 seconds; it is a moment to reconsider, not the barrier, and is never longer than 5 seconds.

| Preset | Pauses allowed | Pause length |
|---|---|---|
| Open | any time | 5 min |
| Hourly | one in each hour of the session | 1 min |
| Three | three in the whole session | 3 min |
| Sealed | none | — |

- Hourly: the session is cut into hours from its start; each hour holds one pause, unused ones do not carry over. A session shorter than an hour has one.
- When no pause is available the lock screen says so as a fact and says when the next one is (Hourly) or that there are none left (Three, Sealed). The hold control is not shown as something that might work.
- Sealed comes from the owner's own description of the progression ("no unlocks at all"). Whether Sealed sessions get a shorter maximum than 24 hours is still open. The preset model keeps adding or removing a preset a one-line change.
- Names and numbers are placeholders for taste; the structure (allowance kind, pause length) is the contract.

Lifting the finger cancels the hold and it starts over. The hold shows its progress and the remaining seconds. During a pause, the notification counts down the pause; a pause can be ended early from the app ("Lock again").

### Undo

5 seconds. After "Lock for …" the app shows a full-screen countdown with one Cancel control; the phone locks when it reaches zero. Nothing is persisted as a session until then, so a process death during Undo means no session.

### Screens

1. **Setup** (first run, and whenever a requirement is missing): screen lock, what Brick does and the one permission and why, then the system Device Admin prompt. Notifications are required; Start is unreachable without them (DESIGN Setup step 3).
2. **Start**: duration, preset, and the rules in plain words: the exact end time, what stays usable (only what is true on every device: calls, emergency calls and the lock screen itself), how pausing works with this preset's numbers. One button, "Lock for …".
3. **Undo**: the 5 second window.
4. **Lock** (`LockActivity`, over the keyguard): time remaining, end time, the hold-to-pause control. During a pause: pause time remaining and "Lock again". After the end: finished.
5. **Widget**: one size, 2×1. Idle: invites locking and opens Start. Active: shows the end time and opens the session. No start happens from the widget itself.

### Design direction

Calm, dark-first, almost empty. One accent at most, large numerals, generous space, no illustrations, no guilt, no celebration. Light and dark themes both supported. Motion is spring based, short, interruptible, and respects the animator duration scale. Haptics mark the start of a hold and its completion. TalkBack, large fonts and RTL work on every screen; the hold-to-pause has an accessible equivalent that keeps the same wait.

## Not doing

Allowlists, payments, internet, accounts, analytics, schedules, app-level blocking, uninstall protection beyond what Device Admin does by itself.

## Still open

- The name: Brick LLC has an app and trademark filings in this category. `applicationId` is fixed once published.
- What each manufacturer's lock screen offers; Start's rules promise only the common denominator until real devices are tested.
- Behaviour under Xiaomi, Samsung, Vivo, Oppo and OnePlus battery managers.
- Play review of the Device Admin and `specialUse` foreground service declarations.

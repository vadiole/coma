# Brick: first release spec

Product doc: `~/Documents/projects-metadata/brick/product.md`. This file resolves its open questions into something buildable. Where the two disagree, the product doc wins and this file is wrong, except for the two owner decisions noted under "Still open".

## Project

- `vadiole.brick`, single `:app` module, minimal profile: Views written in Kotlin, no XML layouts, no Compose, no AppCompat.
- minSdk 31 (Android 12): widget APIs, system splash, one behaviour set for foreground services and exact alarms. targetSdk and compileSdk are the latest stable.
- Dependencies: none unless one clearly beats writing the code. No coroutines needed; the app is event driven.
- Permissions: `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE`, `POST_NOTIFICATIONS`, `POST_PROMOTED_NOTIFICATIONS`, `RECEIVE_BOOT_COMPLETED`, `SCHEDULE_EXACT_ALARM` up to Android 12L and `USE_EXACT_ALARM` from Android 13, `SYSTEM_ALERT_WINDOW`, `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`, Device Admin with `<force-lock/>` only. No `INTERNET`, accessibility, usage access or full-screen intents. See docs/ENGINE.md.
- Locale: English only for now, all text in `strings.xml`.

## How the lock works

The system lock screen is the lock. Brick never replaces it.

1. Starting a session calls `DevicePolicyManager.lockNow()`.
2. A foreground service (`specialUse`) lives for the whole session and listens for `ACTION_USER_PRESENT`, `ACTION_USER_UNLOCKED` (the first unlock after boot, where `USER_PRESENT` arrives about 6 s late) and `ACTION_SCREEN_ON`, and while the screen is on and no pause runs polls `isDeviceLocked()` every 200 ms. Every process start also runs the unlock rule, so a process started by a widget update or broadcast relocks even when the service can't start. Every time the phone is unlocked while the session is active and not paused, it calls `lockNow()` again. The check is always "what does the clock say the state is", never a remembered flag.
3. `LockActivity` shows over the keyguard (`showWhenLocked`, declared in the manifest so SystemUI opens it from the lock screen without asking for the PIN). It holds the countdown and the pause control. It is the top activity when the session locks, so waking the phone lands on it. The ongoing notification on the lock screen is the second way in: tapping it opens `LockActivity`. Both must work; with Display over other apps granted, every relock and boot also brings `LockActivity` to the front; no path is the only one.
4. Pause: completing the long press in `LockActivity` reserves a pause and, 400ms later, calls `requestDismissKeyguard`. The user unlocks with their own PIN, pattern or password. The pause is used up, and runs until `min(unlock + pauseLength, session end)`, only from an unlock: `ACTION_USER_PRESENT`, `ACTION_USER_UNLOCKED`, the 200 ms poll finding `isDeviceLocked()` false, or the keyguard dismiss callback in `LockActivity`, whichever comes first (any other check that finds the phone open during the reservation locks it, and the reservation stays valid, so the next unlock starts the pause); if nobody unlocks within 60 s of completion the reservation lapses and the pause is returned. An Hourly or 3 times pause counts in the hour where the hold completed. When the pause ends the service locks again. The session end never moves.
5. End: the service stops, the notification goes, nothing locks any more. If the user is on `LockActivity` at that moment it shows a quiet finished state. A lock that ends early (a fault, a removed requirement, a force stop) leaves a silent notice that clears itself an hour past the planned end; when notifications are the cause, only the widget says it.
6. The notification is reposted whenever it is dismissed (`setDeleteIntent`), since foreground-service notifications can be swiped away on Android 14+.

Calls, emergency calls, alarms and whatever else the keyguard offers keep working because nothing covers the keyguard except our own activity, which the user can leave with Home or Back to reach the plain lock screen.

### Observed on the emulator (API 33), overriding the assumptions above

- Only the lock at session start lands on `LockActivity`. After any relock the plain keyguard shows, and the notification is the only way back to the pause control. Notifications are therefore required to start a session, not optional.
- After `lockNow()` the bouncer says "Device locked by admin" and takes only the PIN, pattern or password. Biometrics do not unlock for a pause; the rules must say so.
- A session needs a PIN, pattern or password. Starting is blocked without one, with a link to security settings.
- Leaving the Undo screen counts as Cancel.
- `directBootAware` must be set on each component; on `<application>` alone the boot receiver is not registered.

### Nobody is ever stuck

- The pause allowance is the person's own choice, made before starting and stated in numbers on Start. Within that allowance pause always works. Outside it (3 times used up, None, between hour windows) the phone stays locked until the end time; calls and emergency calls still work.
- Deactivating Device Admin (possible during a pause) ends the session cleanly. `onDisableRequested` says so in one sentence.
- Turning off Brick's notifications (permission revoked or channel blocked) or hiding them from the lock screen (channel Secret, Minimized, or Low while silent notifications are hidden; the global lock-screen notifications setting off) ends the session, since without them there is no way back to the pause. Like revoking Device Admin, this is only reachable during a pause. Setup checks the same conditions before Start.
- Removing the screen lock or setting it to None or Swipe during a session ends the session, since `lockNow()` would then lock nothing. With only `<force-lock/>` there is no broadcast for it, so it is caught at the next check: the 60 s tick while awake, screen on, unlock or the pause end. Opening Brick afterwards shows the missing Setup step.
- Restricting Brick's background use in battery settings ends the session and blocks Start (Setup step), since Android then stops the foreground service and its alarms about a minute later and nothing relocks (docs/ENGINE.md D9).
- Any internal fault (service cannot start, admin missing, corrupt state, three crashes within 10 minutes) fails open: the session ends. Android waits 30 to 60 minutes before restarting a service that crashed twice, so a crash loop would otherwise leave a stored lock that nothing enforces.
- A session cannot start unless Device Admin is active.

### Time

- A session stores: end as wall clock, the wall-clock end fixed at start, end as `elapsedRealtime`, `Settings.Global.BOOT_COUNT` at start, and a checkpoint (wall clock and remaining time) written at start, at every pause change, on each service start, `ACTION_SCREEN_ON`, `ACTION_SCREEN_OFF` and `ACTION_SHUTDOWN`, every 60 s while the phone is awake and on every receiver wake.
- Same boot: `elapsedRealtime` decides. Clock changes do nothing; on `ACTION_TIME_CHANGED` / `ACTION_TIMEZONE_CHANGED` the stored wall-clock end is rewritten from the elapsed one so the shown end time stays true.
- After a reboot: wall clock decides, measured from the last persisted checkpoint, so the time the phone was off counts. When the clock was changed during the lock, the earlier of the rewritten end and the end fixed at start is used, and the remaining time is never longer than at that checkpoint. A lock never runs past its end: when the clock can't be trusted, it errs early. Setting the clock back or forward during a pause and rebooting can end the lock early by at most that shift, which is no more than turning off Device Admin during the pause already allows. When the clock after a reboot is behind the last checkpoint (reset to an old date), the time the phone was off can't be known: the remaining time at the checkpoint is kept, and as soon as the clock reaches that checkpoint again (network time, a manual fix) the time left is cut to the end trusted before the reboot.
- The same rule applies to the pause end.
- Nothing that locks depends on a timer: `ACTION_SCREEN_ON`, `ACTION_USER_PRESENT` and the clock check on every wake do it. The wake alarm is exact and fires in Doze (`USE_EXACT_ALARM` on 13+, `SCHEDULE_EXACT_ALARM` on 12 and 12L), every 10 minutes and at the end, so a stopped service comes back while the phone sleeps. Only if the user turns "Alarms & reminders" off on Android 12 can it arrive minutes late; the notification and widget are refreshed the moment the screen turns on.
- On Android 13+, network time from `SystemClock.currentNetworkTimeClock()` at start bounds the end across reboots.

### Reboot

- State lives in device-protected storage. A direct-boot-aware receiver for `LOCKED_BOOT_COMPLETED` and `BOOT_COMPLETED` restarts the service, so it is already listening when the first unlock happens.
- The service is `START_STICKY` and re-reads state on every start. The app also re-syncs the service whenever any of its components wake (activity, widget update, receiver). Where Android refuses a foreground-service start from the background (`ForegroundServiceStartNotAllowedException`, e.g. a widget update), that is not a fault: it is caught and left to `START_STICKY` and the next allowed wake.
- On every service start, if the session is active, not paused and the keyguard is not locked, it calls `lockNow()` at once, so a late boot receiver or a restart after the service was killed doesn't leave the phone open until the next unlock.
- The wake alarm is a `PendingIntent` broadcast, so it survives process death and wakes the CPU. Every receiver wake saves a checkpoint, applies the unlock rule and restarts the service; if the start is refused it posts the notification itself and re-arms the alarm.
- After process death the system restarts the service in about a second, and the restart locks if the phone is open. A force stop has no restart and clears alarms, so nothing locks again until the app is opened or the phone reboots. On Android 15+ the next start reads that it was force stopped and ends the lock at the stop time (`EndReason.Stopped`); below 15 that record doesn't exist and the next start locks again.

### Edge cases to verify on the emulator, not assume

- An incoming call during a session, and the return to the lock screen after it.
- Process death during a session, during a pause, and during Undo.
- Tapping the widget while a session is active opens the session, not Start.

## Product decisions

### Durations

5 minutes to 24 hours, the same maximum for every pause level. Set with one horizontal roller (DESIGN "DurationRoller") in 5 minute steps; a faster drag steps by 15 min or 1 h, so the finger's speed sets the step size, not a mode or a second control. A slow drag always moves by exactly 5 min and never flings, so adjusting is predictable. Stops at 15 min, 30 min, 1 h, 2 h, 4 h, 8 h and 24 h replace the quick choices: a fast fling lands on a stop, a fling at middle speed lands on one when it ends within a step of it and otherwise on a whole hour above 1 h, a tap on a stop jumps there, and stops get their own haptic. No typed entry. The last used duration and pause level are remembered; the first run starts at 15 min and Any time. The 24 hour cap is what stops the "21-day session" mistake.

### Pause levels

A pause level is how strong the lock is: how much pausing the person allows themselves. It is a progression on one axis, the number of pauses, chosen before starting and described on Start in numbers. The hold is the same at every level, 3 seconds; it is a moment to reconsider, not the barrier, and is never longer than 5 seconds. The relock and the end time are also the same at every level. Code keeps calling a level a preset (`session/Presets.kt`).

The lock is cut into hour windows from its start: `ceil(duration / 60 min)` of them, the last one possibly shorter. A lock of an hour or less has one.

| Level (label) | Pause length | Pauses allowed | 45 min / 2 h / 8 h lock |
|---|---|---|---|
| Any time | 5 min | unlimited | unlimited |
| Hourly | 1 min | one in each hour window, unused ones do not carry over; with 3 windows or fewer, 3 at any time | 3 / 3 / 8 |
| 3 times | 1 min | 3 in all, at any time | 3 / 3 / 3 |
| None | none | none | 0 / 0 / 0 |

- A level is four fields: pause length, whether pauses are limited to one per hour window, a total cap (or none), and a floor: below that many windows the hourly limit gives way to that many pauses at any time (Hourly's 3, so it never allows fewer than 3 times). Adding, removing or reordering a level stays a one-line change, and must keep the progression: at every duration each level allows no more pauses than the one before it, and no longer ones.
- 3 times is 3 pauses in the whole lock, at any time, which is the owner's "3 unlocks in total" and what someone needs to fetch an email code twice in five minutes. Hourly keeps one per hour, but a lock of 3 h or less gets 3 at any time, so at every duration it allows at least as many as 3 times. At 3 h or less the two allow the same, Start states the same sentence for both, and Start adds for Hourly that locks over 3 h get one each hour (DESIGN Start). (Until round 3, 3 times was also one per hour window, so a 1 h lock gave one pause under a segment named "3 times".)
- Start, Undo and Lock state the allowance with one sentence per level, count first (DESIGN "Allowance sentence").
- With None, nothing on the lock screen opens the phone; calls and emergency calls are the only way out until the end time. Undo's title says "no pauses" so a remembered None never locks unnoticed.
- When no pause is available the lock screen says so as a fact and says when the next one is (Hourly, 3 times between windows), that all are used (3 times) or that there are none (None). The hold control is not shown as something that might work.
- Labels appear on the segmented control only; everywhere else the numbers are stated (DESIGN Copy rules).

Why this shape. Each level allows no more pauses, and no longer ones, than the level before it, at every duration; the earlier Three (3 pauses of 3 min) allowed more than Hourly in locks under 3 h. Any time is the first-run default because soft commitments are the ones most people take up (Bryan, Karlan and Nelson, "Commitment Devices", Annual Review of Economics 2010; Ashraf, Karlan and Yin, QJE 2006) and most people keep a default ([NN/g, "The Power of Defaults"](https://www.nngroup.com/articles/the-power-of-defaults/)); a 3 s hold before a relock is still real friction, as a short delay alone cut app opens in [Grüning et al., PNAS 2023](https://pmc.ncbi.nlm.nih.gov/articles/PMC9974409). Restrictive lockouts cut use more than warnings but drew the most frustration, mostly from situations people had not foreseen ([Kim et al., "GoalKeeper", IMWUT 2019](https://dl.acm.org/doi/10.1145/3314403), abstract only), so strictness never lengthens the hold. Hourly windows spread pauses evenly, the pattern that beat self-chosen spacing in Ariely and Wertenbroch (Psychological Science 2002). Labels say what happens and never judge, unlike Opal's "No way, I'm hardcore" ([Opal](https://opalapp.com/help/how-can-i-make-opal-foolproof)). None for up to 24 h is stricter than [Freedom's Locked Mode](https://support.freedom.to/en/articles/1802927-locked-mode) and Opal's strictest level, which both keep one early end a week; the 24 h cap for every level is the owner's decision, and Start and Undo state "No pauses" with the end time before it begins. Review evidence: `product-research/brick-unlock-research.md` (47 reviews wanted a stronger lock, 35 an easier one; people needed out for app faults, logistics and setup mistakes, craving 3 times).

Lifting the finger cancels the hold and it starts over. The hold shows its progress and the remaining seconds. During a pause, the notification counts down the pause; a pause can be ended early from the app ("Lock again").

### Undo

5 seconds, or 10 seconds with None or for a lock of 8 h or more, where nothing else gets the phone back from a mistake; longer when the system "Time to take action" setting asks for more. With None the Start button already says "no pauses". After "Lock for …" the app shows a full-screen countdown with one Cancel control; the phone locks when it reaches zero. Nothing is persisted as a session until then, so a process death during Undo means no session.

### Screens

1. **Setup** (first run, and whenever a requirement is missing): screen lock, what Brick does and the one permission and why, then the system Device Admin prompt, notifications (the runtime permission on 13+) shown on the lock screen, and background use not restricted; Start is unreachable without them. Then three optional steps, each shown once with "Not now": Display over other apps, the Quick Settings tile and the battery optimisation exemption. A skipped optional step comes back once when the after-lock line names the problem it would have fixed (Android stopping Brick: the battery step). See DESIGN Setup.
2. **Start**: duration, pause level, and the rules in plain words: the exact end time, what stays usable (only what is true on every device: calls, emergency calls and the lock screen itself), how pausing works with this level's numbers. One button, "Lock for …".
3. **Undo**: the 5 or 10 second window.
4. **Lock** (`LockActivity`, over the keyguard): time remaining, end time, the hold-to-pause control. During a pause: pause time remaining and "Lock again". After the end: finished, with a line for each time Android stopped Brick during the lock, read from the process exit records (ENGINE E1, E2); Start repeats it that day.
5. **Widget**: resizable from 1×1, target 2×1 (docs/SURFACES.md). Idle: when a lock started now would end, on a clock the launcher ticks; opens Start. Locked: the end time and the time left; paused: the pause countdown; both open the session. After a lock it says when it ended, and why if early, until an hour past the planned end or until Brick opens. No start happens from the widget itself.

### Design direction

Calm, dark-first, almost empty. One accent at most, large numerals, generous space, no illustrations, no guilt, no celebration. Light and dark themes both supported. Motion is spring based, short, interruptible, and respects the animator duration scale. Haptics mark the duration roller's steps (thinned at speed, so they never buzz), the start of a hold and its completion. TalkBack, large fonts and RTL work on every screen; the hold-to-pause has an accessible equivalent that keeps the same wait.

## Not doing

Allowlists, payments, internet, accounts, analytics, schedules, app-level blocking, uninstall protection beyond what Device Admin does by itself.

## Still open

- The product doc disagrees with two owner decisions and needs updating by its owner: its goal "Nobody is ever stuck. There is always a free way to reach the phone" does not hold for None, where calls and emergency calls are the only way out (Start and Undo say so before it locks); and its widget line "Starting from the widget goes through the same rules screen" contradicts the widget here, which starts nothing. Until it is updated, this file follows the owner decisions.
- The name: Brick LLC has an app and trademark filings in this category. `applicationId` is fixed once published.
- What each manufacturer's lock screen offers; Start's rules promise only the common denominator until real devices are tested.
- Behaviour under Xiaomi, Samsung, Vivo, Oppo and OnePlus battery managers.
- Play review of the Device Admin and `specialUse` foreground service declarations.

# Coma: product rules

The rules a build must follow, each stated once. Every screen, string and state these rules produce is in the prototype, `docs/ui-draft/index.html` (see DESIGN.md). How the engine enforces them (relock triggers, timekeeping, reboot, fail-open) is in ENGINE.md. The product doc is `~/Documents/projects-metadata/coma/product.md`; where it disagrees with this file, the differences are listed under Open.

Example times assume now is 20:05.

## A lock

- A lock keeps the phone behind the system lock screen from its start until its end time. Every unlock outside an emergency pause is locked again at once. Calls, emergency calls and whatever the lock screen itself offers keep working.
- Duration: 5 min to 24 h, in 5 min steps on Start. The last used duration and pause level are remembered; the first run opens at 1 h and Hourly.
- The end time is fixed when the lock starts. Pauses, restarts, reboots and clock changes never move it later. When the time can't be trusted, the lock ends early, never late (ENGINE "Time across a reboot").
- Unlocking after a relock takes the PIN, pattern or password; fingerprint and face don't work, because `lockNow()` requires strong auth on the next unlock.
- A lock needs, and Coma asks at the first Lock tap for only what is missing, in this order: a screen lock (PIN, pattern or password), device admin, notifications allowed, notifications shown on the lock screen, background use not restricted by battery settings. Each return from Settings or a system dialog reads them again.
- Nothing about a lock counts as started until Undo reaches zero.

## Undo

- Every new lock, from Start or a widget, first shows Undo with Cancel.
- The countdown is 5 s, or 10 s for a lock of 8 h or more or with No emergency pause. When the system "Time to take action" setting asks for longer (`AccessibilityManager.getRecommendedTimeoutMillis`), that wins.
- Cancel, Back or leaving Undo cancels: nothing is saved, and a process death during Undo leaves no lock. Cancel from a Start-launched Undo returns to Start with the same choices.
- At zero the phone locks and the lock screen shows.

## Emergency pause levels

Chosen on Start for each lock. The hold is 3 s at every level.

| Level | Pause length | Pauses |
|---|---|---|
| Any time | 1 min | unlimited |
| Hourly | 1 min | one in each hour window counted from the lock's start; unused ones don't carry over. A lock with 3 windows or fewer gets 3 at any time instead |
| 3 times | 1 min | 3 per lock, at any time |
| None ("No emergency pause") | none | none |

- Levels are data (`session/Presets.kt`). At every duration each level allows no more pauses, and no longer ones, than the level above it.
- Taking a pause: Emergency pause opens a sheet; holding "Hold to pause" for 3 s (lifting starts it over) asks for the PIN. The pause starts at the unlock and runs until unlock + pause length or the lock's end, whichever is first. It counts in the hour window where the hold completed.
- After the hold the PIN is asked at once and the pause starts when it succeeds. Backing out of the PIN shows Pause ready: Unlock asks again, Keep locked gives the pause back, and with no unlock within 60 s of the hold the pause is given back.
- During a pause, Lock now ends it at once; the pause stays used. When a pause ends the phone locks.
- When no pause is available the pause button is disabled and says why: "Next pause at 21:00" (the start of the next hour window, rounded up to the minute), "No pauses left", or "No emergency pause".

## Ending early and Strict locks

- Without Strict locks, End early is on the lock screen in every locked state, except Pause ready, the wait itself, and the last 5 min of a lock. During a pause it ends the pause and starts the wait.
- End early asks to confirm; holding "Hold to end in 5 min" for 3 s starts a 5 min wait shown as Ending early. The phone stays locked during the wait and no emergency pause is offered. Keep locked cancels the wait and the lock goes on as before. When the wait ends, the lock ends early.
- Strict locks, a switch in Settings, off by default, removes End early. Settings is unreachable during a lock, so a change applies from the next lock.
- No setting can stop device admin being turned off during a pause (see below). Copy never says a Strict lock can't be escaped.

## The end of a lock

- At the end time the lock stops locking. The phone keeps its own lock screen; Coma never turns the screen on, sounds or vibrates with the screen off.
- The end screen shows over the lock screen: the time locked and Done. It stays until Done and never times out. The time locked is from the start to the end, pauses included.
- Its top label: none when the person watched it reach zero (the lock screen was showing with the screen on), "Ended at 21:40" whenever it was picked up later, "Ended early" after the wait.
- With the full-screen timer on, the end screen opens at zero, behind the screen-off lock screen. Without it: if the lock screen was on top, it turns into the end screen; otherwise the lock notification becomes "1 h 35 min locked · Ended at 21:40", and its tap opens the end screen.
- Done asks for the PIN if the phone is locked and closes on success; if the PIN is cancelled the end screen stays. Leaving it with Home once the phone is unlocked counts as Done. Done, or opening Coma, removes the notification.
- One confirm haptic plays when the end screen settles, only while it is visible.
- Start then counts its total up and shows the time added ("+1 h 35 min").

## Routing during a lock

- From Undo's zero until the lock ends, every way into Coma (launcher, recents, notification, any widget) opens only the lock screen, during a pause, Pause ready and the wait included.
- Start, Settings and Setup come back after the end screen's Done.
- The lock screen and end screen are always dark.

## Locks until a time

- A Lock widget set to a time (for sleep) locks until the next occurrence of that time. Its Undo reads "Locking until 07:00" and shows the duration.
- The duration is taken at the tap; every other rule (the 24 h cap, Undo length, the last used level) is the same as for a lock set by duration.

## Widgets

- Lock widget: locks for the last used duration (default), a fixed duration or until a time, chosen when it's added and changeable later. Presets widget: up to four locks. A tap that starts a lock opens Undo directly, already counting.
- Total widget: the time locked so far; opens Coma.
- During a lock every widget tap opens the lock screen.
- After the phone stopped Coma and the lock ended early, the Lock and Presets widgets say so until Coma is opened once.

## Full-screen timer

- Optional, a switch in Settings (on by default, effective only with the permission), offered on Start after the first lock ends; "Not now" brings it back once, 5 locks later, with "Don't ask again". Turning it on sends the person to the system "Display over other apps" list.
- With it, waking the phone during a lock shows the lock screen after every relock, at the end of a pause, after a reboot and after Coma is restarted. The notification gets an Emergency pause button, and the end screen opens at zero.
- Without it, the lock screen opens by itself only when the lock starts; afterwards it is one tap on the notification.
- It shows only while a lock runs. Copy never says Coma never draws over other apps: the lock screen can show over the open app for a moment before the relock.

## When the phone stops Coma

- A killed Coma is restarted by the system and locks again; the gap is recorded. After the lock, Start shows "Your last lock was off for 12 min" with Keep the app running.
- A force stop on Android 15+ ends the lock at the stop time (`ApplicationStartInfo.wasForceStopped`). Below 15 nothing locks again until Coma is opened or the phone reboots, and then the lock goes on.
- A lock ended this way, or by a fault, ends early. The person sees it in three places: a notification "Lock ended early at 19:12" with Keep the app running, the widgets (above), and a card on Start with Dismiss and Keep the app running.
- Faults fail open: 3 crashes in 10 min, corrupt state or a service that can't start end the lock early.
- Removing a requirement during a lock (screen lock, notifications or their lock-screen visibility, background use) ends it early; the next Lock tap asks for what is missing.
- Keep the app running opens a sheet: the one-tap "Allow background use" system dialog (`ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`), then the maker's manual steps (Samsung, Xiaomi) and a link to dontkillmyapp.com. The steps show no done state, because most of these settings can't be read. Coming back from the system dialog with background use allowed moves on: to the maker's steps, or closes the sheet when there are none. If it was declined, or was already allowed when the sheet opened, the sheet shows the matching buttons without saying so. Manual steps end with Done.

## Device admin turned off

- Device admin can only be turned off in system Settings, so during a lock only in an emergency pause. Doing so ends the lock early at once (`DeviceAdminReceiver.onDisabled`), Strict locks included.
- During a lock the system's deactivate dialog carries a one-sentence warning that this ends the lock now (`onDisableRequested`).
- Start then shows "Lock ended early at 19:12" with "Locking was turned off in Settings." and Allow locking and Dismiss. Allow locking walks the missing setup steps and returns to Start.

## Uninstall

- Settings has Uninstall app, reachable only when no lock runs: it removes device admin (`removeActiveAdmin`), waits until admin is inactive, then opens the system App info page (`ACTION_APPLICATION_DETAILS_SETTINGS`), where the person taps Uninstall. The app holds no `REQUEST_DELETE_PACKAGES`. If the person leaves App info without uninstalling, admin stays off and the next Lock tap asks for it again.
- While admin is active, uninstalling from the launcher or with `adb uninstall` fails ("Can't uninstall active device admin app"). App info > Uninstall stays enabled and opens "Device admin app" with "Deactivate & uninstall", which turns admin off and then asks to uninstall (31, 37). Coma blocks neither path.

## Open

- A lock until a time less than 5 min away: not designed. The build shows Undo and then refuses the start, back on Start.
- Quick Settings tile: the build keeps the tile (no Setup step); v4 doesn't show it.
- Device checks owed: a disabled notification action, a lock-screen widget tap opening the lock screen without the PIN, Play Store uninstall with admin active, and Samsung and Xiaomi rendering of the notification.
- What each manufacturer's lock screen offers, and behaviour under Xiaomi, Samsung, Vivo, Oppo and OnePlus battery managers.
- product.md, to be updated by its owner: it says a lock can't be ended early, that pausing is the only way out, that the app has one kind of session, that Device Admin is the only special permission, and that the widget goes through the rules screen. This file follows v4 on all five; its "nobody is ever stuck" goal also doesn't hold for No emergency pause with Strict locks, where only calls remain.

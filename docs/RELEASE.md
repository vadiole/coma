# Release to Google Play

What the store listing, the Play Console declarations and the review notes must say for the first release. Checked against Play policy text on 2026-11-23; recheck before each submission, policies change.

Sources:
- Permissions and APIs that Access Sensitive Information: https://support.google.com/googleplay/android-developer/answer/16558241 (Exact Alarm section, special permissions)
- Device and Network Abuse: https://support.google.com/googleplay/android-developer/answer/16559646 (Unauthorized Interference, Foreground Service requirements, power management)
- Foreground service and full-screen intent requirements: https://support.google.com/googleplay/android-developer/answer/13392821
- Malware policy, Ransomware: https://support.google.com/googleplay/android-developer/answer/9888380 and https://developers.google.com/android/play-protect/phacategories
- Device admin deprecation (consumer `force-lock` stays available): https://developers.google.com/android/work/device-admin-deprecation

## Before uploading

- Sign with a real upload key and ship an AAB through Play App Signing. `release` currently signs with the debug key, which Play rejects.
- `SYSTEM_ALERT_WINDOW` has no declaration form, but policy says to send people to the system settings page for it, and reviewers ask why it is declared. Ship the Full-screen timer offer and its Settings switch, which send people there, or remove the permission.
- `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` (the "Allow background use" dialog in Keep Coma running) is allowed only where the app's core function suffers without the exemption ([Doze exemption cases](https://developer.android.com/training/monitoring-device-state/doze-standby#exemption-cases)). Coma's case: battery managers stop the service and the lock stops holding. Say so in the review notes.

## Play Console declarations

### Foreground service (App content > Foreground service permissions)

Type `specialUse`. Policy: the service must be started by the user or be perceptible, and run only as long as the task. Fill in:
- Use case (other, entered by hand): "Keeps the phone locked for a duration the user chose and started. It locks the screen again after every unlock that is not one of the pauses the user allowed, and shows the time left in an ongoing notification."
- Impact if deferred: "The lock the user just started would not hold: the phone could be unlocked and used before the chosen time is up."
- Impact if interrupted: "The phone stays unlocked after the next unlock until Coma restarts, which breaks the commitment the user made."
- Video (unlisted YouTube link, under 1 min, on a real phone or emulator): open the app, set 5 min on the roller, choose an emergency pause level, tap "Lock for 5 min", wait out the Undo countdown, show the lock screen and the ongoing notification, unlock with the PIN and show it relock, then the end of the lock: the end screen, Done, and the notification and the service gone.

The manifest property `android.app.PROPERTY_SPECIAL_USE_FGS_SUBTYPE` carries the same sentence as a literal string.

### Exact alarm (App content > Exact alarm permission)

`USE_EXACT_ALARM` is restricted to apps whose core function is an alarm, a timer or a calendar with event notifications. Coma's case: it is a timer for a lock, and the exact alarm brings the lock back and ends it on time while the phone sleeps. If review rejects it, switch to `SCHEDULE_EXACT_ALARM` on every API level (user granted, off by default on 14+); the engine already falls back to `setAndAllowWhileIdle` without the grant.

### Data safety

No data collected, none shared, no internet permission. Everything stays on the device in device-protected storage and is excluded from backup and device transfer.

### Privacy policy

Required for every app with a Data safety form. One page: no data leaves the device, no accounts, no analytics, Device Admin used only to lock the screen.

### App access

Mark "All functionality is available without special access", then add instructions, because the app needs a screen lock:
1. Set a PIN in Settings (any PIN).
2. Open Coma, tap "Choose how long", choose 5 min and "Any time", tap "Lock for 5 min".
3. Tap "Allow locking" and activate the device admin app, then "Allow notifications".
4. To pause: tap the notification on the lock screen, tap "Emergency pause", hold "Hold to pause" for 3 s, unlock with the PIN.
5. To end early: on the lock screen tap "End early", then hold "Hold to end in 5 min" for 3 s.
6. To remove the app: when no lock runs, Coma's Settings > Uninstall Coma, then Uninstall in App info; or App info > Uninstall > Deactivate & uninstall.

### Target audience

18+ or 13+, not children: the Families policy and the None level do not mix.

## Store listing must say

Malware policy treats an app that locks people out of their device, or uses device policy features to block its own removal, as ransomware; Unauthorized Interference bans disrupting the device without the user's consent. The listing must therefore make the consent and the limits explicit, in the short or full description, not only in screenshots:
- Coma locks the whole phone, through the system lock screen, for a time the user picks, up to 24 hours. It starts only when the user taps "Lock for …" in the app or a Lock or Presets widget, after a 5 second chance to cancel (10 seconds with no emergency pause or for 8 hours and longer).
- It uses device admin only to lock the screen (`force-lock`), nothing else: no wipe, no password rules, no blocking of uninstall.
- When no lock is running, "Uninstall Coma" in the app's Settings turns device admin off and opens the system App info page to uninstall it. Turning device admin off during a pause ends the lock.
- Before each lock the user chooses how often it can be paused: any time, hourly, 3 times or not at all. A lock can end early after a 5 minute wait, unless the user turned on Strict locks; with Strict locks and no emergency pause the phone stays locked until the end time.
- Calls and emergency calls keep working during every lock.
- No internet access, no accounts, no data collected.
- It needs a PIN, pattern or password and its notification on the lock screen.

No promises a manufacturer's lock screen may break: do not claim alarms, the camera or other apps stay usable.

Wording: "Coma" is only a name, so no coma, sleep, wake-up or medical wordplay, and no health, wellbeing, focus, addiction or productivity claims (health policy). Say what the app does. No superlatives, no "#1", no emoji.

The listing that meets this, in the bugged layout: `~/Documents/projects-metadata/brick/listing/en-US/` (title "Coma: phone lock timer", short and full description), `store/` (8 screenshots, the feature graphic, the 512 icon) and `release-notes/1.0.0/`. Screenshots are built by `store/shots.html` from real captures in `store/ui/`, cut below the status bar by `store/export/prep.py` from the final-state captures of the debug build (`/tmp/coma-copy-shots/default`). Leave out any capture that shows a debug timing (the End early sheet's "1 min wait", the next pause time). Export: `python3 store/serve.py`, `cd store/export && npm install && node export-shots.cjs <dir> 2`, then `python3 sheet.py <dir> <contact-sheet.png>`.

## Review notes (Play Console > Publishing overview, "Notes for review")

"Coma is a timer that locks the user's own phone for a time they choose (5 minutes to 24 hours). It uses the device admin API with the `force-lock` policy only, to call `lockNow()` when a lock the user started is running; it holds no other policy and does not prevent its own deactivation or uninstall. Whenever no lock runs, the app's Settings > Uninstall Coma deactivates it and opens App info to uninstall, and Settings > Security > Device admin apps can deactivate it. A lock can be ended early after a 5 minute wait unless the user turned on Strict locks. `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` is asked only after the system stopped the app during a lock, because the lock stops holding when the service is stopped. The `specialUse` foreground service runs only during a lock the user started and shows an ongoing notification with the time left. `USE_EXACT_ALARM` restarts the lock timer if the system stops it and ends the lock on time. The app has no internet permission. To test: set any PIN, open the app, follow setup, choose 5 min and 'Any time', and tap 'Lock for 5 min'. Calls and emergency calls stay available during a lock."

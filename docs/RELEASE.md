# Release to Google Play

What the store listing, the Play Console declarations and the review notes must say for the first release. Checked against Play policy text on 2026-11-23; recheck before each submission, policies change.

Sources:
- Permissions and APIs that Access Sensitive Information: https://support.google.com/googleplay/android-developer/answer/16558241 (Exact Alarm section, special permissions)
- Device and Network Abuse: https://support.google.com/googleplay/android-developer/answer/16559646 (Unauthorized Interference, Foreground Service requirements, power management)
- Foreground service and full-screen intent requirements: https://support.google.com/googleplay/android-developer/answer/13392821
- Malware policy, Ransomware: https://support.google.com/googleplay/android-developer/answer/9888380 and https://developers.google.com/android/play-protect/phacategories
- Device admin deprecation (consumer `force-lock` stays available): https://developers.google.com/android/work/device-admin-deprecation

## Before uploading

- `release` signs with the upload key in `~/Documents/projects-metadata/coma/keystore/` (`coma-upload.jks`, with `keystore.properties` holding its path, alias and passwords; `COMA_KEYSTORE_PROPERTIES` points elsewhere). Without that file it falls back to the debug key, which Play rejects. Ship the AAB (`./gradlew :app:bundleRelease`) through Play App Signing, and back the keystore folder up: a lost upload key needs a reset through Play support.
- `SYSTEM_ALERT_WINDOW` has no declaration form, but policy says to send people to the system settings page for it, and reviewers ask why it is declared. Ship the Full-screen timer offer and its Settings switch, which send people there, or remove the permission.
- `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` (the "Allow background use" dialog in Keep the app running) is allowed only where the app's core function suffers without the exemption ([Doze exemption cases](https://developer.android.com/training/monitoring-device-state/doze-standby#exemption-cases)). Coma's case: battery managers stop the service and the lock stops holding. Say so in the review notes.

## Play Console declarations

### Foreground service (App content > Foreground service permissions)

Type `specialUse`. Policy: the service must be started by the user or be perceptible, and run only as long as the task. The final text for every field, the video and the upload steps are in `~/Documents/projects-metadata/coma/play/foreground-service.md`; the texts here match it word for word.
- Description of the functionality: "Keeps the phone locked for a time the user chose and started. It locks the screen again after every unlock that is not an emergency pause, and shows the time left in an ongoing notification until the lock ends."
- Use case (other, entered by hand): "A lock timer the user starts: it keeps their own phone locked for the time they chose, from 5 minutes to 24 hours, and stops when that time is up or when the user ends the lock early."
- Impact if deferred: "The lock the user just started would not hold: the phone could be unlocked and used before the chosen time is up."
- Impact if interrupted: "After the next unlock the phone would stay unlocked until Coma restarts, so the lock would end before the time the user chose."
- Video: `coma-foreground-service.mp4` in the same folder, uploaded to YouTube as unlisted. Recorded on an Android 17 emulator with the alpha build (release code and timings): open Coma, choose 20 min and "Any time", tap Lock, setup (device admin, notifications), the Undo countdown, the lock screen, the ongoing notification, an unlock that locks again, an emergency pause and the relock after it, End early and its wait, the ended lock with no notification left, and Settings > Uninstall app opening App info.

The manifest property `android.app.PROPERTY_SPECIAL_USE_FGS_SUBTYPE` carries the description of the functionality as a literal string.

### Exact alarm (App content > Exact alarm permission)

`USE_EXACT_ALARM` is restricted to apps whose core function is an alarm, a timer or a calendar with event notifications. Coma's case: it is a timer for a lock, and the exact alarm brings the lock back and ends it on time while the phone sleeps. Choose "Alarm clock" (the form offers only Alarm clock or Calendar; Play's policy puts timer apps under the alarm category) and, where the form asks why, enter: "Coma is a timer: the user locks their own phone for a time they choose, and the lock must end at that time. An exact alarm ends the lock on time and restarts the lock timer if the system stopped the app, also while the phone is idle. With an inexact alarm the lock could end late or stop holding." If review rejects it, switch to `SCHEDULE_EXACT_ALARM` on every API level (user granted, off by default on 14+); the engine already falls back to `setAndAllowWhileIdle` without the grant.

### Data safety

No data collected, none shared, no internet permission. Everything stays on the device in device-protected storage and is excluded from backup and device transfer.

### Privacy policy

Required for every app with a Data safety form. One page: no data leaves the device, no accounts, no analytics, Device Admin used only to lock the screen.

### App access

Mark "All functionality is available without special access", then add instructions, because the app needs a screen lock:
1. Set a PIN in Settings (any PIN).
2. Open Coma, tap "Choose how long", choose 20 min and "Any time", tap "Lock for 20 min". End early is not offered in the last 5 minutes of a lock, so a 5 minute lock has none.
3. Tap "Allow locking" and activate the device admin app, then "Allow notifications". The lock starts after a 5 second countdown with Cancel.
4. To pause: tap the notification on the lock screen, tap "Emergency pause", hold "Hold to pause" for 3 s, unlock with the PIN. The phone stays unlocked for 1 minute.
5. To end early: on the lock screen tap "End early", then hold "Hold to end in 5 min" for 3 s. The lock ends after the 5 minute wait.
6. To remove the app: when no lock runs, Coma's Settings > Uninstall app, then Uninstall in App info; or App info > Uninstall > Deactivate & uninstall.

### Health apps (App content > Health apps)

Answer "My app doesn't provide any health features".

### Target audience

18+ or 13+, not children: the Families policy and the None level do not mix.

## Store listing must say

Malware policy treats an app that locks people out of their device, or uses device policy features to block its own removal, as ransomware; Unauthorized Interference bans disrupting the device without the user's consent. The listing must therefore make the consent and the limits explicit, in the short or full description, not only in screenshots:
- Coma locks the whole phone, through the system lock screen, for a time the user picks, up to 24 hours. It starts only when the user taps "Lock for …" in the app or a Lock or Presets widget, after a 5 second chance to cancel (10 seconds with no emergency pause or for 8 hours and longer).
- It uses device admin only to lock the screen (`force-lock`), nothing else: no wipe, no password rules, no blocking of uninstall.
- When no lock is running, "Uninstall app" in the app's Settings turns device admin off and opens the system App info page to uninstall it. Turning device admin off during a pause ends the lock.
- Before each lock the user chooses how often it can be paused: any time, hourly, 3 times or not at all. A lock can end early after a 5 minute wait, unless the user turned on Strict locks; with Strict locks and no emergency pause the phone stays locked until the end time.
- Calls and emergency calls keep working during every lock.
- No internet access, no accounts, no data collected.
- It needs a PIN, pattern or password and its notification on the lock screen.

No promises a manufacturer's lock screen may break: do not claim alarms, the camera or other apps stay usable.

Wording: "Coma" is only a name, so no coma, sleep, wake-up or medical wordplay, and no health, wellbeing, focus, addiction or productivity claims (health policy). Say what the app does. No superlatives, no "#1", no emoji.

The listing that meets this, in the bugged layout: `~/Documents/projects-metadata/coma/listing/en-US/` (title "Coma: phone lock timer", short and full description), `store/` (7 screenshots, the feature graphic, the 512 icon) and `release-notes/1.0.0/`. Screenshots are built by `store/shots.html` from real captures in `store/ui/`, cut below the status bar by `python3 store/export/prep.py <dir>` from full-screen captures named `lock`, `start`, `undo`, `pause`, `early`, `end`, `settings`, `widgets-lock` and `widgets-presets`. Capture the app screens from the alpha build, so every countdown shows release timings, during the day, with one lock telling one story (2 h, Hourly, its Until time the same on every screen), and with no card on Start. Palette: a teal seed instead of the wallpaper, `adb shell settings put secure theme_customization_overlay_packages '{"android.theme.customization.system_palette":"FF2A8C7C","android.theme.customization.accent_color":"FF2A8C7C","android.theme.customization.color_source":"preset","android.theme.customization.theme_style":"TONAL_SPOT","android.theme.customization.color_both":"1"}'`. Widgets come from the debug `WidgetGallery` (`--es panels lock,until`, then `presets,total`), which renders the real RemoteViews; wait for its scrollbar to fade before capturing. Export: `python3 store/serve.py`, `cd store/export && npm install && node export-shots.cjs <dir> 2`, then `python3 sheet.py <dir> <contact-sheet.png>`.

## Review notes (Play Console > Publishing overview, "Notes for review")

"Coma is a timer that locks the user's own phone for a time they choose (5 minutes to 24 hours). It uses the device admin API with the `force-lock` policy only, to call `lockNow()` when a lock the user started is running; it holds no other policy and does not prevent its own deactivation or uninstall. Whenever no lock runs, the app's Settings > Uninstall app deactivates it and opens App info to uninstall, and Settings > Security > Device admin apps can deactivate it. A lock can be ended early after a 5 minute wait unless the user turned on Strict locks. `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` is asked only after the system stopped the app during a lock, because the lock stops holding when the service is stopped. The `specialUse` foreground service runs only during a lock the user started and shows an ongoing notification with the time left. `USE_EXACT_ALARM` restarts the lock timer if the system stops it and ends the lock on time. The app has no internet permission. To test: set any PIN, open the app, choose 20 min and 'Any time', tap 'Lock for 20 min' and follow setup; End early is not offered in the last 5 minutes of a lock. Calls and emergency calls stay available during a lock."

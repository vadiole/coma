# TODO

Open after the fixes of 2026-12-01. Checked on the Android 17 emulator only; nothing is confirmed on a real phone.

## To check on a real phone

- **Themed icon and notification icon.** Seen only in `store/glyph-tuner.html` and on the emulator.
- **The lock timer right after Undo.** On the emulator it shows its start value for about 1.5 s: the first second is real, the rest is the emulator's slow screen-off after `lockNow()`. Nothing in the app holds it; confirm a phone turns the screen off faster.
- **The PIN screen wording after a relock.** Android 14 and later says "For added security, device was locked by work policy", 12 and 13 "Device locked by admin"; Samsung and others may differ. Any `lockNow()` shows it and no API changes it. The device admin setup step now says so in advance.
- **"Restricted setting" note on a file install.** The Android 15 cut-off matches AOSP (`EnhancedConfirmationService`); test with `adb install --package-source 3 <apk>` on 35 and 37, then walk the overlay and device admin steps.

## Decisions for the owner

- **Play review notes.** A 474 character version that adds the work policy line and drops "End early is not offered in a lock's last 5 min." is drafted; the notes in `projects-metadata/coma/play` are unchanged.
- **Start with no emergency pause and Strict locks** reads "No emergency pause. Can’t end early."; Undo adds "You can still answer calls." Adding it on Start may wrap the line.
- **Default on a fresh install is 1 h with Hourly** (`SessionStore`, SPEC). The Play test steps choose 20 min and "Any time", which still works.

## Known limits

- **Stale lock screen frame on Android 12 (expected, not tested).** Opening the lock screen from the notification, a widget or the tile can show its last frame for a moment; 13 and later show a dark blank instead (`setRecentsScreenshotEnabled`). Opening Coma from the launcher starts the lock screen fresh, checked on 17.
- **"Display over other apps" cannot highlight Coma.** Android 11 and later ignore the package in the intent and the list has no highlight on 12 to 17; the guide keeps "Find Coma in the list".
- **`settle()` reads about ten system values on every state read**, several times per change. Left as is before 1.0.0; a per-change cache is the fix.
- **"45 seconds later"** in the video's pause caption was not measured.
- `Pixel_6_Pro_API_33` emulator still has the debug app installed as a device admin.

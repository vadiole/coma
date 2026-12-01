# TODO

Open issues found while recording the Play video and reviewing 1.0.0 on 2026-12-01. Emulator only (Android 17 and 13); none is confirmed on a real phone.

## Bugs

- **Stale screens flash when the app is opened after a lock.** For about 0.4 s it shows the old Undo countdown ("Locking for 20 min", 1), then "Ending early 4:51", and only then the end screen. Seen in `store/video/raw/v3/t5.webm` at 12.0 to 13.4 s.
- **The end of a lock is not consistent.** Turning the screen on after the end-early wait once showed the end screen ("Ended early, 14 min, Done") with no notification, another time the "8 min locked · Ended early at 3:10 PM" notification with no end screen. Probably depends on whether `showEnd()` manages to open the end screen.
- **The end-early time can be a minute off.** The sheet said "ends at 2:44 PM" and the screen after the 3 s hold said "Ends at 2:45 PM". The sheet computes the time when it opens, so the minute can roll over during the hold.
- **The lock timer sits at its start value.** Right after the Undo countdown the lock screen showed 20:00 for about 2 s before counting down.
- **No "Paused" screen after the pause PIN.** Not checked whether that is intended.
- **Two-row Presets widget truncates "Until 12:35 PM"** at the largest font size.

## To check

- **"Restricted setting" note.** `Readiness.overlayRestricted` shows it on Android 15 and later for installs from a file. The code review doubted the version cut-off; not verified on any device.
- **"23 h 55 min" on the start screen** at the largest font size.
- **Themed icon and notification icon on a real phone.** Seen only in `store/glyph-tuner.html` and on the emulator.
- **"45 seconds later"** in the video's pause caption was not measured.
- **Keep the app running sheet after the review fix** (moves on only once background use is allowed) was not re-run on the emulator.

## Not ours, but visible

- **Android's PIN screen says "For added security, device was locked by work policy"** after each relock. The system shows it for any device admin lock. A Play reviewer could read it as a managed phone.
- **Default lock length on a fresh install is 1 h with Hourly.** Matches `SessionStore`; the Play test steps say to choose 20 min and "Any time", which still works.

## Cleanup

- Strict wording is built in both `UndoScreen` and `Levels.line`.
- `ActionRow` repeats its wrapping logic in `onMeasure` and `onLayout`.
- `store/export/export-shots.cjs` leaves stale numbered files after a partial export.
- `Pixel_6_Pro_API_33` emulator still has the debug app installed as a device admin.

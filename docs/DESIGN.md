# Coma design

The design is the HTML prototype at `docs/ui-draft/index.html` (v4). It is the source of truth for every screen, string, state, widget and notification; the rules behind it are in SPEC.md. This file holds only what the prototype can't say: how to read it, the rules it was built by, the decisions not to reopen, and the platform facts the Android build depends on.

## Reading the prototype

**Run it:** `cd docs/ui-draft && PORT=4761 node server.mjs`, then open http://localhost:4761. Without `PORT` it takes 4747, the owner's live server, so pick another port. Served this way, comments save to `comments.json`; opened as a file, they stay in the browser's local storage (the HUD's "Copy all" exports them).

**What's on the board:** sections Live (the whole flow in one phone, with buttons to end the lock, stop Coma, turn off device admin, tap a widget or the notification), First run, Start, Undo, Lock, The end of a lock, Notification, Widgets. The live phone supports predictive back from its left edge.

**The HUD** sets what every frame shows: theme, wallpaper (each wallpaper is a sampled Material dynamic colour scheme, `SCHEMES`), phone (Pixel, Samsung or Xiaomi steps in guides), widget state, Ending early (Allowed or Strict), Full-screen timer (Off or On), slow motion 4×, comments. Keys: D theme, W wallpaper, P phone, S widget state, E ending early, F full-screen timer, V widget variant, X worst-case widget text, K end-of-lock version, N notification template, C comment, B back in the live phone, Esc leave comment mode. Query parameters `theme`, `wallpaper`, `phone` and `widgets` preset the HUD.

**Variants:** chips under a frame switch between versions. The default is the chosen one; the others stay for comparison until the owner removes them. Current switches and their chosen value: end of a lock Shape (K; Ring, Type), notification template Android 17 (N; Platform says which API levels get the custom and the standard Android 12–16 versions), lock timer Clock (Units), End early Always (When no pause), offer copy A, first-run title "Your first lock", widget lead Duration (V; Lock label, End time), presets Connected (Shapes).

**Comments:** C, then click anything. A pin stores the text, the element (its `data-c` name and text), the frame and every HUD and variant setting at that moment. Replies go in the pin's `reply`; resolved pins show a tick.

**Finding things in the source:** strings live next to the screen that uses them: `welcomeScreen`, `STEPS` and `GUIDES` (setup and per-maker steps), `startScreen` (cards, full-screen timer sheet, Keep the app running sheet), `OFFERS`, `LEVEL_RULE`, `aboutScreen` (Settings), `undoScreen`, `lockScreen` (states, both sheets, the end screen), `noteState` (every notification), `lockWidget`, `presetsWidget`, `totalWidget`, `wstatus` (widget states). Kit helpers: `button(kind, …)`, `iconButton`, `listRow`, `group`, `sheet`, `Motion`. Every example time comes from the fake clock `NOW`, Sat 28 Nov 2026 20:05.

**Archived versions:** `v1.html`, `v2.html`, `v3.html` with `comments-v1.json` to `comments-v3.json` show earlier rounds and the comments that shaped them. Read them, don't comment there: `v2.html` writes its comments into v4's `comments.json`.

## The rules

1. Value first: lead with what the person gets.
2. Say less. Cut any line that doesn't change what the person does.
3. Write as a person. Never "Coma" or "Android" as the subject of a sentence when "you", "the lock" or "your phone" works. Plain words, sentence case, no exclamation marks, no em dashes.
   The name is written "Coma", capitalised, and is only ever a name: no coma, sleep, medical or wake-up wordplay, no health or wellbeing claims, and never the name next to a state ("Coma stopped"). Say "turn on the screen", not "wake the phone".
4. Every state offers its next action as a real button.
5. Don't show what isn't needed: no decorative icons, no status that repeats.
6. One obvious primary action per screen.
7. Layout stays put between states: same control, same place, same size.
8. Real Material 3 Expressive: sizes, shapes, motion and colour roles from the Compose material3 source, not approximations. Reference implementation: `~/Projects/bugged/app/src/main/kotlin/vadiole/bugged/ui/`, brought into `ui/kit`.
9. Survive real data: long locales, 12-hour clocks, big fonts, worst-case strings.
10. Beautiful at the emotional moments, the end of a lock above all.
11. Honest claims: never promise what the platform can't guarantee. Check platform behaviour before writing a claim.
12. One name per concept across app, widget and notification.

## Decisions

Settled with the owner. Reopen only with new evidence.

**Layout and components**
- Buttons side by side (landscape-short windows only) are right-aligned with the confirming action last, 8 dp apart (M3 AlertDialog). Stacked buttons are full width, primary on top, 4 dp apart, 56 dp tall. A text button under another button (End early, Keep locked, Not now, Dismiss) is stacked the same way: full width and 56 dp tall, so its touch area and press shape match the button above.
- Sheets, M3 values where Compose has them and bugged's where it doesn't: container SurfaceContainerLow, 28 dp top corners, scrim 32% black, max width 640 dp, handle 32×4 dp OnSurfaceVariant with 22 dp above and below; content 24 dp from the sides; title headlineMedium emphasized; 12 dp to the body (bodyMedium); 16 dp from body to a step list; 24 dp from body to buttons; 16 dp plus the navigation bar under the last button.
- A disabled tonal button holds the pause slot when no pause is available ("Next pause at 21:00", "No pauses left", "No emergency pause"): container onSurface at 10%, label at 38%. Same size and place as Emergency pause, so the slot never changes shape.
- The lock screen has five fixed rows: label, time, line, main action, second action. Each keeps its height when empty.
- One card at most above Start's controls (stopped, admin off, or the full-screen timer offer). Cards have no close icon; the text button dismisses. Card buttons are stacked full width, the primary on top, as in the sheets.

**Lock screen and pause**
- The hold lives inside the Emergency pause sheet, which states this lock's pause length, that the end time doesn't move, and what is left: "2 pauses left after this one.", "This is your last pause.", "The next one is at 21:00." The label is "Hold to pause".
- Ending early is a hold too: "Hold to end in 5 min" in the End early sheet, 3 s, counting "Wait starts in 3". Both holds tick lightly every 150 ms while held and end on one stronger pulse.
- After the hold the PIN comes straight away and the pause starts on success; Pause ready is only the fallback (PIN cancelled, or the lock screen came back during the pause).
- Paused has Lock now, plus End early. End early during a pause ends the pause and starts the wait, so the wait never runs with the phone open. No End early during Pause ready, the wait, or the last 5 min. Outside Strict it shows in every other locked state, so leaving is never discovered late.
- Pause ready keeps counting the lock, not the pause, so it never looks like a stalled timer.
- No emergency pause: "No emergency pause" with the pause icon crossed out and "You can still answer calls." on Undo; a disabled button on the lock screen.
- With Strict locks on, Undo says "Can’t end early." too ("1 min, once an hour. Can’t end early.", "Can’t end early. You can still answer calls."), so a lock started from a widget states it before it starts.

**The end of a lock**
- A screen, not a notification, that stays until Done. Version Shape: a 9-sided cookie in primaryContainer springs up from a small rotated circle, its lobes grow on an underdamped spring, then it drifts at 3°/s while the screen is on. The time locked sits inside on one line, scaled to fit, with "locked" under it. Done fills the pause slot. Fixed shape, no lobe per hour.
- Rejected: the brick wall, waking the screen at or before the end (expecting the reward soon is what drives craving, [Dar et al. 2010](https://www.eurekalert.org/news-releases/756902); an ignored notification still costs attention, [Stothart et al. 2015](https://www.sciencedaily.com/releases/2015/07/150709133044.htm); and a lit screen interrupts meetings, dinner and sleep), points, streaks and celebration copy.

**Start and Settings**
- Welcome is one value screen; setup steps come at the first Lock tap, only the ones this phone needs, and the last goes straight to Undo.
- Start's title is the total time locked; after a lock it counts up with a "+1 h 35 min" pill.
- The full-screen timer is offered as a card on Start after the first lock, never in setup, and once more 5 locks after "Not now" (with "Don't ask again"): it's secondary and its system name sounds alarming, so it's taught in context with a preview (NN/g permission requests; Android "Request special permissions").
- Settings: Strict locks ("Locks can't end early."), Full-screen timer, Uninstall app (no description, trailing chevron: App info is this app's own page, a continuation rather than another app), Privacy policy, Rate on Google Play, Send feedback. Footer "Version 1.0 (1) · Made by @vadiole", @vadiole linking to https://vadiole.me. No Version row.

**Notification and widgets**
- The notification mirrors the lock screen: title = the lock screen's label, line = the line under the time, the number = the big timer, one button = the state's main button. No timestamp anywhere (`setShowWhen(false)`).
- Emergency pause appears as a notification button only with the full-screen timer on (Platform explains why).
- Lock widget layouts: 1×1 shape, 2×1 pill (default), 2×2 shape, 4×1 row. The shape is the button and holds the time; no lock glyph. Set to a time, the 2×2 is the night card.
- Presets: an M3 connected button group, 2 dp gaps, 8 dp inner corners, outer corners from the launcher; the last used lock is filled and fully round, the night preset has its own tone, 4×2 adds end times.
- A widget tap that starts a lock opens Undo already counting, so a stray tap costs one more tap.

## Vocabulary

One name per concept, everywhere.

| Concept | Say | Never |
|---|---|---|
| a timed lock of the phone | lock; verb "Lock" ("Lock for 1 h 35 min", "Locking for 1 h 35 min") | session, block, "Start" as a verb |
| a few minutes unlocked inside a lock | emergency pause ("Emergency pause" as label, button and sheet title; "pause" alone only where the surface already says it: Hold to pause, Pause ready, Paused, Next pause at 21:00, No pauses left) | break |
| level None | No emergency pause | No pauses |
| level rule | "1 min, any time" · "1 min, once an hour" · "1 min, 3 times" · "No emergency pause" | |
| ending a pause | Lock now | Lock again |
| staying locked (closes a sheet, cancels the wait, gives a pause back) | Keep locked | Cancel, Close |
| the person ends a lock | End early, End this lock early?, Hold to end in 5 min, Ending early | quit, stop |
| the phone or a fault ended a lock | Lock ended early at 19:12, plus the cause | stopped (as a title) |
| the battery fix | Keep the app running | |
| the app | Coma, capitalised, as a name only | coma, Coma as the subject of a state ("Coma stopped") |
| the phone stopped Coma during a lock | "Your last lock was off for 12 min" | Coma stopped |
| showing the screen | turn on the screen | wake the phone |
| the setting that removes ending early | Strict locks | hard mode |
| the timer over the lock screen | full-screen timer | overlay |
| device admin | locking ("Allow locking", "Turning off locking…"); "device admin app" only right before the system screen that uses the term | admin rights |

Times, one template per meaning: "Locked until 21:40" while locked; "Until 21:40" inside a lock context (Start, Undo, widgets); "Lock ends at 21:40" when a pause outlasts the lock; "Locks again at 20:46" / "Locks again in" for a pause; "Next pause at 21:00"; "Ends at 20:10" under Ending early; "Ended at 21:40" and "1 h 35 min locked" after the end. "07:00 tomorrow" only when the time is more than 12 h away. Durations: "1 h 35 min", "1 h", "45 min". Times follow the device's 12- or 24-hour setting.

## What the prototype can't show

- **Strings outside the app** (device admin description, the deactivate warning, the notification channel name and description, widget picker descriptions) follow the rules and vocabulary above. They live in `strings.xml`.
- **Accessibility:** the hold has a TalkBack and keyboard equivalent that keeps the 3 s wait; lock state changes are announced without a touch; spoken time left rounds down, so it never promises more; times and countdowns sit in a left-to-right isolate so RTL layouts don't reorder them; text wraps and never clips at large font sizes.
- **Haptics,** through `View.performHapticFeedback` so the system setting applies: a tick per roller step, a mark on hold touch-down, `LONG_PRESS` when the hold completes, one `CONFIRM` when the end shape settles. Nothing else vibrates.
- **Motion** follows the animator duration scale and is instant at scale 0; the 3 s hold is time, not animation, and never scales. The end screen's drift runs only while the screen is on.
- **The roller's** rounding and flick rules are in `DurationSteps` (unit tested).

## Platform

Facts the design depends on. "31" and "37" mean observed on that API level's emulator (ENGINE.md has the runs).

**Lock screen and the notification**
- Tapping the notification body opens a `showWhenLocked` activity over the lock screen without the PIN. That is the guaranteed way back to the lock screen in every state. (AOSP `StatusBarNotificationActivityStarter`; 31, 37)
- On the lock screen, an action whose PendingIntent opens an activity, or that sets `setAuthenticationRequired(true)`, shows the PIN first; a broadcast action without auth fires directly. (AOSP [`StatusBarRemoteInputCallback`](https://android.googlesource.com/platform/frameworks/base/+/refs/heads/main/packages/SystemUI/src/com/android/systemui/statusbar/phone/StatusBarRemoteInputCallback.java); [`setAuthenticationRequired`](https://developer.android.com/reference/android/app/Notification.Action.Builder#setAuthenticationRequired(boolean))) So: Unlock sets auth required; Lock now and Keep locked are broadcasts.
- A broadcast started by a notification can't start an activity on target 31+ (trampoline block), unless the app holds Display over other apps: `BackgroundActivityStartController` allows it as `BAL_ALLOW_SAW_PERMISSION`. So the Emergency pause button exists only when `Settings.canDrawOverlays()`. ([Trampolines](https://developer.android.com/about/versions/12/behavior-changes-12#notification-trampolines); [background starts](https://developer.android.com/guide/components/activities/background-starts); AOSP [`BackgroundActivityStartController`](https://android.googlesource.com/platform/frameworks/base/+/refs/heads/main/services/core/java/com/android/server/wm/BackgroundActivityStartController.java))
- Channel `lock` is `IMPORTANCE_DEFAULT` with no sound: a Low channel is hidden on the lock screen wherever silent notifications are hidden, the AOSP default. Each post is also silent by itself, since Settings restores the default sound when someone sets the channel back from Silent to Default. Notifications are `VISIBILITY_PUBLIC`; nothing in them is private. (ENGINE §1; 37)
- A foreground-service notification can be swiped away on Android 14+, so it is reposted on dismiss, without promotion for the rest of that lock. ([Android 14 changes](https://developer.android.com/about/versions/14/behavior-changes-all))
- Full-screen intents are not used: Play grants `USE_FULL_SCREEN_INTENT` by default only to calling and alarm apps from Android 14, and on 37 each one wakes the screen. ([FSI limits](https://source.android.com/docs/core/permissions/fsi-limits); ENGINE C10)

**Notification templates by API level**
- 37+: `MetricStyle` with one metric, `setRequestPromotedOngoing(true)`, `setShowWhen(false)`, `setUsesChronometer(false)`. Locked: `TimeDifference.forTimer(end, FORMAT_CHRONOMETER)`; paused and ending early: the same to the end of the pause or the wait. Title and line share the row with the number (60% of the width at most), so keep them short. Leave short critical text unset so the status bar chip ticks with the metric. (SDK 37 `Notification.MetricStyle`)
- 36.1 with Live Updates allowed: the standard template, promoted, which keeps the chip and the always-on display.
- 31–36.0: `DecoratedCustomViewStyle` with a RemoteViews `Chronometer` (`setChronometerCountDown`) as the big timer, under one line that joins the title and the end time with a centred dot (Locked · Until 21:40); the collapsed custom area is at most 48 dp. The system draws the header and buttons.
- A Live Update needs `POST_PROMOTED_NOTIFICATIONS`, ongoing, a title, no custom views, not colorized, not a group summary, a channel above MIN, and must not be reposted promoted after the person dismisses it. It is expanded by default and can't be collapsed. ([Live Updates](https://developer.android.com/develop/ui/views/notifications/live-update))
- Buttons are start-aligned by the platform; on a Live Update a single button is a full-width outlined pill. An app can't change either. The always-on display shows the timer once a minute as `1:35:--`.
- One UI 8 (Now Bar) and HyperOS 3 show Android 16 Live Updates with their own button styles; One UI's "Icons only" lock screen shows no card until the icon is tapped. ([SamMobile](https://www.sammobile.com/news/one-ui-8-now-bar-integrates-android-16-live-updates/))

**The end screen**
- An activity with `setShowWhenLocked(true)` draws over the lock screen when it is top resumed. Ending a lock means no further `lockNow()`; the person's lock screen stays. No `setTurnScreenOn` (ENGINE C8).
- Starting the end screen at zero from the foreground service is a background activity start; Display over other apps exempts it (`BAL_ALLOW_SAW_PERMISSION`). Without it, the notification's tap opens the end screen; with targetSdk 35+ the PendingIntent needs `setPendingIntentCreatorBackgroundActivityStartMode(MODE_BACKGROUND_ACTIVITY_START_ALLOWED)`. ([background starts](https://developer.android.com/guide/components/activities/background-starts))
- Done calls `requestDismissKeyguard()` and finishes on success.

**Device admin and uninstall**
- Only `<force-lock/>`; consumer use of it stays supported after the device admin deprecation. ([deprecation](https://developers.google.com/android/work/device-admin-deprecation))
- An app can't block its own deactivation; during an emergency pause system Settings can turn admin off and end any lock.
- With admin active, launcher and `adb uninstall` fail with `DELETE_FAILED_DEVICE_POLICY_MANAGER` ("Can't uninstall active device admin app", PackageInstaller `uninstall_failed_device_policy_manager`); App info > Uninstall stays enabled (AOSP disables it only for device or profile owners and for system apps with an active admin, `AppButtonsPreferenceController.updateUninstallButton`) and opens Settings' `DeviceAdminAdd` with "Deactivate & uninstall", which calls `uninstallPackageWithActiveAdmins`: admin is off before the "Uninstall this app?" dialog shows, so Cancel leaves it off. Seen on 31 and 37; OEM skins and Play Store untested.
- In-app uninstall: `ACTION_APPLICATION_DETAILS_SETTINGS` with a `package:` URI and nothing else; App info's Uninstall then goes through "Deactivate & uninstall". It relies on each maker's handling of an active admin (seen on 31 and 37 only) and needs no `REQUEST_DELETE_PACKAGES`.

**Widgets**
- `RemoteViews` only: platform layouts and views, no custom views, no animation beyond drawable state changes. ([RemoteViews](https://developer.android.com/reference/android/widget/RemoteViews)) Press feedback is a `StateListDrawable` with about 150 ms enter and exit fades; a pressed tile swaps to fully rounded with an 8–12% state layer, a pressed shape to a smoother version. Crossfade, not morph.
- One layout per reported size with `RemoteViews(Map<SizeF, RemoteViews>)` (31+). ([layouts](https://developer.android.com/develop/ui/views/appwidgets/layouts))
- Shapes are square centred VectorDrawables, not bitmaps: bitmaps in a RemoteViews may total at most screen width × height × 4 × 1.5 bytes. ([`updateAppWidget`](https://developer.android.com/reference/android/appwidget/AppWidgetManager#updateAppWidget(int,%20android.widget.RemoteViews))) Rectangles use `setViewOutlinePreferredRadiusDimen(android.R.dimen.system_app_widget_background_radius)` with `clipToOutline`; tiles use `system_app_widget_inner_radius` outer corners, 8 dp inner, 2 dp margins.
- Every number is a `Chronometer` (countdowns) or `TextClock` (end times, through a fixed-offset zone of local offset + duration, `widget/IdleClock.kt`), so the launcher ticks it and Coma never wakes to redraw.
- Configuration on add and from long-press: `android:configure` with `widgetFeatures="reconfigurable|configuration_optional"`, defaults for both widgets. ([configuration](https://developer.android.com/develop/ui/views/appwidgets/configuration))
- A tap that starts a lock is an activity PendingIntent straight to Undo, no broadcast trampoline (background starts above).
- Nothing can be pushed before the first unlock after boot ("User 0 must be unlocked for widgets to be available"); push on `USER_UNLOCKED`. (37)
- Quality target: Tier 1 of the [widget quality guide](https://developer.android.com/design/ui/mobile/guides/widgets/widget_quality_guide): dynamic colour, system corner radii, layouts from 1×1, configuration, a generated preview (`setWidgetPreview`, 35+).
- Lock-screen widgets: Pixel has a lock-screen widget page from Android 16 QPR2 (press reports); the provider declares `keyguard`. Whether a tap there opens the lock screen without the PIN is unverified.

## Deviations

Where the build differs from the prototype, and why.

**Everywhere**
- System fonts (Roboto on AOSP) instead of Google Sans Flex: bundling the font needs an asset and a licence decision. Hero units and the end shape's number sit slightly differently.
- Links are 48 dp tall (standalone links and Settings link rows), about 14 dp more than the prototype's text-height link, to meet the touch target.
- After the hold and the PIN, the phone opens to wherever the person was (usually the home screen), not to the Paused screen: the pause exists to use the phone. Opening Coma during the pause shows Paused.
- No keyboard focus ring on buttons and rows; the prototype's `secondary` outline isn't drawn.
- The 3-line list row (88 dp) isn't enforced: rows grow with their text. Sheets don't keep the prototype's 120 dp minimum actions block.
- On the API 37 emulator the error-container roles come out more saturated than the prototype's sampled schemes; they are the system's dynamic colours, unchanged.
- Placeholder links, to confirm before release: privacy policy, Play listing and feedback email are constants in `ui/settings/SettingsScreen.kt`.
- The Settings footer reads the build's real version, not "1.0 (1)".

**Start, Setup, Undo**
- Ends caused by a missing screen lock, notifications or an error get a card with Dismiss only: the prototype has copy for the stopped and admin-off cards, not these, and battery settings don't fix an error.
- The offer's "5 locks after Not now" counts every credited lock, interrupted ones included (`lockCount`).
- Landscape: Start scrolls, pinned to the bottom; Undo's cookie shrinks to 128 dp and its detail rows scroll.
- The full-screen timer sheet's mini lock uses the lock palette.
- In landscape-short windows the full-screen timer sheet drops its mini lock so the title and steps fit; the prototype has no landscape frame.
- A lock until a time less than the minimum away shows Undo and then isn't started (SPEC Open).

**Lock screen and the end**
- Coming back to the lock screen during a running pause (phone locked again) shows Pause ready: the hero counts the lock, the line is the real "Locks again at …", and Keep locked ends the pause; the pause stays used. The notification shows the same face while the keyguard is locked (Pause ready, the lock's countdown, Unlock behind the PIN); it follows within one paused tick (5 s) of the keyguard locking.
- The end screen's label follows whether the person watched it reach zero (lock screen resumed with the screen on), not a fixed delay, so an end that happened with the screen off always says "Ended at".
- A hold cut off by a rotation (the system cancels the touch) keeps its progress for 3 s; touching again continues it.
- At 393 dp width the 296 dp end shape is a little smaller relative to the screen than in the 360 dp frame.
- The kept time's units are styled by splitting digits from the rest, so a locale that puts the unit before the number is untested.
- Unlocked, Done fades the lock layer out over Start inside `MainActivity` (300 ms, colours switch at the midpoint). Over the keyguard, Done in `LockActivity` hands over to `MainActivity` with the system's task switch after the PIN, not a crossfade, since a custom animation between two tasks needs a hidden API (`makeCustomTaskAnimation`).
- While the lock layer shows, `MainActivity` turns recents screenshots off (FLAG_SECURE below 33) and sets a dark splash theme and task background, so a warm launch shows a plain dark window, never a stale timer frame. The static end screen keeps screenshots on. A cold start after process death with the task kept still gets the manifest's light splash: Android applies the persisted splash theme only to a new task.

**Notification and widgets**
- The chronometer comes from the system: "04:08" with a leading zero under an hour, where the prototype shows "4:08"; the status bar chip likewise.
- Weight 500 text in `RemoteViews` uses duplicate views, since `textFontWeight` isn't remotable; text sizes are capped by measuring.
- The Quick Settings tile is kept (no Setup step); the prototype doesn't show one.

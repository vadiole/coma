# Notification and widget

Replaces DESIGN.md's Notification and Widget sections, which now summarise this file; built as recommended until the open calls at the end are settled, except where Build notes say otherwise. Strings follow DESIGN Copy rules; "21:40" is the end-time formatter, "tomorrow" variant included.

## The idea

Each surface answers the one question of its moment, and the system ticks every number, so Brick never wakes to redraw.

- **Before a lock:** "If I lock now, when do I get the phone back?" The widget is a second clock set ahead by your usual lock: "1 h 35 min lock ends at" over "21:40", moving with the real clock.
- **During a lock:** "When does it end, and how do I pause?" The notification, a Live Update on 36.1+.
- **During a pause,** the only time the home screen is seen mid-lock: "How long until it locks again?" The widget and the chip count it down.
- **After a lock:** "Did it end as promised?" A plain line stays until an hour past the planned end.

One shape everywhere, a caption and a time: "Locked until 21:40" is the notification title, the widget's caption plus number, and the line under the Lock hero. Nothing starts a lock, spends a pause, or counts anything about the person.

## Widget

### Provider

`widget_info.xml`: `targetCellWidth` 2, `targetCellHeight` 1, `minResizeWidth` 40dp, `minResizeHeight` 40dp, no `maxResize*`, `resizeMode` both, `widgetCategory="home_screen|keyguard"`, `updatePeriodMillis` 0, no configure activity, `previewLayout="@layout/widget_preview"`, description "Shows when a lock started now would end, and counts down pauses."

`RemoteViews(Map<SizeF, RemoteViews>)` holds one entry per size in `OPTION_APPWIDGET_SIZES`, each with its hero measured for that size; rebuilt in `onAppWidgetOptionsChanged`.

### Size classes

Classes by reported size (cells are about 57–100dp wide, 80–124dp tall).

| Class | Rule | Typical | Layout file | Arrangement |
|---|---|---|---|---|
| Compact | w < 120 | 1×1 | `widget_compact` | Caption over hero, centred, padding 8dp |
| Row | 120 ≤ w, h < 170 | 2×1, 3×1, 4×1 | `widget_row` | Caption over hero, start-aligned, vertically centred, padding 16dp. From w ≥ 250 a trailing line, end-aligned, sits on the hero's baseline, at most 45% of the width |
| Tall | h ≥ 170 | 2×2, 4×2, 4×4, lock screen | `widget_tall` | Glyph at top start (idle and never set up only). Block anchored at bottom start: caption, 4dp, hero, 8dp, line. Padding 16dp |

**Hero size** = min(cap, fit to inner width, fit to inner height with the caption). Caps: Compact 24sp, Row 40sp, Tall 56sp under 250dp wide, else 72sp; floor 16sp. Measure the widest string the state can show with every digit as "8" ("88:88", "8:88:88"), at the font scale capped at 1.3×, and set it with `setTextViewTextSize(COMPLEX_UNIT_DIP, …)`. Ticking views never autosize, so "1:00:00" to "59:59" never changes the size.

### Tokens

| Element | Value |
|---|---|
| Background | `@drawable/widget_background`: solid `widget_card`, radius `system_app_widget_background_radius`, `clipToOutline` |
| `widget_card` / `widget_text` / `widget_secondary` | Recommended (S2): `system_neutral1_50` / `system_neutral1_900` / `system_neutral2_700`, and in `values-night` `system_neutral1_900` / `system_neutral1_50` / `system_neutral2_200`. Alternative: DESIGN `card` / `text` / `secondary` |
| Hero | weight 400, tnum, letterSpacing −0.02, `widget_text`, one line, line height 1.0 |
| Caption, line | 13sp/400, `widget_secondary`, at most 2 lines, phrase breaking on 33+ |
| Day period (12-hour) | Second `TextClock`, 13sp `widget_secondary`, 4dp after the hero on its baseline. Hidden in Compact |
| Glyph | `ic_brick_widget`, 24×12dp, radius 1.5dp, fixed `accent` (not dynamic). Shown only when idle or never set up, and only in Tall and in the Compact never-set-up state |

The colour is the same in every state: no inversion, tint or green.

### States

| State | Caption | Hero | Line (Row ≥ 250, Tall) | Ticks by itself | Tap opens |
|---|---|---|---|---|---|
| Never set up | none | "Set up %s" 17sp/600 `widget_text`, glyph above it | none | nothing | Main (Setup) |
| Idle | "1 h 35 min lock ends at" / "8 h lock ends tomorrow at"; Compact "1 h 35 min lock" | `TextClock` "21:40", ahead by the remembered duration | the allowance sentence, "5 min pauses, no limit." | hero | Main (Start, prefilled as always) |
| Undo | stays Idle (Undo covers the screen, and leaving it cancels) | | | | |
| Locked | "Locked until" / "Locked until tomorrow" | "21:40", static | `Chronometer` "%s left", e.g. "1:42:10 left" | line | Lock |
| Waiting for unlock | "Pause starts when you unlock" | "05:00", static (the full pause length) | "Lock ends at 21:40" | nothing | Lock |
| Paused | "Locks again in" | `Chronometer` countdown "04:12" | "at 20:46" | hero | Lock (has "Lock again") |
| Paused to the end | "Lock ends in" | `Chronometer` countdown "04:12" | "at 21:40" | hero | Lock |
| Ended | "Lock ended at"; Compact "Ended" | "21:40", static | none | nothing | Main |
| Ended early | "Lock ended early at"; Compact "Ended early" | "14:32", static | the cause (table below) | nothing | Main (shows the missing Setup step, if any) |

- **No pause counts on the widget:** mid-pause a count reads as something to spend.
- **Ended and Ended early** stay until one hour past the planned end or until Main opens, so a fault is visible for as long as the person believed they were locked. A non-wakeup `RTC` alarm returns to Idle; late is harmless, it fires on the next screen-on.

| Cause (`EndReason`) | Line |
|---|---|
| `Fault` | "%s hit an error, so the lock ended." |
| `ScreenLock` | "The screen lock was removed." |
| `Admin` | "Device admin was turned off." |
| `Notifications` | "The timer notification was turned off or hidden." |
| `Restricted` | "Background use was restricted." |

### The idle clock

The hero is a `TextClock` whose zone makes it show now + d, d being the duration Start would open with:

- `id = "GMT±hh:mm"` for `offset(now + d) + d`, wrapped into −12:00…+11:59. `offset(t)` is the device zone's offset at the instant t, so a DST change inside d is already counted. Build the string with `Locale.ROOT`. `TextClock.setTimeZone` is a `@RemotableViewMethod` (SDK 37 `TextClock.java:528`), sent with `setString(id, "setTimeZone", …)`.
- `format24Hour` = best pattern for "Hm"; `format12Hour` = "hm" without the day period, which goes in the second `TextClock` (format "a", same zone).
- "tomorrow" in the caption is true when the date of now + d is later than today's.
- `IdleClock`, pure and unit tested: `zoneId(now, d, zone)` and `nextRefresh(now, d, zone)` = earliest of midnight − d, midnight, next DST transition − d, armed as a non-wakeup `RTC` alarm.
- 24 h shows the current time with "24 h lock ends tomorrow at".

### Updates

The launcher ticks every `TextClock` and `Chronometer`. `updateAppWidget` runs only on:

- a lock state change: start, pause reserved, pause started, reservation lapsed, pause ended, Lock again, end, fault
- the remembered duration or level changing
- `TIME_SET` (covers the 24-hour setting), `TIMEZONE_CHANGED`, `LOCALE_CHANGED`, `MY_PACKAGE_REPLACED`, options changed
- the idle refresh and end-state alarms, the first unlock after boot
- `SCREEN_ON` during a lock, plus a service handler callback at the lock end while the screen is on, so a Chronometer never shows "−00:01"

A `Chronometer` base is `elapsedRealtime() + (target − now)`, recomputed on every push, so the first `onUpdate` after a reboot rebuilds it from the stored wall-clock target.

### Taps and accessibility

- One target: an activity `PendingIntent` on `@android:id/background` (keeps the launch animation). Lock is `showWhenLocked`, so the lock screen widget opens it without the bouncer. No buttons, no broadcast taps.
- No root content description, which would go stale next to a ticking view. The caption has a spoken form ("1 hour 35 minute lock ends at"); `TextClock` and `Chronometer` read their own text.

### Structure

Each layout file has the same ids, so one builder fills all three: `@android:id/background` (FrameLayout) › `glyph` (ImageView) + `block` (LinearLayout, vertical) › `caption` (TextView), `heroRow` (LinearLayout, horizontal, baseline-aligned) › `heroText` (TextView) | `heroClock` (TextClock) | `heroTimer` (Chronometer), `period` (TextClock); then `line` (TextView) | `lineTimer` (Chronometer). In `widget_row` the line views sit at the end. One hero view and at most one line view are `VISIBLE`. No bitmaps, so the 37 bitmap budget never applies.

### Preview and API differences

| API | Difference |
|---|---|
| 31–34 | Static `previewLayout`: Row, Idle, "1 h lock ends at" / "21:40", with the system neutrals; the time is a `TextClock` with quoted literal formats, so it reads "9:40 PM" on a 12-hour phone |
| 35+ | `setWidgetPreview` with the real Idle RemoteViews, so the picker shows the live clock. Re-sent when the duration changes. It is limited to 2 per hour, and a `false` result is skipped; it is tried again at every process start, on boot and when Start opens, whenever none is present. A force stop replaces the widget with the app icon; accepted |
| 36.1+ phones | Lock screen widget host (Pixel 16 QPR2, by press reports). Same layouts, usually the Tall class. Nothing depends on it |
| all | Dynamic colour is always available (minSdk 31) |

## Notification

### Rules for every state

- Channel `lock`, `IMPORTANCE_DEFAULT`, silent, `setOnlyAlertOnce`. Every post, the ended-early notice included, is also silent by itself (the `silent` group with `GROUP_ALERT_SUMMARY`, what `NotificationCompat.setSilent` does; 35+ turns it into `FLAG_SILENT`), because Settings gives the channel the default sound when someone sets it from Silent back to Default, as Setup asks, and an app can't take a channel's sound away. Checked on 37: no sound, `PROMOTED_ONGOING` kept, shown on the keyguard with silent notifications hidden.
- `VISIBILITY_PUBLIC`, so the card looks the same when content is hidden. Nothing in it is private.
- Small icon: the glyph. `setColor(#2C7D58)`, not colorized.
- Standard template with `BigTextStyle`. No custom views, no actions, no large icon.
- Countdown chronometer in the header: `setUsesChronometer`, `setChronometerCountDown`, `setWhen(target)`.
- The tap opens Lock directly.
- On 36.1+, `setRequestPromotedOngoing(true)` while `canPostPromotedNotifications()`. Post only when title, text, target or promotion changes.

### States

| State | Title | Collapsed text | Expanded text (always shown on a Live Update) | Counts down to | Ongoing |
|---|---|---|---|---|---|
| Locked, pause available | "Locked until 21:40" | "Tap, then hold 3 s to pause" | "Tap, then touch & hold 3 s to pause. " + Lock's footnote sentence: the allowance, "2 of 3 pauses left. 1 min each." when pauses are counted, or for Hourly from `h` = 4 "1 pause of 1 min left this hour. One each hour." | lock end | yes |
| Locked, next pause later | "Locked until 21:40" | "Next pause at 21:00" | "Next pause at 21:00. " + the count sentence as above, or for Hourly from `h` = 4 "One 1 min pause each hour." (the hourly total stops being true once a pause is used) | lock end | yes |
| Locked, none left | "Locked until 21:40" | "No pauses left" / "All 3 pauses used" / "No pauses. Calls still work." | same as collapsed | lock end | yes |
| Waiting for unlock | "Locked until 21:40" | "Unlock to start the 5 min pause" | same | lock end | yes |
| Paused | "Locks again at 20:46" | "Lock ends at 21:40" | "Lock ends at 21:40. Tap to lock again sooner." | pause end | yes |
| Paused to the end | "Paused until 21:40" | "Then the lock ends." | same | lock end | yes |
| Ended early | "Lock ended early at 14:32" | the cause line (widget table) | same | none, `setShowWhen(false)` | no |
| Ended | cancelled | | | | |

- **Ended early** posts on its own id, so removing the lock notification can't take it, silent, cancelled when the next lock starts, `setTimeoutAfter` to one hour past the planned end. When notifications are the cause, only the widget says it. Setup's line becomes "Brick sends no other notifications, except to say a lock ended early." (S4).
- **Normal end:** nothing posted; Lock and the widget say it.

### Lock screen, Live Update, chip

- **Promoted (36.1+):** expanded at the top of the shade and lock screen, on the always-on display, plus the chip.
- **Not promoted** (before 36.1, demoted, Live Updates off): same content, collapsed on the lock screen, so the collapsed text carries the hold hint. On 36.1+ it is reposted unchanged at every screen off, because the compact lock-screen style folds a notification the person has seen into the icon row until it is updated.
- **Chip:** the header chronometer, with no `setShortCriticalText`. Recommended (S3): the adaptive format "1h 42m", "42m", then "2m 10s" in the last 3 minutes, ticking once a minute. API 37 has it for `MetricStyle` timers (`Metric.TimeDifference.forTimer(end, FORMAT_ADAPTIVE)`, `Notification.java:13002`, set through `setUseAdaptiveFormat` at :12641). If the plain "1:42:10" shows in full, skip `MetricStyle`. A pause always uses the plain "04:12": seconds matter while finishing a task. In apps the chip shows a pause, and any activity shown over the lock screen reveals it during the lock too: the in-call screen and a ringing Clock timer show the lock countdown "06:16" beside their own (37), so a call reads "00:02" next to it.
- **Dismissed:** repost at once (the only way back to the pause), never promoted again for that lock, respecting the dismissed Live Update.

## How the two relate

The notification is the surface during a lock; the home widget is the surface idle, paused and after; the lock screen widget repeats the notification's facts. Times match everywhere except the chronometer format (risk 4).

## Ideas considered

| Idea | From | Verdict | Why |
|---|---|---|---|
| Idle clock running ahead by the usual lock | Idea, Calm | taken | Answers the deciding question at zero cost; gives the widget a reason to stay on the home screen ([HIG widgets](https://developer.apple.com/design/human-interface-guidelines/widgets): an icon copy adds little) |
| Zone offset taken at the end instant | this doc | taken | Calm was an hour off across DST, Idea needed a yearly alarm; this needs one refresh at transition − d |
| Idle shows the last duration only | Utility | variant 2 in the mock | Never stale, but it's a launcher icon with a number |
| Glyph shape as the state | Idea | dropped | A 1.5dp outline on 24×12dp is unreadable at arm's length |
| Inverted slab while locked or paused | Utility | dropped | A near-white block on the night home screen |
| Static end time plus a "%s left" line | Calm, Idea | taken | Calm fact first, live detail second |
| Pause countdown as the widget's main job, no counts | all three, product research | taken | The one moment the home screen is seen mid-lock |
| Breakpoints by width, hero fitted per reported size | platform critique | taken | A 2×2 is about 130 to 180dp wide; 48–56sp didn't fit |
| 1×1 | Utility, [quality tier 1](https://developer.android.com/design/ui/mobile/guides/widgets/widget_quality_guide) | taken | The launcher already squeezed the 2×1 into one cell (Deviations); designed beats clipped. Removes "a 1×1 widget" from DESIGN's Out of scope |
| Start or presets on the widget | product.md, Google Clock | dropped | Accidental starts (unlock research, Digital Detox); SPEC |
| "Lock again" notification action | Utility, Idea, Opal | dropped | A stray tap in the shade ends a pause irreversibly; Lock is one tap away; may raise the bouncer (ENGINE C13) |
| ProgressStyle bar with pause points | product research | dropped | Moves only on reposts, stale in doze, reads as a game |
| End time "21:40" in the chip | Idea | variant 3 | Two clock-like times in the status bar |
| 30 s warning before relock, "ending soon" | product research | dropped | The ticking chip says it; adds anxiety |
| Notice on every normal end | Idea, product research | dropped | Breaks the Setup promise for nothing that Lock and the widget don't already say |
| Fault-only notice | all three | taken (S4) | Trust; a fault is never silent |
| Repost after dismiss, without promotion | Utility | taken | Settles SPEC versus [Live Update guidance](https://developer.android.com/develop/ui/views/notifications/live-update) |
| Custom notification view, colorized | — | dropped | Both block promotion (`hasPromotableCharacteristics`) |
| Dynamic neutrals | Calm, Idea | taken (S2) | Tier 1 theming; low chroma stays calm ([Nothing OS](https://beebom.com/nothing-os-2-5-review)) |
| Generated preview | Idea | taken on 35+ | The picker shows the real clock |
| A design that relies on the lock screen widget | — | dropped | The Pixel host and its taps are unverified |

## Open risks to check on a real phone

1. A custom `GMT±hh:mm` `TextClock` renders right on Pixel Launcher, One UI, Nothing and Nova, in half-hour zones and in the generated preview.
2. People read the idle clock as "when a lock would end", not a wrong clock or a nudge. Test the three idle variants with five people first.
3. The chip: does the plain chronometer show "1:42:10" in full; does `MetricStyle` still show the hint (S3).
4. The system chronometer shows "04:12" under an hour (`DateUtils.formatElapsedTime`), Lock shows "4:12". Accept, or move Lock to MM:SS. The chip shows this countdown over the dialer and a Clock alarm during a lock (37), next to their own timers.
5. The end swap beats "−00:01" on the launcher and the keyguard host, screen on across the end and just after.
6. The lock screen widget opens `LockActivity` without the bouncer, and Pixel offers full widgets there.
7. A reboot mid-lock: the first `onUpdate` rebuilds Chronometer bases.
8. `system_neutral2_700` on `system_neutral1_50` contrast with saturated wallpapers.

## Open calls

- **S1** The idle widget content: the clock running ahead (recommended), the last duration, or the glyph and name.
- **S2** The widget colour: dynamic neutrals (recommended) or Brick's warm `card`.
- **S3** The chip over an hour: adaptive "1h 42m" (recommended), "1:42:10", or the end time.
- **S4** The fault-only notice, and the Setup line that goes with it (recommended).

## Build notes

Where the build differs from the sections above, and why. Each open call is one constant in `Tuning.kt` (`IDLE_WIDGET`, `WIDGET_COLOUR`, `CHIP`, `END_NOTICE`), so a variant is one debug edit away.

- **S3 ships the plain chronometer.** On API 37 `MetricStyle` replaces the text with the metric: the promoted card shows "Locked until 9:47…", the label "Time left" and a large "1h 44m", and the hold hint is gone from the lock screen. Showing `when` without the chronometer (`Chip.Relative`) keeps the text and gives the adaptive chip, but the header then reads "in 1h". On the emulator the chip never shows while locked (the lock screen has none, and it is hidden while Lock is in front); in apps it only shows a pause, which is plain "00:24" in every variant. `Chip.Adaptive`, `Chip.Relative` and `Chip.EndTime` stay one constant away. S3 is still open.
- **The glyph is the three-brick glyph at 24 × 12.9dp**, not a 24 × 12 bar: a single bar reads as Do Not Disturb (DESIGN Shape).
- **Compact captions take up to 3 lines** ("Lock / ended / early at" did not fit 2 on a 1×1, and "ended" broke inside the word with an ellipsis on 31 at 1.0 font), so Waiting uses "Pause starts at unlock" and the end states "Ended" and "Ended early" there.
- **Structure:** the centred states (never set up, the Name variant) use a fourth layout, `widget_centre` (glyph over a 17sp/600 label); a static time in 12-hour format puts its day period in `periodText`, a plain `TextView` beside the `period` `TextClock`. In Row the never-set-up state has no glyph, as the Glyph rule says; the Name variant shows it there.
- **Captions and lines break balanced**, so "45 s pauses, no limit." wraps as "45 s pauses, / no limit." rather than leaving "limit." alone.
- **`initialLayout` is a blank card** (`widget_loading`), so a 1×1 never shows the clipped 2×1 preview before the first push.
- **Pushes are deduplicated by content per widget**, and the last pushed content is kept in device-protected storage, so a process start pushes only when something changed. Every process start runs the check: a lock ended by the crash guard writes the end with no listener, and the widget kept "Locked until" until the next push.
- **Nothing is pushed before the first unlock:** `AppWidgetManager` throws "User 0 must be unlocked for widgets to be available". `USER_UNLOCKED` and `BOOT_COMPLETED` force a push.
- **The refresh alarm is an exact non-wakeup `RTC` alarm** (the exact-alarm permission is already held for the watchdog), so the idle "tomorrow" switch and the end-state expiry land on time once the screen is on; without the permission it falls back to `setWindow` with Android's 10 minute minimum window.
- **The generated preview (35+) is sent** (`setWidgetPreview` returns true, the system writes the file) and is sent again when `getWidgetPreview` finds none, since a package update clears it; the Pixel launcher picker on the API 37 emulator shows it live ("10 min lock ends at 10:05 AM").
- **The ended-early notice opens Brick**, not Lock, so a missing Setup step is one tap away, and it cancels on tap.
- **A force stop on 15+ (`Stopped`) has its own line:** "Brick was force stopped, so the lock ended."
- **Not done here:** the line under the Lock hero still reads "Until 21:40" (DESIGN Lock), not "Locked until 21:40".


# Brick design

This replaces the earlier brief. Behaviour lives in `SPEC.md`; this file defines how Brick looks, moves and reads. Every rule here is meant to be checked against the build. Open taste calls are listed at the end and marked **(Q2)** etc. where they apply.

Source prefixes: **B** = `~/Projects/boing/app/src/main/java/vadiole/boing/ui/common/`, **U** = `~/Projects/unicode/app/src/main/kotlin/vadiole/unicode/ui/common/`. Copy from main checkouts only.

## Principles

1. **Green is the one thing to do here.** Each screen has at most one green element, and it is the action the person most likely came for. Cancel, Close, "Lock again" and anything optional are neutral.
2. **No surprises while locked.** Every rule that applies on Lock is printed on Start first, in numbers: that the lock can't end early, how many pauses there are, and how to reach them once the phone has locked again. The preset is the person's own choice of how strong the lock is, up to no pauses at all. Lock never shows a control that won't work; it says when it will, or that it won't.
3. **One number per screen.** Each screen has a single dominant value (duration, countdown, time left). Everything else is smaller and quieter.
4. **Reuse before inventing.** A need is met by a boing component as-is, then by a boing component with a parameter added. A new component needs a reason written in this file.
5. **Facts, not feelings.** Copy states times and counts. Nothing praises, warns, celebrates or scolds.

## Visual language

### Colour

`B/Palette.kt` copied as-is, with one token added: `accent`. `destructive` is dropped (nothing is destructive), and so are `darkInk`, `ink()` and `plateColor`, which only the uncopied `ActionCell` uses. Night is read once from `configuration.isNightModeActive`; a theme change recreates the view tree. The widget can't read `Palette`, so its colours are duplicated as resources in `values/` and `values-night/`.

| Token | Light | Dark | Used for |
|---|---|---|---|
| `background` | `#E9E7E1` | `#1B1B1D` | Window; label on the default PrimaryButton |
| `card` | `#F6F5F1` | `#262628` | Slider internals (existing), widget background |
| `track` | `#D3D0C8` | `#343437` | Hold control base, slider and segmented tracks, step button plate |
| `text` | `#1B1B1C` | `#EDEDEB` | Primary text, hero numbers, default PrimaryButton fill, segmented pill, slider thumb, step glyph |
| `secondary` | `#67666C` | `#8D8D91` | Supporting lines (boing's values, unchanged) |
| `accent` | `#156141` | `#2C7D58` | See below **(Q5)** |
| `lightInk` | `#F4F4F2` | `#F4F4F2` | Label on `accent`, hold label |
| `ripple` | `#1F000000` | `#29FFFFFF` | TextButton and StepButton ripple |

Contrast (WCAG): `lightInk` on `accent` 6.8 light, 4.6 dark; `secondary` on `background` 4.6 light, 5.2 dark; `lightInk` on dark `track` 11.3. The hold progress, `accent` on dark `track`, is 2.5:1: acceptable for a fill that grows under the finger, and the label carries the control.

**Always dark:** Undo and Lock use the dark palette whatever the system theme, with light status and navigation bar icons. Setup and Start follow the system. From light Start to Undo, and back on Cancel, the window background animates between light `background` and `#1B1B1D` over the 260ms screen change on the same curve, and the bar icons flip at 130ms. **(Q4)**

**Accent is used only for:**
- the fill of the screen's one primary action: Setup "Continue" / "Try again" / "Turn on" / "Open settings", Start "Lock for …", Paused "Unlock";
- the progress fill of the hold control;
- the launcher icon background, the widget idle glyph, and the notification `setColor` (`#2C7D58`).

**Accent is never used for** text, numbers, icons inside the app, the slider, the step buttons, the segmented control, Undo, Finished, "Lock again", or any gradient or translucent tint.

### Type

System sans, Kit's typefaces: 400, 500 (`fontMedium`, segmented and TextButton labels only), 600 (`fontSemibold`). Every string containing a digit sets `fontFeatureSettings = "tnum"`. Multi-word text uses boing phrase breaking (`phrased` in `B/Kit.kt`).

Sizes are Kit constants. Keep `TEXT_BODY` 17, `TEXT_CONTROL` 15, `TEXT_SECONDARY` 13; add two:

| Constant | Size / weight | Where |
|---|---|---|
| `TEXT_HERO` | 88sp / 400, line height 1.0, tracking −0.02em | Lock time left, pause time left, Undo digit |
| `TEXT_TITLE` | 28sp / 600, line height 34sp, tracking −0.01em | Start duration, Undo and Setup titles, Finished |
| `TEXT_BODY` | 17sp / 400, line height 24sp | Rules, Setup paragraphs, supporting lines |
| `TEXT_SECONDARY` | 13sp / 400 | Lock footnote, widget caption |

Button and segmented labels keep the sizes set inside their components (PrimaryButton 17sp/600, TextButton and segmented 15sp). Line height and tracking for hero and title are set where each view is built; there is no typography system.

- Hero never wraps: one line, font scale capped at 1.3×. Its size is fitted once when Lock opens, to the widest string that visit can show (the starting time left with every digit measured as "8", e.g. `88:88:88`, `8:88:88` or `88:88`), shrinking down to 48sp to fit the content width, and kept until Lock closes, Paused included. So "10:00:00" → "9:59:59" and "1:00:00" → "59:59" never change the size. At 88sp, 10 h and longer already shrinks on a 360dp phone.
- The Start duration never wraps: one line, font scale capped at 1.3×, shrinks to fit the space beside the step buttons down to 20sp. The longest value is "23 h 55 min".
- Segmented labels: font scale capped at 1.3×, so four labels fit 360dp at 200% font size.
- Everything else wraps and never clips or ellipsizes.

### Shape

- **Pill:** a true full pill, corner radius exactly 50% of the measured height, so the ends are semicircles (owner confirmed). Drawn with `addSquircle` from `B/Squircle.kt` at radius h / 2, set when the size is known, as `PrimaryButton.onSizeChanged` already does; at that radius the shape must match `addRoundRect(rect, h / 2, h / 2)`, which is checked once in a screenshot. Heights grow with the label at large font sizes (56dp and 40dp are minimums), and the radius follows. Every button, the hold control, the segmented control and its pill. Step button plates are circles.
- **Brick glyph:** a 2:1 rectangle, corner radius height / 8. Launcher icon 44×22dp, radius 2.75dp; widget and notification glyph 24×12dp, radius 1.5dp.
- **Widget:** the system radius `android.R.dimen.system_app_widget_background_radius`.
- No cards, no shadows, no elevation, no dividers. Layers separate by tone only.

### Space

4dp grid. Steps used: 4, 8, 16, 24, 40. A hero number is always 8dp from the lines above and below it.
- Side margins 24dp; content centred with Kit's `centreContent` (`CONTENT_WIDTH` 600dp).
- Primary button's bottom edge sits 24dp above the navigation bar inset.
- Touch targets at least 48×48dp.

## Components

Eight pieces, all copied from boing unless stated. Support files copied as-is: `B/Metrics.kt`, `B/Kit.kt` (plus the two constants above), `B/Squircle.kt`, `B/SpringAnimator.kt`, and the 3-line `HapticThread` from `~/Projects/boing/app/src/main/java/vadiole/boing/engine/Haptics.kt`. `B/TickHaptic.kt` and `B/HumHaptic.kt` are copied with `VibrationAttributes.USAGE_ACCESSIBILITY` changed to `USAGE_TOUCH`, so the system touch-feedback setting applies. boing is minSdk 33 and Brick is 31, so the copied API 33 calls are guarded: `PHRASES`, `phrased()` and `setLineBreakConfig` run only on 33+ (plain line breaking below, and `PHRASES` built lazily so `Kit.kt` loads on 31), and `TickHaptic` and `HumHaptic` use `VibrationAttributes.createForUsage` and `vibrate(effect, attributes)` only on 33+, taking their existing `performHapticFeedback` fallback below. Not copied: `Lock.kt`, `Group.kt`, `ActionCell.kt`, any Nav, anything from iroko or tremor.

### PrimaryButton

The one button. Source `B/PrimaryButton.kt` with two colour parameters added, a hold mode ported from `U/HoldActionCell.kt`, and the busy/trailing slot reserved only when one of them is set (today it always reserves about 73dp, which wraps "Lock for 23 h 55 min" from about 1.15× font):

`PrimaryButton(context, palette, title, fill = palette.text, ink = palette.background)`

- **Default** (Cancel, Close, Unlock on Finished): exactly boing's look, `text` fill and `background` label.
- **Accent:** pass `fill = accent`, `ink = lightInk`.
- Height at least 56dp, growing with the label (existing); hold included. Width: the content width.
- Label, press spring (scale 0.97, stiffness 2500, damping 0.55), 180ms title crossfade, `Button` accessibility: existing code. A fill change (accent to default) runs with the title crossfade. No colour change on press, no haptic on tap.
- `busy`, `trailing` and disabled stay in the file; no screen uses them.
- **Double-tap guard:** a button that appears where another screen's button was (Cancel on Undo, "Lock for …" back on Start) ignores a touch whose down event came before it was attached or within `ViewConfiguration.getDoubleTapTimeout()` of it.

**Hold mode** (Lock only). Ported from `U/HoldActionCell.kt` with these changes: 3000ms instead of 1000ms (SPEC), fill clipped to the pill path, one `TickHaptic` on touch down instead of a tick every 100ms (SPEC: haptics mark the start), `LONG_PRESS` on completion kept as unicode has it, and the long-click listener removed so no path skips the wait. Unicode's drain (180ms, `DecelerateInterpolator(1.8f)`) and tap nudge (to 15% over 60ms, back over 180ms) are kept.
- Base `track`, progress `accent` from the start edge (left in LTR, right in RTL). Label `lightInk`.
- Touch down changes the label from "Touch & hold to pause" to "Pausing in 3", then 2, then 1, at each whole second remaining.
- Completion: see Lock > Paused. No fade-out.
- Release, slop exit, focus loss or `ACTION_CANCEL` before completion: the fill drains and the label returns. No haptic, no message.
- TalkBack: the click action (`ACTION_CLICK`) is labelled "Pause for 5 minutes after waiting 3 seconds" (preset length). Double tap starts the same 3000ms fill; `stateDescription` reads "Pausing in 3 seconds", 2, 1. A second double tap cancels and sets it to "Pause cancelled".

### TextButton

Low-emphasis action. Source `B/TextButton.kt` as-is, except the ripple mask's 24dp radius cap is removed so it stays a full pill when the button grows: at least 48dp tall, 15sp/500, `text` colour. Used for Paused "Lock again".

### SegmentedControl

Preset choice. Source `B/SegmentedControl.kt` with the lock glyph and `Lock.kt` dependency removed, and the fixed `corner` replaced by radius = measured track height / 2 (track and pill), since the track grows past 40dp at large font sizes. Colours, 15sp/500 labels, spring (stiffness 600, damping 0.8), focus ring and `RadioGroup` accessibility stay boing's.
- One segment per preset, labels from the preset list, so removing a preset removes a segment and nothing else. Height at least 40dp, touch area 48dp.
- Silent, as boing's: a segmented control is confirmed by its pill.

### Slider

Duration, the quick choice. Source `B/Slider.kt` with `showLock`, `finishLock` and the padlock removed, and `detent: Float` replaced by `detents: FloatArray`. Visuals stay boing's. Gesture handling is existing and stays: it claims a drag only after horizontal travel passes touch slop before vertical (so it works inside Start's scroll view), a tap on the track jumps there, a grab keeps its offset, and it mirrors in RTL with 5 min at the start edge.

- 5 min to 24 h, progressively scaled. The track is split into seven equal segments at 5 min, 15 min, 30 min, 1 h, 2 h, 4 h, 8 h, 24 h, so the six SPEC quick choices sit at even spacing and are the detents (snap, tick, existing mark). Short sessions get most of the track; 24 h is the far end and takes a deliberate drag across the last segment.
- Dragging moves in coarse steps, at most four per segment so each step is at least about 10dp of finger travel on a 360dp screen: 5 min up to 30 min, 15 min up to 2 h, 30 min up to 4 h, 1 h up to 8 h, 4 h up to 24 h. Precision is the step buttons' job, not the slider's.
- Any 5-minute value set by the step buttons is drawn at its proportional place inside its segment (linear within the segment), without snapping. The next drag snaps to the slider's own steps from there.
- Every step plays a `TickHaptic`; fast drags add the speed hum (existing).
- Accessibility: `SeekBar` (existing); `formatValue` returns the spoken duration ("1 hour 30 minutes", see Copy rules); volume keys and swipe move one slider step.

### StepButton

Duration, the precise choice: a − and a + beside the Start duration, each changing it by 5 min, which is SPEC's custom control in 5-minute steps. Source `B/CloseButton.kt` (48dp target, round plate, stroked glyph, oval ripple, `Button` class name) with the glyph made a parameter, `StepButton(context, palette, glyph = MINUS | PLUS, label)`, a repeat on hold added, and boing's segmented focus ring added (2dp stroke, `text` at alpha 77, 2dp outside the plate). Searched first in boing, unicode, tremor and iroko: no wheel, number input, chip row or bound stepper exists. The nearest are `~/Projects/tremor/app/src/main/kotlin/vadiole/tremor/view/HapticCounter.kt` (a −/count/+ demo with no bounds, no accessibility and its own prefs) and `.../tremor/view/ScrollWheelView.kt` (an unbounded tick wheel that holds no value), so neither is copied.

- **Size:** 48×48dp touch target, 40dp plate (the segmented control's height), glyph 14dp wide with a 2dp round-capped stroke. The two buttons sit 8dp apart.
- **Colours:** plate `track`, glyph `text`, ripple `ripple` clipped to the plate. Never accent.
- **Tap:** changes the duration by 5 min, one `TickHaptic`, the slider thumb and the end time move to match.
- **Hold:** after 400ms the step repeats every 100ms, one `TickHaptic` per step, until release, slop exit or `ACTION_CANCEL`. No acceleration: holding from 1 h to 4 h takes about 4 s, and the slider covers bigger moves.
- **Press:** plate scale 0.92 on the PrimaryButton press spring (stiffness 2500, damping 0.55), back on release.
- **Bounds:** at 5 min the − is disabled, at 24 h the +. Disabled draws the glyph in `secondary` with no ripple and no haptic; a hold that reaches the bound stops there silently.
- **Values:** steps land on whole 5 minutes. A value off that grid (never produced today) rounds to the nearest 5 min first.
- **TalkBack:** content descriptions "5 minutes shorter" and "5 minutes longer"; `stateDescription` is the resulting spoken duration ("1 hour 35 minutes"), so TalkBack speaks the new value on each double tap of the focused button. Disabled buttons stay focusable and read as disabled. Focus order: duration, −, +, end time, slider.
- **RTL:** − stays before + in reading order, so it mirrors with the row.

### SwapText

Text that changes state. Source `B/SwapText.kt` as-is (exit 140ms, enter 260ms after 40ms, 4dp blur, 3% shrink, `reserve`). Used for the Start pause rule, the Undo digit, and the Lock and Setup state swaps. Text that only ticks (countdowns) is a plain `TextView`.

### Widget

New, built with `RemoteViews`. One size, 2×1, not resizable. Background `card` (following system theme, from resources), system widget radius, 16dp padding, content stacked and centred.

### Launcher icon

Adaptive icon. Background `#156141`. Foreground: the brick glyph in solid `#F4F4F2`, 44×22dp, radius 2.75dp, centred in the 108dp canvas. Monochrome layer: the same glyph. No other marks.

## Screens

Times below ("21:40") come from the end-time formatter in Copy rules. Durations follow Copy rules.

Screen changes have no navigation stack: each screen replaces the window content with a 260ms crossfade on `(0.32, 0.72, 0, 1)`, the old content fading out over the first 140ms on `(0.4, 0, 1, 1)`. Back on Setup or Start leaves the app; Back on Undo cancels.

### Setup

**Job:** get the phone ready, honestly, in the order that avoids a dead end. Shown on first run and whenever a step is missing and no lock is active. One screen whose text swaps (SwapText) step by step; each step is skipped when already done, and returning from system settings with the step done moves on. Layout for every step: `TEXT_TITLE` 40dp below the status bar, 24dp, `TEXT_BODY` paragraphs in `text` 16dp apart, left-aligned; PrimaryButton accent pinned at the bottom; content scrolls if it doesn't fit.

1. **Screen lock** (only if none is set): title "Set a screen lock first", body "Brick uses your phone's own lock screen. Without a PIN, pattern or password it can't keep the phone locked. Swipe doesn't count.", button "Open settings" (security settings).
2. **Device admin:** title "Brick locks this phone for a time you choose", body:
   - "Once locked, the phone locks again every time it's unlocked, until the time is up. Before each lock you choose how often it can be paused, if at all."
   - "Next, Android asks you to activate Brick as a device admin app. Brick uses it only to lock the screen. It has no internet access."

   Button "Continue" opens the system prompt. **Declined:** body becomes "Brick needs this to lock the screen. It can't do anything else with it.", button "Try again".
3. **Notifications** (required, see SPEC "Observed on the emulator"; skipped when permission is granted, the channel is enabled and its lock-screen visibility is not secret): title "Keep the timer on the lock screen", body "Brick's notification is the way back to the timer and the pause while the phone is locked. Brick sends no other notifications.", button "Continue" (system dialog). **Declined or channel blocked:** body becomes "Without notifications there's no way back to the pause after the phone locks again, so Brick can't lock yet.", button "Open settings" (the app's notification settings). **Hidden on the lock screen:** body "Notifications are hidden on your lock screen. Show them in Settings so you can reach the pause.", button "Open settings". Start is not reachable until this step passes.

**Admin turned off later:** step 2 with title "Brick can't lock the screen", body "Its permission to lock the screen was turned off. Turn it on to start a lock.", button "Turn on".

**System strings:** Device Admin `android:description`: "Brick uses this only to lock the screen during a lock you start." `onDisableRequested`: during a lock "This ends the lock now, before 21:40."; otherwise `null`.

### Start

**Job:** choose how long and how strict, read the rules, lock. Opening the app and pressing the button is a complete flow.

**Default:** the last duration and preset; on first run 15 min and Open.

**Choosing the duration** has two ways in, both always on screen: drag the Slider to snap to a quick choice, or tap − / + to move by 5 minutes from wherever it is. There is no separate picker, sheet or mode. A quick choice and a precise one share the same number, end time and button, so a mistake is visible in the same place whichever control made it. There is no typed entry, which is where "15 h instead of 15 min" comes from (Lock Me Out review), and 24 h is reachable only by a long drag to the far end or several seconds of holding +.

Layout, top to bottom. The content above the button is bottom-aligned, so on a tall phone the duration sits in the lower half within thumb reach, and on a short one it starts 40dp below the status bar:
1. Duration row: `TEXT_TITLE` duration at the start, e.g. "1 h 35 min"; at the end, StepButton − and +. Row height 48dp, title centred on it.
2. 4dp: `TEXT_BODY` `secondary` end time, "Until 21:40" ("Until tomorrow, 07:40" after midnight). It updates on every step of either control, so the end time is always in view while choosing.
3. 16dp: Slider.
4. 40dp: SegmentedControl: Open, Hourly, Three, Sealed.
5. 24dp: rules, up to four `TEXT_BODY` lines in `text`, 8dp apart, updating live:
   - "The lock can't be stopped early."
   - Pause rule (SwapText, swaps on preset change):
     - Open: "Touch & hold 3 s to pause for 5 min, as often as you like."
     - Hourly: "Touch & hold 3 s to pause for 1 min, once in each hour (%d in total)." (plurals; under 1 h: "Touch & hold 3 s to pause for 1 min, once.") **(Q2)**
     - Three: "Touch & hold 3 s to pause for 3 min, up to 3 times."
     - Sealed: "No pauses at all." **(Q6)**
   - Every preset except Sealed: "To pause, tap Brick's notification on the lock screen, then unlock with your PIN, pattern or password. Fingerprint and face unlock may not work."
   - "Calls and emergency calls still work."
6. At least 24dp, then bottom: PrimaryButton accent "Lock for 1 h", label following the duration: replaced instantly while the slider or a step button is under the finger, crossfaded (180ms) only after a single tap. Goes to Undo. It is the only green element; the step buttons and slider are neutral.

The end time recomputes every minute while Start is visible. Content above the button scrolls at large font sizes; the button stays pinned. When it scrolls, it opens scrolled so the duration row is in view.

**Edge states:** a missing screen lock or notification permission after Setup (including after a lock ended because one was removed) shows that Setup step instead of Start.

### Undo

**Job:** catch a mistaken start, which is only possible if the choice is visible. Always dark.

Layout: the group is centred in the space above the button, as on Lock.
1. `TEXT_TITLE` "Locking for 8 h"
2. 8dp: `TEXT_HERO` digit, 5 → 1, one per second, swapped with SwapText (the one countdown that animates).
3. 8dp: `TEXT_BODY` `secondary`, wrapping: end time and pause rule, "Until tomorrow, 05:40." then one of "A 5 min pause any time." / "A 1 min pause each hour." (under 1 h: "One 1 min pause.") / "3 pauses of 3 min." / "No pauses."
4. Bottom: PrimaryButton default "Cancel" (double-tap guard).

TalkBack: on entry, accessibility focus moves to Cancel and the screen announces once "Locking for 8 hours in 5 seconds." The digit is not announced.

At zero the phone locks and the lock is saved; no haptic, since no touch caused it. Cancel, Back or leaving Undo (SPEC) returns to Start with the same choices. Nothing on Undo is green.

### Lock

**Job:** show how long is left and the way out. Always dark, over the keyguard.

Layout: the bottom block is, top to bottom, the footnote (reserved at the height of the longest footnote this lock can show, at least two `TEXT_SECONDARY` lines), 16dp, the control slot (the control's height, at least 56dp); the control's bottom edge sits 24dp above the navigation bar inset. The block keeps its height in every state, so the hero group, centred in the space above it, never moves.

**Active, pause available**
1. `TEXT_HERO` time left: "42:10" under an hour (M:SS), "1:42:10" from one hour (H:MM:SS). Plain TextView updated each second, not a live region; its content description is "42 minutes left, until 21:40", updated each minute.
2. 8dp: `TEXT_BODY` `secondary` "Until 21:40"
3. Footnote, `secondary`, wrapping: "Pauses for 5 min, then locks again." (Hourly "1 min"); Three, plurals: "Pauses for 3 min, then locks again. %1$d of 3 pauses left."
4. Control slot: PrimaryButton hold, "Touch & hold to pause".

**Active, pause not available:** the footnote is empty and the control slot holds one centred `TEXT_BODY` line in `text`: Hourly "Next pause at 21:00", or "No pauses left" when the next hour starts at or after the end; Three used up "No pauses left"; Sealed "No pauses with this lock". When an Hourly pause becomes available the line swaps (SwapText) back to the control and footnote.

**Paused.** Same screen, no screen change. At completion the full green hold pill becomes the accent "Unlock" pill (title crossfade, the fill already matches), the hero group swaps with SwapText, and 400ms later `requestDismissKeyguard` is called, so "Paused 5:00" is seen before the bouncer. Paused ignores touches until the finger that held lifts.
1. `TEXT_BODY` `secondary` "Paused"
2. 8dp: `TEXT_HERO` pause left, M:SS, e.g. "0:41"
3. 8dp: `TEXT_BODY` `secondary`: "Locks again at 20:46", or "Lock ends at 21:40" when the pause reaches the end.
4. **Waiting for unlock** (keyguard still locked, up to 60 s after completion; SPEC): the hero shows the full pause length, not counting, and line 3 reads "Starts when you unlock". Control slot: PrimaryButton accent "Unlock" (calls `requestDismissKeyguard` again). If nobody unlocks within 60 s, the pause is returned and the screen swaps back to Active.
5. **Unlocked:** the hero counts down. 40dp below line 3: TextButton "Lock again" (ends the pause and locks now); it never sits in the control slot, and its space is reserved while waiting so the group doesn't move at unlock. Control slot: PrimaryButton default "Close", which finishes the activity, so a repeated tap on "Unlock" lands on something harmless.
6. When the pause ends with Paused on screen, it swaps (SwapText) to the matching Active state. When the lock ends during a pause, it goes to Finished.

**Finished:**
1. `TEXT_TITLE` "Lock ended at 21:40"
2. 8dp: `TEXT_BODY` "The phone won't lock again until you start a new lock."
3. Bottom: PrimaryButton default "Unlock". Calls `requestDismissKeyguard` and finishes the activity when its callback reports success or cancel. When the keyguard is already unlocked (the lock ended during an unlocked pause), the button is "Close" and finishes the activity.

The group is centred in the space above the button, as on Lock. Opening Brick during a pause shows Paused. Start is never reachable during a lock.

### Notification

**Job:** the way back to Lock after any relock (SPEC "Observed on the emulator"). Rules for every state: channel "Lock timer", description "Shows the time left and the way to pause while the phone is locked.", `IMPORTANCE_LOW`, silent, ongoing, `VISIBILITY_PUBLIC`; small icon the brick glyph as an alpha-only 24dp vector; `setColor(#2C7D58)`; a countdown chronometer (`setUsesChronometer(true)`, `setChronometerCountDown(true)`, `setWhen` the end shown), never typed seconds. A tap opens Lock. Reposted when dismissed (SPEC). There is no Pause action: a pause always goes through the hold.

| State | Title | Text | Chronometer to |
|---|---|---|---|
| Active, pause available | "Locked until 21:40" | "Tap to pause for 5 min" (preset length) | lock end |
| Active, none available | "Locked until 21:40" | The Lock line: "Next pause at 21:00", "No pauses left" or "No pauses with this lock" | lock end |
| Waiting for unlock | "Locked until 21:40" | "Unlock to start the 5 min pause" | lock end |
| Paused | "Paused until 20:46" | "Tap to lock again early" | pause end |

### Widget

**Job:** a reminder that locking is there, and a way back into a lock. Nothing starts from the widget.

| State | Content, stacked and centred | Content description | Tap opens |
|---|---|---|---|
| Idle | glyph (24×12dp, `accent`), 8dp, "Brick" 17sp/600 `text` | "Open Brick to lock the phone" | Start |
| Active | `TEXT_SECONDARY` "Until" ("Until tomorrow" after midnight) in `secondary`, "21:40" 22sp/600 tnum `text` | "Locked until 21:40" | Lock |
| Paused | `TEXT_SECONDARY` "Paused until" in `secondary`, "20:46" 22sp/600 tnum `text` | "Paused until 20:46" | Lock |

No accent while a lock is active.

## Motion and haptics

| What | Values |
|---|---|
| Button press | scale 0.97, spring stiffness 2500, damping 0.55 |
| Step button press | plate scale 0.92, same spring |
| Step repeat | first repeat after 400ms, then every 100ms; time, not animation, so not scaled |
| Button title change | crossfade 180ms |
| Segmented pill | spring stiffness 600, damping 0.8 |
| Text state swap | exit 140ms `(0.4,0,1,1)`, enter 260ms `(0.32,0.72,0,1)` after 40ms |
| Screen change | crossfade 260ms `(0.32,0.72,0,1)`, old content out over 140ms `(0.4,0,1,1)` |
| Hold fill | 3000ms linear in; drain and nudge as unicode (`DecelerateInterpolator(1.8f)`) |
| Hold complete to bouncer | 400ms; time, not animation, so not scaled |
| Countdown | no animation; text replaced each second (except the Undo digit) |

- All tweens and springs respect the animator duration scale; at scale 0 (`animatorsEnabled` false) every change is instant. The hold still takes 3000ms: it is time, not animation.
- Nothing loops, pulses or bounces on colour or alpha.

| Haptic | When |
|---|---|
| `TickHaptic` | slider step and detent, each step button step (tap or repeat), hold touch down |
| `HumHaptic` | fast slider drag (existing) |
| `LONG_PRESS` | hold completes |

Nothing else vibrates: no haptic on button taps, segmented changes, cancel, release, the lock at the end of Undo, or finish. A step button tick marks the value changing, not the tap; a disabled step button is silent.

## Copy rules

- Sentence case. No exclamation marks, no em dashes, no ellipses. Every full sentence ends with a period; buttons, titles, and single-fact lines ("Until 21:40", "No pauses left") don't.
- Say "lock" to the person, never "session". "Pause" is the allowance; "Unlock" as a button label appears only on buttons that dismiss the keyguard.
- Durations on screen: "5 min", "45 min", "1 h", "1 h 30 min", "24 h", from string resources (`%1$d h %2$d min`), never "hours", never "1.5 h". The hold is "3 s". Spoken text (content descriptions, `stateDescription`, announcements, `formatValue`) uses full words from `MeasureFormat` WIDE: "1 hour 30 minutes", "3 seconds". Every count uses `<plurals>`.
- End times: one formatter for every placeholder (Start, Undo, Lock, Paused, notification, widget, `onDisableRequested`): `DateFormat.getTimeFormat`, so 12/24-hour follows the device, prefixed "tomorrow, " when it falls on a later calendar day than now, and wrapped in `BidiFormatter.unicodeWrap(…, TextDirectionHeuristics.LTR)`. A string that reads "at %s" has a tomorrow variant without "at" ("Locks again tomorrow, 00:03"). The widget puts "tomorrow" in its caption and formats the time without it. Shown end times are reformatted when the date changes; during a lock the service does this for the notification and widget. Countdowns and durations get the same LTR wrap, so "1:42:10" never reorders in RTL.
- Name presets on the segmented control only; everywhere else state their numbers.
- State the rule and the exit. Never mention failure, streaks, willpower, focus or wasted time.
- Promise only what the keyguard allows everywhere: answering calls and emergency calls.
- Buttons say what happens: "Lock for 1 h", "Unlock", "Lock again", "Cancel", "Close".
- All strings in `strings.xml`.

## Out of scope

Onboarding tours, illustrations, cards, lists, settings screen, stats, streaks, sounds, custom fonts, a typography system, navigation library, predictive-back peek, per-digit rolling numbers, a keypad, wheel or dial duration picker, a picker sheet, editable or saved presets, choosing an end time instead of a duration, extending a lock, starting from the widget, a separate rules screen, a 1×1 widget, notification actions.

## Open taste calls

Built as recommended until the owner says otherwise.

- **Q2** Hourly's 1 min pause. Unlocking no longer counts against it (the pause starts at unlock), but finding a code may still need longer. Recommended: keep 1 min.
- **Q4** Undo and Lock always dark. Recommended: keep.
- **Q5** The accent pair `#156141` / `#2C7D58`. Recommended: keep.
- **Q6** A shorter maximum for Sealed (SPEC "Presets"). Recommended: 8 h; the slider and + stop there when Sealed is selected, and the Sealed rule reads "No pauses at all. Up to 8 h." Not built until the owner decides, since it narrows the 24 h maximum.

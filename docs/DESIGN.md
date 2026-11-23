# Brick design

This replaces the earlier brief. Behaviour lives in `SPEC.md`; this file defines how Brick looks, moves and reads. Every rule here is meant to be checked against the build. Open taste calls are listed at the end and marked **(Q2)** etc. where they apply.

Source prefixes: **B** = `~/Projects/boing/app/src/main/java/vadiole/boing/ui/common/`, **U** = `~/Projects/unicode/app/src/main/kotlin/vadiole/unicode/ui/common/`, **T** = `~/Projects/tremor/app/src/main/kotlin/vadiole/tremor/view/`. Copy from main checkouts only, never the `<name>-<topic>` worktrees.

## Principles

1. **Green is the one thing to do here.** Each screen has at most one green element, and it is the action the person most likely came for. Cancel, Close, "Lock again" and anything optional are neutral.
2. **No surprises while locked.** Every rule that applies on Lock is printed on Start first, in numbers: that the lock can't end early, how many pauses there are, and how to reach them once the phone has locked again. The pause level is the person's own choice of how strong the lock is, up to no pauses at all. Lock never shows a control that won't work; it says when it will, or that it won't.
3. **One number per screen.** Each screen has a single dominant value (duration, countdown, time left). Everything else is smaller and quieter.
4. **Reuse before inventing.** A need is met by a boing component as-is, then by a boing component with a parameter added. A new component needs a reason written in this file.
5. **Facts, not feelings.** Copy states times and counts. Nothing praises, warns, celebrates or scolds.

## Visual language

### Colour

`B/Palette.kt` copied as-is, with one token added: `accent`. `destructive` is dropped (nothing is destructive), and so are `darkInk`, `ink()` and `plateColor`, which only the uncopied `ActionCell` uses. Night is read once from `configuration.isNightModeActive`; a theme change recreates the view tree. The widget can't read `Palette`, so its colours are duplicated as resources in `values/` and `values-night/`.

| Token | Light | Dark | Used for |
|---|---|---|---|
| `background` | `#E9E7E1` | `#1B1B1D` | Window; label on the default PrimaryButton |
| `card` | `#F6F5F1` | `#262628` | Widget background in the Paper variant of SURFACES S2 (the default is the system neutrals) |
| `track` | `#D3D0C8` | `#343437` | Hold control base, segmented track, quiet PrimaryButton fill |
| `text` | `#1B1B1C` | `#EDEDEB` | Primary text, hero numbers, default PrimaryButton fill, roller ticks and centre line |
| `raised` | `#F6F5F1` | `#545458` | Segmented pill (a `text` pill was the brightest thing on Start, louder than the green button) |
| `secondary` | `#67666C` | `#8D8D91` | Supporting lines, roller labels (boing's values, unchanged) |
| `accent` | `#156141` | `#2C7D58` | See below **(Q5)** |
| `lightInk` | `#F4F4F2` | `#F4F4F2` | Label on `accent`, hold label |
| `ripple` | `#1F000000` | `#29FFFFFF` | TextButton ripple |

Contrast (WCAG): `lightInk` on `accent` 6.8 light, 4.6 dark; `secondary` on `background` 4.6 light, 5.2 dark; `lightInk` on dark `track` 11.3. The hold progress, `accent` on dark `track`, is 2.5:1: acceptable for a fill that grows under the finger, and the label carries the control.

**Always dark:** Undo and Lock use the dark palette whatever the system theme, with light status and navigation bar icons. Setup and Start follow the system. From light Start to Undo, and back on Cancel, the window background animates between light `background` and `#1B1B1D` with the new screen's 260ms fade-in, after the old screen is out, on the same curve, and the bar icons flip 130ms into it. **(Q4)**

**Accent is used only for:**
- the fill of the screen's one primary action: Setup "Continue" / "Try again" / "Turn on" / "Open settings" / "Add tile" / "Done", Start "Lock for …", Paused "Unlock";
- the progress fill of the hold control;
- the launcher icon background, the widget glyph, and the notification `setColor` (`#2C7D58`).

**Accent is never used for** text, numbers, icons inside the app, the duration roller (its centre line included), the segmented control, Undo, Finished, "Lock again", or any gradient or translucent tint.

### Type

System sans, Kit's typefaces: 400, 500 (`fontMedium`: segmented and TextButton labels, the "Pauses" heading and the Undo title), 600 (`fontSemibold`, also the selected segmented label). Every string containing a digit sets `fontFeatureSettings = "tnum"`, except the Start duration (`TEXT_DURATION`). Multi-word text uses boing phrase breaking (`phrased` in `B/Kit.kt`).

Sizes are Kit constants. Keep `TEXT_BODY` 17, `TEXT_CONTROL` 15, `TEXT_SECONDARY` 13; add four:

| Constant | Size / weight | Where |
|---|---|---|
| `TEXT_HERO` | 88sp / 400, line height 1.0, tracking −0.02em | Lock time left, pause time left, Undo digit |
| `TEXT_DURATION` | 88sp / 400, the hero's size and weight, so the number keeps its style when it starts counting on Lock; line height 1.0, tracking −0.02em, proportional figures (`pnum`: the string is centred and replaced on every step, and a tabular "1" left a wider gap before "h" than after it); units ("h", "min") at 0.5× on the digits' baseline | Start duration |
| `TEXT_TITLE` | 28sp / 600, line height 34sp, tracking −0.01em | Setup titles, Finished |
| `TEXT_HEADLINE` | 22sp / 500, line height 28sp, tracking −0.01em | Undo title, lighter than the digit under it so the digit leads (Principle 3) |
| `TEXT_BODY` | 17sp / 400, line height 24sp | Setup paragraphs, supporting lines |
| `TEXT_CONTROL` | 15sp / 400, line height 20sp | Start rules |
| `TEXT_SECONDARY` | 13sp / 400 | Lock footnote, widget caption, Start's fixed rules, roller labels; the "Pauses" heading uses boing's section header style (B/Group.kt): 500, all caps, tracking 0.08em |

Button and segmented labels keep the sizes set inside their components (PrimaryButton 17sp/600, TextButton and segmented 15sp). Line height and tracking for hero and title are set where each view is built; there is no typography system.

- Hero never wraps: one line, font scale capped at 1.3×. Its size is fitted once when Lock opens, to the widest string that visit can show (the starting time left with every digit measured as "8", e.g. `88:88:88`, `8:88:88` or `88:88`), shrinking down to 48sp to fit the content width, and kept until Lock closes, Paused included. So "10:00:00" → "9:59:59" and "1:00:00" → "59:59" never change the size. At 88sp, 10 h and longer already shrinks on a 360dp phone.
- The Start duration never wraps: one line, font scale capped at 1.3×, shrinks to fit the content width down to 20sp. The longest value is "23 h 55 min"; with small units it fits a 360dp phone at about 85sp.

- Segmented labels: font scale capped at 1.3×, measured at 600 so the selected label fits too. When a label doesn't fit its segment with 8dp on each side, every label first shrinks together in 0.5sp steps down to 14sp (scaled), so they shrink to 14sp before wrapping; a label that still doesn't fit keeps 15sp and wraps to two lines at a word break, and the track and pill grow with it; all segments keep one height. Labels never ellipsize. A number stays with its word through a non-breaking space ("3 times"), so it counts as one word. Only a word wider than its segment shrinks every label together in 0.5sp steps, down to 13dp unscaled, each step measured at that size with 1px to spare, so a label never breaks inside a word ("Hourl / y" at 13sp × 1.3 on a 320dp phone). Where a word still doesn't fit at 13dp (about 280dp of content at the largest display size), the label padding drops from 8dp to 4dp and the steps run again; the last resort is 12dp. Tab moves through the segments in their reading order, also in right-to-left layouts. "Any time" wraps from 130% font on a 360dp phone; at 200% on 320dp the labels shrink.
- Roller labels: font scale capped at 1.3×; the roller grows taller with them (DurationRoller).
- Everything else wraps and never clips or ellipsizes.
- Start-aligned text aligns to the view's start edge (`TEXT_ALIGNMENT_VIEW_START`), so in an RTL layout an English paragraph still lines up with the mirrored controls on the right; centred text stays centred.

### Shape

- **Pill:** a true full pill, corner radius exactly 50% of the measured height, so the ends are semicircles (owner confirmed). Drawn with `addSquircle` from `B/Squircle.kt` at radius h / 2, set when the size is known, as `PrimaryButton.onSizeChanged` already does; at that radius the shape must match `addRoundRect(rect, h / 2, h / 2)`, which is checked once in a screenshot. Heights grow with the label at large font sizes (56dp and 40dp are minimums), and the radius follows. Every button, the hold control, the segmented control and its pill, the roller's centre line and focus ring.
- **Brick glyph:** three bricks in running bond: two 9 × 4.5 bricks on top, one centred below, 1.5 mortar between them, each brick's corner radius height / 8 (units of the notification size, 19.5 × 10.5 in all). A single rectangle read as the Do Not Disturb dash in the status bar and as a blank card on the launcher. Launcher icon 50dp wide; widget glyph 24 × 12.9dp; notification glyph 19.5 × 10.5dp, centred in its 24dp canvas, inside the status bar icon's 20dp live area.
- **Widget:** the system radius `android.R.dimen.system_app_widget_background_radius`.
- No cards, no shadows, no elevation, no dividers. Layers separate by tone only.

### Space

4dp grid. Steps used: 4, 8, 16, 24, 40. A hero number is 16dp from its neighbouring lines, measured from the glyphs: from its cap top to the line box above and from its baseline to the line box below. Its own box is trimmed to the caps with negative margins, (line height − cap height) split by the font's metrics, because at line height 1.0 a box-to-box 8dp reads as about 30dp.
- Side margins 24dp; content centred with Kit's `centreContent` (`CONTENT_WIDTH` 600dp).
- Primary button's bottom edge sits 24dp above the navigation bar inset.
- Touch targets at least 48×48dp.

## Components

Seven pieces, copied from boing unless stated. Support files copied as-is: `B/Metrics.kt`, `B/Kit.kt` (plus the two constants above), `B/Squircle.kt`, `B/SpringAnimator.kt`. boing is minSdk 33 and Brick is 31, so the copied API 33 calls are guarded: `PHRASES`, `phrased()` and `setLineBreakConfig` run only on 33+ (plain line breaking below, and `PHRASES` built lazily so `Kit.kt` loads on 31). Not copied: `Lock.kt`, `Group.kt`, `ActionCell.kt`, `TickHaptic.kt`, `HumHaptic.kt`, boing's `HapticThread`, any Nav, anything from iroko.

**Haptics** are one new file, `Haptics.kt`, with two calls on a view, both through `View.performHapticFeedback` so the system touch-feedback setting applies (boing's `TickHaptic` and `HumHaptic` use `USAGE_ACCESSIBILITY`, which ignores it):
- `tick(view)`: `SEGMENT_FREQUENT_TICK` on API 34+, `CLOCK_TICK` on 31–33.
- `mark(view)`: `SEGMENT_TICK` on API 34+, `CONTEXT_CLICK` on 31–33, so a stop feels different from a step there too.

### PrimaryButton

The one button. Source `B/PrimaryButton.kt` with two colour parameters added, a hold mode ported from `U/HoldActionCell.kt`, and the busy/trailing slot reserved only when one of them is set (today it always reserves about 73dp, which wraps "Lock for 23 h 55 min" from about 1.15× font):

`PrimaryButton(context, palette, title, fill = palette.text, ink = palette.background)`

- **Default** (Undo's Cancel): exactly boing's look, `text` fill and `background` label. Catching a mistake is Undo's job, so its one button is the brightest thing there.
- **Quiet** (Lock's Close, Finished's Unlock and Close): `fill = track`, `ink = text`. On the always-dark Lock a `text` fill is a near-white slab, the brightest object on the phone at night; quiet matches the hold pill, so the bottom slot goes grey, green, grey.
- **Accent:** pass `fill = accent`, `ink = lightInk`.
- Height at least 56dp, growing with the label (existing); hold included. Width: the content width.
- Label, press spring (scale 0.97, stiffness 2500, damping 0.55), 180ms title change (the old label fades out over 70ms, then the new one in over 110ms, so two labels never overlap), `Button` accessibility: existing code. A fill change (accent to default) runs with the title change. Setup changes the label as its block starts to fade out. No colour change on press, no haptic on tap.
- `busy`, `trailing` and disabled stay in the file; no screen uses them.
- **Double-tap guard:** a button that appears where another screen's button was (Cancel on Undo, "Lock for …" back on Start) ignores a touch whose down event came before it was attached or within `ViewConfiguration.getDoubleTapTimeout()` of it.

**Hold mode** (Lock only). Ported from `U/HoldActionCell.kt` with these changes: 3000ms instead of 1000ms (SPEC), fill clipped to the pill path, one `mark` haptic on touch down instead of a tick every 100ms (SPEC: haptics mark the start), `LONG_PRESS` on completion kept as unicode has it, and the long-click listener removed so no path skips the wait. Unicode's drain (180ms, `DecelerateInterpolator(1.8f)`) and tap nudge (to 15% over 60ms, back over 180ms) are kept.
- Base `track`, progress `accent` from the start edge (left in LTR, right in RTL). Label `lightInk`. No press scale: the pill keeps its size for the whole hold, so its edges stay on the column; the fill is the feedback.
- Touch down changes the label from "Touch & hold to pause" to "Pausing in 3", then 2, then 1, at each whole second remaining.
- Completion: see Lock > Paused. No fade-out.
- Release, the finger moving more than 16dp outside the pill, focus loss or `ACTION_CANCEL` before completion: the fill drains and the label returns. No haptic, no message. A thumb drifting while it rests on the pill does not cancel.
- TalkBack: the click action (`ACTION_CLICK`) is labelled "Pause for 5 minutes after waiting 3 seconds" (the level's pause length). Double tap starts the same 3000ms fill; `stateDescription` reads "Pausing in 3 seconds", 2, 1. A second double tap cancels and sets it to "Pause cancelled".
- Keyboard (WCAG 2.1.1): holding Enter, Space or D-pad centre runs the same 3000ms hold as a finger, and releasing early drains it. Every PrimaryButton draws a focus ring when focused from a keyboard (2.4.7): a 2dp pill stroke in its label colour, inset 4dp, so it contrasts with any fill.

### TextButton

Low-emphasis action. Source `B/TextButton.kt` as-is, except the ripple mask's 24dp radius cap is removed so it stays a full pill when the button grows: at least 48dp tall, 15sp/500, `text` colour. Used for Paused "Lock again" and Setup "Not now".

### SegmentedControl

Pause level choice. Source `B/SegmentedControl.kt` with the lock glyph and `Lock.kt` dependency removed, and the fixed `corner` replaced by radius = measured track height / 2 (track and pill), since the track grows past 40dp at large font sizes. The pill is `raised` with every label in `text` (two parameters added, `pillColor` and `pillInk`, defaulting to boing's `text` / `background`), so the green button stays the one loud thing. The pill against the track is only 1.4:1 light and 1.65:1 dark, so the label inside the pill is also drawn at 600 (`fontSemibold`), clipped to the pill as it moves, and the labels outside it at 500: the selection never rests on tone alone (WCAG 1.4.11). Unselected labels stay in `text`; `secondary` there would be 3.7:1, under 1.4.3's 4.5:1 for 15sp. Track, 15sp/500 labels, spring (stiffness 600, damping 0.8) and `RadioGroup` accessibility stay boing's. The focus ring keeps boing's 2dp pill but is drawn in `text` at full opacity: boing's alpha 77 was 1.9:1 against the track, under WCAG 1.4.11's 3:1.
- One segment per level, labels from the level list, so removing a level removes a segment and nothing else. Equal widths, height at least 40dp and growing with two-line labels (Type), touch area 48dp.
- The group's accessibility label is "Pauses", so TalkBack reads "Pauses, Hourly, 2 of 4, selected".
- Silent, as boing's: a segmented control is confirmed by its pill.

### DurationRoller

The only duration control: a horizontal ruler under a fixed centre line. The finger moves the ruler exactly; how much one tick is worth depends on how fast the finger moves, so a fast swipe sets it roughly and a slow drag adjusts by 5 min from there, in one gesture with no mode. A slow drag is always exact: it moves 5 min per tick and never flings. New, because nothing in the owner's code holds a bounded value on a horizontal tick strip; assembled from:
- `T/ScrollWheelView.kt`: the horizontal tick drawing with its quadratic edge fade (alpha × (1 − t²)), and the drag claim (horizontal travel past touch slop and greater than vertical, then `requestDisallowInterceptTouchEvent(true)`), so it works inside Start's scroll view. Its fling is not copied: it derives velocity from frame `dt` and loses 4% per frame, so it behaves differently at 60 and 120 Hz.
- `T/DrumRollerView.kt`: the bounded per-step clamp in `advanceSteps`, with its haptic replaced by the rules under Haptics below.
- `B/Slider.kt`: the accessibility block (`SeekBar` class name, `RangeInfo`, scroll and set-progress actions, `stateDescription`), `logicalX` for RTL, `systemGestureExclusionRects`, the grab offset taken on the first move, and the debug overlay drawn when "Show layout bounds" is on.
- `B/SpringAnimator.kt`: snap, fling, tap jump and spring back (start velocity, `min` / `max`).
- `~/Projects/unicode/app/src/main/kotlin/vadiole/unicode/ui/table/FastScrollView.kt`: the re-anchor when precision changes (`anchorY` / `anchorProgress`, here an x anchor and a value). Its haptic timing (17 / 30 ms) and `LONG_PRESS` on a level change are not copied.

**Geometry**
- The view spans the full window width, edge to edge (0 to 360dp on a 360dp phone), so a thumb landing in the side margin still lands on the roller and never triggers Back. Ticks and labels are drawn only inside the content column: the 24dp side margins, capped at `CONTENT_WIDTH` and centred.
- Top to bottom: 12dp, the label line, 8dp, the tick row (20dp, the labelled tick's height), 16dp. About 72dp at default font; larger labels make it taller. Labels sit above the ticks so a thumb coming from below never covers them.
- Ticks 16dp apart, round caps, in `text`, centred on the tick row, in two weights only:
  - minor 1dp × 8dp at 22% alpha;
  - labelled, and stop (15 min, 30 min, 1 h, 2 h, 4 h, 8 h, 24 h) whether or not it carries a label, 1.5dp × 20dp at 70%. A stop is told apart by its label and its haptic. A tick whose label was thinned out draws as minor, so every tall tick off a stop is named.
- Labels `TEXT_SECONDARY` tnum in `secondary`, centred on their tick. A tick carries a label only when its value is on the label grid of the tier that produced its step (table below), so a label always names the value that tick lands on. A label whose tick is within 20dp of the centre line draws at 40%, rising to full at 32dp, so the next label never reads as the current value; the duration above already names it.
- Centre line: a fixed 3dp × 32dp pill in `text` at 100%, centred on the tick row, drawn over the ticks; it stops 2dp short of the labels. Twice a stop tick's width and brighter, so it never reads as one of them (taller would run into the labels).
- Ticks and labels fade over the outer 12% of the content column on each side (alpha × (1 − t²)), so on a 312dp column every label within 9 ticks of the centre (the "1 h" label seen from 15 min) keeps at least half its alpha. Nothing is drawn past 5 min or 24 h; the ruler ends there.

**Value and steps**
- The value is whole minutes from 5 to 1440, always a multiple of 5. It is the tick nearest the centre line: it changes, with its haptic, when the ruler passes halfway between two ticks, so lifting the finger without a fling never changes the number.
- Each drawn tick is the value after n steps from the current one at the current tier and range gates, so the ruler always shows where a drag at this speed lands.
- Speed is the horizontal component of `VelocityTracker.computeCurrentVelocity(1000, scaledMaximumFlingVelocity)` in dp/s, read on every move. The tracker starts empty at the move that claims the drag, so the touch slop crossed before the claim never reads as speed. It already averages about the last 100ms, so tier changes use speed bands only, with no timers.

| Tier | One tick | Up from the tier below when above | Down to the tier below when under | Labels every |
|---|---|---|---|---|
| Fine | 5 min | | | 15 min: "15", "30", "45", "1 h", "1 h 15", "1 h 30", … (from 1 h a quarter names its hour, so "45" never sits next to "24 h") |
| Coarse | 15 min | 600 dp/s | 300 dp/s | 1 h: "1 h", "2 h" |
| Fast | 1 h | 2800 dp/s | 1800 dp/s | 4 h: "4 h", "8 h", … "24 h" |

- Every drag starts in Fine. The tier returns to Fine on `ACTION_DOWN` and whenever 80ms or more pass between two move events (by `eventTime`), because many devices send no moves while the finger rests, and the first step after a pause must be 5 min.
- The first three steps after the drag starts, or after a return to Fine by a rest, are always Fine, whatever the speed. A brisk nudge of up to three ticks (2 h → 1 h 45 min) is therefore always exact. 1 h steps come almost only from a fling: at 1000 dp/s a drag stays in 15 min steps.
- Reversing during a drag returns to Fine with the same three Fine steps, so correcting an overshoot always moves 5 min at a time.
- One tier at a time. A tier change takes effect at the next step: the ruler re-anchors on the current value, ticks keep their places (spacing never changes), and labels crossfade over 120ms.
- The first step in a coarser tier goes to the next multiple of its grid in the drag direction (1 h 35 min → 1 h 45 min in Coarse, → 2 h in Fast); later steps add a whole grid step. Slowing down continues in 5 min steps from the round value: set roughly, then adjust.
- Range gates: a Coarse step must land at 30 min or more, a Fast step at 2 h or more; otherwise the step uses the highest tier whose result is in range, and its tick is labelled by that tier's grid. Short durations always move by 5 min, and a fast drag down from 8 h falls to 15 min steps below 2 h and 5 min steps below 30 min.
- Reach: a slow drag across half a 360dp screen is about 55 min; a swipe plus a fling reaches 24 h.
- Labels sit at least the widest label + 16dp apart, and never closer than 48dp; where they don't fit, every other label is dropped, never a stop's. Whether a label is dropped depends only on its value and its tier: its own width and its two grid neighbours' widths. So a label never appears or disappears as the ruler scrolls; at default font Fine keeps "15", "30", "45" and drops "1 h 15", "1 h 45" and on.

**Release**
- A fling needs all of: the tier at release is Coarse or Fast, the last step was made in Coarse or Fast, and the release speed is 600 dp/s or more in the direction of the last step. Otherwise, including a release against the last step, the ruler springs to the current value's tick and the value doesn't change. A Fine release never flings.
- Coarse fling: projected travel is v × 0.06 s, capped at one view width, walked in steps as a Coarse drag would take them (range gates included) and clamped to 5 min and 24 h. If the target is within one Coarse step of a stop, either side, it lands on the stop; otherwise a target above 1 h lands on the nearest whole hour beyond the current value, so a fling never ends on a value like 3 h 30.
- Reach: a fling, Coarse or Fast, lands at most two stops beyond the value where the finger went down (1 h reaches 4 h at most, 8 h reaches 24 h, 24 h flicked down reaches 4 h); when the drag itself already passed that limit, the release lands on the first stop at or ahead of the value in the flick direction (5 h flicked up lands on 8 h), never on one behind it, so a hard flick never ends on an odd value or springs against the finger. 24 h is therefore a second deliberate flick from 4 h or 8 h, never an ordinary flick from 1 h, which is how "15 h instead of 15 min" mistakes and a 24 h None by accident happen. A drag itself is never limited.
- Fast fling: the same projection walked in Fast steps gives a target; the fling lands on the stop nearest that target among the stops 2 h, 4 h, 8 h and 24 h that lie beyond the current value in the fling direction. If there is none (flinging down at 2 h or below), it lands as a Coarse fling would; flinging up at 24 h snaps. A fast fling gets roughly there; a slow drag adjusts.
- The ruler springs to the landing tick from the release velocity; each tick passing the centre line changes the value, with the haptics below.
- Spring for snap, fling, tap jump and spring back: `B/SpringAnimator.kt`, stiffness 600, damping ratio 1, so it never overshoots a value.
- A finger landing during any spring stops it where it is, without a haptic; the value is the nearest tick, and the next release snaps or flings as above. A tap that reaches no tick, a vertical scroll or a cancel after such a landing snaps to the nearest tick.
- When the ruler comes to rest, after a snap, fling, tap jump or spring back, it returns to the Fine grid with the 120ms label crossfade, so at rest it always shows what the next touch does.

**Tap.** A tap (up before touch slop is passed) within 24dp horizontally of a labelled or stop tick drawn at 50% alpha or more, anywhere in the roller's height, springs to it: a 48dp-wide target. The value runs through the ticks on the way without haptics, and one `mark` plays on landing. A tap anywhere else does nothing. There is no separate quick-choice row: the remembered duration means most locks need no change at all.

**Ends.** Dragging past 5 min or 24 h moves the ruler by d × (1 − 1 / (x × 0.15 / d + 1)), x the overshoot, d the view width, and it springs back on release. Moving back from an overshoot moves the ruler 1:1 from where it is drawn, so the value changes as soon as the ruler is back on its last tick, not after the finger retraces the whole overshoot. No haptic for hitting an end beyond the step that reached it.

**Haptics.** One haptic per step at most, by the tier that made the step, so feedback never turns into a buzz:
- Fine: `tick` on every step.
- Coarse: `tick` only on a step that lands on a whole hour.
- Fast: nothing, except on stops.
- A step that lands on a stop plays `mark` instead, in every tier; `tick` and `mark` never both play for one step.
- A fling uses the tier it was released in. At most one per frame, none before the drag is claimed, none for tier changes, keyboard or TalkBack input.

**Gestures and RTL**
- Once the drag is claimed the roller keeps it until up or cancel, whatever the angle, since a one-handed thumb moves in an arc. Before the claim, vertical drags pass through to Start's scroll view. `ACTION_CANCEL` snaps to the nearest tick. A second pointer is ignored; when the first finger lifts while a second stays down, that is the release. Long press does nothing.
- The whole view, full window width and full height, is excluded from the back gesture, under the system's 200dp per edge.
- Values increase toward the end edge (right in LTR, left in RTL), as on a ruler: dragging toward the start edge raises the value. RTL mirrors everything through `logicalX`; labels and the value keep the left-to-right isolate from Copy rules.

**Accessibility**
- `SeekBar` class, label "Duration", `RangeInfo` 5 to 1440, `stateDescription` the spoken duration and end time: "1 hour 35 minutes, until 21:40". The duration and end time text above are not focusable, since the roller speaks both.
- Scroll forward and backward (TalkBack swipes, volume keys) move one step that grows with the value: forward +5 min below 1 h, +15 min from 1 h to below 4 h, +1 h from 4 h; backward −5 min up to 1 h, −15 min up to 4 h, −1 h above; results land on that step's grid. Set progress rounds to the nearest 5 min.
- One custom action per stop, in order: "Set to 15 minutes", "Set to 30 minutes", "Set to 1 hour", 2, 4, 8 and "Set to 24 hours". Any stop is one action away.
- Keyboard: the arrow toward the end edge raises by one such step and the other lowers, Page Up and Page Down ±1 h, Home 5 min, End 24 h. Focus ring: the segmented control's ring (2dp stroke, `text` at full opacity) as a 48dp-tall pill around the tick row, inset 8dp from the content column's sides.
- Changes from keys or TalkBack move the ruler with the snap spring and play no haptic.

**Large fonts:** labels capped at 1.3×, the roller grows taller, and labels thin out as above. **Reduced motion** (`animatorsEnabled` false): the ruler still follows the finger; snap, fling, tap jump and spring back are instant (a fling jumps to its target with one `tick`, or `mark` on a stop), and the label crossfade is instant.

The speed bands, the 80ms rest, the three Fine steps, the 600 dp/s fling minimum, the 0.06 s projection and the 0.15 rubber band are first values, kept as named constants in `Tuning.kt` and tuned on a device. For that, the debug overlay also draws the last 2 s of speed as a trace, coloured by tier, with the band thresholds as lines.

### SwapText

Text that changes state. Source `B/SwapText.kt` as-is (exit 140ms, enter 260ms after 40ms, 4dp blur, 3% shrink, `reserve`). Used for the Start allowance (level changes only), the Undo digit, and the Lock and Setup state swaps. Text that only ticks (countdowns) is a plain `TextView`.

### Widget

New, built with `RemoteViews`; defined in full in [SURFACES.md](SURFACES.md) (sizes from 1×1 up, three layouts by reported size, tokens, states and updates). The Widget screen section below summarises it.

### Launcher icon

Adaptive icon. Background `#156141`. Foreground: the brick glyph in solid `#F4F4F2`, 50dp wide, centred in the 108dp canvas. Monochrome layer: the same glyph. No other marks.

## Screens

Times below ("21:40") come from the end-time formatter in Copy rules. Durations follow Copy rules.

Screen changes have no navigation stack: each screen replaces the window content with the old content fading out over 140ms on `(0.4, 0, 1, 1)` and the new content fading in over the next 260ms on `(0.32, 0.72, 0, 1)`, so two big numbers never overlap. The pinned button is one surface across the change: it stays in place while the old content leaves, then its label (and fill, Start to Undo and back) changes with the 180ms title change, so it never blinks out. Back on Setup or Start leaves the app; Back on Undo cancels.

### Setup

**Job:** get the phone ready, honestly, in the order that avoids a dead end. Shown on first run and whenever a step is missing and no lock is active. One screen, one step at a time: the blocking steps 1–4 for every requirement a lock can't run without, then the optional steps 5–7 that make it harder to slip out of, each shown once. Each step is skipped when already done (`Readiness`, read live). Layout for every step: `TEXT_TITLE` 40dp below the status bar, 24dp, `TEXT_BODY` paragraphs in `text` 16dp apart, left-aligned; PrimaryButton accent pinned at the bottom; on an optional step a TextButton "Not now" sits centred 16dp above it, in a slot every step reserves, so the button never moves between steps; content scrolls if it doesn't fit.

**Changing steps.** A step change crossfades the title and paragraphs as one block (exit 140ms, enter 260ms after 40ms, the SwapText curves); a title that stays the same stays on screen and only the paragraphs crossfade. The button label's 180ms crossfade starts once the old block is out, so the new label never sits under the old step, and "Not now" fades with the block; taps are ignored until the new step is in. Every return to Brick re-reads the requirements before the first frame it draws: `onResume` after a system Settings screen or dialog, the permission result, the tile request's callback, and window focus coming back (the shade on 31–32, where the tile is added by hand). A met requirement moves on to the next step with that crossfade, so the old step is never left on screen and nothing jumps.

1. **Screen lock** (only if none is set): title "Set a screen lock first", body "Brick uses your phone's own lock screen. Without a PIN, pattern or password it can't keep the phone locked. Swipe doesn't count.", button "Open settings" (security settings).
2. **Device admin:** title "Brick locks this phone for a time you choose", body:
   - "Once locked, the phone locks again every time it's unlocked, until the time is up. Before each lock you choose how often it can be paused, if at all."
   - "Next, Android asks you to activate Brick as a device admin app. Brick uses it only to lock the screen. It has no internet access. You can turn it off in Settings when no lock is running. You can also turn it off during a pause, which ends the lock, and uninstalling Brick removes it."

   Button "Continue" opens the system prompt. **Declined:** the first paragraph becomes "Without device admin access, Brick can't lock the screen."; the second starts "When you try again, Android asks you…" instead of "Next, …" and keeps the rest, so the reassurance (only the screen lock, no internet, can be turned off) is still there for the person who hesitated; button "Try again".
3. **Notifications** (required, see SPEC "Observed on the emulator"; skipped when permission is granted, the channel is enabled and the notification shows on the lock screen: the channel is not Secret, not Minimized, not Low while silent notifications are hidden there, and the global lock-screen notifications setting is on): title "Keep the timer on the lock screen", body "Brick's notification is the way back to the timer and the pause while the phone is locked. Brick sends no other notifications, except to say a lock ended early." (SURFACES S4; without the notice the sentence ends at "no other notifications."), button "Continue" (system dialog). **Declined or channel blocked:** body becomes "Without notifications there's no way back to the pause after the phone locks again, so Brick can't lock yet."; the button stays "Continue" (the system dialog again) while Android can still ask, and becomes "Open settings" (the app's notification settings) once it can't. **Hidden on the lock screen:** body "Notifications are hidden on your lock screen. Show them in Settings so you can reach the pause.", button "Open settings"; when Brick's own channel is what hides it (Silent, Minimized or Secret), body "Brick’s timer notification is set to Silent or hidden from the lock screen, so the pause can’t be reached. Set it back to Default in Settings.", and the button opens the channel's settings. Start is not reachable until this step passes.
4. **Background use** (only when battery settings restrict Brick, `ActivityManager.isBackgroundRestricted`): title "Let Brick run in the background", body "Battery settings restrict Brick, so Android would stop the lock partway. Allow background use to start a lock.", button "Open settings" (App info).

Optional steps, in this order, each with the PrimaryButton and "Not now". A lock runs without them. Each is shown once: "Not now", a decline in a system dialog (tile, battery) or the requirement being met records it, and it doesn't come back, even after a force stop. Returning from Settings without granting leaves the step on screen for the person to grant or skip.

5. **Display over other apps** (`Settings.canDrawOverlays`): title "Show the timer when the phone locks again", body "Then the timer and the pause come up first each time the phone locks, not only in the notification." / "In Settings this is “Display over other apps”: find Brick in the list and turn it on. Brick never draws over your apps.", button "Open settings" (`ACTION_MANAGE_OVERLAY_PERMISSION`, which opens the list on 31+). Brick watches the grant while Settings is open and comes back by itself once it lands, so the list never takes two Backs.
6. **Quick Settings tile** (added, as `LockTile` reports): title "Add Brick to Quick Settings", body "It’s another way to the timer from the lock screen: swipe down and tap Brick.", button "Add tile" (`requestAddTileService`, 33+). The body adds "If Android adds it at the end, drag it to the first page so it’s one swipe away." (37 appends it alone on the last page), after, on 36+, where the add dialog preselects the small icon-only tile, "Pick the wide tile to see when the lock ends." On 31–32, where no app can ask, the body adds "Edit Quick Settings and drag Brick in." and the button is "Done"; adding the tile from the shade moves on by itself.
7. **Battery** (`isIgnoringBatteryOptimizations`): title "Keep Brick running", body "Some phones stop apps to save battery, which can leave the phone unlocked partway through a lock." / "Next, Android asks whether Brick can always run in the background.", plus on Samsung "On Samsung phones, also add Brick to Never sleeping apps in battery settings." and on Xiaomi "On Xiaomi phones, also turn on Autostart for Brick and lock it in Recents."; button "Continue" (the system `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` dialog, the battery optimisation list where it can't open). **After an interruption:** when the after-lock line says Android stopped Brick and this step was skipped, it comes back once, with the first paragraph "Android stopped Brick during the last lock, so the phone wasn’t locked for part of it."

No alarms step: `USE_EXACT_ALARM` is granted at install on 33+, and `SCHEDULE_EXACT_ALARM` is granted by default on 31–32.

**Admin turned off later:** step 2 with title "Brick can't lock the screen", body "Its permission to lock the screen was turned off. Turn it on to start a lock.", button "Turn on".

**System strings:** Device Admin `android:description`: "Used only to lock the screen during a lock you start." (Deviations); the prompt's explanation extra: "Brick uses this only to lock the screen during a lock you start." `onDisableRequested`: during a lock "This ends the lock now, before 21:40."; otherwise `null`.

### Start

**Job:** choose how long and how strict, read the rules, lock. Opening the app and pressing the button is a complete flow.

**Default:** the last duration and pause level; on first run 15 min and Any time. Rotating, a theme or font change and process death keep the duration and level on screen, even if they were never locked.

**Choosing the duration** is one gesture on one control: drag the DurationRoller, fast to go far, slow to adjust by 5 min, or tap a labelled stop. The duration, its end time and the roller's centre line are stacked on one vertical axis, so the value, when it ends and the thing under the finger are one glance. There is no separate picker, sheet, mode or quick-choice row. There is no typed entry, which is where "15 h instead of 15 min" comes from (Lock Me Out review); 24 h needs a deliberate fast swipe and fling, and the end time and Undo show it before anything locks.

Layout, top to bottom, in two groups: everything to read (the choice of strictness, what it allows and the fixed rules) is anchored 40dp below the status bar, and the duration, roller and button are anchored at the bottom, in thumb reach. The spare height sits between the two groups, above the duration, so a large number has air above it and empty space never sits between two blocks of text (Google Clock and Apple Clock timers keep text together the same way; a bottom-aligned column left the top 40% of the screen empty and looked unanchored):
1. `TEXT_SECONDARY` `secondary` "Pauses" in the section header style (Type), start-aligned.
2. 8dp: SegmentedControl: Any time, Hourly, 3 times, None.
3. 16dp: the allowance, a `TEXT_CONTROL` 15sp paragraph (line height 20sp) in `secondary`, start-aligned, right under the choice that sets it (SwapText on a level change; replaced instantly when the duration changes its numbers). It keeps the height of the tallest level's paragraph at the current duration and width, so changing the level moves nothing: the allowance sentence below, then for Hourly from `h` = 4 "Unused pauses don't carry over.", and for Hourly at `h` ≤ 3 "Locks over 3 h get one each hour." **(Q2)**

   **Allowance sentence.** One sentence per level, count first, used word for word on Start, Undo and the Lock footnote (which leads with what is left when pauses are counted), so the number is the first thing read. `h` is the number of hour windows (SPEC "Pause levels"); counts use plurals.
   - Any time: "5 min pauses, no limit."
   - Hourly: from `h` = 4, "%d pauses of 1 min, one each hour."; at `h` ≤ 3, "3 pauses of 1 min."
   - 3 times: "3 pauses of 1 min."
   - None: "No pauses."
4. 16dp: the fixed rules, the same at every level, `TEXT_SECONDARY` in `secondary`, start-aligned, 8dp apart:
   - "The lock can't be ended early. Calls and emergency calls still work."
   - "Pause from the timer notification: touch & hold 3 s, then unlock with your PIN, pattern or password. Fingerprint and face unlock may not work." Hidden for None, keeping its place; it is last, so hiding it leaves no hole inside the text.
5. At least 40dp (the flexible space): `TEXT_DURATION` (Type), centred on the roller's centre line, e.g. "1 h 35 min" with small units: the one number on the screen. Replaced instantly on every step.
6. 4dp: `TEXT_BODY` `secondary` end time, centred: "Until 21:40" ("Until tomorrow, 07:40" after midnight), replaced on every step.
7. 16dp: DurationRoller, full width.
8. 24dp: PrimaryButton accent "Lock for 1 h 35 min"; with None "Lock for 1 h 35 min, no pauses", the words of the Undo title, so the strictest choice is named on the button that starts it. Label replaced instantly on every step and level change. Goes to Undo. It is the only green element; the roller and segmented control are neutral.

The end time recomputes every minute while Start is visible. TalkBack: Start's pane title is the app name, so arriving on it is announced; after Cancel on Undo, accessibility focus moves to "Lock for …", since the button it was on is gone. When the two groups don't fit (large fonts), the content above the button scrolls with the 40dp minimum between them; the button stays pinned, and the scroll opens at the bottom so the duration and roller are in view. The scroll fades over 40dp at an edge with more content beyond it, so the pause choice above reads as there to scroll to and text never ends in a hard cut under the status bar.

**After a lock that ended early or that Android interrupted:** the after-lock line (Lock > Finished) sits first in the reading group, `TEXT_SECONDARY` `secondary`, start-aligned, 24dp above "Pauses". After an early end it opens with "Your last lock ended early at 10:00." and the cause (SURFACES › Ended early), so the reason stays in the app once the notice and the widget clear. Shown while the end or the interruption happened today and until the next lock starts.

**Edge states:** a missing screen lock or notification permission after Setup (including after a lock ended because one was removed) shows that Setup step instead of Start.

### Undo

**Job:** catch a mistaken start, which is only possible if the choice is visible. Always dark.

Layout: the group is centred in the space above the button, as on Lock.
1. `TEXT_HEADLINE` "Locking for 8 h"; with None, "Locking for 8 h, no pauses", so a remembered None never locks unnoticed.
2. 16dp from the caps (Space): `TEXT_HERO` digit, 5 → 1, one per second, swapped with SwapText (the one countdown that animates). The window is 5 s, and 10 s with None or for a lock of 8 h or more, where a mistake costs the most (review evidence: "15 hr instead of 15 min", a "mistakenly" started 21-day detox); longer when the system "Time to take action" setting asks for more (`getRecommendedTimeoutMillis` with controls; WCAG 2.2.1); the digit and the announcement count from that. The window starts when the screen starts fading in (after the old screen is out), so the first digit is seen for its full second.
3. 16dp below the baseline: `TEXT_BODY` `secondary`, wrapping: "Until tomorrow, 05:40." then the allowance sentence (Start); with None only the end time, since the title already says "no pauses".
4. Bottom: PrimaryButton default "Cancel" (double-tap guard).

TalkBack: on entry, accessibility focus moves to Cancel and the screen announces once "Locking for 8 hours in 5 seconds."; with None, "Locking for 8 hours with no pauses, in 5 seconds." The digit is not announced.

At zero the lock is saved and Lock replaces Undo with no window animation (both are `#1B1B1D`, so only the content changes); the phone locks 300ms after Lock's first frame. No haptic, since no touch caused it. Cancel, Back or leaving Undo (SPEC) returns to Start with the same choices, and stops the countdown at the tap, so a Cancel in the last moment never starts the lock while Undo fades out. Nothing on Undo is green.

### Lock

**Job:** show how long is left and the way out. Always dark, over the keyguard.

Layout: the bottom block is, top to bottom, the footnote slot (reserved at the height of the longest footnote this lock can show, at least two `TEXT_SECONDARY` lines and at least the 48dp of "Lock again", which shares it; both sit at the bottom of the slot, so a one-line footnote is the control's caption, not a line floating above it), 16dp, the control slot (the control's height, at least 56dp); the control's bottom edge sits 24dp above the navigation bar inset. The block keeps its height in every state, so the hero group, centred in the space above it, never moves. Within the group the hero never moves either: outside Finished, the line above the hero ("Paused", 16dp above its caps) keeps its place while hidden, and an equal hidden line sits 16dp under the end time, so the hero and end time are centred as if neither existed, and "Paused" appears above a hero that stays put.

**Active, pause available**
1. `TEXT_HERO` time left: "42:10" under an hour (M:SS), "1:42:10" from one hour (H:MM:SS). Plain TextView updated each second, not a live region; its content description is "42 minutes left, until 21:40", updated each minute and rounded down (at least 1 minute), so it never promises more time than is left.
2. 16dp below the baseline: `TEXT_BODY` `secondary` "Until 21:40"
3. Footnote, `secondary`, wrapping: the allowance sentence (Start); for Hourly from `h` = 4, what is left now instead, since the total stops being true once a pause is used: "1 pause of 1 min left this hour. One each hour."; for 3 times, and Hourly at `h` ≤ 3, the count comes first instead: "2 of 3 pauses left. 1 min each."
4. Control slot: PrimaryButton hold, "Touch & hold to pause".

**Active, pause not available:** the footnote is empty and the control slot holds one centred `TEXT_BODY` line in `secondary`, so it never reads as a button label: Hourly from `h` = 4, "Next pause at 21:00" (the time rounded up to the whole minute, so it never names a minute that has already come while the control is still away), or "No pauses left" when the next hour starts at or after the end; 3 times, and Hourly at `h` ≤ 3, used up "All 3 pauses used" (plurals); None "No pauses. Calls still work." When an hour window's pause becomes available the line swaps (SwapText) back to the control and footnote.

**Paused.** Same screen, no screen change. At completion the full green hold pill becomes the accent "Unlock" pill in the same frame as the `LONG_PRESS` haptic (title crossfade, the fill already matches; the reservation is written right after that frame), the hero group swaps as one block (its text changes only while it is hidden), and 400ms later `requestDismissKeyguard` is called, so "Paused 5:00" is seen before the bouncer. Paused ignores touches until the finger that held lifts.
1. `TEXT_BODY` `secondary` "Paused"
2. 16dp above the caps: `TEXT_HERO` pause left, M:SS, e.g. "0:41"
3. 16dp below the baseline: `TEXT_BODY` `secondary`: "Locks again at 20:46", or "Lock ends at 21:40" when the pause reaches the end.
4. **Waiting for unlock** (keyguard still locked, up to 60 s after completion; SPEC): line 1 reads "Pause ready", since nothing is paused yet, the hero shows the full pause length, not counting, and line 3 reads "Starts when you unlock". TalkBack reads the hero as "Pause of 30 seconds, starts when you unlock". Control slot: PrimaryButton accent "Unlock" (calls `requestDismissKeyguard` again). If nobody unlocks within 60 s, the pause is returned and the screen swaps back to Active.
5. **Unlocked:** when the PIN starts the pause, Lock closes itself as soon as the pause begins, without first showing this state (Android's own close-to-home motion follows, which an app can't replace on 33), so the pause goes to the phone and not to a Close tap; the notification counts the pause down. Opening Lock from the notification during the pause shows this state: the hero counts down. TextButton "Lock again" (ends the pause and locks now) sits in the footnote slot, right above the control slot, so both actions are in thumb reach; it never sits in the control slot itself, and the slot keeps its height in every state. Control slot: PrimaryButton quiet "Close", which finishes the activity, so a repeated tap on "Unlock" lands on something harmless.
6. When the pause ends with Paused on screen, it swaps (SwapText) to the matching Active state. When the lock ends during a pause, it goes to Finished.
7. TalkBack: each change between Active, Paused and Finished that happens while Lock is open sets the content's pane title to the new headline (the hero's description, or the Finished title), so it is announced without a touch.

**Finished:**
1. `TEXT_TITLE` "Lock ended at 21:40", or "Lock ended early at 21:40" when the lock ended before its end time
2. 12dp: `TEXT_BODY` `secondary` "The phone won't lock again until you start a new lock."
   - 16dp: the after-lock line, `TEXT_SECONDARY` `secondary`, centred: after an early end, first the cause as the notice words it ("The screen lock was removed."; left out when a force-stop sentence below already says it), then from the engine's interruption records one sentence per interruption: "Android stopped Brick at 14:32 for 3 min, so the phone wasn’t locked then." (the gap rounded to the nearest minute), or "Brick was force stopped at 14:32, which ended the lock." Hidden when there is none.
3. Bottom: PrimaryButton quiet "Unlock". Calls `requestDismissKeyguard` and finishes the activity when its callback reports success or cancel. When the keyguard is already unlocked (the lock ended during an unlocked pause), the button is "Close" and finishes the activity.

The group is centred in the space above the button, as on Lock. Opening Brick during a pause shows Paused. Start is never reachable during a lock.

### Notification

**Job:** the way back to Lock after any relock (SPEC "Observed on the emulator"), a Live Update on 36.1+, and a silent notice when a lock ends early. Defined in full in [SURFACES.md](SURFACES.md) Notification; this section keeps the channel and the rules other sections refer to.

Channel "Lock timer", description "Keep this on Default. Silent hides the timer from the lock screen and ends the lock." (the channel page invites Silent, which ends the lock), channel id `lock`, `IMPORTANCE_DEFAULT` with no sound or vibration (a Low channel is hidden on the lock screen wherever silent notifications are hidden, the AOSP default; the earlier Low channel `session` is deleted), each notification `VISIBILITY_PUBLIC` (a channel's lock-screen visibility is the user's alone: Android ignores the app's value); small icon the brick glyph as an alpha-only 24dp vector; `setColor(#2C7D58)`; standard template with `BigTextStyle`; a countdown chronometer in the header (`setUsesChronometer(true)`, `setChronometerCountDown(true)`, `setWhen` the end shown), never typed seconds. A tap opens Lock. Reposted when dismissed (SPEC), without the Live Update for the rest of that lock. There is no Pause action: a pause always goes through the hold.

| State | Title | Collapsed text | Expanded text |
|---|---|---|---|
| Locked, pause available | "Locked until 21:40" | "Tap, then hold 3 s to pause" | "Tap, then touch & hold 3 s to pause. " + the allowance sentence, or, when pauses are counted, Lock's footnote sentence "2 of 3 pauses left. 1 min each." |
| Locked, next pause later | "Locked until 21:40" | "Next pause at 21:00" | "Next pause at 21:00. " + allowance, or the count sentence as above |
| Locked, none left | "Locked until 21:40" | the Lock line: "No pauses left", "All 3 pauses used" or "No pauses. Calls still work." | same |
| Waiting for unlock | "Locked until 21:40" | "Unlock to start the 5 min pause" | same |
| Paused | "Locks again at 20:46" | "Lock ends at 21:40" | "Lock ends at 21:40. Tap to lock again sooner." |
| Paused to the end | "Paused until 21:40" | "Then the lock ends." | same |
| Ended early | "Lock ended early at 14:32" | the cause line (SURFACES) | same; not ongoing, no chronometer, clears itself an hour past the planned end, a tap opens Brick |

A normal end posts nothing. The header chronometer counts to the lock end, or to the pause end while paused.

### Widget

**Job:** before a lock, when a lock started now would end; during a pause, how long until it locks again; after a lock, whether it ended as promised. Nothing starts from the widget. Defined in full in [SURFACES.md](SURFACES.md) Widget.

- Sizes from 1×1 (`minResizeWidth`/`minResizeHeight` 40dp, target 2×1), three layouts by reported size (Compact, Row, Tall), the hero fitted per size and never autosized.
- Colours: the system neutrals (`system_neutral1_50`/`900`, `system_neutral2_700`/`200`), the same in every state; the only colour is the `accent` glyph, shown idle (Tall) and before Setup.
- Idle: "1 h 35 min lock ends at" over a `TextClock` running ahead by the remembered duration, with the allowance sentence as the line. Locked: "Locked until" over the static end, "1:42:10 left" as the line. Paused: "Locks again in" over a `Chronometer` countdown. Ended and Ended early stay until an hour past the planned end or until Brick opens.
- Every number is a `TextClock` or `Chronometer`, so the launcher ticks it and Brick never wakes to redraw.

## Motion and haptics

| What | Values |
|---|---|
| Button press | scale 0.97, spring stiffness 2500, damping 0.55 |
| Button title change | 180ms: old label out over 70ms, new label in over 110ms, linear |
| Segmented pill | spring stiffness 600, damping 0.8 |
| Roller under the finger | follows 1:1, no animation; ends rubber-band d × (1 − 1 / (x × 0.15 / d + 1)) |
| Roller snap, fling, tap jump, spring back | spring stiffness 600, damping ratio 1; fling only from Coarse or Fast at 600 dp/s or more, travel v × 0.06 s capped at one view width, Fast flings land on a stop |
| Roller tier change | labels crossfade 120ms linear; tiers follow speed bands, no timers |
| Text state swap | exit 140ms `(0.4,0,1,1)`, enter 260ms `(0.32,0.72,0,1)` after 40ms |
| Screen change | old content out over 140ms `(0.4,0,1,1)`, then new content in over 260ms `(0.32,0.72,0,1)`; the window colour blends with the new content, after the old is out; the pinned button stays and changes its label and fill once the old content is out |
| Launch | the splash glyph fades out over 100ms linear, then the splash over 200ms `(0.4,0,1,1)` after 60ms in one piece, replacing the system's top-down reveal that showed the button last, so the glyph never sits over Start |
| Hold fill | 3000ms linear in; drain and nudge as unicode (`DecelerateInterpolator(1.8f)`) |
| Hold complete to bouncer | 400ms; time, not animation, so not scaled |
| Countdown | no animation; text replaced each second (except the Undo digit) |

- All tweens and springs respect the animator duration scale; at scale 0 (`animatorsEnabled` false) every change is instant. The hold still takes 3000ms: it is time, not animation. The roller still follows the finger.
- Nothing loops, pulses or bounces on colour or alpha.

| Haptic | When |
|---|---|
| `tick` (`SEGMENT_FREQUENT_TICK` 34+, `CLOCK_TICK` 31–33) | each Fine roller step; a Coarse step landing on a whole hour (DurationRoller Haptics) |
| `mark` (`SEGMENT_TICK` 34+, `CONTEXT_CLICK` 31–33) | a roller step that lands on a stop, in any tier, instead of `tick`; a roller tap jump landing; hold touch down |
| `LONG_PRESS` | hold completes |

At most one haptic per frame. Nothing else vibrates: no haptic on button taps, segmented changes, roller tier changes, Fast steps off a stop, or ends, keyboard or TalkBack changes, cancel, release, the lock at the end of Undo, or finish. A roller haptic marks the value changing, not the touch.

## Copy rules

- Sentence case. No exclamation marks, no em dashes, no ellipses. Every full sentence ends with a period; buttons, titles, and single-fact lines ("Until 21:40", "No pauses left") don't.
- Say "lock" to the person, never "session". "Pause" is the allowance; "Unlock" as a button label appears only on buttons that dismiss the keyguard.
- Durations on screen: "5 min", "45 min", "1 h", "1 h 30 min", "24 h", from string resources (`%1$d h %2$d min`), never "hours", never "1.5 h". The hold is "3 s". Spoken text (content descriptions, `stateDescription`, announcements, `formatValue`) uses full words from `MeasureFormat` WIDE: "1 hour 30 minutes", "3 seconds". Every count uses `<plurals>`.
- End times: one formatter for every placeholder (Start, Undo, Lock, Paused, notification, widget, `onDisableRequested`): `DateFormat.getTimeFormat`, so 12/24-hour follows the device, prefixed "tomorrow, " when it falls on a later calendar day than now. The time alone sits in a left-to-right isolate (U+2066 … U+2069), so a translated "tomorrow" keeps its own direction, and a non-breaking space keeps AM or PM on the time's line. (`BidiFormatter.unicodeWrap` was dropped: in a right-to-left context it adds RLMs around each wrap, which scrambled English sentences on Arabic and Hebrew phones.) A string that reads "at %s" has a tomorrow variant without "at" ("Locks again tomorrow, 00:03"). The widget puts "tomorrow" in its caption and formats the time without it. Shown end times are reformatted when the date changes; during a lock the service does this for the notification and widget. Countdowns and durations get the same isolate, so "1:42:10" never reorders in RTL.
- Name pause levels on the segmented control only; everywhere else state their numbers.
- The app name is a working name: it lives only in `app_name` and reaches copy through a placeholder. Where a plain noun works ("the timer notification"), copy uses the noun. Every "Brick" in this file's copy is that placeholder.
- State the rule and the exit. Never mention failure, streaks, willpower, focus or wasted time.
- Promise only what the keyguard allows everywhere: answering calls and emergency calls.
- Buttons say what happens: "Lock for 1 h", "Unlock", "Lock again", "Cancel", "Close".
- All strings in `strings.xml`.

## Out of scope

Onboarding tours, illustrations, cards, lists, settings screen, stats, streaks, sounds, custom fonts, a typography system, navigation library, predictive-back peek, per-digit rolling numbers, a keypad, drum wheels, a quick-choice row of durations, rate control by finger distance (iOS-style scrubbing), a picker sheet, editable or saved pause levels, a shorter maximum for any level, choosing an end time instead of a duration, extending a lock, starting from the widget, a separate rules screen, notification actions.

## Open taste calls

Built as recommended until the owner says otherwise.

- **Q2** 1 min pauses for Hourly and 3 times. Unlocking no longer counts against it (the pause starts at unlock), but finding a code may still need longer; 3 min for 3 times would make two things vary at once. Recommended: keep 1 min for both.
- **Q4** Undo and Lock always dark. Recommended: keep.
- **Q5** The accent pair `#156141` / `#2C7D58`. Recommended: keep.
- **Q7** Level labels "Any time · Hourly · 3 times · None" under the heading "Pauses". Considered: numbers only (∞ · 1/h · 3 · 0), cryptic; graded words (Light · Steady · Firm · Full), vague. Recommended: keep.
- **Q8** The roller's finest step, 5 min (SPEC), so every haptic is a change that matters; 1 min would mean 1440 ticks. Recommended: keep.

## Deviations

Where the build differs from this brief, and why. Each was found on the emulator, not on paper.

- **Roller projection 0.06 s, not 0.12 s.** At 0.12 s a light 160dp flick from 1 h projected 19 hour steps, so almost every Fast fling landed on 24 h and almost every downward one on 2 h. With the speed bands, whole-hour landings and reach rule now in Release, measured with synthetic 90 ms flicks (`DebugGestures`): from 1 h, 80dp lands on 3 h, 100–140dp on 4 h, 160dp on 8 h, and 200dp on 24 h only because the drag itself already reached 10 h; from 8 h, 160dp down lands on 2 h; from 24 h, 140dp down lands on 8 h. A slow 145dp drag over 900 ms moves 1 h to 1 h 40, all in 5 min steps.
- **A fling needs its last step to have been Coarse or Fast, not only the speed tier at release.** A brisk two-tick nudge (2 h to 1 h 50) raises the speed tier during its two guaranteed Fine steps, and with the brief's rule it then flung 45 min away. Now a drag that only ever stepped Fine never flings, which is what "a small nudge is always exact" needs.
- **A Fast fling with no Fast stop ahead lands like a Coarse fling** (the nearest stop within one Coarse step of the projection) instead of snapping. Flinging down from 8 h passes 2 h during the drag itself, and a snap then left the value wherever the finger lifted; now a hard flick down reaches 30 or 15 min.
- **The Device Admin description drops the app name** ("Used only to lock the screen during a lock you start."): a manifest string can't take the name placeholder, and the system prints the app name right above it.
- **The Lock hero group crossfades as one block** between Active, Paused and Finished (exit 140ms, enter 260ms after 40ms, the SwapText curves) instead of a SwapText per line, because the lines above and below the hero appear and disappear and a per-line blur would move them through each other. Lines that change in place (the line under the hero, the footnote) use SwapText.
- **Setup steps crossfade as one block** instead of a SwapText per line, for the same reason: a step's paragraph count changes, and a paragraph disappearing under a per-line swap made the button area and the lines below jump.
- **Footnote and Lock lines are centred**, matching the centred hero group; the brief doesn't say.
- **API 31–32:** `ValueAnimator.getDurationScale()` is API 33, so on 31–32 the spring and screen motion read the scale as 1 or 0 (animations on or off); a custom scale such as 0.5× is not followed there. The segmented control's "Pauses" group title is spoken through `containerTitle` only on API 34+; below that the "Pauses" header stays in the accessibility tree as a heading, so TalkBack still names the group.
- **The roller's keyboard focus ring is 36dp tall, not 48dp**, so it frames the ticks without covering the labels above them.
- **On Lock, TalkBack reads the end time once:** the countdown's description already says "until …", so the line under it is hidden from TalkBack while locked (it is read while paused, where it says something new).
- **No single word alone on a last line.** Android's balanced breaking leaves the last line out of its balancing, so it doesn't prevent orphans. `Text` (a `TextView` used for titles and multi-line text, SwapText included) measures again and narrows the wrap width. Centred text does so when the last line is under 40% of the width, to the average line width, on both sides, widened until the line count is back. Start-aligned text does so only when the last line is a single word, and only as far as needed, in 1/40 steps, so paragraphs in one column keep the same right edge. Numbers stay with their units through non-breaking spaces ("3 s"), a duration stays whole ("1 h 30 min" wraps as one unit), and so do "touch & hold" and "if at all", whose last words were left alone on 31–32, where phrase breaking doesn't exist.

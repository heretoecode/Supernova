# Page sheet: Player and Playback Settings

> **Replaced 27 Dec 2026 (owner, #321):** wherever this sheet says *underline* for an open tab or the top bar's path, read the top bar's **grey box** (RULES §3). No underlines anywhere.

The one place to build the player from (CLAUDE.md "Definition of done"). Written 25 Nov 2026 from the owner's review
(21–22 Nov). Mock-ups `docs/design/proposals/player-v16/tv/01`–`13` (Drive › From Claude › 2026-11-21 Player).
Rules: `docs/design/RULES.md` (§3, §6, §8, §9, §11, §14, §14c, §14d, §19, one tab behaviour, long lists). Where an
older player mock-up or the review notes differ, this sheet wins. Faults seen on 0.158.7 are listed at the foot.

## Title block (one component, shared with Preparing playback; `tv/09`, `tv/10`)
- Top left, at exactly the same place on Preparing playback and the player (test: bounds identical).
- **Anchored to the facts line**, which sits at the same height for every title; above it the episode's title line
  ("Season 1 · Episode 5 · Wind River"; films have none and **no tagline**), above that the logo inside 900 × 240
  (RULES §19; a two-line logo grows upwards).
- **Episodes: one line (owner, 5 Dec, P106):** the age badge comes first on the episode's title line ("[15] Season 1
  · Episode 1 · Pilot"), never alone on a line of its own; films keep it first on the facts line.
- Facts line: age badge (drawn whole, never clipped; no dot after it) · year · length · up to four genres (long-lists
  rule). No reasons line.
- Clock top right, in the top bar's regular weight and size.

## Controls (`tv/01`)
- One line near the foot: pause / play · seek bar with chapter ticks · "12:06 / 46:12 · Ends 22:14" · Settings (the cog alone),
  pause / play and Settings as round glass buttons (RULES §19, P117, `player-buttons/tv/01` option 3; replaces the
  66 px small box, 11 Dec). Soft dark fade behind the controls and the title block.
- **Seek preview** above the knob while seeking: the time box (time over the chapter name), with a picture only when
  the setting allows and the picture is ready. **Never a grey box.** One box (P105, owner, 6 Dec): the picture at
  the top inside it, the time under it, the chapter name under that (stacked, never overlaid; confirmed 11 Dec,
  mock-up `seek-box/tv/01`); the box grows to hold them all and is never clipped. Times have no leading zeros
  and no leading hour under an hour ("7:41").
- **Skip button** (`tv/07`, `tv/08`; #303, 25 Dec): alone, at the right end of the controls' line; with the controls
  shown it takes the far right, Settings moves in beside it, the seek bar shortens. It never moves as the controls come
  or go. As tall as Settings (60 px); it has the remote as it appears, so one OK skips. A thin line along its foot
  runs down for 10 seconds; the box itself stands still. With the controls up it is the last stop on their line.

## Chapters · Episodes (`tv/01`–`03`)
- Tabs: **the reference tab behaviour for the app**: focused = white box (66 px, sized to its word) clear of the line;
  inside a tab, a white underline under the open tab's word. Line under the tabs = the library toolbar line (white
  35%, about 2 px, fading at both ends). A film shows Chapters only.
- Cards: the shared row card (400 × 225, 40 px apart, focus grows 8%, no overlap), the artwork edge, title and one line
  over the foot, the corner badge (tick for watched, pie for the current), **no bars**. Chapters "From 7:13" (current:
  "Playing · from 7:13"); no stub chapters under 10 s. Episodes "S1 E4 · 46 min" (current: "Playing · 34 min left"; a
  length not known: "S1 E4 · Unknown"). The row opens with the playing card whole at the margin (#295). No card is left
  blank: until its own picture comes, or if it has none, it shows the still or the show's or film's backdrop (#293).

## Title block readability (owner, 4 Dec, P93)
The title block (logo, episode line, details line) uses the heroes' readability rule (approved 3 Nov): a soft text
shadow under the small lines and a dark shade from the top-left corner, on the controls and on Preparing playback
alike. Readable over a bright sky as over a dark scene. **P110 (owner, approved 6 Dec):** the small lines one step
larger (15) and medium weight; the shadow firmer (black about 60 %, a little wider); the shade about 60 % at the
corner, gone by about 55 % of the width, holding its strength down past "Preparing playback…"; the logo drawn above the
shade; no dot after the badge. **#403 (0.163.1):** the clock at the top right has its own corner of the same shade.

## Playback Settings (`tv/04`–`06`)
Panel on the right, **722 px** wide, 100 px from the top and 50 from the right, at least 24 px clear of the clock and of
Settings (#297, `player-panels-289/01`–`03`), `#16181C` at 99% with the white outline at 70% and the dark shadow, which
fades out with no edge (also over video; #290). Tabs Subtitles · Audio · Playback with the shared tab behaviour. Rows 62 px, every row on one line, **every
value on its row's centre line**. Two choices = chips; more than two = Left / Right stepper (‹ › on the focused row
only); numbers − +; › for rows that open a list. Only Subtitles may scroll, with the shared fade and arrow and no scroll
bar. Rows for what the device can't do are not shown (#296).
- **Subtitles:** Subtitle Selection: Subtitles (switch; on with no subtitles there finds and takes the best match, #301) · Subtitle track (language + pills ›) · Download subtitles ›
  · Subtitle delay (− +). Subtitle Appearance: Text size (stepper) · Text colour (dots) · Vertical position (− +) ·
  Outline (switch) · Background (switch) · Background opacity (stepper). This Show: Remember for this show.
  A **picture track** (Blu-ray PGS, DVD VobSub; 0.159.6, Brief B item 10) shows two rows there instead: **Vertical
  position** (− +, steps of 5%: Original, Raised 5%, Lowered 5%, Top, Bottom) and **Size** (‹ ›, 50% to 300%); the real
  subtitles stay on screen while they are open.
- **Audio:** Audio Selection: Audio track (language + pills ›). Audio Adjustments: Audio delay (− +) · Audio boost
  (Off · Low · Medium · High) · Spatial audio (switch). **For Quiet Evenings** (0.163.1, #369): Night mode (switch) ·
  Clearer dialogue (Off · Low · Medium · High) · Night mode on its own (Off or a time); with the sound passed through
  untouched they are grey and say to use the amplifier's own setting. This Show: Remember for this show.
- **Playback:** Picture and Speed: Format · Speed · **Playing at its best?** › (0.163.1, #371). Playing On: Stop playing at · Still watching? · Play mode ·
  **Skipping (Off · Show button · Skip, three inline choices)**. This Show: Remember for this show.
  **Still watching?** asks after 2 or 3 episodes in a row, or after 2 or 3 hours without a press (a film: the hours
  only; the episodes choice counts as 3 hours there). Any press starts the time again, on the remote or from a phone
  or a voice (R355). Its card says why it asks: "You've watched 2 episodes in a row. Next: …" or "Nothing has been
  pressed for 2 hours."

## Lists opened from the panel (`tv/11`–`13`)
On top of the panel (panel behind ~45% brightness, 96% size, never see-through), from the start of its row's section,
with **the row's name and icon as its title** and equal room above and below (#291, 25 Dec); Back returns to the row. Rows: flag (real locales) or globe, **language in words**, pills, tick on the right, all on one centre line.
- **Subtitle track:** Off · In The File (pills Original / SDH / Forced / region) · Subtitle Files (file name under the
  language, a .srt pill). OK chooses and closes.
- **Download subtitles:** Language ‹ English › · Results (**owner, 4 Dec, P69:** first line the title and episode,
  "Three-Body · S1 E27"; then pills Best match / Matches your file / SDH / Forced / n downloads; the full release name
  only on the focused row, a quieter second line cut to fit). OK downloads; it becomes the ticked track. Opens on top
  of the panel, in its place and at its width (#289), in the player, never NOVA's old subtitle downloader screen, and returns to the player.
- **Audio track:** pills Original · format · channels · Commentary.

## Settings that shape the player
**Seek preview: Off · Chapter pictures · Video frames** (Settings › Playback). Off = the time box only: the time alone
in a small dark box with the 1 px white edge, over the knob (owner, 4 Dec, `refine-0158-19/tv/01b`); never "Episode"
or any other word when there is no chapter name.
What each choice shows while scrubbing (spelled out 11 Dec, R61): **Chapter pictures** = the picture of the chapter
you're scrubbing through (the same picture as its card in the Chapters strip); it changes only when you cross into the
next chapter; instant, costs nothing. **Video frames** = a picture of (nearly) the moment you're on: the nearest frame
the app has made (one every few seconds to a minute, depending on length), changing as you move; costs some work in
the background while you watch.
- **Controls position (owner, 4 Dec, P64, `refine-0158-19/tv/01`, `02`):** at rest the control line sits near the foot
(about 900 px at 1080p) with the Chapters · Episodes tabs waiting under it; Down opens the strip and the controls ride
up with it. Pause and Settings are 66 px small boxes, their icon and word centred.

## Actions and where they lead

| Action | Leads to |
| --- | --- |
| OK / play-pause | Pauses or plays; controls show |
| Left / Right on the seek bar | Seeks with the preview; the loading ring in the centre while it waits |
| (nothing pressed: the film waits for its connection, or for more of the film to come in) | The same ring, after half a second of standing still; it goes as soon as the film moves on (R352) |
| (nothing pressed: the server goes away) | The ring for up to a minute while the film is tried again at the same place (R421), then the message with Try again and Back |
| OK held, with the remote on the film or its bar (0.163.1, #371; `AI_PICKS.md` `04`) | Back 10 s with subtitles on until that moment, and a small notice; they go off by themselves |
| Playing at its best? | Its panel in the settings' place: the verdict, then Picture, Sound, Connection; **Turn it on** where the TV's rate is wrong. Back returns to its row |
| Settings | Playback Settings panel, focus on the open tab's first row |
| Subtitle track / Audio track / Download subtitles | Its list on top of the panel |
| A film's credits start (0.163.1, #365 and #368; `ARR_SPACE_NIGHT.md` i02) | The card "You've finished <title>", once for each playing: **How was it?** 1–10 (starts on 8; OK sends it to Trakt; only when signed in) and **Done with it?** Remove it · Keep it · Ask in a week (only while Space Saver asks at the end). Up and Down go between the two; Back closes it; going back into the film takes it away. It waits while the controls or a panel are open |
| Skip intro / credits | Jumps past it; the remote returns to the seek bar when the controls are up |
| A chapter card | Jumps to the chapter |
| An episode card | Plays that episode (Preparing playback) |
| Back | Closes the list, then the panel, then hides the controls, then leaves the player to where it was opened from |

## Never opens from the player
NOVA's old player menus and dialogs, its subtitle dialogs, Android's keyboard, YouTube's controls (Extras player).

## Faults seen on 0.158.7 (fix first; BRIEF_0158_B › Player review, Playback Settings faults)
Seek previews fail (grey box), and show even with the setting off; age badge clipped ("12A"); every Playback Settings
value half a row above its label; flag, language and pills on different heights; "chi" instead of Chinese; panel light
and see-through; focused tab's text grey; Audio boost still a switch; Spatial audio greyed with no switch.

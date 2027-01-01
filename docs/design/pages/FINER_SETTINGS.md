# Page sheet: Finer settings

**Approved for building (owner, 1 Jan 2027)** ahead of the owner's close look; small changes may follow once built.
Built in 0.163.1 (`docs/0.163/BRIEF_0163_1.md`). What each setting does, its values and defaults:
`docs/design/FINER_SETTINGS.md` (F1–F26; **F10, F13 and F18 dropped**, owner 23 Dec). Drawn in
`docs/design/proposals/finer-settings-v1/` (review copies with numbered notes in `review/`; Drive "Finer settings",
23 Dec). The existing rows on each tab stay as they are (`pages/SETTINGS.md`, `pages/PLAYER.md`); only the boxed rows in
the mock-ups are new.

## Frames and actions
| Frame | Screen | New pieces and where they lead |
| --- | --- | --- |
| `01-playback` | Settings › Playback (whole page) | F1 go back on resume, F2 counts as watched, F3 jump steps, F4 pause while the TV changes rate (only with automatic refresh rate), F5 Up Next card, F6 skip after 5 s, F7 picture format, F8 which version, F9 end time: steppers and switches in place (RULES §8) |
| `09-up-next-card` | Player, credits rolling | The Up Next card: next episode, countdown, **Play now** · **Keep watching**; Back = keep watching |
| `10-skip-after-5-seconds` | Player, intro | Skip intro counts down with a bar along its foot, then skips; OK skips now; Back cancels |
| `02-audio` | Settings › Audio | One Audio language row (as today); F11 never pick commentary (on); F12 theme music on Details |
| `03-subtitles` | Settings › Subtitles | F14 forced only (Show subtitles: Off · Forced only · Always), F15 gentler in HDR, F16 move up, F17 my style for ASS/SSA, F19 Preview ›, F26 foreign-language parts. **The presets of `pages/ARR_SPACE_NIGHT.md` frame i10 go at the top of this tab's Look group** |
| `07-player-subtitles-risen-ends-at` | Player with controls | Subtitles rise above the controls and drop back (F16); "Ends at 22:41" beside the remaining time (F9) |
| `11-subtitle-preview` | Full-screen preview | A sample line in the current style over a film still; changes show live; Back returns to the row |
| `04-library` | Settings › Library | F20 Continue Watching (OK plays / opens Details, card picture, drop untouched), F21 hide watched in Recently Added, F22 Marks on posters ›, F23 hide ratings until watched, F24 age ratings, F25 evening mode |
| `05-marks-on-posters-panel` | Side panel from F22 | Unwatched corner · Watched tick · Episodes left count, each a switch |
| `06-posters-with-marks` | A library page | The three marks on posters |
| `11/12-evening-mode-home` | Home after the set time | Pages warmer and dimmer; films, artwork in the player and the player itself never tinted |

**Built in 0.163.1 (#367):** all of the above but F7's "Crop black bars" (engine work: on the not-built list). Where a
default isn't stated, each setting starts as the app was before it. The rest is in `docs/0.163/JUDGEMENT_CALLS.md`.

## Judgement calls (Claude, 1 Jan)
- F7's automatic black-bar detection is engine work: if it can't be done well in this build, ship Normal · Zoom ·
  Stretch and mark "Crop black bars" not built, in the not-built list.
- F26 keeps its brief from #191: prove the existing translation on a playing video before dropping "Experimental".

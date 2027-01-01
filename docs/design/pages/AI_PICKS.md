# Page sheet: AI picks (Surprise me, Home rows, What did they say, Worth upgrading, Playing at its best)

**Approved for building (owner, 1 Jan 2027)** ahead of the owner's close look; small changes may follow once built.
Built in 0.163.1. Drawn in `docs/design/proposals/ai-picks-v1/` (review copies in `review/`; Drive "2026-12-23 AI-list
picks - review"). From the owner's Gemini and ChatGPT lists; gentler HDR subtitles is F15 in Finer settings.

## Frames and actions
| Frame | Screen | Actions |
| --- | --- | --- |
| `01` | **Surprise me** button at the end of a library page's toolbar opens a side panel: Only unwatched (switch), Genre (Any or one), Length (Any · Under 90 min · Under 2 hours), Rated at least (stepper), For (whose library, users and tags), **Pick one · n fit** (live count) | Pick one → `02` · Back closes |
| `02` | **The pick:** one title with poster and details, "why it fits" line; **Play** · **Another** · **Details** | Play plays; Another picks again (never the same title twice that evening); Details → its page |
| `03` | **Home rows**, each switchable in Customise Home: **Something for Tonight** (unwatched, under 2 hours, highly rated; changes daily), **Under 90 Minutes** (unwatched), **Hidden Gems** (highly rated, in the library over a year, never opened) | OK → the title's page, as any Home row |
| `04` | **What did they say?** In the player, **holding Left** jumps back 10 s and turns subtitles on until past that moment, then off by themselves; a small notice says so | If holding Left already does something in the player, the builder keeps that and picks the nearest free press, listed as a judgement call |
| `05` | **Files › Library Care › Worth a Better Copy:** weak copies, worst first, one label each (low quality · old format · stereo only · low bitrate · mixed quality across seasons); focused row: **Find a better copy** · **Keep this one** | Find → Radarr (films) or Sonarr (shows) searches; Keep → off the list for good |
| `06` | After Find a better copy: the row shows the new copy's progress | The old copy stays until the new one arrives; watched state and progress carry over |
| `07` | **Playing at its best?** (player › Settings): verdict first ("All good"), then Picture (format, frame rate against the TV's, decoder, dropped frames), Sound (format, reaching the amplifier untouched), Connection (speed against need, buffer) | Back closes |
| `08` | The same panel with a problem: "One thing to fix", in plain words; faulty values in red with their effect; **Turn it on** fixes it there and then where the app can | Turn it on changes that setting and re-checks |

Needs: Sonarr and Radarr connected for `05`–`06` (`pages/ARR_SPACE_NIGHT.md`, i06); everything else stands alone.

**Built, 1 Jan (`01`–`04`, `07`, `08`, #371):** `leanback/SurpriseMe`, `SurprisePanel`, `SurprisePick`, `TonightRows`;
`player/HeldOk`, `WhatDidTheySay`, `PlayingAtItsBest`, `PlayingAtItsBestPanel`. Where building settled something:
- **`04` is holding OK,** because holding Left already rewinds. It works while the film or its bar has the remote; a
  button, a card or a menu keeps its own OK. With a subtitle on already it only goes back. A film without subtitles says
  so in the notice.
- **`08` names the setting as Settings does:** "Match the video's frame rate". While the TV has no rate that fits the
  film, nothing is wrong and nothing is red. Dropped frames that come from the wrong rate or from software decoding are
  that fault's effect, not one more thing to fix.
- **`07`'s connection speed** is the week's measure of Files › How Your Connections Did; without one it only says what
  the film needs.

**Built, 1 Jan (`05`, `06`, #366):** `leanback/files/CareCopies`, `WeakCopies`, `BetterCopies`, `requests/BetterCopy`. What
counts as weak is in `docs/0.163/JUDGEMENT_CALLS.md`.

# Finer settings: comparison and shortlist (22 Dec 2026)

The owner asked for Supernova's settings to be as finely tunable as Plozz's (used only as an example of the level of
detail wanted). Compared: Supernova's Settings page (`pages/SETTINGS.md`) and the player's Playback Settings panel
(`pages/PLAYER.md`) against Plozz (docs.plozz.app, read 22 Dec), Infuse, Kodi and Just Player. Only settings
Supernova doesn't have are listed. **All 25 drawn (owner asked, 22 Dec): `proposals/finer-settings-v1/tv/01`–`12`, Drive "2026-12-22 Finer settings v1" (one folder per tab). Waiting for the owner's look; not yet approved for building.**
★ = Claude recommends. Each goes on the tab named.

## Playback
- ★ **F1 Go back a little on resume:** Off · 5 · 10 · 30 · 60 s (default 5). "Videos resume 5 seconds earlier."
- ★ **F2 Counts as watched at:** 85 · 90 · 95% · When the credits start (default: credits, else 90%).
- ★ **F3 Jump step:** Left / Right jump 10 · 15 · 30 · 60 s (separately for back and forward, as Infuse and Kodi).
- ★ **F4 Pause while the TV changes refresh rate:** Off · 1 · 2 · 3 s, so the first seconds aren't lost while the TV
  re-syncs (Kodi). Only with Automatic refresh rate on.
- ★ **F5 Up Next card:** On / Off · Show it 10 · 20 · 30 · 60 s before the end when the credits aren't known ·
  Autoplay next episode (switch) (Plozz).
- **F6 Skip after a few seconds:** a fourth choice for Intro, Recap, Credits: "Skip after 5 s" (the button counts
  down; Back cancels) (Plozz). Optionally separate for films and TV shows.
- ★ **F7 Default picture format:** Normal · Crop black bars (automatic) · Zoom · Stretch; a change in the player is
  remembered for that film or show (Plozz). Automatic black-bar detection is engine work.
- **F8 Which version plays:** Ask every time · Best for this TV · Remember per show (Plozz; versions are built).
- **F9 Show end time:** the player shows "Ends at 22:41" beside the remaining time (Infuse, Plozz), on / off.

## Audio
- **[Dropped, owner 23 Dec: no use for it]** ~~F10 Separate languages for films and TV shows** (switch; when on, two language rows) (Plozz).
- ★ **F11 Never pick commentary or audio description automatically** (switch, on) (Plozz, Infuse).
- **F12 Theme music on Details:** Off · Quiet · Normal (TV shows' theme tunes, from TVDB / TMDB where they exist).

## Subtitles
- **[Dropped, owner 23 Dec: no use for it]** ~~F13 Two languages at once:** a second track at the top of the picture, smaller and dimmer (Plozz; both AI
  lists). In the player's Subtitle panel too.
- ★ **F14 Forced only:** Show subtitles becomes Off · Forced only (signs and foreign lines) · Always.
- ★ **F15 Gentler subtitles in HDR:** On by default: about 70% brightness with a soft shadow during HDR / Dolby
  Vision (from the AI lists).
- ★ **F16 Move up out of the controls' way** (switch, on): subtitles rise while the player's controls show (Plozz).
- **F17 Use my style for styled subtitles (ASS/SSA):** ignore the file's fonts, colours and positions (Plozz).
- **[Dropped, owner 23 Dec: no use for it]** ~~F18 Separate subtitle rules for films and TV shows** (as F10).
- ★ **F19 Preview:** a full-screen sample under Default Appearance, showing the style over a film still (Plozz).
- ★ **F26 Foreign-language parts, done properly (owner, 23 Dec; #191):** the one case the owner has: a show in one
  language with English subtitles, where characters switch to a third language. *Also translate other languages*
  (0.158.18) exists but is unproven; prove it on a playing video and on the Shield, cover a foreign-parts track
  inside the video, fetch one with downloads, then drop "Experimental". Replaces F10, F13 and F18.

## Library and Home
- ★ **F20 Continue Watching:** OK plays straight away / opens Details · Card picture: episode still · show artwork ·
  Drop titles untouched for: Never · 3 · 6 · 12 months (Plozz; ChatGPT's "abandoned series").
- ★ **F21 Hide watched titles in Recently Added** (switch) (Plozz).
- **F22 Marks on posters:** Unwatched corner · Watched tick · Episodes left count, each on / off (Plozz, Infuse).
- **F23 Hide ratings until watched** (switch, with Hide spoilers) (Plozz).
- **F24 Age ratings on cards and pages** (switch, on) (Plozz).
- **F25 Evening mode:** warms and dims Supernova's pages (not the video) after a set time (Plozz's Circadian mode).

## Left out
Upscaling (the Shield does its own), app themes and icon choices (against the approved design), card and logo sizes
(fixed by the rules), Live TV, music, AirPlay, iCloud sync, external metadata provider order (Reception is fixed at
five rows), theme music for films.

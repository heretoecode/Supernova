# Brief 0.158.20: fixes from 0.158.19, and the player finished (owner, 4 Dec 2026)

**A small build again** (the owner is watching usage). Version **0.158.20** (code 1600). Follow CLAUDE.md: Definition
of done (every item a line in `DONE_CHECKLIST.md` with its test and render, renders **side by side with the approved
mock-up** for every visual item), Working unattended, release notes and What's New, `main` and the README forward at
signing, the walkthrough list after signing. Diagnostics read: `DIAGNOSTICS_0158_19.md` (10:36 and 16:08 reports).
NOVA catch-up: not this time (owner, 4 Dec). Settings is **not** in this build (its own build next).

Order: section 1 first (the owner's rule: bugs found on the Shield before anything else), then 2, then 3.

## 1. Bugs found in 0.158.19 (`REVIEW_0158_19.md`, `DIAGNOSTICS_0158_19.md`)
1. **Files lag (R13).** "Looks mismatched" (`MatchSanity`) runs over the whole library on the main thread at every
   page update (badge and Library Care list), compiling a regex per word: 4–11 s freezes. Work it out once per
   title off the main thread when a match is saved or a scan ends, store it, read the stored answer; compile the
   pattern once. G6: name main-thread work as the hold-up; drop "SupernovaDiagnostics" as background. Tests: 2,000
   titles, tab switch under 400 ms; strict-mode test fails if `MatchSanity` runs on the main thread.
2. **Missing files says 4, opens to "Nothing is missing" (P95).** Badge, pill, top-bar dot and list from one query
   (RULES "Badges and counts agree"). Test: 4 missing shows 4 everywhere and lists 4; none shows no badge, no dot.
3. **Self-repair (R14).** It reports missing 182, tidied 0, and the empty second folder record of the seedbox
   (`8b672853…`) is still there (also in the backup). Find why J4 didn't tidy it; merge folder records of one
   connection that point at the same place or one inside the other; remove an empty record holding no titles.
   Count a title missing only after looking in every folder of its connection. Test from the broken state
   (two records, one empty): one record left, missing count right.
4. **Backup runs three times (R15).** One press made three complete backups in 11 s. A finished backup never
   retries. Test: one press, one backup.
5. **Scanning too often (P96), the fixes only (the Scanning settings come later):** a source scanned in the last 6
   hours isn't scanned again by itself (start, return, scheduler); Scan library / Scan one source always scan; one
   scanner per source (the app and the scanner process never both); local changes wait for 30 s of quiet, then one
   scan; Supernova's own files (backups, reports, saved subtitles) and non-video files never start one; no
   automatic scan while a video plays. Tests for each.
6. **Hero pill (P97).** The owner's video: the hero changes by itself but the pill stays on the old dot and is
   solid white. The pill moves with every change (automatic too); the empty pill is a dim track (white ~35%), white
   fills left to right over the interval (Settings › Home Hero › Change every; 8 s default). Keep the 30 s pause
   after a key press; the pill sits empty during it. Add a per-minute Home line: changes made, and if none what held
   them. Tests: automatic change moves the pill; empty / half / full at start / half-way / change; render.
7. **Menus and lists (P94, P98, P86).** No square corners outside the rounded outline on any menu, list or pop-up
   (clip the background to the radius); focus in menus is the white fill, not an outline (RULES §3). Restore list
   floats on the right level with its row (RULES §9), not in the top corner; each backup reads "Thu 4 Dec · 10:36"
   then "0.158.19 · Everything · 124 KB"; sizes under 1 MB in KB, from 1 MB one decimal. Lists of folders use the
   folder icon on every row ("no two icons alike" is for menus of actions). Render of each.
8. **Settings written every second while playing (R16).** Viewed ranges written 472 times in 7 minutes. Keep them
   in memory and the database; write on pause, stop, every 30 s and on leaving. Test: 5 minutes of playback make at
   most 12 settings writes.
9. **Diagnostics folder (owner, 4 Dec).** Reports go to **Download › Supernova › Diagnostics** (backups stay in
   Download › Supernova › Backups); create it if missing. Settings' wording and the "report saved" notice name the
   new folder. Test: a report is written there.

## 2. Small fixes from the 0.158.18 walkthrough (`REVIEW_0158_18.md`)
- **P55** the app opens on Home, never Movies with focus on Filters.
- **P71–P72** your own page (Documentaries): no "Nothing on this page yet" before it loads ("Loading…" per RULES);
  focus never jumps back to it.
- **P73–P74** Details: tab names never cut; More Like This at the same height as Episodes and Extras.
- **P78, P91** Search: "Searching" in one place, not split; "What you can search" shows its last line.

## 3. The player and Playback Settings (`REVIEW_0158_18.md`; mock-ups `refine-0158-19/tv/01`–`04`, approved)
- **P92 Preparing playback:** nothing is drawn over it (no controls, no second title block) until the video starts.
- **P64** control row near the foot (`01`), 52 px boxes; Down opens the Episodes / Chapters strip (`02`).
- **P65** seek box: with Seek preview off, the time only (`01b`); never "Episode" under the time.
- **P93, P66** title block readable over bright pictures by the heroes' rule (soft text shadow, left shade about 42%
  fading to 0 by about 58%); the gap under the logo closed (PLAYER.md › Title block readability).
- **P84** the age badge is never cut off.
- **P85** holding Home (screenshot) doesn't stop playback.
- **P67, P68, P87** Playback Settings panel about 760 px wide with the white outline, flag and language lined up,
  labels as RULES (`03`).
- **P69** Download subtitles list over the panel, release name on the focused row only (`04`).

## Signing and after
Sign 0.158.20 when conformance is green; release notes and What's New; `main` and README forward. "Not built" list
before signing. **Walkthrough list for the owner:** Files tabs (quick now?), Library Care counts, Connections (one
"media"), Back up now once, leave the app and come back (no new scan), Home hero pill, open a title (nothing over
Preparing playback), the player controls and title block, Playback Settings, Download subtitles, Search, Details tabs,
send a diagnostics report (in Download › Supernova › Diagnostics).

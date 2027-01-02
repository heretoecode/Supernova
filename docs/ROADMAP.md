# Supernova roadmap

The one roadmap (owner, 16 Nov 2026; replaces the old picture). Keep it current whenever something moves:
To discuss → Ready → a version → built. Current decisions live in `docs/design/RULES.md`.

**After 0.163.1 (owner, 1 Jan 2027): refinement builds.** The next two or three builds refine what is there: fixes, the
owner's walkthrough findings, the inspector's findings and small additions ("add this here"). No new mock-ups and no
new redesigns in them; a small addition follows the rules and the page sheet, and needs no drawing.

## Undecided

Not given a version yet. **Ready** = fully discussed, mocked up and approved; it only needs a version. **To discuss** = still being ironed out.

### Ready for deployment (owner, 30 Nov)

Fully designed on today's rules, page sheet written, approved: each needs only the owner's go-ahead and a version.
(Stability first: they wait until the base is solid, CLAUDE.md.)
**Rules check before building (owner, 12 Dec):** all three were last updated 4 Dec, before later rules (switches,
keyboard bottom row, the shared tab row and lifted-pen line, folder and drive rows with pill and inline buttons,
flags and "Same as the TV", service logos in colour, the Trakt sign-in pop-up, the Supernova mark) and Brief H's
watch-history store. When their turn comes (after the polish build that follows 0.160): Claude reads each sheet
against RULES.md as it then stands and lists every difference; redraws only the screens that changed; the owner checks
those; then they are built. Not done earlier, so nothing is approved twice.

**Approved for building (owner, 22 Dec 2026):** all seven below (five redrawn on today's rules 21–22 Dec (Drive folders
"2026-12-21 …" and "2026-12-22 …"), network statistics and the home-screen rows drawn 22 Dec), approved ahead of the owner's look at the mock-ups;
small adjustments may follow.
**Built and signed as 0.161 on 23 Dec 2026, all seven** (onboarding, Trakt list row, screensaver, Media Transfers,
users and tags, network statistics, the Shield home-screen rows); what to look at: `docs/0.161/WALKTHROUGH_0161.md`.
The deep audit's first fixes are signed as 0.161.1 (24 Dec); its last ones, with the owner's
notes of 25 Dec, as 0.161.2 (25 Dec; what to look at: `docs/0.161/WALKTHROUGH_0161_2.md`). Issues #103–#107, #78, #121, milestone 0.161.

- **Onboarding** — `docs/design/pages/ONBOARDING.md`, mock-ups `onboarding-v4/tv/01`–`10` (approved 30 Nov);
  redrawn `onboarding-v5/tv/01`–`10`, `06b` (21 Dec, to check).
- **Trakt list row on Home** — `docs/design/pages/TRAKT_ROW.md`, mock-ups `trakt-list-row/tv-v3/01`–`05` (approved
  30 Nov); redrawn `trakt-list-row/tv-v4/01`–`05`, `03b` (21 Dec, to check).
- **Users and tags** — `docs/design/pages/USERS_TAGS.md`, mock-ups `users-tags-v7/tv/01`–`17`, `16b`, `16c` (approved 2 Dec;
  with the "Who's watching?" onboarding step); redrawn `users-tags-v8/tv/01`–`22` (19–22 the folder rules, new), `03g`, `16b`, `16c` (21 Dec, to check).
- **Supernova screensaver** — SETTINGS.md › System › Screensaver, redrawn `screensaver-v2/tv/01`–`02` (22 Dec).
- **Media Transfers** — `docs/design/pages/TRANSFERS.md`, redrawn `transfers-v6/tv/01`–`07` (22 Dec); reasoning in
  `docs/0.158/MEDIA_TRANSFERS.md`.
- **Network statistics** (drawn 22 Dec, approved for building) — FILES.md › Your Library › How Your Connections Did,
  `network-stats-v1/tv/01`. Issue #121.
- **Supernova on the Shield's home screen** (drawn 22 Dec, approved for building) — `docs/design/pages/HOME_SCREEN_ROWS.md`,
  `home-screen-rows-v1/tv/01`–`04`. Issue #78. Built after users and tags.

### Designed, needs a refresh before deployment

Nothing at the moment (Media Transfers and the screensaver were redrawn 22 Dec and moved to Ready).

### To discuss (owner, 16 Nov)

- [Already built, found 22 Dec: P121, ≡ Menu pressed three times within 1.5 s; to confirm on the Shield, #108] Mark a moment.
- [Drawn and approved for building 22 Dec: now under Ready] Supernova on the Shield's home screen.

- [Given a version, 20 Nov: 0.159] NOVA clean-out.

- [Moved to 0.158 part B, 19 Nov] Episodes (answered 18 Nov): OK on an episode card plays it; long-press opens the same menu as More;
  deleting one offers the earlier episodes of the season: only this one · all · choose (with Select all)
- [Drawn and approved for building 22 Dec: now under Ready] Network statistics.
- Feature blueprint (research): pick ideas to take forward (`docs/research/FEATURE_BLUEPRINT.md`)
- [Partly in the next build, 20 Nov: start-up and page-switch times, leftovers that run, the health summary] Diagnostics that catch problems before you notice them: a health snapshot (memory, threads, caches, database,
  free space, temperature), smoothness (dropped frames, slow remote response), speed (start-up, page and artwork times),
  playback quality, stability (crashes, freezes, leaks), and a Health summary at the top of each report flagging anything
  over its limit; later the build checks the same limits
- Text centred on its letters, not its font box, in every box (buttons, chips, tabs, pills): "TV Shows" sat low in its
  focus box (owner, 16 Nov). Same photo: grey text in the white box and a blue Home underline; check on 0.157.1
- Playback Settings panel looks different from the mock-up even over a black, paused frame (owner, 18 Nov). The code
  has the same fill (charcoal at 95%) but adds a light edge and a dark glow, and still holds old blue colours; compare
  side by side with a photo (review P6)
- [Moved to 0.158 part B, 18 Nov] Titles in one house style instead of logo artwork (owner, 18 Nov: leaning to it; clean, no glow; "Modern block",
  styles Bold clean / Two-line / Modern bold). Mock-ups drawn 18 Nov: `title-style/01`–`03` (A Modern block · B Bold clean · C Two-line · D Modern bold on Home, Details, player); decided 18 Nov: official logo for now, house style as the fallback (style still to pick); logo placement to fix from the owner's photos
- **Background speckle (owner, 18 Nov):** charcoal feels bland; the old Space Black was too patchy. Idea from a
  black-sand beach: a darker base with fine, faint white grains, fixed to the screen (never moving or shimmering),
  for the whole app. Also hides banding in dark gradients. Mock-ups `background-speckle/01` faint (today's
  charcoal), `02` medium (darker), `03` strong (darkest, closest to the sand); owner to judge on the TV
  **On the TV (owner, 18 Nov):** medium liked on Files, Settings and Home ("distant stars"; even, no light and dark
  patches); text pops more than on charcoal; plain speckle on its own may be a little busy. Asks: a panel or outline
  behind the lists on Files and Settings? Tried in 4K (`tv2-1`–`4`); **decided (owner, 18 Nov): no pane**: text pops
  more straight on the speckle, washed out on the pane (RULES §1 stands). Lighter grain (a third fewer) in `tv2`.
- **Buttons, pills and focus boxes (owner, 18 Nov):** the focused Open button is bigger and less rounded than the
  Reachable pill beside it; focus boxes round words (Files, Connections, Open) feel too big with corners not rounded
  enough. [One height and fully rounded ends for every small box on a row (buttons, pills, chips, tab and top-bar
  focus), tighter side padding; fill tells an action from information. Large things (rows, cards, heroes) keep
  their gentler corners.] Owner: the matched shapes look more uniform; corner strength A 12 · B 20 · C fully
  round compared; **owner, 18 Nov: B (20 px)**. Density compared (`tv3-1`–`3`: 13, 20, 26 grains per 1,000 px): **owner, 18 Nov: 20, the current one (`tv3-2`)**;
  26 still too much. Base `#111215`; grains mostly 7–22% white, about 1 in 7 brighter (45%); fixed seed; no pane.
  For coding: one shared drawable through `PreviewUtilityBackground` (today it paints charcoal), drawn once at the
  screen's own size, no filtering; pages that paint their own charcoal (Files, folder browser, top bar's solid
  strip, the library pages' fade under the top bar) switch to it; panels, menus and caption boxes stay solid.

## 0.157

### Redesigns

- Foundation: panels, menus, choice list, focus, headings
- One keyboard: paste from the phone app, password eye
- New mark: icon, banner, splash, loading ring
- Files: Your Library, Library Care, Fix match page, Scan one source, connections, top-bar ring
- Details: four kinds, new tabs, metadata row, full description, artwork picker, More menu, portrait cast and crew
- Player: Preparing playback, title block, seek preview, centre ring, skip button, Playback tab, track names, subtitle lists, Experimental translate

### Engine and NOVA

- NOVA 6.6.5 and later, all of it: match by file name (the wrong matches), Samba fixes, software-decoding notice, picture-subtitle height, Trakt
- Then re-check matches on Library Care
- Merge Codex’s 13 finished items
- Seek loading signal (Codex built it; merge and test)

### Old NOVA out

- Hidden grid and hidden screens — **not done** (checked 20 Nov): Codex's report found nothing provably safe to
  remove in one go (49 files still check NOVA's `try_new_ui` switch; classic grids, anime grids, collection routes
  UNSURE). Only Issues Digest, picture in picture and the old file-access screens went. `NoOldScreensTest` stops
  redesigned pages opening old screens. To schedule: a clean-out done batch by batch (see To discuss).
- Picture in picture, Issue digest
- All files access once (no Android screens)

### Speed and reliability

- Memory (about 750 MB today)
- No page rebuild every minute during scans
- Scan rules (one at a time, 15 min, launch limit)
- Reopen where you were, focus restored, standby
- Focus jumping when Down is held
- Check network drops and Put.io pause sync

### Bugs

- Seek previews: hidden switch and missing pictures
- Episodes row missing in the player
- Chapter names
- Skip button faults
- Stuck “Scanning…” pill
- Started titles stay in Recently Added
- Files deleted elsewhere not tidied
- Details tabs pop in; hero waits for artwork
- JustWatch link

### Data and behaviour

- Subtitles ready at Preparing; next two episodes; full subtitles in your language
- UK age ratings; reception offline; technical info
- Calmer hero backdrops
- Region from the device
- Automatic sort titles
- Diagnostics: 2 weeks, clear after export, memory and delete logging
- Six backup groups
- Licences tidied
- 0.157’s release notes written properly (grouped, one change a line)

## 0.157.2

Bug fixes only (owner, 17 Nov): as many as possible before 0.158. Findings in `docs/0.157/REVIEW_0157_1.md`.

- Every bug from the 0.157.1 review: Files F1–F52, Details D1–D20, Player P1–P5 (`docs/0.157/BRIEF_0157_2.md`)
- Details tab on one screen (B2), TMDB page in the More menu, trailer pop-up (approved 17 Nov)
- Background: Home and the three library pages get the same plain charcoal as Files, Settings and Search (the one
  exception to "no new designs"; their redesigns stay in 0.158)

## 0.158

**0.158.26 (Brief H, ready 12 Dec, waits for the owner's go; owner, 12 Dec):**
the whole 0.158.25 review, diagnostics, every relevant NOVA change except the engine, and the easy part of the
clean-out (old screens its redesigns replaced, the old home page's screens, unused files), plus the pure black
background (R176) and the artwork caption fixes (R174, R175).

**0.158.27, the last refinement build of 0.158 (owner, 13 Dec):** after the 0.158.26 walkthrough, one more
refinement round for what it finds: the black background's refinements across the app and any other tweaks. After
it, new tweaks go on `docs/POLISH_AFTER_0160.md` until 0.160 is done.

**Brief F (10 Dec; `docs/0.158/BRIEF_0158_F.md`, report `REPORT_0158_F.md`):** **finished, all signed 10 Dec.**
0.158.21 (crashes, Settings, scanning rules); 0.158.22 (speed, the rest of the 0.158.20 bugs); **0.158.24**, steps 3
and 4 merged (owner, 10 Dec): connections and NOVA, today's review fixes R27–R39 (R39 Home's memory first), P115,
P116 and the diagnostics that find the faults. Now coding stops for the owner's week of use and walkthrough. Not built, carried
to the fix brief or 0.159: N3, Top Folders `tv/06`, Missing files `tv/03`'s pill, a one-press Mark this moment key,
two look checks, three frustration signals (`REPORT_0158_F.md` › Not built).

**Part C (owner go-ahead, 26 Nov; `docs/0.158/BRIEF_0158_C.md`):** fixes from the 0.158.7 diagnostics (two crashes,
the hidden grid stealing focus, scans failing at the lock, the Put.io delete, TV posters, TMDB TV where-to-watch,
freezes), the Settings Backup bug, the refined library pages, Home, Details (with the next-episode label), Player and
Search, the app-wide pieces, NOVA's eleven catch-up items (+ one since), the diagnostics upgrade. Files and Settings
designs wait for their reviews.
**Signed 26 Nov: 0.158.9** (`docs/0.158/REPORT_0158_C.md`). Built: every diagnostics fix, the Backup bug, the
next-episode label, Home's one-button hero, search history settings, no Phone key, five NOVA items, the diagnostics
upgrade, and some player, Search and library fixes. **Still to build from part C** (the report's "Not built" list):
most of the Home, Details, Player and Search redesigns (shared hero and row, Customise Home, Search landing cards,
player lists and title block), the library toolbar redraws, the app-wide check, six NOVA items.

All the planned redesigns except Settings, then a bug-fixing phase on a settled design (owner, 18 Nov). Each page
gets its page sheet before coding (CLAUDE.md, Definition of done).

### Redesigns

- Library pages (posters, Filters, Sort, Columns, list view, Customise page, empty pages, + page, episode counts;
  the stats row goes)
- Home (hero, caption-box rows, Customise Home; the Home-to-Details glide)
- Search (library first, On your services, recent searches)
- Next episode on the hero and Details' Status (owner, 25 Nov; with Details, before its coding; label above the logo)
- Connections grouped by server: one connection per server and login, its folders inside; one scan button per server
- **One side margin (owner, 18 Nov):** every page except Home lines up with the top bar's own edges: the clock's right
  edge on the right, the first word's box on the left. Library pages, Files, Search and Settings use it for their
  content, the toolbar's dividing line and the artwork. Today: top bar 26 units (about 52 px at 1080p), library pages
  28 (a few pixels in), Files 48 (about 40 px further in). Home keeps no margin so its rows run off the edge
- **Top bar (approved by the owner, 18 Nov; a trial before tabs elsewhere follow):** SUPERNOVA removed from the top left (separately
  from users and tags), places shift left. **Media pages open as focus lands on them** (Home, Movies, TV Shows, your
  own pages); **tools need OK** (Files, Search, Settings). Three looks, as on the Shield's home screen: plain word;
  white box with black text = focus; **soft grey box with a faded word = the open page while focus is below** (or
  while focus is elsewhere in the bar). No underlines in the top bar. Tabs on Details and Files stay as they are
  until the bar has proven itself. Mock-up `files-review-0157-1/08`. The freed space leaves room for more library
  pages. Coding settles loading (outline at once, artwork once you stop) and the exact shade.
  Also (owner, 18 Nov): **one font for the whole bar** — the clock is drawn in the light weight ("sans-serif-light"
  in `TopNavigation`) while the places are regular, which is why it looks skinnier; same font, weight and size for
  every word and the clock. **Text centred on its letters:** labels are centred on the font's box (room kept for
  accents above and descenders below), so words like "Documentaries" sit low with more space above; centre them on
  the letters themselves. **Tools as words (approved 18 Nov, option A of `files-review-0157-1/09`):** Files · Search ·
  Settings, no icons, the same as the media pages.

### Also in 0.158
- Player review (the full one, skipped on 17 Nov) and its fixes; leftovers from 0.157.2's "not built" list

### Next build (owner, 20 Nov): part B's remaining items, tonight's decisions and the diagnostics upgrade
- Everything in `docs/0.158/BRIEF_0158_B.md` not yet built, the owner's notes on 0.158.3–0.158.7 and the library
  review decisions; plus the **diagnostics upgrade**: start-up time, page-switch times inside the top bar, a record of
  every NOVA leftover that runs, and a health summary at the top of each report.

### 0.158 part B (owner, 18 Nov)
- **First, the new look, so everything after it is checked on it:** the speckled background app-wide (density 20,
  `background-speckle/tv3-2`, no pane) and one shape for every small box (buttons, pills, chips, tab and top-bar
  focus: one height, 20 px corners, tighter padding; `tv3-*`). Recipe under To discuss › Background speckle.
- Titles (approved 18 Nov): the logo placement fix and the house style A (with C's colon split) for titles
  without a logo (RULES §19).
- **A look sweep once the background is in:** render every page on it and fix what it changes (faint row lines,
  grey second lines, the open-page grey box, outlined pills and chips at rest, "Unknown", panels now lighter than
  the page, the keyboard's keys, loading placeholders, disabled rows). Only what fails gets changed. The Playback
  Settings panel colour (P6/PS10) is judged in this sweep (owner, 18 Nov).
- **Text centred on its letters in every box** (the 0.158 top bar fix, applied to every button, pill, chip and tab
  with the new shape; owner's "TV Shows sat low", 16 Nov). The shape alone doesn't fix it.
- **Panel shade on the speckle (owner to pick, 19 Nov):** panels nearly match the darker page. Mock-ups
  `background-speckle/tv4-A` (today, `#16181C` 90%), `tv4-B` (`#1D2025`, solid), `tv4-C` (`#24272D`, solid); owner: B and C look alike on the TV, keep today's colour and try more opacity: `tv4-D` 95%, `tv4-E` 98% (owner: best so far), `tv4-F` 99%, `tv4-G` 100%. **Decided: today's colour at 99%** (RULES §11).
- **Back and page position** (RULES §16, 18 Nov): Back goes straight to the top bar; a page left for another one
  reopens at its top; Details → Back returns to the poster.
- Then the owner's 0.157.2 review (`docs/0.157/REVIEW_0157_2.md`), Playback Settings first.
- **Episodes** (OK plays; long-press = the More menu; deleting offers earlier episodes) and **the Settings redesign**
  (moved from 0.159 by the owner, 19 Nov: the last major redesign). Brief: `docs/0.158/BRIEF_0158_B.md`.

### Paused from part B (owner, 19 Nov), for the next version once the discussion is done
- Backup and Restore in the rows, with the Backups folder picker (reports stay in Download › Supernova)
- "Also translate other languages" (engine feature, judged on the Shield); Trakt sign-in as a side panel
- The owner's notes on 0.158.3/0.158.4 (`docs/0.158/REVIEW_0158.md`): the delete bug first, About, Home hero one
  button, Settings tab size and scroll arrows; the NOVA app-side catch-up; release notes for every APK

## 0.159 — Demolition and plumbing: NOVA clean-out, then the performance pass (owner, 3 Dec)

**Built and signed, 22 Dec (the festive run, `docs/0.159/BRIEF_FESTIVE_RUN.md`):** 0.159.4 refinement (R213–R276), 0.159.5
speed, 0.159.6 engine (FFmpeg 9.1, Dolby Vision, picture subtitles, libraries on branches of their own). What is left:
**the owner's walkthrough**, the ten-minute playback check (`docs/0.159/PLAYBACK_CHECK_0159_6.md`) and a fresh diagnostics
report, which gives the speed build's real numbers. The plans below are kept as history.

**New order (owner, 17 Dec):** 0.159.1 is coded straight after 0.158.26, in the same week, brief
`docs/0.159/BRIEF_0159_1.md`; the owner walks through both together on 0.159.1; the refinement build that was
0.158.27 becomes the next coding run's first job (with R196–R198 and the stray years); then the engine build and the
speed build, numbered in turn when they are briefed. **Weekly rhythm:** a coding run one week, the walkthrough and
refinement discussion the next. The engine's slow-playback tracing (b0a50ab) moved from 0.159.1 to the engine build
(it needs the engine rebuilt). **ChannelManager: switched off and parked in 0.159.1** (owner, 17 Dec); decided properly when Supernova's own
Shield home-screen rows are built.

**0.159.2, quick fixes (owner, 17 Dec, during the walkthrough):** the black background never reached the screen
(R200), Home's hero sits at the top on every cold start (R199, R202) and the memory trend reads nothing (R201).
Added the same evening: the age badge shows the rating only (R203), More's button outline (R205), ‹ › in the
player's panels (R206), menu group headings back to the old centred words between two lines (R204), Search's genre
and people pictures ready on opening (R207), the tab underline closer to its word (R208), the keyboard keeps what you
type with no Done (R211), Scan library's size (R210), "Log in again" instead of "file unreadable" (R212)
and the cut-off titles.
Brief `docs/0.159/BRIEF_0159_2.md`, prompt `docs/0.159/START_PROMPT_BRIEF_0159_2.md`. The engine and speed builds
are numbered after it.

**Next coding run, the refinement run (owner, 17 Dec):** the 0.159.1 walkthrough's fixes, R196–R198 and the stray
years; **item 8, the loaders batch** (with the three NOVA screens only the old home names); **four NOVA screens
deleted** (old licences, "More" settings, the help overlay, the 3D entry point); and (approved 17 Dec) the
six "needs a design" screens rewired to their approved Supernova pages and deleted; networks' TV icon (R94's logos on the polish list). **The engine build is a run of its own**
(owner, 17 Dec), after the refinement run; NOVA checked at its go-ahead. Details:
`docs/0.159/REVIEW_0159_1.md` › "Decided 17 Dec".

**Three builds, each with the owner's walkthrough (owner, 12 Dec):** **0.159.1** the rest of the clean-out (the
screens Supernova still leans on, the old show page above all, and the loaders batch; the easy part goes in
0.158.26); **0.159.2** the engine (lip sync, AC3, UTF-16 subtitles, overlay, crash fixes, FFmpeg 9.1 and the library
bundle; a full playback check on the Shield); **0.159.3** the speed pass. Kept apart so a fault can be traced to one.

**Added 15 Dec (owner approved; from the audit prompts discussion):**
- **0.159.1:** (a) **slow-work catcher**: StrictMode records file or network work on the main thread into the
  diagnostics report, so the walkthroughs of 0.159.1–0.159.2 show which screens do slow work and 0.159.3 fixes what
  was measured; (b) **memory over a long session**: memory sampled every few minutes, shown as a trend in the report;
  (c) **R194 saved passwords** (bug, first in the build): see REVISIT_LATER › Saved passwords.
- **0.160:** (d) **area-by-area code audit** with a Supernova checklist (player and engine, network shares,
  database and Continue Watching, pictures and memory, focus and navigation), one area per step, findings proven
  before fixing; (e) **garbage-data tests** (broken names, missing artwork, odd TMDB answers, a share dropping
  mid-scan; scanning cases may move to 0.159.2).
- **Clean-up (owner approved 15 Dec):** 0.159.1: remove the two unused libraries (Sentry, switched off; the
  observable-scroll library, never called); list dead code with the build's own usage report and delete from that
  list; ratchets so build and lint warnings may only go down; giant files (PlayerActivity 6,934 lines, PlayerService,
  PreviewPages, PlayerController, FilesPage) may only shrink, split along seams when a build works in them; the 21
  AsyncTask uses moved to the shared background worker with the loaders batch. **Start of 0.159.2:** the
  library patch files (about 152,000 lines) moved into proper forked branches, like aos-MediaLib.
- **Put.io account feature removed in 0.159.1 (owner, 15 Dec):** the owner no longer uses Put.io and would add it
  as an ordinary WebDAV connection. Remove `streaming/putio/` (18 files), `PutioServiceRow`, the manifest entry and
  the hooks in scanning and backup; no safeguards for old Put.io data or backups (owner: not needed). WebDAV
  untouched. Not parked: no Put.io-specific code wanted.

- **NOVA up to 6.6.15 and the engine since 4 Nov (owner approved 17 Dec; `docs/0.158/NOVA_SINCE_669.md` › "Full
  check 17 Dec"):** **Engine build (was 0.159.1, moved 17 Dec):** slow playback operations logged with their thread (aos-avos b0a50ab).
  **0.159.2:** Dolby Vision (profile 7 → 8.1, profile 5 reshaped on the GPU, HDR metadata to the
  TV, 8-bit SDR surface; needs libdovi); subtitles (SAMI parsing, projector-mode and 4:3 PGS placement, VobSub
  proportions, picture-subtitle size and position with Brief B item 10's rows, identical subtitles listed once,
  redrawn after the surface resizes); the audio-route crash on close (MediaLib 940df10); the active audio sink (the
  engine half of the compressed-audio event); seek frames shown at once while scrubbing (3697940: the main picture;
  check whether our Video-frames thumbnails gain from it); the audio delay picker's real limit (7f583da).
  **0.159.3:** metadata scans stop retrying once the reader has gone, paged by file (MediaLib 4c516d6).
  Not wanted: the movie year in the player (owner, 17 Dec). The small app fixes went into Brief H item 41b.

<!-- heading kept below for history -->
### Earlier plan — [the clean-out was first brought forward to the 0.158 run, 27 Nov: BRIEF_0158_C item 14; its remaining batches moved back here, 3 Dec]

**Order like building a house (owner, 3 Dec):** knock out the old walls first (clean-out), then plumbing and wiring
(speed, connections, NOVA's engine fixes), then the snagging list (bug hunt), then the final clean (spring clean).
Clean out first so nothing is tuned or fixed in code about to go: the 3 Dec diagnostics showed 10 old NOVA screens
still running, the worst for slow frames among them (TvshowActivity, 18.5 %). Before 0.159: the refinement pass from
the owner's Shield check of 0.158 (stability first).
**Owner's walkthrough every version (owner, 3 Dec):** after each version is signed the owner walks through it on the
Shield; the bugs found are fixed along the way, in the next build, ahead of new items.
1. **NOVA clean-out:** the remaining batches, the lock test and the measurements (map and batches 1–2 done in 0.158).
   **NOVA's old channel code (owner, 12 Dec):** `ChannelManager` still publishes rows to the Shield home screen and
   can open old screens (`TvshowActivity`). Either switch it off until "Supernova on the Shield's home screen" is
   built, or make every press open Supernova's own Details; Claude recommends off (no half-built feature), the owner
   decides when the 0.159.1 brief is written.
   **Plus a loaders batch (owner, 6 Dec, after R19):** NOVA's screen loaders (`VideoLoader`, `EpisodesLoader` and
   the rest) that Supernova code still borrows to read the library are replaced by plain database reads of its own;
   a test fails the build if a loader is ever built off the main thread. One clean way of reading the library, the
   same root as the search index (R11) and the one library copy kept in memory (R18); if those land in 0.158.21,
   this batch finishes the job.
2. **Performance pass,** measured on the slimmer app: faster everywhere (P42), faster playback start (P48), one shared
   connection pool (P49), the rest of the cheap diagnostics (P50). If the 0.158 SFTP fix (P54) already reworks the
   connection code, P48/P49 may come forward.
3. Candidates to fold into the performance pass (Claude's suggestions, owner 3 Dec; REVISIT_LATER): fall back to
   another copy when a source doesn't answer, read-ahead for network playback, a connection check with a speed test,
   one-press diagnostics delivery. Decide when 0.159 is planned.
4. The owner's walkthrough of 0.159; its bugs fixed in 0.160's first build.

## 0.160 — Fittings, snagging and the final clean (owner, 3 Dec)

**Built and signed, 22 Dec:** 0.160.1, items 4 and 5 (16 faults fixed, `docs/0.160/AUDIT.md`), and 0.160.2: item 3, studio
and network logos, subtitles for the hard of hearing and Hide spoilers. **Next:** the owner's walkthrough (item 6) and its
fixes with item 1's; then the polish build (`docs/POLISH_AFTER_0160.md`, empty now), onboarding, and the owner's fresh
install and restore test.

1. Fixes from the owner's 0.159 walkthrough, first.
2. [**Moved to Brief H, 0.158.26 (owner, 12 Dec):** every relevant NOVA change except the engine, Trakt and the watch-history store included; the engine changes (lip sync, AC3, UTF-16 subtitles, crash fixes, library bundle) are their own build straight after, i.e. 0.159's plumbing. Only changes NOVA makes after 12 Dec are left for here.] [The five most relevant, with NOVA's changes since 6.6.9, moved to the next run, 0.158.21–0.158.23 (owner, 6 Dec); the rest stays here: `docs/0.158/NOVA_SINCE_669.md`] **NOVA 6.6.6–6.6.9 catch-up** (BRIEF_0158_C item 17), all but N3: TMDB reliability, plot and artwork on rescrape,
   watched-status order, Trakt (stop at the credits, sign-outs, list IDs), credit markers, AC3 recoding, A/V sync
   drift, notification sounds, HDMI refresh changes, % in file names, IPv6 and long host names, same-title episode
   matches, local import notifications. First check NOVA for newer releases (CLAUDE.md).
   **NOVA's newest releases (Dec 2026, incl. FFmpeg and other library updates): held until the 0.158.21–0.158.24
   run is done (owner, 9 Dec); then checked and planned, here or in their own build.**
3. P47's subtitle listing for network folders: back on in 0.160.2, one listing per folder, never while a video plays.
4. **Bug hunt (P43),** over everything, after the clean-out, speed work and NOVA fixes. **Order confirmed (owner, 10 Dec): last, in
   0.160**, not before the performance pass as first noted on 30 Nov, so it hunts the finished code.
5. **Library spring clean (P51),** last.
6. The owner's walkthrough of 0.160.

### Earlier 0.159 notes

- **[Moved to 0.158 part C, 26 Nov]** **Diagnostics record why, not just what (owner, 26 Nov; after the Put.io delete failed six times with no reason):**
  every failure event carries its reason: the error, the step (connecting, listing, deleting…), the kind of source,
  and the server's answer (status code and message). A test fails the build if any failure is recorded without one.
  Where the reason truly isn't known, the report says so and records what was attempted, how long it waited and the
  last thing that worked. The report summary lists top reasons ("Delete failed ×6: Put.io refused (403)").

- Remove NOVA's leftover screens and code batch by batch: pin the `try_new_ui` switch to Supernova's path, list every
  NOVA screen and what reaches it, rewrite the few live pieces Supernova still borrows, delete in batches, each with a
  full build, tests and a Shield check. The playback engine and network-share code stay (engine catch-up is separate).
- Lock it: the no-old-screens test covers the whole app; a test fails if a NOVA overlay or layout appears on a
  Supernova page.
- Measured: diagnostics baseline before (from the next build's upgraded reports), compared after each batch (memory,
  start-up, page switches, stutters, freezes, focus anomalies, which leftovers ran).
- Walkthroughs on the Shield of the pages not yet reviewed wait until after this; design reviews carry on meanwhile.
- [Moved to 0.158 part B, 19 Nov] Settings. [Onboarding moved to Undecided › Ready, 20 Nov]

## Next refinement build: 0.162.1, after the 0.161 walkthrough (owner, 24 Dec 2026; brief `docs/0.162/BRIEF_0162.md`, 29 Dec)

**Signed, 31 Dec 2026 (0.162.1, code 1622).** Everything below is built, check 4's causes included; what is proven and what
isn't is in `docs/0.162/DONE_CHECKLIST.md`. Next: the owner's walkthrough (`docs/0.162/WALKTHROUGH_0162_1.md`).
**Then 0.162.2, signed 1 Jan 2027** (code 1623): the audit's second opinion (check 14), 19 faults put right, and #343, sorting off the
screen's thread (`docs/0.162/BRIEF_0162_2.md`). The audit is closed with it.
**For the build after it:** what the walkthrough finds; NOVA 6.6.17 once it is out (the display mode fix first).
**0.163.1, signed 2 Jan 2027 (code 1631; `docs/0.163/BRIEF_0163_1.md`):** fixes from the inspector and the walkthrough
first, then every drawn feature, approved ahead of the owner's close look: Seerr, Sonarr and Radarr; Discover and request;
Space saver and telling Radarr / Sonarr; Worth a Better Copy; Finer settings with subtitle presets; Rate it; Night mode;
your own library pages; Surprise me, the Home rows, What did they say?, Playing at its best?. Not built: picture in
picture, themes, in-app updates, content warnings (parked), Jellyfin, anime.
**Ready, not started (owner, 31 Dec):** the test expansion, 80 checks GitHub runs on every build, reports only
(`docs/testing/TEST_EXPANSION_BRIEF.md`). Runs beside the owner's walkthrough of 0.162.2; both lists merge into one fix build.

The build that follows the owner's walkthrough of 0.161.x (weekly rhythm: walkthrough week first, then this coding
run). **Scope confirmed (owner, 27 Dec 2026): every bug and refinement the walkthrough finds goes into this one build
(all issues raised from #289 on, plus anything still to come from the remaining pages), together with the audit's
check 4 (speed) as its last step. Check 14 (second opinion) is left out.** Holds the walkthrough's bugs first, then:
- **A connection's folders as rows of their own** (#212, R378; found by the deep audit's check 20). Approved 4 Dec
  (`docs/design/pages/FILES.md`, drawings `refine-0158-19/tv/05`–`07`): each folder of a connection gets its own row
  with Change and Remove, plus Add a folder, so a second folder on the same server no longer needs a second
  connection. Put off in 0.158.19 and forgotten; the form still has one Folder box. Read against RULES.md before
  building (redraw only if a rule has changed since 4 Dec).
- **Transfers: a changed destination follows copies already under way** (owner, 25 Dec; tried on 0.161.1). When a folder
  under Files › Transfers › Where copies go is changed while copies wait, run or are paused, ask once: "Send the
  n copies in progress to the new folder too?" **Yes · No, just new copies**. Yes: unfinished copies finish there;
  finished-but-not-yet-moved ones are renamed (same drive) or copied, checked and then removed (another drive). Only
  Supernova's own copy is touched, never the server's. Draw the question first (TRANSFERS.md).
- **Transfers: switching on "Remove the network copy" offers the copies already done** (owner, 25 Dec): ask once
  "Also remove the network copies of the n videos already copied and checked?" **Yes · No, just new copies**. Only
  copies that are complete, checked and matched qualify, as for new ones; the warning names how many and from where.
- **Add a Trakt list: the "On your services" row** (owner, 25 Dec, screenshots 001016, 002046; #274): the label rides
  about 14 px (1080p) above its icon and the count sits apart on the right. One label and value row, all on one
  line; "Choose a list first" before a list is chosen. **Approved 25 Dec.**
- **Add a Trakt list: a list icon on every list, the tick only on the chosen one, on the right** (#276). **Approved 25 Dec.**
- **Settings › Diagnostics › Test streaming links** (owner, 25 Dec): list only the services the owner has chosen, each
  with its logo, as everywhere else (R154 tool, 0.158.26).
- **Long-press menus: the Tags row on one line** (owner, 25 Dec, screenshots 002527, 002538; #278): it is about 107 px
  tall against 73 px for the others. "Tags" left, its value right in the quieter style, then ›. **Approved 25 Dec**
  (mock-up `docs/design/proposals/tags-row-278/278-tags-row.png`, picture 2; tags cut short with … as picture 3).
- **Menus: group headings closer to their own items** (#279): about twice the gap above as below, in every menu and
  side panel (one shared heading piece). **Approved 25 Dec.**
- **Transfers: finished copies** (owner, 25 Dec; #280): Remove from list on a finished row, and a setting "Clear finished
  copies after" (1 day · 7 days · 30 days · Never; default 7 days) under How copies run. The files stay. **Approved 25 Dec, no mock-up needed.**
- **Studio / Network logos centred and evened out** (owner, 25 Dec, screenshots 004427, 004449; #281): each logo centred
  in one box, fitted by width or height, the fallback icon in the same box, a steady gap before the name. **Approved 25 Dec.**
- **Player, from the walkthrough (25 Dec):** #289 Download subtitles in the panel's place and width (approved) · #290
  the shadow drawn soft as designed, not a solid slab (owner: keep the design) · #291 list titles and equal padding
  (approved) · #292 Chapters/Episodes tabs sometimes missing · #293 chapter pictures · #294 logo on Preparing
  playback · #295 Episodes strip · #296 hide settings the device can't do (approved) · #297 panel clear of clock and cog · #298 panel turns see-through behind a list. · #300 crash after downloading a subtitle (scan lock) · #301 the Subtitles switch finds the best match by itself (owner's decision) · #302 a downloaded subtitle shows the sparkle, not its flag · #303 Skip button too big, jumps, can.t be reached · #304 More menu: Restart for an episode · #305 Fix match shows NOVA.s old progress box · #306 a crackle when changing Audio boost · #307 Watch-without pop-up spacing · Search: #308 owner icon · #309 whole rows only · #310 streaming list moves up · #311 also spotted (approved) · #312 diagnostics judge the player at 60 Hz after the TV switches · #313 scheduled SFTP scan fails · #314 copies pause for scans and arrive unmatched · #315 versions menu: say where each copy is · #316 Tags list: suggested tags, tick as many as you like · #317 Details tab nudges up on Down · #318 Details tab also spotted (approved) · #319 Episodes tab nudges up · #320 same gaps on all tabs, no cut rows, card captions (approved) · #321 open tab as a grey box, no underline (owner) · #322 focused rows: bar and second lines to dark ink · #323 Include adds in one press · #324 scan status contradicts the top-bar icon · #325 Settings headings closer to their rows (#322–#325 approved) · #326 connection Test: "0 videos" for subfolders, off not mentioned (approved) · #327 Transfers pill jumps on focus · #328 wrong-port message (approved) · #329 Copy to this device from posters and Details (owner) · #330 notices: Undo cut, blank button, raw name · #331 held-row menu width, More button · #332 folder picker opens straight away (#329, #331, #332 approved) · Diagnostics 29 Dec: #333 Home reads the library again and again · #334 Settings slow frames · #335 scan repeats itself · #336 artwork failure reasons · #337 focus lost on Files · #338 six diagnostics improvements (approved)
- **Home, from the walkthrough (25 Dec):** #299 holding Right through the heroes makes the hero jump up and down.
- **The audit's loose ends** (owner, 25 Dec; `docs/0.160/DEEP_AUDIT.md` › Loose ends): Network options shows the newer SFTP
  and SMB methods as on before they were ever set (the library reads them as off); the subtitle sample in Settings shows
  the chosen font; tests for R371 (Settings and Search in Fix match) and for Search after a title is marked or removed; a
  real 0.159.3 backup restored on the new code. Listed as "can't test here": R350 against the real TMDB, deleting on a
  real Windows share (R396).
- **Last step of this build (owner, 25 Dec; confirmed 27 Dec):** the audit's check 4 (speed),
  with its one finding so far (Files › This Device opens in 425 ms, 650 ms with 10,000 films; limit 400). Check 14
  (second opinion) followed in 0.162.2.
- **Connection folders (#212):** no design work needed: FILES.md P61 and drawings `refine-0158-19/tv/05`–`07` (approved 4 Dec);
  brief notes in `BRIEF_FESTIVE_RUN.md` › 0.161.3 (held).
- Each mock-up folder's changes once the owner gives that folder its go-ahead (DISCUSSION_HANDOVER.md, 23 Dec).

## Parked

Ideas kept for later (details in `docs/REVISIT_LATER.md`). "Park that" adds here.

### To discuss

- [Settled 19 Nov: every APK gets its own notes and What's New entry, CLAUDE.md] Release notes
- **[Built, 0.163.1, signed 2 Jan 2027]** Discover and request: Seerr from Search, TV gaps, collections, Discover on Search, person pages, Coming to Your Library (Sonarr), Settings › Services › Requests
- Coming to your library (Sonarr's calendar on Home), Arriving now (download progress), Space saver (remove watched,
  quota shown) (30 Nov; with Seerr)
- Night mode / clearer dialogue; Rate it when it ends (Trakt) (30 Nov)
- Jellyfin and the *arr apps: delete through Sonarr / Radarr, watched state with Jellyfin (30 Nov; low priority)
- **[Built, 0.163.1, signed 2 Jan 2027]** From the AI lists: Surprise me and Something for Tonight rows; "What did they say?"; Worth upgrading (Library Care, via Radarr/Sonarr); Playing at its best panel. (Gentler HDR subtitles is F15 below.)
- **[Built, 0.163.1, signed 2 Jan 2027]** Finer settings, compared with Plozz, Infuse, Kodi and Just Player
- **The signed download named after its version** (owner, 24 Dec): the zip is still `supernova-0157-signed-qa` (the
  signing workflow's name since 0.157); the APK inside is right. Rename the artifact to the version, outside a signing run
- **Telling NOVA about faults in its code** (owner, 24 Dec; after the deep audit): list the audit's faults that sit in
  code inherited from NOVA (e.g. R390, R391, R392, probably R405), check each against NOVA's current code, draft a
  plain report per fault; the owner decides which to send (`REVISIT_LATER.md`)

### Planned

- [Built in 0.159.6, the engine build, 22 Dec] Newer NOVA engine stack
- Make the repository private; private Releases page
- “Going public” checklist (history, titles, privacy, diagnostics cut back)
- Supernova’s own TMDB key

### Parked by you

- **Google developer verification for sideloading: look into before the 2027 worldwide rollout** (15 Dec)
- Updates through Obtainium (publish APKs as GitHub Releases) · in-app update check after 0.160
- [Approved for building 22 Dec: under Ready] Supernova screensaver
- Picture in picture could return
- Documentation website
- Built-in OMDb key (ratings without your own key)
- [In Discover and request, drawn 22 Dec] Discovery / Coming Soon in Search

### Old ideas (concept only)

- [Approved for building 22 Dec: under Ready] Launcher channels on the home screen
- [Replaced by users and tags, 2 Dec: now under Ready, `USERS_TAGS.md`] Profiles
- [In Discover and request, drawn 22 Dec] Person pages
- More than one custom library page
- Anime metadata
- Subtitle presets
- Trakt reviews and social
- AI features
- Themes
- Content warnings at playback start
- Automatic Google Drive delivery

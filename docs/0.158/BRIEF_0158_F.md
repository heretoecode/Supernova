# Brief 0.158.21–0.158.24: four steps, one signed APK each (owner, 7 Dec 2026)

Written from `NEXT_RUN_PLAN.md`, `REVIEW_0158_20.md` (every R and P number below is a section there unless another
file is named) and `NOVA_SINCE_669.md`. Follow CLAUDE.md throughout: Definition of done (every item a line in
`DONE_CHECKLIST.md` with a test that failed before and passes after, and a render **beside its approved mock-up**
for every visual item, rendered at the Shield's real size and density), "not proven" items never stop the run,
release notes and What's New for every APK, `main` and the README forward at every signing, a walkthrough list
after every signing.

## How this run works (CLAUDE.md › Working unattended › "Steps, one APK each")
- Four steps, each ends in its own signed APK: **0.158.21 (code 1601), 0.158.22 (1602), 0.158.23 (1603),
  0.158.24 (1604)**.
- Per step: build everything in that step → conformance → fix what fails → sign (standing approval). While a run
  goes, **only watch it (background watcher) and fix that step's failures; start nothing from the next step.**
- Once signed: push; release notes and What's New entry; walkthrough list; `main` and README forward; then **stop**
  with one short message (the APK and where it is, what the step built, what the next step holds). No `send_later`.
  The owner answers **"continue"** or **"stop"** ("stop": write the not-built list and the final report, end).
- Don't stop for questions inside a step: use the rules and page sheets, list judgement calls in
  `JUDGEMENT_CALLS_0158_F.md`.
- Usage limit hit mid-step: `send_later` just after the reset, naming the step and the next item.

## Before step 1
1. Merge `claude/stability-polish-planning-fbm9ta` (all planning since 0.158.20) into the working branch
   `claude/supernova-github-access-yfhe89`.
2. **Diagnostics:** read the report the owner attaches to the starting message (if none, ask once, then carry on).
   Write `DIAGNOSTICS_0158_20.md`: faults, slowness, memory, focus slips, NOVA pieces that ran, each with a fix,
   ending with what the owner did not see. Faults it shows that fit a step go into that step; anything new and
   large goes to the not-built list. Already known from the 7 Dec report: tv → Files 10.5 s once; This Device
   10.9 s once; 51 focus slips; 25 player errors "file unreadable network"; slow frames on Details 31.8 % and the
   old TvshowActivity 18.5 %; NOVA pieces still opening (SubtitlesDownloaderActivity2, TvshowActivity,
   VideoSettingsActivity).
3. NOVA is already checked (`NOVA_SINCE_669.md`): no new catch-up needed. **NOVA's newest releases (Dec 2026, incl.
   the FFmpeg and other library updates) are not in this run (owner, 9 Dec):** they wait until this plan is done.

## Step 1 → 0.158.21: crashes and walkthrough bugs, then Settings
Bugs first (the owner's rule), in this order:
1. **R17** Search crash: null name in the results sort. Missing name sorts as ""; the search worker never ends the app.
2. **R19** Delete all episode files crash: the warning check uses a plain database query, not `EpisodesLoader` off
   the main thread; any delete failure shows a message, never a crash. Check every loader built off the main thread
   (search, Library Care, self-repair).
3. **R20** the freeze after a local scan (native memory ~1.2 GB): free what the import holds; scans only in the
   scanner process; start-up scan follows the 6-hour rule and is incremental; **the local import reads only the
   added folders, only videos and companion files, only what changed**; excluded folders never read; check Files ›
   This Device doesn't rely on the full copy; memory over 800 MB becomes an incident. Tests as in R20.
4. **R21** redactor regex compiled once, recording off the main thread. **R22** one shared date formatter in
   `LibraryPageModel`.
5. **R26** Home hero: Left / Right on More must keep focus on More (the hero card is rebound in place, never removes
   the focused button); `focus_lost` diagnostics event. Test: Left ×5, Right ×5, focus on `hero:info` each time.
6. **R25** Undo notice: buttons measured first, never shrink; the title shortened with "…"; up to 90 % width.
   Test with a 60-character title (both buttons whole).

Then **Settings** (the owner has waited longest for it):
7. Settings to `docs/design/pages/SETTINGS.md` and `settings-v3/tv/01`–`20`, **every tab and every panel rendered
   beside its mock-up** (P79–P82). The old NOVA `VideoSettingsActivity` / `PrefsFragment` never open from it
   (add them to the no-old-screens test).
8. **Scanning rules** (approved 4 Dec, `scanning-rules/tv/01`–`04`, `REVIEW_0158_19.md`): Settings › Library ›
   Finding Videos (Look for new videos, Watch this device, Skip small files, Skip folders named with Common Names
   and Your Names), each connection's **Look for videos**. The scanner obeys every rule (tests).

## Step 2 → 0.158.22: speed and the rest of the 0.158.20 bugs
**First, before anything else in step 2 (owner, 9 Dec; carried over from step 1, passed on by the discussion
session):**
- **0a. The Settings panels not yet built or rendered to their mock-ups:** OpenSubtitles (`settings-v3/tv/05b`,
  `05c`), In This Backup and Restore progress (`14b`, `15`), Credits and licences (`18`, `18b`, `19`, `19b`), Add a
  name (`scanning-rules/tv/03`). Each built to its mock-up (SETTINGS.md) and proved with a render beside the mock-up
  at the Shield's size, as for the tabs.
- **0b. The R19 follow-up:** every place that builds a NOVA loader off the main thread (Library Care, self-repair,
  search and any other) uses a plain database read instead; a failure there never ends the app. A test fails if a
  loader is built off the main thread.

Speed:
1. **R11** search index (one cleaned text per title, stored), instant library results, online results after with
   time limits, per-stage timings. Tests as in R11.
2. **R18** one library copy in memory, refreshed only on change; never two reads at once.
3. **R24** posters: card-sized copies, load the next rows ahead, a ~64 MB poster cache, fade only when late,
   recovered posters saved for good. Test: scroll 2,000 titles row by row, no card reaches the screen empty after
   the first screen.
4. **P113** behind the top bar on Android 11: a deeper charcoal fade (no live blur on the Shield).
Home, Details, Search:
5. **P97** hero pill fills (the dots view stays in place; Home's clock drives the fill).
6. **P102** Details from the hero draws its artwork in the first frame. **P103** one age rating everywhere.
7. **Details' top bar marks where you came from** (RULES §2, 6 Dec).
8. **P107** Search's right column level with the search box.
The player:
9. **P105** seek box: the Video frames / Chapter picture above the time inside the box, only when ready, never
   clipped. Plus the small items under "Screenshots 21:11": time as "7:41 / 46:30 · Ends 21:50", seek box without
   the leading hour under an hour; check the player's title block shows the episode name and facts line.
10. **P106** age badge first on one line. **P110** the Preparing playback title block as approved (sizes, shadow,
    corner shade, logo above the shade), same on the player.
11. **P99** Playback Settings name and value on one centre line (render at the Shield's size). **P101** focused
    menu text and icon black. **P100 / P104** Download subtitles to `refine-0158-19/tv/04`: no stray window first,
    one-line Language row, normal-height result rows. Then retire `SubtitlesDownloaderActivity2` from this path.
12. **P111** one clock component (top bar and player: same weight, size, colour and place, RULES §2).
Files and the rest:
13. **P108** Videos only / All files: fixed width, film-strip and stacked-files icons.
14. **P109** headings come back into view (RULES §16, approved 7 Dec): one shared piece, every page.
15. **P98** backup icon and padding in the Restore list. **R14** the empty folder record tidied.
16. **P114** network device names (`network-names/01`, approved 7 Dec; FILES.md).
17. Self-repair never holds up Files (low priority, never while Files is on screen); backup written once; the
    Connections focus slips (and the 51 slips in the 7 Dec report).
18. **R23** a cold start opens Home at its top.

## Step 3 → 0.158.23: connections and NOVA
1. **NOVA's five** (`NOVA_SINCE_669.md`): keep indexed titles when a source doesn't answer; jsch 2.28.9; TMDB
   rescrape reliability; the same-title episode guard; watched at the credits.
2. **P54c** SFTP connections open properly.
3. **J2 and P94** Play which copy and the connection's Top Folders page (`versions-and-folders/tv/01`–`06`,
   approved 6 Dec as drawn, Exclude).
4. **N3** USB drives' library after the Shield wakes.
5. **Stream buffer** stepper (`settings-v3/tv/20`, SETTINGS.md).
6. **Connection scans read only changed folders** (NEXT_RUN_PLAN Step 3). Test: a second scan of an unchanged
   2,000-title connection reads no files.

**Added 10 Dec (owner's decisions, passed on by the discussion session; full text with measurements in
`REVIEW_0158_24.md` and `DIAGNOSTICS_0158_21.md`):** run straight on through steps 3 and 4 without waiting for
"continue" (a short message at each signing); stop after 0.158.24 is signed. Step 3 also holds:

- **R27** one shared tab row on Files, Settings, Details and Search: Files' words and icons, the 52 px box with
  20 px corners, centred about 130 px down, the line under it. Test: Files' and Settings' rows measure the same.
- **R28** Settings section headings white, 32 px, medium (RULES §5). **R29** General: sliders icon; Resume: the
  resume arrow. **R30** "5 s" reads "5 seconds". **R31** row names regular, values a little bolder; second lines
  worded as `settings-v3`, no full stops; Start a little earlier gets its second line back. **R32** an off switch is
  a dim knob on a dark track.
- **R33** Scan library: ⟳ pinned at the right margin, words growing leftwards, steps name the source with a
  percentage. **R34** the clock on Files the same white as Settings (check P111).
- **P115** USB drives "<label> · <model>", sorted by name ignoring case; Internal storage's second line starts
  "This device ·", with its own icon.
- **R35** the start-up import still read 97,068 rows on internal storage plus two USB drives: find why, log which
  storages and folders it reads and why, test on that layout; sample memory on going to the background and after each
  import. **R36** self-repair removes records of connections that no longer exist (old WebDAV, a hidden second SFTP),
  their copies and scans; a delete only tries existing connections, and no error when the file itself was deleted.
  **R37** Left on a Connections row's first button stays put; Up into the tabs lands on the open tab.
  **R38** log startup_ready and startup_focus_ready again. **P116** (may go with step 4) a slip is focus moving with
  no key press in about the last 300 ms, or into the top bar unasked.

Not in this run: the other notes in `REVIEW_0158_24.md` wait for the fix brief before 0.159.

## Step 4 → 0.158.24: diagnostics that find the faults
Items 1–14 under "Diagnostics improvements" and "A week without reporting" in `REVIEW_0158_20.md`: this report's
window only, crashes first with the last ten actions, R8 mapping files kept, step timings, overlaps and repeats,
less noise, the hero line, spot-checks for promised fixes, keep the whole week or two (~100 MB cap, period
covered), frustration signals, measured looks with screen outlines, playback quality, Mark this moment, the reading
scripts in `tools/diagnostics/`.

## At the end (after "stop", or after step 4)
The not-built list, the final report (`REPORT_0158_F.md`), PROJECT_STATUS.md, ROADMAP.md (send it to the owner),
the affected Issues; everything pushed.

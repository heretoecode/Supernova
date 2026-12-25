# Brief: the festive run, four builds in steps (owner, 19 Dec 2026)

**Order changed (owner, 21 Dec 2026, evening; replaces the earlier 21 Dec wording and overrides the order, the
version numbers and every "Stop" below).** Build in this order, **with no stops at all**:
**step 1 (0.159.4, refinement) → step 3 (0.159.5, speed) → step 2 (0.159.6, engine) → step 4 (0.160.1).**
- The owner raised the thinking level for the whole run (21 Dec), so nothing waits for them.
- After each step is signed and its paperwork done, post one short line (what was built, run numbers, where the APK
  is, anything not proven) and **carry straight on** with the next step's NOVA check and items. Each later NOVA
  check covers only what is new since the last one.
- **Never idle while a run goes (owner, 21 Dec; replaces "only watch it" in "How the run goes" › 3).** While
  conformance or signing runs, start the next step **locally**: its NOVA check, reading the reports and measuring,
  then coding and local tests, on a local branch or uncommitted, **never pushed to the working branch until the
  current step is signed** (signing refuses if anything but `docs/` changed after conformance). When the watcher
  wakes you, the current step comes first: fix its failures on the working branch, re-run, sign, paperwork; then
  bring the next step's local work onto the branch and carry on. Never dispatch a second conformance while one runs
  (a new dispatch cancels the old one).
- Stop only at the very end, after 0.160.1 is signed: then the final report ("At the very end").
- An hourly scheduled nudge from the owner restarts the run if it stops (usage limit or anything else): on it, git
  pull, re-read this block and carry on from where you left off.
- Step 3 now comes before the engine: its "faster playback start" number is measured on the old engine, so step 4
  re-measures playback start after the engine build and records both numbers in its done checklist.
- R270's main-thread artwork work, if moved out of step 1, goes to step 3 as before (now the very next build).

**Ready (owner's go-ahead, 20 Dec 2026).** The owner chose to start before finishing the 0.159.2 walkthrough: done
were Preparing playback, the player, Details, Home and Customise Home, your own page's Customise page and Settings ›
About. Movies and TV Shows, Search, Files and the rest of Settings were not walked through; what the owner finds there
later goes into the next build after this run. Diagnostics: the report of 19 Dec 23:39 is read
(`DIAGNOSTICS_0159_2.md`); 0.159.3 was installed only just before the run, so no newer report is needed (if the owner
sends one mid-run, read it at the start of the next step and add its faults there).

Follow CLAUDE.md throughout: RULES.md and the page sheets first; Definition of done (every item a line in
`docs/0.159/DONE_CHECKLIST.md`, or `docs/0.160/DONE_CHECKLIST.md` for step 4, under its version, with a test that
failed before and passes after and a render where anything visible moves; "not proven" never stops the run);
made-up names in tests and renders; no personal details; push after each finished item.

## How the run goes (owner, 19 Dec; overrides CLAUDE.md's "Steps with build-ready pauses" for this run)

Four steps, each a **full, complete build**. For every step, in order:
1. **NOVA check.** Look at NOVA Video Player (releases and unreleased commits in the app, aos-MediaLib, aos-avos and
   their siblings) since the last catch-up; record the commit reached in `docs/0.159/NOVA_CHECKS.md` (started 19 Dec, up to 6.6.16, with
   its recommendations: step 1 takes three, step 2 the file-descriptor pair; the last full check was 17 Dec, up to 6.6.15: `docs/0.158/NOVA_SINCE_669.md`). Bring in the few most
   useful, small, relevant changes with this step; the owner's go-ahead for the run is the approval. Native library
   changes (FFmpeg and the like) go in step 2. Anything large, risky or that changes how a page looks: list it, don't
   build it. Over Christmas "nothing new" is a fine answer. How: `gh api` is refused for NOVA's repositories in these
   sessions; a shallow `git clone --bare --filter=blob:none --shallow-since=<last check>` of each public repository
   works (default branch `v6.6`).
2. **Code** the step's items, one page or area at a time, pushing as each is done.
3. **Conformance** (`.github/workflows/supernova-0157-conformance.yml`) on the finished source; fix what fails. While
   it runs, only watch it (background watcher) and fix this step's failures: start nothing from the next step.
4. **Sign** (standing approval, `supernova-0157-qa.yml` with the green run's id). Signing stamps the exact tested APK
   and refuses if anything but `docs/` changed after conformance, so the What's New entry
   (`assets/foundation/release-history.json`) and the version number go in **before** conformance, as 0.159.2 did.
5. **Paperwork:** the version's own section in its `RELEASE_NOTES.md` (with "From NOVA: taken / left, and why"), its
   dated What's New entry, its judgement calls, `main` brought forward to the signed source, the README's "Current
   version" line, `PROJECT_STATUS.md`. **No walkthrough list** unless the owner asks for one.
6. **Stop.** One short message: what was built, the run numbers, where the APK is, anything not proven. End the turn;
   book no `send_later`. The owner answers **"continue"** (start the next step) or asks for a walkthrough list, or
   stops.

Version numbers (after 0.159.3, the hero-and-logos build, `BRIEF_0159_3.md`): step 1 **0.159.4**, step 3
**0.159.5**, step 2 **0.159.6**, step 4 **0.160.1** (order changed 21 Dec, see the top); version codes from 1610 in turn. Items 0.159.3 built (R199/R226/
R240, R241, R243, R277) are not built again: check them off step 1's list.

If the usage limit stops the run mid-step, book a `send_later` for just after the reset naming this brief, the step
and the next item.

## Step 1 — 0.159.4, the refinement build

Owner's findings first, ahead of everything else.
1. **The 0.159.2 walkthrough:** every approved item in `docs/0.159/REVIEW_0159_2.md`: R213–R253 and R255–R268 (R245 as renamed,
   "Reset watch status"; R249 the one Year list, image 1 with icons beside From and To; R254 withdrawn; R224 option
   1; R253 one fade for Home and every library page), plus everything added from the rest of the walkthrough. Where
   an item says "test", the test is part of the item.
2. **From NOVA 6.6.16** (`docs/0.159/NOVA_CHECKS.md`): `5057d146` (player release deferred when the surface goes during
   setup), FileCoreLibrary `37ba078` (content URIs from providers that refuse) and `2825569` (no paths in those
   warnings), each with its own test. Plus anything this step's own NOVA check adds.
3. **R236 — Back in the keyboard closes the keyboard only** (left out of 0.159.3 by the owner; it is in R213–R253).
4. **The diagnostics report's faults:** `docs/0.159/DIAGNOSTICS_0159_2.md` (report of 19 Dec 23:39; R269–R277,
   R243's evidence, R197). R270's main-thread artwork work may move to step 3 if step 1 runs long. If the owner
   sends a newer report before the run, read that too.
5. **Left over from 0.159.1** (`docs/0.159/REVIEW_0159_1.md` › "Decided 17 Dec"):
   - **Item 8, the loaders batch** (`docs/0.159/BRIEF_0159_1.md` item 8): NOVA's screen loaders replaced by
     Supernova's one library read; a test fails the build if a loader is built off the main thread or a NOVA loader
     is used by Supernova code; the remaining `AsyncTask` uses move to the shared background worker. With it,
     delete `VideosByListActivity`, `LocalListingActivity`, `ExtStorageListingActivity`.
   - **Four NOVA screens deleted, no replacement:** `VideoSettingsLicencesActivity`,
     `VideoSettingsMoreLeanbackActivity` (anything still used moves into Supernova's Settings; list it in the
     judgement calls), `HelpOverlayActivity`, `MainActivityStereo`.
   - **The six old screens rewired, then deleted,** each to the approved page in the review's table
     (Fix match ×2, Find subtitles online, the subtitle wizard, the folder picker for Custom fonts folder, saved
     logins: delete). Check a sheet's job, not a class name. Add each to the "no old screens" test.
   - **Networks show the TV icon, studios the building** (R94's small part; the logos stay on the polish list).
6. **Older carry-overs** (`docs/0.158/REVIEW_0158_25.md`): R196 (don't count waits inside Android's own stop as
   freezes), R197 (automatic backups: is the switch on; if so, why none ran), R198 (re-measure TV Shows → Movies and
   "left within a second") and the stray years (some titles show their release year in or under the title although neither the folder
   nor the file name has one; the year belongs only in the facts line and the streaming results' "title · year" line,
   RULES; find where the title gets it).
7. **Docs to correct the same day:** HOME.md's Customise section (Shown On Home · Hidden, Move · Hide), RULES §14d's
   card gap (24 → 40 px, as built), LIBRARY.md's "Mark as unwatched" → R245.

## Step 2 — 0.159.6, the engine build (built third, after the stop)

From `docs/ROADMAP.md` › 0.159 and `docs/0.158/NOVA_SINCE_669.md` › "Full check 17 Dec". Uses `heretoecode/aos-MediaLib`
and the `0146`/`0156` native workflows.
1. **Library patch files into proper forked branches** (about 152,000 lines), like aos-MediaLib.
2. **The engine fixes:** lip sync, AC3, UTF-16 and the other subtitle fixes (SAMI parsing, projector-mode and 4:3
   PGS placement, VobSub proportions, picture-subtitle size and position, identical subtitles listed once, redrawn
   after the surface resizes), the overlay, the audio-route crash on close (MediaLib 940df10), the active audio sink,
   seek frames shown at once while scrubbing (3697940; check the Video-frames thumbnails too), the audio delay
   picker's real limit (7f583da).
3. **Dolby Vision** (profile 7 → 8.1, profile 5 reshaped on the GPU, HDR metadata to the TV, 8-bit SDR surface;
   needs libdovi).
4. **FFmpeg 9.1 and the library bundle,** plus any native changes from this step's NOVA check.
5. **The engine's slow-playback tracing** (aos-avos b0a50ab): slow playback operations logged with their thread.
6. Tests for each where they can run off the device; what only the Shield can prove is marked "not proven" and goes
   in the stop message as **a ten-minute playback check** for the owner (a few files, audio formats, subtitles).

## Step 3 — 0.159.5, the speed build (built second, straight after step 1)

Measured first, then fixed: start from what the slow-work catcher, the memory trend and the "Slow work on screen"
section recorded in the owner's diagnostics reports since 0.159.1, worst first.
1. Faster everywhere (P42), faster playback start (P48), one shared connection pool (P49), the rest of the cheap
   diagnostics (P50).
2. Metadata scans stop retrying once the reader has gone, paged by file (MediaLib 4c516d6).
3. The candidates in `docs/REVISIT_LATER.md` (another copy when a source doesn't answer, read-ahead for network
   playback, a connection check with a speed test, one-press diagnostics delivery): build only the ones a measurement
   shows are needed; list the rest.
4. Each speed-up proven by a before/after number in the done checklist.

## Step 4 — 0.160.1, the bug hunt and spring clean

From `docs/ROADMAP.md` (approved 15 Dec).
1. **Area-by-area code audit** with a Supernova checklist: player and engine, network shares, database and Continue
   Watching, pictures and memory, focus and navigation. One area at a time; each finding proven (a failing test)
   before it is fixed; findings listed in `docs/0.160/AUDIT.md`.
2. **Garbage-data tests:** broken names, missing artwork, odd TMDB answers, a share dropping mid-scan.
3. **Spring clean:** dead code from the build's usage report; the ratchets (warnings and giant files may only go
   down); `docs/codex/REFORMAT_QUEUE.txt` counts down where the step works.
4. New looks or wording found along the way go on `docs/POLISH_AFTER_0160.md`, not built.

## If usage remains after 0.160.1 (owner, 21 Dec 2026)

Before the final report, if the run still has usage (the 2x offer runs to 3 Jan), build these in order as
**0.160.2** (owner, 21 Dec: anything needing nothing more from the owner is approved), signed with its own release notes, What's New entry and done-checklist lines like every step:
1. **R94: studio and network logos from TMDB**, drawn white, as approved 11 Dec (`tv/03`, picture 6); the stand-in
   icons (step 1's TV icon and building) stay where TMDB has none. Take it off `docs/POLISH_AFTER_0160.md` once built.
2. **P47: subtitle listing for network folders** back on (held out in 0.158.17 until SFTP playback is sound;
   ROADMAP › 0.160 item 3). Build it only if the engine and speed steps left SFTP playback sound (tests and the
   reports say so); otherwise list it as blocked with the reason.
3. **Subtitles for the hard of hearing (SDH: Prefer · Avoid · Either) and Hide spoilers** in Settings, approved
   27 Nov (`docs/design/pages/SETTINGS.md`, mock-ups `settings-v3/tv/03`–`10`; parked until after 0.160, now
   approved by the owner for this list, 21 Dec). Build to the sheet with RULES.md as it stands now; where the 27 Nov
   drawings and today's rules differ, today's rules win: list each such difference in the judgement calls. Take them
   off `docs/REVISIT_LATER.md` once built.
4. **[Dropped 21 Dec: the discussion session redrew all three on today's rules instead; skip this item.]**
   ~~Rules check of the three Ready features, in words only~~ (no mock-ups, no code): read
   `docs/design/pages/ONBOARDING.md`, `TRAKT_ROW.md` and `USERS_TAGS.md` against `docs/design/RULES.md` as it stands
   and write every difference, screen by screen, with the proposed change, in `docs/0.160/READY_RULES_CHECK.md`
   for the owner to discuss. Nothing is redrawn until the owner has read it.

## 0.160.3, the tool-led health check (owner approved, 22 Dec 2026)

After 0.160.2, same rules (no stops, sign when green, release notes, What's New, `main` forward). 0.160.1 was people
reading code; this one lets tools do the looking. No new features, nothing the owner sees changes except as fixes.
Each finding fixed gets a test that failed before and passes after; findings too big for this build go in
`docs/0.160/HEALTH_CHECK_0160_3.md` with a proposed fix, for the owner.

1. **The app on an emulator in GitHub Actions** (a new workflow, report-only to begin with). Android TV image, the
   signed-config debug APK, a scripted walk with the remote's keys through every page in the app's order (Home,
   library pages, Details, Search, Files with each tab, Settings with each tab, the player on a short test clip), Back
   out of each. Record memory (`dumpsys meminfo`) on each page and after leaving it; run a leak finder in the debug
   build and list every object kept after its page closes. **Risk:** the native engine may have no x86 libraries; try
   an image with ARM translation or an x86_64 build of the engine; if neither works in reasonable time, mark 1–3
   "not proven" with what was tried and carry on with 4–7.
2. **Random-button stress test:** Android's `monkey` with remote keys only (D-pad, OK, Back, Menu, Play), several
   thousand presses, fixed seeds so a crash can be replayed; every crash or freeze found is fixed.
3. **Strict mode** in the debug build during 1 and 2: every disk or network read on the main thread is listed and
   moved off it (adds to R270–R274's work).
4. **Deeper code scanners** (report-only, in conformance): files, streams and database cursors left open; possible
   null crashes; threads touching views. Fix the real ones, oldest NOVA code first; counts may only go down.
5. **Database speed:** `EXPLAIN QUERY PLAN` for the queries behind Home, the library pages, Search, Files › Your
   Library and Continue Watching; add indexes where a query scans a whole table; before and after times in the
   done checklist.
6. **Artwork memory:** cap the in-memory picture cache to a share of the app's memory, sized for 4K backdrops;
   pictures decoded at the size shown, not the file's size; check Home's 396 MB peak drops.
7. **Tidy-up:** outdated libraries with known security advisories (update the safe ones; list the rest); unused
   images, layouts and code removed (the APK size before and after in the release notes).

## 0.160.4, diagnostics that see more (owner approved, 22 Dec 2026)

After 0.160.3, same rules. Nothing on screen changes; everything lands in the diagnostics report (and its tests).
Each item gets a report section or line, a test with made-up data, and a line in the done checklist.

1. **Why the app was closed:** Android's own exit records (`ApplicationExitInfo`): crash, not responding, killed for
   low memory, killed by the system, with time, page and memory at the time; the report lists each since the last
   report, including deaths the app never saw.
2. **Since last time:** the report keeps a small summary of itself; the next report opens with what got better, what
   got worse and what is new against it (cold start, page times, freezes, focus slips, memory peak, crashes).
3. **Playback per film:** decoder (hardware or software, which codec), whether the TV switched to the film's frame
   rate, whether surround sound passed straight through or was converted, sound-and-picture drift, rebuffering,
   any subtitle that failed to load; one line per play.
4. **Network per connection:** speed, response time, reconnects and errors for each source and protocol (WebDAV,
   SMB, SFTP); the base for the parked network statistics idea.
5. **USB drive health:** read speed and read errors per drive, measured lightly during normal reading (never a test
   that hammers the drive; never writes to it).
6. **The report's limits checked on the emulator** (0.160.3's run): the same limits the report uses (cold start, page
   times, freezes, memory) fail the emulator job when exceeded; report-only for the first green run, then enforcing.

**Mark a moment** is already built (P121, 11 Dec: ≡ Menu pressed three times within 1.5 s; `DiagnosticMark`); only the
Shield can confirm the press reaches Supernova (#108, not-proven).

## 0.160.5, guard rails (owner approved, 22 Dec 2026)

After 0.160.4, same rules; nothing the owner sees changes except as fixes.

1. **Screenshot tests for every page:** each page sheet's main states rendered (Robolectric or the emulator run) and
   compared with a stored approved image; a change beyond a small tolerance fails conformance. Approved images are
   updated only on purpose, with the reason in the commit.
2. **Baseline profiles:** generate a startup and scrolling profile (Home, library pages, Details, Files) on the
   emulator and ship it; cold start before and after in the done checklist (limit 4000 ms, last report 3944).
3. **Finish the reformat:** every file left in `docs/codex/REFORMAT_QUEUE.txt` brought to the house layout; the queue
   ends empty.
4. **Test coverage:** measure it (JaCoCo) in conformance; add tests where coverage is lowest and risk highest
   (player control, network shares, the database, Continue Watching); the coverage figure may only go up.

## Features built ahead (owner approved, 22 Dec 2026)

After 0.160.5. **Built on a branch of their own, `claude/features-0161`, cut from the last signed source;**
conformance green on that branch is the finish line for each; no signing per feature. **Then merged (owner, 22 Dec
2026):** see "One code base: 0.161" below. Build from the page sheet, one feature at a time, each with its done-checklist lines:

**All five approved by the owner, 22 Dec 2026, in this order** (each finished, conformance green on the branch, pushed,
before the next starts):

1. **Onboarding** — `docs/design/pages/ONBOARDING.md` (v5, redrawn 21 Dec). Issue #103.
2. **Trakt list row** — `docs/design/pages/TRAKT_ROW.md` (v4). Issue #104.
3. **Supernova screensaver** — `docs/design/pages/SETTINGS.md` › System › Screensaver (v2): a `DreamService`, the
   System rows, Open Android settings. Issue #107.
4. **Media Transfers** — `docs/design/pages/TRANSFERS.md` (v6). First the technical check (copies while the Shield is
   in standby: a foreground job or wake lock while copying); write what was found in the done checklist. Issue #106.
5. **Users and tags** — `docs/design/pages/USERS_TAGS.md` (v8, folder rules 19–22). Last: it changes the database
   most. Plan the schema first (users, tags, title-tag links, folder rules) with a test per rule. Issue #105.

6. **Network statistics** — FILES.md › Your Library › How Your Connections Did (`network-stats-v1/tv/01`), from
   0.160.4's network-per-connection figures. Issue #121.
7. **Supernova on the Shield's home screen** — `docs/design/pages/HOME_SCREEN_ROWS.md` (`home-screen-rows-v1/tv/01`–`04`):
   new code with `TvContractCompat` (NOVA's `ChannelManager` stays off). Issue #78. Last: it follows users and tags.

**Owner's notes on the mock-ups (22 Dec 2026), build these as drawn:** onboarding `02` now has three numbered
how-to lines and the note under the buttons (re-rendered); onboarding `03`'s rows act as ONBOARDING.md › "Add your
videos: what each row does" says; Transfers `04` fixed (shorter second line while focused, so Choose another folder
fits); home-screen cards get the baked dark fade and more room under the title (HOME_SCREEN_ROWS.md).
Users and tags includes **groups of users** and **bulk auto-tagging** (owner approved 22 Dec; USERS_TAGS.md ›
"Groups and bulk auto-tagging", frames `23`–`27`).

**Every feature reports on itself (owner, 22 Dec 2026):** each feature's work includes its diagnostics events,
tested like the rest: Transfers (copy started, speed, check passed or failed, paused, resumed, failure with reason),
home-screen rows (row updated, refused by Android, title opened from the home screen), onboarding (path taken, step
where it was left), users and tags (user switched, folder rule applied), network statistics (uses 0.160.4's figures).
The report gets a section per feature.

Commits say "Part of #n"; the issues close when the features join a signed build (0.161).

The owner may still change the drawings when they check them; note anything the sheet leaves open as a judgement
call so it is easy to change.

## 0.160.6, diagnostics round two (owner approved, 22 Dec 2026; built before the deep audit, owner 22 Dec)

After the seven features, before the deep audit, on the working branch; same rules: sign when green, paperwork. Nothing on screen changes.

1. **Online services:** for TMDB, Trakt, OMDb, IntroDB and JustWatch: answer time, failures, and refusals for being
   too busy (rate limits), per service, in the report.
2. **Remote-to-screen delay:** time from a key press to the screen changing, per page; a limit in the report like the
   other speed limits.
3. **Temperature and slowdown:** the Shield's temperature and any slowing down for heat during playback and scans,
   where Android lets the app read it (mark "not available" otherwise).
4. **A report that saves itself:** after a crash, a freeze or a playback failure, a report is saved by itself to the
   diagnostics folder (at most one an hour; the oldest trimmed with "Keep diagnostics for").
5. **Top 3 at the top:** the report opens with the three things most worth fixing, in plain words, each with its
   evidence line, before the health summary.

Then "One code base: 0.161".

## One code base: 0.161 (owner, 22 Dec 2026)

Once 0.160.6 is signed and all seven features are green: merge `claude/features-0161` into the working branch (one
code base; resolve clashes in favour of the page sheets), run conformance, fix what fails, and **sign it as 0.161**
with its release notes, What's New and walkthrough (the features page by page, "not proven" first). Then the deep
audit runs over this one code base.

## The deep audit, at the highest thinking level (owner, 22 Dec 2026)

**Change of plan (owner, 24 Dec 2026; replaces "the whole audit runs at max" below).** Max thinking used nearly 60%
of the doubled weekly allowance in a day, and the progress reports ("5 or 6 done, 14 partly done") didn't move for
hours, though faults were being found and fixed. So:
- **Now:** start no new checks. Finish what is mid-way, deletion faults first (R389–R392, R395: #223–#226, #229),
  then conformance, sign **0.161.1** with the usual paperwork, write in `DEEP_AUDIT.md` exactly which checks and
  findings are left, and stop.
- **Then carry straight on with the rest of the audit, at high thinking** (owner, 24 Dec, later; max only for
  check 14, the second opinion):
  1. **One check at a time.** Finish a check (found, fixed, listed) before starting the next; never several open.
     **Never idle on a test run:** while one runs, start reading for the next check, but the one under test is
     closed (green, or its failures fixed) before anything else is fixed. At most two checks are ever open: the
     one under test and the next.
  2. **Progress in plain numbers:** every update and the ledger say faults found, fixed, and in a signed build,
     plus the check now running and how many are finished. Never "partly done". The ledger in `DEEP_AUDIT.md`
     lists the 21 checks with done / running / not started, kept current at every push.
  **Check 14 on hold (owner, 24 Dec, evening):** do every other check, sign the last batch, write the final report and
  stop; do not start check 14 (second opinion) or ask about max. Nothing else is added to this run. After installing,
  the owner decides: the second opinion next (at high), or a refinement pass first. It can be done later over any
  range of commits; done in pieces (the audit's own changes, then each later build) it stays cheap and thorough.
  **Owner's bugs from 0.161.1 (25 Dec), into the next audit batch:** #277 (the Home hero shows the title as text
  while Details shows the logo; hit and miss). #275's link faults (Disney+ "no application can handle" then home; Netflix opens the wrong title; add
  Prime's working form): the owner's diagnostics report will hold the addresses. #282: a network called "about:blank" in the Studio / Network list. From the owner's diagnostics reports of 25 Dec: #283 (crash switching user), #284 (memory over limit, three freezes), #285 (the report's own faults), #286 (slowness). #287: Automatic refresh rate opens NOVA's old list; make it the switch in SETTINGS.md. Looks and wording the owner raised go to the next refinement build
  (ROADMAP), not this run.
  3. **Sign in batches:** every 10 to 15 fixes, run conformance and sign a point release (0.161.2, 0.161.3 …) with
     its release notes and What's New entry, so finished work is banked and installable.

**Change (owner, 22 Dec, late):** the owner switches the session to max **before** 0.161's tests finish, so there is
no stop and no "continue": finish 0.161 (green conformance, sign, release notes, What's New, walkthrough, `main`
forward), then go straight into the audit below. Leave the hourly nudge on. If the usage limit stops the run, book a
`send_later` for just after the reset time it names (CLAUDE.md › Usage limit) with "Carry on with the deep audit".

**The audit ledger (owner, 22 Dec):** `docs/0.160/DEEP_AUDIT.md` starts with an **Audited** table: the commit audited
(the signed 0.161 source), the date, and per area (Home, Details, Search, Player, Files, Settings, users and tags,
Transfers, screensaver, onboarding, Trakt row, network statistics, home-screen rows, diagnostics, engine glue) the
checks done. **Later features get a delta audit, not a whole one:** before each later feature build is signed, audit
`git diff <last audited commit>..HEAD` with the same 21 checks, plus anything the diff touches, then add a row. A
whole audit is redone only when the owner asks.

Last of all, once 0.161 (everything merged) is signed. The audit
also covers 0.160.6's diagnostics code, and reads the reports its own emulator runs produce.
**The whole audit runs at max thinking (owner, 22 Dec 2026).** Stop only when everything else is finished and every
conformance run is green (nothing left running or failing). Then one short message to the owner ("Ready for the deep
audit: everything else done and green. Switch this session to max thinking and say continue"). Book no `send_later`;
the hourly nudge must not restart the audit at the old level, so pause that scheduled task before ending the turn
(it is deleted at the very end anyway). End the turn. On "continue": turn the nudge back on, then:

1. **Scope:** everything written in this run, merged in 0.161: the working branch since 0.159.4, the seven
   features and 0.160.6; older code only where new code calls into it.
2. **Bug hunt:** the 0.160.1 checklist (`docs/0.160/AUDIT.md`) again, plus for the features: database changes and
   their tests (users and tags, folder rules), the transfer engine (power cut, full disk, a connection dropping
   mid-copy, two copies of one file, standby), Android's home-screen rows (permission refused, titles gone, user
   switched), onboarding's every path (Back on every step, nothing set up, restore instead).
3. **Memory and leaks:** the emulator walk and leak finder from 0.160.3 over the new pages; anything kept after its
   page closes is fixed; memory per page before and after in the done checklist.
4. **Speed and optimisation:** new code on the main thread (strict mode), database reads without an index, work
   repeated per frame or per row, pictures decoded too big; before and after numbers.
5. **Simplify:** duplicated code between features joined up; dead code removed; the ratchets only go down.
6. **Security and privacy:** the home-screen rows' way in from outside (only titles in the library open, nothing
   else reachable); no password, token or private path in logs or reports (the new network and drive figures
   included); Put.io and Trakt logins stay in the Keystore; every exported component deliberate.
7. **Soak test:** hours on the emulator playing, scanning, copying and switching pages; memory, open files and
   threads end where they started.
8. **Big library:** a made-up library of 10,000 titles and 50,000 episodes through every page; times and memory
   within the report's limits.
9. **Upgrade:** 0.161 installed over 0.160 starts cleanly with the new database (old data may go, but no crash).
10. **Clock and calendar:** full speed hours across midnight, the clocks changing, a wrong clock at start-up, the
    turn of the year.
11. **Disk use over time:** caches, artwork, diagnostics logs and half-finished copies trimmed; Supernova never
    slowly fills the storage.
12. **No network at all:** every page opens with "Unknown" or a plain message; no spinner that never ends.
13. **Odd names:** emoji, accents, very long names, brackets and duplicate names through every new page and the
    transfer copier.
14. **Second opinion:** the code-review and security-review tools over the whole change, after the checks above.
15. **Pulled out from under it (owner, 22 Dec):** Android closing Supernova in the background ("Don't keep
    activities" and a killed process) on every page and in the player; it comes back where it was. Power cut halfway
    through a scan, a backup, a copy and a database write: nothing half-written breaks the next start.
16. **A poor connection, not just none:** slow (1 Mb/s), dropping out, the server going away mid-film and coming
    back; SFTP and SMB reconnect by themselves, and every wait says what it is waiting for.
17. **The TV and amplifier:** the TV switched off and on during play, the amplifier off mid-film, the refresh rate
    changing, HDMI unplugged; the player pauses or recovers, never hangs (code review where the emulator can't).
18. **Remote walk:** every page reached with the remote alone; no focus trap, Back always leads somewhere sensible,
    focus never lost or landing in the top bar unasked (RULES), on the new pages above all.
19. **Sitting idle:** an hour on Home and an hour paused: CPU, network and memory should be near flat (no loops,
    polling or wake locks left running), as the Shield is always on.
20. **Sheets against the code:** each page sheet's action list checked against what the code does; any drift fixed
    in the code, or listed for the owner where the sheet may be wrong.
21. **Libraries and tests:** outdated or vulnerable libraries, unused code and resources (APK size), and tests that
    can't fail (no real check) or fail now and then (flaky): fixed or listed.

Each finding becomes an issue (CLAUDE.md › GitHub Issues), fixed with a test that failed before. Fixes on the working
fixes are signed as **0.161.1**. The audit's report goes in
`docs/0.160/DEEP_AUDIT.md`. Then the final report.

## At the very end

After step 4's stop message and the owner's word: the final report (what was built in all four, what is not proven,
the judgement calls), and `docs/ROADMAP.md` moved on (the polish build, onboarding and the owner's fresh install).

**Mock-up folder rule (owner, 23 Dec 2026):** the owner is reviewing every mock-up folder since 21 Dec, folder by
folder. Make no design change to any of those pages from the owner's notes until the discussion session passes on a
finished folder's go-ahead (DISCUSSION_HANDOVER.md, 23 Dec). The audit's own bug fixes are not affected.

## 0.161.2, the capped job (owner, 25 Dec 2026; replaces "carry on with the audit" above)
**Finished 25 Dec 2026: signed as 0.161.2 (run 51730680204), and stopped as asked. Nothing below is still to do.**

The owner wants usage kept for a full page-by-page walkthrough and a refinement build afterwards, so this job has a fixed
end. Start from `claude/peaceful-gauss-hnrazz` at `1a7fe2630` (saved 25 Dec, `docs/0.161/DRAFT_NOTES_0161_2.md`).
1. **Everything from the owner's mini walkthrough of 25 Dec:** bugs #275 (Disney+ and Netflix links; add Prime's form),
   #277 (Home hero logo), #282 (about:blank network), #283 (crash switching user), #284 (memory, freezes), #285 (the
   report's own faults), #286 (slowness), #287 (refresh rate switch); approved tweaks #272, #273, #274, #276, #278,
   #279, #280, #281 and #275's list fixes (only chosen services, with logos). Rules and page sheets settle the looks;
   no mock-ups needed (the Tags row has one: `docs/design/proposals/tags-row-278/`).
2. **Check 8's memory fix:** one copy of the library, not two (`UserViews.lastView`, `PreviewPages.heroPoolSnapshot`);
   Search and playback under 450 MB; the nine freezes (`CustomLibraryPage` studios / filter,
   `SubtitleDiscovery.localBadges`). The per-title whole-library work, if it fits; otherwise listed with a bookmark.
3. **Tidy-ups:** soak (3, 7, 19): say what grew from 16 to 160 MB and limit it; cuts (15): the tool's page check, and
   Details coming back on the wrong tab.
4. **R437** finished, with its test passing.
5. Conformance, **sign 0.161.2**, release notes, What's New, walkthrough list, `main` forward, DEEP_AUDIT.md ledger.
6. **Stop.** Check 4 (speed) parked; check 14 on hold. No new checks. The owner watches usage and may say "stop"
   earlier: then sign what is green and write the not-built list.

## 0.161.3: the connection folders (#212, R378), owner 25 Dec 2026
**Held (owner, 25 Dec, later): not built now.** #212 and the loose ends below go into the next refinement build,
after the owner's walkthrough, with everything it finds (ROADMAP › Next refinement build). The design notes below still apply.
**No design work is needed: the design is finished and approved.** Approved by the owner on 4 Dec 2026 (P61). The page
sheet `docs/design/pages/FILES.md` (the connection form, "Folders") says every element and action; the drawings are
`docs/design/proposals/refine-0158-19/tv/05-connection-folders.png` (the form: a row per folder with Change · Remove
on the focused row, then Add a folder; Test answers per folder), `06-folder-removed-undo.png` (Remove and its Undo
notice) and `07-choose-a-folder.png` (Change and Add a folder open Choose a folder). Where the sheet is silent, follow
RULES and list the judgement call. One job, then stop:
1. Build it to the sheet, with its tests and renders beside drawings 05 to 07 (DONE_CHECKLIST).
2. Conformance, sign 0.161.3, release notes, What's New, walkthrough lines, `main` forward, close #212.
3. Stop. Nothing else is started.

# Discussion handover (updated 20 Dec 2026)

## 21 Dec — discussion 13 continued (START HERE next time)

- **22 Dec, owner's notes on the mock-ups:** onboarding `02` how-to lines and `03` row actions; Transfers `04`
  clipping fixed; home-screen cards readable (baked fade). Features merge into one code base, signed as **0.161**,
  then the deep audit over everything (fixes 0.161.1). Groups of users and bulk auto-tagging drawn and approved (USERS_TAGS.md, frames 23–27).
  The owner approved everything on Claude's recommendations without reviewing (22 Dec); adjust on the Shield.
- **22 Dec: Shield home-screen rows and network statistics drawn and approved for building** (owner asked):
  `home-screen-rows-v1/tv/01`–`04` (sheet `HOME_SCREEN_ROWS.md`, issue #78) and `network-stats-v1/tv/01` (FILES.md ›
  Your Library, issue #121); features 6 and 7 in the festive brief. The owner checks all mock-ups later.
- **22 Dec: GitHub tidy (owner approved).** Issues is now the list of findings (CLAUDE.md › GitHub Issues). 0.156's 47
  issues closed as shipped; #79, #91, #99 closed; milestones 0.160 and 0.161; features #103–#107 (milestone 0.161),
  Mark a moment #108, the festive run's not-proven tracker #109. **Branches: the proxy refuses deletes from sessions;
  the owner deletes these 19 on GitHub (all fully in the working branch, checked 22 Dec):** claude/build-0158-part-b-wsupv2,
  claude/confident-goldberg-7502kz, claude/design-planning-discussion-9poejm, claude/modest-rubin-x43t7z,
  claude/nifty-fermi-vuriup, claude/project-discussion-planning-fccq9a, claude/stability-polish-planning-fbm9ta,
  claude/supernova-github-brief-2u4cnj, claude/supernova-part-c-build-a9mvtg, claude/users-tags-design-planning-ksgvkz,
  claude/0158-part-a-signed-apk-woiqj6, claude/0158-part-b-continued-d5u9w1, codex/cleanup-2026-11-03,
  codex/overnight-2026-11-03, -2, -5, codex/0155-code-2026-11-04, codex/0155-prep-2026-11-04, codex/0157-2026-11-06.
  Keep `codex/0154-2026-11-03` (9 commits never merged; old 0.154 work). Keep `claude/peaceful-gauss-hnrazz` (the
  festive run's own branch) until that run ends.
- **22 Dec: festive brief grew** 0.160.3 (tool-led health check), 0.160.4 (diagnostics that see more), 0.160.5 (guard
  rails) and "Features built ahead" on `claude/features-0161` (all five approved 22 Dec, in the order onboarding, Trakt row, screensaver, Transfers, users and tags; the owner
  checks the mock-ups after, small changes made on that branch).

- **22 Dec: Media Transfers and the screensaver redrawn too** (owner asked): `transfers-v6/tv/01`–`07` (new sheet
  `docs/design/pages/TRANSFERS.md`) and `screensaver-v2/tv/01`–`02` (SETTINGS.md › System › Screensaver); Drive
  "2026-12-22 …". Awaiting the owner's check. Shield home-screen rows: questions put to the owner in words first.

- **The three Ready features were redrawn on today's rules** (owner asked): onboarding v5, Trakt list row v4, users
  and tags v8, each in its own Drive folder "2026-12-21 …" and under `docs/design/proposals/`. Shared renderer:
  `docs/design/proposals/redraw-0159/common.js`. Page sheets updated (last section of each: what changed, judgement
  calls). **Waiting for the owner to go through them, one folder at a time.** The folder rules are drawn too
  (`users-tags-v8/tv/19`–`22`, Drive "2026-12-21 Users and tags v8 – folder rules").
- The festive run's 0.160.2 item 4 (words-only rules check) is dropped as redundant.

## 20 Dec — end of discussion 13

- **Installed on the Shield: 0.159.3** (code 1609, signed 20 Dec): the hero placed from the layout alone (R240), its
  slide's full time (R241), every logo request answered (R243), the hero's place in the report (R277). All four
  "not proven" until the owner checks: short list `docs/0.159/WALKTHROUGH_0159_3.md`, then a diagnostics report after a
  day or so (its "Home hero" line should say all at 112 px; every logo request answered).
- **The festive run is going** (owner started it 20 Dec): `docs/0.159/BRIEF_FESTIVE_RUN.md`, four steps, **order changed 21 Dec
  (owner): 0.159.4 refinement → 0.159.5 speed → 0.159.6 engine → 0.160.1 bug hunt and spring clean, no stops** (the owner
  raised the thinking level for the whole run). Each step is signed with its own release notes. An hourly scheduled
  task "Festive run hourly nudge" restarts the run if it stops; delete it when the run ends. No walkthrough lists unless the owner asks. The owner
  keeps **0.159.3 installed over Christmas** and installs the run's builds only when there is time to walk through
  them. Check `PROJECT_STATUS.md` for how far it has got.
- **The 0.159.2 walkthrough was left part-done (owner's choice):** walked: Preparing playback, the player, Details,
  Home and Customise Home, your own page's Customise page, Settings › About. **Not walked: Movies and TV Shows, Search,
  Files, the rest of Settings.** Findings R213–R277 (`docs/0.159/REVIEW_0159_2.md`, diagnostics
  `docs/0.159/DIAGNOSTICS_0159_2.md`) are all approved and in the run's step 1.
- **New findings from now on go in `docs/0.159/REVIEW_0159_3.md`** (create it; R numbers carry on from **R278**) and
  are fixed in **the next build after the festive run**, not mid-run. Measure every screenshot and check the whole
  picture (CLAUDE.md). Movies and TV Shows still to check: long poster titles shrink before "…"; Filters › Show
  (Watched, In progress); Filters › Genres' Match Any · All; deleting a title (warning fits, gaps close evenly);
  holding Down scrolls evenly; a scrolled screenshot of Movies to confirm the top fade is R253's.
- **Sharing the branch with the coding run:** the discussion works on `claude/supernova-github-access-yfhe89` too.
  Touch docs only (the new review file, this handover, and RULES or page sheets only when the owner decides
  something); `git pull` before every push. A RULES change made mid-run applies to the next build: mark it so.
- **The stray years (from 17 Dec; in the run's step 1):** some titles show their release year in or under the title
  although neither the folder nor the file name has one. The year belongs only in the facts line and the streaming
  results' "title · year" line (RULES). If the owner spots one, ask for a Hold-Home screenshot and the page.
- **Decided 19–20 Dec:** lists opened from a panel sit on top of it, in the same spot (R257, RULES §11); the microphone
  key on every keyboard (R256, RULES §15); one top fade for Home and every library page (R253); one Year list
  everywhere (R249); "Reset watch status" (R245); long licence names end in "…" and scroll on focus (R265); NOVA checked
  to 6.6.16 (`docs/0.159/NOVA_CHECKS.md`). Memory is healthy (Home peaks under 400 MB; it was 700 MB–1.48 GB in 0.158).

## Starting prompt for the next discussion chat

```
Supernova discussion (no coding). Read CLAUDE.md, then docs/DISCUSSION_HANDOVER.md from "20 Dec — end of discussion
13", then PROJECT_STATUS.md (how far the festive run has got) and docs/0.159/WALKTHROUGH_0159_3.md. Work on
claude/supernova-github-access-yfhe89, docs only, git pull before every push (the coding run shares it). New
findings go in docs/0.159/REVIEW_0159_3.md from R278, for the build after the festive run. Ask me what we're
looking at.
```


## 17 Dec — end of discussion 11

- **17 Dec, late: quick-fix build 0.159.2 written** (`docs/0.159/BRIEF_0159_2.md`): R200 the background isn't
  black (the speckle bitmap covers it), R199/R202 the hero on a cold start, R201 the memory trend. The walkthrough
  carries on meanwhile with anything not about colour; the black refinements wait for 0.159.2.

- **17 Dec, discussion 12 (walkthrough started):** 0.159.1 signed (run 50154333391). Decided before launching it:
  item 8 into the next coding run; four NOVA screens approved for deletion; the six "needs a design" screens traced
  to approved pages (approved 17 Dec for the next run). All in `docs/0.159/REVIEW_0159_1.md`. R94 (studio and network logos)
  on the polish list (networks get the TV icon in the next run); judgement calls stand; the engine gets its own
  run; NOVA checked at its go-ahead (owner followed Claude's recommendations, 17 Dec).

- **17 Dec, discussion 12, later:** R204 decided: the old centred headings between two lines (the mock-up was
  rejected). Added to 0.159.2: R207 Search artwork, R208 tab underline 12 px under its word, R211 keyboard with no
  Done (Back keeps the text). R209 tabs measured identical on Files and Settings. Also approved: R210,
  R212, cut-off titles. Second diagnostics report read (review notes); the owner then cleared diagnostics. Paste from
  the iOS app proven. Walkthrough carries on after 0.159.2.
  The owner starts the proper walkthrough on 0.159.2, using the same checklist (owner, 17 Dec).
- **0.159.1 (code 1607) is the build to walk through.** One coding run built Brief H (0.158.26) and then the
  clean-out (0.159.1, `docs/0.159/BRIEF_0159_1.md`); the owner installs **0.159.1 only**. Work from coding's combined
  list `docs/0.159/WALKTHROUGH_0159_1.md` ("not proven" first; each line says which build changed it), plus the
  not-built lists and judgement calls (`docs/0.158/JUDGEMENT_CALLS_0158_H.md`, `docs/0.159/JUDGEMENT_CALLS_0159_1.md`).
  Check `PROJECT_STATUS.md` for whether it is signed and where the APK is.
- **First thing to raise (owner asked):** the stray years (see the reminder below). Ask for a Hold-Home screenshot.
- **Walkthrough notes** go in a new `docs/0.159/REVIEW_0159_1.md`; R numbers carry on after R198 (R196–R198 are in
  `docs/0.158/REVIEW_0158_25.md` › "For 0.158.27"). Check the whole picture and measure (CLAUDE.md).
- **Weekly rhythm (owner, 17 Dec; CLAUDE.md):** coding one week, the walkthrough and refinement discussion the next;
  not strict: something clearly broken can be fixed any time. This week is a walkthrough week: no coding.
- **The next coding run:** the walkthrough's fixes first (with R196–R198 and the stray years), then the engine build
  (ROADMAP › 0.159: Dolby Vision, subtitles, lip sync, AC3, FFmpeg 9.1). Claude recommends the engine as a run of its
  own; the owner decides at the end of the walkthrough. A diagnostics report after a few days of use feeds it (the
  first with the slow-work catcher and memory trend).
- **Decided 16–17 Dec:** no movie year in the player; Put.io logo dropped (Put.io removed in 0.159.1); the service
  logos moved to Brief H step 4; NOVA checked to 6.6.15 and the engine since 4 Nov, everything applicable placed
  (Brief H item 41b, ROADMAP › 0.159; `docs/0.158/NOVA_SINCE_669.md` › "Full check 17 Dec"); NOVA's Shield home-screen
  rows switched off and parked; the player's controls stay as they are (no extra buttons).

## Old starting prompt (17 Dec)

```
Supernova discussion (no coding): the 0.159.1 walkthrough. Read CLAUDE.md, then docs/DISCUSSION_HANDOVER.md from
"17 Dec — end of discussion 11", then PROJECT_STATUS.md and docs/0.159/WALKTHROUGH_0159_1.md. Work on branch
claude/modest-rubin-x43t7z (fetch it first; merge the working branch claude/supernova-github-access-yfhe89 into it
if that has moved on). Remind me about the stray years first, then ask what we're looking at.
```

## 17 Dec — reminder for the 0.158.26 walkthrough

- **New order (owner, 17 Dec):** after 0.158.26 is signed, the owner starts 0.159.1 (paste
  `docs/0.159/START_PROMPT_BRIEF_0159_1.md`). The walkthrough is of 0.159.1, covering both builds, from coding's
  combined walkthrough list. Its findings, R196–R198 and the stray years open the next coding run. Weekly rhythm:
  coding one week, walkthrough the next.

- **Remind the owner (owner asked, 17 Dec):** some titles show their release year in or under the title although
  neither the folder nor the file name has one. Ask for a Hold-Home screenshot and the page once 0.158.26 is
  installed (not before: the owner takes no more screenshots on 0.158.25). The year belongs only in the facts line
  and the streaming results' "title · year" line (RULES); elsewhere it is a bug for 0.158.27.

## 15 Dec — end of discussion 10 (START HERE next time)

- **Coding starts with Brief H** (`docs/0.158/BRIEF_0158_H.md`, prompt `docs/0.158/START_PROMPT_BRIEF_H.md`), from
  branch `claude/modest-rubin-x43t7z` merged into the working branch. 0.158.26 then the owner's walkthrough, then
  **0.158.27**, the last refinement build (owner, 13 Dec), then 0.159.1 / .2 / .3, then 0.160.
- **Added to Brief H on 13–15 Dec:** pure black background R176; keyboard box R173; artwork shade and library captions
  R174–R175; hero buttons outlined R177; one 66 px small-box shape R178; 12 px to the line R179; the redrawn
  lifted-pen line R180; one left margin R181; R182–R186 (4j); Search genre cards and people with photos R187–R188
  (28b; whole-page mock-up on Drive "2026-12-14 Search - whole page, everything agreed"); restored-screenshot
  findings R189–R193 (4k). All in `docs/0.158/REVIEW_0158_25.md`.
- **Roadmap (sent 15 Dec):** 0.159.1 gains the slow-work catcher (StrictMode into diagnostics), memory over a long
  session, R194 saved passwords (properly encrypted, old ones dropped), two unused libraries out, dead-code list,
  warning ratchets, giant files may only shrink, AsyncTask out, and **the Put.io account feature removed**. Start
  of 0.159.2: library patches into forked branches. 0.160: area-by-area code audit and garbage-data tests.
- **Parked:** Google's developer verification for sideloaded apps (look into before the 2027 rollout; top of
  REVISIT_LATER, also in memory); updates through Obtainium (publish APKs as GitHub Releases, owner's yes needed);
  in-app update check after 0.160.
- **New standing rules (CLAUDE.md):** "Check the whole picture" (measure every screenshot against the rules, list
  "Also spotted" with R numbers); "Only the media matters" (no safeguards or migrations for old settings, logins,
  history or backups; never touch media files).
- Next discussion: whatever the owner brings; while Brief H runs, answer its step messages ("continue" / "stop")
  from the coding session, not here. New tweaks after 0.158.27 go on `docs/POLISH_AFTER_0160.md`.

## Starting prompt for the next discussion chat

```
Supernova discussion (no coding). Read CLAUDE.md, then docs/DISCUSSION_HANDOVER.md from "15 Dec — end of
discussion 10", then PROJECT_STATUS.md. Work on branch claude/modest-rubin-x43t7z (fetch it first; merge the working
branch claude/supernova-github-access-yfhe89 into it if that has moved on). Then ask me what we're looking at.
```

## 11 Dec — end of discussion 10 (START HERE next time)

- **0.158.25 is signed and installed** (brief G). Review notes: `docs/0.158/REVIEW_0158_24.md` (R40–R56, P117–P121;
  R54–R56 are the 0.158.25 walkthrough's Details and Preparing playback pop-ins). Next build's list:
  `docs/0.158/NEXT_BUILD_AFTER_0158_25.md` (R54–R56 first, P121 diagnostics, carried items).
- **Next: the page-by-page refinement pass (owner, 12 Dec):** `docs/0.158/REFINEMENT_PASS_12_DEC.md`. The owner says
  which page they're on; give that page's checklist only. Order: Player, Playback Settings, Home, Library pages,
  Files, Search, Settings. Walkthrough ticks: artifact https://claude.ai/artifact/KkqgAL9ZqwsKGAUjjngz6W (db
  collection `ticks`; read with db_list).
- Drive is tidied: Supernova › 1 APKs · 2 Screenshots and mock-ups (For Claude / From Claude by date) · 3 Research ·
  4 Reference · 5 Archive · 6 Diagnostics (owner, 11 Dec: every diagnostics zip goes here). APKs straight to Drive is parked (REVISIT_LATER, top).
- NOVA: a few changes per build (CLAUDE.md, 11 Dec); the engine build (lip sync, UTF-16 subtitles, FFmpeg bundle)
  stays separate.
- Branch `claude/modest-rubin-x43t7z` holds all of this (the working branch merged in after 0.158.25); merge it into
  the working branch before the next coding run.

## 10 Dec — discussion 10 (history)

- Branch: discussion 10 works on `claude/modest-rubin-x43t7z` (the working branch plus discussion 9's handover,
  merged). Merge it into the working branch once the coding run has finished.
- The owner did a short look at 0.158.21 and paused the walkthrough until 0.158.24 is installed. Notes:
  `docs/0.158/REVIEW_0158_24.md` (R27–R38, P115, P116); first diagnostics look: `DIAGNOSTICS_0158_21.md` (R20 not
  fixed on the Shield: still 97,068 rows read at start-up, 880 MB, closed by Android).
- Sent to the coding session "0.158.21–0.158.24 release run": every item above goes into step 3 (0.158.23); the
  run carries on without waiting for "continue"; steps 3 and 4 merged into one build, 0.158.24 (owner, 10 Dec),
  then it stops. Bug hunt (P43) stays last, in 0.160 (owner, 10 Dec).
- Next: when the owner has 0.158.24 installed, the full walkthrough from the four walkthrough lists, carrying on
  from P116 / R38, and the diagnostics report after a few days of use.


**End of discussion 10 (10 Dec, about 16:00):** the owner has 0.158.22 installed and is waiting for 0.158.24 before
any more Settings notes (the 15:43 screenshot is the "before": R27–R32 land in .24). Search on .22 is confirmed much
faster (REVIEW_0158_24 › Confirmed working). The first .24 conformance run (48578534114) failed a test; coding fixed
it and started 48582280164 at 15:35. The NOVA list since 6.6.5 is in `docs/0.158/NOVA_SINCE_669.md`, on hold.
Next discussion: once .24 is signed and installed, the walkthrough from its not-proven list, R39 first.

## 9 Dec — START HERE (new discussion window)

Read CLAUDE.md first (new since 4 Dec: "Steps, one APK each"), then this section, `PROJECT_STATUS.md`,
`docs/ROADMAP.md` and `docs/design/RULES.md`. Polish phase, stability first.

**Branches.** The coding run works on `claude/supernova-github-access-yfhe89` (it holds everything, including all
planning merged from `claude/stability-polish-planning-fbm9ta`, discussion 9). Start a new discussion from the working
branch's latest state (`git fetch origin claude/supernova-github-access-yfhe89`), and read coding's newest
`docs/0.158/` files there (REPORT, WALKTHROUGH, JUDGEMENT_CALLS, DIAGNOSTICS).

**Where things stand (9 Dec evening):**
- **The four-step run** (`docs/0.158/BRIEF_0158_F.md`, plan `NEXT_RUN_PLAN.md`) is under way in session
  "0.158.21–0.158.24 release run": 0.158.21 (crashes, walkthrough bugs, Settings, scanning rules) in its fourth
  conformance run; step 2 (0.158.22) and step 3 (0.158.23) built on local branches, kept separate (owner); step 4
  (0.158.24, diagnostics) not started. Owner decisions passed to it: all 17 step-1 judgement calls kept; step 2 starts
  with the unfinished Settings panels (05b/05c, 14b/15, 18/18b/19/19b, Add a name) and the R19 loader follow-up;
  steps may build while the previous one runs; **coding stops for the week after 0.158.24 is signed** (final report).
- **0.158.20's walkthrough is complete** (`REVIEW_0158_20.md`, every item checked; P95 untestable until something
  goes missing). New items there since: R24 late posters, P113 top-bar fade on Android 11, P114 network device names
  (approved, `network-names/01`), R25 Undo notice, R26 hero focus, P109 heading rule (RULES §16).
- **NOVA's newest releases** (Dec 2026, incl. FFmpeg and other library updates): **held until this run is done**
  (owner, 9 Dec; `NOVA_SINCE_669.md`, ROADMAP 0.160 item 2).

**Next in discussion:** the owner's thorough walkthrough of 0.158.21–0.158.24 on the Shield (install 0.158.24, work
from the four walkthrough lists, not-proven items first). Write each note into `docs/0.158/REVIEW_0158_24.md` (P/R
numbers carry on from P114 / R26), read the diagnostics report after a few days of normal use (it is the first test
of step 4's "week without reporting"), then brief the fixes before 0.159. Optional, offered: a P112 mock-up (the
player's clock, logo box and Playback Settings on one top line at 42 px).

**How the owner sends things (Google Drive):** Shield screenshots and NVIDIA Share recordings arrive in **"For Claude
(screenshots and videos from the Shield)"**; mock-ups for the owner go to **"From Claude (to view on the TV)"** (both
under the owner's Supernova folder). Share recordings and Hold-Home screenshots are true colour (use them for colours);
photos and phone videos of the TV are not. Diagnostics zips go in Supernova › **6 Diagnostics** (from 11 Dec; before that, chat uploads).

**Ways of working that paid off (discussion 9):**
- Videos: an ffmpeg contact sheet (`fps=2,scale=640:-1,tile=3x5`), then a finer strip or a per-frame measurement
  (OpenCV) of the moment in question gives timings (R24's 0.4 s per row came from per-column contrast per frame).
- Diagnostics: dedupe events by (process, sequence, event), run reading scripts with `python3 -I`, look at
  `focus_navigation` / `focus` around the owner's time (UTC in the files equals local time); R26 was found that way.
- Mock-ups: Playwright with Roboto from the npm fonts package; made-up names only; thin grey frame.
- Commit and push as two separate commands (combined commands were refused by the permission check).
- Relay owner decisions to the coding session with `send_message`, clearly marked as from the discussion session.

## 4 Dec (history)

Read CLAUDE.md first (two new rules: the owner's walkthrough after every version; the final report comes last and the
usage-limit restart for coding runs), then this section, `PROJECT_STATUS.md`, `docs/ROADMAP.md` and
`docs/design/RULES.md`. Stability-first polish phase: designs and planning only in discussion sessions; no mock-ups
until the owner says go; TV mock-ups go to Google Drive › Supernova › **2 Mock-ups** (new, 3 Dec; the older ones may
still sit in Media › From Claude) in a dated folder, 1920 × 1080, speckled background.

**Where things stand (3 Dec):**
- **0.158.18 signed** (run 47201574501): 0.158.17 (crash fixes P54a/b, backup fix P54d, Backup redesign, Back up
  automatically, Trakt page, About QR codes and licences, P20) plus Also translate other languages (Experimental;
  sidecar `.forced`/`.foreign` subtitle files only, J55). Coding's report: `docs/0.158/REPORT_0158_C.md` › "Part C, the
  last run" (judgement calls J49–J57).
- **SFTP playback still fails** (P54c): opens fail at once with 0 bytes since 26 Nov (.9 onwards; not P47). 0.158.17
  logs the real cause; the owner will send a diagnostics report after playing a network file. P47's network subtitle
  listing is paused until SFTP is sound. Two diagnostics reads of 3 Dec are summarised in coding's P54 rows.
- **The owner's walkthrough of 0.158.18** is next: list `docs/0.158/WALKTHROUGH_0158_18.md` (★ = not proven). Write each
  note into a review file (e.g. `docs/0.158/REVIEW_0158_18.md`), then brief the refinement build.

**Before the coding go-ahead (owner, 4 Dec):** remind the owner to send the screenshots taken on the Shield during the
walkthrough (NVIDIA Share), and add each to its note in `REVIEW_0158_18.md`; alongside the usual diagnostics and NOVA
questions. Walkthrough notes so far: P55–P62; diagnostics read `DIAGNOSTICS_0158_18.md` (R1–R7, upgrade G1–G12
approved, Mark this moment included).

**The next build (refinement, before 0.159):** the walkthrough notes first; the SFTP fix from the report; faults from the
diagnostics read (incl. memory over budget, TvshowActivity slow frames, focus slips); Stream buffer shown to everyone
in Playback › Streaming as a stepper Standard 24 MB · Large 48 MB · Extra large 96 MB (approved 3 Dec, mock-up
`settings-v3/tv/20-playback-streaming`; Parser sync stays hidden, J53); N3 (USB after wake, blocked by 20 merge
conflicts: careful merge). Remind the owner to send diagnostics and ask about NOVA before coding (CLAUDE.md).

**Roadmap decided 3 Dec (ROADMAP.md):** 0.159 = NOVA clean-out, then the performance pass (candidates: fall back to
another copy, read-ahead, connection check, one-press diagnostics delivery); 0.160 = walkthrough fixes, NOVA catch-up,
network subtitles back on, bug hunt, spring clean. The owner walks through every version. Then the Ready features:
onboarding, Trakt list row, users and tags (Claude's suggested order).

**Parked 3 Dec (REVISIT_LATER):** SDH subtitles and Hide spoilers (after 0.160); Claude's seven setup suggestions and
six "out there" ideas. Two further batches of "wild" ideas were offered in chat (Director's cut, smart lighting,
spoiler-proof notifications, cinema mode, sleep detective, watch party, soundtrack shelf, ask the TV, living posters,
library rewind; star ratings, episode roulette, language learner mode, fan-cut playlists, favourite moments,
weather-aware Home, house rules, commentary mixer, ambient channel, library family tree): not parked yet; ask.

**Drive (re-tidied 11 Dec):** Supernova › **2 Screenshots and mock-ups** › "For Claude (screenshots and videos from
the Shield)" and "From Claude (mock-ups, by date)", every mock-up in a dated folder. The old top-level "2 Mock-ups" is
empty (the owner deletes it: the connector can only move, rename or bin what it made itself).

**Coding sessions:** check them with get_session/list_events; nudge with send_message (priority "next" when mid-turn).

## 2 Dec — START HERE (new discussion window)
**Where things stand:** 0.158.12 is the newest signed APK (27 Nov). The owner's Shield review of it is
`docs/0.158/REVIEW_0158_12.md` (P1–P53). The **next coding run** is fully briefed in `docs/0.158/BRIEF_0158_C.md`:
"The next run's plan" (stages 0–8: set-up with the stop guard and proof checklist; stability incl. item 12 R2 / DT3,
the owner's top two; guards; NOVA clean-out; bug hunt; Settings to the final SETTINGS.md; the owner's notes;
performance; GitHub tidy-up, flaky test, N3). The owner has the starting prompt (2 Dec).
**Design state:** every page refined; final page sheets in `docs/design/pages/` (LIBRARY, HOME, DETAILS, PLAYER, SEARCH,
FILES, SETTINGS final 2 Dec). **Ready for deployment** (ROADMAP): Onboarding (`ONBOARDING.md`), Trakt list row
(`TRAKT_ROW.md`), **Users and tags (`USERS_TAGS.md`, approved 2 Dec: `users-tags-v7/tv/01`–`17`, incl. the
extended icon picker `17`)**. **Designed, needs a refresh:** Media Transfers, the screensaver.
**Owner's standing wishes:** stability first (CLAUDE.md): more refinement builds before any feature; remind, don't
block, if the owner asks for a feature. No mock-ups until the owner says go. Parked ideas: `docs/REVISIT_LATER.md` and
ROADMAP › Parked (Seerr depth, Sonarr/Radarr ideas, night mode, rate when it ends, Mark this moment …).
**After the run:** read its report and the 0.158.12+ diagnostics; the owner does another refinement pass on the Shield.

## 27 Nov — START HERE (owner's plan until usage resets next week)
- **Now:** the owner critiques the refined pages on 0.158.12 and reports focus issues; each note goes into
  `docs/0.158/REVIEW_0158_12.md` (P-numbers, P1–P38 so far) and BRIEF_0158_C item 13. No coding run until next week.
- **Next week:** finish the Settings review (`settings-v3/tv/01`–`19`, round 1 waiting: Skipping four choices or the
  player's three?), then ONE coding run: Settings + item 12 (R2, DT3) + item 13 (today's notes) + item 14 (the NOVA
  clean-out, brought forward) + the flaky test. Ask the owner for a 0.158.12 diagnostics report first, and whether
  to add N3 (USB after sleep, the owner tests it).
- **Settings review finished (27 Nov):** all four rounds approved; write the final SETTINGS.md before the run.
- **Next run's plan (30 Nov):** BRIEF_0158_C › "The next run's plan", stages 0–8, each signed. Before it: write the
  final SETTINGS.md; give the prompt with the stop guard and the proof checklist; remind the owner to Back up now and
  keep the 0.158.12 APK before the clean-out builds; ask for a 0.158.12 diagnostics report (N3 decided: yes, the owner has two USB drives).
- **To do later (owner, 27 Nov):** tidy the GitHub front page (old icon, out-of-date README): brief item 15.
- **Hold on new design (owner, 27 Nov):** no Media Transfers, onboarding or Trakt list row until the owner says;
  meanwhile the owner uses 0.158.12 and reports bugs, added to REVIEW_0158_12.md.
- Approved today: launch focus on Home (RULES), the Extras window 1280 × 720 (`details-v3/tv/29`), tab entry and Up
  through a page (RULES §4), the soft inner shade (RULES §14).

## 26 Nov — START HERE (Files review finished; next coding run ready)
**Files review finished (owner, 26 Nov):** all four rounds approved; `docs/design/pages/FILES.md` rewritten as the final
sheet (mock-ups `files-v2/tv/01`–`24`, Drive "2026-11-25 Files round 1–4"). Late additions: Scan library narrates every
step; Scan one source is a menu of sources and folders; recent scans focusable, opening a Scan details page with the
full step-by-step record. Bugs M5 (pending matches listed as Not matched) and M6 (connection rename doesn't save) are in
BRIEF_0158_C item 8; item 10 (Files) is filled in.
**Next coding run (owner, 26 Nov):** BRIEF_0158_C › Part C continued, in order: missed refinements, diagnostics record
why, the Files page (item 10), MobLand bugs M2–M7, NOVA leftovers. The owner has the starting prompt (26 Nov).
**Phase:** polish, page by page; designs and planning only, no coding (CLAUDE.md "Polish phase").
**Done and written up:** library pages (LIBRARY.md), Home (HOME.md + RULES §14d), Details (DETAILS.md), Player and
Playback Settings (PLAYER.md), Search (SEARCH.md), next episode on the hero (DETAILS.md), **Files (FILES.md, 26 Nov)**.
**Then Settings** (SETTINGS.md): steppers on 3+ choice rows, Seek preview setting, search history rows (added 25 Nov),
What's New / release notes leftovers, Plozz-inspired settings (REVISIT_LATER), Network options now on Files.
**Parked this session:** Seerr requests from Search (Plozz does it), finer settings after Plozz, users-and-tags three
open points (REVISIT_LATER, 25 Nov). **NOVA audited 25 Nov:** eleven items in the brief's NOVA catch-up.
**Rules added 25–26 Nov:** no Phone key on the keyboard (§15); Search badge 30 px, pills only for Resume (§14c); next
episode label above the logo (§14d); changing text never moves its icon (§7).
**How we work (owner):** mock-ups for the TV at 1920 × 1080 on the speckle go to Google Drive › Supernova › Media ›
From Claude › a dated folder; renderers live next to them in `docs/design/proposals/<topic>/render*.js` (fonts:
`npm pack @fontsource/roboto@5.0.13`, FONT_DIR = its `files`). Look at every render before uploading (check the
speckle drew: one renderer page per frame, speckle script in its own block). Record each decision the same day in
RULES, the page sheet and the brief; push after each change.
**New rules this week (RULES):** §8 steppers; §14d one hero (1816 × 820 at x 52) and one row (cards 40 px apart,
focus 8%); one tab behaviour everywhere (the player's); behind the top bar = blur on every page; long lists (two then
"and N more"); no lone word on a line; keyboard / pickers open under their row; panels' outline and shadow also over
video; seek preview never a grey box.
**Before the next coding go-ahead:** ask for the diagnostics report (MobLand delete, 19 Nov 14:30–14:45). NOVA was
fully audited on 25 Nov (BRIEF_0158_B › NOVA catch-up: eleven items penned in); at the go-ahead, offer to
recheck only what NOVA adds after 25 Nov (CLAUDE.md).

## 25 Nov — Files review started
- Rounds: 1 This Device and browsing a drive · 2 Connections and the form · 3 Library Care (Excluded from hero, To
  fix, Fix match shows the file, M1) · 4 Your Library (statistics by source).
- Round 1 drawn: `files-v2/tv/01`–`08` (Drive › From Claude › 2026-11-25 Files round 1). Waiting for the owner.
  Proposed in it: pill top left on grid cards (the progress badge keeps top right); Exclude at once with the Undo
  notice; Add to library / Scan this folder progress in the row's pill (ring in the top bar); "No videos in this
  folder" with Show all files; the file menu grouped like the library long-press menu.
- Rounds 2 and 3 drawn too (owner asked for all three before reviewing one by one): `files-v2/tv/09`–`15`
  Connections (whole page; Test answer in the row; Remove with Undo; new connection and Edit forms with the one
  keyboard, Type as a stepper per RULES §8; sign-in for a found device; Network options moved from Settings under an
  Advanced heading) and `tv/16`–`21` Library Care (whole page with To fix and a "Kept by you" section holding Excluded
  from hero; To fix page with Fix match · It's right; Fix match showing the file, where it lives and what it's matched
  as now, the focused match growing for Match and return · Match and stay, "Best match" in its second line; Excluded
  from hero; Missing files as the sample sub-page; Scan one source with a button per source). Drive › 2026-11-25 Files
  round 2 Connections / round 3 Library Care. Round 4 drawn: `tv/22` Your Library (whole page, read-only) with a new
  By Source section (library videos and size per source, plus a by-connection-type line; real figures, not free
  space). Drive › 2026-11-25 Files round 4 Your Library. All four rounds waiting for the owner.

## 25 Nov — Search review started
- Owner chose Search first. Redrawn on today's rules: `search-v6/tv/01`–`08` (Drive › From Claude › 2026-11-25
  Search): before typing, a show and its world, a person with more than fits plus Menu on a library title, streaming
  still loading, Clear history's Undo notice, nothing in the library, the Voice key listening, progress A or B.
- Decided: progress A; Keep / Clear search history in Settings. Landing approved (`tv/09`, `10`). No Phone key
  (RULES §15). **Search done (25 Nov):** SEARCH.md rewritten; final set on Drive › 2026-11-25 Search › Final.
- Also 25 Nov: owner's saved notes → Parked: Seerr requests from Search (Plozz already does it), finer settings
  after Plozz (candidates listed). **Next episode on the hero** approved in principle for Details, before its coding:
  `next-episode/tv/01`–`03` (Drive › 2026-11-25 Next episode on the hero), A chosen (above the logo); Details tab: date folded into
  Status, no new row (agreed, `tv/04`). In BRIEF_0158_B and DETAILS.md.

## 25 Nov — Player done
- Player page sheet `docs/design/pages/PLAYER.md` (mock-ups `player-v16/tv/01`–`13`).

## 21 Nov evening — Player review started
- Player redrawn on today's rules: `player-v16/tv/01`–`07` (Drive › From Claude › 2026-11-21 Player): controls with
  Chapters, tab focused, Episodes, Playback Settings × 3 tabs, skip alone. Decided: Skipping steps, panel 700 px, edge
  outline+shadow over video, skip button far right with controls (`tv/08`), seek preview setting Off · Chapter
  pictures · Video frames, bugs (previews, age badge clipped). In the brief. No page sheet for the player yet: write `docs/design/pages/PLAYER.md` after.

## 21 Nov evening — Details done
- **Details done:** page sheet `docs/design/pages/DETAILS.md` rewritten from rounds 1–6. Done so far: library pages,
  Home, Details. Next page: owner's choice. Still to ask at the Playback Settings review: Skipping chips vs stepper.
  At the Files review: Library Care › Excluded from hero; Fix match showing the file.

- Done so far: library pages, Home (with one hero / one row, RULES §14d), the top-bar grey-box bug (brief).
- Details redrawn on today's rules: `details-v3/tv/01`–`06` (Drive › From Claude › 2026-11-21 Details; all four tabs shown on every frame, 06 Episodes): episode hero,
  Details tab with File and Location (Bitrate moved to Columns only), Extras, More Like This by service, More menu.
  Round 1 notes in the brief (tab line, Reception and people bigger, Container and Revenue out, More flows `tv/07`–`12`).
  Round 2 (`tv/02`–`15`, in the brief): hero foot instead of a title, Subtitles and Find online, Artwork scrolling,
  Delete wording, TMDB QR code, "On Netflix", the four kinds (`13`–`15`). Round 3 `tv/16`–`21` (top bar blur, long-press menus,
  Extras YouTube and player, Delete reworded); bugs from photos in the brief. Round 4 `tv/16`–`22` (blur fixed, margin 52 px
  with hero 1816, episode delete with earlier episodes, YouTube mark centred). Season card A (`tv/26`), season page with Season 1 in the facts line (`tv/25`), earlier-episodes stepper (`tv/28`):
  approved.
  After that: the Details page sheet (DETAILS.md) rewritten from rounds 1–5, then the next page. **Before coding: ask for diagnostics AND whether to check NOVA updates (CLAUDE.md).**

## 21 Nov — Home review
- Owner: one global hero (Home and Details identical, same code) and one global row design (Home and Details tabs;
  the player separate). Drawn `home-v3/tv/01`–`05` (Drive › From Claude › 2026-11-21 Home); RULES §14d (proposed
  measurements). Decided 21 Nov (RULES §14d): two-line description; first line under the hero aligned on Home and Details; no Move /
  Hide (order in Customise Home); cards 40 px apart, focus 8%, no overlap. Text block bottom-left; up to four genres. More menu and Customise Home drawn `home-v3/tv/06`–`08`; Customise Home with buttons on the focused row (owner chose it over
  Columns' OK-picks-up). Round 3 `tv/09`–`13` (Drive 9–13) waiting: trimmed Home More menu with Not on the hero,
  filling dot (8 s interval, after 30 s idle), Fix match / Remove icons, Kept off the hero in Customise Home, row
  settings and icon picker on today's rules. Round 4 `tv/14`–`18`: Exclude from hero (menu, Undo notice
  pointing to Files › Library Care › Excluded from hero, list page), icon picker under its row. Icon A. **Home done (21 Nov).**
  At the Files walkthrough: highlight Library Care › Excluded from hero (new; FILES.md › To settle).

## 20 Nov afternoon — Filters review
- Filters redrawn on today's rules: `library-pages/tv/35`–`40` (Drive › From Claude › 2026-11-20 Library Filters).
  Owner: Filters menu and Streaming services fine; Watched list icons = poster badges (`tv/41`, in the brief).
- Decided: Filters button sliders + "Filters · 2" when on (D); Genre shapes (B); Match ticked list (B). Streaming
  logo on posters parked (REVISIT_LATER).
- Year approved (`tv/43`); Order button width bug found and in the brief. **Filters done.**
- **Sort done (20 Nov):** final `tv/48`; one Size sort ("Average 2.2 GB · total 8.8 GB" for shows); **six posters a
  row** (`tv/50`). All in the brief and LIBRARY.md. Noted for later reviews: file name and location in Details'
  Technical information and on Fix match (page sheets › To settle; mismatch M1 in REVIEW_0158).
- **List view done** (20% fading row lines, badge spacing, `tv/55`). **Columns:** cap of seven approved (21 Nov);
  list of 16 approved; names follow what the page holds. **Columns done.**
- **Customise page done (21 Nov):** `tv/59`–`68` approved (steppers for 3+ choices, inline delete with Undo,
  keyboard under Page name, Last episode added icon A). New app-wide rules: RULES §8 (more than two choices step with
  Left / Right), §15 (keyboard over the panel under its row). **The library pages are done.** Next page: owner's choice.
- Then Sort, Order, List / Grid view with list view, Columns, Customise page on the own page.

## 19–20 Nov evening — library pages review (start here next time)
- **The phase (owner, 20 Nov): polish, not features.** Go through every part of each page and ask "does that look
  right? should it be tweaked?" New features (onboarding, Trakt list row, Media Transfers) wait; before any is built, revisit its design
  with the current rules and write its page sheet. See CLAUDE.md.
- **Installed: 0.158.7** (signed, run 44604872477). Part B paused; everything decided since is in `BRIEF_0158_B.md`
  (Coding merges this branch before each item). The owner reviews page by page; mock-ups for the TV go to Drive ›
  Supernova › Media › From Claude (dated folders); sources in `docs/design/proposals/rows-captions/` (`tv/` = 1920×1080).
- **Decided tonight (all in RULES, the page sheets and the brief):** corner progress pie replaces every progress bar
  (48 px, 3 px white rim, RULES §14c); row design A for every row (text over the artwork); library captions three lines,
  sentence case, box `#141619`, about 100 px; artwork line solid white 1 px; focus ring 4 px; menus and panels white
  outline 70% + dark shadow (§11); library toolbar 52 px boxes, 24 px either side of a line at 35% thinning at the ends;
  Customise page only on own pages; empty pages ("No movies yet", "will appear", plain icons, the animated ring);
  long-press menus and delete warnings (versions list, episode list with Not in library, Clean Up with the folder
  switch, "This can't be undone." only beside a focused Delete, summary line on its own); Home hero one button (More),
  heroes one size with the first row's heading showing; hero TV rules (next episode across seasons); page tabs take
  Files' look; app icon on `#111215`, no grain; reports to Download, backups via the folder picker; the facts-line order
  Edition · Resolution · HDR · Sound · Codec; R2 cause found (TopNavigation decides scroll-behind before the own page's
  library exists).
- **To ask at the Playback Settings review (owner, 21 Nov):** should Skipping (Off · Show button · Skip) step with Left /
  Right like every other 3+ choice row (RULES §8)? It kept chips in v15 (19 Nov, REVIEW_0157_2 PS9).
- **To remember at the Files review:** draw and settle the approved **To fix** row in Library Care (FILES.md, end).
- **Where we stopped (20 Nov, about 02:30):** Filters. The approved mock-ups `library-pages/23`, `24` were sent with how
  0.158.7 differs (counts on one line, genre/service lists tick in place with no Selected group, From / To step with
  Left / Right). The owner is to look at Filters on the Shield and say what to tweak; then Sort, Order, List / Grid
  view with list view itself, Columns; then Customise page on the own page.
- **Next in the library review:** the five toolbar buttons (Filters, Sort, Order, List / Grid view, Columns), then
  Customise page on the own page. Then the other pages, one at a time.
- **Reminder:** before Coding's next version, ask for the diagnostics report covering 19 Nov 14:30–14:45 (MobLand).

## 19 Nov — start here
- **Part B paused by the owner (19 Nov, evening):** read `docs/0.158/PART_B_PAUSED.md` first: what is done (in
  0.158.7, signed by run 44604872477), what is paused and why, and one decision for the owner (Reports and
  Backups folder: Download, or a folder picker with one Android grant). To install: 0.158.7 (the owner had 0.158.4).
- **Reminder (owner, 19 Nov): before the go-ahead for Coding's next version, ask the owner for the diagnostics
  report covering the MobLand delete, 19 Nov 14:30–14:45 local time** (D1 in `docs/0.158/REVIEW_0158.md`), and read it.
- Waiting for the owner: 0.158.7 installed (then make the whole-app walkthrough checklist), and replies on L1, R6
  (three row mock-ups), Files' tab look, A2 icon, S2, and the top-bar strip on library pages (R2, end of REVIEW_0158).
- **Owner, 19 Nov (afternoon): no Shield review until part B is finished.** Then make one whole-app walkthrough
  checklist from the final signed build (the report's "Review build" line), listing only what is built, with a short
  "not built" box per page. The 0.158.3 checklist (`docs/0.158/review-0158-3-checklist.html`) is superseded.
- **Installed: 0.158.3.** Supernova Coding is running the continuation of part B in a new window (prompt: merge this
  branch before each item; order in `docs/0.158/BRIEF_0158_B.md`, Playback Settings round two first).
- **Decided today:** panels `#16181C` at 99% (RULES §11); Playback Settings v15 (`player/33-v15`: 820 px, one line,
  Left/Right stepping, "Remember for this show", Skipping = Off · Show button · Skip); Settings page sheet
  (`docs/design/pages/SETTINGS.md`); speckle density 20, corners B, titles (RULES §1, §3, §19); Back and page position
  (RULES §16); Guest decisions (`docs/REVISIT_LATER.md` round 8); episodes and Settings added to part B.
- **How new notes reach Coding:** the owner sends them here; add them to the brief (fold into an item Coding hasn't
  reached, else a new group at the end); Coding merges this branch before each item.
- **Next session, first:** make the 0.158.3 review checklist (as `docs/0.157/review-0157-2-checklist.html`; artifact
  link in the owner's last review), covering part A and part B as built, plus H1/H2 and R2. Then take the owner's
  notes into a review file and the brief.
- **Open, for the owner:** a 0.158.3 checklist (offered); Guest mock-up; diagnostics report from 0.158.x (Drive ›
  Supernova › Media › For Claude); PL4 parked unless seen again. APKs: GitHub app hides artifacts; use Safari, desktop
  site, signed in (or allow this session to fetch from GitHub's storage and put APKs in Drive).

## 18 Nov
- 0.157.2 signed and installed (run 44020349261): much better. Owner: redesign first, then fix bugs on settled designs.
- **0.158 = library pages, Home, Search** + the new top bar (approved, mock-ups `files-review-0157-1/08`, `09` A),
  one side margin (the top bar's edges), connections by server, the full Player review. Settings and onboarding: 0.159.
- **Page sheets ready for 0.158:** `docs/design/pages/LIBRARY.md`, `HOME.md`, `SEARCH.md` (plus FILES, DETAILS).
  The owner won't critique Home or the library pages until the redesigns are built.
- Next: the owner reads the sheets, then gives the go-ahead for 0.158; write its brief then.

## Earlier (16 Nov), still current
## Ready (designed and approved)
- **Media Transfers** — complete: `docs/0.158/MEDIA_TRANSFERS.md`, mock-ups `docs/design/proposals/transfers-settings/`.
- **Trakt list as a Home row** — `docs/0.158/OWNER_NOTES.md`, mock-ups `docs/design/proposals/trakt-list-row/` (option B).

## To discuss
- **Users and tags** (out of 0.158 until settled): notes in `docs/REVISIT_LATER.md` ("Profiles", "Tags and views", rounds
  1–7), mock-ups `tags-views/01`–`06-v6-*`. Approved so far: shared tags, record who watched, editable users and tags,
  in Backup, one feature, delete-a-user options, Default user, Together hides one-person titles, nudges (v5), "Watch
  without Alex?", seasonal Home row, suggested tags. Open: "Ask every time" default user, per-user watchlist, Guest view.
  Parked: Trakt per user, per-user playback settings.
- **Episodes** (OK plays, long-press menu, deleting earlier episodes) and **network statistics by source** (with Files ›
  Your Library): `docs/0.158/OWNER_NOTES.md`.
- **Diagnostics that catch problems before the owner notices** (health snapshot, smoothness, speed, playback, leaks,
  Health summary with limits): on the roadmap.
- **Feature blueprint** `docs/research/FEATURE_BLUEPRINT.md`: pick ideas to take forward.

## Rules added today (all in RULES.md / CLAUDE.md)
- Current decisions live in RULES.md; replaced diary entries are marked. A sweep for old contradictions is still to do.
- Small menus fold inline (≤ about five buttons on the row).
- Fix match is one page on Files; from a title it offers Match and return · Match and stay.
- Streaming service order: the top of Your services is used everywhere.
- Mock-ups: full size, up to about four screens per picture; whole flow; the one keyboard in the app.
- Diagnostics read before each version ends with what the owner didn't see, with fixes.
- Revisit later: captions under the player's cards (match Home rows); panels whose rows swap with a choice (app-wide).

## Practical
- **Media swap in Google Drive (owner, 18 Nov):** `Supernova › Media` has two folders.
  - **From Claude (to view on the TV):** mock-ups to judge full screen (via Solid Explorer), one dated subfolder per
    topic (e.g. "2026-11-18 Background speckle"), files numbered in viewing order; 4K (3840 × 2160) when fine detail
    matters. Small comparisons the owner can judge on the iPad are sent in chat instead.
  - **For Claude (screenshots and videos from the Shield):** the owner's own screen captures (the Shield records
    screenshots and videos exactly as shown, unlike a camera). The owner names the file; Claude downloads it, and cuts
    videos into frames with ffmpeg (about 5 a second). Ask what to watch for and roughly when.
  - The Claude app takes photos only, so videos always come this way. Photos plus a line for looks; video for
    behaviour (focus jumps, timing, flicker).
- Push check: after every push confirm `git ls-remote` matches HEAD (a restart once left commits unpushed).
- Owner's notes while Claude is unavailable: `docs/INBOX.md` or a GitHub issue titled "Inbox: …".
- **22 Dec, late (discussion 13 continued):** Discover and request (Seerr) drawn, 12 frames, `pages/DISCOVER_REQUEST.md`;
  finer settings compared and all 25 drawn, `design/FINER_SETTINGS.md`. Both wait for the owner's look; neither is in
  the coding brief yet. Drive folders split by feature (owner asked). The AI feature lists (Gemini, ChatGPT) were
  triaged: shortlist of 11 in the chat (QR typing later dropped, owner 23 Dec: the Shield phone app already types and pastes into any box, so 10 remain) (Surprise me, gentler HDR subtitles, "What did they say?", worth upgrading,
  QR typing, back after a while, bookmarks, viewing year, PIN per user, playing at its best, go to a time); the owner
  hasn't chosen yet. Mark a moment found already built (Menu ×3, #108 not-proven).
- **23 Dec:** the owner's top five from the AI lists drawn (`proposals/ai-picks-v1`, Drive "2026-12-23 AI-list picks v1"):
  1 Surprise me and Something for Tonight rows (01–03), 3 "What did they say?" (04), 4 Worth upgrading in Library Care
  (05–06, needs Radarr/Sonarr, so after Seerr), 5 Playing at its best panel (07–08). 2 (gentler HDR subtitles) is
  finer setting F15, already drawn. Waiting for the owner's look; not in any brief.
- **23 Dec:** the owner asked for one standing guide to every mock-up folder since 21 Dec. It is a private Claude
  artifact, "Supernova mock-ups to look at", pinned to the owner's sidebar (13 folders, 96 pictures, each with a tick
  box). **Whenever new mock-ups go to Drive, add them to that artifact** (republish it), so the owner never has to ask
  for the brief again.
- **Folder go-ahead rule (owner, 23 Dec):** the pinned guide has a tick and a note box per picture. Ticked with no note =
  approved as it is. **No change to a folder's design or code until the owner pastes that folder's "Mock-up folder
  done … Go-ahead for this folder" block** (sent only once every picture in it is ticked). The owner works folder by
  folder, in any order. On receiving one: write the changes into the owner notes and the page sheet, open an issue for
  each change, and add the folder's work to the next coding brief; never act on a part-finished folder. This applies
  to the approved folders too (already built in 0.161: their changes go into a later build).
- **Review method changed (owner, 23 Dec, later):** the note boxes don't suit the owner (the iPhone keyboard's
  microphone stops when they switch to Drive; the Claude app's keeps listening). So: **one folder at a time in the
  chat.** Claude posts that folder's picture-by-picture description; the owner looks in Drive and dictates notes in
  the chat; a folder is done when the owner says so (that is its go-ahead). The pinned guide stays as the list of
  folders and pictures. Started with Finer settings.
- **Review copies (owner, 23 Dec, late):** to save dictation, every mock-up folder now has annotated review copies:
  amber numbered boxes on what is new or changed, with the numbered notes in a panel under the picture (keeps the
  picture as large as possible). Made by the shared `redraw-0159/common.js`: each proposal folder has a `review.js`
  (`{frame: {file, title, intro?, notes: [{find, note, box?, up?}]}}`); render with `REVIEW=1` (and `FONT_DIR` set in
  the same shell) to write `review/<NN title> - review.png`; `DUMPTEXT=1` prints each frame's text for writing notes.
  Drive was flattened (owner asked) into 10 folders named "<feature> - review" under the mock-ups parent, each with
  the review copies, numbered to match the chat descriptions, and a "Clean originals (no notes)" subfolder. The old
  dated folders (and "Fixes", whose fixes are in the current renders) were trashed. Finer settings is now 11 pictures
  (F10, F13, F18 dropped; F26 the mixed-language show added); users and tags is one folder of 30 (folder rules and
  groups are 19–28). New mock-ups get a `review.js` too.

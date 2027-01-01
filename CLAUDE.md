# Supernova — start here

This file is read automatically by Claude Code. It tells any new session, person or AI, where the project stands
and how the owner works. **If you are new: read this file, then the "Start here" list, before doing anything.**

## What Supernova is

- An Android TV media player for the owner's **NVIDIA Shield** (52" TV), forked from **NOVA Video Player**
  (Archos). TV only: no phone or tablet layouts.
- Package `app.supernova.player`. Current released version **0.162.2** (code 1623), signed 1 Jan 2027 (run 53070670556 from conformance 53062995408; brief `docs/0.162/BRIEF_0162_2.md`, the audit's second opinion; the audit is closed with it). **Next:** 0.163.1, by the builder and the inspector (`docs/0.163/BRIEF_0163_1.md`), beside the owner's walkthrough (`docs/0.162/WALKTHROUGH_0162_1.md` and `WALKTHROUGH_0162_2.md`, both on 0.162.2); 0.158 was signed by
  run 44426716646 of `.github/workflows/supernova-0157-qa.yml` (artifact `supernova-0157-signed-qa`); see
  `PROJECT_STATUS.md`. Google Drive
  delivery is not configured.
- The owner is reviewing 0.156 on the Shield: notes in `docs/0.157/REVIEW_0156.md` (order from
  `docs/0.156/REVIEW_BY_PAGE.md`). Next version **0.157**: `docs/0.157/OWNER_NOTES.md`, Codex `BRIEF_0157.md`.

## Start here, in order

1. This file. Then `docs/INBOX.md` and any open GitHub issue titled "Inbox: …": notes the owner left while Claude was
   unavailable; deal with them first.
2. `PROJECT_STATUS.md` — what is released, what is in progress, what is waiting for the owner.
3. `docs/0.156/RELEASE_LIST.md` — everything in the next version, with a Progress section.
4. `docs/0.155/OWNER_NOTES.md` — the owner's reports, numbered, with each decision and approval.
5. GitHub Issues (milestone `0.156`, labels below) — one issue per item.
6. `docs/codex/HANDOVER.md` and `docs/codex/HANDS_OFF.txt` — what Codex is doing and which files are whose.
7. `docs/REVISIT_LATER.md` — **Parked**: every idea not assigned to a version (the roadmap's Parked column). "Park
   that" adds to it; anything the owner raises that matches a parked idea is added to that idea's notes.
8. `docs/DISCUSSION_HANDOVER.md` — for discussion sessions: roadmap, parked ideas, the users-and-tags feature.
9. `docs/ROADMAP.md` — the **roadmap** (a document; the old picture is retired): Undecided (**Ready**: designed and
   approved, waiting for a version; **To discuss**) · 0.157 · 0.158 · Parked. Keep it current whenever something moves.
   **After every roadmap change, send the file to the owner in the app** (to view in Claude, not only a GitHub link).
10. `docs/research/FEATURE_BLUEPRINT.md` — the owner's research blueprint of possible future features (not a to-do
    list), each line marked built, planned, parked, new idea or to check.

## How the owner works

- **British English.** Plain words. Short, simple replies when asked. Humour welcome.
- **The loop:** the owner sends photos or videos from the Shield → Claude writes each point into the owner notes
  → Claude makes mock-ups → the owner approves → **code only after the owner's go-ahead**.
- **Mock-ups:** send only final ones, as one numbered group, with captions only. No owner notes or annotations
  inside the designs. Panels sized to their content. Up to about five inline choices; more go in a side panel.
- **Mock-up frame (owner, 12 Nov 2026):** every mock-up picture gets a thin light-grey frame round its edge (not part of
  the design) so its edge shows on a dark screen.
- **Whole picture (owner, 13 Nov 2026):** a mock-up shows the whole panel or page top to bottom, made as tall as needed,
  even if the real screen scrolls: the owner can't critique what they can't see.
- **Whole flow (owner, 15 Nov 2026):** a mock-up shows every screen the drawn pieces lead to (e.g. a menu's "Edit …"
  row, what "New tag" opens, the keyboard step), across as many frames or pictures as needed, so the owner never has
  to ask "and what does that open?".
- **Fewest mock-ups (owner, 12 Nov 2026; mindful of usage):** one picture covers as many things to assess as can be
  seen together on one screen; never one picture per item. Applying agreed rules (`docs/design/RULES.md`) to an
  approved page needs no mock-up (at most one sample screen); only genuinely new pieces are drawn. With each picture,
  one line in the message (not on the picture) says what is new to look at.
- **Colours from screenshots only (owner, 5 Dec 2026):** the TV gives photos and videos of the screen a colour cast;
  judge colours from Hold-Home screenshots, never from photos or videos (use those for layout, focus and timing).
- **Check the whole picture (owner, 14 Dec 2026):** every screenshot or video the owner sends is checked as a whole,
  not only the part they point at. Answer their point first, then compare everything visible against what it should
  be (`docs/design/RULES.md` and the page sheet in `docs/design/pages/`): sizes, gaps, margins, alignment, line and
  box styles, focus, wording, icons, artwork edges. **Measure, don't eyeball:** on Hold-Home screenshots, measure the
  pixels (gaps, heights, brightness) and compare with the numbers in the rules; colours only from screenshots, not
  photos. List what differs under "Also spotted", each with its R number in the version's review notes and a
  proposed fix, so the owner can approve. (The tab-to-line gaps differed on every page for weeks and were only
  found once measured.)
- **Reviewing a page (owner, 17 Nov 2026):** one page at a time; when moving to a new page, first send its latest
  mock-ups (for a side-by-side look) and its checklist from the page sheet (`docs/design/pages/`).
- **Signing: standing approval (owner, 17 Nov 2026).** Sign every version as soon as the conformance run of the exact
  same source is green, without asking; tell the owner it is signed and where the APK is. (Replaces "the owner approves
  every signing".) Publishing anywhere else still needs the owner.
- **Owner's walkthrough every version (owner, 3 Dec 2026).** Tests and renders miss things the owner sees on the Shield
  (the Details clipping, the solid top bar on the own library page). After each version is signed, give the owner a
  walkthrough list, page by page in the app's order: what changed on each page, with the items marked "not proven"
  first. The bugs the owner finds go into that version's review notes and are fixed first in the next build, ahead of
  new items.
- **Release notes for every APK (owner, 19 Nov 2026).** Every signed APK, even a point release with one fix or
  tweak, gets its own release notes: its own section in `docs/<version>/RELEASE_NOTES.md` (e.g. 0.158.1, 0.158.2 …)
  and its own entry, with its date, in the app's About › What's New. **With every signing, also bring `main` forward
  to the signed source and update the README's "Current version" line**, so the GitHub front page is never behind.
- **This repository is public** (a GitHub fork of NOVA). Never put the owner's personal details in it: account
  names, email, location (country, city, time zone names), addresses, device names, real storage figures. Say "local
  time". Mock-ups and tests use made-up names (owner, 12 Nov 2026). The owner intends to make it private; it may go
  public again one day, so keep to this rule either way.
- **Never paste keys, passwords or OAuth secrets** anywhere (chat, commits, issues). The OMDb key is not built into
  the app (owner decision; see `docs/REVISIT_LATER.md`).
- **No AI model names** in commits, code, comments, issues or PRs.
- **Only the media matters (owner, 12 and 15 Dec 2026):** the owner is happy to refresh everything and lose
  everything except their media files; settings, logins, history and old backups are "a switch here, a login
  there". So removing or reworking a feature needs no safeguards or migrations for old data or backups, unless the
  owner asks. Never touch, move or delete media files.
- **Readable code:** one statement per line, lines ≤ 120 characters, no crammed one-line methods.
  `tools/test_code_layout.py` enforces it; `docs/codex/REFORMAT_QUEUE.txt` lists old files still to reformat (their
  counts may only go down).
- No pull requests unless the owner asks.
- **Diagnostics before coding (owner, 6 Nov 2026):** whenever the owner gives the go-ahead to code a version, first
  remind them to send the latest diagnostics report from the Shield, and read it for faults to fix in that version.
  **The read ends with what the owner did not see (owner, 16 Nov 2026):** faults, slowness, memory and anything else the
  report shows, each with a recommended fix, so the report catches what eyes on the screen miss.
  **Also ask about NOVA (owner, 21 Nov 2026):** at the same moment, ask the owner whether to check NOVA Video Player
  for new releases and unreleased code changes since our last catch-up (e.g. the new IntroDB API), and list anything
  worth bringing in for that version.
  **NOVA in small helpings (owner, 11 Dec 2026):** no separate NOVA catch-up builds. Keep each build small and add a
  few of NOVA's most useful changes to it (Claude picks the top few from the list in the version's NOVA file; the owner
  approves). The library bundle (FFmpeg and the other native libraries) needs the engine rebuilt, so it still goes in
  a build of its own unless the owner says otherwise.
- **Weekly rhythm (owner, 17 Dec 2026):** one week a coding run that ends with a signed build and a full stop; the
  next week the owner's walkthrough and refinement discussion (no coding); and so on. No coding runs during a
  walkthrough week (usage). **The usual pattern, not a strict rule:** something clearly broken that the owner flags
  can be fixed at any time. **Order from 17 Dec:** 0.158.26, then 0.159.1 (the clean-out, `docs/0.159/BRIEF_0159_1.md`)
  in the same run; the owner walks through both on 0.159.1; the refinement fixes (was 0.158.27) open the next coding
  run; then the engine build and the speed build. This replaces the order in the paragraph below.
- **Foundation phase (owner, 12 Dec 2026; 13 Dec: one more refinement round):** 0.158.26 (Brief H, with the pure
  black background), then the owner's walkthrough and **one last refinement build, 0.158.27**, for what it finds
  (the black background's refinements and any other tweaks). Then 0.159 as three
  builds, each with the owner's walkthrough: 0.159.1 the rest of the NOVA clean-out, 0.159.2 the engine, 0.159.3
  the speed pass; then 0.160, the bug hunt and spring clean; then one polish build, onboarding and the owner's fresh
  install. **During 0.159–0.160, new tweaks (looks, wording) are written on `docs/POLISH_AFTER_0160.md`, not built;**
  real bugs (something broken) are still fixed first in the next build. A genuinely broken page is always a bug.
- **Polish phase (owner, 20 Nov 2026; ends with 0.158.27):** the current work is improving what exists, page by page, element by element
  ("does that look right? should I tweak that?"), not adding features. New features wait until this phase is done:
  onboarding, the Trakt list row and users and tags are under ROADMAP › Ready for deployment; Media Transfers waits for a refresh. Required improvements
  (the diagnostics upgrade, the NOVA clean-out, bug fixes) go ahead. When something new comes up, park it.
  **Stability first (owner, 30 Nov):** after the next build, as many refinement passes and builds as it takes before any new
  feature; new features start only once the base is solid (no recurring bugs, UI finished). If the owner asks to add a
  feature to a build, don't refuse: remind them, briefly, that they wanted to finish refining first, and do as they
  then decide.
  **Before anything under ROADMAP › "Designed, needs a refresh" is built:** (1) redraw its designs with the rules as
  they are then and get the owner's check, (2) write its page sheet in `docs/design/pages/`; it then moves to "Ready for
  deployment" (owner, 30 Nov), which holds only fully designed, approved features with page sheets.
- **Freedom to rethink options (owner, 6 Nov 2026):** when redesigning, existing choices (from NOVA or earlier
  Supernova) are a starting point, not a constraint. Add, remove, merge or reword options and settings where it
  suits (e.g. Sleep timer becomes "Stop playing at" with clock times). Still propose; the owner approves.
- **Everything new the owner raises (features, bugs, anything) goes into 0.157.** 0.156 is fixed at its 45
  approved items (owner, 5 Nov 2026).
- **Consistency first (owner, 12 Nov 2026):** before asking the owner how something should look, read or behave, check
  whether the same thing is already decided elsewhere in the app (e.g. Details' "Resume S2 E2" wording, the open-in-app
  streaming button) and follow that. Only ask when nothing already settles it.
- **Current decisions (owner, 16 Nov 2026): `docs/design/RULES.md` holds every current decision, design and
  behaviour; the owner notes are the history.** Check RULES.md first; when anything changes, update it the same day and
  mark the old diary entry "Replaced <date>: see RULES §n". Never act on a diary entry without checking it there.
- **Design rulebook (owner, 12 Nov 2026): `docs/design/RULES.md` holds every agreed design rule.** Read it before
  drawing any page; build from it and only ask the owner what it does not settle; record every new decision there the
  same day. The summary below is kept for quick reference; RULES.md wins if they differ.
- **One keyboard (owner, 12 Nov 2026):** every text box uses the one shared keyboard; changes and fixes are made once
  and apply everywhere. Focus starts on T and stays on the key just pressed.
- **Global look (owner, 5 Nov 2026):**
  - **Direction: every page becomes plain charcoal `#16181C`, content straight on it; Space Black is being retired**
    (owner, 7 Nov 2026). **Not a blanket switch:** each page changes only after it has been reviewed on charcoal and
    its elements adjusted (as done for Files and Details). Pages not yet reviewed keep Space Black until then.
  - Pop-ups, menus and side panels are `#16181C` at 99% with a white outline at 70% and a dark shadow (owner, 19 Nov;
    RULES §11), and the focused item is filled white with black text and icon.
  - Every menu: each item has its own icon (no two alike in one menu), the current choice is a tick on the right,
    and the menu is only as wide as its longest item plus the standard padding (owner, 6 Nov 2026; 0.157).
  - In choice rows the chosen option sits in a small chip; single values are plain white. No blue for values.
  - **Artwork edge (owner, 7 Nov 2026; replaces the 28% edge/white ring):** every piece of artwork — both heroes
    (Home and Details), every row card (Home, Details tabs: Seasons & Episodes, Extras, More Like This), the player's
    Chapters/Episodes strip and library-page posters — has one thin white line exactly on its edge (solid white, 1 px at 1080p; 19 Nov) with a
    soft inner shade just inside it, so the edge shows on light and dark artwork alike. Every item has the edge all the
    time. **Focused artwork grows and gets a solid white ring, 4 px at 1080p** (owner, 12 Nov 2026; 4 px from 19 Nov), with space around it so
    the grown card never crowds a line or heading. Hero cards show focus on their first button instead. Mock-ups
    `details-background/07-v17-top`, `tab-style/15-v3`. No blue caption bars.
  - **Focus and path (owner, 12 Nov 2026), everywhere incl. top bar and tabs:** white box with black text and icon =
    where the remote is; bright white underline = the step you just came from; dull underline = everything else on
    your path, including the open tab ahead of the remote. Moving along tabs switches the page; the top bar switches
    after a short pause. Mock-ups `tab-style/08`–`15` (v3). Focus mock-ups are checked by the owner reading them
    without captions.
  - **Text on the page (owner, 7 Nov 2026):** label/value pairs everywhere use soft near-white labels (`#C9D3E6`) and
    pure white, bolder values; "Unknown" stays quieter. Difference by weight, not dimness. Mock-up
    `details-background/08-v17-details-tab`.
  - **Sections and headings (owner, 12 Nov 2026):** every section heading has an icon. A heading sits clearly closer to
    its own content than to the section above (about 26 px below it, 64 px above it at 1080p), so it reads as a heading,
    not as part of the list. Sections are split by that gap, never by a line. Lines go only between rows you can select,
    never under the last row; plain information has no lines. Mock-up `search-flat/17`–`21`.
  - One row card size everywhere (16:9, 400×225 px at 1080p; focused 440×248).
  - Home and Details heroes the same size (1776×820 at 1080p), with the next row or tabs peeking below; Home has
    carousel dots. Tabs follow the focus-and-path rule above.
  - Missing information says "Unknown"; rows are never removed.

## Definition of done (owner, 17 Nov 2026)

0.157 and 0.157.1 shipped redesigned pages whose buttons still opened old NOVA and three-panel screens, ticked as
done from still renders. From now on a redesigned page is done only when all of this holds:

1. **One page sheet per page** in `docs/design/pages/` (e.g. `FILES.md`): its latest approved mock-ups, every element,
   and **every action with where it leads**. Build from the sheet, not from the diaries; when a decision changes, the
   sheet changes the same day. The sheet wins over older docs (`docs/design/NETWORK_FILES.md` and the like).
2. **No old screens:** a test lists the NOVA and three-panel screens that may never open from a redesigned page; the
   build fails if one does.
3. **Every action pressed:** each row in the sheet's action list is checked with a render of where it leads (and its
   focus), not only the page at rest. Focus never lands in the top bar unasked.
4. **Realistic test data:** long names, several drives and connections, empty folders, items needing a look.
5. **A plain "not built" list before every signing,** sent to the owner, so nothing missing is found on the Shield.
6. **Smaller versions:** a page and everything behind it is finished before the next page starts.
7. **Proof, or it isn't done (owner, 30 Nov: builds came back with items reported done that weren't, e.g. the own
   library page's solid top bar).** Every item in a brief gets a line in that version's `DONE_CHECKLIST.md`: the item,
   the test that proves it (a test that failed before the fix and passes after) and the render that shows it beside
   its mock-up. `tools/test_done_checklist.py` runs in conformance and **fails the build** if any item marked done
   names no test, names a test that doesn't exist, or has no render (it catches false claims only). **An item that can't
   be proven never stops the run** (owner, 30 Nov): mark it "not proven" with what was tried and why, move on to the
   next item, and report it plainly; signing goes ahead with the honest list.

## Working unattended (owner, 17 Nov 2026)

When the owner sets Supernova Coding going (often overnight), **the aim is hands-free (owner, 26 Nov): after the starting
prompt, finish everything in the brief without the owner.** A signed APK is the result at the end, not a deadline or
a finish line; there is no "night ending": keep going until the brief is done, signing finished work along the way.
**"An APK ready when I wake" means no input needed from the owner, not a time limit: still running when they wake
is perfect** (owner, 26 Nov):
- **Never sit idle while a GitHub build runs.** Start it, carry on with the next item, check the run when it ends.
- **Wake when the run ends, not at a guessed time (owner, 4 Dec).** A run can fail in minutes. When waiting on a run,
  start a background watcher (Bash with `run_in_background`) that polls the run every 60 s with `gh api` and exits as
  soon as its status is `completed`; the session is woken the moment it ends, pass or fail, at no cost while it waits.
  Keep a `send_later` at the run's expected end only as a fallback in case the watcher dies.
- **Never end a turn while work remains (owner, 26 Nov).** A finished turn stops the session: nothing wakes it when a
  build ends, so it looks idle all night. Keep working the next item while runs go. If there is truly nothing left to do
  but wait for a run, first book a wake-up with `send_later` (claude-code-remote; about the run's remaining time, e.g.
  40 min, message "Check run <id> and carry on with BRIEF …"), then end the turn; on waking, check the run and carry on.
  Before any turn ends, ask: is everything in the brief built, signed and reported? If not, book the wake-up first.
- **Signing is not the finish line (owner, 26 Nov).** A signed APK means "there is something to install", not "done".
  After each signing carry straight on with the brief until its list is empty, day or night; sign each finished page
  as the next point release so the newest work is always installable (not in a run split into steps: see below). Stop only when nothing in the brief is left.
- **The final report comes last (owner, 2 Dec).** Write the run's final report (and remove any "run active" marker)
  only when the brief's list is empty, or when every item left is genuinely blocked, each with its reason. A signed
  APK, a red build or a long wait is never a reason to wrap up: the 2 Dec run nearly finished after stage 1 of 8.
- **Usage limit (owner, 2 Dec).** If the account's usage limit stops the run, book a `send_later` for just after the
  reset time the limit message gives (e.g. "resets 10:50pm (UTC)" → 22:52 UTC), with the brief and the next item in
  the message, so the run resumes by itself instead of when someone happens to look.
- **Steps with build-ready pauses, one APK at the end (owner, 12 Dec; replaces "one APK each step", 6 Dec).** A
  brief may split a run into a few steps. Per step: build everything in it; run conformance on that exact source,
  fix what fails; while its runs go, **only watch them and fix that step's failures: start nothing from the next
  step**. When green: update the done checklist and PROJECT_STATUS, push, then **stop**: one short message ("Step n
  of m done, conformance green (run …), next: …"); book no `send_later`; end the turn. **No signing, release notes or
  walkthrough between steps** (owner: a mid-way APK can't be reviewed, because its faults may be booked for a later
  step). The owner checks their usage and answers **"continue"** or **"stop"** (write the not-built list and the
  final report, and end). After the last step: sign, release notes, What's New, walkthrough, `main` forward. Only
  if the owner asks, sign the last green step as a partial build marked "not for review". These rules override
  "never sit idle while a build runs" and "never end a turn while work remains" for that run only.
- **What the owner is waiting for comes first (owner, 26 Nov).** When a brief holds the owner's redesigned pages, build
  those first, one page at a time to its sheet, unless the brief says otherwise; fixes fit around them.
- **Don't stop for questions.** Use best judgement, follow the rules and page sheets, and list every judgement call
  for the owner at the end (with the reason), so they can be changed later.
- Push after each finished item, so nothing is lost if the session stops.

## Who does what

- **Claude:** everything the user sees (layouts, screens, focus, wording), integration of Codex's work, builds,
  tests, signing (when approved), owner notes and mock-ups. Works on `claude/supernova-github-access-yfhe89`.
- **Codex** (another AI, run by the owner): non-visual work — engine, data, diagnostics, scanning, backup — on its
  own branch (currently `codex/0157-2026-11-06`). Never touches main, `.github/`, Gradle or files marked
  hands-off. Its briefs are in `docs/codex/` (0.157: `BRIEF_0157.md`, `BRIEF_0157_B.md`, then `BRIEF_0157_C.md`, `BRIEF_0157_D.md`). It reports each finished Part in
  `docs/codex/HANDOVER.md`; Claude then builds, tests and merges it.
- Both can work at the same time because `docs/codex/HANDS_OFF.txt` splits the files.
- **Codex paused (owner, 12 Nov 2026):** the owner has no Codex usage for now. Do not assign Codex work; Claude does
  the engine/data jobs too (including unstarted `BRIEF_0157_D.md`) until the owner says Codex is back.

## Branches and repositories

| What | Where |
| --- | --- |
| Working branch (all current work, builds and signing) | `claude/supernova-github-access-yfhe89` |
| Codex's branch | `codex/0157-2026-11-06` (0.157); 0.156 work was on `codex/0155-code-2026-11-04` |
| `main` | The GitHub front page. Same as the working branch since 5 Nov 2026; brought forward after each signed release. Old main kept as `archive/main-2026-11-05`. |
| Native engine archive | `native-archive-0146` |
| Supernova's changes to NOVA's libraries (0.159.6 on; no more patch files) | `library/medialib` in `heretoecode/aos-MediaLib`; `library/filecore` and `library/avos` (the engine) here. Commit there, push, then put the new commit in `.github/build/libraries.json` (and `engine-supernova159.lock.json` for the engine and FileCore) |
| `heretoecode/aos-MediaLib` | Fork used by **every** build. Keep. |
| `heretoecode/aos-AVP` | Not used. Archived by the owner on 5 Nov 2026 (read-only). |

Finished session branches are deleted once their work is in the working branch (owner, 22 Dec 2026); `archive/*` is
history, leave it alone. Never delete a branch a session is still using.

## Build, test, sign

Everything that is signed builds on GitHub Actions. Claude's container has no Android SDK to begin with, but single tests
can be run there: `docs/foundation/LOCAL_TESTS.md`.

1. **Conformance** — `.github/workflows/supernova-0157-conformance.yml` (manual dispatch on the working branch,
   50 to 85 minutes, usually an hour). Builds the unsigned APK and runs every JUnit/Robolectric test, lint and the tooling checks.
   A new dispatch cancels one already running.
2. **Failures** — `.github/workflows/report-test-failures.yml` with input `run_id` lists the failing tests.
3. **Signing** (only when the owner says so) — `.github/workflows/supernova-0157-qa.yml` with input
   `conformance_run_id` (a green conformance run of the exact same source). It signs with the established
   certificate in the `supernova-foundation-signing` environment. The signed APK is the run's artifact.
4. **Other tools:** `preview-renders.yml` renders real Android screens for mock-up checks; `lint-report.yml`;
   `report-artifact-digests.yml`. `supernova-0159-engine.yml` builds the
   engine (about 25 minutes, by itself when its lock or recipe changes); its run, commit and SHA-256 go into
   `.github/build/engine-supernova159.release.json`, which conformance, renders, lint and signing all read.
5. Local checks Claude can run: `python3 tools/test_code_layout.py`.

The version history the app shows (About › What's new) comes from `assets/foundation/release-history.json`, which
points at `docs/0.135/` … `docs/0.156/`. **Do not move those folders.**

## Where things live

| Folder | What |
| --- | --- |
| `docs/0.1xx/` | Each version's records (release report, QA, owner notes). |
| `docs/design/` | Design rules and every mock-up (`proposals/<topic>/`). |
| `docs/codex/` | Briefs for Codex, its reports, findings and the hands-off list. |
| `docs/foundation/`, `docs/nova/` | Fork set-up, signing set-up, NOVA upstream notes. |
| `docs/archive/` | History only: old Preview-era files and early planning. See its README. |
| `docs/Future Development/` | The old FD-xxx idea register (its open items now live in Issues). |
| `docs/issues/` | The source files for the GitHub Issues, labels and milestones. |

## GitHub Issues (owner, 22 Dec 2026: Issues is the list of findings)

- **Every finding gets an issue:** each new R number (the owner's walkthrough, a diagnostics read, an audit, "Also
  spotted") is opened as an issue titled "R278: …" the same day, with labels and the version milestone. The review
  notes keep the owner's words and the decision, and link to the issue (`#n`); they don't duplicate it.
- **Fixes close their issue:** the commit that fixes it says "Fixes #n"; it closes when `main` is brought forward at
  signing, so "closed" means "in a signed build". An item that only the Shield can confirm gets the `not-proven`
  label and stays open until the owner (or a diagnostics report) confirms it.
- **Public repository:** issues follow the same rule as the code: no personal details, and no screenshots showing
  account names, folders or storage figures.
- Labels: `bug`, `design`, `feature`, `not-proven`, `player`, `home-details-search`, `network-files`, `settings`,
  `diagnostics`, `engine`, `docs`, `parked`, `decision-needed`, `codex`, `claude`. Milestones: `0.160` (the festive
  run and its walkthrough), `0.161` (the first feature build: issues #103–#107, #78, #121). Parked ideas carry `parked` and no
  milestone; anything waiting for the owner carries `decision-needed`.
- Tidied 22 Dec 2026: the 47 issues from 0.156 closed as shipped; Profiles (#79), Downloads (#91) and the Details
  redesign (#99) closed as replaced or built.

## Golden rule — keep it current

Conversations are not stored anywhere else. **At the end of every session** (or whenever something is decided):
update `PROJECT_STATUS.md`, the owner notes, the release list's Progress section and the affected Issues, then
commit and push. A new session must be able to carry on from GitHub alone.

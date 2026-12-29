# Brief: 0.162.1, the walkthrough refinement build (owner, 29 Dec 2026)

**Go-ahead (owner, 28–29 Dec):** code everything found and approved in the 0.161.2 walkthrough, plus the queued
items and the audit's speed check, as **one build with one signed APK at the end**. The walkthrough was cut short
on purpose (usage): Movies, TV Shows and your own pages, Menus, the Top bar and the rest of Home, Details and Settings
were not walked; they are walked first on this build. Nothing from those pages is in scope unless an issue below names it.

Follow CLAUDE.md throughout: RULES.md and the page sheets first (RULES holds the decisions of 26–28 Dec: grey box for
the open tab, rows that run on, row card caption, focused row ink, heading over rows, scan status, choosing between
copies); Definition of done (every item a line in `docs/0.162/DONE_CHECKLIST.md` with a test that failed before and
passes after, and a render where anything visible moves; "not proven" never stops the run); made-up names; no personal
details (the owner's connection is "SFTP 1" in every test, render and note); push after each finished item.

## How the run goes (owner, 29 Dec; overrides "Steps with build-ready pauses" for this run)

- **One step, no stops.** Code every item, one area at a time, pushing as each is done; then conformance on the
  finished source, fix what fails, sign 0.162.1 (standing approval), paperwork, final report.
- **Hands-free across the usage limit (owner, 29 Dec).** The owner's weekly usage is nearly spent and resets on
  Wednesday. The run is meant to use up what is left; when the allowance runs out, the session simply stops
  mid-work (it cannot act once the limit is hit, so it cannot book anything at that moment). So:
  1. **First thing, before any coding:** book one `send_later` for the reset time the starting prompt gives (just
     after it), with the message "Usage has reset: git pull, re-read docs/0.162/BRIEF_0162.md and
     docs/0.162/DONE_CHECKLIST.md, and carry on from the first item not done."
  2. **Keep the checklist current as you go** (push after each item, mark it in `DONE_CHECKLIST.md`), so the wake-up
     knows exactly where to resume; a half-done item is pushed with a note of what is left.
  3. **On the wake-up:** git pull, re-read this brief and the checklist, check any GitHub run that was going, and carry
     on. Don't start over and don't redo finished items.
  4. If the wake-up arrives while you are still working (the limit never hit), it waits for the turn to end; just
     carry on.
  5. If a limit message ever shows while you can still act, book another `send_later` for just after the reset time
     it gives.
  Never wrap up early because of usage: running out is expected, not the end of the run.
- **Never idle while a run goes; wake when it ends** (background watcher; `send_later` only as a fallback).
- **Don't stop for questions:** judgement calls in `docs/0.162/JUDGEMENT_CALLS.md`, with the reason.
- Version **0.162.1**, version code one above 0.161.2's (1621). The What's New entry and version go in **before**
  conformance (signing refuses if anything but `docs/` changes after).
- **Diagnostics:** read (report of 29 Dec 01:30): issues #333–#338 below. **NOVA:** see the starting prompt.

## Order

### 1. Broken things first
- **#300** crash after downloading a subtitle (scan lock wait cancelled → IllegalStateException).
- **#313** scheduled SFTP scan crashes (Context null in SshjUtils) · **#335** a scan starts again straight after itself.
- **#314** copies pause for scans every ~30 s and arrive unmatched; when a kept server copy's local copy later turns up
  matched, remove the server copy then (if the setting is on) or offer it in Transfers (see the issue's comments).
- **#333** Home: the library read again and again (33 reads for 14 visits), main-thread reads while Home opens ·
  **#334** Settings: 26.5 % slow frames, a library query on the main thread.
- **#312** diagnostics judge the player at 60 Hz after the TV switches to 24 Hz · **#336** say why artwork failed,
  group Android's repeated closing records. · **#337** focus lost on Files after an action, and the report names where each slip happened. · **#338** the six diagnostics improvements (why, where and how sure: the cause of each slow press, why the library was read, which text is cut, a timeline of what the owner did, slow frames moving vs still, small samples flagged).

### 2. Everywhere (shared pieces: change once)
- **#321** the open tab wears the top bar's grey box on every tab row, no underline (mock-up `tab-grey-box/02`; the
  page sheets carry a note).
- **#320** rows that run on: whole rows, next heading whole, a soft fade with a down arrow; one gap between rows on
  every Details tab; card title and second line about 10 px apart on every row card; plain YouTube stills for extras.
- **#322** focused row ink (title and icon full ink, second line about 75 %, storage bar dark) · **#325** headings
  about 19 px above their first row's focus box.
- **#330** the shared notice: grows to fit (Undo cut off), every button has its word, matched title not the folder
  name, "follow it" for one.
- **#331** menus as wide as their content, always open whole; a **More** button on every focused Files row.
- **#315** choosing between copies: facts line, size and where it lives, place icon, Shield copy first (rule in RULES,
  mock-up `versions-315/01`).

### 3. Page by page
- **Player:** #289–#298, #301–#304, #306, #307 (each issue holds its fix and approval; #290: keep the soft shadow as
  designed; #301: the Subtitles switch fetches the best match by itself).
- **Search:** #308–#311.
- **Details:** #304 (Restart in the show's More menu), #305 (Fix match's old NOVA progress box), #317, #318, #319.
- **Home:** #299 (the hero jumps while Right is held).
- **Files and Transfers:** #323, #324, #326, #327, #328, #332 (folder picker opens folders straight away, proper
  icons, no system folders); **#212** a connection's folders as rows of their own (FILES.md P61, drawings
  `refine-0158-19/tv/05`–`07`, approved 4 Dec; read against RULES first).
- **Settings:** #322 and #325 above; the Settings rows in the issues of section 2.

### 4. Small features the owner approved
- **#316** the Tags list: suggested tags first, tick as many as you like, the list stays open (USERS_TAGS.md row 06,
  mock-up `suggested-tags-list/01`–`02`).
- **#329** Copy to this device from a held poster's menu and from Details' More menu (a show: this season / the whole
  show), only for a title on a connection with no copy on the Shield; reuses Files' copy.

### 5. The audit's loose ends (`docs/0.160/DEEP_AUDIT.md` › Loose ends)
Network options shows the newer SFTP and SMB methods as on before they were set; the subtitle sample in Settings shows
the chosen font; tests for R371 and for Search after a title is marked or removed; a real 0.159.3 backup restored on the
new code. R350 (real TMDB) and R396 (real Windows share): "can't test here".

### 6. Last: the audit's check 4 (speed)
Run it on the finished code (`docs/0.160/DEEP_AUDIT.md` › check 4), with its finding so far (Files › This Device opens
in 425 ms, 650 ms with 10,000 films; limit 400) and #333/#334's numbers. Fix what it finds within this build where
small; list the rest. **Check 14 (second opinion) stays on hold.**

The roadmap's other "Next refinement build" bullets (Transfers destination and Remove-the-network-copy questions,
#274, #276, #278–#281, Test streaming links) were built in 0.161.2: check each against `docs/0.161/DONE_CHECKLIST.md`
and the walkthrough (`docs/0.161/REFINEMENT_CHECKLIST.md`); build only what is genuinely missing.

## At the very end
Sign 0.162.1; its section in `docs/0.162/RELEASE_NOTES.md` and its What's New entry; `main` and the README forward;
issues closed by "Fixes #n" when `main` moves (Shield-only ones keep `not-proven` and stay open); `PROJECT_STATUS.md`;
the not-built list; the walkthrough list, page by page, **starting with the pages not walked this time** (Movies,
TV Shows and your own pages, Menus, Top bar, then Home, Details, Settings, Files, Search, Player), "not proven" first.

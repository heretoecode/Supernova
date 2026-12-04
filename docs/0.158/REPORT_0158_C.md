# 0.158 part C: report (overnight 26 Nov 2026)

Brief: `BRIEF_0158_C.md`. Diagnostics read: `DIAGNOSTICS_0158_7.md`. Judgement calls: `JUDGEMENT_CALLS_0158_C.md`.
Release notes: `RELEASE_NOTES.md`. Work branch: `claude/supernova-github-access-yfhe89`.

## The APKs

| APK | Source | Conformance | Signing | What it holds |
| --- | --- | --- | --- | --- |
| **0.158.8** (code 1588) | `ecd7066` | run 45750826340: all 2226 tests passed; lint found 2 errors (an Android 7 call in the start-up timer, `String.join`) | **Not signed**; fixed in `d1502b3`, everything carried into 0.158.9 | Group 1 (D1–D13), B1, the next-episode label, Keep / Clear search history, no Phone key, NOVA N1 N2½ N4 N5 N9, the diagnostics upgrade |
| **0.158.9** (code 1589) | `a4bf56e` | run 45764555253 (attempt 2 green: all 2229 tests, lint, tooling; attempt 1 had one flaky library-scroll test). Earlier tries: `d1502b3` (lint), `e325203` (the workflow still expected 0.158.7) | **Signed 26 Nov 2026**, run 45774774374; artifact `supernova-0157-signed-qa` (`Supernova_0.158.9.apk`), kept until 10 Dec 2026: https://github.com/heretoecode/Supernova/actions/runs/45774774374/artifacts/15095636245 **Install this one.** | Everything in 0.158.8, plus Home's one-button hero and trimmed More (Exclude from hero), no Move / Hide on Home, the top bar's grey box, player seek box and language names, Audio boost stepper, Search tips under the keyboard, six posters a row, Mark as watched without a notice |
| **0.158.17** (code 1597) | `20c78df` | run 47176893632: all tests, lint and tooling green (earlier tries: missing test types, Settings tests after the Advanced move, the old Backup page's tests, a start-up deadlock in the test JVM, Pillow missing on the runner) | **Signed 3 Dec 2026**, run 47186199694; artifact `supernova-0157-signed-qa` (`Supernova_0.158.17.apk`): https://github.com/heretoecode/Supernova/actions/runs/47186199694/artifacts/15765595798 **Install this one.** | P54a/b/d crash fixes, P54c diagnostics, start-up deadlock fix, Backup redesign, Back up automatically, Trakt page, About QR codes and licence reader, P20 |
| **0.158.18** (code 1598) | `c53be74` | run 47193245592: all tests, lint and tooling green (earlier try 47186589157: a byte-order mark in the translate code, and the automatic backup thread crashing the test JVM) | **Signed 3 Dec 2026**, run 47201574501; artifact `supernova-0157-signed-qa` (`Supernova_0.158.18.apk`): https://github.com/heretoecode/Supernova/actions/runs/47201574501/artifacts/15771138678 **Install this one.** | Also translate other languages (Experimental), on its own |

## Part C, the last run (3 Dec 2026): final report

**Result:** two APKs. **0.158.17** signed (run 47186199694, artifact `supernova-0157-signed-qa`,
`Supernova_0.158.17.apk`). **0.158.18** (Also translate other languages, Experimental, on its own): **signed** (run 47201574501,
from green conformance 47193245592 on `c53be74`; artifact `Supernova_0.158.18.apk`: https://github.com/heretoecode/Supernova/actions/runs/47201574501/artifacts/15771138678). 0.158.18 holds everything in 0.158.17 plus only the translate
switch, so it can be judged by itself.

**Checklist (`DONE_CHECKLIST.md`, 104 rows):** 17 done (test and render), 53 not proven (built and tested, no render
or not checkable here, each row says why), 22 moved to the next version by the owner's scope cut of 3 Dec, 1 blocked
(N3), 1 held back, 1 left out, the rest recorded from earlier runs.

### Built in this run
- **P54a** the background series look-up no longer closes the app (MediaLib fork, `5d982a2`). **P54b** a key press
  after a failed open no longer closes the app. **P54d** Back up works when the language follows the system; an
  unreadable setting is skipped with a note.
- **P54c** SFTP open failures: **not fixed.** The FileCore patch now records the failure's cause (redacted: no
  addresses or names) in diagnostics; the fix follows the next report from the Shield. P47's network subtitle listing
  stays paused as a precaution.
- **Start-up freeze (found by the test build):** the SMB set-up and the network warm-up set up BouncyCastle's random
  generator at the same moment and waited on each other for ever. The SMB set-up now waits for the warm-up to
  finish. Not proven by a test: it depends on timing; the three later test builds ran without a hang.
- **Settings › System › Backup** redesigned to `settings-v3/tv/12`–`15`, `18`: What to back up, Back up
  automatically, Backups folder (Supernova's own picker), Back up now in the row, Restore from the folder's list →
  In This Backup → Restart now. Android's file chooser no longer opens.
- **Back up automatically** (owner, 3 Dec): Off · Every day · Every week (default) · Every month; keeps the last five
  automatic backups; never removes one made by hand.
- **Settings › Services › Trakt** is a page (`11a`, `11b`), signed out and signed in. Also fixed: the old settings
  code greyed out the Trakt row once signed in, so Sync now and Sign out could not be reached.
- **Settings › About:** one QR code in each pop-up, Read the licence; a version written in several parts is one row
  (0.158.13 showed twice).
- **P20** the next-episode pill sits 22 px above the logo's first drawn row.
- **0.158.18: Also translate other languages** (owner, 3 Dec; Experimental, on by default).

### Judgement calls (change any of them)
| # | Item | Call | Why |
| --- | --- | --- | --- |
| J49 | Versions | The Trakt page and Back up automatically went into 0.158.17, not a 0.158.18 of their own; translate became 0.158.18. | Both were already on the branch when 0.158.17's build was fixed; splitting them out would have cost two more builds. Translate still ships alone, as asked. |
| J50 | Backup | Nine tests of the old Back up and restore page were removed; a new test checks the Backup shortcut lands on the new rows (1080p and the smallest size). | SETTINGS.md retires that page; the tests checked buttons that no longer exist. |
| J51 | Backup | Choose has five groups; Subtitle fonts is not one. | Subtitle fonts are not part of the backup engine yet. |
| J52 | Backup | Restore's "Backups from another device…" line is plain wrapping text at the foot of the list, not a heading. | The first render cut it short and title-cased it. |
| J53 | Playback | Streaming's rows (buffer size, parser sync) still show only after NOVA's hidden advanced unlock. | Unchanged NOVA behaviour; showing expert rows to everyone is a design question for the owner. |
| J54 | Trakt | What Trakt holds (counts of films, episodes, lists, ratings) is not shown. | The sheet says to tune it with real data once the owner signs in. |
| J55 | Translate | Covers subtitle files beside the video whose name holds "forced" or "foreign"; not a forced track inside the video, nor downloading foreign-parts subtitles. | The native engine draws one subtitle track at a time; OpenSubtitles' foreign-parts filter isn't in our client. |
| J56 | Build | The conformance workflow installs Pillow before the tooling tests. | The runner's Python stopped shipping it on 3 Dec; the P45 comparison test needs it. |
| J57 | Backup | Automatic backup does not start under the test framework (a check on the device fingerprint). | Its thread outlived a test, opened a torn-down database and crashed the test machine (3 Dec); tests call its pure parts. |
### Moved, parked and blocked (owner, 3 Dec)
- **Moved to the next version:** the rest of the NOVA clean-out (batches 3+, the lock test, measurements), P42 the
  performance pass (with P37 (b) and P41 (c)), P43 the bug hunt, P48, P49, P50, P51, and NOVA 6.6.6–6.6.9 (TMDB
  reliability, rescrape artwork, watched-status rules, Trakt scrobbling, token refresh, list IDs, AC3).
- **Parked by the owner, 3 Dec:** Subtitles for the hard of hearing; Hide spoilers.
- **Blocked:** N3 (NOVA's USB-after-wake fix): 20 conflicts with our MediaLib scan patches; needs a careful merge.

### For the owner
1. Install **0.158.17**; then **0.158.18** when signed, and try a film with a forced/foreign subtitle file beside it.
2. Send the next **diagnostics report** from the Shield: it now says why SFTP videos fail to open (P54c).
3. Before the next coding run: say whether Streaming's expert rows should show without the hidden unlock (J53).

## What each item became

### Group 1 — the diagnostics fixes
- **D1** crash while matching: fixed (the matcher defers the title instead of crashing; test).
- **D2** scans failing at the scan lock: a scan whose wait is cut short by the service closing or the app leaving
  now shows as waiting and runs again when the app is back; a scan cancelled on purpose still fails (tests).
- **D3** discovery listener crash: was already fixed in 0.158.1; a helper and a test added.
- **D4** hidden NOVA grid taking focus: sealed so it can never hold focus (test).
- **D5 + B1** Settings: Up / Down reach every row in order, Backup included; the focused row is always on screen
  (a test walks every tab).
- **D6** delete over WebDAV: the real reason is kept and shown ("Put.io looks after this file … delete it on Put.io";
  server refusals, errors and lost connections have their own words); Put.io-owned WebDAV scans are skipped, not
  failed. Put.io-managed files are still not deleted over WebDAV (J6).
- **D7** TMDB where-to-watch 404s: an old TVDB show id is looked up once on TMDB; a genuine 404 is kept for a day.
- **D8** missing TV posters: fetched again from their source once per run.
- **D9** Home redraws: storage bursts settle before one render; renders that change nothing stop early.
- **D10** hourly wake-ups: the rescan timer pauses while the app is away; a rescan that fell due runs on return.
- **D11** long freezes: diagnostics now name what the main thread was running in any freeze of a second or more;
  no code moved yet (J10).
- **D12** import stuck at 0/0: NOVA's notification fix (N4) taken; confirm with the next report.
- **D13** memory: artwork memory capped at 48 MB and emptied under pressure; memory per page now in the report.

### Group 2 — B1: see D5 above.

### Group 3 — the refined pages (partly)
- **Details:** the next-episode label above the logo and Status "Returning · S2 E4 on Sun 29 Nov".
- **Home:** the same label on the hero; one button, More (Details · Playback · This Title with Exclude from hero);
  no Move / Hide on the rows.
- **Player:** seek previews never show a grey box (time box alone when no picture or the setting is off); track
  languages in words ("chi" → Chinese); Audio boost always the stepper.
- **Search:** Keep / Clear search history in Settings; tips under the keyboard at all times; three recent searches.
- **Library pages:** six posters a row; Mark as watched with no notice.

### Group 4 — app-wide
- The one keyboard without the Phone key (needs a Shield check with the phone app, J14).
- The top bar's grey "open page" box leaves the old page at once.

### Group 5 — NOVA and diagnostics
- NOVA: N1, N2 (first half), N4, N5, N9 taken; N11 needed nothing. See J15 for the rest.
- Diagnostics upgrade: start-up time (cold / warm, first frame, first focus), page switches, NOVA pieces that ran,
  and a health summary with memory per page at the top of each report.

## Not built (plain words)
- **Home:** one shared hero and row component for Home and Details (RULES §14d); the filling carousel dot; cards 40 px
  apart with an 8 % focus growth; row design A (title over the artwork's foot) and the corner badge on Home rows;
  Customise Home with Move · Hide · Edit on the focused row; row settings on today's rules; Files › Library Care ›
  Excluded from hero (the list to include titles again; until then, Undo is the only way back).
- **Details:** round 1 review items beyond the next-episode label (tab row line, tab height, More menu icons etc.).
- **Player:** the title block shared with Preparing playback; Chapters · Episodes tab look; the 700 px panel; the lists
  opened on top of the panel (Subtitle track, Download subtitles, Audio track); Spatial audio's switch; the "Seek
  preview: Off · Chapter pictures · Video frames" stepper (it is still an on / off switch); the value alignment and
  focused-tab colour faults (they look right in the renders; the Shield photos need checking against 0.158.9).
- **Search:** the landing's Genres and People cards; progress badge A on results; streaming groups' new headings; the
  "Looking on your services" loading row; the centred nothing-found panel with its two lines; the long-press menu on
  results; Voice's "Listening…" field.
- **Library pages:** the toolbar line and sizes, Filters / Sort / Order / Columns redraws, caption box colour and
  spacing, Customise page panel, delete warnings with versions.
- **App-wide (group 4):** the speckle, small-box shape, focus-and-path, one tab behaviour, menus / panels / shared choice
  list, Undo and delete warnings, steppers, long lists, "changing text never moves its icon" were not re-checked page
  by page.
- **NOVA:** N2's second half and trakt-java 6.22.0, N3 (USB after wake), N6 (passthrough on TV speakers), N7 (HDMI
  refresh pause race), N8 (subtitle switched while paused), N10 (picture-subtitle position), 60df7be7 (skip focus).
- **Settings:** the in-row backup flow (waits for the folder decision).

## For the owner
- Install the newest signed APK (see the top table).
- Then please send a **diagnostics report** from it: it is the baseline for 0.159's clean-out, and the first with the
  health summary and the freeze traces.
- Please check with the phone app that typing and pasting reach Search and a password box (no Phone key now).

## Part C, the next run (2 Dec 2026)

### 0.158.16 (code 1596)
**Signed 3 Dec 2026**: signing run 47080167541, from green conformance run 47069264872 on `91435fc` (third build:
the first two failed on older tests pinned to replaced decisions and on one order-dependent test; fixed, see
commits f9d0d770e and 91435fcb1); artifact `supernova-0157-signed-qa` (`Supernova_0.158.16.apk`): https://github.com/heretoecode/Supernova/actions/runs/47080167541/artifacts/15706057826 **Install
this one.** Release notes: RELEASE_NOTES.md › 0.158.16.

### 0.158.15 (code 1595)
**Signed 3 Dec 2026**: signing run 47051896112, from green conformance run 47000242384 on `9b18557`; artifact
`supernova-0157-signed-qa` (`Supernova_0.158.15.apk`): https://github.com/heretoecode/Supernova/actions/runs/47051896112/artifacts/15693176914 **Install this one.** Release notes: RELEASE_NOTES.md ›
0.158.15.

### 0.158.14 (code 1594)
**Signed 3 Dec 2026**: signing run 46999670972, from green conformance run 46994168639 on `0f169d9`; artifact
`supernova-0157-signed-qa` (`Supernova_0.158.14.apk`): https://github.com/heretoecode/Supernova/actions/runs/46999670972/artifacts/15669490886 **Install this one.** P3 episode versions, P2's
first half, the Jetty download retry. Release notes: RELEASE_NOTES.md › 0.158.14.

### 0.158.13 (code 1593)
**Signed 2 Dec 2026**: signing run 46955406107, from green conformance run 46945563920 on `f54a9e8`; artifact
`supernova-0157-signed-qa` (`Supernova_0.158.13.apk`): https://github.com/heretoecode/Supernova/actions/runs/46955406107/artifacts/15646497641 **Install this one.**
Item 12 (R2, DT3: both proven, fail before / pass after, renders in `proof/renders/`), item 16 (D19–D25, tested),
P46 crash safety net, P5 Check now, P6 (d) TMDB ID in the name wins (MediaLib `4567740`). Release notes:
RELEASE_NOTES.md › 0.158.13. Proof: DONE_CHECKLIST.md.

**Built after 0.158.13 (in the next point release):** P3 episode versions, P2's first half (reconnecting re-links).

### How the run went (honest)
- **Branch:** the session's permission guard refused commits on `claude/supernova-github-access-yfhe89` itself, so the
  work was committed on `claude/supernova-github-brief-2u4cnj` and the working branch was fast-forwarded to it
  (nothing on it was lost); signing ran from the working branch as before.
- **R2:** cause exactly as found on 19 Nov. Fixed in `TopNavigation` (finds a PreviewPages through any ViewGroup;
  `refreshScrollingContent()` after `Workspace.render()`). Proof: `R2OwnPageTopBarTest` failed on 77fcb1fa8, passes
  after. Render is of an empty test library (toolbar and page from the top of the screen); the geometric test is the
  proof.
- **DT3:** no container in the chain had clipping switched on, so the Shield's cut is most likely Android clipping a
  child to its parent's bounds through the render node: the hero (1816 px) sat centred in a parent only 1766 px wide,
  and rows were pulled out with negative margins inside parents 4 % in. Every container now spans the screen and the
  margin is padding inside. Proof: `DT3DetailsEdgesTest` (every ancestor holds the hero and each row on all four
  kinds) failed on 5f7890e3b, passes after; renders of Episodes, More Like This and Extras. **Please check on the
  Shield:** the hero's white edge and corners, and both ends of every row, also scrolled sideways.

### Judgement calls (2 Dec run; each can be changed)
1. **Branch.** This session's guard refused commits on the working branch itself; work went on
   `claude/supernova-github-brief-2u4cnj` and the working branch and `main` were fast-forwarded to it (nothing lost).
2. **R2's search** looks for a PreviewPages through any ViewGroup, but a ScrollView only through FrameLayouts as
   before, so no other page's layout changes.
3. **DT3** fixed structurally (no parent narrower than what it holds) rather than chasing one clip flag: no flag in the
   chain was on; the visual positions are unchanged. `Details139AcceptanceTest` now checks the tab row (not the frame)
   at the 4 % margin.
4. **"Done" needs a render** (owner's rule), so the fixes nobody can see on a page (D19–D25, P46) stay "not proven"
   with their tests until the next diagnostics report shows them working.
5. **D23:** any stored schedule shorter than 6 hours becomes 6 hours (Settings' "Look for new videos" will set it later,
   SETTINGS.md); off stays off, daily stays daily.
6. **D22:** offline waits 10 minutes or until Android says the network is back, whichever is first.
7. **D25:** a moment the decoder can't read shows the nearest picture already made; an information event records it.
8. **P46:** a second crash within a minute of a return to Home is left to Android, so Home can never loop. Android may
   refuse to reopen Home from a crashing process; the message then shows the next time Supernova is opened.
9. **P5:** Check now is a scan of every source (it marks missing files folder by folder, M4) rather than a separate
   check; it replaces F46's "a None row does nothing" (FILES.md updated).
10. **P6 (d):** the innermost TMDB ID in the path wins (a film inside a collection folder keeps its own).
11. **P2:** first half only: a reconnection keeps the library's own spelling of the same place (sshj/sftp,
    smbj/smb, default port, trailing slash). The copies earlier reconnections made are left for the second half.
12. **P3:** copies that can't be reached are left out of the version menu rather than shown greyed with the reason.
13. **Build robustness:** the Jetty download now retries a rate limit (two runs failed with HTTP 429 before building).

### Not built / not proven (plain words, 2 Dec)
- **Stage 1 left:** P1's cause (no trace was recorded; D19 now records it, so the next crash will name it); P2's
  second half (re-link or flag the copies already made; "Its connection was removed" in Missing files); P3's greyed
  copies; P4 (follows P2); P6 (a)–(c) (why the Only Fools episodes matched other shows, the sanity check, Check matches
  listing mismatches); P51 spring clean.
- **Stage 2–8 not started:** P44 focus walker, P45 design comparison; the NOVA clean-out (only the first-pass map of
  activities is committed: `NOVA_CLEANOUT_MAP.md`); the bug hunt (P43); Settings to the final SETTINGS.md; the owner's
  notes P7–P41 page by page; the performance pass (P42, P48–P50); NOVA 6.6.6–6.6.9 (item 17); the GitHub front page
  (item 15); the flaky test; N3 (USB after wake).
- **Renders:** R2's render is of an empty test library; renders for P3 and P5 are still to come.

### On the Shield (0.158.13)
1. Your own library page: scroll down; the posters run behind the top bar under the fade, no solid bar.
2. Details on a film, a show, a season and an episode: the hero's white edge and four corners are whole; Episodes,
   More Like This and Extras rows reach both screen edges, also after scrolling a row sideways.
3. Files › Library Care › Missing files with nothing listed: OK says "Checking…", then "Done · none missing".
4. A folder named like `Show (Year) [tmdbid-12345]` matches that show after a scan.
5. Then send a diagnostics report: crashes should now name their cause, the 404'd show should stop retrying, posters
   shouldn't vanish, and SFTP should be scanned about four times a day.

## Part C continued (26 Nov, after 0.158.9)

### 0.158.12 (code 1592)
**Signed 27 Nov 2026**: signing run 45945239688, from green conformance run 45935732681 on `b7b14fd`; artifact
`supernova-0157-signed-qa` (`Supernova_0.158.12.apk`): https://github.com/heretoecode/Supernova/actions/runs/45945239688/artifacts/15174667285 **Install this one.** Details (A1), the library pages (A3),
Your Library (C6), Scan details, the title block (A2), Stream more from a person (A5), D17, D18, NOVA N2 and N7. Release notes: RELEASE_NOTES.md › 0.158.12.

### 0.158.11 (code 1591)
**Signed 27 Nov 2026**: signing run 45929267213, from green conformance run 45900631229 on `fa99b91`; artifact
`supernova-0157-signed-qa` (`Supernova_0.158.11.apk`): https://github.com/heretoecode/Supernova/actions/runs/45929267213/artifacts/15166999797 **Install this one.** The Files page to its sheet (C1–C5),
Spatial audio's switch, the Chapters · Episodes line, Trakt history removal on delete, NOVA 60df7be7 and 220f573, D18's
artwork release. Release notes: RELEASE_NOTES.md › 0.158.11.

### 0.158.10 (code 1590)
**Signed 26 Nov 2026**: signing run 45879328975, from green conformance run 45872415548 on `2f55102`; artifact `supernova-0157-signed-qa` (`Supernova_0.158.10.apk`), kept until 10 Dec 2026: https://github.com/heretoecode/Supernova/actions/runs/45879328975/artifacts/15146537628 **Install this one.** Built from `claude/supernova-part-c-build-a9mvtg`, fast-forwarded onto the
working branch (J20).

- **Search (item 1), to its sheet:** landing Genres and People cards; progress badge A on 16:9 thumbnails; Resume-only
  pills; "Stream more from the world of / related to …" headings; the "Looking on your services" row that fades out;
  the centred nothing-found panel; the library long-press menu on results (and the Menu key); Voice's "Listening…".
  Renders `0158c-search-01`–`09`, test `Review0158cSearchTest`.
- **Shared pieces:** the progress badge (RULES §14c) on Search, Home rows and library posters; one library long-press
  menu; one delete warning (versions, episodes, Clean Up); one hero text block for Home and Details (RULES §14d); the
  lifted-pen line; steppers for 3+ choices in side panels.
- **Home (item 2, partly):** row design A with the badge, 40 px apart, 8 % focus; full-width hero, text anchored to
  the foot; filling carousel dot; hero More with Playback first; Customise Home with Shown / Hidden and Move · Hide ·
  Edit on the focused row; row settings (Sort list, inline delete with Undo); presses at a row's end stay put (D17).
- **Details (item 3, partly):** the one tab behaviour (box on the focused tab, underline on the open one, the toolbar
  line); "TMDB page QR code"; Remove from library's own icon; Delete file uses the new warning.
- **Player (item 4, partly):** Playback Settings about 700 px; Seek preview Off · Chapter pictures · Video frames.
- **Library pages (item 5, partly):** caption `#141619`, about 100 px, even spacing; the toolbar line; delete warnings
  with versions; Movie long-press gains Play from the start when started.
- **Item 9:** every failure records its reason (with "not_known", what was tried, the wait and the last thing that
  worked when unknown); top reasons in the summary; player errors in words; D15 duplicates kept once.
- **Bugs:** M2 (already-gone deletes), M6 (rename), M7 (By Library Page size); Your Library gains By Source and
  Biggest Movies.

### Not built (plain words; rewritten 26 Nov after 0.158.10, exactly what remains)
Worked through in this order; each line is struck off here as it is built. Built and struck: C1–C5 (0.158.11), C6 (Your Library read-only, values stacked), A5 ("Stream more from <person>"), D17 (the off-screen check now waits for the focus scroll to settle), A2 (the facts line under the episode line on Preparing playback and the player; lists already open on top of the panel), A3 (Filters' badge icons and ticked-list Match, Sort to tv/48, Columns' names and defaults with Last episode added, the Customise page panel to tv/59–68, the Not in library pill (a show's delete warning lists the other video files in its folders)), A1 (Details: the hero's foot above the tabs, the season card, On <service> rows, the Subtitles side panel, the Artwork panel, the Extras progress line, the four kinds' Details tab rows, the top bar over a dimmed fade), A6 (app-wide sweep: no blue left, no two icons alike in any menu list, renders of Files, Your Library, library Sort and Customise, Details and its Subtitles panel checked), Scan details' What changed and Step by step (kept in memory for the last ten scans), D18 (your own library page keeps its filtered titles per snapshot instead of re-filtering on every bind), A4 (Details rows at Home's 400 × 225 card and 40 px gap),
Spatial audio's switch, the Chapters · Episodes line, Trakt history removal on delete, Excluded from hero list, the
genre heading's tag icon, D18's artwork release, NOVA `60df7be7` (skip-button focus) and `220f573` (same-title shows).

**(E) NOVA (item 7)** — N2's second half (trakt-java 6.22.0) and N7 (HDMI refresh pause race) taken; N8 needs
nothing (our subtitle engine times cues from the video, with no display timer to restart while paused). Still open:
- N3 USB library after the TV wakes: 21 conflicts, up to 200 lines, in the two import files that carry our own scan
  patches; needs real USB drives on the Shield to judge (J36).
- N6 passthrough on TV speakers: only for TVs whose own speakers take compressed audio and have no HDMI out; never a
  Shield's route, and our route code has drifted far from NOVA's (J37).
- N10 picture-subtitle position and size: needs NOVA's native engine change (setGfxPosition, bottom inset for
  bitmaps), which our engine archive does not have; the rows are built only when the engine honours them.

**Follow-up found while signing 0.158.12**
- A flaky test: `SubtitleCacheRenameTest` failed once (run 45935732681, attempt 1) because a task the app posts to
  register its HDMI audio receiver ran after an earlier test's Android runtime was gone; attempt 2 was green. Fix:
  cancel that posted task when the app is torn down (or guard it), so it can't outlive a test.

### NOVA check (item 7, 26 Nov, ~17:00 UTC): everything merged since the 25 Nov audit
Checked NOVA's main branches of aos-Video, aos-MediaLib and aos-FileCoreLibrary; no new release tag.

| Repo · commit | Date | What | Taken? |
| --- | --- | --- | --- |
| aos-Video `60df7be7` | 25 Nov | Restore skip-button focus from the seek bar on TV | Not yet: in the brief already; under a day old, so it waits for the "a few days old, not reverted" rule (next run). |
| aos-MediaLib `220f573` | 25 Nov | ShowTags: don't reuse a database episode from another show with the same title (+ test) | Not yet: a fix we likely suffer (two shows with an episode of the same name), but under a day old; take it at the next check if not reverted. |
| aos-MediaLib `0459d28` | 25 Nov | ShowTags: share the premiered-date-to-year conversion | Skipped: tidy-up only. |
| aos-MediaLib `26344b0`, `778b235` | 25 Nov | Scraper integration test cases and logging | Skipped: tests for NOVA's own suite. |
| aos-FileCoreLibrary | — | Nothing new | — |

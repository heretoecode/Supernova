# BRIEF_0158_F: report (10 Dec 2026)

Brief: `BRIEF_0158_F.md`. Background: `REVIEW_0158_20.md`, `REVIEW_0158_24.md`, `DIAGNOSTICS_0158_20.md`,
`DIAGNOSTICS_0158_21.md`. Judgement calls: `JUDGEMENT_CALLS_0158_F.md` (27). Release notes: `RELEASE_NOTES.md` ›
0.158.21, 0.158.22, 0.158.24. Walkthroughs: `WALKTHROUGH_0158_21.md`, `_22.md`, `_24.md`. Work branch:
`claude/supernova-github-access-yfhe89`.

**Owner's changes during the run (10 Dec):** don't stop between steps; today's review findings (R27–R38, P115,
P116) join step 3; steps 3 and 4 become one build, signed as **0.158.24** (no 0.158.23 APK); R39 (Home's memory) is
the merged build's first item.

## The APKs

| APK | Source | Conformance | Signing |
| --- | --- | --- | --- |
| **0.158.21** (1601) | `94fd62b` | run 48425285699 (attempt 2) | **Signed 10 Dec**, run 48511344723 |
| **0.158.22** (1602) | `151c96f` | run 48568532026, green. Earlier: 48523450146 and 48559686536 (2 failures each: Files' foot of Connections, Settings' Add a name; fixed on the third try, see below) | **Signed 10 Dec**, run 48577823054 |
| **0.158.24** (1604) | `3831d3b` | run 48614616656. Earlier: 48602065064 (attempt 1 stopped by a download server's "too many requests"; attempt 2 and 48594323055: 1 failure each, Files' tabs 12 px low, see below), 48578232294 (patch files kept out by `.gitignore`), 48578534114 (a test that would not compile), 48582280164 (14 failures, see below) | **Signed 10 Dec**, run 48623485912 |

**The two 0.158.22 failures, and their causes:** (1) at the foot of Connections Android's search for the next row
down handed back the focused row itself, which the "nowhere to go" rule did not count, so the press was passed on;
(2) Settings cleared a page while one of its rows held focus, Android gave focus to the first tab, and the tab
switched pages (the same fault as R26 on Home); the tab now ignores focus passing over during a rebuild.

**The 14 failures in 0.158.24's first full run, and their causes.** The real bugs: (1) a drive would not open from
Home after P115 renamed drives, because Home looked for the box under the old name (it now matches on both);
(2) R27: Files' tabs sat 17 px below the row's centre line (they now sit at its top); (3) Settings scrolled a block
only partly into view (it now shows a block of rows whole); (4) the open-failed event lacked its reason; (5) a
Diagnostics sentence ended in a full stop. The rest were tests: two needed Robolectric, two counted Settings' parts
before R27's line, the search timing now takes the best of three fresh indexes, and the R35 fixture's notes files
were `.txt` (NOVA reads those as subtitles), now `.log`. R39, R38 and all of step 4's tests passed first time. The next two runs' one failure was a real bug behind R27:
Files' tab row sat 12 px lower than Settings'. The first guess (the gap under the top bar, now also worked out on every
page switch) was not it; the cause was the 6 dp cushion every row of the page gets above and below, which the Files
row kept. It now has none.

## Built
- **Step 1 → 0.158.21:** crashes (R17, R19), R20 the freeze after a local scan, R21/R22, R25, R26; Settings to its
  mock-ups in Supernova's own page; the scanning rules.
- **Step 2 → 0.158.22:** search from a prepared index, one library read at a time, card-sized posters loaded ahead,
  the rest of the 0.158.20 bugs; Settings panels to their mock-ups; the R19 loader audit.
- **Step 3 → 0.158.24:** NOVA's watched-at-credits, jsch 2.28.9 and keep-indexed-rows; P54c; P94 Top Folders; J2 Play
  Which Copy; Stream buffer; R27–R38, P115, P116.
- **Step 4 → 0.158.24:** R39 first; the report window, crashes first with the last ten actions, R8 mapping files,
  step timings and repeats, less noise, the hero line, spot-checks, two weeks kept, frustration signals, measured
  looks with outlines, playback quality, Report a Problem's outline, `tools/diagnostics/read_report.py`.

## Not built
- **Step 3:** N3 (USB drives after the Shield wakes: 21 conflicts in the import code; needs the owner's drives),
  connection scans of changed folders only (no cheaper listing exists; judgement call 15), TMDB rescrape reliability
  (needs NOVA's all-seasons feature), Top Folders `tv/06`, Missing files `tv/03`'s pill and buttons.
- **Step 4:** a one-press Mark this moment key (every remote key is taken: the owner's call); items out of line by
  over 4 px and the same fact shown two ways; dropped frames and audio drift (the engine doesn't report them); three
  frustration signals (Play again after a failure, a re-match by hand, a restart after "Something went wrong").

## Not proven (the walkthrough's first list)
**R39** above all: the test proves the hero keeps one pair of pictures, releases those of cards that leave and keeps
focus on More over 120 changes, but native memory can only be measured on the Shield; the next report's Memory line
says whether it stays flat. Also R38, R35, R36 and the diagnostics items, which only a report from the Shield shows.

## Judgement calls
27, in `JUDGEMENT_CALLS_0158_F.md`. The ones most worth a look: 16 (the 0.158.24 numbering), 19–21 (R39 and R38),
23 (history kept as dated files, the summary reading the newest 24 MB), 25 (Mark this moment stays in Settings).

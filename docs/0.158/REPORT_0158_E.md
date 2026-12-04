# 0.158.20: report (4 Dec 2026)

Brief: `BRIEF_0158_E.md`. Background: `REVIEW_0158_19.md`, `DIAGNOSTICS_0158_19.md`, `REVIEW_0158_18.md`. Mock-ups:
`refine-0158-19/tv/01`–`04`. Judgement calls: `JUDGEMENT_CALLS_0158_E.md`. Walkthrough: `WALKTHROUGH_0158_20.md`.
Release notes: `RELEASE_NOTES.md` › 0.158.20. Work branch: `claude/supernova-github-access-yfhe89`.

## The APK

| APK | Source | Conformance | Signing |
| --- | --- | --- | --- |
| **0.158.20** (code 1600) | `ae35d33` | run 47406405063: all application and library tests, lint and tooling green. Earlier tries: 47374779443 (cancelled for a newer run), 47380749438 (the MediaLib scan-rest patch had been kept off GitHub by `.gitignore`), 47381142817 and 47385374164 (two test helpers missing `throws Exception`), 47387489358 (7 test failures: a test of mine expected Thursday for 4 Dec, which is a Friday; one test needed Robolectric; two older tests expected the old panel width and caught a P87 test reading the value as a label; one Search tip line still cut at the test size; the R16 writer was missing in two older player tests that build the service without its constructor), 47397397184 (1 failure: the spoken name of Subtitle delay was still in Title Case) | **Signed 4 Dec 2026**, run 47415143156; artifact `supernova-0157-signed-qa` (`Supernova_0.158.20.apk`), kept until 18 Dec 2026: https://github.com/heretoecode/Supernova/actions/runs/47415143156/artifacts/15885280425 **Install this one.** |

## Built, in the brief's order
- **§1 Bugs from 0.158.19:** R13 (the mismatch check off the main thread, stored per title; G6 names what held a slow
  switch), P95 (one inventory for every count), R14 (self-repair by release name, nested records merged, empty records
  tidied, missing only after looking everywhere; one folder per place), R15 (one backup per press), P96 (scans rest six
  hours, none while playing, one starter, quiet for 30 s; MediaLib patch `medialib-supernova158e-scan-rest.patch`),
  P97 (the hero pill), P94/P86/P98 (menus and lists), R16 (settings written every 30 s while playing), §1.9 (reports
  in Download › Supernova › Diagnostics).
- **§2 Small fixes:** P55, P71–P72, P73–P74, P78, P91.
- **§3 The player and Playback Settings:** P92, P64, P65, P93/P66, P84, P85 (diagnostics only), P67/P68/P87, P69.

## Proof (`DONE_CHECKLIST.md`, 23 new rows)
12 done (test and render), 11 not proven, each with the reason: background behaviour, speed or counts with nothing to
render (R13, P95, R14, R15, P96, R16, §1.9), P55 and P72 (the whole journey needs the Shield), P92 (the gate is new,
so its test "failed before" only by not existing), P85 (cause not found).

## Not built
- **Settings:** not in this build, by the brief (its own build next).
- **P85:** holding Home for a screenshot may still stop playback; the cause isn't found. The player's stop and finish
  events now name who closed it; the next diagnostics report should show it.
- **P69 download counts and the Forced pill** (in mock-up 04): OpenSubtitles' results as the app receives them carry
  neither, so they are left out rather than invented.
- **The NOVA catch-up:** not this time (owner, 4 Dec).

## For the owner
The walkthrough is in `WALKTHROUGH_0158_20.md`: the items not proven first, then page by page.

## Also done
- Not copied: the renders into `docs/0.158/proof/renders/`. The run's artifacts can't be downloaded from Claude's
  container (the storage host is not allowed), so the renders stay in the conformance run's evidence artifact
  (`supernova-0157-conformance-evidence`, run 47406405063). The checklist check finds each render through the test
  that writes it.

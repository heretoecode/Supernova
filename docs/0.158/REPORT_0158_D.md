# 0.158.19: report (4 Dec 2026)

Brief: `BRIEF_0158_D.md` (a small fix build; go-ahead given by the owner, 4 Dec). Background: `REVIEW_0158_18.md`,
`DIAGNOSTICS_0158_18.md`. Judgement calls: `JUDGEMENT_CALLS_0158_D.md`. Walkthrough: `WALKTHROUGH_0158_19.md`.
Release notes: `RELEASE_NOTES.md` › 0.158.19. Work branch: `claude/supernova-github-access-yfhe89`.

## The APK

| APK | Source | Conformance | Signing |
| --- | --- | --- | --- |
| **0.158.19** (code 1599) | `d20e50f` | run 47263194981: all application and library tests, lint and tooling green. Earlier tries: 47254434037 and 47255607248 (cancelled when newer runs started), 47255972145 (2 failures: the new resemblance rule rejected "Die Dinosaurier" → "The Dinosaurs" in the library's own matching tests, and a fault in the new request-summary test) | **Signed 4 Dec 2026**, run 47269533481; artifact `supernova-0157-signed-qa` (`Supernova_0.158.19.apk`), kept until 18 Dec 2026: https://github.com/heretoecode/Supernova/actions/runs/47269533481/artifacts/15810172238 **Install this one.** |

## Built (everything in the brief; nothing from the full refinement build)
- **§1 Seedbox titles found again (P56, P61, R1):** `FolderRelink` (planner) and `SelfRepair` (worker): a minute after
  start, after each scan, and at once for a network title that fails to open. Titles under an empty or gone folder
  are relinked to the same file in the connection's other folder, keeping history and match; found nowhere → Missing
  files; the empty folder record is tidied when nothing is left under it and another folder of the connection holds
  files; Library Care says so for a day. Test now names an empty folder.
- **§1 Failed-open message (P57):** the cause of the black screen: the player's error dialog built a message for one
  error code only. Now every failure shows "Couldn't open this video" with the reason in plain words, Try again and
  Back; a network "file not where expected" looks in the connection's other folders and reopens it if found.
- **§1 G4 open steps:** each open logs stored address → folder record (redacted ids) → file there → connection opened
  → first bytes; a failure names the step.
- **§2 Matcher fix (P6 a):** the cause: an already-matched episode was looked up again with the episode's own TMDB id
  as the show's id, so TMDB answered with whatever show has that number (Surfside 6, Step by Step). Fixed in the
  MediaLib patch `medialib-supernova158d-matcher.patch`: the show's id or the name in the file leads, and a search
  result that resembles nothing in the name is never taken (words alike from five shared letters, J15).
- **§2 Repair and Accept all best guesses (P59):** wrong or unmatched titles are looked up again in the background and
  put right when the match agrees with the name; Accept all best guesses with Undo in Not matched and Check matches.
- **§3 Back up now (P62, R3), calmer streaming check (R4), G2 per-minute summaries, G6 Files tab timing, G1 last run
  ended**, as in the release notes.

## Proof (`DONE_CHECKLIST.md`, 13 new rows)
5 done (test and render: the seedbox rows share the render `0158d-library-care-found-again`; the failed-open message
`p57-open-failed`), 8 not proven (nothing on a page to render, or they need TMDB, the owner's server or a media
database the render tests don't build); each row says why. Every test starts from the owner's broken state with
made-up names.

## Not built (by the brief)
The Edit page's folder rows, memory after playing, the licence reader freeze, NOVA's old subtitle screen, Search speed,
the player and page refinements (P55, P58, P63–P91 except those above), the rest of G2–G12, the Stream buffer stepper,
N3: all waiting for the full refinement build. The NOVA catch-up waits for 0.160.

## For the owner
The six-step walkthrough is in `WALKTHROUGH_0158_19.md`. Give the app a minute after opening before step 1: the repair
runs in the background a minute after start.

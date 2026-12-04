# Brief 0.158.19: a small fix build (owner, 4 Dec 2026)

**Why small:** the owner is keeping usage for discussion and the rest of the walkthrough. This build fixes what stops
the library working: the seedbox titles that won't play, and the wrong Only Fools and Horses matches. It also takes the
few essentials that protect the owner's data or show why things fail. Everything else from the 0.158.18 walkthrough
(`REVIEW_0158_18.md`, P55–P91) waits for the full refinement build. **Do not start any of it here.**

Follow CLAUDE.md: Definition of done, Working unattended, release notes for the APK, `main` and the README brought
forward at signing, the owner's walkthrough list after signing. Version **0.158.19** (code 1599). The diagnostics to
read are the two reports of 4 Dec, already read (`DIAGNOSTICS_0158_18.md`). The NOVA catch-up waits for 0.160.

## The owner's rule for this build (RULES §24 "Supernova fixes itself")
The owner has left the seedbox and the Only Fools and Horses titles **broken on purpose**. The build must repair them by
itself on the Shield, with no action from the owner beyond the one button where stated. **Every test starts from the
broken state** (a library shaped like the owner's, with made-up names): an SFTP connection with two folder records, one
holding the titles and one empty, and titles stored under the empty one; episodes of a show matched to other shows.

## 1. Seedbox titles that won't play (P56, P57, P61; diagnostics R1, R2)
- **Find the file again.** When a network title is opened, or at each scan, resolve it through its connection's current
  folders. If the file isn't at its stored address, look for the same file (same relative path, else same name and
  size) in the connection's other folders and **relink it, keeping its watch history, progress and match** (as P2).
  Only if it is nowhere: mark it in Library Care › Missing files.
- **Clear up the empty folder record.** After relinking, a folder record that is empty, holds no titles and duplicates
  or is superseded by another folder of the same connection is removed by itself; a Library Care line says so once
  ("Seedbox: an empty folder was tidied up · 23 titles found again"). A folder the owner added that is empty but not a
  duplicate is kept, and Test says "empty".
- **Never a silent black screen (P57).** A failed open says so within 5 seconds, in place: "Couldn't open this video ·
  <reason in plain words>", with Try again and Back.
- **Diagnostics G4:** each open records its steps (stored address → connection and folder record, as redacted IDs →
  does the file exist there → connection opened → first bytes); a failure names the step.
- **Tests (fail before, pass after):** from the broken state, the stored-under-empty-folder titles open and keep their
  history; the empty record is gone; a title missing everywhere goes to Missing files; a failed open shows the
  message within 5 s (render).

## 2. Only Fools and Horses matched as other shows (P59; P6 (a))
- **Fix the matcher (P6 a).** Find, from the match records, why "Only Fools and Horses - S01E05 - A Slow Bus to
  Chingford.mp4" became Surfside 6 and "… S03E03 …" Step by Step, and fix the cause: the show name parsed from the file
  or folder must lead the search, and a result whose title doesn't resemble it is never taken. A TMDB ID in the name
  always wins (P6 d).
- **Repair by itself:** after the fix, re-match every title in Not matched and every title Check matches flags, using
  the fixed matcher; where the new match agrees with the parsed name, it is applied without asking.
- **Accept all best guesses (P59):** FILES.md › Library Care: top right of Not matched and of the Check matches review,
  one press accepts every best guess, notice with Undo. Whatever the repair above can't settle stays for this button,
  so the owner can try it.
- **Tests:** from the broken state (episodes matched as Surfside 6 and Step by Step), the matcher gives Only Fools and
  Horses with the right season and episode, the repair moves them back without a press, history kept; Accept all
  with Undo restores the list exactly.

## 3. Essentials (Claude's recommendation; approved by the owner, 4 Dec)
- **Back up now must work (P62, R3).** Leave caches and status values (streaming availability, scan, backup and
  diagnostics status) out of the backup and its consistency check; take the snapshot in one go; retry by itself up to
  three times. Test: a backup with settings being written alongside it finishes. *Why essential:* the repairs above
  change the library; a working backup is the safety net.
- **Calm the streaming-availability sweep (R4).** Store its answers in the database, not settings; write in batches;
  run only when the remote has been idle a while; remember answers for days. Test: a sweep of 300 titles makes no
  settings writes. *Why:* it is what breaks the backup, and the likely cause of the Files tab lag (P58).
  **With it, G2's first half:** summarise metadata requests per minute (count, service, slowest, failures) instead of
  logging every request and answer, so the sweep can never again push the routine logs back to the last minute (R6).
  Test: 300 metadata requests leave the routine logs' earlier minutes in place.
- **Time the Files tabs (G6, owner, 4 Dec).** Time every switch between Files tabs (This Device, Connections, Library
  Care, Your Library) from the key press to the new tab drawn, with a limit of 400 ms; the health summary lists the
  slowest with what was running in the background at that moment (scan, streaming check, backup, artwork). *Why:* so
  the next report shows whether calming the streaming check fixed the lag (P58), instead of a guess. Test: a tab
  switch is recorded with its time and background state; one over 400 ms shows as OVER.
- **Know how the last run ended (G1).** At each start, read Android's exit record for every reason (crash, native
  crash, not responding, killed for memory, in the background too) and put "Last run ended: …" at the top of the health
  summary, **in plain words** ("Ended by Android while in the background, holding 590 MB", "Closed by you", "Stopped
  responding in …"), never bare codes (the 02:22 report gave "reason 2, status 9"). *Why:* three of the walkthrough's four "crashes" were only explained by luck; this makes the next report
  say it plainly. Small.

## Not in this build (waiting for the full refinement build)
The Edit page's folder rows (P61, `refine-0158-19/tv/05`–`07`, approved), memory after playing (R8), the licence reader freeze (R9), NOVA's old subtitle screen (R10), Search speed (R11), the
player, Playback Settings, Settings, Details, Search, library pages and Home items (P55, P58, P63–P91 except those
above), the rest of G2–G12 (G6 beyond the Files tabs) with Mark this moment, the Stream buffer stepper, N3.

## Signing and after
- Sign 0.158.19 when its conformance run is green; release notes and What's New entry; `main` and README forward.
- **Walkthrough list for the owner:** (1) open a seedbox title that failed before (e.g. the first one tried on 4 Dec);
  (2) Library Care: the tidy-up line, Not matched and Check matches (Only Fools and Horses gone or one press away);
  (3) Files › Connections › Test the seedbox: one folder, Connected; (4) Settings › System › Back up now;
  (5) move between the Files tabs a few times; (6) send a diagnostics report: "Last run ended" at the top,
  and the Files tab times.

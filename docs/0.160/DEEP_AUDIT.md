# The deep audit

The brief is `docs/0.159/BRIEF_FESTIVE_RUN.md` › "The deep audit" (21 checks, and the change of plan of 24 Dec). Later
features get a delta audit: `git diff <last audited commit>..HEAD` with the same 21 checks, then a row here.

## In numbers (25 Dec 2026, with 0.161.2; closed with 0.162.2)

- **136 faults found**, each with its own issue (R301 to R437, bar R326, which 0.160.6 already had).
- **38 fixed in 0.161**, **69 in 0.161.1** (three of them, R416, R417 and R419, are faults of the test run itself), **28 in
  0.161.2** (R407 to R415, R418, R420 to R437), 1 not built (R378, #212: a piece of design work).
- **All 21 checks finished.** Check 4 (speed) in 0.162.1; check 14 (second opinion) in 0.162.2, with 19 more faults
  (#344 to #362), all fixed.
- **The audit stops here** (owner, 25 Dec; `BRIEF_FESTIVE_RUN.md` › "0.161.2, the capped job").

## The 21 checks

| Check | What | |
| --- | --- | --- |
| 1 | Scope | done |
| 2 | Bug hunt | done |
| 3 | Memory and leaks | done |
| 4 | Speed | done in 0.162.1: causes read and fixed; Files still over the limit on the emulator (#341), Search with 10,000 films (#340) |
| 5 | Simplify | done |
| 6 | Security and privacy | done |
| 7 | Soak | done |
| 8 | Big library | done; a limit is still passed with 10,000 films |
| 9 | Upgrade | done |
| 10 | Clock and calendar | done |
| 11 | Disk use over time | done |
| 12 | No network at all | done |
| 13 | Odd names | done |
| 14 | Second opinion | done in 0.162.2: 19 faults found and fixed, the pages read twice, the second time in full |
| 15 | Pulled out from under it | done |
| 16 | A poor connection | done |
| 17 | TV and amplifier | done |
| 18 | Remote walk | done |
| 19 | Sitting idle | done |
| 20 | Sheets against code | done |
| 21 | Libraries and tests | done |

## Audited

| Commit | Date | Areas | Checks finished |
| --- | --- | --- | --- |
| `3ece5c840` (the signed 0.161) | 22–24 Dec 2026 | All: Home, Details, Search, Player, Files, Settings, users and tags, Transfers, screensaver, onboarding, Trakt row, network statistics, home-screen rows, diagnostics, engine glue | 1, 2, 5, 6, 9, 10, 11, 12, 13, 16, 17, 18, 20, 21 |
| `d4c462fe3` (the signed 0.161.2) | 25 Dec 2026 | The whole app on the emulator: every page, a huge library, an evening of use, the app ended at every page | 3, 7, 8, 15 (19 on 23 Dec) |
| `420e14896` (the signed 0.162.1) | 31 Dec 2026 | Everything changed since `71a69bf14` (0.159.4), app and libraries: the risky areas in full, the pages more lightly (`docs/0.162/DONE_CHECKLIST_0162_2.md`) | 14 |

## Finished
- **1 Scope.** Read: everything written since 0.159.4, by the areas in the table above, and the older code it calls: deleting
  and removing, the scanner's clearing up, Fix match, the list of media servers, subtitles beside a file, backups.
- **2 Bug hunt.** The last ones: R405, R410, R411. Read and no fault: Undo after removing a show, `OnboardingRestore.open`,
  a title put back in the library another way (it shows with the next reading), Trakt's answer after a delete, Home without
  a library.
- **13 Odd names** (R407 to R409). Known limits: a name that itself holds "%25", and the engine's own look for subtitles
  beside a file on this device, which can't know that "Film 2" is a film too.
- **6 Security and privacy.** The ways in from outside that stay open are deliberate; no login, name or whole file name in
  logs or reports (R334, R337, R338).
- **9 Upgrade.** 0.161 over 0.160 starts cleanly with the new database (emulator run 51247777078).
- **10 Clock and calendar** (R310, R336).
- **17 TV and amplifier.** Nothing found in the code; the real TV and amplifier stay for the owner (#109).
- **21 Libraries and tests.** No library was changed. Of the three Jetty notices two are about version 12 only; the third
  (CVE-2025-11143, low) has no public fix for 9.4, and Jetty only answers media servers' own messages here. Newer ones fix
  nothing we have: sshj 0.50.0 also stops offering the old methods some older servers need, so it waits for a build in
  which SFTP can be tried on real servers; SMB follows NOVA. Tests: two assertions that could never fail are gone, the
  library timings now count work and not waiting, and each test without an assertion of its own was looked at (they hand
  over to a helper that asserts, or show that nothing is thrown).
- **20 Sheets against code.** The last ones: R387, R388, R398, R401, R402.
- **18 Remote walk.** Every row, button and list of every page opened and left with the remote: 154 opened, 0 problems
  (emulator runs 51653019186 and 51656396967). "Who's watching" goes back as it should.
- **11 Disk use over time** (R434). Every place the app writes to has a limit or goes with its title: seek pictures 500 MB,
  the diary 320 MB and four weeks at most (that is on purpose, R171; the 131 MB seen were within it), logos 32 MB, copied
  subtitles 100 files, automatic backups five, scans ten, posters and backdrops with their title. Three had none: the
  catalogue's answers, card-sized posters and the stills of videos that are gone.
- **5 Simplify** (R436). Everything nothing could reach is gone, with its texts, pictures, layouts and start-up names. About
  twenty small methods that only tests use stay.
- **16 A poor connection** (R352, R353). Emulator run 51663269399, over a Windows share and SFTP: the film goes on
  by itself after the line dropped, after the server hung for a while and after it was gone and came back; a slow line shows
  the ring; a copy comes through all three whole; Files opens nothing and says "Not reachable". Not tried: a real server.
- **12 No network at all.** The same 154 with the network off (run 51656396967): 0 problems. Its backups failed for another
  reason (R432, mended since).

- **15 Pulled out from under it.** Emulator run 51709521474: every page ended by Android came back where it was, with the
  remote on the same thing; eleven kills and unplugs in the middle of a scan, a backup, users and tags and a huge library,
  and every database was whole. The earlier "problems" were the checker's: it compared the name of the page behind, and
  stood on Details' Extras tab, which hides once a film turns out to have none.
- **8 Big library** (R431, R433, R437; #284, #286). With 10,000 films and 50,000 episodes, before and after: Search 486 to
  431 MB, playing 506 to at most 430 MB (limit 450). The library is in memory once. With an ordinary library no page is
  over 348 MB. See "Left" for what is still over.
- **3 Memory and leaks, 7 Soak** (R346, R347). Emulator run 51709521474: twelve rounds of the same evening in 45 minutes,
  0 problems. Memory 256 to 297 MB with no climb, threads, open files and pages level. What grew from 16 to 160 MB in
  the long soak before it was the diary (`files/supernova-diagnostics`), on purpose and capped at 320 MB and four weeks
  (R171); everything else grew by 1.3 MB. The soak now counts the two apart.
- **19 Sitting idle.** Emulator run 51290348758 (23 Dec): an hour on Home and an hour with a film paused. Memory, threads and
  network flat, and paused nearly no work. Home at rest draws about 335 frames a minute and that costs 46 s of processor a
  minute there, steadily; the emulator draws without a graphics chip, so the Shield's report is the one to go by. Not
  repeated on 0.161.2.

## Left, with where to pick it up

1. **Home and Movies with 10,000 films** go over 450 MB for a while (Home 498, Movies 529 at most, run 51709521474). Java's
   share swings between 80 and 200 MB there: what is left from one reading of the library until Android clears it up.
2. **Work that still walks the whole library for one title or one opening:** `FolderBrowser.setLibrary` (each folder opened in
   Files), `PreviewVariants`, `OfficialTitleArtwork`, `LibraryStatistics`. `PreviewDiscovery.similar` is quick now.
3. **In the evening walk with 10,000 films, one OK on Play in three did nothing** (Details stayed in front); not with an
   ordinary library. Not looked into; the checker now says where the remote was.
4. **4 Speed** (0.162.1: causes fixed, see `docs/0.162/SPEED.md` for the figures; left open: #340, #341). Files › This Device 425 ms on its first opening, 650 with 10,000 films, on the emulator (limit 400).
5. **14 Second opinion:** done in 0.162.2, over the whole change up to 0.162.1. Nothing left: #349, the owner's to decide at first, was
   approved and fixed the same day.

## Loose ends of 0.161.1
- R371 (Settings and Search in Fix match) has no test of its own; nor has Search after a title is marked or removed.
- A real 0.159.3 backup restored once on the new code (R386 has only a small test).
- R350 against the real TMDB; deleting on a real Windows share (R396): neither can be reached from where the tests run.
- Files › Connections › Network options shows the newer SFTP and SMB methods as on before they were ever set, while the file
  library reads them as off; only an address kept from long ago would notice.
- The subtitle sample in Settings can't show the font chosen there.

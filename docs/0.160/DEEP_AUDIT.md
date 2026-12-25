# The deep audit

The brief is `docs/0.159/BRIEF_FESTIVE_RUN.md` › "The deep audit" (21 checks, and the change of plan of 24 Dec). Later
features get a delta audit: `git diff <last audited commit>..HEAD` with the same 21 checks, then a row here.

## In numbers (24 Dec 2026)

- **135 faults found**, each with its own issue (R301 to R436, bar R326, which 0.160.6 already had).
- **38 fixed in 0.161**, **69 fixed in 0.161.1** (three of them, R416, R417 and R419, are faults of the test run itself), **27 fixed for
  0.161.2** (R407 to R415, R418, R420 to R436), 1 not built (R378, #212: a piece of design work).
- **14 of 21 checks finished:** 1, 2, 5, 6, 9, 10, 11, 12, 13, 16, 17, 18, 20 and 21.
- **0.161.2 is a job with a fixed end** (owner, 25 Dec; `BRIEF_FESTIVE_RUN.md` › "0.161.2, the capped job"): the owner's
  notes on 0.161.1, check 8's memory, and what is left of 3, 7, 15 and 19. Check 4 (speed) is parked.
- **Check 14 (second opinion) is on hold** at the owner's request (24 Dec).

## The 21 checks

"Not started" means not started again since the change of plan of 24 Dec: most have already given faults, all in the count
above, and what each still needs is under "Left".

| Check | What | |
| --- | --- | --- |
| 1 | Scope | done |
| 2 | Bug hunt | done |
| 3 | Memory and leaks | not started |
| 4 | Speed | not started |
| 5 | Simplify | done |
| 6 | Security and privacy | done |
| 7 | Soak | not started |
| 8 | Big library | running |
| 9 | Upgrade | done |
| 10 | Clock and calendar | done |
| 11 | Disk use over time | done |
| 12 | No network at all | done |
| 13 | Odd names | done |
| 14 | Second opinion | on hold (owner, 24 Dec) |
| 15 | Pulled out from under it | not started |
| 16 | A poor connection | done |
| 17 | TV and amplifier | done |
| 18 | Remote walk | done |
| 19 | Sitting idle | not started |
| 20 | Sheets against code | done |
| 21 | Libraries and tests | done |

## Audited

| Commit | Date | Areas | Checks finished |
| --- | --- | --- | --- |
| `3ece5c840` (the signed 0.161) | 22–24 Dec 2026 | All: Home, Details, Search, Player, Files, Settings, users and tags, Transfers, screensaver, onboarding, Trakt row, network statistics, home-screen rows, diagnostics, engine glue | 1, 2, 5, 6, 9, 10, 11, 12, 13, 16, 17, 18, 20, 21 |

What 0.161.1 itself changed (deleting, Details, marking as watched, the library's reading) has its own tests, but no
second pair of eyes yet: it belongs to check 14 and to a delta row.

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

## Left, in this order

1. **15 Pulled out from under it.** The databases, copies and backups came through every cut whole. To see again: Details,
   Files and the player after being ended (R358 to R362 were mended since).
2. **8 Big library.** Memory went over the report's limit on Home, Movies, Search and Files (450 MB), and one crash was
   counted, not looked into. Much is mended since (R381 to R385): measure again. Then: old copies of the library held by
   pages in the background, and work that walks the whole library per title (`FolderBrowser.setLibrary`,
   `PreviewVariants`, `OfficialTitleArtwork`, `PreviewDiscovery.similar`, `LibraryStatistics`).
3. **3 Memory and leaks**, **7 Soak**, **19 Sitting idle.** One four-hour run after R357: open files and the subtitle surface
   must stay flat. An hour on Home and an hour paused were flat already.
4. **4 Speed.** Files' first opening again (1.16 s on the emulator before R379); Details without the hidden page behind it (R436).
5. **14 Second opinion** (on hold, owner, 24 Dec), at the highest thinking level, over the whole change including 0.161.1.

## Loose ends of 0.161.1
- R371 (Settings and Search in Fix match) has no test of its own; nor has Search after a title is marked or removed.
- A real 0.159.3 backup restored once on the new code (R386 has only a small test).
- R350 against the real TMDB; deleting on a real Windows share (R396): neither can be reached from where the tests run.
- Files › Connections › Network options shows the newer SFTP and SMB methods as on before they were ever set, while the file
  library reads them as off; only an address kept from long ago would notice.
- The subtitle sample in Settings can't show the font chosen there.

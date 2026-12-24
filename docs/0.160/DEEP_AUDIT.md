# The deep audit

The brief is `docs/0.159/BRIEF_FESTIVE_RUN.md` › "The deep audit" (21 checks, and the change of plan of 24 Dec). Later
features get a delta audit: `git diff <last audited commit>..HEAD` with the same 21 checks, then a row here.

## In numbers (24 Dec 2026)

- **103 faults found**, each with its own issue (R301 to R404, bar R326, which 0.160.6 already had).
- **38 fixed in 0.161**, **64 fixed in 0.161.1**, 1 not built (R378, #212: a piece of design work).
- **5 of 21 checks finished:** 6, 9, 10, 17 and 20.
- **Running: check 2** (reading, while 0.161.1 is tested). The rest follow **one at a time, in the order below**.

## The 21 checks

"Not started" means not started again since the change of plan of 24 Dec: most have already given faults, all in the count
above, and what each still needs is under "Left".

| Check | What | |
| --- | --- | --- |
| 1 | Scope | not started |
| 2 | Bug hunt | running |
| 3 | Memory and leaks | not started |
| 4 | Speed | not started |
| 5 | Simplify | not started |
| 6 | Security and privacy | done |
| 7 | Soak | not started |
| 8 | Big library | not started |
| 9 | Upgrade | done |
| 10 | Clock and calendar | done |
| 11 | Disk use over time | not started |
| 12 | No network at all | not started |
| 13 | Odd names | not started |
| 14 | Second opinion | not started |
| 15 | Pulled out from under it | not started |
| 16 | A poor connection | not started |
| 17 | TV and amplifier | done |
| 18 | Remote walk | not started |
| 19 | Sitting idle | not started |
| 20 | Sheets against code | done |
| 21 | Libraries and tests | not started |

## Audited

| Commit | Date | Areas | Checks finished |
| --- | --- | --- | --- |
| `3ece5c840` (the signed 0.161) | 22–24 Dec 2026 | All: Home, Details, Search, Player, Files, Settings, users and tags, Transfers, screensaver, onboarding, Trakt row, network statistics, home-screen rows, diagnostics, engine glue | 6, 9, 10, 17, 20 |

What 0.161.1 itself changed (deleting, Details, marking as watched, the library's reading) has its own tests, but no
second pair of eyes yet: it belongs to check 14 and to a delta row.

## Finished
- **6 Security and privacy.** The ways in from outside that stay open are deliberate; no login, name or whole file name in
  logs or reports (R334, R337, R338).
- **9 Upgrade.** 0.161 over 0.160 starts cleanly with the new database (emulator run 51247777078).
- **10 Clock and calendar** (R310, R336).
- **17 TV and amplifier.** Nothing found in the code; the real TV and amplifier stay for the owner (#109).
- **20 Sheets against code.** The last ones: R387, R388, R398, R401, R402.

## Left, in this order

**2 Bug hunt, first: one suspicion that touches files beside a film.** When a title goes, the scanner deletes the local
picture files named in the library's own columns (`VideoStoreImportService.processDeleteFileAndVobCallback`, table
`delete_files`). To check: can a picture of the owner's own beside a film (`poster.jpg` read through an .nfo) ever stand in
those columns, or only the app's own copies? Not looked at yet; it is as NOVA wrote it.

1. **13 Odd names.** Descriptions, pictures and resume notes beside a film whose name holds `#`, `?` or a lone `%`
   (`NfoParser`, `LocalImages`, `XmlDb`, `SubtitleManager:295`): one test in MediaLib.
2. **2 Bug hunt, the rest.** UPnP's list of waiting requests is changed from three threads without a lock
   (`UpnpServiceManager`); Fix match on a show from its own page ends in "This show is no longer in the library" when its
   number changes; a title put back in the library another way stays missing until a restart; Undo after removing a show
   also brings back episodes removed earlier; a stream left open in `OnboardingRestore.open`.
3. **1 Scope.** Done with check 2: a list of what was read.
4. **16 A poor connection.** The rerun (51293138008) copied a film whole over a dropping line, but its test shares never
   reached the library, so no film was played over a poor line yet. Find out why, then play one (this also shows R352, R353).
   What does the screen say while Library Care's Remove, or marking a video personal, waits for a scan?
5. **15 Pulled out from under it.** The databases, copies and backups came through every cut whole. To see again: Details,
   Files and the player after being ended (R358 to R362 were mended since).
6. **18 Remote walk.** "Who's watching", where Back came to nothing (twice): the test's fault or the app's? Read the
   explore and offline logs of run 51290348758.
7. **12 No network at all.** The same logs.
8. **8 Big library.** Memory went over the report's limit on Home, Movies, Search and Files (450 MB), and one crash was
   counted, not looked into. Much is mended since (R381 to R385): measure again. Then: old copies of the library held by
   pages in the background, and work that walks the whole library per title (`FolderBrowser.setLibrary`,
   `PreviewVariants`, `OfficialTitleArtwork`, `PreviewDiscovery.similar`, `LibraryStatistics`).
9. **3 Memory and leaks**, **7 Soak**, **19 Sitting idle.** One four-hour run after R357: open files and the subtitle surface
   must stay flat. An hour on Home and an hour paused were flat already.
10. **4 Speed.** Files' first opening again (1.16 s on the emulator before R379); NOVA's hidden page is still built behind
    each Details page.
11. **11 Disk use over time.** The diagnostics diary reached 131 MB, though it should stop at about 100. Then each cache:
    a limit, or a reason.
12. **5 Simplify.** Code nothing can reach: old picker, tile and frost classes, `PreviewRemoteDetailsActivity` with its half
    of `PreviewMoviePage`, NOVA's half of `VideoDetailsFragment`, `PreviewTvTrailers`; unused texts; old names in the
    start-up profiles.
13. **21 Libraries and tests.** Newer versions are out for androidx.core, fragment, lifecycle, palette, zxing, sshj, Bouncy
    Castle, httpcore5 and tmdb-java; three Jetty advisories to look up (CVE-2026-10051, CVE-2026-8384, CVE-2025-11143). The
    test run should keep its pretend Android instead of fetching it each time.
14. **14 Second opinion**, last, at the highest thinking level, over the whole change including 0.161.1.

## Loose ends of 0.161.1
- R371 (Settings and Search in Fix match) has no test of its own; nor has Search after a title is marked or removed.
- A real 0.159.3 backup restored once on the new code (R386 has only a small test).
- R350 against the real TMDB; deleting on a real Windows share (R396): neither can be reached from where the tests run.
- Files › Connections › Network options shows the newer SFTP and SMB methods as on before they were ever set, while the file
  library reads them as off; only an address kept from long ago would notice.
- The subtitle sample in Settings can't show the font chosen there.

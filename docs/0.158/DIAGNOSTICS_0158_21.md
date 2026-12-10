# 0.158.21: diagnostics, first look (10 Dec 2026)

The owner's report of 10 Dec 10:12. It holds about 14 minutes on 0.158.21 (installed 09:58: Settings, Files,
Movies, TV Shows, Search, two deletes), plus 0.158.20 from 9 Dec 15:34 (after the last report read,
`DIAGNOSTICS_0158_20.md`) to 09:58. The summary's OVER lines mostly come from 3–9 Dec on 0.158.20, already read.
Too short for the week's verdict; the full read follows the next report. Personal details (connection names and
addresses, drive names, folders) are left out. Times are local time.

## 0.158.21

| What | Evidence | Fix | Note |
| --- | --- | --- | --- |
| **R20 not fixed: the start-up local import still reads everything** | 09:58 start-up import: 97,068 rows checked in 87 s (the same count as before the fix; `R20LocalImportTest` expects about 2,000). By 10:05 the app held 796 MB (native 683 MB); Android closed it in the background at 880 MB, 11 s after the owner left it. After the restart, without the import: 259–365 MB | Find why the narrowing isn't used on the Shield (the test's storage layout differs from the Shield's: internal storage plus two USB drives); log which storages and folders the import reads and why; prove it with a test on the Shield's layout | R35 |
| The 800 MB memory incident didn't fire | the sample before was 796 MB, the kill at 880 MB came between samples | also sample memory when the app goes to the background and after each import | R35 |
| **Deletes try the wrong connections first** | the film (10:05) and the show (10:09) were deleted, but each first tried a WebDAV connection (refused, 401 / "provider owned") and another SFTP connection (authentication error), each logged as an error and an incident, before the right SFTP connection did it | delete through the file's own connection only | R36 |
| R19 Delete: no crash | Delete on a show from TV Shows, warning, deleted; the show left the page | — | confirmed |
| **Left on a Connections row jumped to a tab** | 10:05:49: Left on the first button of a connection row moved focus to the Your Library tab and switched the page | Left at a row's first button stays put (RULES §16); Up into the tabs lands on the open tab (§4) | R37 |
| Focus slips (focus_lost) are mostly false alarms | 10 in the window: 8 are a panel opening from a Connections row (correct), 1 is Up into the tabs, 1 is R37 | count a slip only when focus moves with no key press, or lands in the top bar unasked | P116 |
| **Start-up times no longer logged** | no `startup_ready` / `startup_focus_ready` since 7 Dec, on 0.158.20 or 0.158.21 (cold starts at 09:58, 10:07, 10:09) | log them again; R23 (cold start onto Home) needs them | R38 |
| Files page slow to draw | Movies → Files 777–829 ms; This Device 752 ms, "held by: main thread: drawing This Device"; a 1 s freeze going from Settings to Files by the top bar (10:11:46) | step 2 (This Device off the main thread): check on 0.158.22 | known |
| Scans appear in two processes | the start-up import and both SFTP scans are logged by the app and the scanner process with identical times | step 2 (one scanner per source): check on 0.158.22 whether it was double work or double logging | known |
| Library Care badge | 188 waiting (the screenshot's "99+") | see what they are in the next report | P115 note |
| Good | Settings opens in 167–280 ms, Search in 179 ms; other Files tabs 21–180 ms; no NOVA screen ran (VideoSettingsActivity gone); TMDB 45–85 requests a minute while browsing, no failures; no crash | — | — |

## 0.158.20, overnight 9–10 Dec
- **9 Dec 22:03: the import-identity crash again** (the 7 Dec 19:56 one: two files claim one import identity, the
  import thread dies). Fixed in 0.158.21 by skipping the row (judgement call F 6); none on 0.158.21 so far.
- Nothing else new: no player errors, no other crashes.

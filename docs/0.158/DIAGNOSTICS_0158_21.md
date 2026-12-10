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

## Second report, 10 Dec 10:46 (10:12–10:46 on 0.158.21)

**R39 (serious): Home leaks memory while the hero changes by itself, then freezes and is closed.** With Home left
alone (the hero changing about 8 times a minute), memory climbs by about **88 MB a minute**, roughly 11 MB per hero
change, all native (pictures):

| Time | Memory (PSS) | What happened |
| --- | --- | --- |
| 10:34 | 362 MB | fresh start on Home (cold start drawn in 2.0 s) |
| 10:40 | 917 MB | over the 800 MB limit (`memory_over_limit` fired) |
| 10:42–10:45 | 1,105–1,268 MB | the screen froze again and again: 2–27 s each, "stalled" 21 s and 37 s |
| 10:45:37 | 1,627 MB | Android closed the app |

The same happened in the run before (10:13–10:28: 860 → 1,171 MB, freezes up to 18 s, a 17.7 s stall) and in a short
run at 10:29–10:31 (580 MB native after two minutes; the owner closed it from Recents at 879 MB). So the start-up
import (R35) is not the only cause of the high memory: the hero is. Likely cause: each hero change binds new artwork
(backdrop, logo, the three-card window) and the old pictures are never released. 0.158.20 added the three-card hero
window and 0.158.21's R26 fix replaces the card's artwork views on each change (judgement call F 4). Fix: reuse the
hero's views and release the outgoing pictures (or recycle them through the shared picture cache with a size cap);
decode backdrops at the hero's size, not the file's. **Test:** Home left alone for 60 automatic hero changes, native
memory within 50 MB of where it started; the same after 60 Left / Right presses on More.

**R38 narrowed:** start-up times are logged again on some starts (10:33: 2.0 s; 10:45: 2.8 s, both well under the 4 s
limit) but not on others (09:58, 10:07, 10:09, 10:29). Log them on every cold start, whatever starts the process.

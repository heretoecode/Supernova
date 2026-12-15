# 0.158.25: diagnostics read before Brief H (15 Dec 2026)

The owner's report of 15 Dec 16:18 (local time), covering 12 Dec 20:57 – 15 Dec 16:18 (67 h) on 0.158.25: two
plays, Home, Movies, TV Shows, Files, Settings, Search. Personal details (connection names, addresses, folders,
titles beyond what the owner already wrote in the review) are left out. Times are local time.

## Real faults (go into Brief H step 1)

| What | Evidence | Fix | Item |
| --- | --- | --- | --- |
| **Settings still written while playing** | 20 writes during the two plays: `user_paused_video(_uri)`, `reopen_*` (left_ms, child, cell, tab, position, boot_ms), `last_time_video_played_utc`, `preview_journey…:time`, `preview_home_rows…` | hold every write until playback ends; the test must drive the real write paths (R47's test only covered one) | Brief H 3 (R66) |
| **Library reads overlap, up to four at once** | `job_overlap` running 2, 3, 4; "ran again straight after itself" 12 times; one read's query took 4.8 s and another 3.4 s while others ran (normally about 200 ms) | one library read at a time for the whole app; a new request replaces a waiting one | Brief H 12 (R111, R165) |
| **Scans run again straight after themselves** | 6 times; `scan_started` logged 8 times for 5 scans requested | each scan once; one start, one finish, one tally | Brief H 14 (R167) |
| **A cancelled SFTP scan counted as a failure** | 13 Dec: `scan_failed` + `scan_batch_failed` + an incident, stage directory listing, `SftpException` caused by `InterruptedIOException`: the scan was stopped (the app went to the background), not broken | an interrupted scan is logged as cancelled, not failed, and raises no incident; it resumes at the next scan | **R195**, step 1 (with item 14) |

## What the owner did not see on screen

| What | Evidence | Recommended fix | When |
| --- | --- | --- | --- |
| Cold start up to 8.9 s | `startup_ready` 3.0, 3.1, 3.7, 8.9 s onto Home; 6.4 s when the first screen was Search | R102 (faster cold start) | Brief H 24 |
| Every library read spends 2.4–3.6 s on Home's "featured" step and 1.0–1.7 s on rows | 13 reads, each with featured 2419–3573 ms, even when a library page was opened | R98 (no featured step for a library page) and the one-read rule above | Brief H 23, 12 |
| Page switch TV Shows → Movies 539 ms (limit 400 ms); twice a page was left within a second (Movies ↔ TV Shows) | `page_switch` and frustration signals 14 Dec 00:04, 00:07 | follows from the overlapping reads; re-measure after step 1 | 0.158.27 check |
| Memory on Details and playback peaks 430 MB (limit 450 MB) | health summary | R125 (Details memory) | Brief H 25 |
| Seek preview pictures off | `thumb_skip` reason `disabled` on the SFTP play | R61 (seek preview really shows pictures) | Brief H 18 |
| A dead key in Search results | `focus_anomaly_suspected` repeated unhandled navigation on a results card (14 Dec 00:58) | the new results layout (R145–R153) with a test for every direction | Brief H 28 |
| One "freeze" of 1.0–1.6 s at start-up | `main_thread_freeze` on Home whose trace is `HardwareRenderer.nSetStopped`: Android stopping the screen's drawing as it went to the background, not the app's work | don't count waits inside the system's stop as freezes | **R196**, 0.158.27 |
| No automatic backups in 67 h | spot-check "Automatic backups: 0" | check whether Back up automatically is on; if it is, the schedule is broken | **R197**, 0.158.27 check |
| NOVA pieces still run | `MainActivityLeanback`, its `MainFragment` (the host of Supernova's Home), `CustomLibraryActivity`, `PlayerActivity`, `VideoDetailsActivity`/`Fragment` | expected until the clean-out; item 43 must prove `MainFragment`'s old routes never open, not that it never runs | Brief H 43 note |
| The `:next_listing` process killed three times in 3 s | `android_process_exit` reason 2 (signal) for the helper process at 00:58 | the owner closed the app (a user stop followed); nothing to fix | — |

## Good
No crash; IntroDB hits in 136–953 ms; the SFTP reconnect after a 26-minute pause took 1.5 s; slow frames 0.1–0.6 %
on every page; Files tabs within 109 ms; one focus slip in 67 h.

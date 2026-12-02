# Diagnostics read: 0.158.12 (report exported 2 Dec 2026, 17:55 UTC)

Build 0.158.12 (code 1592, source `b7b14fd`), the owner's Shield. This read covers **only 0.158.12**: 27 Nov 12:37 to
2 Dec 17:55 UTC, about 12,400 events. Read by Claude on 2 Dec; fixes are in `BRIEF_0158_C.md` item 16 (D19–D25).

## Better than 0.158.9
- Focus slips in this version: 16 (0.158.9: dozens a day). The rest are presses at a row's end and on the tabs.
- Page switches within budget (slowest 371 ms); slow frames under 2 % on every page; Details down from 7.6 % to 1.2 %.
- Every failure now carries a reason (item 9 works), except crashes (below).

## Faults
| # | What | Evidence | Fix |
| --- | --- | --- | --- |
| 1 | **Two crashes, reason not recorded** (27 Nov 12:59 and 13:00: the MobLand / Robin Hood stale-copy crashes, P1–P2) | `uncaught_exception` with `reason: not_known`, no class, no trace | D19: crashes must record class, message and stack (the uncaught handler bypasses item 9) |
| 2 | **Stale copies still fail to play**: 16 SFTP opens "file unreadable", same minutes | `player_error`, `stream_backend_read_error` | P1–P3 (stage 1) |
| 3 | **D16 not working**: TMDB show 205037 still refreshed and failing (33 times over five days, "Season refresh retained stale cache"); 34 × 404 on tv/id and seasons | `metadata_package_failed`, `metadata_network_failed 404` | D20: stop retrying a 404'd show for good, put it in To fix; prove with a test |
| 4 | **TV Shows posters missing on disk** (D8 from 0.158.7, still there): 137 `FileNotFoundException` on `tv.grid` | `artwork_failed` | D21: re-download a poster whose cached file is gone; never a blank card (P37) |
| 5 | **Network down moments**: 32 TMDB `UnknownHostException` | `metadata_network_failed` | D22: back off quietly while offline, retry when the network returns, no error spam |
| 6 | **NOVA pieces still running**: MainFragment, VideoDetailsFragment, PrefsFragment and their activities | health summary | Item 14 (clean-out) |
| 7 | **Memory over the limit in playback** (peak 473 MB); Android killed both processes on 1 Dec 11:54 (signal 9) | `performance_trend`, `android_process_exit` | P42 / D18 |
| 8 | **One 1 s freeze**; cold start to Home 3.8 s (budget 2.5 s) | health summary | P42 |
| 9 | **SFTP scanned 66 times in five days** (47 by the native scheduler): more than "every 6 hours" | `scan_complete` | D23: one scheduler, honour the 6 h rule (D14) |
| 10 | **A delete failed with reason unknown** | `delete_failed reason=unknown` | D24: name the reason (item 9 missed this path) |
| 11 | **Thumbnail decoder returned no frame** ×16 | `thumb_error_trace` | D25: fall back to the next frame / artwork quietly |

## The Agency (30 Nov 02:41, P39)
Details opened at 02:41 and 02:42; a scheduled scan finished at 02:42:57 and the counts were right after it. So
Details showed totals not yet from the library (TMDB's) until the scan's counts arrived: P39 stands as written.

## What the owner didn't see
Crashes still leave no reason; the "TMDB doesn't know this show" fix isn't working; TV posters still vanish from the
cache; scans run more often than the 6-hour rule; old NOVA screens are still alive under Home, Details and Settings;
playback memory is high enough for Android to close the app.

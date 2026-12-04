# Diagnostics read: 0.158.18 (report saved 4 Dec 2026, 01:11 local time)

The owner's report after the first part of the 0.158.18 walkthrough (`REVIEW_0158_18.md`). Build `c53be74`. Times are
local time. Tonight's window: 00:43–01:11. The 7-day health summary is read at the end.

## What the owner saw

### R1. Seedbox titles that won't play (P56): it isn't SFTP, it's the stored address
- Five failed opens (00:55:50, 00:55:52, 00:58:15, 00:58:20, 00:59:00), each `file_unreadable_network`, code 1001,
  within half a second of pressing play.
- **None of them reached the SFTP connection:** no connection opened, no bytes read. The title that played (00:57:41)
  opened its SFTP stream in 0.14 s and read normally. So the player gave up on the title's stored address before
  asking the connection for anything.
- The seedbox is two folder records: one with 179 files, the other empty (every scan tonight: second folder, 0 files).
  This fits the owner's finding (P61): the failing titles are stored under the old, empty folder.
- **Why 0.158.17's new SFTP logging said nothing:** it lives in the SFTP layer, which these opens never reached.
- **Fix:** on open, resolve a network title through its connection's current folders; if the file isn't at the stored
  address, look for the same file in the connection's other folders and relink it (keeping its history, as P2);
  otherwise mark it in Missing files and say so (R2). Clear up the empty second folder record (P61). Log each failed
  open's connection and folder record (as redacted IDs) and whether the file exists there.

### R2. The black screen says nothing (P57)
- After the error at 00:55:52 the player retried once, then sat paused on black until the owner pressed Back at
  00:56:40. Fix: after a failed open, say so within a few seconds, with Try again and Back.

### R3. Back up now failed (P62, the accidental press at 01:11)
- `backup_failed` at 01:11:31: "Configuration changed during backup; retry to capture a consistent selection". It
  collected every category up to History, then gave up.
- **Cause:** background writes during the 26-second backup: 41 streaming-availability notes (R4), plus the scheduled
  scan's status and the backup's own status. The backup's consistency check counts any setting change, so on a busy
  app it can never finish.
- **Fix:** leave caches and status values out of the backup and out of its check (streaming availability, scan and
  backup status, diagnostics status); take the snapshot in one go; if something real changes, retry by itself up to
  three times before giving up. Test: a backup with settings being written alongside it finishes.

### R4. Files tab lag (P58): likely the streaming-availability sweep
- In the background, Supernova asks TMDB "where can I stream this?" for title after title: 95–124 requests a minute at
  01:10–01:11, ~330 tonight, and **writes a setting for each answer** (146 tonight).
- Constant settings writes are a known cause of stutter when switching screens (Android finishes pending writes when a
  screen pauses), and the sweep is busiest exactly while the owner is browsing.
- The routine logs for 00:59–01:04 (the worst lag) were pushed out (R6), so this is the leading suspect, not proven.
- **Fix:** keep streaming availability in the database, not settings; write in batches; run the sweep slowly and only
  when idle (pause while the remote is in use); remember answers for days. Then measure the Files tab switch.

### R5. The crash at 01:04 (P60) left no trace
- Last record 01:03:06 (a remote press on the Files tabs going nowhere), new start 01:04:06. No uncaught exception, no
  freeze record, no "previous session ended badly" at the next start. At 01:03 the app had 111 threads and 285 MB of
  native memory; the system wasn't short of memory.
- **Fix:** at each start, read Android's own record of how the last run ended (`ApplicationExitInfo`, available on
  Android 11: crash, native crash, not responding, killed for memory) and put it in the report. Thread count to the
  health summary (limit to set).

### R6. The report only covers the last minute in detail
- The routine logs run from 01:10:33 to 01:11:35: the sweep's chatter (R4) fills the five routine files in about a
  minute, so the lag and the crash minutes are gone. Important events (errors) survived.
- **Fix:** summarise metadata requests per minute instead of logging every request and response body; keep the
  per-minute frame summaries with the important events; larger budget for the routine logs.

### R7. Opened on Movies (P55)
- Supernova's process started in the background at 00:43, twelve minutes before the owner opened it at 00:55 (the
  scheduled "look for new videos" or Android), so the launch reused a living app and restored its last page. The
  30-minute rule (RULES §16, approved tonight) fixes it whatever started the process.

## What the owner didn't see (7-day health summary)

| Over its limit | What it shows | Recommended fix |
| --- | --- | --- |
| Memory on Details: peak 467 MB (limit 450) | Details is the heaviest page | Release the hero and tab artwork of the page you left; smaller images for rows |
| Movies → Home switch: 1,397 ms (limit 400) | Slowest page change | Measure again after R4; then cache Home's rows |
| Two freezes of a second (27 Nov: the trailer's web view created on the main thread; 2 Dec: player) | Short hangs | Create the trailer view ahead of time or off the press; look at the player's wait |
| Focus slips: 64 (limit 20) | Tonight: repeated presses going nowhere on the Files tabs; a focused item on Files 845 px tall with only 421 px showing (01:01) | Check the Files tab row's edges; scroll a tall focused item into view |
| NOVA pieces still running: 8 (TV show and film Details shells, Settings' shell, the old main fragment) | Old screens still host new pages | 0.159 NOVA clean-out (already planned) |

Also:
- **Artwork failures:** 155, reason "not known": the log doesn't say why. Fix: record the reason.
- **Metadata:** 51 titles "not on TMDB" (404), 42 "season refresh kept a stale cache", 36 short network drop-outs.
- **Crashes on 3 Dec morning** (six, the show matcher on 0.158.16): fixed in 0.158.17 (P54a); none since.
- **Seedbox playback itself is healthy** when the address is right: opened in 0.14 s, first picture in about 2 s;
  a 333 ms hitch at the start.

## Diagnostics upgrade: catch what this report missed (proposed 4 Dec, waiting for the owner)

| # | Gap tonight | Upgrade |
| --- | --- | --- |
| G1 | The 01:04 crash left no trace | At each start, read Android's record of how the last run ended (`ApplicationExitInfo`: crash, native crash, not responding, killed for memory, user or system), with its time and description; the not-responding trace where Android keeps one. Top of the health summary: "Last run ended: …" |
| G2 | Detail only covered the last minute | Metadata requests summarised per minute (count, service, slowest, failures) instead of four events each; screens, focus, frames and key presses in their own log that chatter can't push out, keeping at least the last 30 minutes |
| G3 | The report didn't say how far back it saw | A coverage line per log at the top: "Detail from 01:10:33 · errors from 27 Nov"; a warning when detail covers under 15 minutes |
| G4 | The failed opens didn't say which step failed | Each open records its steps: title → stored address → connection and folder record (redacted IDs) → does the file exist there → connection opened → first bytes; the failure names the step |
| G5 | The black screen wasn't flagged | Record when a failure message is shown to you and how long after the error; flag "black screen for over 5 seconds with no picture and no message" |
| G6 | The Files tab lag wasn't measured | Time every tab switch (Files, Details, Settings), not only top-level pages, with a limit (400 ms); for each slow switch, note what was running in the background (scan, streaming sweep, backup, artwork) |
| G7 | Remote lag wasn't measured | Time from a key press to the screen answering; limit 150 ms; the slowest presses listed with their page |
| G8 | Background busyness wasn't flagged | Health summary lines for background requests a minute, settings writes a minute, thread count and native memory, each with a limit |
| G9 | The backup didn't say what changed | A failed backup names the setting that changed (its name, never its value) and what changed it |
| G10 | Artwork failures "not known" | Record the reason (not found, timeout, decode, cancelled) |
| G11 | You have to tell us the time | **Mark this moment** (parked idea): a long press of a remote button drops a marker ("owner marker 01:03") into the logs, so the report shows exactly where you saw something. Suggested as part of this upgrade; the owner decides |
| G12 | The health summary mixes seven days | A "This session" block at the top (since the app last started) above the seven-day block |

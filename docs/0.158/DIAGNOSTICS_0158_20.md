# 0.158.20: diagnostics (start of the 0.158.21–0.158.24 run, 9 Dec 2026)

**The report meant to come with the starting message did not reach this session** (nothing in the uploads, the
inbox or an "Inbox:" issue). The brief says ask once, then carry on, so this note is written from the reports already
read during the 0.158.20 walkthrough (5 Dec 22:51 and 22:53, 6 Dec 02:48, 03:35 and 19:11, 7 Dec 12:09) and the
7 Dec summary figures the brief lists. If the owner sends the newer report, it is read at the start of step 2 and
anything new is added here.

## Faults, each with its fix and step
| Seen | Cause | Fix | Step |
| --- | --- | --- | --- |
| Search crash, 5 Dec 22:51:44 (R17) | null name in the results sort | missing name sorts as ""; worker failures caught | 1 |
| Delete all episode files crash, 6 Dec 03:34 (R19) | NOVA `EpisodesLoader` built on a background thread | plain database query; any failure a message | 1 |
| App froze and was closed, 6 Dec 19:05 (R20) | start-up local import copied 97,068 file rows from every storage; native memory 1.16–1.48 GB held | read only the added folders, only videos and companions, only what changed; memory over 800 MB an incident | 1 |
| 1.1 s freeze on Home, 6 Dec 19:03:45 (R21) | the redactor compiles a pattern per event on the main thread | compile once; record off the main thread | 1 |
| Library page date per card (R22) | a new date format per card | one shared formatter | 1 |
| Hero Left / Right drops focus to the top bar, 7 Dec 12:09 (R26) | the hero rebuild removes the card holding the focused More | rebind in place; `focus_lost` event | 1 |
| Search "dune" 33 s (R11) | every search reads and cleans the whole library, patterns compiled per field | a stored search index | 2 |
| Six to eight library reads at once, 6 Dec 02:46 (R18) | each page visit starts a full read (4.8–8.5 s) | one library copy in memory | 2 |
| Posters 232 ms median, 6 failing every visit (R24) | full-size decode when the card is already on screen | card-sized copies, load ahead, bigger cache | 2 |
| Backup write stage twice in a second, 9.9 s | write repeated | write once | 2 |

## Slowness and memory (7 Dec summary)
- **tv → Files 10.5 s once; Files › This Device 10.9 s once.** This Device waits for the local snapshot (R20's
  97,068-row copy) and self-repair. Step 1's R20 fix shrinks the snapshot; step 2 makes self-repair yield to Files.
- **Slow frames: Details 31.8 %, the old `TvshowActivity` 18.5 %.** Details: P102 (artwork drawn late) and the
  per-frame poster decode (R24) in step 2. `TvshowActivity` is a NOVA screen still reached: listed below.
- **Memory:** native 1.16–1.48 GB after a local scan (R20, step 1); otherwise Movies 393 MB, TV 334 MB, Files 236 MB,
  well under the limit.

## Focus slips: 51
Mostly repeated presses with nowhere to go on Files › Connections (edges of the page, step 2 item 17), and the R26
hero drop (step 1). The `focus_lost` event added in step 1 names what took focus, so the next report says where each
slip came from.

## Player errors: 25 "file unreadable (network)"
All on connection files. They match the seedbox's second, empty folder record (R14) and the SFTP open fault (P54c):
step 2 tidies R14, step 3 fixes P54c and adds "keep indexed titles when a source doesn't answer" (NOVA's five).

## NOVA pieces that still ran
`SubtitlesDownloaderActivity2` (Download subtitles: retired from that path in step 2, P100/P104),
`TvshowActivity` (reached from an old path: the no-old-screens test gains it in step 1 where Settings is checked; the
path itself goes in the 0.159 clean-out), `VideoSettingsActivity` (old NOVA Settings: step 1 makes the new Settings
the only way in and adds it to the no-old-screens test).

## What the owner did not see
1. **The start-up local scan read every file on all three storages** (97,068 rows) though only two NVIDIA folders
   are added, and held about 1.2 GB afterwards. The freeze on Movies was the symptom; the scan was the cause. Fix: R20
   (step 1).
2. **Pages piled up six to eight full library reads** when moving quickly between them (R18): nothing visible except
   "could be a little faster". Fix: step 2.
3. **Six posters fail and are fetched again on every visit** (R24): the cards just look slow. Fix: step 2.
4. **The backup writes twice** in the same second (9.9 s): one file appears, so it looked fine. Fix: step 2.
5. **Focus loss leaves no trace:** a focused view removed from the screen logs nothing, so R26 had to be inferred
   from the gap between key and focus. Fix: `focus_lost` (step 1).
6. **The detailed log covers only a few hours** (5 × 256 KB), so the 18:38–18:49 scan detail was gone by 19:11.
   Fix: keep a week or two (step 4).

# Diagnostics read: 0.159.2, report of 19 Dec 23:39 (covers 18 Dec 12:45 – 19 Dec 23:39, 34 h)

Read on 19 Dec for the festive run's step 1 (CLAUDE.md › Diagnostics before coding). 50,125 events from 0.159.2
(code 1608) after removing duplicates across the rotated files. No crashes. One play (1 s of rebuffering, no dropped
frames). R numbers carry on from `REVIEW_0159_2.md`.

## Findings, worst first

| What the report shows | Evidence | Proposed fix | R |
| --- | --- | --- | --- |
| **The library is read up to ten times at once** | `job_overlap` 52 times: two copies running 23 times, three 10, four 5, five 5, six 2, **ten 3**. "Library read ran again straight after itself" 12 times. One read's query took **10.6 s** (others 0.2–7 s); "featured" takes 1.8–2.7 s every time. 15 reads for 42 page visits. | One read at a time: a request while one runs joins it instead of starting another; a burst of requests (scan results, page opens) is gathered into one read. Test: ten requests in a row cause one read. Featured (the hero choice) worked out once per read, not per page. | **R269** |
| **Title logos: more than half the requests never answer** | 559 title-logo requests, 252 answered (ready or cancelled), **307 with no answer at all**: no failure, no "no logo exists", no cancel (279 on Home, 17 Details, 8 Preparing playback). 6 of the 27 titles asked for never got a logo in 34 h. **Not TMDB (checked 19 Dec, owner asked):** of the 252 answers, 223 came from memory, 25 from disk and only 3 from the network; **275 of the 307 vanished requests were for titles whose logo the app already had** (answered from memory at other times). The other 32 are for the 6 titles never answered at all, never fetched or with no logo on TMDB. | This is R243's cause: requests vanish. Every request ends with an answer (logo, "this title has no logo", failed, cancelled), recorded in the report; a logo that exists is always shown. Test: a request whose answer is "no logo" and one that is superseded both end with an outcome. | **R243** (evidence) |
| **Old NOVA screens still open** | `legacy_component_started`: SubtitlesWizardActivity, SubtitlesDownloaderActivity2 and ManualVideoScrappingActivity once each. | Already in step 1 (the six old screens rewired and deleted). Confirms they are reachable today. | (0.159.1 list) |
| **Artwork copied on the main thread** | Slow work: `CardPosters.copyFile` 84.6 s in all, 439 times, up to 421 ms; `CardPosters.prefer` 80.1 s; `ArtworkRecovery.missingLocal` 37.7 s; `PreviewMetadataCache` reads 30-odd s on Details and Home, up to 455 ms. | Off the main thread, in the shared background worker; the page shows what's ready and fades in the rest. For the speed step (it is the measurement the speed step was waiting for), but the 400 ms+ ones cause visible stalls. | **R270** |
| **Seven freezes of a second or more** (limit 0) | Traces: the speckle bitmap made on the main thread (`PreviewUtilityBackground.speckleFor`); a card's focus edge built while Home lays out (`ArtworkEdge.<init>`); Files' mismatch check running a pattern match per folder (`MismatchStore.upToDate`); the trailer's web view created on the main thread when Details' Extras opens (`PreviewTrailer.show`); Details measuring its long text (`PreviewMoviePage.onMeasure`); the scanner hand-off waiting on settings (`ScanMetadataHandoff.drain`). The rest are Android's own drawing stops (R196 counts those out). | Speckle made once and kept (never on the main thread); edges and paints made once and shared; the mismatch check cached per folder; the trailer's web view made ahead, off the critical moment; the scanner hand-off off the main thread. R196 still applies to the system's own stops. | **R271** |
| **Cold start: 1.3 s of file reading in Home's start-up** | `MainActivityLeanback.onCreate` → `LibraryHealth.state`, `ForegroundImportRule.dueAndRecord`, `HeroExclusions.excluded`: up to 1290 ms on the main thread. Cold start to Home 3944 ms against a limit of 4000. | Read those after the first frame, in the background. Cold start should drop well under 3 s. | **R272** |
| **Focus slips: 54** (limit 20) | `repeated_unhandled_navigation` on Home 28; `offscreen_focus` in Settings 26 (the About lists: matches R264 and the licence reader); `restoration_fallback` in the player 10. | Settings: focus never off screen (R264 covers the licences; check the What's New list too). Home: find which edges swallow presses. Player: focus returns to the control you left. | **R273** |
| **Files › This Device slow** | 752 ms (limit 400); `FilesPageData.devices` reads the drives on the main thread (up to 524 ms). Page switch Movies → Files 1123 ms. | Drives read in the background and kept; the tab draws at once from the last reading. | **R274** |
| **No automatic backups** | "Automatic backups: 0" again; two exports ran (collect, copy, verify), both by hand. | R197 stands: check the switch; if on, find why the schedule never runs. | R197 |
| **Graphics memory always 0 MB** | Every memory-trend line shows graphics 0. | The reading is broken; fix it or drop the column. | **R275** |
| **"Settings written while playing" is a false alarm** | The 7 writes are the scanner's results (scan times and outcomes) during a play, not the player. | The check counts only the player's own writes. | **R276** |
| **The report can't see the hero's place** | No event records where Home's hero sits, so R240 (and R199) can't be confirmed from a report. | Log the hero's top after each first frame, rebind and auto-change; the report flags any top other than 112. | **R277** |

## What the owner wouldn't have seen

- The library being read ten times over is invisible on screen but costs memory and battery, slows everything
  while a scan runs, and is probably behind the slow page switches.
- More than half of all logo requests disappear without trace: the "hit and miss" logos have a measurable cause.
- Three old NOVA screens still open from somewhere (already booked for deletion).
- Memory is healthy: Home peaks at 396 MB, everything else under 350 MB (limit 450). No leaks across a 2.5 h
  session (19 Dec 15:23: 138 readings, ended lower than it started).
- Slow frames are fine everywhere except Details (2.4 %, limit 2.0 %), which the freezes above explain.

## R243's fix (approved by the owner, 19 Dec)
1. Find where a request the app could answer from memory is dropped, and stop it being dropped.
2. Every request ends with an answer, recorded in the report: the logo, "this title has no logo", failed or cancelled.
3. For titles never answered: ask TMDB once whether a logo exists; fetch and keep it if so, remember "none" if not.
Test: a request for a logo held in memory always ends with it on screen, including when the page is rebuilt while
the request is in flight.

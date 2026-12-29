# 0.162.1 done checklist (BRIEF_0162)

Each row: item | test | render | status. "done" names a test that failed before and passes now, and a render where
something visible moved. On waking: carry on from the first row that says "not started" or "in progress".

## 1. Broken things first

| Item | Test | Render | Status |
| --- | --- | --- | --- |
| #300 crash after downloading a subtitle | — | — | not proven (no picture; tested in the library itself, `OneImportWaitsTest`: a cut-short wait, a stop left from an import before, a step that fails) |
| #313 a scheduled scan of an SFTP connection | — | — | not proven (no picture; tested in the libraries themselves, `NoPageOpenTest`, whose three tests failed before the fix with the crash of the report) |
| #335 a scan starts again straight after itself | `Step4DiagnosticsTest.aScanIsARepeatOnlyOfItsOwnPlace` | — | not proven (no picture; and in the library itself, `OneImportWaitsTest`, `NetworkScannerServiceVideoTest`) |
| #314 copies: pauses, matches, metadata handoff, figures, the server copy removed later | `TransfersTest.aScanSlowsWhatIsUnderWayAndNeverStopsIt`, `TransfersTest.theReportHasEachCopysOwnFigures`, `TransfersTest.aNetworkCopyKeptForTheLibraryGoesOnceTheLibraryHasTheCopy`, `TransfersTabTest.networkCopiesThatMayGoNowAreOfferedOnce` | `transfers-10-still-there` | not proven (tested, and in the library itself, `OneFileListedTest`, `ScanMetadataHandoffTest`; a night of copies with the TV off needs the Shield) |
| #333 Home: one reading of the library per change; nothing read on the main thread | `LibraryReadOncePerChangeTest`, `HomeIsMadeReadyTest.homeFindsItAllInMemory` | — | not proven (no picture; tested, and in the library itself, `LibraryCountTest`; the next report counts the reads) |
| #334 Settings: nothing read on the main thread | `SettingsWorkspaceTest.aTabKeepsItsRowsAndAPressMovesOnlyTheFocus`, `SettingsWorkspaceTest.settingsAsksNothingOfTheLibraryItself` | — | not proven (nothing visible changes; the next report has the slow frames) |
| #312 the player judged at the screen's own rate | — | — | not started |
| #336 why artwork failed; closing records grouped | — | — | not started |
| #337 focus after an action on Files; the report names each slip | — | — | not started |
| #338 the six diagnostics improvements | — | — | not started |

## 2. Everywhere

| Item | Test | Render | Status |
| --- | --- | --- | --- |
| #321 the open tab's grey box, no underline | — | — | not started |
| #320 rows that run on; one gap; card caption; plain YouTube stills | — | — | not started |
| #322 focused row ink | — | — | not started |
| #325 headings about 19 px above their first row | — | — | not started |
| #330 the shared notice | — | — | not started |
| #331 menus whole and as wide as their content; More on every Files row | — | — | not started |
| #315 choosing between copies | — | — | not started |

## 3. Page by page

| Item | Test | Render | Status |
| --- | --- | --- | --- |
| #289 Player: Download subtitles in the panel's place | — | — | not started |
| #290 Player: the shadow fades | — | — | not started |
| #291 Player: titles and equal padding on a panel's lists | — | — | not started |
| #292 Player: Chapters and Episodes tabs always there | — | — | not started |
| #293 Player: chapter pictures for named parts | — | — | not started |
| #294 Player: the logo on Preparing playback | — | — | not started |
| #295 Player: Episodes strip | — | — | not started |
| #296 Player: settings the device can't do are hidden | — | — | not started |
| #297 Player: the panel clear of the clock and the cog | — | — | not started |
| #298 Player: the panel behind stays solid | — | — | not started |
| #301 Player: Subtitles on finds the best match | — | — | not started |
| #302 Player: a downloaded subtitle keeps its flag and SDH | — | — | not started |
| #303 Player: the Skip button | — | — | not started |
| #306 Player: no crackle on Audio boost | — | — | not started |
| #307 Player: Watch without …? padding | — | — | not started |
| #308 Search: the owner's icon | — | — | not started |
| #309 Search: whole rows only | — | — | not started |
| #310 Search: the streaming list moves up | — | — | not started |
| #311 Search: button wording, genre, stray arrow | — | — | not started |
| #304 Details: Restart for an episode and a film | — | — | not started |
| #305 Fix match without NOVA's progress box | — | — | not started |
| #317 Details: the Details tab never moves | — | — | not started |
| #318 Details: a show's facts | — | — | not started |
| #319 Details: a row already on screen never scrolls the page | — | — | not started |
| #299 Home: the hero while Right is held | — | — | not started |
| #323 Files: Include adds in one press | — | — | not started |
| #324 Files: one scan status | — | — | not started |
| #326 Files: Test connection counts through subfolders | — | — | not started |
| #327 Files: one pill column; Finished in order | — | — | not started |
| #328 Files: a port nothing answers on | — | — | not started |
| #332 Files: the folder picker | — | — | not started |
| #212 Files: a connection's folders as rows of their own | — | — | not started |

## 4. Small features

| Item | Test | Render | Status |
| --- | --- | --- | --- |
| #316 suggested tags in the Tags list | — | — | not started |
| #329 Copy to this device from posters and Details | — | — | not started |

## 5. The audit's loose ends

| Item | Test | Render | Status |
| --- | --- | --- | --- |
| Network options shows the newer SFTP and SMB methods as they are | — | — | not started |
| The subtitle sample shows the chosen font | — | — | not started |
| A test for R371 (Settings and Search in Fix match) | — | — | not started |
| A test for Search after a title is marked or removed | — | — | not started |
| A real 0.159.3 backup restored on the new code | — | — | not started |
| R350 (the real TMDB), R396 (a real Windows share) | — | — | not started |

## 6. Speed (audit check 4) and the end

| Item | Test | Render | Status |
| --- | --- | --- | --- |
| Audit check 4 (speed) | — | — | not started |
| "Next refinement build" bullets checked against 0.161.2 | — | — | not started |
| NOVA checked, the commit recorded | — | — | not started |
| Conformance, signing, notes, What's New, main, README, walkthrough | — | — | not started |

# 0.159.1 done checklist (BRIEF_0159_1; CLAUDE.md › Definition of done 7)

Each row: item | test | render | status. `tools/test_done_checklist.py` checks this file and 0.158's. 0.159.1 is
plumbing ("no page changes its design"), so most items have nothing to render and stay "not proven" until the
owner's walkthrough (Shield check list in `docs/0.158/NOVA_CLEANOUT_MAP.md`). Each class or method named is new in
this build, so it did not exist (failed) before it.

| Item | Test | Render | Status |
| --- | --- | --- | --- |
| 1 R194 — saved passwords sealed with a Keystore key; old rows dropped; Android backup off | `SavedPasswordsTest.noReadablePasswordInTheDatabase`, `SavedPasswordsTest.noOldFormatEntryIsKept`, `SavedPasswordsTest.aDatabaseFromNovaLosesEveryRowOnUpgrade`, `SavedPasswordsTest.androidBackupIsOff` | — | not proven (nothing on a page; the Shield check: SMB, FTP and SFTP ask once and remember after a restart) |
| 2 — Put.io removed everywhere | `PutioRemovedTest.noPutioClassStringRouteOrSettingIsLeft` | — | not proven (a removal has no picture; Shield check: no Put.io anywhere) |
| 3 — slow-work catcher in release builds, logging only; "Slow work on screen" in the report | `SlowWorkTest.slowWorkOnScreenListsTheWorstFirstWithRepeatsCounted`, `SlowWorkTest.theCatcherIsOnInReleaseBuildsAndOnlyLogs`, `SlowWorkTest.theCallSiteIsTheFirstSupernovaFrameOutsideTheDiagnostics` | — | not proven (shows in the next diagnostics report) |
| 4 — memory per session with the peak and its screen | `SlowWorkTest.memoryTrendReadsSessionBySessionWithTheScreenAtThePeak` | — | not proven (shows in the next diagnostics report) |
| 5 — a show's every route opens Supernova's Details; NOVA's show, season and more-details screens removed | `NoOldScreensTest.oldShowScreensAreGoneAndEveryRouteOpensSupernovaDetails` | — | not proven (Details' design is unchanged, only its host screen; Shield check: a show opens Details from Home, library pages, Search, Files and the player) |
| 6 — the player's info overlay, the network root, shortcut and listing screens and collections removed; WebViewActivity kept | `NoOldScreensTest.otherLeanedOnScreensAreGone` | — | not proven (a removal has no picture; Shield check: shares browse and play from Files; the player's info shows the technical panel) |
| 7 — NOVA's Shield home-screen rows switched off and the published ones removed | `ChannelsOffTest.shieldRowsAreOffAndThePublishedOnesGo` | — | not proven (Shield check: no Supernova rows on the Shield's home screen) |
| 8 — the loaders batch | — | — | parked (owner, 17 Dec): waits for the owner's word |
| 9 — Sentry and the observable-scroll library out | `UnusedLibrariesRemovedTest.sentryAndTheScrollLibraryAreOutOfEveryBuildFile`, `UnusedLibrariesRemovedTest.noSourceUsesThem`, `UnusedLibrariesRemovedTest.creditsAndInventoryNoLongerListThem` | — | not proven (nothing on a page; Settings › About no longer lists Sentry) |
| 10 — dead code: 11 classes and 104 unreferenced layouts and pictures removed | `tools/test_unused_resources.py` | — | not proven (a removal has no picture; the Shield check list's "every page opens") |
| 11 — ratchets: build and lint warnings and the five giant files may only go down | `tools/test_ratchets.py` | — | not proven (nothing on a page; first counts from run 50124317152: 351 build warnings, 1369 lint warnings) |
| 12 — app size, method count and NOVA screens left | — | — | not proven (measured, not a test: 34.1 → 32.9 MB, 144,929 → 141,753 method references; 19 NOVA screens left. `NOVA_CLEANOUT_MAP.md`) |

# 0.160.1 done checklist (BRIEF_FESTIVE_RUN, step 4: bug hunt and spring clean)

Each row: item | test | render | status. The faults (A1–A16) are described in `AUDIT.md`. Every test named failed on the
old code before its fix, except where the row says so. This step changes no page's design, so there is nothing to
render: the rows are "not proven" by a picture and proven by their tests.

| Item | Test | Render | Status |
| --- | --- | --- | --- |
| A1 — It goes on to the next episode you have | `A1LibraryDatabaseTest.aMissingEpisodeDoesNotSkipTheRestOfTheSeason` | — | not proven (a behaviour, no picture; its test failed before the fix and passes now) |
| A2 — The reset episode is up next again; a whole reset season starts afresh | `Preview41ProgressTest.aResetEpisodeIsUpNextAgain` | — | not proven (a behaviour, no picture; its test failed before the fix and passes now) |
| A3 — They go only with the very last file; when the library can't say, they stay | `A1LibraryDatabaseTest.theSeasonIsOnlyEmptyWhenNothingAtAllIsLeft`, `A1LibraryDatabaseTest.deletingAsksForEveryFile` | — | not proven (a behaviour, no picture; its test failed before the fix and passes now) |
| A4 — Each is counted | `A1LibraryDatabaseTest.changesAtTheSameMomentAreAllCounted` | — | not proven (a behaviour, no picture; its test failed before the fix and passes now) |
| A5 — Each reads its own | `A1LibraryDatabaseTest.airDatesReadTogetherDoNotMix` | — | not proven (a behaviour, no picture; its test failed before the fix and passes now) |
| A6 — Only the folder itself | `A1FolderNamesTest.removingAFolderRemovesOnlyThatFolder`, `A1FolderNamesTest.aSkippedFolderIsSkippedWhateverItsName` | — | not proven (a behaviour, no picture; its test failed before the fix and passes now) |
| A7 — It is ignored | `A1FolderNamesTest.anOddResumeFileIsIgnored` | — | not proven (a behaviour, no picture; its test failed before the fix and passes now) |
| A8 — 3 seconds, then no more questions to that server | `A2NetworkTest.aSilentWebServerDoesNotHoldThePlayerUp` | — | not proven (a behaviour, no picture; its test failed before the fix and passes now) |
| A9 — Nothing found where the library knows videos counts as "missing", never as "deleted"; the titles come back with the drive | `WebdavReconciliationSelectionTest.aSourceThatComesBackEmptyLosesNothing` | — | not proven (a behaviour, no picture; its test failed before the fix and passes now) |
| A10 — That folder is noted as failed; the scan carries on | `A4ShareDropsTest.anUnreadableFolderIsOnlyItsOwnFailure` | — | not proven (a behaviour, no picture; its test failed before the fix and passes now) |
| A11 — It is always closed | `A2NetworkTest.aShareDroppingMidReadLeavesNothingOpen` | — | not proven (a behaviour, no picture; its test failed before the fix and passes now) |
| A12 — It stops when it closes | `A3PlayerTest.aClosedPlayerStopsListeningToTheLibrary` | — | not proven (a behaviour, no picture; its test failed before the fix and passes now) |
| A13 — The save finishes; the page closes by itself on return | `A5FixMatchShowTest.leavingWhileAShowSavesDoesNotTrapThePage` | — | not proven (a behaviour, no picture; its test failed before the fix and passes now) |
| A14 — The good hits stay | `A6GarbageDataTest.aShowSearchKeepsItsGoodHits`, `A6GarbageDataTest.aFilmSearchKeepsItsGoodHits` | — | not proven (a behaviour, no picture; its test failed before the fix and passes now) |
| A15 — It is matched with what TMDB has | `A6GarbageDataTest.aBareShowIsStillAMatch`, `A6GarbageDataTest.aFilmWithoutArtworkIsStillAMatch` | — | not proven (a behaviour, no picture; its test failed before the fix and passes now) |
| A16 — Only that episode has gaps | `A6GarbageDataTest.aHalfFilledEpisodeDoesNotLoseTheSeason` | — | not proven (a behaviour, no picture; its test failed before the fix and passes now) |
| Broken file names (symbols, empty, half a pattern, as long as a drive allows) are read | `A6GarbageDataTest.brokenFileNamesAreRead` | — | not proven (guards what already worked: it passed on the old code too) |
| Saving a single title's match goes the same safe way as a show's: it finishes even if the page is left | — | — | not proven (no test of its own; the same code as A13, and Fix Match's existing tests pass) |
| Dead code out: NOVA's old skip button in both players, its version-upgrade steps, zip browser, old copy service, email-the-database action, colour themes | — | — | not proven (a removal; the build, every remaining test and lint pass) |
| Unused layouts, pictures, texts and sizes out | `tools/test_unused_resources.py` | — | not proven (a removal; lint's unused list is down from 547 to the few the libraries name) |
| Old build and signing scripts out; the signing gate asks for every tooling test that is left | — | — | not proven (used at this version's signing) |
| The reformat queue is empty: the last 104 files have one statement per line | `tools/test_code_layout.py` | — | not proven (layout only, checked token by token with `tools/check_format_only.py`) |
| Ratchets lowered: warnings and the giant files | `tools/test_ratchets.py` | — | not proven (numbers in `docs/0.159/RATCHETS.json`) |
| Playback start measured again on the new engine (P48) | — | — | not proven (both numbers need the Shield: about 2 s to the first picture from a network folder on the old engine, from the 19 Dec report; the new one is the `first_frame` line, Play to first picture in ms, of the next report made on 0.159.6 or later) |

# 0.160.2 done checklist (BRIEF_FESTIVE_RUN, "If usage remains after 0.160.1")

| Item | Test | Render | Status |
| --- | --- | --- | --- |
| R94 — Studio / Network: TMDB's logos in white, the TV or building icon where there is none | `R94StudioLogosTest.theListShowsLogosAndKeepsTheIconsWhereThereIsNone`, `R94StudioLogosTest.aLogoIsDrawnWhiteWithoutItsEmptyEdges`, `R94StudioLogosTest.aFilledBadgeOrAnEmptyPictureIsNoLogo`, `R94StudioLogosTest.theAddressesComeFromTheDetailsAlreadyKept` | `r94-studio-logos` | done (made-up logos; real ones need TMDB) |
| P47 — Subtitle files beside network videos found again, one listing per folder, none while a video plays | `P47SidecarFirstTest.aFolderIsListedOnceForAllItsEpisodes`, `P47SidecarFirstTest.nothingIsListedWhileAVideoPlays`, `P47SidecarFirstTest.aServerThatDoesNotAnswerIsNotAskedForEveryEpisode` | — | not proven (tested with a pretend server; needs a play from a real network folder) |
| Subtitles for the hard of hearing: Prefer · Avoid · Either | `SubtitleTrackSelectionPolicyTest.hardOfHearingPreferAvoidEitherPicksTheTrack`, `HearingSubtitlesTest.theKindYouWantIsFirstOnlineAndThisFilesOwnStaysOnTop` | `settings-pair-03-subtitles` | done |
| Hide spoilers: pictures blurred, descriptions hidden | `HideSpoilersTest.onlyAnEpisodeYouHaveNotStartedIsHidden`, `HideSpoilersTest.theEpisodesPageHidesItsStory`, `HideSpoilersTest.thePictureKeepsItsColoursButNoDetail` | `settings-pair-07-library`, `hide-spoilers-episode-page`, `hide-spoilers-before-and-after` | done |

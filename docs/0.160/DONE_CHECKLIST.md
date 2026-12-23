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

# 0.160.3 done checklist (BRIEF_FESTIVE_RUN, the tool-led health check)

Nothing on screen changes, so there is nothing to render.

| Item | Test | Render | Status |
| --- | --- | --- | --- |
| 1 — The app on an emulator: a walk through every page, memory on each, objects kept after a page closes | `tools/test_health_check.py` | — | not proven (runs 51020242291 and 51024842127, results in `HEALTH_CHECK_0160_3.md`: every page opened, nothing kept after the last fix; the Shield's own memory needs its next report) |
| 2 — Random buttons from the remote, fixed seeds | `tools/test_health_check.py` | — | not proven (6,000 presses, no crash; one freeze on Home, which the same presses did not give a second time) |
| 3 — Strict mode: reads on the main thread listed | `tools/test_health_check.py` | — | not proven (listed in `HEALTH_CHECK_0160_3.md`: 37 places down to 20, twelve more move in 0.160.5, eight stay with why) |
| 1 — A folder Android already knew is read as soon as it is added (found by the walk) | `HealthCheckFindingsTest.aFolderAndroidAlreadyKnewIsRead` | — | not proven (a behaviour, no picture; the old code never asked for the read) |
| 1 — What the engine's C code asks Java for by name is all there (the tidy-up had taken one piece; the walk caught it before any build was signed) | `EngineLinksTest.whatTheEngineAsksForAsItLoadsIsThere`, `EngineLinksTest.whatTheEngineAsksTheDeviceIsThere`, `EngineLinksTest.subtitlesAndFileCopiesAreAnswered` | — | not proven (a behaviour, no picture; the first fails without the piece and passes with it) |
| 3 — Pages take their settings from the app's one copy, not from the disk each time | `HealthCheckFindingsTest.aPageTakesItsSettingsFromTheApp` | — | not proven (a behaviour, no picture; its test failed before the fix and passes now) |
| 1 — R285 (#117): a finished matching or scan service is let go (the walk's leak finder named it) | `ServicesLetGoTest.aFinishedMatchingServiceIsLetGo`, `ServicesLetGoTest.aFinishedNetworkScanIsLetGo` (media library) | — | not proven (a behaviour, no picture; its test failed before the fix and passes now) |
| 3 — R286 (#118): Home's hero no longer asks the drive about its file; the now-playing picture, the foreign-parts subtitle, the unmatched count and the playing mark are read on a worker | `OffTheScreensThreadTest.aVideosSubtitleFactsAreFoundWithoutAskingItsDrive`, `OffTheScreensThreadTest.theForeignPartsFileIsReadOnAWorkerAndShownAfterwards`, `OffTheScreensThreadTest.aForeignPartsFileReadTooLateIsNotShownOverTheNextVideo`, `OffTheScreensThreadTest.theNowPlayingPictureFollowsTheWords` | — | not proven (a behaviour, no picture; the first failed before the fix and passes now) |
| 3 — Four settings files opened off the main thread; saving your own page or a connection's name no longer waits for the disk | — | — | not proven (moves of a read or write; no test of their own, the emulator's strict-mode list shows them gone) |
| 4 — A media server that answers at once is not missed; one that has gone says so | `HealthCheckFindingsTest.anAnswerBeforeTheWaitIsNotMissed`, `HealthCheckFindingsTest.aMediaServerThatHasGoneSaysSo` (media library) | — | not proven (a behaviour, no picture; its test failed before the fix and passes now) |
| 4 — Nothing left open: a broken copy, a document's name, the subtitle test file | `HealthCheckFindingsTest.aCopyThatBreaksHalfWayLeavesNothingOpen`, `HealthCheckFindingsTest.askingADocumentsNameClosesTheAnswer`, `HealthCheckFindingsTest.aDriveThatRefusesTheTestFileLeavesNothingOpen` | — | not proven (a behaviour, no picture; its test failed before the fix and passes now) |
| 4 — Missing answers don't stop a listing or a page | `HealthCheckFindingsTest.anSftpEntryWithoutDetailsIsStillListed`, `HealthCheckFindingsTest.aWindowsShareUserNeedsNoDomain`, `HealthCheckFindingsTest.aLanguageCodeNobodyKnowsIsShownAsItIs`, `HealthCheckFindingsTest.aCollectionSeenForTheFirstTimeIsAdded`, `HealthCheckFindingsTest.aPictureNeverDownloadedDoesNotStopAnNfoExport`, `HealthCheckFindingsTest.indexingAFileWhenTheStoreDoesNotAnswer`, `HealthCheckFindingsTest.aTraktAccountWithNoHistoryIsRead`, `HealthCheckFindingsTest.aSettingWithoutANameDoesNotStopTheSearch`, `HealthCheckFindingsTest.aRowWithoutCardsYetIsLeftAlone` | — | not proven (a behaviour, no picture; its test failed before the fix and passes now) |
| 4 — Deleting a video that went while the question was open; skipping switched as playback stops | — | — | not proven (one-line guards; no test of their own) |
| 4 — The scanners run in conformance, their counts stored | `tools/test_health_scan.py` | — | not proven (a behaviour, no picture; counts in `SCANNERS.json`) |
| 5 — A show's pages, a folder and a title's copies are looked up, not searched for | `LibrarySpeedTest.aShowsPagesReadOnlyItsEpisodes`, `LibrarySpeedTest.aFolderIsFoundByItsAddress`, `LibrarySpeedTest.aTitlesCopiesAreFoundByItsNumber` | — | not proven (a behaviour, no picture; its test failed before the fix and passes now; one show 7.5 → 0.17 ms, a folder 4.0 → 0.11 ms, copies 8.3 → 0.11 ms, the rest in `HEALTH_CHECK_0160_3.md`) |
| 6 — The picture cache is a share of the app's memory; heroes left behind leave it | `ArtworkMemoryTest.theCapIsAShareOfTheAppsMemory`, `ArtworkMemoryTest.homeKeepsFiveHeroesHoweverManyWereSeen` | — | not proven (the test passes; that Home's 396 MB peak drops shows only on the Shield, in the next report) |
| 7 — Libraries checked for known security faults | `tools/test_health_scan.py` | — | not proven (a behaviour, no picture; the only four are in Jetty, already mended in our own copy) |
| 7 — Code, layouts and pictures nothing reaches removed | `tools/test_unused_resources.py` | — | not proven (a removal; the build, every remaining test and lint pass) |

# 0.160.4 done checklist (BRIEF_FESTIVE_RUN, diagnostics that see more)

Nothing on screen changes, so there is nothing to render.

| Item | Test | Render | Status |
| --- | --- | --- | --- |
| 1 — Why the app was closed: each close with its time, page and memory, deaths the app never saw included | `Report0160_4Test.everyCloseIsListedWithItsPageAndMemory` | — | not proven (report text, no picture; new, tested with made-up data) |
| 2 — Since last time: what got better, worse or is new | `Report0160_4Test.theNextReportOpensWithWhatChanged` | — | not proven (report text, no picture; new, tested with made-up data) |
| 3 — Playback per film, one line per play | `Report0160_4Test.aSmoothPlayIsOneLineWithNothingToMend`, `Report0160_4Test.aPlayThatStrugglesSaysWhy` | — | not proven (report text, no picture; new, tested with made-up data) |
| 4 — Network per connection: speed, answers, reconnects, errors; never its address | `Report0160_4Test.eachConnectionHasItsOwnSpeedAndErrors`, `Report0160_4Test.theStreamCarriesItsPlace`, `Report0160_4Test.aPlaceKeepsItsNumberAndNeverShowsItsAddress` | — | not proven (report text, no picture; new, tested with made-up data) |
| 5 — USB drives: speed and read errors, only listened to | `Report0160_4Test.aFailingDriveIsAFinding`, `Report0160_4Test.readsFromADriveAreAddedUpAndOnlyListenedTo`, `Report0160_4Test.aFileThatIsNotThereIsNoFault` | — | not proven (report text, no picture; new, tested with made-up data) |
| 6 — The report's limits checked on the emulator | `tools/test_health_limits.py` | — | not proven (a check in the health run, no picture; first figures 22 Dec, run 51053369640: memory within its limit, the emulator's own slowness allowed for up to a figure each, with the reason, in `limits.json`; anything beyond fails the run) |
| R293 (#126): on a fresh install, the first folder added in Files starts the scanning; folders put back by a restore are scanned from the next start | `R293FreshInstallTest.theFirstFolderAddedInFilesStartsTheScanning`, `R293FreshInstallTest.foldersPutBackByARestoreAreScannedFromTheNextStart`, `R293FreshInstallTest.aRestoredConnectionSignedInAgainIsScannedStraightAway`, `R293FreshInstallTest.nothingAddedMeansNothingIsScanned` | — | not proven (a behaviour, no picture; three of its four tests failed before the fix, all pass now) |

# 0.160.5 done checklist (BRIEF_FESTIVE_RUN, guard rails)

| Item | Test | Render | Status |
| --- | --- | --- | --- |
| 1 — Every page's main states compared with an approved picture; a change nobody meant fails the build | `tools/test_page_pictures.py` | `src/test/pictures/pictures.json` | done (122 pictures of seven pages; each one looked at before it was kept) |
| 2 — Start-up profiles made on the emulator and shipped; cold starts before and after | `tools/test_health_startup.py` | — | not proven (made, shipped and used by Android, but no gain measured: median of ten cold starts 832 ms before, 830 ms after, on an emulator with an empty library (run 51053369640); under the 4000 ms limit. The Shield's last report said 3944 ms, so its next one is the real test) |
| 3 — The reformat queue | `tools/test_code_layout.py` | — | not proven (nothing to do: it has been empty since 0.160.1) |
| 4 — How much of the code the tests run, measured in every build; the figure may only go up | `tools/test_coverage_figures.py` | `docs/0.160/COVERAGE.json` | not proven (a measurement, no picture: 57.0 % of all code, player control 38.1 %, network shares 53.5 %, database 52.5 %, Continue Watching 83.6 %; conformance fails if one falls) |
| 4 — None of the app's own tests can reach the internet (one library test asks TMDb on purpose) | `NoOutsideWorldTest` | — | not proven (a guard, no picture) |
| 4 — Network shares of every kind keep the same promises: this device, FTP (old and new servers), SFTP by both libraries, WebDAV | `ShareContract` (file library) | — | not proven (a behaviour, no picture; the FTP ones failed before R288 and R289 were mended) |
| 4 — A whole scan, from a share to the library: every film once; nothing lost when the share is off, half read or empty | `ScanOfAShareTest.everyFilmOnTheShareIsInTheLibraryOnce`, `ScanOfAShareTest.aFolderThatCannotBeReadKeepsItsFilms`, `ScanOfAShareTest.aShareThatComesBackEmptyLosesNothing`, `ScanOfAShareTest.aShareThatIsOffLosesNothing` | — | not proven (guards what already worked) |
| 4 — The Up Next countdown and the Skip intro button, key by key | `UpNextCountdownTest` | — | not proven (guards what already worked) |
| 4 — Where a film resumes, and what another player hands back | `PlaybackResumePolicyTest`, `ExternalResumeIntentTest` | — | not proven (guards what already worked) |
| R280 (#112) — Fix match: both buttons on one line in the colour of their words | `R104R112FixMatchTest` | `r104-fix-match-movie` | done |
| R281 (#113) — A focused tab's icon stays black under another window | `P15DetailsTabsTest` | — | not proven (its test failed before the fix and passes now) |
| R282 (#114) — Fix match: posters cut to their rounded edge | `R104R112FixMatchTest` | `r104-fix-match-movie` | done |
| R283 (#115) — New connection: "Remember password" shown whole | `Review01572FilesTest` | — | not proven (its test failed before the fix and passes now) |
| R284 (#116) — One warning before anything but a file is lost for good | `LossWarningTest`, `ViewingHistoryTest` | `clear-history`, `clear-history-confirm`, `clear-diagnostics` | done |
| R288 (#120) — FTP: a folder that has gone says so | `ShareContract` (file library) | — | not proven (a behaviour, no picture; its test failed before the fix and passes now) |
| R289 (#122) — FTP: folders found on every kind of server | `ShareContract`, `OldFtpShareTest` (file library) | — | not proven (a behaviour, no picture; its test failed before the fix and passes now) |
| R290 (#123) — A film's length the same everywhere | `R290OneLengthTest.aFilmsLengthIsTheSameOnItsPageAndInThePlayer`, `R290OneLengthTest.noPageWorksLengthsOutForItself` | — | not proven (words, checked by its test, which failed before the fix) |
| R291 (#124) — A subtitle file that can't be read keeps nothing else away | `SubtitlesBesideTheFilmTest.onesThatCannotBeCopiedDoNotKeepTheOthersAway` | — | not proven (a behaviour, no picture; its test failed before the fix and passes now) |
| R292 (#125) — The last small reads off the screen's own thread: settings, backdrop, backups, chapters, web clients | `OffTheScreensThreadTest.thePlayerTakesItsSettingsFromTheApp`, `OffTheScreensThreadTest.openingThePlayerDoesNotLookForItsChapters`, `IntroDbFirstRequestTest` (media library) | — | not proven (a behaviour, no picture; its tests failed before the fix and pass now) |
| R294 (#127) — Newer connection methods keep their plain names, and count as network | `R294NewerMethodsTest.theNewerMethodsKeepTheirPlainNames`, `R294NewerMethodsTest.networkOptionsShowsTheMethodsInUse`, `R294NewerMethodsTest.theirVideosAreNotCountedAsOnThisDevice` | — | not proven (words and a count, checked by its tests, which failed before the fix and pass now) |
| R295 (#128) — A Home row's years and minimum rating are in the backup | `HomeIntentCodecTest.aRowsYearsAndMinimumRatingAreInTheBackup` | — | not proven (a behaviour, no picture; its test failed before the fix and passes now) |
| 4 — Every file a build names is kept in the repository (the first conformance run of 0.160.5 stopped on one that was not) | `tools/test_build_files_are_kept.py` | — | not proven (a guard, no picture; it failed before the file was added and passes now) |
| R296 (#129) — Every setting is in the backup, or on a short list with its reason | `SettingsInBackupsTest.everyRowIsInABackupOrOnTheListOfThoseThatArent`, `SettingsInBackupsTest.everyChoiceOfTheOnesThatWereMissingComesBack`, `SettingsInBackupsTest.whatIsChosenInThePlayerComesBackToo` | — | not proven (a behaviour, no picture; its tests failed before the fix and pass now) |

# 0.160.6 done checklist (BRIEF_FESTIVE_RUN, diagnostics round two)

Nothing here is on a screen, so no item has a picture and none can be marked "done"; each has its tests.

| Item | Test | Render | Status |
| --- | --- | --- | --- |
| 1 — Online services: answer time, failures and refusals for being too busy, for TMDB, Trakt, OMDb, IntroDB and JustWatch | `ServiceAnswersTest.everyAnswerSaysWhoseItWasAndNothingElse`, `ServiceAnswersTest.aRefusalAFailureAndNoInternetAreCountedApart`, `Report0160_6Test.everyServiceHasItsLineEvenWhenItWasNotAsked`, `Report0160_6Test.noInternetIsNotTheServicesFault` | — | not proven (a report section, no picture; its tests pass) |
| 2 — Remote to screen: from the press to the screen changing, per page, against a limit | `RemoteDelayTest.aPressIsTimedUntilTheScreenChanges`, `RemoteDelayTest.okIsTimedFromItsReleaseAndAHeldKeyOnce`, `RemoteDelayTest.aPressThatChangesNothingIsNotCounted`, `Report0160_6Test.thePageThatLagsBehindTheRemoteIsOverItsLimit` | — | not proven (a report line, no picture; its tests pass. Real figures need the Shield) |
| 3 — Temperature and slowing down while playing and scanning; "not available" where Android keeps it | `Report0160_6Test.whatAndroidKeepsToItselfIsNotAvailable`, `Report0160_6Test.aWarmEveningSaysHowWarmAndWhetherItSlowed`, `Report0160_6Test.theShieldsOwnSensorsAreReadWhereTheyCanBe` | — | not proven (its tests pass; only the Shield shows which of the four figures its Android gives) |
| 4 — A report that saves itself after a crash, a freeze or a playback failure; one an hour; old ones trimmed | `SelfReportTest.onlyACrashAFreezeOrAPlaybackFailureAsksForOne`, `SelfReportTest.itWaitsForAQuietMomentAndIsNeverMoreThanOneAnHour`, `SelfReportTest.itSavesItselfAndLeavesTheOwnersNextReportWhole`, `SelfReportTest.noMoreThanTwentyAreKept`, `SelfReportTest.aClockSetBackDoesNotHoldItUp` | — | not proven (its tests pass, with a made-up Downloads list; the first real one appears in the Shield's Diagnostics folder) |
| 5 — The report opens with the three things most worth fixing, each with its evidence | `Report0160_6Test.theReportOpensWithTheThreeThingsMostWorthFixing`, `Report0160_6Test.whateverIsFurthestOverItsLimitComesFirstWhenNothingBroke`, `Report0160_6Test.aQuietReportSaysNothingStandsOut` | — | not proven (a report section, no picture; its tests pass) |
| R326 (#159) — a page that a press closed is let go at once | `RemoteDelayTest.aPageClosedByThePressIsNotKept` | none: nothing on a screen changes | not proven (a report section, no picture; its tests pass) |

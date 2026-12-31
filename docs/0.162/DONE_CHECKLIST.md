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
| #312 the player judged at the screen's own rate | `Report0162Test.picturesAreJudgedByTheScreensOwnRate`, `Report0162Test.theTvsModeChangeIsItsOwnLine` | — | not proven (no picture; the next report shows it) |
| #336 why artwork failed; closing records grouped | `Report0162Test.aFailedPictureSaysWhy`, `Report0162Test.closesOfTheSameMinuteAreOneLine` | — | not proven (no picture; the next report says why a picture failed) |
| #337 focus after an action on Files; the report names each slip | `PreviewDialogStackTest.theRowThatTookItsPlaceHasTheRemote`, `Report0162Test.eachSlipIsNamed` | — | not proven (no picture; tested, and the next report names any slip left) |
| #338 the six diagnostics improvements | `Report0162Test` | — | not proven (no picture; each improvement tested on a made-up report) |

## 2. Everywhere

| Item | Test | Render | Status |
| --- | --- | --- | --- |
| #321 the open tab's grey box, no underline | `TabGreyBoxTest.filesOpenTabWearsTheGreyBox`, `TabGreyBoxTest.settingsOpenTabWearsTheGreyBox` | `tab-grey-box-files`, `tab-grey-box-settings` | done |
| #320 rows that run on; one gap; card caption; plain YouTube stills | `WholeRowsTest.downAndUpEveryRowIsWhole`, `WholeRowsTest.whatFitsNeitherScrollsNorFades` | `dt3-show-episodes` | done |
| #322 focused row ink | `FocusedRowInkTest.settingsRowUnderItsHeading` | `focused-row-settings` | done |
| #325 headings about 19 px above their first row | `FocusedRowInkTest.settingsRowUnderItsHeading` | `focused-row-settings` | done |
| #330 the shared notice | `CopyMenuTest.aNoticeIsAsWideAsItsWordsAndButtons`, `CopyMenuTest.aFolderGoesByItsMatchedTitle` | `notice-as-wide-as-its-words` | done |
| #331 menus whole and as wide as their content; More on every Files row | `R73R113MenuBesideCardTest.aMenuFromAWideRowShowsWhole`, `R155R157RowButtonsTest.folderButtonsOfferOnlyWhatApplies` | `transfers-03-tab` | done |
| #315 choosing between copies | `J2PlayWhichCopyTest.theListAsDrawn`, `PreviewVersionsDialogTest.choosingAnotherCopyShowsIt` | `j2-play-which-copy` | done |

## 3. Page by page

| Item | Test | Render | Status |
| --- | --- | --- | --- |
| #289 Player: Download subtitles in the panel's place | `PlaybackSubtitlePanelTest.downloadSubtitlesTakesThePanelsPlace` | `playback-download-subtitles` | done |
| #290 Player: the shadow fades | `PlaybackSubtitlePanelTest.theShadowFadesOutWithNoEdge` | `player-panel-shadow` | done |
| #291 Player: titles and equal padding on a panel's lists | `PlaybackSubtitlePanelTest.aListHasItsRowsNameAndEqualRoom`, `PlaybackSubtitlePanelTest.aListStartsAtItsSectionOverThePanel`, `PlaybackSubtitlePanelTest.theAudioListStartsAtItsSectionToo` | `r215-list-below-its-row`, `playback-subtitle-track-list` | done |
| #292 Player: Chapters and Episodes tabs always there | `NextHudTest.theControlsGoOnLookingWhilePaused`, `PlaybackOwnership157Test.aPreviousVisitToTheSameUriCannotPublishSegmentsIntoANewerSession` | — | not proven (no picture; what made the tabs miss a showing is fixed and tested, the Shield has the last word) |
| #293 Player: chapter pictures for named parts | `PlayerPartsStripTest.aPartIsNeverLeftBlank`, `PartPicturesP124Test.theFirstFrameIsShownWhileALivelierOneIsLookedFor` | — | not proven (no picture; tested with made-up frames, real ones come from the engine) |
| #294 Player: the logo on Preparing playback | `R218PreparingLogoTest.theNameNeverStandsInForALogoStillOnItsWay` | — | not proven (no picture; tested with a slow made-up server) |
| #295 Player: Episodes strip | `PlayerPartsStripTest.everyEpisodeCardReadsTheSameWay`, `PlayerPartsStripTest.episodesOpenWithThePlayingCardWholeAtTheMargin`, `PlayerPartsStripTest.anEpisodeWithNoStillShowsTheShowsPicture` | `r184-strip-cards-no-bar` | done |
| #296 Player: settings the device can't do are hidden | `PlaybackSubtitlePanelTest.unavailableRowsAreNotShown` | — | not proven (no picture; an absent row is hard to photograph) |
| #297 Player: the panel clear of the clock and the cog | `PlaybackSubtitlePanelTest.sidePanelIsOneThirdWideTopRightAndFittedToItsRows`, `PlaybackSubtitlePanelTest.onlySubtitlesScrollsToKeepClearOfTheCog` | `playback-subtitles-tab` | done |
| #298 Player: the panel behind stays solid | `PlaybackSubtitlePanelTest.thePanelBehindAListNeverTurnsSeeThrough` | `r215-list-below-its-row` | done |
| #301 Player: Subtitles on finds the best match | `PlaybackSubtitlePanelTest.turningSubtitlesOnFindsSomeWhenThereAreNone`, `R213OnlineSubtitlesListTest.theSwitchTakesTheBestMatch` | — | not proven (no picture; tested with made-up results, not with the real service) |
| #302 Player: a downloaded subtitle keeps its flag and SDH | `SubtitleFlagAndSdhTest.theFilesNameSaysItsLanguage`, `SubtitleFlagAndSdhTest.oneWithSoundsAndSpeakersSaysSdh` | — | not proven (no picture; tested by the words and flag chosen) |
| #303 Player: the Skip button | `NextHudTest.theSkipButtonStandsOnTheControlsLineWhetherTheyShowOrNot`, `SkipButtonDrainTest.theTimeLeftIsAThinLineAlongItsFoot` | `player-skip-with-controls` | done |
| #306 Player: no crackle on Audio boost | — | — | not proven (sound, not a picture; tested in the engine itself, `test_audio_boost.py`: no sample jumps further than the ramp allows; the old library jumped the gain by 2 between two samples) |
| #307 Player: Watch without …? padding | `PeopleOnPagesTest.aGroupsFilmStartedAloneAsksFirst` | `people-14-watch-without` | done |
| #308 Search: the owner's icon | `PeopleOnPagesTest.searchFindsEverythingAndSaysWhoseItIs` | `people-12-search` | done |
| #309 Search: whole rows only | `SearchWholeRowsTest.everyRowThatShowsIsWholeAllTheWayDownAndUp` | `search-whole-rows` | done |
| #310 Search: the streaming list moves up | `SearchWholeRowsTest.withOneMatchTheStreamingListMovesUpAndTakesTheRest` | `search-one-match` | done |
| #311 Search: button wording, genre, stray arrow | `SearchWholeRowsTest.aGenreIsntSaidAgainAndTheButtonNamesTheService` | `search-whole-rows` | done |
| #304 Details: Restart for an episode and a film | `ShowPageTest.moreStartsTheEpisodeAgain`, `ShowPageTest.aSeasonOffersItTooAndNothingBegunOffersNothing` | `details-more-restart-episode` | done |
| #305 Fix match without NOVA's progress box | `R104R112FixMatchTest.theChosenRowShowsTheWorkInItsPlace`, `NoOldScreensTest.noProgressBoxOpensAnywhere`, `ServiceButtonAtOnceTest.whatWasFoundBeforeIsThereAtOnce` | `fix-match-refreshing` | done |
| #317 Details: the Details tab never moves | `Details139AcceptanceTest.fullHdPhysicalViewportFitsSixRegions` | `show-technical-facts` | done |
| #318 Details: a show's facts | `ShowFactsTest.aShowSaysWhatItsEpisodesFilesAre`, `EpisodeFilesTest.theStatusSaysItsSeasonsOnce`, `LookingIntoFilesTest.aFileWithoutItsLanguagesIsLookedIntoAgainWhenAPageWantsThem` | `show-technical-facts` | done |
| #319 Details: a row already on screen never scrolls the page | `ShowFactsTest.downToASeasonAlreadyOnScreenLeavesThePageWhereItIs` | `episodes-second-season` | done |
| #299 Home: the hero while Right is held | `HeldHeroTest.aPageLeftPartWayDownComesBackToItsTop`, `HeldHeroTest.theHeroKeepsItsSizeAndPlaceWhileRightIsHeld`, `HeldHeroTest.aHeldKeyGoesThroughThemAtAnEvenPace` | `hero-held-right` | done |
| #323 Files: Include adds in one press | `IncludeInOnePressTest.includeAddsTheFolder` | — | not proven (no picture; the press and its result are tested) |
| #324 Files: one scan status | `ScanStatusAgreesTest.theyAgreeFromTheStartOfAScanToItsEnd`, `ScanStatusAgreesTest.onlyAFailureStaysAndNamesItsPlace`, `ScanStatusAgreesTest.anEndThatWasNeverHeardLeavesNoRingTurning` | `files-looking-for-videos` | done |
| #326 Files: Test connection counts through subfolders | `ConnectionTestAnswerTest.theFormCountsBelowAndSaysWhenTheConnectionIsOff`, `ConnectionTestWordsTest.successCountsFoldersAndTheVideosBelowThem` | `connection-test-off` | done |
| #327 Files: one pill column; Finished in order | `TransfersTabTest.thePillStaysInItsColumn`, `TransfersTabTest.finishedCopiesAreListedByTheTimeTheyFinished` | `transfers-03-tab` | done |
| #328 Files: a port nothing answers on | `ConnectionTestWordsTest.aPortSaysOnlyWhatIsWrongWithIt` | `connection-test-off` | done |
| #332 Files: the folder picker | `FolderChooserTest.onlyFoldersForVideosWithTheirOwnIconsAndAWholeHeading`, `FolderChooserTest.aPressOpensAFolderAndUseThisFolderTakesTheOneYouAreIn`, `FolderChooserTest.backLeavesAFolderAndThenThePicker`, `FolderChooserTest.aLongPathLosesItsBeginning` | `folder-picker-for-copies` | done |
| #212 Files: a connection's folders as rows of their own | `ConnectionFoldersTest.eachFolderIsARowWithItsVideosAndItsButtons`, `ConnectionFoldersTest.removeTakesItsRowAtOnceAndUndoPutsItBack`, `ConnectionFoldersTest.aFolderIsAddedFromTheOnesBesideItAndJoinsWithSave`, `ConnectionFoldersTest.changeMovesOneFolderAndLeavesTheOther`, `ConnectionFoldersTest.testAnswersForEachFolder`, `ConnectionFoldersTest.turnOffIsForAllOfItsFolders` | `connection-folders`, `connection-choose-a-folder`, `connection-folders-tested` | done |

## 4. Small features

| Item | Test | Render | Status |
| --- | --- | --- | --- |
| #316 suggested tags in the Tags list | `PeopleOnPagesTest.theTagsListSuggestsAndStaysOpenForAsManyAsYouLike`, `SuggestionsTest.oneTitlesStrongestFew`, `SuggestionsTest.theOthersOfATagMadeForOneAreStillSuggested` | `tags-list-suggested`, `tags-list-new-tag-made` | done |
| #329 Copy to this device from posters and Details | `TitleCopyTest.aFilmOnAConnectionAloneIsCopiedAsFromFiles`, `TitleCopyTest.notWithACopyHereOrForAFileThatIsHere`, `TitleCopyTest.aHeldShowIsAllOfItsEpisodesThatArentHere`, `TitleCopyTest.detailsMoreHasTheSeasonAndTheWholeShow`, `TitleCopyTest.guestCopiesNothing` | `details-more-copy-show` | done |

## 5. The audit's loose ends

| Item | Test | Render | Status |
| --- | --- | --- | --- |
| Network options shows the newer SFTP and SMB methods as they are | `SettingsWorkspaceTest.aLookInSettingsLeavesTheNewerConnectionMethodsOn` | — | not proven (no picture; the file library now reads both as on until they are switched off, as the page shows them; the connection itself needs a real server) |
| The subtitle sample shows the chosen font | `SettingsWorkspaceTest.theSubtitleSampleIsInTheChosenFont` | `subtitle-sample-chosen-font` | done |
| A test for R371 (Settings and Search in Fix match) | `FixMatchTopBarTest.settingsAndSearchOpenOverIt`, `FixMatchTopBarTest.homeClosesItAndFilesIsWhereItIs` | — | not proven (no picture; both pass: it was right already) |
| A test for Search after a title is marked or removed | `SearchFollowsTheLibraryTest.aTitleMarkedOnItsOwnPageIsMarkedInSearch`, `SearchFollowsTheLibraryTest.aTitleRemovedGoesFromSearchAndUndoBringsItBack` | `search-after-marking-watched`, `search-after-removing` | done |
| A real 0.159.3 backup restored on the new code | `RealOldBackupTest`, `RestoredChoicesTest` | `src/test/resources/backup-0.159.3/README.md` | done (the backup was written by 0.159.3's own code; found on the way and fixed: R438, hidden titles and copies picked by hand never came back) |
| R350 (the real TMDB), R396 (a real Windows share) | — | — | not proven (can't test here: neither can be reached from where the tests run) |

## 6. Speed (audit check 4) and the end

| Item | Test | Render | Status |
| --- | --- | --- | --- |
| Audit check 4 (speed) | `FilesDrawnOnceTest.filesWaitsForItsFiguresBeforeItDrawsAnything`, `FilesDrawnOnceTest.theUnmatchedAreLookedForOnceForEachReading`, `FilesDrawnOnceTest.aFilmOnThisDeviceIsNotTurnedIntoALinkForAConnection`, `LibraryMarkTest.aNewReadingBringsItsOwnSumAndAChangeOnTheSameOneIsStillSeen`, `CardsUsedAgainTest.moviesOpensWithTheCardsItHad`, `CardsUsedAgainTest.homesRowsOpenWithTheCardsTheyHad` | — | not proven (causes read and fixed; on the emulator the first opening of Files is still over 400 ms, 534 to 1,271 ms, on machines too uneven to judge by; the Shield decides, #341. Search stopping with 10,000 films was the check's own doing, #340: none of fourteen walks since) |
| The line under the toolbars drawn once, not a rectangle for each pixel (found looking into #340) | `PageDrawingTest.aLibraryPage`, `PageDrawingTest.theLineIsNeverScaled` | — | not proven (no picture of its own; its pixels compared with the old line: the same. 856 rectangles on Movies before, none after) |
| R441 (#342): the report's clean-up of long texts, and of an address straight after a path | `DiagnosticRedactorTest.aLongLineOfPathsIsReadOnce`, `DiagnosticRedactorTest.anAddressStraightAfterAPathGoesToo` | — | not proven (no picture; both tests failed before the fix) |
| "Next refinement build" bullets checked against 0.161.2 | — | — | not proven (nothing to build: the Transfers questions #272 and #273, #274 to #276 and #278 to #281 were all built and tested in 0.161.2, see `docs/0.161/DONE_CHECKLIST.md`) |
| NOVA checked, the commit recorded | — | — | not proven (nothing to test: 6.6.17 and later changes listed in `docs/0.159/NOVA_CHECKS.md`, up to `48b25ec`; none taken, for the owner to choose) |
| Conformance, signing, notes, What's New, main, README, walkthrough | — | — | not proven (nothing to test; done 31 Dec: conformance 52900019021, signing 52910335850) |

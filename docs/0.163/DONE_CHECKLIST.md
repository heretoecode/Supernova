# 0.163.1 done checklist (BRIEF_0163_1)

On waking: `git pull`, look at the open issues (milestone 0.163, label `health-run`), then carry on from the first line
that isn't done.

"done" names a test that failed before the fix (or didn't exist before the feature) and passes now, and a picture.
"fixed (no picture)" is the same proof for something that can't be seen on a screen. The third proof, the health check
that found it run again on a test copy, is under "Health checks" below.

## Fixes

| Item | Test | Render | Status |
| --- | --- | --- | --- |
| #372 a film named "Title [year]" lost its year | in the library itself: `NamesAsPeopleWriteThemTest.aYearInSquareBrackets` | — | fixed (no picture) |
| #373 a film's folder wasn't used when its title has a full stop, comma, dash, apostrophe, &, # or % | in the library itself: `NamesAsPeopleWriteThemTest.aFolderWhoseTitleHasMoreThanLettersInIt` | — | fixed (no picture) |
| #374 "01 - Name" in its season's folder was taken for a film | in the library itself: `NamesAsPeopleWriteThemTest.anEpisodeWithOnlyItsNumberInItsSeasonsFolder` | — | fixed (no picture) |
| #375 films with a one-letter title lost their year | in the library itself: `NamesAsPeopleWriteThemTest.aTitleOfOneLetterKeepsItsYear` | — | fixed (no picture) |
| #376 a title in capitals was cut off at WEB, REAL, HD or MULTI | in the library itself: `NamesAsPeopleWriteThemTest.aTitleInCapitalsKeepsItsWords` | — | fixed (no picture) |
| #377 Android called the screensaver and the search "Nova Video Player" | `tools/test_agreed_fixes_resources.py` (every language) | — | fixed (no picture) |
| #378 Settings descriptions too dim, focused or not | `FocusedRowInkTest.theSecondLineIsInkToo` | `focused-row-settings` | done |
| #379 one class, 21 methods and 62 texts and sizes that nothing used | the whole build and its tests; health check 75 | — | fixed (no picture) |
| #380 two OpenSSL fixes | engine build 53107465262; health check 40 | — | fixed (no picture) |
| #381 two log lines that lost their details, two dead pieces | health check 76 | — | fixed (no picture) |
| #382 the tab row on Files and Settings stood 12 px higher than the rule (owner: 116 px) | `R27SharedTabRowTest`; health check 54 | `r127-files-tabs`, `r127-settings-tabs` | done |
| #383 Search said nothing matches "the" | `Review0158cSearchTest.theAloneIsNotYetASearch` | `search-the-alone` | done |
| #384 one new video could wait for its details | in the library itself: `NewVideoIsNoticedTest.oneNoticeIsEnough` | — | fixed (no picture) |
| #385 a hero without its picture was an empty box | `R456HeroWithoutItsPictureTest.thePosterComesInTheBackdropsPlace`, `R456HeroWithoutItsPictureTest.aBackdropThatIsThereStays` | `r456-hero-with-its-poster` | done |
| #386 rewind and fast forward from a phone did nothing | `R457FromAPhoneTest.rewindAndFastForwardAreTheRemotesSteps`, `R457FromAPhoneTest.neverPastEitherEnd`, `R457FromAPhoneTest.thePhoneIsOfferedThemAndToldWhereTheFilmIs` | — | fixed (no picture) |
| #387 a line cut short in Customise Home, blue words in the player | `R74R84CustomiseHomeTest.noRowsSecondLineIsCut`, `PlayerPartsStripTest.downOpensChaptersThenCardsAndOkJumpsToThePart` | — | fixed (no picture) |
| #389 a film's codec was the one its name suggests; a big unmatched file had the wrong size | `VideoCursorMapperTest.aFilm`, `VideoCursorMapperTest.anEpisode`, `VideoCursorMapperTest.aFileNotMatchedYet`, `VideoCursorMapperTest.whatIsNotKnownStaysUnknown` | — | fixed (no picture) |
| #390 the app ended when a copy stopped the moment it began | `TransferServiceTest.aCopyThatStopsAsItBeginsDoesNotEndTheApp`, `TransferServiceTest.onlyTheStartsItHasSeenAreStopped` | — | fixed (no picture) |
| #391 a phone's upright video lay on its side | in the engine itself: `test/test_video_rotation.py`; health check 15 | — | fixed (no picture) |
| #392 a connection whose password isn't kept couldn't be opened | `R463FolderAsksForLoginTest.itAsksAndLeadsToTheLogin`, `R463FolderAsksForLoginTest.aRefusalCountsOnlyAtTheTop` | `r463-log-in-again`, `r463-the-login` | done |
| #393 NOVA's box with Exit after a No to Android's question | `R464NotAllowedToSeeVideosTest.aNoIsOneBoxThatNeverLeavesTheApp`, `R464NotAllowedToSeeVideosTest.filesSaysSoOnThisDevice`, `R464NotAllowedToSeeVideosTest.onlyAFilmOnThisDeviceNeedsIt` | `r464-the-box`, `r464-this-device` | done |
| #394 a film over SMB gave up after a short outage | in the library itself: `LostLineIsHungUpTest.nobodyWaitsForAGoodbye`, `LostLineIsHungUpTest.aServerThatHangsUpIsHungUpOnToo`; health check 22 | — | fixed (no picture) |
| #395 a title looked up while TMDB stumbled was put down as not found | in the library itself: `NoAnswerIsNotNotFoundTest`, `AutoScrapeServicePersistenceTest`; health check 26 | — | fixed (no picture) |
| #396 29 languages offered, nearly everything in English (owner: take the setting and the translations out) | `R467EnglishOnlyTest` | — | fixed (no picture) |
| #397 Theora films never played | in the engine itself: `test/test_video_formats.py`; health check 15 | — | fixed (no picture) |
| #398 a damaged library stood empty until the next start | `R469LibraryMadeAnewTest.itIsReadAgainAtOnceAndTheViewerIsTold`, `R469LibraryMadeAnewTest.withNoPageInFrontTheNextOneTells`; health check 37 | `r469-library-read-again` | done |
| #399 Files, Transfers and About forgot where the remote stood | `WhereWasITest.filesReopensOnYourLibrary`, `TransfersTabTest.itComesBackOnTheRowItWasLeftOn`, `SettingsWorkspaceTest.aboutComesBackOnTheRowItWasLeftOn` | — | fixed (no picture) |
| #400 a second Right or Left jumped a twentieth of the film | `R471SeekBarStepsTest.rightAndLeftOnTheBarAreThePlayersToStep`, `R471SeekBarStepsTest.heldItIsStillThePlayers`, `R471SeekBarStepsTest.whereThePlayerCannotGoTheBarDoesNotGoAlone`; health check 19 | — | fixed (no picture) |
| #401 a server's name in the diagnostics report, and addresses in the log | `R472ServerNameAloneTest.aScanThatCannotFindItsServerDoesNotNameIt`, `R472ServerNameAloneTest.norWhenTheFailureIsInsideAnotherOne`, `R472ServerNameAloneTest.theLogDoesNotListAddressesEither`; health check 35 | — | fixed (no picture) |
| #402 rows packed and headings cut with Android's larger letters | `R74R84CustomiseHomeTest.withLargerLettersNoRowIsCutEither`; health check 46 | `r473-customise-home-letters-130` | done |
| #403 the player's clock over a bright picture | `R474ClockShadeTest.theClockReadsOverAWhitePicture`, `R474ClockShadeTest.itComesAndGoesWithTheClock`; health check 53 | `r474-player-clock` | done |
| #388 tests that let faults through: the 10 classes to do first | `LibraryPageModelTest`, `LibraryHealthDecisionsTest`, `PreviewVariantsDecisionsTest`, `VideoMetadataTest`, `VideoCursorMapperTest`, `PreviewMatchSearchTest.aMatchSaysWhatItIs`, `SearchLandingCacheTest`, `PlayerControllerDecisionsTest`, `PlaybackRouteRecoveryTest.anotherSoundPausesAndOnlyAPassingOneGivesTheFilmBack`, `PreferenceRestoreTransactionTest.aRecoveryValueOfTheWrongKindIsRefusedWhole` | — | fixed (no picture) |
| #388 the other 38 classes | — | — | not proven: left for the next build; most of them only draw |
| #422 a long genre name lost its end on Search's card | `R207SearchArtworkReadyTest.aLongGenreNameGetsSmallerUntilItFitsAndAShortOneStaysAsItIs` | `search-long-genre-names` | done |
| #423 the app closed when another person was chosen while the library was being read | `ReadingALibraryTest.aReadThatIsSpoiltIsBegunAgain`, `ReadingALibraryTest.aReadThatIsAlwaysSpoiltLeavesTheLibraryAsItWas`, `PreviewLibraryRestoreRaceTest`; health check 29 | — | fixed (no picture) |
| #424 Test on a connection said "Connected" with a wrong password | `ConnectionCheckTest.aRefusedLoginIsSaidToBeOne`, `ConnectionCheckTest.aFolderThatCannotBeListedIsNotEmpty`; FileCore's `RefusedLoginTest` (`library/filecore`); health check 31 | — | fixed (no picture) |
| #425 a new install covered your last backup with an empty one, and Restart now came back after the restart | `NewInstallBackupTest.aNewInstallWaitsADayBeforeItBacksItselfUp`, `NewInstallBackupTest.oneThatHasMadeOrTriedOneGoesByItsOwnTimes`, `NewInstallBackupTest.aClockPutRightStartsTheDayAgain`, `NewInstallBackupTest.theRestartThatWasTakenIsWrittenDownBeforeTheAppEnds`; health check 36 | — | fixed (no picture) |
| #387 "Season 1" has no icon (owner: an exception, no icon) | nothing to change; RULES and DETAILS.md say so | — | fixed (no picture) |
| #404 Search's genre cards stretched when a row isn't full | `R207SearchArtworkReadyTest`; health check 1 | `r207-search-first-frame` | done |
| #405 a backup couldn't be put back with a film on the device itself | `BackupOperationModelTest.aFilmOnTheDeviceItselfDoesNotStopTheRestore`; health check 36 | — | fixed (no picture) |
| #406 a newer Samba's own changes to a folder were never noticed | in the library itself: `FoldersAreAskedAfreshTest.noFolderIsBorrowed`; health checks 32 and 49 | — | fixed (no picture) |
| #407 a copy to a full television blamed the server | `TransfersTest.aFullDriveIsNotTheServersDoing`, `TransfersTest.aDriveFilledAtTheVeryEndIsNotTheServersDoingEither`, `TransfersTest.withRoomLeftItIsTheServerThatIsAskedAgain`; health check 31 | — | fixed (no picture) |
| #408 OK pressed twice quickly opened a title's Details twice | `R479OnePressTest.fiveQuickPressesOpenItOnce`, `R479OnePressTest.backHereTheNextPressCountsAgain`, `R479OnePressTest.anotherPageOrAnotherAppIsNoSecondPress`, `R479OnePressTest.fiveQuickPressesOpenOnePanel`, `R479OnePressTest.norDoesAPanelOpenAnotherTwice`; health check 14 | — | fixed (no picture) |
| #409 a film a group left in its credits counted for none of its members | `R480GroupStopsInCreditsTest.leftInTheCreditsItCountsForEveryMember`, `R480GroupStopsInCreditsTest.leftHalfWayItCountsForNobody`; health check 29 | — | fixed (no picture) |
| #410 the app crashed when a Details page further back got its pictures of people back, also as the player closed | `R481PortraitsComeBackTest.aPortraitThatHadItsSizeIsLoadedAgainAndAgain`; health checks 56, 67 | — | fixed (no picture) |
| #411 titles that start with an accented letter stood after Z, and 10 before 2 | `R482TitleOrderTest.anAccentedLetterStandsBesideThePlainOne`, `R482TitleOrderTest.figuresCountAsNumbers`, `R482TitleOrderTest.theLibraryPageSortsThisWay`; health check 27 | — | fixed (no picture) |
| #412 DVD subtitles came out black where their letters are white, and never in their own colours | in the engine itself: `test/test_dvd_subtitle_colours.py`; health check 17 | — | fixed (no picture) |
| #413 leaving the player froze the screen for a second | `PlaybackRouteRecoveryTest.leavingThePlayerWaitsForNoEngine` | — | fixed (no picture) |
| #414 the report left out a film played on the version before, and misread a reconnect | `R485WholePeriodTest.everyPlayOfTheReportsTimeIsThereWithItsVersion`, `R485WholePeriodTest.whatWasBeforeTheLastReportStaysOut`, `R485WholePeriodTest.theTimeOnTheVersionBeforeIsSaid`, `R485WholePeriodTest.aPauseOfTheOwnersIsNoStall`, `NetworkStreamRecovery156Test` | — | fixed (no picture) |
| #415 Open on a server that is away by now threw Files back to This Device; another key was never explained | `R463FolderAsksForLoginTest.aServerThatIsAwayByNowSaysSoWhereTheRemoteIs`, `AnotherKeyTest`; health check 31 | — | fixed (no picture) |
| #416 a network film stopped for good after a jump over a line that stalled | `NetworkStreamRecovery156Test.aJumpIsGivenItsDataThoughTheFilmIsPausedForIt`, `NetworkStreamRecovery156Test.aLineOpenedAgainDuringAJumpGoesWhereTheFilmWasSent`, `NetworkStreamRecovery156Test.aJumpIsForgottenOnceItIsMade`; health check 22 | — | fixed (no picture) |
| #417 a film opened right after another had ended stood still until Play was pressed | `PlaybackOwnership157Test.theNextPageAsksAgainForWhatTheClosingOneWasAsked`; health check 57 | — | fixed (no picture) |
| #418 Trakt never heard that a film was watched to its end | `PlaybackOwnership157Test.aFilmWatchedToItsEndWaitsForTraktOnce`; in the library itself: `PlaybackWatchedTest.aFinishedFilmWaitsForTraktAndItsOldPausesGoWithIt` | — | fixed (no picture) |
| #419 Left on a subtitle style row threw the remote off the page | `SettingsWorkspaceTest.leftStepsASubtitleRowBack`, `SettingsWorkspaceTest.textSizeKeepsTheRemoteWhenThePageIsDrawnAnew`; health check 1 | — | fixed (no picture) |
| #420 Back on your own page closed it instead of going to the top bar | `R2OwnPageTopBarTest.backGoesToThePagesNameAndOnlyFromThereAway`; health check 27 | — | fixed (no picture) |
| #334 again: Settings still lagged (109 ms a press on average, the slowest 677) | `SettingsWorkspaceTest.rowsAreMadeAheadOnlyWhileTheRemoteIsStill`, `PreviewEnrichmentQueueTest.whatAnotherPageWantsWaitsForTheRemote` | — | not proven: two causes are gone here; how it feels is for the Shield and its next report |
| Seen in the replay: a panel opened as many times as OK was pressed (#408) | `R479OnePressTest.fiveQuickPressesOpenOnePanel`; health check 14 | — | fixed (no picture) |
| Seen in the replay: a film was still put down as not found when a search itself got "no such page" (#395) | in the library itself: `NoAnswerIsNotNotFoundTest.aSearchThatIsNotThereSaysNothing`, `NoAnswerIsNotNotFoundTest.nonsenseIsNotReadAgain`; health check 26 | — | fixed (no picture) |
| #421 the player's Settings opened with its tab grey, though the remote was on it | `PlaybackSubtitlePanelTest.theTabHasItsWhiteBoxFromTheStart`; health check 11 | — | fixed (no picture) |
| Seen in the replay: a setting kept as another kind of value closed the app | `FinerSettings0163Test.aValueOfAnotherKindDoesNotKeepSettingsFromOpening`; health check 36 | — | fixed (no picture) |
| Seen in the replay: this device's storage opened without a word when access had been taken away | `R464NotAllowedToSeeVideosTest.openingThisDeviceWithoutAccessAlwaysSaysSo`; health check 38 | — | fixed (no picture) |
| Seen in the replay: a share's address stood in Android's log when a scan couldn't open it | `LogWithoutServersTest.aFailedScanDoesNotNameItsServer`, `LogWithoutServersTest.theNameGivenASecondTimeGoesToo`, `LogWithoutServersTest.everyLineOfTheLogPassesHere`; health check 35 | — | fixed (no picture) |
| Seen in the replay: OK on a film without a match opened Fix match instead of playing it | `PreviewMoviePageTest.unmatchedHeroExposesTheExistingMatchHandlerAndHonestPlaceholders`; health check 19 | — | fixed (no picture) |
| Seen in the replay: an SFTP server that has been set up anew was refused for ever, without a word | `AnotherKeyTest`; health check 31 | — | fixed (no picture) |
| Seen in the replay: a film over SMB gave up when its server, just back, dropped the line again (#394) | `NetworkRecoveryPolicyTest.readFailuresCannotLoopButIntentionalPauseReopensDoNotConsumeReadRetryBudget`; health check 22 | — | fixed (no picture) |

## Features

| Item | Test | Render | Status |
| --- | --- | --- | --- |
| #363 Connections: Seerr, Sonarr and Radarr in Settings › Services | `ServerClientTest`, `ServerPanelTest`, `SettingsInBackupsTest` | `requests-settings-connected`, `requests-settings-sonarr-radarr`, `requests-seerr-panel`, `requests-seerr-request-as`, `requests-seerr-disconnect` | done |
| #364 Search: titles that aren't in the library | `DiscoverRequest0163Test.whatIsNotInTheLibraryIsFoundToo`, `SeerrTest` | `requests-search` | done |
| #364 Search before typing: Trending This Week, Popular, Coming Soon | `DiscoverRequest0163Test.searchOpensWithWhatThereIsToDiscover`, `DiscoverRequest0163Test.withDiscoverOffSearchIsAsItWas` | `requests-landing` | done |
| #364 Details of a title outside the library: Request, its state, Undo | `Requests0163Test.aFilmIsAskedForInOnePress`, `Requests0163Test.itAsksFirstWhereThatIsChosen` | `requests-film-outside` | done |
| #364 Choosing a show's seasons, and after | `Requests0163Test.aShowsSeasonsAreChosenFirst` | `requests-seasons`, `requests-show-asked` | done |
| #364 A show's missing episodes and seasons | `Requests0163Test.aShowsGapsCanBeAskedFor` | `requests-gaps` | done |
| #364 In This Collection | `Requests0163Test.aFilmsCollectionSaysWhatIsMissing` | `requests-collection` | done |
| #364 A person's page | `DiscoverRequest0163Test.aPersonHasAPageOfTheirOwn`, `DiscoverRequest0163Test.aLongCareerComesInHelpings` | `requests-person`, `requests-person-titles` | done |
| #364 Home › Coming to Your Library | `DiscoverRequest0163Test.homeSaysWhatIsComing`, `DiscoverRequest0163Test.anArrangedHomeGetsTheRowWhereItBelongs` | `requests-home` | done |
| #364 Files › Your Library › Your Requests | `DiscoverRequest0163Test.filesKeepsTheListOfRequests`, `DiscoverRequest0163Test.withoutSeerrFilesHasNoSuchRow` | `requests-files`, `requests-files-door`, `requests-files-cancel` | done |
| #364 with a real Seerr, Sonarr and Radarr | every test uses a pretend one | — | not proven: no server to reach from here; for the walkthrough |
| #365 Deleting tells Radarr or Sonarr, once Undo has run out | `RemovingTold0163Test.undoLeavesTheFilmWhereItWasAndNobodyHearsOfIt`, `RemovingTold0163Test.onceTheNoticeHasGoneTheFilmDoesAndThenRadarrHears`, `RemovingTold0163Test.sonarrHearsOfTheEpisodesOfASeasonAndOfTheShowWhenItIsWhole`, `RemovingTold0163Test.withTheSwitchOffOrNothingToTellRadarrHearsNothing`, `StopLookingTest` | `space-i05-remove-question`, `space-i05-undo` | done |
| #365 Files › Library Care › Space Saver | `SpaceSaver0163Test.thePageShowsTheRoomAndWhatCouldGo`, `SpaceSaver0163Test.onlyWhatWasFinishedIsListedTheBiggestFirst`, `SpaceSaver0163Test.switchedOffThereIsNoSuchRow` | `space-i01-library-care`, `space-i01-page` | done |
| #365 Done with it? as a film ends, and a week later | `FilmEndsTest.removeItLeavesThePlayer`, `FilmEndsTest.itWaitsForTheControlsAndGoesWithTheCredits`, `SpaceSaver0163Test.aWeekLaterHomeAsksOnceMore` | `space-i02-film-ends`, `space-i02-a-week-later` | done |
| #365 Remove watched titles by themselves | `SpaceSaver0163Test.nothingEverGoesByItselfUnlessThatWasChosen`, `SpaceSaver0163Test.aFilmGoesAfterItsDaysAndRadarrHearsFirst`, `SpaceSaver0163Test.whateverIsNotCertainStays`, `SpaceSaver0163Test.aFilmStaysUntilEveryUserHasFinishedIt`, `SpaceSaver0163Test.aShowStaysWhileAnEpisodeIsLeftAndSonarrKeepsFetchingNewOnes` | — | fixed (no picture) |
| #368 How was it? sent to Trakt | `FilmEndsTest.rateItThenKeepItAndTheFilmPlaysOn`, `FilmEndsTest.ratingAloneEndsWithTheRating` | `space-i02-film-ends`, `space-i02-film-ends-rated` | done |
| #366 Files › Library Care › Worth a Better Copy: weak copies, worst first | `BetterCopy0163Test.weakCopiesAreListedWorstFirstEachWithOneLabel`, `BetterCopy0163Test.keepTakesItOffForGoodAndUndoBringsItBack`, `BetterCopy0163Test.withoutAServerThereIsNoSuchRow` | `better-copy-05` | done |
| #366 Find a better copy, its progress in the row | `BetterCopy0163Test.findAsksRadarrOnceTheNoticeHasGoneAndShowsItComing`, `BetterCopy0163Test.undoAsksNobody`, `BetterCopySearchTest` | `better-copy-06` | done |
| #366 Your place carries over to the new copy | `BetterCopy0163Test.theNewCopyGoesOnWhereTheOldOneWasEvenAfterThatHasGone`, `BetterCopy0163Test.eachEpisodeGetsItsOwnPlaceAndTheOthersAreWaitedFor` | — | fixed (no picture) |
| #367 Settings › Playback: jumps, rate pause, Up Next, skipping, format, version, end time | `FinerSettings0163Test.thePlaybackTab`, `PlayerChoicesTest.untilAskedItPlaysAsItAlwaysHas`, `PlayerChoicesTest.leftAndRightEachGoTheirOwnWay`, `PlayerChoicesTest.filmsSkipByTheirOwnRulesOnlyWhenTheyHaveThem`, `WhichVersionPlaysTest.theBestPlaysWhateverWasOncePicked` | `finer-playback` | done |
| #367 The Up Next card's countdown | `UpNextCountdownTest` | — | fixed (no picture) |
| #367 Settings › Audio: never commentary, theme music | `FinerSettings0163Test.theAudioTab`, `MainAudioTest.theyAreLeftOutWhileThereIsAnother`, `ThemeTuneTest.softlyOrNotAtAll` | `finer-audio` | done |
| #367 Settings › Subtitles: presets, preview, rising, HDR | `FinerSettings0163Test.theSubtitlesTab`, `FinerSettings0163Test.thePreviewOfSubtitles` | `finer-subtitles`, `finer-subtitle-preview` | done |
| #367 Foreign-language parts | `ForeignPartsInsideTest.theLinesInAnotherLanguageComeFromTheForcedTrack`, `OnlineForeignPartsTest.thePartsComeWithASubtitleOfTheSameLanguage` | — | not proven: on made-up files only; to be seen on a playing video (#191) |
| #367 Settings › Library: Continue Watching, marks, ratings, evening | `FinerSettings0163Test.theLibraryTab`, `FinerSettings0163Test.theMarksOnPostersPanel`, `LibraryChoices0163Test.ratingsWaitForTheTitle`, `LibraryChoices0163Test.aPageIsWarmAndThePlayerNever` | `finer-library`, `finer-marks-panel`, `finer-posters` | done |
| #369 Night mode, clearer dialogue, and by themselves | `NightSoundTest.byItselfFromItsTimeUntilTheMorning`, `NightSoundTest.switchedOffForTheNight`, `NightSoundTest.oneNumberForTheEngine` | `player-quiet-evenings`, `player-quiet-evenings-passthrough` | done |
| #369 how it sounds | — | — | not proven: it needs ears; for the walkthrough |
| #370 Up to four library pages of your own | `LibraryPages0163Test.fourPagesAndNoMoreEachKeptByItself`, `LibraryPages0163Test.foldersTagsAndGenresNarrowEachOther`, `LibraryPages0163Test.addAPageFromSettings`, `LibraryPages0163Test.changeAPageAndDeleteItWithUndo`, `PortableCustomPageTest.everyPageComesBackInItsPlace` | `library-pages-new-panel`, `library-pages-edit-panel`, `library-pages-folders`, `library-pages-tags` | done |
| #371 Surprise me | `SurpriseMe0163Test.theWishesNarrowWhatFits`, `SurpriseMe0163Test.nothingIsOfferedTwiceInOneEvening`, `SurpriseMe0163Test.fromTheToolbarToAPickAndOnToAnother` | `ai-picks-01-surprise-me`, `ai-picks-02-the-pick`, `ai-picks-toolbar` | done |
| #371 Something for Tonight, Under 90 Minutes, Hidden Gems | `SurpriseMe0163Test.tonightIsUnwatchedWellRatedAndOverInTwoHours`, `SurpriseMe0163Test.shortFilmsNewestFirstAndGemsBestFirst`, `SurpriseMe0163Test.theRowsStandOnHomeAndCanBeHidden` | `ai-picks-03-home-rows` | done |
| #371 What did they say? | `WhatDidTheySayTest.tenSecondsBackWithSubtitlesUntilThatMoment`, `WhatDidTheySayTest.aShortPressIsLeftAloneAndAHeldOneAsksOnce` | `ai-picks-04-what-did-they-say` | done |
| #371 Playing at its best? | `PlayingAtItsBestTest.aFilmThatJuddersIsOneThingToFixWithItsEffect`, `PlayingAtItsBestTest.turnItOnFixesItThereAndThen`, `PlaybackSubtitlePanelTest.playingAtItsBestTakesThisPanelsPlaceUntilItCloses` | `ai-picks-07-all-good`, `ai-picks-08-one-thing-to-fix` | done |
| #371 Turn it on, with a real TV changing its rate mid-film | — | — | not proven: no TV here; for the walkthrough |

## Health checks

The checks that found the faults, run again on commit 539b11cd7 (run 53189487532), and what was fixed after it:

- **Nothing found:** 22 (slow or dropping connection), 26 (providers offline), 38 (storage
  permission), 67 (changes from elsewhere), 11 (focus; one of its two parts looked while a page was still sliding).
- **Found, and fixed since; proven by the tests above, not yet by the check again:** 29 (the app closed, #423), 36 (the
  empty automatic backup and Restart now, #425), 31 (a full drive at the very end of a copy, #407), 35 (a server's name
  given a second time in one line of the log), 1 (Left on a subtitle preset, #419), 14 (five
  OKs in one breath in a panel opened the list behind a row twice, #408; pages and single panels were right), 76 (a slow pattern in `LogWords`).
- **Found once, and left:** 17 (a forced track chosen and jumped in the same instant; its own issue, engine).
- **Found, and not the app's doing:** 19 and 62 (the film plays on while a slow machine works through the presses; the
  check's own server lost its files), 15 (the emulator is too slow for these films), 1 (the check loses its way in the
  panel of your own pages, and counts words with a time or a number as missing), 31 (it reads the row while Test is still
  asking), 75 (a style that is used).
- **As in 0.162.2, known and left:** 27, 42, 56, 57.

The inspector's own second round waits for the owner's word.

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
| 7 — NOVA's Shield home-screen rows switched off and the published ones removed | `HomeScreenStoreTest.novasOldRowsGo` | — | not proven (Shield check: no Supernova rows on the Shield's home screen) |
| 8 — the loaders batch | — | — | parked (owner, 17 Dec): waits for the owner's word |
| 9 — Sentry and the observable-scroll library out | `UnusedLibrariesRemovedTest.sentryAndTheScrollLibraryAreOutOfEveryBuildFile`, `UnusedLibrariesRemovedTest.noSourceUsesThem`, `UnusedLibrariesRemovedTest.creditsAndInventoryNoLongerListThem` | — | not proven (nothing on a page; Settings › About no longer lists Sentry) |
| 10 — dead code: 11 classes and 104 unreferenced layouts and pictures removed | `tools/test_unused_resources.py` | — | not proven (a removal has no picture; the Shield check list's "every page opens") |
| 11 — ratchets: build and lint warnings and the five giant files may only go down | `tools/test_ratchets.py` | — | not proven (nothing on a page; first counts from run 50124317152: 351 build warnings, 1369 lint warnings) |
| 12 — app size, method count and NOVA screens left | — | — | not proven (measured, not a test: 34.1 → 32.9 MB, 144,929 → 141,753 method references; 19 NOVA screens left. `NOVA_CLEANOUT_MAP.md`) |

## 0.159.2 (BRIEF_0159_2: quick fixes from the 0.159.1 walkthrough)

Each class or method named is new in this build (or changed to the new behaviour), so it failed before the fix.

| Item | Test | Render | Status |
| --- | --- | --- | --- |
| 1 R200 — pure black background: the grain bitmap's base is #000000 | `R200BlackPixelsTest.theBackgroundItselfIsBlackBetweenItsGrains`, `R200BlackPixelsTest.homeIsBlack`, `R200BlackPixelsTest.aLibraryPageIsBlack`, `R200BlackPixelsTest.filesIsBlack`, `R200BlackPixelsTest.detailsIsBlack`, `R200BlackPixelsTest.settingsIsBlack` | `r200-home-black`, `r200-library-black`, `r200-files-black`, `r200-details-black`, `r200-settings-black` | done |
| 2 R199 — Home's hero in place from the first frame after a cold start | `R199HeroColdStartTest.aWrongFirstMeasurementIsUndoneOnceTheWindowSettles`, `R199HeroColdStartTest.theHeroComesBackDownAfterBeingLiftedTooFar`, `R199HeroColdStartTest.aListStartingAboveTheHeroGetsPaddingNotAMargin` | `r183-home-hero` | not proven (the place is re-checked for the first eight frames; a cold start on the Shield is the proof: Robolectric has no cold window) |
| 3 R201 — memory trend per app run, every reading | `R201MemoryTrendTest.readingsFromAnExportAreGroupedByRunOfTheApp`, `R201MemoryTrendTest.aRunWithOnlyMemorySamplesStillReads` | — | not proven (shows in the next diagnostics report) |
| 4 R203 — the age badge says the rating only | `R203AgeBadgeTest.aShowWithOnlyAGermanRatingShowsTwelveAlone`, `R203AgeBadgeTest.noPageSaysWhereTheRatingCameFrom` | `r200-details-black` | done |
| 5 R205 — Home's More rests while its menu is open | `R205MoreRestsWhileMenuOpenTest.theMoreButtonGoesBackToItsOutlineWhileItsMenuIsOpen` | `r205-more-while-menu-open` | done |
| 6 R206 — ‹ › on every stepped player value, soft at rest | `PlaybackSubtitlePanelTest.everySteppedValueShowsItsArrowsAtRest`, `PlaybackSubtitlePanelTest.roundTwoStepsInPlaceWithSoftArrowsAtRest` | `r206-subtitle-arrows-at-rest` | done |
| 7 R204 — menu group headings: words between two lines | `R204HeadingLinesTest.aHeadingIsItsCentredWordsWithALineEitherSide`, `R204HeadingLinesTest.aGroupedMenuShowsItsHeadingsBetweenLines` | `r204-menu-heading-lines` | done |
| 8 R207 — Search's genre and people pictures ready on opening | `R207SearchArtworkReadyTest.onOpeningEveryGenreAndPersonCardHasItsPictureOnTheFirstFrame` | `r207-search-first-frame` | done |
| 9 R208 — tab underline 12 px below the letters | `R208UnderlineGapTest.theSharedPlaceIs12PxUnderTheLetters`, `R208UnderlineGapTest.filesUnderlineSits12PxUnderItsWord`, `R208UnderlineGapTest.settingsUnderlineSits12PxUnderItsWord` | `r208-files-underline`, `r208-settings-underline` | replaced in 0.162.1: the open tab wears a grey box and no underline (#321) |
| 10 R211 — keyboard without Done/Cancel; Back keeps the text | `R211KeyboardKeepsTextTest.typingIntoTheUserBoxThenBackKeepsTheText` | `r211-form-keeps-text` | done |
| 11 R210 — Scan library in the tab words' size | `R210ScanLibrarySizeTest.scanLibraryIsTheTabWordsSize` | `r210-files-scan-library` | done |
| 12 R212 — a missing or refused login says "Log in again to <connection>" with a button to its login | `R212LoginMissingTest.aConnectionWithNoSavedPasswordFailsToPlayWithThatMessage`, `R212LoginMissingTest.aSavedLoginKeepsTheUsualMessage`, `R212LoginMissingTest.logInOpensTheConnectionsOwnLogin`, `R212ScanLoginTest.aRefusedLoginSaysLogInAgain`, `R212ScanLoginTest.itStaysUntilTheLoginIsOpenedOrAnotherScanStarts` | `r212-log-in-again` | done (the jump from the player to Files' login form is checked in code, not pressed: Shield check) |
| 13 — cut-off titles get room: Home's hero title two lines; poster titles shrink 24 → 20 px first | `CutOffTitlesTest.homesHeroGivesALongTitleASecondLine`, `CutOffPosterTitlesTest.aLongTitleComesDownInSizeBeforeItIsCut`, `CutOffPosterTitlesTest.thePostersCaptionFitsATitleThatWasCut` | `cutoff-home-hero-title`, `cutoff-poster-title` | done (which titles the export named is not known here: very long poster titles still end in "…" at 20 px) |

## 0.159.3 (BRIEF_0159_3: the hero and the logos)

Each class or method named is new in this build, so it failed (did not exist) before the fix.

| Item | Test | Render | Status |
| --- | --- | --- | --- |
| 1 R240 (R199, R226) — the hero's place from the layout alone, after every layout, rebind, change and return | `R240HeroPlaceTest.aColdStartWithAWrongFirstMeasurementEndsAt112`, `R240HeroPlaceTest.anAutomaticChangeWithFocusInTheTopBarEndsAt112`, `R240HeroPlaceTest.backFromThePlayerEndsAt112`, `R240HeroPlaceTest.scrollingToTheFootAndBackEndsAt112`, `R240HeroPlaceTest.theLayoutTopIgnoresEveryOffset` | `r240-hero-at-112` | not proven (the triggers are copied with a stand-in page, not Home on a real cold start; the Shield and item 2's report are the proof) |
| 2 R277 — the report sees the hero's place; "Home hero" flags any top other than 112 | `R277HeroPlaceReportTest.everyTopAt112SaysSo`, `R277HeroPlaceReportTest.aTopOtherThan112IsFlaggedWithWhenItHappened`, `R277HeroPlaceReportTest.noRecordSaysNotRecorded` | — | not proven (shows in the next diagnostics report) |
| 3 R243 — every logo request ends with an answer; logos held in memory reach the screen | `R243LogoAnswersTest.aLogoHeldInMemoryReachesTheScreenWhenThePageIsRebuiltMidRequest`, `R243LogoAnswersTest.aRequestFromAViewNeverShownIsStillAnswered`, `R243LogoAnswersTest.twoRequestsForTheSameLogoBothGetIt`, `R243LogoAnswersTest.aTitleWithNoLogoRecordsNoneAndIsNotAskedAgain` | — | not proven (no picture changes; the next report's logo counts and the Shield are the proof) |
| 4 R241 — the slide runs its full time; a rebind mid-slide waits for its end | `R241HeroSlideTest.theSlideIsStillMovingAt400MsAndSettledAtItsEnd`, `R241HeroSlideTest.theSameHeroBoundAgainMidSlideWaitsForItsEnd`, `R241HeroSlideTest.aRealChangeOrAStillHeroGoesAheadAtOnce` | — | not proven (motion: judged on the Shield) |

## 0.159.4 (BRIEF_FESTIVE_RUN step 1: the refinement build)

Each class or method named is new in this build (or changed to the new behaviour), so it failed before the fix.

| Item | Test | Render | Status |
| --- | --- | --- | --- |
| NOVA 5057d146 — the player's release waits for the source worker when the surface goes during setup | `PlaybackRouteRecoveryTest.surfaceLossDuringSourceSetupDefersReleaseAndRejectsLateCompletion`, `PlaybackRouteRecoveryTest.completedSourceIsReleasedSynchronouslyOnSurfaceLoss` | — | not proven (nothing on a page; a race on the Shield: Back or Home during Preparing playback) |
| NOVA 37ba078 + 2825569 — a video opened from an app whose provider refuses keeps its content URI; the warning has no path | `FileUtilsGetRealUriTest.testDeniedProviderFallsBackToContentUri`, `FileUtilsGetRealUriTest.testDeniedProviderWarningCarriesNoPath` (FileCoreLibrary) | — | done (nothing on a page) |
| R213 — one Download subtitles list: Language ‹ English ›, the search inside the list, results fill it, none says so quietly | `R213OnlineSubtitlesListTest.theFirstFrameIsTheListSearchingInsideItself`, `R213OnlineSubtitlesListTest.noneFoundIsOneQuietLineWithFocusOnLanguage`, `R213OnlineSubtitlesListTest.steppingTheLanguageSearchesItOnceTheRemoteRests`, `R213OnlineSubtitlesListTest.okOnAResultSavesItAndCloses`, `R213OnlineSubtitlesListTest.aProblemIsSaidInTheListToo`, `OldScreensGone0159Test.removedScreensAreNamedNowhere` | — | not proven (no render of the list yet: the online search needs the Shield) |
| R214 — Details' Find subtitles online opens the same list at the side panel's place | `NoOldScreensTest.r115r116DetailsSubtitlesNameNoOldScreen` | — | not proven (render needs a live search) |
| R215 (+R227) — the panel behind keeps its size; the list sits just below its row (Audio too) | `PlaybackSubtitlePanelTest.r215TheListSitsBelowItsRowAndThePanelBehindKeepsItsSize`, `PlaybackSubtitlePanelTest.r215TheAudioListSitsBelowItsRowToo` | `r215-list-below-its-row` | replaced in 0.162.1: a list starts at its section, over the panel's own spot (#291, #298) |
| R216 — "Subtitle files · None beside the video", no …, does nothing | `PlaybackSubtitlePanelTest.r216NoFilesBesideTheVideoIsSaidInTheList`, `PlaybackSubtitlePanelTest.r216NoChooserRowWhenFilesAreListed` | `r216-none-beside-the-video` | done |
| R229 — one length everywhere in the player: the file's real length, rounded to the nearest minute | `R229RuntimeRoundingTest.theTitleLineAndTheEpisodesCardSayTheSameLength`, `R229RuntimeRoundingTest.longFilmsRoundTheSameWay`, `R229RuntimeRoundingTest.anythingUnderAMinuteIsOneAndNothingIsNothing` | — | done (nothing to see but the number) |
| R217 — the title block's top level with the clock's; the logo from the top, the lines follow it | `R217TitleBlockTopTest.aWideLogoStartsAtTheTopAndTheLinesFollowIt`, `R217TitleBlockTopTest.aTallLogoFillsItsBox`, `R217TitleBlockTopTest.aShortNameTakesOneLineNotTwo`, `P93P66TitleBlockTest.theTitleBlockReadsOverABrightSky` | `p93-title-bright-sky` | not proven (the clock's glyph top against a real logo: measure on a Hold-Home screenshot) |
| R218 — Preparing playback finds the logo: cache reads have their own queue; a miss fetches it for next time | `R218PreparingLogoTest.aLogoOnDiskIsShownWithinTheWaitWhileHomesDownloadsAreBusy`, `R218PreparingLogoTest.aLogoNotKeptYetIsFetchedForNextTime`, `OfficialTitleBindingTest.verifiedAbsentLogoUsesNegativeCacheUntilExpiryAndPlaybackNeverRequestsNetwork` | — | not proven (the cause is the likeliest one the code shows; the next report's prepare_ready lines will say) |
| R219 — the player asks TMDB for a logo it doesn't keep yet (Wild Scandinavia) | `R218PreparingLogoTest.aLogoNotKeptYetIsFetchedForNextTime` | — | not proven (TMDB can't be reached from here to check whether the title has a logo) |
| R238 — one hero: Details' text block, name box and sizes are Home's (64 px inset, widths, description, facts) | `R238OneHeroTest.homeAndDetailsDrawOneHero` | `r238-home-hero`, `r238-details-hero` | done |
| R234 — the facts line medium on both heroes | `R238OneHeroTest.homeAndDetailsDrawOneHero` | `r238-details-hero` | done |
| R235 — Home's facts line has the length | `R238OneHeroTest.homesFactsLineHasTheLength` | `r238-home-hero` | done |
| R231 — everything under Details' tabs on the 52 px margin | `R231R233DetailsPlaceTest.theDetailsTabStartsOnTheMarginAndTheTabsSitWhereHomesHeadingDoes` | `r231-r233-details-place` | done |
| R233 — the tab words where Home's first heading sits (middle 57 px under the hero's foot) | `R231R233DetailsPlaceTest.theDetailsTabStartsOnTheMarginAndTheTabsSitWhereHomesHeadingDoes`, `Supernova141UiTest.movieAndSeriesKeepCardAndTabsSeparated` | `r231-r233-details-place` | done |
| R221 — Reception's rows grow (bigger marks and words) so all three columns end on one line | `R231R233DetailsPlaceTest.receptionEndsWithTheOtherColumns`, `DetailsReferenceRenderTest.referenceCompositionAt1080p` | `r221-reception-columns` | done |
| R223 — language names from three-letter codes ("fre" → French) and flags in Details' subtitles panel | `R223LanguageNamesTest.threeLetterCodesAreNamedInWords`, `R223LanguageNamesTest.aLanguageRowShowsItsFlag` | — | not proven (no render of the panel with a French track yet) |
| R232 — cast names on up to two lines; the role at one height on every card | `R231R233DetailsPlaceTest.castNamesTakeTwoLinesAndRolesLineUp` | — | not proven (no render with real long names) |
| R222 — the artwork picker leaves room inside the list for a focused picture's growth and ring | `R222R228ArtworkPanelTest.aFocusedPictureInTheTopRightCornerIsNeverCut` | — | not proven (the ring's look: no render with pictures here) |
| R228 — on posters the Suggested badge sits bottom left, the tick top right | `R222R228ArtworkPanelTest.onPostersTheSuggestedBadgeSitsBottomLeft` | — | not proven (no render with posters here) |
| R225 — More Like This (and Extras) stop with the last card inside the right margin | `R225MarginRailTest.theLastCardStopsInsideTheRightMargin`, `R225MarginRailTest.aCardAlreadyInsideDoesNotMoveTheRow`, `R225MarginRailTest.goingBackLeftBringsACardInsideTheLeftMargin` | — | not proven (a long row with focus at its end: check on the Shield) |
| R224 — Full description: a heading (title, facts in the label colour), easy lines in a ~960 px box | `R224FullDescriptionTest.theBoxHasAHeadingAndEasyLines` | `r224-full-description` | done |
| R230 — Disney+ tries the title's address as an app link before search; the home page says so | `R230DisneyTitleTest.theTitlesAddressGoesToTheAppAsABrowsableLink`, `R230DisneyTitleTest.theHomePageSaysSo` | — | not proven (Disney+'s app can only be checked on the Shield) |
| R220 / R242 — Details from Home opens with Home's logo in the first frame and focus on Play; with no logo kept the space stays empty (never the name as a stand-in) and the logo fades in | `R242HomeToDetailsTest.theFirstFrameHasHomesLogoAndPlayHasTheFocus`, `R242HomeToDetailsTest.withNoLogoKeptTheSpaceStaysEmptyUntilTheLookupAnswers`, `R242HomeToDetailsTest.aLateLogoFadesIn` | — | not proven (timing on the Shield: the first frame can only be seen there) |
| R236 — Back on the keyboard closes the keyboard only; the form stays open | `R236R237KeyboardWayOutTest.backOnTheKeyboardClosesItOnlyAndTheFormStaysOpen` | — | not proven (a behaviour; how it was lost on the Shield was not found) |
| R237 — Up from the keyboard's top row goes to the row being typed into | `R236R237KeyboardWayOutTest.upFromTheTopRowGoesToTheRowBeingTypedInto` | `r256-one-keyboard-scaled` | done |
| R248 — a name is typed in its own row, the keyboard straight under it | `R248R252R256OneKeyboardTest.aRowsNameOpensTheKeyboardAloneUnderTheRow` | `r256-one-keyboard-scaled` | done |
| R252 — Shift is an icon at the letters' size, white, black on focus | `R248R252R256OneKeyboardTest.shiftIsAnIconAtTheLettersSize` | `r256-one-keyboard-scaled` | done |
| R256 — one keyboard: Search's keys, scaled as one piece everywhere, microphone included | `R248R252R256OneKeyboardTest.searchAndCustomiseHaveTheSameKeysScaledAsOnePiece` | `r256-one-keyboard-scaled` | done |
| R239 — Home's More is 66 px at rest and focused | `R238OneHeroTest.homeAndDetailsDrawOneHero` | `r238-home-hero` | done |
| R244 — Remove from Continue Watching has its own icon | `P9ContinueWatchingMenuTest.noTwoIconsAlike` | — | not proven (no render of the open menu) |
| R245 — Reset watch status, in every title menu and the Undo notice | `P9NoticeTest.noticeOffersUndoAndMarkAsUnwatched`, `P10EpisodeMenuTest.startedEpisodesOfferMarkAsUnwatchedAndEveryEpisodeOffersRemove` | — | not proven (no render of the open menu) |
| R246 — Trending on Trakt has the rising arrow, Popular keeps the star | `R74R84CustomiseHomeTest.r246TrendingAndPopularHaveTheirOwnIcons` | `r75-customise-home-sized` | done |
| R247 — Customise Home keeps 24 px clear of its button | `R247R268PanelsAndListsTest.aPanelKeepsTwentyFourPixelsClearOfItsButton` | `r75-customise-home-sized` | done |
| R262 — a page's Customise panel opens under its button and covers none of it | `R247R268PanelsAndListsTest.customisePageOpensUnderItsButtonAndCoversNoneOfIt` | `r262-customise-page-under-its-button` | done |
| R249 — one Year list everywhere, From and To with their own icons | `R247R268PanelsAndListsTest.theYearListIsTheSameFromCustomiseAndHome`, `LibraryFiltersTest.theSameWordsForARangeEverywhere` | `r249-year-list` | done |
| R250 — stepped values always show ‹ ›, soft at rest | `R247R268PanelsAndListsTest.steppedValuesAlwaysShowTheirArrowsSoftAtRest` | `r251-add-a-row` | done |
| R251 — Add a row and a row's settings are one width | `R247R268PanelsAndListsTest.addARowAndARowsSettingsAreOneWidth` | `r251-add-a-row` | done |
| R253 — one top fade: a smooth curve gone by 150 px, the same on every page | `P113TopBarFadeTest.theFadeIsOneSmoothCurveGoneByOneHundredAndFiftyPixels`, `P113TopBarFadeTest.everyPageDrawsTheSameFade` | `p113-top-bar-fade-android-11` | done |
| R255 — Delete this page sits wholly inside the panel, its note only while focused | `R247R268PanelsAndListsTest.deleteThisPageSitsWhollyInsideThePanel` | `r255-delete-this-page` | done |
| R257 — a list opens on top of its panel, over the same spot | `R247R268PanelsAndListsTest.aListOpensOnTopOfItsPanelOverTheSameSpot` | `r249-year-list` | done |
| R258 — what is chosen comes first; rows move only when the list next opens; several studios | `R247R268PanelsAndListsTest.whatIsChosenComesFirstAndMovesOnlyWhenTheListOpensAgain`, `R247R268PanelsAndListsTest.severalStudiosCanBeChosen` | `r258-chosen-first` | done |
| R259 — titles with no language say Unknown, last in the list | `R247R268PanelsAndListsTest.titlesWithNoLanguageAreUnknownAndLast` | — | not proven (no render of the end of the list) |
| R260 / R268 — the scroll band fades the words, not the page; the arrow never sits on a word | `R247R268PanelsAndListsTest.theFadeTakesTheWordsAwayAndLeavesThePageAlone`, `R247R268PanelsAndListsTest.aFocusedRowStopsClearOfTheBand`, `R247R268PanelsAndListsTest.everyScrollingListUsesTheOneFade` | `r268-fade-over-the-speckle` | done |
| R261 — one genre count for Search, Filters, Customise and Home | `R247R268PanelsAndListsTest.oneGenreCountForSearchFiltersCustomiseAndHome` | `r258-chosen-first` | done |
| R263 — licence text reflowed, one block per paragraph | `AboutListsTest.licenceTextIsReflowed` | `p120-about-09-licence-text` | done |
| R264 — only Read the licence takes focus | `SettingsMockupPairsTest.p120AboutBesideItsMockups` | `p120-about-11-licences` | done |
| R265 — a long licence name ends in "…" clear of its description | `SettingsMockupPairsTest.p120AboutBesideItsMockups` | `p120-about-11-licences` | done |
| R266 — a plain line for every component | `AboutListsTest.everyComponentHasAPlainLine` | `p120-about-11-licences` | done |
| R267 — "based on NOVA" is one value (6.6.16) | `AboutListsTest.theNovaVersionIsOneValue` | `p120-about-05-whats-new` | done |
| R269 — one library read at a time; a burst of changes is one read | `R18LibraryOnceTest.tenRequestsAtOnceMakeOneLibraryRead`, `R18LibraryOnceTest.aBurstOfChangesIsGathered`, `R18LibraryOnceTest.aReadGivenUpEndsItsJob` | — | not proven (timing: next Shield report) |
| R270 — artwork copied off the main thread | — | — | moved to 0.159.5 (the speed step), as the brief allows |
| R271 — the freezes the report traced: speckle, streaming facts, patterns | `R271R274OffTheMainThreadTest.drawingAPageNeverWaitsForTheGrains`, `R271R274OffTheMainThreadTest.availabilityIsKeptUntilItChanges` | — | not proven (timing: next Shield report) |
| R272 — start-up reads asked for in the background | `R271R274OffTheMainThreadTest.theAppAsksForThemAsItStarts` | — | not proven (timing: next Shield report) |
| R273 — focus slips: licence bodies, and false alarms at the end of a row | `DiagnosticsRefinementTest.intentionalHeldBoundaryIsDistinctFromRepeatedUnhandledNavigation`, `SettingsMockupPairsTest.p120AboutBesideItsMockups` | — | not proven (counts: next Shield report) |
| R274 — Files draws at once from the last reading of the drives | `R271R274OffTheMainThreadTest.filesDrawsAtOnceAndTheDrivesFollow` | — | not proven (timing: next Shield report) |
| R275 — the graphics column is left out when Android gives none | `R201MemoryTrendTest.readingsFromAnExportAreGroupedByRunOfTheApp` | — | not proven (a report line: next Shield report) |
| R276 — the scanner's own notes are not "settings written while playing" | `FreezeTraceTest.theScannersOwnNotesAreNotThePlayersWrites` | — | not proven (a report line: next Shield report) |
| R196 — Android stopping the screen's drawing is not a freeze | `FreezeTraceTest.androidStoppingTheScreensDrawingIsNotOurFreeze` | — | not proven (a report line: next Shield report) |
| R197 — a failed automatic backup is tried again and says how late it is | `AutoBackupTest.aFailedBackupIsTriedAgainAndSaysHowLate` | — | not proven (why none ran on the Shield: next report) |
| R198 — TV Shows → Movies and "left within a second" measured again | — | — | not proven (needs the next Shield report) |
| R243 — title logos (built in 0.159.3; nothing more needed here) | `R218PreparingLogoTest.aLogoNotKeptYetIsFetchedForNextTime` | — | not proven (next Shield report) |
| Stray years — a show's title never carries the year it is filed under | `ShowTitlesTest.theFiledYearIsNotPartOfTheTitle`, `ShowTitlesTest.aShowIsShownWithoutIt`, `ShowTitlesTest.numbersThatBelongStay` | — | not proven (no render with such a title) |
| 0.159.1 item 8 — NOVA's loaders replaced by one set of library reads; a NOVA loader or AsyncTask fails the build | `R19LoaderAuditTest.novasLoadersAreGone`, `R19LoaderAuditTest.noLoaderIsBuiltInsideBackgroundWork`, `R19LoaderAuditTest.aSeasonIsReadInOrderAndAnEpisodeOnce` | — | not proven (nothing to see: same rows, compared with the old loaders before they went) |
| 0.159.1 — NOVA's old screens gone: Fix match ×2, subtitle wizard and downloader, folder picker, saved logins, licences, More settings, help overlay, stereo launcher, the list screens | `OldScreensGone0159Test.removedScreensAreNamedNowhere`, `NoOldScreensTest.nothingOpensTheOldNovaSettings` | — | not proven (nothing to see: the screens are gone) |
| Fix match — one page for films and shows, from everywhere | `R104R112FixMatchTest.r108AShowMatchesAsAWholeShow`, `PreviewMatchFragmentTest.thePageOpensWithItsKeyboardAndSurvivesItsLifecycle` | — | not proven (looks unchanged; pressed on the Shield only) |
| Custom fonts folder — chosen in Supernova's picker, its fonts copied and kept up to date | `SubtitleFontsFolderTest.onlyTheFoldersOwnFontsAreCopiedAndKeptUpToDate`, `SubtitleFontsFolderTest.aFolderThatIsAwayLeavesTheCopiedFontsAlone` | — | not proven (no render of the picker with this heading) |
| R94 small part — a network shows the TV icon, a studio the building | `R247R268PanelsAndListsTest.aNetworkShowsTheTvAndAStudioTheBuilding` | `r94-network-and-studio-icons` | done |

## 0.159.5 (BRIEF_FESTIVE_RUN step 3: the speed build)

Nothing here changes how a page looks, so there are no renders and nothing is marked done: each line names its test, and
the owner's next Shield report gives the after number.

| Item | Test | Render | Status |
| --- | --- | --- | --- |
| R270 artwork: the screen never touches a picture file; the loader reads the original once, then the card-sized copy | `R270CardPicturesTest.askingTouchesNoFile`, `R270CardPicturesTest.theLoaderReadsTheOriginalOnceThenTheCardSizedCopy`, `R270CardPicturesTest.onlyLocalArtworkIsAskedForByCopy` | — | not proven (before, on the Shield: copyFile 84.6 s, prefer 80.1 s, missingLocal 37.7 s on the main thread; after: next report) |
| R270: a card on screen loads before those ahead of it | `R270CardPicturesTest.aCardOnScreenGoesBeforeEverythingLoadedAhead` | — | not proven (timing on the Shield) |
| R270: title information read once and kept in memory | `R270KeptDetailsTest.aFileIsReadOnceThenAnsweredFromMemory`, `R270KeptDetailsTest.aBackgroundReadSeesAFileThatChanged` | — | not proven (measured here on a 173 KB title: 8,970 µs from the file, 3.5 µs from memory; before, on the Shield: 30-odd s in all, up to 455 ms; after: next report) |
| R270: a kept rating never waits for another title's download | `R270RatingsDontWaitTest.aKeptRatingIsReadWhileAnotherTitleIsAskedFor` | — | not proven (timing on the Shield) |
| R270: Details redraws only when something really changed; age rating read in the background | `R270DetailsFactsTest.onlyRealChangesDrawAgain`, `R270DetailsFactsTest.nothingNewMeansNoCopy`, `R270DetailsFactsTest.theAgeRatingIsReadInTheBackgroundThenThePageDrawsAgain`, `P103OneAgeRatingTest.detailsAsksForTheCountryRatingBeforeTheStoredOne` | — | not proven (timing on the Shield) |
| P42 start-up and scrolling prepared at install (baseline profile) | — | — | not proven (no device here to measure on; before: cold start 3944 ms) |
| P48 the SFTP connection opens on Details, ahead of Play | `ConnectionAheadTest.onlyTheTitleBeingLookedAtOpensItsServer` | — | not proven (needs a real server; before: about 2 s to the first picture, 1.5 s reconnect after a pause) |
| P48 the report says how long Play takes to the first picture, by source | `DiagnosticHealthSummaryTest.playToFirstPictureIsShownForEachSource` | — | not proven (nothing to see; read in the report) |
| P49 idle connections close; a silent server is given up on | `SFTPSessionLifecycleTest` in the file library (`onlyAnIdleConnectionCloses`, `aServerThatNeverAnswersIsGivenUpOn`) | — | not proven (library test, outside this checklist's check) |
| P50 an event never waits for a fault's files to be written | `P50CheapRecordingTest.anEventNeverWaitsForAnIncidentToBeWritten`, `P50CheapRecordingTest.aPlainWordSkipsTheSearchesAndNothingElseDoes` | — | not proven (measured here: one event 25 to 34 µs before, 8 to 13 µs after; the Shield: next report) |
| Start-up freeze: BouncyCastle's two random generators are ready before the network's set-up needs them (it hung the first 0.159.4 conformance run) | `RandomStartTest.preparedGeneratorsNeverWaitOnEachOther`, `RandomStartTest.theAppPreparesThemBeforeTheNetwork` | — | not proven (the test forces the freeze and shows it gone; never seen on the Shield) |
| NOVA 4c516d6: a scan stops when its reader has gone | `ScanStopsWithItsReaderTest` in the media library | — | not proven (library test, outside this checklist's check) |

## 0.159.6 (BRIEF_FESTIVE_RUN step 2: the engine build)

The engine runs on the Shield only; there is no Android device here. Its own host tests (NOVA's replay suite with
Supernova's additions, on the `library/avos` branch) pass, but what it shows and plays is **not proven** until the
owner's ten-minute playback check (`PLAYBACK_CHECK_0159_6.md`).

| Item | Test | Render | Status |
| --- | --- | --- | --- |
| 1 patch files into branches: MediaLib, FileCoreLibrary and the engine each on a branch of its own | `tools/test_engine_install.py` | — | not proven (nothing to see; the branches' files were compared with the patched ones and are the same) |
| 2 lip sync, AC3 recoding, seek frames at once, SAMI and UTF-16, identical subtitles once, redraw after a resize, overlay transparency | — | — | not proven (engine; the playback check) |
| 2 picture subtitles: Vertical position and Size | `PlaybackSubtitlePanelTest.aPictureTrackShowsVerticalPositionAndSizeInPlaceOfTheTextRows` | `picture-subtitle-rows` | done (the rows; how the subtitles move is in the playback check) |
| 2 picture subtitles in projector mode and on 4:3 films | `SurfaceControllerOverflowTest.projectorModeReportsThePictureAtTheTop`, `SurfaceControllerOverflowTest.projectorModeCropsAtTheBottomOnly`, `SurfaceControllerOverflowTest.onlyARealFourThreePictureSaysSo` | — | not proven (what the app tells the engine is tested; the picture is the playback check) |
| 2 the active audio output and the audio delay's real limit | `AudioOutputStateTest` | — | not proven (needs a receiver) |
| 3 Dolby Vision: 7 to 8.1, 5 on the GPU, HDR information, 8-bit SDR surface | `DolbyVisionColoursTest.unsupportedColoursAreSaidOnce`, `DolbyVisionColoursTest.theNumbersAreTheEngines` | — | not proven (needs the Shield and a Dolby Vision TV) |
| 4 FFmpeg 9.1 and the library bundle; whole-number file descriptors (NOVA a97ec07 with 1d30a44) | `AboutCreditsTest` | — | not proven (every library is checked byte for byte in the APK; playing is the playback check) |
| 5 slow playback steps traced (NOVA b0a50ab) | — | — | not proven (read in the next diagnostics report) |

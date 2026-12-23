# 0.161 done checklist (BRIEF_FESTIVE_RUN, "Features built ahead")

Each row: item | test | render | status. Built on `claude/features-0161`, one feature after the other; the page sheet
in `docs/design/pages/` is what each was built from, and the render was compared with its approved frame.

## 1. Onboarding (`ONBOARDING.md`, frames `onboarding-v5/tv/`, #103)

| Item | Test | Render | Status |
| --- | --- | --- | --- |
| `01` Welcome stands in place of the hero and rows; nothing pops up over Home | `OnboardingHomeTest.welcomeStandsInPlaceOfTheHeroAndRowsAndNothingPopsUp` | `onboarding-01-welcome` | done |
| `02` Access to your files, three numbered lines; without access every step still goes on | `OnboardingHomeTest.withoutAccessEveryStepStillCarriesOn` | `onboarding-02-access` | done |
| `03` Add your videos: this device, each drive, servers; a drive or folder ticked in the one picker | `OnboardingHomeTest.foldersOnThisDeviceAreTickedInTheOnePicker`, `FoldersPickerTest.theWholeDriveIsFirstAndFocusedAndIsAnAnswerInItself`, `FoldersPickerTest.foldersAreTickedAndAddKeepsThem`, `OnboardingPlacesTest.aServersFoldersAreLookedForWhereItWasSignedInTo` | `onboarding-03-add-videos` | done |
| `04` Languages; Finish starts the scanning, nothing is scanned before it | `OnboardingHomeTest.aFolderChosenIsTickedAndFinishStartsTheScanning`, `OnboardingHomeTest.aLanguageChosenHereIsTicked` | `onboarding-04-languages` | done |
| `05` Finding your videos, until the first title is in | `OnboardingHomeTest.aFolderChosenIsTickedAndFinishStartsTheScanning` | `onboarding-05-finding` | done |
| `06`, `06b` Choose a backup; one copied in appears by itself | `OnboardingHomeTest.aBackupCopiedInAppearsByItselfAndIsRestored`, `OnboardingWordsTest.aBackupsDayIsSaidThePlainWay` | `onboarding-06-choose-backup`, `onboarding-06b-no-backups` | done |
| `07`, `09` In this backup, then Restored with the connections that need signing in | `OnboardingHomeTest.aBackupCopiedInAppearsByItselfAndIsRestored` | `onboarding-07-in-this-backup`, `onboarding-09-restored` | done |
| `08` Restoring, words and a bar | `OnboardingWordsTest.aRestoreSaysWhatItIsDoingAsItGoes` | — | not proven (on the screen for under a second in the test; its words are tested) |
| `10` Add your videos after "Not now" | `OnboardingHomeTest.withoutAccessEveryStepStillCarriesOn` | `onboarding-10-add-videos-no-access` | done |
| Android's own access page opens and comes back to the next step | — | — | not proven (needs the Shield: Android's page isn't in the test) |
| Its part of the diagnostics report | `FeatureReportsTest.settingUpSaysTheWayTakenAndThatItWasFinished`, `FeatureReportsTest.settingUpLeftHalfWaySaysWhere` | — | not proven (words in the report, no picture; tested) |

## 2. Trakt list row (`TRAKT_ROW.md`, frames `trakt-list-row/tv-v4/`, #104)

| Item | Test | Render | Status |
| --- | --- | --- | --- |
| `01` Customise Home offers Add a Trakt list | `TraktListWindowTest.aListChosenIsLookedThroughAndBecomesARowOnHome` | `trakt-01-customise-home` | done |
| `02` One window: Your Lists, Trending on Trakt, Popular on Trakt | `TraktListWindowTest.aListChosenIsLookedThroughAndBecomesARowOnHome`, `TraktListsTest.aGroupsListsSayWhoMadeThemAndHowManyTitles` | `trakt-02-add-a-trakt-list` | done |
| `03` Typing filters the lists; a pasted link finds its list | `TraktListWindowTest.typingFiltersTheListsAndBackKeepsTheWords`, `TraktListWindowTest.aPastedLinkFindsItsOneList` | `trakt-03-typing` | done |
| `03b` Sign in to Trakt in place; tracking stays off | `TraktListWindowTest.signingInHappensInPlaceAndTurnsNothingOn` | `trakt-03b-sign-in-here` | done |
| `04` A list chosen: how much of it is on your services, name, icon, how many | `TraktListWindowTest.aListChosenIsLookedThroughAndBecomesARowOnHome` | `trakt-04-list-chosen` | done |
| `05` The row on Home: only what you can stream and don't have, service logo centred, OK opens its app | `TraktListWindowTest.theRowShowsItsTitlesWithTheirServiceAndOpensThemThere`, `TraktRowsTest.onlyWhatYouCanStreamAndDontHaveInTheListsOrder` | `trakt-05-home-row` | done |
| A long press edits the row and can delete it | `TraktListWindowTest.aLongPressEditsTheRowAndCanDeleteIt` | `trakt-06-edit-row` | done |
| Checked once a day; a failed check keeps the row; an empty row hides | `TraktRowsTest.aRowIsCheckedOnceADayAndAFailedCheckOnceAnHour`, `TraktRowsTest.aCheckThatFailsKeepsTheRowAndWaitsAnHour`, `TraktListWindowTest.aTitleAddedToTheLibraryLeavesTheRowAndAnEmptyRowHides` | — | not proven (a behaviour, no picture; tested) |
| The row is in a backup | `TraktListWindowTest.theRowComesBackFromABackupAsItWas` | — | not proven (a behaviour, no picture; tested) |
| Real lists from Trakt, real services from JustWatch, and opening each app | — | — | not proven (made-up answers in the tests; needs the Shield) |
| Its part of the diagnostics report | `FeatureReportsTest.traktRowsSayHowTheLastCheckEnded`, `FeatureReportsTest.aLastCheckThatFailedIsAFinding` | — | not proven (words in the report, no picture; tested) |

## 3. Supernova screensaver (`SETTINGS.md` › System › Screensaver, frames `screensaver-v2/tv/`, #107)

| Item | Test | Render | Status |
| --- | --- | --- | --- |
| `01` Settings › System › Screensaver: the four rows | `ScreensaverTest.choicesHaveTheirApprovedDefaultsAndSurviveAnythingElse`, `ScreensaverTest.openAndroidSettingsGoesToAndroidsOwnChooser` | `settings-pair-12-system` | done |
| `02` One backdrop at a time, its name, kind and year, and the clock | `ScreensaverViewTest.oneBackdropWithItsNameFactsAndTheClock` | `screensaver-02` | done |
| Every title comes once before any comes again; films, TV or both | `ScreensaverTest.everyTitleComesOnceBeforeAnyComesAgain`, `ScreensaverTest.filmsShowsOrBothWithAPictureOfTheirOwn` | — | not proven (a behaviour, no picture; tested) |
| Android starts it when the TV is idle; any key ends it | `ScreensaverViewTest.androidsServiceShowsItAndAnyKeyEndsIt` | — | not proven (Android's own part needs the Shield) |
| Its settings are in a backup | `SettingsInBackupsTest.everyRowIsInABackupOrOnTheListOfThoseThatArent` | — | not proven (a behaviour, no picture; tested) |
| Its part of the diagnostics report | `FeatureReportsTest.theScreensaverSaysHowLongItRanAndWhatItMissed` | — | not proven (words in the report, no picture; tested) |

## 4. Media Transfers (`TRANSFERS.md`, frames `transfers-v6/tv/`, #106)

**The standby check (brief: before the feature).** Findings, from Android's own rules and the app as it was:

- Nothing in the app kept a long copy going once the TV was off: NOVA's scanner holds only a Wi-Fi lock, and Android
  may put an app that isn't on the screen to sleep, and the processor with it.
- What it takes: a **foreground job** (Android leaves the app alone; its quiet notice is never announced) and a **wake
  lock** (the processor stays on with the screen off). Both start with the first copy and end with the last; the wake
  lock runs out by itself after 15 minutes if the queue ever dies. The permissions were in the app already.
- A server that is away all night doesn't keep the Shield up: the next try is an alarm.
- Android 15 and later allow such a job six hours a day; the Shield is on Android 11, which has no limit.
- **Only the Shield can show it working:** the report says how much was copied "with the TV in standby".

| Item | Test | Render | Status |
| --- | --- | --- | --- |
| `01` Copy to this device, on a network file or folder, saying where and how big | `CopyMenuTest.theItemSaysWhereItGoesAndHowBigItIs`, `CopyMenuTest.itIsNotOfferedForWhatIsHereOrOnItsWay`, `FolderCopyTest.everyVideoInsideHoweverDeepAndNothingElse` | — | not proven (the menu's words are tested; no picture of its own) |
| `02` The notice (Understood first) and the row's "Copying · 3%" | `CopyMenuTest.startingACopySaysSoAndUndoTakesItBack`, `CopyMenuTest.theRowsPillFollowsTheCopy` | `transfers-02-notice` | done |
| `03` Files › Transfers: every section, and the count while something needs your OK | `TransfersTabTest.theTabStandsBetweenLibraryCareAndYourLibraryWithItsCount`, `TransferWordsTest.aWaitingCopySaysWhatItWaitsFor`, `TransferWordsTest.aFinishedCopySaysWhenAndWhatBecameOfTheOriginal` | `transfers-03-tab` | done |
| `03` How copies run and Where copies go | `TransfersTabTest.theSettingsStepWhereTheyStand`, `TransferWordsTest.theSettingsValuesReadPlainly` | `transfers-03-tab` | done |
| `04` Needs your OK: the shortened line, Copy anyway, another folder, Cancel | `TransfersTabTest.aCopyThatNeedsAnOkShortensItsWordsForItsButtons`, `TransfersTest.aBigOverrunWaitsForAnOkAndCopyAnywayGoesAhead`, `TransfersTest.anotherFolderTakesIt` | `transfers-04-needs-your-ok` | done |
| `05` Boost this, Boost all, Stop boost | `TransfersTabTest.boostGoesOnAndOff`, `TransferRulesTest.aBoostRunsFlatOutUnlessSlowedForThisWatch` | `transfers-05-boosted` | done |
| `06` Play during a boost asks once | `CopyMenuTest.playDuringABoostAsksOnceAndPlaysEitherWay`, `TransfersTest.pressingPlayAsksOnlyDuringABoost` | `transfers-06-boost` | done |
| `07` Details › More on a series: Bring new episodes to this device, flips to Stop | `SeriesCopiesTest.theRowIsFirstUnderFilesAndMediaAndSaysWhatItDoes`, `SeriesCopiesTest.itFlipsOnceTheSeriesIsFollowedAndCanBeUndone`, `NewEpisodesTest.onlyEpisodesThatWereNotThereBeforeAreBrought` | `transfers-07-details-more` | done |
| Every copy is checked against the original; one wrong byte is found | `FileCopierTest.aWholeCopyIsTheSameFile`, `FileCopierTest.oneWrongByteIsFound` | — | not proven (a behaviour, no picture; tested) |
| It goes on where it was after a restart, a power cut or a lost connection | `TransfersTest.aDroppedConnectionGoesOnWhereItWas`, `TransfersTest.aPowerCutCostsOnlyThePieceBeingCopied`, `TransfersTest.theQueueComesBackAsItWas` | — | not proven (a behaviour, no picture; tested) |
| Playback and scans come first | `TransfersTest.aScanGoesFirstAndTheCopyGoesOnAfterwards`, `TransfersTest.playbackPausesItWhenTheOwnerChosePause`, `TransferRulesTest.whileYouWatchIsObeyed` | — | not proven (a behaviour, no picture; tested. Whether a slowed copy leaves a big film smooth needs the Shield) |
| The copy is the same title: its match, where you stopped, whether you've watched it | `CopiedTitleTest.aFilmsMatchAndWhereYouStoppedComeAlong`, `CopiedTitleTest.anEpisodeStaysTheSameEpisode` | — | not proven (a behaviour, no picture; tested in the library's real database) |
| Remove the network copy: only when switched on, checked, matched and its subtitles came too | `TransfersTest.theNetworkCopyGoesOnlyWhenAskedCheckedAndMatched`, `TransfersTest.theNetworkCopyStaysWhenItsSubtitlesDidNotCome`, `CopiedTitleTest.aFileWithNoMatchKeepsItsPlaceButIsNotCalledMatched` | — | not proven (a behaviour, no picture; tested) |
| A full or pulled-out drive | `TransfersTest.aFullDriveOffersNoCopyAnyway`, `TransfersTest.aDriveThatIsPulledOutIsWaitedFor` | — | not proven (a behaviour, no picture; tested) |
| Copies go on while the Shield is in standby | — | — | not proven (needs the Shield: start a big copy, switch the TV off, look at Files › Transfers later; the report says how much came across in standby) |
| Real copies from a real share, sign-in and speed | — | — | not proven (pretend servers in the tests; needs the Shield) |
| Its part of the diagnostics report | `FeatureReportsTest.copiesSayWhatCameAcrossHowFastAndWhatHeldThemUp`, `FeatureReportsTest.copiesThatWentWrongAreFindings`, `TransfersTest.theReportIsToldOfPausesAndOfWhatCameAcrossInStandby` | — | not proven (words in the report, no picture; tested) |

## 5. Users and tags (`USERS_TAGS.md`, frames `users-tags-v8/tv/`, #105)

The plan of what is kept where was written first: `docs/0.161/USERS_TAGS_PLAN.md`.

| Item | Test | Render | Status |
| --- | --- | --- | --- |
| `01` The user icon in the top bar and its menu | `UsersAndTagsScreensTest.theIconOpensEveryoneWithATickOnWhoIsWatching` | `people-01-user-switcher` | done |
| `02`, `23` Edit users and tags: Users, Groups, Tags, This Device | `UsersAndTagsScreensTest.everybodyAndEveryTagIsInOnePanel` | `people-23-edit-users-and-tags` | done |
| `03`, `19` Edit a user: Name, Icon, Trakt, Folders | `UsersAndTagsScreensTest.aUsersNameIconFoldersAndTrakt` | `people-03-edit-a-user` | done |
| `03g` Edit Guest: Clear guest at once, with Undo; no Trakt, no Delete | `UsersAndTagsScreensTest.guestCanBeClearedButNotDeleted`, `UserSwitchTest.clearingGuestLeavesEveryoneElseAlone` | `people-03g-guest-cleared` | done |
| `04` Delete a user: Keep first, where the titles go, their tags, a new default user | `UsersAndTagsScreensTest.deletingAlexAsksWhereEverythingGoes`, `PeopleTest.theLastPersonAndGuestStay`, `UserSwitchTest.aDeletedUsersProgressIsGoneAndNoFileIs` | `people-04-delete-a-user` | done |
| `05` Tags on every long-press menu | `PeopleOnPagesTest.everyTitlesMenuHasItsTags`, `PeopleOnPagesTest.homesCardsHaveItToo`, `PeopleOnPagesTest.aTitleMetElsewhereHasTheSameTagsRow`, `Review01572FilesTest.everyFilesActionPressed` | `people-05-long-press` | done |
| `06`, `07` The Tags list ticks at once; New tag inside it | `UsersAndTagsScreensTest.theTagsListTicksAtOnceAndMakesATagInside`, `UsersAndTagsScreensTest.forSeveralTitlesTheListSaysHowMany` | `people-06-tags-list` | done |
| `08` Details' hero shows whose it is and its tags | `PeopleOnPagesTest.detailsShowsWhoseItIsAndItsTags` | — | not proven (the pills are tested; no picture of the whole Details page with them yet) |
| `09` Filters: Off, Hide, Only for each user and tag; the page says what is hidden | `PeopleOnPagesTest.somebodyElsesTitlesLeaveThePageAndFiltersBringThemBack`, `PeopleOnPagesTest.aPageThatIsAllSomebodyElsesSaysSo` | `people-09-filters` | done |
| `10` Library Care › Tags: new titles without a user, Tag them, Show them | `PeopleOnPagesTest.libraryCareListsNewTitlesNobodyHas`, `PeopleOnPagesTest.tagThemTicksTheNewOnesOnTheirPageAndDoneComesBack` | `people-10-library-care` | done |
| `11` Select mode | `PeopleOnPagesTest.severalTitlesAreTickedAndTaggedAtOnce` | `people-11-select-mode` | done |
| `12` Search finds everything and says whose it is | `PeopleOnPagesTest.searchFindsEverythingAndSaysWhoseItIs` | `people-12-search` | done |
| `13` Guest changes nothing: Files, Settings and the locked rows show the notice, which goes by itself | `UsersAndTagsScreensTest.guestIsToldAndNothingChanges`, `UsersAndTagsScreensTest.guestGetsTheNoticeInsteadOfFilesAndSettings`, `PeopleOnPagesTest.guestsMenuSaysWhyNot` | `people-13-guest-notice` | done |
| `14` Watch without Alex? | `PeopleOnPagesTest.aGroupsFilmStartedAloneAsksFirst`, `PeopleOnPagesTest.nothingIsAskedOfAnybodyElse` | `people-14-watch-without` | done |
| `15` Edit a tag: its row on Home, always or in season | `UsersAndTagsScreensTest.aTagsRowOnHomeAndItsSeason`, `PeopleTest.aSeasonMayRunOverNewYear`, `PeopleOnPagesTest.homeShowsTheUsersOwnAndATagsRow` | `people-15-edit-a-tag` | done |
| `16`, `16b`, `16c` Suggested tags, and a new tag made from them, with Undo | `PeopleOnPagesTest.suggestedTagsAreAddedOneByOneOrMade`, `SuggestionsTest.theStrongestReasonIsShownAndASkippedOneNeverComesBack`, `SuggestionsTest.fiveOfAKindOfferANewTag` | `people-16b-new-tag` | done |
| `17` The one icon picker | `UsersAndTagsScreensTest.aUsersNameIconFoldersAndTrakt` | `people-17-icon-picker` | done |
| `18` Onboarding's Who's watching? step | `OnboardingHomeTest.whoIsWatchingIsAnOptionalStep` | `onboarding-18-whos-watching` | done |
| `20`, `21`, `22` Folder rules: choose a folder, its videos follow, Undo; removing one untags nothing | `UsersAndTagsScreensTest.aFoldersVideosBecomeAlexsAtOnceAndUndoTakesThemBack`, `UsersAndTagsScreensTest.takingAFolderOffUntagsNothing`, `PeopleTest.aTitleInTwoRuledFoldersGetsBoth`, `PeopleOnPagesTest.aNewMatchKeepsWhatTheFileWasGivenAndNewVideosFollowTheirFolder` | `people-22-folder-added` | done |
| `24`, `25` Groups: members ticked at once, never fewer than two, never Guest | `UsersAndTagsScreensTest.aGroupsMembersAreTickedAtOnceAndNeverFewerThanTwo`, `UsersAndTagsScreensTest.someoneNewIsNamedFirstThenPutInGroups`, `PeopleTest.aGroupNeedsTwoPeopleAndNeverGuest`, `PeopleTest.deletingAGroupGivesItsTitlesToAllItsMembers` | `people-24-edit-a-group` | done |
| `26`, `27` Suggested tags for many titles at once, shown first | `PeopleOnPagesTest.suggestedTagsAreAddedOneByOneOrMade`, `SuggestionsTest.severalAtOnceTakesTheStrongestAndNeverAddsAUser`, `SuggestionsTest.forTheTickedTitlesANewTagNeedsFiveOfThem` | `people-26-preview` | done |
| Each user sees their own titles and untagged ones; a group its own and untagged ones; Guest everything | `PeopleTest.eachUserSeesTheirOwnTitlesAndUntaggedOnes`, `PeopleTest.aGroupSeesItsOwnTitlesAndUntaggedOnes` | — | not proven (a behaviour, no picture; tested) |
| Progress and watched state per user; what a group finishes counts for each member; what was there already is Me's | `UserSwitchTest.eachUserKeepsTheirOwnPlaceAndWatchedState`, `UserSwitchTest.whatAGroupFinishesCountsForEveryMember`, `UserSwitchTest.whatWasWatchedBeforeUsersArrivedIsMine`, `PeopleTest.whoWatchedEachPlayIsKeptFromTheStart` | — | not proven (a behaviour, no picture; tested in the library's real database) |
| Each user's own settings and Trakt account; opens as the device's default user | `UserSwitchTest.aPersonsOwnSettingsGoWithThemAndTheDevicesStay`, `UserSwitchTest.eachUserHasTheirOwnTraktAccount`, `UserSwitchTest.supernovaOpensAsTheDevicesDefaultUser` | — | not proven (a behaviour, no picture; two real Trakt accounts need the Shield) |
| Part of Backup and Restore; a kept sign-in never reaches a backup or a report | `UserSwitchTest.usersAndTagsComeBackWithWhatEachOfThemWatched`, `UserSwitchTest.withoutTheHistoryEveryoneKeepsWhatTheyWatchedHere`, `UserSwitchTest.aSpoiltBackupChangesNothing`, `UserSwitchTest.aSignInKeptForSomeoneElseNeverReachesAReport` | — | not proven (a behaviour, no picture; tested) |
| Its part of the diagnostics report | `FeatureReportsTest.usersAndTagsSayWhatHappenedAndNeverAName` | — | not proven (words in the report, no picture; tested) |

## 6. Network statistics (`FILES.md` › Your Library, frame `network-stats-v1/tv/01`, #121)

| Item | Test | Render | Status |
| --- | --- | --- | --- |
| How Your Connections Did: a row per connection with its verdict, average speed and reliability; By connection type last | `YourLibraryConnectionsTest.theWeekAsItIsDrawn` | `network-01-how-your-connections-did` | done |
| Nothing measured yet, and logging switched off, are said plainly | `YourLibraryConnectionsTest.nothingMeasuredYetSaysSo`, `YourLibraryConnectionsTest.loggingSwitchedOffIsSaid` | `network-03-nothing-measured` | done |
| The section is read only: Down scrolls past it, the remote stays on the tab | `YourLibraryConnectionsTest.nothingInTheSectionTakesTheRemote` | `network-04-scrolled` | done |
| R300 — By Source uses your own names for connections and drives, not the server's address | `YourLibraryConnectionsTest.bySourceUsesYourOwnNames` | `network-02-by-source` | done |
| The figures are 0.160.4's: seven days, one row per server, nothing the report doesn't measure | `ConnectionFiguresTest` | — | not proven (a behaviour, no picture; tested with made-up reads. Real speeds need the Shield) |

## 7. Supernova on the Shield's home screen (`HOME_SCREEN_ROWS.md`, frames `home-screen-rows-v1/tv/`, #78)

Android's store of home-screen rows is stood in for by a copy that keeps Android's rules (a row stays unseen until
somebody says yes, and it refuses a search with conditions). **How the Shield's own launcher draws it all is for the
Shield to show.**

| Item | Test | Render | Status |
| --- | --- | --- | --- |
| `01` Settings › Library › Shield Home Screen: the four rows; Rows for only with more than one user | `HomeScreenSettingsTest.theSectionBesideItsMockup`, `HomeScreenSettingsTest.withOneUserThereIsNobodyToChoose` | `home-screen-01-settings` | done |
| `02` Rows on the home screen: a switch per Home row, in Home's order | `HomeScreenSettingsTest.thePanelListsHomesRowsInHomesOrder` | `home-screen-02-rows` | done |
| `03` Android asks once; a yes keeps the switch on | `HomeScreenSettingsTest.aYesPutsTheRowOnTheHomeScreen` | `home-screen-03-row-on` | done |
| `03` A no turns the switch off again and says why | `HomeScreenSettingsTest.aNoTurnsTheSwitchOffAgainAndSaysWhy` | `home-screen-04-android-said-no` | done |
| `01` Off takes every row and Play Next entry away; the rows below say what to turn on; on again Android is asked about each | `HomeScreenUpdateTest.switchedOffEverythingGoes`, `HomeScreenSettingsTest.offTheRowsBelowAreQuietAndOnAgainAndroidIsAskedAboutEach` | `home-screen-05-off` | done |
| `04` Artwork with a dark fade baked in: white words readable on the lightest picture | `HomeScreenPicturesTest.whiteWordsAreReadableOnTheLightestPicture`, `HomeScreenPicturesTest.lightAndDarkCardsBesideTheMockup` | `home-screen-06-cards` | done |
| `04` Up to 20 titles a row, in Home's order | `HomeScreenUpdateTest.recentlyAddedIsThereWithTwentyTitlesInHomesOrder`, `HomeScreenUpdateTest.rowsStandInHomesOrderAndTraktListsAreNotAmongThem` | — | not proven (Android draws them; tested) |
| `04` Play Next: over two minutes, under 90%, the next episode of a series; gone when finished, hidden or deleted | `HomeScreenUpdateTest.playNextHoldsTheFilmHalfWayThroughAndTheEpisode`, `HomeScreenUpdateTest.onlyOverTwoMinutesAndUnderNinetyPercent`, `HomeScreenUpdateTest.aTitleThatIsFinishedOrGoneLeavesPlayNext` | — | not proven (Android draws it; tested) |
| `04` OK plays or opens Details, as the row's user; Back leads to the home screen | `HomeScreenOpenTest.playNextCarriesOnWhereYouLeftOff`, `HomeScreenOpenTest.aFilmsTitleOpensItsDetails`, `HomeScreenOpenTest.aShowsTitleOpensTheShowsDetails`, `HomeScreenOpenTest.theRowsOwnUserIsWhoIsWatchingThen`, `HomeScreenOpenTest.backLeadsToTheHomeScreenOnlyFromWhatWasOpenedThere` | — | not proven (tested; how quickly it opens needs the Shield) |
| A title that has gone opens Home, which says so | `HomeScreenOpenTest.aTitleThatHasGoneOpensHomeWhichSaysSo`, `HomeScreenOpenTest.theNoticeComesOnce` | — | not proven (a behaviour, no picture; its test found a show that opened an empty Details page) |
| What a user may not see never gets there; Rows for one user or whoever watched last | `HomeScreenUpdateTest.whatAUserMayNotSeeNeverGetsThere`, `HomeScreenUpdateTest.rowsForOneUserShowTheirsWhileAnotherWatches`, `HomeScreenUpdateTest.whoeverWatchedLastIsWhoTheRowsAreFor` | — | not proven (a behaviour, no picture; tested) |
| A row or title taken off on the Shield stays off | `HomeScreenUpdateTest.aRowTakenOffOnTheShieldTurnsItsSwitchOff`, `HomeScreenUpdateTest.aTitleTakenOutOfPlayNextComesBackOnceWatchedAgain` | — | not proven (a behaviour, no picture; tested) |
| Only what changed is written, and never on the screen's own thread | `HomeScreenStoreTest.onlyWhatChangedIsWritten`, `HomeScreenUpdateTest.aSecondUpdateWritesNothing` | — | not proven (a behaviour, no picture; tested) |
| Another app can neither play a title, nor switch user, nor look through the pictures | `HomeScreenOpenTest.anotherAppCanOnlyOpenSupernova`, `HomeScreenPicturesTest.theHomeScreenReadsItByNameAndNothingElse` | — | not proven (a behaviour, no picture; tested) |
| NOVA's own home-screen rows are deleted, and rows it left behind go | `HomeScreenStoreTest.novasOldRowsGo`, `R19LoaderAuditTest.novasLoadersAreGone` | — | not proven (a behaviour, no picture; tested) |
| The Shield's launcher, Android's question and Play Next, as they really look | — | — | not proven (needs the Shield) |
| Its part of the diagnostics report | `FeatureReportsTest.theHomeScreenSaysWhatIsThereAndWhatAndroidRefused` | — | not proven (words in the report, no picture; tested) |

## 8. Found by the audit's first reading, fixed before signing (R301 to R338, and R356; R326 is in 0.160.6)

Each test failed on the code as it was and passes on the code as it is. Three can't show that, because they ask for
something the old code didn't have: R304's two and R306's. One guards what already worked in tests: R303's
`aQuestionThatIsStillOnItsWayIsNotANo` (the fault needs a device that is slow to show Android's question). The findings are
GitHub issues #134 to #171 and #189, one each.

| Item | Test | Render | Status |
| --- | --- | --- | --- |
| R301, R302, R303 — Home screen rows: a change made while the library is being read gets an update of its own; the panel and Android's question wait for nothing; a slow question isn't a no | `HomeScreenUpdateTest.whatChangesWhileTheLibraryIsBeingReadGetsItsOwnUpdate`, `HomeScreenSettingsTest.nothingHereWaitsForTheLibraryToBeRead`, `HomeScreenSettingsTest.aQuestionThatIsStillOnItsWayIsNotANo` | — | not proven (a behaviour, no picture; tested) |
| R304 — A title without a backdrop shows its poster whole on the home screen; with no network the pictures wait for the next update | `HomeScreenPicturesTest.aTitleWithoutABackdropShowsItsPosterWhole`, `HomeScreenPicturesTest.afterAFewThatCantBeHadTheRestWaitForTheNextUpdate` | — | not proven (a behaviour, no picture; tested) |
| R305 — The network copy goes only while it is still the file that was copied, and its subtitles are here | `NetworkFileTest.aFileThatWasReplacedSinceStays`, `NetworkFileTest.subtitlesThatCameSinceComeAcrossFirst`, `NetworkFileTest.subtitlesThatDifferFromTheOnesHereStay` | — | not proven (a behaviour, no picture; tested) |
| R306 — A power cut right after a copy was named can't lose it | `FileCopierTest.aNameIsWrittenOutToTheDrive` | — | not proven (a behaviour, no picture; tested) |
| R307 — A Pause or Cancel stands whenever it is pressed; a copy that isn't there isn't finished; the newest queue is the one kept | `TransfersTest.aPauseStandsWhateverHappensAtThatMoment`, `TransfersTest.aCopyCancelledAtTheLastMomentNeverCostsTheNetworkCopy`, `TransfersTest.aCopyWhoseDriveIsPulledOutAtTheLastMomentIsNotFinished`, `TransfersTest.whatIsWrittenDownIsTheQueueAsItIsAtThatMoment` | — | not proven (a behaviour, no picture; tested) |
| R308 — A folder of thousands is queued in one go | `TransfersTest.aFolderIsQueuedInOneGo` | — | not proven (a behaviour, no picture; tested) |
| R309 — Unfinished copies nothing knows of are cleared away | `TransfersTest.unfinishedCopiesNothingKnowsOfAreClearedAway` | — | not proven (a behaviour, no picture; tested) |
| R310 — A clock put back keeps no copy waiting | `TransfersTest.aClockPutBackKeepsNoCopyWaiting` | — | not proven (a behaviour, no picture; tested) |
| R311 — A copy that filled the drive says so and gives half a gigabyte back | `TransfersTest.aDriveThatFilledUpSaysSo`, `FileCopierTest.aCopyThatFilledTheDriveGivesSomeRoomBack` | — | not proven (a behaviour, no picture; tested) |
| R312 — Details stays up when somebody else starts watching from it | `PeopleOnPagesTest.detailsStaysUpWhenSomebodyElseIsWatchingAMomentLater` | — | not proven (a behaviour, no picture; tested) |
| R313 — A pop-up for a page that has gone isn't shown, anywhere in the app | `PreviewDialogStackTest.anAnswerForAPageThatHasGoneIsNotShown` | — | not proven (a behaviour, no picture; tested) |
| R314 — A folder rule removed while the library is read gives nothing | `PeopleTest.aRuleRemovedWhileTheLibraryIsReadGivesNothing` | — | not proven (a behaviour, no picture; tested) |
| R315, R322 — With a full drive the app stays open: a switch of user or a tick lasts until it closes | `UserSwitchTest.aFullDriveStillSwitchesForNow`, `PeopleTest.onAFullDeviceAChangeLastsUntilTheAppCloses` | — | not proven (a behaviour, no picture; tested) |
| R316 — Suggested tags for ten thousand titles take moments, not minutes | `SuggestionsTest.tenThousandTitlesAreLookedThroughInMoments`, `SuggestionsTest.aNameWithoutALetterIsOnlyItself` | — | not proven (a behaviour, no picture; tested) |
| R317 — Users and tags: one write for each change, all of it or none | `PeopleTest.aUserWithAThousandTitlesGoesInOneChange`, `PeopleTest.everythingAScanMatchedIsOneChange`, `PeopleTest.aNumberNeverStandsForTwoStates`, `PeopleTest.theFileStaysOpenBetweenChanges` | — | not proven (a behaviour, no picture; tested) |
| R318 — The Trakt sign-in and the OpenSubtitles password are sealed, those from before as well | `SealedLogInsTest.nothingOfASignInCanBeReadInTheSettings`, `SealedLogInsTest.thoseFromBeforeAreSealedAsTheAppStarts`, `UserSwitchTest.aSignInRenewedAsItsUserLeavesIsStillTheirs` | — | not proven (a behaviour, no picture; tested) |
| R319 — A long list of copies shows its first forty and how many more | `TransfersTabTest.aBigFolderShowsItsNextFewAndHowManyMore` | — | not proven (a behaviour, no picture; tested) |
| R320 — A file still being written on its server is left until it stays as it is | `TransfersTest.aFileStillBeingWrittenIsLeftUntilItStaysAsItIs`, `TransferWordsTest.aWaitingCopySaysWhatItWaitsFor` | — | not proven (a behaviour, no picture; tested) |
| R321 — Folders and tags with odd names | `PreviewDialogStackTest.aNameThatBeginsLikeAHeadingIsStillARow`, `FoldersPickerTest.aFolderCalledComingSoonIsAFolderLikeAnyOther`, `UsersAndTagsScreensTest.aTagMadeInTheListIsNoLongerThanOneMadeInSettings`, `SuggestionsTest.anAccentCountsHoweverTheFolderSpellsIt` | — | not proven (a behaviour, no picture; tested) |
| R323 — Setting up goes on when Home was closed half way: a restore cut short, access given meanwhile | `OnboardingHomeTest.aRestoreCutShortByClosingHomeLeadsBackToTheBackups`, `OnboardingHomeTest.accessGivenWhileHomeWasClosedIsNoticed` | — | not proven (a behaviour, no picture; tested) |
| R324 — A Trakt list's day check stops once the connection has gone | `TraktRowsTest.onceTheConnectionHasGoneTheRestAreNotWaitedFor`, `TraktListWindowTest.aListPressedTwiceStillChangesTheRow` | — | not proven (a behaviour, no picture; tested) |
| R325 — The waiting ring turns on every page, and stands still behind another app | `DoubleRingTest.aRingStartedBeforeItsPageIsOnTheScreenTurnsOnceItIs`, `TopBarSignalTest.behindAnotherAppTheRingStandsStill` | — | not proven (a behaviour, no picture; tested) |
| R327 — Every test that is written is run, or the build fails | `tools/test_tests_ran.py`, `OnboardingHomeTest.aBackupCopiedInAppearsByItselfAndIsRestored` | — | not proven (a behaviour, no picture; tested) |
| R328 — Select all counts titles, not cards, and stays quick with ten thousand | `LibrarySelectionTest.twoCardsOfOneTitleAreOneTick`, `LibrarySelectionTest.tenThousandTitlesAreTickedInAMoment` | — | not proven (a behaviour, no picture; tested) |
| R329 — Guest can't have a series copied to this device | `SeriesCopiesTest.guestCannotBringASeriesHere` | — | not proven (a behaviour, no picture; tested) |
| R330 — In Files, only a file matched to a title has Tags | `FileMenuTagsTest.onlyAFileMatchedToATitleHasTags` | — | not proven (a behaviour, no picture; tested) |
| R331 — Empty library pages as approved (LIBRARY.md › Empty pages, `library-pages/34`), and Add your videos leads to Home's own step while setting up | `EmptyLibraryPagesTest.nothingAddedYet`, `EmptyLibraryPagesTest.whileTheFirstScanLooks`, `EmptyLibraryPagesTest.yourOwnPageBeforeItIsSetUp`, `OnboardingHomeTest.addYourVideosOnAnEmptyPageLeadsToTheStep`, `OnboardingHomeTest.addYourVideosAsksForAccessFirst` | `r331-1-no-movies-yet`, `r331-2-finding-your-tv-shows`, `r331-3-make-this-page-your-own` | done |
| R332 — A season's menu: Tags beside More on its page, and the menu on a held OK on its card | `SeasonMenuTest.theSeasonPagesMoreHasTagsForTheWholeShow`, `SeasonMenuTest.holdingOkOnASeasonsCardOpensItsMenu`, `SeasonMenuTest.guestChangesNothingFromEither` | `r332-1-season-more`, `r332-2-season-card-menu` | done |
| R333 — When Trakt ends the sign-in, Supernova's own question box says so and leads to its own sign-in; a Trakt that is only out of order asks nothing | `TraktSignedOutTest.thePageSaysSoAndLeadsToSupernovasOwnSignIn`, `TraktSignedOutTest.notNowIsRespectedForSixHours`, `TraktSignedOutTest.behindAnotherAppNothingIsAsked`, `OldScreensGone0159Test.removedScreensAreNamedNowhere` | `r333-trakt-signed-out` | done |
| R334 — Every way into Supernova from another app has a reason, written down; six without one are closed | `OpenDoorsTest.everyWayInHasAReason`, `OpenDoorsTest.nobodyIsOfferedNovasVideoList`, `OpenDoorsTest.nothingButTheRowsPicturesCanBeRead`, `OpenDoorsTest.aScanIsReportedBySupernovaAlone` | — | not proven (a behaviour, no picture; tested) |
| R335 — Two tests that could fail on a busy machine can't | `R270CardPicturesTest.aCardOnScreenGoesBeforeEverythingLoadedAhead` | — | not proven (a behaviour, no picture; tested) |
| R336 — A clock that starts years behind keeps the week's network figures | `ConnectionFiguresTest.aClockThatStartsYearsBehindKeepsTheWeek` | — | not proven (a behaviour, no picture; tested) |
| R337 — A row, page, favourite or folder called like an address never stops the backup, and the address stays here | `HomeIntentCodecTest.aRowsNameNeverStopsTheBackupAndItsAddressStaysHere`, `PortableCustomPageTest.aPagesNameNeverStopsTheBackup`, `PortableBookmarksTest.aFavouritesNameNeverStopsTheBackup`, `IndexedSourceRecoveryTest.aFoldersNameNeverStopsTheBackup` | — | not proven (a behaviour, no picture; tested) |
| R338 — A file's whole name goes from the diagnostics report, spaces, quotes and all, and so do your own servers' names; the reason stays. The screen goes on naming them | `ShownNameTest.theScreenSaysTheNameYouGave`, `ShownNameTest.neverALogin`, `R33ScanButtonTest.stepsNameTheSourceThenTheFolder`, `DiagnosticRedactorTest.aFilesWholeNameGoesAndTheReasonStays`, `DiagnosticRedactorTest.aPathInQuotesOrBracketsGoesToo`, `DiagnosticRedactorTest.yourOwnServersAreNotNamed`, `DiagnosticRedactorTest.whatOnlyLooksLikeAPathStays`, `DiagnosticRedactorTest.aLongLineOfPathsIsReadOnce` | — | not proven (a behaviour, no picture; tested) |
| R356 — Streaming answers written early are not written again a moment later; the test that failed for it on a slow machine can't | `StreamingSweepCalmTest.aWriteMadeEarlyTakesTheBookedOnesPlace`, `StreamingSweepCalmTest.manyAnswersAreWrittenInOneBatch` | — | not proven (a behaviour, no picture; tested) |

## 9. Found by the deep audit, fixed in 0.161.1 (R339 to R357; R356 is in 0.161)

GitHub issues #172 to #188 and #190, one each. The last column says what each test did on the code before its fix, and
what has not been seen yet: some tests only guard what already worked, and some test a piece that was not there before.

| Item | Test | Render | Status |
| --- | --- | --- | --- |
| R339 — A folder of thousands makes only the rows round the remote; cards too | `R339LongFolderTest.onlyTheRowsAroundTheRemoteAreMade`, `R339LongFolderTest.theFolderPickersPageToo`, `R339LongFolderTest.cardsToo`, `R339LongFolderTest.theLastRowIsTheEnd`, `R339LongFolderTest.backComesOutAtTheFolderItWentInto` | — | not proven (no picture; the first three failed before the fix, the other two guard what already worked) |
| R340 — Home's hero looks ten thousand titles through once, not once for each one watched | `R340BigLibraryTest.tenThousandTitlesAreLookedAtOnce`, `R340BigLibraryTest.begunTitlesAreTheSameAsBefore` | — | not proven (no picture; the old way, put in its place in the same test, took 5 seconds for the films alone, and the limit is one; the second test holds the new answers against the old ones) |
| R341 — The last title of a list done leaves the remote on its tab | `R341EmptiedListTest.theLastOneDoneLeavesTheRemoteOnTheTab` | — | not proven (no picture; failed before the fix) |
| R342 — After a genre, a person or a recent search the remote is on the results | `R342SearchFocusTest.itsResultsHaveTheRemote`, `R342SearchFocusTest.withNothingFoundTheKeyboardHasIt`, `R342SearchFocusTest.aRemoteThatWentToTheKeyboardStaysThere` | — | not proven (no picture; the first two failed before the fix, the third guards what already worked) |
| R343 — Users and tags are read while Supernova starts, not as Home is drawn; a full device still opens | `PeopleTest.aFileThatCannotBeOpenedLeavesMe`, `PeopleTest.readWhileSupernovaStarts` | — | not proven (no picture; the first failed before the fix; the second asks for the reading ahead itself, which was not there before) |
| R344, R345 — In Library Care the remote goes to the next title when one is put right, and a list of thousands stays quick | `R344NextRowTest.theNextTitleHasItOnceOneIsRight`, `R344NextRowTest.aRowThatStaysKeepsItsButton`, `R344NextRowTest.checkMatchesKeepsItWhileItRuns`, `R344NextRowTest.aConnectionTurnedOffKeepsIt`, `R344NextRowTest.backFromFixMatchTheNextTitleHasIt`, `R344NextRowTest.backWithNothingChangedItHasItsButton`, `R344NextRowTest.aListOfThousandsStaysQuick`, `R344NextRowTest.thePageStandsStill` | — | not proven (no picture; all eight failed before the fix) |
| R346 — A hero that has gone from Home is forgotten, whatever it had asked its window for | `R346HeroLetsGoTest.aHeroThatHasGoneIsForgotten`, `SettingsWorkspaceTest.r346AboutIsForgottenOnceLeft`, `WhileOnScreenTest.aViewIsToldOfEachPictureOnlyWhileItIsThere`, `WhileOnScreenTest.aViewThatLeavesBeforeItsPictureIsForgotten`, `WhileOnScreenTest.layoutsAndTheFocusToo` | — | not proven (no picture; the first two failed before the fix, the others test the new piece itself. On the emulator Home stood at 129 views through a whole hour; before, it went from 749 to 3,693 in half of one) |
| R347 — A scan ends its own thread, and an odd DVD line no longer keeps one going (MediaLib `ScanThreadsTest`) | — | — | not proven (tested in the library itself, where its tests failed before the fix, one of them by never ending; none of these threads is among those that grew in the four hours on the emulator) |
| R348 — The threads the film's sound used sign off as they end (engine `test_audiotrack_thread_detach.py`) | — | — | not proven (tested in the engine itself, where fifty films left fifty threads before the fix; none of these is among the threads that grew in the four hours on the emulator) |
| R349 — A corrected match keeps whose the title is, and its tags, one title or a whole show | `R349RematchTest.fixMatchKeepsWhoseTheFilmIsAndItsTags`, `R349RematchTest.theOldTitleKeepsItsOwnWhileAnotherFileHasIt`, `R349RematchTest.aWholeShowTakesThemAlongToo`, `R349RematchTest.acceptAllAndItsUndo`, `R349RematchTest.aTitleTakenOffAFoldersUserByHandStaysOffUnderItsNewName`, `R349RematchTest.puttingTheMatchBackPutsThemBack`, `R349RematchTest.aTitleTheLibraryAlreadyHasKeepsItsOwn`, `R349RematchTest.everyWayOfChangingAMatchHandsItOn` | — | not proven (no picture; the first five failed with the fix switched off, the others passed there too and guard it) |
| R350 — Fix match finds a title with a letter wrong, and takes a TVDB or Trakt number | `R350MeantTitleTest.aFilmOneLetterOutIsFound`, `R350MeantTitleTest.aShowOneLetterOutIsFound`, `R350MeantTitleTest.theYearTypedWithItStays`, `R350MeantTitleTest.anEpisodesFileKeepsItsNumbers`, `R350MeantTitleTest.whatIsFoundAsTypedIsNeverSecondGuessed`, `R350MeantTitleTest.nothingCloseStaysNothing`, `R350MeantTitleTest.withoutAConnectionItSaysSo`, `R350MeantTitleTest.aTvdbNumberFindsItsTitle` | — | not proven (the first four failed before the fix; the numbers test was not seen to fail. All of it against a stand-in for TMDB: the real one cannot be reached from where this was written, so a real mistyped title is still to be tried) |
| R351 — A copy sent to another folder is moved there, never copied twice | `TransfersTest.aCopySentElsewhereKeepsTheListOfItsPieces`, `TransfersTest.aCopyThatWentOnByItselfStillGoesWhereItIsSent`, `TransfersTest.oneThatIsAllThereAlreadyStaysWhereItIs`, `TransfersTest.sentAwayAndBackAgainItIsStillWhole`, `TransfersTest.whatIsLeftOnADriveThatIsAwayGoesOnceItIsBack`, `TransfersTest.anotherFolderTakesIt` | — | not proven (no picture; the first five failed before the fix; the last is the older test that found it, by failing now and then) |
| R352 — The ring in the centre while the film waits: for a jump, its connection, or more of the film | `R352PlayerWaitsTest.aSeekThatTakesItsTimeShowsTheRingUntilItsPictureIsThere`, `R352PlayerWaitsTest.aBrokenConnectionCountsAsOneStopWithItsRing`, `R352PlayerWaitsTest.theRingGoesWithTheFilm`, `P64ControlsTest.theRingTurnsInTheCentreWhileTheFilmWaits`, `R352PlayerWaitsTest.aPausedFilmIsLeftAlone`, `PlaybackWaitTest.aQuickSeekShowsNothing`, `PlaybackWaitTest.aPausedFilmsMissingPictureDoesNotTurnForEver` | `r352-player-waiting` | not proven (drawn and tested; the first three failed with the fix switched off, the others test the new piece itself. Not yet seen over a really slow line) |
| R353 — A film that stops to fill up is counted, once, in How Your Connections Did and in the report | `R352PlayerWaitsTest.aFilmThatRanOutIsShownAndCountedOnce`, `PlaybackWaitTest.aFilmWithNothingLeftToPlayStopsToFillUp`, `PlaybackWaitTest.aLongStillPictureIsNotAStop` | — | not proven (the first failed with the fix switched off, the others test the new piece itself. Not yet seen over a really slow line) |
| R354 — Signing out of OpenSubtitles ends the sign-in there too, and forgets the name, the password and the figures | `R354SignOutTest.openSubtitlesIsToldAndTheAccountIsForgotten`, `R354SignOutTest.theAccountGoesAlsoWhenOpenSubtitlesCannotBeReached`, `R354SignOutTest.nobodyIsToldWhenNobodyWasSignedIn` | — | not proven (no picture; the first two failed before the fix. Against a stand-in for OpenSubtitles, not the real one) |
| R355 — Still watching? starts its time again at any press, and says why it asks | `R355StillWatchingTest.anyPressStartsTheTimeAgain`, `R355StillWatchingTest.playAndPauseFromElsewhereCountAsPresses`, `R355StillWatchingTest.aFilmWithTheEpisodesChoiceAsksAfterThreeHours`, `R355StillWatchingTest.episodesAreStillCounted`, `PlayerStillWatchingTest.theCardSaysHowLongNothingWasPressed` | — | not proven (no picture; the first three failed before the fix; the fourth guards what already worked, the last tests the new words) |
| R357 — A film that ends lets go of the surface its subtitles were drawn on (engine `jni_listener_test.c`, runs 5 to 7) | — | — | not proven (tested in the engine itself, where three checks failed before the fix; still to be seen in a long run on the emulator) |

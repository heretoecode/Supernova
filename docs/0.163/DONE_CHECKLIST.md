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
| #380 two OpenSSL fixes | — | — | waits for the next engine build, as the issue says |
| #381 two log lines that lost their details, two dead pieces | health check 76 | — | fixed (no picture) |
| #382 the tab row stands 12 px higher than the rule | — | — | for the owner to decide |
| #383 Search said nothing matches "the" | `Review0158cSearchTest.theAloneIsNotYetASearch` | `search-the-alone` | done |
| #384 one new video could wait for its details | in the library itself: `NewVideoIsNoticedTest.oneNoticeIsEnough` | — | fixed (no picture) |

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

## Health checks

Nothing run yet.

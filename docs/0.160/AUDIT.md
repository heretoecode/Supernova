# 0.160.1: the code audit, area by area

`docs/0.159/BRIEF_FESTIVE_RUN.md`, step 4. Every fault below was **proven first**: its test was run against the old code
and failed, and passes now. "Fixed" says what changes for you. The checklist used for every area: what happens when the
thing is missing, empty, slow, gone half-way, or asked twice at once; does anything stay open or keep listening; does
anything guess when it should say it doesn't know; can anything touch a media file that shouldn't.

## 1. Database and Continue Watching

| | Fault | Now | Test |
| --- | --- | --- | --- |
| A1 | When one episode was missing from the drive, "next episode" stopped there, even with the rest of the season present | It goes on to the next episode you have | `A1LibraryDatabaseTest.aMissingEpisodeDoesNotSkipTheRestOfTheSeason` |
| A2 | "Reset watch status" on the episode just finished left Continue Watching on the one after it | The reset episode is up next again; a whole reset season starts afresh | `Preview41ProgressTest.aResetEpisodeIsUpNextAgain` |
| A3 | Deleting an episode could also delete the season's or show's shared poster and information files beside the videos: hidden and watched episodes weren't counted as still there | They go only with the very last file; when the library can't say, they stay | `A1LibraryDatabaseTest.theSeasonIsOnlyEmptyWhenNothingAtAllIsLeft`, `A1LibraryDatabaseTest.deletingAsksForEveryFile` |
| A4 | Two library changes at the same moment could be counted as one, so a page could miss a refresh | Each is counted | `A1LibraryDatabaseTest.changesAtTheSameMomentAreAllCounted` |
| A5 | Air dates read by two scans at once could swap or break (one shared date reader) | Each reads its own | `A1LibraryDatabaseTest.airDatesReadTogetherDoNotMix` |
| A6 | Folders with `_` or `%` in their names were matched as wildcards: removing or skipping one could take a similarly named one with it | Only the folder itself | `A1FolderNamesTest.removingAFolderRemovesOnlyThatFolder`, `A1FolderNamesTest.aSkippedFolderIsSkippedWhateverItsName` |
| A7 | A resume file with an unexpected name stopped the reading of the rest | It is ignored | `A1FolderNamesTest.anOddResumeFileIsIgnored` |

## 2. Network shares

| | Fault | Now | Test |
| --- | --- | --- | --- |
| A8 | Opening a film from a web server that accepts the connection and then says nothing could wait without end while looking for subtitles beside it | 3 seconds, then no more questions to that server | `A2NetworkTest.aSilentWebServerDoesNotHoldThePlayerUp` |
| A9 | **A WebDAV server that answered "empty" (its drive not mounted) was believed: every title from it left the library** | Nothing found where the library knows videos counts as "missing", never as "deleted"; the titles come back with the drive | `WebdavReconciliationSelectionTest.aSourceThatComesBackEmptyLosesNothing` |
| A10 | One folder whose answer couldn't be read ended the whole scan | That folder is noted as failed; the scan carries on | `A4ShareDropsTest.anUnreadableFolderIsOnlyItsOwnFailure` |
| A11 | A share dropping while a subtitle search read the file left the file open on the server | It is always closed | `A2NetworkTest.aShareDroppingMidReadLeavesNothingOpen` |

## 3. Player and engine

| | Fault | Now | Test |
| --- | --- | --- | --- |
| A12 | After playing a video that wasn't in the library yet, the closed player kept listening to the library, once more for each such video | It stops when it closes | `A3PlayerTest.aClosedPlayerStopsListeningToTheLibrary` |

## 4. Pictures and memory

Nothing found. Checked: every picture is decoded to the size it is shown at; the caches give memory back when Android
asks; pages let go of their pictures when they close.

## 5. Focus and navigation

| | Fault | Now | Test |
| --- | --- | --- | --- |
| A13 | Pressing Home (or the TV sleeping) while a whole show's new match was saving cancelled the save half-way, and the page came back stuck behind its "saving" panel | The save finishes; the page closes by itself on return | `A5FixMatchShowTest.leavingWhileAShowSavesDoesNotTrapThePage` |

## 6. TMDB's answers (garbage data)

| | Fault | Now | Test |
| --- | --- | --- | --- |
| A14 | One search hit without a name lost the whole search, the right title included | The good hits stay | `A6GarbageDataTest.aShowSearchKeepsItsGoodHits`, `A6GarbageDataTest.aFilmSearchKeepsItsGoodHits` |
| A15 | A title without a score, genres, networks or artwork, or with a crew member without a job, was "no match" | It is matched with what TMDB has | `A6GarbageDataTest.aBareShowIsStillAMatch`, `A6GarbageDataTest.aFilmWithoutArtworkIsStillAMatch` |
| A16 | One half-filled episode lost every episode of its season | Only that episode has gaps | `A6GarbageDataTest.aHalfFilledEpisodeDoesNotLoseTheSeason` |

Broken file names (all symbols, empty, half a pattern, wrong characters, as long as a drive allows) were already read
without a fault: `A6GarbageDataTest.brokenFileNamesAreRead` keeps it so.

## Looked at and left

- **Continue Watching drops a show whose half-watched episode's file was deleted.** Nothing left to resume; the show is
  still on TV Shows. See the judgement calls.
- **The old TV menu cards and the old preference list** still exist behind the player's and Settings' new panels: they
  hold the values the panels show. Replacing them is a rewrite, not a clean-up.

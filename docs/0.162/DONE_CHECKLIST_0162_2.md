# 0.162.2 done checklist (BRIEF_0162_2: the audit's check 14, second opinion)

**Progress:** found 19 · fixed 19, and #343 from the audit's speed check · in a signed build 19 · for the owner to decide 0 · didn't survive a check 2.

On waking: `git pull`, check any GitHub run named under "Runs", carry on from the first area or step not done.

## Scope (`71a69bf14`, 0.159.4 signed → `420e14896`, 0.162.1 signed)

2,258 files, 145,567 lines added and 246,801 removed; of that, the app's own Java is 689 files, 53,405 added and 50,257
removed. The rest is pictures, tests, documents and start-up profiles.

| Order | Area | Lines added | Read |
| --- | --- | --- | --- |
| S | Security: passwords and keys, connections, files from outside, the report, ways in, the public repository | across all | read |
| 1 | Scanning and the library database (`aos-MediaLib`, `2bdae3f..c801497`) | 3,959 (2,100 not tests) | read |
| 2 | Transfers and copies (`transfers/`) | 4,492 | read |
| 3 | Connections (`library/filecore`, `cad819f24..bc4a9e54d`; the connection form) | 3,581 (1,000 not tests) + 1,100 | read |
| 4 | Backup and restore (`utils/backup`, `RestoreJournal`, onboarding's restore, users' backup) | 1,800 | read |
| 5 | The player and the engine's glue (`player/`, `utils/` subtitles; `library/avos`, `9ecdde480..f5fe70405`) | 3,900 + 791 | read |
| 6 | Diagnostics (`diagnostics/`) | 4,497 | read |
| 7 | Users, tags, suggestions, Trakt lists (`people/`) | 4,060 | read |
| 8 | The Shield's home screen, screensaver, streaming | 3,150 | read |
| 9 | Pages (`leanback/…`): first lightly, then in full (see "Full depth") | 27,000 | read twice |

## Findings

"done" names a test that failed before the fix and passes after, and a picture. "fixed (no picture)" is the same proof for
something that can't be seen on a screen. "not proven" says what was tried.

| Item | Test | Render | Status |
| --- | --- | --- | --- |
| #344 one link the server won't follow hides its whole folder (SFTP) | in the library itself: `SftpShareTest.aLinkTheServerRefusesToFollowHidesNothingElse`, `SshjShareTest` | — | fixed (no picture) |
| #345 a moved copy can overwrite one given the same name at that moment (Transfers) | `TransfersTest.aMovedCopyWaitsWhileAnotherIsGivenItsName` | — | fixed (no picture) |
| #346 'Remember password' switched off left the old password saved | `RememberPasswordTest` | — | fixed (no picture) |
| #347 the head start for Play opened a connection Play doesn't use (SFTP) | `ConnectionAheadTest.aServerOnTheNewerMethodIsOpenedToo`; in the library itself, `SftpShareTest.theConnectionOpenedAheadIsTheOneThatIsUsed` | — | fixed (no picture; the time saved can only be felt on the Shield) |
| #348 an FTPS server with port 21 typed in counted as another server | `P2ConnectionIdentityTest` | — | fixed (no picture) |
| #349 removing a connection keeps its saved password | `RemovedConnectionLoginTest`; in the library itself, `NetworkCredentialsDatabaseLookupTest.whatIsForgottenIsGoneFromTheDiskAndFromMemory` | — | fixed (no picture) |
| #350 deleting the group this device opens as signed the first user out of Trakt | `UserSwitchTest.deletingTheGroupThisDeviceOpensAsLeavesMySettingsAlone` | — | fixed (no picture) |
| #351 the report could name one of your servers in some failures | `DiagnosticRedactorTest.aServerIsNotNamedHoweverTheFailureSaysIt` | — | fixed (no picture) |
| #352 the diagnostics report could spell out what was typed, a password included | `TypedKeysTest` | — | fixed (no picture) |
| #353 a title taken out of Play Next, then watched again, stayed out | `HomeScreenUpdateTest.aTitleWatchedStraightAfterItWasTakenOutComesBackToo` | — | fixed (no picture) |
| #354 Signing in to Trakt from Add a Trakt list while lists were still arriving ended the app | `TraktListWindowTest.listsThatArriveWhileTheCodeIsShownJoinIt` | — | fixed (no picture) |
| #355 A Trakt list search tried again kept saying "0 Lists Match" | `TraktListWindowTest.aSearchTriedAgainCountsWhatItFound` | — | fixed (no picture) |
| #356 Pulling a USB drive out while onboarding asked which one ended the app | `OnboardingHomeTest.aDrivePulledOutWhileAskedWhichDriveIsNotTheEnd` | — | fixed (no picture) |
| #343 a very big library held the screen while its pages were sorted | `BigLibraryPageTest` | — | fixed (no picture: only a library of over a thousand titles shows it, for a moment) |
| #357 a new tag could take a deleted tag's number, and what went with it | `PeopleTest.aDeletedTagsNumberIsNeverUsedAgain` | — | fixed (no picture) |
| #358 one folder left out, further in, took its neighbours out too | `FoldersPickerTest.oneFolderLeftOutFurtherInKeepsTheOthersOnEveryLevel` | — | fixed (no picture) |
| #359 the button under the remote changed when another copy moved on (Transfers) | `TransfersTabTest.theChosenButtonStaysWhenAnotherCopyMovesOn` | — | fixed (no picture) |
| #360 Scan one source stopped saying which sources wait | `FilesScanWordsTest` | — | fixed (no picture) |
| #361 Undo of a suggested tag could delete a tag made by hand | `PeopleTest.undoingASuggestedTagLeavesOneMadeByHand`, `SuggestionsTest.aSuggestedTagMadeByHandMeanwhileIsNotTheirsToTakeBack` | — | fixed (no picture) |
| #362 a connection moved to another server left the old server's password saved | `RemovedConnectionLoginTest.aConnectionMovedToAnotherServerTakesItAlong` | — | fixed (no picture) |

## Full depth

The owner asked for the pages again, line by line (31 Dec). Every changed line of `leanback/…` has now been read in full:

| Pages | Found |
| --- | --- |
| Files, Library Care, Transfers, connections (`files`, `filebrowsing`) | #358, #359, #360, #362 |
| Users and tags, suggestions, Trakt lists (`people`, `trakt`, and `people/` itself) | #361 |
| Details, seasons, episodes (`details`, `tvshow`, `movies`, `animes`) | none |
| Home, library pages, menus, notices, Trakt row (the shared page code) | none |
| Settings, search, Fix match, onboarding (`settings`, `search`, `scrapping`, `onboarding`) | none more |
| The Shield's home screen, screensaver, small parts (`homescreen`, `screensaver`, `presenter`, `overlay`, `adapter`) | none more |

## Looked at and not a fault

(what seemed wrong and didn't survive a check, so nobody chases it twice)

- **A UPnP media server that is off ends the app** (`UpnpProxy`, `StreamUriFinder`). The failure is told on a thread
  without a looper only when the finder is given a context; the proxy never gives it one, so its answers always come on
  the proxy's own looper.
- **Undo pressed after its user or tag has been deleted ends the app** (the folder rules' notice). The notice has the
  remote to itself while it is up, so nothing can be deleted behind it.
- **An episode whose hand-picked copy is on a server that is off can't be played** (`PreviewEpisodeMenu.playChoosing`
  plays straight away when only one copy can be reached). The copy picked by hand only counts while it can be reached
  (`PreviewVariants.manuallySelected`), so the other one plays.
- **#322, the grey second line on a focused Settings row** (the proof gap). `FocusedRowInkTest.theSecondLineIsInkToo`
  now reads the drawn pixels of a Playback row, a Subtitles row and a Backup row: title and second line both reach the
  ink `#0B0D12`; every other row on those tabs has the ink too. Nothing to fix; the owner's Hold-Home screenshot decides.

## Runs

- Conformance 53027263145 (source `df87e0076`): replaced by the next one when #357 was found.
- The last pages, about 8,000 lines, were read after the first conformance had started; #357 came from them.
- Conformance 53028092710 (source `58de20c03`): stopped, the owner added to the run (BRIEF_0162_2 › Added by the owner).
- Conformance 53034597563 (source `84fa8f0ac`): red, two things, both put right:
  - lint: #351's own fix used `String.chars()`, which Android 6 hasn't got; written without it;
  - `R18LibraryOnceTest.fivePagesInARowMakeOneLibraryRead` read twice: its set-up empties the kept library, which tells of
    a change a moment later from another thread, and on the busy machine that came between two pages. Reading again is
    right then; the test now waits for it first. Shown by making that change late: the old test fails with the same
    words, the new one passes. Nothing in the app changed for it.
  Every page picture was as approved in that run.
- Conformance 53044139797 (source `b016ecdf6`): red, one test; lint clean, 189 of 189 pictures as approved.
  `WhereWasITest.leftInTheBarItIsOnThatPagesWord` looked where the remote was before the library had been read, while the
  start-up picture still hid the page. The app puts it right as soon as the library is there (watched, with the read made
  three seconds late: the old test fails with the same words, the new one passes). The test now waits for the picture to go.
- Conformance 53053120410 (source `e5847fd98`): red, one test of 3,228; lint clean, every page picture as approved.
  `DiagnosticRedactorTest.aLongLineOfPathsIsReadOnce` ran out of its 5 seconds. It took 3.5 of them on GitHub in 0.162.1
  too, so it was timing the machine. The report's clean-up itself takes twice as long for twice the text, as it should.
  The test now compares one long line with the same words in sixty short ones, in time worked: about 1 on today's code;
  on the code before 0.162.1's fix it was 6 to 37, and the new test fails there. Nothing in the app changed for it.
- **Conformance 53062995408 (source `fded9e2a3`): green.** Every test passed, lint and ratchets within their counts, 189 of 189
  pictures as approved.
- **Signed by run 53070670556** from it; only documents had changed in between. Artifact `supernova-0157-signed-qa`.

## Steps

| Step | State |
| --- | --- |
| Scope written | finished |
| Security review | finished, by hand over the real range: the skill compares with `main`, which holds 0.162.1 already |
| Code review, risky areas (1 to 6) | finished |
| Code review, the rest (7 to 9) | finished |
| #322's proof gap | finished |
| Version 0.162.2 (code 1623), release notes, What's New | finished |
| Added A: #349, a removed connection's password | finished |
| Added B: #343, library pages off the screen's thread | finished |
| Added C: the pages in full depth (see "Full depth") | finished |
| Conformance, after A to C | finished (green at the fourth; three reds, see "Runs") |
| Signed | finished |
| `main`, README, issues, walkthrough addendum, DEEP_AUDIT, final report | finished |

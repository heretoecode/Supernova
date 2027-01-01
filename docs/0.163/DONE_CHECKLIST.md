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

## Features

| Item | Test | Render | Status |
| --- | --- | --- | --- |
| #363 Connections: Seerr, Sonarr and Radarr in Settings › Services | `ServerClientTest`, `ServerPanelTest`, `SettingsInBackupsTest` | `requests-settings-connected`, `requests-settings-sonarr-radarr`, `requests-seerr-panel`, `requests-seerr-request-as`, `requests-seerr-disconnect` | done |

## Health checks

Nothing run yet.

# 0.158.20 (BRIEF_0158_E): judgement calls

Made unattended under CLAUDE.md › Working unattended (no questions asked). Each can be changed; say which.

| # | Item | Call | Why |
| --- | --- | --- | --- |
| J1 | R13 Files lag | The "looks mismatched" answer is kept per title in memory and in the library, worked out off the main thread; a title is checked again only when its match or name changes. | Once per title is all the check needs; the main thread never waits for it. |
| J2 | P96 scan rest | One rest for every automatic scan: none starts within six hours of the last scan starting, whichever source or part of the app asks; a scan you start yourself never waits. | Simpler and quieter than a clock per source; a press is the owner's choice. |
| J3 | P96 quiet | Local changes start a scan only after 30 s with no further change; anything under Download › Supernova (backups, diagnostics) and files that aren't video start none. | Downloads finishing in bursts made one scan per file. |
| J4 | P97 dots | The hero dots wrap round from the last back to the first, and the pill moves with them. | Matches the carousel itself. |
| J5 | R14 tidy-up | A record that couldn't be listed just now is tidied only if no title was ever stored under it; an empty one once its titles have moved. | A server asleep for a moment must never lose a folder that held titles. |
| J6 | R14 found by name | When the stored size is unknown or out of date, a title is found by its release name alone, but only when exactly one file of that name exists on the connection. | Release names are unique on a seedbox; two of the same name stay for Missing files rather than risk a wrong link. |
| J7 | R14 nested records | A folder record inside another of the same connection is merged into the outer one, and only when the outer one answered. | The outer folder already covers it. |
| J8 | P96 ignored files | Files ending .srt, .ass, .ssa, .sub, .idx, .vtt, .zip, .txt, .json, .log, .jpg, .jpeg, .png or .nfo, and any file whose type is known and isn't video, start no scan. | The files written beside videos. |
| J9 | P98 Restore | Each backup's second line says "Everything", "Settings only" or "Some things"; its size under 1 MB is in KB, from 1 MB with one decimal. The list floats level with its row. | The brief's two lines, in plain words. |
| J10 | §1.7 folders | Folders of the same name in one list show their path in their second line. | Otherwise two "media" folders look the same. |
| J11 | P55 Home | The return to Home after 30 minutes away also applies while Android kept the app running in the background, but only to the main screen (not the player or a pop-up). | The owner sees the main screen when coming back; the player stays where it was. |
| J12 | P78 count | "Looking through 2,155 titles" counts films and shows (a show once, not each episode). | That is what Search looks through. |
| J13 | P85 | Not fixed: the cause isn't found. The player's stop and finish events now say who closed it, so the next diagnostics report names the cause. | Better a clear next step than a guess that might stop the wrong thing. |
| J14 | P64 sizes | The control row is 40 dp high with 26 dp (52 px at 1080p) boxes; the Pause box and the Settings box follow the mock-up's spacing. | Measured from mock-up 01. |
| J15 | P68 shadow | The Playback Settings shadow is 18 px at 1080p, black at 60 %; the outline 1 px white at 70 %. | Shows on a dark scene without looking heavy. |
| J16 | P87 sentence case | Words that are all capitals (SDH, HDR) stay as they are. | They are names, not words. |
| J17 | P69 no counts | Download counts and the Forced pill are not shown: OpenSubtitles' results as the app receives them carry neither. | Nothing invented (no placeholder numbers). |
| J18 | P69 OK | OK downloads straight away; the old review dialog (file name, language, source) is gone. The release name on the focused row says the same. | The mock-up shows no second step. |
| J19 | P69 Search row | The "Search for subtitles…" row is gone; the Language stepper takes its place and steps through the languages the results hold, then "All languages". The first result of a language is its Best match. | The mock-up's top row; results arrive ranked. |
| J20 | P69 place | The list opens over Playback Settings, its right edge level with the panel's, about a quarter of the way down, 1042 px wide at 1080p. | Measured from mock-up 04. |
| J21 | §1.9 folder | Diagnostics reports go to Download › Supernova › Diagnostics; older reports stay where they were. | Moving old files needs Android's permission each time. |

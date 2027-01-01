# The test expansion: checklist

The brief is `TEST_EXPANSION_BRIEF.md`; every check's place, time and needs are in `tools/health/plan.py`. **Reports only:
no check changes the app.** "Written, not run yet" means the check stands in `tools/health/checks/` and its own tests
pass, but no emulator has seen it: expect its first run to find faults in the check as well as in the app.

**Progress:** 80 of 80 written, 73 of 80 run on the signed 0.162.2 (2, 3, 4, 5, 6, 7, 9, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20, 21, 22, 23, 24, 25, 26, 27, 29, 30, 31, 32, 34, 35, 36, 37, 38, 39, 40, 41, 42, 43, 44, 45, 46, 47, 48, 49, 50, 51, 52, 53, 54, 55, 56, 57, 58, 59, 60, 61, 62, 63, 64, 65, 66, 68, 69, 70, 72, 73, 74, 75, 76, 77, 78, 79).

| Check | Tier | State | What it does, and what it found |
| --- | --- | --- | --- |
| 1 Every setting | 1 | written, not run yet | Every row of all six tabs, read from the app's own list: switches, steppers and panels through their values, each kept by the app and put back; four settings' effects looked at; the player's twelve in pairs with a film playing. Three machines. |
| 2 Every action on every page sheet | 1 | run on 0.162.2 | Everything on every place pressed, long-pressed, and every menu row too; then laid beside the page sheets' own tables. No old NOVA or Android screen, no foreign keyboard, Back returns. Three machines. **Ran:** over 700 presses over three machines: no old screen, no foreign keyboard, and Back returns every time; no new fault. |
| 3 Every screen beside its approved picture | 2 | run on 0.162.2 | Beside its approved mock-up each page is scored and kept side by side for eyes; beside its own last run every element is compared exactly (place, size, icon, letters), for the library never changes. **Ran:** every place measured and scored beside its approved picture: none is unlike it. Compared with the last run from the next one on. |
| 4 Every piece of text | 2 | run on 0.162.2 | Every text on every place, scrolled down three times, and on everything that opens: cut words, null, %s, resource names, program words, 1 films, words on top of words. A title of a hundred letters is always in the library. **Ran:** every text on every page: one cut line (#387). |
| 5 Icons and menus | 2 | run on 0.162.2 | Every menu: an icon each, no two alike, the tick on the right, nothing cut, no wider than its longest row; and an icon on every tab and Settings row. **Ran:** every menu's icons, ticks and widths: no faults of the app. |
| 6 Every remote button | 2 | run on 0.162.2 | Eleven buttons (Menu, play/pause, fast-forward, rewind, stop, next, previous, held OK, held arrows, Back) on each kind of thing on every place. Three machines. **Ran:** eleven buttons everywhere: no faults of the app (Back from a Details page opened from outside goes back outside, as it should). |
| 7 Every pop-up | 2 | run on 0.162.2 | Everything that opens over any place: one Back closes it and nothing else, and the remote is where it came from. **Ran:** 93 titles gone through; nothing but what #384 already says |
| 8 Every text box | 2 | written, not run yet | Seven boxes (Search, Fix match, a page's name, the OMDb key, a connection's address, a new user, a new tag), each with thirteen kinds of words, emoji, Arabic, blanks and a thousand letters among them; and typed on the app's own keyboard. |
| 9 Every Undo | 2 | run on 0.162.2 | Every row that acts at once is looked up in every menu; the notice comes, stands about six seconds, and Undo brings the page, the library and the settings back. **Ran:** Undo brings the page, the library and the settings back every time; the notice comes wherever the rules ask for it. |
| 10 What's New | 2 | run on 0.162.2 | About's version, What's New and all earlier versions read on the screen from top to foot and laid beside the release history file. **Ran:** every line of What's New and the earlier versions, more than 9,000, stands on the screen as the release history has it. |
| 11 Focus | 1 | run on 0.162.2 | On every place 45 presses chosen by the seed; after each the page is read (something under the remote, on the screen, one white box, the open tab still marked), and the app keeps its own diary of moments without focus. Two machines. **Ran:** 33 places, 45 presses on each: the focus was never lost and never went to the top bar unasked. |
| 12 Back from any depth | 3 | run on 0.162.2 | From every place until the app lets go, each press seen to do something; then films opened from one another, five deep, and the same way back. **Ran:** 39 titles; nothing but what #384 already says |
| 13 Ways in from outside | 3 | run on 0.162.2 | A file by path, content address and http, with the app closed, open and playing; the assistant's search; every card on Android TV's home screen; six kinds of nonsense. **Ran:** eighteen ways in, a film with a place to start at included: each lands where it should. Nothing found; the emulator's home screen asked for no cards. |
| 14 Held and rapid presses | 3 | run on 0.162.2 | OK five times in one breath, and held, on what opens something in every place; bursts of arrows, Back, Menu and OK. **Ran:** OK struck quickly opens Details more than once from Home and More Like This (R479); the Filters doubles are by design |
| 15 Video formats | 2 | run on 0.162.2 | Forty made-up films (every coding, packing, frame rate, interlaced, uneven, odd and stretched shapes), each looked at: colours, shape, movement, time, length and end. VC-1 can't be made by ffmpeg. Two machines. **Ran:** Theora #397; the stills are the emulator's own; VC-1 can't be made, 4K can't be decoded there |
| 16 Audio formats | 2 | run on 0.162.2 | Eight tracks in one film chosen there and back while it plays, eleven ways alone, five delays, no sound at all; Android's own meter says whether anything is heard. **Ran:** 23 sounds and delays through the speaker: every format plays, every change of track keeps its time. Nothing found. |
| 17 Subtitles | 2 | run on 0.162.2 | Inside: SRT, ASS, Blu-ray and DVD pictures, forced. Beside the film: thirteen kinds of words and encodings and six broken files. Lines, place and end are read off the screen. **Ran:** SRT, ASS and Blu-ray pictures, inside and beside the film, show where they belong; broken files do no harm. DVD pictures come out black (#412). A line that is already on when a film is sent into the middle of it shows only at the next line (a note, no issue). |
| 18 Bad files | 3 | run on 0.162.2 | Sixteen spoiled films (cut, holed, empty, noise, wrong ending, a hundred gigabytes claimed), from the television and over a share, and lying in the library during a scan. **Ran:** sixteen spoiled films: each refused in words or played as far as it goes; no crash. |
| 19 Seeking | 2 | run on 0.162.2 | One press and runs of 3, 6 and 10 on four buttons, against both ends, chapters by their cards, 24 jumps, five at once, forty wild presses, and over slow SFTP and SMB lines. **Ran:** every jump but one lands where it should; the second press of Right or Left goes 5 % of the film → #400. Jumps over a slow line are measured again. |
| 20 Resume | 2 | run on 0.162.2 | Seven endings: Back, Home, stopped, killed, an upgrade, another user in between, the power gone; and nothing kept after the end. **Ran:** a place is kept through seven endings, a power cut included, to within 2.3 s. Nothing found. |
| 21 Up Next | 2 | run on 0.162.2 | Inside a season, over its end, the last episode, specials, a film; left alone, Play Now, Back; and with Play next off. **Ran:** nothing found |
| 22 A slow or dropping connection | 3 | run on 0.162.2 | Half and a tenth of the film's speed, cut, hung, away for 30 s and for good, over a Windows share and SFTP; ring, place and Try again. **Ran:** six ways to spoil a line: SFTP always recovers, SMB sometimes gives up or is slow to begin → #394. |
| 23 Player panels | 3 | run on 0.162.2 | Every row and list of Playback Settings opened and closed over a playing film; no screensaver in play, one after a long pause, and back. **Ran:** every choice of the three tabs, for a film with three kinds of sound and words: nothing found. The screensaver once started over a playing film; that is tried by itself in check 69's run. |
| 24 A long film and a whole season | 3 | run on 0.162.2 | Three hours of film in real time, and a season played back to back three times **Ran:** the 3-hour film holds its memory; a season back to back grew 46 MB in steps, more rounds to follow |
| 25 Scanning | 2 | run on 0.162.2 | Nineteen files named every way (deep, copies, two parts, specials, double and dated episodes, a TMDB number, odd names), six that must be left out, scanned three times, then added, renamed, moved and taken away. **Ran:** a folder named every way people name things, scanned seven times, files added, renamed, moved and taken away: nothing found. |
| 26 Providers offline, slow or failing | 3 | run on 0.162.2 | Nine ways of failing and the network gone, against pretend services; new films meanwhile **Ran:** ten kinds of trouble with the services: no page waits for them; a film looked up meanwhile is given up for good → #395. |
| 27 Every sort with a big library | 3 | run on 0.162.2 | Fourteen hard names, 5,000 films and 200 shows; every choice of Sort on Movies, TV Shows and a page of one's own, both ways round, first rows read from the screen and compared; seconds measured. **Ran:** every sort stands within 2 s with 5,000 films; names with an accented first letter stand after Z (#411). Shows with the same name as a film on one's own page are looked at again in run 15. |
| 28 Watched state | 3 | written, not run yet | Stopped at 10, 50, 90 and 97.5 per cent, by the menu, an episode and its show, two people. Trakt's side is in check 67. |
| 29 Users and tags | 2 | run on 0.162.2 | Two people, their group, the first user and Guest against a film for each of sixteen sets of owners; the child's Home, Movies and Search read; progress alone and together; tags; a user deleted. **Ran:** people against films for sixteen lists: #409 |
| 30 Search | 3 | run on 0.162.2 | Fifteen ways of asking, seven that match nothing, typed quickly, emptied; with 75 files and with 5,000 films, seconds measured. **Ran:** nothing found |
| 31 Pretend servers | 2 | run on 0.162.2 | Windows share and SFTP: fourteen odd names, an empty, a locked and a 5,000-file folder, a wrong password, no answer, switched off and back, a new key, a restart in the middle of a copy, a full television. **Ran:** #406; a full television reads as an unreachable server (R478); the changed key is run again |
| 32 Transfers | 1 | run on 0.162.2 | Made-up files over a Windows share and SFTP: odd names, empty, several at once, paused, cancelled, the app killed three times, the server gone, the source replaced meanwhile, moved. Every copy's SHA-256 against its source, and the server's own files after each step. **Ran:** names, sums, pausing, cancelling and being killed hold; after a file is added on a newer Samba it is called gone (#406), which stops several of its copies. |
| 33 USB | 3 | written, not run yet | Android's pretend drive: added, pulled out at rest, mid-film and mid-scan, put back; read-only; a file over 4 GB. |
| 34 Remember password | 2 | run on 0.162.2 | Done with the remote, then the app's own database read: kept sealed, forgotten when switched off, asked for again, kept through Undo, gone with the notice. **Ran:** a login kept and forgotten, on SMB and SFTP, by the form's switch, after a restart and in a backup: as it should be. A connection whose password isn't kept doesn't ask for it (#392). |
| 35 Secrets | 1 | run on 0.162.2 | Made-up logins used in every way the app takes one, then looked for in every spelling (plain, in an address, base64, UTF-16) in Android's log, the diagnostics report, a backup, the app's own files, files others can read and notifications. **Ran:** no password, key or user name anywhere; a server's name in a failed scan's line → #401. |
| 36 Backup and restore | 2 | run on 0.162.2 | Lived in, saved, wiped and put back, compared piece by piece; the 0.159.3 backup; five damaged ones that must be refused. **Ran:** #405: Restore fails once a film on the device itself is in the library |
| 37 Database | 2 | run on 0.162.2 | Every layout from 36 to today's, made by the app's own steps with a half-watched film in it; five kinds of damage; killed twelve times while scanning. **Ran:** versions 36 to 67 come over, and twelve kills while saving do no harm; noise in the middle empties the library until the next start → #398. |
| 38 Storage permission | 3 | run on 0.162.2 | Every page without the permission, a refused folder, a refused scan; given while it runs; taken from a full library. **Ran:** the old NOVA box, and Files doesn't say why it is empty-handed → #393; the library survives. |
| 39 Every internet address | 3 | run on 0.162.2 | The app's own lines from Android's table, named from a record of the emulator's network **Ran:** every address in the code is a known service or a page shown, and nothing unexpected was asked over the network. No faults. |
| 40 Libraries, holes and licences | 3 | run on 0.162.2 | All 130 libraries and the engine's 16 C libraries (by commit) asked of the public list of known holes, NOVA's copies under the name they come from; every licence one the app may ship with, its text in the app, the list's versions the engine's own. **Ran:** 146 asked about; 2 OpenSSL holes with fixes to take (#380), 14 others judged harmless here (tools/health/judged_holes.json). |
| 41 The APK itself | 3 | run on 0.162.2 | The newest signed APK: debug switches, debug classes, old NOVA and Archos names in texts and in what other apps see, files only for building, and its size over every version still kept. **Ran:** 1 fault (#377). |
| 42 Android ending the app on every screen | 1 | run on 0.162.2 | Every place left and come back to twice: with Don't keep activities, and with the app's process ended. Same page, same thing under the remote, the film where it stood. Two machines. **Ran:** every page ended by Android in two ways: no crash, and the film stands where it stood; Files › Your Library, Transfers and About lose their place → #399. |
| 43 Low memory, full storage, slow processor | 3 | run on 0.162.2 | Slow processor, little memory, 40 MB and then nothing left on the disk; root **Ran:** memory taken, a disk with 40 MB and with nothing left, a slow processor: nothing lost, nothing ended. Nothing found. |
| 44 Clocks | 2 | run on 0.162.2 | Midnight, the new year, a leap day, both clock changes, years back and ahead, five time zones, and Stop playing at. **Ran:** nothing found |
| 45 Languages | 3 | run on 0.162.2 | All 29 languages in two parts; the arrows too where the writing runs from the right **Ran:** all 29: nothing cut, turned round where it should be; but 98 % of the words on the screen stay English → #396. |
| 46 Screen sizes | 3 | run on 0.162.2 | 720p, 4K and two sizes of larger letters, each place compared with 1080p **Ran:** 102 pages in two sizes and three sizes of letters: a few words end in dots with larger letters → #402. 4K isn't possible: Android TV gives an app 1080p. |
| 47 Other Android versions | 3 | run on 0.162.2 | API 30, 34 and 37; ordinary images, for only API 36 has a television's **Ran:** Android 11, 14 and 17: the swallowed refusal → #384, nothing else. |
| 48 After a restart | 3 | run on 0.162.2 | A real restart, what is left with Android, idle processor time, the network dropping **Ran:** after a restart nothing is left running and idle costs nothing; only #384. |
| 49 Everything at once | 3 | run on 0.162.2 | Eleven things to do, four or five at once, nine rounds in each of two parts **Ran:** #406 |
| 50 Long random sessions | 3 | run on 0.162.2 | About 15,000 presses an hour in each of four parts; the seed replays them **Ran:** 82,500 presses, no crash; seven freezes, all the emulator's own drawing |
| 51 A month in a day | 3 | run on 0.162.2 | Thirty days by moving the clock; root **Ran:** thirty days one after another: the app opens as quickly at the end as at the start (1.8 s), and no folder grows without end; diagnostics stays under 20 MB. Nothing found. |
| 52 Health of the code while it runs | 1 | run on 0.162.2 | Closed screens still in memory by name, files and network on the drawing thread with the line that did it, anything there over 200 ms with its stack, frames, five cold starts, opening and memory of every place, and what opening and leaving each kind of screen six times leaves behind. **Ran:** 45 places walked: nothing left behind in memory, two frozen moments at most; only #384. |
| 53 Accessibility | 3 | run on 0.162.2 | What a screen reader has to say, and contrast measured in the picture **Ran:** 1,144 things read and measured; its first figures for contrast were partly its own mistake (words in the middle of their box), put right; repeated before anything is filed. |
| 54 The design rules, measured | 1 | run on 0.162.2 | Every place, at rest and one step down: tab boxes, gaps, corners, headings, cards, hero, panels, focus colours and no blue words from the app's own word; the 1 px edge, the 4 px ring and the black page from a screenshot. Every figure kept. The focused card is measured as 432×243, the later decision in RULES §14d (the brief says 440×248). **Ran:** 587 measurements; the tab row (#382) and two small looks (#387). |
| 55 Installing | 2 | run on 0.162.2 | On the ARM machine: each signed version still kept under the newest, an older one refused, and the first pages every way, with the debug build. **Ran:** the first pages, looking round first and restoring with no backup all hold; on the ARM machine Android takes an older one over a newer (test signing). Whether an upgrade keeps everything isn't shown yet: the older versions never read their library there |
| 56 Pretend services | 3 | run on 0.162.2 | Trakt allowed, run out, busy, locked and taken away; OMDb; IntroDB; how each is asked **Ran:** signing in, renewal, a busy and a locked Trakt, being signed out, OMDb and IntroDB all behave; on the way it found the crash #410. |
| 57 Android TV features | 3 | run on 0.162.2 | Watch Next, the television's own search, other remotes, the screensaver over pages **Ran:** play, pause and stop from another remote work; rewind and fast forward don't (#386). The screensaver could not be started on this emulator; repeated in run 9. |
| 58 Mutation testing | 3 | run on 0.162.2 | Tried here: 14 of 16 faults noticed in 40 s. Sixteen kinds of fault, one at a time, only on lines the tests run, other classes every night; a class is a finding when most of eight or more pass unnoticed. **Ran:** 2,846 faults put in over 271 classes; the tests noticed 63%. 48 classes want better tests (#388). Four hours, two machines. |
| 59 Wobbly tests | 3 | run on 0.162.2 | Every test at least three times, for up to five hours, every second round with the processor kept busy. **Ran:** 4,075 tests, each run several times over, half the rounds with the processor kept busy: none wobbled. 4 h 10 min. |
| 60 Coverage | 1 | run on 0.162.2 | Reads the coverage report that every conformance run already keeps, and lists what no test touches by area: whole classes first. Only an area that fell since the last health run is a finding. **Ran:** 1,089 classes read, nothing fell. |
| 61 Artwork while scrolling | 2 | run on 0.162.2 | Home, Movies, TV Shows, your own page and a row: at the owner's pace, held down, and over the same ground again. The app times every card from coming into sight to its picture, and counts how many are grey at once. **Ran:** only the emulator's slow decoding of 4K backdrops |
| 62 On an ARM machine | 1 | run on 0.162.2 | Android 11 in a container on GitHub's free ARM machine (Google has no emulator for it), with the Shield's own engine: the engine's libraries, then the playback, focus and coming-back checks again, over three machines. **Ran:** Android 11 on ARM with the Shield's own engine: every kind of film plays but Theora (#397); the same jumps (#400) and DVD subtitles (#412) as elsewhere. Some films start only at the second try there: one film is started 25 times over in run 15 to see how often. |
| 63 Standby mid-film | 3 | run on 0.162.2 | Moments to ten minutes, panel open, paused, while opening, and on six pages **Ran:** standby from moments to ten minutes, in six ways: nothing lost. |
| 64 Other inputs | 3 | run on 0.162.2 | Controller, keyboard and wheel as pretend devices (uinput); mouse clicks; microphone **Ran:** keyboard, wheel and mouse reach everything (a click with the mouse opens at the second one); the microphone key does nothing and says nothing. This Android takes in no pretend controller. |
| 65 Interruptions | 3 | run on 0.162.2 | The sound taken for a moment, quieter and for good; Settings in front; notifications **Ran:** nine interruptions: the film behaves in each. Nothing found. |
| 66 Awkward networks | 3 | run on 0.162.2 | The name server failing in three ways, newer addresses only, odd ports, an unsigned certificate **Ran:** Every page opens as quickly with the name server failing three ways, with newer addresses only, at an odd port and with a certificate nobody signed: nothing found. |
| 67 Changes from elsewhere | 3 | written, not run yet | Watched and left in the middle elsewhere, here at the same time, and disagreeing |
| 68 The diagnostics report | 3 | run on 0.162.2 | Saved from its row, read for private things; the app's own ones with the clock moved **Ran:** #401 |
| 69 Supernova's own screensaver | 3 | run on 0.162.2 | An hour and three quarters, then thirty quick starts **Ran:** nothing found; memory flat |
| 70 Grammar | 3 | run on 0.162.2 | A library with none, one and two of each **Ran:** 9,566 pieces of text on every page: no American spelling, double word, stray space or program's mark. Nothing found. |
| 71 Undo after a kill | 3 | written, not run yet | Killed with the notice up, and as Undo is pressed; at most 14 actions |
| 72 Users switched rapidly | 3 | run on 0.162.2 | Switched on pages, while scrolling, searching and mid-film **Ran:** nothing found; each user's places are kept apart |
| 73 Fuzzing the readers | 3 | run on 0.162.2 | Tried here. 41 readers (services' answers, subtitles, names, addresses, backups), 45 s each, from good examples damaged at random; fails only on a fault the reader doesn't declare, a stack that overflows, or two seconds over one input. **Ran:** 41 readers, millions of damaged inputs, locally and in run 10: no fault. |
| 74 The file-name reader | 3 | run on 0.162.2 | 534 made-up names in 30 ways of writing, given to the reader just as the scanner gives them. **Ran:** 534 names, 6 faults (#372–#376; two of them share one issue). |
| 75 Leftovers | 3 | run on 0.162.2 | Tried here: 1 class, 26 methods and 63 texts, colours and sizes nothing uses. The libraries' source is read too. **Ran:** 1 class, 21 methods and 63 texts and sizes unused (#379). |
| 76 Deeper code scanners | 3 | run on 0.162.2 | Tried here: SpotBugs with its security rules, and PMD; the kinds that are usually real faults are findings (about 30 kinds), the rest a list. Every file read for keys as well. **Ran:** 106 places named, all looked through; 4 worth tidying (#381). From now on only what is new is told. |
| 77 What changed in the APK | 3 | run on 0.162.2 | Permissions, what is open to other apps, Android versions, libraries, big files and the size of each part, beside the signed version before. **Ran:** nothing unexpected between the last two signed APKs. |
| 78 Repeatable builds | 3 | run on 0.162.2 | Built twice from nothing and compared file by file. **Ran:** the same code gives the same APK but for the minute of the build, which About shows. |
| 79 Library updates | 3 | run on 0.162.2 | The newest of every library and C library, those that close a hole first. A list, no findings. **Ran:** nothing to report; one library (Sardine) has no list to compare with. |
| 80 Trends | 3 | written, not run yet | Each page's speed and memory in small charts, build by build, with slow creep told before a limit trips; the figures are check 52's. |

## Judgement calls

How the work was done:

- Compiling and unit-testing these tools, and trying the checks that need no television, counted as writing them: that
  was done before the go, on the inspector's own machine. Nothing ran on GitHub or an emulator.
- The work is on `claude/test-expansion`, as the brief says.
- Some checks run things the brief leaves open: ARM is tried in an Android container (redroid) on GitHub's ARM machine,
  for there is no ARM emulator for Linux; older Androids are ordinary images, for only the newest has a television's.
- The full set takes longer than two hours until it has been tuned: the long ones (soak, marathon, month, random keys)
  run beside the others, each on a machine of its own.

What only the debug build has (`src/debug`): more questions the robot can ask the app, a switch for the processor the APK
is built for, and trust in the pretend services' certificate. None of it is in a signed APK.

What counts as a fault:

- A focused row card is measured as 432×243 (`RULES.md`), not 440×248 (the brief and the summary in `CLAUDE.md`).
- Words: at most two lines for an ordinary long subtitle; the rule of one or many; what ends in "…" is a fault only where
  it is a short name to press. Paths, files and descriptions may end so.
- Contrast: 4.5 to 1, and 3 to 1 for large letters, as the public rules for the web ask; `RULES.md` has no number.
- Search may take 2.5 s (4 s with a huge library) on the emulator. What search is kind about is only noted.
- Sorting is judged as a person sorts ("The" left out, accents beside their letters).
- "A child never sees an adult title" is tested as a title given to one user alone.
- Dates as episode numbers and anime numbering are counted, not called faults.
- Findings in the tests themselves (weakened code no test notices), leftovers and newer libraries are lists to choose
  from, not faults of the app.
- Of the code scanners' kinds only those that are usually real become findings.
- The mock-up comparison gives a score for eyes to follow up, never a fault by itself.

What was left out or stands in:

- Rows that wipe accounts or settings are opened, not carried out, in the checks that press everything; each has its own
  check instead.
- Long lists in Settings are sampled, five values each.
- VC-1 can't be made with free tools: WMV 8 stands in.
- Seerr and Jellyfin aren't in the app yet: a WebDAV server stands in for the unsigned certificate.
- HDMI itself can't be unplugged on an emulator: standby and waking stand in.
- One real public film's TMDB number (Big Buck Bunny) is used where a real answer is needed; all else is made up.
- Old databases are made by the app's own steps, backwards from today's, not from old releases.
- Where the clock is moved, public time zones were picked for their rules alone.
- Trakt's disagreement with the app's own watched state is in check 67, with the pretend Trakt.
- The libraries' versions come from the published list (`RUNTIME_SBOM.json`), which conformance proves.

## Needs a change to the app's main code (for the next fix build)

Nothing yet.

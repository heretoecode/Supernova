# The test expansion: checklist

The brief is `TEST_EXPANSION_BRIEF.md`; every check's place, time and needs are in `tools/health/plan.py`. **Reports only:
no check changes the app.** "Written, not run yet" means the check stands in `tools/health/checks/` and its own tests
pass, but no emulator has seen it: expect its first run to find faults in the check as well as in the app.

**Progress:** 75 of 80 written, 0 of 80 run.

| Check | Tier | State | What it does, and what it found |
| --- | --- | --- | --- |
| 1 Every setting | 1 | written, not run yet | Every row of all six tabs, read from the app's own list: switches, steppers and panels through their values, each kept by the app and put back; four settings' effects looked at; the player's twelve in pairs with a film playing. Three machines. |
| 2 Every action on every page sheet | 1 | written, not run yet | Everything on every place pressed, long-pressed, and every menu row too; then laid beside the page sheets' own tables. No old NOVA or Android screen, no foreign keyboard, Back returns. Three machines. |
| 3 Every screen beside its approved picture | 2 | written, not run yet | Beside its approved mock-up each page is scored and kept side by side for eyes; beside its own last run every element is compared exactly (place, size, icon, letters), for the library never changes. |
| 4 Every piece of text | 2 | written, not run yet | Every text on every place, scrolled down three times, and on everything that opens: cut words, null, %s, resource names, program words, 1 films, words on top of words. A title of a hundred letters is always in the library. |
| 5 Icons and menus | 2 | written, not run yet | Every menu: an icon each, no two alike, the tick on the right, nothing cut, no wider than its longest row; and an icon on every tab and Settings row. |
| 6 Every remote button | 2 | written, not run yet | Eleven buttons (Menu, play/pause, fast-forward, rewind, stop, next, previous, held OK, held arrows, Back) on each kind of thing on every place. Three machines. |
| 7 Every pop-up | 2 | written, not run yet | Everything that opens over any place: one Back closes it and nothing else, and the remote is where it came from. |
| 8 Every text box | 2 | written, not run yet | Seven boxes (Search, Fix match, a page's name, the OMDb key, a connection's address, a new user, a new tag), each with thirteen kinds of words, emoji, Arabic, blanks and a thousand letters among them; and typed on the app's own keyboard. |
| 9 Every Undo | 2 | written, not run yet | Every row that acts at once is looked up in every menu; the notice comes, stands about six seconds, and Undo brings the page, the library and the settings back. |
| 10 What's New | 2 | written, not run yet | About's version, What's New and all earlier versions read on the screen from top to foot and laid beside the release history file. |
| 11 Focus | 1 | written, not run yet | On every place 45 presses chosen by the seed; after each the page is read (something under the remote, on the screen, one white box, the open tab still marked), and the app keeps its own diary of moments without focus. Two machines. |
| 12 Back from any depth | 3 | written, not run yet | From every place until the app lets go, each press seen to do something; then films opened from one another, five deep, and the same way back. |
| 13 Ways in from outside | 3 | written, not run yet | A file by path, content address and http, with the app closed, open and playing; the assistant's search; every card on Android TV's home screen; six kinds of nonsense. |
| 14 Held and rapid presses | 3 | written, not run yet | OK five times in one breath, and held, on what opens something in every place; bursts of arrows, Back, Menu and OK. |
| 15 Video formats | 2 | written, not run yet | Forty made-up films (every coding, packing, frame rate, interlaced, uneven, odd and stretched shapes), each looked at: colours, shape, movement, time, length and end. VC-1 can't be made by ffmpeg. Two machines. |
| 16 Audio formats | 2 | written, not run yet | Eight tracks in one film chosen there and back while it plays, eleven ways alone, five delays, no sound at all; Android's own meter says whether anything is heard. |
| 17 Subtitles | 2 | written, not run yet | Inside: SRT, ASS, Blu-ray and DVD pictures, forced. Beside the film: thirteen kinds of words and encodings and six broken files. Lines, place and end are read off the screen. |
| 18 Bad files | 3 | written, not run yet | Sixteen spoiled films (cut, holed, empty, noise, wrong ending, a hundred gigabytes claimed), from the television and over a share, and lying in the library during a scan. |
| 19 Seeking | 2 | written, not run yet | One press and runs of 3, 6 and 10 on four buttons, against both ends, chapters by their cards, 24 jumps, five at once, forty wild presses, and over slow SFTP and SMB lines. |
| 20 Resume | 2 | written, not run yet | Seven endings: Back, Home, stopped, killed, an upgrade, another user in between, the power gone; and nothing kept after the end. |
| 21 Up Next | 2 | written, not run yet | Inside a season, over its end, the last episode, specials, a film; left alone, Play Now, Back; and with Play next off. |
| 22 A slow or dropping connection | 3 | written, not run yet | Half and a tenth of the film's speed, cut, hung, away for 30 s and for good, over a Windows share and SFTP; ring, place and Try again. |
| 23 Player panels | 3 | written, not run yet | Every row and list of Playback Settings opened and closed over a playing film; no screensaver in play, one after a long pause, and back. |
| 24 A long film and a whole season | 3 | written, not run yet | Three hours of film in real time, and a season played back to back three times |
| 25 Scanning | 2 | written, not run yet | Nineteen files named every way (deep, copies, two parts, specials, double and dated episodes, a TMDB number, odd names), six that must be left out, scanned three times, then added, renamed, moved and taken away. |
| 26 Providers offline, slow or failing | 3 | not written yet | |
| 27 Every sort with a big library | 3 | written, not run yet | Fourteen hard names, 5,000 films and 200 shows; every choice of Sort on Movies, TV Shows and a page of one's own, both ways round, first rows read from the screen and compared; seconds measured. |
| 28 Watched state | 3 | written, not run yet | Stopped at 10, 50, 90 and 97.5 per cent, by the menu, an episode and its show, two people. Trakt's side is in check 67. |
| 29 Users and tags | 2 | written, not run yet | Two people, their group, the first user and Guest against a film for each of sixteen sets of owners; the child's Home, Movies and Search read; progress alone and together; tags; a user deleted. |
| 30 Search | 3 | written, not run yet | Fifteen ways of asking, seven that match nothing, typed quickly, emptied; with 75 files and with 5,000 films, seconds measured. |
| 31 Pretend servers | 2 | written, not run yet | Windows share and SFTP: fourteen odd names, an empty, a locked and a 5,000-file folder, a wrong password, no answer, switched off and back, a new key, a restart in the middle of a copy, a full television. |
| 32 Transfers | 1 | written, not run yet | Made-up files over a Windows share and SFTP: odd names, empty, several at once, paused, cancelled, the app killed three times, the server gone, the source replaced meanwhile, moved. Every copy's SHA-256 against its source, and the server's own files after each step. |
| 33 USB | 3 | written, not run yet | Android's pretend drive: added, pulled out at rest, mid-film and mid-scan, put back; read-only; a file over 4 GB. |
| 34 Remember password | 2 | written, not run yet | Done with the remote, then the app's own database read: kept sealed, forgotten when switched off, asked for again, kept through Undo, gone with the notice. |
| 35 Secrets | 1 | written, not run yet | Made-up logins used in every way the app takes one, then looked for in every spelling (plain, in an address, base64, UTF-16) in Android's log, the diagnostics report, a backup, the app's own files, files others can read and notifications. |
| 36 Backup and restore | 2 | written, not run yet | Lived in, saved, wiped and put back, compared piece by piece; the 0.159.3 backup; five damaged ones that must be refused. |
| 37 Database | 2 | written, not run yet | Every layout from 36 to today's, made by the app's own steps with a half-watched film in it; five kinds of damage; killed twelve times while scanning. |
| 38 Storage permission | 3 | written, not run yet | Every page without the permission, a refused folder, a refused scan; given while it runs; taken from a full library. |
| 39 Every internet address | 3 | not written yet | |
| 40 Libraries, holes and licences | 3 | written, not run yet | All 130 libraries and the engine's 16 C libraries (by commit) asked of the public list of known holes, NOVA's copies under the name they come from; every licence one the app may ship with, its text in the app, the list's versions the engine's own. |
| 41 The APK itself | 3 | written, not run yet | The newest signed APK: debug switches, debug classes, old NOVA and Archos names in texts and in what other apps see, files only for building, and its size over every version still kept. |
| 42 Android ending the app on every screen | 1 | written, not run yet | Every place left and come back to twice: with Don't keep activities, and with the app's process ended. Same page, same thing under the remote, the film where it stood. Two machines. |
| 43 Low memory, full storage, slow processor | 3 | written, not run yet | Slow processor, little memory, 40 MB and then nothing left on the disk; root |
| 44 Clocks | 2 | written, not run yet | Midnight, the new year, a leap day, both clock changes, years back and ahead, five time zones, and Stop playing at. |
| 45 Languages | 3 | written, not run yet | All 29 languages in two parts; the arrows too where the writing runs from the right |
| 46 Screen sizes | 3 | written, not run yet | 720p, 4K and two sizes of larger letters, each place compared with 1080p |
| 47 Other Android versions | 3 | written, not run yet | API 30, 34 and 37; ordinary images, for only API 36 has a television's |
| 48 After a restart | 3 | written, not run yet | A real restart, what is left with Android, idle processor time, the network dropping |
| 49 Everything at once | 3 | written, not run yet | Eleven things to do, four or five at once, nine rounds in each of two parts |
| 50 Long random sessions | 3 | written, not run yet | About 15,000 presses an hour in each of four parts; the seed replays them |
| 51 A month in a day | 3 | written, not run yet | Thirty days by moving the clock; root |
| 52 Health of the code while it runs | 1 | written, not run yet | Closed screens still in memory by name, files and network on the drawing thread with the line that did it, anything there over 200 ms with its stack, frames, five cold starts, opening and memory of every place, and what opening and leaving each kind of screen six times leaves behind. |
| 53 Accessibility | 3 | written, not run yet | What a screen reader has to say, and contrast measured in the picture |
| 54 The design rules, measured | 1 | written, not run yet | Every place, at rest and one step down: tab boxes, gaps, corners, headings, cards, hero, panels, focus colours and no blue words from the app's own word; the 1 px edge, the 4 px ring and the black page from a screenshot. Every figure kept. The focused card is measured as 432×243, the later decision in RULES §14d (the brief says 440×248). |
| 55 Installing | 2 | written, not run yet | On the ARM machine: each signed version still kept under the newest, an older one refused, and the first pages every way, with the debug build. |
| 56 Pretend services | 3 | not written yet | |
| 57 Android TV features | 3 | written, not run yet | Watch Next, the television's own search, other remotes, the screensaver over pages |
| 58 Mutation testing | 3 | written, not run yet | Tried here: 14 of 16 faults noticed in 40 s. Sixteen kinds of fault, one at a time, only on lines the tests run, other classes every night; a class is a finding when most of eight or more pass unnoticed. |
| 59 Wobbly tests | 3 | written, not run yet | Every test at least three times, for up to five hours, every second round with the processor kept busy. |
| 60 Coverage | 1 | written, not run yet | Reads the coverage report that every conformance run already keeps, and lists what no test touches by area: whole classes first. Only an area that fell since the last health run is a finding. |
| 61 Artwork while scrolling | 2 | written, not run yet | Home, Movies, TV Shows, your own page and a row: at the owner's pace, held down, and over the same ground again. The app times every card from coming into sight to its picture, and counts how many are grey at once. |
| 62 On an ARM machine | 1 | written, not run yet | Android 11 in a container on GitHub's free ARM machine (Google has no emulator for it), with the Shield's own engine: the engine's libraries, then the playback, focus and coming-back checks again, over three machines. |
| 63 Standby mid-film | 3 | written, not run yet | Moments to ten minutes, panel open, paused, while opening, and on six pages |
| 64 Other inputs | 3 | written, not run yet | Controller, keyboard and wheel as pretend devices (uinput); mouse clicks; microphone |
| 65 Interruptions | 3 | written, not run yet | The sound taken for a moment, quieter and for good; Settings in front; notifications |
| 66 Awkward networks | 3 | not written yet | |
| 67 Changes from elsewhere | 3 | not written yet | |
| 68 The diagnostics report | 3 | written, not run yet | Saved from its row, read for private things; the app's own ones with the clock moved |
| 69 Supernova's own screensaver | 3 | written, not run yet | An hour and three quarters, then thirty quick starts |
| 70 Grammar | 3 | written, not run yet | A library with none, one and two of each |
| 71 Undo after a kill | 3 | written, not run yet | Killed with the notice up, and as Undo is pressed; at most 14 actions |
| 72 Users switched rapidly | 3 | written, not run yet | Switched on pages, while scrolling, searching and mid-film |
| 73 Fuzzing the readers | 3 | written, not run yet | Tried here. 41 readers (services' answers, subtitles, names, addresses, backups), 45 s each, from good examples damaged at random; fails only on a fault the reader doesn't declare, a stack that overflows, or two seconds over one input. |
| 74 The file-name reader | 3 | written, not run yet | Tried here: 511 made-up names in 30 ways of writing. Seven findings already, see below. |
| 75 Leftovers | 3 | written, not run yet | Tried here: 1 class, 26 methods and 63 texts, colours and sizes nothing uses. The libraries' source is read too. |
| 76 Deeper code scanners | 3 | written, not run yet | Tried here: SpotBugs with its security rules, and PMD; the kinds that are usually real faults are findings (about 30 kinds), the rest a list. Every file read for keys as well. |
| 77 What changed in the APK | 3 | written, not run yet | Permissions, what is open to other apps, Android versions, libraries, big files and the size of each part, beside the signed version before. |
| 78 Repeatable builds | 3 | written, not run yet | Built twice from nothing and compared file by file. |
| 79 Library updates | 3 | written, not run yet | The newest of every library and C library, those that close a hole first. A list, no findings. |
| 80 Trends | 3 | written, not run yet | Each page's speed and memory in small charts, build by build, with slow creep told before a limit trips; the figures are check 52's. |

## Judgement calls

## Needs a change to the app's main code (for the next fix build)

Nothing yet.

# The test expansion: GitHub tests the whole app (owner, 31 Dec 2026)

**Status: ready, not started.** The owner starts it with `START_PROMPT_TESTS.md`.

## The idea in one paragraph

GitHub's machines run a pretend Android TV (the emulator) and a robot that uses Supernova as the owner would, for
hours, on every build. Running it costs none of the owner's usage; only building the checks (this brief) and reading the
reports do. The owner and the robot examine the same signed build: the owner for what looks and feels wrong on the
Shield, the robot for what breaks, slows, leaks or leaks secrets. Both lists are merged into one fix list, and one
coding run fixes everything.

## Rules for this run

1. **Reports only: fix nothing in the app.** Every fault found becomes a GitHub issue (title "R…: …" as usual, labels
   `bug` plus the area, milestone the next version, and the label `health-run`), with the robot's evidence: the steps,
   the seed to replay it, logs, a screenshot. The owner's walkthrough runs at the same time; both lists are merged before
   the fix build, so no fault is fixed twice and no two fixes clash. A crash that blocks the robot from testing further
   may be worked around in the test (skip that path, note it), never fixed in the app.
2. **Where the work goes:** `tools/health/`, `.github/workflows/supernova-health*.yml`, `.github/diagnostics/`, test
   sources, and the **debug build only** (`src/debug`, debug-only switches) for anything the robot needs to read the
   app's state. Never the app's main code. If a check can't be done without a change to main code, write it down for the
   next fix build and move on.
3. **Shared branch:** a feature session may be coding at the same time. `git pull` before every push; stay inside the
   files above.
4. **Generated from the app's own lists, not from memory.** Wherever possible a check reads its list from the app:
   every setting from the settings definitions, every action from the page sheets in `docs/design/pages/`, every screen
   from the render list, every string from the resources, every format from the sample shelf. A new setting, page or
   action is then tested without anyone adding it.
5. **Target:** the signed 0.162.2 first; after that, every signed build (the health run becomes routine, like
   conformance). **No secrets or personal details** in samples, fake servers or reports: made-up names, `example`
   addresses, generated test media only (no real films; sample clips are generated with FFmpeg).
6. **False alarms:** the emulator has no graphics chip and is slower than the Shield. A slowness or freeze finding is
   only a fault if it is clearly the app's own doing (the limits in `tools/health/limits.json` allow for the emulator);
   say which in each issue. #340 was the emulator's own doing.
7. **Every check gets a line** in `docs/testing/TEST_EXPANSION_CHECKLIST.md`: built, run, what it found (issue numbers),
   or "not possible on the emulator" with the reason. Push after each finished check. Progress in plain numbers
   ("check 12 of 60").
8. **Time on GitHub:** spread checks over parallel jobs (up to 20 at once) so the whole set finishes in about two hours
   per build; each job stays under GitHub's six-hour limit. The repository is public, so machine minutes are free; if it
   goes private, long soaks count against GitHub's monthly allowance (the owner decides then).

## Starting (owner, 31 Dec, late)

The inspector starts **before 0.162.2 is signed**, while its conformance run is still going, so it can use the double
usage window. Until the owner says "go":
- **Write checks only; run nothing.** No health runs, no emulator, nothing dispatched on GitHub.
- **Its own branch:** `claude/test-expansion`, made from `claude/supernova-github-access-yfhe89`. Nothing is pushed to
  the working branch: its signing refuses if anything outside `docs/` changes there before 0.162.2 is signed.
- Keep the checklist current on the inspector's branch (each check "written, not run yet").

If the owner says "go once 0.162.2 is signed", check for the signing yourself: a successful run of
`.github/workflows/supernova-0157-qa.yml` for 0.162.2 (version code 1623), found with `gh api`; keep writing checks and
poll every 10 minutes with a background watcher until it appears. A message saying it is signed is a hint, not the proof.
**Telling the builder:** each time you open `health-run` issues, send the builder session ("Supernova builder (fixes and
features)", found with `list_sessions`) a one-line note with the issue numbers, so it wakes and looks.

When the owner says "go" (normally once 0.162.2 is signed and its APK is ready; the owner may choose to go earlier),
merge the working branch into `claude/test-expansion`, then the inspector's branch into the working branch, and carry
on as below: today's checks first, then each written check, then the rest as they are built.

## Order: today's checks at once, then tier 1

**First, before building anything:** run the checks that already exist (walk, cuts, offline, poor, upgrade, big,
startup and a four-hour soak) on the signed 0.162.2, and open issues from their report. Then build the rest in this
order; each check runs on 0.162.2 as soon as it is built, while the next is written. Issues and the checklist are kept
current as it goes; the owner gets **one summary at the end** (sooner only for something serious).


**Tier 1 (most value):** 62, 1, 2, 11, 32, 35, 42, 52, 54, 60. **Tier 2:** 61, 3–10, 15–17, 19–21, 25, 29, 31, 34, 36–37, 44, 55.
**Tier 3:** the rest. Within a tier, in number order. Already built checks (walk, monkey, big, startup, soak, idle,
cuts, offline, poor, upgrade, search, explore, profile) are reused and extended, not rewritten.

## Retest on hold (owner, 1 Jan 2027, evening)

The first round on 0.162.2 is finished (48 issues). **Do not start the retest when 0.163.1 is signed.** The owner walks
through 0.163.1 first and keeps their usage for the walkthrough discussions. The retest starts only when the owner says
"retest" (before the next build). Until then, start no health runs; the hourly alarm may stay, only to notice the signing.

## The 80 checks

### A. Generated from the app's own lists
1. **Every setting** through every value, its effect checked (seen in a screenshot, or read from the app's state in the
   debug build); related settings in pairs (pairwise combinations, e.g. subtitle size with HDR brightness).
2. **Every action on every page sheet** pressed: lands on the right screen, focus in the right place; no old NOVA or
   three-panel screen ever opens.
3. **Every screen** screenshotted and compared with its approved render: drift is reported (a gap, an icon, a line).
4. **Every piece of text:** never clipped, never "null", "%s" or a raw resource name, also with the longest data.
5. **Every icon present; every menu's rules:** unique icons, tick on the right, width fits the longest item.
6. **Every remote button on every element:** OK, arrows, Back, Home, long press, Menu, play/pause, fast-forward, rewind.
7. **Every pop-up** opens, closes with Back, and focus returns to where it came from.
8. **Every text box:** empty, very long, emoji, right-to-left text, spaces only.
9. **Every Undo notice:** appears, times out, Undo really restores.
10. **What's New and the release history** all display correctly.

### B. Finding your way
11. **Focus** never lost and never in the top bar unasked; the path rules (white box, bright underline, dull underline)
    hold everywhere; each slip named (#337).
12. **Back** from any depth leads somewhere sensible.
13. **Ways in from outside:** the launcher's Play Next row, voice search, opening a file from another app.
14. **Held or rapid key presses** never open anything twice.

### C. Playback (generated sample clips)
15. **Video:** H.264, HEVC 8- and 10-bit, AV1, VP9, MPEG-2, VC-1, MPEG-4; MKV, MP4, AVI, TS, WebM; every common frame
    rate; interlaced; variable frame rate; unusual shapes and anamorphic.
16. **Audio:** AAC, AC3, E-AC3, DTS, TrueHD, FLAC, Opus, MP3; many tracks; switching mid-film; audio delay applied.
17. **Subtitles:** SRT, ASS styling, PGS, VobSub; built-in and separate files; forced; odd encodings (Latin-1, UTF-16);
    broken files; very long lines; the two-line rule.
18. **Bad files:** cut short, corrupt, empty, wrong extension, reported sizes of 100 GB.
19. **Seeking:** every jump size, to the end, chapters, rapid seeks, seeking while buffering.
20. **Resume:** exact position kept after a kill, a restart, an upgrade and a change of user.
21. **Up Next:** end of episode, end of season, last episode, specials.
22. **Slow or dropping connection during playback:** buffering, then recovery.
23. **Player panels** all open and close; the screensaver never during play, on when paused a long time.
24. **A three-hour film and a whole season back to back,** memory flat.

### D. Library
25. **Scanning:** deep folders, duplicates, two-part films, extras, specials, double episodes, date-named shows, TMDB-ID
    folder names, wrong names, files added, renamed or removed between scans; rescanning never duplicates.
26. **TMDB and other providers** offline, slow, failing, missing artwork (pretend servers).
27. **Every sort on every page** with a big library: accents, "The", "Film 2" before "Film 10", ties; speed.
28. **Watched state:** partial, per user, Trakt disagreeing.
29. **Users and tags:** every combination; **a child profile never sees an adult title.**
30. **Search:** typos, accents, empty, huge result lists, speed.

### E. Files and transfers
31. **Pretend SFTP and SMB servers:** wrong password, changed server key, timeouts, restart mid-copy, disk full, no
    permission, odd and very long names, 5,000-file folders, empty folders.
32. **Transfers:** copy, move, cancel, resume, several at once, the app killed mid-copy; **every copied file compared
    byte for byte** with its source, so media is never damaged or lost.
33. **USB:** removed mid-scan and mid-film, read-only, the FAT32 4 GB limit.
34. **"Remember password"** honoured; passwords stored encrypted and forgotten on removal (#346, #349).

### F. Privacy and safety
35. **Secrets and personal details:** logs, reports and backups scanned for passwords, keys and server names through
    every run (#351, #352).
36. **Backup and restore:** round trip, an older backup, a damaged backup.
37. **Database:** upgrades from every older version, recovery from damage, killed while saving.
38. **Storage permission** refused, then granted.
39. **Every internet address the app contacts** listed: nothing unexpected, all encrypted, no keys in addresses.
40. **Libraries checked for known security holes;** a security scanner; licences.
41. **APK checks:** size growth, no debug switches left on, no leftover NOVA names.

### G. The system around it
42. **Android killing the app on every screen** ("Don't keep activities"): it comes back where it was.
43. **Low memory, nearly full storage, a throttled processor.**
44. **Clocks:** midnight, the clocks changing, the new year, a wrong clock, a time zone change, "Stop playing at".
45. **Languages:** other app languages, date and number formats, right-to-left layout.
46. **Screens:** 720p, 1080p, 4K, and Android's large-text setting.
47. **Other Android versions** beside the Shield's, so a future Shield update doesn't break anything.
48. **After a TV restart:** background jobs right; no needless work while idle; Wi-Fi dropping out.
49. **Everything at once** (scan, copy, play, sync) in random orders.
50. **Long random-button sessions,** each with its seed recorded so any crash replays exactly.
51. **A month of use in a day:** history and database growth; nothing slows with age.
52. **Health of the code while it runs:** a memory-leak detector naming the leaking screen, work on the wrong thread
    (the #343 kind), freezes, dropped frames, start-up time, and speed and memory limits for every page that fail the run.
53. **Accessibility:** TalkBack labels; text contrast measured.

### H. The design rules, measured
54. **RULES.md's numbers on real screens:** gaps, margins, heading spacing (26/64 px), card sizes (400×225, focused
    440×248), the 4 px focus ring, the 1 px edge, colours (`#16181C` and the rest), no blue values. "Measure, don't
    eyeball", by machine, on every build.

### I. Installing
55. **Fresh install** with every onboarding path; upgrades from each older signed version; a downgrade refused politely;
    a start after clearing data.

### J. Other services and the TV itself
56. **Pretend Trakt, Seerr, OMDb, TMDB, IntroDB:** logins, expired or revoked access, errors.
57. **Android TV features:** the Watch Next row, voice search, the screensaver, play/pause from other remotes.

### K. Testing the tests
58. **Mutation testing:** the code is broken in small ways on purpose to check the tests notice; the weak spots listed.
59. **Wobbly tests:** each test run several times; any that pass and fail at random are listed.
60. **Coverage report:** which code no test touches, listed by area, so nothing depends on someone remembering to ask.

### L. Added by the owner (31 Dec)
61. **Artwork while scrolling:** the robot scrolls every library page and row at the owner's pace and fast; for every
    card it records how long it showed the grey placeholder after coming on screen, and how many grey cards were
    visible at once. Limits fail the run (the emulator's slower drawing allowed for); the report names the page and the
    slowest cards. The owner still sees grey boxes now and then on library pages (0.162.1).

### M. The last sweep (owner, 31 Dec): areas the first 61 don't touch
62. **An ARM emulator:** the Shield's processor family, so the engine the Shield really runs is tested (GitHub's ARM
    machines are free for public repositories). Run the main checks on it as well as on the usual emulator.
63. **Standby mid-film:** the device sleeps and wakes, the display goes off and on; paused, position kept.
64. **Other inputs:** a game controller, a USB keyboard, a mouse, the keyboard's microphone button.
65. **Interruptions:** the Assistant or another app's sound during a film; it pauses and comes back politely.
66. **Awkward networks:** DNS failing, IPv6 only, unusual ports, a self-signed certificate on Seerr or Jellyfin.
67. **Changes from elsewhere:** something marked watched in Trakt from another device mid-session; Supernova catches up.
68. **The diagnostics report itself:** it builds, stays a sensible size, old zips are deleted (#352), nothing private.
69. **Supernova's own screensaver:** hours of it, memory flat.
70. **Grammar:** "1 episode", never "1 episodes"; no odd plurals or dates anywhere.
71. **Undo after a kill:** the app killed while an Undo notice shows; nothing lost or half done.
72. **Users switched rapidly,** back and forth, mid-scroll and mid-film.
73. **Fuzzing the readers:** millions of random and damaged inputs to the subtitle, file-name and online-data readers.
74. **The file-name reader on thousands of generated names** (S01E01, 1x01, dates, anime numbering, years in titles),
    each checked for the right reading.
75. **Leftovers:** unused code, pictures and text (much of it NOVA's), listed for the spring clean.
76. **Deeper code scanners** beyond today's lint.
77. **What changed in the APK:** each build compared with the last; a new permission or a jump in size is flagged.
78. **Repeatable builds:** the same code built twice gives the same APK.
79. **Library updates available,** security fixes first.
80. **Trends:** each page's speed and memory charted build by build, so slow creep shows before it trips a limit.

## New code only, later

Each signed build's commit is the bookmark. For a later build the report says what is **new since the last signed
build**: checks that passed before and fail now come first, and the pages and settings that changed are listed. The
whole set still runs every time (it costs no usage); the comparison is what keeps the report short.

## Only the Shield can check

HDR and Dolby Vision, Atmos and DTS passthrough, the 24 Hz switch, hardware decoding, HDMI-CEC, and whether it looks
right and feels nice. These stay in the owner's walkthrough.

## Done

All 80 lines in the checklist are built and run on 0.162.2 (or marked not possible, with the reason); every fault is an
issue labelled `health-run`; the full set is wired to run after every signing; one short report for the owner: what ran,
what it found (by area, with issue numbers), what is not possible, and the time per run on GitHub.

## The hourly backup alarm (owner, 31 Dec, late)

A session stopped by the usage limit may not get the chance to book its wake-up. So keep a `send_later` about an hour
ahead **at all times**, renewed each time it is used or the hour nearly runs out ("Carry on from the first unfinished
item"). After any stop, the session is then woken within an hour of the reset at worst; booking a wake-up for two
minutes after the reset, when the limit message allows it, is still the first choice.

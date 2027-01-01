# The 80 checks on 0.162.2: what they found

Every check of the test expansion on the signed 0.162.2, from 31 December 2026 to 1 January 2027. What each one does and
found is in `TEST_EXPANSION_CHECKLIST.md`; this is the short version. **Nothing in the app was changed.** An issue is
open until its fix is in a signed build.

## What it found, by area

**Two to fix first:** a backup can't be restored once a film on the device itself is in the library (#405), and new files
on a newer Windows share are never noticed while the app stays connected (#406).

| Area | Issues |
| --- | --- |
| The app ends by itself | #390 (a copy that stops as it begins), #410 (pictures of people on Details pages behind others) |
| Player | #386, #391, #394, #397, #400, #403, #412, #416, #417, #418, #421 |
| Home, Details, Search and the library's pages | #383, #385, #389, #404, #408, #409, #411, #420 |
| Reading file names | #372, #373, #374, #375, #376 |
| Files, connections and copies | #392, #393, #398, #406, #407, #415, #424 |
| Scanning and looking up | #384, #395 |
| Settings, backup and languages | #377, #396, #399, #405, #419 |
| Looks against the rules | #382, #387, #402 |
| Diagnostics | #401 |
| The code itself | #379, #380, #381, #388 |

## What held

- **82,500 random presses:** no crash. Seven freezes, all in the emulator's own drawing.
- **Long playing:** four hours on end, a three-hour film and eight rounds of a season: memory ends within 3 MB.
- **Over 700 actions of the page sheets:** no old NOVA screen, no foreign keyboard.
- **Every setting, every menu, every text box, every Undo, every way back.**
- **A place in a film** is kept through seven endings, a power cut included, to within 2.3 seconds.
- **Upgrades:** fourteen earlier versions updated to 0.162.2 and nothing lost; database layouts 36 to 67 come over.
- **Secrets:** no password, key or user name in the log, the diagnostics report, a backup or a notification.
- **Android** 11, 14 and 17, and Android on ARM with the Shield's own engine.
- **Damaged input:** 41 readers and sixteen spoiled films; no crash.
- **4,075 tests**, each run several times: none wobbles.

## The emulator's own doing, not the app's

- Seven freezes, and slow pictures while scrolling: its drawing has no graphics chip to lean on.
- The app ended when a drive is pulled at rest: Android starts all its storage anew when a pretend drive is switched.
  Pulled while a film plays from it, Android ends the app on a real television too.
- 4K films: it can't play them.

## The retest is on hold

No checks start when 0.163.1 is signed. They wait until the owner says "retest", after the walkthrough (owner, 1 January
2027). The inspector's later repairs to the checks wait on `claude/test-expansion` and go in then; merging them must not
change `.github/diagnostics/health-checks-request.json` unless a run is wanted, as each change to it starts one.

## Not known yet

- **Trends:** the charts are drawn, but 0.162.2 is the first build measured. Creep can be told from the fourth on.
- **A silent Windows share called “Connected”:** most likely the kept listing of #406, whose fix is in 0.163.1. The
  retest looks again.

## Not possible, and what stands in

| What | Why |
| --- | --- |
| VC-1 films | No free tool makes them; WMV 8 stands in |
| 4K films and pages | The emulator can't play them, and Android TV gives an app 1080p |
| Seerr and Jellyfin | Not in the app at 0.162.2 |
| A game controller | The emulator takes in no pretend one; keyboard, wheel and mouse were tried |
| The HDMI lead pulled | Standby and waking stand in |
| A file over FAT32's own 4 GB | The pretend drive holds half a gigabyte |
| The power cut on the ARM machine | It is a container; the cut was made on the emulator |
| The television's own search and Watch Next row | The emulator's home screen asks for neither |

## Seen, and left alone

- The microphone key does nothing and says nothing.
- A mouse click opens at the second click.
- What another device changes on Trakt shows only once the app is opened anew.
- TMDB is asked about 180 times for some 80 titles.
- Up Next's Play Now is reached only with Up, within its five seconds.

## Time on GitHub

The whole set is some 65 hours of machine time. Twenty machines at once do it in about four and a half hours; the
longest is the three-hour film with the season after it. It starts by itself after every signing, once these files are
on `main`.

## Mistakes of the inspector's own

- **#418** took four goes to get right. First "never told to Trakt", with a pretend Trakt that took an answer the real
  one refuses; then "no fault"; then "only in the end credits". Tried properly: a film watched to its end went untold in
  one of three tries, and one left in its end credits is told only when the app is next opened.
- Early runs asked the real Trakt for a sign-in code that nobody used.
- Some eleven hours went by with results waiting unread.

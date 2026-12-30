# Audit check 4 (speed), 0.162.1

Read for causes first, with a made-up library of 10,000 films, on a computer rather than a TV. **The figures below only
compare before with after; they are not the Shield's or the emulator's.** The limit (Files › This Device within 400 ms)
is judged by the emulator speed run.

| What | Before | After |
| --- | --- | --- |
| Files, opened again | 61 ms | 25 to 39 ms |
| Movies, opened again | 297 to 345 ms | 132 to 178 ms |
| Home, opened again | 86 to 119 ms | 54 ms |
| A new reading of the library, on Files | 23 ms | 11 to 20 ms |
| Files, first opening | 333 ms | 332 to 690 ms: no change to be seen, the figure swings too much |

## Fixed

1. **Files drew its tab with old figures, then again with the new ones,** each time it opened. It waits for the figures.
2. **The badge looked through the whole library for unmatched titles three times per opening.** Once for each reading now.
3. **Each network connection turned every film's path into a link** to count what lies under it. A film on this device is
   told apart by its path alone.
4. **The library's sum (has anything changed?) was worked out twice,** the second time on the screen's own thread.
5. **Movies and TV Shows made their cards anew at each visit** (Android keeps five; a page shows up to 28), and
   **Home's rows made new cards for each row** that came into view (#333). Cards are used again; the pictures are still let
   go, only the empty cards stay.

## Looked at, nothing to fix

- **Database reads on the screen's own thread:** none found in the tests of Home, the library, Details, Search, Files,
  Settings and the player. (The list of users and tags is read by whoever asks first; in the app that is the library's
  reader, before any page shows.)
- **#333 and #334's own causes** (Trakt rows, heroes' facts, the History count) were fixed earlier in this build.

## Left, with the reason

- **The first opening of Files** is mostly the page being made for the first time. If the emulator still says more than
  400 ms, the next step is to make the page quietly while Home is up; that costs memory, so it is not done unmeasured.
- **Home's charts** (Trending and Popular in the hero) go through the library once per reading, 5 to 9 ms.
- **The library page's toolbar** is built again at each visit, about 18 ms.

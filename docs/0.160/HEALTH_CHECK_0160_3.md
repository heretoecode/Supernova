# 0.160.3: the tool-led health check

0.160.1 was people reading code; this one let tools do the looking. This page lists what they found, what was mended,
and what is left with a proposed fix. Each mended fault has a test (see `DONE_CHECKLIST.md`).

## 1–3. The app on an emulator

EMULATOR_RESULTS

## 4. The deeper code scanners

Two scanners (SpotBugs and PMD) and lint's thread check read the app and both libraries. They run in every conformance
build, report only; `SCANNERS.json` holds the counts, which may only go down.

| What they look for | Before | After |
| --- | --- | --- |
| Possible crash on something missing | 177 | 158 |
| Files, streams and database answers left open | 212 | 188 |
| Waits and locks | 39 | 36 |
| Screen touched from the wrong thread | 0 | 0 |

**Mended (real faults):**
- A media server (UPnP) that answers at once was missed, and the listing then waited for ever.
- A media server that has gone away stopped the folder page instead of saying so.
- A copy that broke half-way left both files open.
- An SFTP entry without details, and a Windows share user without a domain, could each stop a listing.
- Asking a document's name left the answer open.
- An unknown language code, a collection seen for the first time, a picture never downloaded (NFO export), a store
  that doesn't answer and a Trakt account with no history could each cause a crash.
- A setting without a name could stop Settings' search for a row.
- Deleting a video whose file went while the question was on screen; switching skipping off as playback stops.
- Trying whether a drive takes a subtitle left the test file open if it refused.

**Read and judged false alarms:** the rest was read through by kind. The library's shared database is meant to stay
open; many answers are closed in a `finally` the scanner doesn't follow; most "possible crashes" are Android calls that
only return nothing after a page has closed, and are asked while it is open.

## 5. Database speed

A made-up library: 2,000 films and 200 shows of 40 episodes. Times on the build machine (the Shield is slower, by
about the same factor throughout). Before, each of these read every file in the library.

| Question | Before | After |
| --- | --- | --- |
| One show | 7.5 ms | 0.17 ms |
| A show's seasons | 7.6 ms | 0.13 ms |
| A season's episodes | 6.7 ms | 0.13 ms |
| A show's episodes, each once | 8.4 ms | 0.62 ms |
| The next episode | 7.9 ms | 0.14 ms |
| Every file of a show | 7.8 ms | 0.45 ms |
| The player's episode list | 8.4 ms | 0.41 ms |
| A folder | 4.0 ms | 0.11 ms |
| One file | 0.4 ms | 0.08 ms |
| Other copies of a title | 8.3 ms | 0.11 ms |
| Other copies of a file | 8.0 ms | 0.17 ms |

**Unchanged, because they show the whole library:** Home and the library's own list (135–140 ms), Shows (16–17 ms),
Films (12 ms), Search (12 ms), the local files check (11 ms). Home reads it off the main thread and draws from its
saved copy first.
**Proposed (not done):** Home could ask only for what its rows show. It is a bigger change to how Home is built, best
done with the Shield's own numbers from the next report.

## 6. Artwork memory

- The picture cache is an eighth of the app's memory, at least 36 MB and at most 64 MB (a 4K backdrop is about 8 MB at
  the hero's size).
- Pictures are decoded at the size shown. Home keeps the hero on screen and two either side; the next few are only
  downloaded, and heroes left behind leave the memory. Before, every hero seen stayed.
- **Not proven:** that Home's 396 MB peak drops on the Shield. The next diagnostics report says.

## 7. Tidy-up

- **Known security advisories:** 127 libraries checked against the public advisory list. Three have one, all parts of
  Jetty 9.4.58 (the web server that media servers use to talk to Supernova):
  GHSA-355h-qmc2-wpwf, GHSA-qh8g-58pp-2wxh, GHSA-2fvj-hgj9-j2gr and GHSA-7p3p-8qv8-m2vh. All four were already mended
  in our own copy (`docs/0.146/JETTY_SECURITY_BACKPORT_REVIEW.md`); the makers' own mended version is not published
  where the build can fetch it.
- **80 libraries have a newer version.** None is needed for safety. **Proposed:** a few at a time, as with NOVA's
  changes, never all in one build.
- **Removed:** 72 classes nothing reaches (about 13,500 lines), one unused picture library, unused layouts, pictures
  and 112 unused values.

## Left for later, each with a proposed fix

1. **OpenSubtitles VIP accounts:** a VIP account is given its own server address, but the app looks for it under a
   name that never exists, so the ordinary address is always used. Subtitles still work. *Fix:* read the right name;
   needs a VIP account to test.
2. **522 methods nothing calls,** spread over many files. *Fix:* remove them file by file when a file is worked on.
3. **Picture-in-picture and the floating player:** NOVA leftovers, still wired into the player. *Fix:* take them out in
   a build of their own, with a playback check.
4. **The "Watching up next" setting** from NOVA is hidden but still read. *Fix:* remove it with its readers.

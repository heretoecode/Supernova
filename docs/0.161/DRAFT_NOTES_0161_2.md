# Saved as it stands, 25 Dec 2026 (paused by the owner)

Not a release: the draft of 0.161.2's notes, and what the last test runs said. Nothing here is started again until the
owner says so.

## Where it stopped
- **R437** (not yet an issue): with a very large library an order by title read its setting at every comparison, and every
  filter was taken apart again for every title. The code is in; `R437OrderOfThousandsTest` does not pass yet (it expects
  the sort title to count, and the setting for that may be off in the test).
- `WhereWasITest.moviesReopensOnItsFilm` failed once in the full run of this code here (3,027 passed); not looked into.
- `customTvStatisticsRebindWhenOnlyEpisodeStorageChanges` is gone: it guarded figures the page no longer shows (R433).

## The last emulator runs
- **Big library** (run 51678195301): search 486 MB and playback 506 MB (limit 450); Movies and Details are under it now.
  Files' Your Library tab 650 ms once (limit 400). Nine freezes of a second or more, 2.8 s at most: `CustomLibraryPage`
  (`studios`, `filter`), `SubtitleDiscovery.localBadges`. Two library copies are held: the whole one, and
  the user's view of it (`UserViews.lastView`, `PreviewPages.heroPoolSnapshot`).
- **Cuts** (same run): eleven kills and unplugs, every database whole. The three "problems" are the tool's: the page came
  back, but the tool compares the name of the page behind it. To look at: Details came back once on the Details tab
  instead of Extras ("Don't keep activities").
- **Soak**, four hours, 68 rounds (run 51659827103): no crash; memory, files and threads flat. The app's folders grew
  from 16 to 160 MB: say what grew.

## The draft notes

### 0.161.2 (code 1621) — in development

COUNT more faults from the deep audit. Proof in `DONE_CHECKLIST.md`; judgement calls in `JUDGEMENT_CALLS_0161_2.md`.

**Backups**
- One film without an online number (R428), or one file no scan could find online (R432), no longer stops the whole backup
  or the restore

**Trakt**
- Signing in tells Trakt nothing until you switch it on (R425); Send everything and Fetch everything work (R426)
- Marked as watched shows at once, whether or not Trakt answers (R427)

**A poor connection**
- A film goes on by itself when its server is back within a minute (R421)
- After a dropped connection, Windows shares and SFTP folders open again without starting the app afresh (R420)
- A server that goes quiet is given up in good time (R415), and one that is off is not said to have lost the file (R422)
- Opening Settings leaves the newer SMB and SFTP methods on (R424)

**Files with odd names**
- A `#`, `?` or `%` in a name no longer hides its description, picture, subtitles or resume point (R407 to R409)

**Library**
- Going from ten thousand films to a thousand shows no longer holds the app until Android ends it (R431); a library page
  no longer adds up the whole library each time it is drawn (R433)
- The remote stays on its film while a scan fills the library (R435)
- Details no longer builds a second, hidden page behind the one you see (R436)
- "No movies yet" is not shown at the start over a full library (R418)
- A folder added just after another is looked in too (R412); a media server found just as it is looked for isn't missed (R410)
- A show matched anew keeps its page (R411); Remove pressed twice in Missing files is fine (R414)

**Around the app**
- What the app kept for itself and no longer needs is cleared away (R434); your videos and what lies beside them are never
  part of it
- Thousands of lines of old screens nothing opened are gone
- Every card on the Shield's home screen opens its own title (R423)
- Settings comes back on its row (R429); Details' tabs no longer vanish and pop back (R430)
- Closing "no screensaver settings on this TV" doesn't end the app (R413)

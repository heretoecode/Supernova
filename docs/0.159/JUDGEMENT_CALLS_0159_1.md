# 0.159.1 judgement calls (BRIEF_0159_1)

Calls made without asking the owner, each with its reason, so any can be changed later.

## The run
1. **Item 8 (the loaders batch) parked** — owner, 17 Dec: code and test everything else, then pause with no APK;
   the owner decides between item 8 and building the APK.
2. **No separate 0.158.26 APK** — owner's choice. 0.158.26 keeps its version, release notes and What's New entry;
   its changes ship inside 0.159.1, and the measurements count it with 0.159.1.
3. **Brief H item 42's old screens** (match search, subtitle wizard and downloader, old licences and "more"
   settings) stay: each is still opened from live code and none has a Supernova page sheet to hand over to. Listed
   under "Kept, needs a design" in the report.

## Step 1
4. **R194: Android backup turned off** rather than excluding `credentials_db`: Supernova has its own backups, and one
   switch can't miss a file.
5. **R194: old password rows dropped, not moved** (the brief: the owner re-enters logins).
6. **Put.io: the host labels for put.io kept in the WebDAV code**, so a Put.io WebDAV connection the owner adds still
   shows a friendly name.
7. **Backups: unknown entries and settings are skipped** on restore (a backup holding Put.io settings restores
   everything else).
8. **MediaLib's provider-discovery gate left in, inert**: removing it needs a library patch for no visible gain.
9. **Slow work: the time recorded is the whole main-thread message** that held the slow call (StrictMode gives no
   duration of its own); the call site is the first Supernova frame outside the diagnostics code.
10. **Memory trend reuses the per-minute performance reading** (app heap, native, graphics) instead of a second
    timer; the screen at the peak comes from the same reading.

## Step 2
11. **A show's Details got its own host screen** (`PreviewShowActivity`): Supernova's show Details was drawn inside
    NOVA's `TvshowActivity`, so removing that screen needed a new home; the page itself is unchanged.
12. **Fast-forward and rewind on a show's Details no longer jump to the next or previous show** (a NOVA
    shortcut on the old screen; Supernova's Details never had it in its sheet).
13. **Remove from library closes Details** with the notice "X left the library", as films already do.
14. **Episodes are grouped by season number** from the show's episode list, and Play's next episode is chosen by the
    series journey with every episode tagged with the show's online id (so copies of one show count as one).
15. **The network screens were reachable only from dead code** (the old network panel branch of `PreviewPages`,
    never built since Files replaced it), so they went with no hand-over needed.
16. **Collections were a closed island** (only NOVA's old home made collection cards), so they went whole.
17. **WebViewActivity kept**: web links (e.g. licences, trailers' pages) have no Supernova page; a QR code would be
    the design. Listed under "Kept, needs a design".
18. **The Shield's home-screen rows are removed once per app run** (a background delete of every channel the app
    published), so rows from before the update go on the first start.

## Step 3
19. **Sentry's breadcrumbs became debug log lines** in FileCore and MediaLib (library patches), keeping the call sites.
20. **Dead code: the reachability walk and a resource sweep instead of R8's `usage.txt`**: the release build's
    usage report can't be read from this container, and the walk plus three sweeps found the same kind of file.
    Supernova's own tested data pieces for future designs (27 files, e.g. `RelatedTitles`, `LibrarySearch`) are
    kept; the NOVA leftovers and retired Supernova UI went.
21. **Flags (`region_*`, `lang_*`) kept**: they are loaded by name through `getIdentifier`. `stat_notify_scraper`
    kept: a MediaLib patch names it.
22. **Ratchets: the warning counts start as "not recorded"** and the first green conformance run prints them; they
    are then stored by hand and may only go down. Build warnings are counted as distinct `warning:` and Kotlin
    `w: ` lines in the build log; lint warnings from lint's XML reports.
23. **No giant file split in this build**: none of the five was worked on along a clear seam (the brief: only then).
24. **Measurements run inside the conformance run**: GitHub's artifact store can't be reached from this container.
    The 0.158.25 figures come from its signed APK (run 48792311779); method count is the dex files' method
    references, the usual figure.

## Signing
25. **Version code 1607, not 1591**: the rule "version × 10 + point" gives 0.159.1 the code 1591, below 0.158.25's
    1605, and the Shield would refuse it as an update. The brief says "the code after 0.158.26's", so 1607; from 0.159
    on, codes simply keep rising (`tools/test_foundation_preparation.py`).
26. **What's New keeps one "current" list**: 0.159.1's notes go on top of 0.158's point releases, and the entry now
    points at `docs/0.159/`.
27. **A test-worker crash rerun, not a fix**: conformance run 50133968838 ended with a test JVM killed by SIGABRT
    (exit 134) and no failing test, on source that differed from the green run 50124317152 only by the signing gate's
    class list and documents. The same commit was run again (50142876927) and passed; that run was signed.
28. **The signing gate's required classes**: `PutioServiceRowTest` (deleted with Put.io) is replaced by
    `PutioRemovedTest`, which proves the removal.

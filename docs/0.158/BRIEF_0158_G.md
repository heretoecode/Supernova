# Brief 0.158.25: walkthrough fixes, approved changes and the 11 Dec diagnostics (owner, 11 Dec 2026)

One small build, one signed APK: **0.158.25 (code 1605)**. Written from `REVIEW_0158_24.md` (every R and P number
below is a section there) and the page sheets. Follow CLAUDE.md throughout: Definition of done (every item a line in
`DONE_CHECKLIST.md` with a test that failed before and passes after, and a render **beside its approved mock-up** for
every visual item, at the Shield's real size and density), "not proven" items never stop the run, release notes and
What's New for the APK, `main` and the README forward at signing, a walkthrough list after signing.

## How this run works
- One step. Build everything below → conformance → fix what fails → sign (standing approval). While a run goes,
  watch it with a background watcher and fix failures.
- Once signed: push; release notes and What's New entry; walkthrough list (page by page, "not proven" first);
  `main` and README forward; `PROJECT_STATUS.md`; then one short message to the owner and end. No `send_later`
  after signing.
- Don't stop for questions: use RULES.md and the page sheets; list judgement calls in `JUDGEMENT_CALLS_0158_G.md`.
- Usage limit hit: `send_later` just after the reset, naming this brief and the next item.

## Before item 1
1. Merge `claude/modest-rubin-x43t7z` (discussion 10: review notes, page sheets, mock-ups, this brief) into the
   working branch `claude/supernova-github-access-yfhe89`.
2. Diagnostics are already read: the report of 11 Dec 01:51 (R46–R53 below). No new report needed.

## Bugs first (the owner's rule)
1. **R42** Movies and TV Shows: no **Customise page** in the toolbar. It stays only on pages the owner made
   (Documentaries). Test: the toolbar of each built-in library page has no Customise page; an own page has it.
2. **R41** Library pages: holding Down scrolls the grid at an even speed while the key is held, easing out only on
   the last row (no per-row ease-out "steps"). Applies to every grid page. Test with a held key (repeat events):
   scroll offset grows evenly between rows; one press still moves one row with the ease.
3. **R45 + R51** Preparing playback: shows nothing until the logo, badge, lines and backdrop are all ready (from
   cache first; fetched at focus), at most about 300 ms, then appears whole with one fade; never a stand-in title
   that is replaced. **One id for the logo** (the show's / film's catalogue id, never the file's library id). It
   stays until the first video frame and cross-fades into it (no black gap). The player's title block is the same
   component with the same lines (incl. the year / genres line). Diagnostics: `prepare_ready`, `first_frame`, and
   the backdrop request logged. Tests: each element drawn once; one logo request per play; render beside
   `docs/design/proposals` Preparing playback mock-up (P110).
4. **R50** The old second SFTP source: the stale-source clean-up (R36) also removes it from the scanner's list; a
   source that fails sign-in three times in a row is paused and shown as "Needs a look" on Connections. Test: a
   source removed from Connections is never scanned; three auth failures pause it.

## From the diagnostics (11 Dec report)
5. **R46** Library reads: one read queue for the whole app (a new request replaces a waiting one, never runs beside
   it; at most one at a time), and find and fix what the ~5 s "build" step does (likely the whole library rebuilt per
   page instead of what changed). Test: seven requests in a burst run one at a time; build time logged.
6. **R47** No settings written during playback: the resume point, last-played time and the preview's time are held
   in memory and written once on pause, stop or leaving the player. Test: an hour of simulated playback writes
   nothing until pause.
7. **R48** The "setting changed back within a minute" signal counts only settings the owner changes on a settings
   page. Test: resume-point writes never count.
8. **R49** Off the main thread: network-discovery start on the network page; the folder-name pattern in
   `FilesPage.showFolder` built once; the Settings preview list set up lazily. Tests: no main-thread work over 100 ms
   in each case (or the pattern compiled once).
9. **R52** Report tidying: each app exit logged once (not again at every start); the "text ends in …" look check
   skips the hero's two-line synopsis; Home hero checks labelled Home, not Movies; time in Settings labelled Settings.
10. **R53** Timings: look at the 4.1 s cold start, TV Shows → Files 1.3 s and This Device 1.0 s; fix what is cheap,
    note the rest. Check whether subtitles were truly absent in the 8 plays or not looked for.

## Approved changes
11. **R40** Home hero: the first change comes one interval (8 s by default) after the last key press, then every
    interval (RULES §14, HOME.md). Test with a fake clock.
12. **P117** Player: pause / play and Settings as round glass buttons, 60 px at 1080p (RULES §19, PLAYER.md,
    `player-buttons/tv/01`, option 3). Render beside the mock-up, focused and not.
13. **P118** Files › Connections › Top Folders: **Open · Exclude · Remove**; Remove as on a folder in the
    connection's form (P61). One folder left: Open on the connection browses it straight away; several: Top Folders
    (FILES.md). Tests for both paths.
14. **P119** What's New starts at 0.133: remove 0.1–0.132 from `assets/foundation/release-history.json`; update the
    tests that count entries (e.g. `AboutCreditsTest`).
15. **P120** Settings › About redesign (SETTINGS.md › About; `about-redesign/tv/05`, `06`, `09`, `10`, `11`; RULES
    §13 exception): two columns, no pop-ups; What's New notes grouped by page with icons (Home · Library pages · Files
    · Search · Details · Player · Preparing playback · Settings · General); Earlier versions; Services opening in
    place with what it supplies, required wording and a 128 px QR code, each service's **official logo in white**
    (find the real marks; a traced white mark where none exists); Open-source licences opening in place with Read the
    licence and "Source <site>" on two lines and a QR code to the project's site; licence text in the right column
    with Back to the list. Replaces R43 and R44 (no shrinking panels, no stray corners). Old About screens stay on the
    no-old-screens list. Renders beside each frame. Release notes for 0.158.25 already grouped by page.

## NOVA fixes (owner approved all five, 11 Dec; `NOVA_SINCE_669.md` › "Checked again 11 Dec")
Bring in NOVA's own commits (6.6.10–6.6.12, aos-AVP `nova`, aos-MediaLib and aos-FileCoreLibrary `v6.6`) for these
only; keep our changes where they overlap; a test for each, as NOVA's tests or our own. Not the library bundle
(FFmpeg 9.1 etc.), not N3, not sshj.
16. **Playback that doesn't fail silently:** clean exit when a video can't open; another copy tried when a source or
    its encoding fails (fits Play Which Copy, J2: the chosen copy first, a notice when the other plays); the next
    episode prefers the copy in the same folder; crash when the video output ends; late video info ignored after the
    player closed; MediaCodec buffer release not retried.
17. **Lip sync:** A/V drift recovery, fewer audio underruns, sync with plain PCM and at other speeds, a positive
    audio delay kept on PCM fallback; AC3 recoding completes and decoded audio is delayed correctly while recoding.
18. **Refresh rate:** the choice no longer depends on the TV's mode order or rounding and never falls below the
    film's rate; playback survives the TV changing refresh rate and a notification sound.
19. **Subtitles:** UTF-16 subtitle files load; subtitles drawn on the OpenGL overlay are properly transparent.
20. **Library matching:** TMDB caches per refresh; a show cached only when every season succeeds; plot and artwork
    refreshed on a whole-show rescrape; original show language kept across episode saves; no extra scraper pass when
    nothing is left; older viewings never overwrite a newer watched status. If this item keeps the build red, sign
    without it and list it as not built.

## After signing
- Release notes, What's New (grouped by page, P120), walkthrough list, `main` and README forward, PROJECT_STATUS.
- The not-built list: anything not done, with why.

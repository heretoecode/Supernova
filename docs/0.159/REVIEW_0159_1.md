# Review of 0.159.1 (with 0.158.26)

Walkthrough notes for 0.159.1. R numbers carry on after R198 (R196–R198 are in `docs/0.158/REVIEW_0158_25.md` ›
"For 0.158.27"). Everything here opens the next coding run (the refinement run), ahead of the engine build.

## The owner's checklist

- Tickable page-by-page list (claude.ai artifact "Supernova 0.159.1 walkthrough", slug
  `b121f825-70de-40c7-99c9-f9de2caef270`; its ticks and notes are readable with the artifact's db). The owner points
  out issues page by page and, before leaving each page, asks what is still unchecked there.

## Installed

- **0.159.1 installed on the Shield on 17 Dec, after 22:40 local time** (owner). Anything in a diagnostics report
  before then is from 0.158.25 and can be ignored when reading it.

## Decided 17 Dec, before the walkthrough

- **Item 8, the loaders batch (owner, 17 Dec): scheduled for the next coding run.** It also takes out the three
  NOVA screens only NOVA's old home still names: `VideosByListActivity`, `LocalListingActivity`,
  `ExtStorageListingActivity`.
- **Four NOVA screens approved for deletion, no replacement (owner, 17 Dec):**
  - `VideoSettingsLicencesActivity`: About's open-source licences (Brief H) already show the licence text.
  - `VideoSettingsMoreLeanbackActivity`: anything still used moves into Supernova's Settings (listed for the owner
    in the run's judgement calls); the rest goes.
  - `HelpOverlayActivity`: NOVA's help layer; no Supernova page uses it.
  - `MainActivityStereo`: NOVA's 3D entry point.
- **The six "needs a design" screens (owner asked for their replacements, 17 Dec).** Traced: five already have an
  approved Supernova design, so the job is rewiring their last routes, not drawing new pages.

  | NOVA screen | Still opened from | Approved replacement | Where it sits |
  | --- | --- | --- | --- |
  | `ManualVideoScrappingActivity` (Fix match, film) | Library Care's old activity and panel, Search's fix | Fix match page, `fix-match-0158-25/tv/01` (`PreviewMatchSearch`) | Files › Library Care › Fix match; opened from Details, library pages, Files, Search |
  | `ManualShowScrappingActivity` (Fix match, show) | the film fix's "whole show" step | Fix match page, `tv/02`–`03` | the same page, whole show or one episode |
  | `SubtitlesDownloaderActivity2` | Details' and an episode's Subtitles › Find subtitles online | the player's Download subtitles list, `refine-0158-19/tv/04` (DETAILS.md, PLAYER.md, R116) | on top of the Subtitles side panel, in the player and on Details |
  | `SubtitlesWizardActivity` | the player's "choose subtitles", NOVA's old Details | the Subtitles side panel (Built In · Subtitle Files · Online), DETAILS.md `tv/08` | the player's and Details' Subtitles panel |
  | `FolderPicker` | nothing (the fonts folder uses Android's picker) | the one folder picker, RULES §7b, `refine-0158-19/tv/07` | Settings › Subtitles › Custom fonts folder |
  | `CredentialsManagerPreferenceActivity` (saved logins) | NOVA's old settings only | **none proposed**: each connection keeps its own password (Files › Connections › Edit: Password, Remember password; R194 seals them) | delete |

  **Approved (owner, 17 Dec): all six go in the next coding run** (rewire to the approved pages, then delete). Note: Custom fonts folder today opens
  Android's own folder picker, which RULES §7b says never to use; moving it to the one folder picker fixes that.

  **Why they were kept (17 Dec):** the 0.159.1 brief said to keep a screen when "no page sheet covers it"; the run
  read that by screen name and missed that DETAILS.md, FILES.md, PLAYER.md and SETTINGS.md cover these jobs (DETAILS.md
  even lists the subtitle wizard and old downloader as screens that must never open). **For the next brief:** name
  each old screen with its replacement page (the table above), and check a sheet's job, not a class name.

## Decided 17 Dec, the rest (owner: "I'll follow your recommendation on all of them")

- **R94, studio and network logos:** on `docs/POLISH_AFTER_0160.md`. The next coding run does only the small part:
  networks show the TV icon, studios the building (as approved; today every row shows the building).
- **Judgement calls:** 0.159.1's 28 and Brief H's stand. Read through; nothing to change. One to watch: call 27, a
  test worker crashed once (SIGABRT, no failing test) and passed on a rerun. If it happens again in the next run,
  find the cause rather than rerunning.
- **End of the walkthrough:** a diagnostics report after a few days of normal use; **the engine gets a coding run of
  its own** (0.159.2, after the refinement run); **NOVA is checked** for anything after 6.6.15 at that run's go-ahead.

## Walkthrough findings

Screenshot `Supernova_20261217_225322.png` (Hold-Home, Home after a cold start, 22:53) and the diagnostics report of
22:57 (0.159.1, code 1607).

- **R199 — cold start: Home's hero pushed to the top of the screen (owner, 17 Dec; bug).** Measured: the hero's top
  edge at **8 px** (1080p), not 112 (`TvLayout.heroTop`); its size is right (about 1814 × 818). It corrects itself
  when the hero changes or when you leave Home and come back. Every cold start. **Likely cause (read in code, not
  proven):** `PreviewPages.pinHeroTop` (R183) measures the card's place on screen during the first layouts and lifts it
  with a negative top margin; the new margin is added to the old one (`Math.min(0, wanted) + Math.min(0,
  margins.topMargin)`), so a measurement taken while the window is still settling lifts it too far and nothing ever
  lowers it again until the card is rebuilt. **Fix:** set the margin from where the card would be with no margin (never
  add to the last one), and correct downwards as well as up; a test that lays Home out first at a wrong offset and
  then settled, and checks the hero ends at 112.
- **R200 — the background is not black (owner, 17 Dec; bug).** Measured on the screenshot: **#111215** with speckle
  everywhere (sampled across the page; the most common pixel by far). **Cause (read in code):**
  `PreviewUtilityBackground.drawSpeckle` fills black, then draws the speckle bitmap over the whole screen, and that
  bitmap is opaque: every pixel without a grain is the old base #111215 (`speckle()`, `baseR/G/B` 0x11 0x12 0x15). So
  the black never shows. The R176 test checked the constants (`SPECKLE_BASE`, `FADE_COLOUR`), not the pixels on the
  screen, so it passed. **Fix:** grains on a transparent bitmap (or base 0), mixed towards white from black; a test that
  reads the rendered pixels of Home, Details, a library page, Files and Settings away from the grains and requires
  #000000. **The black-background refinement round can't start until this is fixed:** the owner hasn't seen black yet.
- **R201 — diagnostics: "Memory trend: no readings in this report"** though the report holds 46 `memory_sample` and
  199 `performance_trend` lines (0.159.1 item 4). The trend reader finds none of them. **Fix:** make the summary read
  them; a test from a real export's lines.

### Also spotted (same screenshot, measured)
- ~~R202 — slivers of the previous and next hero at rest.~~ **Not a bug (owner, 17 Dec):** the slivers at both edges
  at rest are wanted, as a sign that there are more heroes either side. HOME.md updated (it said "during the move
  only").

### From the diagnostics report (what the screen doesn't show)
- **Slow work on screen (the new catcher works):** in about 15 minutes of use, file reads on the main thread held
  the screen for long stretches: `PreviewMetadataCache.readLocked` (154 times, 18.8 s in all, slowest 0.5 s),
  `CardPosters.copyFile` (87 times, 14.8 s), `ArtworkRecovery.missingLocal`, `CardPosters.prefer`,
  `FilesPageData.devices` (slowest 0.9 s), `HeroExclusions` and `LibraryHealth.state` (0.8 s each). **Recommended:**
  the speed build (ROADMAP › 0.159) takes these first, worst first, each moved off the main thread with a test.
- **Library read ran twice at once, four times; a scan straight after itself once.** For the speed build.
- **One of three start-ups over 5 s.** For the speed build.
- **Text cut short:** Home's hero title once, three on Movies. Check on the Shield while on those pages.
- **No crashes. Nothing played yet.**

### More screenshots (17 Dec, 23:01–23:03: Home's More menu, Continue Watching's long-press, a library page's
long-press, the player's Subtitles panel, a show's Details)
- **Background (owner asked, 17 Dec):** confirmed: the speckle stays; only its base goes from #111215 to pure
  black (RULES §1, R176). That is the part that never reached the screen (R200).
- **R203 — the age badge shows where the rating came from (owner, 17 Dec; bug).** Wild Scandinavia's Details:
  the badge reads "12 · From the DE rating 12". **Fix:** the badge shows the rating only, converted to the UK scale
  as P126 says (DE 12 → 12); no "From the … rating" text anywhere (owner: "I don't need the text and where we're
  getting it from"; replaces P126's note on the Details tab). Diagnostics may still record where it came from.
- **R204 — menus lost the lines between their groups (owner, 17 Dec).** Every grouped menu (Home's More,
  long-press on a row or library page) and the player's panel now separate groups only by their headings. Cause:
  R189 (14 Dec) approved headings "sentence case, white, on the left, with an icon, no lines", meaning the old centred
  words between two lines; the build took "no lines" to mean no separating line at all. RULES §9 still says each
  group heading is followed by a thin line. **Proposed (waiting for the owner):** a thin line across the menu above
  each group's heading except the first, in the same line style as between rows, with the heading's usual gap below
  it; one change in the shared heading piece, so every menu and panel gets it. **Mock-up** `menu-lines-0159/tv/01`
  (long-press menu) and `02` (the player's Subtitles panel); Drive "2026-12-17 Menu lines". The line runs the full
  width of the menu or panel (row lines in panels stay inset), so a group line reads differently from a row line.

### Also spotted (measured on the 23:01–23:03 screenshots)
- **R205 — Home's More button stays filled grey while its menu is open** (23:01:48). RULES §2: a button that opened a
  menu goes back to its resting look (the outline). The Continue Watching long-press (23:01:59) is right.
- **R206 — Text size and Background opacity in the player's Subtitles panel show no ‹ ›** (23:03:25), while
  Vertical position does. RULES §8: a value with three or more choices always shows ‹ › (soft at rest, about 45 %).

**Approved (owner, 17 Dec):** R199, R200, R201, R203, R205, R206 for 0.159.2. R204 waits for the mock-up's approval.

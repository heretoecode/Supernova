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

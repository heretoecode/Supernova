# 0.158 — done checklist (proof, or it isn't done)

Owner, 30 Nov 2026 (CLAUDE.md › Definition of done 7; BRIEF_0158_C › "Before anything else"). One line per item of
items 10–17 and every P-note. `tools/test_done_checklist.py` runs in conformance and fails the build if a line marked
**done** names no test, names a test that isn't in `src/test`, or has no render (a `PreviewPagesTest.capture` name
written by a test, or a file in the repository). Anything not proven says so, with what was tried; it never stops
the run. "Fails before" evidence for each fix is in `docs/0.158/proof/` and the fix's commit message.

Status words: **done** (test + render, fails before the fix, passes after) · **not proven** · **not started** ·
**in progress** · **earlier run** (built in 0.158.8–.12 without a proof line; re-proven only when touched) ·
**left out** / **held back** (owner's decision).

| Item | Test | Render | Status |
| --- | --- | --- | --- |
| 12 R2 — own library page: solid bar under the top bar when scrolling (P14) | `R2OwnPageTopBarTest.ownPageRunsBehindTheTopBarLikeMovies` | `r2-own-page-scrolled`, `r2-movies-scrolled` | done |
| 12 DT3 — Details hero and rows cut off left and right (P19) | `DT3DetailsEdgesTest.movieHeroAndRowsAreWhole`, `DT3DetailsEdgesTest.episodeHeroAndRowsAreWhole`, `DT3DetailsEdgesTest.showHeroAndRowsAreWhole`, `DT3DetailsEdgesTest.seasonHeroAndRowsAreWhole` | `dt3-show-episodes`, `dt3-movie-more-like-this`, `dt3-episode-extras` | done |
| 16 D19 — crashes record class, message and stack | `D19CrashRecordTest` | — | not proven (no render: not visible on screen; test only) |
| 16 D20 — a 404'd show stops retrying and goes to To fix | `D20TmdbGoneTest` | — | not proven (no render: background behaviour; test only) |
| 16 D21 — a TV poster whose cached file is gone is fetched again | `D21ArtworkRecoveryTest` | — | not proven (test only; needs the Shield's diagnostics to confirm) |
| 16 D22 — offline: back off quietly, retry when the network returns | `D22OfflineTest`, `D22OfflineSeverityTest` | — | not proven (test only; background behaviour) |
| 16 D23 — one scan scheduler honouring the 6-hour rule | `HourlyScanDefaultsTest.freshConfirmedSetupScansEverySixHoursAndPreservesExplicitOff` | — | not proven (test only; next report shows the scan count) |
| 16 D24 — a delete names its reason | `D24DeleteReasonTest` | — | not proven (test only) |
| 16 D25 — thumbnails fall back quietly | `D25ThumbnailFallbackTest` | — | not proven (test only) |
| P1 — Supernova crashes when playing | `P46CrashSafetyNetTest`, `D19CrashRecordTest` | — | not proven (cause unknown: the 27 Nov crashes left no trace; D19 now records it and P46 returns to Home) |
| P2 — Reconnecting a server leaves stale copies (the cause, owner's diagnosis) | `P2ConnectionIdentityTest`, `P2ConnectionGoneTest` | — | not proven (built: reconnecting re-links; copies whose connection is gone flagged in Missing files; needs the owner's library to confirm) |
| P3 — Versions for TV episodes | `P3EpisodeVersionsTest` | — | not proven (menu built; greyed unavailable copies with reason not built; render to come) |
| P4 — MobLand S2 E9 still listed; Delete says "Couldn't delete the file" | `P2ConnectionGoneTest`, `P4DeleteGoneConnectionTest.theMessageSaysTheConnectionWasRemoved` | — | not proven (built: it shows in Missing files, and Delete on a copy whose connection was removed forgets it and says "Its connection was removed, so it was taken out of the library"; the words are tested, a render of the notice to come with the signing render run) |
| P5 — Missing files never flags anything, and the row is information only | `P5MissingRowTest`, `FilesPageTest.opensOnThisDeviceAndLibraryCareSaysNoneWithoutAnArrow` | — | not proven (row built: Check now; the stale copies themselves wait for P2; render to come) |
| P6 — Wrong matches nobody flags | `NameTmdbIdTest` (MediaLib), `P6MatchSanityTest`, `P6MatchSanityTest.checkMatchesListsTheMismatches` | — | not proven ((b), (c) and (d) built: Check matches now also lists every film and episode whose name shares no word with its file or folder, with Fix match · It's right; (a) the matcher's cause not found: the owner's two files need the diagnostics report's match record (which source led there); the owner's [tmdbid-…] naming already stops it) |
| P7 — Launch focus on Home in the top bar (owner, 27 Nov) | — | — | not proven (built in MainFragment's first draw; no launch test exists yet) |
| P8 — The current carousel dot doesn't fill | `P8CarouselDotTest` | — | not proven (fill now follows the clock: works with animations off; filling still waits for 30 s idle, as HOME.md) |
| P9 — Remove from Continue Watching (owner, 27 Nov) | `P9ContinueWatchingMenuTest`, `P9NoticeTest.noticeOffersUndoAndMarkAsUnwatched` | — | not proven (menu row, Undo and Mark as unwatched built and tested; the render draws the notice's buttons without their words, a limit of the test render with that button style, so the picture can't prove it) |
| P10 — Mark as unwatched on every library long-press (owner) | `P10EpisodeMenuTest`, `P9ContinueWatchingMenuTest` | — | not proven (episodes, films and shows: started titles now offer Mark as unwatched) |
| P11 — Remove from library on every long-press (owner) | `P10EpisodeMenuTest` | — | not proven (episodes built; films and shows already had it) |
| P12 — Toolbar buttons are still the old big boxes | `P12ToolbarTest.toolbarButtonsAreSmallBoxesWithTheLineClose` | `p12-library-toolbar` | done |
| P13 — A jump when focus moves from the toolbar to the first poster | `P13GridJumpTest.firstPosterDoesNotJump` | `p13-first-poster-focused` | not proven (the test follows the poster frame by frame over three rounds and finds no back-and-forth and the same resting place each time, without any change: the jump wasn't reproduced off the Shield, so no fix is claimed; check on the Shield) |
| P14 — Your own library page: the solid bar under the top bar | `R2OwnPageTopBarTest.ownPageRunsBehindTheTopBarLikeMovies` | `r2-own-page-scrolled` | done |
| P15 — The Details tab's icon and word are far apart | `P15DetailsTabsTest.tabsAreSmallBoxesSizedToTheirWordsAndClearOfTheLine` | — | not proven (measured: small boxes sized to their words, clear of the line; the render showed the tabs cut off at the foot, a render scrolled to them is to come) |
| P16 — Tab buttons are still big boxes | `P15DetailsTabsTest.tabsAreSmallBoxesSizedToTheirWordsAndClearOfTheLine` | — | not proven (measured: small boxes sized to their words, clear of the line; the render showed the tabs cut off at the foot, a render scrolled to them is to come) |
| P17 — The focused tab sits on the separator line | `P15DetailsTabsTest.tabsAreSmallBoxesSizedToTheirWordsAndClearOfTheLine` | — | not proven (measured: small boxes sized to their words, clear of the line; the render showed the tabs cut off at the foot, a render scrolled to them is to come) |
| P18 — Tab content starts at different heights | `P18TabHeadingsTest.everyTabSpacesItsHeadingsAlike` | — | not proven (one heading rule measured on Episodes and Extras; the first render showed the page at rest, a render scrolled to the tabs is to come) |
| P19 — Hero and rows cut off left and right | `DT3DetailsEdgesTest` | `dt3-show-episodes` | done |
| P20 — "New episode every Sunday": the text isn't centred in its pill, and the pill sits far above the logo | `P20NextEpisodePillTest` | — | not proven (words centred; the pill now sits 22 px above the logo's first drawn row, measured from the picture (`aLogoIsMeasuredFromItsFirstDrawnRow`); a render with a real logo needs the Shield) |
| P21 — Deleting an episode opens an old warning, not ours | `P21OneDeleteWarningTest` | — | not proven (episode, several episodes and season deletes use the one warning; render to come) |
| P22 — The shade behind the controls ends in a hard line | `P22ControlsShadeTest` | — | not proven (one long eased shade built; render beside the photo to come) |
| P23 — Playback Settings' Audio and Subtitles tabs: values don't line up | `PlaybackSubtitlePanelTest.valuesEndAtOneRightEdgeAndDelaysUseChevrons` | — | not proven (built and measured: every value ends at the switches' edge on Audio and Subtitles, delays step ‹ ›; renders `p23-audio-values`, `p23-subtitle-values` come with the signing render run) |
| P24 — Search is very slow with no sign of life | `P24SearchingTest` | — | not proven ("Searching…" with the ring built; the 30 s itself not measured or fixed: needs the diagnostics' search times) |
| P25 — Up from the first result jumps to the keyboard | `P25SearchUpTest` | — | not proven (Up goes to the top bar; render to come) |
| P26 — No outline on any menu, panel or pop-up | `P26PanelOutlineTest.theSharedGlassHasTheOutlineAndADarkShadowOutside`, `P26PanelOutlineTest.menusAndPopUpsHaveTheBrightOutline` | `p26-panel-outline-shadow` | done |
| P27 — The age badge is cut off in the player | `P27AgeBadgeTest` | — | not proven (the badge's line now holds the whole box; render in the player to come) |
| P28 — Smoother hero changes (owner, 27 Nov) | `P28HeroFadeTest` | — | not proven (built: the 600 ms cross-fade, old words out before the new come in, the dot moves at the midpoint; a still render can't show a fade, so this needs the owner's eye on the Shield) |
| P29 — The artwork edge's inner shade is a hard band | `P29ArtworkShadeTest` | — | not proven (soft fade built; render beside the photo to come) |
| P30 — The toolbar line sits too far below the buttons | `P12ToolbarTest.toolbarButtonsAreSmallBoxesWithTheLineClose` | `p12-library-toolbar` | done |
| P31 — Down from the top bar into a page with tabs lands on the open tab, never on content | `P31FilesEntryTest`, `SettingsWorkspaceTest.sevenTabsOpenOnPlaybackAndBackGoesToTheTabThenOut` | — | not proven (Files built and tested; Settings opens with focus on its open tab, tested; Details opens on the hero's first button by design (CLAUDE.md: hero cards show focus on their first button), and its tabs are reached by Down from the hero, never from the top bar, so nothing to change there) |
| P32 — Up through a long list jumps to the tab before the list is back at its top | `P32UpThroughListTest` | — | not proven (Files: Up walks row by row; render to come) |
| P33 — Your Library can't be scrolled back up | `P33YourLibraryUpTest` | — | not proven (Up scrolls back before leaving; render to come) |
| P34 — After a trailer, focus is lost | `P34TrailerFocusTest` | — | not proven (trailers built; other videos returning to their card not checked) |
| P35 — The Extras player isn't the approved window | `P35TrailerWindowTest.openedWindowIsCentredOverTheWholeScreen`, `P35TrailerWindowTest.windowIsTwoThirdsAt1080p` | `p35-trailer-window` | done |
| P36 — "On Disney+ / Prime Video / Netflix" opens the app, not the title | `P36AppSearchTest` | — | not proven (app search with the title before the app's home, and the launch recorded; needs the Shield with the three services) |
| P37 — Posters pop in while scrolling a library page the first time | — | — | not proven ((c) late posters fade in, built; (a) laying rows out ahead was built and reverted: it upset the approved focus centring; (b) a small poster copy on disk not built: a new on-disk cache is a new moving part, left for the performance pass moved to the next version (judgement call, stability first)) |
| P38 — The YouTube mark is missing from the Extras cards | `P38ExtrasMarkTest` | — | not proven (red play mark drawn on every Extras card; render beside `details-v3/tv/18` to come) |
| P39 — Details' facts line shows the show's full TMDB counts, then corrects itself | `P39LibraryCountsTest` | — | not proven (library shows never use TMDB totals; render to come) |
| P40 — New titles show before they are ready | `P40UnreadyTitlesTest` | — | not proven (kept off Recently added, Home and the hero; Search still lists unmatched files) |
| P41 — Switching media pages from the top bar feels slow | — | — | not proven ((a) and (b) in place: focus moves at once, pages open after 250 ms; (c) keeping the four pages alive not built: the four pages share one list rebuilt per page, and splitting it is a rebuild of Home's engine, left for the performance pass moved to the next version (judgement call, stability first)) |
| P42 — Faster everywhere: a performance pass (owner, 30 Nov) | — | — | moved to the next version (owner, 3 Dec) |
| P43 — A general bug hunt (owner, 30 Nov) | — | — | moved to the next version (owner, 3 Dec) |
| P44 — An automatic focus walker (owner approved, 30 Nov) | `P44FocusWalkerTest`, `SettingsWorkspaceTest.settingsNeverLosesFocus`, `PlaybackSubtitlePanelTest.playbackSettingsNeverLoseFocus` | — | not proven (walks Details, the own page, Movies, Home, Files, Search, Settings and the player's Playback Settings: no focus lost from any item in any direction; a walker has no picture to render) |
| P45 — Screenshots compared with the approved designs (owner approved) | `tools/test_design_compare.py` | — | not proven (built: every render run compares the named renders with their approved mock-ups and writes `DESIGN_COMPARISON.md` with side-by-sides; it found Details' row headings too small (fixed). The rest of its "not like the design" list is mostly test data (blank artwork), read by eye) |
| P46 — A crash safety net (owner approved) | `P46CrashSafetyNetTest` | — | not proven (Home's return needs the Shield) |
| P47 — Subtitle files beside the video come first | `P47SidecarFirstTest` | — | not proven (any of your languages counts, and subtitle files beside SFTP and other network videos are now read with the player's own sidecar listing; needs the owner's library to confirm) |
| P48 — Faster playback start (owner approved, 30 Nov) | — | — | moved to the next version (owner, 3 Dec) |
| P49 — One shared pool of server connections (owner approved) | — | — | moved to the next version (owner, 3 Dec) |
| P50 — Diagnostics that cost almost nothing (owner approved) | `P50CheapRecordingTest` | — | moved to the next version (owner, 3 Dec) |
| P51 — A library spring clean (owner approved) | — | — | moved to the next version (owner, 3 Dec) |
| P52 — "Mark this moment": left out (owner, 30 Nov) | — | — | left out |
| P53 — Fade bands on every scrolling menu and panel (owner, 30 Nov; RULES §16) | `P53FadeBandsTest.bandsShowOnlyWhereThereIsMore` | — | not proven (built: menus, side panels and floating panels; test fixture fixed, render to come) |
| P54 — the app closes by itself; SFTP videos fail to open (owner's diagnostics, 3 Dec; the Shield was on 0.158.13, now 0.158.16) | see P54a–d | — | split into P54a–d below; the SFTP subtitle listing (P47) is held out of network folders as a precaution (`P47SidecarFirstTest.networkVideosAreNotListedWhileSftpPlaybackIsInvestigated`), but it is not the cause |
| P54a — ShowScraper4 toLowerCase crash in the background series look-up closes the app | MediaLib `ShowScraper4NamedIdTest` (fork 329ad8a) | — | done, not visual: a named match keeps its original title, a missing one reads as the title, and a failed automatic look-up is noted and skipped |
| P54b — PlayerController.onKey setFocusable on null after a failed open | `P54PlayerKeyTest` | — | done, not visual |
| P54c — SFTP open fails at once, 0 bytes, message "null" (since 26 Nov, .9–.16) | `P54OpenFailureTest` | — | not proven: the cause is not found yet. Done so far: a failed network open now records each cause's class and, when it names no server, path or account, its message (FileCore patch `filecore-supernova158-open-failure`). The stale pooled session check waits for that report, as the SFTP session code is NOVA's and the next report will name the fault |
| P54d — backup stops at "Unsupported saved setting value: ui_lang" | `PortableSettingsRegistryTest.theInterfaceLanguageFollowingTheSystemIsBackedUp` | — | done, not visual: "syst" is accepted; an unreadable setting is skipped with a note instead of stopping the backup |
| D-0312 — from the owner's 3 Dec report, lower priority: memory over budget (Details peak 467 MB, playback 473 MB), TvshowActivity slow frames 18.5 %, 164 focus slips | — | — | moved to the next version (scope cut, stability work) |
| S5 Whole page — seven tabs, opens on Playback (or the last tab), rows with icon, name, second line, control on the right | `SettingsWorkspaceTest.sevenTabsOpenOnPlaybackAndBackGoesToTheTabThenOut`, `SettingsWorkspaceTest.settingsNeverLosesFocus` | — | not proven (seven tabs, opens on Playback with focus on the tab, rows with icon, name, line and control, steppers and fade bands were built in earlier versions; the walker finds no lost focus; renders `tab-0`…`tab-6` with the signing render run) |
| S5 Playback — General, Resume, Skipping (four choices), Picture, Streaming (from Advanced) | `SettingsWorkspaceTest.advancedRowsLiveOnTheirOwnTabsAndLibraryLooksForNewVideos`, `StartEarlierTest` | — | not proven (Picture and Streaming take Advanced's rows; Start a little earlier built: Off · 5 · 10 · 30 s, default 5, a chosen chapter or bookmark starts exactly; Skipping already has its four choices; render with the next signing render run) |
| S5 Audio — Language, Sound (incl. rows from Advanced) | `SettingsWorkspaceTest.advancedRowsLiveOnTheirOwnTabsAndLibraryLooksForNewVideos` | — | not proven (Language and Sound as drawn, Sound now also holds Advanced's four rows; render `tab-1`) |
| S5 Subtitles — When To Show, Languages, Downloading, Default Appearance | — | — | not proven (When To Show, Languages, Downloading and Default Appearance built in earlier versions; Also translate other languages: building as 0.158.19 (owner decided 3 Dec, Experimental, on by default); Subtitles for the hard of hearing: parked by the owner, 3 Dec) |
| S5 Library — Your Library (incl. Look for new videos), Details, Home Hero, Viewing History, Search history | `SettingsWorkspaceTest.advancedRowsLiveOnTheirOwnTabsAndLibraryLooksForNewVideos`, `LookForNewVideosTest` | — | not proven (Look for new videos built: five choices, six hours by default, sets the scheduled scan and the on-opening check; Hide spoilers: parked by the owner, 3 Dec; render with the signing render run) |
| S5 Services — Where To Watch, Trakt (a page), Ratings | `SettingsWorkspaceTest.traktOpensAsAPageSignedOutAndSignedIn` | `s5-trakt-signed-out`, `s5-trakt-signed-in` (next render run) | not proven (built in 0.158.18: OK on Trakt opens its page; signed out shows "Go to trakt.tv/activate and enter", the code large and one QR code to the activate page with the code filled in, and turns into the signed-in page by itself; signed in shows the account, last synced, Sync now, Change account, Sign out (asks first). What Trakt holds (counts of films, episodes, lists, ratings) is not shown yet: the sheet says to tune it with real data once the owner signs in) |
| S5 System — General, Backup, Diagnostics; no Advanced | `SettingsWorkspaceTest.advancedRowsLiveOnTheirOwnTabsAndLibraryLooksForNewVideos`, `SettingsWorkspaceTest.backupIsFourRowsAndRestoreListsTheFolder`, `SettingsWorkspaceTest.whatToBackUpChoosesTheGroups`, `AutoBackupTest` | `s5-backup`, `s5-restore-list` (next render run) | not proven (Advanced gone; Backup redesigned in 0.158.17: What to back up (Everything · Settings only · Choose), Backups folder with Supernova's own picker (Use this folder · Open, New folder), Back up now in the row, Restore lists the folder's backups newest first with the line about other devices, In This Backup, asks first, Restart now. Choose has five groups: Subtitle fonts is not part of the backup engine yet. Back up automatically built for 0.158.18 (owner decided 3 Dec): Off · Every day · Every week (default) · Every month, checked while the app is in front, keeps the last five automatic backups and never removes one made by hand (`AutoBackupTest`)) |
| S5 About — version lines, Services and Open-source licences buttons, What's New in two columns | `SettingsWorkspaceTest.aboutShowsTwoButtonsAndWhatsNewInTwoColumns`, `SettingsWorkspaceTest.everyPointReleaseIsItsOwnVersion`, `SettingsWorkspaceTest.aboutPopUpsHaveOneQrCodeAndALicenceReader` | `s5-about`, `s5-about-licence` (next render run) | not proven until the render run shows them: everything in the sheet is built, including one 170 px QR code in each pop-up (RULES §20) and Read the licence |
| S5 Actions — every row of SETTINGS.md › Actions and where they lead | `SettingsWorkspaceTest.backupIsFourRowsAndRestoreListsTheFolder`, `SettingsWorkspaceTest.traktOpensAsAPageSignedOutAndSignedIn`, `SettingsWorkspaceTest.aboutPopUpsHaveOneQrCodeAndALicenceReader` | — | not proven (every action leads where the sheet says, including Restore's list, Restart now, the backups folder picker and the Trakt page; checked by tests, renders to come) |
| S5 Never opens — the old screens in SETTINGS.md are in the no-old-screens test | `SettingsWorkspaceTest.backupIsFourRowsAndRestoreListsTheFolder` | — | not proven (Settings opens none of the old tiles or Android preference screens; Restore opens no Android file picker (tested); the old Back up and restore screen and Trakt's Android sign-in screen no longer open from Settings) |
| 10 — the Files page to FILES.md (a–e) | — | — | earlier run |
| 11 D14 — scan only when there is something to find | — | — | earlier run |
| 11 D15 — record each event once | — | — | earlier run |
| 11 D16 — a title TMDB no longer has | — | — | earlier run |
| 11 D17 — focus slips left on Home | — | — | earlier run |
| 11 D18 — memory trims | — | — | earlier run |
| 14 — NOVA clean-out: map (NOVA_CLEANOUT_MAP.md) | — | — | in progress (first pass committed: activities) |
| 14 — NOVA clean-out: batches, lock test, measurements | — | — | batches 1 and 2 done before the cut (batch 2: the old-UI branches behind try_new_ui, the old rescan screen, the subtitles wizard step); the remaining batches, the lock test and the measurements: moved to the next version (owner, 3 Dec) |
| 15 — GitHub front page tidy-up (official icon, README) | — | — | not proven (README shows the official mark and current text; root is tidy; description current, no topics; the social preview image can only be changed by the owner in GitHub's settings) |
| 17 NOVA 6.6.6–6.6.9 — TMDB reliability (cache per refresh pass; show cached only when every season succeeds, #1838) | — | — | moved to the next version (owner, 3 Dec) |
| 17 NOVA 6.6.6–6.6.9 — refresh plot and artwork on a full rescrape | — | — | moved to the next version (owner, 3 Dec) |
| 17 NOVA 6.6.6–6.6.9 — watched status: older viewings never overwrite newer; Trakt progress cleared once history confirms; watched when credits begin | — | — | moved to the next version (owner, 3 Dec) |
| 17 NOVA 6.6.6–6.6.9 — Trakt stops scrobbling at the credits | — | — | moved to the next version (owner, 3 Dec) |
| 17 NOVA 6.6.6–6.6.9 — credit markers kept when a provider returns only an intro | — | — | moved to the next version (owner, 3 Dec) |
| 17 NOVA 6.6.6–6.6.9 — Trakt sign-outs fixed by saving refreshed tokens | — | — | moved to the next version (owner, 3 Dec) |
| 17 NOVA 6.6.6–6.6.9 — 64-bit Trakt list IDs and paginated lists | — | — | moved to the next version (owner, 3 Dec) |
| 17 NOVA 6.6.6–6.6.9 — AC3 recoding completing (#2052) | — | — | moved to the next version (owner, 3 Dec) |
| 17 NOVA 6.6.6–6.6.9 — A/V sync drift recovery, fewer AudioTrack underruns (#2038) | — | — | moved to the next version (owner, 3 Dec) |
| 17 NOVA 6.6.6–6.6.9 — keep playing when a notification sounds (#2047) | — | — | moved to the next version (owner, 3 Dec) |
| 17 NOVA 6.6.6–6.6.9 — playback kept across HDMI refresh-rate changes (#2058) | — | — | moved to the next version (owner, 3 Dec) |
| 17 NOVA 6.6.6–6.6.9 — files with % in their names (#2053) | — | — | moved to the next version (owner, 3 Dec) |
| 17 NOVA 6.6.6–6.6.9 — IPv6 servers and long host names for shares (#2061) | — | — | moved to the next version (owner, 3 Dec) |
| 17 NOVA 6.6.6–6.6.9 — USB library after the TV wakes (N3) | — | — | blocked (NOVA's two commits merge onto the bare MediaLib fork, but over the build's 45 reviewed MediaLib patches they conflict in 20 places, about 1,000 lines, in the library import engine (VideoStoreImportService and VideoStoreImportImpl). A hand merge there can't be compiled or tried here, and a mistake would stop every source importing; recommended as its own small version with the owner's two USB drives to test. The clean merge is kept on the MediaLib fork's branch claude/supernova-github-brief-2u4cnj, commit 193e5937, for that work) |
| 17 NOVA 6.6.6–6.6.9 — episodes matched to another show of the same title (taken 27 Nov, check) | — | — | moved to the next version (owner, 3 Dec) |
| 17 NOVA 6.6.6–6.6.9 — local import notifications | — | — | moved to the next version (owner, 3 Dec) |
| 17 — Android TV Continue Watching on the Shield's home screen (#2042) | — | — | held back |

## Proof notes
- **R2:** `R2OwnPageTopBarTest` failed on 77fcb1fa8 ("the own page scrolls behind the bar"; `proof/r2-before-77fcb1fa8.txt`)
  and passes from 2992bdd0d on. Renders in `proof/renders/` (the test library is empty, so the render shows the
  toolbar and page laid out from the top of the screen; the geometric test is the real proof).
- **DT3:** `DT3DetailsEdgesTest` failed on 5f7890e3b on all four kinds ("hero 26..934 inside a LinearLayout 38..922";
  `proof/dt3-before-5f7890e3b.txt`) and passes on 3bcc47ce6 (`proof/stage1-after-3bcc47ce6.txt`). Renders of
  Episodes, More Like This and Extras in `proof/renders/`. **For the Shield:** the cause on the Shield was never seen
  directly (no clip flag in the chain; Android clips a child to its parent's bounds through the render node). The
  structural fix removes every parent narrower than what it holds; please check the hero's white edge and both ends of
  the rows on the Shield.
- **D19–D25, P46:** each has a test (listed above); none is visible on a page, so none has a render and the rule keeps
  them "not proven" until the next diagnostics report shows them working.
- **P12/P30:** `P12ToolbarTest` failed on the old code (run 47001235423: "control:0 is the small box expected 26 but was
  44"; then the line 12 px under at the test size) and passes on 99ee14f64 (run 47003627704); render kept.

# Brief 0.158.26: the whole 0.158.25 review, diagnostics, NOVA's app-side changes and the easy clean-out (owner, 12 Dec 2026)

**Then one more refinement round (owner, 13 Dec):** the owner walks through 0.158.26 (on the new black background)
and 0.158.27, the last refinement build of 0.158, fixes what that finds. After it: 0.159 (clean-out, engine, speed,
as three builds), then 0.160 (bug hunt, spring clean). New tweaks from then on go on `docs/POLISH_AFTER_0160.md`, not
into those builds; real bugs are still fixed first.

**Not started. The owner says when to start coding.** One signed APK at the end: **0.158.26 (code 1606)**. Written
from `REVIEW_0158_25.md` (every R number below is a section there; P121 is in `REVIEW_0158_24.md`),
`NEXT_BUILD_AFTER_0158_25.md`, `NOVA_SINCE_669.md` and the page sheets in `docs/design/pages/`. Where this brief is
short, the review section and the page sheet hold the detail; **the sheet wins** over older docs.

Follow CLAUDE.md throughout: Definition of done (every item a line in `DONE_CHECKLIST.md` with a test that failed
before and passes after, and a render **beside its approved mock-up** for every visual item, at the Shield's size and
density), "not proven" items never stop the run, one keyboard, RULES.md first, made-up names in tests and renders.

## How this run works (owner, 12 Dec: six steps, build-ready pauses, one APK)
- **Six steps.** Each ends **build-ready**: everything in it coded and pushed, and a **green conformance run** of
  that exact source (`.github/workflows/supernova-0157-conformance.yml`). Fix what fails within the step.
- **No signing, release notes, What's New or walkthrough between steps.** When a step is green: update
  `DONE_CHECKLIST.md` and `PROJECT_STATUS.md`, push, then **stop**: one short message to the owner ("Step 2 of 6 done,
  conformance green (run …), next: step 3 …"). Book no `send_later`; end the turn. The owner checks their usage and
  answers **"continue"** (next step) or **"stop"** (write the not-built list and the final report, and end).
- **While a conformance run goes,** watch it with a background watcher (CLAUDE.md) and fix that step's failures only;
  start nothing from the next step.
- **After step 6 only:** sign (standing approval, `supernova-0157-qa.yml` with the green run's id), release notes
  (`docs/0.158/RELEASE_NOTES.md` › 0.158.26, grouped by page), What's New entry, the walkthrough list (page by page,
  "not proven" first), the not-built list, `main` and the README forward, `PROJECT_STATUS.md`, then the final report.
- **Safety net, on the owner's word only:** if the owner asks for something to install before step 6, sign the last
  green step as "0.158.26 partial", labelled "not for review" in its notes. Never automatic.
- Don't stop for questions inside a step: use RULES.md and the sheets; list judgement calls in
  `JUDGEMENT_CALLS_0158_H.md`. Usage limit mid-step: `send_later` just after the reset, naming this brief and the
  next item.
- Push after each finished item.

## Before step 1
1. Merge `claude/modest-rubin-x43t7z` (discussion 10: review notes, page sheets, RULES, mock-ups, this brief) into
   the working branch `claude/supernova-github-access-yfhe89`.
2. Diagnostics are read: reports 11 Dec 16:30 and 23:51, 12 Dec 11:54, 12:40, 16:41, 19:55 and 20:24. If the owner
   has used the app since, ask for a fresh report at the start; otherwise none needed.
3. NOVA was checked on 12 Dec (6.6.13; `NOVA_SINCE_669.md` › "Checked again 12 Dec"). At the start of step 5, check
   once more for commits after 12 Dec and add any that fit step 5's groups.

---

## Step 1 — Bugs, diagnostics and the shared pieces
Bugs first (the owner's rule), then the pieces every later page uses, so each page is built once on them.

**Bugs found in the walkthrough**
1. **R67 + R68 Watched means watched:** a stop inside the end credits (IntroDB, TheIntroDB, ChaptersDB or the
   file's credits chapter) counts as watched; without credits data, a stop in the last 5 % (at most the last 3 min).
   Watched clears the resume point; Continue Watching moves on. Nothing writes a position after playback completed.
2. **R54–R56 Details and Preparing playback drawn whole on the first frame** from what the pressed card or hero
   already holds (backdrop, logo, facts, buttons), never fetched again or swapped; Preparing playback at once on OK;
   one genre order everywhere (TMDB's). Tests: first drawn frame equals the last (apart from the ring).
3. **R66** No settings writes while playing (pause state, last played, watched ranges): held until playback ends
   (R47 was not fixed in 0.158.25; find why its test passed).
4. **R70** Home hero: the white edge and inner shade always on; focus shows only on More.
4b. **R174** Library cards: the inner shade only over the artwork, never over the caption panel (flat to the
   white line); and on every piece of artwork everywhere (one shared edge piece: rows, heroes, Details tabs,
   player strip, posters) the shade is a smooth fade with no visible steps (RULES §14). Test: the caption panel's pixels next to
   the white line match its middle.
4c. **R175** Library poster captions: the three lines spread evenly over the caption panel (about 12 px top and
   bottom at 1080p, the middle line halfway measured from the title's baseline), and the text a size up: title
   24 px (was 22: `title.setTextSize(11)` → 12 in `PreviewCardPresenter`), lines two and three 20 px (were 18: 9 → 10);
   the box keeps its height (RULES §14, Drive "M"/"N" of 13 Dec). Test: top and bottom margins equal within 2 px;
   the gap from the title's baseline to line two equals the gap from line two to line three within 2 px; sizes as
   above; on a resting and a focused card.
4d. **R176 Pure black background (RULES §1):** the page base `#111215` → `#000000`
   (`PreviewUtilityBackground.SPECKLE_BASE`), same speckle. Then find every colour that fades into or copies the page
   base (hero and Details fades, the top bar's band, fading list edges, any hard-coded `#111215`/`#16181C` page fills)
   and make it fade to black. Panels, menus, caption boxes, keys and buttons unchanged. Test: no page-base colour
   other than black left in the code (a search test), and a render of Home, a library page, Search and Details on
   black beside the Drive pictures. In the walkthrough, list every page under "look at on black".
4e. **R177 Hero buttons at rest (Home More; Details Play / Resume, streaming, More):** a thin white outline at 70%
   (RULES §12), the white box when focused.
4f. **R178 The one small-box shape 52 → 66 px tall** (22 px above, below and at the sides, 20 px corners; RULES §3,
   §12): the top bar, every tab row, the hero buttons (were about 87 px) and every small box using the shape, changed
   once in the shared piece. Things below the top bar move down about 14 px; leave the knock-on layout to 0.158.27
   unless something overlaps or clips (that is a bug: fix it). Test: the shared shape measures 66 px; a hero button,
   a top-bar item and a tab measure the same height; a resting hero button draws the outline; focused, the white box.
4g. **R179 One gap and one line under every tab row and toolbar** (Details, Files, Settings, library pages, the
   player): exactly 12 px from the bottom of the (66 px) boxes to the line, and one line drawn by the one shared
   piece at the same brightness everywhere (Files and Settings drew it at half). Measured on the Shield 14 Dec:
   Details 22, Library 13, player 9, Files 7, Settings 4-5. Test: on a render of each of the five pages, the gap
   is 12 px and the line's middle brightness matches.
4h. **R180 The lifted-pen line, redrawn (RULES §4; Drive "2026-12-14 Line under tabs - lifted pen" 2):** 60% white and
   2.5 px in the middle, thinning and dimming smoothly to about 13% and just over 1 px at both margins, still visible
   to the very end (softened over the last few pixels). One shared piece (`LiftedPenLine`) everywhere a line sits
   under tabs or a toolbar; boxes in those rows 16 px apart (library was 8). Test: the line's brightness at the
   middle, a quarter and the margin on every page's render; the gap between boxes is 16 px.
4i. **R181 Tab rows and toolbars start on the page margin** (RULES §1 "one side margin"; R127 "identical to the
   pixel"): the first box's left edge on the top bar's left edge (Home's box) on every page. Measured 14 Dec at
   1080p: top bar 52, Files 52, player 56, Library 58, Details 77, Settings 84. Also Files' Scan library sits about
   6 px below the tabs' centre line (should be on it). Test: the first box's left edge equals the top bar's on all
   five pages; Scan library's centre on the boxes' centre line.
4j. **R182–R186 Also spotted on the owner's screenshots of 13–14 Dec (bugs against the rules):**
   - **R182** Home and Details heroes show a dot after the age badge ("16 · 2026"); RULES §14b / DETAILS.md: no dot
     after the badge (the player already gets it right).
   - **R183** The two heroes differ: Home 1816 × 819 from y 124, Details 1816 × 843 from y 112 (1080p); RULES §14d:
     one size, 1816 × 820 at y 112, on both.
   - **R184** Player Chapters / Episodes cards draw a white bar along their foot; PLAYER.md: "no bars" (the corner
     badge only).
   - **R185** Settings' content (its row lines) is inset about 70 px from the page margin on both sides
     (123–1798 px instead of 52–1866); RULES §1: one side margin, on the top bar's edges (with R181).
   - **R186** Search › People in your library shows a person named "Jr.)" with the initial "J": a credited name
     split at the wrong place (e.g. "… Jr."); keep suffixes with the name and drop stray brackets.
   Tests: one each (badge row has no dot; both heroes measure 1816 × 820 at y 112; no bar under a strip card;
   Settings rows span the margins; a cast name ending "Jr." stays whole).
5. **R73 + R113** Long-press menus: the gap measured from the grown card's ring; the card keeps its ring under the
   menu, everywhere.
6. **R82** No square corners on any panel, on top or underneath: one shared panel piece, app-wide.
7. **R170** The top bar's blur follows the scroll and is fully gone at the top of every page (Home, library pages,
   Details). Test: scroll down then up, the band's opacity is 0 at the top.
4k. **R189–R193 Restored screenshots (owner approved 14 Dec; REVIEW_0158_25.md):**
   - **R189** Panel and menu headings (What to show, How to show it, Quick choices, Your own range) in the §5 style:
     sentence case, white, left, an icon, no lines.
   - **R190** Icons only where they tell items apart (RULES §15 note): Restore shows an automatic backup with the
     clock-arrow, your own with the save icon; the year list keeps Any year (∞) and Recent (clock), decades and
     From / To without icons.
   - **R191** Restore list headed "Restore which backup?" (§5).
   - **R192** Fix match (with item 26): "Movie" not "Film"; no artwork → the standard no-artwork card and
     "Unknown · Movie"; "Matches on TMDB" white with an icon; faint lines between match rows.
   - **R193** TV captions: a trailing year dropped from the shown title; third line "New episode 11 Dec 2026"
     when sorted by last episode added, "Added …" otherwise.
   Tests: heading style on the panels; no two icons alike in a menu unless it is a list of values without icons;
   Restore heading; Fix match wording and placeholder; caption title without a year.

**Shared pieces (one each, with a pixel test; RULES §3, §4, §11, §15)**
8. **R147 + R134 One keyboard:** bottom row `#+=` · microphone (alone, centred) · Space (word) · Delete (word) ·
   Clear; corners as RULES §15. Every text box, including the connection form and Fix match.
   **Plus (owner, 13 Dec):** the keyboard's own thin white outline round the keys only, with a clear gap (about
   30 px) below the text box, the same everywhere and scaled as one piece (RULES §15).
9. **R127 One tab row** for Files and Settings, identical to the pixel (top 116 px, 28 px words, 26 px icons, 66 px (R178)
   boxes, 20 px corners, 16 px apart), with the library's lifted-pen line (`LiftedPenLine`) about 12 px below;
   Details uses the same piece.
10. **R128 One switch:** on a focused row, on = black track, white knob; off = light grey track, white knob.
11. **R129 + R131 Flags** for every language and country, with a test that fails on any missing one.
12. **R111 + R165 One library read at a time** for the whole app (finish R46): a new request replaces a waiting one.

**Diagnostics (P121, extended; owner 12 Dec: "improve the reporting where required")**
13. **P121** as `REVIEW_0158_24.md` › P121: mark-this-moment, smoothness per page, artwork timing, search timings,
    the UTC offset in the header; frame rate, refresh-rate setting and every switch attempt; why no age badge (R71);
    "counted as watched: yes/no, and why" (R67); seek-preview pictures shown vs missed (R61); each Fix match search,
    choice and refresh (R110).
14. **Every event once:** scans (R167), app exits (three lines for one exit on 12 Dec), and any other doubled event a
    test can find. Test: one scan writes one start, one finish, one tally.
15. **R171 Report saves:** one rolling history instead of 221 files (saves now 15–21 s); a `report_saved` event with
    time taken, size and file count. **"Keep diagnostics for" (1 · 2 · 4 weeks) always wins (owner, 12 Dec):** the
    whole chosen period is kept; any size cap only stops runaway growth (set for 4 weeks of heavy use) and, if ever
    reached, thins repeated routine events, never drops days inside the period. Test: four weeks of simulated use at
    the 4-week setting are all in the report; a save stays quick.
16. **Hand-offs and lookups recorded:** each streaming hand-off with service, route and the address's form, never
    the full address (R154); each streaming search asked and its count (R152); each scan's checked count (R167).
17. **R169** Backups: time each stage; if gathering (9 s of 11 s) has a cheap fix, take it, else note it.

## Step 2 — Player, Home, Customise Home, library pages
18. **Player (R57–R62, R69, P122–P124):** pop-ups with the §11 outline, clipped rounded corners, sized to content
    (Download results a little wider than Best match); cut-short text scrolls on the focused row in every choice
    list; no sparkle tile on Subtitle track "Off"; the seek preview really shows pictures (chapter cards' pictures
    for Chapter pictures, fast keyframe grabs for Video frames) with the time box growing to fit its chapter name
    (`seek-box/tv/01`); chapter pictures: TMDB still for the 0:00 card, skip black/flat/logo frames, one per card.
19. **P125** pop-ups grow smoothly to a new size. **P126** age-rating fallback (other countries on TMDB, then OMDb
    with the owner's key, converted to the chosen country's scale; the key is never in the source).
20. **Home:** P127 Details first in every row's long-press menu; P128 the hero slides like a row (~600 ms,
    `hero-slide/01`); R72 rows load artwork like R24 (card-sized copies, ahead both ways).
21. **Customise Home (R74–R81, R83, R84):** button centred; panels sized to content and below the top bar; icon
    colours on focus; Move without a jump; no focus flicker; keyboard outline; distinct icons; icon picker
    (`customise-home-0158-25/tv/01`).
22. **Library pages (R85–R94, `library-filters-0158-25/tv/01`–`03`):** row icons keep their colour; filter lists
    beside the Filters menu; Match chips Any · All; Your Own Range first with counts and only decades with titles;
    service logos in colour; keyboard over Customise; genre icons (Drama its own; TV's joint genres counted under
    the film ones); languages A to Z with flags; Sort by ‹ ›; studio and network logos in white.
23. **Library bugs:** R95 Watched / In progress counts for shows; R96 held-key scrolling (two rows built ahead, one
    steady speed, no swallowed presses); R97 metadata refreshed only when old or new, paused while scrolling or
    playing; R98 no Home "featured" step when opening a library page.
24. **Deleting (R99–R101):** the warning built to its sheet; the poster goes at once, files deleted in the background;
    no overlap when the grid closes up. **R102** faster cold start; **R103** less memory in the background.

## Step 3 — Details, Fix match, streaming hand-off, Search
25. **Details (R114–R126):** episode menu adds Subtitles; no NOVA subtitle screens (the player's Download subtitles
    list); no names under artwork; Artwork panel (`details-0158-25/tv/02`); Reception always five rows
    (`tv/01`); whole service logos; hero buttons blurred behind the bar; QR and description as the sheet; technical
    details read at scan; R125–R126 memory and freezes.
26. **Fix match (R104–R112, restructure `fix-match-0158-25/tv/01`–`03`, FILES.md › Fix match page):** keyboard wholly
    on screen; Match Preview sized to content; no clipped text; a TMDB/IMDb id in the name is Best match, then the
    year (with NOVA's movie year, item 38); a show matches as a whole show from a library page or Details; §9 arrows;
    cancelled requests are not faults.
27. **Streaming hand-off (R120 + R154):** a per-service link table (Netflix `?source=30` in the address itself);
    "Test streaming links" in Settings › Diagnostics; "Open <service>" where no title link works. Details and Search.
28. **Search (R145–R153, `search-0158-25/tv/1`–`4`, SEARCH.md):** landing sizes (four genres, seven people); first
    headings and the Searching line (Supernova mark) on the field text's centre line; results split: three library
    rows on top, three streaming rows below, each scrolling on its own with fade band and arrow; Right or Down into
    streaming, Up back to the row left.
28b. **R187 Genre cards** (SEARCH.md, Drive "2026-12-14 Search - genre cards" 3): a different backdrop for every
    genre, no artwork twice on the page; the genre icon before the name; stronger shade from the bottom-left and a
    soft shadow behind the words; Drama gets its own icon (not Comedy's mask frowning). **R188 People:** only people
    with a photo (no initials cards); order per SEARCH.md. Tests: no two cards on the landing share a picture; no
    person card without a photo.
29. **Search bugs:** R150 index built once in the background and kept (results within 300 ms); R151 matching on
    title, original title, person, genre or year only, typos only in words of five letters or more, a single letter
    only at a word's start; R152 the streaming lookup actually asked.

## Step 4 — Settings and Files
30. **Settings (R127–R142, `settings-0158-25/tv/01`–`03`, SETTINGS.md › "Settings review 12 Dec"):** tab row (item 9);
    switches (item 10); Default appearance as standard rows, sentence case; Your services logos in colour, no Done;
    Trakt sign-in pop-up with a working New code; JustWatch a plain credit line; language names capitalised, "Same as
    the TV"; Backups folder › the one folder picker; About without icon box, a dot per note, Earlier versions grouped;
    licence text full width; plain reasons instead of "Unavailable for the current device…"; Font "Default"; every
    icon its own; wording.
31. **Settings bugs:** R143 About's QR codes off the main thread, cached, only the focused row's (under 100 ms per
    focus move); R144 licence text in pages.
31b. **Carried from 0.158.25 (moved from step 5, owner 16 Dec):** Settings › About › Services gets each
    service's real official logo in white (OpenSubtitles, JustWatch, OMDb, TheIntroDB, IntroDB, ChaptersDB),
    replacing the monograms; where a service has no one-colour mark, a white mark traced from its logo; if none
    can be found, the monogram stays and the row is "not proven". No Put.io logo (Put.io is removed in 0.159.1).
    Also R49's Settings list off the main thread.
32. **Files (R155–R162, `files-0158-25/tv/1`–`3`, FILES.md):** folder rows with the pill after the name and **Open ·
    Add to library · Exclude** inline; the same on This Device's drives (Exclude at once with Undo); Supernova
    backups recognised with **Restore · Details** into In This Backup; **count and size on every folder by
    default**; All scans rows focusable, each once, pill in its column; Encryption and Remember password as switches;
    "Found on your network" (speakers stay).
33. **Files bugs:** R158 + R164 one figure per folder (the library's), counted once in the background and kept, never
    on the key press or drawing thread, never blanked; R159 + R166 no rebuild from blank on a switch or return,
    mosaics decoded at card size with a small cache; R165 rebuild only when a drive comes or goes; R167 Local
    library counts what it checked; R168 no dead Down keys on Library Care and Your Library.

## Step 5 — NOVA (everything relevant except the engine)
From NOVA's own commits (aos-AVP `nova`, aos-MediaLib and aos-FileCoreLibrary `v6.6`); keep our changes where they
overlap; port by hand where they don't apply; a test for each. Not the engine (item list at the end).
34. **Moved to step 4 as item 31b** (owner, 16 Dec: it is Settings work, not NOVA).
35. **Playback:** survive the TV changing refresh rate by itself (a9a5e043; Supernova's N7 guard stays for switches
    it starts). Likely "not proven" until tried on the Shield.
36. **USB after wake (N3):** a USB drive's videos kept after the TV wakes; careful merge with our scan patches.
    Needs the owner's drives: "not proven" until then.
37. **Subtitles:** `.sami` files recognised locally and on network shares.
38. **Library:** the movie's year exposed (with R107); credit markers kept when a provider gives only an intro (the
    skip buttons); `%` in file names; directory listings logged with source and count; and, where not already in, provider
    credits kept, episode stills through the provider and the post-write callback.
39. **Network:** IPv6 servers and long host names for every share; jUPnP 3.0.6; the active-compressed-audio event
    (so diagnostics and Playback Settings can say whether passthrough is really on). SMB's Freebox fix (jcifs-ng
    nova14) only if it comes with the jUPnP/SMB update cleanly.
40. **Trakt (RULES §18b: signing in never starts tracking):** stops at the credits; sign-outs fixed; 64-bit list ids
    and paged lists; 100 % viewings saved as history; 422s not retried; shutdown off the screen's thread; resume
    progress sent reliably (pause, leaving the player, Home, reopening, after metadata changes); scan metadata synced.
41. **Watch-history store** (NOVA's watch sessions and revisions, incl. 43e3d29: an older viewing never overwrites a
    newer watched status). **Starts fresh** (owner, 12 Dec: the current install is a test base): no carrying across
    of existing history, no converting of older backups' watch notes. Continue Watching, resume, the watched ticks
    and Trakt all read from it. **Backups save it; a backup made before it restores everything else, skips its old
    watch notes and says so plainly, and never fails over them.** Groundwork for users and tags.
41b. **Added 17 Dec (owner), NOVA 6.6.13–6.6.15 and missed 10–11 Dec commits (`NOVA_SINCE_669.md` › "Full check
    17 Dec"), small app-side fixes:** (1) an external-player hand-off that Android refuses shows the launch error,
    no crash (aos-Video a5077f5); (2) audio focus kept when the next episode starts (b3ea8d1); (3) the network-bookmarks
    setting respected when the first play is recorded (90b915e); (4) no fallback search on a number-only film title
    (MediaLib 5dddcd0, with the 53e51df test cases); (5) subtitles beside a local video not copied to the cache
    (45f1e6e); (6) UPnP stream lookup failures reported to the player's failed-open message (214efe1); (7) **a check,
    not a fix:** NOVA made its library private and then repaired Android TV's own search (bee2895); ours was already
    private, so find whether the Shield's search finds Supernova's titles and report it; build no repair. Also with
    item 37: SAMI captions chosen by their declared language (5a13770). **Not** the movie year in the player
    (4e2ba42; owner, 17 Dec: no).

## Step 6 — The easy part of the NOVA clean-out (owner, 12 Dec)
From `NOVA_CLEANOUT_MAP.md`. Map first, then delete; each removal proven safe by a test before it goes; the
no-old-screens test grows to cover every route removed. Batch notes go in the map's Batches table.
42. **Old screens this brief replaced:** once steps 1–4 are green, delete what they made unreachable: the old match
    screens (`ManualVideoScrappingActivity`, `ManualShowScrappingActivity` and their fragments, after the Fix match
    restructure), NOVA's subtitle screens (`SubtitlesDownloaderActivity2`, `SubtitlesWizardActivity`, after R115–R116),
    the old settings screens the About redesign replaced (`VideoSettingsLicencesActivity`,
    `VideoSettingsMoreLeanbackActivity`). If one is still reachable, leave it for 0.159.1 and say why.
43. **The old home page's screens:** prove with a test that NOVA's old home (`MainFragment`'s routes) can never open
    in Supernova, then remove the screens reachable only from it (about 30: the old by-genre, by-year, by-rating and
    A–Z lists for films, shows and anime, collections, `VideosByListActivity`, `NonScrapedVideosActivity`,
    `EpisodesByDateActivity`, `DocumentaryTvshowsGridActivity`, `ExtStorageListingActivity` and the like) with their
    fragments, adapters and layouts.
44. **The unused files:** re-run the reachability walk (902 files, 90 unreachable on 2 Dec); delete what is still
    unreachable after items 42–43, checked by hand for reflection, manifest and library use (FileCore, MediaLib).
45. **Shield check list** for the walkthrough: every page opens, Files browses each kind of source, the player's menus
    open, Settings' pages open. Record the app's size and method count before and after.
**Left for 0.159.1:** the screens Supernova still leans on (the old show page `TvshowActivity` and its season and
more-details screens, the player's `VideoDetailsOverlayActivity`, the network listing screens, `NetworkRootActivity`,
`NetworkShortcutDetailsActivity`, the Put.io browser, `WebViewActivity`, `CollectionActivity`) and the loaders batch.

**Not in this brief (the engine build, 0.159.2, on its own):** lip sync (A/V drift, underruns, PCM and speeds, audio
delay on PCM fallback), AC3 recoding and its Java side, UTF-16 subtitles and overlay transparency, the video-output
crash and MediaCodec release, and the library bundle (FFmpeg 9.1, dav1d 1.5.5, OpenSSL 4.1.1, HarfBuzz 15.2,
FreeType 2.15, FriBidi 1.0.18, zlib 1.4, Opus, JSch). Parked features stay parked (`NOVA_SINCE_669.md`).

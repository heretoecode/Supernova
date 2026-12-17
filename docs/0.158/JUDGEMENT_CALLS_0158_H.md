# Judgement calls: BRIEF_0158_H (0.158.26)

Decisions made without the owner during the run (CLAUDE.md "Don't stop for questions"), each with its reason, so any
can be changed later.

## Step 1: bugs
1. **R66: no automatic library scan starts while a video plays.** The scan scheduler wrote settings when it ran; it
   now waits with the other writers and runs when playback ends.
2. **R67: one near-end rule replaces the old "real viewing" check.** With credits data, a stop in the credits; without
   it, the last 5 % (at most 3 min). The old eligibility check disagreed with it on short files.
3. **R54: the library's genre order comes first** (TMDB's as stored), and once a genre line is drawn it is never
   redrawn in another order.
4. **R55/R56: the hand-off to the player comes only from the Preparing curtain**, not from the pressed card, so
   there is one source of what the first frame shows.
5. **MediaLib test fixture:** TMDB now ranks classic Doctor Who first; the fixture follows TMDB (a patch row).
6. **R73: the 24 px menu gap applies to the More menu too**, measured from the grown card's ring.
7. **R189: the §5 heading style is applied app-wide** through the one shared heading, not only to the four named
   panels.
8. **R190: This year has no icon; Last 5 years has the clock** (it tells "recent" apart; This year is a value like the
   decades).
9. **R192: Fix match with no artwork uses the standard no-artwork card.**
10. **R183: the hero is pinned at y 112 with a layout listener** so both heroes keep the same place whatever loads
    after them.
11. **R181: the player's tabs are moved onto the margin with a shift** (translationX) rather than rebuilding the
    player's layout, which is step 2's page.
12. **R128: Settings switches take the one switch's colours through its focus hook** (focusSwitch), so a row's switch
    changes with the row's focus.

## Step 1: shared pieces
13. **R111: a newer waiting library request makes the older waiting one step aside** (it yields the lock); a request
    whose page has gone is skipped, not read.
14. **R147: the 30 px gap under the text box applies only when something sits above the keyboard**, so a keyboard at
    the top of a panel doesn't start with an empty band.
15. **R129/R131: flags for constructed and regional languages.** Interlingua, Toki Pona, Interlingue, Ido and Volapük
    get drawn emblem flags; Abkhaz, Aragonese, Asturian and Cornish their regional flags; the rest the country where
    most speakers live (e.g. Tibetan → China, Serbo-Croatian → Bosnia and Herzegovina, Latin → Vatican City).

## Step 1: diagnostics
16. **Mark this moment = Menu pressed three times within 1.5 s.** Menu is free on every page and rarely pressed twice;
    any other key in between resets the count.
17. **R171: a cap of 320 MB**, set for four weeks of heavy use. At the cap only routine lines (focus moves,
    heartbeats, artwork and operation begin/end) in the oldest days are thinned; no day inside the kept period is
    dropped. One history file a day; the zip uses the fastest compression (saves were 15–21 s).
18. **Exits within 3 s of each other are one exit** (the main process leads; the others are listed in it).
19. **Scans are recorded only by the main process** (the second process wrote a second start and finish).
20. **R167: the scan's count is "local files compared"** (files under /storage and /mnt in the video store at the end
    of a scan). MediaLib's own checked count would need a MediaLib importer change; left for the engine build.
21. **R169: backup stages are timed; no cheap fix taken.** The consistency check gathers the match inventory,
    bookmarks and sources a second time; avoiding it needs a change to how the backup proves it is unchanged, which
    is not cheap. The next report's stage times will show how much it costs.
22. **R71: the age-badge reason "converted" (a badge from another country's rating) is not recorded yet**: that
    conversion is P126, in step 2.

## Step 2: player
23. **R61: a rough set across the file first, then the gaps near the playhead**; a picture within 30 s of the
    seek point is shown rather than waiting for the exact one.
24. **Stutter = 6 dropped frames in a row**, for the smoothness lines.
25. **P124: a red, black, flat or logo frame is tried again 10 % further on** (between 10 s and 2 minutes in); the
    best of the tries is kept. The opening card counts as a chapter card and keeps the episode's TMDB still.
26. **R69: the time box is up to 300 dp wide**, so a long chapter name keeps both lines.
27. **P125: pop-ups grow by their clip only** (the contents are laid out once at the new size), so the text never
    stretches.
28. **R59: Download results is 48 dp wider than its rows need, at least 640 dp.**

## Step 2: Home and Customise Home
29. **P126: other countries' ratings go onto a common scale** (0 / 6 / 12 / 16 / 18; Ireland's 15A reads 16 on a
    UK badge); OMDb's rating is used only when it is already in the cache (no extra request at playback).
30. **P127: Details opens what OK opens** (an episode card opens the episode's Details).
31. **P128: one slide step = the hero's width + 24 px**; the dot moves when the slide starts.
32. **R72: 5 cards ahead, 2 behind, and the next row down** (200 dp of extra layout).
33. **R74: the Customise button is centred by moving it** (a translation), so the row above keeps its place.
34. **R75: panels are at least 280 dp wide and at most 45 % of the screen**, with 16 dp spare beside the longest
    row.
35. **R79: the flicker's cause isn't certain.** The likeliest cause was the icon not redrawing (R76), now fixed; a
    test checks one focus change per press. Marked not proven until the owner sees it on the Shield.
36. **R81: the picker sits 21 dp in from the margin and 39 dp under the top bar**, 4 columns, 3½ rows showing.
37. **R83: the Icon row no longer shows the chosen icon beside it** (the row's own icon is the shapes icon, so each
    row's icon is different).

## Step 2: library pages
38. **R86: a list opened from a row of another menu opens beside it, level with that row**; if there's no room on
    the right, on the left.
39. **R87: Match chips are on Customise Home's genres too**, for consistency.
40. **R90: the Page name keyboard opens over the Customise panel**, the panel's width, just under the row.
41. **R93: Release date and Date added lose their icons**: Sort by is now a ‹ › stepper with no icon per choice.
42. **R94: studio and network logos aren't built**: the rows show one plain building icon. TMDB's logos need an
    artwork job of their own; marked not proven.
43. **R96: two rows built below the screen** (400 dp); a held press waits only for a row that isn't built, and a
    waiting press is kept.
44. **R97: a finished title's package is refreshed once it's a week old** (was 6 hours); while a video plays,
    background work waits a minute at a time.
45. **R98: the "featured" step stays in the shared library read** (Home and the library pages share one cached
    read) but is made cheap: history and episodes are indexed once instead of once per show, and only the first 8
    heroes get their details ahead (the hero card reads the rest when shown; taglines are no longer read, as
    RULES §14 shows none).
46. **R99: the warning sits 112 px from the top (just under the top bar), 450 dp wide**; if it's ever still too tall,
    it scrolls rather than run off the screen. Select all has no icon (the mock-up shows none); seasons have a list
    icon (RULES §5: every heading has an icon).
47. **R100: the poster goes only when the whole title is being deleted**; deleting some episodes of a show leaves
    the show on the page. The notices are "Deleting <title> · n files", then "Deleted"; a failure names the file.
48. **R101: there is no slide to wait for**: the grid has no item animation, so the gaps are worked out again in the
    same frame as the removal and focus grows on a correctly placed poster.
49. **R102: no separate cold-start change**: R98's cheaper read and R97's quieter background are the cure; the next
    report's cold start shows whether it is enough.
50. **R103: when the app leaves the screen, the Files stills and title logos are released too** (posters already
    were). The report builder's memory while saving is left for 0.159's speed pass.
51. **R71 (update to 22): the age badge's "converted" reason is now recorded** by P126.
52. **R114: an episode's Subtitles panel matches the film's** (Built in, Subtitle files, Online), reached from the
    episode's menu under Files & Media; no separate page.
53. **R115: Subtitle files says "None beside the video" with no chevron when there are none**, and lists the files
    when there are; it never opens the old wizard.
54. **R119: the TMDB score uses the library's own rating** when TMDB's live figure isn't to hand; every missing
    score says "Unavailable" in the quieter Unknown colour.
55. **R121: Disney+ and Prime Video use their whole logos** in More Like This (the symbols were unreadable small).
56. **R122: the hero buttons fade in proportion** to how far they have slid under the top bar, not all at once.
57. **R123: the blur is a softened picture of the page** (the Shield's Android 11 has no live blur), dimmed, laid
    under the TMDB code and the text box, and taken away when they close.
58. **R124: Details fills Video, HDR and Audio languages from the file when it opens**; a read video track with no
    HDR flag says SDR. Episodes now refresh too once the file is read.
59. **R105: choosing a match saves at once** (Match and return / Match and stay on the focused row); the Match
    Preview pop-up is gone everywhere, including when Fix match is opened from Library Care (no buttons there:
    OK saves).
60. **R107: a number in the name is fetched directly only for movies** (TMDB's movie lookup); for shows the number
    still ranks a show already in the results. The year is read from the file name, then the folder name.
61. **R108: a show's matches say "Matches all N episodes"**; the "6 not in your library" half needs TMDB's episode
    count for every result and is left out (no extra request per row).
62. **R108: the whole-show page is the existing show matcher** under the new layout; its old progress pop-up while
    saving stays until step 6 removes the old screens.
63. **R111 was already built** (one library read at a time, a newer request takes the waiting one's place, R18/R165);
    nothing new in this step.
64. **R112: interrupted or cancelled requests are "cancelled"**, logged as `metadata_request_cancelled`, no incident;
    a timeout is still a failure.
65. **R154: only Netflix's form is in the link table** (documented); every other service passes JustWatch's address
    through, then its search, then the app, and its pill reads "Open <service>" until the owner's test shows a
    form that lands on the title.
66. **R154: Test streaming links uses six long-running titles** (one per supported service, by TMDB number) and the
    same hand-off as Details and Search; the owner presses each row in turn.
67. **R120: Search's streaming rows now open the service's app, not the browser** (they used to open the web
    address).
68. **R151: a single letter matches titles only** (the start of a title's word), never a person, genre or year:
    "d" would otherwise list every film with a D-something in its cast.
69. **R151: studios no longer match** (the owner's list is title, original title, person, genre or year); cast,
    directors and writers do.
70. **R151: words split across fields no longer match** ("reeves matrix" used to find The Matrix from the title and
    an actor together). Each typed word must be in the same title, or the same person.
71. **R151: the reasons read "Drama · genre" and "Released 2019"**, matching "Mara Ellison · director". A genre
    matches when the search is the genre or its start (two letters or more); a year only when the whole year is typed.
    Episodes match on their own titles and people; their show carries the genres and year.
72. **R152: a film with no collection asks for its related titles** (TMDB's recommendations, as Details' More Like
    This), under "Stream more related to …"; "Stream more from the world of …" stays for a real collection. A
    failure is now logged (`search_online_unavailable`) instead of being silently empty. Shows still have no
    streaming group in Search.
73. **R187: two genres with only the same picture**: the second shows no picture rather than repeat it.

## Step 4 — Settings and Files
74. **31b logos:** OpenSubtitles gets a white mark cut from its own add-on icon; TheIntroDB a white vector from its
    small logo, which is CC BY-SA 4.0 (credited in the drawable's comment). No one-colour mark could be found for
    JustWatch, OMDb, IntroDB or ChaptersDB, so their monograms stay, as the brief allows.
75. **R49 (Settings list off the main thread): not built.** The 15 Dec report shows no measurable cost in building
    the Settings list; moving it would add a blank frame for nothing. Left for the speed pass (0.159.3) if a report
    ever shows it.
76. **R137:** the keyboard the owner saw on Backups folder › Change could not be reproduced; Change now opens the one
    folder picker with focus on "Use this folder", and a test holds it there.
77. **R133:** the Trakt sign-in is a pop-up over Settings (glass, blur behind), focus on New code; once signed in it
    closes and a notice says "Signed in to Trakt as …".
78. **R155:** the folder row's buttons are drawn on the row and chosen with Left and Right while focus stays on the
    row (OK presses the chosen one; Menu still opens the menu), so Back, Up and Down and the return to the same folder
    work as before. Visually the same as the other rows with buttons.
79. **R155 Add to library:** the pill says In library at once (the scan catches up behind); Exclude acts at once with
    "… excluded · n titles leave the library" and Understood · Undo, the same notice as the drives.
80. **R156:** a drive with library videos shows Open · Exclude; one with none, Open · Add to library; an excluded
    one, Open · Include. The usage bar stays under the second line.
81. **R157:** backups show when the toolbar is on All files (Videos only hides every file that isn't a video, as
    before). A zip is a Supernova backup when it holds the backup record (`manifest.json`); it is opened once, on the
    list thread, and remembered. Restore and Details both open Settings › Backup with In This Backup for that file.
82. **R159:** the last 24 folders listed are kept, so a return or re-entry shows its rows at once; the fresh listing
    redraws only if the names changed.
83. **R166:** mosaic tiles are decoded at 200 × 113 dp in the smaller colour format (RGB 565).
84. **R160:** the All scans pill moves 16 dp right, into the same column as the rows with buttons.
85. **R167:** the app's helper process heard each scan too and wrote it a second time; only the app's own process now
    logs the scan's lines, and the scan history keeps one record per batch and source.
86. **R168:** a Down that scrolls Your Library, or a Left/Right between a row's buttons, now tells the report the
    press was used, so it no longer counts as "nowhere to go". All scans' first row takes focus.
87. **Checker:** `tools/test_done_checklist.py` now also counts renders written with `captureMenu(…)` (pop-ups), as
    those are saved the same way.
88. **R137 picker heading:** the Backups folder picker follows the rule that pop-up menus carry no visible title;
    "Choose a folder for backups" names the panel for accessibility only. If the owner wants it shown as a heading
    (as SETTINGS.md describes), that is a one-line change.
89. **R59 subtitle results width:** the header (file name) no longer sets the pop-up's width; a long name is cut
    short with "…" so the pop-up stays sized to its result rows.

## Step 5 (NOVA)

90. **Item 36 (USB after wake, N3) not built.** Re-applying NOVA's fix meets Supernova's own import service in 21
    places (our library policy, import tracing and scan patches). Without the owner's two USB drives to try it on, a
    merge made blind could stop the local library importing at all. Proposed: a small build of its own, with the
    drives to hand.
91. **Item 41 (watch history), what reads it.** NOVA's watch sessions and revisions are in (the files table gains
    them; every viewing the player counts carries a session; a manual watched or unwatched change raises the
    revision; an older viewing is never written over a newer change). Supernova's own viewing history (kept by
    title, so it survives files moving) stays what Continue Watching, resume and the ticks read, and what backups
    save: replacing it would rewire Home, Details and the library for no gain the owner would see. Nothing is carried
    across and nothing is converted (the brief's "starts fresh").
92. **Item 41, older backups.** Because the viewing history kept its shape, a backup made before this build still
    restores its watch notes; nothing is skipped, so there is nothing to explain. The brief allowed skipping them;
    restoring is the kinder outcome and can't fail over them.
93. **Item 38, the movie year in the player.** NOVA adds "(year)" after a film's title in its overlay. Supernova's
    title block already shows the year in its facts line (PLAYER.md), so NOVA's change is not taken.
94. **Item 39, passthrough, not built.** NOVA's "compressed audio output" event is number 10005, which Supernova's
    engine already sends for "seek picture ready" (seek thumbnails). Reading 10005 as passthrough would misread every
    seek picture, so the player ignores it for now. The engine build (0.159.2) must give one of them a new number;
    then the answer goes into the report and a Playback Settings line. `PassthroughEventTest` fails the day the
    numbers part, as the reminder.
95. **Item 40, a stop in the credits.** Supernova sends a stop as "watched" to Trakt from 90 % (its scrobble
    threshold). A stop inside the credits (or the last 5 %, R67) now sends at least that, so Trakt and Supernova
    agree on what was watched.
96. **Item 40, signing in again with another account.** NOVA's one-call sign-in starts a fresh sync when one account
    replaces another; Supernova's own sign-in no longer syncs a second time in that case.
97. **Item 39, IPv6 in Add connection.** An address typed with or without brackets is kept bracketed in the saved
    connection and tested bare. An address naming a network interface ("fe80::1%wlan0") is refused with its own
    message; anything else that isn't a server name or address gets one plain message.
98. **NOVA's Trakt manual upload and import (725decc)** is not in the brief's list and is not taken.

## Step 5, item 41b (added 17 Dec)

99. **41b(7), Android TV's own search: a finding, no repair (as asked).** From the code, the Shield's search can't
    find Supernova's titles, for the same two reasons NOVA fixed in bee2895. (a) The TV search setting
    (`res/xml/androidtv_searchable_video.xml`) still names NOVA's old provider address
    (`com.archos.mediacenter.videocommunity.leanback.search.VideoSearchProvider`), but Supernova's provider is
    registered under its own app id (`app.supernova.player.leanback.search.VideoSearchProvider`), so Android finds
    nothing to ask. (b) Even when asked, the provider reads the private library as the caller (Android's search),
    which the private library refuses. Not tried on the Shield. A repair would be NOVA's: one shared address for both,
    and the lookup run as Supernova; proposed for a later build if the owner wants Supernova in the TV's search.
100. **41b(1), external player.** The launch code takes NOVA's shape (one helper that starts the player and catches
     Android's refusal) so NOVA's own tests apply unchanged; the Preparing playback curtain (R55) still rises only
     for Supernova's own player.
101. **41b(2), audio focus.** The media-session Play button now starts playback as an ordinary press (NOVA's change),
     so an explicit Play can resume after another app took the sound for good.
102. **42, old screens left for 0.159.1.** None of the six named screens is provably unreachable yet, so none was
     removed: `ManualVideoScrappingActivity` and `ManualShowScrappingActivity` are still the Fix match page (opened
     from Details, Search, the episode menu and Library Care); `SubtitlesDownloaderActivity2` hosts the new subtitle
     download screen; `SubtitlesWizardActivity` is still opened by the player's "subtitles on drive" item and by
     Details' subtitle chooser; `VideoSettingsLicencesActivity` and `VideoSettingsMoreLeanbackActivity` are still
     started from NOVA's preference screen code. Each goes once its caller is replaced or proven dead.
103. **43, file boxes kept.** The old home's click listener still opens Playlists, Internal storage, USB, SD card
     and Browse network, because Supernova's Files code (the storage cards, Local Storage buttons and the shared
     network browser) still hands it those boxes. So `VideosByListActivity`, `LocalListingActivity`,
     `ExtStorageListingActivity` and `NetworkRootActivity` stay for 0.159.1 with the network listing screens; only
     the 18 library screens the sealed rows opened were removed.
104. **44, what counts as unused.** Of the 82 files the walk finds unreachable, only the 46 that came from NOVA and
     that no test, manifest entry, resource, ProGuard rule, other flavour or string names were removed.
     `WebPageLinkPresenter` was kept (the old show page still names it). Supernova's own unreachable pieces (Details
     facts, library search, hero handover and the like) are kept: their tests use them, and several are parts of
     designs still to come. Layout files only the removed code used are left for 0.159.1's resource sweep.


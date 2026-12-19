# Review of 0.159.2 (owner's walkthrough, 18 Dec 2026)

Walkthrough notes for 0.159.2. R numbers carry on after R212 (`REVIEW_0159_1.md`). The owner went through the
player and Details (19 Hold-Home screenshots 11:16–11:31, four screen recordings, the diagnostics report of 11:39).
Screenshots are 4K; pixel figures below are converted to 1080p. Each item is marked **bug** (fixed first in the next
build) or **tweak** (goes on `docs/POLISH_AFTER_0160.md` unless the owner says otherwise), with a proposed fix for
approval.

## From the owner

### Player › Subtitles
- **R213 — Download subtitles: one panel from start to finish (owner; video 11:19:33; bug).** Today: Download
  subtitles flashes a small "Language · Searching OpenSubtitles…" list (0.8 s), then an old-style dialog "Download
  Subtitles · No subtitles found for the selected reading languages · Close". Two windows doing one job, and the second
  is NOVA's old downloader (`SubtitlesDownloaderActivity2`, which the diagnostics list among the NOVA pieces that ran;
  already approved for removal on 17 Dec). **Fix (PLAYER.md already says this):** one list on top of the panel, at its
  full size and place from the first frame: Language ‹ English › on top; under it a row with the loading ring,
  "Searching OpenSubtitles…"; the results then fill the same list. If none: one quiet line in the same list, "No English
  subtitles found online", and focus stays on Language so another language can be tried. No dialog.
- **R214 — Find subtitles online on Details: the same (owner; video 11:29:43; bug).** The same small searching list
  appears in the middle of the hero, then the results list opens on the right in a different size. **Fix:** the R213
  list, opened where its results will be (the right-hand side panel's place), searching state inside it.
- **R215 — The panel behind a list: one state, not three (owner; 11:16:11, 11:16:25, 11:18:02; tweak, with a bug in
  it).** Opening Subtitle track shrinks the panel behind (to 96 %) and shades it; moving to "Choose subtitle file…"
  then fades it further. PLAYER.md asks for "~45 % brightness, 96 % size", so the size change is as designed, but the
  dimming arrives in two steps. **Also against the sheet:** the list covers the row it came from (Subtitle track and
  Download subtitles are hidden under it); the sheet says that row stays visible. **Proposed:** the panel behind
  stays exactly where and as big as it was (no shrink) and dims once, to 45 %, as the list opens; the list sits just
  below the row it came from. Same for Audio track (11:20:59).
- **R216 — "Choose subtitle file…" with nothing to choose: say it in the row (owner; 11:18:49; bug).** Today a large
  dialog "Choose Subtitles · No local or saved subtitle files were found for this title · Close". **Fix (consistency
  with Details' Subtitles panel, DETAILS.md):** when there are none, the row reads "Subtitle files" with "None beside
  the video" on the right, quieter, and no "…"; pressing it does nothing. No dialog.

### Player › controls
- **R217 — Title logo level with the clock (owner; 11:22:19; tweak).** Measured: the clock's top is 41 px from the
  top, the Three-Body logo's top 120 px. **Proposed:** raise the title block so the top of the logo box lines up with
  the clock's top. The logo box keeps its 900 × 240 size; wide logos (most) then sit with their top on the clock line,
  tall ones fill the box. Logos whose foot sits on the details line today would then start at the top instead: the
  details line follows the logo 24 px below it, so it moves slightly between titles (RULES §19 today keeps it fixed).
  The owner chooses: (a) logo top on the clock line, details line follows; (b) the whole block raised by 79 px, the
  details line still fixed (wide logos then sit a little below the clock line).
- Chapters and Episodes tabs (11:22:42, 11:23:44): looked at, nothing raised.

### Preparing playback and the player's title
- **R218 — Preparing playback never shows the title logo (owner; video 11:24:40, Task and Dexter: Resurrection;
  bug).** The diagnostics settle it: every one of the 14 Preparing screens in the report logged `logo: false`, so it
  is never found there, not now and then. Dexter: Resurrection shows the name in the house style ("DEXTER:" small
  above "RESURRECTION"), and the player then shows the real logo once playing. **Fix:** Preparing playback looks up the
  logo the same way the player and Home do (for an episode, the show's logo), from the cache first; test with an
  episode and a film that both have logos.
- **R219 — Wild Scandinavia: no logo in the player (owner; video 11:19:33; to check).** The player shows the name in
  the house style. **Check first** whether TMDB has a logo for it; if it does, this is R218's bug in the player too.

### Details
- **R220 — Logo pops in on opening Details (owner; video 11:27:23; bug).** From Home's hero (which shows the logo),
  Details opens with the name in text, then swaps to the logo about 0.6 s later. Diagnostics: the page paints in
  about 0.2 s; its artwork is ready only after 1.6–1.8 s. **Fix:** Details takes the logo Home already has (it is on
  screen and cached) for its first frame, so nothing swaps; for a title opened from elsewhere, the logo space stays
  empty and the logo fades in, never text then logo.
- **R221 — Reception the same height as Key information and Technical information (owner; 11:25:52; bug, as approved
  before).** Measured: Reception's five rows end 86 px above Key information's last row, leaving a 132 px gap above
  Cast (against 46 px under the other two). **Fix:** the five Reception rows share the height of the tallest column
  (the rows grow, the icons and words stay centred in them), so all three columns end on the same line. "Unavailable"
  rows stay (RULES, R119).
- **R222 — Artwork picker: focused picture's white ring cut off (owner; 11:28:12 Hero and rows, 11:28:53 Library page;
  bug).** The 4 px ring and the grown picture are clipped at the top and right edges of the grid. **Fix:** the grid
  gets room on every side for the grown picture and its ring (as row cards have, RULES "space around it").
- **R223 — Subtitles panel: French shows as "fre" and no flags (owner; 11:29:20; bug).** Built In rows show a globe and
  the raw code. **Fix:** language names in words from the three-letter codes too ("fre"/"fra" → French), and the same
  flags as the player's Subtitle track list (flag for real locales, globe only when unknown), as PLAYER.md's list rule.
- **R224 — Full description: easier to read (owner; 11:30:21; tweak, design to discuss).** Ideas, in words first (no
  mock-up until the owner picks): (a) more space between lines and a narrower column (about 55 characters a line);
  (b) the first sentence as a slightly larger lead line, the rest below it; (c) a small heading above the text: the
  title, then year · runtime · genres, so the box isn't a lone block of text; (d) each sentence its own short paragraph.
  Recommended: (a) + (c), which work for every description; (b) and (d) depend on how TMDB writes the text.
- **R225 — More Like This: last card cut off at the right edge when focused (owner; 11:31:24; bug).** The grown
  card runs off the screen. **Fix:** the row stops scrolling with its last card inside the same right margin as the
  left one, room for the ring included (as every other row).

### Home
- **R226 — Home: hero pushed up too far after coming back from the player (owner; 11:24:10; bug; R199's family).**
  Measured against the owner's own video of Home a few minutes later (11:27:23): at rest (focus on More) the hero's
  top is at 112 px and the Continue Watching heading sits centred 57 px below its foot, as RULES asks ("about 66 px");
  with focus on Continue Watching the page slides up 210 px and the gap stays 57 px. **On the 11:24 screenshot,
  taken just after Back from the player (11:23), the page has slid up 314 px**: the hero's foot is at 617 px and the
  heading 163 px below it. So the spacing is right; the hero is lifted about 104 px too far on the way back from the
  player (the R199 pin, which 0.159.2 re-checks only after a cold start, or the slide being added twice). **Fix:** the
  hero's place is worked out from scratch every time Home comes back (never added to the last value); a test that
  returns from the player with focus on the first row and checks the gap.

## Also spotted (checked against RULES and the page sheets)
- **R227 — Audio and subtitle list covers its own row (11:16:25, 11:20:59):** see R215; a sliver of the Download
  subtitles icon also shows under the list's bottom edge. Fixed with R215.
- **R228 — Artwork picker: "Suggested" badge runs into the tick (11:28:53, narrow posters).** **Proposed:** on
  posters the badge goes bottom-left, the tick stays top-right.
- **R231 — Details: everything under the tabs starts 110 px from the edge (11:25:52, 11:31:24; measured).** The tabs
  themselves sit on the 52 px margin, and Home's headings at 55 px, but Reception, Cast, "In Your Library", "On Disney
  Plus" and the start of their rows sit at 106–112 px. DETAILS.md: "Side margin 52 px for the hero, tabs, headings,
  the Details tab and the start of rows". **Proposed:** 52 px, so the page lines up with the tabs and with Home.
- **R232 — Details › Cast and Crew: names cut to "Michael C…", "Uma Thurm…" (11:25:52).** The surname, the part that
  tells you who it is, is the part that goes. **Proposed:** names on up to two lines under the photo (the role stays
  one quieter line); only names that still don't fit end in "…".
- **R200 proven on Home and Details (measured, 18 Dec):** the background between the grains is #000000 on 92–93 % of
  the sampled pixels and black or near-black (≤ #040404) on 96 %, the grains about 0.3 % (Home 11:24; Details 11:25,
  11:28, 11:31). 0.159.1 measured #111215. Movies, Files and Settings: no screenshots yet.
- **R204 proven:** group headings are the words centred between two thin lines in Home's More menu (Playback, This
  Title; video 11:27), Details' More menu (Library, Files & Media; video 11:29) and the player's settings panel
  (Subtitle Selection, Audio Adjustments, Picture and Speed, This Show; 11:16–11:21). **R205 proven:** while Home's
  More menu is open, More goes back to its outline (video 11:27, 0.4–2.2 s).
- **R208 proven on Details:** the open tab's underline sits 12 px below its word (11:31:24). R206 proven: ‹ › soft at
  rest beside stepped values (11:16:11). Pop-up outline measured at about 73 % white (RULES §11: 70 %): fine.
- **R229 — Player: runtime says 46 min on the title line and 47 min on the Episodes card (11:22:19, 11:23:44)** for the
  same episode. **Proposed:** both use the file's real length, rounded the same way.

## From the diagnostics report (18 Dec 11:39, 0.159.2, 12 h, 18 plays)
What the screen didn't show, each with a recommended fix:
- **R201 proven:** "Memory trend per session" now lists real runs (25 readings in the main run, not "1 reading").
- **No crashes; 18 plays, no rebuffering, no dropped frames.**
- **R230 — "On Disney Plus" opens Disney+, not the title (bug).** Both ways of asking Disney+ to find the title were
  refused by the Disney+ app on the Shield, so it fell back to opening the app's home page. Fix: see the owner's
  decisions below.
- **Two freezes of a second:** (1) Details › Extras creates the trailer's web view on the screen's own thread (1 s);
  (2) Files › a folder with "items needing a look" ran a slow pattern match while drawing (1 s). Recommended: the speed
  build (0.159.4), with the rest below.
- **Settings: 52.7 % slow frames** (limit 2 %), the worst page by far; the old subtitle downloader 13 %, Search 7 %,
  library pages 5–6 %. Recommended: the speed build, Settings first.
- **Details memory peak 515 MB** (limit 450, average 440). Recommended: the speed build.
- **Cold start 4.4 s once** (limit 4 s; the other was 2.5 s). Recommended: the speed build.
- **Library read running twice at once: 31 times** (also in both earlier reports). Recommended: the speed build.
- **Slow file reads on screen:** the metadata cache 12.4 s over 76 reads, poster decoding in the player 15 s, Files'
  drive list 6.9 s. Recommended: the speed build.
- **Cut-off text:** Movies twice (very long titles; expected after item 13 of 0.159.2).
- **NOVA pieces that ran: 9**, of which `SubtitlesDownloaderActivity2` and `SubtitlesWizardActivity` are already
  approved for removal (17 Dec) and are R213/R216's cause.

### Files › Connections › Edit (owner, 18 Dec, on the Shield, no screenshot)
- **R211 half proven:** what you type is kept without any Done (owner: "that's fixed").
- **R236 — Back in the keyboard leaves the whole form (bug; against RULES §15).** Typing a user name, Back takes the
  owner out of the form to the Connections list (the text is kept). RULES §15: "Back closes the keyboard and keeps
  the text" and returns to the row being typed into. **Fix:** Back closes the keyboard only; focus back on the User
  name row; a second Back leaves the form as usual. Test: open the keyboard from a form row, Back, the form is still
  open with focus on that row.
- **R237 — The only way out of the keyboard is Up from the top row, and it lands on Type (bug).** Left, Right and Down
  at the keyboard's edges do nothing (fine), but Up from the number row jumps to the form's first row (Type: SMB,
  WebDAV …), not to the row being typed into. **Fix:** Up from the top row goes to the row being typed into (the same
  as Back), never to another row. Same everywhere the keyboard opens (one keyboard, RULES §15).
- **R210 proven by eye (owner):** Scan library is the same size as the tab words and "looks a lot better".
- **R207 looks a lot better (owner):** Search's pictures; a screenshot later in the walkthrough.
- **R212 not proven:** no login errors, because every connection is logged in; it shows only after a fresh install.

### Home and Details heroes, side by side (owner, 18 Dec 12:42–12:44: screenshots 124250 and 124351, two videos, report 12:45)
Measured at 1080p on the same title (Wildwood), Home first, then Details. Both cards sit in the same place (top 112,
foot 931), as they should.

- **R238 — Details' hero should match Home's exactly; only the buttons differ (owner).** RULES §14d already says one
  shared hero, but the two pages draw it differently:

  | | Home | Details | Rule (§14d) |
  | --- | --- | --- | --- |
  | Text and buttons, from the card's left edge | 64 px | 48 px | 64 px |
  | Facts line | medium, no length | regular, with "2 h 12 min" | medium, with the length (R234, R235) |
  | Description letters / line spacing | about 13 % larger / 35 px | smaller / 31 px | one size |
  | Description wraps at | about 910 px from the screen's left | about 968 px | one width |
  | Logo | starts 16 px further right | | moves with the text |

  **Fix:** one hero component for both pages in fact, not only on paper: Home's text size, the 64 px inset, the
  length in the facts line, the medium weight; only the buttons (Play / Resume, streaming, More against Home's More)
  and Home's dots differ. A test lays the same title out on Home and on Details and compares every element's
  place and size, except the buttons.
- **R239 — Home's More is 87 px tall, not 66 (also spotted).** Details' Play is 66 px (R178); Home's focused More
  measures 87 px, the old size. **Fix:** 66 px in every state; test on the focused button.
- **R240 — The hero jumps up 104 px when it changes by itself while focus is in the top bar (video 124436).** The
  change from Wildwood to Tulsa King came in one frame, with no slide, and the new card landed at top 8 px, under
  the top bar, foot 828 instead of 931. That leaves a 143 px gap above Continue Watching, which stayed where it was.
  At the next change (Slow Horses) it slid and landed in the right place again. It is the same 104 px as R226 (the
  hero lifted after Back from the player), so it is almost certainly the same fault: the hero keeps a stale offset.
  **Fix (with R226):** the hero's place is worked out from scratch on every change; a change while focus is in
  the top bar always slides. Test: focus on the top bar, let the hero change, the card is at y 112.
- **R241 — The slide is too quick (owner: "a bit quick, can we slow that down").** The code asks for 600 ms with
  easing out, but on the Shield the card moves in about 170 ms (10 frames at 60 fps) and stops dead, with no
  slowing at the end. So the slide is being cut short, probably by the hero being redrawn while it moves.
  **Fix:** let it run its full time, easing out to a gentle stop, then judge on the Shield. That alone makes it
  about three and a half times slower than what you saw. Test: the slide is still moving at 400 ms and settles at
  its end.
- **R242 — Home to Details still pops (owner; extends R220; video 124414).** Timeline from pressing Details in
  More's menu:
  - 0.04 s: the menu closes; Home stays on screen for another 0.36 s.
  - 0.40 s: Details appears with the title as plain bold text ("WILDWOOD") instead of the logo, and no focus anywhere.
  - 1.65 s: the logo replaces the text in one frame (1.25 s of the text title).
  - 1.72 s: Play gets its focus (1.3 s with nothing focused).

  The picture itself was there from the first frame (good).
  **Fix:** Details opens with Home's logo, already loaded, in the first frame. The text title is shown only once
  the lookup says there is no logo, never as a stand-in while it loads; otherwise the space stays empty and the logo
  fades in (R220). Focus is on Play (or Resume) in the first frame. Test: open Details from Home; the first frame
  has the logo and the focus.
- **Also spotted:** Tulsa King shows its title as text on Home. Check whether TMDB has a logo for it, as for Wild
  Scandinavia (R219).
- **Report:** the keyboard on Files › Connections logged a key pressed again and again with nowhere to go, five
  times (12:39–12:40: q, 1, ⇧, Clear, a). That is the trapped focus of R237, confirmed. Nothing else is new: no
  crashes; the slow file reads and the library read running twice are already booked for the speed build.

### Launch at 14:23 local time (owner, 18 Dec, no screenshot)
- **R240 also happens at launch.** On opening Supernova, the hero sat too high again. The first slide put it back in
  its right place. So the stale offset is there from the first frame, not only after the player or with focus in the
  top bar. The fix stays the same: work out the hero's place from scratch every time it is drawn, launch included.
  Add a test: a cold start puts the hero at y 112 before any change.
  **14:34, a third way (owner):** scroll down to Customise Home, then back up: the big gap is back, and the next
  change puts it right. Test that too: scroll to the foot of Home and back, and the hero is at y 112. **Next report:** read the launch at 14:23 for
  the hero's first layout and the cold start time (R199).
- **R200 proven everywhere (owner):** pure black on Home, the library pages, Details, Search, Files and Settings.
  Home and Details were also measured on screenshots (black on 92–93 % of pixels).

### Owner's checks (18 Dec, afternoon, on the Shield)
- **0.159.1 item 2, half proven (owner):** Details opened from Home, the library pages and Search results is always
  Supernova's own page; no old NOVA show page anywhere. Still to try: from Files (an episode file) and from the
  player's info, and Play, Mark as watched, Fix match and Remove (Remove closes the page with a notice).
- **R203 proven by eye (owner):** no age badge says where its rating came from. Not yet seen on a title rated only
  abroad.

### Home and Customise Home (owner, 18 Dec 15:43–15:49; screenshots 154422–154946)
**From the owner:**
- **R240 again at the 15:43 cold start** (after 20–25 minutes or more): the hero was too high until its first
  change. It sometimes sticks when scrolling up and down too. It's the same fault, booked.
- **Proven (owner):** Home's menus (More, a row card's long-press, Continue Watching's long-press) look right;
  Customise Home's Move arrows (154812) look a lot better; the icons in Customise stay white and turn black on focus.
- **R248 — Row name: type into the row itself (owner, 154833).** Today Row name opens a window holding a text box
  and the keyboard. The text box can't be selected and repeats what the Row name row already shows. **Fix:** the
  Row name row is the text box; the typed name appears in it as you type, and only the keyboard opens, under the
  row, the panel's width. This is already the rule for a library page's Page name (LIBRARY.md: "the one keyboard
  floats over the panel straight under this row, the panel's width; the text appears in the row"), so Home follows
  it. Back closes the keyboard and keeps the name (R236). **Approved (owner, 18 Dec).** Correction from the owner:
  the library page's Page name does **not** do this on the Shield either; it opens the same window with a text box
  and the keyboard. So both break LIBRARY.md; both get the fix (the library side at the library walkthrough).
- **R249 — Years: the second section is missing (owner, 154911).** The owner remembered right: the library pages'
  Year list has **Quick Choices**, then a second section, **Your Own Range**, with From and To. Home's row
  settings never got it (a 0.158 judgement call gave it the quick choices and decades instead). This list also
  breaks R190: the same calendar icon is repeated on every line. **Fix:** one Year list wherever years are chosen,
  the library's: Any year (∞) and Last 5 years (clock) under Quick Choices, each with its span and count; then Your
  Own Range with From and To, stepping only through years that hold titles; decades and This year have no icon.
  Whether the decades stay is the owner's call (the library list has none). Mock-ups
  `home-row-years-0159-2/tv/01` (the library's list) and `02` (decades kept under their own heading); Drive
  "2026-12-18 Home row Years (R249)". Rows with three or more choices show ‹ › (R250).
- **R251 — Add a row is too narrow (owner, 154946).** Measured: Add a row is 558 px wide, while the same panel
  opened for an existing row is 732 px and Customise Home behind it 795 px. **Fix:** Add a row and a row's settings
  are one panel with one width, 732 px.

**Also spotted (checked against RULES and HOME.md):**
- **R243 — Title logos are hit and miss everywhere (owner, 18 Dec: "it's all hit and miss" on the heroes, Details
  and Preparing playback; Wildwood on Home, 154730).** At 12:42 Home showed Wildwood's logo; at 15:47 the
  same hero shows the title as plain text. So the logo lookup sometimes fails or loses its cached picture. Fix with
  R218 and R242: one logo lookup, cached, used by Home, Details, Preparing playback and the player. Check the
  15:43 report for the failed request.
- **R244 — Two items share an icon in Continue Watching's long-press (154730).** "Play from the start" and "Remove
  from Continue Watching" both use the clock-arrow (RULES §10: no two alike in one menu). **Fix:** Remove from
  Continue Watching gets its own icon (a clock with a minus).
- ~~R245 — "Mark as unwatched" on a half-watched film (154730).~~ **Withdrawn:** it's on purpose (P10: a watched
  or started title offers Mark as unwatched, which also forgets where you stopped); the owner guessed it.
- **R245 (new) — Rename it "Reset watch status" (owner's idea, approved 18 Dec).** The Library group of every title
  menu: not started → Mark as watched; started → Mark as watched · Reset watch status; watched → Reset watch status.
  Reset clears the watched mark and the resume point. Its own icon (an eye with a curved arrow), never the
  clock-arrow of Play from the start (R244). The Undo notice's second button reads the same. Replaces P10's wording.
- **R246 — Trending on Trakt and Popular on Trakt share the star (154802, 154746).** Same icon in Customise Home and
  on Home's headings. **Fix:** Trending gets the rising-arrow icon; Popular keeps the star.
- **R247 — The Customise Home panel cuts across its own button (154802).** The panel's left edge sits about 30 px
  over the right end of the Customise Home button. **Fix:** the panel keeps clear of the button, at least 24 px.
- **R250 — Row settings' stepped values have no ‹ › (154833, 154946).** Includes (Both), Minimum rating (Any) and
  Maximum items (15) have three or more choices but show no arrows (RULES §8: ‹ › always, soft at rest). **Fix:**
  add them, as on the library pages' Customise.
- **R252 — The keyboard's Shift key is small and grey (154833).** Its arrow is thinner, smaller and greyer than the
  white letters beside it. **Fix:** an icon at the letters' size, white, black on focus.
- **Docs:** HOME.md's Customise Home section still describes Your Rows, Add a row, Built-In Rows; the app follows
  the newer Shown On Home · Hidden with Move · Hide (0.158). Correct HOME.md. RULES §14d says row cards 24 px apart;
  HOME.md (later) and the app have 40 px. Correct RULES.

### The fade behind the top bar (owner, 19 Dec 02:23; screenshots 022350 scrolled, 022402 at the top, clipped by the
Shield's screenshot tool)
- **Proven (owner):** Customise Home's Move goes without a jump; the icon picker works and looks right. At the top
  of Home there is no fade at all (022402), as it should be; the hero sits at y 112 there.
- **R253 — The top fade comes down too far and in two steps (owner).** Measured on 022350 (1080p, brightness of the
  sky in the artwork under it): 0–112 px nearly solid (92 % to 85 % black), then a straight fade from 85 % to nothing
  between 112 and 232 px. The bend at 112 px is the "darker line, then a faded line" the owner sees. Cause: the
  Shield has no live blur (Android 11), so `TopNavigation.drawFade` uses its deeper fade, 115 dp (230 px) tall
  with a bend at its middle. **Fix:** one smooth curve with no bend, and shorter: full behind the bar's words, then
  easing out to nothing at about 150 px (the bar's words end at about 84 px). A test reads the fade's stops: no
  bend, gone by 150 px. RULES §1 already says "never a solid band or a hard line".
  **One fade everywhere (owner, 19 Dec):** Home and every library page (Movies, TV Shows, your own pages) must have
  exactly the same fade from the same code. Checked: they already share one piece (`TopNavigation.drawFade`); Home,
  Movies and TV Shows feed it through `MainFragment`, your own pages through `CustomLibraryActivity`. The test
  draws the fade on all four and compares them pixel for pixel, including how it fades in as you scroll.
- ~~R254 — The hero peeking at the left may be smeared.~~ **Withdrawn (owner, 19 Dec):** the owner sees nothing
  wrong; most likely it is simply that hero's own artwork (a 23 px sliver can't show which). Not booked.
- **R253 approved (owner, 19 Dec).**
- **Also seen:** the ring beside Files while a scan runs (022350): correct (RULES). "12 12 12" shows a text title,
  one more for R243.

### Your own page › Customise page (owner, 19 Dec 19:00–19:07; screenshots 190056, 190125, 190159, 190246, 190314, 190402, 190720)
Measured at 1080p (screenshots ÷ 2). The panel runs from y 112 to 1046 (934 px of the screen's 1080).
- **R255 — Delete this page sits too low and its focus box is cut off (owner, 190056, 190402; bug).** Rows have
  26 px between the focus box and the panel's sides, but the Delete row's focus box runs from 966 to 1049, over the
  panel's bottom edge (the outline vanishes there). The note "Your videos stay in your library." ends 16 px from the
  edge, so the row reads low. It also differs from LIBRARY.md: the note should show only while the row is focused,
  on the right, with no "Delete page" pill; today it is always under the title and a pill appears on focus.
  **Proposed:** build it as the sheet says (one line; note on the right only when focused; OK deletes with Undo) and
  give the panel the same 26 px below its last row as at its sides. Test: the focused Delete row sits wholly inside
  the panel with 26 px to spare.
- **R248 seen on the library too (owner, 190125):** Page name still opens a box window above the keys. Already
  approved: type into the Page name row itself, the keyboard straight under it.
- **R256 — The Customise keyboard is not the Search keyboard (owner, 190125 against 190720; bug, RULES §15).**
  Measured: Search's keys are 60×64 px on a 68 px pitch, mid-grey on black; the Customise keys are about 44×58,
  narrower and taller, and so dark (one shade above the panel) that they barely show. The bottom row differs too
  (Search has a microphone key; Customise has none, and Space, Delete and Clear have other widths). RULES §15: one
  keyboard everywhere, only its size changes, scaled as one piece. **Proposed:** one keyboard component, scaled to
  the panel's width with every ratio and colour unchanged; a test compares key shape, gaps and colours between
  Search and the Customise panel. **Decided (owner, 19 Dec): the microphone key on every keyboard** (a long name is
  sometimes easier to say).
- **R257 — Lists open on top of the Customise panel, not beside it (owner, 190159, 190246, 190314; changes RULES §11,
  13 Nov).** Today a list opens to the left of the darkened panel, so the screen fills with two panels ("window on
  top of a window"). **Proposed:** a list opened from a side panel takes the panel's place: same position and
  width, its top level with the panel's top, the panel hidden behind it (not shown darkened beside it). Back returns
  to the panel on the row you came from. Scope to confirm (see question).
  **Decided (owner, 19 Dec): not replaced, stacked.** The panel stays where it is (darkened, as now); the list opens
  **on top of it, over the same spot**, not off to its left, so the screen never fills with panels side by side.
  Everywhere a list opens from a side panel (Customise page, Filters, Home's row settings, the player's panels).
- **R258 — Chosen genres first (owner, 190159).** With Documentary chosen, you scroll to find what's ticked.
  **Proposed:** in any list where you can tick several (Genres, Studio / Network), a **Chosen** section at the top
  holding the ticked items, then **All Genres** (or All Studios) A to Z, both with the usual centred headings. Ticking
  moves an item up when the list next opens, not while you're in it (so focus doesn't jump).
- **R249 seen on the library too (owner, 190246):** the old Years list (Your Own Range first, decades, This year, no
  icons) is still there. Already approved: the one Year list everywhere.
- **R259 — "und · 64 titles" (owner, 190314; bug).** "und" is the code for "undetermined": TMDB gave no original
  language for 64 titles. RULES says missing information is "Unknown", and the audio and subtitle lists already turn
  "und" into "Unknown"; this list skips that shared step. It also uses the sparkle, which RULES keeps for Automatic.
  **Proposed:** "Unknown · 64 titles", last in the list, the neutral grey tile with no letters; use the shared
  language-name step so no list can show a raw code. The next diagnostics report should say why 64 titles have no
  language (missing from TMDB, or not asked for).

### Also spotted (checked against RULES and LIBRARY.md)
- **R260 — Scroll arrows drawn on top of a row's words (190159 "History · 7 titles", 190246 "1970s", 190314
  "English · 251 titles").** RULES §16: a fade band about 84 px tall, the list fading into dark, the arrow in the
  band's middle. Here the arrow sits on the words and the fade is faint. **Proposed:** the §16 band, in the one shared
  list, so every long list gets it.
- **R261 — The genre counts disagree with Search (190159 against 190720).** Customise: Action 39, Comedy 50,
  Documentary 35, Drama 248, Crime 122. Search: Action 23, Comedy 54, Documentary 39, Drama 256, Crime 122. Search
  also merges Sci-Fi & Fantasy (20) where Customise lists Fantasy (30). **Proposed:** one genre list and one count,
  from the one library read, for Search, Filters, Customise and Home's rows; a test that the same library gives the
  same counts on each.
- **R262 — The Customise panel covers its own button (190056; R247's twin).** The panel's top (y 112) sits over the
  toolbar, hiding the Customise page button; when a list opens and the panel shrinks back, the button's white corner
  peeks out at the top right (190125, 190159, 190246, 190314). **Proposed:** the same fix as R247 (Home): the panel
  clear of its button, so the button stays visible with the outline it gets while its panel is open (RULES §2).
- **R250 applies here too (190056):** Includes, Minimum rating, Sort by and Show step with Left / Right but show no
  ‹ ›. Same fix as Home's row settings.
- **Checked and correct:** group headings centred between lines in Title Case; icons white at rest, all different;
  Order and View as chips; flags beside each language with English the British flag; the darkened page behind.

### Settings › About (owner, 19 Dec 23:34–23:35; screenshots 233426, 233437, 233455, 233504, 233531)
- **R263 — Licence text breaks its sentences short (owner, 233531; bug).** Paragraph 2 runs the full width (to x
  about 1650 at 1080p), but a) to d) stop at about 1195 and leave the right-hand third empty, with a paragraph gap
  after every broken line ("…prominent notices" / "stating that you changed…"). The licence files have hard line
  breaks every 60-odd characters, and the page treats each line as a paragraph. **Proposed:** reflow before showing:
  a single line break becomes a space, a blank line starts a new paragraph, and a), b), 1., 2. start a new
  paragraph. Test: a licence with hard-wrapped lines shows each paragraph as one block, full width.
- **R264 — A licence's name row takes focus and does nothing (owner, 233455, 233504; bug).** **Proposed:** the name
  row is not focusable. Up and Down move from one licence's "Read the licence" to the next, and each card opens as
  its button gets focus (as it does now when the row is focused). Test: Down from one licence's button lands on the
  next licence's button.

### Also spotted (checked against RULES)
- **R265 — "AVOS / NOVA native eng" runs into its description (233455).** The name is cut with no "…" and touches
  "Native decoding…". **Decided (owner, 19 Dec):** a long name ends in "…" with a gap before the description, and
  scrolls to show its full length while its licence is focused (as cut-short text does on focused rows elsewhere).
- **R266 — Licence descriptions are jargon and cut short (233455).** "Native audio dynamics processing; exact pinned
  correspon…", "Shared media libraries; LGPL2.1 build, GPL/version3/nonfr…". RULES: plain words. **Proposed:** one
  plain line each ("Evens out loud and quiet sound", "Plays most video and audio formats"); the technical notes go in
  the opened card, in full.
- **R267 — "based on NOVA 6.6.4" is out of date (every About screenshot).** Supernova has taken NOVA's changes up to
  6.6.15 (17 Dec), but the line is typed into the code in three places (`SettingsAboutPage`,
  `FoundationAboutWorkspace` twice) and in `credits.json`. **Proposed:** one value, set by each NOVA check, used
  everywhere ("based on NOVA 6.6.15").
- **R260 applies here too (233426, 233437, 233531):** the scroll arrows sit on the words ("portion", "Log in",
  "what you typed").

### The scroll fade (owner, 233426, 233437; "a visible black bar")
- **R268 — The fade paints black over the background, so a grain-free bar shows (owner; bug).** Measured on 233426
  and 233437 (the share of lit grains in a 400 px strip right of the text): 0.4–0.9 % on the page, falling to 0 % from
  y 931 to 1003 at 1080p, then back to 0.5 % at once below 1008. So the band doesn't fade the words into the page: it
  paints a black strip that rubs out the speckle, with a hard edge where the grains start again. On a pure-black
  page with speckle, that reads as a black bar. The same happens at the top band. **Proposed:** fade the list's own
  content (the words and rows grow transparent towards the edge) and paint nothing over the background, so the
  speckle runs unbroken behind it; the arrow sits in the band's empty middle, never on a word (R260). One shared
  piece for every scrolling list and page. Test: in a render, the grain density inside the band equals the page's.

## Owner's decisions (18 Dec 2026)
- **Everything approved for the next coding run, R213–R232, bugs and tweaks alike** (owner: "anything I find in this
  build should go to the next build"; this overrides the polish list for these items). R231, R232 and R233 were found after
  the first approval; **all three approved too (owner, 18 Dec)**; R234 (Home's medium weight on both) and R235 approved the
  same day. R236 and R237 are against RULES §15 and go in the next run as bugs (owner: anything found in this build). **R238–R242 (the two heroes, the jump, the slide, Home to Details) approved for the next run too (owner, 18 Dec).** R232 as described: every card keeps its width and
  room for two name lines; short names use one; the role line sits at the same height on every card; only a name too
  long for two lines ends in "…".
- **R221:** the Reception rows themselves get a little taller (and the icons and words a little bigger) to fill the
  height; not five rows with big gaps between them.
- **R217:** the whole title block (logo and the information under it) moves up so the top of the block lines up with
  the top of the clock. RULES §19 updated.
- **R224: approved, option 1** (`docs/design/proposals/full-description-0159-2/tv/01`; Drive "2026-12-18 Full
  description (R224)"): a heading (the title, then age badge · year · runtime · genres in the soft label colour), 30 px,
  then the text at 28 px with 46 px lines in a box about 960 px wide. DETAILS.md updated.
- **R233 — Details' tabs sit exactly where Home's first heading sits (owner, 18 Dec; measured on 11:28:12 and the
  11:27 video).** Home, from the hero's foot: top of the "Continue Watching" words 44 px, their middle 57 px, the
  cards about 109 px. Details: top of the tab words 91 px, middle 100 px. The owner prefers Home's spacing and wants
  the two pages identical, the text as well as the hero, so moving between them changes nothing: **Fix:** the tab
  words' top 44 px below the hero's foot (up about 47 px), the same as Home's heading; RULES §14d changed from "about
  66 px" to Home's figures. Their left start is right (the pill's edge on the 52 px margin, as in the top bar).
- **R234 — The hero's facts line is bold on Home and regular on Details (owner, 18 Dec).** In code, Home's hero sets
  the line in medium weight; Details' doesn't, although DETAILS.md calls it the one shared hero. **Fix:** the same
  weight on both, Home's medium (it reads better over artwork), and a test that the two heroes' facts lines match.
- **R235 — Home's facts line leaves out the running time (also spotted, 11:27 video).** Home: "18 · 2026 · Crime,
  Drama, Thriller"; Details: "18 · 2026 · 1 h 55 min · Crime, Drama, Thriller". HOME.md asks for Age · Year · Length
  · Genres on both. **Fix:** Home shows the length too.
- **R230:** the owner was testing it: the Disney+ app opened at its own home page, not at the title. **Fix:** open the
  title itself (its Disney+ link where one can be found); the app's home page only as the last resort, saying so.

- **R243–R252 approved for the next run (owner, 18 Dec)** (R245 withdrawn). **R249: option 1, the library's list**,
  with one change: From and To each get their own monochrome icon (→| and |←, as in `library-pages/tv/43`); RULES
  §10 updated (one Year list everywhere; From and To with icons). R248 also covers the library's Page name.
- **Correction (Claude, 19 Dec):** the R249 mock-up's "library's list" was wrong. The library's real list is R88
  (owner, 0.158.25, REVIEW_0158_25): Your Own Range first, then Quick Choices with the decades that hold titles, each
  with its count. Asked the owner which one becomes the one list: image 1 (Quick Choices first, no decades) or R88.
  **Owner (19 Dec): image 1 everywhere** that list appears (library Filters, own pages' Customise, Home's row
  settings), with From and To icons; it replaces R88. RULES §10 and LIBRARY.md updated.

- **Long hero title (walkthrough item 10): not proven** — no title in the owner's library to test it (18 Dec).
  **Home and Customise Home walked through (owner, 19 Dec)**; R254 withdrawn for good (Trinity's own artwork,
  023116).

- **R255–R277 approved for the next coding run (owner, 19 Dec)**, with R256, R257 and R265 as decided above;
  R269–R277 are in `DIAGNOSTICS_0159_2.md`.

## Not yet walked through
**19 Dec evening: your own page's Customise page walked through (R255–R262; R256 and R257 decided). Still to do on the library pages:
Movies and TV Shows (grid, list, Filters, sort, long-press);** then Search, Files and Settings.
The rest of `WALKTHROUGH_0159_2.md` (cold start, missing login, pure black, menu headings, tab underlines, keyboard,
Home, library pages, Search, Files) and the rest of `WALKTHROUGH_0159_1.md` on black.

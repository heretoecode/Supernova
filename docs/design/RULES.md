# Supernova design rules

**The one place for every current decision: how things look (§1–23) and how they behave (§24)** (started 12 Nov
2026 at the owner's request; behaviour added 16 Nov). When the owner says
"redesign this page", the page is built from these rules first; the owner is only asked about what they do not
settle. Each rule names where it was decided and the mock-up that shows it. Where an older document disagrees, this
file wins; where this file and the owner disagree, the owner wins and this file is corrected the same day.

How to use it:
0. **Current decisions live here; the owner notes (`docs/0.1xx/OWNER_NOTES.md`) are the diary of how we got here.**
   When a decision changes, change it here the same day and mark the old diary entry "Replaced <date>: see RULES §n".
1. Read the whole file before drawing a page. Check every element on the page against its section.
2. If a rule nearly fits but the page is different, follow the rule and say so in the message to the owner.
3. Only ask the owner about things no rule covers. Every answer becomes a rule here (or changes one).
4. Rules are tweaked, added and removed as pages are designed. Note the date and the reason; move replaced rules to
   "Replaced rules" at the bottom so nobody revives them.

Sizes are at 1080p. Sources: `docs/0.157/OWNER_NOTES.md` (§n), `docs/0.157/REVIEW_0156.md` (P-numbers and ideas),
`docs/REVISIT_LATER.md` (Files v1–v13), `CLAUDE.md` "Global look".

---

## 1. Pages and background
- **Every page is plain charcoal `#16181C`**, content straight on it, using the full width. No Space Black artwork, no
  page panels (owner, 7 Nov; §18). Pages change over one by one, after each is reviewed on charcoal. **Exception
  (owner, 17 Nov):** in 0.157.2 Home and the library pages take the same charcoal background now, ahead of their
  0.158 redesigns, so every page matches.
- **Speckled background (owner, 18 Nov; from 0.158 part B, replaces plain charcoal behind pages):** base `#111215` with
  fine, faint white grains (about 20 in every 1,000 pixels, mostly 7–22% white, about 1 in 7 at 45%), drawn once at
  the screen's own size with a fixed pattern, never moving, never smoothed (`background-speckle/tv3-2`). Content
  sits straight on it: **no pane behind lists** (tried and declined, 18 Nov). The tone to aim for: **elegant and
  cinematic**. Panels, menus and caption boxes stay solid as before. After it lands, every page is checked on it.
- **Pure black base (owner, 13 Dec 2026, R176; replaces the `#111215` base):** the page base is **`#000000`**, with the
  same speckle on it (same grains, same pattern; a grain's white is what it was, so it shows a little more on
  black). Everything that fades into the page or stands in for it fades to black too (hero and Details fades, the
  top bar's band, edges of lists that fade out). Panels, menus, caption boxes, keys and buttons keep their own
  colours. Judged on Shield screenshots (Drive "2026-12-13 Background - pure black with speckle", B, D, F, G, M):
  everything pops more, no tint. Refinements it shows up are reviewed in the 0.158.26 walkthrough.
- No page title on a top-level page: the top bar already says where you are.
- TV safe margins: about 56 px at the sides, 54 px at the bottom. **One side margin (owner, 18 Nov):** every page's
  content lines up with the top bar's edges (the clock's right edge); Home's rows alone run off the edge.
- **Typing happens on a page,** not in a side panel: fields on one side, the keyboard on the page, help under it
  (Files v6, Search, Fix match).
- Flat-page sizes (Files): rows about 128 px tall, names 36 px, second lines 27 px, buttons 64 px. Denser lists
  (Search results) may use about 96 px rows with 32 px names and 24 px second lines.

## 2. Top bar
- **Built in 0.158 (the note below is now the rule):** left to right Home · Movies · TV Shows · your page (+ until it
  is set up); on the right Files · Search · Settings and the clock, every one a word in one font. **No dots** between
  them; no line under the bar. The bar's edges are the one side margin (§1).
- **One signal slot on the left of "Files"** (owner, 12 Nov), showing one thing at a time: a small spinning ring while
  a scan runs (the same size and line weight as the icons); otherwise a small white dot when the library needs
  attention; otherwise nothing. Nothing shifts when it changes. Not a notification bar.
- Home + Left stays on Home; the clock is not focusable.
- The top bar follows the focus-and-path rule (section 3): it switches page after a short pause (**250 ms**, owner,
  30 Nov); media pages are kept alive once built and show within 150 ms of the switch.

- **0.158 top bar (owner, 18 Nov; mock-up `files-review-0157-1/08`), built in 0.158:** no SUPERNOVA
  wordmark; places shift left. Media pages (Home, Movies, TV Shows, own pages) open as focus lands on them; tools
  (Files, Search, Settings) need OK. Looks: plain word; white box with black text = focus; soft grey box with a faded
  word = the open page while focus is elsewhere. No underlines in the top bar. **Every item is a word, tools
  included (Files · Search · Settings, no icons); one font, weight and size for every word and the clock; words
  centred on their letters** (owner, 18 Nov; `files-review-0157-1/09` A). Tabs elsewhere keep §3/§4 for now.
- **Behind the top bar, every page (owner, 21 Nov):** content scrolled up runs behind the bar blurred and dimmed,
  fading out at the bar's foot; never a solid band or a hard line (Home, library pages, Details).
  **One fade, one piece of code (owner, 19 Dec 2026, R253):** identical on Home and every library page; one smooth
  curve, full behind the bar's words, gone by about 150 px at 1080p. **Built in 0.159.4** (`TopNavigation.drawFade`,
  the only copy).
- **Details marks where you came from (owner, 6 Dec):** on Details (and any page opened from another), the top bar's
  open-page mark sits on the page it was opened from: **Home** from the Home hero or a Home row; **Movies, TV Shows or
  your own page** from that library page; **Search** from Search. Never by the title's kind (a film opened from Home
  marks Home, not Movies).
- **Grey box follows focus at once (owner, 21 Nov):** when focus moves to another media page in the bar, the old
  page loses its grey box immediately, not when the new page has loaded. Resting on a tool (needs OK) leaves the
  open page's grey box where it is.

## 3. Focus and "where am I" (the most important rule)
One brightness scale that follows your path, everywhere, top bar and tabs included (§25; mock-ups
`tab-style/08`–`15`):
- **White box with black text and icon = where the remote is.** Fill `#F4F6FB`, ink `#0B0D12`. Nothing else on
  screen is a box at rest: anything that would look like a half-focused box (a grey button, a chip behind a tab) is
  plain until focused (e.g. Search's Clear history, §26).
- **Grey box = open, while the remote is elsewhere (owner, 27 Dec 2026; replaces the bright and dull underlines of
  12 Nov):** the open page in the top bar and the open tab in every tab row (Details, Files, Settings, Playback
  Settings) wear the same soft grey box (white at 16%, text at 72%), whether the remote is below them or above them.
  No underlines anywhere. Mock-up `tab-grey-box/02`.
- **Path boxes are only for tabs and the top bar.** A button that opened a menu goes back to its resting look;
  the menu beside it shows where you came from (owner, 12 Nov).
- **Artwork does not get a box:** it grows and gets a solid, thick white ring, with room around it so the grown card
  never crowds a line or heading. **Hero cards** show focus on their first button instead.
- **Exactly one focus on screen.** E.g. on Search results the remote is on a result, so the keyboard shows no focus.
- Inside a focused row everything turns to dark ink: labels and icons black; the chosen chip black with white text;
  switches: on = black track, white knob; off = light grey track, white knob (owner, 12 Dec, R128,
  `settings-0158-25/tv/03`; was a dark knob when off); colour dots keep their colours, the chosen one gets a black ring
  (§5, §6).
- Focus never disappears and never jumps somewhere unexpected: holding Down must not lose it; a hidden view must
  never take it (diagnostics, NOVA's hidden grid); after an action it stays on the item you pressed.
- Mock-ups showing focus are checked by the owner reading them **without captions**.
- **No NOVA screen may run hidden behind a Supernova screen** (owner, 12 Nov). Hidden NOVA screens steal focus (the
  hidden grid; the search screen behind Fix match). When coding starts: one sweep finds them all and removes them,
  each with a build and tests; anything not obviously dead goes to the owner as a list first.

- **One shape for every small box (owner, 18 Nov; 0.158 part B):** buttons, pills, chips and the focus and open boxes
  in tabs and the top bar share one height on a row (66 px; **owner, 14 Dec 2026, R178: was 52**, too flat: the word now has
  equal space all round, 22 px above, below and at the sides; Drive "2026-12-14 Home hero - More button" 5), **20 px corners** and tight side padding (about 22 px);
  solid fill = something to press, outline = information. Rows, cards and heroes keep their own corners
  (`background-speckle/tv3-*`; corners `background-speckle/corners-A-B-C`, B chosen).

## 4. Tabs
- Plain words on one line, each with its own icon (Details tabs, Files tabs; §18), under the top bar, **about 48 px
  below it at 1080p** (owner, 12 Dec, R127).
- **Files and Settings: one identical tab row (owner, 12 Dec), measured from `settings-0158-25/tv/03`; the
  116 px below confirmed 1 Jan 2027, #382: the app stood at 104).** Moving
  between the two pages, nothing in the tab row moves or changes size. At 1080p: the tab boxes' top 116 px from the
  top of the screen (about 46 px under the top bar's words); words 28 px, regular weight; icons 26 px, 12 px before
  the word; each tab the one small-box shape (66 px tall, 20 px corners, 22 px sides), 16 px apart; the first tab's
  box starts at the page's left margin (64 px); the lifted-pen line 12 px below the boxes, from margin to margin;
  the first heading or row about 48 px below the line. Unfocused words soft grey-blue `#9AA4B6`, the open tab's word
  white. Files' Scan library at the right end of the same row, on the boxes' centre line. One shared tab-row piece
  builds both pages, with a test that their tab rows match to the pixel.
  **Details** uses the same words, icons, boxes, gaps and line; only its height differs, set by the hero (§14d).
- **The line under every tab row is the library toolbar line (LIBRARY.md, `LiftedPenLine`): margin to margin, white at 35%, about 2 px in the middle,
  thinning and fading out towards both ends like a lifted pen (owner, 12 Dec: Files, Settings, Details
  and the player alike, one shared piece; never a flat line of even width).** **Exactly 12 px below the bottom of the
  focus box on every page with tabs or a toolbar (owner, 14 Dec 2026, R179: measured on the Shield Details 22, Library
  13, player 9, Files 7, Settings 4-5; the owner liked Library and the player); the line the same brightness
  everywhere (Files and Settings drew it at about half).** **The line's own shape (owner, 14 Dec, R180; Drive
  "2026-12-14 Line under tabs - lifted pen" 2):** brightest and thickest in the middle, **60% white and 2.5 px** at
  1080p, thinning and dimming smoothly towards both ends but **still visible right to both margins** (about 13% white
  and over 1 px at the ends, softened over the last few pixels); replaces the even 35% line the build drew. Wherever
  a separator line sits under tabs or a toolbar, it is this one line. **Boxes in a tab row or toolbar 16 px apart**
  everywhere (library toolbar was 8). The
  open tab's grey box sits clear of the line (owner, 27 Dec: underlines replaced by the grey box, so the 12 px
  underline gap of 17 Dec, R208, no longer applies).
- Focus and path as section 3: focused tab = white box; open tab while the remote is elsewhere = the top bar's grey
  box (owner, 27 Dec 2026).
- **Moving along tabs switches the page** straight away.
- **Up into the tab row always lands on the open tab** (owner, 16 Nov), never the tab above the focus.
- **Down from the top bar lands on the page's open tab** (owner, 27 Nov), never on its content; Down again enters it.
- **Up through a page reaches the tab only from its first row, with the page scrolled back to its top** (owner,
  27 Nov): rows scrolled out of sight stay reachable one by one; a read-only page scrolls with Down / Up first.
- **Down from a tab goes to that tab's first row.** Memory is kept where you jump away directly (closing and
  reopening a panel, the top bar and back), and a row that opens its own list gets focus back on return (P12).
- Tab titles **never pop in**: the full set is drawn with the page; content fills in inside with "Loading…", then a
  "none found" line (§12). Empty tabs on Details hide (the rest close up).
- A count badge on a tab when something there needs a look (Files).
- The number of tabs follows the content; nothing on the right of the tab row limits it (§18).

## 5. Sections, headings, lines and gaps
- **Every section heading has an icon**, then the heading in white, 32 px, medium weight (§26).
  **Exception (owner, 1 Jan 2027, #387):** the season headings of a show ("Season 1") have none: the same icon would
  stand there once for every season.
- **A heading sits closer to its own content than to what is above it:** about 26 px below, 64 px above. Sections
  are separated by that gap, **never by a line**.
- **Lines only between rows you can select**, never under the last row. Exception (owner, 12 Nov): long read-only lists
  of facts (the Details tab) get faint row lines, no column lines. Plain information (tips, read-only facts)
  has no lines (§26). Lines are faint (Search and Files: about 8% white on charcoal).
- On Details' read-only columns, column dividers and row separators are visible but quiet (see Open questions).
- Headings line up with everything else; a focused heading never sticks out to the left (§1 round 5).

## 6. Text and wording
- **British English, plain words.** Short labels; reword rather than wrap.
- **Label / value pairs:** labels soft near-white `#C9D3E6`, values pure white and a little bolder. Difference by
  weight, not dimness. Second lines also `#C9D3E6`.
- **Missing information says "Unknown"** (quieter than real values); a row is never removed (§1).
  **Exception (owner, 12 Dec 2026, R119):** a missing score in Details › Reception reads "Unavailable"; all five
  Reception rows always show.
- **No blue for text or values** anywhere (§6). Single values (steppers, lists) are plain white.
- **The year is never part of a title** (0.159.4): it belongs in the facts line and in the streaming results'
  "title · year" line. A show filed as "Name (2019)" reads "Name" everywhere, even when two shows share the name.
- Dates: day month year, e.g. "12 Nov 2026"; with a time "5 Nov · 14:40". Say "local time", never a place or zone.
- Dots (·) separate facts in a line of text, never places or buttons.
- **Nothing vanishes from the middle of a line** (owner, 13 Nov): anything temporary gets a line of its own and the
  whole line fades, so nothing slides to close a gap.
- **Standard wording (use it everywhere the same thing appears):**
  - Play / "Resume S1 E1 · 16 min left" (Details hero, §3). Short form on pills: "Resume S5 E3" (§26).
  - "Watched", "Unwatched" for state.
  - **Movies and TV Shows, as in the top bar** (owner, 12 Nov): never "film", "series" or "TV series" in labels, pills
    or headings (e.g. pills "Movie" / "TV show", folders "Movies" / "TV Shows").
  - "Fix match" (not "Report Incorrect Match"), "Clear history", "Show all …".
  - Streaming: "Stream more from the world of X" (fiction), "Stream more related to X" (non-fiction), "Stream more
    from <person>" (§26). Never "similar" in Search.
  - Empty states say what is going on: "Everything looks fine", "Nothing in your library matches …".
- Typed letters show in bold inside matching results (Search).
- **Long lists in one value (owner, 21 Nov):** a value that can list many things (studios, countries, languages,
  audio languages, subtitles, video formats across files, genres beyond the limit) shows **at most two, then "and N
  more"**, and never fills its line: if two don't fit, one and "and N more". Mixed technical values across a show's
  files show the most common, then "· 6 files differ" (e.g. "1080p H.264 · 6 files differ").
- **No lone word on a line (owner, 21 Nov):** a sentence is never allowed to wrap so that one word sits alone on the
  next line; split facts onto their own lines instead (e.g. the file name on one line, its facts under it).

## 7. Rows
- One row style everywhere: icon (or thumbnail), name, plain second line; long names end in "…".
- **Status pills** sit in a fixed column between the names and the buttons: plain text in a thin outline, no colour,
  all the same width, and they stay put when the row is focused (Files v4). **Changing text never moves anything (owner, 26 Nov):** a pill or button
  whose words change while it works (progress, Scan library) keeps its icon pinned (left inset in a pill; the right end,
  on the margin, for Scan library), uses fixed-width digits and caps long names with "…". A pill may carry an icon (Search §26:
  ▶ Resume, ✓ Watched, ○ Unwatched; the open-in-app icon for a service).
- **Experimental label** (owner, 13 Nov): a large new feature still being proven gets a small outlined "Experimental"
  label right after its name (Seek previews); removed once it has proven itself.
- A pill tells you something the heading doesn't (no "In library" under "In your library").
- The left of a row is what it is; the right is what OK does (e.g. the download icon on a subtitle, shown on the
  focused row only).
- The focused row shows its own buttons (up to about five); the remote's Menu button opens the same actions as a menu.
- **Everything in a row sits on the row's centre line** (owner, 13 Nov): label, value, chip, switch, arrow, tick — in
  every row, menu and panel (§20).
- Instant actions with an **Undo** notice instead of "are you sure?" where the action can be undone. Real deletions:
  one clear warning in Supernova's own design (§23.5).

## 7b. Pickers, warnings and options
- **One folder picker for the whole app** (Files browser in picking mode): the heading states the task ("Choose a
  folder for Movies"), one breadcrumb shows the location; "Current" marks the folder in use; New folder at the bottom
  (§28). **In the pop-up (owner, 28 Dec, #332):** OK on a folder opens it at once; "Use this folder" stands at the top of
  every level; icons: tick, arrow up, folder (films and TV keep theirs), folder with a plus, drive; the location is never
  cut at its end (the panel widens, then the path loses its beginning: "… › Films"). On a full page the focused folder
  offers Open · Use this folder. System and hidden folders (Android, LOST.DIR, System Volume Information …) never show.
- **Warnings:** left-aligned (heading, name, text, options, buttons); the safe choice has focus first ("Keep file").
  **Delete warnings (owner, 20 Nov; LIBRARY.md › Delete warnings):** "This can't be undone." shows only while the
  Delete button is focused, beside it, with a full stop; options sit under a **Clean Up** heading (history in
  Supernova, Trakt history, delete the folder if it's left empty: on); with more than one file, a ticked list (ticks
  on the right, a **Select all** switch) and a running total; the Delete button names the count.
  **With Radarr or Sonarr connected (0.163.1, #365)** a delete has the Undo notice: the line beside Delete is then "You
  have 6 seconds to undo it.", and nothing is deleted or told until the notice has gone.
  **Summary line on its own (owner, 20 Nov):** the summary of what an action does ("Deletes **8 files · 19.2 GB**.")
  always has a line to itself; any further explanation goes on the line underneath, in the soft colour. Every warning
  and menu that sums something up follows this.
- **Undo notice (owner, 20 Nov; `rows-captions/tv/20`, `21`):** after an instant action that can be put back (Remove
  from library, Hide a row, Clear history, Remove a connection): a box at the foot, centred, in the menu look (§11);
  a monochrome icon for what it was (film, TV show, row …) left of "<Title> removed from your library"; two buttons
  in the 66 px shape, **Understood** (focused; closes it, focus back to the next item) and **Undo** (owner, 20 Nov: an
  accidental OK can never undo); Back or six seconds close it too, focus back to the page; a thin line along its foot runs down over 6 seconds, with clear room between it and the
  button. Not for harmless toggles such as Mark as watched, which flip in their own menu instead.
- **Technical facts line (owner, 20 Nov):** wherever files are told apart (delete, choose a version, Files), show the
  first three a file has of **Edition · Resolution · HDR · Sound · Video codec**; a missing one lets the next move up.
  Size goes on the line below with the file name and where it lives.
- **Row card caption (owner, 27 Dec 2026, #320):** on every row card the title and its second line (year, length) have
  about 10 px between them, the pair anchored to the card's foot; captions always on the picture (titles under the
  picture only on library posters). A YouTube extra uses a plain still from the video, not its designed thumbnail.
- **Rows that run on below the screen (owner, 27 Dec 2026, #320):** the page scrolls by whole rows; the next row's
  heading is always whole, and the tops of its cards peek in under a soft fade over the page's foot with a small down
  arrow. Never a heading cut through. Mock-up `tab-grey-box/02`.
- **Focused row ink (owner, 27 Dec 2026, #322):** on a focused row the title and icon are full ink #0B0D12, the
  second line too (owner, 1 Jan 2027, #378: 0.162's read as grey). A row's second line is 22 px or larger with a hairline
  round it, focused or not, so that `#C9D3E6` and `#0B0D12` are the colours the eye sees,
  and a storage bar's used part ink with its empty part ink at about 20%.
- **Heading over a list of rows (owner, 27 Dec 2026, #325):** a heading's letters end about 19 px above the top of its
  first row's focus box at 1080p, so a focused first row looks as if the heading sits just above it; about 64 px of
  space above the heading stays.
- **Scan status (owner, 27 Dec 2026, #324):** nothing when idle; "Looking for new videos…" with the top bar's icon
  while a scan runs; "Couldn't look on <drive or connection>" only on a failure. The status and the icon never disagree.
- **Choosing between copies (owner, 26 Dec 2026, #315):** every list that chooses between copies of one title (Play,
  Resume, Play from the start, Delete file, Copy, Details' Files) uses the same rows: the facts line on top; below it the
  size and where the copy lives ("On this Shield", "USB drive", the connection's name as Files shows it); an icon for
  the place (screen, drive, server), never two alike; the copy on the Shield first and the default; a centred title
  with lines either side ("Choose a Copy", or the action's own words, e.g. "Delete Which Copy?"). Mock-up
  `versions-315/01`.
- **Offer real options, not just yes/no** (owner, 12 Nov): e.g. Delete has switches for Supernova history and Trakt
  history, off by default.
- **Badges and counts agree:** a tab's badge, its summary fact and its rows use the same number and words (§28).
- **Tab row facts:** the right of a tab row shows the open tab's facts, dot-separated; on Files it ends with the scan
  control. No line between tabs and facts; a guaranteed gap instead.
- The first heading under a tab row sits about 48 px below the line, so it reads as the page, not part of the tabs.
  A heading never repeats the tab's own name.

## 8. Choices and settings
- **One setting is one row.** Up/Down moves between settings; Left/Right goes through its choices. Chips never wrap
  and a setting is never split across two rows (REVIEW_0156 ideas).
- **Two choices → inline chips on the row.** The chosen one sits in a small rounded chip (light grey at rest; black
  with white text on a focused row). No separators between chips (§6).
- **More than two choices → one value stepped with Left / Right (owner, 21 Nov; `library-pages/tv/63`, `68`):** the row
  shows only the current value with ‹ › beside it **always** (owner, 27 Nov: at rest the arrows are soft, about 45 %;
  on the focused row full strength), so a changeable value is always recognisable. Applies app-wide from now on (Customise page, Playback Settings,
  Settings …): any row still drawn with three or more chips changes when its page is next built.
- **On/off → a switch.**
- More than five → **reduce or reword** the options first (freedom to rethink, CLAUDE.md); only then the shared
  choice list (section 9).
- Prefer clock times and real values to abstract ones (Sleep timer → "Stop playing at": Off · 17:32 · 18:02 · 18:32 ·
  End of episode).
- **› only on rows that open a list or page** (owner, 14 Nov). Actions show their verb in plain text (Clear, Send, Save,
  Back up); their progress and "Done" show in the row itself, never as an Android notification.
- Avoid click-throughs and pop-ups wherever an inline choice fits. No "‹ value ›" arrows where chips fit.
- Long explanations are short help lines, never full-page blue boxes of text (§20 Backup).

## 9. The shared choice list (long lists: languages, countries, encodings, services)
- One design for every long list (§20): flag or mark, name, then pills where useful (e.g. "Original", "SDH").
- **The chosen item has the white tick on the right** — never a radio circle, never a blue tick.
- **No Cancel / Done buttons:** Back closes. A choice takes effect at once (a chosen service moves up into
  "Selected" straight away, animated).
- Countries get flags. **Every language gets a flag (owner, 27 Nov; replaces "flags only for real locales"):** the
  country most tied to it (English · UK, Spanish · Spain, Portuguese · Portugal, Arabic · Saudi Arabia, Hindi · India,
  Swahili · Kenya, Chinese · China, Persian · Iran, Hebrew · Israel, Malay · Malaysia …; a regional variant uses its
  own country: Brazilian Portuguese · Brazil, Latin American Spanish · Mexico, Canadian French · Canada). A test lists
  every language the app can show and fails if one has no flag. **The neutral mark** (only for "Automatic", "The
  film's original language", "Unknown" and languages with no country, e.g. Latin, Esperanto) is redesigned: a
  flag-shaped rounded tile in soft grey, the same size as a flag, with the two-letter code in white ("LA", "EO") or
  a small sparkle for Automatic / original; never the old globe.
- Codes get plain words (subtitle encodings: no bare "CP1252").
- **Used for every long list** (owner, 13 Nov; mock-ups `choice-list/01`–`04`): interface, audio, subtitle, download and
  Details languages; Country; Your services; subtitle encodings; the player's Subtitle track and Audio track lists (with
  their approved name + pills rows). Short action menus (More, long-press, Sort) stay menus.
- **Width:** the longest item in the whole list plus the standard padding (min 360 px, max 40% of the screen, "…").
- **One choice:** OK ticks and closes. **Several:** OK ticks / unticks, the list stays open; ticked items sit under
  **Chosen, A–Z**, above the rest under **All Genres** (All Studios, All Languages …; owner, 19 Dec 2026, R258).
  **Rows move only when the list next opens,** never under the remote: focus stays on the row just ticked. (Replaces
  "glides up into its place", 13 Nov.) Several studios or networks can be ticked, as genres can.
- **Studio / Network icons (R94):** a network (the name a TV show is filed under) shows the TV icon, a film's studio
  the building. **Their own logos (0.160.2, `library-filters-0158-25/tv/03` picture 6):** from TMDB, drawn white, in
  the middle of one box of 110 × 40 px at the row's left, as large as its width or height allows, with 24 px from the
  box to the name (#281, owner, 25 Dec 2026), so every name starts at the same spot; the TV or building icon sits in
  the middle of the same box where TMDB has no logo, or one that is a filled badge and would be a white block. Focused, the
  logo turns black with the text.
- **Hide spoilers (Settings › Library, off by default; 0.160.2):** an episode you haven't started has its own picture
  blurred (Home's rows, Details' episodes, Search, the player's Episodes strip and Up Next) and its description
  replaced by "Description hidden until you watch this episode." The show's artwork, titles, films and an episode you
  have started stay as they are.
- **Subtitles for the hard of hearing (Settings › Subtitles; 0.160.2):** Prefer · Avoid · Either (default). With
  several subtitles in your language the player takes that kind, and Download subtitles lists it first (Avoid: last);
  one made for the exact file stays at the top. It never leaves a video without subtitles.
- **Search appears automatically when a choice list has more than 12 items** (grouped menus such as Sort excepted) (more than one screen), at the top, worded for
  the list ("Search countries", "Search services"); a list that grows past 12 (services come and go) gains it, one that
  shrinks loses it. OK opens the shared keyboard in its own matching panel beside the list; results filter live.
- **No title or back header** on a list opened from a row (the row already named it): no "‹ Subtitle Track" header;
  Back returns (fixes 0.156 P6, the odd focus round that header).

## 10. Menus (pop-up and context menus)
- **Watch status (owner, 18 Dec 2026, R245; replaces P10's "Mark as unwatched"):** not started → Mark as watched;
  started → Mark as watched · Reset watch status; watched → Reset watch status (clears the mark and the resume point;
  its own icon, an eye with a curved arrow).
- **Every item has its own icon; no two alike in one menu**; opposites get mirrored icons (A–Z / Z–A) (§15).
  **Lists of values (owner, 14 Dec, R190):** an icon only where it tells items apart (Restore: automatic backup
  clock-arrow, your own the save icon; Years: Any year ∞, Recent clock, From →| and To |← (owner, 18 Dec, R249));
  plain values (decades) have none, never one icon repeated down a list.
- **The current choice is a tick on the right.**
- **Every menu row is one line (owner, 25 Dec 2026, #278; mock-up `tags-row-278`, picture 2):** a row that shows a
  value (Tags) has it on the right in the quieter value style, then ›, cut short with … rather than widening the
  menu or adding a second line; every row and its focus box are the same height.
- **Only as wide as the longest item plus the standard padding** (24 px each side), never a fixed width.
- **Group headings in menus and side panels** (More menu, long-press, Playback Settings, every one; owner, 17 Dec,
  R204, replaces R189's "sentence case, white, on the left, with an icon, no lines"): **the heading's words centred,
  Title Case, the soft heading grey, with a thin line on each side of them**, as before R189 (commit 04f0260), so a
  group reads as a new section and never as one more item. One shared heading piece (`SupernovaStyle.groupHeading`).
  **32 px above it, 12 px below (1080p; #279, owner, 25 Dec 2026)**, so it belongs to its own rows; a panel's first
  heading keeps only the panel's own top padding.
- **Icons in lists of values (R190, owner 14 Dec):** only where they tell items apart: Restore shows an automatic
  backup with the clock-arrow, your own with the save icon; the year list keeps Any year (∞) and Last 5 years (clock),
  and From and To each have their own (→| and |←; owner, 18 Dec 2026, R249); This year and decades have none.
- **One Year list everywhere (owner, 18–19 Dec 2026, R249; `home-row-years-0159-2/tv/01`; replaces R88's order):**
  library Filters, own pages' Customise and Home's row settings alike: **Quick Choices** (Any year ∞, Last 5 years
  clock, each with its span and count), then **Your Own Range** (From →|, To |←, stepping only through years that
  hold titles). No decades, no This year.
- **A single action at the foot of a panel (Delete row, Delete page, Clear filters) has no heading:** a plain line
  sets it apart (owner, 13 Nov).
- No menu title; a single list has no heading. **Anything opened from a named item has no title** (menus, side panels
  such as Artwork); warnings keep their heading because it is content. **The Full description pop-up is the text alone: no title,
  no Close, no Copy** (owner, 18 Nov; replaces its heading). Two or more groups: each group has a heading, its words centred
  between two thin lines ("——— Library ———"; R204, 17 Dec).
- **Small menus fold inline (owner, 16 Nov 2026):** if a menu's choices would add only a button or two to the row that
  opens it (for example Boost → "This copy · Everything queued" on a row with Pause and Cancel), put them inline on the
  row instead (Boost this · Boost all · Pause · Cancel), as long as the row stays at about five buttons or fewer. A
  menu is for longer lists. Check this before drawing any menu.
- **Opens beside the button or item that opened it** (drops down under a toolbar button), never in a corner (§19; owner,
  13 Nov).
- **Menus versus side panels (owner, 14 Nov 2026):** the "beside the button" rule is for menus (short pick-lists such
  as Sort, Filters, a long-press menu). A **side panel that changes the page behind it** (Customise page, Artwork,
  Playback Settings) always floats on the right, wherever its button is, so the page stays in view and updates live
  as you change things. On an empty page the page's message steps aside while the panel is open and the space beside
  the panel shows the live result.
- Never offer what does nothing or makes no sense (no Restart on an unstarted film; no "More info" when OK already
  opens it) (§4, §19).

## 11. Panels and pop-ups
- Pop-ups, menus and side panels: `#16181C` at **99%** opacity (owner, 19 Nov, judged on the TV over the speckle,
  `background-speckle/tv4-F`; was 95%, 13 Nov; 90% before that),
  one shared value (§4). **Edge (owner, 19 Nov, judged on the TV, `rows-captions/tv/05` no. 3):** a thin **white
  outline at 70%** (about 1.5 px at 1080p) **plus a dark shadow spreading outwards** (black at about 85%, about 48 px
  soft, offset 18 px down), so menus float above the page and keep a crisp edge over poster captions. Same for every
  pop-up, menu and side panel. **Over video** (Playback Settings): the same outline and shadow (owner, 21 Nov).
- Focused item: filled white, black text and icon (section 3).
- **A list opened from a panel opens over the same spot (owner, 19 Dec 2026, R257):** the panel stays, darkened and
  pushed back as below, and the list sits on top of it, over the panel's own place, never off to its left: the
  screen never holds panels side by side. Everywhere a list opens from a side panel; it replaces R86's "beside the Filters menu". The 13 Nov wording below
  stands except "offset a little down and left".
- **Lists opened from a panel have a title (owner, 25 Dec 2026, #291; replaces "no title" of 13 Nov below):** a centred
  heading with the row's own icon and name and a line either side, like the panel's own section headings (owner, 25
  Dec, later) (e.g. "Audio track", "Download subtitles"), soft `#C9D3E6`; the list's
  rows have equal space above and below. A language's flag stands in the icon column, on its own, like a row's
  icon (owner, 25 Dec). Mock-up `player-panels-289/02`, `03`.
- **Settings the device can't do are hidden, not greyed (owner, 25 Dec 2026, #296):** e.g. Spatial audio on a TV
  without it. A setting that only waits for another one (Background opacity while Background is off) stays greyed.
- **A panel keeps clear of the button that opened it** (owner, 18–19 Dec 2026, R247/R262): at least 24 px, so the
  button stays in view.
- **A list opened from a panel sits on top of it** (owner, 13 Nov; replaces "never stack", 0.156 P5): the panel behind
  is darkened and pushed back slightly (about 45% brightness, 96% size) with the row you came from still visible; the
  list in front is offset a little down and left, with the faint edge and a deeper shadow; no title or back header;
  Back closes it and returns to that row. Mock-up `player/28` (bottom).
- Panels are sized to their content. **Every side panel floats** (owner, 13 Nov): rounded corners, a gap from the
  screen edges, sized to its content and scrolling inside, like Playback Settings (Customise page, Artwork, …).

## 12. Buttons
- Rest: plain (no grey box that could read as focus). **On artwork (Home and Details heroes): a thin white outline at
  70%** (owner, 14 Dec 2026, R177; replaces "a dark box at about 72%", invisible on dark heroes), the same white as
  menus and the keyboard; Drive "2026-12-14 Home hero - More button" 3. Focus turns it into the white box.
  Focused: the white box. Disabled: the rest look at 40%.
- **Hero buttons** (Home More; Details Play / Resume, streaming, More) use the one small-box shape: **66 px tall, 22 px
  at the sides, 20 px corners** (owner, 14 Dec, R178; were about 87 px with 35 px above and below).
- **Size never changes** between states. One shape: rounded rectangle, 12 dp corners. Buttons fit their content.
- Icons are one size and invert with the text on focus.
- **Streaming button:** the service's name with the **open-in-app icon** (a box with an arrow leaving it); OK opens
  the title in that app (deep link where possible) (BUTTONS doc; §3). The same icon on every streaming pill.

## 13. Icons and logos
- Line icons, no background behind them (no filled circles) (§1 round 4, §19).
- Service logos in **full colour**, app-wide, no background (§23.9).
  Exception (owner, 11 Dec; P120): the list in Settings › About › Services shows each official logo in white,
  in the line-icon style (`about-redesign/tv/10`).
- Reception: icons only (IMDb, Rotten Tomatoes, Metacritic, TMDB, the awards trophy), no written names.
- **One icon picker, app-wide (owner, 2 Dec):** headed groups People · Occasions · Genres (USERS_TAGS.md, `users-tags-v7/tv/17`);
  Automatic only when opened from a Home row; new icons are available wherever the picker is used.

## 14. Artwork, cards and heroes
- **Every piece of artwork has one thin white line on its edge with a soft inner shade** — heroes, row cards,
  Details tab cards, the player strip, library posters, Search thumbnails (§18 v17). **Sizes (owner, 19 Nov, judged
  on the TV, `rows-captions/tv/01`, `02`):** the line at rest is **solid white, 1 px at 1080p** (was 1.5 px at 60%:
  washed out). **The inner shade fades (owner, 27 Nov):** a soft gradient from about 35 % black at the
  white line to nothing about 24 px in (1080p), never a flat band with a visible inner edge. **The shade is on the artwork only (owner, 13 Dec 2026, R174):** a card's caption panel (library cards' title lines) stays flat right up to the white line, with no shade over it; on the 0.158.25 Movies page the shade ran round the caption too and read as a second line inside the edge. **The focus ring is solid white, 4 px at 1080p** (was 6 px: too
  thick).
- Focused artwork grows and gets the solid thick white ring (section 3). **Library posters:** the poster and its two
  lines underneath are one card; the whole card grows and the ring goes round both (owner, 13 Nov).
- **Cast and crew (owner, 14 Nov 2026; `details-background/21`):** portrait cards (2:3, like TMDB's photos) with
  rounded corners and the artwork edge, name and role underneath, initials when there is no photo; never circles.
- **Library poster caption (owner, 14 Nov 2026):** line one the title (the only bright line); line two always keeps a
  TV show's size: not started "3 seasons · 30 episodes" (one season: "10 episodes"), started "S2 E3 · 18 of 30
  left" (progress shows in the corner badge, §14c; no "Resume", no minutes left for shows); films started:
  "42 min left"; line three follows the sort.
  **Spacing (owner, 13 Dec 2026, R175; Drive "I"/"J" in the 13 Dec background folder):** the three lines spread
  evenly over the caption panel, not bunched in the middle: about 12 px (1080p) from the panel's top to the title and
  from the last line to the white edge, with the middle line exactly halfway between the other two (about 18 px
  gaps), **measured from the title's baseline** (the tails of g, p and y don't count, or the gap above looks bigger;
  owner spotted it on `K`, 13 Dec). **Text a size up (owner, 13 Dec):** title 24 px (was 22), the two lines under it
  20 px (were 18), at 1080p; the caption box keeps its height. Drive `M`/`N`. The same on the focused, grown card,
  scaled with it.
  **A long title (0.159.2, cut-off titles):** comes down from 24 px to 20 px to fit before it ends in "…"; the box
  keeps its height. Home's hero title, like Details', takes two lines and shrinks (30 to 18) before it is cut.
  A genre's name on Search's cards shrinks too (13 to 9 sp; owner, 1 Jan 2027, #422).
- **One row card size:** 16:9, 400×225 (focused 432×243), 40 px gap (§14d), a sliver of the next card at the edge (§9).
  Title and details inside the picture on a shade; no blue caption bars. Library posters keep one portrait size on
  every library page, with a plain white title and grey line underneath.
- **Heroes:** Home and Details the same size and place, 1776×820, the next row or tabs peeking below; Home has
  carousel dots. Going from a Home hero into Details the card stays exactly where it is (REVIEW_0156 Home).
- Hero text: **no tagline anywhere** (owner, 13 Nov); description **two lines** on Home and Details; More › Full description opens a pop-up sized to the
  text, mirroring the hero: title, title line (seasons/episodes), then the text; no icon.
- **Hero buttons sit in a fixed place at the bottom left** of the hero, whatever the text length (owner, 12 Nov).
  **Below the Home hero (owner, 19 Nov):** at rest Home always shows something below the hero, at least the first
  row's heading; how much of its cards is free (5–20% is fine). Never only the hero.
  **Home hero: one button, More** (owner, 19 Nov): its menu holds Details and Play / Resume, so Left / Right change
  the hero at once. Details keeps Play / Resume then More.
  **Home hero changing by itself (owner, 10 Dec; R40):** the first automatic change comes one interval (Settings'
  hero interval, 8 s by default) after the last key press, not after 30 s; then one change per interval. Still paused
  while focus is on the hero and never while a row is focused.
- **Artwork picker by place:** Hero and rows · Library page (one backdrop for hero and rows; posters for library
  pages); no title; a side panel sliding in from the right, the hero previewing the picture you are on.
- ~~Home row cards: caption box under the 16:9 picture~~ **Replaced 19 Nov: see §14c** (text over the artwork,
  corner badge, every row alike).
- Service titles in a row: centred colour logo, title · year on one line; no play icon on library items.

## 14d. One hero, one row (owner, 21 Nov 2026: principle approved; measurements proposed, `home-v3/tv/01`–`05`)
- **The hero is one shared component**, the same code and layout wherever it appears (Home, Details: movie, show,
  season, episode). Only the buttons and what sits under it differ: Home has one button (More) and carousel dots;
  Details has Play / Resume (or the streaming button) and More, with the tabs below.
- Layout (1080p): **1816 × 820 at x 52** (owner, 21 Nov: edges on the top bar's edges; was 1776 at 72), y 112, 24 px corners, the 1 px white edge with inner shade; a dark
  shade from the left (and a little from the foot); the text block **anchored to the bottom**, so the buttons never
  move whatever the text: buttons 56 px above the foot, the two-line description 40 px above them, the facts line 16
  px above that, an optional title line ("Season 2 · Episode 8 · Title") above it, the logo (inside 900 × 240) 24 px
  above. Left edge of text and buttons 64 px in.
- **The row is one shared component** wherever rows appear (Home, Details Episodes / Extras / More Like This, and any
  row added later): heading with its icon (32 px, medium), 26 px to the cards; cards 400 × 225, **40 px apart** (was
  24; see Decided below), row
  design A (title and one line over the artwork's foot), the corner badge; focus grows to 440 × 248 with the 4 px
  ring. The player's rows are separate.
- **Decided (owner, 21 Nov):** the description is two lines at most. **The first line under the hero lines up on
  Home and Details:** Home's first row heading and Details' tab row sit at the same height (the heading moves up a
  little, the tabs down a little, to meet; the text centred about 66 px below the hero's foot; **replaced 18 Dec 2026, R233:** exactly Home's figures, the top of the words 44 px below the hero's foot, their middle 57 px, on both pages). **Row headings are
  never focusable** and have no buttons: Move and Hide are removed from Home; rows are ordered and switched on and
  off only in Customise Home (OK picks a row up, Up / Down moves it, as in Columns). **A focused card never overlaps
  its neighbours** (as library posters): it grows 8% (432 × 243, was 10%) and cards sit 40 px apart (was 24), so
  the grown card and its 4 px ring keep about 20 px clear. **Text block bottom-left** (owner, 21 Nov), anchored as above.
- **Next episode label (owner, 25 Nov; `next-episode/tv/01`, `03`):** a running TV show whose next episode airs
  within 7 days gets a small outlined label (66 px shape, calendar icon) on its own line 22 px above the logo:
  "New episode today / tomorrow / Sunday", or "every Sunday" once the last three aired that weekday. Never moves the
  facts line or buttons; not focusable; Home and Details alike.
- **Pickers opened from a panel row** (icon picker, like the keyboard, §15) open under that row, the panel's width;
  **the row that opened it is never covered**, it stays fully visible above the picker (owner, 21 Nov).
- **Facts line (owner, 21 Nov):** Age rating badge · Year · Length · Genres, **up to four genres** (TMDB order; was
  three). No dot after the age badge: its outline already separates it (dots separate plain facts, §6).

## 14c. Progress badge and row cards (owner, 19 Nov 2026; replaces every progress bar on artwork)
- **No progress bars on artwork or captions anywhere.** Progress is one **badge in the top-right corner** of the
  artwork: library posters, Home rows, Details rows (Episodes, Extras, More Like This), the player's Chapters and
  Episodes rows, Search results, and anything else that shows a title, film or episode.
  **Search's small thumbnails (owner, 25 Nov, `search-v6/tv/08` A):** the same badge scaled to 30 px; Search's pills
  only where they add words ("Resume S2 E3"), no Watched / Unwatched pills.
- **The badge** (`rows-captions/06-pie-badge.png` B, `04-ring-sizes.png` medium): a white circle **48 px at 1080p**,
  inset about 8 px from the corner, soft shadow. Inside, black fills like a clock **from 12 o'clock clockwise**
  (a pie), inside a **white rim of 3 px** (owner, 19 Nov, judged on the TV, `rows-captions/tv/10`; the black pie is
  42 px across) so it never vanishes on dark artwork. **Watched:** the same circle with a black
  tick. **Not started:** no badge. A show's badge shows episodes watched out of all; a film or episode, time watched.
- **Row cards (Home, Details, player): design A** (`rows-captions/02-rows-A-B-C.png` frame 2): 16:9, 400 × 225
  (focused 440 × 248); title and one line **over the bottom of the artwork** on a dark fade; no caption box under the
  card; the badge top right. Replaces "caption box under the 16:9 picture" (13 Nov).
- **Library posters** (`rows-captions/01-poster-captions.png`, `03`): the caption under the poster keeps exactly
  three lines (title, size or "S1 E4 · 5 of 8 left", the sort line), no bar, no empty strip; the badge top right.
- **Marks on posters (0.163.1, F22):** three switches in Settings › Library: an unwatched corner, the watched tick and
  the episodes left as a number. On library posters only; a film part-way keeps its clock.
- **No picture, but a poster (0.163.1, #385):** a hero whose backdrop is missing shows the poster, whole, in its place.
- Not affected: the player's own seek bar, and progress of a task in a row (scans, backups, downloads).

## 14b. Details pages (all four kinds)
- **Tabs in one master order, shown or hidden, never moved:** Details · Episodes · Extras · More Like This (§29).
  Movies have no Episodes tab. The page opens on its most useful tab.
- **Metadata row, one order everywhere: Age rating (outlined badge) · Year · Length · Genres** (TMDB order, three at
  most). Missing items are left out of the row. Seasons and episodes add a **title line** under the logo
  ("Season 2 · Episode 8 · Title"), the same as the player.
- General principle: a **master list** for any set of contents (tabs, metadata, menus): fixed order, items hidden when
  they don't apply, never reordered per page.

## 15. The keyboard (one keyboard for the whole app)
- **There is one keyboard** (`PreviewKeyboard`), used by every text box: Search, Fix match, connection forms,
  subtitles search, everything. Any change or fix is made once, in it, and applies everywhere (owner, 12 Nov). No
  screen builds its own keyboard or its own keyboard focus handling.
- Layout: number row always shown; lower-case QWERTY; `/` after L; `. @` after M; Shift; `#+=` opens the symbols
  page (ABC returns); bottom row `#+=` · Voice · Space · Delete · Clear. **Bottom row look (owner, 12 Dec, R147;
  `search-0158-25/tv/1`):** `#+=` · Voice = the microphone alone, centred · **Space** = the word alone · **Delete** =
  the word (the backspace icon wasn't recognisable) · **Clear**; no other icons on these keys. Made once in
  `PreviewKeyboard`, so every text box in the app gets it; replaces R134's "delete is its icon alone". **No Done or Cancel keys anywhere (owner, 17 Dec, R211;
  replaces "Forms add Done · Cancel"):** what you type is kept as you type; Back closes the keyboard and keeps the
  text; Clear empties the box; a form's own Save / Connect button saves the form. **No Phone key (owner, 25 Nov; replaces the key of 14 Nov):** typing or pasting from the phone app works as in
  any other app, with no button: while our keyboard is open, the box keeps a real Android text session (Android's own
  keyboard kept out of sight), so the phone app offers its typing box by itself and the text lands in the box (proven on the Shield with the iOS app, 17 Dec). **Password boxes have a show/hide eye** beside the box (owner, 14 Nov).
- **The keyboard's own box (owner, 13 Dec 2026; Shield screenshot `Supernova_20261213_233825`, drawn as Drive "E/F Search - box round keys only"):** the keys sit in one thin white outline (70% white, as §11's outline), its corners a little rounder than a key's, round the keys only, never the text box. The text box sits above it with a clear gap (about 30 px at 1080p). It is the same everywhere: on a flat page (Search, Fix match), in a form, and when it opens from a pop-up or panel row (e.g. the search box of a long genre list); only its size changes, scaled as one piece, so the ratios and the look never change. Keys stay dark grey with white letters (white is the focus, §3); the text box stays dark too.
- **The microphone key is on every keyboard** (owner, 19 Dec 2026, R256), not only Search's: a long name is sometimes
  easier to say.
- **Focus starts on T** (the most common first letter of film and series titles).
- **Focus stays on the key you pressed,** however fast you type. Results arriving or the page refreshing never take
  it away (Fix match bug, §27).
- Shown on the page, not in a side panel. **Opened from a row in a menu or side panel** (Page name in Customise page,
  a choice list's search): it floats **over that panel, its top straight under the row being typed into, the
  panel's width, never covering the row**, so the text and the keys are in one place (owner, 21 Nov, `library-pages/tv/66`; replaces "beside
  the panel, never covering it", 13 Nov). Back returns to the row, keeping the text (R211). On Search the field and keyboard are on the left, results on the right; the
  keyboard stays visible.
- Typing is forgiving wherever it searches: capitals, punctuation and a leading "The" ignored, one-letter typos,
  original titles, TMDB / IMDb / TVDB / Trakt numbers (Files v11).

## 16. Moving around (remote behaviour)
- **Back and page position (owner, 18 Nov; replaces "Back first jumps to the top, then to the top bar", §23.3):**
  Back from anywhere on a top-level page goes straight to the top bar; the page stays where it was underneath, so
  Down returns to it. **Opening another page and coming back starts that page at its top.** Going deeper and back
  (a poster → Details → Back) returns to the item you came from, focus on it.
- **Launch focus (owner, 27 Nov):** when Supernova opens on Home, focus sits on **Home** in the top bar (the one
  place focus starts in the top bar unasked). **Except on a first launch while the welcome is showing (owner, 30 Nov,
  Claude's call):** focus starts on **Start fresh**, the one thing to do; Up still reaches the top bar.
- **Reopening (owner, 4 Dec; replaces 18 Nov, P55):** if you left Supernova **more than 30 minutes ago**, it opens on
  Home (launch focus as above), whether it was closed fully, ended by Android or left in the background; within 30
  minutes it returns where you left it, focus restored. (Replaces: closed fully → Home, background → where you were.)
  **Home itself always opens at its top (R23, 9 Dec):** reopening onto Home never restores a row, so the hero sits
  under the bar and focus is on Home in the bar.
- **Age rating (owner, 18 Nov):** the badge is always the first item of a title's details line (Preparing playback,
  player, Details, heroes); no reasons line.
  **The badge holds the rating only (owner, 17 Dec, R203):** where Settings' country has none, another country's
  rating is converted to the UK scale (P126), and nothing says where it came from, on the badge or anywhere else.
- **Headings come back into view (owner, 7 Dec; P109):** focusing a section's first row always shows its heading; for
  the page's first section the page scrolls right back to its top. Headings stay unfocusable. One shared piece for
  every page (Files tabs, Library Care, Settings, Search and the rest).
- Read-only pages (Details tab) have nothing focusable: Down/Up scroll, one more Up returns to the tabs (§1).
- **Moving things (one gesture app-wide):** OK picks the item up (it lifts, with ⌃⌄), Up/Down moves it, the page behind
  follows live, OK or Back puts it down; focus is locked to the item meanwhile (Home rows, list-view columns) (§19).
- **No scroll bars anywhere** (owner, 17 Nov; `files-review-0157-1/02` C): when a page or list runs off the screen, a
  small down arrow sits in the empty right-hand margin at the foot of the list, and an up arrow at the top once there
  is something above (faint when there isn't). No arrows when everything fits. A row half off the screen stays.
  **In a menu, panel or pop-up list that scrolls: a fade band (owner, 30 Nov; replaces the arrows in the menu's right
  margin of 20 Nov):** the full width of the list, about 84 px at 1080p, fading from the list into dark, with a down
  arrow in its middle at the foot; the same with an up arrow at the top once there is something above; each band only
  while there is more that way (`trakt-list-row/tv-v3/02`). **The band fades the list's own rows, never paints over the
  page (owner, 19 Dec 2026, R260/R268):** the words grow transparent towards the edge, the background and its speckle
  run on behind them, and the arrow sits in the band's empty middle, never on a word. One shared piece. Pages keep the small arrows in the right margin, **except
  Search's two result lists** (owner, 12 Dec, R148/R153), which use the fade band.
- Rows a left arrow appears beside: move the whole row right to make room; never just the first card (§19).

## 17. Motion
- Smooth, never popping: tabs drawn at once (§12); the hero slides like a row with artwork pre-loaded (§11; P128); the
  title logo glides to the compact logo going into the tabs (§1); player controls linger about 3 s after resuming
  (P9); the HUD shade is a soft full-width gradient (P13).
- Follows the system "remove animations" setting.

## 18. Streaming and the library
- **The library is the key:** Search shows streaming titles only when something in the library matches, as related
  titles under it (§18).
- **Where to Watch off removes every streaming feature** (buttons, pills, More Like This "On your services", Search
  streaming results, the streaming tip); Trending and Popular keep their own switches (§18).
- A title with no file opens its service's app, never a Supernova page (§3).

## 18b. Trakt: signing in never starts tracking (owner, 30 Nov)
- Signing in to Trakt (from Settings, the Trakt list row or anywhere) only connects the account. **Scrobble while
  watching, Sync resume points and Sync your library stay off until the user turns them on** in Settings › Services ›
  Trakt; they are off by default. Wherever a sign-in starts outside Settings, it says so in one line: "This only lets
  Supernova read your lists. Telling Trakt what you watch stays off; turn it on in Settings › Services › Trakt."

## 19. Player
- **Pause / play and Settings on the player's controls line (owner, 11 Dec; P117; `player-buttons/tv/01`, option 3):**
  round glass buttons, 60 px at 1080p: white at 16% with a thin white line at 25% on the edge, a white icon; focused,
  solid white with a black icon and a soft shadow. Settings is the cog alone, no word. Only these two buttons; the
  rest of the app keeps its own buttons.
- **Title logo:** wherever a title is shown large (Home and Details heroes, the compact Details logo, Preparing playback,
  the player) it is the title's **official logo artwork**; when a title has none, its name in the house style (owner, 18
  Nov: **style A Modern block**: heavy capitals, white, no glow; a colon title splits as C, the part before the colon
  small and spaced above; else breaks after the last comma, else two balanced lines; two lines at most, shrinking if
  needed). **Logo placement (owner, 18 Nov; 0.158 part B):** the logo's empty space trimmed; every logo fitted to the
  same area inside a 900 × 240 box (wide ones capped by width, tall ones by height); **in the player and on Preparing playback, the top of the title block
  (logo and the lines under it) level with the top of the clock** (owner, 18 Dec 2026, R217; replaces "its foot on one
  line 24 px above the details line"): the details line follows the logo 24 px below it; **on the heroes** the logo's foot stays on one line 24 px above
  the details line, so the details line never moves between titles; a soft dark shade from the left behind the text
  block (`title-style/04-house-style-lengths`, `05-logo-placement`). Mock-ups draw
  the name as a stand-in.
- Title block in one fixed place, the same on Preparing playback and the HUD; the age rating alone top left for the
  first 6–8 s; logo and episode line appear with it, then fade together (REVIEW_0156, §23.11).
- Track names in plain words plus pills (`track-names/01`, `02`).
- **A server that goes away mid-film (0.161.2, R421, R422):** the film stands still with the loading ring and is tried
  again at the same place for a minute; only then does "Couldn't open this video" show. It says "The file isn't where
  the library expects it on the server" only when the server itself said so; a server that can't be reached is "The
  connection to the server was lost".
- **A missing login says so (owner, 17 Dec 2026, R212):** a network video whose connection has no saved login fails
  with "Couldn't open this video · Log in again to <connection>" and **Log in** (in place of Try again), which opens
  Files › Connections at that connection's form. A scan refused for its login says "Log in again to <connection>" on
  the tab row until the login is opened or another scan starts; OK there opens the form.
- **One loading ring for the player, in the centre of the screen** (the app's ring, as on Preparing playback and the
  Files scan) whenever playback waits (after a seek, slow network), from half a second on, so a quick one never
  blinks (R352, 23 Dec). The time box only ever shows the time over the chapter name; the seek preview picture uses
  exactly that layout inside it (owner, 12 Nov; replaces §14 A).
- **OK held (0.163.1, #371):** on the film or its bar it is "What did they say?": back 10 s with subtitles until that
  moment. A short press is as it was; holding Left or Right still seeks.
- **Finer settings (0.163.1, #367; `pages/FINER_SETTINGS.md`):** jump steps, skip by itself, the Up Next card, subtitles
  that rise above the controls, gentler in HDR. Each starts as the app was before it.
- **Seek preview (owner, 21 Nov):** a setting Off · Chapter pictures · Video frames; Off shows no picture; never a grey
  box: a picture not ready in time leaves the time box alone.

---

## 20. QR codes

- A QR code on screen is 170 px square at 1080p, as in `settings-v2/27` (owner, 14 Nov 2026: a 300 px code was tried
  and rejected because it overpowers the pop-up).
- Only one QR code on screen at a time, with its blank border around it. Never a QR code per row in a list: the
  phone may read the neighbour, and small codes can't be read from the sofa. A list opens a pop-up with the one code.

## 21. The Supernova mark and the loading ring

- **The mark (owner, 14 Nov 2026; `brand/03` row 1):** two open white rings on charcoal, the outer with its gap at
  the lower right, the inner with its gap at the upper left. Used for the app icon, the Shield banner (with the
  SUPERNOVA wordmark beside it) and the splash (wordmark under it). The glowing space-blue rings are retired.
- **The loading ring is the mark, spinning:** outer ring clockwise, inner ring anticlockwise. It is the only
  "please wait" sign in the app, for any wait of unknown length: the splash while the app starts, Preparing playback,
  the centre of the player when playback waits (seek, slow network), beside Files in the top bar while a scan runs,
  a page or folder still loading, Details or Search still fetching, signing in, Restore getting ready.
- **Known progress uses a bar, not the ring:** copies, transfers, backup and restore once under way, the skip
  button's 10 s, anything that can say "40%" (rows show progress and "Done" in the row).
- At small sizes (top bar, inside a row, about 28 px at 1080p) the strokes are drawn thicker so both rings stay
  clear; the shape and the spin directions never change.

## 22. Wording: "this device", never "Shield"

- Supernova may run on other Android TV devices (and may be public one day), so the app never says "Shield" or
  "NVIDIA Shield". Use **this device** ("On this device", "Folders on this device", "From this device", Files' tab
  "This Device"). Applies to every page and to mock-ups from 14 Nov 2026 on; older approved mock-ups that say
  "This Shield" are read as "This Device" (owner, 14 Nov 2026).

## 23. Onboarding never blocks the app

- First launch opens Home with the normal top bar; the welcome and its steps sit in Home's space where the hero and
  rows will be. Up reaches the top bar, so every page can be explored first (owner, 14 Nov 2026).
- Steps are smart: anything already done elsewhere (access granted, a source added in Files, a language set in
  Settings) shows as done with where it was set ("Set in Settings", "Added in Files") and a tick; a step with nothing
  left to do is skipped.
- The welcome stays on Home until videos are added or a backup is restored; then Home becomes Home.
- Progress through the steps is written, not drawn: "Step 2 of 3" in soft text above the heading. Dots are kept for
  the Home carousel only (owner, 14 Nov 2026).
- **Empty library pages** (`library-pages/34`): no toolbar while there is nothing to filter or sort; one centred
  message with an icon. Nothing added yet: "No movies yet" / "No TV shows yet" ("… and your movies will appear here")
  and **Add your videos** (to Home's Add your videos step while setting up, otherwise Files). First scan running and
  nothing found yet: the one spinning loading ring (animated, no circle behind it; owner, 19 Nov), "Finding your TV
  shows", "The first ones will appear here in a moment." No count: the moment the first title is found
  the message goes and the posters show, filling in as the scan goes on (the ring beside Files says it is still
  running) (owner, 14 Nov).
- **The third page before it is set up:** a **+** icon in the top bar (like Search and Settings, an icon); its page says
  "Make this page your own" with the same **Customise page** button the page keeps once set up (same panel), and one
  quiet line: "More options for your library are in Files and Settings." No full-screen walkthrough.

## 24. Behaviour decisions (how things work)
Latest decision only; the diary entry it came from is named so the reasoning can be found.
- **Supernova fixes itself (owner, 4 Dec):** when the library goes wrong (a stale or empty folder record, titles
  matched as the wrong show, links left behind), Supernova must put it right by itself or stop it happening; the owner
  won't fix such things by hand, so each new build shows whether it is really fixed. Every such fault in a brief gets
  an automatic repair (on scan, on open or at start), with a test that starts from the broken state; Library Care's
  buttons stay as the manual way, never the only way.
- **Mark this moment (owner, 4 Dec; diagnostics G11; press changed 11 Dec, P121, as built):** press the remote's ≡ Menu
  button three times within 1.5 seconds (was: hold Play/Pause), anywhere in the app, to
  drop a marker into the diagnostics: the time, page, focused item, and a snapshot like an error's (memory, threads,
  what's running, the last minutes of detail kept with it). A small notice "Moment marked · 01:03" for two seconds,
  in the standard notice style. In the player the hold doesn't pause or play (a short press still does). The report
  lists markers at the top, each with what was happening around it.
- **Streaming service order:** Your services is one ordered list (move gesture; "Your first choice goes at the top").
  Wherever a title is on more than one of your services, the top one is used: its logo shows and OK opens it.
  Replaces "Show first" (one preferred service, 0.155 notes) and "asks which when more than one has it" (0.157 §29).
  (Settings redesign, `docs/0.157/SETTINGS_INVENTORY.md`; confirmed by the owner 16 Nov.)
- **Fix match:** one Fix match page, on Files › Library Care; Fix match or Change info from anywhere goes straight to
  it for that title, Back returns. The old side panel is retired (owner, 12 Nov; 0.157 notes).
- **For This Series** (Playback Settings): the last row of both the Subtitles and Audio tabs, acting as a save row
  (owner, 16 Nov; replaces its place between Audio selection and Audio adjustment).
- **Text boxes:** every one uses the one shared keyboard (§15); mock-ups may simplify it, the app never does.
- **Version numbers (owner, 16 Nov):** a corrected release of a version is 0.xxx.1 (then .2 …); the next version is
  0.xxx+1. Android's version code is the version × 10 from 0.157.1 on (0.157.1 = 1571, 0.158 = 1580, 0.158.1 = 1581), so
  it always climbs (0.157 itself shipped as 157).

## Open questions (to settle when the page comes up)
- **Home row text:** inside the picture (current rule) or below it — with the Home redesign.
- **Written breadcrumb** under the top bar on deeper pages ("Movies › Marshals") — an option alongside the path rule.
- Settled 12–13 Nov: Details headings (icons, no underline) and Details lines (faint row lines, no column lines).


**Library pages under the top bar (owner, 19 Nov; firm, raised several times):** on Movies, TV Shows and every
own library page, scrolled content runs on **behind** the top bar and blends behind its words under the bar's soft
fade (TopNavigation's fade, approved 4 Nov, `top-bar/01`–`04`). **Never a solid band** and never content clipped
below the bar. Movies and TV Shows (0.158.4) are the reference.

**Page tabs (owner, 19 Nov):** tabs on a full page (Files, Settings) use Files' look: the same box size as the top
bar, a line under the tab row, the white focus box; never a plain row of words that reads as a second top bar.
Panels (Playback Settings) keep their own. Details' tabs: decided at the full walk-through.
**One tab behaviour everywhere (owner, 21 Nov; reference: the player's Chapters · Episodes tabs as built today):**
focused tab = the white box in the one small-box shape (66 px, 20 px corners), sized to its word, with a clear gap
above the line under the tab row: **the box never touches or overlaps that line**. When focus goes down into the
tab's content, the open tab shows a **white underline** under its word (no grey box); the underline sits above the
line, never on it. Moving along the tabs switches at once. Same on Details, Files, Settings and the player: copy
the player's sizes and gaps (measure them in its code) rather than inventing new ones.

**Information lines in sentence case (owner, 19 Nov):** captions, second lines, details and buttons' detail text
capitalise only the first letter ("2 seasons · 16 episodes", "S1 E4 · 3 of 8 left", "Resume S1 E5 · 16 min left");
Title Case is for headings and names only.

## Replaced rules (do not use)
- A ticked item glides up at once → it moves when the list next opens (§9, 19 Dec 2026, R258).
- Lists opening beside the Filters menu or a panel (R86) → on top of it, over the same spot (§11, 19 Dec 2026, R257).
- A scroll band painted in black → the rows themselves fade (§16, 19 Dec 2026, R268).
- The keyboard's Phone key (14 Nov) → no key; the phone app types into the box as in other apps (§15, 25 Nov).
- Up to five choices as inline chips → two choices as chips, more than two stepped with Left / Right (§8, 21 Nov).
- Keyboard beside a panel, never covering it → over the panel, straight under the row (§15, 21 Nov).
- Panels with no outline (5 Nov) / a faint edge over a page (13 Nov) → white outline at 70% plus a dark shadow,
  §11 (19 Nov).
- Progress bars on cards, posters and captions; caption box under Home row cards → the corner badge and row
  design A, §14c (19 Nov).
- Panels at 95% (13 Nov) → 99% over the speckle (§11, 19 Nov).
- Back from the middle of a long page first jumps to the top, then to the top bar → straight to the top bar; a page
  left for another page reopens at its top (§16, 18 Nov).
- Plain charcoal `#16181C` behind every page → the speckled background, §1 (18 Nov; from 0.158 part B).
- Navy glass at 97% with a light outline for panels → 90% `#16181C`, no outline (5 Nov).
- White outline as row focus; blue glow focus → filled white box (5 Nov).
- Open tab as a grey chip; plain-underline tabs → the focus-and-path rule (12 Nov).
- Artwork line 1.5 px at 60% → solid white 1 px; focus ring 6 px → 4 px (§14, 19 Nov).
- Card edge 1.5 px at 28%; "focus = grows only" → 60% edge with inner shade; focus = grow + thick ring (7 and 12 Nov).
- Space Black behind full pages → plain charcoal (7 Nov).
- Blue values; blue open tab; dark-blue chosen value on focused rows → chips, plain white values (5 Nov).
- Monochrome provider logos in tiles → full-colour logos, no background (12 Nov).
- Section separator lines → gaps (12 Nov).
- "Clear" (beside Recent searches), "In library" pill, two-line "On your services" headings (12 Nov).
- The Fix match side panel → one Fix match page on Files › Library Care (12 Nov).
- "Show first" (one preferred service) and "asks which service" → the order of Your services (16 Nov).
- Top bar with the SUPERNOVA wordmark, icons for Search and Settings, and underlines for the open page → the 0.158
  top bar (§2; owner 18 Nov, built 0.158).

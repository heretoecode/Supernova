# The build after 0.158.25 (started 11 Dec 2026)

Approved items waiting for the next brief. First in the brief, as always: the bugs the owner finds in the 0.158.25
walkthrough (CLAUDE.md), then these. Add a few NOVA changes per CLAUDE.md "NOVA in small helpings".

- **Bugs first: R82 app-wide (no square corners on any panel, top or underneath; one shared panel piece), R73 (long-press menu: the More menu's gap, measured from the grown card's ring), R70 (hero edge always on, focus only on More), R67, R68 (`REVIEW_0158_25.md`):** stopping inside the end credits counts as watched (no resume,
  Continue Watching moves on); nothing writes a resume point after playback has completed.
- **Bugs first: R54, R55, R56** (`REVIEW_0158_24.md` › Walkthrough of 0.158.25; fix approved by the owner, 11 Dec):
  Details and Preparing playback drawn from what the pressed card or hero already holds in memory (backdrop, logo,
  facts handed over, never fetched again), whole on the first frame; Preparing playback shown at once on OK (no empty
  screen); nothing swapped or removed once drawn; one genre order everywhere (TMDB's); Details' buttons known before
  the first frame. Tests: first drawn frame equals the last (apart from the ring); first frame of Details from the
  hero has the backdrop, every button and the final genre line.
- **Player refinement (owner approved 11 Dec, `REVIEW_0158_25.md`):** R57–R59 + P122 (player pop-ups: §11 outline,
  clipped rounded corners, sized to content; Download results a little wider than Best match); P123 (cut-short text
  scrolls on the focused row, every choice list); R60 (no sparkle tile on Subtitle track "Off"); R61 + R69 (seek preview
  actually shows pictures: chapter cards' pictures for Chapter pictures, fast keyframe grabs for Video frames);
  R62 + P124 (chapter card pictures: TMDB still for the 0:00 card, skip black/flat/logo frames, one picture per card).
- **Also approved 11 Dec (`REVIEW_0158_25.md`):** P125 (pop-ups grow smoothly to a new size), P126 (age rating
  fallback: other countries on TMDB, then OMDb with the owner's key, converted to the chosen country's scale),
  P127 (Details first in every Home row's long-press menu); P128 (the hero slides like a row, about 600 ms,
  mock-up `hero-slide/01`); R72 (Home rows get R24's artwork loading: card-sized copies, load ahead both ways). **Bug R66:** automatic settings writes while playing
  (pause state, last played, watched ranges) held until playback ends (R47 not fixed in 0.158.25).
- **Customise Home (approved 11 Dec, `REVIEW_0158_25.md`):** R74 button centred, R75 panels sized to content, R76/R77
  icon colours on focus, R78 Move without a jump, R79 focus flicker, R80 keyboard outline, R83 distinct icons, R84 panels
  below the top bar; R81 icon picker per mock-up `customise-home-0158-25/tv/01` (approved).
- **Library pages (approved 11 Dec, `REVIEW_0158_25.md`, mock-ups `library-filters-0158-25/tv/01`–`03`):** R85 row
  icons keep their colour; R86 filter lists beside the Filters menu; R87 Match chips Any · All with a ticked-list icon;
  R88 Your Own Range first, counts and only decades with titles; R89 service logos stay in colour; R90 keyboard over
  the Customise panel; R91 genre icons on own pages, Drama its own icon; R92 languages A to Z with flags; R93 Sort by
  ‹ ›, no shared icons; R94 studio and network logos in white. R91 also: TV's joint genres counted under the film ones (Action &
  Adventure → Action and Adventure; Sci-Fi & Fantasy → Science Fiction and Fantasy; War & Politics → War).
  **Bugs:** R95 Watched / In progress counts for shows; R96 held-key scrolling (two rows built ahead, one steady
  speed while held, no swallowed presses); R97 metadata refreshed only when old or new, paused while scrolling or
  playing; R98 no Home "featured" step when opening a library page.
  **Approved 11 Dec:** R99 delete warning built to its sheet (fits the screen), R100 the poster goes at once and files
  delete in the background, R101 no overlap when the grid closes up and every gap recalculated after a removal.
  **Approved 11 Dec, from the 23:27 report:** R102 faster cold start (no featured step; time the query again); R103 less memory
  in the background, and P121 names each ended process.
- **Fix match (approved 12 Dec, `REVIEW_0158_25.md` › Page 4b):** R104 keyboard
  wholly on screen; R105 Match Preview sized to content with distinct icons; R106 no clipped text; R107 a TMDB/IMDb id
  in the name is Best match, then the year; R108 from a library page or Details a show matches the whole show; R109
  §9 arrows, no scroll bar; R110 Fix match recorded in the report; R111 one library read at a time; R112 cancelled
  requests are not faults. **Page restructure approved 12 Dec:** build to `fix-match-0158-25/tv/01`–`03` and
  FILES.md › Fix match page.
- **Details (approved 12 Dec, `REVIEW_0158_25.md` › Details review):** R113 card keeps its
  ring under its long-press menu (everywhere); R114 episode menu adds Subtitles; R115–R116 no NOVA subtitle screens
  (the player's Download subtitles list); R117 no names under artwork; R118 Artwork panel fixed For row, fades and
  arrows (`details-0158-25/tv/02`); R119 Reception always five rows, level, missing scores "Unavailable" (`tv/01`); R120 streaming opens the title;
  R121 whole service logos; R122 hero buttons blurred behind the bar; R123 QR and description as the sheet; R124
  technical details read at scan; R125–R126 memory and freezes. P121 adds which streaming link was sent.
- **Settings (approved 12 Dec, `REVIEW_0158_25.md` › Page 6, mock-ups `settings-0158-25/tv/01`–`03`):** R127 tab
  row about 48 px under the top bar (Settings and Files); R128 switch on a focused row (on = black track, white
  knob; off = light grey track, white knob); R129 + R131 a flag for every language and country, with a test that fails
  on any missing one; R130 Default appearance as standard rows, headings in sentence case; R132 Your services: colour
  logos, no Done; R133 Trakt sign-in pop-up with a working New code (`tv/01`); R134 keyboard corners, Space and delete
  keys; R135 JustWatch a plain credit line; R136 interface language names capitalised, "Same as the TV"; R137 Backups
  folder › the one folder picker; R138 About: no icon box, a dot per note, Earlier versions grouped by page (`tv/02`);
  R139 licence text full width, no button, Back or Left returns; R140 plain reasons instead of "Unavailable for the
  current device…", Font "Default"; R141 every icon its own; R142 wording ("Choose ›", "Search languages").
  **Tab-row line (owner, 12 Dec):** Files and Settings use the library's lifted-pen line (`LiftedPenLine`, fading
  at both ends), as Details does (RULES §4). **Files and Settings share one tab row**, identical to the pixel
  (height, sizes, gaps; RULES §4), with a test.
  **Bugs:** R143 About's QR codes drawn off the main thread, cached, only the focused row's (timing test under
  100 ms per focus move); R144 the licence text split into pages (with R139).
- **Search (approved 12 Dec, `REVIEW_0158_25.md` › Page 7, mock-ups `search-0158-25/tv/1`–`4`):** R145 landing: right
  side to the clock's edge, four genres across, seven people the same width; R146 first heading on the right, the
  Searching line (with the Supernova mark) and In your library on the field text's centre line; R147 keyboard bottom
  row `#+=` · microphone · Space · Delete · Clear, everywhere (one keyboard); R153 results split: In your library
  three rows on top, Stream more three rows below, each scrolling on its own with a fade band and arrow (R148), Right
  from a library row or Down from its last goes to streaming, Up returns to the row left.
  **Bugs:** R150 search index built once in the background and kept (no rebuild per key; results within 300 ms);
  R151 matching only on title, original title, person, genre or year, with the reason shown, typos only in words of
  five letters or more, a single letter only at a word's start; R152 the streaming lookup actually asked, and
  recorded in the report.
- **Streaming hand-off (approved 12 Dec, R154 with R120):** a per-service link table (Netflix: `?source=30` in the
  address itself), a "Test streaming links" action in Settings › Diagnostics, each hand-off recorded with service,
  route and the address's form, and "Open <service>" where no title link works. Details and Search alike.
- **Files (approved 12 Dec, `REVIEW_0158_25.md` › Page 8, mock-ups `files-0158-25/tv/1`–`3`):** R155 folder rows:
  status pill in a fixed column after the name, **Open · Add to library · Exclude** inline on the focused row, white
  focus; R156 the same pill and buttons on This Device's drives (Exclude at once with Undo); R157 Supernova backups
  recognised in Files with **Restore · Details** into In This Backup; **count and size on every folder by default**
  (owner); R160 All scans rows focusable, each scan once, pill in its column; R161 Encryption and Remember password
  as switches; R162 "Found on your network" in sentence case (speakers stay).
  **Bugs:** R158/R164 one figure per folder (the library's), counted once in the background and kept, never on the
  key press or drawing thread, never blanked; R159/R166 grid and list not rebuilt from blank on a switch or return,
  mosaics decoded at card size with a small cache; R165 rebuild only when a drive comes or goes, one library read at
  a time; R167 each scan recorded once, Local library counts what it checked; R168 no dead Down keys on Library Care
  and Your Library; R169 (later) backup data gathering 9 s, worth a look when backups next change.
- **NOVA, everything relevant except the engine (owner, 12 Dec; `NOVA_SINCE_669.md` › "Checked again 12 Dec"):**
  **app fixes:** `.sami` subtitles; the film's year (with R107); credit markers kept when a provider gives only an
  intro; `%` in file names; IPv6 servers and long host names; directory listings logged; the passthrough event;
  jUPnP 3.0.6; surviving the TV changing refresh rate (a9a5e043); USB videos kept after the TV wakes (N3, needs the
  owner's drives). **Trakt:** stops at the credits; sign-outs; 64-bit list ids and paged lists; 100 % viewings as
  history; 422s not retried; shutdown off the screen's thread; resume progress sent reliably; scan metadata synced;
  all within RULES §18b (signing in never starts tracking). **Watch-history store** (NOVA's watch sessions and
  revisions, incl. 43e3d29: older viewings never overwrite a newer watched status): groundwork for users and tags.
  Starts fresh: no carrying across of existing history, and no converting of older backups' watched and resume
  notes (owner, 12 Dec: the current install is a test base; the restore after the fresh install is only a test).
  **Backups must save the new store.** A backup made before it still restores everything else, skipping its old
  watch notes and saying so plainly; it never fails or crashes over them.
  The engine changes (lip sync, AC3, UTF-16 subtitles, overlay, the two crash fixes, the library bundle) are the
  build after this one, on their own.
- **Proposed shape (owner to approve with the brief):** steps, one signed APK each (CLAUDE.md "Steps"): 1 bugs and
  P121 · 2 Player · 3 Home, Customise Home, library pages · 4 Details, Fix match, streaming hand-off · 5 Settings and
  Search · 6 Files · 7 NOVA app fixes · 8 NOVA Trakt · 9 watch-history store.
- **After the review (12 Dec, `REVIEW_0158_25.md`):** **bug R170** the top bar's blur gone at the top of every page
  after scrolling back (Home seen); R171 diagnostic report saves: one rolling history with a size cap (saves now
  15–21 s, 221 files), and a "report_saved" event with time, size and file count (with P121).
- **P121 Diagnostics upgrade** (`REVIEW_0158_24.md` › P121): mark-this-moment marker, smoothness per page, artwork
  timing, search timings, events written once and the UTC offset in the header; plus each video's frame rate, the
  refresh-rate setting and every switch attempt (asked, granted, refused); why a title shows no age badge (R71);
  each stop's "counted as watched: yes/no, and why" (R67); seek-preview pictures shown vs missed (R61); each Fix match search (what, how many results, how long), the match
  chosen, saved, and what was refreshed (R110).
- **Carried from 0.158.25 (not built, `JUDGEMENT_CALLS_0158_G.md`):** official white logos for OpenSubtitles,
  JustWatch, OMDb, TheIntroDB, IntroDB, ChaptersDB and Put.io (monograms shipped; the owner asked for the real marks);
  R49's Settings list off the main thread; NOVA a9a5e043 (survive the TV changing refresh rate) and 43e3d29 (older
  viewings never overwrite a newer watched status).
- **For the engine build (native):** NOVA lip sync (17), UTF-16 subtitles and overlay transparency (19), item 16's
  video-output crash and MediaCodec release fixes, alongside the library bundle (FFmpeg 9.1 etc.).

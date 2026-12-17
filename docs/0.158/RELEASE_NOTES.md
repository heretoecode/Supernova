# Supernova 0.158: release notes, one section per APK

Every signed APK has its own notes here, newest first, even when it is only a fix or a tweak (owner, 19 Nov 2026).
The app shows the same notes in About › What's New. Run links and test counts are in `REPORT_0158_A.md` and
`REPORT_0158_B.md`.

## 0.158.26 (code 1606) — 17 Dec 2026: a pure black background, the walkthrough's fixes and the first NOVA clean-out
`BRIEF_0158_H.md` in six steps and one build: the 0.158.25 walkthrough's bugs (R54–R195), the pure black
background (R176), Search, Settings and Files as reviewed, NOVA's app fixes since 6.6.9 (items 35–41b) and the easy
part of the NOVA clean-out (items 42–45). Proof in `DONE_CHECKLIST.md`; judgement calls 1–104 in
`JUDGEMENT_CALLS_0158_H.md`. Not built: the USB-after-wake fix (36), NOVA's passthrough event (its number clashes
with the engine's; 0.159.2), the old screens still opened from live code (42, for 0.159.1).

**Everywhere**
- Pages sit on pure black; the artwork's shade covers the artwork only, in one smooth fade
- One keyboard, wholly on screen, with its outline under the box
- One tab row and one switch for Files and Settings; tab rows sit on the page margin, 12 px above one line
- A flag beside every language and country
- Pop-ups grow smoothly to a new size; headings in one style; icons only where they tell items apart

**Home**
- One hero, 1816 × 820; its edge and shade always on; its buttons rest as an outline and fade under the top bar
- The hero slides like a row; Details comes first in every long-press menu
- Customise: the button centred, panels sized to their content, icons that follow focus, Move without a jump

**Library pages**
- Shows can be filtered by Watched and In progress; Match is Any · All; one genre each
- Your Own Range comes first with counts, and only years that have titles
- Deleting: the warning fits the screen, the poster goes at once and the gaps close evenly
- Held keys scroll at an even pace; opening a page no longer does Home's work

**Details**
- Whole on the first frame; Subtitles in an episode's menu; Online opens the new download screen
- Five reception rows, "Unavailable" when one is missing; technical facts read from the file
- A streaming title opens the title in its app, not just the app; links per service, with a test

**Search**
- The landing shows genres and people as cards; real headings; library two-thirds, streaming one-third
- Matches on title, original title, person, genre or year only; the index is built once and kept

**Fix match**
- No Match Preview pop-up: the row shows the match; the number and year in a name rank first; shows match whole

**Player**
- Audio and subtitle lists sized to their rows; cut-short text scrolls on the focused row
- Chapter pictures: the TMDB still first, never a black, flat or logo frame
- Watched means watched: the credits, or the last 5 % (at most 3 minutes); nothing is written while playing
- Playback survives the TV changing its refresh rate by itself; the sound stays when the next episode starts

**Settings**
- About: versions grouped, a dot per note, licence text in pages and full width, QR codes drawn once
- Trakt sign-in in a pop-up with a working New code; JustWatch credited under Where to watch

**Files**
- Folder rows: Open · Add to library · Exclude, with count and size counted once in the background
- Supernova backups are recognised with Restore · Details; "Found on your network"
- IPv6 servers and long host names in Add connection

**NOVA's fixes**
- File names with %, SAMI subtitles, Trakt tokens and resume points, watch history that never goes backwards

**Under the bonnet**
- NOVA's old home screens and 46 unused NOVA files removed
- Diagnostics: mark this moment, smoothness per page, every event once, one history a day

## 0.158.25 (code 1605) — 11 Dec 2026: walkthrough fixes, a new About page and five of NOVA's fixes
`BRIEF_0158_G.md` in one build: the bugs from the 0.158.24 walkthrough, the 11 Dec diagnostics fixes, the approved
changes (R40, P117–P120) and NOVA 6.6.10's Java fixes (items 16, 18, 20; their native parts and items 17 and 19 wait
for an engine build). Judgement calls in `JUDGEMENT_CALLS_0158_G.md`.

**Home**
- **R40** the big picture changes for the first time one interval (8 s by default) after your last key press, then
  every interval; the pill fills over the wait.

**Library pages**
- **R42** Movies and TV Shows have no Customise page; only your own pages do.
- **R41** holding Down or Up scrolls the grid evenly row to row, easing out on the last row; one press still glides.
- **R46** the library is read one request at a time, and a page that waited reuses the read that just finished.

**Files**
- **P118** Top Folders: Open · Exclude · Remove. Remove takes the folder out at once, with a notice (Undo ·
  Understood); with one folder left, Open browses it straight away.
- **R50** a connection's old second record leaves the scanner's list; a source that refuses its sign-in three times
  in a row is paused and marked Needs a look on Connections, and Test brings it back.
- **R49** looking for devices runs on its own thread, so the page no longer waits for it.

**Player**
- **P117** pause / play and Settings are 60 px round glass buttons (solid white with a black icon on focus);
  Settings is the cog alone.
- **R47** playback settings are written when a video pauses or stops, never while it plays.
- **NOVA (16)** when a copy can't be opened, another copy of the same episode is tried, with a notice; the next
  episode plays from the same folder as the last when there are several copies; a late video-info call after the
  player closes is ignored, and the player's error reaches its message.
- **NOVA (18)** the TV's refresh rate is chosen to match the film whatever order the TV lists its modes in, and never
  below the film's rate.

**Preparing playback**
- **R45 + R51** the title, picture and age badge appear together, at once or within a third of a second; an episode
  shows its show's logo; it cross-fades into the first picture, and the player draws the same facts line.

**Settings**
- **P120** About is two columns: This version (What's New, Earlier versions) and Credits (Services, Open-source
  licences) on the left, the chosen item on the right. Notes are grouped by page and every version is dated; services
  and licences open in place with white logos and 128 px QR codes; licence text reads in the right column.
- **P119** What's New starts at 0.133.

**General**
- **R48 + R52** the diagnostics report names the right page even with diagnostics off, counts each exit once, counts
  only Settings changes as "changed back", and leaves out the hero's two-line synopsis, which is meant to look that way.
- **R53** subtitle files next to a video are counted as found, not found or not looked for.
- **NOVA (20)** library matching: TMDB answers are kept for one refresh; a whole show is cached only once every season
  succeeds; a whole-show rescrape refreshes the plot and artwork and keeps your chosen poster; an episode save keeps the
  show's original language; no empty extra scraper pass.

**Not in this build:** NOVA's lip-sync and subtitle fixes (items 17, 19) and item 16's two engine fixes (native: an
engine build of their own); the TV changing refresh rate by itself (NOVA a9a5e043); older viewings never overwriting a
newer watched status (NOVA 43e3d29, needs NOVA's newer viewing history); R49's Settings list.

## 0.158.24 (code 1604) — 10 Dec 2026: connections, NOVA, today's fixes and diagnostics that find the faults
Steps 3 and 4 of `BRIEF_0158_F.md` in one build (owner, 10 Dec: there is no separate 0.158.23 APK): NOVA's fixes,
the SFTP diagnostics, Play Which Copy and the connection's Top Folders, the Stream buffer; the review fixes R27–R39,
P115 and P116; and the diagnostics that find the faults (step 4 items 1–14). Judgement calls in
`JUDGEMENT_CALLS_0158_F.md` › Step 3 and › Step 4.

**Fixes from the 10 Dec reports**
- **R39 Home's memory:** Home left alone grew by about 11 MB with every hero change until Android closed it. The
  cross-fade now draws each change into one kept pair of pictures (it made two new full-screen ones each time), a
  card leaving the hero's window lets go of its pictures, and hero artwork is decoded at the hero's own size.
- **R38 Start-up times** are logged on every cold start, however the app was opened.
- **R35** the local scan's metadata pass keeps to your added folders and video types (it re-checked 97,068 rows).
- **R36** copies on connections you no longer have leave the library at self-repair; a delete never tries them.
- **R37** Left at the start of a Connections row stays on that row.

**Look (review of 10 Dec)**
- **R27** Files, Settings and Details share one tab row: the same words, focus box and line under the row. Files'
  row no longer sits 12 px low (it had kept the 6 dp cushion every row of Home's page gets).
- **R28–R32** Settings: white 32 px section headings, General and Resume with their own icons, steps in full words
  ("5 seconds"), second lines as in the mock-ups without full stops, row names regular, a dimmer off switch.
- **R33** Scan library's ⟳ sits at the right; its steps name the source, then the folder.
- **R34** Files' clock is white like every other page's.
- **P115** USB drives read "label · model", sorted by name (and open from Home under their new names);
  Internal storage says "This device" with its own icon.
- **P116** focus_lost counts only real slips (no key asked for it, or into the top bar by any key but Up).

**Diagnostics that find the faults (step 4)**
- The summary covers **this report only** (this version, since the last report), with the hours covered and how far
  back history reaches; **crashes first**, in plain words, with the last ten things you did.
- **Findings**: native memory climb, the Home hero line (never "None"; how full the pill got), spot-checks (library
  reads per visit, settings written while playing), jobs timed step by step and repeats flagged, playback quality
  (time to start per source, rebuffering, late frames, subtitles not found), measured looks (text cut short or
  clipped, blank pictures) each with a **screen outline**, and marked moments with an outline.
- **Frustration signals:** a key pressed with nowhere to go, Back pressed quickly, a page left within a second, a
  setting changed back within a minute.
- **Less noise:** the scanner's idle state and card binds become one line a minute.
- **A week or two kept** (about 100 MB, older parts kept as dated history).
- Each build keeps its **R8 mapping file** (artifact `supernova-r8-mapping`, 90 days), so crash traces can be read.
- `tools/diagnostics/read_report.py`: Claude's reading routine, findings first.

**Connections**
- **P94 Top Folders** (`versions-and-folders/tv/04`, `05`): Open on a connection with several folders shows its top
  folders, each with its count and Included / Excluded; Open · Exclude on the focused row; Add a folder; Exclude keeps
  the folder listed, marked Excluded, with a notice and Undo.
- **P54c:** a failed open on a connection now waits for its file check, so the diagnostics say whether the file was
  there. The 9 Dec failures point at stale rows under the seedbox's second "media" folder record.

**Playing**
- **J2 Play Which Copy** (`tv/01`): two-line rows (the copy's facts; where it lives), the last played first and
  marked, then Always play the one I choose. With that on, Play plays the chosen copy; if its file can't be found, the
  other plays and a notice says so (`tv/02`).
- **Watched at the credits** (from NOVA, done in our player): stopping inside the end credits counts as watched.
- **Stream buffer** (`settings-v3/tv/20`): Standard (24 MB) · Large (48 MB) · Extra large (96 MB), on Playback ›
  Streaming for everyone; an old typed size moves to the nearest step.

**From NOVA**
- **jsch 2.28.9** for SFTP (licences and credits updated).
- **Keep titles when a source doesn't answer:** a scan whose folder is neither a folder nor a file now counts as
  failed and keeps your titles.
- The same-title episode guard was already in; TMDB rescrape reliability waits for the NOVA catch-up build.

**Not built:** N3 (USB after wake), changed-folders-only scans, Top Folders `tv/06`, Missing files `tv/03`'s pill and
buttons; from step 4: a one-press Mark this moment key, items out of line by 4 px, the same fact shown two ways,
dropped frames and audio drift (the engine doesn't report them), three of the seven frustration signals; reasons in
the walkthrough and the judgement calls.

## 0.158.22 (code 1602) — 10 Dec 2026: speed, and the rest of the 0.158.20 bugs
Step 2 of `BRIEF_0158_F.md`: first the Settings panels carried over from step 1 and the R19 loader audit, then speed
(search, the library read, posters), then Home, Details, Search, the player and Files. Every judgement call is in
`JUDGEMENT_CALLS_0158_F.md` › Step 2, built as recommended on the owner's word (9 Dec).

**Carried over from step 1**
- Settings panels to their mock-ups, each rendered beside its mock-up: OpenSubtitles sign-in and account (`05b`,
  `05c`), In This Backup and restore progress (`14b`, `15`), the Services and licence lists and their pop-ups (`18`,
  `18b`, `19`, `19b`), Add a name (`scanning-rules/tv/03`).
- **R19 follow-up:** no NOVA loader is built off the screen's thread any more; those places read the database
  directly, and a failure there never closes the app. A test fails if one comes back.

**Speed**
- **R11 Search:** a prepared index (one cleaned text per title, kept until the library changes); library results at
  once, online results after on their own threads, within 8 s; timings in the diagnostics.
- **R18:** one library read at a time across the app, reused while nothing changes (at most 3 minutes).
- **R24 Posters:** card-sized copies, the next two rows loaded ahead, a 64 MB cache; a fade only when late.
- **P113:** a deeper charcoal fade behind the top bar on the Shield (no live blur on Android 11).

**Home, Details, Search**
- **P97:** the hero pill keeps filling when Home redraws the hero. **R23:** Home always opens at its top.
- **P102:** Details opened from the hero shows the hero's picture in its first frame. **P103:** one age rating, the
  same on Home and Details. The top bar marks where you came from (RULES §2).
- **P107:** Search's right column starts level with the search box.

**The player**
- **P105:** the seek box has the picture (Video frames or Chapter pictures) above the time, never clipped; times
  without leading zeros. **P106:** the age badge first, on one line. **P110:** the approved title block, the same on
  Preparing playback and the player.
- **P101:** the focused menu row is black on white. **P100/P104:** Download subtitles is one panel from the first
  moment; NOVA's downloader no longer shows its own screens. **P111:** one clock, the top bar's, everywhere.

**Files and the rest**
- **P108:** Videos only / All files keeps one width, with its own icon in each state.
- **P109:** headings come back into view, on Files and Settings (one shared piece).
- **P98:** each backup in Restore has the backup icon; the list is sized to what it holds. **R14:** a folder record
  with files but no videos is tidied.
- **P114:** devices found on your network show plain names, the kind, model and address underneath, an icon each.
- **Item 17:** self-repair waits while Files is on screen (giving up after 15 minutes); one backup writes one line;
  presses with nowhere to go inside Files stay put instead of slipping focus.

## 0.158.21 (code 1601) — 9 Dec 2026: crashes fixed, Settings as designed, and scanning rules
Step 1 of `BRIEF_0158_F.md`: the crashes and walkthrough bugs from 0.158.20 first, then Settings to its approved
mock-ups (`settings-v3/tv/`), then the scanning rules approved on 4 Dec (`scanning-rules/tv/01`–`04`). The faults the
9 Dec diagnostics report showed are in `DIAGNOSTICS_0158_20.md`.

**Crashes and bugs**
- **Fix (R17):** Search closed the app when a title had no name. A missing name now sorts as "" and the title is
  listed by its file name; anything else that goes wrong in a search says so instead of closing the app.
- **Fix (R19):** Delete all episode files closed the app. The check now asks the database directly, off the screen's
  thread; a delete that fails says "Couldn't delete … Nothing was removed."
- **Fix (R20):** the app froze after a local scan. The scan used to read every file on every storage (97,068 rows)
  and hold about 1.2 GB; it now reads only your added folders, only videos and their companion files, and frees its
  memory afterwards. Memory over 800 MB becomes an incident in the diagnostics.
- **Fix (new, 7 Dec report):** the scanner itself stopped when two files claimed the same place in the library. The
  clash is now skipped and counted; the scan carries on.
- **Speed (R21, R22):** the diagnostics' privacy filter no longer rebuilds its patterns for every line; library pages
  share one date formatter.
- **Fix (R26):** Left and Right on the Home hero's More dropped focus into the top bar. Focus now stays on More; a
  `focus_lost` diagnostics line names anything that takes focus away.
- **Fix (R25):** the Undo notice cut "Mark as unwatched" in half. Both buttons are measured first and never shrink; a
  long title is shortened with "…" and "removed from Continue Watching" stays whole; the notice is at most 90 % of the
  screen wide.

**Settings (P79–P83)**
- Three or more choices are one value stepped with ‹ › (soft at rest, full on the focused row); two choices are chips.
- Every row has its own icon; the focused row is filled white with black words; no line under a section's last row.
- What to back up › Choose opens only on OK (P82). The System language uses the new neutral mark, never the globe
  (P81). Scroll arrows in lists are small chevrons (P80). The licence pop-up's Read the licence has a page icon and its
  buttons take the panel's colour (P83).
- Settings opens in Supernova's own page; NOVA's old Settings screen never opens.

**Scanning rules (approved 4 Dec)**
- **Settings › Library › Finding Videos:** Look for new videos (moved here), Watch this device, Skip small files (Off ·
  Under 50 / 100 / 300 MB), Skip folders named (a list on the right: Add a name, Common Names all unticked to start,
  Your Names; capital letters don't matter).
- **Each connection's Edit page:** Look for videos for that connection alone: As in Settings · Every 3 hours · Every
  12 hours · Daily · Only when I ask.
- The scanner obeys them: small videos and ticked folders are left out on this device and on connections; Watch this
  device off means a copied video waits for the next look; each connection keeps its own clock. Scan library and Scan
  one source always look.

## 0.158.20 (code 1600) — 4 Dec 2026: a quicker Files page, counts that agree, and the player finished
The refinement build from `BRIEF_0158_E.md`: the bugs found in 0.158.19 first, then the small fixes from the 0.158.18
walkthrough, then the player and Playback Settings to the approved mock-ups (`refine-0158-19/tv/01`–`04`). Settings is
not in this build.

**Bugs from 0.158.19**
- **Fix (R13):** Files lagged on every tab: "Looks mismatched" checked the whole library on the main thread each time.
  It now runs in the background, and its answer is stored per title, so it is worked out once.
- **Fix (P95):** Missing files said 4 and opened to "Nothing is missing". The badge, the pill, the top-bar dot and the
  list now read one count.
- **Fix (R14):** self-repair reported 182 missing and tidied nothing. Titles are now found by their release name even
  when the stored size is out of date; a folder record inside another of the same connection is merged into it; an
  empty or gone record holding no titles is tidied; a title counts as missing only after every folder was looked in.
  Connections shows one folder per place.
- **Fix (R15):** one press of Back up now made three backups. One press, one backup.
- **Scanning (P96):** a source scanned in the last six hours rests; nothing scans while a video plays; only one part of
  the app starts a scan; local changes wait for 30 seconds of quiet; Supernova's own files and non-video files start
  none.
- **Home (P97):** the hero pill moves with every change, is a dim track when empty and fills again after an automatic
  change.
- **Menus and lists (P94, P86, P98):** no square corners outside the rounded outline; focus is the white fill. Restore
  sits level with its row, two lines per backup with its size in KB or MB. Folders of the same name show their path.
- **Fix (R16):** while playing, settings were written every second. They are now written together every 30 seconds,
  and at once on pause, stop and leaving.
- **Diagnostics:** reports are saved in Download › Supernova › Diagnostics, and Settings names the folder.

**Small fixes from the 0.158.18 walkthrough**
- **P55:** after more than half an hour away, Supernova opens on Home.
- **P71–P72:** your own page says "Loading…" until its library is read; arriving from it, focus sits on the page asked
  for.
- **P73–P74:** Details' tab names are never cut; More Like This starts level with Episodes and Extras.
- **P78, P91:** Search says "Searching for …" in one line at the top of the results, with how many titles it is
  looking through; every line of What you can search fits.

**The player and Playback Settings**
- **P92:** nothing is drawn over Preparing playback; only Back and the volume act until the picture starts.
- **P64:** the controls sit near the foot in small boxes; Down opens the Episodes or Chapters strip with its line.
- **P65:** with Seek preview off, the seek box shows the time alone; never "Episode" or "Film".
- **P93, P66:** the title block reads over bright pictures: a soft shade in the corner, soft text shadows, the logo at
  the foot of its box and an episode's name shown once.
- **P84:** the age badge is whole, and the year is right when the date was stored in milliseconds.
- **P85 (not fixed):** holding Home for a screenshot can still stop playback; the cause isn't found yet. The stop and
  finish events now say who closed the player, so the next diagnostics report shows it.
- **P67, P68, P87:** Playback Settings is about 760 px wide with the white outline and shadow; the flag and language
  share one line; labels are in sentence case.
- **P69:** Download subtitles opens over the panel: Language ‹ English › at the top, each result as "Title · S1 E27"
  with Best match, Matches your file and SDH where they apply, and the release name only on the row you're on. OK
  downloads.

## 0.158.19 (code 1599) — 4 Dec 2026: seedbox titles found again, and a message when a video won't open
A small fix build from the 4 Dec review (`BRIEF_0158_D.md`); nothing from the full refinement build.
- **Fix (P56, P61):** one seedbox connection held two folder records, one with the titles and one empty, and older
  titles were stored under the empty one, so they opened to a black screen. At each start, after each scan and at
  once when a network video fails to open, Supernova looks for those titles in the connection's other folders (the
  same place inside the folder first, else the same name and size) and relinks them, keeping their history and
  match. Only a title found nowhere goes to Missing files. The empty folder is then tidied away, and Library Care says
  so once ("Seedbox: an empty folder was tidied up · 23 titles found again").
- **Fix (P57):** a video that can't be opened now says so at once: "Couldn't open this video" with the reason in
  plain words, Try again and Back. Every error but one used to leave a silent black screen. When a network file isn't
  where the library expects it, the message says it is looking in the connection's other folders, and opens the
  video if it finds it.
- **Diagnostics (G4):** each open records its steps (stored address, folder record, file there, connection opened,
  first bytes), so a failed open names the step it stopped at.
- **Fix (P6):** episodes were matched to shows they don't resemble (Only Fools and Horses as Surfside 6 and Step by
  Step). When an episode was looked up again, the episode's own id was used as the show's; it now uses the show's id or
  the name in the file, and a search result that shares no word with the name is never taken. Every title in Not
  matched, or whose match looks wrong, is looked up again by itself and put right when the new match agrees with the
  name in the file or folder. Watch history stays.
- **Library Care › Accept all best guesses (P59):** one press matches every remaining title to its best guess, with
  Undo, which puts each back exactly as it was.
- **Fix (P62):** Back up now failed with "Configuration changed during backup" while the streaming check ran. Caches
  and status values are no longer part of the check, and a backup that meets a real change tries again by itself, up
  to three times.
- **Where to Watch, calmer (R4):** answers are kept in their own small store for three days (were six hours in
  settings), written in batches, and background checks wait while the remote is in use.
- **Diagnostics:** metadata requests are summed up once a minute (count, service, slowest, failures) instead of seven
  events each, so the earlier minutes stay in the log (G2); the health summary opens with how the last run ended, in
  plain words with the memory held (G1); each Files tab switch is timed against 400 ms with what was running (G6).

## 0.158.18 (code 1598) — 3 Dec 2026: Also translate other languages (Experimental)
- **Subtitles › When To Show › Also translate other languages (Experimental, on by default):** when a film has a
  subtitle file beside it for the parts in another language (its name holds "forced" or "foreign"), those lines show
  at the foot of the picture alongside the subtitles you chose, or on their own when subtitles are off. Only files
  beside the video for now: a forced track inside the video itself, and downloading foreign-parts subtitles, are not
  covered yet. This release holds only this change, so it can be judged on its own.

## 0.158.17 (code 1597) — 3 Dec 2026: the app no longer closes by itself; Settings and finishing touches
- **Fix (P54a):** the app could close by itself, even in the background after playback, when the automatic look-up of
  a series found a match with no original title. The look-up now copes, and any failure in it is noted and skipped
  instead of closing the app. This is also why "Something went wrong · Back to Home" showed on the next start.
- **Fix (P54b):** pressing a key on the black screen after a video failed to open could close the app; it no longer
  does.
- **Fix (P54d):** Back up settings failed with "Unsupported saved setting value: ui_lang" when the interface language
  follows the system; it now backs that up, and a setting it can't read is left out with a note instead of stopping
  the whole backup.
- **Fix:** start-up could, rarely, freeze for good when two start-up jobs set up encryption at the same moment
  (found by the test build); they now take turns.
- **Not fixed yet (P54c):** some SFTP videos still fail to open at once (a fault since 26 Nov, not new in 0.158.16).
  This build's diagnostics say more about why; the fix follows. As a precaution, the subtitle-file listing beside
  network videos (P47) is paused; files on this device keep it.
- **Settings › System › Backup (redesigned):** What to back up (Everything · Settings only · Choose the groups);
  Backups folder opens Supernova's own folder picker (Download › Supernova › Backups unless changed); Back up now runs
  in its row and says where it saved; Restore lists every backup in that folder, newest first (one copied in from
  another device too), shows what it holds, asks first, and offers Restart now when done. Android's file chooser no
  longer opens.
- **Settings › System › Back up automatically:** Off · Every day · Every week (default) · Every month; keeps the
  last five automatic backups and never removes one made by hand.
- **Settings › Services › Trakt:** now a page of its own. Signed out: go to trakt.tv/activate and enter the code, or
  scan the QR code, and the page turns into the signed-in page by itself. Signed in: when it last synced, Sync now,
  Change account and Sign out (asks first). Signing in turns no switch on.
- **Settings › About:** each service and component opens with one QR code to its site or licence; a component's
  licence can be read in full.
- **Settings:** no Advanced section any more: its rows sit where they belong (Playback › Picture and the new Playback ›
  Streaming, Audio › Sound). New: Library › Look for new videos (Every 3 hours · 6 hours · 12 hours · Daily · Only
  when I ask; six hours by default); plugging in a drive and the Scan buttons always look at once.
  New: Playback › Resume › Start a little earlier (Off · 5 · 10 · 30 s, default 5): a resumed video starts a few
  seconds back; a chosen chapter or bookmark starts exactly.
- **Library Care:** Check matches also lists every film and episode whose name shares nothing with its file or
  folder, with Fix match · It's right (P6).
- **Details:** Delete on a copy whose connection was removed says so and takes it out of the library (P4); the row
  headings in Episodes and Extras are the same size and weight (P18); the next-episode pill sits 22 px above the
  title (P20); the trailer window has rounded corners (P35).
- **Home:** the hero changes with a 600 ms cross-fade, old words out before the new come in (P28).
- **Everywhere:** scrolling menus and panels show fade bands with an arrow where there is more (P53).
- **Under the bonnet:** the old NOVA screens behind the retired "try new UI" switch are removed (clean-out batch 2);
  the focus walker covers Home, Settings and the player's Playback Settings (P44); renders are compared with the
  approved designs on every render run (P45).

## 0.158.16 (code 1596) — signed 3 Dec 2026 (run 47080167541): the owner's notes from the Shield, page by page
- **Library pages:** toolbar buttons are the small box and the line sits about 12 px under them (P12, P30); rows load
  ahead of the scroll and a late poster fades in (P37 a, c); new files stay off the pages until matched (P40).
- **Details:** tabs are small boxes sized to their icon and word, clear of the line (P15–P17); the next-episode pill's
  words are centred (P20, first half); every episode delete opens the one delete warning (P21); Extras cards carry the
  red play mark (P38); focus returns to the card after a trailer (P34); a library show counts only what the library
  holds (P39).
- **Home:** focus starts on Home in the top bar (P7); the carousel dot fills, even with animations off (P8); Remove from
  Continue Watching with Undo (P9).
- **Menus:** started titles offer Mark as unwatched; episodes offer Remove from library (P10, P11) and the version menu
  (P3, in 0.158.14).
- **Player:** the age badge is whole (P27); Playback Settings' values end at one edge and delays step with ‹ › (P23).
- **Search:** "Searching…" with the ring from the first letter (P24); Up from the top result goes to the top bar (P25).
- **Files:** Down from the top bar lands on the open tab (P31); Your Library scrolls back up (P33).
- **Streaming:** where an app won't take the title link, its search opens with the title (P36).
- **Subtitles:** a subtitle in any of your languages beside a video stops a download (P47, local files).
- **Also in this build:** Up through a long Files list goes row by row (P32); the next hero's picture is fetched while the dot fills (P28, first part);
  cheaper diagnostics recording (P50, part); the focus walker covers Movies, Files and Search (P44).
- **Under the bonnet:** the flaky test's cause guarded; the front page shows the official mark (item 15).

## 0.158.15 (code 1595) — signed 3 Dec 2026 (run 47051896112): Library Care, the outline on every panel, softer shades
- **Missing files:** a copy whose server connection is gone (for example from an earlier reconnection) shows in
  Missing files at once, saying "Its connection was removed", with Find it again and Remove. Nothing is removed
  without you (P2, P4).
- **Not matched:** a title whose match shares no word with the name in its file or folder (e.g. Only Fools and Horses
  matched as Surfside 6) is listed with a best guess; "It's right" dismisses a false alarm (P6 b).
- **Every menu, pop-up and side panel** has the white outline at 70 % (P26).
- **Artwork edges:** the shade just inside the white line fades softly, with no band (P29).
- **Player:** the shade behind the controls fades out smoothly from the foot of the screen, with no line (P22).
- **Under the bonnet:** a focus walker test on Details and the own page (P44); two unreachable NOVA screens removed
  (clean-out batch 1).

## 0.158.14 (code 1594) — signed 3 Dec 2026 (run 46999670972): episode versions and reconnecting servers
- **Episodes with more than one copy** offer the same Play menu as films on OK: best first, the copy last chosen
  ticked, where you were carried over. Copies that can't be reached are not offered (P3).
- **Reconnecting a server you already have** keeps the address the library already uses (sftp or sshj, the port typed
  or not, a trailing slash), so its videos are no longer added a second time (P2, first half). Copies already made by
  earlier reconnections are not cleared yet.

## 0.158.13 (code 1593) — signed 2 Dec 2026 (run 46955406107): the two lingering bugs, the 0.158.12 diagnostics, a crash safety net
**The two old bugs (owner's top priority)**
- **Your own library page** scrolls behind the top bar under the same fade as Movies and TV Shows; the solid bar is
  gone (R2, P14). The bar used to decide, before the page had built its content, that this page couldn't run behind it.
- **Details:** the hero card and the Episodes, More Like This and Extras rows are no longer cut off at the sides
  (DT3, P19). The hero and the rows sat in containers narrower than themselves; every container now spans the screen
  and the margin is padding inside, so nothing can cut them.

**Matching**
- A TMDB ID in a folder or file name, `[tmdbid-12345]` or `{tmdb-12345}`, always decides the match (P6 d).

**Files › Library Care**
- Missing files is never information only: with nothing listed, OK runs **Check now** in the row ("Checking…",
  then "Done · none missing") (P5).

**Crashes**
- If something goes wrong, Supernova goes back to Home and says "Something went wrong · Back to Home" (P46).
- A crash records its class, message and stack, so the next report names the cause (D19).

**From the 0.158.12 diagnostics**
- A show TMDB no longer has stops being looked up and waits in Library Care › To fix, even when an old copy is shown
  (D20).
- A TV poster whose saved copy has gone is fetched again and the new copy is used from then on (D21).
- With no network, look-ups wait quietly and carry on as soon as the network returns (D22).
- The library is checked for new videos on a schedule every 6 hours, not every hour (D23).
- A delete that fails always says why (D24).
- Seek previews show the nearest picture when one moment can't be read, without an error (D25).

**Proof:** every item above has its line in `DONE_CHECKLIST.md` (test that failed before and passes after, and its
render where the item is visible); the not-built list is in `REPORT_0158_C.md`.

## 0.158.12 (code 1592) — signed 27 Nov 2026 (run 45945239688): Details, the library pages and the rest of Part C
**Details**
- On a tab the hero's foot (about 56 px) peeks above the tabs; the top bar stays over a dimmed fade instead of
  disappearing.
- Episodes: a season card leads each season's row (poster, "10 episodes · 2 watched", Open season ›); season headings
  are plain.
- More › Subtitles opens a side panel: Built In · Subtitle Files · Online (Find subtitles online).
- Artwork: "For" at the top, the Suggested badge on TMDB's own pick, no title or footer.
- Extras: a thin progress line at the foot of the trailer player.
- The Details tab: each kind's own rows (films: Released, Directed by, Budget …; episodes: Aired, Episode, Guest stars;
  seasons: Season "2 of 2", Episodes, Episode length, Total running time; shows: First aired, Status "Returning · 2
  seasons" …); Technical: File or Files and Location, no Container or Bitrate.
- Rows use Home's card (400 × 225, 40 px apart); "In Your Library".

**Library pages**
- Sort to its final design: General (Date added · Title · Release date) · Trakt · Series (Last episode added · Number
  of seasons · Number of episodes) · Files (Running time · Size); the old file sorts are gone.
- Columns: the menu's names (Number of seasons, Average running time, Total size, Video codec, Location …), Last
  episode added, the brief's defaults; Date modified dropped.
- Filters: Watched uses the poster badge's marks; Match has a ticked-list icon.
- Customise page: Sort by · Order · View · Show; Sort by opens its list and shows the page's real sort; Includes
  "Movies and TV shows"; Years "From 1990"; Delete page deletes at once with Undo.
- Deleting a show lists the other video files in its folders with a Not in library pill.
- Your own page keeps its filtered titles, so scrolling is smoother (D18).

**Files, player and Search**
- Your Library is read-only: Down / Up scroll it; sizes stacked over their counts; Picture shows the commonest quality.
- Scan details: What changed (titles added by the scan, files found missing) and Step by step (times to the second).
- Preparing playback and the player: the episode line, then the facts line (age · year · length · up to four genres).
- Search: "Stream more from <person>" when only people match.
- Diagnostics: an off-screen focus is judged after the focus scroll settles (D17).
- From NOVA: an HDMI refresh-rate switch no longer pauses playback (567d53bb); trakt-java 6.22.0 (b550e893).
- No blue left on Details' info headings, card progress or the scan line.

## 0.158.11 (code 1591) — signed 27 Nov 2026 (run 45929267213): the Files page to its sheet
**Files**
- Browsing: folders show "Folder · 31 videos · 48.6 GB"; a folder with no videos says "No videos in this folder" with
  Show all files; a folder's menu offers only what applies: Add to library or Scan this folder, and Fix match on a
  folder holding one title.
- The connection form: Type opens a short menu with each kind's line; Encryption always sits under it, greyed with
  its reason for SFTP ("Always on with SFTP") and SMB ("Set by the server"); an icon on every row.
- Connections › Advanced › Network options (moved from Settings): Windows shares, finding devices, SFTP.
  Test answers in the row: "Connected" or "Can't reach it · check it's switched on and on this network".
- Library Care: Couldn't be read offers Try again · It plays fine; Not matched shows a best guess from the file name
  and offers Fix match · It's right, and says when new titles are still being matched; **To fix** lists titles TMDB
  no longer knows; **Kept by you › Excluded from hero** lists them with Include again · Include all again; Missing
  files ends with a short note on what each button does.
- Fix match: This file (name, where and size, what it is matched as now), Best match on the first result, and Match
  and return · Match and stay on their own line under the focused match.
- Scanning: Scan one source opens a menu of every source with where it stands (Waiting, Scanning · 42 %, its last
  scan, Couldn't connect); recent scans and Show all scans open their Scan details; the tab bar adds "· 2 more
  waiting".

**Also**
- Player: Spatial audio keeps a clear switch, with "Not on this device" where it can't work; the Chapters · Episodes
  line fades at both ends.
- Delete warnings: "Also remove it from your Trakt history" now works.
- Search: Genres in your library has the tag icon.
- From NOVA (25 Nov): the skip button gets focus back once the controls fade; two shows with the same title (e.g. a
  2005 original and a 2024 remake) no longer swap episodes.
- Memory: going from Home or a library page to Files or Settings frees the artwork held in memory (D18).

## 0.158.10 (code 1590) — signed 26 Nov 2026 (run 45879328975): Search to its sheet; first pass on Home, Details, player and library pages
**Search**
- Before you type: your last three searches, then **Genres in your library** (cards with a picture and a count) and
  **People in your library** (the six with the most titles). OK on a card searches for it.
- Results: a 16:9 picture with the progress badge; a pill only where it adds words ("Resume S2 E3"); the second line
  starts with the year ("2025 · Movie · 1 h 52 min").
- Long-press or Menu on a result opens the library menu (Resume, Play from the start, Mark as watched, Fix match,
  Remove from library, Delete file).
- While your services are checked, "Looking on your services" under the streaming heading; it fades away if nothing
  turns up. Nothing in the library: a plain message in the middle.
- The Voice key listens in the search box itself ("Listening…"), filling in your words as you speak.

**Home**
- Progress is the corner badge everywhere (a pie, or a tick when watched); no more bars on artwork.
- Row cards: the title and one line over the picture; cards 40 px apart, focus grows 8 %.
- The hero is the full width (1816 px) with its text anchored to the foot, the same layout as Details.
- The current carousel dot fills up until the next title.
- The hero's More starts with Play / Resume and Play from the start, then Details, then This Title.
- Customise Home: Shown on Home and Hidden, with Move · Hide (and Edit on your own rows) on the row you are on; Sort
  by opens its list; Delete this row asks in the row itself and offers Undo.
- A press at the end of a row stays put.

**Details**
- Tabs: the focused tab is the white box; the open one keeps a white underline on a line that fades at both ends.
- More reads "TMDB page QR code"; Remove from library has its own icon; Delete file uses the new delete warning.

**Player**
- Playback Settings about 700 px wide.
- Settings › Playback › Seek preview: Off · Chapter pictures · Video frames (your old choice carries over).

**Library pages and delete warnings**
- Caption box `#141619`, a little shorter, its three lines evenly spaced; the toolbar line thins out at both ends.
- Delete warnings name the file, its size and where it lives; several versions or a show's episodes come with ticks,
  Select all and the total; Clean Up offers clearing viewing history, Trakt history (when connected) and removing an
  empty folder. "This can't be undone." shows only beside a focused Delete.
- Side panels: three or more choices step with Left / Right.

**Fixes**
- Deleting a file that was already gone from its server (M2): it is removed from your library and the message says
  "This file was already gone from <server>, so it's been removed from your library." A server that can't be reached
  is still a failure and keeps the file.
- A renamed connection keeps its new name (M6); every library page, your own included, shows its size in Files ›
  Your Library (M7), which also gains **By Source** and **Biggest Movies**.
- Diagnostics record why (item 9): every failure carries its reason, step and kind of source; an unknown reason says so
  with what was tried and the last thing that worked; the summary lists the top reasons; each event is recorded once
  (D15). Player errors are named in words ("file unreadable", "connection lost").
- New titles still being looked up are not counted as Not matched (M5). A title TMDB no longer has stops being asked
  about every half hour and is recorded as such, never as "Availability service unavailable" (D16).
- Scanning only when there is something to find (D14): coming back within 30 minutes starts nothing; after longer,
  this device is read again only when its last look is over 6 hours old, and servers likewise.
- Scans read every file the library knows even if you leave the app (a cut-short list made every file look new), and
  judge missing files folder by folder: one unreadable folder holds back only its own files (M4).
- A file found gone when it fails to play shows in Files › Library Care › Missing files at once (M3).
- Scan library narrates its steps: "Connecting to Seedbox…", "Looking in Seedbox · 42%", "Done · 3 new · 1 missing", or
  why it couldn't.
- The artwork edge is solid white, 1 px, and the focus ring 4 px (RULES §14).

## 0.158.9 (code 1589) — signed 26 Nov 2026 (run 45774774374): Home, player, Search and library pages, plus everything listed under 0.158.8
**Home**
- The hero has one button, More: Details · Playback (Play or Resume, Play from the start) · This Title (Mark as
  watched, Exclude from hero).
- Exclude from hero takes the title off the hero at once, with an Undo notice.
- Row headings no longer stop the remote, and there is no Move or Hide on Home: Customise Home does that.

**Player**
- Seek previews never show a grey box: when there is no picture (or Seek previews is off), the time shows on its own.
- Track languages in words ("Chinese", not "chi").
- Audio boost always steps Off · Low · Medium · High.

**Search**
- What you can search stays under the keyboard at all times; the landing shows your last three searches.

**Library pages**
- Six posters a row, 32 px apart.
- Mark as watched happens at once, with no notice; the menu then offers Mark as unwatched.

**Everywhere**
- The top bar: the page you leave loses its grey box as soon as the remote lands on the next page.

## 0.158.8 (code 1588) — not signed (a lint error stopped its build); everything below is in 0.158.9
**Fewer sudden closes**
- Supernova no longer closes by itself while titles are being matched (six times, 20 and 22 Nov) or while it looks
  for network devices.

**Scans**
- A scan that is waiting its turn shows as waiting and runs later, instead of being counted as failed.
- No hourly wake-ups while Supernova is closed; a scan that fell due runs when you open it again.
- The import notification no longer lingers at 0/0 (NOVA's fix).

**Settings**
- Up and Down reach every row, the Backup row on System included, and the row you are on is always on screen.

**Everywhere**
- The remote no longer slips onto a hidden grid on Home and the library pages.
- A delete that fails says why in plain words. Files your Put.io connection looks after are deleted on Put.io.
- Where to watch finds TV shows matched long ago, and stops asking about a show it can't find for a day.
- TV show posters whose saved copy went missing are fetched again instead of staying blank.
- Home redraws less, and artwork uses less memory.
- Diagnostics note what was running whenever the screen froze for a second.

**Also new**
- A TV show with a new episode this week says so above its title ("New episode tomorrow", "New episode every
  Sunday"), on Details and on Home; Details › Status reads "Returning · S2 E4 on Sun 29 Nov".
- Settings › Library › Viewing History: Keep search history and Clear search history.
- The keyboard has no Phone key: the phone app should type and paste into the box straight away (to check).
- From NOVA: zero-length credits never skip a whole episode; Trakt stays signed in; notification sounds no longer
  pause the video; one network look-up at start-up.
- Diagnostics reports open with a health summary: memory per page, start-up time, page switches, freezes and the
  old NOVA parts that still ran.

## 0.158.7 (code 1587) — signed 19 Nov 2026
**Settings and Details**
- When a video was started: Ask, Resume or Start over
- The OpenSubtitles panel redrawn; the Trakt sign-in in Supernova's look
- Extras and season rows have icons on their headings

**Files (from 0.158.6, not signed on its own)**
- Lists on Files no longer show under the toolbar, tabs or top bar
- Your Library lists your own library page under By Library Page
- The dot beside Files shows only when Library Care has something to check
- All scans: the remote moves through the scans instead of jumping to Home
- The connection form fits on one screen
- Placeholder cards show again while a folder loads
- A TV show's More › Artwork opens the artwork side panel
- The Skip button is the same size as the player's other buttons
- The Details tab fits on one screen, Cast and Crew included
- After you close Supernova fully, it opens at Home
- With two or more files for a title, Play asks which one
- More Like This in rows: In your library, then one row per service
- Scans wait their turn instead of timing out while another scan runs
- Connections can be turned off and on again; smaller buttons on Files rows
- Save a diagnostic report saves straight to Download › Supernova; action rows show their verb

## 0.158.5 (code 1585) — not signed; everything in it is in 0.158.7
**Settings**
- The skip rows read Off · Show button · Skip · Skip when binge-watching. Skip when binge-watching skips every part
  while you binge and shows the button otherwise.
- Every row's name follows the Settings page sheet; choices have plain names (Automatic, Hardware, Software …).
- Home Hero: Because you watched and Change every (8, 12 or 20 seconds); the last source can't be turned off.
- Diagnostics: Keep diagnostics for.

**Details**
- Episodes: OK on an episode card plays it; long-press (or Menu) opens the episode's menu beside the card.
- Deleting an episode when earlier ones of the season are still there asks about those too: this one only, all of
  them, or Choose… (with Select all). Keep file comes first.
- Seasons show their own artwork; a season's More menu opens beside its button and has Delete season.
- A grown card and its ring are no longer cut off at the sides of a row.

**Titles**
- Official logos sit in one area (inside 900 × 240), trimmed of empty space, their foot just above the details line.
- Titles without a logo are drawn in Supernova's own house style.

## 0.158.4 (code 1584) — signed 19 Nov 2026
**Playback Settings, round two**
- A narrower panel; every row on one line, and every tab fits without scrolling; no line under the tabs.
- Text size, Background opacity, Audio boost, Format, Speed, Stop playing at, Still watching? and Play mode step with
  Left and Right; ‹ › show on the focused row.
- Skipping: Off · Show button · Skip; Remember for this show under This Show.

**Everywhere**
- Pop-ups, menus and side panels at 99%, no outline or glow, over the speckled background.

**Files**
- OK on Check matches keeps focus on Check matches.

## 0.158.3 (code 1583) — signed 19 Nov 2026
**Settings**
- One page with seven tabs: Playback, Audio, Subtitles, Library, Services, System and About; no tiles.
- Each tab shows all its sections, each under its heading; the tabs use the top bar's focus.
- Seek previews is back, in Playback › General.

**Also**
- Fix match in More for TV shows; a smaller gap between seasons on Details.
- Lines between rows show better on the speckled background.
- A page you leave for another opens at its top when you come back.

## 0.158.2 (code 1582) — signed 19 Nov 2026
**Preparing playback and the player**
- One title block on Preparing playback and in the player, top left, with the age rating first on its line.
- The player's clock in the top bar's font; the Chapters row sits lower and closer.
- No chapters of a few seconds; chapter and episode cards have the thin edge.

**Details**
- Tabs use the top bar's focus; More › Full description shows only the text.
- Values read 2 h 3 min, $25 million and Arabic.

**Also**
- The icon picker fits the longest genre names; a found device's name keeps clear of its New pill.

## 0.158.1 (code 1581) — signed 19 Nov 2026
**The new look**
- Every page sits on a fine speckled background instead of plain charcoal.
- Buttons, pills, chips and the focus boxes share one shape: the same height, softer corners.
- Words sit in the middle of their boxes.

**Home**
- The Home hero is the same size and place as the Details hero.
- Carousel dots under the hero; the current one is a longer pill that glides when the hero changes.

**Playback Settings**
- Tabs use the top bar's focus: a white box, and a soft grey box for the open tab.
- Every tab fits; rows are tighter and every row has its name.
- Switches and the chosen chip turn dark on a focused row; pills keep their outline.
- Chips instead of arrows: Format, Still watching?, Background opacity and Audio boost.
- Text size has Extra large; Vertical position has − and +; Subtitle delay sits with the subtitle choices.
- Subtitles stay on top of the picture at every position.
- A track list opens on top, with the panel behind kept whole and darkened.
- Download subtitles: no header, a plain search row, readable names.

**Fixes**
- Leaving network discovery no longer crashes Files.
- Scan this folder on a folder on this device no longer crashes.
- Seek previews of network files work again.

## 0.158 (code 1580) — signed 19 Nov 2026
**Top bar**
- No SUPERNOVA name: every item is a word, Files, Search and Settings included, in one font with the clock.
- Home, Movies, TV Shows and your own page open as you land on them; Files, Search and Settings open on OK.
- The open page keeps a soft grey box while you are elsewhere; no underlines.
- Movies, TV Shows, Files and Search line up with the top bar's edges.

**Movies, TV Shows and your own page**
- Seven posters a row, each with a caption: the title, the show's size or how far you are, and a line that follows
  the sort. Watched titles get a tick; started titles a bar.
- Filters: Watched, Genre (Any or All), Year and your streaming services, each with how many titles.
- Sort in groups (General, Trakt, Files, Series); the Order button's words follow the sort.
- List view with Columns: pick a column up and move it; Reset to default.
- Customise page opens a panel on the right; changes show at once, no Save button.
- Long-press or Menu on a poster: Play or Resume, Mark as watched, Fix match, Remove from library, Delete file.
- Empty pages say so and offer Add your videos; your own page starts with Make this page your own.

**Home**
- Row cards are one size, with their caption under the picture and a bar for what you have started.
- Move and Hide sit beside a row's heading; Hide has Undo.
- Customise Home is a panel on the right: your rows, Add a row and the built-in rows with a switch each.
- The hero: a two-line description, Play (or Resume) and More; a new hero fades in, never an empty frame.

**Search**
- Plain page: the keyboard on the left, Recent searches and tips on the right.
- Clear history has Undo; results sit under In your library with Resume, Watched or Unwatched.
- A film from a series of films offers Stream more from the world of …: the others on your services.

**Files**
- Connections are grouped by server: one row per server and login, one scan button each.

# Page sheet: Files

> **Replaced 27 Dec 2026 (owner, #321):** wherever this sheet says *underline* for an open tab or the top bar's path, read the top bar's **grey box** (RULES §3). No underlines anywhere.

The one place to build Files from (CLAUDE.md "Definition of done"). **Final, 26 Nov 2026:** the owner's Files review
(25–26 Nov, four rounds) is finished and everything below is approved. Mock-ups: `docs/design/proposals/files-v2/tv/`
`01`–`24` (Drive › Supernova › Media › From Claude › "2026-11-25 Files round 1–4"; where a frame was redrawn, the
newest file there). This sheet wins over every older Files document (`NETWORK_FILES.md`, `network-files-tabs/`,
`files-review-0157-1/`, `REVIEW_0157_1.md`); RULES.md wins over this sheet only where it is newer. The 25–26 Nov
review notes are folded in below; the round-by-round record is in this file's git history (commit "FILES.md: Files
review round 3 agreed" and before).

Test data (Definition of done 4): the made-up sources in the mock-ups: Internal storage, Backup #1, Backup #2 (USB),
Put.io (WebDAV), Seedbox and Home server (SFTP), Living-room NAS with a very long name (SMB, three folders), MEDIA-PC
and backup-nas.local found on the network; empty folders; long file and title names; items in every Library Care list.

## Whole page
- Plain charcoal `#16181C`, side margins lined up with the top bar. Files fills the page itself (F3). Nothing clipped:
  a grown card or ring may reach into the margin.
- **Top bar:** Files on the right. The signal slot sits **outside** the Files box, left of it, with a clear gap,
  centred on the word: the scan ring while a scan runs, else a white dot while Library Care has anything waiting, else
  nothing. The slot never shifts anything (RULES §2). (`tv/01`, `tv/21`)
- Opens on **This Device** every time (F2). Re-choosing the open tab returns it to its start (F12). Reopening Supernova
  within 30 minutes (RULES §16) comes back to the tab you left, the remote on the same row (R362, 0.161.1); on Your
  Library, which has no rows, on its word (#399).
- **Drawn once as it opens (0.162.1):** the page is given all its figures and then drawn; Your Library is added up in the
  background until its tab is opened.
- **Tab row:** This Device · Connections · Library Care (count badge) · Transfers (0.161, TRANSFERS.md) · Your Library. Focused tab = the white box; the
  open tab stands in the grey box (#321, RULES §3). Moving along the tabs switches the page at once. Up into the
  tab row lands on the open tab (F17); Up again reaches the top bar (F1). Focus never jumps to the top bar by itself.
  **Same tab row as Settings, to the pixel (owner, 12 Dec; RULES §4):** same height on the page, word and icon
  sizes, boxes and gaps. **Line under the tab row (owner, 12 Dec):** the library toolbar line (LIBRARY.md, `LiftedPenLine`): margin to margin, white at 35%, about 2 px in the middle,
  thinning and fading out towards both ends like a lifted pen, exactly as on the library pages and Details (RULES §4); not a
  flat line of even width.
- **Scan library** (right end of the tab row): OK scans every source; OK while running stops it. **One scan status
  (owner, 27 Dec, #324; replaces the step-by-step narration of `tv/23` here):** "Looking for new videos…" exactly while
  the ring turns in the top bar (both ask `PreviewLibraryScan.active()`), "· 2 more waiting" when sources queue;
  "Couldn't look on Seedbox" after a failure, "Log in again to Seedbox" after a refused login, each until the next scan;
  otherwise just "Scan library". The steps ("Looking in Seedbox › TV · 42%") are on Library Care › Scan one source.
  **Nothing jiggles:** the ⟳ icon is pinned at the right margin; the words grow leftwards into the empty space, about
  45 characters at most, long names end "…"; numbers use fixed-width digits.
- **No scroll bars:** a down arrow in the right margin at the foot when there is more; an up arrow at the top once
  there is something above, faint when not; none when it all fits. Menus that scroll carry the arrows in their own
  right-hand margin (RULES §11).
- **Rows:** icon, name, second line, pill in one fixed column, buttons on the focused row only, › only when OK opens a
  page; everything on the row's centre line; black ink on the white focus, icons included. Long names stop a clear
  40 px before the pill column and end "…". Lines only between selectable rows, never under the last.
- **Buttons on the focused row (#331, 0.162.1):** two actions and **More**, when a row has more than two (connections:
  Open · Edit · More; finished copies and files: Play · Details · More; a folder not added: Open · Add to library ·
  More). More opens the same menu as the remote's Menu button. **One pill column** on every tab (#327).
- **Pills never wobble:** one fixed width; while working, the ring is pinned at the pill's left inset with the words
  after it and fixed-width digits ("Adding · 40%", "Scanning · 100%" fit).
- **Menus** reserve the tick column on every row; the current choice is ticked; each item has its own icon.

## This Device (`tv/01`)
- **Without Android's leave (#393, 0.163.1):** the first row reads "No access to this device's videos",
  "Press OK to allow it in Android's settings"; opening a drive shows a box, "Supernova isn't allowed to see the videos on
  this device", with **Allow access · Not
  now**. It goes once access is given.
- Rows: **Internal storage** and each USB drive: name, "USB drive · 1,203 videos · 1.1 TB free of 2 TB", and the
  storage bar on every row; the status pill (In library / Not added / Excluded) in the pill column after the name;
  focused: **Open · Add to library** or **Exclude** (Include on an excluded drive) inline on the right (R156,
  `files-0158-25/tv/2`, owner 12 Dec). Exclude acts at once: notice with the number of titles leaving, Understood ·
  Undo. USB-stick icon for drives. OK opens the drive.

## Browsing a drive, folder or connection (`tv/02`–`08`)
- Breadcrumb under the tabs ("Backup #2 › Movies"): signpost only, not focusable; Back goes up one level.
- Toolbar on the right: **Grid / List** (shows the other view) · **Sort: Name ▾** · **Order** · **Videos only /
  All files** (each with its icon). List is the default. Videos only / All files (P108, 6 Dec): a film strip for
  Videos only, stacked files for All files (no funnel); the button is as wide as its longer words in both states, icon
  pinned at the left, so nothing beside it moves (RULES §7).
- **Sort** drops down under its button (`tv/03`): Name · Date modified · Size, tick on the current one. Order's words
  follow it: A → Z / Z → A, Newest / Oldest first, Largest / Smallest first. Folders always first.
- **List rows (R155, `files-0158-25/tv/1`, owner 12 Dec):** folder: "Folder · 31 videos · 48.6 GB"; the status
  pill (In library / Excluded / Not added) sits in a fixed column straight after the name block, so pills line up;
  the focused row shows **Open · Add to library · Exclude** inline on the right (Include instead of Exclude on an
  excluded folder; Add only when not added), then ›. White focus, black ink. File: title, second line "2024 · 14.2
  GB" + pill.
- **Count and size on every folder, always (owner, 12 Dec; R158, R164):** one figure only, the library's (titles) for
  folders in it; for folders not added, one count made in the background (never on the key press, never on the
  drawing thread), kept per folder and reused on every return, switch and re-entry. A recount only changes a row
  when the answer differs; it never blanks a row or drops its size. Same in the grid's second line.
- **Supernova backups (R157, `files-0158-25/tv/3`):** a zip holding Supernova's backup record shows a backup icon,
  "Supernova backup · 12 Dec 2026 19:55 · 110 KB", pill Backup, and focused **Restore · Details**; both open
  Settings' In This Backup page for that file (SETTINGS.md › Restore), then Restore this backup (warning) → progress
  → Restart now. Back returns to the folder. Other non-video files stay greyed, "Not a video", and are skipped by
  focus.
- **Grid cards** (16:9, `tv/04`): folder: mosaic of the artwork inside, or the plain card with a folder icon; library
  file: its artwork; other file: a still from the video, or the plain card with a film icon; pill top right.
- **A folder with no videos** says so (`tv/08`): "No videos in this folder" with **Show all files**.
- After playing, Back returns to the same folder with focus on the file.

| Action | Leads to |
| --- | --- |
| OK on a folder | Opens it below the same tab (breadcrumb grows); focus on its first item |
| Open · Add to library · Exclude on a focused folder (R155) | As the menu items of the same name below |
| Restore or Details on a Supernova backup (R157) | In This Backup for that file (Settings); Back returns here |
| OK on a file | Plays it |
| Menu (or long-press) on a file (`tv/05`) | Menu beside it: Play · Details · Mark as watched · Exclude · Fix match; Tags on a file matched to a title (0.161, USERS_TAGS.md) · Copy to this device on a network file (0.161, TRANSFERS.md) |
| Menu on a folder (`tv/04`) | Open · Add to library · Scan this folder · Fix match · Copy to this device (a network folder, 0.161) · Exclude (the first, second and last also inline on the row, R155). Add / Scan only when they apply; **Fix match only on a folder holding one title** (a film's or a show's folder): it re-matches everything inside in one go |
| Details | The title's Details page; Back returns here |
| Fix match | The Fix match page (below) for that title or folder; Back returns here |
| Exclude (`tv/06`) | At once; the pill becomes Excluded; notice with Understood · Undo |
| Add to library / Scan this folder (`tv/07`) | Progress in the row's pill ("Adding · 40%"), then In library |
| Grid / List | Switches view; focus stays on the same item |
| Sort | Sort menu under the button; Back closes it |
| Order / Videos only | Switches at once, in place |
| Back | Up one level; from the top of a drive, This Device's list |

## Connections (`tv/09`–`15`)
- **Your connections:** one row per connection, one per server with its folders inside: "Put.io · alex.morgan",
  second line "WebDAV · 1,204 videos" or "SMB · 3 folders · 2,140 videos", pill Reachable / Not reachable.
  Focused: **Open · Edit · Test · Remove**.
- **Add a connection** (last row of the section): no buttons; OK opens the form.
- **Found on your network** (sentence case, R162; speakers and printers stay listed, owner 12 Dec): devices not yet added, pill New; focused: **Open · Add**. Once added, a device moves up
  into Your connections.
  **Names (owner, 7 Dec; `network-names/01`):** line 1 a plain name: a speaker's room name from its own description
  (else brand and model), a printer as "<brand> printer", a device with no name "Unnamed computer"; line 2, smaller and
  softer: kind or protocol, model, address. Ids such as RINCON_… only in the device's details. Each kind has its own
  icon (computer, speaker, printer, server).
- **Advanced › Network options** (last section): moved here from Settings (`tv/15`).

| Action | Leads to |
| --- | --- |
| Open (or OK) on a connection | Browses it like a drive (breadcrumb from its name) |
| Open on a connection whose password isn't kept, or is refused at its top folder (#392, 0.163.1) | "Log in again to <name>" in place of the files, with **Log in** under it; that opens the connection's form on Username, and Sign in and browse goes on into the folder. A server that is off still says the folder can't be opened right now |
| Open on a connection with several folders (P94, `versions-and-folders/tv/04`, approved 6 Dec) | Its **Top Folders** page: each folder with its count and Included / Excluded; focused row **Open · Exclude · Remove** (Include on an excluded one; Remove added by the owner 11 Dec, P118); **Add a folder** opens the connection's form; the note "Each top folder is looked in on its own…". Back returns to Connections |
| Exclude on a top folder (`tv/05`) | The folder stays listed, marked Excluded ("Excluded · not looked in"); notice "<folder> excluded: it was empty, so nothing leaves your library" (or "its videos leave your library, their history kept") with Undo |
| Remove on a top folder (P118, owner 11 Dec) | Exactly as Remove on a folder in the connection's form (P61): the row goes at once; notice "<folder> removed from <connection> · It was empty, so nothing leaves your library. Nothing is deleted on the server." (or "<n> titles leave your library") with Understood · Undo. With one folder left, Back returns to Connections, and from then on Open on the connection browses that folder straight away (no Top Folders page with a single folder) |
| Edit | The connection's form as a page in the tab, filled in (`tv/13`) |
| Test | The answer in the row's second line: "Connected · 3 shared folders found" or why not ("Can't reach it · check it's switched on and on this network"; a wrong password, #424: "The login was refused · check the user name and password") (`tv/10`) |
| Remove | Row goes at once; notice "Put.io · alex.morgan removed · Its videos leave your library. Nothing is deleted on Put.io." with Understood · Undo (`tv/11`). Once the notice has gone its saved password is forgotten, unless the library has another folder of that server or a copy from it still waits (#349); the same for the last top folder |
| OK on Add a connection | New connection form (`tv/12`) |
| Open on a found device | Browses it; only if it needs a sign-in, the sign-in page first (`tv/14`) |
| Add on a found device | New connection form with address and type filled in |
| Network options | Its page in the tab (`tv/15`); Back returns |

- **Connection form** (`tv/12`, `12b`, `12c`, `13`), a page in the tab, "Connections › New connection" / "Edit ·
  <name>"; form left, the one keyboard right (RULES §15) with a help line for the chosen type. Every row has an icon.
  With several folders the form is longer than the screen: it scrolls, with the arrows in the gap before the keyboard.
  - **Type** first: OK opens a short menu under the row with the four kinds, each with its line, the current one
    ticked (`tv/12c`): SMB "Shared folders on a Windows PC, Mac or NAS" · WebDAV "Cloud storage and web servers" ·
    SFTP "A computer or server you sign in to over SSH" · FTP "Older file servers; FTPS when encrypted". Back closes it.
  - **Encryption** straight under Type, always: a switch for WebDAV (HTTPS) and FTP (FTPS), on by default; **greyed**
    for the others, saying why ("Always on with SFTP", "Set by the server" for SMB); focus skips it while greyed.
    Rows never jump when the type changes.
  - Then Name (suggested from the address, change any time) · Address · Port (only where it isn't standard; "443 ·
    the usual port", whole; the switch above says whether it is encrypted) · Folder / Folders · Username · Password (eye) · Remember password.
  - **What Test says (owner, 27 Dec, #326, #328):** it looks through the folders below for about four seconds:
    "Connected · 3 folders · 1,200+ videos" ("+" when it stopped early), "Connected · 3 folders" when none turned up in
    that time, "0 videos" only when every folder was looked in; on a connection that is off, a second line "Switched
    off, so Supernova isn't looking in it". A silent port: "Nothing answered on port 225 · check the port (SFTP is
    usually 22) and that the server is on"; "Enter a port between 1 and 65535" only for a number outside that.
  - Height follows the type; buttons **Test connection · Save and browse** (Edit: **Test connection · Save**) sit
    straight under the last field. Test answers under the buttons. Back leaves without saving.
  - **Folders (owner, 4 Dec, P61; `refine-0158-19/tv/05`-`07`):** each folder of the connection is its own row
    ("/media · 179 videos", "/media2 · empty"); the focused folder row shows **Change · Remove** inline; then **Add a
    folder**. Change and Add a folder open **Choose a folder**, the connection's own folders as browse rows (pill "In
    this connection"), focused row **Open · Use this folder**. Remove: the row goes at once; notice "/media2 removed
    from Seedbox · It was empty, so nothing leaves your library. Nothing is deleted on the server." (or "179 titles
    leave your library") with Understood · Undo. (0.162.1, #212: built. The focused row drops its count so that
    the buttons fit; the last folder has Change only; "new, joins with Save" until a changed or added one is saved; the
    button is **Save**, back to Connections. Top Folders' Add a folder goes straight to Choose a folder.) **Test** answers per folder on one line under the buttons, within the
    form's width: "✓ Connected · /media: 179 videos · /media2: empty, nothing to play".
  - **Renaming must save** and show at once everywhere the connection is named (bug M6).
- **Sign-in for a found device** (`tv/14`): "MEDIA-PC asks you to sign in · Windows computer · SMB"; Username,
  Password, Remember password; **Sign in and browse · Add as a connection**. Only when needed.
- **Network options** (`tv/15`): Windows Shares (SMB): Newer SMB method · Allow SMBv1 · Name lookup order (chips
  Network first / Local first). Finding Devices: Look over TCP · UDP · mDNS (Bonjour). SFTP: Newer SFTP method. Each
  switch with its line of explanation.

## Library Care (`tv/16`–`24`)
- **Library health:** Missing files · Couldn't be read · Not matched · To fix (count pills) · Check matches ("Last:
  17 Nov"). A "None" row has no › and OK does nothing. The tab's badge equals the total.
- **Kept by you:** Excluded from hero ("46 titles").
- **Tags** (0.161, USERS_TAGS.md `10`, `16`): New titles without a user · Suggested tags.
- **Scanning:** **Scan one source ›**, second line "One drive, server or folder only", or while scanning the same
  steps ("Looking in Seedbox › TV · 42% · 1 waiting").
- **Recent scans:** the three latest, **each focusable with ›** (`tv/23`): source, "Today 18:28 · 3 new · 1 missing ·
  1 folder held back", pill Finished / Failed (second line soft red, with the reason) / Stopped; then **Show all
  scans** ("The last ten").
- **Every problem list has a "this is fine" answer** beside its fix; an item answered either way leaves the list and
  its count. **The remote goes to the next item** (after the last, to the one before it; with none left, to the open
  tab), never back to the top; an item that stays keeps the remote on its button (0.161.1, R341, R344). The same goes
  for every page of Files that is drawn again, e.g. Turn off on a connection, and for Back from Fix match:

| List | Second line of each item | Buttons on the focused item |
| --- | --- | --- |
| Missing files (`tv/20`) | where it was and since when ("Living-room NAS › Movies · since 3 Nov") | Find it again · Remove |
| Couldn't be read | where it is and what went wrong | Try again · It plays fine |
| Not matched (`tv/20b`) | the best guess: "Looks like Blue Planet III · S1 E2 · from the file name", or "No guess yet · <where>" | Fix match · It's right (accepts the best guess); **Accept all best guesses** top right (P59) |
| To fix (`tv/17`) | "TV show · 1 episode · opened in Fix match on 20 Nov from TV Shows" | Fix match · It's right |
| Excluded from hero (`tv/19`) | "Movie · 2019 · excluded 14 Oct 2026"; search row first; Include all again top right | Include again |

- Missing files ends with a quiet note: "Find it again looks for the same file and links it back, keeping where you
  stopped. Remove takes it out of your library only."
- **Not matched lists only real failures:** titles still being looked up are not listed or counted; while any are
  pending, a line under the list says "Matching N new titles: they're not listed while Supernova is still looking them
  up." (bug M5).
- **Accept all best guesses (owner, 4 Dec, P59):** top right of Not matched and of the Check matches review page, the
  same place and style as Excluded from hero's "Include all again". It accepts the best guess for every listed title
  that has one (titles with "No guess yet" stay). Notice: "32 titles matched to their best guess" with Understood ·
  Undo; Undo puts every one back as it was. Follows an agreed pattern, so no mock-up of its own.
- **To fix:** every title opened in Fix match anywhere in the app and left without a new match stays here until it is
  matched or marked It's right. The Files dot shows while anything is waiting.

| Action | Leads to |
| --- | --- |
| OK on Missing files / Couldn't be read / Not matched / To fix / Excluded from hero | Its list as a page in the tab ("Library Care › Not matched  3 videos") |
| OK on Missing files with none listed (P5, owner 27 Nov) | Check now runs in the row: "Check now" · "Checking…" · "Done · none missing" (a scan of every source; missing files are marked folder by folder) |
| Fix match (any list, any page in the app) | **Fix match page** (`fix-match-0158-25/tv/01`–`03`) |
| OK on Check matches | Runs in the row; "No changes · 17 Nov", or "4 to review" and OK opens the review page |
| OK on Scan one source | **Menu** (`tv/21`): This device, each USB drive, then for each connection a group heading ("Seedbox · SFTP") with "All of Seedbox" and each of its folders; each line shows where it stands on the right: last scan time · Waiting · Scanning · 42% · Couldn't connect · 17:28. OK queues it; several can wait their turn. Scrolls, arrows in its right margin |
| OK on a recent scan, or on a scan in Show all scans | **Scan details** (`tv/24`) |
| Show all scans | The last ten scans, same rows |

- **Fix match works in its place (#305, 0.162.1):** the pressed card's button says "Refreshing 3 of 12…" or "Matching…"
  over a thin line that fills; the remote rests there until it is done. No progress box opens anywhere.
- **Space Saver** (0.163.1, #365; `ARR_SPACE_NIGHT.md` i01), a row under the heading **Space** at the end of Library Care,
  none when it is switched off: the server's room with the amber mark, then **Watched, Still Taking Space**, biggest
  first. OK lands on **Remove** (the delete question, LIBRARY.md); Right: **Keep**, off the list for good, with Undo.
- **Worth a Better Copy** (0.163.1, #366; `AI_PICKS.md` 05–06), a row under To fix, with Radarr or Sonarr connected: weak
  copies, worst first, one label each. OK lands on **Find a better copy** (Radarr or Sonarr searches once the Undo notice
  has gone; the row then shows Searching, Downloading n% with its bar, Arrived); Right: **Keep this one**, with Undo.
- **Fix match page** (approved 12 Dec 2026, `fix-match-0158-25/tv/01`–`03`; replaces `tv/18`), "Library Care ›
  Fix match · <title>", right: "From <page> · Back returns there". One layout, three kinds:
  - **Left:** a section **This movie / This show / This episode** (icon heading): artwork, the title, "Matched now as
    …", the file (a show: "In your library 3 seasons · 24 episodes"), and where it lives. An episode has **Change show**
    beside its heading (opens the show layout). Then the search box and the one keyboard, **no Done / Cancel** (a
    search, RULES §15), wholly on screen, and a help line that fits (a movie: "Any style: capitals, dots, dashes and a
    leading "The" are ignored. A TMDB or IMDb number finds that exact title."; a show: "A new match applies to all N
    episodes. One episode wrong? Use Fix match on that episode in Files or on Details.").
  - **Right:** "Matches on TMDB" (an episode: "Episodes of <show>"), artwork on every row, pills **Best match** and
    **Current** in a fixed column on the right, RULES §9 arrows (no scroll bar, also while loading). A TMDB or IMDb
    id in the file or folder name makes that title Best match ("Matches the number in the file name"); failing that,
    the year in the name ranks first.
  - **The focused row** shows its buttons on their own line: **Match and return · Match and stay**; on the current
    match **Refresh and return · Refresh and stay** (fetch its details and artwork again). A show's row adds "Matches
    all 24 episodes · 6 not in your library"; an episode's row shows its description (no Match Preview pop-up).
  - **From a library page or Details:** a show matches the whole show (every episode in one go), a film the film. A
    single episode is matched from Files or on that episode's own menu. After a match, the Undo notice (RULES §7b).
  - **Typing slips (RULES §15; 0.161.1, R350):** when TMDB knows nothing of the words as typed, the title one letter
    away is looked for and searched instead, with the year or the episode number typed beside it. A TVDB or Trakt number
    typed as `tvdb:81189` or `trakt:movie:<its name there>` finds its title. The page looks the same, and words that
    find something are never second-guessed.
  - **Whose it is stays (0.161.1, R349):** a corrected match takes the title's users, tags and what its folders gave it
    along to the new title, and Put back brings them back.
- **Scan details** (`tv/24`), a whole page, "Library Care › Recent scans › Seedbox  Today 18:28":
  - **Summary** (read-only): When (what started it; "Today 18:24 – 18:28 · 4 min 8 s") · Folders looked in ("2 of 3 ·
    1 held back") · Files listed · Result ("3 new · 1 updated · 1 missing · 1 not matched").
  - **What changed** (focusable, ›): each title new, updated, missing or not matched, with its pill; OK opens where it
    went (Details, Missing files, Not matched).
  - **Step by step** (read-only; Down / Up scroll): the transcript, times to the second: started (and by what),
    connecting and connected (time taken), each folder looked in and listed (files, new, changed, seconds), every
    failure with its reason and retries in soft red, folders held back, the missing check and each file found
    missing, each match and how it was made, updates, artwork, finished with the totals.
  - Kept for the last ten scans; the same record feeds the diagnostics report (BRIEF_0158_C item 9).

## Your Library (`tv/22` v2)
**Your Requests ›** (with Seerr, 0.163.1, #364; `DISCOVER_REQUEST.md` `12`) is the one row with the remote: OK opens what
is on its way and what has arrived in the last 30 days. The rest is read-only, nothing focusable; Down / Up scroll; arrows as above. Faint row lines (a long read-only list of facts).
Values on the right stay stacked (owner, 26 Nov): a size over its count, a quality label over its number, so sizes
line up in one column.
- **Total Library:** All library pages ("520 titles · 1,808 videos", size) · Watched ("318 of 520 titles", %) · Time
  to watch everything (hours) · Picture (4K · 1080p · 720p · SD · HDR counts) · Added this month.
- **By Library Page:** one row per library page, built-in or the owner's own, every one with its size on the right
  (bug M7: the third page showed none).
- **By Source:** note "The videos in your library on each source, not the space left on it."; one row per drive or
  connection (type, folders) with size and video count; last row **By connection type** (USB · SMB · WebDAV · SFTP ·
  this device).
- **How Your Connections Did** (new 22 Dec 2026, `network-stats-v1/tv/01`, Drive "2026-12-22 Network statistics v1";
  **approved for building 22 Dec** ahead of the owner's look): note "The last 7 days, measured while playing and
  scanning. A 4K film needs about 10 MB/s."; one row per connection (USB drives together): type · a verdict ("Fine
  for 4K", "Fine for everything", "Too slow for 4K at times: n pauses to fill up", "Not used this week") · plays and
  scans; two stacked values on the right: average speed over "average speed", and reliability ("No drops",
  "Dropped n×", "No errors"). The verdict line and the reliability label turn the soft red (RULES' red second line)
  when playback paused to fill up or the connection dropped more than twice. Last row **By connection type** (average
  speed per protocol). Figures from 0.160.4's network-per-connection diagnostics; nothing shown that the report
  doesn't measure. Judgement calls: on Your Library (read-only, beside By Source) rather than a page of its own;
  7 days fixed (no stepper); 10 MB/s as the 4K line (a typical 4K remux peak); speed is the average while reading,
  not a speed test. Built 22 Dec 2026 on `claude/features-0161` (0.161), with By Source's names put right (R300).
  A pause to fill up is counted when the film has stood still for a second with nothing left to play, and a dropped
  connection's own wait only once (R353, 0.161.1).
- **Biggest Movies** (owner, 26 Nov): the three largest films, "2019 · 4K HDR ·
  2 h 51 min", size on the right.
- **Most Space Per Episode:** the top three shows, "6 episodes · 14.4 GB", "2.4 GB per episode".

## Never opens from Files
NOVA's Network Shares / Saved Locations / "Browse a network share" pages, the "Add Network Source" pop-up, Android's
keyboard, the three-panel browser (Locations · list · Information), the old Library Health screens, the old scan
history.

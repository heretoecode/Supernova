# Page sheet: Settings

> **Replaced 27 Dec 2026 (owner, #321):** wherever this sheet says *underline* for an open tab or the top bar's path, read the top bar's **grey box** (RULES §3). No underlines anywhere.

The one place to build Settings from (CLAUDE.md "Definition of done"). **Final, 2 Dec 2026:** the owner's Settings
review (26–27 Nov, four rounds, plus 2 Dec) is finished and approved. **Mock-ups: `docs/design/proposals/settings-v3/tv/`
(newest of each; Drive "2026-11-26 Settings round 1–4")** — `01`, `02`, `03`, `04`, `05b` v2, `05c`, `06`, `07`, `08`,
`09`, `10`, `11a`, `11b`, `12` v2, `13` v2, `14`, `14b`, `15`, `16` v5, `18`, `18b`, `19`, `19b`. Dropped: `05`, `11`,
`17`. Older `settings-v2` pictures are history.

**How to read this sheet:** the "Review 26 Nov" section below holds every decision of the review and **wins over the
tab-by-tab lists after it** where they differ; the lists give every row, the review changes them. RULES.md wins over
both where newer (§8 steppers with arrows always shown, §9 every language a flag, §16 fade bands in menus, §18b Trakt
sign-in never starts tracking). Look for new videos (Library) is in; Advanced is gone (see the review's 2 Dec note).

## Review 26 Nov (owner; mock-ups `settings-v3/tv/01`–`19`, Drive "2026-11-26 Settings round 1–4")
Drawn on today's rules (top bar, speckle, Files-style tabs with the underline, steppers for three or more choices).
Rounds: 1 Playback, Audio (`01`–`02`) · 2 Subtitles (`03`–`06`) · 3 Library, Services (`07`–`11`) · 4 System, About
(`12`–`19`). **New, proposed by Claude, to approve or park:** Playback › Start a little earlier (rewind on resume);
Subtitles › Subtitles for the hard of hearing (SDH: Prefer · Avoid · Either); Library › Hide spoilers; Trakt panel's
Sync now. Look for new videos (approved 26 Nov) is drawn on Library. Notes go here, round by round.
**Round 1, Playback and Audio (owner, 27 Nov): approved as drawn** (`01`, `02`): Start a little earlier kept (Off ·
5 · 10 · 30 s, default 5); Skipping keeps four choices in Settings (Off · Show button · Skip · Skip when
binge-watching); steppers as drawn. **Flags (owner, 27 Nov):** every language in every list (audio, subtitles,
interface, Details, downloads, the player's track lists) has its own flag; a coding check fails the build if any
language falls back to the plain globe. RULES §9 updated. The neutral mark is redesigned (see RULES §9).
**Round 2, Subtitles (owner, 27 Nov): approved with:** **Show subtitles on by default** (out of the box). **No
OpenSubtitles panel when signed out:** OK on the row ("Not signed in ›") opens the sign-in page straight away
(`05b` v2): one line "A free account downloads 20 subtitles a day.", Username, Password, Sign in, then the QR code
with "No account yet? Scan to make a free one at opensubtitles.com, then sign in here."; frame `05` is dropped.
Signed in (`05c`), languages (`04`) and Font (`06`) as drawn.
**Round 3, Library and Services (owner, 27 Nov):**
- **Every warning where something is lost** (Clear viewing history, Remove Supernova's data from Trakt, Clear
  diagnostics, Restore this backup) shows "This can't be undone." beside the focused Clear / Remove / Restore button,
  as the delete warning does (RULES §7b). Keep it is focused first.
- **"On Trakt too"** appears in Clear viewing history only when signed in to Trakt.
  Built in 0.160.5 as one shared warning (R284; `LossWarning`), used by Clear viewing history, Clear diagnostics and
  Remove Supernova's data from Trakt. The last one signs out and forgets what Trakt told Supernova; the history on
  Trakt stays, because Trakt doesn't say which app sent what (R287, the owner decides: #119).
- **Your services** uses each service's real logo (the mock-up's lettered tiles are stand-ins).
- **Trakt switches off by default (owner, 30 Nov; RULES §18b):** signing in never turns on Scrobble, Sync resume points
  or Sync your library; the user turns each on here.
- **Trakt is a page, not a panel** (as OpenSubtitles): OK on the Trakt row opens "Services › Trakt". Signed out: Trakt
  signs in on another device (Trakt's own TV sign-in): the page shows "Go to trakt.tv/activate and enter" with the
  code large, a QR code that opens that page with the code filled in (it also lets a new user join), and the page
  turns into the signed-in page by itself once done. Signed in: account name, last synced, what Trakt holds (films
  and episodes watched, lists, ratings), **Sync now**, Change account, Sign out; room to show more later.
- Hide spoilers and the rest as drawn (`07`–`10`). **Trakt page approved (owner, 27 Nov): `11a` signed out, `11b`
  signed in** (frame `11`, the panel, is dropped); to be tuned once the owner signs in with real data.
**Round 4, System and About (owner, 27 Nov), redrawn `12`, `13`, `18`, `18b`, `19`, `19b`:**
- Steppers show ‹ › at rest too (RULES §8 changed, app-wide).
- **Back up automatically** (new, owner): Off · Every day · Every week (default) · Every month; keeps the last five
  automatic backups, never removes ones you made yourself. A new install makes its first after a day (#425).
- **What to back up › Choose:** taller rows, each with a line on what it holds. **Connections are backed up without
  usernames or passwords** (owner): after a restore each connection asks for its sign-in once.
- **Backups folder ›** opens Supernova's folder picker (RULES §7b): "Choose a folder for backups", Current marked,
  Use this folder · Open, New folder; default Download › Supernova › Backups.
- **Restore ›** (owner, 27 Nov: say where backups go) lists every backup found in the backups folder, newest first, including one copied there by hand (a
  fresh install sees it once Android's access to the folder is granted, asked the first time). OK → In This Backup
  (`14b`) → Restore this backup (warning, "This can't be undone." beside the focused button) → progress in the Restore
  row → Restart now (`15`). The list ends with a plain line: "Backups from another device: copy them into Download ›
  Supernova › Backups and they appear here." With none yet: "No backups yet. Back up now, or copy one from another
  device into Download › Supernova › Backups." (the folder named as it is set). What to back up `13` v2 approved.
- **3 Dec (owner):** Back up automatically and Also translate other languages are built in the 0.158 run; Subtitles
  for the hard of hearing and Hide spoilers were parked until after 0.160; **both built in 0.160.2** (owner, 21 Dec):
  Subtitles › When To Show, last row; Library › Your Library, last row (RULES §9 has what they do).
- About uses the official Supernova mark (RULES §21). **All four Settings rounds approved (owner, 27 Nov).**
- **No Advanced section (owner, 2 Dec):** its settings move to the tab they belong to. Homes (Claude's, approved by the owner 2 Dec): **Playback ›
  Picture:** Projector mode, Force software decoding, Video decoder, Max I-frame size. **Playback › Streaming** (new
  section): Stream buffer, Parser synchronisation. **Stream buffer shows to everyone; Parser synchronisation stays
  behind NOVA's hidden unlock (owner, 3 Dec; J53; mock-up `settings-v3/tv/20-playback-streaming`, approved 3 Dec; built in 0.158.23).** Stream buffer is a stepper (NOVA's typed MB box replaced): **Standard (24 MB,
  default) · Large (48 MB) · Extra large (96 MB)**; no larger, as playback memory already runs near its budget (owner,
  3 Dec). **Audio › Sound:** Audio interface, Sound when speed changes, Stereo
  downmix, Automatic audio delay. Each keeps its one-line explanation; owner to confirm the homes.
- **About (owner, 27 Nov; `16` v3):** two small buttons under the version line, **Services ›** and **Open-source
  licences ›** (no "More" section at the foot); What's New below. OK on a button opens its list floating beside the
  page, the button still focused behind it (`18`, `19`); OK on an item opens its pop-up a step down and left in front
  of the list (`18b`, `19b`); Back steps back.
- **What's New in two columns (owner, 27 Nov; `16` v4; replaces the notes pop-up `17`):** versions on the left (about
  a third of the width), every version back to 0.135 in one scrolling list (no All versions row); the right side shows
  the focused version's notes, the newest when the tab opens, changing as focus moves down the list. Right moves into
  the notes (read-only: Down / Up scroll; the up and down arrows in the right margin, the up one faint while at
  the top, `16` v5); Left returns to the version.

## Whole page
- A full page with tabs, like Files: no tiles, no panel. **Seven tabs:** Playback · Audio · Subtitles · Library ·
  Services · System · About. Settings is a tool: it opens on OK in the top bar, on Playback (or the tab last used
  while the app stays open).
- Side margin on the top bar's edges (RULES §1). Section headings with icons, 26 px below / 64 px above (RULES §5).
  Every row: icon, name, one plain second line, the control on the right, everything on the row's centre line.
- Controls (RULES §8): **switch** for on/off; **chips** inline for two choices; **more than two: one value stepped with Left / Right** (RULES §8, owner 21 Nov; replaces chips for up to five); **›**
  only on rows that open a list, panel or page, with the current value before it; **actions** show their verb as
  plain text (Clear, Send, Fetch, Save, Back up now), progress and "Done · …" appear in the row itself, with Stop
  while running; a warning only where something is lost (Supernova's own delete warning).
- Lists open as the **shared choice list** floating on the right (RULES §9), the page still in view; typing uses the
  one keyboard beside the panel (RULES §15); folders use the one folder picker (RULES §7b), never Android's.
- Every tab fits its rows top to bottom; long tabs scroll with the arrows in the right margin (RULES §16).

## Playback (`04-v2-playback`)
- **General:** Hide controls when paused (switch) · Seek preview, stepped Off · Chapter pictures · Video
  frames (RULES §19, 21 Nov; replaces the mock-up's Experimental switch) · Open videos in another player (switch; when on, Play shows Supernova's **Play With** list, `08`).
- **Resume:** When a video was started (Ask · Resume · Start over) · Remember where you stopped (switch; on this device
  and network files, one setting).
- **Skipping:** Look up skip times online (switch: TheIntroDB and IntroDB, when the file doesn't mark its parts) ·
  Intro · Recap · Preview · Outro · Credits, each **Off · Show button · Skip · Skip when binge-watching**.
- **Picture:** **Match the video's frame rate** (switch; help line "The TV changes to each film's frame rate, so camera pans
  don't judder"; approved by the owner 25 Dec, #287; replaces "Automatic refresh rate (Off · Match the video)", which still opened NOVA's
  list) · Dolby Vision (Automatic · Always · Off).

## Audio (`02-audio`)
- **Language:** Preferred audio language (› choice list, flags) · Prefer the original language (switch).
- **Sound:** Surround sound (Automatic · Passthrough · PCM · Stereo; passthrough merged in) · Virtual surround
  (switch) · Audio decoder (Automatic · Hardware · Software).

## Subtitles (`09-b2-subtitles`)
- **When To Show:** Show subtitles · Full subtitles when the audio is in your language (on by default) · Also
  translate other languages **Experimental** (on by default).
- **Languages:** Preferred subtitle language (› one) · Languages to search online (› several).
- **Downloading:** OpenSubtitles (› panel: signed out = one line, Sign in, QR code to create a free account; signed in
  = account, downloads left today, Change account, Sign out (which also ends the sign-in at OpenSubtitles, and forgets
  the name, the password and the figures here, R354); sign-in = username and password with the keyboard beside,
  show/hide eye; `06`–`08`) · Find subtitles when none are included (switch) · Have subtitles ready (switch: fetched
  while a video prepares, and for the next two episodes).
- **Default Appearance** (the same rows as the player's Subtitle Appearance, one for one; Playback Settings' "For
  This Series" saves per show): Text size (Small · Medium · Large · Extra large) · Text colour (colour dots) ·
  Vertical position (− value +) · Outline (switch) · Background (switch) · Background opacity (25 · 50 · 75 · 100%) ·
  Font (› list, previewed) · Custom fonts folder (› Supernova's own folder picker, as for backups; never Android's) · Use the black bars (switch) · Text encoding (›
  Automatic, then by language with flags).

## Library (`14-b3-library`)
- **Your Library:** Ignore "The" and "A" when sorting (switch; sort titles rebuild by themselves) · Make thumbnails for
  network videos (switch).
- **Details:** Find details automatically · Details language (›) · Use .nfo files · Write .nfo files for new titles
  (switches) · Write .nfo files for the whole library (action: "Writing 412 of 1,000 · Stop", then "Done · 1,000
  written").
- **Home Hero:** Recently added · Trending on Trakt · Popular on Trakt · Because you watched (switches; at least one
  stays on: the last one can't be turned off) · Change every (8 s · 12 s · 20 s); titles you've started leave the hero.
- **Viewing History:** Keep viewing history (switch) · Clear viewing history (action, Clear: a warning with
  Supernova / Trakt switches; library and files kept).
  **Search history (owner, 25 Nov):** Keep search history (switch, on; off records nothing, hides Search's Recent
  searches and clears it) · Clear search history (Clear; "Done · cleared").

## Services (`15-b3-services`)
- **Where To Watch:** Show where to watch (switch; off removes every streaming feature, RULES §18) · Country (› list
  with flags; default from the device's region) · Your services (› the ordered list, `22` / `26` left: hint above
  Selected "Your first choice goes at the top. Press OK on a ticked service to move it.", Selected in your order with
  the move gesture, then All; colour logos).
- **Trakt:** Trakt (› sign in / signed in as …) · Scrobble while watching · Sync resume points · Sync your library to
  Trakt (switches) · Send everything to Trakt again (Send) · Fetch everything from Trakt again (Fetch) · Remove
  Supernova's data from Trakt (Remove, with warning).
- **Requests** (#363, `discover-request-v1/tv/10`): Seerr (› its panel: Address · API key · Test · Request as · Ask before
  requesting · Disconnect, which asks first) · Titles not in your library in Search · Discover on Search · Missing
  episodes and seasons · Missing films in a collection (switches, on; "Connect Seerr first" until it is).
- **Coming to your library:** Row on Home (switch, on) · How far ahead (3 · 7 · 14 · 30 days, default 7).
- **Sonarr and Radarr** (`ideas-v1/tv/06`): Sonarr ›, Radarr › (the same panel without users) · When I remove a title (Stop
  looking for it · Nothing · Ask) · Space Saver (At the end · In Library Care only · Off) · Remove watched titles by
  themselves (Never, the default · 7 · 30 · 90 days; in no backup).
- **Ratings:** OMDb ratings key (› typed with the keyboard, never shown in full; "Key saved"). Then the plain line
  "Streaming availability from JustWatch", nothing to press.

## System (`17-b3-system`)
- **General:** ~~Interface language (›)~~ taken out (owner, 1 Jan 2027, #396), with its leftover translations: nearly
  every word of Supernova is English whichever was chosen. Audio and subtitle languages stay as they are.
- **Backup:** What to back up (Everything · Settings only · Choose; Choose opens the six groups, `18` left: Settings ·
  Home rows and library pages · Viewing history · Fixed matches and hidden titles · Connections · Subtitle fonts) ·
  Backups folder (› Change: folder picker) · Back up now (action, progress and Stop in the row) · Restore (› "3
  backups": the list → In This Backup → Restore this backup, asks first → progress in the Restore row → **Restart
  now** when done, `18` right, `23`).
- **Diagnostics:** Diagnostic logging (switch) · Keep diagnostics for (1 · 2 · 4 weeks; default 2) · Save a diagnostic report (Save; "Done · saved at 23:51 · never includes passwords") · Clear diagnostics · Test streaming links (R154, #275: the services chosen under Where to Watch, each with its logo and a long-running title; with none chosen, a notice says to choose them first; choosing one opens it through the normal hand-off and the report records the route)
  (Clear, asks first).
- **Advanced: removed (owner, 2 Dec);** its rows move to Playback › Picture, Playback › Streaming and Audio › Sound
  (see the review's 2 Dec note).

## System › Screensaver (redrawn 22 Dec; approved for building 22 Dec)
The Supernova screensaver (approved design `settings/16`–`17`, parked 5 Nov) redrawn on today's rules:
`screensaver-v2/tv/01`–`02` (Drive "2026-12-22 Supernova screensaver v2"). Appearance is gone, so its rows sit in
**System** as a **Screensaver** group after General: **Supernova screensaver** ("Your library's pictures when the TV
is idle; choose it in Android's settings") with **Open Android settings ›** (opens Android's own screensaver chooser;
not ours to draw) · **Shows** ‹Films · TV shows · Both› · **Change picture every** ‹10 · 20 · 30 s› · **Show the title
and clock** (switch, on). The screensaver (`02`): one library backdrop at a time, slow drift and cross-fade, the
title's logo (or name) and facts small at bottom left, the clock at bottom right; any key ends it. Built 22 Dec 2026 on
`claude/features-0161` (0.161): `leanback/screensaver/`; choices made while building in
`docs/0.161/JUDGEMENT_CALLS_0161.md`.

## Library › Shield Home Screen (22 Dec)
`home-screen-rows-v1/tv/01`: four rows after Home Hero (HOME_SCREEN_ROWS.md). With the main switch off the rows below
stay listed, quiet, and say "Turn on Supernova on the home screen first". Built 22 Dec 2026 on `claude/features-0161`.

## About (`24-b4-about`, `25`, `27`)
- Header: "Supernova 0.158.x" and "Built <date> · based on NOVA 6.6.x · Android TV <n>" (no App information row).
- **Replaced 11 Dec (P120): the About page is two columns, `about-redesign/tv/05`–`09`, refined `10`, `11`; all approved 11 Dec.** The
  lines below are history.
- **Two columns (owner, 11 Dec; P120):** under the header, the left third holds This version (What's New in 0.158.x,
  Earlier versions) and Credits (Services, Open-source licences); the right two-thirds shows the chosen one. No pop-ups:
  everything opens in the right column. Moving down the left column shows each one on the right; Right goes into it.
- **What's New (`05`):** the version, its date and one summary line, then its notes **grouped by page**, each group
  with its icon: Home · Library pages · Files · Search · Details · Player · Preparing playback · Settings · General
  (the app as a whole). Only groups with notes show. Earlier versions (`06`): the same, version after version, back to
  0.133 (P119).
- **Services (`10`):** one row per service with its **official logo in white, line-icon style** (not full colour, an
  exception to RULES §13 for this list), name and what it supplies. The focused row opens in place: what it supplies,
  any required wording (TMDB's notice), its site and a QR code to it. Moving on closes it and opens the next; one QR
  code on screen at a time (RULES §20). Services with no official mark in a single colour get a white mark traced
  from their logo.
- **Open-source licences (`11`):** one row per component: name, what it does, licence. The focused row opens in place
  with **Read the licence** and "Source <site>" below it (two lines, owner 11 Dec), and a QR code to the project's
  official site (QR codes here 128 px at 1080p, 15% smaller than before). Read the
  licence fills the right column with the text (`09`), Back to the list on top.
- **Old wording, replaced:** What's New: the last five versions (number, date) and **All versions** (back to 0.135); OK opens a pop-up like
  Full description, one change per line (from `assets/foundation/release-history.json`).
- **More:** Credits (› a floating list of every service and component; each service opens a pop-up with what it
  supplies, any required wording and a QR code to its site) · Open-source licences (› a floating grouped list of the
  components, name and licence type, search row; OK opens a pop-up with a 170 px QR code to that licence's text; one QR
  code on screen at a time, RULES §20).

- **Look for new videos (owner, 26 Nov; to draw at the Settings review):** a row under Your Library: Every 3 hours ·
  6 hours (default) · 12 hours · Daily · Only when I ask (five choices: stepper, RULES §8). Sets the background scan
  and the "opened after longer than this" check in BRIEF_0158_C D14; plugging in a drive and the Scan buttons always
  scan, whatever the choice.

## Settings review 12 Dec (owner approved; `REVIEW_0158_25.md` › Page 6, mock-ups `settings-0158-25/tv/01`–`03`)
These win over anything older on this sheet.
- **Tab row** about 48 px under the top bar, **identical to Files' to the pixel** (RULES §4: height, word and icon
  sizes, boxes, gaps). **Line under it (owner, 12 Dec):** the library toolbar line (LIBRARY.md, `LiftedPenLine`): margin to margin, white at 35%, about 2 px in the middle,
  thinning and fading out towards both ends like a lifted pen, exactly as on the
  library pages and Details; not a flat line (the mock-ups `tv/01`–`03` draw it flat: build to this line). **Switches on a focused row:** on = black track, white knob;
  off = light grey track, white knob (RULES §3).
- **Headings in sentence case:** When to show, Default appearance, Where to watch, Your library, Home hero, Viewing
  history. Every heading and row has its own icon (RULES §10; R141).
- **Default appearance** uses the standard Settings row: icon, name, second line without a full stop, value on the
  centre line, white focus fill; Outline and Background are switches (`tv/03`). Font shows "Default" when none is set.
- **Rows that can't be used** say why in plain words, no full stop: "Sign in to Trakt first", "Needs an amplifier that
  decodes surround" (R140); never "Unavailable for the current device or account configuration".
- **Choice lists:** a flag on every language and country (R129, R131); searches read "Search languages", "Search
  countries", "Search services". Your services: colour logos, no Done row (ticking saves; Back closes).
- **Trakt › (signed out)** opens a **pop-up** over the blurred page (`tv/01`): heading, one line, the code, a QR code,
  a status line and **New code** (focused, works). A code that runs out says so and dims. On sign-in it closes by
  itself with "Signed in to Trakt as …"; Back closes it.
- **JustWatch:** "Streaming availability from JustWatch" with its logo under Where to watch, plain text, not focusable.
- **Interface language** (taken out, owner 1 Jan 2027, #396; history): native names capitalised; the first choice is **"Same as the TV"** with a TV icon.
- **What to back up:** "Choose ›" (it opens a menu); second line "Everything, settings only, or pick the parts".
  **Backups folder › Change** opens the one folder picker (RULES §7b).
- **About** (`tv/02`): our icon with no box round it; What's New and Earlier versions show a dot before each note;
  Earlier versions grouped by page with icons, like What's New (notes with no page under General). QR codes drawn
  off the main thread, once, only the focused row's (R143).
- **Licences, 0.159.4 (owner, 19 Dec 2026):** only **Read the licence** takes focus, and Down goes from one licence's
  button to the next (R264); a long name ends in "…" with a gap before its description and scrolls while focused
  (R265); one plain line each, the technical notes in the opened card (R266); the text is reflowed, one block per
  paragraph (R263). "Based on NOVA …" is one value, set by each NOVA check (R267).
- **Licence text** (`tv/02` frame 3): fills the right column, reflowed to its full width, split into pages; no Back
  to the list button, only the quiet line "Back returns to the list · Up and Down scroll a page at a time"; Back or
  Left returns to the row.

## Newer than the pictures (apply these)
- **Reports always go to Download › Supernova › Diagnostics** (owner, 4 Dec; was Download › Supernova; no Reports folder row); **Backups folder** uses Supernova's folder
  picker with Android's grant once behind it (owner, 19 Nov).
- Skipping has **four** choices (owner, 13 Nov round 2), not the three drawn in `04`.
- Open videos in another player stays in **Playback › General** and opens Supernova's own Play With list.
- Network share options (SMB, discovery, SFTP; `26` right) live on **Files › Connections › Advanced**, not Settings.
- Gone from Settings: Appearance tab, Customise Home shortcut (Home has its own), Hide watched titles, Recreate sort
  titles, Use already scraped information, Show first (folded into Your services' order), Show all services, Automatic
  3D TV switch, Reset brightness, Enable playback speed, Issues Digest.
- Top bar, background, small-box shape, tab focus: as in the note at the top.

## Actions and where they lead

| Action | Leads to |
| --- | --- |
| OK on Settings in the top bar | Settings, Playback tab (or the last tab while the app stays open), focus on the tab |
| Left / Right on the tabs | Switches the tab at once; Down goes to that tab's first row |
| Up from a tab's first row | The open tab (RULES §4) |
| Left / Right on a chips row | Moves the choice; saved at once |
| OK on a switch row | Flips it; saved at once |
| OK on a › row | Its choice list, panel or folder picker floating on the right; Back closes it, focus back on the row |
| OK on an action (Send, Fetch, Clear, Save, Back up now, Write .nfo …) | Runs in the row with progress and Stop; "Done · …" after; warning first where data is lost |
| What to back up › Choose | The six groups with ticks, floating on the right |
| Restore › a backup | In This Backup → Restore this backup (warning) → progress in the Restore row → Restart now |
| OpenSubtitles / Trakt › | Their panel (sign in, account, sign out); OpenSubtitles' sign-in fields use the one keyboard; Trakt signed out opens the sign-in pop-up (code, QR, New code) |
| Trakt ends the sign-in, on any page but the player | A question box, "Trakt has signed you out": Sign in (focused) opens the sign-in pop-up, Not now closes it; at most every six hours (R333) |
| OMDb ratings key › | The key field with the keyboard beside; saved shows "Key saved", never the key |
| Down / Up in About's left column | Shows that item in the right column (P120) |
| Right, or OK, on an About item | Into the right column; the focused row opens in place (services, licences) |
| Read the licence | The licence text in the right column, a page at a time; Back or Left returns to the row |
| Back | From a panel to its row; from the rows to the open tab; from the tabs to the top bar |

## Never opens from Settings
The old Settings tiles and side panels (`SettingsLayout`'s grid), Android's preference screens, Android's folder
picker, Android's "Open with" chooser, Android's on-screen keyboard, the Issues Digest, NOVA's
old About and licence screens. Add them to the no-old-screens test.

## Changed in 0.162.1
- **Subtitles › the sample** is in the chosen font, and in the player's own usual font while none is chosen.
- **System › Network options:** the newer SFTP and SMB methods show as on until switched off, which is how the file
  library reads them.

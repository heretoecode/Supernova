# Parked

Everything parked: ideas and decisions not assigned to any version (the roadmap's **Parked** column). When the owner
says "park that", it goes here. When something the owner raises matches a parked idea (e.g. colour changes → Themes,
another person's history → Profiles), it is added to that idea's notes here, so each idea builds up over time.
Check this list when planning each release.
Gathered 4 Nov 2026 from this session and the older registers (`docs/Future Development/`, `docs/design/PARKED_FUTURE.md`,
`docs/archive/early-planning/project-decisions/POST_0139_NON_MAINTENANCE_FEATURE_BACKLOG.md`, `docs/design/CODEX_WORK_QUEUE_2026-10-27.md`).
Items already built or scheduled are left out (see the bottom of this file).

## The signed download named after its version (owner, 24 Dec 2026) — parked

The signed APK downloads as `supernova-0157-signed-qa.zip` for every version, because the artifact is named after
the signing workflow set up in 0.157 (`.github/workflows/supernova-0157-qa.yml`, `upload-artifact` name). The APK
inside is named correctly (`Supernova_0.161.1.apk`). Fix: name the artifact after the version (e.g.
`Supernova_0.161.1_signed`). A change to the signing workflow, so make it outside a run that is signing.

## Telling NOVA about faults in its code (owner, 24 Dec 2026) — parked until the deep audit ends

Several deep-audit faults sit in code Supernova inherited from NOVA Video Player, not code written here: deleting a
video takes other videos' subtitles (R390, #224), `#` or `?` in a name deleting a folder beside it (R391, #225), `*`
and `?` as wildcards over the older SFTP method (R392, #226), and probably the scanner deleting a `poster.jpg` beside a
film (R405, #239). The usual open-source courtesy is to report such faults upstream (an issue with what happens and how
to reproduce it, perhaps with the fix).
**When the audit is done:** Claude lists every finding in NOVA-origin code; the next NOVA catch-up checks each against
NOVA's current code (it may be fixed there, or the fault may be in Supernova's own changes); Claude drafts one short
report per fault, with made-up names and nothing from the owner's setup. Reports would go from the owner's GitHub
account, so **the owner decides which to send**; Claude posts nothing upstream itself.

## Saved passwords (R194, checked 15 Dec 2026) — fix in 0.159.1 (owner approved)
- SMB / FTP / SFTP passwords live in `credentials_db` (NetworkCredentialsDatabase, from NOVA's FileCoreLibrary),
  scrambled with Blowfish and a fixed key that is printed in NOVA's public source: anyone with the file can read
  them. The app sets no `allowBackup` rule, so Android's own backup may copy that file off the device (Supernova's
  own backups already leave it out). Put.io's token, by contrast, is properly locked with the Android Keystore.
- Fix: encrypt with a key in the Android Keystore; no moving old passwords over (owner, 15 Dec: re-entering a
  login is fine), old entries simply dropped and asked for again; exclude `credentials_db` from Android backup (or turn Android backup off: Supernova has its own).
  Tests: no readable password in the database; no old-format entry kept; backup rules exclude it.

## Google's developer verification for sideloaded apps (owner, 15 Dec 2026) — parked, MUST look into before 2027
- Google now requires apps on certified Android devices (TV boxes with Google built in, likely the Shield) to come
  from a developer registered and verified with Google, wherever the APK comes from (file manager, Obtainium,
  Downloader). Live since 30 Sep 2026 in four countries only; a worldwide rollout is expected in 2027 (reports
  differ). Reported escape hatches: installs over ADB exempt; an "advanced user" route (developer options,
  warnings, restart, a one-time 24-hour wait). Campaign against it: Keep Android Open.
- For Supernova: the owner (as developer) registering and tying `app.supernova.player` and its signing certificate
  to the account is the tidy answer; Google is said to offer a free limited-distribution option for hobbyists
  (not yet checked on Google's own pages). Registration asks for identity: owner's decision.
- Before deciding: read Google's official developer verification page and FAQ (this session's network could not
  reach them), confirm whether the Shield is covered and the dates. Raise it when planning each version until done.
- Related: updates through Obtainium (one press of Install per update) needs each signed APK published as a
  GitHub Release (owner's yes needed); an in-app "Check for updates" is parked until after 0.160.

## Signed APKs straight to Google Drive (owner, 11 Dec 2026) — parked, owner to set up
- The signing workflow already has the step (`.github/delivery/drive_upload.py`); it skips with "not configured"
  because three repository secrets are missing: `GDRIVE_CLIENT_ID`, `GDRIVE_CLIENT_SECRET`, `GDRIVE_REFRESH_TOKEN`
  (a Google Cloud OAuth client with the narrow `drive.file` scope). About 15 minutes for the owner, guided one step
  at a time; secrets go straight into GitHub's settings, never into chat.
- With `drive.file` it can only see what it made, so it creates its own "Supernova APKs" folder on the first upload;
  the owner drags that folder into Drive › Supernova › 1 APKs once, and later uploads still find it there.
- Saves downloading the APK to the phone and sending it on to the Shield. Same as FD-032 below.

## Release notes, properly (owner, 14 Nov 2026) — to discuss
- 0.156's notes are two vague lines. Rethink how notes are written and shown, and whether to rewrite older
  versions' notes from their records. 0.157's own notes will already be written properly.

## Supernova's own TMDB key (owner, 14 Nov 2026)
- Supernova still uses NOVA's built-in TMDB key. TMDB keys belong to one application, so Supernova needs its own
  before it is shared or public. Part of the "going public" checklist.

## Ratings without a personal OMDb key — added 4 Nov 2026
- **Decision (owner):** do not build an OMDb key into the app for now. Reception's IMDb, Rotten Tomatoes and
  Metacritic scores keep using the key typed into Settings (`omdb_api_key`, `metadata/OmdbSupplement.java`,
  900 lookups/day budget).
- TMDB "just works" because Supernova uses NOVA's own TMDB key shipped in the app
  (`aos-MediaLib/res/values/donottranslate.xml`).
- Agreed for 0.156: OMDb ratings are saved per title and refreshed at most weekly
  (`leanback/details/PreviewDetailsData.java`).
- **Options:** (1) one key built in at build time from a GitHub secret, so ratings need no user action (free tier
  1,000/day, paid tier more; a key inside an APK can be extracted); (2) MDBList (adds Letterboxd/Trakt; also a key);
  (3) keyless scores only (TMDB, Trakt) without IMDb/RT/Metacritic.
- **Revisit when:** Supernova is shared with anyone else, or the daily limit is reached.
- Notes: `docs/0.155/OWNER_NOTES.md` item 34, `docs/0.155/DATA_PROVIDERS.md`.

## Diagnostics privacy — added 4 Nov 2026
- Diagnostics record everything in full detail because the owner is the only user. Cut back (or make opt-in) before
  Supernova is ever shared. Notes: `docs/0.155/OWNER_NOTES.md` item 29, `docs/codex/BRIEF_0156_THUMBS_DIAGNOSTICS.md`.

## Parked by the owner, 5 Nov 2026 (to revisit soon)
- **Details page and its tabs** — redesign; owner wants to revisit in the near future.
- **Library statistics on each library page** — mainly the colouring (should it stay blue?), possibly the design;
  discuss together with the Details page.
- ~~GitHub cleanup~~ — **done by Claude on 5 Nov 2026** at the owner's request: `CLAUDE.md`, `AGENTS.md`, new README
  and PROJECT_STATUS, `docs/archive/`, and GitHub Issues #31–#102 (source in `docs/issues/`).

## When the next episode airs, on Details (owner, 25 Nov 2026) — moved to 0.158 (BRIEF_0158_B, DETAILS.md)
- Seen in Plozz: the hero of a running show says "New episode every Sunday". The owner likes Details telling you
  when the next episode airs. TMDB gives the next episode's air date (and the last one), so the weekday can be
  worked out. Already there: Details tab › Status "Returning · 2 seasons".
- Claude's suggestion: (1) the Status row gains the date: "Returning · S2 E4 on Sun 30 Nov"; (2) a small outlined
  label in the hero, only when an episode airs within the next 7 days ("New episode Sunday"; "New episode today"),
  same on Home's hero (one hero, RULES §14d); "every Sunday" only when the last three aired on that weekday; nothing
  for ended shows or unknown dates. Never a tagline (RULES §14). Place to be drawn; at the Details walk-through or
  when Details is next opened.

## Finer settings, after another player app (owner, 25 Nov 2026) — to discuss
- The owner uses **Plozz** (plozz.app; free, open-source player for Apple TV, iPhone, iPad; Plex, Jellyfin, Emby,
  Silo and network shares) and likes how finely its settings can be tuned compared with Supernova's. Read its docs
  (docs.plozz.app) on 25 Nov. Candidates for Supernova, to choose from at the Settings review (freedom to rethink):
  - **Playback:** rewind on resume (0–60 s, default 5); skip "after N seconds" as well as button / instantly, and
    skip rules per kind (movies / TV shows); hide controls: while playing / while playing or paused / never;
    version choice: ask every time / choose automatically / server's first, remembered per series; Up Next card on
    or off; which player tabs show (Chapters, Cast, Episodes, Continue Watching); default zoom (normal, crop black
    bars, crop, stretch, custom %) remembered per movie or series; manual audio and subtitle delay.
  - **Audio / subtitles:** preferred language Original / device / a language, optionally separate for movies and
    TV shows; prefer lossless audio; **two subtitle languages at once**; subtitles at the foot of the screen or of the
    picture, wrapped lines growing up / centre / down, move up out of the controls' way; ignore the file's
    positions, colours, bold and italic, and override ASS/SSA styling; forced, prefer SDH, only SDH.
  - **Home / pages:** **spoiler protection** (blur or replace unwatched episode pictures, hide their titles and
    descriptions, hide ratings until watched); Continue Watching card style and what OK does (play or open
    Details); hide watched titles in Recently Added and the hero; unwatched flag and episode count on posters; show
    age badges on or off; trailers off / server only / server + YouTube, Home autoplay muted, Details background
    (still / trailer / theme music with volume); rating sources and their order; **Circadian mode** (warms and dims
    the app at night, by sunset or set times).
  - **From the owner's screenshots (25 Nov):** Playback page groups Autoplay & Up Next (Autoplay next episode;
    Show Up Next card; "Time before the end: 30 sec", only when credits can't be detected) · Intros, credits & more
    (one switch, then Customize: Default behaviour, "Enable for" Movies / TV Shows switches, then Intros · Credits ·
    Recaps · Previews · **Commercials** each with its own behaviour; Use community markers) · Resuming playback (Ask
    to resume or start over; Rewind on resume 5 s, with the line "Media will resume 5 seconds earlier.").
  - Claude's view: take the handful that add real control without turning Settings into a cockpit; the rest stay
    here. Plozz's way of splitting settings into an "everyone" level and per-title memory matches our For This
    Series.

## From this session (4 Nov 2026)
- **Discovery in Search** — owner: "maybe in the future but not for now". Search stays library-only in 0.156
  (`docs/0.155/OWNER_NOTES.md` item 20).
  **Added 25 Nov 2026 (owner's saved notes): request through Seerr.** Search shows titles not in the library too
  (from TMDB), clearly apart from library titles; those get a **Request** button that sends the request to the
  owner's own Seerr server, which passes it to Sonarr / Radarr; the title later appears in the library by itself. A
  setting turns it on and off. Claude's view: a good fit, as a switch that is off by default (it deliberately bends
  RULES §18 "the library is the key"); a third Search section after In your library and the Stream groups, its pill
  showing Seerr's state (Request · Requested · Downloading · Available); Settings › Services gets a Seerr row
  (address, API key typed with the one keyboard, Test). Seerr is the merged Overseerr / Jellyseerr; its API takes a
  TMDB id. Could later reach More Like This and Details. Polish phase: design after the current page reviews.
  **Plozz already does this** (docs.plozz.app/media-requests, /library, /discover; read 25 Nov): Search shows a "Not
  in Your Library" section with Request; states Pending approval · Requested · Requested · Unreleased · Downloading
  · Available; "Request Seasons" for missing seasons of a show in the library; a Discover page (Trending, Popular,
  Upcoming) with an "Available now" filter; sign-in with a Seerr account or the media server's account, or an
  admin API key with "Request as" a restricted user. A good model to follow.
  **Owner, 30 Nov (after using Seerr through Copola on the iPad): how deep to go.** Three places, all only when Seerr
  is set up (off by default): (1) **Search:** titles not in the library, with Request. (2) **TV gaps:** a show with
  some episodes (e.g. Dexter: Resurrection S1 E1–E3) offers the rest: Details › Episodes shows the missing episodes
  and seasons greyed "Not in your library" with **Request season**; Seerr requests whole seasons (Sonarr then fetches
  only what's missing), so "request the rest of Season 1" is a season request. (3) **Film collections:** TMDB groups
  films into collections (The Terminator Collection); Details of a film in one gets an **In this collection** row
  (owned films open their Details, missing ones carry Request), probably first on More Like This. Every Request shows
  Seerr's state in its pill (Request · Requested · Pending approval · Downloading · Available). Claude's view: all
  three are worth it and share one Request button and one state pill; build in that order. Parked until the owner
  lifts the hold on new features; design (mock-ups) first.
- **Jellyfin and the *arr apps (owner, 30 Nov; the owner's server also runs Jellyfin, Sonarr, Radarr and Bazarr):**
  ideas for later, parked (owner, 30 Nov: Jellyfin is there only because Seerr needs it, not used for watching, so
  Jellyfin ideas are low priority): watched state shared with Jellyfin; Jellyfin as a source; deleting through Sonarr / Radarr
  (so a monitored title isn't fetched again after a delete from Supernova). Seerr requests above.
- **[Decided 1 Jan 2027 (owner), after the mock-ups `proposals/ideas-v1`]** Approved and in 0.163.1: Space saver,
  telling Radarr / Sonarr on removal, Rate it when it ends, Night mode and clearer dialogue, your own library pages,
  subtitle presets (`pages/ARR_SPACE_NIGHT.md`). **No:** picture in picture (stays out), background themes. **Left for
  now:** in-app updates. **Parked:** content warnings (wanted; waiting for a reliable source, FD-028). **Left out:**
  Jellyfin (watched state, source) and anime metadata (AniList).
- **Five ideas from Claude (30 Nov, owner: park all, discuss later):**
  1. **Coming to your library:** a Home row from Sonarr's calendar ("Dexter: Resurrection S1 E4 · Sunday"); the card
     turns real when the episode arrives (P40 rule).
  2. **Arriving now:** titles requested (Seerr) shown on their way with a progress pie from Sonarr / Radarr's queue,
     appearing properly once ready.
  3. **Space saver:** after watching, offer to remove (or remove after a set number of days) and tell Sonarr / Radarr
     to stop monitoring it; Your Library shows the server's space used against its quota.
  4. **Night mode / clearer dialogue:** a player setting that evens out loud and quiet sound.
  5. **Rate it when it ends:** a small star rating as the credits start, sent to Trakt; improves Trakt's picks and
     Because you watched.
  1–3 build on Seerr / Sonarr / Radarr (with the Seerr requests); 4 and 5 stand alone.
- **[Now on the roadmap, 12 Dec: "Supernova on the Shield's home screen", with users and tags]** **Continue Watching on the Shield's home screen (NOVA 6.6.9 #2042; owner, 2 Dec: held back):** Supernova's
  in-progress titles and next episodes in the Shield's own Continue Watching row. To build with users and tags (per
  user), on our own design.
- **[Moved to the next refinement build, 4 Dec: RULES §24, DIAGNOSTICS_0158_18 G11]** **Mark this moment (30 Nov, left out for now):** hold Play/Pause about two seconds to drop a marker (time, page,
  focus) into the diagnostics, with a brief "Marked" notice. The Shield locks the Menu button.
- **Rectangular QR codes** — not used because most phone cameras can't read them; square kept (item 32).

## Parked ideas from the older registers
| ID | Idea | Where it stands |
|---|---|---|
| FD-004 | Shield Home / Android TV launcher channels (rows on the Shield home screen) | On the roadmap (owner, 12 Dec): "Supernova on the Shield's home screen", with users and tags |
| FD-011 | Profiles (separate history, Continue Watching, settings per person) | Parked; discussion below (15 Nov) |
| FD-013 | Discovery / Coming Soon page | Parked; Home must not become advertising |
| FD-016 | Person pages (cast and crew filmographies) | Parked |
| FD-017 | More than one custom Library Page | Parked; check the current limit when revisiting. Owner 15 Nov: maybe a fourth page one day; dropping "SUPERNOVA" from the top bar makes room |
| FD-018 | Anime-specific metadata and seasons | Concept only |
| FD-020 | Subtitle presets (saved appearance sets) | Concept only |
| FD-021 | Playback intelligence (smarter version/track choices) | Concept only; per-series audio/subtitle memory is in 0.156 (in principle) |
| FD-022 | Expanded ratings | Partly built (OMDb with the owner's key) — see the OMDb entry above |
| FD-023 | Trakt community reviews and social features | Concept only |
| FD-024 | AI features (matching, recommendations, natural-language search) | Concept only; cost and privacy concerns |
| FD-025 | Personalisation (layouts, themes) | Concept only; note Accent & Colour was removed in the Settings review |
| FD-026 | Other integrations (more metadata/media services) | Concept only; avoid duplicating current providers |
| FD-027 | Downloads (copy WebDAV files to the Shield) | Parked |
| FD-028 | Detailed content warnings at playback start | Parked; no reliable source found (TMDB descriptors empty). Search of 1 Jan 2027: DoesTheDogDie (API v3, key from a free account, the owner's own key in Services like OMDb; crowd-sourced, check the match by TMDB/IMDb id) is the practical option; Common Sense Media (0–5 per category, partners only); IMDb Parents Guide (licensed, add-on to a paid IMDb package); BBFC, IFCO and Australia's board publish advice per title but offer no open feed (BBFC by agreement and fee); TMDB descriptors only US TV letters (D, L, S, V) |
| FD-032 | Fully automatic Google Drive release publishing | Parked; today the signed APK is a GitHub artifact because Drive secrets aren't set |
| — | Less manual GitHub work at the end of Codex sessions | Parked by the owner (workflow/permission automation) |

## Closed by the owner, 5 Nov 2026
- Smart Collections — not wanted (custom Library Pages cover it). Issue #94.
- Put.io improvements — already built and working. Issue #95.
- Where to Watch opening the service — already works; the "paused" code comment was out of date. Issue #102.

## Moved out of "parked" (built or scheduled)
- Seek thumbnails (FD-019) — experimental in 0.156. Library Health (FD-015) — built. Network & Files and Settings
  redesigns, playback HUD (FD-002/005/006) — built or in 0.156. Broader screen audits (FD-029) — done through the
  0.154–0.156 reviews. Age rating overlay (FD-001) — built.

## Exploring (owner, 5 Nov 2026) — not tied to any version, may not happen
- **Pages without a panel:** what pages look like with no panel, the charcoal (#16181C) filling the whole page and
  the content using the full width. Mock-ups `docs/design/proposals/no-panel/01` (Library Health, panel removed)
  and `02` (Library Health using the full page: bigger header and text, tall rows). Just a look for now.
  `03` Home, `04` Settings › Playback, `05` Movies library, `06` Movies with the approved stats row, `07` Network &
  Files landing, all on the
  charcoal with no panel.
  Real renders (5 Nov, background swapped only, panels kept): Home and Movies on Space Black and on charcoal, by
  `preview-renders.yml` with `"variants": ["normal", "charcoal"]`. Owner: Movies, TV Shows and custom pages share
  one design, so only one library page needs designing.
  Network & Files shade options (real renders, 5 Nov): owner prefers option 2 (page #16181C, tiles #22252B) and
  option 3 (page #0E1013, tiles #1C1F24), and asked for stronger outlines on unfocused tiles: rendered at 2 px
  28% and 2 px 40% white. Waiting for the owner's pick.
- **Network & Files as one page with tabs** (owner idea, 5 Nov; not tied to any version, separate from 0.156/0.157):
  no landing tiles and no panels. Tabs under the top bar: Local Storage · Network Shares (Add connection button) ·
  Library (Scan now, scanning, recent scans, Library Health). Opens on the last tab used; first visit Local
  Storage. Folders open below the tabs with a breadcrumb, keeping Grid/List, Sort, Videos only/All files and the
  inline actions; no "Recently added" (owner). Network Shares holds saved connections (Open, Edit, Test, Remove)
  and Add connection, which opens in the same tab. Mock-ups `docs/design/proposals/network-files-tabs/01`–`09`.
  v3 (owner notes 6 Nov): tabs in a tray with a line under the tab row; a summary per tab at the right of the tab
  row; one status column on every row (In library · Excluded · Not added; Reachable · Not reachable) that stays put
  when the row is focused, with the row's buttons after it; grid uses the Home row card (16:9, title and year
  inside on a shade, state chip top right); Add a connection is the last row of Your connections, not a corner
  button, because it opens a page, not a pop-up.
  v4 (owner notes 6 Nov): everything larger now the panel is gone; status pills are plain text in an outline
  (no colour dots, no strike-through), the same for library state and reachability, in a fixed column between the
  names (long names are shortened) and the buttons; grid folders show a mosaic of the artwork inside (plain card if
  none), library files their artwork, other files a still from the video where one can be made; Add a connection
  shows its types inline when focused (Computer or NAS · WebDAV · SFTP · More).
  v5 (owner notes 6 Nov): tabs lower, with more room above and below; summary text larger; every status pill
  the same width. Choosing a type opens its form as a page in the same tab (breadcrumb Network Shares › Add a
  connection › WebDAV server); OK on a field opens the app's keyboard as a side panel beside the form (Done
  returns); More opens a side panel with FTP, FTP with TLS and WebDAV without encryption. Mock-ups 10–11.
  v6 (owner notes 6 Nov): the summary is the same size as the tabs, with an icon per item; the form page shows
  the keyboard on the page itself (no side panel); breadcrumbs start below the tab (the tab already says where you
  are: "Backup #1 › Films", "New WebDAV connection") and are signposts, not buttons — Back goes up one level.
  v7 (owner notes 6 Nov): summary words capitalised with a dot between items; More opens a small menu above the
  More button in the More-menu style (heading, icon rows, white focus), and a choice opens its form page like
  WebDAV's. The top bar (tabs and summary) is confirmed by the owner; the More menu has no heading.
  Library tab (v7, to discuss): one full-width list in the same row style — Scan now (Up to date; Scan now ·
  Scan one source), Library Health (Missing files, Couldn't be read, Not matched, with counts in the pills and
  Review buttons), Scan settings (Automatic scan, When Supernova opens), Recent scans (last 10). Mock-ups 09, 09b.
  v8 (owner notes 6 Nov): pop-up menus get a faint 28% edge on the flat background (the same as card edges); Add a
  connection shows Computer or NAS · WebDAV · SFTP · FTP (no More: WebDAV and FTP each have an Encryption switch
  on their form, on by default); Automatic scan is an inline choice (Off · Hourly · 2 hours · 6 hours · Daily —
  "Twice a day" dropped to keep five) and When Supernova opens a switch; Library Health opens one page per kind in
  the Library tab (Missing files: Find it again · Remove; Couldn't be read: Try again · Exclude; Not matched: Fix
  match · Not a film). Mock-ups 06, 08, 09b, 11–14.
  Owner, 6 Nov: tabs renamed on Claude's recommendation to This Shield · Connections · Library Care; Recent scans
  shows 3 with "Show all scans" for the last 10; Scan settings live in Library Care (Settings links there).
  v9: menus have an icon per item and the tick on the right, and are as wide as their longest item. Find it again
  shows "Searching…" in the row (Stop), then a notice "Conclave is back in your library" and the row leaves; not
  found says so and offers Search everywhere · Remove. Fix match opens the side panel (edge on the left) with the
  name filled in; Not a film acts straight away with a notice and Undo. Mock-ups 11, 12b–d, 14b–c.
  v10: menu rule made global (CLAUDE.md, 0.157 notes #15); Sort icons are unique and mirrored (A→Z / Z→A,
  long-to-short / short-to-long bars, clock / hourglass). Fix match in the redesign is a page, not a side panel:
  search field and keyboard on the left, TMDB results with posters on the right ("Best match" pill). Mock-up 14b.
  v11 (owner, 6 Nov): Fix match uses the global keyboard (numbers row, / . @, Shift, #+=, voice, Space, delete,
  Clear) with "what you can search" under it, and is as forgiving as Search: punctuation, capitals and a leading
  "The" ignored, original titles, one-letter typos, and TMDB, IMDb (tt…), TVDB or Trakt
  numbers. Note: Search looks in the local library; Fix match asks TMDB, which is stricter, so the forgiveness
  (cleaned query, dotted-initials and "The" variants, typo retry) and the Trakt/TVDB number look-ups are engine
  work for Codex when this is built. Trakt has a numeric ID and a slug for every film and show.
  v12 (owner, 6 Nov): Network & Files always opens on the first tab (This Shield). The rest of the journey drawn,
  for confirmation: scan running (progress in the row, Stop), inside a connection (same as a folder), still waiting /
  drive removed, empty pages (no USB drive, no connections, "Everything looks fine"), Test connection result on the
  form, Remove with Undo, Find on my network, Put.io signed out and its sign-in code, the Menu-button menu on a row,
  Show all scans, and a count badge on the Library Care tab. Mock-ups 15–29.
  v13 (owner, 6 Nov): scan row title is the source only (the pill says Scanning…); the tab tray and the summary
  always keep a clear gap (56 px at 1080p; the summary shrinks before they may touch); while a scan runs, a small
  spinning ring sits after "Network & Files" in the global top bar on every page, replacing the bottom-right
  "Scanning local library…" pill. Owner accepts Claude's recommendations on everything else in 15–29.
  Status: the Network & Files redesign is complete as a design (mock-ups 01–30); not tied to a version yet.
  Top bar (owner, 6 Nov): "Network & Files" is renamed **Files** (with the redesign), and the scan ring sits on its
  left so nothing shifts (mock-up 31, option B), the same size and line weight as the search and settings icons. No dots between top-bar items: dots separate facts in a line of
  text (like the summary), not places and buttons.
  Background (owner, 6 Nov): the Files redesign uses the plain charcoal page, not the Space Black artwork. Other pages
  will follow the same principles later, Settings first, each with its own mock-ups — see
  `docs/design/FLAT_PAGE_PRINCIPLES.md`.
  **Scheduled (owner, 6 Nov 2026): the Files redesign is a 0.157 item** (0.157 owner notes §16).

## Parked (owner, 5 Nov 2026) — no version
- **Supernova screensaver** (approved design, owner notes 0.155 #27, mock-ups `docs/design/proposals/settings/16`–`17`):
  library backdrops with a slow drift and cross-fade, title and clock in the corners; Appearance gets Supernova
  screensaver (with Open Android settings), Shows (Films · TV shows · Both), Change picture every (10 · 20 · 30 s) and
  Show the title and clock. Taken out of 0.156 by the owner; not scheduled for 0.157 either. The rest of Appearance
  (interface language) stays in 0.156.

## Picture in picture (owner, 6 Nov 2026)
Removed in 0.157: the owner has never needed it and finds it awkward in other apps; in 0.156 choosing it did nothing.
0.156 had fixed its subtitles and return to full screen (release item 15), so that code is the starting point if it
is ever wanted back.


## Profiles: the owner's use case (15 Nov 2026, discussion)
- Mostly one person; sometimes watching with a partner; the partner has some titles the owner would not watch.
- Three kinds of titles: **mine, my partner's, shared**. None walled off: being on one profile must never block
  watching something together, or reaching the shared titles.
- Today's folders are just TV and Movies; a partner folder could be added later.
- Claude's first thoughts: separate the two jobs profiles usually lump together:
  1. **Whose progress is recorded** (history, Continue Watching, watched ticks, recommendations): per person.
  2. **What is shown first** (Home rows, library pages): leaning towards each person's titles plus shared, but
     nothing hidden: everything stays reachable (Search, a filter), no locked libraries.
- Titles get an owner from their folder (Mine / Partner / Shared), changeable per title.
- **"Watching together"**: a third choice beside the two people ("Who's watching: Me · Partner · Together"). Together
  records progress for both people (an episode watched together is ticked for both) and keeps its own Continue
  Watching for shows you only watch as a pair.
- Switching should be one press from the top bar, never a full sign-in.
- Open questions: does Together need its own progress, or just tick both people? Should the partner's titles appear
  on the owner's Home at all, or only through Search and a filter? PIN or no PIN (probably none)?

### Tags and views instead of profiles (owner, 15 Nov 2026; follows the Profiles discussion above)
- **Owner's preference: no profiles at all**, one library with access to everything, without being drowned. No
  separate folders either. Real cases: a show started alone that the partner then wants to watch together; films
  only for the owner, only for the partner, or for both; rewatchable favourites ("Classics") kept but not wanted in
  view day to day.
- **Tags (owner's idea):** long-press a title › Tags: tick existing tags or create one (any name: a person's name,
  Together, Classics). A series' tag covers its episodes. Tags become a Filters option on library pages.
- **Many at once:** a select mode (from list view or the long-press menu): OK ticks titles, "Select all" then untick
  the exceptions, then "Tag 79 titles".
- **Global view (owner's "master tag"):** one switch that applies everywhere: Home's hero and rows, every library page,
  Continue Watching. Page filters work on top of it; Home changes only with the global view. Stays set until changed.
- **Claude's refinements:**
  - Filters need **hide** as well as **only**: "only Partner", but also "hide Classics". Hiding means very little
    tagging: tag the few partner titles and Classics, then the owner's view simply hides those two tags; untagged
    titles count as everyone's.
  - **Views** = saved sets of tag rules, chosen from a small chip in the top bar ("Viewing: Everything"): e.g. Me
    (hide Partner, hide Classics), Partner (only Partner or Together), Together (only Together), Everything.
    Switching is one press; nothing is locked; Search always finds everything.
  - Limit to accept: one shared history and progress (no per-person Continue Watching); the view keeps the other
    person's half-watched titles out of sight.
- Where it could land: with the library pages redesign (0.158) or later; owner to decide.
- **Owner, 15 Nov:** still a discussion item (parked). Tags fit what profiles were meant to do. Hide/Only works like
  the order button: OK on a tag in Filters cycles **Off › Hide › Only**. The view switch sits at the **start of the
  top bar, left of Home**, because it decides what Home shows. First look: `design/proposals/tags-views/01`.
- **The shared-history limit, made precise:** it only matters for titles **both** people watch **separately**
  (e.g. both following one series at different paces: one resume point; an episode watched alone ticks it for the
  other). Titles tagged as one person's (e.g. the partner's series) don't matter: their progress is theirs anyway
  and hidden from the other's view. Together titles watched together are fine too.
- **Owner, 15 Nov (round 2):** (1) a long view name must never push the tabs right (the third page could run into
  Files): use a **fixed-size icon** instead of a labelled button. (2) **Drop "SUPERNOVA" from the top bar**: you know
  which app you are in, and it frees room; the icon takes its place at the far left. (3) Call it the **user switcher**
  ("user switching menu"), not profiles. (4) **Two kinds of tags:** **user tags** (Me, Alex, Together: the ones the
  user switcher uses) and **general tags** (Christmas, Classics: collections anyone makes). A title can have both, e.g.
  Together + Christmas, or Me + Classics.
- **Claude, round 2:** the icon should still say which view is on without words: a round badge with the person's
  initial (M, A), two overlapping circles for Together, the grid for Everything; same size whatever the name. Long-
  press › Tags opens one panel with two groups, **Users** and **Tags**; library Filters show the same two groups, each
  tag cycling Off › Hide › Only. Views mostly use user tags but may also use general ones (Me can hide Classics).
  Bonus: a general tag can feed a Home row or the custom library page (Customise Home › Add a row › Tag: Christmas),
  so the Christmas films appear as a row in December and vanish otherwise.
- Open: can views use general tags, or users only? Who can create user tags (everyone, or only in Settings)?
- **Owner, 15 Nov (round 3):** each user picks their own **monochrome icon** (like Netflix/Disney+ profile pictures,
  but icons); Together defaults to two overlapping people. Tags show on the **Details page**, and Details › More has
  **Tags** too. Dropping "SUPERNOVA" also leaves room for **more library pages** later (see FD-017).
- **Claude, round 3:** the user icon picker reuses the approved Customise Home icon grid (one picker app-wide). On
  Details, tags appear as two Key information rows, **Users** and **Tags** (label/value like every other fact), and the
  More menu's Tags row shows them as its subtitle. Mock-up `tags-views/02` (v2): top bar without the name, the user
  switcher icon and its menu; Details › More › Tags; the Tags list stacked on More (Users and Tags groups, New tag).
- Clarified questions: (a) users are created in one place, "Edit users and views" (name and icon), so the Tags
  list's Users group has no "New user" and a typo can't create a stray person; general tags can be made anywhere
  ("New tag"). (b) "Views using general tags" means a user's view may hide or show general tags too (Me hides
  Classics), not only other users' titles. Claude: yes to both; owner to decide.
- **Owner, 15 Nov (round 4): pinned for 0.158, still in discussion** (more talk and mock-ups before it is final).
  - **One global icon picker**, extended with new icons for users (two people for Together, rocket, flower …), drawn
    larger and clearer than in `02`.
  - **Users are managed only in the user switcher menu** (top bar, reachable from every page except playback):
    create, edit (name, icon), delete. Everywhere else (long-press, Details › More › Tags) users can only be picked.
  - **Default user per installation**, changeable: e.g. Together in the living room, the partner in the bedroom;
    Supernova opens on that user every time.
  - **Tags show on the Details hero card itself**, not in the tabs below.
  - Titles can have **many tags** (ticks are multi-select); More › Tags opens the Users and Tags list (yes).
  - "New tag" opens the one keyboard in its own panel beside the list (the approved keyboard-from-a-panel rule); the
    new tag is ticked straight away. Possibly an icon for each tag from the same picker (to decide).
- Still open, in plain words: when a user's view is on (say Me), may it also hide a kind of title, e.g. Classics, as
  well as other people's titles? Claude: yes.
- Next mock-up must show the whole flow: user switcher, Edit users and views (list, add, edit with name and icon
  picker, delete with warning, default user), Details hero with tags, More › Tags, New tag with the keyboard, the
  select mode for tagging many titles, library Filters with Users and Tags.
- **Two questions to settle (owner will come back to them):** (1) can a user's view also hide general tags (e.g. Me
  hides Classics by default), not just other users' titles? (2) per-user tags (seen only by their owner, e.g. the
  owner's Classics) as well as global tags (everyone's, e.g. Christmas), or every tag shared? Full-flow mock-up
  `tags-views/03` drawn 15 Nov to discuss.
- **Owner, 15 Nov (round 5), on v3; mock-ups `tags-views/04-v4-*` (changed screens only, one full-size picture each):**
  - **Default user:** "Open Supernova as" is renamed **Default user** (value on the right, second line "Supernova opens
    as this user"), under the This Device heading.
  - **Together** hides titles that belong to one person only (was "only titles tagged Together", which would hide every
    untagged title, i.e. most of the library). Untagged titles are everyone's.
  - **Delete a user** is one panel with real options (RULES §7b): where their titles go (Move to Together · Move to Me
    · Leave untagged, default Move to Together), each tag they made with its title count (OK switches Keep / Delete),
    a new default user (only on a device where they were the default), the line "No videos are deleted from your
    storage", then Keep <name> (focus first) · Delete <name>. Everything and the last user can't be deleted.
    Supernova therefore records who made each tag.
  - **Menus follow RULES §10–11:** a list opened from a named row (Default user, the titles choice) has no heading.
  - The Filters hint line "OK changes Off › Hide › Only" is part of the menu and stays.
  - Approved by the owner apart from the points below; no more mock-ups needed for these screens.
- **Still open (Claude's suggestions, owner to answer):** (1) every tag shared (Claude: yes; views do the hiding, no
  private tags); (2) record who watched each play now, so separate progress can come later; (3) Library Care shows
  "N new titles without a user tag"; (4) a quiet "N hidden by this view" line on library pages, and hidden titles in
  Search show their user icon; (5) another device whose default user was deleted asks "Who should Supernova open as?"
  next time; (6) where general tags are renamed or deleted (a Tags list in Edit users and views?); (7) users and tags
  included in Backup; (8) possibly ship tags and Filters first, the user switcher next, if 0.158 is too full.
- **Mock-up rule (owner, 15 Nov):** full size, up to about four screens per picture, never one sheet of 13.
- **Owner, 15 Nov (round 6), answers to the open list above:** (1) **every tag is shared**; views do the hiding.
  (2) **Record who watched each play from the start** (separate progress can come later). (3) **Users and tags can be
  edited:** rename and re-icon users, and rename, re-icon or delete general tags (a Tags list beside Users in Edit
  users and views; deleting a tag warns how many titles it comes off). (4) **Users and tags are part of Backup.**
  (6) **It stays one feature** in 0.158, not split. (5) Nudges: owner asked how they would look (described 15 Nov:
  a Library Care row "8 new titles without a user tag" with a Tag them button that opens select mode with those
  titles ticked; "12 hidden by Me" in the library page's facts; a hidden title in Search shows its user's icon and
  name in its second line). Waiting for the owner's answer. Mock-ups `tags-views/05-v5-*`.
- **Owner, 16 Nov (round 7), on Claude's further ideas:** (1) **Trakt per user: parked** (good idea; only the owner
  uses Trakt and doesn't sign in on Supernova yet). (2) **"Watch without Alex?"** liked; mock-up `06-v6-01` (a Together
  show's next episode that the other person hasn't seen: Wait for Alex (focus) · Watch now · We're both here, which
  switches to Together). (3) **Automatic tagging** wanted; owner asked how it works (described: folder rules a user
  sets are applied silently; collection matches, e.g. a sequel of a title tagged Alex, are suggested in Library Care
  for one-press Add or Skip; mock-ups `06-v6-05`, `06-v6-06`, folder rule in `06-v6-03`). (4) **Each user's playback
  and subtitle preferences: parked** (both use subtitles on everything today; needed if Supernova is ever used more
  widely: per-user settings without switching accounts). (5) "Ask every time" and (6) a user's watchlist: owner asked
  for details. (7) **Seasonal Home row** liked in theory; mock-ups `06-v6-02`–`04` (Tags list in Edit users and views;
  Edit a tag: Show on Home Off · Always · In season, From, Until). (8) Guest view: owner asked what it does.

- **Onboarding (owner, 30 Nov):** when users and tags is built, onboarding gains an optional, skippable "Who's
  watching?" step (add yourself and others; skipped for one user), before Languages; Restore brings users back too.
- **Owner, 18 Nov (round 8), the three open questions answered:**
  - **No "Ask every time":** the app opens as the **default user**, chosen in the user menu in the top bar.
  - **Progress is per user:** resume points (and watched state) belong to each user. Any user can still open any title
    (e.g. a partner's title found through the library filters); its progress is then kept for whoever is watching.
    Example: one user is 50 min into a concert film; another starts it from the beginning, reaches 25 min; each
    resumes from their own point.
  - **Watchlist per user:** each user's own list (and its Home row).
  - **Guest user wanted** (e.g. a pet sitter while the owners are away): sees the whole library, tags included; its
    own progress and list, kept between launches; can be made the **default user**, so the app reopens as Guest;
    touches nobody else's progress, list or watched state. [Claude's recommendations, for the owner: Trakt off for
    Guest; Guest can't delete files, change Settings, edit tags or connections; **Clear guest** in the user menu wipes
    the guest's progress and list when they leave (like deleting a streaming profile); switching away from Guest is
    open to anyone unless the owner later wants a PIN.] Needs a mock-up.
    **Owner agreed (18 Nov):** Trakt off for Guest; Guest watches anything but can't change Settings, delete, or edit
    tags or connections; the options stay where they are and pressing one shows a short notice ("Not available for
    Guest"); **Clear guest** resets it without deleting the user.
  - **"Watch without Alex?" stays** (round 7, `06-v6-01`): opening a Together title alone asks Wait for Alex · Watch
    now · We're both here.
- **Claude, 25 Nov (rereading against today's rules; owner chose to finish the page reviews first):** three points
  for next time, plus the Guest mock-up. (1) The top bar is words only since 18 Nov; keep the user menu as the one
  icon exception (a person, fixed size), or show the user's name? Claude: the icon. (2) "Everything" was a view, but
  progress is per user since 18 Nov: drop it from the menu (Guest sees everything; Filters Off and Search show the
  rest)? Claude: drop it. (3) Watching as Together also ticks the episode watched for each person in it? Claude: yes.
  Before building: redraw on today's look (the Ready rule).
- **Owner, 30 Nov: the three points answered.** (1) The user switcher is **an icon only** (fixed size, far left of the
  top bar; the one icon in the words-only bar). (2) **"Everything" is dropped** from the switcher (Guest sees
  everything; Search finds every title). (3) **Watching is kept per user:** watched as A counts for A only; as B for B
  only; watched as **Together** it counts for each person in Together (both A and B). Next: redraw the whole flow on
  today's rules, **only when the owner gives the go-ahead** (no mock-ups before then).
- **Owner, 30 Nov (more answers):** (1) **Existing history** becomes the owner's user's when users arrive (created from
  today's data); others start fresh (a fresh install later is likely anyway). (2) **Trakt is per user:** each user can
  connect their own Trakt account (tracking off until they turn it on, RULES §18b); Guest has none. (3) **General tags
  get icons** from the one picker (optional; a plain tag icon if none). (4) **No PINs** for now (a stricter "profiles"
  idea could add them later). (5) **Tag from anywhere:** the long-press menu on library pages, Details (More › Tags),
  Home rows including Recently Added (so new arrivals can be given to a user straight away), Search results; Users
  and Tags in one list. (6) **New titles are everyone's until tagged:** a show added for B shows to all at first;
  once tagged B it leaves A's view.
- **Owner, 30 Nov: who sees what (settled).** Each view shows **its own titles plus untagged ones**: A sees A's and
  untagged; B sees B's and untagged; **Together sees Together's and untagged** (option B; the 15 Nov rule stands). So
  when A tags a new arrival Together or B, it leaves A's view. Guest sees everything; Search always finds everything
  (with the owning user's icon on a title hidden from the current view).
- **Owner, 30 Nov: Guest's locked areas.** Files and Settings stay in the top bar, but for Guest they **don't open**:
  pressing one shows the timed notice at the foot of the screen (the same style as the delete / Undo notice, with its
  running bar): "You're watching as Guest, so Files and Settings aren't available." (wording to settle; with Switch
  user as its button). The same notice for Delete, Remove from library, Tags, Fix match and connections in menus (the
  18 Nov rule). Mock-up when the owner gives the go-ahead.
- **Owner, 30 Nov: Guest is local only.** No streaming for Guest: no where-to-watch buttons or "On Netflix" rows on
  Details, no streaming groups in Search, no streaming-only cards on Home (Trakt list rows hidden). Search shows only
  the library.
- **Owner, 30 Nov: round 1–4 notes on v7 (`users-tags-v7/tv/01`–`16`), redrawn 30 Nov / 2 Dec.** Default user icon: a
  plain person (not the rocket). Delete a user: the sentence on one line. Long-press: the real grouped library menu
  (Playback · Library with Tags · Files & Media with Delete). New tag: the keyboard sits inside the Tags list under the
  row (not floating). Details hero tags: liked. Library Care: a Tags section (new titles without a user, Suggested
  tags) after Kept by you; liked. Select mode: liked. Search: its own layout (keyboard left, results right).
  **Guest notice: information only, no buttons, not selectable, times out.** Watch without Alex: liked.
  Editing a user or tag opens its edit panel (Name, Icon, …); OK on Name opens the one keyboard under the row.
  A user's Trakt row is that user's own system-wide Trakt account (scrobbling and sync for that user, off until on),
  not the Trakt Home row.
- **Owner, 2 Dec: the icon picker extended (frame `users-tags-v7/tv/17`).** One picker app-wide, opening under the
  Icon row, in three headed groups: **People** (Person, Two people, Guest, Child, Rocket, Flower, Star, Crown, Cat, Dog,
  Coffee, Gamepad, Football) · **Occasions** (Christmas tree, Snowflake, Pumpkin, Sun, Moon, Popcorn, Film reel,
  Bookmark) · **Genres** (the 19 genre icons). Automatic appears only when opened from a Home row. New icons are
  available everywhere the picker is used. Frame 07 confirmed: the New tag keyboard is inside the Tags list; v2 13
  confirmed: the Guest notice has no Switch user button.
- **Owner, 2 Dec: approved** (v2 of 01, 04, 05, 06, 10, 12, 13 and frame 17). Page sheet `docs/design/pages/USERS_TAGS.md`;
  moved to ROADMAP › Ready for deployment. The sheet now wins over these notes.
- **Owner, 2 Dec (later): tag from anywhere** a title's details are seen (Home hero More, every row's long-press,
  Details More, episodes, Search, Files, Library Care), always the same Tags list; and **tag suggestions from TMDB**
  (keywords, collections, studio, director, learning from your tags, who watches, new-tag suggestions). Both in
  USERS_TAGS.md; frame `16b` (suggest a new tag) to draw before building.

## Panels whose rows change with a choice (owner, 16 Nov 2026)
- Idea from the Trakt list row: a choice at the top of a panel ("Row from: Your library · Trakt list") swaps the rows
  under it. The owner likes it, but only as an app-wide rule if adopted, not a one-off; today only Customise page's
  Includes hides rows that don't apply. Parked; the Trakt row uses two separate Add rows instead.

## Captions under the player's cards (owner, 16 Nov 2026)
- The player's Chapters and Episodes rows keep their text inside the card for 0.157 (as approved). Revisit: Home rows
  and player rows are meant to be the same kind of row, so the caption under the card (Home) may suit both. Needs
  mock-ups.

## Transfers: daytime full-speed windows (owner, 16 Nov 2026)
- Full speed hours offers only overnight five-hour windows for now. Later: daytime windows (nobody home, network free)
  and perhaps days of the week, as download tools often offer.

## Streaming logo on library posters (owner, 20 Nov 2026)
- Idea: a small streaming-service logo in the top-left corner of any library poster whose title is also on one of
  Your services, even with no filter on (the progress pie keeps the top right). Left for now (polish phase).
  Claude's notes: two badges per poster may crowd the artwork; availability changes weekly and by region, so an
  always-on badge goes stale; a lighter version shows the logo only while a Streaming services filter is on.

- **Claude's suggestions for the owner's setup (owner, 3 Dec: parked; 1–4 candidates for 0.159's performance pass,
  as they sit in the same connection code as the shared pool):**
  1. **Fall back to another copy:** when a source doesn't answer, offer the other copy ("Seedbox isn't answering:
     play the copy on USB drive 2?") instead of a black screen; uses Versions.
  2. **Read-ahead for network playback:** buffer well ahead over SFTP so a wobble doesn't stop a 4K remux; start
     buffering the next episode during the credits (FEATURE_BLUEPRINT: prefetching, "new idea").
  3. **Connection check with a speed test:** reachable, response time, speed per connection; a warning before play
     when the file needs more than the link gives ("needs about 60 Mbit/s; the server gives 35").
  4. **One-press diagnostics delivery:** "Send report" puts the zip in a chosen Drive folder (needs a sign-in step;
     Drive delivery isn't set up anywhere yet).
  5. **Playback stats overlay:** bitrate, buffer, dropped frames, HDR, codec on screen (FEATURE_BLUEPRINT, new idea).
  6. **Duplicate finder in Library Care:** the same title in two places or two qualities, the better copy shown,
     offer to remove one.
  7. **Remember subtitle timing per show:** a nudge on one episode applies to every episode of that show.

- **Claude's "out there" ideas (owner, 3 Dec: "we will revisit all of those"):**
  1. **"Previously on…":** returning to a show after a couple of weeks, a 20-second text recap of where you left off,
     from TMDB's episode summaries.
  2. **Fits the time you've got:** with "Stop playing at" set, Home suggests things that finish before then.
  3. **Search inside what was said:** the sidecar subtitles make every line searchable; type a quote, jump to the scene.
  4. **Your year in Supernova:** a December round-up per user (hours, biggest binge, late-night habit, abandoned films).
  5. **The phone as a second screen:** a QR code on the pause screen; the phone shows cast, the song playing, trivia.
  6. **The seedbox telling Supernova first:** Sonarr/Radarr ping Supernova when a new episode or film arrives, so it
     shows on Home within seconds, not at the next scan (Claude's pick; fits the owner's *arr setup).

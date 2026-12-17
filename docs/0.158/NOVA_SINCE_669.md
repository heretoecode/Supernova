# NOVA since our last catch-up (checked 6 Dec 2026)

Our last catch-up covered NOVA up to **6.6.9** (30 Nov; BRIEF_0158_C item 17, mostly still to build). No newer release
yet. Commits on NOVA's `v6.6` branches (aos-MediaLib, aos-FileCoreLibrary) and `nova` (aos-AVP) from 25 Nov to 5 Dec.
**Owner (6 Dec): only the most relevant go into the next run (0.158.21–0.158.23); the rest wait for 0.160.**

## Next run (Claude's pick, owner 6 Dec)
1. Keep indexed rows when a source doesn't answer (1 Dec): the seedbox's titles survive a failed scan (R14).
2. SFTP library jsch 2.28.9 (3 Dec): taken before tracing P54c.
3. TMDB reliability on rescrape: caches per refresh, full-show cache only after every season, plot and artwork
   refreshed on a whole-show rescrape (29 Nov): fewer wrong or stale matches.
4. A show's episode never reused for another show of the same title (25 Nov): wrong episodes on same-named shows.
5. Watched at the credits, kept apart from resume progress (29 Nov): episodes marked watched when the credits start.
Plus N3 (USB after wake), already in 0.158.23.

## NOVA's newest releases (owner, 9 Dec)
Two NOVA releases came out after this list, one updating many libraries (FFmpeg and others). **Held until the
0.158.21–0.158.24 run is done**; then check them and plan their own build (with the 0.160 items below).

## Later (0.160)
IPv6 and long host names, % in file names, jUPnP 3.0.6, the passthrough event, Trakt fixes, listing logs, provider
credits, episode stills via the provider, the post-write callback, and the rest of 6.6.6–6.6.9.

## New since 6.6.9 (1–5 Dec): take
| NOVA change | Repo | Why it matters to us | With |
| --- | --- | --- | --- |
| Keep indexed rows when a scan root or listing is unavailable (1 Dec) | MediaLib | A source that doesn't answer during a scan no longer wipes its titles; fits R14's 182 "missing" and the seedbox titles | R14, self-repair |
| SFTP library back to the jsch (mwiede) 2.28.9 release (3 Dec) | FileCore | The SFTP connection code itself; take it before tracing P54c further | P54c SFTP opens |
| jUPnP upstepped to 3.0.6-nova1 (4 Dec) | MediaLib | UPnP discovery and browsing (Found On Your Network, media servers) | Connections |
| Active compressed audio output exposed as an event (4 Dec) | MediaLib | Lets diagnostics and Playback Settings say whether passthrough is really on | Diagnostics, N6 |
| Trakt: service shutdown off the UI path (2 Dec); 100 % viewings queued as history, 422 pauses not retried, logged (5 Dec) | MediaLib | Trakt never slows the screen; no endless retries | Trakt |
| Directory listing logged with its source and count (5 Dec) | MediaLib | Diagnostics for empty or partial listings | Diagnostics |

## Already in our 6.6.6–6.6.9 list (BRIEF_0158_C item 17), commits confirmed
TMDB caches per refresh, whole-show rescrape refreshes plot and artwork, full-show cache only after every season
(29 Nov); watched at the credits, history separate from resume progress, provider credits kept (29 Nov); % in file
names (28 Nov, MediaLib and FileCore); IPv6 servers and long host names for every share (30 Nov); episode stills read
through the scraper provider, a post-write callback (30 Nov); a show's episode never reused for another show of the
same title (25 Nov). N3 (USB after wake) still needs the careful merge with our scan patches.

## Leave (phone-only or NOVA's own screens)
aos-AVP commits since 28 Nov are FAQ and release-tool changes: pinch zoom, brightness/volume swipes, gamepad X format
switching, width and height stretch, keyboard shortcuts for manual zoom. The manual zoom itself is a player feature,
not a fix: **parked** (polish phase), noted in REVISIT_LATER if the owner wants it.

## NOVA 6.6.10–6.6.12 (6–9 Dec), checked 10 Dec: Claude's recommendation, for the owner to decide
**Owner (10 Dec): held for now (0.158.24 already building); decide when the next brief is planned.**
Three releases (6.6.10 on 6 Dec, 6.6.11 on 7 Dec, 6.6.12 on 9 Dec) plus 15 MediaLib and 2 FileCore commits from 5–9
Dec. Supernova is a fork of NOVA's app (aos-AVP), so its player fixes apply to our code; MediaLib is our fork too.

**Worth taking, playback and subtitles (stability first; the fix brief after 0.158.24, or 0.159's plumbing):**
| NOVA change | Why it matters to us |
| --- | --- |
| A video that can't be opened exits playback cleanly; another copy is tried when a source or its encoding fails; the next episode prefers the copy in the same folder (6.6.10) | Our failed-open message (P54c), Play Which Copy (J2) and "fall back to another copy" (0.159 candidate) |
| Crash when the video output ends; video info arriving after the player closed is ignored; no retried MediaCodec buffer releases (6.6.10) | Crash and freeze fixes in the player |
| Refresh-rate choice no longer depends on the TV's mode order or rounding, and never falls below the film's rate (6.6.10) | Automatic refresh rate (Settings › Playback › Picture) picks the right mode |
| A/V sync with plain PCM audio and at other speeds; a positive audio delay kept when falling back to PCM (6.6.10) | Lip sync |
| UTF-16 subtitle files load; subtitles drawn on the OpenGL overlay are properly transparent (6.6.11) | The owner relies on subtitle files beside the video |
| Original show language kept across episode saves (MediaLib, 9 Dec) | Matching and titles, with the TMDB reliability item already planned |

**Worth taking, already planned:** keep indexed rows when a share doesn't answer, Trakt 100 % viewings as history and
no retried 422 pauses, UI not blocked on Trakt shutdown (all in 6.6.10; the first is in 0.158.24, the rest in
0.160's Trakt item); AC3 recoding delay (with 0.160's AC3 item).

**Its own build, after the 0.159 clean-out (as planned 9 Dec):** the library bundle: FFmpeg 9.1, dav1d 1.5.5,
OpenSSL 4.1.1, HarfBuzz 15.2, FreeType 2.15, FriBidi 1.0.18, zlib 1.4, Opus, jUPnP, JSch (6.6.10). Needs the native
engine rebuilt (`native-archive-0146` workflows) and a full playback check on the Shield: codec and security fixes,
but the riskiest change on the list.

**Later (0.160), Trakt:** resume progress sent reliably on pause, leaving the player, Home, reopening and after
metadata changes (6.6.11); metadata saved during scans synced to Trakt (6.6.12). Must respect RULES §18b (signing in
never starts tracking).

**Park (new features, polish phase):** show status, end date and an IMDb-style series run on Details ("2019–2023 ·
Ended"), with NFO export and a database change (db v65) (6.6.11–6.6.12); a 50 Hz mode that plays 24 fps films at
25 fps (6.6.10); manual Trakt upload and import (6.6.12).

**Leave:** floating-window playback (Supernova removed picture in picture), Android launcher Watch Next tuning,
torrent fixes, content:// files, ID3 tags in audio, FAQ pages, translations, sshj 0.50.0 (Supernova's SFTP uses JSch).

## Everything NOVA has done since our last catch-up, in one list (10 Dec, for the owner)
Our last full intake was NOVA 6.6.5 (0.157). Since then: 6.6.6–6.6.12 and the branch commits to 9 Dec. Taken already:
same-title episodes (27 Nov), and in 0.158.24 watched-at-the-credits, JSch 2.28.9 and keep-indexed-rows.
**Include** = Claude's recommendation for Supernova; nothing here is decided (owner: held for now).

| Area | NOVA change | Include? |
| --- | --- | --- |
| Playback | A/V sync drift recovery, fewer audio underruns, sync with PCM and other speeds, audio delay kept on PCM fallback | Yes |
| Playback | AC3 recoding completes; decoded audio delayed correctly while recoding | Yes |
| Playback | Keeps playing when a notification sounds; survives the TV changing refresh rate; refresh-rate choice fixed | Yes |
| Playback | Clean exit when a video can't open; another copy tried; next episode prefers the same folder's copy | Yes |
| Playback | Crash when the video ends; late video info ignored; MediaCodec release not retried | Yes |
| Subtitles | UTF-16 subtitle files load; overlay subtitles properly transparent | Yes |
| Library | TMDB caches per refresh; a show cached only when every season succeeds; plot and artwork refreshed on rescrape; original language kept; no extra scraper pass when nothing is left | Yes |
| Library | Older viewings never overwrite newer watched status | Yes |
| Library | Credit markers kept when a provider gives only an intro | Yes (skip buttons) |
| Library | % in file names; directory listings logged | Yes |
| Library | USB drives' videos kept after the TV wakes (N3) | Yes, careful merge, needs the owner's drives |
| Network | IPv6 servers and long host names for every share | Yes |
| Trakt | Stops at the credits; sign-outs fixed; 64-bit list IDs and paged lists (the Trakt row needs them); 100 % viewings as history; 422s not retried; never blocks the screen; resume progress sent reliably; scan metadata synced | Yes, within RULES §18b |
| Libraries | FFmpeg 9.1, dav1d 1.5.5, OpenSSL 4.1.1, HarfBuzz 15.2, FreeType 2.15, FriBidi 1.0.18, zlib 1.4, Opus, jUPnP 3.0.6 | Yes, as its own build |
| Features | Show status, end date and series run on Details (db v65); 50 Hz mode; manual Trakt upload and import; manual zoom and stretch per video; Dolby Vision 8-bit; PGS/VobSub scale | Park |
| Features | Android TV home screen Continue Watching / Watch Next | Park (with users and tags) |
| Leave | Floating window, phone gestures and brightness, NOVA's own settings and screens, torrents, content:// files, ID3 tags, local import notifications, sshj, FAQ, translations | No |

Suggested grouping: (1) playback and subtitle fixes, a small, high-value batch; (2) library, matching, network and
Trakt, as 0.160's catch-up; (3) the library bundle in its own build after the 0.159 clean-out, with a full playback
check on the Shield.

## Checked again 11 Dec 2026 (for 0.158.25)
Nothing newer than **6.6.12** (9 Dec). On 9 Dec: MediaLib five commits, all in 6.6.12 (original show language kept,
extra scraper pass skipped, Trakt syncs scan metadata, series run refreshed on rescrape, manual Trakt upload and
import restored); FileCore sshj 0.50.0 (we use JSch: leave); aos-AVP only FAQ changes. The list above stands.

**Claude's top five for the owner (11 Dec), none taken yet:**
1. Playback that can't fail silently: clean exit when a video can't open, another copy tried, next episode prefers
   the same folder's copy; crash when the video ends, late video info ignored, MediaCodec release not retried.
2. Lip sync: A/V drift recovery, fewer audio underruns, sync with PCM and other speeds, audio delay kept on PCM
   fallback; AC3 recoding completes with the right delay.
3. Refresh rate: the choice no longer depends on the TV's mode order or rounding and never falls below the film's
   rate; playback survives the TV changing rate and a notification sound.
4. Subtitles: UTF-16 subtitle files load; overlay subtitles properly transparent.
5. Library matching: TMDB caches per refresh, a show cached only when every season succeeds, plot and artwork
   refreshed on rescrape, original language kept; older viewings never overwrite newer watched status.
Still its own build: the library bundle (FFmpeg 9.1, dav1d, OpenSSL, HarfBuzz, FreeType, FriBidi …).

## Checked again 12 Dec 2026 (for the build after 0.158.25)
NOVA tagged **6.6.13** on aos-AVP (7 Dec commit, no app-code change; its own changelog stops at 6.4.51). New code
since 11 Dec is only in the libraries:
| NOVA change | Repo | Why it matters to us | Include? |
| --- | --- | --- | --- |
| `.sami` subtitle files recognised in the library (11 Dec) and found beside videos on network shares (11 Dec) | MediaLib, FileCore | One more subtitle format beside the video | Yes, small |
| jcifs-ng 2.1.11-nova13/14, an SMB fix for Freebox routers (12 Dec) | FileCore | SMB only; the owner's sources are SFTP and WebDAV | Later, with the SMB items |
| The movie's year exposed to the app (11 Dec) | MediaLib | Lets the app show and check the parsed year; fits R107 (id, then year) | Yes, with R107 |
| Library change notices sent under Nova's own identity (11 Dec); SCRAPE.md updated | MediaLib | Internal; our fork keeps Supernova's identity | No |
No commits on aos-AVP `nova` or any `master` branch since 7 Dec.

**Taken already:** same-title episodes (27 Nov), watched at the credits, JSch 2.28.9, keep indexed rows (0.158.24);
refresh-rate mode choice, clean exit and another copy before start, next episode from the same folder, the five
matching fixes (0.158.25).

**Claude's pick for the next build (Java only, no engine; owner to approve):** `.sami` subtitles; the movie year
(with R107); credit markers kept when a provider gives only an intro (skip buttons); `%` in file names; directory
listings logged with source and count (helps R167's "0 checked").

## Checked again 16 Dec 2026 (NOVA 6.6.14 and 6.6.15, 13–14 Dec)
The app code lives in **aos-Video** (`v6.6`); the 12 Dec check looked at aos-AVP only, so aos-Video's 10–11 Dec
commits are listed here too. Claude's recommendation; the owner decides.
| NOVA change | Repo | Recommendation |
| --- | --- | --- |
| An external-player hand-off that Android refuses shows the launch error instead of crashing (a5077f5) | Video | **Take, 0.158.27** (small; we keep the external-player route) |
| Audio route listeners detached before the audio track is released: a crash on closing or changing the audio (940df10) | MediaLib (Java) | **Take, 0.159.2** with the playback check |
| A metadata scan stops retrying once its reader has gone; scans page by file and stop on stalled writes (4c516d6) | MediaLib | **Take, 0.159.3** speed pass (scan robustness) |
| No fallback search on a number-only movie title; French title test cases (5dddcd0, 53e51df) | MediaLib | **Take, 0.158.27** (small matching fix) |
| SAMI captions chosen by their declared language (several languages in one file) (5a13770) | Video | **Take with Brief H item 37** (`.sami`) |
| Subtitles beside a local video no longer copied to the cache (45f1e6e) | Video | Take, 0.158.27 (small, local files only) |
| Subtitles placed right in projector mode and for 4:3 PGS (21b9201, 6f5ee30) | Video + engine (aos-avos) | **0.159.2**, the engine build |
| The movie's year after the title in the player overlay (4e2ba42) | Video | Owner to decide (a look: Supernova's player shows the title logo) |
| 50 Hz film adaptation for AC3 recoding and PCM (4b4207b, 949696e) | Video | Stays parked with the 50 Hz mode |
| Library provider made private (fbdfb20) | Video | Already ours (`exported="false"`) |
| Search, widgets and Watch Next under the private provider; launcher artwork kept (bee2895, 17d331e) | Video | With the Shield home-screen idea (ROADMAP › To discuss) and 0.159.1's ChannelManager decision |
| Widgets, the phone poster grid, translations, test-only commits | Video | Leave |
| jcifs-ng nova13/14 (Freebox SMB) | FileCore | Unchanged: later, with the SMB items |

## Full check 17 Dec 2026: everything since our baselines, against what is approved
Baselines: the app and libraries since NOVA 6.6.5 (10 Nov, our last full intake); the engine (aos-avos) since 4 Nov
(our engine is NOVA's of 4 Nov). About 230 commits read (aos-Video, aos-MediaLib, aos-FileCoreLibrary, aos-avos,
and the native builders). NOVA's newest: **6.6.15** (14 Dec). Claude's recommendation; the owner decides.

**Already approved (no action):** part C's NOVA items (notification sounds, TV-speaker passthrough, HDMI pause race,
skip-button focus, subtitle shadow, Trakt tokens); 0.158.24–.25's (same-title episodes, watched at the credits, JSch,
keep indexed rows, refresh-rate choice, clean exit, another copy, same-folder next episode, five matching fixes);
Brief H step 5 (refresh-rate change survived, USB after wake, `.sami`, movie year, intro-only credits, `%` names,
listing logs, provider credits, episode stills, IPv6 and long host names, jUPnP, the compressed-audio event, Trakt,
the watch-history store); 0.159.2 (lip sync, AC3 recoding and delay, UTF-16 subtitles, overlay transparency, the two
crash fixes, FFmpeg 9.1 and the library bundle).

**New and applicable, not yet approved:**
| NOVA change | Where | Suggest |
| --- | --- | --- |
| External-player hand-off refused by Android: an error, not a crash (a5077f5) | App | 0.158.27 |
| Audio focus kept when the next episode starts (b3ea8d1) | App | 0.158.27 |
| The network-bookmarks setting respected when the first play is recorded (90b915e) | App | 0.158.27 |
| Watched status re-checked when the player's Info opens (3830cae) | App | With Brief H's watch-history store |
| No fallback search on a number-only film title (5dddcd0, 53e51df) | MediaLib | 0.158.27 |
| Local subtitles beside the video not copied to the cache (45f1e6e) | App | 0.158.27 |
| UPnP stream lookup failures reported to the player (214efe1) | App | 0.158.27 (small) |
| SAMI: language chosen per track (5a13770, app) and the engine's SAMI parsing fixes (aos-avos, 11 Dec, six commits) | App + engine | App part with Brief H item 37; engine part 0.159.2 |
| Audio route listeners detached before release: a crash on closing or changing audio (940df10) | MediaLib | 0.159.2 |
| The active audio sink reported (1099ea1): the engine half of the approved compressed-audio event | Engine | 0.159.2 |
| The audio delay picker uses the active output's limit (7f583da) | App | 0.159.2 (with AC3) |
| Seek previews drawn at once while scrubbing (3697940) | Engine | 0.159.2 |
| Subtitles redrawn after the picture surface resizes (3ce0a5e; the PowerVR half not needed on the Shield) | Engine | 0.159.2 |
| Identical local and cached subtitles listed once (c413913) | Engine | 0.159.2 |
| Subtitles placed right in projector mode and on 4:3 picture subtitles (21b9201, 6f5ee30, 62784a5, 76bfc3e) | App + engine | 0.159.2 |
| VobSub proportions and pixel aspect (5e04844, 8ff36dd) | Engine | 0.159.2 |
| **Dolby Vision**: profile 7 → 8.1, profile 5 reshaped on the GPU, HDR metadata to the TV, 8-bit SDR surface, lighter on small GPUs (9–12 Nov; needs libdovi, not in our build) | Engine | 0.159.2 (listed under ROADMAP › Planned, not yet named in 0.159.2) |
| Picture-subtitle size and position (3df9542, f738d75, 3b76d16 engine; 820bef1 app) | App + engine | 0.159.2, rows already designed in Brief B item 10 |
| Slow playback operations traced with their thread (b0a50ab) | Engine | 0.159.1 with the slow-work catcher, or 0.159.2 |
| A metadata scan stops retrying once its reader has gone; paged by file (4c516d6) | MediaLib | 0.159.3 |
| Android TV's own search under a private library (bee2895) | App | Check in 0.158.27: our library was already private, so the Shield's search may not find our titles |

**Owner to decide:** the film's year after the title in the player (4e2ba42).

**Parked (features):** 50 Hz film mode and its AC3/PCM follow-ups and the constant-frame-rate flag; series run and status
on Details (db v65, NFO); manual Trakt upload and import; manual zoom and stretch; Watch Next and launcher artwork
(with the Shield home-screen idea).

**Not applicable:** phone and tablet layouts, cut-outs, gestures and pinch zoom; floating window; widgets; NOVA's own
Details, Settings, licences and file browser screens (Supernova replaced them); steering-wheel keys; Android 6 SPDIF;
content:// files; torrents; ID3 tags; sshj; NOVA's identity; translations.

**Owner, 17 Dec:** items 1–7 of the "new and applicable" list (external player, audio focus, network bookmarks,
number-only titles, local subtitle copies, UPnP lookup failures, the Android TV search check) go into Brief H step 5
as item 41b, with SAMI language choice. **The movie year in the player (4e2ba42): no.** The engine items (0.159.2)
and the later ones (0.159.1, 0.159.3) await the owner's yes.
**Owner, 17 Dec (later):** the rest approved as suggested; recorded in ROADMAP › 0.159 (0.159.1, 0.159.2, 0.159.3).

**Check 17 Dec 2026 (0.159.1 start):** nothing newer than 6.6.15. Newest commits: aos-Video b4afd61 "6.6.15",
aos-MediaLib 940df10, aos-FileCoreLibrary cde0d9f (all 14 Dec, already in the full check above). Nothing to list.

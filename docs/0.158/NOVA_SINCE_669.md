# NOVA since our last catch-up (checked 6 Dec 2026)

Our last catch-up covered NOVA up to **6.6.9** (30 Nov; BRIEF_0158_C item 17, mostly still to build). No newer release
yet. Commits on NOVA's `v6.6` branches (aos-MediaLib, aos-FileCoreLibrary) and `nova` (aos-AVP) from 25 Nov to 5 Dec.
**Owner (6 Dec): everything here that affects us goes into the next run (0.158.21–0.158.23), with the 6.6.6–6.6.9
items (moved forward from 0.160).**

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

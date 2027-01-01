# Page sheet: Discover and request (Seerr), person pages, Coming to Your Library

Drawn 22 Dec 2026 at the owner's request. **Approved for building (owner, 1 Jan 2027)** ahead of the owner's close look,
as with users and tags: small changes may follow after the owner sees it built. Built in 0.163.1 (`docs/0.163/BRIEF_0163_1.md`).
**Sonarr and Radarr:** their connections live in the one Services group of `pages/ARR_SPACE_NIGHT.md` (frame i06); this
sheet's Sonarr panel is that same connection.
Mock-ups `docs/design/proposals/discover-request-v1/tv/01`–`12` (Drive "2026-12-22 Discover and request (Seerr) v1").
Earlier thinking: `docs/REVISIT_LATER.md` › Seerr (25 and 30 Nov). The owner runs one Seerr with Sonarr and Radarr
behind it, one Radarr for every quality, so **Request has no HD / 4K choice**.

## What needs what
- **Seerr** (address and API key): requests, their state and download progress, Search's Not in Your Library,
  Discover, TV gaps, collections, person pages' Request, Your Requests, the "on its way" cards on Home.
- **Sonarr** (optional, address and API key): only the calendar of upcoming episodes on Home.
- **TMDB** (already used): titles not in the library, collections, people, Trending / Popular / Coming Soon (Trending
  from Trakt when signed in).
- Without Seerr nothing here shows, and the app is as today.

## The one state pill (everywhere)
Request · Requested · Waiting for approval · Downloading n% · In your library · Out <date> (not released yet).
Read from Seerr; refreshed when a page opens and every minute while it is open.

## Frames and actions
| Frame | Screen | Actions |
| --- | --- | --- |
| `01` | **Search results:** In Your Library first (a show with missing seasons says so in its pill); **Not in Your Library** ("through Seerr") below, each with its pill | OK → the title's page (`03`); Right / Down as the approved Search lists |
| `02` | **Search before typing:** **Trending This Week** (Trakt), **Popular** (TMDB), **Coming Soon** (films and new seasons), four cards each, then the approved Genres and People. Cards show a small tag when in the library, requested or downloading | OK → the title's page |
| `03` | **Details of a title not in the library:** the one hero with a "Not in your library" pill; buttons **Request** (first) · Trailer · More; tabs Details · Cast & Crew · More Like This (no Episodes for a film) | Request: film → sent at once with the Undo notice; show → `04` |
| `04` | **Request a show:** side panel: All seasons (and future ones) · each season ticked (released ones ticked by default) · Request as · **Request n seasons** · Cancel | Request → `05` |
| `05` | **After a request:** the first button shows the state ("Season 1 · 43% · about 20 min"), the pill too; Undo notice "Requested: Seasons 1 and 2" | Undo cancels the request in Seerr |
| `06` | **TV gaps:** a show in the library: missing episodes greyed "Not in your library" in their season; under the season a row **Request the rest of Season n**; a missing season greyed with **Request Season n** | OK → request (Seerr asks for whole seasons; Sonarr fetches only what's missing) |
| `07` | **Collections:** a film in a TMDB collection: More Like This opens with **In This Collection** ("2 of 4 in your library"); owned films as usual, missing ones greyed with their pill | OK on a missing film → its page (`03`) |
| `08` | **Person page** (whole page): portrait, name, roles, born, short biography (TMDB); buttons In your library: n · All n titles · Trakt; rows **In Your Library**, **Known For** (with pills), **All Titles** newest first, each with its pill | OK on a title → its page; opened from Cast & Crew and from People in Search |
| `09` | **Home › Coming to Your Library** (row, after Continue Watching): downloading first with its pie, then upcoming episodes (Sonarr: "Tonight · S3 E5", "Friday · S4 E1 · new season") and requested films ("Out 14 Feb · requested"), soonest first; upcoming cards slightly greyed | OK → the title's page; when it arrives it moves to Recently Added |
| `10` | **Settings › Services**, new groups **Requests** (Seerr ›, four switches: titles not in your library in Search, Discover on Search, missing episodes and seasons, missing films in a collection) and **Coming to Your Library** (Sonarr ›, Row on Home, How far ahead 3 · 7 · 14 · 30 days) | Seerr › `11`; Sonarr › the same panel without Request as |
| `11` | **Seerr panel:** Address · API key (typed with the one keyboard, or pasted from the phone app; never shown in full; never in backups or diagnostics) · **Test** ("Connected · Seerr 2.4 · 3 users") · Request as (Seerr's users) · Ask before requesting (off) · Disconnect Seerr | Test runs at once; Disconnect asks first |
| `12` | **Files › Your Library › Your Requests:** On Their Way (state pill, progress bar while downloading; focused row offers **Cancel request** where Seerr allows) · Arrived (last 30 days) | OK → the title's page |

## Judgement calls (Claude, 22 Dec)
- Request is one press for films; shows open the season picker. No quality choice (one Radarr, one Sonarr).
- Discover replaces nothing: Genres and People stay below it; with Discover off, the landing is as approved.
- Person pages use TMDB; "Known For" is TMDB's order.
- Coming to Your Library needs Sonarr only for the calendar; without it the row shows only what Seerr has on its way.
- Each feature has its own switch, all on once Seerr is connected.
- Diagnostics: Seerr / Sonarr reachability, response times and failures, never addresses or keys (RULES privacy).

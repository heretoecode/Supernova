# Page sheet: Details

> **Replaced 27 Dec 2026 (owner, #321):** wherever this sheet says *underline* for an open tab or the top bar's path, read the top bar's **grey box** (RULES §3). No underlines anywhere.

The one place to build Details from (CLAUDE.md "Definition of done"). **Rewritten 21 Nov 2026** from the owner's
review (rounds 1–6, all approved); replaces every earlier version. Mock-ups `docs/design/proposals/details-v3/tv/`
(`01`–`28`; Drive › From Claude › 2026-11-21 Details). Rules: `docs/design/RULES.md` (§3, §4, §8, §10, §11, §14,
§14c, §14d, §16, behind the top bar, long lists, no lone word). Where an older mock-up or doc differs, this sheet wins.

## Four kinds
Movie, TV show, season, episode. Single-season shows have no season page.

| Kind | Tabs (hidden when empty; all drawn at once, never popping in) | Opens on |
| --- | --- | --- |
| Movie | Details · Extras · More Like This | Details |
| TV show | Details · Episodes · Extras · More Like This | Episodes |
| Season | Details · Episodes · Extras · More Like This | Episodes |
| Episode | Details · Episodes · Extras · More Like This | Details |

## Whole page
- One page: the hero, then the tabs below it. Speckled background. **Side margin 52 px** (the top bar's edges) for the
  hero, tabs, headings, the Details tab and the start of rows. Rows run off both screen edges, never cut at an
  invisible line (also on the left once scrolled).
- **On a tab** the page scrolls so **the hero's foot (about 56 px) peeks above the tabs**; no title or logo is
  repeated; no scroll arrows on the page.
- **Behind the top bar** (`tv/16`–`18`): scrolled content runs on behind the bar blurred and dimmed, fading out at the
  bar's foot; never a solid band or hard line; the bar's words on top. While focus is below the hero, its buttons
  are at rest (never white).

## Hero (the one shared hero, RULES §14d; `tv/01`, `tv/25`)
- 1816 × 820 at x 52, y 112; 1 px white edge with inner shade; dark shade from the left; text block bottom-left,
  anchored up from the buttons.
- **Logo** (official artwork, placed per RULES §19; the name in house style when none).
- **Title line:** episodes only, "Season 1 · Episode 3 · The Long Tide". **Seasons have no title line:** the facts
  line starts with "Season 1" in medium weight.
- **Facts line:** age badge (no dot after it) · year (show: "2024–2025") · length (movie/episode running time;
  season "10 episodes"; show "2 seasons") · up to four genres.
- **Description:** two lines.
- **Buttons** fixed at the bottom left: Play / "Resume S1 E3 · 31 min left" (or the streaming button) · More.
  Focus starts on the first. The tabs sit at the same height as Home's first row heading.

- **Next episode label (owner, 25 Nov; placement A, above the logo; `next-episode/tv/01`, `03`):**
  a running TV show whose next episode airs within 7 days shows a small outlined label with a calendar icon: "New
  episode today" / "tomorrow" / "Sunday", or "New episode every Sunday" once the last three aired on that weekday.
  Not on ended shows or unknown dates; not focusable; the same on Home's hero. Details tab › Status reads "Returning
  · S2 E4 on Sun 30 Nov" when the date is known (no extra row; `tv/04`). Full spec: BRIEF_0158_B › Next episode on the hero.

## Tabs
Plain words with icons; **the player's tab behaviour** (RULES "One tab behaviour everywhere"): focus = the white
box, sized to the word, clear of the line; inside the tab the open tab keeps a white underline, never a grey box,
never overlapping the line. Line under the tab row = the
library toolbar line (white 35%, about 2 px, fading at both ends). Moving along switches the tab at once; Up lands
on the open tab; Down goes to the tab's first row.

## Details tab (one screen, nothing focusable; `tv/02` movie, `13` show, `14` season, `15` episode)
- Three columns with icon headings: **Reception** (IMDb, Rotten Tomatoes, Metacritic, TMDB, awards; rows about 76 px,
  28 px values) · **Key information** · **Technical information**; soft labels, white values, quiet "Unknown",
  faint fading row lines; both right-hand columns the same number of rows.
- **Reception (owner, 12 Dec, R119, `details-0158-25/tv/01`):** always five rows, IMDb · Rotten Tomatoes · Metacritic ·
  TMDB · Awards; a missing score reads "Unavailable" in the quieter colour; spaced so its first and last rows line up
  with the two columns beside it.
- Then **Cast** and **Crew** side by side, seven each, 2:3 portraits 112 × 168 with the artwork edge, name and role
  under (show: "Main cast"; season: "Season cast"; episode: guests included).
- **Faces (with Seerr, 0.163.1, #364):** a face under Cast and Crew can be selected; OK opens the person's page
  (`DISCOVER_REQUEST.md` `08`). Without Seerr nothing here is focusable, as before.
- **Long lists** (studios, countries, languages, subtitles, mixed formats): at most two, then "and N more"; mixed
  technical values across files: the most common first. Never a full line. **A show and a season (#318, 0.162.1)** sum
  up their episodes' files: Video "1080p HEVC · 14 episodes, and 2 more" (2 more kinds), Size "Average 493 MB · total
  9.9 GB" ("At least 9.9 GB" while a size isn't known), Files "20 episodes", Location "USB drive · Harbour Lights";
  the Status row says the seasons once. A film's and an episode's Location reads the same way, never a path.
- **The tab never moves (#317):** Down on it does nothing, Up goes back to the hero. On the tabs with rows, a row
  already whole on screen never scrolls the page (#319); the page scrolls only by whole rows (#320).

| Row | Movie | Episode | Season | Show |
| --- | --- | --- | --- | --- |
| Date | Released | Aired | Aired (first – last) | First aired |
| Second | Runtime | Episode "Season 2 · Episode 3"; Runtime | Season "2 of 2"; Episodes "8 · 8 in your library"; Episode length "Average 50 min"; Total running time | Status "Returning · 2 seasons"; Episodes "18 · 16 in your library"; Episode length; Total running time |
| People | Directed by, Written by | Directed by, Written by, Guest stars | "Ruth Kane and 2 others" | Created by |
| Other | Genres, Studio, Country, Language, Original title, Budget | Genres, Network, Country, Language | Genres, Network, Language | Genres, Network, Country, Language |
| Technical | Resolution, Video, HDR, Frame rate, Audio, Audio languages, Subtitles, Size, **File**, **Location** | the same | the same with "Average 2.9 GB · total 23.2 GB", **Files** "8 episodes", Location = the season folder | the same, Location = the show folder |

No Container (the file name shows it), no Revenue, no Bitrate (list-view column only). Reception on a season or
episode shows its own scores where they exist, otherwise "Unknown".

## Episodes tab (`tv/06`, `tv/26`)
- One shared row per season, heading "Season 1" (not focusable; no icon, owner 1 Jan 2027, #387). An episode's own page lists its whole show the same
  way; there Down from the tab lands on the episode itself (R387, 0.161.1).
- **Season card first in each row (A, `tv/26`):** same size as an episode card; the season's own 2:3 poster whole on
  the left; "Season 1", "10 episodes · 2 watched" (or "not started" / "all watched"), "Open season ›". OK opens the
  season page; long-press opens the season's menu: Tags ("For the whole show") · Delete season (R332, 0.161; a season's own artwork isn't built, J45). Not on single-season shows, not on
  a season page's own Episodes tab.
- Episode cards: row design A, corner badge. **OK plays the episode.** **Long-press** (`tv/17`), beside the card on
  whichever side has room: Playback (Resume · n min left / Play, Play from the start) · Library (Mark as watched,
  Reset watch status (R245: a started episode has both, a watched one only the reset), Mark earlier episodes as watched
  (those of its season that aren't yet; only when there are some), Tags ("For the whole show"), Fix match (this
  episode), Remove from library) · Files & Media (Subtitles, Delete episode file) (R114, 12 Dec; R402, 0.161.1). The
  card keeps its focus ring while its menu is open (R113).
- **Gaps (with Seerr, 0.163.1, #364; `DISCOVER_REQUEST.md` `06`):** a missing episode stands greyed in its season, "Not
  in your library"; under the season a row offers **Request the rest of Season n**, or **Request Season n** for one
  that isn't there at all.
- **An episode that can't be reached stays**, with "Source offline" or "Missing media" as its second line; in the
  choice of versions such a copy is greyed and says why (R388, 0.161.1).

## Extras tab (`tv/18`, `tv/19`)
Shared rows, one per kind, Trailers first; most specific first (episode, season, show). YouTube's red mark the size
of the streaming logos, centred on each card. OK plays it in a **floating window of 1280 × 720 at 1080p** (owner, 27 Nov, mock-up `tv/29` approved: smaller than "as large as
possible", so it feels like playing on top of Supernova; YouTube still serves HD at that size), centred, rounded
corners and the artwork edge, a soft shadow, page and top bar blurred and dimmed behind, no title,
**no YouTube controls**, a thin progress line at the foot; Back closes.

## More Like This tab (`tv/04`, `tv/20`)
A film of a collection opens it with **In This Collection** (with Seerr, 0.163.1, #364; `DISCOVER_REQUEST.md` `07`): its
missing films greyed with their pill; OK opens that film's page.

"In Your Library" first (OK opens its Details; **long-press**: Playback (Resume / Play, Play from the start) ·
Library (Add to Watch Next, Mark as watched)). Then one row per service, headed with the service's logo and
**"On Netflix"** ("On Prime Video" …); the logo centred on each card; OK opens the title in that app.

## More menu (`tv/05`)
Beside the button, sized to its longest item, an icon each (no two alike), centred Title Case headings. Only what
makes sense (no Restart on an unstarted title).
Playback: Restart movie / episode (a show and a season: "Restart S1 E1", what Play goes on with, #304) · Library: Mark as watched, Reset watch status (R245), Fix match (pencil icon), Remove from
library (crossed-off list) · Files & Media: Copy to this device (a show: this season, the whole show; #329, TRANSFERS.md), Subtitles, Artwork, Full description, Delete file · foot, after a line:
**TMDB page QR code**. **Users and tags (0.161, USERS_TAGS.md):** a Tags row in the Library group opens the shared Tags list; a season's More has it too (Series details · Episodes · Tags · Delete season).

## Actions and where they lead

| Action | Leads to |
| --- | --- |
| Play / Resume | Preparing playback, then the player; Back returns here, focus on the same button |
| Streaming button / service card | The title's own page in that service's app; failing that, the app's search for the title; never only the app's front page (R120) |
| Restart | Preparing playback from the start |
| Mark as watched / Reset watch status | Changes at once, no notice; the menu row flips. A show asks which part first: "Watched state", the entire series or one season (kept from before; listed in POLISH_AFTER_0160) |
| Mark earlier episodes as watched | The episodes before this one in its season, at once, no notice; the show goes on with this one (R402, 0.161.1) |
| Fix match | Files › Library Care's Fix match page (`fix-match-0158-25/tv/01`–`03`, approved 12 Dec): a movie matches the movie, a show the whole show, an episode that episode; Back returns here |
| Remove from library | Removed at once; back to the page you came from, the poster gone; Undo notice (`tv/07`) |
| Subtitles | Side panel about 560 px (`tv/08`): Built In · Subtitle Files ("None beside the video", no ›, when there are none) · Online; OK ticks |
| Find subtitles online | On top of Subtitles: **the player's Download subtitles list** (PLAYER.md, P69/P100, `refine-0158-19/tv/04`; R116): Language ‹ English ›, "Searching OpenSubtitles…" in the list, title and pills, release name on the focused row only; OK downloads and ticks |
| Artwork | Side panel (`tv/09`; scrolling `details-0158-25/tv/02`), no title or footer, **no names under the pictures**; the For row stays fixed, pictures pass under it with a fade and arrow top and bottom (R117–R118): For (Hero and rows · Library page) fixed at the top; pictures scroll beneath it with arrows in the margin; **Suggested** badge; tick on the current; the hero previews the focused picture |
| Full description | Page blurred; a box about 960 px wide: the title (bold), then age badge · year · runtime · genres (soft label colour), then the text at 28 px with 46 px lines; Back closes (owner, 18 Dec 2026, R224; `full-description-0159-2/tv/01`) |
| Delete file | Warning (`tv/21`): "Delete <title>?"; the file name on its own line, its facts under it; Clean Up (history, Trakt when connected, empty folder on); Keep file focused. Several versions: the ticked list (LIBRARY.md). The page closes once the whole title has gone; with a version left it goes on with that one (R398, 0.161.1) |
| Delete episode file | The same warning; with earlier episodes in the library (`tv/28`): **Also delete ‹ None · Watched only (n) · All earlier (n) ›** naming the range ("E1 – E10 except E7"), starts on Watched only when any is watched; total; "Delete n files". Several copies of the episode: the ticked list of versions |
| Delete season | The ticked list, as for a show (LIBRARY.md › Delete warnings): "Delete Season 2?" |
| TMDB page QR code | The code alone, page blurred; Back closes (`tv/12`) |
| Season card | That season's page (`tv/25`) |
| OK on an episode | Plays it |
| OK on an Extras card | The Extras player |
| OK on More Like This (library / service) | Its Details page / the service's app |
| Long-press (episode, library title, season card) | Its menu beside the card |
| Back | From a tab's rows to the tab row, then to where Details was opened from, focus restored |

## Never opens from Details
NOVA's old Details screens, the old "Change info of all episodes" panel, the old Fix match side panel, NOVA's
subtitle dialogs (the subtitle wizard and the old downloader, R115–R116), Android's keyboard, YouTube's own player controls.

## Bugs to fix on 0.158.7 (owner's photos, 21 Nov)
Hero clipped left and right by an invisible frame (DT3); rows cut off at both ends (More Like This); a solid band
under the top bar instead of the blur; the tab focus box too big and overlapping the line, and a grey box (also
overlapping) on the open tab instead of the underline. See BRIEF_0158_B › Details review, round 3.

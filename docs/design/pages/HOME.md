# Page sheet: Home

> **Replaced 27 Dec 2026 (owner, #321):** wherever this sheet says *underline* for an open tab or the top bar's path, read the top bar's **grey box** (RULES §3). No underlines anywhere.

The one place to build Home from (CLAUDE.md "Definition of done"). For 0.158. Latest decisions as of 18 Nov 2026.

Sources: `docs/design/RULES.md` (§1, §2, §14, §16, §17, §23), `docs/0.157/OWNER_NOTES.md` §11 (hero change), §19 (rows,
move mode), §33 (Home first pass to "Home done", 13 Nov), §39 (onboarding). Mock-ups in `docs/design/proposals/home-v2/`:
`01-home`, `02-row-heading-and-move`, `03-customise-home`, `05-v3-add-a-row`, `06-v4-add-a-row-focus`,
`07-v4-icon-picker`; the hero as Details (`details-background/21`). Where a mock-up shows the SUPERNOVA wordmark or a top-bar
underline, this sheet wins.

## Whole page
- Plain charcoal `#16181C` (since 0.157.2). **No side margin:** rows run off both edges (owner); the hero and row
  headings start at the top bar's left edge.
- 0.158 top bar (RULES §2 note): Home opens as focus lands on it; first launch after a reboot opens Home.

## Hero
- **The logo (#277, owner, 25 Dec 2026):** as on Details, a logo that isn't there yet leaves its place empty and fades in
  when it comes; the name shows only once there turns out to be no logo. The next and previous heroes' logos are asked
  for ahead.
- **Same design as Details** (1776×820 at 1080p): logo artwork (or the name), metadata row (Age rating · Year · Length ·
  Genres, four at most), two-line description, no tagline, one button fixed at the bottom left, **More** (owner, 19 Nov: replaces "Play / Resume, then More";
  its menu: Details, Play / Resume, Library, Files & Media), artwork edge, the first row peeking below (at least its heading, any amount of its cards; never only the hero; owner, 19 Nov). **Carousel dots** under the hero.
- **TV shows on the hero (owner, 19 Nov):** a new episode appears **as that episode** ("Next Episode · S2 E5")
  only when you are watching the show and have watched up to the episode before it (built this way: every earlier
  episode of the season watched, the new one added after your last watch). A new episode of a show you haven't
  started never appears as that episode. Trending and Popular on Trakt are separate and may show any show.
  Decided (owner, 19 Nov): (1) a recently added show you haven't started stays a candidate **as the show** (from
  Recently added); (2) **a new season counts**: finish season 2 and S3 E1 is the next episode, "Next Episode · S3
  E1"; (3) **no time limit** on "watching": a show you followed long ago still gets its next-episode hero.
- **Changing hero (§11; P128, owner 11 Dec, replaces the cross-fade):** the whole card slides like a row (picture,
  edge, logo, facts and More together): the next comes in from the right as the current one leaves to the left (Left
  on the remote: the other way), about 600 ms, easing out, a sliver of the previous and next hero showing at the left and
  right edges, at rest and during the move (owner, 17 Dec: a sign there are more; replaces "during the move only"; `hero-slide/01`). The next and previous artwork are loaded first, so there's never an empty card;
  focus stays on More, which arrives with the new card; dots glide; presses during a change finish it at once; automatic changes
  pause while focus is on the hero and never happen while a row is focused; the first comes one interval (8 s by
  default) after the last key press, not 30 s (owner, 10 Dec; R40; RULES §14); follows "remove animations".
- **Held Right or Left (#299, 0.162.1):** one hero follows another every 200 ms at an even speed. The page stands at its
  top for as long as the remote is on the hero, so the hero never changes size or place. Pictures are asked for eight
  heroes ahead; one that still comes late fades in.
- Going into Details from the hero, the card stays exactly where it is (the Home-to-Details glide).

## Rows
- One card size: 16:9, 400×225 (focused 432×243), 40 px gap, a sliver of the next card at the edge.
- **Row design A (owner, 19 Nov; RULES §14c; replaces the caption box under each card):** title and one soft line
  over the bottom of the artwork on a dark fade; progress as the corner badge, never a bar; no play icon on library
  items.
- **Replaced 21 Nov (RULES §14d): headings are not focusable; no Move or Hide on Home; ordering lives in Customise Home; cards 40 px apart, focus grows 8%, no overlap.** Old: Row heading with its icon. **Move and Hide** appear beside the heading as plain buttons (no filled circles; Hide a
  minus circle) when focus reaches the heading. Down from a card lands on Move; Down again on the next row's first card;
  Right from Move to Hide.
- Rows a left arrow appears beside: the whole row moves right to make room (never just the first card) (RULES §16).
- **Coming to Your Library** (0.163.1, #364; `DISCOVER_REQUEST.md` `09`), after Continue Watching, once Seerr, Sonarr or
  Radarr is connected: what is downloading first, then what is soonest. OK opens the title's page.
- **Something for Tonight · Under 90 Minutes · Hidden Gems** (0.163.1, #371; `AI_PICKS.md` `03`), after Coming to Your
  Library, each with soft words beside its heading and its own line on the cards (length and rating; for Gems the month it
  was added). On at first; each can be hidden in Customise Home. Tonight changes at 05:00. A row with nothing in it isn't
  there. **Your own library pages** can be rows too (#370), up to 15 titles.
- **Move mode** (app-wide gesture): the heading lifts with ⌃⌄ and "Row 1 of 6 · OK when done", other rows dimmed; Up /
  Down moves it live; OK or Back puts it down; focus locked to the row meanwhile (never escapes to the hero or top bar).
- Continue Watching updates as soon as playback ends.

## Customise Home (`03`)
Opened from the **Customise Home** button at the bottom of Home, below the last row (as today).
Floating side panel on the right; changes apply live; Back closes.
- **Two groups (0.158; corrected here 21 Dec 2026): Shown On Home · Hidden.** Every row, built-in or your own, sits in
  one of them, in Home's order. Built-in rows: Continue Watching, Recently Added, Watch Next, Coming to Your Library (the
  calendar, once a server is connected; 0.163.1), Trending on Trakt (the rising arrow), Popular on Trakt (the star; R246), Recently Watched, Because You Watched.
- A focused row offers **Move · Hide** (a hidden one **Show**); your own rows also open their settings. Move uses the
  move gesture (RULES §16). **Add a row** below.
- The panel keeps at least 24 px clear of the Customise Home button (R247).
- **Add a row / a row's settings** (`05`, `06`), opening on top of Customise Home (panel behind darkened): Row name (one
  keyboard), Icon (opens the icon picker), Includes, Genres (+ Match), Years (the one Year list, RULES §10), Minimum rating, Sort by, Order, Maximum
  items (10 · 15 · 20 · 25 · 30), Add new titles automatically; Delete row at the foot apart by a plain line.
  Add a row and a row's settings are one panel, 732 px wide (R251); stepped values show ‹ › (R250); Row name is typed
  in its own row, the keyboard straight under it (R248).
- **Icon picker** (`07`; redrawn `home-v3/tv/18`, owner 21 Nov): opens under the Icon row, the panel's width,
  never covering the Icon row; a grid of icons with names, tick on the current one, no box on tiles at rest. Automatic icon:
  the first genre chosen gives its icon; no genre, a plain list icon.

## Actions and where they lead

| Action | Leads to |
| --- | --- |
| Focus lands on Home in the top bar | Home opens (no OK) |
| Down from the top bar | The hero's first button |
| Left / Right on the hero | Previous / next hero (as above); focus stays on the same button |
| More (hero, the one button) | Its menu beside the button, **Playback first (owner, 26 Nov)**: Playback (Resume S2 E3 / Play · Play from the start; focus starts on Resume / Play), then Details, then This Title (Mark as watched · Tags, when users and tags is built (USERS_TAGS.md) · Exclude from hero); Play / Resume → Preparing playback, Back returns to the button |
| OK on the hero artwork / Down then Up | Details for that title (card stays in place) |
| OK on a row card | That title's Details; Back returns with focus on the same card |
| OK on a streaming-only card | The title in its service's app (no Supernova page) |
| Long-press / Menu on a card | The library long-press menu beside the card (LIBRARY.md) |
| Move or hide a row | Customise Home only (row headings aren't focusable since 21 Nov, RULES §14d) |
| Customise Home (the button at the bottom of Home, below the last row; owner, 18 Nov) | Customise Home panel on the right; Back returns to the button |
| A row in Customise Home (›) / Add a row | Its settings on top of Customise Home |
| Icon | Icon picker; OK chooses and returns |
| Delete row | The delete warning ("Keep row" focused first); Back returns (approved 18 Nov) |
| Back from the rows | First to the hero, then to the top bar |

## Onboarding on Home (0.159; noted here so Home leaves room)
The welcome and its steps sit in Home's space until videos are added or a backup restored (RULES §23); built with
Settings in 0.159.

## Never opens from Home
NOVA's old browse screens, the old Edit row / Home settings dialogs, filled-circle row buttons, the old long-press dialog,
Android's keyboard.


## Latest (owner, 21 Nov): see BRIEF_0158_B › Home review and RULES §14d
One hero and one row; no Move / Hide; trimmed More menu with Exclude from hero (list in Files › Library Care,
approved in principle, settle at the Files walkthrough); filling carousel dot; Customise Home with Move · Hide · Edit
on the focused row; row settings on today's rules. Mock-ups `home-v3/tv/01`–`18`. Where older lines above differ,
this wins.

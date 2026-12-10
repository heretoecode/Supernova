# Walkthrough: 0.158.22 (10 Dec 2026)

Install **0.158.22** (Settings › About must say 0.158.22). The items not proven first, then page by page in the app's
order. Note anything that looks or behaves wrong; judge colours from Hold-Home screenshots only.
**★ = built but not proven by a render or test on the Shield: look hardest at these.**

## Not proven: look at these first
1. ★ **Cold start onto Home** (quit Supernova, open it again): Home opens at its top, the hero's top edge fully below
   the top bar, focus on Home in the bar (R23). Do this a few times, including after the Shield wakes.
2. ★ **Movies and TV Shows, scroll fast row by row** to the bottom: after the first screen, no card should arrive
   empty and then pop in (R24).
3. ★ **Home hero's More menu:** the focused row is white with **black** words and icon (P101). Hold-Home screenshot
   please; the grey seen before was in a video.
4. ★ **Files › Library Care:** the seedbox's second, empty "media" folder record should be tidied by self-repair
   (R14). The next diagnostics report should show it gone.
5. ★ **Files › This Device** soon after opening the app: it should draw at once even while self-repair runs (item 17).
6. ★ **Send a diagnostics report** after a day's use: search timings (`search_results`), library reads against
   reuses, `artwork_ready` times, This Device time, focus slips (should be far fewer than 51), and no
   SubtitlesDownloaderActivity2 screen.

## Page by page
1. **Top bar (every page):** behind the bar, a deeper charcoal fade, no bright poster showing through (P113;
   Hold-Home screenshot for the colour). The clock is the same on every page and in the player (P111).
2. **Home:** leave the remote alone on the hero: the pill fills over the interval, moves to the next dot when the
   hero changes, and keeps filling after the hero is redrawn (P97).
3. **Details** (open from the Home hero): the hero's picture is there in the first frame, no blank card (P102). The
   age rating matches Home's for the same film (P103). The top bar marks the page you came from (Home, Movies, TV
   Shows, your page, Search) (item 7).
4. **Search:** type a few letters: library results appear at once, online results after (R11). The right-hand
   column's first line sits level with the search box (P107).
5. **Player:** with Video frames or Chapter pictures on, seek: the picture sits at the top inside the box, the time
   under it, never clipped; times read "7:41 / 46:30 · Ends 21:50", no leading "0:" under an hour (P105). An
   episode's title line starts with the age badge, all on one line (P106). Preparing playback's title block as
   approved, and the same on the player (P110).
6. **Player › Download subtitles:** one panel from the first moment ("Searching OpenSubtitles…", then the results);
   no other window flashes up first (P100/P104).
7. **Files:** Videos only / All files: the button keeps one width when switched, nothing beside it moves; a film
   strip for Videos only, stacked files for All files (P108). Scroll down a page and back up: each section's heading
   comes back into view; the first section scrolls right back to the top (P109). This also applies in Settings.
8. **Files › Connections › Found On Your Network:** plain names (e.g. "Sonos One", "Brother printer", "Unnamed
   computer"), the kind, model and address on the second line, an icon per kind (P114). Down, Left or Right at the
   foot of Connections stays put (item 17).
9. **Settings:**
   - **Subtitles › OpenSubtitles:** the sign-in page and the account panel as drawn (`05b`, `05c`).
   - **System › Backup:** In This Backup (`14b`); Restore shows its progress and Restart now in the row (`15`). The
     Restore list: each backup with the backup icon, no empty space under the note (P98).
   - **About:** Services › and Open-source licences › open their lists beside the page; OK on an item opens its pop-up
     (`18`, `18b`, `19`, `19b`).
   - **Library › Finding Videos › Skip folders named › Add a name:** a page with the keyboard beside it
     (`scanning-rules/tv/03`).

## Judgement calls
All 21 are in `JUDGEMENT_CALLS_0158_F.md` › Step 2, built as recommended on the owner's word (9 Dec).

## Not built in this step
- Nothing from step 2's list is left unbuilt. Not proven on the Shield: R23, R24, P101, R14, item 17's timing (above).

# Walkthrough: everything from 0.158.21 to 0.158.24, page by page (10 Dec 2026)

One list for all four steps (0.158.21, .22 and .24; there is no .23), built from coding's three walkthroughs.
Install check: Settings › About says **0.158.24**. **★ = not proven: look hardest at these.** Colours from Hold-Home
screenshots only; photos and videos for layout, focus and timing. Notes go into `REVIEW_0158_24.md`.

## 1. Every page: the top bar
- [ ] ★ Behind the bar a deeper charcoal fade, no bright poster showing through (P113; screenshot).
- [ ] One clock, white, the same on every page and in the player (P111, R34).
- [ ] Opening a page from the bar never drops focus into the bar unasked.

## 2. Home
- [ ] ★ **R39, the big one:** leave Home alone for ten minutes with the hero changing by itself, then Left / Right on
      More a few dozen times. Smooth, never closes. (The diagnostics report's Memory line confirms it stays flat.)
- [ ] ★ Cold start (quit and reopen, a few times, once after the Shield wakes): opens at the top, the hero fully
      below the bar, focus on Home in the bar (R23).
- [ ] On the hero, Left / Right on More: focus stays on More, never jumps to the top bar (R26).
- [ ] The pill fills over the interval, moves to the next dot when the hero changes, keeps filling after a redraw
      (P97). The cross-fade looks as before.
- [ ] ★ The hero's More menu: focused row white with **black** words and icon (P101; screenshot).
- [ ] Remove a Continue Watching card with a long title: both buttons whole, the title shortened with "…" (R25).

## 3. Movies and TV Shows (the library pages)
- [ ] ★ Scroll fast, row by row, to the bottom: after the first screen no card arrives empty and pops in (R24).
- [ ] TV Shows › a show › Delete all episode files: the warning appears, no crash (R19). Cancel unless you mean it.

## 4. Details
- [ ] Opened from the Home hero: the hero's picture is there in the first frame, no blank card (P102).
- [ ] The age rating matches Home's for the same film (P103).
- [ ] The top bar marks the page you came from: Home, Movies, TV Shows, your page or Search.
- [ ] **Play on a title with two copies** opens **Play Which Copy** beside Play (`versions-and-folders/tv/01`): each
      copy on two lines (facts, then where it is and its size); the last played first, marked "Last played"; at the
      foot **Always play the one I choose**. With it on, Play plays your chosen copy at once.
- [ ] ★ With a copy chosen, make it unavailable (unplug the drive or turn off the connection), then Play: the other
      copy plays and a notice says why. The notice shows on Details as the player opens, not on the loading screen
      as drawn (judgement call 13).

## 5. Search
- [ ] Library results at once, online results after (R11). **Confirmed faster by the owner on 0.158.22.**
- [ ] The right-hand column's first line level with the search box (P107).
- [ ] Odd titles: no crash (R17).

## 6. Preparing playback
- [ ] The approved title block, the same as on the player (P110).

## 7. The player
- [ ] Seek with Video frames or Chapter pictures on: the picture at the top inside the box, the time under it,
      never clipped; "7:41 / 46:30 · Ends 21:50", no leading "0:" under an hour (P105).
- [ ] An episode's title line starts with the age badge, all on one line (P106).
- [ ] Menus: the focused row is black on white (P101).
- [ ] Download subtitles: one panel from the first moment ("Searching OpenSubtitles…", then results); no other
      window flashes up first (P100/P104).
- [ ] ★ **Watched at the credits:** stop a film or episode inside its end credits: it shows as watched, no Resume.
- [ ] ★ **Seedbox (SFTP) after the JSch update:** a few titles open and play as before.

## 8. Files
**The page itself**
- [ ] ★ The tab row matches Settings': straight under the top bar, the same words, icons and 52 px focus box, the
      line underneath (R27).
- [ ] Videos only / All files: one width when switched, nothing beside it moves, its own icon in each state (P108).
- [ ] Scroll down a page and back up: each heading comes back into view; the first section goes right back to the
      top (P109).
- [ ] ★ Scan library: the ⟳ on the right, the words growing leftwards, steps like "Looking in Seedbox › TV · 42%",
      never "Looking in media" (R33). No freeze afterwards (R20).

**Your Library / Library Care**
- [ ] ★ The seedbox's second, empty "media" record is tidied by itself (R14); the old cloud service's leftovers and
      the hidden second SFTP source are gone (R36).
- [ ] ★ Delete a video: no error from the removed cloud service; deleted once (R36).

**This Device**
- [ ] ★ Draws at once soon after opening the app, even while self-repair runs.
- [ ] ★ Drives read "label · model", Internal storage first, its second line "This device ·", its own icon (P115).

**Connections**
- [ ] Left on a row's first button stays put; Down, Left or Right at the foot stays put (R37).
- [ ] Found On Your Network: plain names, kind, model and address underneath, an icon each (P114).
- [ ] Edit a connection: a **Look for videos** row stepping As in Settings · Every 3 hours · 12 hours · Daily · Only
      when I ask; saved with Save.
- [ ] **Seedbox › Open** (two folders): the **Top Folders** page (`tv/04`), each folder with its count and Included;
      Open · Exclude on the focused row; Add a folder; the note underneath.
- [ ] Exclude the empty folder: stays listed, "Excluded · not looked in", a notice with **Undo** (`tv/05`); Undo or
      Include brings it back. Open browses a folder; Back to Top Folders, Back again to Connections.
- [ ] ★ Scan one source on the seedbox: scans as before (JSch update).

## 9. Settings
**The whole page**
- [ ] ★ The same tab row as Files, with the line under it; white box and underlines for focus (R27).
- [ ] ★ Section headings white and larger (R28).
- [ ] ★ Off switches a dim knob on a dark track; they no longer look on (R32; screenshot).
- [ ] ★ Second lines as in the mock-ups, none ending in a full stop (R31).
- [ ] Three or more choices show ‹ value ›; two are chips; an icon on each row; no line under a section's last row.
- [ ] Any way in (top bar, player, Details) opens the same page.

**Playback**
- [ ] ★ General has the sliders icon, Resume the resume arrow (R29).
- [ ] ★ Start a little earlier reads "5 seconds"; second line "Goes back a few seconds when you resume" (R30, R31).
- [ ] Streaming: **Stream buffer** ‹ Standard › stepping to Large and Extra large (`settings-v3/tv/20`).

**Subtitles**
- [ ] OpenSubtitles: the sign-in page and the account panel as drawn (`05b`, `05c`).

**Library: Finding Videos**
- [ ] The section as drawn (`scanning-rules/tv/01`).
- [ ] ★ Skip folders named: tick a name you have (e.g. Sample), Scan library: its videos leave; untick and scan
      again: they come back. Add a name opens a page with the keyboard (`tv/03`).
- [ ] ★ Skip small files under 100 MB, Scan library: samples and trailers leave, films stay.
- [ ] ★ Watch this device off: copy a video on; nothing scans until Scan library.

**System**
- [ ] What to back up: stepping onto Choose opens nothing; OK does (P82).
- [ ] Interface language: System has the grey tile with a sparkle, not the globe (P81).
- [ ] ★ List scroll arrows: a small chevron in the fade, no big triangle (P80).
- [ ] Backup: In This Backup (`14b`); Restore shows progress and Restart now (`15`); each backup with the backup
      icon, no empty space under the note (P98).

**About**
- [ ] Services › and Open-source licences › open their lists beside the page; OK opens an item's pop-up.
- [ ] ★ A licence pop-up: Read the licence has a page icon; Close is the panel's colour (P83).

## 10. Afterwards: one diagnostics report after a day's use
Settings › Report a Problem. It answers what eyes can't: R39's Memory line; start-ups (R38); search timings;
the import reading only your folders (R20, R35); `open_failed_at` lines with `file_there` (P54c); focus slips
(P116); no NOVA settings or subtitle screens. The new report layout itself is worth a look (crashes first, the
hours it covers, Frustration signals, Marked moments).

## Not built (don't look for these)
USB drives after the Shield wakes (N3) · TMDB rescrape reliability · inside a top folder (`tv/06`) · Missing files'
"Plays from …" pill · a Mark this moment key · a few diagnostics extras (dropped frames, audio drift, three
frustration signals).

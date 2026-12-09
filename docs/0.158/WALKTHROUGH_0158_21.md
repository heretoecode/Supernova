# Walkthrough: 0.158.21 (9 Dec 2026)

Install **0.158.21** (Settings › About must say 0.158.21). The items not proven first, then page by page in the app's
order. Note anything that looks or behaves wrong; judge colours from Hold-Home screenshots only.
**★ = built but not proven by a render: look hardest at these.**

## Not proven: look at these first
1. ★ **Files › Scan library** (or wait for the start-up look): the app should not freeze afterwards, and the next
   diagnostics report should show the local import reading only your added folders (R20).
2. ★ **Settings › Library › Finding Videos › Skip folders named:** tick a name you have (e.g. Sample), Scan library:
   that folder's videos leave the library. Untick and scan again: they come back.
3. ★ **Skip small files** Under 100 MB, Scan library: samples and trailers leave; films stay.
4. ★ **Watch this device** off: copy a video on; nothing scans until Scan library.
5. ★ **List scroll arrows** (Settings › System › Interface language; About's What's New): a small chevron in the fade,
   no big triangle (P80).
6. ★ **About › Open-source licences › a component:** Read the licence has a page icon; Close is the panel's colour
   (P83).
7. ★ **Send a diagnostics report** after a day's use: memory, the local import, `focus_lost` lines, and no
   VideoSettingsActivity among the NOVA pieces.

## Page by page
1. **Home:** on the hero, press Left and Right on More several times: focus stays on More, never jumps to the top bar
   (R26). Remove a card from Continue Watching with a long title: both buttons whole, the title shortened with "…"
   (R25).
2. **Search:** search for anything, including titles with odd names: no crash (R17).
3. **TV Shows › a show › Delete all episode files:** the warning appears; no crash (R19). (Cancel unless you mean it.)
4. **Files › Connections › Edit a connection:** a new **Look for videos** row: Left / Right steps through As in
   Settings · every 6 hours, Every 3 hours, Every 12 hours, Daily, Only when I ask; saved with Save.
5. **Settings**, tab by tab beside `settings-v3/tv/01`–`20`: three or more choices show ‹ value ›; two choices are
   chips; each row has its icon; the focused row is white with black words; no line under a section's last row (P79).
   - **Library:** the new Finding Videos section (`scanning-rules/tv/01`); Skip folders named opens the list on the
     right (`02`): Add a name, Common Names (all unticked to start), Your Names; OK ticks and unticks.
   - **System:** What to back up: stepping onto Choose doesn't open anything; OK does (P82). Interface language's
     System choice has the grey tile with a sparkle, not the globe (P81).
   - Any way into Settings (top bar, player, Details) opens the same page.

## Not built in this step (carried on)
- **One scanner per source** (two processes scanned one connection on 8 and 9 Dec): step 2, with R14.
- **Files › This Device drawn off the main thread** (0.9–1.7 s): step 2.
- **Settings panels without a side-by-side render:** OpenSubtitles (`05b`, `05c`), Trakt (`11a`, `11b` have their
  own renders from 0.158.17), In This Backup and Restore progress (`14b`, `15`), Credits and licences (`18`, `18b`,
  `19`, `19b`), Add a name (`scanning-rules/tv/03`). They open as before; check them on the Shield.
- **R19's wider audit** of loaders built off the main thread: Search and the show page fixed; Library Care and
  self-repair not yet audited.
- **Scans only in the scanner process (R20):** not changed in this step (see judgement call 3).

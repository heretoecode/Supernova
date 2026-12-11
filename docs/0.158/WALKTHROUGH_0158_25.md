# Walkthrough: 0.158.25 (11 Dec 2026)

Install **0.158.25** (signed 11 Dec, run 48792311779) (Settings › About must say 0.158.25). The items not proven first, then page by
page in the app's order. Note anything that looks or behaves wrong; judge colours from Hold-Home screenshots only.
**★ = built but not proven by a render or test on the Shield: look hardest at these.**

## Not proven: look at these first
1. ★ **R41 held scrolling:** on Movies, hold Down for a few seconds, then Up: the grid moves at an even pace from row
   to row and eases out on the last row. One press still glides.
2. ★ **R45 + R51 Preparing playback:** play an episode and a film from a connection: the title (the show's logo for an
   episode), picture and age badge appear together, at once or within a third of a second, never one after another;
   it cross-fades into the first picture, and the player's facts line matches.
3. ★ **R50 sign-in pause:** if a connection's password is wrong, after three refusals in a row it shows **Needs a
   look** on Connections and stops scanning; fix it and press **Test**: it scans again. The next report should show
   no flood of refused sign-ins.
4. ★ **NOVA (16) another copy:** with a title that has two copies, make one unreachable (unplug the drive or switch
   the server off) and play it: the other copy plays and a notice says so. Play the next episode of a show with copies
   in two folders: it comes from the same folder as the last.
5. ★ **NOVA (18) refresh rate:** with refresh-rate switching on, play a 23.976 film and a 25 or
   50 fps video: the TV switches to the matching rate (23.976 / 24, 50), never a lower one.
6. ★ **NOVA (20) library matching:** rescrape a whole show: the plot and
   artwork refresh, your chosen poster stays, and the show keeps its original language.
7. ★ **R46, R47, R48, R49, R52, R53:** nothing to see on screen; the next diagnostics report should show library reads
   one at a time, no settings writes while playing, Files without the discovery freeze, subtitle files counted as
   found / not found / not looked for.

## Home
8. **R40** leave Home alone after pressing a key: the hero changes first 8 seconds after your last press (not at
   once), then every 8 seconds; the pill fills over each wait.

## Library pages
9. **R42** Movies and TV Shows' toolbars have no Customise page; your own pages still do.

## Files
10. **P118** open a connection with several folders: Top Folders shows **Open · Exclude · Remove**. Remove takes the
    folder away at once with a notice (Undo · Understood); Undo brings it back. With one folder left, Open browses it
    straight away.

## Player
11. **P117** pause / play and Settings are round glass buttons; focused, each is solid white with a black icon and
    lifts slightly. Settings is the cog alone, with no word beside it.

## Settings
12. **P120 About:** two columns. Left: This version (What's New, Earlier versions) and Credits (Services, Open-source
    licences); right: what's chosen. What's New is grouped by page with a date; Earlier versions go back to 0.133 (P119).
    Services show white logos and a 128 px QR code in place; a licence shows its site and QR code, and **Read the
    licence** shows the text on the right, with **Back to the list**. Nothing opens over the page.

## Not in this build
- NOVA's lip-sync and subtitle fixes (items 17, 19) and item 16's two engine fixes: they need an engine build.
- The TV changing refresh rate by itself (NOVA a9a5e043); older viewings never overwriting a newer watched status
  (NOVA 43e3d29); R49's Settings list.

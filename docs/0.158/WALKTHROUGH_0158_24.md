# Walkthrough: 0.158.24 (10 Dec 2026)

Install **0.158.24** (Settings › About must say 0.158.24). Steps 3 and 4 in one build; there is no 0.158.23. The items not proven first, then page by page in the app's
order. Note anything that looks or behaves wrong; judge colours from Hold-Home screenshots only.
**★ = built but not proven by a render or test on the Shield: look hardest at these.**

## Not proven: look at these first
0. ★ **R39 Home's memory (the big one):** leave Home alone for ten minutes with the hero changing by itself, then
   press Left / Right on More a few dozen times. The app should stay smooth and never close itself; the next
   diagnostics report's **Memory** line (near the top) should show native memory staying flat, not climbing.
0a. ★ **R38 start-up:** open the app from cold a few times, once from a TV-home-screen tile if you use them: each
   start appears in the report as a startup_ready line.
0b. ★ **The new report** (Settings › Report a Problem, then send a report after a day or two): the top says which
   hours it covers; crashes first with the last ten actions; then Frustration signals, Memory, Home hero, Spot-checks,
   Jobs, Playback, Looks and Marked moments. Report a Problem now saves an outline of the screen you were on.
1. ★ **Watched at the credits:** play a film or episode that has a credits or outro mark (TheIntroDB / IntroDB
   finds most), stop inside the end credits: it shows as watched and offers no Resume.
2. ★ **SFTP after the jsch update (2.28.9):** open a few titles on the seedbox, and run Scan one source on it:
   everything opens and scans as before.
3. ★ **Play Which Copy fall-back:** with **Always play the one I choose** on and a copy chosen, unplug the drive (or
   turn off the connection) holding that copy, then Play: the other copy plays, and a notice says "Playing the copy on
   …: the copy on … wasn't found". The notice shows on Details as the player opens (judgement call 13).
4. ★ **Send a diagnostics report** after some SFTP use: each `open_failed_at` line now says whether the file was there
   (`file_there`) and `waited_for_check` (P54c). That tells us whether the failures are stale rows or the server.

## Page by page
0. **Home:** the hero cross-fade looks as before; the pill keeps moving with each change.
0a. **Files:** the tab row sits straight under the top bar, its words and focus box the same as Settings' (R27); the
   clock is white (R34); Scan library's ⟳ on the right, its steps "Looking in Seedbox › TV · 42%" (R33); This Device
   lists drives as "label · model", Internal storage first saying "This device" (P115); on Connections, Left on a
   row's first button stays put (R37).
0b. **Settings:** the same tab row as Files (R27); white section headings, larger (R28); General with the sliders
   icon, Resume with the resume arrow (R29); Start a little earlier reads "5 seconds" (R30); second lines without
   full stops (R31); off switches a dim knob on a dark track (R32, judge from a Hold-Home screenshot).
1. **Details › Play** on a title with two copies (a film on the seedbox and on this device, say): **Play Which Copy**
   opens beside Play (`versions-and-folders/tv/01`): each copy on two lines, the facts ("4K · HDR10 · Dolby Atmos")
   then where it is ("Seedbox · /media/Films · 18.4 GB"); the one played last is first and says "Last played"; at the
   foot **Always play the one I choose** (a tick when on). With it on, Play plays your chosen copy at once.
2. **Files › Connections › the seedbox › Open:** with two folders it opens the **Top Folders** page (`tv/04`): each
   folder with its count ("179 videos · looked in at 10:32", or "Empty · nothing to play") and Included; on the
   focused row **Open · Exclude**; **Add a folder** (opens the connection's Edit page); the note underneath.
   - **Exclude** on the empty "media2": it stays listed, marked Excluded ("Excluded · not looked in"); a notice says
     it was empty, so nothing leaves the library, with **Undo** (`tv/05`). Undo, or Include on the row, brings it back.
   - **Open** on a folder browses it as before; Back returns to Top Folders, Back again to Connections.
3. **Settings › Playback › Streaming:** **Stream buffer** shows for everyone, ‹ Standard › stepping to Large and Extra
   large (`settings-v3/tv/20`). Parser synchronisation still only appears in NOVA's hidden advanced mode.

## Judgement calls
All 27 are in `JUDGEMENT_CALLS_0158_F.md` › Step 3 and › Steps 3 (additions) and 4.

## Not built in this build
- **N3 USB drives' library after the Shield wakes** (NOVA's fix): 21 conflicts in the import code that carries
  0.158.21's freeze fix; it needs the owner's USB drives to check. Proposed for the NOVA catch-up build.
- **Connection scans read only changed folders:** not possible as planned (a folder's listing brings its files in
  the same reply); see judgement call 15 for why, and what might work instead.
- **TMDB rescrape reliability (NOVA):** waits for NOVA's all-seasons feature, in the NOVA catch-up build.
- **Top Folders `tv/06`** (inside a top folder, the same Included / Excluded pattern): opens the existing folder
  browser instead (In library · Excluded · Not added; Exclude in its menu).
- **Missing files `tv/03`:** the "Plays from …" pill and Look again · Forget this copy are not built; Missing files
  keeps Find it again · Remove.
- **Step 4:** a one-press Mark this moment key (judgement call 25); items out of line by over 4 px and the same
  fact shown two ways (item 11); dropped frames and audio drift (the engine doesn't report them); three frustration
  signals (Play again after a failure, a title re-matched by hand, a restart straight after "Something went wrong").

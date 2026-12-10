# Walkthrough: 0.158.23 (10 Dec 2026)

Install **0.158.23** (Settings › About must say 0.158.23). The items not proven first, then page by page in the app's
order. Note anything that looks or behaves wrong; judge colours from Hold-Home screenshots only.
**★ = built but not proven by a render or test on the Shield: look hardest at these.**

## Not proven: look at these first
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
All 15 are in `JUDGEMENT_CALLS_0158_F.md` › Step 3.

## Not built in this step
- **N3 USB drives' library after the Shield wakes** (NOVA's fix): 21 conflicts in the import code that carries
  0.158.21's freeze fix; it needs the owner's USB drives to check. Proposed for the NOVA catch-up build.
- **Connection scans read only changed folders:** not possible as planned (a folder's listing brings its files in
  the same reply); see judgement call 15 for why, and what might work instead.
- **TMDB rescrape reliability (NOVA):** waits for NOVA's all-seasons feature, in the NOVA catch-up build.
- **Top Folders `tv/06`** (inside a top folder, the same Included / Excluded pattern): opens the existing folder
  browser instead (In library · Excluded · Not added; Exclude in its menu).
- **Missing files `tv/03`:** the "Plays from …" pill and Look again · Forget this copy are not built; Missing files
  keeps Find it again · Remove.

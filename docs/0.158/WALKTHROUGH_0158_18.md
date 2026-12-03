# Walkthrough: 0.158.18 (3 Dec 2026)

Install **0.158.18** (Settings › About must say 0.158.18). Go page by page in this order; note anything that looks or
behaves wrong, with a photo if you can. **★ = built but not proven by a render: look hardest at these.**

## First, two quick jobs
1. **Network file:** play one video from the seedbox. Whatever happens, then make a diagnostics report and send it:
   it now says why SFTP opens fail.
2. **Phone app:** type in Search with the phone app (the keyboard's Phone key is gone). Does the text arrive?

## 1. Start-up and Home
- ★ Launch: focus starts on Home, not in the top bar (P7).
- ★ No "Something went wrong · Back to Home" after an ordinary close and relaunch (P46/P54).
- ★ The current carousel dot fills (P8).
- ★ The hero changes with a smooth 600 ms cross-fade, old words out before new come in (P28).
- ★ Remove from Continue Watching on a row's long-press (P9).
- ★ The artwork edge's inner shade is soft, not a hard band (P29).
- ★ Moving along the top bar: focus moves at once, the page follows after a short pause (P41).
- ★ Menus and panels that scroll show a fade band with an arrow where there's more (P53, everywhere).

## 2. Details (film and show)
- The tab frame spans the screen; nothing clipped at the sides (DT3, proven).
- ★ Tabs: icon and word close together (P15), not big boxes (P16), the focused tab off the separator line (P17),
  every tab's content starts at the same height (P18); row headings the same size (Episodes, Extras).
- ★ "New episode every Sunday" pill: words centred, sitting just above the logo (P20).
- ★ Facts line shows the right counts straight away, no jump (P39).
- ★ Episodes: Versions shows other copies, unavailable ones greyed with the reason (P3).
- ★ Deleting an episode shows our warning, not an old one (P21); Delete on a copy whose connection was removed
  says so and takes it out (P4).
- ★ Trailer: rounded window (P35); after it, focus comes back where it was (P34).
- ★ "On Disney+ / Prime Video / Netflix" opens the title in the app, not just the app (P36).
- ★ The YouTube mark shows on Extras cards (P38).

## 3. Library pages (Movies, TV, your own page)
- Your own page runs behind the top bar like Movies, no solid bar (R2, proven).
- ★ Long-press: Mark as unwatched (P10) and Remove from library (P11).
- ★ No jump when focus moves from the toolbar to the first poster (P13: couldn't be reproduced; tell us if you see it).
- ★ Your Library scrolls back up (P33).
- ★ Posters fade in rather than pop on the first scroll (P37: partly; the rest comes with 0.159's speed work).
- ★ New titles don't show until they're fully matched (P40).

## 4. Search
- ★ Faster, with a sign of life while it looks (P24).
- ★ Up from the first result doesn't jump to the keyboard (P25).

## 5. Files and Library Care
- ★ Down from the top bar lands on the open tab, then content (P31).
- ★ Reconnecting the seedbox doesn't leave stale copies; ones whose connection has gone show in Missing files (P2).
- ★ Missing files: OK runs Check now in the row (P5).
- ★ Check matches lists titles whose name shares nothing with the file, with Fix match · It's right (P6). Try it on
  the shows that were matched wrongly.

## 6. Player
- ★ Plays local files without closing (P1, P54); a remote press on a black screen after a failed open doesn't close
  the app.
- ★ The shade behind the controls fades out, no hard line (P22).
- ★ Playback Settings › Audio and Subtitles: values line up on one right edge (P23).
- ★ The age badge isn't cut off (P27).
- ★ Up through a long list stays in the list until its top (P32).
- ★ Resume starts 5 s early (Settings › Playback › Start a little earlier).

## 7. Settings
- ★ Seven tabs, opens on Playback; no Advanced section (its rows moved to Playback › Picture / Streaming, Audio › Sound).
- ★ Library › Look for new videos (Every 3 h · 6 h · 12 h · Daily · Only when I ask).
- ★ Services › Trakt is a page: signed out shows the code and a QR code; signed in shows Sync now, Change account,
  Sign out.
- ★ System › Backup: What to back up, Back up automatically, Backups folder (Supernova's picker), Back up now in the
  row, Restore from the list → In This Backup → Restart now. **Try Back up now** (it failed this morning).
- ★ About: QR codes in the pop-ups, Read the licence, What's New in two columns, each version once.

## 8. Translate (0.158.18 only)
- ★ Also translate other languages (Settings › Subtitles, Experimental, on). Works with a subtitle file beside the
  video whose name contains "forced" or "foreign" (e.g. `Film.en.forced.srt`), shown with your normal subtitles.

## One decision for you
- **Streaming's expert rows** (buffer size, parser sync) still hide behind NOVA's secret unlock. Show them to everyone
  in Playback › Streaming? Claude's recommendation: **yes**: buffer size may matter for 4K over the seedbox.

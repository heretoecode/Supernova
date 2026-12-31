# Walkthrough addendum: 0.162.2, a second pair of eyes

Short, because nearly all of it is things that no longer go wrong. Your list for 0.162.1 (`WALKTHROUGH_0162_1.md`) still
stands: carry on with it on this version. Nothing looks different.

## First: what the tests could not prove
1. **Play on an SFTP connection that uses the newer method:** the start should be a touch quicker, never slower. (#347)
2. **A focused row in Settings, Subtitles and Backup:** hold Home for a screenshot of one with a second line. It should be
   as black as the title; the screenshot decides. (#322)

## Worth a try
- **Files › Connections:** Remove a connection you can spare, let the notice go, then add the same server again: it asks
  for the password. With Undo, or while another folder of that server is there, it stays signed in. (#349)
- **Files › Transfers:** with a copy waiting and another running, put the remote on the waiting copy's second button and
  leave it there until the other finishes: it stays on that button. (#359)
- **Files › Library Care › Scan one source:** choose two sources; the line says how many are waiting as the first is
  scanned. (#360)
- **Files › Connections:** Edit a connection, switch Remember password off, save. After the app is closed and opened, it
  asks for the password. Switch it back on afterwards. (#346)
- **Files › an SFTP folder that looked empty or cut short before:** it is all there. (#344)
- **The Shield's home screen:** take a title out of Play Next, watch a bit more of it: it comes back. (#353)
- **Home › Customise › Add a Trakt list:** search as usual; the heading counts what it found. (#355)

## To do once
- **Older diagnostics reports** may hold what was typed on the keyboard, a password included. Keep them to yourself, or
  delete them. Any report made from now on is safe on that score. (#352)

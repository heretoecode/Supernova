# Walkthrough: 0.158.19 (4 Dec 2026)

Install **0.158.19** (Settings › About must say 0.158.19). A small fix build: six steps, in this order. Note anything
that looks or behaves wrong, with a photo if you can. **★ = built but not proven by a render: look hardest at these.**

Give it a minute after opening: the library repairs itself in the background about a minute after start (RULES §24),
with no press. Then:

1. ★ **Open a seedbox title that failed before** (e.g. the first one you tried on 4 Dec). It should play. If it was
   stored under the empty folder, it has been relinked to the same file in the other folder, keeping its progress
   and watched mark. If anything still fails to open, you should now see "Couldn't open this video" with the reason
   and Try again · Back within moments, never a black screen (that message is proven by a render; the seedbox fix
   needs your server).
2. **Library Care** (Files › Library Care): under Library Health, one line such as "Seedbox: an empty folder was tidied
   up · 23 titles found again" (shown for a day). ★ **Not matched** and ★ **Check matches**: Only Fools and Horses
   should be matched right already (the repair runs by itself); anything left has ★ **Accept all best guesses** at
   the top, and its notice has Undo. Try Undo once, then accept again.
3. ★ **Files › Connections › the seedbox › Test:** one folder now, and "Connected". (If a folder you added is empty,
   Test now names it: "Connected · downloads is empty".)
4. ★ **Settings › System › Back up now:** it should finish, even straight after start while the library is busy.
5. ★ **Move between the Files tabs** a few times (This Device, Connections, Library Care, Your Library). They should
   feel quicker now that the streaming check waits while you use the remote. Each switch is timed.
6. ★ **Send a diagnostics report.** At the top: "Last run ended: …" in plain words with the memory. In the health
   summary: one line per Files tab with its slowest switch (OVER if past 400 ms) and what was running. Metadata
   requests now show as one line a minute, so the report should reach back further.

## Not proven (no render; your check is the proof)
- The seedbox relinking itself (needs your server's folders; the planner is tested with a made-up copy of them).
- The matcher fix and the automatic repair (they need TMDB's real answers).
- Accept all best guesses (the row needs unmatched titles in the media database).
- Back up now, the calmer streaming check, and the diagnostics lines (nothing to see on a page).

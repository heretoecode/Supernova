# Walkthrough: 0.159.1, with 0.158.26 (17 Dec 2026)

Install **0.159.1** (Settings › About must say 0.159.1). 0.158.26 was not signed on its own, so this one APK holds
both builds: each line says which build changed it (**H** = 0.158.26, Brief H; **C** = 0.159.1, the clean-out).
The items not proven first, then page by page in the app's order. Judge colours from Hold-Home screenshots only.
**★ = built but not proven by a render or test on the Shield: look hardest at these.**

**Before you start:** your SMB, FTP and SFTP passwords were dropped on purpose (they are now sealed with a key kept
in the Shield): each connection asks for its password once.

## Not proven: look at these first
1. ★ **C passwords:** open each SMB, FTP and SFTP connection: it asks for the password once. Restart the Shield and
   open them again: no question this time.
2. ★ **C a show's Details from every way in:** open a show from Home, from TV Shows, from Search, from Files (a show's
   episode file) and from the player's info: each opens Supernova's own Details, never NOVA's old show page.
   Play, Mark as watched, Fix match and Remove from library all work there; Remove closes the page with a notice.
3. ★ **C the Shield's home screen:** after the first start, no Supernova rows are left on the Shield's home screen.
4. ★ **C no Put.io anywhere:** Files, Settings, About and the add-connection list show no Put.io.
5. ★ **C the player's info button** opens the technical panel (never NOVA's old overlay).
6. ★ **C network shares** browse and play from Files (SMB, SFTP, UPnP): nothing opens an old NOVA network screen.
7. ★ **H pure black:** every page sits on pure black; the artwork's shade covers the artwork only, in one smooth fade.
8. ★ **H Details whole on the first frame:** open several titles quickly: nothing builds in front of you.
9. ★ **H watched means watched:** stop an episode in its credits (or the last 5 %): it counts as watched. Stop one in
   the middle: it keeps its resume point.
10. ★ **H refresh rate:** with refresh-rate switching on, play a film: if the TV changes rate by itself, playback
    carries on; the sound stays when the next episode starts.
11. ★ **H NOVA's fixes:** a file whose name has a % plays; a SAMI (.smi) subtitle shows; IPv6 or a long host name
    works in Add connection.
12. ★ **C and H diagnostics:** send a report after the walkthrough: it should have "Slow work on screen" (worst first)
    and a memory trend per session, plus 0.158.26's smoothness per page and "every event once".

## Everywhere
13. **H** one keyboard, wholly on screen, its outline under the box; a flag beside every language and country.
14. **H** tab rows on the page margin, 12 px above one line; pop-ups grow smoothly to a new size.

## Home
15. **H** one hero, 1816 × 820, edge and shade always on; its buttons rest as an outline and fade under the top bar.
16. **H** Customise: the button centred, panels sized to their content, Move without a jump.

## Library pages
17. **H** shows filter by Watched and In progress; Match is Any · All; Your Own Range first, with counts.
18. **H** delete a title: the warning fits the screen, the poster goes at once and the gaps close evenly.
19. **H** hold Down: the grid scrolls at an even pace.

## Details
20. **H** five reception rows ("Unavailable" when one is missing); technical facts from the file.
21. **H** a streaming title opens the title in its app; an episode's menu has Subtitles; Online opens the new
    download screen.

## Search
22. **H** the landing shows genres and people as cards; library two-thirds, streaming one-third.
23. **H** results match on title, original title, person, genre or year only.

## Fix match
24. **H** no Match Preview pop-up: the row shows the match; a number and year in the name rank first.

## Player
25. **H** audio and subtitle lists sized to their rows; cut-short text scrolls on the focused row.
26. **H** chapter pictures: never black, flat or a logo.

## Settings
27. **H** About: versions grouped, a dot per note, licence text in pages; **C** no Sentry in About, and What's New
    starts with 0.159.1.
28. **H** Trakt sign-in in a pop-up, with a working New code.

## Files
29. **H** folder rows: Open · Add to library · Exclude, with count and size.
30. **H** a Supernova backup is recognised with Restore · Details; "Found on your network".

## Size
31. **C** Settings › Apps on the Shield: Supernova's size, to compare with 0.158.25 (the build's own figures are in
    `docs/0.158/NOVA_CLEANOUT_MAP.md` › Size and method count).

## Not built (so don't look for it)
- Item 8, the loaders batch (parked by you).
- The engine items (lip sync, AC3, subtitles, Dolby Vision, FFmpeg): 0.159.2.
- The old screens with no Supernova page yet ("Kept, needs a design" in the clean-out map): match search, subtitle
  wizard and downloader, old licences and "more" settings, saved logins, web pages, folder and video pickers.
- 0.158.26's item 36 (USB after wake) and NOVA's passthrough event (0.159.2).
- Remind me about titles showing a year that isn't in their file or folder name (from 17 Dec).

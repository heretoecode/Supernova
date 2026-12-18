# Walkthrough: 0.159.2 (18 Dec 2026)

Install **0.159.2** (Settings › About must say 0.159.2). A short list: only the walkthrough's quick fixes. The items
not proven first, then page by page in the app's order. Judge colours from Hold-Home screenshots only. Then carry on
with the 0.159.1 checklist (`WALKTHROUGH_0159_1.md`), now on the black background.
**★ = built but not proven by a render or test on the Shield: look hardest at these.**

## Not proven: look at these first
1. ★ **Home after a cold start (R199):** force-stop Supernova (or restart the Shield), open it: the hero sits in its
   place from the first frame, no jump up or down. Try it three or four times.
2. ★ **A missing login (R212):** play a video from a connection whose login hasn't been entered since 0.159.1 (if
   every one is logged in, this shows after the next fresh install): "Couldn't open this video · Log in again to <its
   name>" with **Log in** and Back. Log in opens that connection's form on Files › Connections. (A wrong password,
   rather than none, still gets the usual message in the player: the player can't tell the two apart.)
3. ★ **A scan refused for its login (R212):** with the login still missing, Scan library: the tab row says "Log in
   again to <name>" and stays; OK on it opens the form. A guest (no user, no password) connection is never told to
   log in.
4. ★ **Diagnostics memory (R201):** send a report after using the app a while: "Memory" lists each run of the app with
   its readings (not "1 reading").

## Everywhere
5. **Pure black (R200):** every page's background between the grains is black, not dark blue-grey (Hold-Home
   screenshot of Home, Movies, Files, Details and Settings).
6. **Menu headings (R204):** in More and Playback Settings, group headings are the words centred between two thin lines.
7. **Tab underlines (R208):** on Files and Settings the open tab's underline sits 12 px below its word (measure on a
   screenshot).
8. **The keyboard (R211):** no Done or Cancel keys. Type a user name on a connection form and press Back: the
   keyboard closes and the name stays.

## Home
9. **More rests while its menu is open (R205):** press More: while the menu is open, More goes back to its outline.
10. **Long hero title:** a title with no logo and a long name takes two lines and is never cut.

## Movies and TV Shows
11. **Long poster titles:** a long title comes down a little in size rather than ending in "…" (very long ones still
    end in "…").

## Details
12. **Age badge (R203):** a title rated only abroad shows the rating alone ("12"), never where it came from.

## Search
13. **Pictures ready (R207):** open Search: every genre and person card has its picture at once (none fading in).

## Player
14. **Stepped values (R206):** in the player's settings panel every value that steps shows ‹ › beside it, soft at rest,
    white on focus.

## Files
15. **Scan library (R210):** the words are the same size as the tab words and line up with them.

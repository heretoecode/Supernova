# 0.159.2 judgement calls (BRIEF_0159_2)

Made without asking, as the brief says; each can be changed.

1. **R200:** only the grain bitmap's base changed (it was #111215-ish). The splash picture and the start-up surface
   behind Home's first frame are left as they are (the splash is an image; the surface shows for a moment).
2. **R204:** the player's subtitle panel keeps its section names as written (they were never Title Case headings).
3. **R205:** every artwork button rests while a menu it opened holds the focus, Details' included, not only Home's
   More (one style for the button).
4. **R206:** the arrows rest at 45% (the Settings steppers' value), full white on focus.
5. **R207:** Search's first genres (8) and people (7) are prepared after each library read, at most about 5 MB of
   pictures kept; any picture not prepared fades in as before.
6. **R208:** the player's strip uses the same 52 px place; its words are smaller (15 sp), so its gap reads about 9 px.
7. **R211:** Back from the keyboard goes to the row or button the keyboard was for: OpenSubtitles → its row; Add a
   name → Add; the connection form keeps what was typed. Search and match search keep their page's own Back.
8. **R212 (player):** "missing" means no saved login row at all for the address. A guest login saved on the form is a
   row, so guests are not told to log in. The check runs off the main thread; while it runs the usual reason shows,
   then changes. When the login is missing, the search in the connection's other folders is skipped (it would fail
   for the same reason). **Log in** replaces Try again; it opens Files › Connections at that connection's form (the
   deepest saved folder holding the video, else one on the same server, else a new connection's form for the server).
9. **R212 (scan):** a scan refused for its login now stays on the tab row ("Log in again to Seedbox") until the login
   is opened or another scan starts (it went after five seconds); OK opens the form when the source's name matches a
   connection, else just the Connections tab.
10. **Cut-off titles:** the export isn't in the repository, so the four Movies titles weren't named. Home's hero title
    follows Details (two lines, 30 down to 18 sp). Poster captions keep one title line (every caption the same height,
    LIBRARY.md), so a long title comes down to 20 px (lines two and three's size) before "…"; very long titles still
    end in "…". A second line would change the caption's height: the owner's call if wanted.
11. **R212, refused logins in the player:** the player's engine reports a refused login and a missing file with the
    same code, so the player says "Log in again" only when no login is saved; a wrong saved password still gets the
    usual message. The scan does tell refusals apart, so its "Log in again" covers both.

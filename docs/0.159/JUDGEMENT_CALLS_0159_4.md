# Judgement calls, 0.159.4 (BRIEF_FESTIVE_RUN, step 1)

Made without stopping for questions (CLAUDE.md › Working unattended). Each can be changed.

## Player
1. **Find subtitles online (R213):** the Language row searches one language at a time, once the remote has rested for
   0.6 s, so stepping past five languages isn't five searches. The list keeps one width while results arrive.
2. **"Subtitle files · None beside the video" (R216)** shows only when there are none; otherwise the files are listed
   and the old "Choose subtitle file…" row is gone.
3. **The panel behind a list keeps its size (R215)** in the player only; elsewhere it is still pushed back slightly.
4. **Lengths round to the nearest minute (R229),** on Home, Details and in the player alike.

## Details and Home
5. **R224's sizes:** the heading 46 px, its facts 28 px, the text 30 px at 1080p, in a 960 px box.
6. **R221:** Reception only ever grows to meet its neighbours; if it is the tallest, it stays as it is.
7. **R235:** a show's facts line gives its seasons and episodes, where a film gives its length.
8. **R220:** with no logo kept, the space stays empty and the logo fades in over 0.2 s, on Details only; Home as before.
9. **R230 (Disney+):** the title's address is tried in one more form before search, and a notice says when only the
   home page could be opened. Whether Disney+ accepts it can only be seen on the Shield.
10. **"Series details" in an episode's More menu** opens the show on its Details tab.
11. **Stray years:** removed when a title is shown, not from the library's own record. Two shows with the same name
    therefore look alike in a row; the facts line tells them apart.

## Keyboard
12. **R236:** I could not make the fault happen here, so the way out was closed at each place it could come from.
13. **R237:** Up from the top row goes to the row being typed into, Back does the same; Search keeps Up to the page.
14. **The microphone on every keyboard (R256)** uses the device's own speech service, and says so if there is none.

## Library pages and Customise
15. **R245:** the folder browser and Details also offer both rows for a started title. The scope question (episode,
    season, show) says "Reset watch status" too.
16. **R247 / R262:** a page's Customise panel opens under its button; Home's, whose button is lower down, is narrower
    instead (about 741 px).
17. **R249:** From at the library's oldest year, or To at its newest, means no limit; OK closes the list.
18. **R261:** Customise and Home's rows count over the whole library; Filters counts the titles on its page.
19. **R259:** "No spoken language" (silent films) and "Several languages" are their own names, apart from Unknown.
20. **R258:** Settings' lists with several ticks follow the same Chosen-first order.
21. **Home's Delete this row** still asks Keep or Delete; only a page's Delete has Undo.
22. **R94:** the name a TV show is filed under is a network, a film's is a studio. A name used by both (a network that
    also makes films) shows the TV.

## Settings › About
23. **"Based on NOVA 6.6.16":** the version the last check reached and whose useful app changes are in. The engine
    changes of 6.6.16 follow in 0.159.6.
24. **Licences with nothing useful to add** beyond "runtime support for …" show no technical note.

## The report's faults
25. **R269:** a library read waits for up to 0.4 s of quiet after a change (3 s at most), so a scan's stream of notices
    is one read.
26. **R270** (artwork copied on the main thread) moves to 0.159.5, as the brief allows.
27. **R273:** reaching the end of a row or list no longer counts as a focus slip: nothing is lost there.
28. **R197:** a failed automatic backup is tried again after 6 hours, and the row says how late it is.
29. **R271:** the page may be plain black for a moment at a cold start, until its grains are ready.

## The clean-out
30. **The Android home-screen rows, switched off in 0.159.1,** keep the few NOVA loaders only they use. A test fails the
    build if anything else uses one. They go when that feature is dropped or rebuilt.
31. **NOVA's "More settings" screen:** its three settings (time as a minus, hide the trailer row, show by rating) did
    nothing in Supernova, so they went rather than moved.
32. **The help overlay's class** stays in the shared library, but nothing can open it: it is no longer in the manifest.
33. **Custom fonts folder** is now an ordinary folder, chosen in Supernova's picker. A folder chosen before with
    Android's picker must be chosen once more; fonts already copied keep working until then.
34. **Supernova's own unused code** (about 25 classes nothing calls any more) was noticed while clearing NOVA's. Left for
    0.160.1's spring clean, which is where the brief puts it.

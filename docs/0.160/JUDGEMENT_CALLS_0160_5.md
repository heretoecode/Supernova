# 0.160.5: judgement calls

Made without stopping for questions. Each can be changed.

1. **Clear viewing history also forgets where you stopped.** The approved picture says "what you have watched and where
   you stopped"; the old button kept the stopping points.
2. **"On Trakt too" is off to begin with,** and only shown while signed in to Trakt, so nothing leaves Trakt unasked.
3. **Remove Supernova's data from Trakt asks first,** and says what it does today. Whether that row should stay at all
   is yours to decide (R287, #119); I would take it out.
4. **What counts as a changed picture:** 200 or more pixels, each at least 16 of 255 steps different. Less than that is
   the odd edge pixel, which nobody can see. The date, the version number and other things that change by themselves
   are left out, each with its reason beside it in `src/test/pictures/pictures.json`.
5. **The approved pictures are today's pages, not the mock-ups.** They stop a page from changing by accident; they
   don't say it matches its mock-up. Every one was looked at before it was kept.
6. **Start-up is measured on an emulator with an empty library.** It shows whether the profile helps, not how long the
   Shield takes; the next diagnostics report says that.
7. **FTP folders are found by listing the folder above them.** Asking a server directly about a folder means different
   things on different servers; every one can list.
8. **Lengths are rounded to the nearest minute everywhere,** as you decided for the player (R229). A clip of under a
   minute is "1 min".
9. **A subtitle that can't be copied is left out without a message.** The others arrive; the diagnostics log says it.
10. **Putting back an older backup sets the newly covered settings to their usual values.** About 20 settings were
    never in a backup (R296); one made before this version doesn't hold them, so they start fresh.
11. **The freeze from the random presses is closed without a repair.** The same 2,000 presses gave none the second
    time, so there was nothing to repair (`HEALTH_CHECK_0160_3.md`).

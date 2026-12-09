# Judgement calls: BRIEF_0158_F (0.158.21–0.158.24)

Decisions made without the owner during the run (CLAUDE.md "Don't stop for questions"), each with its reason, so any
can be changed later.

## Step 1 → 0.158.21
**Owner, 9 Dec: all 17 kept as made** (passed on by the discussion session: "use your recommendations"; #3 stays
in step 2).

1. **R21: the patterns are compiled once, but the diagnostics line is still built on the caller's thread.** The 1.1 s
   freeze was the pattern compiling per event; building the line elsewhere would reorder events. Recheck in the next
   report's freezes.
2. **R20: the start-up local import stays a full import, now narrowed.** With only the added folders and only videos
   and companions read, a full import costs about what an incremental one did; "only what changed" comes from that
   narrowing, not a date filter (MediaStore dates are unreliable on removable drives).
3. **R20: scans were not moved into the scanner process in this step.** The report shows two processes scanning one
   connection; that is "one scanner per source", put in step 2 with R14.
4. **R26: the hero parks focus on the page while its card is rebuilt, then hands it back to More,** instead of
   rebuilding the card in place; the card holds artwork views that must be replaced on each change.
5. **R19: TvshowFragment's background loader is given its own Looper.** That screen is a NOVA one left for the 0.159
   clean-out; the smallest safe fix.
6. **New crash (7 Dec 19:56): an import row whose id and path disagree is skipped and counted,** not reconciled on the
   spot; the next reconciliation pass sorts it out.
7. **P79: a row's icons were chosen by Claude** from the mock-ups where drawn, otherwise the nearest existing icon (a
   new pause icon was added). They can be swapped one by one.
8. **P79: the stepper takes any list of three to five choices** (no limit on total length), so the Skipping rows are
   steppers as drawn; more than five still open the choice list.
9. **Settings host: new `SettingsActivity` and `SettingsPrefsFragment` extend NOVA's classes** rather than replacing
   them. Nothing opens NOVA's own any more and diagnostics stop counting them; folding the code in is 0.159 clean-out
   work.
10. **P83: every pop-up built by `PreviewDialog.readInternal` now has panel-coloured buttons**, not only the licence
    pop-up, so pop-ups look alike.
11. **P81: the neutral mark is a soft grey tile with a white sparkle** for System / Automatic / unknown, and the
    two-letter code for a language with no country, as RULES §9 says.
12. **P80: the chevron is about 9 px at 1080p**, centred in the fade band, which stays.
13. **Scanning rules: Skip small files is Off by default** (the mock-up shows Under 100 MB as an example). Turning it
    on could hide short films the owner already has; the owner can turn it on.
14. **Skip small files leaves subtitles and companion files alone** (they are always small).
15. **Skip folders named applies to the folder's own name only, whole** ("Sample" skips "Sample", not "Samples"), so
    a show called "Extras" is only skipped if its folder is named exactly that and the name is ticked.
16. **A connection's Look for videos is saved with the connection** (Back leaves without saving, as the form does).
17. **A newly skipped folder or small video leaves the library at the next local import** (it is treated as gone);
    on connections it leaves at that connection's next scan.

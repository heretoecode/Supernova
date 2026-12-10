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

## Step 2 → 0.158.22

The owner asked for the recommendation on every call (9 Dec), so each is built as listed; any can be changed later.

1. **OpenSubtitles uses two keyboards**, one per field (user name, password), each the one shared keyboard.
2. **The licence pop-up's OK opens the reader** with the bundled licence text (its line reworded to say so).
3. **TheIntroDB and IntroDB stay as two services** in Services, as in the mock-up.
4. **In This Backup shows which parts are present, not counts** (the archive doesn't record counts per part).
5. **Restore's status reads "Restoring…"** with the bar, without naming each category as it goes.
6. **R11: the search index lives in memory** (rebuilt after a library change), not in the database; the online
   search gives up after 8 s.
7. **R18: one library load is reused for up to 3 minutes** before pages read it again.
8. **R24: the poster copies are made on first view or load-ahead**, not all at once; not proven on the Shield.
9. **P113: the fade values are 92% and 85%.**
10. **P103: the stored rating is used only when no country rating is known.**
11. **P102: only backdrop heroes hand their picture to Details** (a poster hero loads as before).
12. **Item 7: Files and Settings count as origins too**, so Back returns to them.
13. **P107: the alignment is measured after layout** (it may take one frame to settle).
14. **P105: the box's width is fixed to the picture.**
15. **P110: "a little wider" read as a corner radius of 8 dp.**
16. **P100/P104: NOVA's subtitle downloader stays as an invisible worker**; only its own screens are gone from the
    player's path.
17. **P111: the player's clock keeps a soft shadow** so it reads on bright pictures.
18. **R23 overrides P55 for Home only:** Home always opens at its top; other pages still reopen where you left them
    within 30 minutes.
19. **P114: speakers show "Sonos <model>" until their room names can be read** (that needs the speaker's own
    description, which isn't read yet).
20. **R14: a folder counts as in use only if it holds videos** (a folder of other files is tidied).
21. **Self-repair gives up after 15 minutes if Files stays on screen**, and tries again later.

## Step 3 → 0.158.23 (signed as part of 0.158.24)

1. **NOVA's TMDB rescrape reliability waits for the NOVA catch-up build**: its three commits depend on NOVA's
   "fetch all seasons" feature, which we don't have; our manual rescrape already uses a fresh (uncached) client.
2. **The same-title episode guard was already in** (reviewed patch 158c), so nothing new was taken.
3. **Watched at the credits is done in our player**, not with NOVA's database v63: stopping inside the end credits
   (an outro or credits mark in the second half) marks the title watched and clears its resume point.
4. **FileCore takes only jsch 2.28.9**, not NOVA's other 63 FileCore commits (too big a move for one item).
5. **NOVA's "keep titles when a source doesn't answer": only the "neither folder nor file" piece was needed**; our
   patches already keep rows under failed or empty listings.
6. **P54c: a failed network open now waits for its file check** before it is logged, so the report says whether the
   file was there. The 9 Dec failures point at stale rows under the second "media" folder record, not at SFTP.
7. **Stream buffer: a size typed into NOVA's old box moves to the nearest of the three** (30 → Standard, 400 →
   Extra large); the player never takes more than 96 MB.
8. **P94: Top Folders opens only for a connection with several folders**; a one-folder connection still opens
   straight into its folder (its folders are changed in Edit).
9. **P94: the folder names show as on the connection row** ("media", "media2"), not with a leading "/".
10. **P94: "looked in at" uses the last library scan's time**, as each folder's own scan time isn't stored.
11. **P94 `tv/06`: opening a top folder uses the existing folder browser** (its pills read In library · Excluded ·
    Not added, and Exclude is in its menu), not a second Included / Excluded page.
12. **J2: "Always play the one I choose" is the menu's tick**, not a drawn switch, and "Last played" is the row's
    quieter detail, not an outlined chip (the shared menu has no switch or chip).
13. **J2 `tv/02`: the fall-back notice shows on Details as the player opens**, not on the player's loading screen.
14. **N3 (NOVA's USB-after-wake fix) is not built**: 21 conflicts in the two import files that carry R20's freeze
    fix from 0.158.21, and nothing can check it without USB drives on the Shield. Better a careful merge in the NOVA
    catch-up build, with the owner's drives, than a risky one now.
15. **"Connection scans read only changed folders" is not built**: on SFTP, SMB and WebDAV a folder's listing
    returns its files and their dates in the same reply, so there is no cheaper "subfolders only" listing; the scan
    already reads no file contents, and each unchanged file costs an in-memory lookup. Skipping folders by date would
    save almost nothing and adds risk. The real cost is the listings themselves; cutting those needs a different
    idea (e.g. scanning only folders the owner marks as still growing), which is for the owner to decide.

## Steps 3 (additions) and 4 → 0.158.24
16. **One build, numbered 0.158.24** (owner, 10 Dec: merge steps 3 and 4; numbering my call). 0.158.23 was never
    signed, so its version code 1603 is skipped and its What's New entry, release notes, walkthrough and checklist
    rows are relabelled 0.158.24 (1604), keeping the review notes' name `REVIEW_0158_24.md`.
17. **Search has no tab row** (R27): only Files, Settings and Details have tabs; Search keeps its own layout.
18. **Back up now keeps the app's own second line** (R31): the mock-up's wording describes an older flow.
19. **R39: the snapshot pair is kept, not made per change.** A change arriving while the last fade runs finishes that
    fade first, so the kept pictures are never drawn into while on screen. The test proves the pair, the released
    pictures and focus; native memory itself can only be measured on the Shield (the next report's memory line).
20. **R39: hero artwork at the hero's size** (1816 × 820 at 1080p, RULES §14d), not 1776 × 820 as the report said
    (that was the old width).
21. **R38: a process that was already running** (started by a scan or the system) more than 5 s before its first
    screen is timed from that screen, and the line says "process: already_running"; from the process start it
    would have read minutes.
22. **Step 4 item 6: artwork_ready is not folded** into the minute's line: it is R24's measure of how fast posters
    arrive. Folded: the scanner's idle state, cards binding artwork, skipped backup settings.
23. **Step 4 item 9: history kept as dated files** (`history-<time>.jsonl`, 256 KB each) up to 100 MB and the Keep
    diagnostics for setting; the report's summary reads only the newest 24 MB so the phone-sized memory of the
    Shield is never stretched; the export carries everything.
24. **Step 4 item 11: every "…" is reported**, not only where a page sheet says the text fits: the app can't read the
    sheets. Each look is logged once per screen and item in ten minutes, with the outline (words cut at 40 letters).
25. **Step 4 item 13: Mark this moment stays in Settings › Report a Problem**, now with the screen outline taken
    before the menu opens and the last ten actions. A one-press remote key is not built: every key on the Shield
    remote already does something, and stealing one (say a long press of Menu) needs the owner's say.
26. **Step 4 item 8: settings written while playing** counts every change to the app's settings during playback,
    including ones the owner made in Playback Settings; a finding means "look", not "fault".
27. **Step 4 item 3: the mapping file stays with the conformance run** (artifact `supernova-r8-mapping`, 90 days),
    not copied into the signing run: the signed APK is the conformance build, so the map id matches.

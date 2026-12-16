# Judgement calls: BRIEF_0158_H (0.158.26)

Decisions made without the owner during the run (CLAUDE.md "Don't stop for questions"), each with its reason, so any
can be changed later.

## Step 1: bugs
1. **R66: no automatic library scan starts while a video plays.** The scan scheduler wrote settings when it ran; it
   now waits with the other writers and runs when playback ends.
2. **R67: one near-end rule replaces the old "real viewing" check.** With credits data, a stop in the credits; without
   it, the last 5 % (at most 3 min). The old eligibility check disagreed with it on short files.
3. **R54: the library's genre order comes first** (TMDB's as stored), and once a genre line is drawn it is never
   redrawn in another order.
4. **R55/R56: the hand-off to the player comes only from the Preparing curtain**, not from the pressed card, so
   there is one source of what the first frame shows.
5. **MediaLib test fixture:** TMDB now ranks classic Doctor Who first; the fixture follows TMDB (a patch row).
6. **R73: the 24 px menu gap applies to the More menu too**, measured from the grown card's ring.
7. **R189: the §5 heading style is applied app-wide** through the one shared heading, not only to the four named
   panels.
8. **R190: This year has no icon; Last 5 years has the clock** (it tells "recent" apart; This year is a value like the
   decades).
9. **R192: Fix match with no artwork uses the standard no-artwork card.**
10. **R183: the hero is pinned at y 112 with a layout listener** so both heroes keep the same place whatever loads
    after them.
11. **R181: the player's tabs are moved onto the margin with a shift** (translationX) rather than rebuilding the
    player's layout, which is step 2's page.
12. **R128: Settings switches take the one switch's colours through its focus hook** (focusSwitch), so a row's switch
    changes with the row's focus.

## Step 1: shared pieces
13. **R111: a newer waiting library request makes the older waiting one step aside** (it yields the lock); a request
    whose page has gone is skipped, not read.
14. **R147: the 30 px gap under the text box applies only when something sits above the keyboard**, so a keyboard at
    the top of a panel doesn't start with an empty band.
15. **R129/R131: flags for constructed and regional languages.** Interlingua, Toki Pona, Interlingue, Ido and Volapük
    get drawn emblem flags; Abkhaz, Aragonese, Asturian and Cornish their regional flags; the rest the country where
    most speakers live (e.g. Tibetan → China, Serbo-Croatian → Bosnia and Herzegovina, Latin → Vatican City).

## Step 1: diagnostics
16. **Mark this moment = Menu pressed three times within 1.5 s.** Menu is free on every page and rarely pressed twice;
    any other key in between resets the count.
17. **R171: a cap of 320 MB**, set for four weeks of heavy use. At the cap only routine lines (focus moves,
    heartbeats, artwork and operation begin/end) in the oldest days are thinned; no day inside the kept period is
    dropped. One history file a day; the zip uses the fastest compression (saves were 15–21 s).
18. **Exits within 3 s of each other are one exit** (the main process leads; the others are listed in it).
19. **Scans are recorded only by the main process** (the second process wrote a second start and finish).
20. **R167: the scan's count is "local files compared"** (files under /storage and /mnt in the video store at the end
    of a scan). MediaLib's own checked count would need a MediaLib importer change; left for the engine build.
21. **R169: backup stages are timed; no cheap fix taken.** The consistency check gathers the match inventory,
    bookmarks and sources a second time; avoiding it needs a change to how the backup proves it is unchanged, which
    is not cheap. The next report's stage times will show how much it costs.
22. **R71: the age-badge reason "converted" (a badge from another country's rating) is not recorded yet**: that
    conversion is P126, in step 2.

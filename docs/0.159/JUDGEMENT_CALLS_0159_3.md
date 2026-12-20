# Judgement calls, 0.159.3 (BRIEF_0159_3)

Made without stopping for questions (CLAUDE.md › Working unattended). Each can be changed.

1. **The cause of the 104 px jump (R240).** The 0.159.2 fix (R199) measured where the card was drawn on screen and
   took the difference. That includes any upward or downward offset the page has while it moves in (cold start,
   return from the player, the top bar), so the offset was baked into the hero's padding. The place is now worked
   out from the layout alone (where the list's content starts, no offsets), after every layout of the window while
   the hero is shown. I could not reproduce the exact 104 px on a real window here; the tests copy each trigger with
   a stand-in page offset by 104 px. Item 2's report line is there to prove it on the Shield.
2. **A change with focus in the top bar "in one frame with no slide".** Most likely the same rebind that cut the
   slide short (R241): the same hero bound again just after the change began ended the slide at once. A rebind of
   the same hero now waits for the slide's end. No separate top-bar path was found that skips the slide.
3. **The cause of the vanishing logos (R243).** A logo's answer was posted to its own view's queue. Android runs a
   view's queue only once the view is attached to the window, so answers to views that were rebuilt, recycled or
   never shown (the neighbouring heroes prepared off screen, the logo prefetches) never ran, and their requests were
   never answered or recorded. Answers now go through the main thread's own queue; a view that has gone still gets
   its logo (ready if it is shown again) and the report records it.
4. **"None isn't asked again until the next refresh."** The app already remembers a verified "no logo" for 24 hours
   (one recheck a day); I kept that as the refresh rather than tying it to a library scan, which would have widened
   this small build. The report now says "no_logo_for_title" for these, apart from "not cached" (Preparing playback
   reads the cache only) and "no catalogue id".
5. **R277's place is the hero's real place on screen,** written once the page has stopped moving (up to 60 frames),
   with the reason (first_frame, change, rebind). A top within 1 px of 112 counts as right (rounding at other
   screen sizes).

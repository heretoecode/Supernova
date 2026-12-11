# Refinement pass, page by page (owner, planned for 12 Dec 2026, on 0.158.25)

**How it works (owner, 11 Dec):** the owner goes through the app one page at a time. When they say "I'm at <page>",
Claude gives a short list of what to check **for that page only** (not the whole walkthrough): the open 0.158.21–
0.158.25 walkthrough items for it (the walkthrough page's ticks show what's done), the not-proven items first, and
the page sheet's key points (`docs/design/pages/`). The owner ticks them off and adds notes, refinements, screenshots
and videos; Claude logs each in the review notes as R/P numbers, proposes fixes or mock-ups, and the page closes
before the next one starts. Approved fixes go into `NEXT_BUILD_AFTER_0158_25.md`.

**Order:** 1 Player (playback screen) · 2 Playback Settings (the player's panel) · 3 Home · 4 Library pages
(Movies, TV Shows, own pages) · 5 Files · 6 Search · 7 Settings. (Details and Preparing playback come up with Home
and the player.)

Notes go into `REVIEW_0158_25.md` (new file for this pass), numbered on from R56 / P121.

**Reminder (owner, 11 Dec): Details hasn't been reviewed yet.** When the owner reaches it (or before Files is closed,
if forgotten), remind them of its walkthrough items: the age rating matches Home's for the same film (det-age), and the
top bar marks the page you came from (det-bar). The "rescrape a whole show" check (n25-match) goes with the library
pages: TV Shows › long-press a show › Fix match › pick its current match › Match and return.

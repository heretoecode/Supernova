# Supernova 0.159 release notes

## 0.159.3 (code 1609) — signed 20 Dec 2026: the hero and the logos
Signed by run 50576882745 from conformance run 50571544628 (every test passed, lint and ratchets within their
counts). The APK is that run's `supernova-0157-signed-qa` artifact.

`BRIEF_0159_3.md`: the two faults seen most often in the 0.159.2 walkthrough, in a small build of their own. Proof in
`DONE_CHECKLIST.md` › 0.159.3; judgement calls in `JUDGEMENT_CALLS_0159_3.md`; the owner's checklist in
`WALKTHROUGH_0159_3.md`.

**Home**
- The hero stays in its place (R240, with R199 and R226): its place is worked out from the page's layout alone, never
  from where the card happened to be drawn, so a page still moving in (cold start, Back from the player, focus in the
  top bar, scrolling back to the top) no longer leaves it 104 px too high
- The hero's slide runs its full 600 ms to a gentle stop (R241): the same hero bound again mid-slide (its logo
  arriving) now waits for the slide to end instead of stopping it dead

**Home, Details and Preparing playback**
- Title logos no longer go missing (R243): a logo's answer used to be handed to its own view, and a view that was
  rebuilt or never shown never ran it, so the request vanished (307 of 559 in the 19 Dec report). Every request now
  ends with an answer (the logo, "no logo for this title", failed or cancelled); a title TMDB has no logo for is asked
  once a day, not on every visit

**Diagnostics**
- The report records where the hero sits after each first frame, rebind and change, and Home's "Home hero" line
  flags any top other than 112 px (R277)

## 0.159.2 (code 1608) — signed 18 Dec 2026: quick fixes from the 0.159.1 walkthrough
Signed by run 50222488241 from conformance run 50217601439 (every test passed, lint and ratchets within their
counts). The APK is that run's `supernova-0157-signed-qa` artifact.

`BRIEF_0159_2.md`: the owner's walkthrough findings of 17 Dec (`REVIEW_0159_1.md` › "Walkthrough findings") and the
diagnostics' faults the owner approved. Proof in `DONE_CHECKLIST.md` › 0.159.2; judgement calls in
`JUDGEMENT_CALLS_0159_2.md`; the owner's checklist in `WALKTHROUGH_0159_2.md`.

**Everywhere**
- The background is pure black between its fine grains (it was a dark blue-grey) (R200)
- Menu group headings are back to the words between two lines (R204)
- Tab underlines sit 12 px below the words (R208)
- The keyboard has no Done or Cancel: Back keeps what you typed (R211)

**Home**
- The hero sits in its place from the first frame after a cold start (R199)
- More rests while its menu is open (R205)
- A long hero title takes a second line instead of being cut

**Library pages**
- A long poster title comes down in size (24 to 20 px) before it ends in "…"

**Details**
- The age badge shows the rating only (R203)

**Search**
- Genre and people pictures are ready when Search opens (R207)

**Player**
- Every stepped value shows its ‹ ›, soft at rest (R206)
- A video whose connection has no saved login says "Log in again to <connection>", with Log in (R212)

**Files**
- Scan library in the tab words' size (R210); a scan refused for its login says "Log in again to <connection>" and
  OK opens the login (R212)

**Diagnostics**
- The memory trend reads per app run, every reading (R201)

## 0.159.1 (code 1607) — signed 17 Dec 2026: the clean-out, with 0.158.26's changes
Signed by run 50154333391 from conformance run 50142876927 (every test passed, lint clean). The APK is that run's
`supernova-0157-signed-qa` artifact.

`BRIEF_0159_1.md`: plumbing, not looks. No page changes its design. 0.158.26 was not signed on its own (owner's
choice): its changes (`docs/0.158/RELEASE_NOTES.md` › 0.158.26) ship in this APK. Item 8, the loaders batch, is
parked by the owner. Proof in `DONE_CHECKLIST.md`; judgement calls in `JUDGEMENT_CALLS_0159_1.md`; batches, screens
left and measurements in `docs/0.158/NOVA_CLEANOUT_MAP.md`.

**Details**
- A show's page is Supernova's own from every way in; NOVA's old show, season and more-details screens are gone
- Remove from library closes the page with a notice

**Files**
- Saved passwords for SMB, FTP and SFTP are sealed with a key kept in the Shield; enter each login once more
- NOVA's old network screens are gone; shares browse and play in Files

**Player**
- The info button always opens the technical panel

**Everywhere**
- Put.io removed; add it as an ordinary WebDAV connection if wanted
- Supernova no longer puts rows on the Shield's home screen, and removes the ones it put there

**Settings**
- About no longer lists Sentry: the crash reporter is gone

**Diagnostics**
- "Slow work on screen": file, database and network work that held up a page, worst first
- Memory per session, with its peak and the page it happened on

**Under the bonnet**
- Collections, the old info overlay and two anime screens removed; 11 unused classes and 104 unused pictures and
  layouts
- Android's own backup is off (Supernova keeps its own); build warnings, lint warnings and the five largest files
  may only shrink

**Not built:** item 8 (the loaders batch, parked); the engine items (0.159.2); the screens under "Kept, needs a
design" in the clean-out map.

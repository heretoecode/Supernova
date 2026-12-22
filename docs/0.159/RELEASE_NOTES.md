# Supernova 0.159 release notes

## 0.159.6 (code 1612) — signed 22 Dec 2026: the engine build

Signed by run 51010885580 from conformance run 51002121066 (every test passed, lint and ratchets within their
counts). The APK is that run's `supernova-0157-signed-qa` artifact.

Step 2 of `BRIEF_FESTIVE_RUN.md`: the engine build. The playback engine is NOVA's of 18 Dec with Supernova's own
changes, rebuilt from source. Proof in `DONE_CHECKLIST.md` › 0.159.6; judgement calls in `JUDGEMENT_CALLS_0159_6.md`.

**Player**
- Picture and sound stay together better: over long films, after pausing or jumping, and at other speeds
- AC3 recoding keeps its timing and ends cleanly; Audio delay stops at what the receiver or TV can really take
- Dolby Vision: Blu-ray copies (profile 7) play as profile 8.1; profile 5 without a Dolby Vision decoder keeps its
  right colours, reshaped on the GPU; the HDR information reaches the TV; colours that can't be exact are said once
- Picture subtitles (Blu-ray and DVD) have Vertical position and Size in Subtitle Appearance, sit where the disc puts
  them, in the right shape, and move out of the way of the controls
- UTF-16 subtitles and SAMI files with several languages open properly; the same subtitles are listed once
- Video frames while seeking are drawn straight away

**Under the bonnet**
- FFmpeg 9.1, OpenSSL 4.1.1, dav1d 1.5.5, FreeType 2.15, HarfBuzz 15.2, FriBidi 1.0.18, zlib 1.4, libdovi 3.4.0 (new)
- A file handed over by Android is opened without the crash the old engine could have
- Slow playback steps are recorded with where they happened
- Supernova's changes to NOVA's libraries live on branches of their own instead of 76 patch files

**From NOVA:** taken: aos-avos up to `1d30a44` (18 Dec), aos-MediaLib `a97ec07` and `46496b1`, aos-Video `13545901`,
`820bef1`, `7f583da`, `5a13770`, `21b9201`, `6f5ee30`, `4b0c390`, `dadb717`. Left: 50 Hz film mode (parked).

## 0.159.5 (code 1611) — signed 22 Dec 2026: the speed build

Signed by run 50991264223 from conformance run 50983540621 (every test passed, lint and ratchets within their
counts). The APK is that run's `supernova-0157-signed-qa` artifact.

Step 3 of `BRIEF_FESTIVE_RUN.md`: the speed build, led by the 19 Dec diagnostics report. Proof and numbers in
`DONE_CHECKLIST.md` › 0.159.5; judgement calls and what was looked at and not built in `JUDGEMENT_CALLS_0159_5.md`.

**Home**
- Posters and pictures no longer hold up the screen while they are looked for on the drive
- The pictures you can see load before the ones further along
- The next and previous heroes have their facts ready before you move

**Details**
- A title's information is read once and kept, so its page opens and changes with less work

**Player**
- Play from an SFTP server starts sooner: the connection opens while you are on Details
- A server that stops answering is noticed in seconds rather than when you press Play; one you aren't using is closed
  after five minutes

**Fixes**
- Start-up and scrolling are prepared in advance when the app is installed
- A scan stops when the part of the app that reads the files has gone, instead of trying every file
- Keeping the diagnostics report costs the screen less, and it now says how long Play takes to the first picture
- A rare freeze at start-up can no longer happen

## 0.159.4 (code 1610) — signed 22 Dec 2026: the refinement build

Signed by run 50973660324 from conformance run 50964519274 (every test passed, lint and ratchets within their
counts). The APK is that run's `supernova-0157-signed-qa` artifact.

Step 1 of `BRIEF_FESTIVE_RUN.md`: the 0.159.2 walkthrough's findings (R213–R268), the 19 Dec diagnostics report's faults
(R269–R276) and what 0.159.1 left over. Proof, item by item, in `DONE_CHECKLIST.md` › 0.159.4; judgement calls in
`JUDGEMENT_CALLS_0159_4.md`.

**Home**
- Home's heroes and Details' are one and the same, down to the size of the words; Details opens with the logo and
  Play ready
- The hero's facts line gives the length, or a show's seasons and episodes
- Customise Home and its lists stay clear of their button, open on top of one another and show ‹ › on every stepped
  value
- Trending on Trakt has its own icon; Remove from Continue Watching too

**Library pages**
- Your own page's Customise panel sits under its button; Delete this page fits inside it
- What you have ticked comes first in a long list; several studios and networks can be chosen
- A network shows the TV icon, a studio the building
- One Year list everywhere; titles with no language say Unknown; genre counts agree with Search
- Reset watch status replaces Mark as unwatched and also forgets where you stopped

**Details**
- Everything under the tabs lines up with the hero; Reception ends level with its neighbours
- Cast names take two lines; rows stop with the last card whole; a focused picture is never cut
- Full description has a heading and easier lines
- Find subtitles online opens the player's own list

**Player**
- Finding subtitles, choosing the language and the results are one list, opening just below its row
- The title block starts level with the clock; the logo shows there and on Preparing playback more often
- One length everywhere, rounded to the nearest minute

**Search**
- The microphone is on every keyboard

**Settings**
- Licences read in full, in plain words, one button each; "based on NOVA" is up to date
- The Custom fonts folder is chosen in Supernova's own folder picker; choose it once more if you had one

**Files**
- Fix match opens Supernova's page from everywhere

**Everywhere**
- The fades at the top and foot of a page are one smooth curve and leave the background alone
- Back on the keyboard closes only the keyboard; its Shift key is as clear as its letters
- Release years no longer creep into titles

**Diagnostics**
- Automatic backups that fail are tried again and say why; false alarms about freezes and focus are gone

**Under the bonnet**
- NOVA's last hidden screens and their loaders removed; fewer waits on the main thread; three fixes from NOVA 6.6.16

**From NOVA** (6.6.16; `NOVA_CHECKS.md`, 19 and 20 Dec)
- Taken: the player waits for a video still being opened before it lets go of it when the screen's surface goes
  (`5057d146`); opening a video from an app that refuses to be asked about its files no longer closes Supernova
  (`37ba078`); those refusals are logged without the file's path (`2825569`)
- Left for 0.159.6: the pair that hands files to the engine as plain numbers (`a97ec07`, `1d30a44`), because the engine
  must be rebuilt for it
- Left out: translations (Supernova is English only), NOVA's store text and build targets, library bumps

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

# Supernova 0.160 release notes

## 0.160.6 (code 1618) — signed 23 Dec 2026: diagnostics, round two

Signed by run 51245242724 from conformance run 51234800970 (every test passed, lint and ratchets within their
counts). The APK is that run's `supernova-0157-signed-qa` artifact.

Diagnostics, round two (`docs/0.159/BRIEF_FESTIVE_RUN.md`). Nothing on screen changes: everything here is in the
report. Proof in `DONE_CHECKLIST.md`; judgement calls in `JUDGEMENT_CALLS_0160_6.md`.

**The report now**
- Opens with the three things most worth fixing, in plain words, each with the line that proves it
- Has a line for each online service (TMDB, Trakt, OMDb, IntroDB, JustWatch): how long it took to answer, how often it
  failed, and how often it refused because it was asked too much. No internet is not counted against a service
- Times the remote: from a press reaching the TV to the screen changing, for each page, with a limit like the others
  (no more than 5 % of presses over a tenth of a second)
- Says how warm the Shield got while playing and scanning, whether it slowed itself down for the heat, and how much room
  was left before it would. What Android keeps to itself says "not available"

**A report that saves itself**
- After a crash, a freeze or a video that won't play, a report is saved by itself in Download › Supernova ›
  Diagnostics, named for what happened ("… saved by itself after a freeze"). It waits until nothing plays and the
  remote has been still for half a minute, so you don't feel it; at most one an hour
- The ones older than "Keep diagnostics for" are removed, and never more than 20 are kept. Your own saved reports are
  never touched, and your next one still covers everything since your last

## 0.160.5 (code 1617) — signed 22 Dec 2026: guard rails

Signed by run 51181084315 from conformance run 51132508397 (every test passed, lint and ratchets within their
counts). The APK is that run's `supernova-0157-signed-qa` artifact.

Guard rails (`docs/0.159/BRIEF_FESTIVE_RUN.md`): checks that stop old faults from coming back. Nothing on screen
changes, except as fixes. Proof in `DONE_CHECKLIST.md`; judgement calls in `JUDGEMENT_CALLS_0160_5.md`.

**Guard rails**
- Every page's main states are drawn and compared with an approved picture before a build can be signed
- Android is told which code Supernova starts and scrolls with, so it has it ready. On the test
  emulator it made no measurable difference (a cold start took 832 ms without it, 830 ms with it); your next report
  shows whether the Shield does better
- How much of the code the tests run is measured in every build, and may only go up: half of it
  today, and 84 % of what decides Continue Watching. The network shares have the most left to cover (24 %)
- None of the app's own tests can reach the internet any more, so none depends on what a website says that day. (One
  test of the media library still asks TMDb on purpose, to notice when its answers change.)

**Settings**
- Clear viewing history, Clear diagnostics and Remove Supernova's data from Trakt each ask once, as approved, and say
  what goes. Clear viewing history also forgets where you stopped; it clears Trakt's history too only if you switch
  that on in the question (R284, #116; the Trakt row itself is a question for you: R287, #119)
- Backups keep the Years and Minimum rating of your own Home rows; a restored row picked from everything (R295, #128)
- Backups keep every setting. About 20 were left out and came back at their defaults, among them "When a video was
  started", "Look for new videos", "Hide spoilers", Still watching and the subtitles' size and place (R296, #129)

**Network folders**
- FTP: folders are found on every kind of server, so they can be scanned; a folder that has gone says so instead of
  showing as empty (R288, #120; R289, #122)
- New connection: "Remember password" is shown whole (R283, #115)
- Connections made with the newer Windows share or SFTP method are called what they are everywhere, and their videos
  are no longer counted as being on this device (R294, #127)

**Player**
- One subtitle file that can't be read no longer keeps the others away, or playback waiting (R291, #124)
- Opening the player, a title's Details and Settings no longer waits for small files, such as your settings (R292, #125)

**Every page**
- A film's length is the same on its page and in the player, to the nearest minute; two hours is "2 h" (R290, #123)
- Fix match: both buttons on one line in the colour of their words, posters cut to their rounded edge (R280, #112;
  R282, #114)
- Details: the open tab's icon stays black on white while a panel sits over the page (R281, #113)

## 0.160.4 (code 1616) — signed 22 Dec 2026: diagnostics that see more

Signed by run 51073441145 from conformance run 51064286657 (every test passed, lint and ratchets within their
counts). The APK is that run's `supernova-0157-signed-qa` artifact.

Diagnostics that see more (`docs/0.159/BRIEF_FESTIVE_RUN.md`). Nothing on screen changes: everything here is in the
report, apart from one fix. Proof in `DONE_CHECKLIST.md`; judgement calls in `JUDGEMENT_CALLS_0160_4.md`.

**The report now says**
- What changed since your last report: better, worse and new
- Why the app was closed each time, from Android's own records, even when the app never saw it
- One line for each play: the decoder, whether the TV switched to the film's frame rate, whether surround sound passed
  straight through, sound and picture apart, rebuffering, and subtitles that wouldn't load
- Each connection on its own: speed, response time, reconnects and errors, by number and never by name or address
- Each USB drive on its own: speed and read errors, from normal reading only

**Fix**
- On a brand-new install, the folders and servers you add in Files are looked in straight away; before, they were kept
  but never scanned. Folders put back by a restore are looked in from the next start (R293)

## 0.160.3 (code 1615) — signed 22 Dec 2026: the health check

Signed by run 51063930072 from conformance run 51054105104 (every test passed, lint and ratchets within their
counts). The APK is that run's `supernova-0157-signed-qa` artifact.

The health check: tools did the looking this time (`docs/0.159/BRIEF_FESTIVE_RUN.md`). Nothing on screen changes, except
as fixes. What was found and what is left is in `HEALTH_CHECK_0160_3.md`; proof in `DONE_CHECKLIST.md`; judgement calls
in `JUDGEMENT_CALLS_0160_3.md`.

**Speed**
- A show, its seasons and episodes, a folder and a title's other copies are looked up instead of searched for among
  every file: 10 to 75 times quicker in a library of 10,000 videos
- Home keeps only the pictures near you in memory; heroes you have passed leave it
- Pages no longer go to the disk for your settings each time one opens; saving your own library page doesn't wait for it

**Fixes**
- A local folder whose films Android already knew about is read as soon as you add it, or when you press Scan library;
  before, it could stay empty until something in it changed
- A folder on a media server no longer waits for ever, or closes the page, when the server answers oddly or has gone
- Folders on Windows shares and SFTP list even when an entry comes without all its details
- A copy that breaks half-way, and a drive that refuses a subtitle, leave nothing open
- Several rare crashes when an answer was missing (Trakt with no history, an unknown language, a new collection)

**Tidy-up**
- Code, layouts and pictures nothing used are gone: the APK is 0.3 MB smaller (29.0 to 28.8 MB)
- All 127 libraries checked for known security faults: none that isn't already mended

## 0.160.2 (code 1614) — signed 22 Dec 2026: logos, spoilers and subtitles

Signed by run 51052895593 from conformance run 51033928017 (every test passed, lint and ratchets within their
counts). The APK is that run's `supernova-0157-signed-qa` artifact.

Three things the owner approved earlier and left until after the bug hunt (`docs/0.159/BRIEF_FESTIVE_RUN.md`, "If usage
remains"). Proof in `DONE_CHECKLIST.md`; judgement calls in `JUDGEMENT_CALLS_0160_2.md`.

**Library pages**
- Studio / Network shows each one's own logo, in white; the TV or building icon stays where there is none

**Settings**
- Subtitles › Subtitles for the hard of hearing: Prefer, Avoid or Either (Either to begin with). It decides which
  subtitles the player picks and which come first in Download subtitles
- Library › Hide spoilers (off to begin with): blurs the picture and hides the description of episodes you haven't
  started

**Subtitles beside your videos**
- Subtitle files beside videos on network folders are found again, so they are no longer downloaded a second time. A
  folder is looked at once for all its videos, and never while a video plays

## 0.160.1 (code 1613) — signed 22 Dec 2026: the bug hunt and spring clean

Signed by run 51033498876 from conformance run 51023555877 (every test passed, lint and ratchets within their
counts). The APK is that run's `supernova-0157-signed-qa` artifact.

Step 4 of `docs/0.159/BRIEF_FESTIVE_RUN.md`: the bug hunt and spring clean. Every fault found, with its test, is in
`AUDIT.md`; proof in `DONE_CHECKLIST.md`; judgement calls in `JUDGEMENT_CALLS_0160_1.md`.

**Library**
- A network source that answers but comes back empty (its drive not connected) no longer loses its titles: they are
  marked missing and come back with the drive
- One folder that can't be read no longer ends the whole scan
- Removing or skipping a folder with `_` or `%` in its name leaves similarly named folders alone
- A title TMDB knows only half of (no score, artwork or genres; an episode with gaps) is still matched

**Home and Details**
- "Next episode" goes on to the next one you have when an episode is missing
- Reset watch status on an episode puts that episode up next again
- Deleting one episode leaves the season's and show's shared artwork in place while any episode is left

**Fix match**
- Leaving the page while a whole show is saving no longer stops the save or leaves the page stuck

**Player**
- A web address whose server never answers holds a film up for 3 seconds at most
- The player stops listening to the library when it closes, and closes files properly when a share drops

**Under the bonnet**
- About 24,000 lines of old code, texts, pictures and scripts removed; warnings down from 1,369 to about 720
- Every source file now has one statement per line

**From NOVA:** nothing new since 0.159.6 (checked 22 Dec)

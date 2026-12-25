# Supernova 0.161 release notes

## 0.161.2 (code 1621) — signed 25 Dec 2026: the owner's notes of 25 December and the audit's last fixes

Signed by run 51730680204 from conformance run 51723384715 (every test passed, lint and ratchets within their
counts). The APK is that run's `supernova-0157-signed-qa` artifact.

The owner's notes of 25 December on 0.161.1, and 28 more faults from the deep audit. Proof in `DONE_CHECKLIST.md`;
judgement calls in `JUDGEMENT_CALLS_0161_2.md`; what to look at in `WALKTHROUGH_0161_2.md`.

**Do once:** Settings › Playback › Picture › Match the video's frame rate is a switch now and starts off: switch it on (#287).

**Your notes**
- Transfers: a changed folder can take the copies in progress with it (#272); Remove the network copy asks about the copies
  already done (#273); Remove from list, and Clear finished copies after (#280)
- Home's hero shows its logo when it comes late, never the name first (#277)
- Add a Trakt list: plain list icons, one tick, On your services as an ordinary row (#274, #276)
- Menus: headings beside their own rows, Tags on one line (#278, #279); logos in equal boxes (#281); no "about:blank" (#282)
- Closing "no screensaver settings on this TV" doesn't end the app (#283)
- Test streaming links: only your services, with logos; Prime says it opens the title, and Disney+ opens without its error
  (#275). **Netflix's wrong title is not mended;** the report now shows the number it was given
- The report: real durations, users by number, no false "old screens", what a saved report was for, and why a video never
  started (#285)

**Memory and speed (#284, #286, #288)**
- The library is in memory once, not twice; pages further back let go of their pictures; a film starts with room
- Putting thousands of titles in order asks for its setting once, not for every title (R437)
- The settings that pages read are loaded as the app starts; the Shield's rows are written only when something changed

**Backups**
- One film without an online number (R428), or one file no scan could find online (R432), no longer stops the whole backup
  or the restore

**Trakt**
- Signing in tells Trakt nothing until you switch it on (R425); Send everything and Fetch everything work (R426)
- Marked as watched shows at once, whether or not Trakt answers (R427)

**A poor connection**
- A film goes on by itself when its server is back within a minute (R421)
- After a dropped connection, Windows shares and SFTP folders open again without starting the app afresh (R420)
- A server that goes quiet is given up in good time (R415), and one that is off is not said to have lost the file (R422)
- Opening Settings leaves the newer SMB and SFTP methods on (R424)

**Files with odd names**
- A `#`, `?` or `%` in a name no longer hides its description, picture, subtitles or resume point (R407 to R409)

**Library**
- Going from ten thousand films to a thousand shows no longer holds the app until Android ends it (R431); a library page
  no longer adds up the whole library each time it is drawn (R433)
- The remote stays on its film while a scan fills the library (R435)
- Details no longer builds a second, hidden page behind the one you see (R436)
- "No movies yet" is not shown at the start over a full library (R418)
- A folder added just after another is looked in too (R412); a media server found just as it is looked for isn't missed (R410)
- A show matched anew keeps its page (R411); Remove pressed twice in Missing files is fine (R414)

**Around the app**
- What the app kept for itself and no longer needs is cleared away (R434); your videos and what lies beside them are never
  part of it
- Thousands of lines of old screens nothing opened are gone
- Every card on the Shield's home screen opens its own title (R423)
- Settings comes back on its row (R429); Details' tabs no longer vanish and pop back (R430)

**Not built:** Netflix's right number (#275, needs another source); a connection's folders as rows of their own (R378, #212).

## 0.161.1 (code 1620) — signed 24 Dec 2026: the deep audit's first fixes

Signed by run 51683931280 from conformance run 51675327341 (every test passed, lint and ratchets within their
counts). The APK is that run's `supernova-0157-signed-qa` artifact.

66 faults fixed, the ones that could cost you a file first. Proof in `DONE_CHECKLIST.md` › section 9; judgement calls in
`JUDGEMENT_CALLS_0161_1.md`; what to look at in `WALKTHROUGH_0161_1.md`; what is left of the audit in
`docs/0.160/DEEP_AUDIT.md`.

**Deleting**
- Only the show's own episodes are ever offered (R389), only a video's own subtitles go with it (R390), and a name with
  `#`, `?` or `*` in it takes nothing else with it (R391, R392)
- Fix match no longer deletes your own `poster.jpg` beside a video on this device or a drive (R405)
- Deleting never waits for a scan (R395). The empty folder goes too, on a server as well, and never a library folder (R396)
- Clean Up clears what it says and no more (R397); the warning on Details reads as approved, with the earlier episodes
  (R398); what the app says afterwards is what happened (R399); a deleted episode hands on to the next one (R400)

**Files**
- A server that is off isn't a wrong password, and SFTP links are followed (R393, R394)
- Long folders and lists open quickly, and the remote stays where it was (R339, R341, R344, R345, R362, R379, R380)
- A copy sent to another folder is moved, never copied twice (R351)

**Home**
- A film opened from the Shield's home screen opens its own page (R377)
- Remove from library takes the episode, not its show, and every copy; every Undo notice waits for you (R374 to R376)
- Quicker and lighter with a big library, and while it stands there (R340, R343, R346, R381 to R385)

**Details**
- Shows and seasons open on Episodes and follow what you watch; an episode's page has them too, also with its server off
  (R358 to R360, R363 to R368, R370, R387, R388)
- Play says how much is left (R373); the facts line and the episode's menu as approved (R401, R402)
- Remove from library closes the page and has its Undo (R372); marking never waits for a scan (R403, R404)

**Search and Fix match**
- The remote goes to the results (R342), and stays there when the streaming services answer (R406)
- Fix match forgives a wrong letter, takes TVDB and Trakt numbers, and keeps users
  and tags (R349, R350, R371)

**Player**
- A ring while the film waits; each stop is counted (R352, R353). Still watching? notices the remote (R355)
- Every film lets go of what it used (R347, R348, R357)

**Settings**
- Backups from before 0.160.1 can be restored; Hide watched titles is really gone (R369, R386)
- Signing out of OpenSubtitles ends the sign-in there (R354). After more than half an hour away you start on Home (R361)

**Not built:** the folders of a connection as rows of their own in its form (R378, #212).

## 0.161 (code 1619) — signed 23 Dec 2026: seven new features

Signed by run 51405579364 from conformance run 51394565167 (every test passed, lint and ratchets within their
counts). The APK is that run's `supernova-0157-signed-qa` artifact.

The first feature build: everything drawn and approved since November, on top of the finished 0.160. Proof in
`DONE_CHECKLIST.md`; judgement calls in `JUDGEMENT_CALLS_0161.md`; what to look at in `WALKTHROUGH_0161.md`.

**Setting up Supernova (#103)**
- A new install greets you on Home itself: start fresh, or restore a backup. Access to your files, your videos, your
  languages and who's watching, each on one screen; nothing is looked for until you press Finish and start scanning
- A backup you copy across while the page is open appears by itself; afterwards it lists the connections that need signing
  in again

**Trakt lists on Home (#104)**
- Customise Home › Add a Trakt list: your own lists, what is trending and popular, or a pasted link
- The row shows only what you can stream and don't have, each with its service's logo; OK opens it there

**Supernova screensaver (#107)**
- Your library's pictures when the TV is idle, each title once before any comes again. Settings › System › Screensaver

**Copies on this device: Transfers (#106)**
- Copy to this device, on any network file or folder. Files › Transfers shows what is copying, what waits for your OK
  and what is done; every copy is compared with its original
- Copies go on after a restart, a lost connection or a power cut, and while the TV is off. Watching and scanning come first
- Bring new episodes to this device, for a series you follow
- The network copy is removed only if you switch that on, and only once the copy is checked, matched and complete

**Users and tags (#105)**
- Everyone has their own progress, Continue Watching, settings and Trakt; groups for what you watch together; Guest
  changes nothing. The user icon is at the left of the top bar
- Tags for anything, on every long-press menu, with their own row on Home if you like, all year or in season
- Filters by user and tag; several titles at once with Select; suggestions in Files › Library Care
- A folder can belong to someone, so new videos in it do too

**How your connections did (#121)**
- Files › Your Library: the last seven days of every connection and your USB drives, with their speed, reliability and
  what that is good enough for
- By Source uses your own names for connections and drives (R300, #133)

**Supernova on the Shield's home screen (#78)**
- Rows from Home, and Play Next, on the Shield's own home screen. Settings › Library › Shield Home Screen

**Diagnostics**
- Each of these has its own part in the report, by number and never by name

**Fixes along the way**
- A library page's **Clear filters** clears Watched and the year range too (R298, #131)
- Details › More Like This: holding OK on a title you have opens its menu, as it does in Search (R299, #132)
- Your Trakt sign-in and OpenSubtitles password are sealed on the device, as the network logins already were; nobody has
  to sign in again (R318, #151)
- A pop-up whose answer arrives after you have left its page no longer closes the app (R313, #146)
- The waiting ring turns on every page, and rests while another app is on the screen (R325, #158)
- When Trakt ends your sign-in, Supernova says so in its own words and leads to its own sign-in; NOVA's old sign-in page
  is gone, and a Trakt that is only out of order asks nothing (R333, #166)
- Other apps can no longer open Details, start a scan or drop a file from the library (R334, #167)
- Reading the seven features again before signing found more than thirty other faults, all fixed: #134 to #171, #189

# Supernova 0.161 release notes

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

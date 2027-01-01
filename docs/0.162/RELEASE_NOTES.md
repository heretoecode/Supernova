# Supernova 0.162 release notes

## 0.162.2 (code 1623) — signed 1 Jan 2027: a second pair of eyes

Signed by run 53070670556 from conformance run 53062995408 (every test passed, lint and ratchets within their counts, all 189
page pictures as approved). The APK is that run's `supernova-0157-signed-qa` artifact.

The audit's last check (check 14): a second, independent read of everything changed between 0.159.4 and 0.162.1, security
first, then every page in full. 19 faults found, all put right here, and one the speed check had left (#343). Proof in `DONE_CHECKLIST_0162_2.md`;
judgement calls in `JUDGEMENT_CALLS_0162_2.md`; what to look at in `WALKTHROUGH_0162_2.md`.

**Keep older reports to yourself.** A diagnostics report saved by an earlier version may spell out what was typed on the
keyboard, a password included (#352). Don't pass those on; delete them if they aren't needed. Reports from 0.162.2 on
don't hold it.

**The report**
- It never says what was typed (#352), and never names one of your servers, however a failure puts it (#351)

**Files and Transfers**
- A link an SFTP server won't follow no longer hides everything else in its folder (#344)
- Remember password, switched off, forgets the password already saved (#346)
- A connection you remove takes its saved password with it once Undo has gone, unless the library has another folder of that
  server (#349); so does a connection you point at another server (#362)
- In the folder picker, leaving one folder out further in keeps the folders beside it, on every level (#358)
- In Transfers the remote stays on the button it is on when another copy starts, finishes or fails (#359)
- Scan one source says how many sources wait while it scans (#360)
- Two moves into one folder at the same moment can't take each other's name, so neither writes over the other (#345)
- The head start for Play opens the connection Play then uses, on servers set to the newer SFTP method (#347)
- An FTPS server with its usual port typed in is the same server as without it (#348)

**Library pages**
- A library of thousands of titles is sorted and filtered without holding the screen: the page opens at once, says
  "Loading…", and the titles follow (#343)

**Users, the Shield's home screen, Trakt lists, onboarding**
- Deleting the group this device opens as no longer signs the first user out of Trakt (#350)
- A new tag never takes over what was skipped or filtered for one you deleted (#357)
- Undo of a suggested tag takes back only what the suggestion did, never a tag you had made yourself (#361)
- A title taken out of Play Next, then watched again, comes back (#353)
- Signing in to Trakt from Add a Trakt list while lists are still arriving no longer ends the app (#354)
- A list search tried again counts what it found (#355)
- Pulling a USB drive out while onboarding asks which one no longer ends the app (#356)

**Checked, nothing to fix:** the second line of a focused row in Settings, Subtitles and Backup is the full ink `#0B0D12`
as drawn (#322). A Hold-Home screenshot from the Shield decides.

## 0.162.1 (code 1622) — signed 31 Dec 2026: the owner's walkthrough, put right

Signed by run 52910335850 from conformance run 52900019021 (every test passed, lint and ratchets within their counts,
all 189 page pictures as approved). The APK is that run's `supernova-0157-signed-qa` artifact.

Everything the walkthrough of 0.161.2 found and the owner approved, in one build. Proof in `DONE_CHECKLIST.md`;
judgement calls in `JUDGEMENT_CALLS.md`; what to look at in `WALKTHROUGH_0162_1.md`.

**Broken things**
- Downloading a subtitle no longer ends the app (#300)
- A scan at a set time works for SFTP connections too (#313), and no scan starts again straight after itself (#335)
- Copies wait for scans and films instead of stopping every half minute; they arrive matched, with their picture, and
  the network copy goes later if the match came late (#314)
- Home reads the library once for a change, not once for every file (#333); Settings reads nothing while it draws (#334)
- Movies, TV Shows and Home's rows open with less work: their cards are used again (audit check 4, `SPEED.md`)
- Movies, TV Shows, Details, Files and Settings draw the line under their toolbars once, not pixel by pixel
- A restored backup hides again what was hidden, and remembers the copies picked by hand (R438, #339)

**Everywhere**
- The open tab stands in the top bar's grey box, without an underline (#321)
- Rows of cards run on past the edge, with a fade and an arrow, and one gap everywhere (#320)
- A focused row is black on white throughout (#322); headings about 19 px above their first row (#325)
- One notice, as large as its words, with every button named (#330)
- Menus as wide as their longest line; More on every Files row with more than two things to do (#331)
- Choosing between copies: where each is, how good, how large; this device's first (#315)

**Home** — the hero stays still while Right is held (#299)

**Details**
- Restart for a film and an episode (#304); a show's own facts (#318); the Details tab never moves (#317)
- A row already on screen no longer scrolls the page (#319); Fix match without NOVA's old box (#305)

**Search** — whole rows only (#309), the streaming list moves up (#310), its icon and wording (#308, #311)

**Player**
- Download subtitles, lists and panels in one place and width, with even padding and a soft shadow, solid behind a list,
  clear of the clock and the cog (#289, #290, #291, #297, #298, #307)
- Subtitles, switched on, finds the best match by itself (#301); a downloaded one keeps its flag and SDH (#302)
- Chapters and Episodes always there (#292), chapters with pictures (#293), whole episode cards (#295)
- The logo on Preparing playback (#294); a Skip button that is smaller, stays still and can be reached (#303)
- Audio boost without a crackle: Supernova's own, in a rebuilt engine (#306); what this TV can't do is hidden (#296)

**Files**
- A connection's folders as rows of their own: Change, Remove, Add a folder (#212). Turn off now reaches all of them
- One status for a scan (#324), one column of buttons, finished copies in order (#327)
- Test connection counts folders inside folders (#326) and says when nothing answers (#328)
- Choose a folder opens folders at once and leaves the system's own out (#332); Include adds in one press (#323)
- Files is drawn once as it opens, not once for each set of figures (the audit's check 4)

**New, small**
- Suggested tags at the top of the Tags list (#316)
- Copy to this device from a poster's menu and from Details (#329)

**Settings** — the subtitle sample is in the font chosen, and Network options shows the newer methods as they are

**The report** — films judged at the TV's own rate (#312), why a picture failed (#336), where the focus slipped (#337), and
six improvements in saying why, where and how sure (#338); long texts are cleaned
of paths without delay (R441, #342)

**NOVA:** checked up to 30 Dec (6.6.17 and later). Nothing taken; what is worth taking is in `docs/0.159/NOVA_CHECKS.md`.

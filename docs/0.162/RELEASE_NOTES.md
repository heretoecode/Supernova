# Supernova 0.162 release notes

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

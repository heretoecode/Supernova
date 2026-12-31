# 0.162.1: judgement calls

Things decided without asking, each with its reason, so they can be changed later.

- **#314, a scan slows a running copy instead of stopping it.** The issue allowed one pause per scan or none. None is
  simpler, and scans still come first: the copy keeps to a quarter of the time and 2 MB/s.
- **#314, network copies kept by 0.161.2 are offered, not removed by themselves.** 0.161.2 didn't write down why each was
  kept, so Transfers asks once (Remove them · Keep them). From 0.162.1 on the reason is kept, and they go by themselves.
- **#333, Home.** The library's count is kept by triggers in the database; a restart shows the kept copy without a second
  reading when nothing changed. **#334:** Settings makes the other tabs' rows ahead, while nothing is pressed.
- **#312, the player's limits follow the TV's rate** (100 ms at 60 Hz, 160 ms at 24 Hz). Figures from under 3 times or
  600 frames are never called "over the limit".
- **#337:** when a panel closes and its row has gone, the remote takes the row in its place.
- **#321:** the grey box is white at 16 % everywhere (the top bar's was 15 %). Closed tabs' words are soft grey-blue; the top
  bar's stay white. The left row of About shows the box in place of its underline.
- **#322:** a second line on a focused row takes the full ink too, `#0B0D12`; title and icon get a hairline more weight.
- **#325:** the headings in Playback Settings stay at 12 px, as agreed in #279.
- **#331:** a Files row shows two actions and More when it has more than two (connections: Open · Edit · More; finished
  copies and files: Play · Details · More; a folder not added: Open · Add to library · More). Drives gained "Scan this
  drive" in the menu. Library Care's decision rows and the backup rows keep their own buttons. Transfers' "Choose another
  folder" is "Another folder", so its row keeps one line.
- **#323:** Undo after Include excludes the folder again. **#327:** finished copies are listed by when they finished.
- **#320:** services go by their own names ("Disney+", "Prime Video"), with no "Open …" on pills. More Like This cards
  carry no service logo. An extra without a plain YouTube still keeps its designed picture under a deeper shade.
- **#315:** the lists of copies leave out "Last played" and the folder (shown only when two rows would read alike). The tick
  is the copy chosen by hand before, or else the first. Versions on Details closes once a copy is chosen. Delete asks
  "Delete Which Copy?".
- **#291, #298:** a list opens at the start of its row's section, the panel behind at 96 % (replaces R215). Its Back row is
  gone; the Back key does it.
- **#297:** the panel is 722 px wide, 100 px from the top. The Subtitles tab scrolls inside (fade and arrow, no bar) so as
  to stay clear of the cog.
- **#296:** surround sound stays greyed with its reason, not hidden, since it depends on the amplifier rather than the
  device. The subtitle font row hides when there is only one font.
- **#301:** the Subtitles switch tries the reading languages in order and takes the first result of the list. When it finds
  nothing, one line under the row says why. **#302:** a download for the hard of hearing is saved as `.en.sdh.srt`.
- **#295:** the playing episode's card says "Playing · 34 min left"; "Watched" is left to the corner tick.
- **#293:** a chapter's card shows the still or backdrop after 2.5 seconds without its own frame. The first frame shows at
  once; a livelier one may replace it.
- **#294:** Preparing playback keeps the title's place empty until the logo comes, asking TMDB if it isn't kept. The plain
  name shows only when there is no logo.
- **#303:** with the controls up, Skip is the last stop on their line: Left goes to Settings, Right comes back, Back hides
  the controls. With them down, Up, Back, Left and Right put it away and Down brings the controls up. It says "Skip intro", as
  drawn (it was "Skip Intro").
- **#304:** a season's own More menu offers Restart as well as the show's.
- **#306:** the crackle was NOVA's compressor library, which forgot how loud the film was at each step and then yanked the
  gain back. The engine has its own gain now, with the same levels. It knows the last three seconds' loudest sound and
  moves over 80 ms. The engine is rebuilt for this.
- **#309, #310, Search:** with plenty in both lists each shows three whole rows. Arrows stand in the gaps, with no fade.
  **Also spotted:** the last tip under "What you can search" was cut at the foot of the page. The Titles tip is shorter
  now, and all of them fit.
- **#305, Fix match:** films show the work in place too, not only shows. While it runs the remote stays on the card, Back
  included. If it fails a notice says so and the page stays. "Refresh and stay" keeps the page open.
- **The late Netflix button:** an answer is remembered while the app runs, so a title opened again has its button at
  once. The very first look at a title still waits for TMDB.
- **#317:** nothing on the Details tab takes the remote, so Down there does nothing and Up goes straight to the hero.
- **#318:** "and 2 more" counts other kinds of video, not episodes. A frame rate reads "23.976 fps", as on films. HDR says
  "SDR" when the files were looked into and have none. Episodes looked into by an older version have no languages
  written down, so they are looked into once more when their show is opened. Films' Location lost its raw path too.
- **#299, the jumping hero:** the hero itself never changed size. The page had been left 183 px down (the height that
  shows the first row whole), and nothing brought it back up while the remote was on the hero. It always goes to its top
  now. A held key moves one hero every 200 ms instead of as fast as the remote repeats, so that pictures keep up.
- **#324, the scan status:** the scan was still running; the words were wrong. Three places each had their own idea of
  "scanning"; there is one now. "Scan library" stays as the button when nothing runs (nothing is said about a scan). A
  failure stays until the next scan instead of five seconds. While a stop is being carried out it says "Stopping…". The
  steps ("Looking in SFTP 1 · 42%") are kept on Library Care › Scan one source only.
- **#326, Test connection:** the folders counted are the ones straight in the connection's folder; the videos are those
  and everything below. When it stops early the number is rounded down ("1,200+", not "1,237+"). The switched-off line
  leaves out a second "Connected". The Test button on a connection's row still only says whether it can be reached.
- **#328:** the same words for SMB, FTP and WebDAV with their own usual ports. If the port already is the usual one, it
  says to check the address instead.
- **#332, the folder picker:** backups, subtitle fonts and set-up use the same pop-up, so they changed with it. Back goes
  up one folder at a time as far as where the picker opened, then closes it. Other names hidden: folders that begin with a
  full stop or "$", lost+found, RECYCLER, @eaDir and #recycle; "Android" only on this device and its drives, as a server
  may have a real folder of that name.
- **#212, a connection's folders:** while the remote is on a folder's row its count steps aside and the path is cut from
  its left ("…media2"), as Change and Remove need the room; for the same reason those two are words without icons. The
  last folder has no Remove: that is Remove on the connection. Remove works at once, with Undo; a changed or added folder
  joins with Save, and says "new, joins with Save" until then. Choose a folder is a page over the form (the folder rules'
  own page, on the server) and opens in the folder that holds the connection's; Back goes up as far as the server's top.
  Its second line says what the library has from there; how big a folder is isn't asked for, as a server would have to
  be read right through to know. Test's answer stays under the help, where the form's other answers are. Editing saves
  back to Connections instead of opening the folder. A new connection still has its one folder typed.
- **#212, found on the way:** Turn off reached only the first folder of a connection, so the others' titles stayed. All
  its folders go together now. Choosing another Type could send the remote to the first tab; it stays on the form.
- **#316, suggested tags in the Tags list:** the three strongest, in order of strength (a new tag isn't always first). For
  several titles at once (select mode) there is no Suggested section: Add suggested tags does that. A suggested user
  counts too, and is then not repeated under Users. A fourth suggestion doesn't move up when one is ticked. The menu
  that holds the Tags row has them looked up in the meantime; if they are still not ready, the list opens without and
  the section joins at the top, the remote staying on its row. Library Care only knew tags with three titles or more, so
  the eight films left after "New: Ghibli" would have gone from it: a tag named after what titles share is now
  suggested for all of them ("one of 9 Studio Ghibli films").
- **#329, Copy to this device on titles:** a film with a copy on this device isn't offered; a show is, for the episodes
  that aren't here yet, and only those are copied. "This season" on a show's page is the one Play plays from, and its
  second line names it; a show of one season has only "Copy the whole show". A held show copies all of it. Home's hero
  menu keeps its short list. The two rows for a show have icons of their own, as Bring new episodes has the arrow.
- **The subtitle sample in Settings:** with no font chosen it is in the player's own usual font (a shade bolder than
  the page's), so the sample is what a film shows either way.

**A 0.159.3 backup on today's code (R438, #339).** Restoring one showed that hidden titles and copies picked by hand never
came back: both waited for a step nobody took. They now come back at once for files already in the library, and as each file
turns up for the rest. It is matched by the file's exact place, never by its name. The video decoder choice is still not in
backups (it depends on the box), and restored choices for playing one film apply when it is next played.

**Files draws once (check 4).** Opening Files drew its tab up to four times, once for each set of figures, and added up
the whole library for Your Library though another tab was opening. Now it is drawn once, and Your Library's figures are
worked out in the background.

**Lines the TV would have cut off (found comparing the pages' pictures).** Transfers now says "Paused: would leave 31 GB,
under your 10%"; a connection's port says "443 · the usual port", as the switch above it already says whether it is
encrypted; and About says "8 pages changed" once a version changes more than four, instead of a list that stops
mid-word. The connection form also shows the small arrows other pages have when there are more rows below.

**Speed (check 4).** Read for causes and fixed what was small; `SPEED.md` has the list. The one trade: up to 28 empty cards
stay in memory for the library pages and 28 for Home's rows, without their pictures.

**Signing waits for the Search freeze (owner, 30 December: "take the time to get it fixed properly").** #340 is fixed
before 0.162.1 is signed, though 0.161.2 stops answering at the same place. `tools/health/searches.py` was made to catch it.
So far (30 December): searching a freshly opened app eight times on each version never froze it, so preparing the list to
search is not the cause by itself. In all three freezes the last key was answered, and the app went quiet as the check
asked Android for its memory. Run 52865752225 repeats the evening before the search, with and without that question.
31 December: 42 more searches after an evening (run 52865752225) never froze in Search, weighed or not; one of the six
runs froze on Movies instead. Android's record of that one shows the drawing thread waiting inside the emulator's own
graphics driver (`libGLESv2_enc.so`, `libEGL_emulation.so`), which a Shield doesn't have, and the screen's thread waiting
at the same call as in the two Search freezes. One catch on another page is not proof for Search: run 52869897199 does
the long walk twelve times, on two emulated graphics chips, to catch a Search freeze with the same record.
Later that night: of the six walks on the usual graphics chip in run 52869897199 none froze. Run 52880518108 did eleven
more, six searches each (a twelfth never started its emulator): one froze twice in Search, before and after Android
closed the app. Both records match the Movies one: the screen waits for the drawing thread, which is inside the
emulator's graphics driver. A record is one moment, though, and Search is caught more often than any other page, so run
52883708538 counts what each page draws while nobody presses, and looks at the drawing thread while a freeze lasts.
"Nothing played" is not the check's impatience, as first thought: the film's page had not come after 20 seconds, on the
second or third evening of seven walks. That run also says what the app answered when it was asked for the film.
**What run 52883708538 showed (31 December, about 02:35 UTC).** Thirteen walks: three more freezes in Search, two in one
walk and one in another. Left alone, every other page drew 0 to 6 times in five seconds; Search, on its first visits, 26
to 50 times, as long as its loading ring turned. During the freezes the drawing thread spent nine tenths of its time
sending batches of rectangles to the graphics driver. So the app has a part in it, and #340 is not the emulator's alone.
- Found and fixed: the line under the toolbars (`LiftedPenLine`) was a rectangle for every pixel of its width. Movies drew
  856 at the test's size, now none (`PageDrawingTest`). Same look, painted once and kept as a picture.
- Not yet known: whose rectangles they are on Search, which draws two to four in the same test. Run 52887741460 asks the
  app itself, window by window.
- "Nothing played" is the check's own fault after all: the app answered "not in the library", because the check looks in
  the copy of the library in memory, which is read afresh after a film has been watched.
- The six walks on the second graphics chip say nothing: the emulator itself ended while the library was being filled.

**What run 52887741460 showed (31 December, 03:05 UTC; 11 of 14 walks read).** The one-picture line is a real saving but
not the cure: 4 of those 11 walks still froze in Search. During Search only Search's own window is drawn, with one ring
turning (the searching line) and 18 shapes, so nothing behind it floods the screen. Nothing in Search's own code was
found touching the screen from a background thread. Run 52891356213 (f1c09e169) writes down what waits in the screen's
queue during a freeze and whether pages are still drawn. The top bar's "touched from" line in the app is for that run.

**Corrections (31 December, 03:40 UTC), after run 52891356213 (6 of 14 walks froze).**
- Every closure Android recorded in this hunt, 18 of 18, has the same reason: the check's own question to the app went
  unanswered for ten seconds, and Android ended the app there and then. None is an ignored press of the remote. Whether
  the app would have come back is therefore not known.
- Every profile called "during the freeze" was of the app started afresh afterwards, not of the stuck one. The "flood of
  rectangles" says nothing about the freeze. The line under the toolbars was a real waste all the same (856 to none).
- In 15 of the 17 records that list the drawing thread, it waits for the same answer from the emulator's graphics
  driver; in the other two it is between two pictures, so pictures may still have been coming. Not settled.
- Next run: a question may wait a minute, so a stuck app lives long enough to be looked at; the app's own watch keeps a
  file: how long nothing was answered, whether pages were drawn meanwhile, and what waited in the queue.
- "Not in the library": the check now asks again until the library has been read afresh.

**#340 explained (31 December, 04:15 UTC): the freeze was the check's own doing.** In run 52895312536 a question went
unanswered for 30 seconds while the app's own diary shows its screen's thread was never silent for three.
- After every step the check asks Android to weigh the app (`dumpsys meminfo`). The app counts its own views for that,
  and with 60,000 titles it takes many seconds. Android hands an app such requests one at a time, so the check's next
  question waited behind it, and after ten seconds Android ended the app.
- The figures: of 342 Search visits after a finished weighing one lost the app, and there the two weighings before it
  had not finished; of 41 after an unfinished one, 15 lost it and one more got no answer.
- Longest the screen's thread was silent in those fourteen walks: 4.5 seconds, sorting 60,000 titles.
- Changed: a huge library is weighed from outside, without asking the app, and a freeze is now what the app's own diary
  calls a silence longer than Android allows a press to wait (5 seconds). Android's ten seconds are back for the proof.

**Found on the way (31 December).** The full test build of a24933b13 failed one timed test. The stopwatch was right: the
report's clean-up of paths read the rest of the text again from every path. Fixed at the cause (R441, #342), not by
giving the test longer. Sorting 60,000 titles on the screen's thread takes up to 4.4 seconds on the emulator (R442,
#343): left for the next build, since no ordinary library shows it.

**Proof for #340 (31 December, 05:05 UTC).** Run 52899221141, Android's ordinary ten seconds, the app weighed from
outside: fourteen walks, 84 searches, none lost the app. The two rounds before the cause was known lost it in 12 of 28.
Left in those walks, and harmless: a few blank answers from the emulator's connection, a page asked about while it was
changing, and one film not found while the library of 60,000 was being read again.

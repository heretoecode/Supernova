# 0.163.1: judgement calls

Things decided without asking, each with its reason, so they can be changed later.

## Fixes

- **#378, the descriptions in Settings.** Their colour was already the agreed one; the letters were so small and thin that
  the screen blended them into grey. They are one size larger (22 px, as in the panels), with a hairline round them, and
  the side panels' second lines have the hairline too. This replaces "reads as about 75%" in RULES for the focused row.
- **#377.** The old name is gone from every language's texts, not only from the English ones.
- **#373.** A film in a folder named after another film and year keeps its own name when it has a year of its own.
- **#374.** "Series 4" and the French, German, Spanish, Portuguese and Italian words for a season count as a season's folder.
- **#376.** FRENCH, WEB and the like at the very end of a title in capitals still go; inside the title they stay.
- **#383.** With only "the", "a" or "an" typed, Search stays as it was before typing; results start with the next word.
- **#379.** One of the 63 stays: the see-through style is used by two screens in the manifest.
- **#380** came along with the engine build for #369; neither hole could be reached from the app.

## #363 Connections

- **Sonarr's row is there once,** under Sonarr and Radarr. The mock-ups show it under Coming to your library as well, from
  before Radarr joined; it is one connection, and a second row would only open the same panel.
- **Headings are in sentence case** ("Coming to your library"), as every heading in Settings is, not as drawn.
- **No address goes in a backup either,** only the switches. A connection is typed once more after a fresh install.
- **"Remove watched titles by themselves" is in no backup,** as with "Remove the network copy": what deletes files is only
  ever switched on by hand.
- **An address without http:// or https://** is tried both ways, and at the server's usual port when none is typed.
- **A redirect is never followed** (the key would go along with it), except from http to https on the same server.
- **A server that stops answering stays connected.** Test says what is wrong; its switches don't all go grey for an evening.
- **A new address or key tests itself** when the keyboard closes, so Test is only needed to look again.
- **Request as lists Seerr's users by name.** One who has only an email address goes by what stands before its @.
- **Rows that wait for a connection** say so ("Connect Seerr first") instead of hiding.

## #364 Discover and request

- **"Arrived"** is a seventh pill: Seerr has the title, this library hasn't noticed it yet.
- **The rest of a season** goes through Sonarr when Seerr says it has nothing left to ask for.
- **People's pages, and faces you can select in Cast and Crew,** are there only with Seerr connected, as the sheet says of
  everything in it. Without it a person in Search still fills the field.
- **The season picker** opens with the seasons that are out ticked, and its button sends at once; "Ask before requesting"
  is the one extra question.
- **Coming Soon** has at most two new seasons of shows you follow (Sonarr), then films and new shows, soonest first.
- **Trending This Week** is Seerr's own ("through Seerr") when you aren't signed in to Trakt.
- **Not in Your Library** shows ten titles at most and stands above the titles to stream. Missing seasons are looked up for
  the first three shows found.
- **A person's All Titles** comes twenty at a time as the remote nears the end, so the drawing's "and 24 more" isn't there.
  **Known For** is the twelve with the most votes on TMDB. Talk shows and the news are left out.
- **Trakt on a person's page** opens the code to scan, as TMDB does on Details: a TV has no browser worth the name.
- **Coming to Your Library** has fifteen cards at most and includes Radarr's calendar when Radarr is connected. Its one
  switch is in Customise Home and in Settings › Services; Customise Home lists it only with a server connected.
- **The explanatory line under Home's row** in the drawing is taken as a note to the reader, not built.
- **Your Requests** opens from a row at the top of Your Library, under the heading Requests. The drawing doesn't say where.
- **Cancel request there** asks nothing first; a notice says it is cancelled, and asking again is one press.
- **"airs weekly"** isn't shown: Seerr doesn't say it.
- **Search's own headings** are in Title Case now (In Your Library, Genres in Your Library, People in Your Library), as
  the drawings have them and RULES asks of headings.

## #365 Removing tells Radarr and Sonarr, and Space Saver; #368 Rate it

- **Undo on every delete** once Radarr or Sonarr is connected: the files go when the notice has gone. Without either server
  deleting is as you approved it: at once, no Undo.
- **Radarr and Sonarr only stop looking** (unmonitored). Nothing is ever deleted there, and their lists stay whole. A season
  that goes unmonitors its episodes; the show itself only when all of it went.
- **"When I remove a title":** Stop looking = the switch is there and on; Ask = there and off; Nothing = not there.
- **The Trakt watchlist switch** is for films and whole shows, when you're signed in to Trakt.
- **Space Saver works without the servers** too: the list, without the room bar.
- **The card as a film ends** has both questions in one. It doesn't come for episodes, private playback, or files that
  aren't films in the library. The remote lands on Keep it, never on Remove it. Remove it asks nothing further (it was the
  question) but has the Undo notice, always.
- **A rating is sent as it is given;** rating again later replaces it on Trakt.
- **"Ask in a week"** asks once more, on Home. Back there leaves it to Library Care instead of nagging.
- **Remove watched titles by themselves** (Never until you change it): looks once a day, never while something plays. A
  title goes only when every user has finished it, the last of them that many days ago, and nobody has begun it again; a
  show only when every episode here is finished. Only files that Radarr or Sonarr list by the same title, name and size
  go, and only after the server has been told to stop looking. Kept titles, and those to ask about in a week, stay.
  Whatever isn't certain stays. Each one is listed in Space Saver afterwards. There is no Undo for these.

## #366 Worth a Better Copy

- **Where it is:** a row in Library Care's own list, under To fix, and only with Radarr or Sonarr connected. The page is
  called Worth a Better Copy throughout (the drawing's path says "Worth Upgrading").
- **What counts as weak,** in the list's order: Low quality (below 720p, or a 720p film under 2 Mb/s) · Old format (AVI,
  WMV, MPEG and the like) · Stereo only (1080p or 4K, films from 1995 and shows from 2008: older ones were often made that
  way) · Low bitrate (1080p under 2.5 Mb/s, 4K under 8; half that for HEVC and AV1) · Mixed quality (a season below the
  show's best). A season counts when half its episodes do. A film's best copy is the one judged. A file that hasn't been
  looked into isn't listed, nor are films without a match, or Specials.
- **"blocky in dark scenes"** and **"5.1 surround"** in the drawings aren't shown: nobody tells Supernova either.
- **The search goes out when the Undo notice has gone.** For ten minutes the row says Searching, then "nothing better found
  yet", with its buttons back; once the new file is there, Arrived until the library's next scan.
- **If Radarr's or Sonarr's own quality setting is met already,** it wouldn't replace the copy, so it isn't asked and a
  notice says so. Supernova never changes that setting.
- **Your place carries over** for 60 days after asking, for every user, even when the new file has another name.

## #367 Finer settings

- **Defaults:** what the sheet states wins. Otherwise a setting starts as Supernova was: jump 10 s, no pause, Ask, Normal,
  Never, subtitles Always, evening mode off.
- **Crop black bars** isn't built (engine work). A film has no "binge" choice. "Best for this TV" ignores earlier picks.
- **Up Next:** Keep watching doesn't cancel the next episode at the end; the countdown runs to the episode's real end.
- **Counts as watched:** without credits data 90 % counts (it was the last 5 % or 3 minutes).
- **Presets** leave the font alone and sit under Default Appearance; Standard is what a new installation has; My own is
  passed over while nothing is saved.
- **Theme music** comes only from a file in the show's own folder. Nothing is fetched.
- **Foreign-language parts:** tracks made of pictures (PGS) and MP4's own text tracks aren't covered. With no subtitle on,
  the file's own foreign parts still show unless Show subtitles is Off. "Experimental" stays until seen on a playing video.
- **Marks on posters** are on, on library posters only. Recently Added starts as it was.
- **Hide ratings until watched** covers Details' Reception too; awards stay, and so do scores of titles you don't have.
- **Age ratings off** takes the badge off heroes and the loading page; the fact on Details and the player's stay.
- **Evening mode:** Gentle, Medium or Strong, in half-hours; the screensaver isn't tinted. Clock times are in backups now.

## #369 Night mode and clearer dialogue, #380 OpenSSL

- **The engine was built again within this version,** so the two OpenSSL fixes came along.
- **Night mode also turns bangs down.** Sound in three or four channels is treated as stereo.
- **On its own** it goes off at 07:00. Switched off by hand during the night, it stays off until morning.
- **With passthrough** the three rows are grey and name the amplifier's own setting.

## #370 Your own library pages

- **Folders, tags and genres** narrow each other; several of one kind widen it.
- **The + in the top bar** is there only while there is no page. A page that isn't in the bar still shows its name there
  while it is open.
- **Every page is offered as a Home row,** hidden until switched on, fifteen titles at most.
- **Place among your pages** is an extra stepper, to put them in order. Each page keeps its own filters and columns.

## #371 Surprise me, three Home rows, What did they say?, Playing at its best?

- **Highly rated** is 7.0 or more. Only films of 40 minutes or longer count, so no clips.
- **The rows are on at first,** after Continue Watching and Coming to Your Library. The evening changes at 05:00. Hidden
  Gems has its own gem (the star is Popular's) and includes shows. Scores stay off while ratings are hidden.
- **Surprise me:** unwatched means never begun. It picks from the whole page, not the toolbar's filters. With a length
  chosen, shows are left out. Another user's library is judged by your own progress; a guest isn't offered other users.
- **What did they say? is holding OK:** holding Left rewinds already. It reads your subtitle language, else the spoken one,
  else any.
- **Playing at its best?** calls the setting what Settings calls it ("Match the video's frame rate"). Dropped frames are a
  fault above one in 200. The buffer is at least what it says: the engine counts it in hundredths of the film. Atmos isn't
  named: the file's details don't tell it apart from TrueHD.

## Fixes

- **#385** a missing backdrop is replaced by the poster, whole. **#386** a phone's rewind and forward are the remote's own
  steps. **#387** the row's line now reads "Part-watched and next episodes".
- **#389** Details and the lists take the codec from the file itself; the name is used only when the file hasn't been
  measured yet.
- **#390** a copy's job that is told to stop before Android has started it waits for that start, then ends by itself.
- **#391** the TV's own decoder turns the picture. A turned video that only the built-in software decoder can play (none
  known from a phone) still lies down. A mirrored selfie stands upright, still mirrored.
- **#392** a server that says no at the connection's own top folder asks for the login; further down, a No is that folder's own.
- **#393** a No to Android's question is remembered: nobody asks again unasked, and the first row of This Device says what is
  missing. Films on a server play without it. In the player, for a film on this device, Not now closes the player.
- **#394** a small question to a Windows share may take 20 seconds, a piece of a film 30 (both were 60, as long as the player
  waits altogether). A lost line is hung up without a goodbye; the server tidies up by itself.
- **#395** an answer that never came isn't kept, so the next scan asks again. No extra rounds within one scan.
- **#398** it is told once, on the page in front or the next one, for twelve seconds. Viewing history is a file of its own and
  stays; matches made by hand do not.
- **#399** the place is kept until the first key is pressed, because copies and connections are listed a moment later.
- **#402** panels and menus grow with Android's larger letters. Poster names still end in "…" when they are long, and at
  1.15 the hero's small line can stand behind the top bar's words: both read well at the Shield's usual size.
- **#403** the clock has its own corner of the shade, not a band along the whole top: the middle of the picture stays as
  it is.
- **#382** the Fix match page, which shows Files' tabs, moved to the same height (it stood 4 px lower).
- **#396** the setting, all 29 translations and the code that switched the language are out. The television's own date and
  number habits still apply. A language chosen before no longer does anything.
- **#405** a restore that can't be prepared now says that nothing was changed, and the diagnostics report says which step
  stopped and where, without naming a file.
- **#406** a folder on a Windows share is asked for afresh every time, as older servers always were. Opening a folder twice
  costs a moment; missing a film costs more.
- **#407** a copy that fails while the drive has no room for the rest of it stops with "full", whatever failed first. With
  room left it is still the server that is asked again.
- **#408** from one page, each kind of page opens once until you are back there, or eight seconds have gone by.
- **#409** an episode left in its credits is also finished for Continue Watching, so the next one is up. It went by the
  file's own mark until now, which said the same.
- **#411** figures in a name count as numbers, so "2 Spoons" comes before "10 Spoons": the rules didn't say, and it is how a
  person would shelve them. The same order is used wherever names are sorted: library pages, lists, Home rows, Search,
  Library Care, and files and folders.
- **#412** a DVD's subtitles show in its own colours. Only without a palette, or with one that leaves nothing to read on a
  dark scene, are they painted white with a black edge. The edge is what touches the clear part around the letters.
- **Access taken away:** opening this device's storage always asks for it, also when nobody had said No. The row at the top
  of This Device still comes only after a No.
- **Android's log:** servers' addresses are taken out where every line passes, not in the two hundred places that write
  them. The public services' names (TMDB, Trakt) go too; the diagnostics report still has those.
- **The time on the player's bar** is 4.49 to 1 on a test card's pure yellow, where 4.5 is asked. The bar stays as approved.
- **#394, again:** a film whose line drops a third time within half a minute is tried four times more, three seconds apart,
  before the message comes. So a file that is damaged on a server takes up to about half a minute to say so.
- **#397, again:** the first fix switched on the Theora decoder but not the .ogv file it comes in. Both are on now.
- **An SFTP server with another key than before:** its folder now says "Box doesn't show the key it had before", why that
  can be, and has the button "It's still my server". The old setting for it stood on no page any more. Nothing is trusted
  without that press.
- **#413** the player lets go of its engine on a thread of its own. The screen waits for it at most 80 ms; a film opened
  straight after waits until the last one has let go, eight seconds at the longest.
- **#414** films and connections in the report cover all the time since the last report, each marked with its version if it
  was an earlier one. Faults stay those of the version you have now: an old version's are mostly mended.
- **#414** a film that fills its buffer again because you paused it for long isn't a stall, and isn't counted as one.
- **#334** Settings makes its other tabs' rows ahead only while the remote is still, and what Home and the library pages look
  up online waits while you are in Settings or any other page. Details still looks up its own title at once.
- **#408, again:** a page doesn't hear OK while a panel of its own is open. It was pressed before the panel had the remote.
  The health replay then found the same one step further in: five OKs in one breath on Filters › Watched opened its list
  twice. A panel now doesn't hear OK either while another stands on top of it. The final test run was begun again for it.
- **#395, again:** TMDB answers a search for a film nobody made with an empty list. A "no such page" therefore comes from
  something in its place, and says nothing about the film. An answer that can't be read isn't kept for the next time.
- **#416** a jump counts as under way until its picture is there, or for a minute after the engine has given it up. A line
  that has to be opened again in that time goes where you jumped to, and the film plays on if it was playing.
- **#420** if you leave your own page with Back from the top bar, the remote stands on the name of the page that is open.
- **#418** a film watched to its end goes to Trakt's history, and the pauses Trakt had kept of it go. With no connection it
  waits and is sent later. It is told once per viewing, and only with "Scrobble what you watch" on, as before. The
  inspector tried it on 0.162.2 after all (run 53192161828): a film watched to its last second was never told in one of
  three tries, and one left in its credits only once the app was opened anew. Both now go the same one way. Our replay
  (run 53189487532, check 67) saw the film watched to its end go straight to Trakt's history.
- **#388** has tests for the ten classes the inspector put first. The other 38, mostly pages and looks, are left for the next
  build: nothing in the app is known to be wrong there. This was put off without being listed here until the owner asked.
- **#425** a new install makes its first automatic backup after a day. Before, it made one within minutes, still empty, and
  that one stood above your real backup in the list. A backup you make yourself is made at once, as ever.
- **#407, again:** a copy that had only its place in the library left to get when the drive filled also says "full", and
  keeps the whole film.
- **A forced subtitle track, once in the last health run,** showed nothing when it was chosen straight after a DVD-picture
  track and the film was sent back 50 ms later. By itself it always shows. No hand is that quick, and a cure means a new
  engine, so it is left for a later build and has an issue of its own.
- **#424** Test on a connection's row answers a wrong password with "The login was refused · check the user name and
  password", the connection form's own words, for every kind of server.
- **#423** when somebody else is chosen in the middle of reading the library, it is read again, ten times at most; after that
  the page keeps the library as it was and says so.
- **#422** long genre names shrink (the owner's yes, 1 January). The smallest is 9 against the usual 13; a name that is still
  too long then ends in "…".
- **Two checks were put right on the last evening, not the app:** the test of a film that can't be deleted now makes its
  pretend server wait (it could answer before anyone had looked), and the days under Search's Coming Soon, counted from
  today, are left out of that picture's comparison.
- **Issues only a real television, server or pair of ears can settle** stay open after the signing, marked `not-proven`, until the
  owner has seen them: the walkthrough's first list names them.

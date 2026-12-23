# 0.161: judgement calls, feature by feature

Where the page sheet or its frames left something open, this is what was chosen and why. Say the word and any of them
changes.

## Onboarding (#103)
1. How far you got is remembered while the app is open, not after it closes: a fresh start is six presses.
2. The Languages step is never skipped, even with everything set: it is where **Finish and start scanning** lives.
3. Finish with nothing chosen goes back to Welcome instead of looking for videos that aren't there.
4. Where to watch sets the country only; your services are chosen in Settings.
5. **Finding your videos** stays at least 20 seconds, and says "No videos yet" only once a scan has really ended.
6. In the folder picker OK ticks a folder and Right looks inside it; **Add** is at its foot.
7. Unticking one folder inside a drive used whole keeps the other folders ticked.
8. A server can't be emptied here: "To take a server away, use Files."
9. Back does nothing while a backup is being restored: leaving would undo it half way. If it was cut short all the same,
   you are back at the backups: "The restore was cut short. Choose the backup again."

## Trakt list row (#104)
1. A list is read up to its first 300 titles; longer ones say so. Each title is one question to JustWatch.
2. When a title is on several of your services, your preferred one wins (as everywhere).
3. A new row goes at the end of Home; move it in Customise Home.
4. Choosing a list moves the remote to **Add row**.
5. A long press on the row's cards opens its window directly, with **Delete this row**.
6. A list that is both trending and popular is shown once, under Trending.

## Supernova screensaver (#107)
1. Only titles with a backdrop of their own are shown.
2. The line under the name reads "Movie · 2019", as the app says elsewhere, though the setting says Films.
3. The name and the clock shift by a few pixels with each picture, so nothing burns into the screen.
4. A picture that can't be read is passed over; with nothing at all to show it is black with the clock.
5. With Android's "Remove animations" on, the pictures stand still.
6. If the TV has no screensaver page to open, a notice says where to choose it.

## Media Transfers (#106)
1. Films go straight into Movies; episodes into TV Shows › the series › Season n, each with the file's own name.
   Subtitles beside the file come along. Nothing already there is ever replaced: the copy becomes "name (2)".
2. **Slow down** (while you watch) is at most 2 MB a second and a quarter of the time; outside the full-speed hours a
   copy works half the time, so browsing stays quick. Scans hold every copy, boosted ones too.
3. A lost connection or an unplugged drive is tried again by itself, first after 30 seconds, then up to every ten
   minutes. Only what can't mend itself waits under **Needs your OK**, with its reason.
4. A copy bigger than the drive has room for offers no **Copy anyway**: it can't fit. It goes on by itself once there
   is room.
5. A copy that differs from the original is made once more; if it differs again it stops and says so.
6. **Remove the network copy** also asks that the copy is matched and its subtitles came too; empty folders on the
   server are left. A backup never switches it on: it deletes files, so it is only ever switched on by hand.
7. The last 20 finished copies stay listed.
8. **Bring new episodes** brings what is new from the moment you switch it on, not the back catalogue; one file per
   episode, and none you have here already.
9. When the same title is on this device and on the network in the same quality, the one on this device plays.
10. A focused row in Files keeps its approved buttons: the frame's Play and Details there were not added.
11. **Cancel** and **Stop bringing new episodes** give the Undo notice too.
12. UPnP servers aren't offered: they don't give the file itself, only a stream.
13. The notice follows RULES §7b (Understood first, the line that runs down). The older Undo notices don't yet; noted
    on `docs/POLISH_AFTER_0160.md`.
14. The network copy stays whenever there is any doubt: the file has changed since, or a subtitle beside it isn't here.
15. A copy that fills the drive gives half a gigabyte back, so the device keeps working, and goes on from there once
    there is room.
16. A file that is still being written on its server waits: "still being written, tries again by itself".
17. A long list shows its first 40 rows, then "and 262 more, as these are done" (Library Care's wording).

## Users and tags (#105)
**Who is watching**
1. The user icon stays hidden until Supernova is set up. After a switch, Home is drawn afresh and any other page is
   opened anew; the remote stays on the icon.
2. After four hours away the device's default user is back, as if Supernova had just been opened.
3. The drawings mention a watchlist. Supernova has none of its own (Trakt's belongs to each user's account), so the
   words say "Progress reset" and "Each person gets their own progress and Continue Watching".
4. What was watched before users arrived is Me's. A place kept beside a file on the network is the default user's
   alone.
5. "Watch without Alex?" isn't asked for something you are part-way through or have watched, nor for a title that is
   also yours. With more than two people the buttons read "Wait for them" and "We're all here".

**Guest**
6. Also locked for Guest: Customise Home, moving and hiding rows, editing or adding a page of your own, Artwork and
   Edit users and tags. For these the notice says "Guest watches anything; changes nothing."
7. **Clear guest** is carried out when its notice goes, so Undo keeps everything as it was.
8. In onboarding Guest starts switched off. Left out, "Add Guest" waits in Edit users and tags.

**Groups**
9. "Also in" shows only while adding a user; later it is changed from the group.
10. A new group exists once it has a name and two people. Groups have no Trakt row.
11. Deleting someone from a group of two deletes the group too. "Move to …" offers the groups that stay, then other
    groups, then people, then Leave untagged.

**Tags and suggestions**
12. New titles are those of the last four weeks. The row has a second button, "Show them", for the list.
13. "Tag them" shows just those titles on Movies (or TV Shows when there are no films); Done goes back to Library
    Care.
14. New tags are offered from collections, studios, directors and a fixed list of subjects, at most three at a time. A
    very large studio never makes one.
15. "Only Alex watches this" isn't suggested for the device's default user, who watches most things alone.
16. A Fix match copies users and tags to the new title; the old name keeps them, should the match be put back.
    *(Replaced in 0.161.1, R349: they go with the match, and come back when it is put back.)*
17. In select mode, "Select all" turns into "Untick all"; holding OK does nothing there. It is also in list view's
    toolbar.
18. The Tags list says "3 of 8" beside a tag only some of the ticked titles have.

**Pages**
19. In Filters another user starts at Hide; Off brings theirs back; Only shows nothing else. Several Onlys add up; a
    user and a tag together narrow it down. The choices belong to whoever made them.
20. The users and tags groups appear in Filters once there is another user or a tag, and the page's line only when
    something is hidden.
21. A tag's row on Home sits under Continue Watching and Watch Next, newest first, at most 50 titles. It is moved and
    hidden from Edit a tag, not on Home.
22. Details shows as many users and tags as the description is wide, then "+2".
23. The long-press menu on More Like This has Playback, watch status and Tags; not Add to Watch Next.
24. The folder picker starts from the folders your library uses, since only their videos can be given to anyone.

**Backup**
25. Everyone's watch history goes in when Viewing history is chosen, folder rules when locations are, and Trakt
    sign-ins never. Restoring users and tags without the history keeps what each remaining user watched here.
26. In the restore list, "Filenames and locations" shares its row with what is left over.

**With no room left on the device**
27. A tick, a new tag or a switch of user still works, until Supernova closes; the report says it couldn't be kept.

## Network statistics (#121)
1. The week is the last seven days by the clock on the wall, today included.
2. "Fine for everything" starts at 100 MB/s, "Fine for 4K" at 10.
3. A pause counts once a film has been running for ten seconds, so starting and skipping don't. The page can therefore
   show fewer pauses than the report, which counts them all.
4. One row per server, even with two logins on it. USB drives are one row, and any read error there turns it red.
5. Only while Diagnostic logging is on; with it off the note says so. Clear diagnostics keeps the week's figures.
6. By Source now uses your own names too (R300): it showed a server's address, and called USB drives "This device".

## Supernova on the Shield's home screen (#78)
1. **Recently Added** is on from the start: Android lets an app have its first row without asking. Every other row
   starts off.
2. A row taken off on the Shield, or that Android refused, turns its own switch off; one taken out of Play Next stays
   out until you watch the title again.
3. Turning the main switch on again asks Android about each chosen row, one after the other.
4. It is brought up to date after a scan, after playback, when the user changes, on leaving Supernova if something
   changed, and otherwise every 30 minutes while it is open and every six hours while it is closed.
5. Guest and private mode leave the home screen as it was. Nothing is updated while a video plays.
6. OK switches to the user the row is for before it opens the title. In Play Next it follows Settings › Playback ›
   When a video was started.
7. Trakt list rows aren't offered: their titles are on streaming services, so there is no Details to open.
8. Recently Added leaves out what you have started, as Home does: those are in Play Next.
9. A tag's row can be chosen too, once the tag has a row on Home.
10. NOVA's old home-screen code is deleted, not left switched off: nothing used it any more.
11. A title without a backdrop shows its whole poster, as on Home, rather than a strip of it.

## Found while reading it all again (R301 to R338)
1. **Trakt has signed you out** (R333): the box and its words are new. "Trakt has signed you out · What you watch isn’t
   sent to Trakt until you sign in again. · Your history in Supernova stays as it is.", with Sign in and Not now. It
   takes the place of NOVA's "Authentication error" box, comes at most every six hours, and never in the player.
2. **Ways in from other apps** (R334): opening a video with Supernova stays open to all. The Shield's own search still
   can't find your titles, as you left it in 0.158 (judgement call 99); if you want it to, that is a small build item.
3. **Names in a backup** (R337): an address in a name you typed, or what follows "password:" or "secret:", isn't written
   to the backup; the rest of the name is ("The Secret: films" comes back as "The Secret"). Nothing left: "Row" for a
   row, "Library" for your own page, and the folder's own name for a favourite.

# Walkthrough: 0.163.1

Page by page, in the app's order. Anything found goes into this version's review notes and is fixed first in the next
build. The list is long because the build is: take it a page an evening.

## First: what the tests could not prove
1. **Seerr, Sonarr and Radarr themselves.** Every test used a pretend one. Settings › Services: connect each; Test should
   say Connected. Then ask for one film and watch its state change. (#363, #364)
2. **Night mode and Clearer dialogue** (player › Settings › Audio): they need ears. Try a loud film with Night mode on and
   off, and a mumbled one with Clearer dialogue at Medium. (#369)
3. **Playing at its best? › Turn it on,** with "Match the video's frame rate" off and a 24 fps film: the TV goes black for a
   moment, then the panel says All good and the sound is still there. (#371)
4. **Foreign-language parts** on a film with a few lines in another language. Settings still says Experimental. (#367, #191)
5. **Settings, up and down the rows**, right after the app has started: it should keep up with the remote. (#334)
6. **Back out of a film**: Home or Details should answer at once, without the one-second freeze. (#413)
7. **A film over SMB while the connection drops** for half a minute: it should carry on by itself. (#394)
8. **Trakt**, with scrobbling on: watch something to its end, then look at your history on Trakt. (#418)
9. **A phone as the remote:** rewind, fast forward, and picking a place. (#386)

## You asked to be reminded of these two
1. **Search, before typing: the genre cards.** A long name ("Science Fiction", "Documentary") now has slightly smaller
   letters, so that all of it fits; the short ones are as they were. Is it still easy to read from the sofa? (#422)
2. **The tests for the four classes left over** (#388): nothing to see on the TV. They are the safety net under the player,
   its controls, putting back a backup, and Search's pictures. Another 38 classes, mostly looks, are left for the next build.

## Settings
- **Services:** the keys are never shown in full.
- **Playback, Audio, Subtitles, Library:** the new rows; every description readable. Subtitles › Preview.
- **Library › Library Pages:** Add a page; give it a folder; switch "A row on Home" on.

## Home
- Three new rows after Continue Watching and Coming to Your Library. Customise Home hides any of them. With ten rows in that list,
  "Add a row" and "Add a Trakt list" are now further down: keep pressing Down.
- Evening mode (Settings › Library): warm pages, untouched film.

## Library pages
- **Surprise me** at the end of the toolbar: change a wish and the count changes; Pick one; Another; Details.
- Marks on posters, as set in Settings.

## Details and Search
- Search's genre cards: a long name fits now. **(Asked for: see above.)**
- A title you don't have: Request, then Undo. A show with gaps. In This Collection. A person's page.

## The player
- **Hold OK:** back ten seconds with subtitles, which go by themselves. A short press still pauses.
- Settings › Playback › **Playing at its best?**
- At a film's credits: how was it, and are you done with it.

## Files
- **Library Care › Space Saver:** start with a film you can spare. The notice comes first; the file goes when it has gone.
- **Library Care › Worth a Better Copy.**
- **Your Library › Your Requests.**

## Files and Settings
- The tab row stands 12 px lower, as you chose. (#382)
- Settings › System starts with Backup: Interface language is gone. (#396)
- Settings › System › Restore, if you have a film on the Shield itself: it now works. (#405)
- For your fresh install: your own backup should be the top one in Restore, not one made minutes ago, and after Restart now
  the row should be back to normal. (#425)

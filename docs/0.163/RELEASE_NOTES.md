# Supernova 0.163 release notes

## 0.163.1 (code 1631) — signed 2 Jan 2027: ask for it, tidy up after it, and settle in for the evening

Signed by run 53231505524 from conformance run 53220918400 (every test passed, lint and ratchets within their counts, all 222
page pictures as approved). The APK is that run's `supernova-0157-signed-qa` artifact.

The biggest helping of new things since onboarding: nine approved features, and every fault the inspector's health run
found in the signed 0.162.2. Proof in `DONE_CHECKLIST.md`; judgement calls in `JUDGEMENT_CALLS.md`; what to look at, page by
page, in `WALKTHROUGH_0163_1.md`.

**Connections to your own servers** (Settings › Services)
- Seerr, Sonarr and Radarr: address and key, typed or pasted from your phone, tested as they are saved. Keys are never shown
  in full, and never leave in a backup or a report (#363)

**Ask for what you haven't got** (#364, with Seerr connected)
- Search finds films and shows that aren't in your library, and opens with Trending, Popular and Coming Soon
- A title outside your library has its own page: Request, its progress, and Undo
- A show's missing seasons and a collection's missing films can be asked for where you notice them
- Cast and crew open a page of their own; Home shows what is Coming to Your Library; Files keeps Your Requests

**Tidy up**
- Removing a title tells Radarr or Sonarr to stop looking for it, once Undo has gone (#365)
- Library Care › Space Saver: watched and still taking space, the biggest first. "Remove watched titles by themselves" is there
  too, and set to Never (#365)
- As a film ends: how was it (sent to Trakt), and are you done with it (#365, #368)
- Library Care › Worth a Better Copy: weak copies, worst first; Radarr or Sonarr looks for a better one and your place
  carries over (#366)

**Finer settings** (#367)
- Playback: jump steps, going back a little on resume, when something counts as watched, skipping by itself, the Up Next card, the
  picture's format, which version plays, a pause while the TV changes its rate
- Subtitles: presets, a full-screen preview, gentler in HDR, rising above the controls, foreign-language parts
- Audio: never pick the commentary; a show's theme tune on its page
- Library: marks on posters, ratings hidden until you've watched, age ratings on or off, when Continue Watching lets go, and
  an evening mode that warms the pages and never the film

**For quiet evenings** (player › Settings › Audio, #369)
- Night mode, Clearer dialogue, and Night mode on its own from the time you choose

**Your library, your way**
- Up to four library pages of your own, by folder, tag or genre, in the top bar, on Home or both (#370)
- Surprise me, on every library page: say what you're in the mood for and it picks one (#371)
- Three new rows on Home: Something for Tonight, Under 90 Minutes, Hidden Gems (#371)

**In the player** (#371)
- Hold OK for "What did they say?": ten seconds back with subtitles on, until that moment
- Playing at its best? says what reaches your TV and amplifier, and mends a wrong frame rate there and then

**Fixed**
- Names: a year in square brackets, a title with a full stop, comma, dash or apostrophe, "01 - Name" in a season's folder,
  one-letter titles and titles in capitals (#372 to #376)
- One new video no longer waits for its details (#384)
- A film's codec is the one in the file, in Details and in the library list; an unmatched file over 2 GB shows its true
  size (#389)
- The screensaver and Android's search call the app by its own name (#377)
- Settings' descriptions can be read (#378); Search waits for more than "the" (#383)
- A hero without its picture shows the poster (#385)
- Rewind, fast forward and a place picked on your phone work in the player (#386)
- A copy that stops the moment it begins no longer takes the app with it (#390)
- A video filmed upright on a phone stands upright, and so do its preview pictures (#391)
- A connection whose password isn't kept says so and asks for it, instead of saying the folder can't be opened (#392)
- Saying No to Android's question about your videos no longer ends in a box with Exit in it; Files says what is missing and
  leads to where it is allowed, and films on a server play without it (#393)
- After a short outage a film over SMB carries on by itself, as one over SFTP does (#394)
- A film or show looked up while TMDB stumbles is asked about again later, not put down as not found (#395)
- Old Theora films (.ogv) play (#397)
- A damaged library is read again at once, and you are told (#398)
- Files, its Transfers and Settings › About come back where you left them, also when Android ended the app (#399)
- In the player, a second press of Right or Left goes on 10 seconds like the first, not a twentieth of the film (#400)
- The diagnostics report and the log no longer name a server that can't be found (#401)
- With Android's larger letters, panels and menus make room for them (#402)
- The player's clock reads over a bright picture too (#403)
- A line cut short in Customise Home, and blue words in the player (#387)
- A backup can be put back when a film is kept on the device itself (#405)
- Films that a newer Samba server adds or removes by itself are noticed at once (#406)
- A copy to a full television says it is full, not that the server can't be reached (#407)
- OK pressed twice quickly opens a title, or a panel, once (#408)
- A film or episode that a group leaves in the end credits counts as watched for everyone in the group (#409)
- The app no longer closes by itself when you go back to a Details page that has pictures of people (#410)
- Titles that start with an accented letter stand beside the plain one, É under E, and 2 comes before 10 (#411)
- An SFTP server that has been set up anew can be trusted again, from its folder in Files
- OK on a film without a match plays it, instead of opening Fix match
- DVD subtitles show in their own colours, and never black on a dark scene (#412)
- Leaving a film no longer holds the screen for a second (#413)
- Settings answers the remote sooner, also while titles are being looked up (#334)
- A server that is out of reach says so, instead of throwing you back to This Device (#415)
- A network film carries on after a jump even when its line stalls, at the place you jumped to (#416)
- A film opened right after another has ended starts by itself (#417)
- Trakt hears that you have watched a film to its end, later if there is no connection just then (#418)
- Back on your own page goes to the top bar first, as on Movies and TV Shows (#420)
- Settings › Subtitles: Left steps the text size, colour and the other style rows back, and no longer jumps to the tab (#419)
- Files › Connections › Test says when the login was refused; a wrong password on a Windows share read "Connected" (#424)
- A new install waits a day before its first automatic backup, so yours stays at the top of the list; Restart now goes
  once you have restarted (#425)
- Choosing another person while the library is being read no longer closes the app (#423)
- The diagnostics report has every film since the last report, also one played on the version before (#414)
- A long genre name on Search's cards gets smaller until it fits, instead of losing its end (#422)
- Search's genre cards are all one size (#404), and the tab row on Files and Settings stands where the rule says (#382)
- Interface language is gone: nearly everything was English whichever you picked (#396)
- Two security fixes in OpenSSL (#380), and leftovers nothing used (#379, #381)

**Not built**
- Crop black bars by itself, tune downloads for shows without one, and foreign-language parts drawn as pictures or kept
  inside an MP4
- As decided on 1 January: picture in picture, background themes, in-app updates, content warnings, Jellyfin and anime

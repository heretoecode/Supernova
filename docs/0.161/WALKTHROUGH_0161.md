# Walkthrough: 0.161, the first feature build

What only the Shield can show comes first; then the features page by page, in the app's order. Tick off as you go; a
photo and a word is enough for anything that looks wrong.

## Mind these: deleting (24 Dec)

**Delete all episode files** (hold OK on a show) also lists other titles' files when they share a folder with the show's
episodes, and ticks them: another show's episode reads only "S1 E1 · Episode 1", with "Not in library" beside it.
Pressing Delete would delete them too. A show with a folder of its own is safe. Until 0.161.1, untick everything marked
"Not in library", or delete such a show season by season (hold OK on a season's card on its Details page). (#223)

Deleting a video can also take other videos' **subtitle files** with it: every one in a shared `Subs` folder when the
deleted episode has none of its own there, and those of a title whose name begins the same way. On this device, drives and
Windows shares; the videos are safe. (#224)

**A video with `#`, `?` or `*` in its file name:** delete it outside Supernova until 0.161.1. Deleting "Who Sailed?.mkv"
can take a **folder** called "Who Sailed" beside it, with everything in it (this device, drives, WebDAV; #225), and over
SFTP by the older method it can take another video, "Who Sailed!.mkv" (#226). All other names are safe from both.

## Already found: no need to write these down

The deep audit began on this version's code while it was being tested. What it has found so far goes into **0.161.1**, which
follows; if you meet one of these on 0.161, it is known:

- **Pressing a film on the Shield's own home screen** (in the "Recently Added" row, for example) leads to NOVA's old
  details page and very probably closes Supernova. Seen in a test, not on a TV. Shows and "Continue Watching" are fine;
  until 0.161.1, open films from inside Supernova.
- The remote jumps to the top bar: in Files when a list's last title is done, in Search after OK on a genre, a person or
  a recent search, and on Details when a tab turns out to be empty or you come back from the player.
- A show's or season's page doesn't show what you have just watched until you open it again, and opens on Details instead
  of Episodes. Back from its episodes leaves the page instead of going to the tabs first.
- Remove from library: no Undo on Details; a film with two copies comes back; removing an episode from its card on Home
  hides the whole show until Supernova starts again.
- In Files, the remote goes to the first row when the page is drawn again.
- Home slowly uses more memory while it sits there, and each film leaves a little behind.
- Big folders and long Library Care lists are slow to open.
- A corrected match loses its users and tags.
- No loading ring in the player while a film waits for the network.
- Still watching? doesn't notice the remote.

## First: what the tests could not prove

1. **Copies while the TV is off.** Files › Connections › a big film › Copy to this device. Switch the TV off for an hour,
   then look at Files › Transfers. The report says how much came across in standby. (#106)
2. **Watching while something copies.** Start a big copy, then a 4K film: it should play as smoothly as ever. (#106)
3. **The screensaver.** Settings › System › Screensaver › Open Android settings, choose Supernova, leave the TV alone.
   Any key ends it. (#107)
4. **The Shield's home screen.** Settings › Library › Shield Home Screen: switch on a second row, answer Android's
   question, go to the home screen. Look at the pictures' words, Play Next, and how quickly OK opens a title. (#78)
5. **A real Trakt list.** Customise Home › Add a Trakt list. Are the titles really on your services, and does OK open the
   right app? (#104)
6. **Two users, two Trakt accounts.** Sign the second user in, watch something short as each, and check each account. (#105)
7. **Your connections' speeds.** After a few films, Files › Your Library › How Your Connections Did. (#121)
8. **Setting up, on a fresh install.** The welcome page, Android's own access page, and a real restore. Leave this for the
   day you do your fresh install. (#103)
9. **The diagnostics report.** Send one after a few days: every feature has its own part, and 0.160.6's top three open it.

## Then page by page

**Top bar**
- The user icon, left of Home: OK opens everyone, a tick on who's watching. Switch, and see Home change.
- As Guest: Files, Settings and the locked rows say why not.

**Home**
- Continue Watching belongs to whoever is watching. A tag's row, if you gave it one (Edit users and tags › the tag).
- A Trakt list's row: logos in the middle, only what you don't have.
- Hold OK on a card: Tags, with the tags it has.

**Movies, TV Shows and your own pages**
- "12 hidden by Me" at the right of the buttons when someone else's titles are kept off the page.
- Filters › Users and Tags: Off, Hide, Only.
- Hold OK › Select titles: tick a few, Tags, Suggested tags, Done.
- A page with nothing on it (a user with no TV shows, or everything hidden) says so in the middle, with its own icon.

**Details**
- Whose it is and its tags, under the facts. On a series, More › Bring new episodes to this device.
- A series: hold OK on a season's card, or More on the season's own page. Tags there are for the whole show.
- More Like This: hold OK on a title you have.

**Search**
- Finds everybody's titles and says whose they are.

**Files**
- Transfers: how copies run, where they go, boost, and anything that needs your OK.
- Library Care: Suggested tags, and new titles nobody has been given.
- Your Library: How Your Connections Did, and By Source with your own names.

**Settings**
- Library › Shield Home Screen; System › Screensaver.

**Player**
- "Watch without …?" when you start something a group is part-way through on your own.

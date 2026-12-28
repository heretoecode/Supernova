# Refinement walkthrough: the checklist (from 0.159.3 to 0.161.2)

The owner's page-by-page walkthrough on **0.161.2** (owner, 25 Dec 2026). For each page: first every element and
setting as it looks and works now (new findings go to issues and the next refinement build), then every change below
for that page, checked on the Shield. **Claude ticks each line as it is checked** (✓ works · ✗ not fixed, with its new
issue · – can't check here, with why); a page is finished only when every line on it has a mark.

Sources: release notes 0.159.4 to 0.161.2 and the walkthrough lists of 0.161, 0.161.1 and 0.161.2. Replaced items are
left out (e.g. 0.161's deleting warnings, mended in 0.161.1). Ticks from the owner's mini walkthrough of 25 Dec (on
0.161.1) are marked "25 Dec".

## Check later: Shield only, over an evening's viewing (the tests could not prove these)
- [ ] An evening of use (Home, titles, a film, Movies, Search): no freezes, no restart; then a diagnostics report (#284, #286)
- [ ] Switch user a few times; close the notice under Settings › Screensaver about no chooser: the app stays (#283)
- [x] ✓ Copies while the TV is off (#106): 13 episodes from SFTP, 8.2 GB, 4.4 GB of it in standby, all copied and checked by 02:54 (26 Dec); pauses and matches: #314
- [ ] Watching while something copies: a big copy, then a 4K film plays smoothly (#106)
- [ ] The screensaver: Settings › System › Screensaver › Open Android settings, choose Supernova; any key ends it (#107)
- [ ] The Shield's home screen: a second row, Play Next, words on the pictures; a film there opens its own page (#78, #211, R423)
- [ ] Two users, two Trakt accounts: each watches something short; check each account (#105)
- [ ] Trakt signed in: nothing sent until switched on; Send / Fetch everything say what they did; Mark as watched at once (R425–R427)
- [ ] A film over the network: server off for half a minute, the film goes on by itself (R421); the ring on a slow line (#185)
- [ ] A back-up and a restore, with a video nobody could match (R428, R432); an older backup restores
- [ ] Fix match with a letter wrong, or a TVDB number, against the real TMDB (#183)
- [ ] Open Files right after starting the Shield: no pause (#213)
- [ ] Picture and sound in step over a long film, after pausing and jumping (0.159.6 engine)
- [ ] Dolby Vision: a Blu-ray copy (profile 7) and a profile 5 file look right (0.159.6)
- [ ] Netflix: the title that went wrong; send a report, it shows the number (#275)
- [ ] Player, after a few episodes in a row: Still watching?, Stop playing at, Play mode, Remember for this show, Format
- [ ] Audio track: switch tracks on a film with two (a commentary or a second language)
- [x] ✓ Next diagnostics report: the TV switched to 23.976 Hz on 10 of 11 plays (report 23:53) · – SFTP start time: the report can't tell SFTP apart yet (#312)
- [ ] Setting up on a fresh install: leave for the day of the fresh install (#103)

## Do once
- [x] ✓ Settings › Playback › Picture › Match the video's frame rate: on; no old list (#287) — switched on; the screen blanks briefly, then plays (25 Dec); next report to confirm

## Top bar
- [ ] The user icon left of Home: OK opens everyone, a tick on who's watching; switching changes Home (#105)
- [ ] As Guest: Files, Settings and locked rows say why not (#105)

## Home
- [ ] Heroes the same as Details', down to the words; the facts line gives length, or seasons and episodes (0.159.4)
- [ ] A hero whose logo comes late shows the logo, never the name first (#277)
- [x] ✗ The next and previous heroes are ready before you move; posters never hold the screen up (0.159.5) — holding Right: blank cards, hero jumps (#299)
- [ ] Continue Watching belongs to whoever is watching; a tag's row if given one (#105)
- [x] Add a Trakt list works (25 Dec)
- [ ] Add a Trakt list: plain list icons, one tick on the right, "On your services" an ordinary row, "Choose a list first" (#274, #276)
- [ ] A Trakt list's row: logos centred, only what you don't have; OK opens the right app (#104)
- [ ] Customise Home and its lists clear of their button, open on top of one another, ‹ › on every stepped value (0.159.4)
- [ ] Trending on Trakt has its own icon; Remove from Continue Watching too (0.159.4)
- [ ] Remove an episode from its card: its show stays (0.161.1)
- [ ] Every Undo notice: remote on Understood, its line runs down (0.161.1)
- [ ] After more than half an hour away, Supernova starts on Home (0.161.1)
- [ ] "Next episode" skips to the next one you have when one is missing (0.160.1)

## Menus (hold OK on any title)
- [ ] Each heading sits by its own rows; Tags on one line (#278, #279)
- [ ] Tags shows the tags it has (#105)
- [ ] Reset watch status (replaces Mark as unwatched) also forgets where you stopped (0.159.4); on an episode it puts it up next (0.160.1)

## Movies, TV Shows and your own pages
- [ ] Studio / Network: each one's own logo, white, centred in equal boxes; no "about:blank" (0.160.2, #281, #282)
- [ ] A network shows the TV icon, a studio the building, where there is no logo (0.159.4)
- [ ] One Year list everywhere (Quick Choices, Your Own Range); no language says Unknown; genre counts agree with Search (0.159.4)
- [ ] What you have ticked comes first in a long list; several studios and networks can be chosen (0.159.4)
- [ ] Your own page's Customise panel under its button; Delete this page fits (0.159.4)
- [ ] Clear filters clears Watched and the year range too (R298)
- [ ] "12 hidden by Me" at the right of the buttons; Filters › Users and Tags: Off, Hide, Only (#105)
- [ ] Hold OK › Select titles: tick a few, Tags, Suggested tags, Done (#105)
- [ ] An empty page says so in the middle, with its own icon (#105)
- [ ] Films, then TV Shows, then back: no wait with the whole library (0.161.2)
- [ ] Hide spoilers on: unstarted episodes blurred, no description (0.160.2)

## Details
- [x] Reception the same size as Key and Technical information (25 Dec)
- [ ] Everything under the tabs lines up with the hero; cast names on two lines; rows stop with the last card whole; a focused picture never cut (0.159.4)
- [ ] Full description: easier lines (0.159.4)
- [ ] The tabs stay put while a title loads (R430)
- [ ] A show or season opens on Episodes and shows what you just watched; Back from a card goes to the tabs, then leaves (0.161.1)
- [ ] An episode's page lists its show; server off: episodes stay, "Source offline" (0.161.1)
- [ ] Hold OK on an episode: Mark earlier episodes as watched; Play says how much is left (0.161.1)
- [ ] Whose it is and its tags, under the facts; a series' More › Bring new episodes to this device (#105, #106)
- [ ] Hold OK on a season's card, or More on its page: tags for the whole show (#105)
- [ ] More Like This: hold OK on a title you have opens its menu (R299)
- [ ] Remove from library: closes the page, with Undo (R372)
- [ ] Find subtitles online opens the player's own list (0.159.4)
- [ ] The open tab's icon stays black on white while a panel is over the page (R281)
- [ ] One length everywhere, to the minute; two hours is "2 h" (R290)
- [ ] Deleting (on videos you can spare): only the show's own episodes listed; "Also delete" steps through earlier ones; a name with # ? * takes only itself; the last film's empty folder goes, never a library folder; your own poster.jpg stays after Fix match (0.161.1, #223–#232, #239)

**New on this page (27 Dec):** #317 Down nudges the Details tab up · #318 also spotted (approved) · #319 Episodes tab nudge · #320 gaps, cut rows, card captions (approved)

## Player
- [x] ✗ Subtitles: finding, language and results are one list just below its row (0.159.4) — one list, but wider than the panel and out to its left (#289)
- [x] – Picture subtitles (Blu-ray / DVD): Vertical position and Size in Subtitle Appearance; out of the controls' way (0.159.6) — no Blu-ray or DVD copies to test
- [x] ✗ The title block level with the clock; the logo there and on Preparing playback (0.159.4) — level and logo in the player ✓; Preparing playback showed text (#294)
- [x] ✓ A ring while the film waits (R352): seen in the centre while a film waited (25 Dec); Still watching? doesn't come while you use the remote (0.161.1)
- [x] ✓ "Watch without …?" when you start something a group is part-way through on your own (#105) — asks, with Wait · Watch now · We're both here (25 Dec)
- [x] ✓ Hard-of-hearing subtitles follow Prefer / Avoid / Either (0.160.2) — Prefer put the SDH result as Best match (25 Dec); choosing between built-in tracks not tried
- [x] ✓ Skipping set to Skip jumps past the intro by itself (25 Dec); Show button: #303
- [x] ✓ Audio tab: Audio delay, Audio boost and Night mode work; Speed works (25 Dec) — a crackle when boost changes (#306); Audio track can't be switched on a one-track film
- [x] → Still watching?, Stop playing at, Play mode, Remember for this show, Format: moved to Check later
- [x] – SFTP: play starts sooner (0.159.5) — the next diagnostics report shows Play to first picture for SFTP

**New on this page (25 Dec):** #289 Download subtitles too wide · #290 shadow heavy over video (decision) · #291 Audio
track list off-centre, title (decision) · #292 Chapters/Episodes tabs sometimes missing · #293 chapter cards without
pictures · #294 Preparing playback text not logo · #295 Episodes strip (no picture, mixed lines, cut card) · #296 hide
settings the device can't do (decision) · #297 panel over the clock and the cog · #298 panel see-through behind a list ·
#300 crash after a subtitle download · #301 Subtitles switch finds the best match · #302 downloaded subtitle's flag ·
#303 Skip button · #306 boost crackle · #307 Watch-without spacing. All approved (owner, 25 Dec).

## Search
- [x] ✓ Results come up at once (25 Dec; ranking 230 ms in the report)
- [x] ✓ Opening Search: people and genres already there, nothing pops in; every person in your library has a picture (25 Dec)
- [x] ✓ The microphone on every keyboard (0.159.4) — Search's works (spoke "Terminator", 25 Dec); the others are checked on their own pages (Files, Settings)
- [x] ✓ OK on a genre, person or recent search: remote on the results, and still there when services answer (#240, R406) (25 Dec)
- [x] ✓ Finds everybody's titles and says whose (#105) (25 Dec); the owner icon sits high (#308)

**New on this page (25 Dec):** #308 owner icon · #309 half-cut rows · #310 streaming list moves up when few library matches · #311 also spotted (approved)

## Files

New on this page (27 Dec): #322 storage bar vanishes on focus · #323 Include needs a second press · #324 "Stopped" while the scan icon turns · #326 Test says "0 videos" for videos in subfolders · #327 Transfers pill jumps on focus · #328 wrong-port message · #329 Copy to this device from posters and Details · #330 notices · #331 held-row menu, More button · #332 folder picker.
- [x] Leave on Transfers, press Home, come back: still on Transfers (0.161.1) ✓ (27 Dec)
- [x] A folder with hundreds of files opens quickly, the remote stays put (0.161.1) ✓ 541 videos, 367 GB: no lag (27 Dec)
- [x] A server that's off isn't called a wrong password; SFTP links followed (R393, R394) ✓ wrong port: no password blame, but the wording is off (#328) · – links: none known on the owner's server (27 Dec)
- [x] If a connection says "Needs a look" for no reason, Test once (#228) ✓ Test: "Connected, reachable" at once (27 Dec)
- [x] New connection: "Remember password" shown whole (R283) ✓ also Look for videos (27 Dec)
- [ ] Transfers: how copies run, where they go, boost, Needs your OK (#106)
- [x] Transfers: changing where copies go asks about copies in progress (#272) ✓ "Send the copy in progress to the new folder too?" (27 Dec)
- [ ] Transfers: switching on Remove the network copy asks about copies already done (try on something you can spare) (#273)
- [x] Transfers: OK on a finished copy › Remove from list, the file stays; Clear finished copies after, 7 days (#280) ✓ Remove from list: the file stays; set to 1 day by the owner, and the list cleared after a day (28 Dec)
- [ ] Library Care: Suggested tags, new titles nobody has been given (#105)
- [ ] Your Library: How Your Connections Did; By Source with your own names (#121, R300)

## Settings

New on this page (27 Dec): #322 second line and title not full ink on focus · #325 headings closer to their rows.
- [ ] Licences in full, one button each; "based on NOVA" up to date (0.159.4)
- [ ] Custom fonts folder chosen in Supernova's own picker (0.159.4)
- [ ] Clear viewing history, Clear diagnostics, Remove Supernova's data from Trakt: each asks once and says what goes (R284)
- [ ] Subtitles › Subtitles for the hard of hearing (0.160.2); Library › Hide spoilers (0.160.2)
- [ ] Library › Shield Home Screen; System › Screensaver (#78, #107)
- [ ] Sign out of OpenSubtitles and in again (R354)
- [x] Test streaming links: Prime opens the title (25 Dec)
- [ ] Test streaming links: only your services, with logos; Disney+ just opens, no error (#275)
- [ ] Diagnostics: a report saved by itself says after what, and when (#285); the report opens with its top three (0.160.6)

## Not built yet (nothing to check)
- The folders of a connection as rows of their own (#212) and the audit's loose ends: next refinement build
- Netflix's right title: needs another source for the numbers
- Audit check 4 (speed), after this walkthrough and the mock-up review; check 14 on hold

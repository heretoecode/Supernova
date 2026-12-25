# Polish after 0.160 (owner, 12 Dec 2026)

From 0.158.27 (the last refinement build; owner, 13 Dec) until 0.160 is done, the work is foundation (clean-out, engine, speed, bug hunt, spring clean). Tweaks
the owner or Claude notice in that time (looks, wording, small behaviour changes that aren't broken) are written here,
not built. Real bugs (something broken) still go first into the next build, as always.

After 0.160: one polish build works through this list (with mock-ups where needed, approved as usual), then
onboarding, then the owner's fresh install and restore test.

| Date | Page | Tweak | From |
| --- | --- | --- | --- |
| 22 Dec | Files › Connections › New connection | The Port row's value is cut: "443 · the usual port with encry…". Shorter words, e.g. "443 · usual with encryption" | Claude, the picture tests (0.160.5) |
| 22 Dec | Files › an empty folder | "No videos in this folder" sits tight against "Show all files": a little more room between them | Claude, the picture tests (0.160.5) |
| 22 Dec | Every panel row that is typed into (Row name, Page name, Name, New tag) | While you type, the panel dims behind the keyboard, and the row with your words dims with it. The drawing of New tag (`users-tags-v8/tv/07`) keeps the list bright and turns the row into a white-edged box; that could be the look for all of them | Claude, building users and tags (0.161) |
| 22 Dec | Menus | The drawings of users and tags have rows about 36 high with lighter words; the app's own panels are 41 with bolder ones. Built as the app is; one of the two could give way | Claude, building users and tags (0.161) |
| 23 Dec | Settings › System › Screensaver, and rows on the Shield's home screen | The approved drawings say "Films · TV shows · Both" and "Film"; RULES §6 says never "film" in labels ("Movie", "TV show"). Built as drawn; one word for both would be tidier | Claude, the deep audit (0.161) |
| 23 Dec | Details › Episodes | On a season's card the line is cut as soon as it is long: "3 episodes · not st…". Two lines, or "not started" on its own line, would fit | Claude, the deep audit (0.161) |
| 24 Dec | Details › a show's More › Mark as watched | It opens "Watched state" (Entire Series, then each season), an older panel in words the rest of the app no longer uses; the page sheet says marking happens at once. But it is the only way to mark one season. A tidier split: the show at once, and "Mark season as watched" on the season card's own menu | Claude, the deep audit (0.161.1) |
| 25 Dec | Files › Library Care | "Removing…" doesn't say that it is waiting for a scan to finish: "Removing… after the scan" | Claude, the deep audit (0.161.2) |
| 25 Dec | Movies, TV Shows | When the library can't be read as the app starts, the page says "No movies yet" beside the notice; the notice alone would do | Claude, the deep audit (0.161.2) |
| 25 Dec | Player | "Couldn't open this video" also shows for a film that had been playing for a while; "The film stopped" would be truer | Claude, the deep audit (0.161.2) |

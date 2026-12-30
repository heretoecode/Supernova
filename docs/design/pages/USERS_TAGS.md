# Page sheet: Users and tags

**Approved for building (owner, 22 Dec 2026)** ahead of the owner's look at the redrawn mock-ups; small
adjustments may follow and are made on `claude/features-0161`.

The one place to build users and tags from. Discussed 15–18 Nov (`docs/REVISIT_LATER.md` › Profiles, Tags and views,
rounds 1–8), settled 30 Nov; redrawn on today's rules 30 Nov – 2 Dec and **approved by the owner 2 Dec**: mock-ups
`users-tags-v7/tv/01`–`17` plus `16b`, `16c` (Drive "2026-11-30 Users and tags v7"; for 01, 04, 05, 06, 10, 12, 13 the "v2" files are the
latest). **Redrawn 21 Dec** on today's rules: `users-tags-v8/tv/01`–`22`, `03g`,
`16b`, `16c` (Drive "2026-12-21 Users and tags v8"), awaiting the owner's check; see the last section. This sheet wins over the diary notes. RULES §2 (top bar), §3 (focus), §7b (warnings and options), §8
(steppers), §10–11 (menus, panels), §14c–d (rows, cards), §15 (one keyboard), §18b (Trakt never tracks on sign-in).

## What it is
No profiles, one library. **Users** (Me, Alex, Together, Guest) decide whose progress, watchlist and Trakt are used
and which titles show. **Tags** are shared collections anyone makes (Christmas, Classics). A title can have several of
each. Nothing is ever locked away: Search always finds everything.

## How it behaves
- **Who sees what:** each user sees **their own titles plus untagged ones**. Together sees Together's titles plus
  untagged ones. Guest sees everything. A new title is everyone's until tagged; once tagged Alex it leaves Me's view.
- **Progress, watched state and watchlist are per user.** Any user can open any title; progress is kept for whoever
  is watching. Watched as **Together** counts for every person in Together.
- **Existing history** becomes the first user's (Me) when users arrive; others start fresh.
- **Who watched each play** is recorded from the start.
- **Default user per device** (Edit users and tags › This Device › Default user): Supernova always opens as it. No "Ask
  every time", no PINs.
- **Trakt is per user:** each user may connect their own Trakt account (scrobbling and sync for that user only, off
  until turned on, RULES §18b). Guest has none. This is not the Trakt Home row.
- **Guest:** watches anything; its own progress and list, kept between launches; can be a device's default user.
  Local only: no streaming buttons, "On Netflix" rows, streaming groups in Search or streaming-only Home cards (Trakt
  list rows hidden). Can't open Files or Settings, delete, remove from library, edit tags, fix matches or edit
  connections: those stay where they are and show the Guest notice (`13`). **Clear guest** wipes its progress and list
  without deleting the user.
- **"Watch without Alex?"** (`14`): opening a Together title alone, on an episode the other person hasn't seen.
- **Users and tags are part of Backup**; Restore brings them back. Supernova records who made each tag.
- **Onboarding** gains an optional, skippable "Who's watching?" step before Languages (built: `onboarding-18`, ONBOARDING.md).
- **Automatic tagging:** folder rules a user sets are applied silently; likely matches (a sequel of an Alex title,
  "christmas" in the keywords) are suggested in Library Care (`16`).

## Tag from anywhere (owner, 2 Dec)
Wherever a title's details can be seen, it can be tagged. Every place opens **the same Tags list** (`06`, New tag
`07`), stacked on the menu it came from; Back returns there. The row is **Tags**, in the menu's Library group, with
the title's current users and tags at its right on the same line ("Me, Classics"; "None yet" when untagged).
| Where | How |
| --- | --- |
| Home hero | More › This Title: Mark as watched · **Tags** · Exclude from hero |
| Home rows (every row, incl. Continue Watching, Recently Added, Watch Next, custom rows) | Long-press › Library › Tags |
| Library pages (Movies, TV Shows, own pages) | Long-press on a poster › Library › Tags; many at once: select mode (`11`) |
| Details (movie, show, season) | More › Library › Tags; shown on the hero (`08`) |
| Details › Seasons & Episodes | Long-press on an episode › Library › Tags, "For the whole show" at its right (tags belong to the show) |
| Details › More Like This, In Your Library | Long-press › Library › Tags |
| Search, library results | Long-press › Library › Tags |
| Files, a file matched to a title | Menu › Tags (the matched title's tags); not on unmatched files |
| Library Care | Tag them (`10`) and Suggested tags (`16`) |
Not in the player (playback is for watching; owner agreed 2 Dec). Not on streaming-only cards (no
library title to tag). For Guest the row is there and shows the Guest notice (`13`).

## Tag suggestions from TMDB and from your own use (owner, 2 Dec)
Every suggestion lands in **Library Care › Suggested tags** (`16`): one row per title, a reason line, **Add <tag> ·
Skip**, one press each. Nothing is tagged without a press, except the folder rules a user set. A skipped suggestion
never comes back for that title and tag. Suggestions refresh after each scan; Guest gets none.
- **What they draw on (TMDB):** keywords (christmas, halloween, time travel …), collections ("Same collection as 3
  you tagged"), studio or network (Studio Ghibli, BBC), director and lead cast ("4 Nolan films are tagged Classics"),
  age rating, year and score.
- **Learning from your tags:** what a tag's titles have in common (e.g. Classics: mostly older, highly rated films)
  is used to suggest look-alikes ("Looks like your Classics").
- **From who watches:** a title only one user has ever watched → "Only Alex watches this; tag it Alex?".
- **New tags:** when **5 or more** titles share a collection, studio, director or keyword and no tag covers them,
  Suggested tags offers a new one at the top: "9 Studio Ghibli films · Make a Ghibli tag?" (Make tag · Skip). Make tag
  creates it with a suggested icon from the picker and tags those titles at once (Undo notice). Frames `16b`, `16c`
  (approved by the owner 2 Dec).
- Reason lines are plain and short, one line each; the strongest reason shown when there are several.

## The one icon picker (`17`)
Opens under the row that opened it, the panel's width; that row stays fully visible (RULES §7). Three headed groups:
- **People:** Person, Two people, Guest, Child, Rocket, Flower, Star, Crown, Cat, Dog, Coffee, Gamepad, Football.
- **Occasions:** Christmas tree, Snowflake, Pumpkin, Sun, Moon, Popcorn, Film reel, Bookmark.
- **Genres:** the 19 genre icons, as today.
**Automatic** appears first only when the picker is opened from a Home row. The tick marks the current icon. The
same picker, with all icons, is used everywhere (Customise Home included). Default icons: a new user Person, Together
Two people, Guest Guest; a tag with no icon chosen shows a plain tag icon. The Icon row's value is the icon's picker name.

## Screens
| Frame | Screen | Actions |
| --- | --- | --- |
| `01` | **User switcher**: the one icon in the words-only top bar, far left, fixed size, showing the current user's icon. OK opens its menu: Me ("Default user on this device") · Alex · Together ("Alex and Me") · Guest ("Watches anything; changes nothing"), tick on the current one; a line; Edit users and tags. Reachable from every page except playback | A user → switches at once, menu closes, the page reloads for that user · Edit users and tags → `02` · Back closes |
| `02` | **Edit users and tags** (side panel, page dimmed): Users (each with a second line: default / title count / "Clear guest when they leave"), Add a user; Tags (count, "on Home in season"), New tag; This Device › Default user | A user → `03` · Add a user → `03` empty, Name's keyboard open · a tag → `15` · New tag → `15` empty, Name's keyboard open · Default user → the users list under its row (no heading), tick on the current · Back → `01` closed |
| `03` | **Edit a user**: icon and name, "14 titles · in Together with Me"; Name · Icon · Trakt ("Not connected"); a line; Delete Alex | Name → the one keyboard under the row · Icon → `17` · Trakt → that user's Trakt sign-in (tracking off until turned on) · Delete → `04` · Back → `02` |
| `03` (Guest) | As `03` with Name · Icon · **Clear guest** ("Progress and watchlist reset"); no Trakt, no Delete | Clear guest → done at once with the Undo notice |
| `04` | **Delete a user**: "Delete Alex?", "Alex's progress and watchlist go; no videos are deleted." on one line; Alex's titles: Where they go (stepper: Move to Together · Move to Me · Leave untagged, default Move to Together); Tags Alex made, each with its count (OK switches Keep / Delete); on a device where Alex was the default, a New default user row; Keep Alex · Delete Alex, "This can't be undone." | Keep (focused first) → `03` · Delete → `02` without Alex. The last user and Guest can't be deleted |
| `05` | **Long-press** on any title (library pages, Home rows incl. Recently Added, Search results): the grouped library menu: Playback (Resume, Play from the start) · Library (Mark as watched, **Tags** with the title's tags at its right on the same line (#278, 25 Dec), Fix match, Remove from library) · Files & Media (Delete file). Details › More has the same Tags row | Tags → `06` |
| `06` | **Tags list** (stacked on the menu, which dims): **Suggested** first (owner, 26 Dec; built in 0.162.1: up to three for this title, each with its reason; a new tag reads "New: Ghibli · 9 Studio Ghibli films"; not repeated under Tags; no section when there are none; mock-up `suggested-tags-list/01`–`02`), then Users (Me, Alex, Together; no "New user") and Tags (each tag, New tag); **as many as you like can be ticked, in any section: the list stays open until Back** (owner, 26 Dec); fade band and arrow when it scrolls | OK ticks / unticks at once (no Save); a ticked suggestion moves into Tags and focus stays in the same place, on the next row; OK on a new-tag suggestion makes the tag and ticks it (Undo notice; the other matching titles stay in Library Care › Suggested tags) · New tag → `07` · Back → `05` |
| `07` | **New tag**: the row turns into the text box, the one keyboard under it **inside the list** | Done → the tag is made and ticked, the list stays · Cancel → the New tag row again |
| `08` | **Details hero**: the title's users and tags on one line under the facts, each with its icon; information only | Changed from More › Tags (`06`) |
| `09` | **Library Filters**: "OK changes Off › Hide › Only."; Users and Tags groups, each cycling Off · Hide · Only; a line; the current view as information ("Me's view: Alex and Together hidden"). The page's facts line says "214 titles · 12 hidden by Me" | OK cycles the row · Back closes, the page filtered |
| `10` | **Files › Library Care** (whole page): a **Tags** section after Kept by you: New titles without a user (count pill, Tag them) · Suggested tags (count pill) | Tag them → `11` with those titles ticked · New titles row → its list · Suggested tags → `16` |
| `11` | **Select mode** (from the long-press menu or list view): OK ticks titles; the bar: Tag N titles · Select all · Done; "Select mode · 3 of 8 ticked" | Tag N titles → `06` for all of them · Select all ticks every title shown (then untick exceptions) · Done / Back leaves select mode |
| `12` | **Search** (its own layout: keyboard left, results right) finds every title; a title hidden from the current view says whose it is in its second line, with that user's icon ("Alex's, hidden from Me's view") | OK opens Details as usual |
| `13` | **Guest notice**: Guest presses Files, Settings, or a locked menu row → the timed notice at the foot (lock icon, "You're watching as Guest", "Files and Settings aren't available to Guest.", running bar). **Information only: no buttons, not selectable, times out**; focus stays where it was | Nothing; it fades |
| `14` | **Watch without Alex?** (centred, page dimmed): "Alex hasn't seen S2 E4 of Northern Lights yet. You're watching Together's show as Me." Wait for Alex (focused) · Watch now · We're both here | Wait → back where you were · Watch now → plays as Me · We're both here → switches to Together and plays |
| `15` | **Edit a tag**: icon and name, "24 titles · made by Me"; Name · Icon; On Home: Show as a row (stepper Off · Always · In season), From and Until (only for In season); a line; Delete Christmas ("Comes off 24 titles; no videos are deleted") | Name → keyboard under the row · Icon → `17` · From / Until → date picker under the row · Delete → the warning, then `02` · Back → `02` |
| `16` | **Suggested tags** (Library Care sub-page): each title, why it's suggested, Add <tag> · Skip; a note that folder rules apply on their own | Add / Skip → done at once, the next row takes focus · Back → `10` |
| `16b` | **Suggested tags with a new tag**: "1 new tag · 6 titles"; a **New tags** section first ("Ghibli · 9 Studio Ghibli films, none tagged yet · icon: Cat", Make tag · Skip), then **Titles**, each with its reason; buttons only on the focused row; the note "Nothing is tagged until you press …" | Make tag → `16c` · Skip → gone, focus to the next row · Back → `10` |
| `16c` | **New tag made**: the New tags section gone, focus on the first title; Undo notice "Ghibli made · 9 films tagged; rename or change its icon in Edit users and tags." | Undo → the tag and its tagging undone, the suggestion back · otherwise it times out |
| `17` | **Icon picker** (from `03` or `15`): see above | OK chooses, the picker closes, focus back on Icon · Back closes unchanged |

## Decided over the drawings (owner, 2 Dec)
- `04`: **Keep Alex is focused first** (RULES §7b), although the drawing focuses Delete.
- `15`: the Icon value reads **"Christmas tree"**, the picker's name, not "Tree".

## Folder rules (drawn 21 Dec, owner approved the proposal; awaiting the owner's check)
Mock-ups `users-tags-v8/tv/19`–`22` (Drive "2026-12-21 Users and tags v8 – folder rules").

| Frame | Screen | Actions |
| --- | --- | --- |
| `19` | **Edit a user** gains an **Automatic Tagging** group: one row, **Folders** ("New videos in these folders become Alex's"), value None or "n folders". Edit a tag gets the same group ("… get the Christmas tag") | OK → `20` |
| `20` | **Alex's folders**, a list on top of the panel over the Folders row (R257): a one-line explanation, the folders (none yet), Add a folder | Add a folder → `21` · Back → `19` |
| `21` | The **one folder picker** (RULES §7b), heading "Choose a folder for Alex", breadcrumb, Use this folder · Open on the focused folder, New folder at the foot | Use this folder → `22` · Open → into the folder · Back → `20` |
| `22` | Back on the list: the folder added (its place and video count); the focused folder offers **Remove**. Titles **already** in the folder become Alex's at once, with the Undo notice "Garden Wars added · 18 videos now Alex's" | Understood · Undo (puts the titles back as they were and removes the folder) · Remove → folder off the list; titles keep their user or tag |

- A rule applies to the folder and everything under it, on every scan, silently (no suggestion, no press).
- A title in two ruled folders gets both; a user rule and a tag rule can both apply.
- Removing a rule never untags anything: it only stops new videos being tagged.

## Never
Profiles, sign-ins or PINs; a title locked away from anyone; a "New user" anywhere but Edit users and tags; a Switch
user button on the Guest notice; stacked keyboards or Android's keyboard; Trakt tracking turned on by connecting.

## Redrawn 21 Dec 2026 on today's rules (awaiting the owner's check)
Redrawn by the discussion session on RULES.md as of 21 Dec (pure black speckle, 66 px boxes, plain buttons at rest, panels and lists over the same spot, the one keyboard without Done or Cancel, the new two-ring mark). Nothing in the behaviour below changed. **Once the owner has checked them, these frames replace the earlier ones** and the frame names in this sheet point at them. Judgement calls are listed per sheet below.
- **What changed:** the user icon at the far left of the top bar on every frame; side panels and menus in today's
  style; the Tags list opens **on top of** the long-press menu over the same spot, the menu behind dimmed and
  shrunk (R257); the long-press menu reads Mark as watched · Reset watch status (R245); New tag uses the one keyboard
  without Done; the Details hero on today's geometry (age badge first, no dot after it) with the users and tags as
  pills under the facts; Filters with three-way steppers for users and tags; Library Care with the current tab row,
  lifted-pen line, pills in a fixed column and the inline button on the focused row; select-mode posters with their
  caption boxes; Search with the one keyboard; the Undo notice as Understood · Undo with a running line; the icon
  picker opens under the Icon row at the panel's width, the Icon row staying in view.
- **New frames:** `03g` Edit Guest (in the sheet, never drawn: Clear guest acts at once with the Undo notice) and `18`
  the onboarding "Who's watching?" step (Me · Add a person · a Guest switch; Continue · Skip this step).
- **Judgement calls:** New tag has no Done key: Back closes the keyboard, keeps the text and makes the tag (empty =
  nothing made); the Tags list keeps its Users and Tags groups; Delete a user opens with **Keep Alex** focused (the
  safe choice); Edit a tag's dates are From · Until rows with chevrons; the Guest notice times out with focus staying
  where it was.
- **Folder rules** drawn as `19`–`22` (section above), on the owner's go-ahead.

## Groups and bulk auto-tagging (owner asked and approved with Claude's recommendations, 22 Dec 2026)
Frames `users-tags-v8/tv/23`–`27` (Drive "2026-12-22 Users and tags v8 – groups and bulk auto-tagging").

**Groups.** A user is either a **person** or a **group** of two or more people (Together is a group of Alex and Me).
| Frame | Screen | Actions |
| --- | --- | --- |
| `23` | **Edit users and tags**: Users (people) with Add a user; **Groups** with **Add a group** ("Two or more people who watch together"); Tags; This Device | Add a group → Edit a group, empty, Name's keyboard open, then Members · a group → `24` |
| `24` | **Edit a group**: head "Group · 62 titles · watched here counts for each member"; Name · Icon · **Members** (› "Alex and Me") · Delete <group> ("Its titles go back to their members"). Members opens the people list over the same spot (RULES §11): ticks, "A group needs at least two people."; Guest greyed ("Can't be in a group") | OK ticks / unticks at once; unticking below two is refused with the note shaking once |
| `25` | **Add a user** gains **Also in** ("Groups <name> watches with", › None): the groups list over the same spot, several can be ticked, and **New group with <name>** (opens Edit a group with them ticked) | OK ticks at once · Back returns |
- A person can be in several groups. A group's view is its own titles plus untagged ones (as Together today); watched
  as a group counts for every member; "Watch without Alex?" (`14`) asks about any member who hasn't seen it.
- The user switcher lists people, then groups (each with its members as the second line).
- Deleting a group: its titles go back to all its members (each member gets them); nobody is deleted.
- Deleting a person who is in a group of two: the group goes too, its titles move as `04` says.

**Bulk auto-tagging.**
| Frame | Screen | Actions |
| --- | --- | --- |
| `26` | **Select mode** gains **Add suggested tags** beside Tag N titles: a pop-up over the page: **Top tags per title** ‹1–5, default 2›; the plain preview "Adds 19 tags across 12 titles · 2 new tags: Ghibli, Time travel" with the first titles and their tags ("(new)" marked), "and 9 more · nothing changes until Apply" | Apply → done, Undo notice ("19 tags added to 12 titles") · Cancel → back to select mode |
| `27` | **Library Care › Suggested tags** gains an **Every Title** section first: **Add top suggestions for every title**, stepper ‹Top 1–5›; OK shows the same preview as `26` for every title with suggestions | Apply / Cancel as `26` |
- Sources as the suggestions above (TMDB keywords, collections, studio or network, director and cast, look-alikes of
  your tags). Trakt keeps no tags of its own, so it isn't a source.
- **Keeps the tag list short:** only tags that already exist, plus new tags shared by 5 or more of the titles (the
  same rule as `16b`); new tags get a suggested icon. Users (people and groups) are never added by auto-tagging.
- Skipped suggestions stay skipped; a title already carrying a suggested tag isn't counted.

## Built 22 Dec 2026 on `claude/features-0161` (0.161)
Item by item, with the test and picture that prove each: `docs/0.161/DONE_CHECKLIST.md`. Choices made while building:
`docs/0.161/JUDGEMENT_CALLS_0161.md`.

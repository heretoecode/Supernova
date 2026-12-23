# Page sheet: Onboarding

**Approved for building (owner, 22 Dec 2026)** ahead of the owner's look at the redrawn mock-ups; small
adjustments may follow and are made on `claude/features-0161`.

The one place to build onboarding from (CLAUDE.md "Definition of done"). Approved 14 Nov (`onboarding/03` v3);
redrawn on today's rules 30 Nov (`onboarding-v4/tv/01`–`10`, Drive "2026-11-30 Onboarding v4"; `01` and `05` v2).
**Redrawn 21 Dec** on today's rules: `onboarding-v5/tv/01`–`10`, `06b` (Drive "2026-12-21 Onboarding v5"),
awaiting the owner's check; see the last section.
RULES §23 (never blocks the app, smart steps, "Step n of 3" in words), §22 ("this device"), §7b (folder picker).

## Whole flow
- Lives on **Home**, under the normal top bar, in place of the hero and rows; every page stays reachable by Up.
- **First launch focus:** Start fresh (RULES §2 exception); otherwise Home in the top bar as usual.
- Smart steps: anything already done elsewhere shows where ("Set in Settings", "Added in Files") with a tick; a step
  with nothing left to do is skipped. The welcome stays until videos are added or a backup is restored.

| Frame | Screen | Actions |
| --- | --- | --- |
| `01` v2 | **Welcome to Supernova** (official mark), "Your films and TV shows from anywhere, in one place." | Start fresh → `02` (or `03` if access is already allowed) · Restore from a backup → `02` (or `06`) · "Or look around first: every page is up in the top bar." |
| `02` | **Access to your files** (Step 1 of 3), with three numbered lines (owner, 22 Dec): 1 Press **Allow access**: Android opens its own page for Supernova · 2 Turn on its one switch, **Allow access to manage all files** · 3 Press **Back**: you come straight back here for step 2; under the buttons "Not now is fine: a folder on this device will ask again when you open it." | Allow access → Android's "All files access" page for Supernova (`ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION`; if a device lacks it, the app's own Android info page), Back returns → next step, also when Home was closed meanwhile · Not now → next step (`10` on Start fresh) |
| `03` | **Add your videos** (Step 2 of 3): Folders on this device (folder picker) · each USB drive · servers added in Files (ticked) · Add a server (Files' connection form; Back returns here) | Continue → `04` |
| `04` | **Languages** (Step 3 of 3): Audio language · Subtitles (on, in this language) · Where to watch; each opens the shared choice list (flags); set elsewhere = tick and "Set in Settings" | Finish and start scanning → `05` |
| `05` v2 | **Finding your videos** (loading ring): "They'll appear here as they're ready. Feel free to look around." | Titles appear whole when ready (P40); the welcome goes when the first is in |
| `06` | **Choose a backup** (Step 2 of 3): every backup in **Download › Supernova › Backups**, newest first; the note "Backup from another device? Copy its file into Download › Supernova › Backups … and it appears here." | A backup → `07` · Use another folder (folder picker) · Look on a USB drive |
| `06b` | **No backups found yet**: where to put one; it appears by itself (the folder is watched, no restart) | Look again · Use another folder · Look on a USB drive · Back to Welcome |
| `07` | **In this backup**: date, size, version; what it holds; no warning on a fresh install | Restore this backup → `08` · Choose another → `06` |
| `08` | **Restoring** (Step 3 of 3): words and a bar | → `09`; Back does nothing until it is done. Cut short (Home closed, a power cut) → `06`, which says "The restore was cut short. Choose the backup again." |
| `09` | **Restored**: each connection needs its sign-in (backups keep no usernames or passwords) | A connection → its sign-in (the one keyboard) · Restart now · Sign in later, in Files |
| `10` | Add your videos after "Not now": local rows say "Needs access to your files first" | OK on one asks for access again |

## Add your videos: what each row does (owner asked, 22 Dec 2026)
- **Folders on this device:** opens the one folder picker (RULES §7b) on this device; tick folders, Add; back here
  with the row reading "2 folders" and a tick. OK again reopens the picker with those ticked.
- **A USB drive** (e.g. Media Drive): opens the same picker at the drive's top with **Use the whole drive** as its
  first, focused row; either way back here ticked ("Whole drive" or "3 folders").
- **A server already added in Files** (e.g. Seedbox): already ticked; OK opens its top folders in the picker to change
  which are used. Removing a server stays in Files.
- **Add a server:** Files' connection form (the one keyboard); Save brings you back here with the new server ticked;
  Back without saving returns here unchanged.
- Nothing is scanned until **Finish and start scanning** on the Languages step.

## Never opens from onboarding
Android's file picker or keyboard, NOVA's old welcome pop-up, "Choose Your Media Folders", `PermissionChecker`'s
screens (beyond Android's one access screen).

## Redrawn 21 Dec 2026 on today's rules (awaiting the owner's check)
Redrawn by the discussion session on RULES.md as of 21 Dec (pure black speckle, 66 px boxes, plain buttons at rest, panels and lists over the same spot, the one keyboard without Done or Cancel, the new two-ring mark). Nothing in the behaviour below changed. **Once the owner has checked them, these frames replace the earlier ones** and the frame names in this sheet point at them. Judgement calls are listed per sheet below.
- **What changed:** the two-ring Supernova mark on Welcome and Finding your videos (was the old pinwheel and ring);
  buttons plain at rest, white box only on focus; rows at the flat-page size (128 px, names 36 px); flags on the
  language rows; backup dates as "Today · 21:10"; version numbers brought up to date.
- **Judgement calls:** the column stays centred (860–1460 px wide content at x 460); `06b` drops its "Back to Welcome"
  button for a soft line "Or press Back to start fresh." (Back already does it; one fewer button); `05` and `08` keep
  focus in the top bar on Home, as nothing on the page can take it.
- With users and tags built, Start fresh gains the optional "Who's watching?" step (`users-tags-v8/tv/18`), and the
  step labels read "Step n of 4". Built 22 Dec 2026 on `claude/features-0161` (0.161), as is the rest of this sheet;
  choices made while building in `docs/0.161/JUDGEMENT_CALLS_0161.md`.

# Page sheet: Onboarding

The one place to build onboarding from (CLAUDE.md "Definition of done"). Approved 14 Nov (`onboarding/03` v3);
redrawn on today's rules 30 Nov (`onboarding-v4/tv/01`–`10`, Drive "2026-11-30 Onboarding v4"; `01` and `05` v2).
RULES §23 (never blocks the app, smart steps, "Step n of 3" in words), §22 ("this device"), §7b (folder picker).

## Whole flow
- Lives on **Home**, under the normal top bar, in place of the hero and rows; every page stays reachable by Up.
- **First launch focus:** Start fresh (RULES §2 exception); otherwise Home in the top bar as usual.
- Smart steps: anything already done elsewhere shows where ("Set in Settings", "Added in Files") with a tick; a step
  with nothing left to do is skipped. The welcome stays until videos are added or a backup is restored.

| Frame | Screen | Actions |
| --- | --- | --- |
| `01` v2 | **Welcome to Supernova** (official mark), "Your films and TV shows from anywhere, in one place." | Start fresh → `02` (or `03` if access is already allowed) · Restore from a backup → `02` (or `06`) · "Or look around first: every page is up in the top bar." |
| `02` | **Access to your files** (Step 1 of 3) | Allow access → Android's one screen, Back returns → next step · Not now → next step (`10` on Start fresh) |
| `03` | **Add your videos** (Step 2 of 3): Folders on this device (folder picker) · each USB drive · servers added in Files (ticked) · Add a server (Files' connection form; Back returns here) | Continue → `04` |
| `04` | **Languages** (Step 3 of 3): Audio language · Subtitles (on, in this language) · Where to watch; each opens the shared choice list (flags); set elsewhere = tick and "Set in Settings" | Finish and start scanning → `05` |
| `05` v2 | **Finding your videos** (loading ring): "They'll appear here as they're ready. Feel free to look around." | Titles appear whole when ready (P40); the welcome goes when the first is in |
| `06` | **Choose a backup** (Step 2 of 3): every backup in **Download › Supernova › Backups**, newest first; the note "Backup from another device? Copy its file into Download › Supernova › Backups … and it appears here." | A backup → `07` · Use another folder (folder picker) · Look on a USB drive |
| `06b` | **No backups found yet**: where to put one; it appears by itself (the folder is watched, no restart) | Look again · Use another folder · Look on a USB drive · Back to Welcome |
| `07` | **In this backup**: date, size, version; what it holds; no warning on a fresh install | Restore this backup → `08` · Choose another → `06` |
| `08` | **Restoring** (Step 3 of 3): words and a bar | → `09` |
| `09` | **Restored**: each connection needs its sign-in (backups keep no usernames or passwords) | A connection → its sign-in (the one keyboard) · Restart now · Sign in later, in Files |
| `10` | Add your videos after "Not now": local rows say "Needs access to your files first" | OK on one asks for access again |

## Never opens from onboarding
Android's file picker or keyboard, NOVA's old welcome pop-up, "Choose Your Media Folders", `PermissionChecker`'s
screens (beyond Android's one access screen).

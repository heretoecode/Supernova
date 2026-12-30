# Page sheet: Media Transfers (Files › Transfers)

**Approved for building (owner, 22 Dec 2026)** ahead of the owner's look at the redrawn mock-ups; small
adjustments may follow and are made on `claude/features-0161`.

The one place to build Media Transfers from. Designed and approved 16 Nov 2026 (`docs/0.158/MEDIA_TRANSFERS.md`,
mock-ups `transfers-settings/` v2–v5). **Redrawn on today's rules 22 Dec 2026:** `transfers-v6/tv/01`–`07` (Drive
"2026-12-22 Media Transfers v6"), **awaiting the owner's check**; once checked, this sheet moves to ROADMAP › Ready.
`MEDIA_TRANSFERS.md` holds the reasoning; this sheet wins where they differ. RULES §1 (page), §4 (tab row), §7b
(folder picker, Undo notice), §8 (steppers, switches), §14 (rows, pills, inline buttons), §21 (known progress = bar).

## Whole flow
| Frame | Screen | Actions |
| --- | --- | --- |
| `01` | A file on a connection, **Menu**: Play · Details · Mark as watched · **Copy to this device** ("To This device › TV Shows · 2.1 GB") · Exclude · Fix match. Only on network files; also on a folder's menu (copies what's inside) | Copy → `02` |
| `02` | Queued at once: the row's pill reads "Copying · 3%"; Undo notice "Copying <title> to this device" / "Follow it in Files › Transfers" | Understood · Undo (cancels the copy) |
| `03` | **Files › Transfers** (fifth tab, between Library Care and Your Library; count badge while something needs your OK). Sections: Needs your OK · Copying now (bar; "1.4 of 2.1 GB · 67%" in the second line) · Waiting · Bringing new episodes · Finished ("Copied and checked") · How copies run (Keep free ‹10% · 100 GB›, While you watch ‹Slow down›, Full speed hours ‹02:00–07:00›, Copies at once ‹1›) · Where copies go (Movies, TV Shows › folder picker; Remove the network copy, switch, off) | Copying row focused: **Boost this · Boost all · Pause · Cancel** inline |
| `04` | Needs your OK row focused: **Copy anyway · Another folder · Cancel**; the second line reads "Paused: would leave 31 GB, under your 10%" (0.162.1: it was cut short at rest) and, while focused, shortens to "Paused: would leave 31 GB free" so the buttons fit (owner, 22 Dec) | Copy anyway → copying · Another folder → the one folder picker (RULES §7b, as built in 0.162.1: OK opens a folder at once) · Cancel → gone, Undo notice |
| `05` | Boosted: "… · boosted until done"; **Stop boost · Pause · Cancel** | Stop boost → back to `03`'s row |
| `06` | Play pressed during a boost: "Boost is on" / "Copies are running at full speed, so playback may stutter." / "Boost picks up again when you stop watching." | **Slow copies while I watch** (focused) · Keep boost |
| `07` | Details › More on a series, Files & Media: **Bring new episodes to this device** ("Each new episode is copied and checked"); flips to "Stop bringing new episodes" | Adds the series to Bringing new episodes on `03`; its focused row offers Stop bringing new episodes |
| — (#329, 28 Dec, built in 0.162.1) | A held poster's menu (library pages, Home rows, Search, More Like This) and Details › More, Files & Media, first: **Copy to this device** ("To Movies · 14 GB"), only for a title on a connection with no copy on this device and none on its way. A show: held, all of it; Details › More has **Copy this season** ("To TV Shows · Season 2 · 21 GB", the season Play plays from) and **Copy the whole show** | As on `01`: queued, the notice with Undo. Episodes that are here already are left out |

## Behaviour (unchanged from 16 Nov)
Free-space check before a copy; every copy checked; the copy is the same title (history, progress, matches carry over);
copies give way to playback per While you watch; scans always first; resumes after a restart, power cut or dropped
connection; overruns up to 2% of the amount kept free go ahead, bigger ones pause into Needs your OK (never a pop-up);
a full disk stops with an error; watched copies are never cleaned up; Remove the network copy only after a checked,
matched copy; the Files dot (top bar) while something needs your OK; no Android notifications.
**Since the audit (23 Dec 2026):** the network copy goes only while it is still the very file that was copied (size and
date) and every subtitle beside it is here too; any doubt keeps it. A copy that fills the drive gives half a gigabyte
back and goes on from there once there is room. A file still being written on its server is left until it stays as it
is ("still being written, tries again by itself"). No copy waits longer than ten minutes for its next try. A long list
shows its first 40 rows, then "and 262 more, as these are done". Unfinished copies nothing knows of any more are
cleared away once, when the list of copies had to start afresh.
**0.161.1 (R351):** Another folder stops the copy where it is, then goes on in the new folder; the list of its
checked pieces stays with it. A copy that is all here already and only being put in its place stays there. An unfinished
copy on a drive that isn't there now is cleared away once the drive is back.
**Technical check before building:** copies while the Shield is in standby (may need a keep-awake while copying).
**Checked 22 Dec 2026:** a foreground job and a wake lock while copies run; findings in `docs/0.161/DONE_CHECKLIST.md`.

## Built 22 Dec 2026 on `claude/features-0161` (0.161)
- `transfers/` holds the queue, the rules, the copying and checking; `leanback/files/TransfersTab` the page;
  `CopyMenu` the menu item and the pills in Files; `BoostQuestion` frame `06`; `SeriesCopies` frame `07`.
- Said where the frames are silent: "Nothing is being copied" with how to start, before the first copy; a copy waiting
  for its next try offers **Try now**; a stopped one says why in its second line, with Try again; a paused one stays
  under Copying now with Resume.
- Choices made while building: `docs/0.161/JUDGEMENT_CALLS_0161.md`.

## Judgement calls (22 Dec redraw)
- Transfers is the fifth tab; the old facts at the tab row's right ("1 copying · 1 waiting · 412 GB free") are dropped
  so five tabs and Scan library fit; the same facts live in the rows.
- Keep free, While you watch and Copies at once are steppers (RULES §8: three or more choices), no longer chips.
- The copying row's source is shortened to its name ("Put.io · …") so the inline buttons fit.
- Starting a copy gives the Undo notice (Undo = cancel), like every other instant action.
- `01` and `02` drawn on an episode; a folder's menu gets the same item.

## Added in 0.161.2 (owner, 25 Dec 2026; approved without mock-ups)

- **Changing where copies go, mid-copy (#272):** changing a folder under Where copies go while copies are waiting,
  copying or paused asks once: "Send the n copies in progress to the new folder too?" **Yes** (focused) **· No, just new
  copies**; Back is No. Yes: unfinished copies finish in the new folder (on the same drive with what is there of them,
  on another from the start; a paused one stays paused); one of them that has its name by then is renamed there (same
  drive) or copied, checked and only then removed (another drive), with its subtitles, and keeps its match and its
  place. If the new drive has no room or refuses, it stays where it was, whole. Copies that were finished before the
  question stay where they are. The server's files are never touched.
- **Remove the network copy, switched on with copies already done (#273):** asks once "Also remove the network copies of
  the n videos already copied and checked?", with how many from which connection. **Yes · No, just new copies**
  (focused). Counted: the finished copies on the list that are whole and the same title in the library as their network
  file. Each is looked at once more before its network file goes; anything watched there since comes along first.
- **Finished copies (#280):** a finished row's buttons are **Play · Details · Remove from list** (Undo notice; the file
  stays). Under How copies run, **Clear finished copies after** ‹ 1 day · 7 days · 30 days · Never › (7 days), second
  line "The copied files stay". The list never holds more than 200 finished copies.

## Changed in 0.162.1 (#314)

- **A scan slows a copy that is under way** (a quarter of the time, 2 MB/s at most; "slowed for the scan") and never
  stops it. A copy that hasn't begun waits until the scan is done ("after the scan"), as before.
- **A finished copy is listed by itself, at once, also with the TV in standby:** only its own folder is read, not the
  whole library, and it takes its match and its place from the network file.
- **Kept on the network because the library hadn't the copy yet:** the finished row says "network copy kept, not in your
  library yet". Once a scan has listed and matched it, and "Remove the network copy" is on, the network copy goes by
  itself, looked at once more first.
- **Older finished copies whose network copy is still there** (switch on): one row at the top of Finished, "13 network
  copies are still there · 13 from SFTP 1", with **Remove them · Keep them**. Keep is remembered: never asked again.

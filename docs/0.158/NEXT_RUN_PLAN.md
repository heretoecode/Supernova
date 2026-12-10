# Next run: four steps, one APK each (planned 6 Dec, to start after the owner's weekly usage resets)

Each step ends signed, then stops for the owner's "continue" or "stop" (CLAUDE.md "Steps, one APK each"). The brief
is written from this plan, `REVIEW_0158_20.md` and `NOVA_SINCE_669.md` when the owner is ready.

## Step 1 → 0.158.21: the two crashes, then Settings (owner, 6 Dec: Settings earlier)
R17 Search crash · R19 Delete all episode files crash · R20 the freeze after a local scan (1.2 GB held) with R21 and R22 · R26 Home hero: Left / Right on More drops focus into the top bar (crash fixes stay first: the walkthrough-bugs-first rule) ·
then Settings to `settings-v3/01`–`19`, every tab side by side with its mock-up (P79–P82) · Scanning rules (Finding
Videos, Skip folders named, Look for videos per connection; approved 4 Dec).

## Step 2 → 0.158.22: speed and the rest of the 0.158.20 bugs
R11 search index · R18 one library copy in memory · R24 posters ready before they scroll in (card-sized copies, load ahead, bigger cache) · P113 dim behind the top bar on Android 11 · P97 hero pill fill · P105 seek box picture · P106 age badge on
one line · P110 Preparing playback title block (approved 6 Dec) · P99 Playback Settings rows · P100/P104 Download subtitles · P101
focused menu text · P102 Details picture at once · P103 one age rating · P107 Search column level · P108 Videos only
/ All files button · P109 headings back in view · Details' top bar marks where you came from (RULES §2, 6 Dec) · P98 Restore icon and padding · P114 network device names (`network-names/01`, approved 7 Dec) · R25 Undo notice second button cut off · R14 empty folder record ·
self-repair never holds up Files · backup written once · Connections focus slips.

## Step 3 → 0.158.23: connections and NOVA
NOVA's five (keep titles when a source doesn't answer, jsch 2.28.9, TMDB rescrape reliability, same-title episodes,
watched at the credits) · P54c SFTP opens · J2 Play which copy and P94 Top Folders (approved 6 Dec, `versions-and-folders/tv/01`–`06`) · N3 USB after
wake · Stream buffer stepper · **connection scans only read changed folders** (owner, 6 Dec): list each folder's
subfolders with their dates and read the files only in folders changed since the last scan (a folder's date moves
only for changes directly inside it, so every folder is still listed, but unchanged ones aren't read); test: a second
scan of an unchanged 2,000-title connection reads no files and takes a fraction of the first.

## Step 4 → 0.158.24: diagnostics that find the faults
The nine report improvements (this report's window, crashes first with the last ten actions, readable traces, step
timings, overlaps, less noise, hero line, spot-checks, keep the whole week or two) · frustration signals · measured
looks with screen outlines · playback quality · Mark this moment · Claude's reading scripts in `tools/diagnostics/`.

## Waiting on the owner before the brief
Nothing blocking: the heading rule approved 7 Dec (RULES §16). P112 mock-up only if wanted. (P85 confirmed fixed, 7 Dec.)

## After step 4 (owner, 9 Dec)
Coding stops for the week once 0.158.24 is signed (final report, not-built list). The owner then does a thorough
walkthrough, refinement and bug finding on the Shield; those findings come before 0.159.

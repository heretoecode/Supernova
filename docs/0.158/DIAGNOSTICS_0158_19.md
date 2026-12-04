# 0.158.19: diagnostics report and backup (saved 10:36 local time, 4 Dec 2026)

The owner installed 0.158.19 and confirmed: J8/J9 work, Only Fools and Horses fixed, old seedbox titles play, Back up
now and the diagnostics report both work. They still see lag on the Files page. This reads the 10:36 report and the
10:36 backup.

## The new lines work
- **G1 Last run ended:** "Ended by Android while in the background, holding 223 MB", plain words, top of the summary.
- **G6 Files tab timing:** recorded with the background state. Connections 64 ms, Your Library 281 ms, **This Device
  10,927 ms, Library Care 4,107 ms** (twice, about 4.1 s each time).
- **G2 first half:** `metadata_requests_summary` is written per minute. The per-stage package lines
  (`metadata_package_stage`, 353 in the last hour) are still written one by one; fold them into the summary too.
- **G4 open steps:** both seedbox opens reached "first bytes" through the folder record that holds the titles.
- No uncaught exceptions on 4 Dec (the six NullPointerExceptions in the summary are from 3 Dec, 0.158.18).

## R13 Files lag: found (P58)
Not the streaming check this time. Every slow tab switch is the main thread frozen for 3.8–4.7 s inside
`FilesPage.notMatched → looksMismatched → MatchSanity.looksWrong → MatchSanity.words`, compiling a regular expression
for each word of each title (trace ends in `PatternNative.compileImpl`). It runs over the whole library (2,059 items)
**on the main thread, every time the page updates**, because the Library Care badge (`publishBadge`) and the Library
Care list both ask for it. The 10.5 s Home → Files switch is the same work plus the library load (5.6–9.7 s) landing
together. This is J15's "words alike" check from 0.158.19 (and the earlier mismatch check), not the network.
- **Fix:** work out "looks mismatched" once per title, off the main thread, when a match is saved or the scan ends;
  store the answer with the title; the badge and the list read the stored answer. Compile the word pattern once.
  Test: 2,000 titles, a Files tab switch under 400 ms; a strict-mode test fails if `MatchSanity` runs on the main
  thread.
- **G6 label:** the background shown as "SupernovaDiagnostics" is the diagnostics thread itself, not work; leave it
  out, and name main-thread work when the main thread was the hold-up ("main thread: match check").

## R14 Self-repair: ran, but found nothing and tidied nothing
`library_self_repair`: found again 0, **missing 182**, tidied 0, folders 2 (10:32). The seedbox titles play, so the
relink seems to have happened another way (the open goes through the right folder record). But:
- **The empty second folder record is still there** (`8b672853…`, also in the backup's Sources). J4 tidies only a
  folder that answers "empty"; it evidently did not. Check why, and tidy it when it holds no titles and the other
  folder of the same connection holds them.
- **182 "missing"** needs a look: if Library Care › Missing files now lists 182 titles that play, the count is wrong.
  The owner to check the number shown there on the next walkthrough. The repair should count a title as missing
  only after looking in every folder of its connection.

## R15 Backup ran three times
Back up now at 10:36:02, 10:36:13, 10:36:13, each complete, same size (126,815 bytes). Either three presses or the
retry repeating after success. A completed backup must not retry.

## Still over
Memory on Files (network) peak 700 MB, average 577 MB (R8 territory); 76 focus slips; slow frames on the own
library page 4.5 %; NOVA pieces still run (VideoDetailsActivity, TvshowActivity, VideoSettingsActivity: R10 and the
Settings rebuild).

## The backup (10:36) checked
Format 2.0, made by 0.158.19. **In:** every settings group (Appearance, Audio, Playback, Subtitles, Video, Network,
Integrations, Diagnostics, Library, Streaming preferences), Home rows, custom pages, hidden titles (114), matches
(2,173), preferred versions, the review list, continue choices, positions (50), per-title playback choices (44),
history (52), sources and exclusions, and file locations. **Out, as intended:** passwords and tokens (none found),
media, artwork, the streaming-availability cache and diagnostics recordings. Restore notes say the same. It is a
correct backup; the only oddity is the stale empty folder record carried in Sources (R14).

## Owner idea: choose a version at Play (4 Dec) — with J2
When a title has more than one copy, Play/Resume on Details asks which to play, as for deliberate multiple versions.
Proposal (to approve), joining it to the J2 rule:
- **One copy reachable:** play it, no question (the relink keeps history). A copy that has gone shows nowhere.
- **Two or more reachable:** Play/Resume opens a small chooser, one row per copy, using the agreed technical facts line
  (RULES "Technical facts line": Edition · Resolution · HDR, size and where it lives), the last played copy first and
  marked, plus "Always play this one" (sets the preferred version, as the Preferred list already does).
- **The old copy missing, another found:** no chooser; play the found one and say once, in a notice: "Playing the copy
  on Seedbox · the copy on This device wasn't found" with a "Show" button leading to Library Care › Missing files.
- Approved? Then it goes in the next build's brief, with its mock-up (one chooser screen).

## Fourth report (saved 16:08 local time)
A short session: one episode played about 7 minutes (13:00–13:07), back out at 13:13, then Settings at 16:07.
- **R16 Settings written every second while playing.** In those 7 minutes the "viewed ranges" for the episode were
  written to settings 472 times (about once a second), plus the last-played time and Home's journey every 10 s.
  It is the same pattern that broke the backup (R3/R4) and a steady drip of disk writes. **Fix:** keep viewed ranges
  in memory and the database, write them on pause, stop, every 30 s and when leaving; nothing per second in settings.
  Test: 5 minutes of playback make at most 12 settings writes.
- **Exits:** the helper process (`next_listing`) ended three times while the app was in front (13:00, 13:13): no harm
  seen, but the summary should say which process ended. The app itself was ended by Android in the background at
  13:48 holding 346 MB.
- Self-repair ran again at 13:00: found again 0, missing 182, tidied 0 (R14 unchanged).
- Nothing new on the Files tabs (not visited); the NullPointerExceptions are still the 3 Dec ones.

# NOVA checks (one entry per check; the festive run adds one at the start of every step)

Earlier checks: `docs/0.158/NOVA_SINCE_669.md` (full check up to 6.6.15, 16–17 Dec).

## 19 Dec 2026 (owner asked, during the 0.159.2 walkthrough): NOVA 6.6.16

Reached: aos-Video `adbadf2` (v6.6), aos-MediaLib `a97ec07`, aos-avos `1d30a44`, aos-FileCoreLibrary `2825569`
(all 18 Dec). New since the 17 Dec check: release **6.6.16** (18 Dec) and these commits.

| NOVA change | What it fixes | Recommendation |
| --- | --- | --- |
| aos-Video `5057d146` "Defer player release when surface loss races source setup" (Player.java, +test) | A crash or hang when the screen's surface goes away while a video is still being opened (e.g. Back or Home pressed during Preparing playback) | **Take, step 1** (small, app side, with its test) |
| aos-FileCoreLibrary `37ba078` "Fix crash resolving content URIs from non-exported providers" (+test) | The app is killed when a video is opened from another app (a file manager) whose files Supernova may not look up | **Take, step 1** (small; also guards opening from other apps) |
| aos-FileCoreLibrary `2825569` "Keep content URI paths out of resolution warnings" | Logs no longer carry the full file path when that lookup fails | **Take, step 1** (one line; fits "no personal details in logs") |
| aos-MediaLib `a97ec07` + aos-avos `1d30a44` "Pass integer file descriptors to AVOS" (a pair) | A native crash (ART abort) when the engine opens a file handed over by Android | **Take, step 2** (needs the engine rebuilt; goes with the other engine fixes) |
| aos-Video `d6819f84` / `adbadf2f` (6.6.16, translations) | Version bump and Crowdin translations | Leave (Supernova is English only) |
| Dependabot (Sentry 8.68, Gradle wrapper 9.9.4) | Library bumps | Leave (Sentry removed in 0.159.1; Gradle follows our own pins) |

## 20 Dec 2026 (festive run, step 1, 0.159.4)

Reached: aos-Video `6db5e58` (20 Dec), aos-MediaLib `a97ec07`, aos-avos `1d30a44`, aos-FileCoreLibrary `2825569`,
aos-AVP `2ddd650` (20 Dec). New since 19 Dec: two commits, neither taken.

| NOVA change | What it is | Recommendation |
| --- | --- | --- |
| aos-Video `6db5e58` "release notes" | NOVA's own Play Store release-notes text for 6.6.16 | Leave (NOVA's store text) |
| aos-AVP `2ddd650` "core.mk: add googleRelease and amazonRelease bundle targets" | NOVA's build targets for its store bundles | Leave (Supernova builds on GitHub Actions; aos-AVP is not used) |

Step 1 takes the three app-side changes recommended on 19 Dec (`5057d146`, `37ba078`, `2825569`); the file-descriptor
pair waits for step 2.

## 21 Dec 2026, evening (discussion, owner asked)

Branch heads on v6.6 unchanged since the 20 Dec check: aos-Video `6db5e58`, aos-MediaLib `a97ec07`, aos-avos
`1d30a44`, aos-FileCoreLibrary `2825569`; no new tag. Nothing new to take.

## 22 Dec 2026 (festive run, before 0.159.5)

Branch heads on v6.6 unchanged: aos-Video `6db5e58`, aos-MediaLib `a97ec07`, aos-avos `1d30a44`, aos-FileCoreLibrary
`2825569`. Nothing new to take.

## 22 Dec 2026, later (festive run, before 0.159.6)

Branch heads on v6.6 unchanged: aos-Video `6db5e58`, aos-MediaLib `a97ec07`, aos-avos `1d30a44`, aos-FileCoreLibrary
`2825569`. Nothing new to take; the engine was built from these.

## 22 Dec 2026, morning (discussion, owner asked)

Branch heads on v6.6 unchanged: aos-Video `6db5e58`, aos-MediaLib `a97ec07`, aos-avos `1d30a44`, aos-FileCoreLibrary
`2825569`, aos-AVP `2ddd650`. No new tags. Nothing new to take.

## 22 Dec 2026, mid-morning (festive run, before 0.160.1)

Branch heads on v6.6 unchanged: aos-Video `6db5e58`, aos-MediaLib `a97ec07`, aos-avos `1d30a44`, aos-FileCoreLibrary
`2825569`; newest tag still 6.6.16. Nothing new to take.

## 22 Dec 2026, later in the morning (festive run, before 0.160.2)

Branch heads on v6.6 unchanged: aos-Video `6db5e58`, aos-MediaLib `a97ec07`, aos-avos `1d30a44`, aos-FileCoreLibrary
`2825569`; newest tag still 6.6.16. Nothing new to take.

## 22 Dec 2026, midday (festive run, before 0.160.3)

Branch heads on v6.6 unchanged: aos-Video `6db5e58`, aos-MediaLib `a97ec07`, aos-avos `1d30a44`, aos-FileCoreLibrary
`2825569`; newest tag still 6.6.16. Nothing new to take.

## 22 Dec 2026, early afternoon (festive run, before 0.160.4)

Branch heads on v6.6 unchanged: aos-Video `6db5e58`, aos-MediaLib `a97ec07`, aos-avos `1d30a44`, aos-FileCoreLibrary
`2825569`; newest tag still 6.6.16. Nothing new to take.

## 22 Dec 2026, afternoon (festive run, before 0.160.5)

Branch heads on v6.6 unchanged: aos-Video `6db5e58`, aos-MediaLib `a97ec07`, aos-avos `1d30a44`, aos-FileCoreLibrary
`2825569`; newest tag still 6.6.16. Nothing new to take.

## 22 Dec 2026, late evening (festive run, before 0.160.6)

Branch heads on v6.6 unchanged: aos-Video `6db5e58`, aos-MediaLib `a97ec07`, aos-avos `1d30a44`, aos-FileCoreLibrary
`2825569`, aos-AVP `2ddd650`; newest tag still 6.6.16. Nothing new to take.

## 30 Dec 2026 (the 0.162.1 run): 40-odd changes on the way to NOVA 6.6.17 (not released yet)

Reached: aos-Video `48b25ec`, aos-MediaLib `8112944`, aos-avos `2796986`, aos-FileCoreLibrary `ce15b92` (all v6.6, up to
30 Dec), aos-AVP `2ddd650` (unchanged). New since 22 Dec: the code's
version number went up to **6.6.17** on 28 Dec, with work every day since. **Corrected 31 Dec (the owner spotted it):**
6.6.17 is not a release; the newest release tag is still 6.6.16. **Nothing
taken into 0.162.1:** its engine and libraries were built already, and the owner picks what comes over (11 Dec).

| NOVA change | What it fixes | Recommendation |
| --- | --- | --- |
| aos-MediaLib `b0c2b1f` "Preserve network library entries and TV episode identity during rescans" | A scan of a network folder could lose or re-match episodes already in the library | **Take first** (large: compare with Supernova's own scan fixes) |
| aos-avos `48565c8` "Keep other episodes out of external subtitle discovery" | "Film 1" also picked up "Film 10.srt" | **Take** (small; engine) |
| aos-avos `01fb2f9` "Preserve file order for simultaneous external SRT cues" | Two lines shown at the same moment came out upside down | **Take** (small; engine) |
| aos-Video `f1e6c32` "Load libavos at normal priority to reduce cold-start stalls" | The engine loads too slowly at a cold start | **Take** (a few lines; measure the start before and after) |
| aos-Video `3efbe72` "bound display mode verification" | A film could wait for ever if the TV goes away while its refresh rate changes | **Take** (compare with our own refresh-rate switch) |
| aos-FileCoreLibrary `ce15b92` jcifs-ng nova16 | Playing from old SMB1 shares | Take (one line; only matters with an SMB1 share) |
| aos-avos `9070a33`, `4a98f55` | Hebrew, Arabic, Chinese, Japanese and Korean subtitles in the right letters and direction | Take if those languages matter |
| aos-MediaLib `78912ff`, `0694ceb`, `daf72b2`; aos-Video `480bc33`, `6641499` | Scans pause while a film plays | Compare: Supernova pauses its scans already |
| aos-MediaLib `fd140ce`, `6d2a24d`, `1eaeed1` | Files on the device missed when Android's own list isn't ready | Compare with Supernova's own import first |
| aos-Video `09d3213`, aos-FileCoreLibrary `6808009` | A network subtitle that arrives after the film has begun | Compare with "Have subtitles ready" first |
| aos-avos `457341d`, `f8acd7b`, `5e136bf`, `895e0a4` | Some AV1 files never start | Later (the Shield has no AV1 decoder of its own) |
| aos-MediaLib `dbab6cc`, `8112944`; aos-Video `48b25ec`, `9e2a89b` | NOVA's Trakt lists sync | Leave (Supernova has its own Trakt lists) |
| Language codes (`2f45927`, `ec5f071`, `8542260`) | Hebrew, Indonesian and Yiddish under their old codes | Leave unless needed |
| TCL, macOS, ChromeOS, R8 keeps, Croatian, translations | Other devices and NOVA's own build | Leave |

### 31 Dec 2026: the unreleased changes read against Supernova's own code (owner asked)

The list above was made from the changes' descriptions. Read side by side with today's code (NOVA's up to aos-Video
`526fa44`, aos-MediaLib `8060738`, both 30 Dec; none of it released):

| NOVA change | In Supernova 0.162.1 | Recommendation now |
| --- | --- | --- |
| `b0c2b1f` rescans | The two main faults are fixed already: a refresh uses the show's own number, and the list of known files is always read whole. Not covered: a file listed twice in the database can leave an old copy showing | No longer "take first": the duplicate part only |
| `48565c8` "Film 1" and "Film 10.srt" | Fixed already, in our own engine | Nothing to take |
| `3efbe72` display mode | **Same fault:** when the TV's display is gone while the rate changes, `Player.checkRefreshRate` returns and never tries again | **Take first** (small) |
| `f1e6c32` engine at normal priority | Still loaded at the lowest priority | Take (small), start measured before and after |
| `01fb2f9` two lines at one moment | Same code as NOVA had | Take with the next engine build |
| `526fa44`, `8060738` subtitles offered by UPnP servers | Not compared | Only matters with a UPnP server |

**Decision (owner, 31 Dec 2026):** wait for NOVA to release 6.6.17 before taking any of these; then take the display mode
fix (`3efbe72`) first, with the engine-priority, two-lines and duplicate-rescan parts, in a later build. If 6.6.17 is slow
to come, the display mode fix may be taken on its own.

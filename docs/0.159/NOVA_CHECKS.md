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

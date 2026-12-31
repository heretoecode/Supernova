# Start prompt: the test expansion

Paste this into a new coding session (thinking: high).

---

Supernova test expansion. Read `CLAUDE.md`, then `docs/testing/TEST_EXPANSION_BRIEF.md`, and first run today's checks on the signed 0.162.2, then
build all 80 checks in its order (tier 1 first), each run as soon as it is built. Reports only: fix nothing in the app; every fault becomes an issue labelled `health-run`. Work
only in the files the brief allows, on `claude/supernova-github-access-yfhe89`, with `git pull` before every push,
because another session may be coding at the same time. Target the signed 0.162.2. Keep
`docs/testing/TEST_EXPANSION_CHECKLIST.md` current and push after each check. Don't stop for questions: use best
judgement and list the judgement calls at the end. While GitHub runs, carry on with the next check and use a background
watcher to wake when a run ends. If the usage limit stops the run, book a wake-up just after the reset and resume from
the first unfinished check. Finish with the short report the brief describes.

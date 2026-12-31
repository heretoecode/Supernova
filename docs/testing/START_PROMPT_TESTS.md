# Start prompt: the test expansion

Paste this into a new coding session once 0.162.2 is signed (thinking: high).

---

Supernova test expansion. Read `CLAUDE.md`, then `docs/testing/TEST_EXPANSION_BRIEF.md`, and do what it says:

1. First, run the health checks that already exist on the signed 0.162.2 (walk, cuts, offline, poor, upgrade, big,
   startup and a four-hour soak) and open an issue for each real fault in their report.
2. Then build all 80 checks in the brief's order (tier 1 first). Start each one's GitHub run on 0.162.2 as soon as it
   is built, and write the next while it runs. Use a background watcher to wake when a run ends.
3. Reports only: fix nothing in the app. Every real fault becomes an issue labelled `health-run`, with the steps, the
   seed to replay it, and the evidence. Say when a finding is the emulator's own doing rather than the app's.
4. Work only in the files the brief allows, on `claude/supernova-github-access-yfhe89`, with `git pull` before every
   push: another session may be coding at the same time.
5. Keep `docs/testing/TEST_EXPANSION_CHECKLIST.md` current and push after each check. Progress in plain numbers.
6. Don't stop for questions: use best judgement and list the judgement calls at the end. Tell me sooner only for
   something serious.
7. If the usage limit stops you, book a wake-up just after the reset and carry on from the first unfinished check.
8. Finish when all 80 are built and have run (or are marked not possible, with the reason), the full set runs after
   every signing, and you have sent one summary: what ran, what it found by area with issue numbers, what isn't
   possible, and the time per run on GitHub.

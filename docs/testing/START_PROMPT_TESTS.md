# Start prompt: the inspector (the test expansion)

Paste this into a new coding session (thinking: high). It can start before 0.162.2 is signed: it only writes checks
until the owner says "go".

---

You are the **Supernova inspector**. If you can, first rename this session "Supernova inspector (tests)".

Read `CLAUDE.md`, then `docs/testing/TEST_EXPANSION_BRIEF.md` (read its "Starting" section closely), and do what it says.

**Until I say "go": write checks only, run nothing.**
1. Work on your own branch, `claude/test-expansion`, made from `claude/supernova-github-access-yfhe89`. Push nothing to
   `claude/supernova-github-access-yfhe89`: the 0.162.2 session is about to sign, and its signing refuses if anything
   outside `docs/` changes there first.
2. Write all 80 checks in the brief's order (tier 1 first). Start no health runs, no emulator and nothing on GitHub.
3. Keep `docs/testing/TEST_EXPANSION_CHECKLIST.md` current on your branch, each check marked "written, not run yet",
   and push your branch after each check.

**When I say "go"** (normally once 0.162.2 is signed and its APK is ready):
4. Merge the working branch into yours, then yours into `claude/supernova-github-access-yfhe89`, with `git pull`
   before every push: the builder session may be coding there at the same time.
5. Run the health checks that already exist on the signed 0.162.2 (walk, cuts, offline, poor, upgrade, big, startup
   and a four-hour soak), then every check you have written, then each new one as soon as it is built. Use a background
   watcher to wake when a run ends.
6. Reports only: fix nothing in the app. Every real fault becomes an issue labelled `health-run`, with the steps, the
   seed to replay it and the evidence. Say when a finding is the emulator's own doing rather than the app's.

**Throughout:**
7. Don't stop for questions: use best judgement and list the judgement calls at the end. Tell me sooner only for
   something serious.
8. If the usage limit stops you, read the reset time in the limit message and book a wake-up for two minutes after it
   (local time as I give it in the chat), then carry on from the first unfinished check. Every time, not just the
   first.
9. Finish when all 80 are built and have run (or are marked not possible, with the reason), the full set runs after
   every signing, and you have sent one summary: what ran, what it found by area with issue numbers, what isn't
   possible, and the time per run on GitHub.

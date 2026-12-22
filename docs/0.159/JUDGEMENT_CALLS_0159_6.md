# 0.159.6 (engine): judgement calls

Made while the owner was away; each can be changed later.

1. **Library branches:** `library/medialib` in the aos-MediaLib fork; `library/avos` and `library/filecore` in this
   repository, since there are no forks of those two. The last two start from a copy of NOVA's files, not its whole
   history. Every old patch file is one commit. The app pins exact commits in `.github/build/libraries.json` and
   `engine-supernova159.lock.json`.
2. **Old builders removed with the patches they read:** the 0.146 and 0.152 to 0.156 workflows and their scripts. They
   are in the history; nothing builds or signs with them.
3. **One engine recipe** (`engine_supernova159.py`), arm64 only (the Shield), in place of three.
4. **Certificates stay checked** in FFmpeg. NOVA's builder switches that off by default; Supernova never has.
5. **Picture subtitles' rows:** steps of 5% from Original; Size 50% to 300%. While they are open the real subtitles stay
   on screen, as a sample line would show nothing useful.
6. **Dolby Vision's notice** in our words: "This Dolby Vision video's colours may look wrong on this TV."
7. **Projector mode** reports the picture at the top to the engine, as the picture itself has always been drawn.
8. **50 Hz film mode** came with NOVA's engine but stays switched off (parked).
9. **The first conformance run was red with every test passed** (run 50991526754, 22 Dec): one test process ended while a
   start-up thread was still loading the test database engine, whose temporary folder was being deleted, and crashed.
   A fault of the test bench, not of the app. Mended rather than simply run again: the deleting now waits for the
   loading (`PatientNativeRuntimeLoader`, with a test that provokes it). The tests also run three at a time, not two.

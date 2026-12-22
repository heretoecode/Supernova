# 0.160.3: judgement calls

Made without stopping for questions. Each can be changed.

1. **The emulator's app is a build of its own** with an Intel engine and a small probe for the walk. It is never
   released or signed for the Shield; the Shield's app holds neither.
2. **The emulator's library is made up:** short test clips and invented titles, so nothing personal is in the runs.
3. **Home keeps five heroes in memory, not three:** each hero shows the edges of its neighbours, so three would make
   the edges flicker as you move along.
4. **Heroes further along are downloaded, not decoded.** They appear at once from the disk; only the picture in memory
   is saved.
5. **Library database: three new indexes and one duplicate removed** (version 66). The library is upgraded by itself
   the first time this version opens; nothing is scanned again.
6. **Jetty stays at our mended 9.4.58:** the makers' own mended version is not published where the build can fetch it.
7. **No other library was updated,** as none has a known fault. The 80 newer versions wait for small helpings.
8. **The scanners' remaining findings are not silenced:** they stay in the count, so a new one shows.
9. **522 methods nothing calls stay for now:** small pieces in many files, better removed as each file is worked on.
10. **The engine is not rebuilt.** Until now a test asked for the engine and the app to be built from the very same
    commit of NOVA's file library. Only that library's C code (`jni`) is in the engine, and it hasn't changed, so the
    build now checks exactly that and stops if it ever differs. The engine you play films with stays the one from
    0.159.6, and your playback check of it holds for this build too.
11. **Adding a local folder or pressing Scan library now reads every local folder in full,** once Android has looked
    through them. It is the same read as at every start, so nothing new happens to your files; it takes a little longer
    than waiting for Android to report a change, but it can't miss a folder.
12. **What Home remembers about a file's subtitles no longer uses the file's date,** as asking for it woke the drive.
    The badges of files on this device are found out again the first time each is shown.
13. **The now-playing card shows its words first and its picture a moment later,** as the picture is read on a worker.
14. **One freeze is still open:** Home, once in 6,000 random presses on the emulator. It is played again with more
    written down, rather than holding this build up for it.

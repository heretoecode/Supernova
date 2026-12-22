# 0.160.1 (bug hunt and spring clean): judgement calls

Made without stopping for questions. Each can be changed.

1. **A network source that comes back completely empty keeps its titles, marked missing** (audit A9). If you really
   empty a source, its titles stay as missing until you remove them in Files › Library Care › Missing files or remove the source.
2. **Continue Watching still drops a show when the half-watched episode's file is deleted.** Offering the next episode
   instead would be a new rule, so it is not built.
3. **Subtitles beside a film on a web address:** the player gives that server 3 seconds. A slower server's subtitles
   are not found beside the film; Find subtitles online still works.
4. **Removed as dead:** NOVA's hidden "email the database" action (five presses on a row; it would have sent the
   library to NOVA's developers), its old copy service, the zip browser (nothing led to it), the colour themes and the
   old look switch, unused screens' layouts and texts.
5. **Old build and signing scripts removed** (0.135 to 0.151 and the first native engine), with the tests that only
   tested them. The tooling check before signing now asks for every one of the tests that remain; it asked for 156 of
   210 before.
6. **Kept although old:** the player's TV menu cards and the old preference list. The new panels read their values
   from them, so they go only with a rewrite.
7. **The unused zip and delete code in NOVA's file library is out on its branch (`library/filecore` d8c0a65) but not
   in this build.** The engine and the app must use one and the same version of that library, so it comes with the next
   engine build. The app leaves unused code out anyway, so nothing is missing or larger.

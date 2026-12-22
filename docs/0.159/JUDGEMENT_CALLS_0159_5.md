# 0.159.5 (speed): judgement calls

Made while the owner was away; each can be changed later.

1. **Artwork (R270):** the card asks the picture loader for "the card-sized copy, else the original", and the loader's
   own threads look for the file. The page's look is unchanged: a picture that takes longer than 0.1 s still fades in.
2. **Cards on screen first:** the picture loader's queue now takes a card you can see before one loaded ahead. Still two
   threads.
3. **Title information in memory:** up to 2 MB of TMDB files, chosen small so memory on Home and Details stays put.
4. **Age rating on Details:** when it isn't in memory yet it appears a moment after the page, and no other (stored)
   rating is shown meanwhile, so it can't change in front of you.
5. **Connection opened on Details (P48):** SFTP only. Its sign-in takes several exchanges; WebDAV and SMB already reuse
   their connections. The first seconds of the file are **not** fetched ahead: the reports show the file itself opening
   in 0.14 s, so the sign-in was the wait worth removing.
6. **Shared connections (P49):** SFTP already used one connection per server for scanning, artwork and playback, so no
   new pool was built. Added what was missing: an idle one closes after five minutes, a silent server is noticed (two
   unanswered checks 15 s apart), and connecting gives up after 15 s; before, there was no limit.
7. **Diagnostics (P50):** every event is still recorded. What changed is what the screen pays for it.
8. **Start-up profile (P42):** written by hand by package, not recorded on a device (there is none here).
9. **Scans (NOVA 4c516d6):** only the parts Supernova lacked; paging by file was already ours.
10. **Start-up freeze (added 22 Dec):** the first conformance run of 0.159.4 hung for half an hour: two threads each
    started one of BouncyCastle's random generators and waited on each other. The same could freeze the app at launch,
    though no report has ever shown it. 0.159.4 is signed without the fix (not something it brought in); it is in here.

## Candidates looked at and not built (no measurement shows a need)

| Candidate | What the reports say | Stays |
| --- | --- | --- |
| Another copy when a source doesn't answer | the last failures to open (0.158.12–0.158.18) were stale addresses, since fixed; none in the 19 Dec report | REVISIT_LATER |
| Read-ahead for network playback | no stall or re-buffering reported during a film | REVISIT_LATER |
| Connection check with a speed test | nothing measured points at a slow link | REVISIT_LATER |
| One-press diagnostics delivery | convenience, not speed; needs a sign-in the owner would have to set up | REVISIT_LATER |

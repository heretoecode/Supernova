# Judgement calls: BRIEF_0158_G (0.158.25)

Decisions made without the owner during the run (CLAUDE.md "Don't stop for questions"), each with its reason, so any
can be changed later.

## Bugs
1. **R42: Documentaries keeps its page.** The brief names Movies and TV Shows; Documentaries is also built-in, but the
   owner's report only mentioned the two, so it was left as it was. One line to change if it should match.
2. **R41 and R45 are proven by pure tests, not renders.** Pace and timing can't be seen in a still picture; both are
   marked "not proven" and are first on the walkthrough.
3. **R50: three sign-in failures in a row pause a source.** Fewer would pause a server that hiccups once; more lets
   the 11 Dec report's flood (hundreds of refusals) run for minutes. Test on Connections clears it at once.

## Diagnostics
4. **R49: the Settings list is not built off the main thread.** Discovery (the main freeze) and the folder patterns
   are fixed; the Settings list's 400 ms is a layout cost, not work that can move off the thread, and needs a design
   look (fewer rows drawn at once). Listed as not built.
5. **R53: subtitle timings are only noted, not changed.** The report now tells found / not found / not looked for
   apart; the next report shows whether looking costs enough to change.

## Approved changes
6. **R40: the hero keeps changing while focus sits on its button.** The rule is "one interval after the last key
   press"; resting on the button is not a press. Say if it should hold still while focused.
7. **P118: the notice's buttons read Undo · Understood.** Same order as the connection form's notice, so the two
   match; the brief listed them the other way round.
8. **P120: services with no official white mark get a two-letter monogram** (OS, JW, OM, TI, ID, CD, PI). TMDB,
   Trakt, YouTube and Sentry use their own marks (Simple Icons, CC0). Licences sharing one site and text are merged
   into one row (the AndroidX libraries become "AndroidX"). Every QR code goes to the project's own site.

## NOVA fixes
9. **Native parts are not built:** item 17 (lip sync), item 19 (UTF-16 subtitles, overlay) and item 16's
   video-output crash and MediaCodec release are all in the native engine. Your rule (11 Dec) keeps engine work in a
   build of its own; they wait for it, along with NOVA's Java side of AC3 recoding, which needs that engine's new
   event.
10. **Item 18: "survives the TV changing refresh rate by itself" (NOVA a9a5e043) is not built.** It's 397 lines across
    the player and needs Shield testing with a TV that does it; Supernova's own HDMI-switch guard (N7) already covers
    the switch Supernova starts. The mode choice itself is in; the notification sound was already handled (N5).
11. **Item 16: another copy is tried only before a video has started.** A copy that fails mid-film keeps NOVA's
    message rather than jumping to a different file at a different place. The next episode prefers the same folder
    in Supernova's own next-episode path (the library snapshot), not NOVA's older one.
12. **Item 20: "older viewings never overwrite a newer watched status" (NOVA 43e3d29) is not built.** It rests on
    NOVA's newer viewing-history database (watch sessions and revisions), which Supernova doesn't have; bringing that
    in is a feature, not a fix. The other five matching changes are in, ported by hand where they didn't apply.

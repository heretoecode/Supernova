# 0.160.6: judgement calls

Made without stopping for questions. Each can be changed.

1. **JustWatch is counted through TMDB.** Where to watch is JustWatch's list, but Supernova asks TMDB for it; only the
   last step, opening a title's own page, asks JustWatch itself. Both are on the JustWatch line, which says so.
2. **Answers from Supernova's own store are not counted,** so the times are the services' and not the Shield's. Pictures
   are left out too: they come from other servers.
3. **The remote's clock starts when the press reaches the TV** and stops when the next picture is drawn after the page
   has handled it. OK counts from its release, because that is when it acts. A press that changes nothing isn't counted.
4. **The remote's limit is 5 % of presses over a tenth of a second.** A tenth is where people start to feel a wait. One
   slow press doesn't put a page over; a page with fewer than 20 presses isn't judged.
5. **Temperature is most likely "not available" on the Shield.** Android keeps it from ordinary apps. Its own heat level
   (none, light, moderate, severe …), how much room is left and the processor's allowed speed are read as well, so the
   report can still say whether the Shield slowed down.
6. **"Slowing down" means Android's "moderate" or worse,** or the processor held below 90 % of the best speed it was
   allowed in the same report.
7. **A report that saves itself waits for a quiet moment:** a minute after the trouble, nothing playing, and no press for
   30 seconds (or Supernova off the screen). Saving takes a while and must not cause the next stutter. If Supernova is
   closed before that, a crash is still caught at the next start; a freeze or failed play is in the logs either way.
8. **A freeze means a second or more,** as everywhere else in the report. Told apart by name: "after a crash", "after a
   playback failure", "after a freeze"; the worst one names it when two came together.
9. **It doesn't count as your report.** Your next saved one still covers everything since your last.
10. **Never more than 20 are kept,** whatever "Keep diagnostics for" says, so the Shield's storage can't fill up.
11. **What comes first in the top three:** crashes, then a video that wouldn't play, then freezes (longer ones higher),
    then whatever is furthest over its limit.
12. **No new row in Settings.** Nothing on screen changes, as the brief says; the reports simply appear in the folder.

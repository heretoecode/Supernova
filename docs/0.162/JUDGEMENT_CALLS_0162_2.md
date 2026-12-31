# 0.162.2: judgement calls

Things decided without asking, each with its reason, so they can be changed later.

- **#349 is not built.** Removing a connection keeps its sealed password, so that Undo brings the connection back whole.
  Forgetting it once Undo has run out is my recommendation, but only when no other folder of that server is left. That is a
  change in what the app keeps, so it is the owner's to decide.
- **#352, older reports.** The app doesn't look through reports saved earlier to clean them: they are the owner's own files.
  The release notes and the walkthrough say to keep them private or delete them. New reports say that a key was pressed,
  not which letter; the arrows, OK, Back and the media keys are still named, since the report needs those.
- **#345, a moved copy waits its turn to be named.** Two moves that finish together are named one after the other. The wait
  is the time one name takes to be given, not the time of a copy.
- **#355, the heading.** While a Trakt list search has failed it reads "Search", not "0 Lists Match": nothing was counted.
- **#350, the first user stands in** when the group or user this device opens as is deleted.
- **#322:** nothing changed, because the drawn pixels are right on all three kinds of row. The check stays, over every row of
  those tabs.
- **Pages were read more lightly** than the risky areas, as the brief asks.
- **Small things noted, not fixed,** because each needs an unlikely moment and loses nothing for good:
  - restoring Users and tags from a backup made without its locations leaves the folder rules empty;
  - one entry that can't be read loses the whole kept list of copies waiting (never a file);
  - an SFTP connection stays open while idle;
  - the Shield's home-screen rows follow at the next change, not at once, when private mode ends;
  - when the library can't be read during Remove from library, the notice shows before the removal is known to have worked.

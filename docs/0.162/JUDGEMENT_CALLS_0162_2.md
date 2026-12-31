# 0.162.2: judgement calls

Things decided without asking, each with its reason, so they can be changed later.

- **#349 (the owner said yes, 31 Dec).** The password goes when the notice does. Three things settled along the way: a copy
  from that server still waiting keeps the password until it is off the list, or it could never finish; a notice cut short
  by the app closing is finished off at a later start; and the same server written another way counts as the same one.
- **#352, older reports.** The app doesn't look through reports saved earlier to clean them: they are the owner's own files.
  The release notes and the walkthrough say to keep them private or delete them. New reports say that a key was pressed,
  not which letter; the arrows, OK, Back and the media keys are still named, since the report needs those.
- **#345, a moved copy waits its turn to be named.** Two moves that finish together are named one after the other. The wait
  is the time one name takes to be given, not the time of a copy.
- **#355, the heading.** While a Trakt list search has failed it reads "Search", not "0 Lists Match": nothing was counted.
- **#350, the first user stands in** when the group or user this device opens as is deleted.
- **#322:** nothing changed, because the drawn pixels are right on all three kinds of row. The check stays, over every row of
  those tabs.
- **#343: only a library of more than a thousand titles takes the other road.** Up to that, a page is put in order in the
  time it takes to draw it, so it still appears whole, as now. Above it the page opens at once with "Loading…" under its
  toolbar, and the titles follow; a new sort or filter leaves the old titles standing until the new ones are ready. The
  figure is one number (`LibraryArrangement.AT_ONCE`), easily moved once the Shield's report has a say.
- **Pages were read more lightly** in the first pass; the owner then asked for them in full depth, which found five more
  (#358 to #362).
- **A connection moved to another server** forgets the old server's password at once, without Undo (#362): Save is the
  owner's own decision, and the login goes along to the new address.
- **Small things noted, not fixed,** because each needs an unlikely moment and loses nothing for good:
  - while a drive is unplugged, onboarding counts its chosen folders under "this device";
  - restoring Users and tags from a backup made without its locations leaves the folder rules empty;
  - one entry that can't be read loses the whole kept list of copies waiting (never a file);
  - an SFTP connection stays open while idle;
  - the Shield's home-screen rows follow at the next change, not at once, when private mode ends;
  - when the library can't be read during Remove from library, the notice shows before the removal is known to have worked.

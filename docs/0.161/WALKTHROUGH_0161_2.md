# Walkthrough: 0.161.2, your notes of 25 December and the audit's last fixes

## Do once
**Settings › Playback › Picture › Match the video's frame rate:** switch it on. The old list is gone and the switch starts
off. (#287)

## First: what the tests could not prove
1. **Netflix may still open the wrong title.** The number comes wrong from JustWatch. Try the one that went wrong, then
   send a report: it now shows the number. (#275)
2. **Memory and speed.** Use it for an evening: Home, a few titles, a film, Movies, Search. No freezes, no restart; the
   report has the figures. (#284, #286)
3. **Switch user a few times,** and close the notice under Settings › Screensaver that says this TV has no chooser: the
   app stays. (#283)
4. **Trakt, signed in:** nothing is sent until you switch it on; Send everything and Fetch everything say what they did;
   Mark as watched shows at once. (R425 to R427)
5. **A film over the network:** switch the server off for half a minute; the film goes on by itself. (R421)
6. **A back-up and a restore,** with a video nobody could match in the library. (R428, R432)

## Then page by page
**Home** — a hero whose logo comes late shows the logo, never the name first (#277). Two cards on the Shield's own home
screen each open their own title (R423). Add a Trakt list: plain list icons, one tick, and "On your services" as an
ordinary row that says "Choose a list first" (#274, #276).

**Menus** (hold OK on any title) — each heading sits by its own rows, and Tags is one line (#278, #279).

**Movies, TV Shows** — studio and network logos in the middle of equal boxes (#281); no "about:blank" (#282). Films, then
TV Shows, then back: no wait with the whole library.

**Details** — the tabs stay put while a title loads (R430).

**Files › Transfers**
- With a copy under way, change where copies go: it asks whether the copies in progress go to the new folder too. (#272)
- Switch on Remove the network copy: it asks about the copies already done. **Try it on something you can spare:** yes
  deletes the network's file, once the copy has been checked against it. (#273)
- OK on a finished copy: Remove from list. The file stays. Clear finished copies after: 7 days unless you change it. (#280)

**Settings › System › Diagnostics › Test streaming links** — only the services you chose, with their logos. Disney+ just opens, no
error (#275).

**Settings › System › Diagnostics, the report itself** — one saved by itself says after what, and when (#285).

## Not built
- Netflix's right title: it needs another source for the numbers (your decision).
- The folders of a connection as rows of their own in its form (#212): design work.
- From the audit: check 4 (speed) is parked and check 14 (second opinion) on hold. Three places still go through the whole
  library for one title or one opening: listed in `docs/0.160/DEEP_AUDIT.md` › Left.

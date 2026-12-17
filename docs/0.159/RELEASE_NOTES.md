# Supernova 0.159 release notes

## 0.159.1 (code 1607) — signed 17 Dec 2026: the clean-out, with 0.158.26's changes
Signed by run 50154333391 from conformance run 50142876927 (every test passed, lint clean). The APK is that run's
`supernova-0157-signed-qa` artifact.

`BRIEF_0159_1.md`: plumbing, not looks. No page changes its design. 0.158.26 was not signed on its own (owner's
choice): its changes (`docs/0.158/RELEASE_NOTES.md` › 0.158.26) ship in this APK. Item 8, the loaders batch, is
parked by the owner. Proof in `DONE_CHECKLIST.md`; judgement calls in `JUDGEMENT_CALLS_0159_1.md`; batches, screens
left and measurements in `docs/0.158/NOVA_CLEANOUT_MAP.md`.

**Details**
- A show's page is Supernova's own from every way in; NOVA's old show, season and more-details screens are gone
- Remove from library closes the page with a notice

**Files**
- Saved passwords for SMB, FTP and SFTP are sealed with a key kept in the Shield; enter each login once more
- NOVA's old network screens are gone; shares browse and play in Files

**Player**
- The info button always opens the technical panel

**Everywhere**
- Put.io removed; add it as an ordinary WebDAV connection if wanted
- Supernova no longer puts rows on the Shield's home screen, and removes the ones it put there

**Settings**
- About no longer lists Sentry: the crash reporter is gone

**Diagnostics**
- "Slow work on screen": file, database and network work that held up a page, worst first
- Memory per session, with its peak and the page it happened on

**Under the bonnet**
- Collections, the old info overlay and two anime screens removed; 11 unused classes and 104 unused pictures and
  layouts
- Android's own backup is off (Supernova keeps its own); build warnings, lint warnings and the five largest files
  may only shrink

**Not built:** item 8 (the loaders batch, parked); the engine items (0.159.2); the screens under "Kept, needs a
design" in the clean-out map.

# 0.161.2: judgement calls

Where the sheets left something open, this is what was chosen. Say the word and any of them changes.

## Look at these two places once
1. **Settings › Services › Trakt, the three switches.** In 0.161 and before, signing in could leave them on without your
   asking. What is stored now stays as it is, so please look that they say what you want.
2. **Files › Network options, the newer SMB and SFTP methods.** They are on unless switched off, but the old fault may have
   stored "off". On is recommended.

## Trakt
3. With "Scrobble while watching" off, Supernova sends Trakt nothing by itself, not even what you mark by hand.
4. What was watched while it was off isn't sent when it is turned on; **Send everything to Trakt again** does that, and sends
   only what Trakt doesn't have, so nothing is counted twice.
5. Marked as watched counts here at once. Trakt hears of it when it can, and never in Private mode.

## A poor connection
6. When a server goes away in the middle of a film, the film waits up to a minute and asks about every three seconds, then goes
   on where it was. After that the notice comes.
7. The notice says "The file couldn't be read" until the server has answered; only the server's own word makes it "the file isn't
   there".

## Backups
8. A title without an online number (from an `.nfo` file that names none) is backed up without its match: another Supernova
   would know it from the same `.nfo` file.

## Details
9. A tab still waits up to eight seconds for its own contents before it hides, also when the title's other facts are in.

## Tidying
10. No library was changed: a newer Jetty 9 isn't public, and the newer SFTP one drops older servers' methods by itself, so it
    waits for a build tried on real servers.
11. The old Settings, About, Backup and Library Health screens, which nothing opened any more, are gone with their tests. The
    part of Movies that shows a film which isn't in the library is kept though nothing uses it: "Discover and request" may.

# Walkthrough: 0.161.1, what the deep audit found

Deleting first. Then what the tests could not prove, then page by page. 0.161's own list
(`WALKTHROUGH_0161.md`) still stands for the new features; its warnings about deleting are over with this version.

## Deleting: try these first, on videos you can spare
1. **A show that shares its folder with something else:** hold OK › Delete all episode files. Only that show's episodes are
   listed; anything "Not in library" shows its file name. Look, then press Keep files. (#223)
2. **Two films in one folder, "Film" and "Film 2", each with subtitles:** delete the first. The second keeps its own. (#224)
3. **A video with `#`, `?` or `*` in its name:** only that video goes. (#225, #226)
4. **While a scan runs:** the file goes at once. (#229)
5. **The last film in its own folder,** on a drive and on your server: the empty folder goes too, unless you switch that off;
   a library folder never goes. (#230)
6. **Your own `poster.jpg` beside a video on a drive,** with an `.nfo`: open Fix match; the picture stays. (#239)
7. **On Details:** hold OK on episode 3 › Delete episode file › "Also delete" steps through the earlier ones. (#232)

## First: what the tests could not prove
1. A film pressed on the Shield's own home screen opens its page. (#211)
2. Leave Supernova on Home for an evening, or play several films in a row: it stays quick. The diagnostics report shows the
   memory. (#179, #190)
3. Fix match with one letter wrong, or with a TVDB number, against the real TMDB. (#183)
4. The ring in the player over a slow connection. (#185)
5. Open Files right after starting the Shield: no pause. (#213)
6. If a connection says "Needs a look" for no good reason, press **Test** once. (#228)

## Then page by page
**Home** — remove an episode from its card: its show stays. Every Undo notice has the remote on Understood, and its line runs
down. After more than half an hour away, Supernova starts on Home.

**TV Shows, Details** — a show opens on Episodes, and says at once what you have just watched. Back from a card goes to the
tabs, then leaves. An episode's own page lists its show. Switch the server off: the episodes stay, "Source offline". Hold OK
on an episode: Mark earlier episodes as watched. Play says how much is left.

**Search** — OK on a genre, a person or a recent search: the remote is on the results, and still there when your
streaming services answer (#240).

**Files** — leave on Transfers, press Home, come back: still on Transfers. Open a folder with hundreds of files.

**Player** — Still watching? doesn't come while you use the remote.

**Settings** — sign out of OpenSubtitles and in again. Restore an older backup, if you still have one.

## Not built
The folders of a connection as rows of their own in its form (drawn 4 Dec; #212).

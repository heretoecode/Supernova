"""Check 25: scanning.

A folder of files named every way people name them: deep folders, copies, films in two parts, extras, specials, double
episodes, episodes by date, a TMDB number in the name, names that say nothing. After the scan every file is in the
library once, as what it is. Scanning again never doubles anything. Then files are added, renamed, moved and taken
away, and the library must follow each time; an unplugged folder's titles aren't forgotten by a scan of another.
"""
import time

import media
import remote
from remote import ask, shell

ROOT = "/sdcard/Movies/Scanning"
ROOTS = "file:///storage/emulated/0/Movies/Supernova,file:///storage/emulated/0/Movies/Scanning"
FILM, SHOW, NEITHER, ANY = "films", "episodes", "unmatched", ""


def nfo(kind, **fields):
    root = {"film": "movie", "episode": "episodedetails", "show": "tvshow"}[kind]
    inside = "".join(f"<{name}>{value}</{name}>" for name, value in fields.items())
    return f"<?xml version=\"1.0\" encoding=\"UTF-8\"?><{root}>{inside}</{root}>\n"


def film(title, year):
    return nfo("film", title=title, year=year, plot="Made up.", id=92000000 + sum(map(ord, title)))


def episode(show, season, number, title=""):
    return nfo("episode", title=title or f"Part the {number}", showtitle=show, season=season, episode=number,
               aired=f"2019-0{season + 1}-{number:02d}", plot="Made up.")


#: file under the root: (its info file, what it must be, season, episode); a name with no info file is told by itself
FILES = {
    "Plain/A Plain Harbour (2001).mkv": (film("A Plain Harbour", 2001), FILM, None, None),
    "Deep/a/b/c/d/e/f/g/h/i/j/The Deep Cellar (2002).mkv": (film("The Deep Cellar", 2002), FILM, None, None),
    "Dots/The.Dotted.Lane.2003.1080p.BluRay.x264-NOBODY.mkv": (film("The Dotted Lane", 2003), FILM, None, None),
    "Copies/The Twin Kettles (2004)/The Twin Kettles (2004) 1080p.mkv": (film("The Twin Kettles", 2004), FILM, 0, 0),
    "Copies/The Twin Kettles (2004)/The Twin Kettles (2004) 720p.mkv": (film("The Twin Kettles", 2004), FILM, 0, 0),
    "Parts/The Halved Loaf (2005)/The Halved Loaf (2005) CD1.mkv": (film("The Halved Loaf", 2005), FILM, 0, 0),
    "Parts/The Halved Loaf (2005)/The Halved Loaf (2005) CD2.mkv": (film("The Halved Loaf", 2005), FILM, 0, 0),
    "Numbers/1917 Again (2006).mkv": (film("1917 Again", 2006), FILM, None, None),
    "Shows/Gate Street/Season 01/Gate Street S01E01.mkv": (episode("Gate Street", 1, 1), SHOW, 1, 1),
    "Shows/Gate Street/Season 01/Gate.Street.s01e02.720p.mkv": (episode("Gate Street", 1, 2), SHOW, 1, 2),
    "Shows/Gate Street/Season 01/Gate Street 1x03.mkv": (episode("Gate Street", 1, 3), SHOW, 1, 3),
    "Shows/Gate Street/Season 01/Gate Street S01E04E05.mkv": (episode("Gate Street", 1, 4), SHOW, 1, 4),
    "Shows/Gate Street/Specials/Gate Street S00E01.mkv": (episode("Gate Street", 0, 1), SHOW, 0, 1),
    # A day in the name is read as season and episode, for shows that are on every day: 4 March is episode 304 of 2019
    "Shows/Nightly/2019/Nightly 2019-03-04.mkv": (episode("Nightly", 1, 1), SHOW, 2019, 304),
    "Odd/qx7 holiday tape 03.mkv": (None, NEITHER, None, None),
    "Odd/VID_20190304_101112.mkv": (None, NEITHER, None, None),
    "Odd/Été à la plage – nº 5 & co [draft] #2.mkv": (None, ANY, None, None),
    "Odd/雪の夜の船.mkv": (None, ANY, None, None),
    "Odd/" + "a very long name " * 11 + ".mkv": (None, ANY, None, None)}
#: The shows themselves: an episode's info file counts only beside its show's.
SHOWS = {"Shows/Gate Street/tvshow.nfo": nfo("show", title="Gate Street", year=2019, plot="Made up.", id=92990001)}
#: Never a title of their own.
LEFT_OUT = ["Plain/A Plain Harbour (2001)-trailer.mkv", "Plain/sample.mkv", "Hidden/.nomedia", "Hidden/secret film.mkv",
            "Plain/notes.txt", "Plain/half a copy.mkv.part"]
#: A real film's number under a name that says something else; needs the television to be online.
NUMBERED = "Numbered/Not Its Name (1999) {tmdb-10378}/whatever.mkv"


def read():
    """{file: [(what it is, the entry), ...]} for everything under the root."""
    told = remote.from_app("titles", "health-titles.json")
    found = {}
    for kind in (FILM, SHOW, NEITHER):
        for entry in told.get(kind, []):
            file = entry.get("file", "")
            if "/Movies/Scanning/" in file:
                found.setdefault(file.partition("/Movies/Scanning/")[2], []).append((kind, entry))
    return found


def counted_with_another(file, found):
    """Two copies of one film are one title that says it has two files. Pure."""
    folder = file.rpartition("/")[0]
    return any(entry.get("files", 0) > 1 for other, entries in found.items() if other.rpartition("/")[0] == folder
               for _, entry in entries)


def judged(files, found, out=()):
    """What is wrong with the library: [(file, words)]. Pure."""
    wrong = []
    for file, (_, kind, season, number) in files.items():
        entries = found.get(file, [])
        if not entries and counted_with_another(file, found):
            continue
        if not entries:
            wrong.append((file, "it isn't in the library"))
            continue
        if len(entries) > 1:
            wrong.append((file, f"it is in the library {len(entries)} times"))
        is_, entry = entries[0]
        if kind and is_ != kind:
            wrong.append((file, f"it is among the {is_}; it belongs among the {kind}"))
        elif kind == SHOW and (entry.get("season"), entry.get("episode")) != (season, number):
            wrong.append((file, f"it is S{entry.get('season')} E{entry.get('episode')}; it is S{season} E{number}"))
    wrong += [(file, "it should be left out, and is in the library") for file in out if found.get(file)]
    known = {*files, *out, NUMBERED}
    return wrong + [(file, "nothing of that name is there any more") for file in found if file not in known]


def scanned(wanted, limit=300):
    """Asks for a scan and waits until the library stands still; what is in it."""
    ask("setup", roots=ROOTS)
    until, last, still = time.time() + limit, None, 0
    while time.time() < until:
        time.sleep(4)
        found = read()
        busy = ask("copies").get("scanning")
        # Right after a fresh start it may take a while before the first file is there at all
        still = still + 1 if found == last and found and not busy else 0
        last = found
        if still >= 2 and (still >= 8 or wanted == set(found) - {NUMBERED}):
            break
    return last or {}


class Scanning:
    def __init__(self, bench, clip):
        self.bench = bench
        self.clip = clip
        self.files = dict(FILES)
        self.taken = set()

    def put(self, name, info=None):
        path = f"{ROOT}/{name}"
        folder = path.rpartition("/")[0]
        shell(f"mkdir -p '{folder}' && cp /data/local/tmp/clip.mkv '{path}'")
        if info:
            self.written(name.rpartition(".")[0] + ".nfo", info)

    def written(self, name, info):
        base = self.bench.folder / "info.nfo"
        base.write_text(info)
        shell(f"mkdir -p '{ROOT}/{name.rpartition('/')[0]}'")
        remote.adb("push", str(base), f"{ROOT}/{name}")

    def step(self, called):
        """One scan, and what it left."""
        found = scanned(set(self.files))
        for file in self.files:
            self.bench.did(f"{called}: {file}")
        for file, words in judged(self.files, found, LEFT_OUT):
            if file in self.taken:
                # The app keeps the title and lists it under Library Care › Missing files (pages/FILES.md)
                self.bench.measured.setdefault("still in the library after its file went", []).append(file)
                continue
            self.bench.find(f"Scanning, {called}: {file[:80]}", words, area="library", key=f"{words[:40]}|{file}")
        self.bench.alive("Scanning, " + called)
        return found

    def go(self):
        for name, info in SHOWS.items():
            self.written(name, info)
        for name, (info, *_) in FILES.items():
            self.put(name, info)
        for name in LEFT_OUT:
            self.put(name)
        self.put(NUMBERED)
        found = self.step("the first scan")
        numbered = [entry.get("name") for _, entry in found.get(NUMBERED, [])]
        self.bench.measured["the TMDB number's film is called"] = numbered
        if numbered and "Bunny" not in " ".join(map(str, numbered)):
            self.bench.skip("a TMDB number in the name", f"the lookup didn't come back online: {numbered}")
        self.step("again, with nothing changed")
        self.step("a third time")
        self.changes()

    def changes(self):
        added = "Plain/The Late Arrival (2010).mkv"
        self.files[added] = (film("The Late Arrival", 2010), FILM, None, None)
        self.put(added, self.files[added][0])
        self.step("a film added")
        old, new = "Plain/A Plain Harbour (2001).mkv", "Plain/A Plain Harbour, Restored (2001).mkv"
        shell(f"cd {ROOT} && mv '{old}' '{new}' && mv '{old[:-4]}.nfo' '{new[:-4]}.nfo'")
        self.files[new] = self.files.pop(old)
        self.step("a film renamed")
        old, new = "Numbers/1917 Again (2006).mkv", "Elsewhere/1917 Again (2006).mkv"
        shell(f"cd {ROOT} && mkdir -p Elsewhere && mv '{old}' '{new}' && mv '{old[:-4]}.nfo' '{new[:-4]}.nfo'")
        self.files[new] = self.files.pop(old)
        self.step("a film moved to another folder")
        gone = "Dots/The.Dotted.Lane.2003.1080p.BluRay.x264-NOBODY.mkv"
        shell(f"rm -rf '{ROOT}/Dots'")
        del self.files[gone]
        self.taken.add(gone)
        self.step("a film taken away")
        self.whole_folder()

    def whole_folder(self):
        """The made-up library beside it hasn't lost anything through all this."""
        library = ask("library")
        self.bench.did("the other folder's titles are untouched")
        if library.get("videos", 0) < 75:
            self.bench.find("Scanning", f"the other folder's titles went missing: {library}", area="library",
                            serious=True)


def run(bench):
    bench.fresh()
    clip = media.make(media.Sample("clip", media.H264, size=(320, 180), seconds=8), bench.folder)
    remote.adb("push", str(clip), "/data/local/tmp/clip.mkv")
    try:
        Scanning(bench, clip).go()
    finally:
        shell(f"rm -rf {ROOT} /data/local/tmp/clip.mkv")


def rehearsal(folder):
    from unittest import mock
    return [mock.patch.object(media, "ffmpeg", lambda *parts, **more: parts[-1].write_bytes(b"film"))]

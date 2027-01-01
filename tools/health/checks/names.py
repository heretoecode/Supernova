"""Check 74: the file-name reader, on thousands of made-up names whose meaning is known.

Titles of every awkward sort (figures, years in the title, one letter, accents, apostrophes, words that look like marks)
are written down the way people and programs write them: with dots, underscores and dashes, with the year here or there,
with what the release was called, in folders or alone; episodes as S01E01, 1x01, by their date, and as anime are
numbered. The app's own reader says what each one is. Ways of writing that mostly go right are faults where they don't;
the few that no reader can be sure of are only counted.
"""
import json
import re
import unicodedata

import javatests

FILMS = [("The Copper Orchard", 1986), ("1917", 2019), ("2012", 2009), ("Blade Kettle 2049", 2017), ("M", 1931),
         ("Se7en Spoons", 1995), ("12 Angry Kettles", 1957), ("Wall-E's Garden", 2008), ("Été à la plage", 2001),
         ("Mission Quill - Part One", 2023), ("The Web of Ferries", 1998), ("300", 2006),
         ("Ocean's Eleven Boats", 2001),
         ("A Hard Day's Ferry", 1964), ("Kettle & Quill", 1994), ("Dr. Harbour", 1963), ("The Hour of 4 K", 2015),
         ("X", 2022), ("HD Nights", 2010), ("Don't Look Up There", 2021), ("Proper Manners", 2004),
         ("Extended Family", 1999), ("Spoon Story 3", 2010), ("The Kettle, the Quill and the Ferry", 1989),
         ("Harbour #9", 2001), ("100% Kettle", 2010)]
SHOWS = ["Kettle and Quill", "The Night Ferry Club", "24 Hours of Tea", "Allotment Detectives", "9-1-1 Harbour",
         "The 100 Spoons", "Doctor When", "Mr. Orchard", "Été", "S.P.O.O.N.S.", "Ferry 4", "M.A.S.T."]
RELEASE = ["1080p BluRay x264-NOBODY", "2160p UHD BluRay REMUX HDR10 HEVC DTS-HD MA 7.1-NOBODY",
           "720p WEB-DL AAC2.0 H.264",
           "HDTV XviD-NOBODY", "1080p NF WEB-DL DDP5.1 x265", "DVDRip", "PROPER 1080p BluRay DTS"]


def spelt(title, between):
    return re.sub(r"[ ]+", between, title)


def films():
    """(way of writing, path, kind, title, year, season, episode)."""
    for number, (title, year) in enumerate(FILMS):
        release = RELEASE[number % len(RELEASE)]
        dots = spelt(release, ".")
        plain = f"{title} ({year})"
        ways = {
            "title (year)": f"{plain}.mkv", "in a folder of its name": f"{plain}/{plain}.mkv",
            "title (year) release": f"{plain} {release}.mkv", "dots": f"{spelt(title, '.')}.{year}.{dots}.mkv",
            "underscores": f"{spelt(title, '_')}_{year}_{spelt(release, '_')}.mkv",
            "title [year]": f"{title} [{year}].mkv", "title year": f"{title} {year}.mkv",
            "the folder says it": f"{plain}/movie.mkv", "capitals": f"{plain.upper()}.MKV",
            "a dash and its quality": f"{plain} - 1080p.mkv",
            "small letters": f"{spelt(title, '.').lower()}.{year}.{dots}.mkv"}
        if not title.endswith(("2", "3", "9")) and not title.isdigit():
            ways["title alone"] = f"{title}.mkv"
        for way, path in ways.items():
            wanted = None if way == "title alone" else year
            yield way, "/storage/emulated/0/Movies/" + path, "film", title, wanted, None, None


def episodes():
    for number, show in enumerate(SHOWS):
        season, episode = 1 + number % 9, 1 + (number * 7) % 23
        code = f"S{season:02d}E{episode:02d}"
        release = RELEASE[number % len(RELEASE)]
        home = f"{show}/Season {season}"
        ways = {
            "S01E01": f"{home}/{show} {code}.mkv", "S01E01 and its name": f"{home}/{show} - {code} - The Long Way.mkv",
            "s01e01 in dots": f"{spelt(show, '.')}.{code.lower()}.{spelt(release, '.')}.mkv",
            "1x01": f"{home}/{show} {season}x{episode:02d}.mkv",
            "1x01 and its name": f"{show} - {season}x{episode:02d} - "
            "The Long Way.mkv", "S01E01 alone, the folder says the show": f"{home}/{code}.mkv",
            "S01.E01": f"{home}/{show} S{season:02d}.E{episode:02d}.mkv",
            "[1x01]": f"{home}/{show} [{season}x{episode:02d}].mkv",
            "S01E01E02": f"{home}/{show} {code}E{episode + 1:02d}.mkv",
            "S01E01-E02": f"{home}/{show} {code}-E{episode + 1:02d}.mkv",
            "with the show's year": f"{show} (2015)/Season {season:02d}/{show} (2015) - {code}.mkv",
            "a special": f"{show}/Specials/{show} S00E{episode:02d}.mkv",
            "underscores": f"{spelt(show, '_')}_{code}_{spelt(release, '_')}.mkv",
            "Season 1 Episode 1": f"{home}/{show} Season {season} Episode {episode}.mkv",
            "01 and its name, in its season": f"{home}/{episode:02d} - The Long Way.mkv"}
        for way, path in ways.items():
            told = 0 if way == "a special" else season
            yield way, "/storage/emulated/0/Series/" + path, "episode", show, None, told, episode


def unsure():
    """By date and as anime: the app needs the folder's or the internet's help; counted, not judged."""
    for number, show in enumerate(SHOWS):
        day = f"2019-0{1 + number % 9}-{10 + number}"
        yield "by date", f"/storage/emulated/0/Series/{show}/{show} - {day}.mkv", "episode", show, None, None, None
        yield "by date in dots", (f"/storage/emulated/0/Series/{show}/{spelt(show, '.')}.{day.replace('-',
                                                                                                      '.')}.720p.mkv",
                                  )[0], "episode", show, None, None, None
        yield "anime", (f"/storage/emulated/0/Series/{show}/[Nobody] {show} - {number + 1:02d} [1080p][ABCD1234].mkv"
                        ), "episode", show, None, None, number + 1
        yield "anime past 100", (f"/storage/emulated/0/Series/{show}/[Nobody] {show} - {number + 101} (720p).mkv"
                                 ), "episode", show, None, None, number + 101


def same(a, b):
    """Two titles as a search at TMDB would take them: no accents, signs or capitals. Pure."""
    def bare(words):
        plain = unicodedata.normalize("NFD", words or "").replace("&", " ")
        plain = re.sub(r"(?i)\band\b", "", plain)
        return re.sub(r"[^a-z0-9]", "", "".join(one for one in plain if not unicodedata.combining(one)).lower())
    return bare(a) == bare(b)


def judged(name, told):
    """What is wrong with the reader's answer, or "". Pure."""
    _, _, kind, title, year, season, episode = name
    if told.get("kind") == "fault":
        return f"the reader fails: {told.get('fault')} at {told.get('at')}"
    if told.get("ms", 0) > 1000:
        return f"it took {told['ms']} ms"
    if told.get("kind") != kind:
        return f"it is taken for {'a film' if told.get('kind') == 'film' else 'an episode'} “{told.get('title')}”"
    if (season, episode) != (None, None) and (told.get("season"), told.get("episode")) != (season, episode):
        return f"it is taken for S{told.get('season')} E{told.get('episode')}"
    if not same(title, told.get("title")):
        return f"its title is read as “{told.get('title')}”"
    if year and str(told.get("year") or "") != str(year):
        return f"its year is read as {told.get('year') or 'none'}"
    return ""


def told_of(faults, many):
    """[(key, where, what, evidence)]: one for a way of writing that goes wrong a quarter of the time or more, and one for
    each title that goes wrong in the other ways. Pure. faults: [(way, title, path, what)]; many: {way: names}."""
    told, left = [], {}
    for way in dict.fromkeys(one[0] for one in faults):
        mine = [one for one in faults if one[0] == way]
        if len(mine) * 4 >= many[way]:
            told.append((f"name|{way}", f"Files named as “{way}”",
                         f"{len(mine)} of {many[way]} are read wrongly, such as "
                         f"{mine[0][2]}: {mine[0][3]}", [f"{one[2]}: {one[3]}" for one in mine]))
        else:
            for one in mine:
                left.setdefault(one[1], []).append(f"{one[2]}: {one[3]}")
    for title, mine in left.items():
        told.append((f"name|{title}", f"Files of “{title}”",
                     f"{len(mine)} ways of writing it are read wrongly, such as "
                     f"{mine[0]}", mine))
    return told


def run(report):
    sure, doubtful = [*films(), *episodes()], list(unsure())
    every = sure + doubtful
    answers = javatests.run(report, "FileNames", "\n".join(one[1] for one in every) + "\n").splitlines()
    wrong, faults = {}, []
    for number, (name, line) in enumerate(zip(every, answers, strict=True)):
        told = json.loads(line)
        way, path = name[0], name[1].partition("/0/")[2]
        report.did(path)
        fault = judged(name, told)
        counted = wrong.setdefault(way, [0, 0])
        counted[1] += 1
        counted[0] += bool(fault)
        if fault and (number < len(sure) or told.get("kind") == "fault"):
            faults.append((way, name[3], path, fault))
    for key, where, what, evidence in told_of(faults, {way: many for way, (_, many) in wrong.items()}):
        report.find(where, what, area="library", key=key, evidence=evidence)
    report.measured["read wrongly, by the way they are written"] = {way: f"{bad} of {many}" for way, (bad, many)
                                                                   in wrong.items()}


def rehearsal(folder):
    from unittest import mock

    def answer(report, name, given, **more):
        return "\n".join(json.dumps({"kind": "film", "title": "A", "ms": 1}) for _ in given.splitlines())
    return [mock.patch.object(javatests, "run", answer)]

"""Check 21: Up Next.

With "Play next" on, the last seconds of an episode show what comes: the right one, with its number, and it starts by
itself. Tried inside a season, over the end of a season, at the very last episode, among specials, with Play Now
pressed, with Back pressed, and for a film, which has no next. With "Play next" off nothing may start by itself.
"""
import shutil
import time

import cinema
import media
import remote
from remote import focus, press, shell

LENGTH = 90
SERIES = "/sdcard/Movies/Supernova/Series"
#: (what it is, the file played, the file that must follow or "", the number the panel must show)
CASES = [
    ("inside a season", "Kettle and Quill S01E01", "Kettle and Quill S01E02", "S1 E2"),
    ("the end of a season", "The Night Ferry Club S01E06", "The Night Ferry Club S02E01", "S2 E1"),
    ("the last episode of all", "Kettle and Quill S01E04", "", ""),
    ("a special", "Allotment Detectives S00E01", "Allotment Detectives S00E02", "S0 E2"),
    ("a film", "The Copper Orchard", "", "")]
BINGE, SINGLE = "4", "0"


def names():
    """{number of the file in the library: its name} for everything that can play."""
    told = remote.from_app("titles", "health-titles.json")
    return {one["id"]: one["file"].rpartition("/")[2] for kind in ("films", "episodes", "unmatched")
            for one in told.get(kind, []) if "id" in one}


def playing(known):
    return known.get(cinema.told().get("id"), "")


def specials(folder):
    """Two specials of a show that has none, for as long as this check runs."""
    here = folder / "Specials"
    here.mkdir(parents=True, exist_ok=True)
    film = media.make(media.Sample("special", media.H264, size=(640, 360), seconds=LENGTH), folder)
    for number in (1, 2):
        name = f"Allotment Detectives S00E{number:02d}"
        shutil.copyfile(film, here / (name + ".mkv"))
        (here / (name + ".nfo")).write_text(
            "<episodedetails><title>Special the " + str(number) + "</title><showtitle>Allotment Detectives</showtitle>"
            f"<season>0</season><episode>{number}</episode><aired>2020-12-2{number}</aired></episodedetails>\n")
    media.push(*sorted(here.iterdir()), to=SERIES + "/Allotment Detectives/Specials")


def near_the_end(bench, where, file, known):
    """The file plays, a dozen seconds before its end; False when it can't be brought there."""
    until = time.time() + 25
    while "opened" not in remote.ask("open", words=file) and time.time() < until:
        # The library is read afresh after a film has been watched; until then the app finds nothing in it (#340)
        time.sleep(1)
    if time.time() >= until:
        bench.find(where, f"{file} isn't in the library", area="finding the way",
                   evidence={"of this show it has": [one for one in names().values() if one.startswith(file[:8])],
                             "the app answers": remote.ask("open", words=file)})
        return False
    time.sleep(5)
    press("ok", pause=3)
    if not cinema.started(40):
        # An episode's Details may open on its show: the file itself then
        bench.find(where, f"{file} never starts from its Details", area="player")
        bench.out_of_player()
        return False
    if not playing(known).startswith(file):
        bench.find(where, f"Play started {playing(known)}", area="player", key="starts another|" + where)
    cinema.choose("place", (LENGTH - 14) * 1000)
    time.sleep(2)
    return True


def panel(limit=20):
    """The words of the Up Next panel when it comes, or []."""
    until = time.time() + limit
    while time.time() < until:
        said = remote.words()[0]
        if any("UP NEXT" in line for line in said):
            return said
        if remote.front()[1] != "PlayerActivity":
            return []
        time.sleep(0.4)
    return []


def one(bench, case, known, how="left alone"):
    called, file, following, number = case
    where = f"Up Next, {called}, {how}"
    bench.did(where)
    if not near_the_end(bench, where, file, known):
        return
    said = panel()
    if bool(said) != bool(following):
        bench.find(where,
                   "no Up Next panel comes" if following else "an Up Next panel comes: " + " | ".join(said)[:200],
                   area="player", key="panel|" + where)
    if said and number and not any(number in line for line in said):
        bench.find(where, f"the panel doesn't say {number}: " + " | ".join(said)[:200], area="player")
    if said and how == "Play Now":
        # Five seconds are all there is: Up goes straight to it (PreviewUpNext.handleKey)
        press("up", pause=0.2)
        if "Play Now" not in focus():
            bench.find(where, f"Play Now can't be reached; the remote is on {focus()}", area="player")
        press("ok", pause=2)
    if said and how == "Back":
        press("back", pause=1)
        press("back", pause=1)
    time.sleep(14)
    after(bench, where, following if how != "Back" else "", known, how)
    bench.alive(where)
    bench.out_of_player()


def after(bench, where, following, known, how):
    now = playing(known) if remote.front()[1] == "PlayerActivity" else ""
    if following and not now.startswith(following):
        bench.find(where, f"{following} should play; {now or 'nothing'} does", area="player", key="next|" + where)
    if not following and now and cinema.told().get("at", 0) < 60_000:
        bench.find(where, f"nothing should follow; {now} plays", area="player", key="next|" + where)
    if following and cinema.told().get("at", 0) > 40_000:
        bench.find(where, "the next one doesn't start at its beginning", area="player", key="begins late|" + where)


def run(bench):
    bench.fresh()
    folder = bench.folder / "films"
    try:
        specials(folder)
        remote.ask("setup", roots="file:///storage/emulated/0/Movies/Supernova")
        until = time.time() + 180
        while time.time() < until and not any("S00E02" in name for name in names().values()):
            time.sleep(5)
        known = names()
        mode(BINGE)
        for case in CASES:
            one(bench, case, known)
        one(bench, CASES[0], known, "Play Now")
        one(bench, CASES[0], known, "Back")
        mode(SINGLE)
        one(bench, ("inside a season, Play next off", CASES[0][1], "", ""), known)
    finally:
        shell(f"rm -rf '{SERIES}/Allotment Detectives/Specials'")


def mode(value):
    remote.ask("pref", name="pref_play_mode_int_key", kind="number", value=value)


def rehearsal(folder):
    from unittest import mock
    return [mock.patch.object(media, "ffmpeg", lambda *parts, **more: parts[-1].write_bytes(b"film"))]

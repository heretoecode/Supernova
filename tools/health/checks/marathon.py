"""Check 24: a three-hour film, and a whole season back to back, with the memory flat.

The film is watched in real time from its first second to its last: it must keep pace with the clock, and the app may
not hold more at the end than it did after the first quarter of an hour. Then a season is left to play itself, episode
after episode, three times over, as on a wet Sunday, and the same is asked of it.
"""
import time

import cinema
import media
import remote
from checks import upnext

HOURS = 3
NAME = "Three Hours Of Kettles (2003).mkv"
#: How much more the app may hold at the end, in MB, and how far the film may fall behind the clock.
MORE = 45
BEHIND = 0.02
EVERY = 120
SEASON, EPISODES = "Kettle and Quill S01E01", 4


def long_film(folder):
    """A minute of film, joined to itself until it is three hours."""
    minute = media.make(media.Sample("minute", media.H264, size=(1280, 720), seconds=60), folder)
    film = folder / NAME
    media.ffmpeg("-stream_loop", HOURS * 60 - 1, "-i", minute, "-c", "copy", film)
    return film


def held():
    told = remote.memory()
    return told.get("java", 0) + told.get("native", 0)


def grew(samples):
    """MB more at the end than once settled: the middle one of each. Pure. samples: [(s since the start, MB)]."""
    if len(samples) < 6:
        return 0
    quarter = len(samples) // 4
    settled = sorted(mb for _, mb in samples[quarter:2 * quarter + 1])
    last = sorted(mb for _, mb in samples[-quarter - 1:])
    return round(last[len(last) // 2] - settled[len(settled) // 2], 1)


def film(bench):
    made = long_film(bench.folder)
    media.push(made)
    bench.did("a film of three hours")
    if not cinema.play(NAME, wait=60):
        bench.find("A three-hour film", "it never started", area="player", serious=True)
        return
    began, first, samples = time.time(), cinema.told().get("at", 0) / 1000, []
    until = began + HOURS * 3600 + 600
    while time.time() < until:
        time.sleep(EVERY)
        now = cinema.told()
        past = time.time() - began
        if remote.front()[1] != "PlayerActivity":
            break
        samples.append((round(past), held()))
        at = now.get("at", 0) / 1000
        if past - (at - first) > max(20, past * BEHIND) and at < HOURS * 3600 - EVERY:
            bench.find("A three-hour film",
                       f"after {past / 60:.0f} minutes it is at {at / 60:.0f}; it is {now.get('state')}",
                       area="player", key="long|behind", emulator="it reads the picture without a chip for it"
                       if now.get("state") == "playing" else "")
            first = at - past
        if not bench.alive("A three-hour film"):
            return
    bench.measured["the three-hour film took, minutes"] = round((time.time() - began) / 60)
    flat(bench, "A three-hour film", samples)
    bench.out_of_player()


def flat(bench, where, samples):
    more = grew(samples)
    bench.measured[where + ", MB"] = [mb for _, mb in samples][::5]
    bench.measured[where + ", MB more at the end"] = more
    if more > MORE:
        bench.find(where, f"the app holds {more:.0f} MB more at the end than when it had settled", area="player",
                   key="long|memory|" + where, evidence={"seconds and MB": samples[::3]})


def season(bench):
    remote.ask("pref", name="pref_play_mode_int_key", kind="number", value=upnext.BINGE)
    samples, began = [], time.time()
    for again in range(3):
        bench.home()
        known = upnext.names()
        if "opened" not in remote.ask("open", words=SEASON):
            bench.skip("A season back to back", f"{SEASON} isn't in the library")
            return
        time.sleep(5)
        remote.press("ok", pause=3)
        cinema.started(40)
        seen = []
        until = time.time() + EPISODES * (upnext.LENGTH + 60)
        while time.time() < until and remote.front()[1] == "PlayerActivity":
            name = upnext.playing(known)
            if name and name not in seen:
                seen.append(name)
                bench.did(f"{name}, time {again + 1}")
            samples.append((round(time.time() - began), held()))
            time.sleep(10)
        if len(seen) < EPISODES:
            bench.find("A season back to back", f"only {len(seen)} of {EPISODES} episodes played by themselves: "
                       + ", ".join(seen), area="player")
        bench.out_of_player()
        if not bench.alive("A season back to back"):
            return
    flat(bench, "A season back to back", samples)


def run(bench):
    season(bench)
    film(bench)

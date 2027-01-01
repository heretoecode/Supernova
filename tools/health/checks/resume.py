"""Check 20: resume.

A film is stopped at a known second in every way there is: Back, Home, the app killed while it plays, the television
switched off without warning, the app installed anew over itself, and another user watching in between. Each time the
app must have kept the place to within a few seconds, say so on Details, and carry on from there (less the few seconds
"Start a little earlier" goes back). A second user must never find the first one's place.
"""
import subprocess
import time

import bench as benches
import cinema
import remote
import walk as walking
from remote import adb, ask, press, shell

#: The most that may be lost when nobody says goodbye, in s, and when Back is pressed.
KILLED, SAID = 12.0, 3.0
#: "Start a little earlier" as it stands from new.
EARLIER = 5
FILMS = ["The Copper Orchard", "The Silent Ferry", "The Winter Ferry", "The Velvet Orchard", "The Amber Lighthouse",
         "The Hollow Ferry", "The Tidal Ferry"]


def titles():
    return remote.from_app("titles", "health-titles.json")


def kept(name):
    """The place the library keeps for a film, in s."""
    time.sleep(2)
    for film in titles().get("films", []):
        if film.get("name") == name:
            return film.get("resume", 0) / 1000
    return None


def play_to(bench, name, second):
    """The film from Details, sent to this second and left to play a while; where it stands."""
    if not walking.opened(name):
        bench.find("Resume", f"{name} can't be opened", area="finding the way")
        return None
    press("ok", pause=3)
    if not cinema.started(40):
        bench.find("Resume", f"{name} never starts", area="player")
        return None
    cinema.choose("place", second * 1000)
    time.sleep(9)
    return cinema.told().get("at", 0) / 1000


def judged(stood, found, most, earlier=0):
    """What is wrong with a place that was kept, or "". Pure."""
    if found is None:
        return "the film is no longer in the library"
    if found <= 0:
        return f"no place is kept; the film stood at {max(0, stood):.0f} s"
    lost = stood - found - earlier
    if lost > most:
        return f"{lost:.0f} s are lost: it stood at {stood:.0f} s and {found:.0f} s is kept"
    if lost < -most - 2:
        return f"it stood at {stood:.0f} s and comes back at {found:.0f} s, further on"
    return ""


def back(bench, name):
    bench.out_of_player()


def home(bench, name):
    shell("input keyevent KEYCODE_HOME")
    time.sleep(4)
    bench.restart()


def killed(bench, name):
    shell(f"am force-stop {remote.APP}")
    bench.restart()


def crashed(bench, name):
    """The process gone in the middle of a second, as when memory runs out."""
    shell("kill -9 " + " ".join(remote.alive()))
    time.sleep(2)
    bench.restart()


def switched_off(bench, name):
    """No goodbye at all: the television loses its power and is started again."""
    adb("reboot", timeout=30)
    time.sleep(20)
    subprocess.run(["adb", "wait-for-device"], check=False, timeout=300)
    until = time.time() + 240
    while time.time() < until and shell("getprop sys.boot_completed").strip() != "1":
        time.sleep(3)
    time.sleep(15)
    shell("input keyevent KEYCODE_WAKEUP")
    adb("root")
    time.sleep(3)
    bench.restart()


def installed_again(bench, name):
    """An upgrade: the same app over itself, its data kept."""
    where = shell(f"pm path {remote.APP} | head -1").strip().partition(":")[2]
    shell(f"cp {where} /data/local/tmp/again.apk && pm install -r -g /data/local/tmp/again.apk", timeout=300)
    shell("rm -f /data/local/tmp/again.apk")
    bench.restart()


def someone_else(bench, name):
    """Another user watches something in between; the film is untouched for them, and kept for the first."""
    bench.out_of_player()
    other = ask("person", what="user", words="Ada").get("id")
    ask("person", what="watch_as", who=other)
    time.sleep(6)
    theirs = kept(name)
    if theirs:
        bench.find("Resume, another user", f"the first user's place ({theirs:.0f} s) shows for them", area="users",
                   serious=True)
    ask("person", what="watch_as", who=1)
    time.sleep(6)


ENDINGS = [("Back", back, SAID), ("Home", home, SAID), ("the app stopped by Android", killed, KILLED),
           ("the app's process killed", crashed, KILLED), ("an upgrade", installed_again, KILLED),
           ("another user in between", someone_else, SAID), ("the power gone", switched_off, 25.0)]


def run(bench):
    bench.fresh()
    for (how, ending, most), name in zip(ENDINGS, FILMS):
        where = f"Resume after {how}"
        if ending is switched_off and "redroid" in shell("getprop"):
            bench.skip(where, "the ARM machine is a container, and can't be started again from inside")
            continue
        bench.did(where)
        stood = play_to(bench, name, 40)
        if stood is None:
            bench.out_of_player()
            continue
        ending(bench, name)
        remote.in_front()
        bench.library(benches.VIDEOS)
        found = kept(name)
        bench.measured[how] = {"stood": round(stood, 1), "kept": found}
        wrong = judged(stood, found, most)
        if wrong:
            bench.find(where, wrong, area="player", key="lost|" + how)
            continue
        carried_on(bench, where, name, found)
    from_the_start(bench, FILMS[0])


def carried_on(bench, where, name, found):
    """Details' first button is Resume, and the film goes on from the place."""
    walking.opened(name)
    time.sleep(3)
    said = " ".join(remote.words()[0])
    if "Resume" not in said:
        bench.find(where, "Details doesn't offer Resume", area="details", key="no Resume|" + where)
    press("ok", pause=1)
    began = time.time()
    if not cinema.started(40):
        bench.find(where, "Resume never starts the film", area="player")
        return
    now = cinema.told().get("at", 0) / 1000
    wrong = judged(found, now - (time.time() - began) * 0.3, 4, EARLIER)
    if wrong:
        bench.find(where, "Resume: " + wrong, area="player", key="resumes elsewhere|" + where)
    bench.out_of_player()


def from_the_start(bench, name):
    """To the end: no place is kept any more, and the film is watched."""
    where = "Resume after the end"
    bench.did(where)
    if play_to(bench, name, 84) is None:
        return
    until = time.time() + 40
    while time.time() < until and remote.front()[1] == "PlayerActivity":
        time.sleep(1)
    bench.out_of_player()
    left = kept(name)
    if left and left > 0:
        bench.find(where, f"a place is still kept: {left:.0f} s", area="player")

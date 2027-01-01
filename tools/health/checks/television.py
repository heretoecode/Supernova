"""Check 57: what Android TV itself expects.

The Watch Next row of the home screen follows what is watched: a film left in the middle stands there with its place,
one seen to the end goes. The television's own search finds titles through the app, by voice or typed. Another remote's
play, pause, stop and next reach the player through Android, also with a panel open. And the screensaver comes and goes
over any page without losing it.
"""
import re
import time

import cinema
import page as pages
import remote
from checks import outside, panels
from remote import APP, press, shell

RES = "res/xml/androidtv_searchable_video.xml"


def watch_next():
    """{title: (place in ms, length in ms)} of the app's own cards in Watch Next."""
    said = shell("content query --uri content://android.media.tv/watch_next_program --projection "
                 "package_name:title:last_playback_position_millis:duration_millis", timeout=60)
    found = {}
    for line in said.splitlines():
        row = re.search(r"package_name=([^,]*), title=(.*), last_playback_position_millis=(\w+), duration_millis=(\w+)",
                        line)
        if row and row[1] == APP:
            found[row[2]] = tuple(int(part) if part.isdigit() else 0 for part in row.groups()[2:])
    return found


class Television:
    def __init__(self, bench):
        self.bench = bench

    def next_row(self):
        name, share = "Orchard", 0.5
        if not self.bench.film(name):
            self.bench.skip("Watch Next", "no film plays")
            return
        length = cinema.told().get("of", 0)
        cinema.choose("place", int(length * share))
        time.sleep(8)
        self.bench.out_of_player()
        press("home", pause=25)
        row = watch_next()
        self.bench.measured["in Watch Next"] = len(row)
        self.bench.did("a film left in the middle stands in Watch Next")
        mine = next((at for title, at in row.items() if name in title), None)
        if not row:
            self.bench.skip("the place in Watch Next", "the emulator's home screen asks for no such row")
        elif mine is None:
            self.bench.find("Watch Next", f"{name}, left in the middle, isn't there", area="home-details-search")
        elif abs(mine[0] - length * share) > 20_000:
            self.bench.find("Watch Next", f"it stands at {mine[0]} ms, left at {length * share:.0f}",
                            area="home-details-search")
        remote.open_again()
        time.sleep(3)
        if row and self.bench.film(name):
            cinema.choose("place", int(length * 0.98))
            time.sleep(5)
            self.bench.out_of_player()
            press("home", pause=25)
            self.bench.did("a film seen to its end leaves Watch Next")
            if any(name in title for title in watch_next()):
                self.bench.find("Watch Next", "a film seen to its end still stands there", area="home-details-search")
            remote.open_again()

    def search(self):
        """As the television's own search asks every app, in the words the app declares."""
        told = shell(f"dumpsys package {APP}", timeout=60)
        declared = self.declared()
        provided = re.findall(r"\[([\w.;]*[sS]earch\w*)\]", told)
        self.bench.did("the address the television's search is told")
        self.bench.measured["search address"] = {"told": declared, "provided": provided}
        if provided and not any(declared in one.split(";") for one in provided):
            self.bench.find("The television's own search",
                            f"it is told to ask {declared}, which doesn't exist; the app "
                            f"answers at {', '.join(provided)}", area="home-details-search",
                            evidence={"where": RES + ", android:searchSuggestAuthority"})
        for address in provided:
            for name in address.split(";"):
                for asked in ("orchard", "the", "zzzz", "o''r"):
                    self.bench.did(f"{name} asked for {asked}")
                    said = shell(f"content query --uri 'content://{name}/search_suggest_query/{asked}?limit=20' "
                                 f"--where '?' ", timeout=60)
                    if asked == "orchard" and "rchard" not in said:
                        self.bench.measured.setdefault("no answer to the search", []).append(name + ": " + said[:200])
                    self.bench.alive(f"The television's search for {asked}")
        for action in ("android.media.action.MEDIA_PLAY_FROM_SEARCH", "android.intent.action.SEARCH",
                       "com.google.android.gms.actions.SEARCH_ACTION"):
            self.bench.did(action)
            outside.start(f"-a {action} --es query orchard {APP}")
            time.sleep(6)
            self.bench.walk.started = remote.alive()
            self.bench.alive(action)
            remote.in_front()
            press("back", "back", pause=1)

    @staticmethod
    def declared():
        from pathlib import Path
        text = (Path(__file__).resolve().parents[3] / RES).read_text()
        return re.search(r'searchSuggestAuthority="([^"]*)"', text)[1]

    def other_remotes(self):
        """Keys that come through Android's own session, as from a phone or a speaker."""
        self.bench.home()
        if not self.bench.film():
            self.bench.skip("other remotes", "no film plays")
            return
        for keys, wanted in (("pause", "still"), ("play", "playing"), ("play-pause", "still"),
                             ("play-pause", "playing"),
                             ("headsethook", "still"), ("play", "playing")):
            where = f"Another remote's {keys}"
            self.bench.did(where)
            shell(f"cmd media_session dispatch {keys}")
            time.sleep(2.5)
            now = cinema.told().get("state")
            if now != wanted:
                self.bench.find(where, f"the film is {now}, not {wanted}", area="player")
        before = cinema.told().get("at", 0)
        for keys, sign in (("fast-forward", 1), ("rewind", -1)):
            self.bench.did("Another remote's " + keys)
            shell(f"cmd media_session dispatch {keys}")
            time.sleep(3)
            after = cinema.told().get("at", 0)
            if (after - before) * sign < 0:
                self.bench.find("Another remote's " + keys, f"the film went from {before} to {after} ms", area="player")
            before = after
        press("menu", pause=2)
        shell("cmd media_session dispatch pause")
        time.sleep(2)
        self.bench.did("Another remote's pause, with the panel open")
        if cinema.told().get("state") == "playing":
            self.bench.find("Another remote's pause", "it does nothing while a panel is open", area="player")
        press("back", pause=1)
        shell("cmd media_session dispatch stop")
        time.sleep(4)
        self.bench.did("Another remote's stop")
        if cinema.told().get("state") == "playing":
            self.bench.find("Another remote's stop", "the film plays on", area="player")
        self.bench.alive("Other remotes")
        self.bench.out_of_player()

    def saver(self):
        """The screensaver over each page, and away again: the page and the remote are as they were."""
        shell(f"settings put secure screensaver_enabled 1; settings put secure screensaver_components {panels.DREAM}")
        for place in ("home", "movies", "settings", "search"):
            where = f"The screensaver over {place}"
            self.bench.home()
            self.bench.walk.place(place)
            press("down", "down", pause=0.7)
            before = pages.look()
            self.bench.did(where)
            shell("am start -n com.android.systemui/.Somnambulator")
            time.sleep(8)
            if panels.wakefulness() != "Dreaming":
                self.bench.skip(where, f"Android would not start it: {panels.wakefulness()}")
                continue
            press("right", pause=3)
            if panels.wakefulness() != "Awake":
                press("wake", pause=3)
                self.bench.find(where, "a key doesn't end it", area="settings")
            after = pages.look()
            if remote.front()[0] != APP:
                self.bench.find(where, "the app is no longer in front afterwards", area="settings")
                remote.open_again()
            elif before.focus and (after.focus is None or after.focus.tag != before.focus.tag):
                self.bench.find(where, f"the remote was on {before.focus.name()}, and is on "
                                f"{after.focus.name() if after.focus else 'nothing'}", area="finding the way",
                                key="saver focus")
            self.bench.alive(where)


def run(bench):
    check = Television(bench)
    check.other_remotes()
    check.next_row()
    check.search()
    check.saver()


def rehearsal(folder):
    from unittest import mock
    return [mock.patch.object(outside, "start", lambda what: "")]

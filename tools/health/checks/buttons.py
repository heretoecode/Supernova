"""Check 6: every button of a remote on every element.

On every place, on each kind of thing the remote can stand on: OK, a held OK, Back, Menu, the arrows, play/pause,
fast-forward, rewind, stop, next and previous. Whatever comes of it, the app stays, something is under the remote, no
old or foreign screen opens, a film never starts from a button that isn't for it, and Back leads out again.
"""
import page as pages
import places
import remote
from checks import actions, rapid
from remote import press

KEYS = ["menu", "play", "forward", "rewind", "stop", "next", "previous", "hold ok", "hold down", "hold left", "back"]
#: One of each kind on a page; the same button is not tried again on the next page's top bar.
MOST = 9
#: Play on a title may start it, and a held OK on a button is an OK.
MAY_PLAY = ("play", "hold ok")


def pressed(key):
    if key.startswith("hold "):
        remote.hold(key[5:], pause=1.0)
    else:
        press(key, pause=1.0)


def outcome(key, before, front, page, playing):
    """What is wrong after one button: [(kind, what)]. Pure, for its test."""
    wrong = []
    if front[0] != remote.APP:
        if key not in ("back", "stop") or before[1] != "MainActivityLeanback":
            wrong.append(("left", f"{key} left the app for {front[0] or 'nothing'}"))
        return wrong
    if page.windows and page.focus is None and front[1] != "PlayerActivity":
        wrong.append(("lost", f"after {key} nothing is under the remote"))
    if playing and before[1] != "PlayerActivity" and key not in MAY_PLAY:
        wrong.append(("played", f"{key} started a film"))
    wrong += [("old", f"{key} opened {what}") for what in places.old_screens(page, front)]
    return wrong


class Buttons:
    def __init__(self, bench, place):
        self.bench = bench
        self.place = place
        self.presser = actions.Presser(bench, place)

    def go(self):
        page = self.bench.look()
        for tag, words in self.presser.targets(page)[:MOST]:
            for key in KEYS:
                if not self.presser.onto(tag, words):
                    self.bench.skip(f"{self.place.name} › {words[:40]}", "it had gone when the robot came back to it")
                    break
                self.one(words or tag, key)

    def one(self, words, key):
        where = f"{self.place.name} › {words[:40]}, {key}"
        before = remote.front()
        count = len(pages.look().windows)
        alone = key == "back" and len(rapid.pile()) < 2
        pressed(key)
        page = self.bench.look()
        self.bench.did(where)
        if not self.bench.alive(where):
            self.presser.again()
            return
        front = remote.front()
        for kind, what in outcome(key, before, front, page, remote.playing()[0] == "playing"):
            if kind == "left" and alone:
                # Opened from outside, as from the home screen's own rows, it stands on nothing: Back goes there
                continue
            self.bench.find(f"{self.place.name} › {words[:40]}", what, area="finding the way",
                            key=f"{kind}|{key}|{self.place.name}")
        if places.keyboard_up():
            self.bench.find(where, "Android's own keyboard came up", area="design", key="keyboard|" + key)
        if (front, len(page.windows)) != (before, count):
            self.out(where, before, count)

    def out(self, where, before, count):
        """Whatever a button opened is left with Back; what Back itself left is opened again."""
        if remote.front()[0] != remote.APP or len(pages.look().windows) < count:
            self.presser.again()
            return
        for _ in range(4):
            press("back", pause=1.0)
            now = (remote.front(), len(pages.look().windows))
            if now == (before, count):
                return
            if now[0][0] != remote.APP:
                break
        self.presser.again()


def run(bench):
    places.ready(bench)
    for place in bench.share([place for place in places.all_places() if place.pressed]):
        if not place.go(bench):
            bench.skip(place.name, "it could not be opened")
            continue
        Buttons(bench, place).go()
        places.leave(bench)

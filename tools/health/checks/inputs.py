"""Check 64: other things to press than the remote: a game controller, a USB keyboard, a mouse, the microphone button.

Each is made with Android's own tool for pretend devices, so that the keys come in as from the real thing, plugged in
while the app runs. A controller's cross, A and B must go about like the remote; a keyboard's letters must land in the
search box, Enter must open and Escape go back; a click of the mouse opens what it points at and its wheel scrolls; the
microphone must lead somewhere, and say so when there is nothing to listen with.
"""
import json
import time

import cinema
import page as pages
import places
import remote
from remote import adb, press, shell

KEY, MOVE, ABSOLUTE, SYNC = 1, 2, 3, 0
#: Linux's own numbers for keys.
PAD = {"a": 304, "b": 305, "x": 307, "y": 308, "start": 315, "select": 314}
#: An Xbox 360 controller's cross is no set of keys but two axes, each at -1, 0 or 1.
CROSS = {"up": (17, -1), "down": (17, 1), "left": (16, -1), "right": (16, 1)}
STICKS = {number: 32767 for number in (0, 1, 3, 4)}
XBOX = (1118, 654)
BOARD = {"enter": 28, "escape": 1, "space": 57, "backspace": 14, "tab": 15, "up": 103, "down": 108, "left": 105,
         "right": 106, "o": 24, "r": 19, "c": 46, "h": 35, "a": 30, "d": 32, "f": 33}
MOUSE = {"left": 272, "right": 273}


def controller():
    """A controller as Android has known it for years, with its sticks and its cross. Pure."""
    told = device("controller", PAD)
    axes = {**STICKS, 16: 1, 17: 1}
    told.update(vid=XBOX[0], pid=XBOX[1])
    told["configuration"] = [{"type": 100, "data": [KEY, ABSOLUTE]}, {"type": 101, "data": sorted(PAD.values())},
                             {"type": 103, "data": sorted(axes)}]
    told["abs_info"] = [{"code": number, "info": {"value": 0, "minimum": -most, "maximum": most, "fuzz": 0, "flat": 0,
                                                  "resolution": 0}} for number, most in sorted(axes.items())]
    return told


def on_pad(name, apart=350):
    """A button, or the cross pushed one way and let go. Pure."""
    if name in PAD:
        return pressing([PAD[name]], apart)
    axis, way = CROSS[name]
    return [{"id": 1, "command": "inject", "events": [ABSOLUTE, axis, way, SYNC, 0, 0]},
            {"id": 1, "command": "delay", "duration": 60},
            {"id": 1, "command": "inject", "events": [ABSOLUTE, axis, 0, SYNC, 0, 0]},
            {"id": 1, "command": "delay", "duration": apart}]


def device(called, keys, moves=(), product=1):
    """What Android's uinput tool is told of a pretend device. Pure."""
    told = [{"type": 100, "data": [KEY, MOVE] if moves else [KEY]}, {"type": 101, "data": sorted(keys.values())}]
    if moves:
        told.append({"type": 102, "data": list(moves)})
    return {"id": 1, "command": "register", "name": "Pretend " + called, "vid": 4660, "pid": 22136 + product,
            "bus": "usb", "configuration": told}


def pressing(codes, apart=350):
    """Each key down and up again. Pure."""
    steps = []
    for code in codes:
        steps += [{"id": 1, "command": "inject", "events": [KEY, code, 1, SYNC, 0, 0]},
                  {"id": 1, "command": "delay", "duration": 60},
                  {"id": 1, "command": "inject", "events": [KEY, code, 0, SYNC, 0, 0]},
                  {"id": 1, "command": "delay", "duration": apart}]
    return steps


class Inputs:
    def __init__(self, bench):
        self.bench = bench

    def use(self, what, steps):
        """Plugs the device in, does the steps, and takes it out again."""
        lines = [what, {"id": 1, "command": "delay", "duration": 4000}, *steps,
                 {"id": 1, "command": "delay", "duration": 700}]
        file = self.bench.folder / "device.json"
        file.write_text("\n".join(json.dumps(line) for line in lines) + "\n")
        adb("push", file, "/data/local/tmp/device.json")
        shell("(sleep 4; dumpsys input > /data/local/tmp/inputs.txt; cat /proc/bus/input/devices > "
              "/data/local/tmp/kernel.txt) > /dev/null 2>&1 &")
        said = shell("uinput /data/local/tmp/device.json 2>&1", timeout=90)
        remote.trail.append("[" + what["name"] + "]")
        if "not found" in said or "rror" in said:
            self.bench.measured["uinput says"] = said[:300]
            return False
        time.sleep(1)
        return True

    def pad(self, *names):
        return self.use(controller(), [step for name in names for step in on_pad(name)])

    def known(self):
        """What Android made of the pretend device while it was plugged in: as evidence."""
        lines = shell("cat /data/local/tmp/inputs.txt").split("\n")
        about = [number for number, line in enumerate(lines) if "Pretend" in line]
        return ["\n".join(lines[number:number + 14]) for number in about[:4]]

    def board(self, *names):
        return self.use(device("keyboard", BOARD, product=2), pressing([BOARD[name] for name in names], 150))

    def controller(self):
        self.bench.home()
        self.bench.did("a controller's cross")
        before = pages.look().focus
        if not self.pad("down", "down"):
            self.bench.skip("a game controller", "this Android has no tool for pretend devices")
            return
        known = self.known()
        self.bench.measured["what Android made of the controller"] = known
        if not known:
            self.bench.measured["what the kernel and Android's log say"] = [
                shell("grep -A8 Pretend /data/local/tmp/kernel.txt")[:800],
                adb("logcat", "-d", "-s", "EventHub", "InputReader", "Uinput", timeout=60)[-1500:]]
            # Nothing was plugged in as far as Android knows, so nothing of it can come to the app
            self.bench.skip("a game controller", "this Android doesn't take in the pretend one; a keyboard it does")
            return
        after = pages.look().focus
        if after is None or before is not None and after.box == before.box:
            self.bench.find("A game controller", "its cross doesn't move the focus", area="finding the way",
                            evidence={"what Android made of it": known})
        press("down", pause=1)
        self.bench.home()
        remote.ask("open", words="Orchard")
        time.sleep(5)
        self.bench.did("a controller's A")
        self.pad("a")
        if not cinema.started(20):
            self.bench.find("A game controller", f"A on Play doesn't start the film; {remote.front()[1]} is in front",
                            area="player")
            self.bench.film()
        for name, does in (("a", "opens or shows the controls"), ("right", "goes forward"), ("x", "nothing harmful"),
                           ("y", "nothing harmful"), ("start", "nothing harmful")):
            self.bench.did(f"a controller's {name} in the player")
            self.pad(name)
            if not self.bench.alive(f"A controller's {name} in the player ({does})"):
                return
        self.bench.did("a controller's B")
        for _ in range(4):
            if remote.front()[1] != "PlayerActivity":
                break
            self.pad("b")
        if remote.front()[1] == "PlayerActivity":
            self.bench.find("A game controller", "B doesn't leave the player", area="player")
        self.bench.out_of_player()

    def keyboard(self):
        self.bench.home()
        self.bench.walk.place("search")
        self.bench.did("typing on a USB keyboard in Search")
        if not self.board("o", "r", "c", "h"):
            self.bench.skip("a USB keyboard", "this Android has no tool for pretend devices")
            return
        time.sleep(4)
        said = " | ".join(pages.look().texts()).lower()
        if "orch" not in said:
            self.bench.find("A USB keyboard", "its letters don't land in the search box: " + said[:160],
                            area="home-details-search")
        self.bench.did("Backspace on a USB keyboard")
        self.board("backspace")
        if "orch" in " | ".join(pages.look().texts()).lower() and "orchard" not in said:
            self.bench.find("A USB keyboard", "Backspace doesn't take the last letter away", area="home-details-search")
        self.bench.did("Escape on a USB keyboard")
        self.bench.home()
        remote.ask("open", words="Orchard")
        time.sleep(5)
        here = pages.look().texts()
        self.board("escape")
        time.sleep(2)
        if pages.look().texts() == here:
            self.bench.find("A USB keyboard", "Escape doesn't go back from Details", area="finding the way")
        self.bench.home()
        remote.ask("open", words="Orchard")
        time.sleep(5)
        self.bench.did("Enter on a USB keyboard")
        self.board("enter")
        if not cinema.started(20):
            self.bench.find("A USB keyboard", "Enter on Play doesn't start the film", area="player")
        else:
            self.bench.did("Space in the player")
            self.board("space")
            if cinema.told().get("state") == "playing":
                self.bench.find("A USB keyboard", "the space bar doesn't pause the film", area="player")
        self.bench.out_of_player()
        self.bench.alive("A USB keyboard")

    def mouse(self):
        """Android's own pointer: no device is needed to click at a place."""
        self.bench.home()
        self.bench.walk.place("movies")
        page = self.bench.look()
        cards = [view for view in page.shown()
                 if view.focusable and view.whole() and view.width > 200 and view.top > 200]
        if not cards:
            self.bench.skip("a mouse", "no card stands on Movies")
            return
        card = cards[-1]
        x, y = map(round, card.middle)
        for source in ("mouse", "touchscreen"):
            where = f"A click with a {source}"
            self.bench.did(where)
            shell(f"input {source} tap {x} {y}")
            time.sleep(4)
            if not self.bench.alive(where):
                return
            if pages.look().texts() == page.texts():
                shell(f"input {source} tap {x} {y}")
                time.sleep(4)
                twice = pages.look().texts() != page.texts()
                self.bench.measured[where] = "opens at the second click" if twice else "does nothing"
                if not twice and source == "mouse":
                    self.bench.find(where, f"a click on {card.name()} doesn't open it", area="finding the way")
            places.leave(self.bench)
            self.bench.walk.place("movies")
        wheel = device("mouse", MOUSE, (0, 1, 8), 3)
        self.bench.did("the wheel of a mouse")
        self.use(wheel, [step for _ in range(6) for step in (
            {"id": 1, "command": "inject", "events": [MOVE, 0, 5, MOVE, 8, -1, SYNC, 0, 0]},
            {"id": 1, "command": "delay", "duration": 200})])
        if self.bench.alive("The wheel of a mouse"):
            press("down", "up", pause=0.8)
            if pages.look().focus is None:
                self.bench.find("A mouse", "after its wheel nothing is under the remote", area="finding the way")
        if self.bench.film():
            shell("input mouse tap 960 540")
            self.bench.did("a click while a film plays")
            time.sleep(2)
            self.bench.alive("A click while a film plays")
        self.bench.out_of_player()

    def microphone(self):
        """The button for speaking, on every page, in the player, and the app's own key for it."""
        for key in ("search", "assist", "voice_assist"):
            for place in ("home", "search"):
                where = f"The {key.replace('_', ' ')} button on {place}"
                self.bench.home()
                self.bench.walk.place(place)
                self.bench.did(where)
                shell("input keyevent KEYCODE_" + key.upper())
                time.sleep(3)
                self.bench.alive(where)
                if remote.front()[0] != remote.APP:
                    press("back", pause=2)
                    remote.open_again()
        self.bench.home()
        self.bench.walk.place("search")
        if pages.reach("semantic:keyboard:Voice", limit=30) is None:
            self.bench.skip("the microphone key", "it was not reached on the keyboard")
            return
        self.bench.did("the microphone key")
        before = pages.look().texts()
        press("ok", pause=3)
        if not self.bench.alive("The microphone key"):
            return
        if pages.look().texts() == before and remote.front()[0] == remote.APP:
            self.bench.find("The microphone key",
                            "it does nothing and says nothing where there is nothing to listen with",
                            area="home-details-search")
        press("back", "back", pause=1)


def run(bench):
    check = Inputs(bench)
    check.controller()
    check.keyboard()
    check.mouse()
    check.microphone()

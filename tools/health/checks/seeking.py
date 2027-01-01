"""Check 19: seeking.

A forty-minute film with eight chapters. Left and Right pressed once, in runs that grow (10 s, then 30, 60 and 120),
both ways at once, against the start and against the end; chapters by the strip under the bar; jumps all over the film,
one on top of another; and the same over a slow line, while the film still waits for its data. After each the player
must stand where it was sent, and go on playing.
"""
import time

import cinema
import media
import page as pages
import poor
import remote
import servers
from remote import focus, press

LENGTH = 2400
CHAPTERS = 8
#: How far from where it belongs it may stand, in s: a key frame's worth, and the time the asking takes.
NEAR = 4.0
#: A seek on a file of its own that takes longer than this is slow, in s.
SLOW = 6.0


def steps(presses):
    """How far a run of quick presses goes, in s: the app's own rule (PreviewSeekPolicy). Pure."""
    return sum(10 if n <= 3 else 30 if n <= 6 else 60 if n <= 9 else 120 for n in range(1, presses + 1))


def at():
    now = cinema.told()
    return now.get("at", -1000) / 1000 if now.get("state") == "playing" else None


def playing_on(limit=25):
    """(its place once it plays and moves again, how long that took), or (None, limit)."""
    began = time.time()
    while time.time() - began < limit:
        first = at()
        if first is not None:
            time.sleep(0.8)
            second = at()
            if second is not None and second > first:
                return second, time.time() - began
        time.sleep(0.3)
    return None, limit


class Seeking:
    def __init__(self, bench):
        self.bench = bench
        self.took = []

    def sent(self, where, wanted, slow=SLOW):
        """The film plays on from the wanted second."""
        self.bench.did(where)
        now, took = playing_on()
        self.took.append(round(took, 1))
        if now is None:
            told = cinema.told()
            self.bench.find(where, f"it didn't play on in 25 s: {told.get('state')} {told.get('error') or ''}",
                            area="player", key="stuck|" + where, serious=True)
            self.bench.alive(where)
            cinema.close(self.bench)
            cinema.play(self.film)
            return False
        if not wanted - NEAR <= now <= wanted + NEAR + took:
            self.bench.find(where, f"it stands at {now:.0f} s; it belongs at {wanted:.0f} s", area="player",
                            key="elsewhere|" + where)
        if took > slow:
            self.bench.find(where, f"it took {took:.0f} s to play on", area="player", key="slow|" + where)
        return True

    def place(self, second):
        cinema.choose("place", second * 1000)
        now, _ = playing_on()
        return now if now is not None else second

    def presses(self):
        for key, way in (("right", 1), ("left", -1), ("forward", 1), ("rewind", -1)):
            for times in (1, 3, 6, 10):
                began = self.place(1200)
                time.sleep(cinema.CONTROLS)
                asked = time.time()
                before = at() or began
                press(*[key] * times, pause=0.15)
                passed = time.time() - asked
                self.sent(f"{key} pressed {times}×", before + way * steps(times) + passed * (times == 1))

    def unhurried(self):
        """The same key again and again at a person's pace, with the controls up since the first press."""
        for key, way in (("right", 1), ("left", -1)):
            began = self.place(1200)
            time.sleep(cinema.CONTROLS)
            went = []
            for number in range(4):
                where = f"{key}, press number {number + 1}, a second and a half after the one before"
                before, asked = at() or began, time.time()
                under = focus()
                press(key, pause=1.5)
                now, _ = playing_on()
                self.bench.did(where)
                if now is None:
                    self.bench.find(where, "the film doesn't play on", area="player", key="unhurried stuck")
                    self.goes()
                    break
                moved = now - before - (time.time() - asked)
                went.append({"on": under, "moved, s": round(moved)})
                if not 4 <= moved * way <= 34:
                    self.bench.find(where, f"the film moves {moved:.0f} s; the rule is 10 s, and 30 s at most by the "
                                    f"fourth press. The remote was on {under}", area="player", serious=True,
                                    key="unhurried|" + key, evidence={"each press": went})
            self.bench.measured[f"{key}, press after press"] = went

    def goes(self):
        """The film is brought to play if anything left it paused."""
        if cinema.told().get("state") == "still":
            press("play", pause=1.5)

    def edges(self):
        self.place(5)
        press(*["left"] * 5, pause=0.15)
        self.sent("Left against the start", 0)
        self.place(LENGTH - 60)
        press(*["right"] * 8, pause=0.15)
        where = "Right against the end"
        self.bench.did(where)
        time.sleep(12)
        if remote.front()[1] == "PlayerActivity" and cinema.told().get("state") != "playing":
            told = cinema.told()
            self.bench.find(where, f"it neither plays nor ends: {told.get('state')} at {told.get('at')}", area="player")
        self.bench.alive(where)
        if remote.front()[1] != "PlayerActivity":
            cinema.play(self.film)

    def wild(self):
        """Forty presses with no plan to them, then peace: the film plays on from wherever it is."""
        self.place(1000)
        keys = [self.bench.chance.choice(["left", "right", "right", "forward", "rewind", "ok"]) for _ in range(40)]
        press(*keys, pause=0.08)
        time.sleep(3)
        if cinema.told().get("state") == "still":
            press("play", pause=1)
        now, _ = playing_on()
        self.sent("forty presses one on top of another", now if now is not None else 1000)

    def jumps(self):
        for number in range(24):
            second = self.bench.chance.randrange(5, LENGTH - 60)
            cinema.choose("place", second * 1000)
            self.sent(f"a jump, number {number + 1}", second)
        for second in (300, 2100, 900, 1500, 60):
            cinema.choose("place", second * 1000)
        self.sent("five jumps at once", 60)

    def chapters(self):
        """By the strip: Down, along to the third card, OK."""
        self.place(20)
        press("down", pause=1)
        if not focus().startswith("player.strip"):
            press("down", pause=1)
        self.bench.did("Chapters")
        if not focus().startswith("player.strip"):
            self.bench.find("The player › Chapters", f"Down doesn't reach the tab; the remote is on {focus()}",
                            area="player")
            return
        press("down", pause=1)
        press("right", "right", pause=0.6)
        press("ok", pause=1)
        self.sent("the third chapter's card", 2 * LENGTH / CHAPTERS)
        press("back", pause=1)
        if remote.front()[1] != "PlayerActivity":
            cinema.play(self.film)

    def afterwards(self, where):
        """Several jumps were asked for while nothing came: once the line is good, the film plays on from the last."""
        self.bench.did(where)
        seen, began = [], time.time()
        while time.time() - began < 120:
            now = cinema.told()
            seen.append({"s": round(time.time() - began), "state": now.get("state"), "at": now.get("at"),
                         "ring": remote.words()[1] > 0})
            if now.get("state") == "playing" and len(seen) > 1 and now.get("at", 0) > (seen[-2]["at"] or 0) > 0:
                break
            time.sleep(3)
        took = seen[-1]["s"]
        self.bench.measured.setdefault("s until it plays on", {})[where] = took
        if took > 15:
            self.bench.find(where, f"it plays on after {took} s" if took < 117 else "after two minutes it still waits",
                            area="player", serious=took >= 117,
                            evidence={"every few seconds": seen[:45], "log": cinema.player_log(80)})
        waited = [one for one in seen[1:] if one["state"] != "playing"]
        if len(waited) > 2 and not any(one["ring"] for one in waited):
            self.bench.find(where, "it waits and no ring is shown", area="player", key="no ring|" + where)

    def over_a_slow_line(self, file):
        """The same while its data is still on the way."""
        machine = servers.Machine(self.bench.folder / "server")
        try:
            for kind in ("sftp", "smb"):
                film = f"Seeking by {kind.upper()}"
                for old in machine.folder.glob("Seeking by*"):
                    old.unlink()
                (machine.folder / (film + ".mkv")).write_bytes(file.read_bytes())
                machine.permit()
                machine.join(kind)
                self.bench.home()
                if not poor.found(film, 180):
                    self.bench.skip(f"seeking over {kind.upper()}", "its film never came into the library")
                    continue
                time.sleep(4)
                # A film that nobody knows has Fix match for its first button
                pages.reach(r"(Play|Resume)\b.*", limit=8, searching="right")
                press("ok", pause=2)
                if not cinema.started(40):
                    self.bench.find(f"Seeking over {kind.upper()}", "the film never starts", area="player",
                                    evidence={"on the page": remote.words()[0][:25]})
                    self.bench.out_of_player()
                    continue
                line = machine.lines[kind]
                line.speed = 60_000
                for second in (1800, 400):
                    cinema.choose("place", second * 1000)
                press(*["right"] * 3, pause=0.15)
                time.sleep(4)
                line.speed = 0
                self.afterwards(f"Jumps over a slow {kind.upper()} line, which is good again")
                self.bench.out_of_player()
        finally:
            machine.close()


def self_plays(seeking):
    """Each part starts with the film playing, in front."""
    if remote.front()[1] != "PlayerActivity":
        cinema.play(seeking.film)
    seeking.goes()


def run(bench):
    folder = bench.folder / "films"
    folder.mkdir(exist_ok=True)
    file = media.quiet_film(folder, "Seeking.mkv", LENGTH, chapters=CHAPTERS, size=(640, 360))
    media.push(file)
    seeking = Seeking(bench)
    seeking.film = file.name
    try:
        if not cinema.play(file.name):
            bench.find("Seeking", "the film never starts", area="player")
            return
        for part in (seeking.unhurried, seeking.presses, seeking.edges, seeking.chapters, seeking.jumps, seeking.wild):
            self_plays(seeking)
            part()
            if not bench.alive("Seeking") or remote.front()[1] != "PlayerActivity":
                cinema.play(file.name)
        cinema.close(bench)
        seeking.over_a_slow_line(file)
        bench.measured["seeks took, s"] = seeking.took
    finally:
        media.clear()


def rehearsal(folder):
    from unittest import mock
    return [mock.patch.object(media, "ffmpeg", lambda *parts, **more: parts[-1].write_bytes(b"film")),
            mock.patch.object(poor, "found", lambda *_: True)]

"""Check 65: something else wants to be heard.

While a film plays another app asks Android for the sound, as the Assistant, an alarm or a music app would: for a
moment, only a little quieter, or for good; twice running, while the film is paused, and while a panel is open. The film
must make way and, after a moment's interruption, come back where it was; after one for good it waits to be asked; and a
film the viewer paused never starts because someone else has finished talking. Notifications must not disturb it at all.
"""
import time

import cinema
import remote
from remote import ask, press, shell


class Interruptions:
    def __init__(self, bench):
        self.bench = bench

    def sound(self, how):
        """Another app's wish to be heard; "over" when it has done."""
        remote.trail.append(f"[the sound wanted: {how}]")
        return ask("sound", how=how)

    def state(self):
        now = cinema.told()
        return now.get("state"), now.get("at", 0)

    def ready(self):
        if remote.front()[1] != "PlayerActivity" and not self.bench.film():
            return False
        if self.state()[0] != "playing":
            press("play", pause=2)
        if self.state()[1] > 25_000:
            cinema.choose("place", 2_000)
            time.sleep(2)
        return self.state()[0] == "playing"

    def moment(self, called="for a moment", seconds=5, panel=False):
        """It makes way, and comes back by itself where it was."""
        where = f"The sound wanted {called}" + (", with a panel open" if panel else "")
        if not self.ready():
            self.bench.skip(where, "no film plays")
            return
        if panel:
            press("menu", pause=1.5)
        self.bench.did(where)
        began = self.state()[1]
        if not self.sound("for a moment").get("given"):
            self.bench.skip(where, "Android didn't give it the sound")
            return
        time.sleep(1.5)
        during = self.state()
        time.sleep(seconds)
        later = self.state()
        if later[0] == "playing" and later[1] > during[1] + 1000:
            self.bench.find(where, "the film plays on through it", area="player", key="sound|moment")
        self.sound("over")
        time.sleep(4)
        after = self.state()
        if after[0] != "playing":
            self.bench.find(where, "the film doesn't come back by itself afterwards", area="player", key="sound|back")
        elif after[1] < began - 1000 or after[1] > began + (seconds + 12) * 1000:
            self.bench.find(where, f"it comes back at {after[1]} ms, and was at {began}", area="player")
        if panel:
            press("back", pause=1)
        self.bench.alive(where)

    def quieter(self):
        where = "The sound wanted a little quieter"
        if not self.ready():
            return
        self.bench.did(where)
        self.sound("quieter")
        time.sleep(3)
        self.bench.measured["while another speaks quietly the film is"] = self.state()[0]
        self.sound("over")
        time.sleep(3)
        if self.state()[0] != "playing":
            self.bench.find(where, "the film stays still afterwards", area="player", key="sound|back")
        self.bench.alive(where)

    def for_good(self):
        where = "The sound wanted for good"
        if not self.ready():
            return
        self.bench.did(where)
        self.sound("for good")
        time.sleep(3)
        if self.state()[0] == "playing":
            self.bench.find(where, "the film plays on together with the other app", area="player", key="sound|good")
        place = self.state()[1]
        self.sound("over")
        time.sleep(5)
        if self.state()[0] == "playing" and self.state()[1] > place + 1500:
            self.bench.measured["after losing the sound for good"] = "the film starts again by itself"
        else:
            press("play", pause=3)
            if self.state()[0] != "playing":
                self.bench.find(where, "Play doesn't bring the film back afterwards", area="player", serious=True)
        self.bench.alive(where)

    def paused(self):
        where = "The sound wanted while the film is paused"
        if not self.ready():
            return
        press("play", pause=2)
        self.bench.did(where)
        place = self.state()[1]
        self.sound("for a moment")
        time.sleep(3)
        self.sound("over")
        time.sleep(4)
        if self.state()[0] == "playing" or self.state()[1] > place + 1500:
            self.bench.find(where, "the film the viewer paused starts by itself", area="player", key="sound|paused")
        self.bench.alive(where)

    def other_film(self):
        """The Assistant in front of the film, and back."""
        where = "The Assistant over a film"
        if not self.ready():
            return
        self.bench.did(where)
        shell("am start -a android.settings.SETTINGS")
        time.sleep(4)
        # A television's Settings stand beside the film, which may well go on
        self.bench.measured["with the television's Settings beside it the film is"] = cinema.told().get("state")
        press("back", pause=3)
        if remote.front()[0] != remote.APP:
            remote.recent()
            time.sleep(3)
        if remote.front()[1] != "PlayerActivity":
            self.bench.find(where, f"{remote.front()[1]} is in front afterwards, not the film", area="player")
        self.bench.alive(where)

    def notices(self):
        where = "Notifications while a film plays"
        if not self.ready():
            return
        self.bench.did(where)
        before = self.state()[1]
        for number in range(4):
            shell(f"cmd notification post -t Kettle kettle{number} 'The kettle has boiled'")
            time.sleep(1.5)
        after = self.state()
        if after[0] != "playing" or after[1] <= before:
            self.bench.find(where, f"the film is {after[0]} after them", area="player")
        if remote.front()[1] != "PlayerActivity":
            self.bench.find(where, "the film is no longer in front", area="player")
        self.bench.alive(where)


def run(bench):
    check = Interruptions(bench)
    try:
        check.moment()
        check.moment("for a moment, again", 1)
        check.moment("for half a minute", 30)
        check.moment(panel=True)
        check.quieter()
        check.paused()
        check.for_good()
        check.other_film()
        check.notices()
    finally:
        check.sound("over")
        bench.out_of_player()

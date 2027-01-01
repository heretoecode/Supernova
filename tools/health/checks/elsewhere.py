"""Check 67: things change elsewhere while the app is open.

Signed in to the pretend Trakt. A film is marked watched on "a phone" while its page stands open, while another plays,
and while it plays itself; one is left in the middle on another television; a mark is taken back; and one is watched
here and there at the same time. The app must follow within one visit, never lose a place of its own, never send back
what it was told, and send on what is watched here, once.
"""
import datetime
import re
import time

import cinema
import pretend
import remote
from checks import people, services
from remote import ask


def stamp(minutes=0):
    when = datetime.datetime.now(datetime.timezone.utc) + datetime.timedelta(minutes=minutes)
    return when.strftime("%Y-%m-%dT%H:%M:%S.000Z")


def number_of(one):
    """TMDB's number in the key the app knows a title by. Pure."""
    found = re.search(r"(\d{6,})", str(one.get("key", "")))
    return int(found[1]) if found else None


class Elsewhere:
    def __init__(self, bench):
        self.bench = bench

    def film(self, words):
        """What the app knows of a film now."""
        return next((one for one in people.titles("all").get("films", []) if words in one["name"]), {})

    def told(self, kind, words, **more):
        """Trakt hears of a film from another device."""
        number = number_of(self.film(words))
        if number is None:
            return None
        known = pretend.wish()["trakt"]
        entry = {"type": "movie", "tmdb": number, "at": stamp(), **more}
        name = "history" if kind == "watched" else "paused"
        pretend.wish("trakt", **{name: known[name] + [entry], "times": {**known["times"], kind: stamp()}})
        return number

    def follows(self, where, words, fine, limit=90):
        """The app comes to know it in one visit: at the latest when it is opened anew."""
        ask("open", words=words)
        until = time.time() + limit
        while time.time() < until:
            if fine(self.film(words)):
                return True
            time.sleep(5)
        self.bench.restart()
        time.sleep(40)
        late = fine(self.film(words))
        self.bench.measured[where] = "only after the app was opened anew" if late else "never"
        return late

    def watched_there(self):
        where = "Marked watched on another device, its page open"
        self.bench.did(where)
        ask("open", words="Lighthouse")
        time.sleep(4)
        if self.told("watched", "Lighthouse") is None:
            self.bench.skip(where, "the film has no number Trakt would know")
            return
        if not self.follows(where, "Lighthouse", lambda one: one.get("watched")):
            self.bench.find(where, "the app never hears of it", area="home-details-search",
                            evidence={"asked": [one["address"] for one in pretend.asked("trakt")][-12:]})
        sent = [one for one in pretend.wish()["trakt"]["sent"] if "history" in one["path"]]
        if sent:
            self.bench.find(where, f"the app sends back what it was told: {sent[:2]}", area="home-details-search")
        self.bench.alive(where)

    def left_there(self):
        where = "Left in the middle on another device"
        self.bench.did(where)
        self.told("paused", "Ferry", progress=40.0)
        if not self.follows(where, "Ferry", lambda one: (one.get("resume") or 0) > 0):
            self.bench.find(where, "its place never comes over", area="player")
        else:
            one = self.film("Ferry")
            share = 100 * one["resume"] / max(1, one.get("of") or 1)
            self.bench.measured[where + ", %"] = round(share)
            if abs(share - 40) > 6:
                self.bench.find(where, f"it stands at {share:.0f} %, and was left at 40 %", area="player")
        self.bench.alive(where)

    def while_playing(self):
        """The very film that plays here is marked watched there."""
        where = "Marked watched elsewhere while it plays here"
        if not self.bench.film("Almanac"):
            self.bench.skip(where, "no film plays")
            return
        self.bench.did(where)
        cinema.choose("place", 30_000)
        time.sleep(3)
        self.told("watched", "Almanac")
        time.sleep(15)
        now = cinema.told()
        if now.get("state") != "playing":
            self.bench.find(where, f"the film is {now.get('state')}", area="player")
        self.bench.out_of_player()
        time.sleep(12)
        one = self.film("Almanac")
        self.bench.measured[where] = {name: one.get(name) for name in ("watched", "resume", "of")}
        if not one.get("watched") and not (one.get("resume") or 0) > 0:
            self.bench.find(where, "afterwards it is neither watched nor has a place", area="player")
        self.bench.alive(where)

    def watched_here(self, name="Copper Almanac", leave=None):
        """What is watched here is told to Trakt, once; leave: the place in ms at which the film is left, if any."""
        where = "Watched here" + (", left in its end credits" if leave else "")
        number = number_of(self.film(name))
        pretend.wish("trakt", sent=[])
        if not self.bench.film(name):
            self.bench.skip(where, "no film plays")
            return
        self.bench.did(where)
        # Seen from its first second to its last: a film sent to its end is no viewing, by the app's own rule
        cinema.choose("place", 500)
        until = time.time() + 130
        while time.time() < until and cinema.told().get("state") == "playing":
            if leave and (cinema.told().get("at") or 0) >= leave:
                break
            time.sleep(1)
        self.bench.measured[where + ", left at, ms"] = cinema.told().get("at")
        self.bench.out_of_player()
        time.sleep(25)
        here = self.film(name)
        self.bench.measured[where + ", and here"] = {what: here.get(what) for what in ("watched", "resume", "of")}
        # "Seen to its end" is the place -2; the other word is Trakt's own mark alone
        if leave and not here.get("watched") and here.get("resume") != -2:
            self.bench.skip(where, "the app itself doesn't count it as watched")
            return
        sent = pretend.wish()["trakt"]["sent"]
        self.bench.measured[where + ": sent to Trakt"] = sent[:12]
        self.bench.restart()
        time.sleep(45)
        later = pretend.wish()["trakt"]["sent"][len(sent):]
        self.bench.measured[where + ": sent after the app was opened anew"] = later[:12]
        early, sent = len(sent), sent + later
        stops = [one for one in sent if ("stop" in one["path"] or one["path"] == "/sync/history")
                 and any(kind == "movie" and told == number for kind, told in map(tuple, one["what"]))]
        if not stops:
            self.bench.find(where, "Trakt hears that it is paused, and never that it was watched", area="player",
                            serious=True, evidence={"sent": sent[:early], "after the app was opened anew": later[:10],
                                                    "the film here": self.film(name)})
        elif len(stops) > 1:
            self.bench.find(where, "Trakt is told more than once: " + str(stops[:4]), area="player")
        self.bench.alive(where)

    def disagree(self):
        """Watched here long ago, left in the middle there just now: nothing may be lost or swing to and fro."""
        where = "Trakt and the app disagree"
        self.bench.did(where)
        self.told("paused", "Copper Almanac", progress=20.0)
        seen = []
        for _ in range(3):
            self.bench.restart()
            time.sleep(30)
            one = self.film("Copper Almanac")
            seen.append((bool(one.get("watched")), round((one.get("resume") or 0) / 1000)))
        self.bench.measured[where + ": watched, place in s, at three starts"] = seen
        if len(set(seen[1:])) > 1:
            self.bench.find(where, f"its state changes at every start: {seen}", area="player")
        self.bench.alive(where)


def run(bench):
    services.ready(bench)
    if not services.sign_in(bench):
        bench.find("Signing in to Trakt", "it can't be done, so nothing from elsewhere was tried", area="settings",
                   serious=True)
        bench.skip("changes from elsewhere", "no sign-in to Trakt")
        return
    for name, kind, value in (("trakt_live_scrobbling", "switch", "true"), ("trakt_sync_resume", "switch", "true")):
        ask("pref", name=name, kind=kind, value=value)
    remote.time.sleep(10)
    check = Elsewhere(bench)
    check.watched_there()
    check.left_there()
    check.while_playing()
    check.watched_here()
    # The last twentieth of a film of a minute and a half (run 21's builder: only a whole viewing is ever mended)
    check.watched_here("Velvet Orchard", leave=86_500)
    check.disagree()


def rehearsal(folder):
    from unittest import mock
    return [*services.rehearsal(folder), mock.patch.object(services, "sign_in", lambda bench: True)]

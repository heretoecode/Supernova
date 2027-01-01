"""Check 28: watched state.

A film stopped a tenth in, half way, near its end and in its last moments: what the library says of it each time, and
what its menu offers (RULES: not started → Mark as watched; started → both; watched → Reset watch status). The same by
the menu alone; for an episode, and what its show counts; and for two people, who must not share any of it. What Trakt
says against it is tried in check 67, with a pretend Trakt.
"""
import time

import cinema
import page as pages
import remote
import walk as walking
from remote import ask, press

FILM = "The Copper Orchard"
SHOW = "Kettle and Quill"
#: The app's own mark for a film seen to its end, in place of where it was left (PlayerActivity.LAST_POSITION_END).
AT_THE_END = -2
MARK, RESET = "Mark as watched", "Reset watch status"
#: (where it is stopped, as a part of the film; what the library must say; what its menu must offer)
STOPS = [(0.1, "started", {MARK, RESET}), (0.5, "started", {MARK, RESET}), (0.9, "started", {MARK, RESET}),
         (0.975, "watched", {RESET})]


def entry(name, kind="films"):
    told = remote.from_app("titles", "health-titles.json")
    return next((one for one in told.get(kind, []) if one["name"] == name), {})


def state(one):
    """Pure."""
    if one.get("watched") or one.get("resume") == AT_THE_END:
        return "watched"
    return "started" if one.get("resume", 0) > 0 else "not started"


def becomes(bench, wanted, asked, limit=25):
    """
    What is asked about, as soon as it is the wanted. The library is read afresh when one of its own pages is in front,
    so the remote goes there first; what is still wrong then is what the owner would see too.
    """
    bench.home()
    bench.walk.place("movies")
    until = time.time() + limit
    while True:
        now = asked()
        if now == wanted or time.time() > until:
            return now
        time.sleep(2)


class Watched:
    def __init__(self, bench):
        self.bench = bench

    def offered(self, name=FILM):
        """What Details › More offers about watching; the menu is left open."""
        self.bench.home()
        if not walking.opened(name) or pages.reach(r"More.*", limit=20) is None:
            return None
        press("ok", pause=1.5)
        return {words for words in (MARK, RESET) if any(words in text for text in pages.look().texts())}

    def takes(self, words):
        if pages.reach(lambda view: view.focusable and words in view.says_all(), limit=24) is None:
            return False
        press("ok", pause=2.5)
        return True

    def must_be(self, where, wanted, menu):
        now = becomes(self.bench, wanted, lambda: state(entry(FILM)))
        if now != wanted:
            self.bench.find(where, f"the library says {now}; it should be {wanted}", area="library", serious=True,
                            key=f"state|{wanted}|{now}")
        offered = self.offered()
        if offered is None:
            self.bench.find(where, "its More menu was not reached", area="finding the way")
        elif offered != menu:
            self.bench.find(where, f"its menu offers {sorted(offered)}; it should offer {sorted(menu)}",
                            area="home-details-search", key=f"menu|{wanted}")
        press("back", "back", pause=1)

    def stopped(self):
        for part, wanted, menu in STOPS:
            where = f"Stopped at {part:.1%} of the film"
            self.bench.did(where)
            if not self.bench.film(FILM):
                self.bench.find(where, "the film doesn't play", area="player")
                return
            whole = cinema.told().get("of", 90_000)
            press("play", pause=1)
            cinema.choose("place", int(whole * part))
            time.sleep(4)
            self.bench.out_of_player()
            time.sleep(4)
            self.must_be(where, wanted, menu)
            if wanted == "watched":
                self.by_menu(RESET, "not started", {MARK})

    def by_menu(self, words, wanted, menu):
        where = f"{words}, from the menu"
        self.bench.did(where)
        if self.offered() is None or not self.takes(words):
            self.bench.find(where, "it was not reached", area="finding the way")
            return
        self.bench.alive(where)
        self.must_be(where, wanted, menu)

    def episodes(self):
        """What a show says of its episodes follows each of them."""
        where = f"{SHOW}, an episode watched"
        self.bench.did(where)
        before = entry(SHOW, "shows").get("watched_episodes")
        remote.ask("open", words=f"{SHOW} S01E02")
        time.sleep(6)
        if pages.reach(r"More.*", limit=20) is None:
            self.bench.find(where, "its More menu was not reached", area="finding the way")
            return
        press("ok", pause=1.5)
        if not self.takes(MARK):
            self.bench.skip(where, "the episode's menu doesn't offer it; the season's page is in check 2")
            return
        after = becomes(self.bench, (before or 0) + 1, lambda: entry(SHOW, "shows").get("watched_episodes"))
        if before is None or after != before + 1:
            self.bench.find(where, f"{before} of its episodes were watched; now {after}", area="library")

    def two_people(self):
        """What one marks is the other's business not at all."""
        ada, tomas = (ask("person", what="user", words=name).get("id") for name in ("Ada", "Tomas"))
        for who, other in ((ada, tomas), (tomas, ada)):
            where = "Watched by one of two"
            self.bench.did(where)
            ask("person", what="watch_as", who=who)
            time.sleep(8)
            first = state(entry(FILM))
            if first != "not started":
                self.bench.find(where, f"a user who never saw it finds it {first}", area="users", serious=True)
            offered = self.offered()
            if not self.takes(MARK):
                self.bench.find(where, f"its menu offers {offered}, not {MARK}", area="users")
                continue
            mine = becomes(self.bench, "watched", lambda: state(entry(FILM)))
            ask("person", what="watch_as", who=other)
            time.sleep(8)
            theirs = becomes(self.bench, "not started", lambda: state(entry(FILM)))
            if mine != "watched" or theirs != "not started":
                self.bench.find(where, f"for the one who marked it, it is {mine}; for the other, {theirs}",
                                area="users",
                                serious=True)
            # Put back, so that the second round starts as the first did
            ask("person", what="watch_as", who=who)
            time.sleep(8)
            self.offered()
            self.takes(RESET)


def run(bench):
    check = Watched(bench)
    check.stopped()
    check.by_menu(MARK, "watched", {RESET})
    check.by_menu(RESET, "not started", {MARK})
    check.episodes()
    check.two_people()
    bench.alive("Watched state")

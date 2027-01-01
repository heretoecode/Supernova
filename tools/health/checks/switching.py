"""Check 72: users switched rapidly.

A dozen switches a second or two apart, while a page scrolls, while a film plays, while a search is being typed and from
the list on the screen itself. When it is over the page shows what the last user may see and nothing else; a title of
one user's never stands on another's page, not even for a moment; and a film watched meanwhile is written to the one who
was watching when it began.
"""
import base64
import time

import cinema
import page as pages
import remote
from checks import people
from remote import ask, press

ROUNDS = 6


class Switching:
    def __init__(self, bench):
        self.bench = bench
        self.people = people.People(bench)
        self.ready = self.people.shared_out()

    def quickly(self, times=12, apart=(0, 0.1, 0.4, 1.0)):
        """Any user, again and again; the name of the last."""
        name = ""
        for _ in range(times):
            name = self.bench.chance.choice([one for one in self.people.users if one != name])
            self.people.watch_as(name)
            time.sleep(self.bench.chance.choice(apart))
        remote.trail.append(f"[{times} switches, the last to {name}]")
        return name

    def right(self, where, name):
        """What the last user sees is theirs."""
        time.sleep(4)
        seen = people.names(people.titles())
        viewer = self.people.users[name]
        wrongly, missing = people.judged(seen, self.people.owned, viewer, self.people.guest)
        if wrongly:
            self.bench.find(where, f"{name} sees {', '.join(wrongly[:4])}, which is another's",
                            area="home-details-search",
                            serious=True, key="switch|wrongly")
        if missing:
            self.bench.find(where, f"{name} doesn't see {', '.join(missing[:4])}", area="home-details-search",
                            key="switch|missing")
        said = " | ".join(pages.look().texts())
        for film in self.people.owned:
            if film in said and not people.should_see(viewer, self.people.guest, self.people.owned[film]):
                self.bench.find(where, f"{film} stands on {name}'s page", area="home-details-search", serious=True,
                                key="switch|page")
        self.bench.alive(where)

    def on_pages(self):
        for place in ("home", "movies", "tv", "search"):
            where = f"Users switched rapidly on {place}"
            self.bench.did(where)
            self.bench.home()
            self.bench.walk.place(place)
            self.right(where, self.quickly())

    def mid_scroll(self):
        for round_ in range(ROUNDS):
            where = f"Users switched while scrolling, time {round_ + 1}"
            self.bench.did(where)
            self.bench.home()
            self.bench.walk.place("movies")
            name = ""
            for _ in range(8):
                press("down", "right", pause=0.12)
                name = self.quickly(1, (0,))
            self.right(where, name)
            if pages.look().focus is None:
                self.bench.find(where, "nothing is under the remote any more", area="finding the way",
                                key="switch|focus")

    def mid_search(self):
        where = "Users switched while searching"
        self.bench.did(where)
        self.bench.home()
        self.bench.walk.place("search")
        ask("type", words=base64.b64encode(b"velvet").decode())
        name = self.quickly(6)
        self.right(where, name)

    def mid_film(self):
        """The film belongs to whoever began it."""
        where = "Users switched mid-film"
        owner, other = people.GROWN_UP, people.CHILD
        self.people.watch_as(owner)
        self.bench.home()
        shared = next((film for film, whose in self.people.owned.items() if not whose), None)
        if shared is None or not self.bench.film(shared.removeprefix("The ")):
            self.bench.skip(where, "no film of nobody's plays")
            return
        self.bench.did(where)
        length = cinema.told().get("of", 0)
        cinema.choose("place", length // 2)
        time.sleep(4)
        self.people.watch_as(other)
        time.sleep(3)
        if not self.bench.alive(where):
            return
        self.bench.measured["the film after a switch"] = cinema.told().get("state")
        self.bench.out_of_player()
        time.sleep(4)
        places = {}
        for name in (owner, other):
            self.people.watch_as(name)
            time.sleep(3)
            told = [one for one in people.titles().get("films", []) if one["name"] == shared]
            places[name] = told[0].get("resume") or told[0].get("at") or 0 if told else None
        self.bench.measured["the place kept for each"] = places
        if places[other] and not places[owner]:
            self.bench.find(where, f"{owner} began the film and {other} has its place", area="player",
                            key="switch|place")
        elif places[owner] in (0, None) and places[other] in (0, None):
            self.bench.find(where, "nobody has the film's place any more", area="player", key="switch|no place")


def run(bench):
    check = Switching(bench)
    try:
        if not check.ready:
            bench.skip("Users switched rapidly", "the films never came into the library")
            return
        check.on_pages()
        check.mid_scroll()
        check.mid_search()
        check.mid_film()
    finally:
        people.step("watch_as", who=people.FIRST)

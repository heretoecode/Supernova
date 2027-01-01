"""Check 29: users and tags, in every combination.

Two people, the group they make, the first user and Guest; a film for every set of owners there can be. For each user
in turn the app's own view is compared with the rule (their own titles and those of nobody; Guest sees all), and the
pages themselves are read: a title given to a grown-up alone never stands on Home, on Movies or in a row while a child
is watching. Search still finds it, and says whose it is. What one watches is no one else's progress, and what the
group watches is everybody's in it. Then a user and a tag are deleted, and nothing of them stays behind.
"""
import base64
import itertools
import time

import cinema
import page as pages
import remote
import walk as walking
from remote import ask, press, settled
from checks import watched

FIRST = 1
GROWN_UP, CHILD = "Ada", "Tomas"
#: The film that only the grown-up may see while the child is watching.
ADULT = "The Velvet Orchard"
PLACES = ("home", "movies")


def step(what, **more):
    return ask("person", what=what, **more)


def titles(whose="viewer"):
    return remote.from_app("titles", "health-titles.json", whose=whose)


def names(told):
    return {one["name"] for one in told.get("films", [])}


def should_see(viewer, guest, owners):
    """The rule of USERS_TAGS.md: one's own titles and nobody's; Guest sees everything. Pure."""
    return viewer == guest or not owners or viewer in owners


def judged(seen, owned, viewer, guest):
    """([shown and shouldn't be], [should be shown and isn't]). Pure."""
    wrongly = sorted(film for film, owners in owned.items() if film in seen and not should_see(viewer, guest, owners))
    missing = sorted(film for film, owners in owned.items() if film not in seen and should_see(viewer, guest, owners))
    return wrongly, missing


class People:
    def __init__(self, bench):
        self.bench = bench
        self.users = {"Me": FIRST, GROWN_UP: step("user", words=GROWN_UP).get("id"),
                      CHILD: step("user", words=CHILD).get("id")}
        both = f"{self.users[GROWN_UP]},{self.users[CHILD]}"
        self.users["Together"] = step("group", words="Together", members=both).get("id")
        self.guest = step("guest").get("id")
        self.users["Guest"] = self.guest
        self.owned = {}
        self.keys = {}

    def shared_out(self):
        """A film for every set of owners."""
        until = time.time() + 180
        whole = []
        while time.time() < until and not (len(whole) > 20 and any(one["name"] == ADULT for one in whole)):
            # After a fresh start the library is still being read
            time.sleep(3)
            whole = sorted(titles("all").get("films", []), key=lambda one: one["name"])
        self.keys = {one["name"]: one["key"] for one in whole}
        owners = [self.users[name] for name in ("Me", GROWN_UP, CHILD, "Together")]
        sets = [set(some) for size in range(5) for some in itertools.combinations(owners, size)]
        films = [one["name"] for one in whole if one["name"] != ADULT and "Copper" not in one["name"]]
        for film, some in zip(films, sets):
            self.give(film, some)
        self.give(ADULT, {self.users[GROWN_UP]})
        return ADULT in self.keys

    def give(self, film, some):
        self.owned[film] = some
        for owner in some:
            step("give", words=self.keys.get(film, film), who=owner)

    def watch_as(self, name):
        step("watch_as", who=self.users[name])
        for _ in range(20):
            time.sleep(1)
            if step("told").get("now") == self.users[name] and titles():
                break
        time.sleep(3)

    def views(self):
        for name, user in self.users.items():
            self.watch_as(name)
            self.bench.did(f"{name}'s view of {len(self.owned)} sets of owners")
            wrongly, missing = judged(names(titles()), self.owned, user, self.guest)
            where = f"{name} is watching"
            if wrongly:
                self.bench.find(where, "titles of others are shown: " + ", ".join(wrongly[:6]), area="users",
                                serious=True)
            if missing:
                self.bench.find(where, "titles of theirs are not shown: " + ", ".join(missing[:6]), area="users")

    def child(self):
        """The pages as a child sees them, read from top to foot."""
        self.watch_as(CHILD)
        for place in PLACES:
            self.bench.walk.place(place)
            settled()
            for _ in range(18):
                self.bench.did(f"{place} while the child is watching")
                page = pages.look()
                if any(ADULT in f"{view.text} {view.says_all()}" for view in page.everything):
                    self.bench.find(f"{place}, the child is watching", f"{ADULT}, the grown-up's alone, stands there",
                                    area="users", serious=True)
                    break
                before = [(view.name(), view.box) for view in page.shown()]
                press("down", pause=0.6)
                if before == [(view.name(), view.box) for view in pages.look().shown()]:
                    break
        self.found_by_search()

    def found_by_search(self):
        """Search finds everything, and says whose it is."""
        self.bench.did("Search while the child is watching")
        self.bench.walk.place("search")
        settled()
        ask("type", words=base64.b64encode(b"Velvet Orchard").decode())
        time.sleep(4)
        said = " | ".join(pages.look().texts())
        if ADULT not in said:
            self.bench.find("Search, the child is watching", "a title of someone else isn't found; it should be, with "
                            "whose it is", area="users")
        elif "hidden from" not in said:
            self.bench.find("Search, the child is watching", "it isn't said whose the title is", area="users")
        press("back", "back", pause=1)

    def played(self, film, name, second, wait=6):
        """This user watches a film to this second."""
        self.watch_as(name)
        if not walking.opened(film):
            self.bench.find(f"{name} is watching", f"{film} can't be opened", area="finding the way")
            return
        press("ok", pause=3)
        if not cinema.started(40):
            # "Watch without …?" may ask first
            press("ok", pause=2)
            cinema.started(20)
        cinema.choose("place", second * 1000)
        time.sleep(wait)
        self.bench.out_of_player()
        time.sleep(3)

    def progress(self):
        """One's own progress is one's own, and a group's place is the group's; what a group finishes counts for each
        member (USERS_TAGS.md)."""
        mine, ours = "The Copper Orchard", "The Copper Ferry"
        self.played(mine, GROWN_UP, 40)
        self.played(ours, "Together", 50)
        wanted = {GROWN_UP: {mine: True, ours: False}, CHILD: {mine: False, ours: False},
                  "Me": {mine: False, ours: False}, "Together": {ours: True}}
        finished = "The Copper Almanac"
        self.played(finished, "Together", 117, wait=12)
        for name, films in wanted.items():
            self.watch_as(name)
            kept = {one["name"]: one.get("resume", 0) for one in titles("all").get("films", [])}
            seen = {one["name"]: watched.state(one) == "watched" for one in titles("all").get("films", [])}
            self.bench.did(f"whether {name} has seen {finished}")
            if bool(seen.get(finished)) != (name != "Me"):
                self.bench.find(f"{name} is watching", f"{finished} counts as {'' if seen.get(finished) else 'not '}"
                                "watched, and the group of Ada and Tomas has watched it to its end", area="users",
                                key=f"finished|{name}")
            for film, there in films.items():
                self.bench.did(f"{name}'s place in {film}")
                if (kept.get(film, 0) > 0) != there:
                    self.bench.find(f"{name} is watching", f"{film} " + (
                        "has no place, though they watched it" if there
                        else f"stands at {kept[film] / 1000:.0f} s, which is someone else's place"),
                                    area="users", key=f"progress|{name}|{film}", serious=not there)

    def tags(self):
        """A tag on some titles, on and off, and deleted: it leaves every title and no title leaves with it."""
        tag = step("tag", words="Cosy").get("id")
        films = list(self.owned)[:4]
        for film in films:
            step("label", words=self.keys[film], who=tag)
        step("label", words=self.keys[films[0]], who=tag, on="off")
        kept = self.kept("title_tags")
        self.bench.did("a tag on four titles, and off one")
        if len(kept) != 3:
            self.bench.find("Tags", f"{len(kept)} titles have the tag; three should", area="users")
        before = len(names(titles("all")))
        step("delete_tag", who=tag)
        self.bench.did("a tag deleted")
        if self.kept("title_tags"):
            self.bench.find("Tags", "a deleted tag is still on titles", area="users")
        if len(names(titles("all"))) != before:
            self.bench.find("Tags", "titles went with the tag", area="users", serious=True)

    def kept(self, table):
        return remote.from_app("person", "health-people.json", what="told").get("kept", {}).get(table, [])

    def deleted(self):
        """The grown-up goes: their titles become the first user's, and no line of them stays."""
        gone = self.users[GROWN_UP]
        self.watch_as("Me")
        step("delete", who=gone)
        time.sleep(3)
        self.bench.did("a user deleted")
        left = [row for row in self.kept("title_users") if gone in row.values()]
        if left or any(row.get("_id", row.get("id")) == gone for row in self.kept("users")):
            self.bench.find("A user deleted", f"{len(left)} titles still belong to them", area="users")
        self.watch_as(CHILD)
        if ADULT in names(titles()):
            self.bench.find("A user deleted", f"their title {ADULT} came to the child's view", area="users",
                            serious=True)


def run(bench):
    bench.fresh()
    people = People(bench)
    if None in people.users.values():
        bench.find("Users and tags", f"not every user could be made: {people.users}", area="users")
        return
    if not people.shared_out():
        bench.find("Users and tags", f"{ADULT} isn't among the films", area="library")
        return
    for part in (people.views, people.child, people.progress, people.tags, people.deleted):
        part()
        bench.alive("Users and tags, " + part.__name__)

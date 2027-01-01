"""Check 26: the services the app leans on are offline, slow or failing.

TMDB and its pictures, and with them all the others, are made to answer slowly, far too late, with errors, with
nonsense, with nothing, or not at all; then the network itself goes. Each time the pages are used as always: they must
open as quickly as ever, show what is known, say nothing silly, and never wait for a service. A new film comes into the
library all the same, and gets its details once the service is well again.
"""
import time

import page as pages
import pretend
import remote
from checks import services, texts
from remote import ask, press, settled, shell

#: (what, the wish for every service)
ILLS = [("slow", "slow"), ("far too late", "late"), ("failing", "error"), ("too busy", "busy"), ("refusing", "refused"),
        ("telling nonsense", "nonsense"), ("saying nothing", "empty"), ("hanging up", "drop"),
        ("without pictures", "missing")]
FOLDER = "/sdcard/Movies/Providers"
ROOTS = "file:///storage/emulated/0/Movies/Supernova,file:///storage/emulated/0/Movies/Providers"
FILMS = ["Velvet Orchard", "Paper Lighthouse", "Amber Ferry", "Copper Almanac", "Winter Orchard", "Tidal Lighthouse",
         "Hollow Ferry", "Paper Almanac", "Crooked Orchard", "Winter Lighthouse"]
#: How much longer than usual a page may take, in s.
LONGER = 4


class Providers:
    def __init__(self, bench):
        self.bench = bench
        self.usual = {}

    def page(self, name, go):
        """Seconds until a page stands still, and its words."""
        began = time.time()
        go()
        settled(12)
        return round(time.time() - began, 1), pages.look().texts()

    def tour(self, called, film):
        """Home, Movies, a film's page and a search, in the state the services are in now."""
        self.bench.home()
        for name, go in (("Movies", lambda: self.bench.walk.place("movies")),
                         ("TV Shows", lambda: self.bench.walk.place("tv")),
                         ("Film Details", lambda: ask("open", words=film)),
                         ("Home", self.bench.home)):
            where = f"{name}, with the services {called}"
            took, said = self.page(name, go)
            self.bench.did(where)
            self.bench.measured.setdefault("s until the page stands still", {})[where] = took
            if called == "well":
                self.usual[name] = took
            elif took > self.usual.get(name, took) + LONGER:
                self.bench.find(where, f"it takes {took} s, usually {self.usual[name]}", area="home-details-search",
                                key=f"ill|slow|{name}")
            for text in said:
                for what in texts.wrong_words(text):
                    self.bench.find(where, f"“{text[:90]}” has {what}", area="design", key="ill|words|" + what[:30])
            if name == "Film Details" and not any(film in text for text in said):
                self.bench.find(where, f"{film} doesn't stand on its own page", area="home-details-search",
                                key="ill|page")
            self.bench.alive(where)

    def new_film(self, number, called):
        """A film nobody knows comes into the library while the services are ill."""
        name = f"Unheard Of Number {number + 1} (2003)"
        shell(f"mkdir -p {FOLDER} && cp \"$(ls /sdcard/Movies/Supernova/Films/*/*.mkv | head -1)\" "
              f"'{FOLDER}/{name}.mkv'")
        began = time.time()
        ask("setup", roots=ROOTS)
        where = f"A new film, with the services {called}"
        while time.time() - began < 150:
            if self.known(name):
                break
            time.sleep(4)
        self.bench.did(where)
        if not self.known(name):
            self.bench.find(where, "it never comes into the library", area="library", serious=True, key="ill|new film")

    @staticmethod
    def known(name):
        told = remote.from_app("titles", "health-titles.json", whose="all")
        return [one for kind in ("films", "unmatched", "episodes") for one in told.get(kind, [])
                if name in (one.get("file") or "")]

    def ill(self, number, called, mode):
        pretend.modes(all=mode)
        self.bench.restart()
        self.tour(called, FILMS[(number + 1) % len(FILMS)])
        if number % 3 == 0:
            self.new_film(number, called)
        pretend.modes(all="fine")

    def offline(self):
        for what in ("wifi", "data"):
            shell(f"svc {what} disable")
        time.sleep(5)
        try:
            self.bench.restart()
            self.tour("out of reach", "Silent Almanac")
            self.new_film(20, "out of reach")
        finally:
            for what in ("wifi", "data"):
                shell(f"svc {what} enable")
            time.sleep(8)

    def well_again(self):
        """Once all is well the new films get their details, without anyone asking."""
        where = "The services well again"
        self.bench.restart()
        ask("setup", roots=ROOTS)
        until = time.time() + 240
        missing = ["?"]
        while time.time() < until and missing:
            time.sleep(10)
            told = remote.from_app("titles", "health-titles.json", whose="all")
            missing = [one.get("file", "").rpartition("/")[2] for one in told.get("unmatched", [])
                       if "Unheard Of" in (one.get("file") or "")]
        self.bench.did(where)
        if missing:
            self.bench.find(where, "still without details after four minutes: " + ", ".join(missing[:5]),
                            area="library",
                            evidence={"asked": [one["address"] for one in pretend.asked("tmdb")][-12:]})


def run(bench):
    services.ready(bench)
    check = Providers(bench)
    try:
        check.tour("well", FILMS[0])
        if not pretend.asked():
            bench.find("The pretend services", "the app asked them nothing at all", area="", serious=True,
                       emulator="their names or certificates don't reach it")
            return
        for number, (called, mode) in enumerate(ILLS):
            check.ill(number, called, mode)
        check.offline()
        check.well_again()
        press("back", pause=1)
    finally:
        pretend.modes(all="fine")
        shell(f"rm -rf {FOLDER}")


def rehearsal(folder):
    import sys
    from unittest import mock
    here = sys.modules[__name__]
    return [*services.rehearsal(folder), mock.patch.object(Providers, "known", staticmethod(lambda name: [name])),
            mock.patch.object(pretend, "asked", lambda *_, **__: [{"address": "/3/movie/1", "service": "tmdb"}]),
            mock.patch.object(here, "LONGER", 60)]

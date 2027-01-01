"""Check 13: ways in from outside.

What another app can ask of Supernova: to play a file, by its path, by a content address, over http, from the share of
a server, with a place to start at; to search for words, as the voice search does; and the cards on Android TV's own
home screen, each opened as the launcher opens it. Each is asked with the app closed, with it open, and with a film
already playing. Nonsense is asked too: no file, no address, a kind it can't play, a card with the wrong secret.
"""
import http.server
import re
import threading
import time
from functools import partial
from pathlib import Path

import cinema
import media
import page as pages
import remote
from remote import APP, press, shell

FILE = "outside.mp4"
PORT = 8099
CARDS = ("watch_next_program", "preview_program")


class Quiet(http.server.SimpleHTTPRequestHandler):
    """Python's own server, which also gives parts of a file, as every server of films does."""
    asked = []

    def log_message(self, *_):
        pass

    def do_GET(self):
        part = re.match(r"bytes=(\d+)-(\d*)$", self.headers.get("Range", ""))
        file = Path(self.translate_path(self.path))
        self.asked.append(f"{self.path} {self.headers.get('Range', 'whole')}")
        if part is None or not file.is_file():
            super().do_GET()
            return
        size = file.stat().st_size
        first, last = int(part[1]), min(int(part[2] or size - 1), size - 1)
        if first > last:
            self.send_error(416)
            return
        self.send_response(206)
        self.send_header("Content-Type", self.guess_type(self.path))
        self.send_header("Accept-Ranges", "bytes")
        self.send_header("Content-Range", f"bytes {first}-{last}/{size}")
        self.send_header("Content-Length", str(last - first + 1))
        self.end_headers()
        with file.open("rb") as film:
            film.seek(first)
            self.wfile.write(film.read(last - first + 1))


def start(what):
    return shell("am start -W " + what, timeout=60)


def view(address, kind="video/mp4", more=""):
    return start(f"-a android.intent.action.VIEW -d '{address}' -t {kind} {more} {APP}")


def cards():
    """The addresses behind the cards on Android TV's home screen: [(title, intent)]. Root may read them."""
    found = []
    for table in CARDS:
        said = shell(f"content query --uri content://android.media.tv/{table} "
                     "--projection package_name:title:intent_uri", timeout=60)
        for line in said.splitlines():
            row = re.search(r"package_name=([^,]*), title=(.*), intent_uri=(.*)", line)
            if row and row.group(1) == APP:
                found.append((row.group(2), row.group(3).strip()))
    return found


class Outside:
    def __init__(self, bench):
        self.bench = bench

    def states(self):
        """The app closed, standing on Home, and with a film playing."""
        yield "closed", lambda: shell(f"am force-stop {APP}")
        yield "open", self.bench.home
        yield "playing", lambda: self.bench.film(wait=6)

    def plays(self, called, ask_it):
        for state, before in self.states():
            where = f"{called}, with the app {state}"
            self.bench.did(where)
            before()
            ask_it()
            if state == "closed":
                time.sleep(6)
            if not cinema.started(40):
                told = cinema.told()
                self.bench.find(where, f"it doesn't play: {told.get('error') or told.get('state')}; in front is "
                                f"{'/'.join(remote.front())}", area="player", key="outside|" + called)
            self.bench.walk.started = remote.alive()
            self.leaves(where)

    def leaves(self, where):
        """Back leaves the player, and not into a page of another age."""
        cinema.close(self.bench)
        front = remote.front()
        if front[0] == APP and pages.look().focus is None:
            self.bench.find(where, "after Back nothing is under the remote", area="finding the way")
        self.bench.alive(where)

    def files(self, content):
        path = f"{media.ON_DEVICE}/{FILE}"
        self.plays("A file by its path", lambda: view("file://" + path))
        if content:
            self.plays("A file by a content address", lambda: view(content, more="--grant-read-uri-permission"))
        else:
            self.bench.skip("a content address", "Android's own list of films doesn't have the sample")
        self.plays("A film over http", lambda: view(f"http://10.0.2.2:{PORT}/{FILE}"))
        where = "A file with a place to start at"
        self.bench.did(where)
        self.bench.home()
        view("file://" + path, more="--ei position 20000")
        cinema.started(40)
        at = cinema.told().get("at", 0)
        self.bench.measured[where + ", ms after asking for 20000"] = at
        self.leaves(where)

    def search(self):
        """The words an assistant hands over stand in the search box, and are found."""
        for state, before in list(self.states())[:2]:
            where = f"Search from outside, with the app {state}"
            self.bench.did(where)
            before()
            start("-a android.intent.action.SEARCH --es query orchard "
                  f"-n {APP}/com.archos.mediacenter.video.leanback.search.VideoSearchActivity")
            time.sleep(8)
            self.bench.walk.started = remote.alive()
            said = " | ".join(pages.look().texts())
            if "Orchard" not in said:
                self.bench.find(where, "nothing is found for “orchard”: " + said[:240], area="home-details-search",
                                key="outside search")
            self.bench.alive(where)
            press("back", "back", pause=1)

    def home_screen(self):
        """Every card Supernova put on Android TV's own home screen."""
        known = cards()
        self.bench.measured["cards on the home screen"] = len(known)
        if not known:
            self.bench.skip("the cards on the home screen",
                            "there are none; the emulator's launcher may not ask for any")
        for title, intent in known[:10]:
            where = f"The card {title} on the home screen"
            self.bench.did(where)
            shell(f"am force-stop {APP}")
            start("'" + intent.replace("'", "'\\''") + "'")
            time.sleep(9)
            self.bench.walk.started = remote.alive()
            said = " | ".join(remote.words()[0])
            if remote.front()[1] != "PlayerActivity" and title.partition(" (")[0] not in said:
                self.bench.find(where, f"it opens {remote.front()[1]}: {said[:200]}", area="home-details-search",
                                key="home card")
            self.leaves(where)

    def nonsense(self):
        """Nothing of this may take the app down, and the player must say so and let go."""
        player = cinema.PLAYER
        opener = f"{APP}/com.archos.mediacenter.video.leanback.homescreen.HomeScreenOpen"
        asked = {"a file that isn't there":
                 f"-a android.intent.action.VIEW -d file:///sdcard/none.mkv -t video/* -n {player}",
                 "the player with no address": f"-n {player}",
                 "a picture as a film": "-a android.intent.action.VIEW -d file:///sdcard/Movies/Samples/picture.mp4 "
                                        f"-t video/mp4 -n {player}",
                 "a server that isn't there": "-a android.intent.action.VIEW -d http://10.0.2.2:9/none.mp4 "
                                              f"-t video/mp4 -n {player}",
                 "an address of odd signs": f"-a android.intent.action.VIEW -d 'smb://%%%/??#' -t video/* -n {player}",
                 "a home screen's card without its secret": f"-n {opener} --es key tt0 --el user 99"}
        for called, intent in asked.items():
            where = f"Nonsense: {called}"
            self.bench.did(where)
            self.bench.home()
            start(intent)
            time.sleep(8)
            self.bench.alive(where)
            for _ in range(4):
                if remote.front()[1] != "PlayerActivity":
                    break
                press("back", pause=1.5)
            else:
                self.bench.find(where, "Back doesn't leave it", area="player", serious=True)
            self.bench.restart()


def content_address():
    said = shell("content query --uri content://media/external/video/media --projection _id:_display_name "
                 f"--where \"_display_name='{FILE}'\"")
    found = re.search(r"_id=(\d+)", said)
    return f"content://media/external/video/media/{found.group(1)}" if found else ""


def run(bench):
    film = media.make(media.Sample("outside", media.H264, "mp4", size=(640, 360), seconds=90), bench.folder)
    picture = bench.folder / "picture.mp4"
    media.ffmpeg("-f", "lavfi", "-i", "color=c=red:s=64x64:d=1", "-frames:v", "1", "-f", "image2", "-c:v", "png",
                 picture)
    media.push(film, picture)
    shell("content call --uri content://media --method scan_volume --arg external_primary")
    server = http.server.ThreadingHTTPServer(("0.0.0.0", PORT), partial(Quiet, directory=str(film.parent)))
    threading.Thread(target=server.serve_forever, daemon=True).start()
    check = Outside(bench)
    try:
        check.files(content_address())
        check.search()
        check.home_screen()
        check.nonsense()
    finally:
        server.shutdown()
        server.server_close()
        media.clear()


def rehearsal(folder):
    from unittest import mock
    return [mock.patch.object(media, "ffmpeg", lambda *parts, **more: parts[-1].write_bytes(b"film"))]

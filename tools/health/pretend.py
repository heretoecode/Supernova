#!/usr/bin/env python3
"""The pretend services (the test expansion): TMDB, Trakt, OMDb, IntroDB and OpenSubtitles, made up on the test machine.

pretend.sh starts it before the emulator. It is a name server that sends those services' names to this machine, and a
web server that answers in their place, each as a check wishes: well, slowly, with an error, with nonsense, not at all.
It remembers every question, whole, so that a check can see what the app asks, and with what. All it tells is made up.
The checks speak to it over its own door, with the functions at the end.
"""
import argparse
import datetime
import http.server
import io
import json
import re
import socket
import socketserver
import ssl
import struct
import threading
import time
import urllib.parse
import urllib.request

DOOR = 8470
NAMES = 53
NAMES_AT = "127.0.0.1"
#: This machine as the emulator sees it, and the same in the newer kind of address.
HOST, HOST_SIX = "10.0.2.2", "fec0::2"
SERVICES = {"api.themoviedb.org": "tmdb", "image.tmdb.org": "pictures", "api.trakt.tv": "trakt",
            "trakt.tv": "trakt", "auth.trakt.tv": "trakt",
            "www.omdbapi.com": "omdb", "api.introdb.app": "introdb", "api.theintrodb.org": "introdb",
            "api.opensubtitles.com": "opensubtitles"}
TOKEN, REFRESH = "pretend-access-token-0123456789", "pretend-refresh-token-0123456789"
#: What may be wished of a service.
MODES = ("fine", "slow", "late", "error", "busy", "refused", "nonsense", "empty", "drop", "missing")
PICTURES_KINDS = (b"\xff\xd8", b"\x89P")


def now():
    return datetime.datetime.now(datetime.timezone.utc).strftime("%Y-%m-%dT%H:%M:%S.000Z")


class World:
    """What the services know, and what they were asked."""

    def __init__(self):
        self.lock = threading.Lock()
        self.asked = []
        self.names = []
        self.modes = {}
        self.name_mode = "fine"
        self.trakt = {}
        self.fresh()

    def fresh(self):
        with self.lock:
            self.asked, self.names, self.modes, self.name_mode = [], [], {}, "fine"
            self.trakt = {"allowed": False, "revoked": False, "expired": False, "locked": False, "history": [],
                          "paused": [], "sent": [], "times": {}}

    def mode(self, service):
        return self.modes.get(service, self.modes.get("all", "fine"))

    def ask(self, **what):
        # Reports are public, and nobody's key belongs in one
        if "address" in what:
            what["address"] = re.sub(r"(?i)((?:api_?key|token|client_id)=)[^&]*", r"\1…", what["address"])
        with self.lock:
            self.asked.append({"at": time.time(), **what})
            del self.asked[:-4000]


# ---- what each service answers: (status, a thing to be written as JSON) ----

def title(number, words="", show=False):
    """A made-up film or show by its number, with everything TMDB may be asked to add."""
    words = words or f"The Made-Up {'Series' if show else 'Film'} {number}"
    person = {"id": 501, "name": "Ada Pellworth", "character": "A kettle", "job": "Director", "department": "Directing",
              "known_for_department": "Acting", "profile_path": "/person.jpg", "order": 0, "credit_id": "c1",
              "popularity": 3.1, "gender": 1, "adult": False}
    picture = {"file_path": "/picture.jpg", "iso_639_1": "en", "width": 1920, "height": 1080, "vote_average": 6.0,
               "vote_count": 9, "aspect_ratio": 1.778}
    told = {"id": number, "overview": "Nobody has ever seen it, for it was made up.", "vote_average": 7.1,
            "vote_count": 120, "popularity": 12.5, "poster_path": "/poster.jpg", "backdrop_path": "/backdrop.jpg",
            "genre_ids": [18], "genres": [{"id": 18, "name": "Drama"}], "original_language": "en", "adult": False,
            "status": "Ended" if show else "Released", "tagline": "Made up", "homepage": "",
            "production_companies": [{"id": 7, "name": "Lantern Pictures", "logo_path": "/studio.png",
                                      "origin_country": "GB"}],
            "production_countries": [{"iso_3166_1": "GB", "name": "United Kingdom"}],
            "spoken_languages": [{"iso_639_1": "en", "name": "English"}],
            "credits": {"cast": [person], "crew": [person]}, "aggregate_credits": {"cast": [], "crew": []},
            "images": {"posters": [picture], "backdrops": [picture], "logos": [], "stills": []},
            "videos": {"results": []}, "recommendations": page([]), "similar": page([]),
            "external_ids": {"imdb_id": f"tt{number:08d}"[:10], "tvdb_id": None}, "keywords": {"keywords": []},
            "release_dates": {"results": []}, "content_ratings": {"results": []}, "translations": {"translations": []},
            "alternative_titles": {"titles": []}, "watch/providers": providers()}
    if show:
        told |= {"name": words, "original_name": words, "first_air_date": "2016-03-01", "last_air_date": "2018-04-06",
                 "number_of_seasons": 1, "number_of_episodes": 2, "origin_country": ["GB"], "episode_run_time": [42],
                 "created_by": [], "networks": [], "in_production": False, "type": "Scripted", "languages": ["en"],
                 "seasons": [{"id": 1, "season_number": 1, "episode_count": 2, "name": "Season 1", "overview": "",
                              "air_date": "2016-03-01", "poster_path": "/poster.jpg"}]}
    else:
        told |= {"title": words, "original_title": words, "release_date": "2001-06-01", "runtime": 95, "video": False,
                 "imdb_id": f"tt{number:08d}"[:10], "budget": 0, "revenue": 0, "belongs_to_collection": None}
    return told


def page(results):
    return {"page": 1, "results": results, "total_pages": 1, "total_results": len(results)}


def providers():
    here = {"link": "https://www.themoviedb.org/", "flatrate": [
        {"provider_id": 9001, "provider_name": "Kettle Plus", "logo_path": "/provider.jpg", "display_priority": 1}]}
    return {"results": {country: here for country in ("GB", "IE", "US", "DE", "FR")}}


def episode(show, season, number):
    return {"id": show * 100 + number, "name": f"Episode {number}", "overview": "Made up.", "season_number": season,
            "episode_number": number, "air_date": f"2016-04-{number:02d}", "still_path": "/still.jpg",
            "vote_average": 7.0, "vote_count": 3, "crew": [], "guest_stars": [], "runtime": 42, "show_id": show}


def tmdb(path, asked):
    words = (asked.get("query") or [""])[0]
    if path.startswith("/3/search/"):
        kind = path.split("/")[3]
        if "nothing" in words.lower() or not words:
            return 200, page([])
        return 200, page([title(800_000 + sum(map(ord, words)), words, kind == "tv")
                          | ({"media_type": "movie"} if kind == "multi" else {})])
    found = re.fullmatch(r"/3/tv/(\d+)/season/(\d+)(?:/episode/(\d+))?", path)
    if found:
        show, season, number = int(found[1]), int(found[2]), found[3]
        if number:
            return 200, episode(show, season, int(number)) | {"credits": {"cast": [], "crew": []},
                                                              "images": {"stills": []}, "external_ids": {}}
        return 200, {"id": show * 10 + season, "season_number": season, "name": f"Season {season}", "overview": "",
                     "air_date": "2016-03-01", "poster_path": "/poster.jpg",
                     "episodes": [episode(show, season, one) for one in range(1, 9)], "images": {"posters": []},
                     "credits": {"cast": [], "crew": []}}
    found = re.fullmatch(r"/3/(movie|tv)/(\d+)(?:/(.+))?", path)
    if found:
        whole = title(int(found[2]), show=found[1] == "tv")
        part = whole.get(found[3]) if found[3] else whole
        return (200, {"id": whole["id"], **part}) if part is not None else (404, {"status_code": 34})
    if path.startswith("/3/configuration") and path.count("/") > 2:
        return 200, []
    if path == "/3/configuration":
        return 200, {"images": {"base_url": "http://image.tmdb.org/t/p/",
                                "secure_base_url": "https://image.tmdb.org/t/p/",
                                "poster_sizes": ["w342", "original"], "backdrop_sizes": ["w780", "original"],
                                "profile_sizes": ["w185"], "still_sizes": ["w300"], "logo_sizes": ["w185"]},
                     "change_keys": []}
    if path.startswith("/3/genre/"):
        return 200, {"genres": [{"id": 18, "name": "Drama"}, {"id": 35, "name": "Comedy"}]}
    if path.startswith("/3/watch/providers"):
        return 200, {"results": [{"provider_id": 9001, "provider_name": "Kettle Plus", "logo_path": "/provider.jpg",
                                  "display_priorities": {}, "display_priority": 1}]}
    if path.startswith(("/3/trending", "/3/discover", "/3/movie", "/3/tv")):
        show = "/tv" in path
        return 200, page([title(810_000 + one, f"Made-Up Number {one}", show) for one in range(1, 9)])
    return 200, {}


def film_entry(one):
    """A film or an episode as Trakt writes it down."""
    if one["type"] == "movie":
        return {"type": "movie", "movie": {"title": "Made up", "year": 2001, "ids": {
            "trakt": one["tmdb"], "slug": "made-up", "imdb": None, "tmdb": one["tmdb"]}}}
    return {"type": "episode", "episode": {"season": one.get("season", 1), "number": one.get("number", 1),
                                           "title": "Made up", "ids": {"trakt": one["tmdb"], "tmdb": one["tmdb"]}},
            "show": {"title": "Made up", "year": 2016,
                     "ids": {"trakt": 1, "slug": "made-up", "tmdb": one.get("show", 1)}}}


def activities(known):
    never = "2001-01-01T00:00:00.000Z"
    times = known["times"]
    kind = {"watched_at": times.get("watched", never), "collected_at": never, "rated_at": never, "commented_at": never,
            "paused_at": times.get("paused", never), "watchlisted_at": never, "hidden_at": never, "favorited_at": never,
            "recommendations_at": never}
    return {"all": max([never, *times.values()]), "movies": kind, "episodes": kind, "shows": kind, "seasons": kind,
            "comments": {"liked_at": never, "blocked_at": never},
            "lists": {"liked_at": never, "updated_at": times.get("lists", never), "commented_at": never},
            "watchlist": {"updated_at": never}, "favorites": {"updated_at": never},
            "account": {"settings_at": never, "followed_at": never, "following_at": never, "pending_at": never},
            "saved_filters": {"updated_at": never}, "notes": {"updated_at": never}}


def numbers(body):
    """The films and episodes of a list the app sends: [(kind, TMDB's number)]."""
    found = [("movie", (one.get("ids") or {}).get("tmdb")) for one in body.get("movies") or []]
    found += [("episode", (one.get("ids") or {}).get("tmdb")) for one in body.get("episodes") or []]
    for show in body.get("shows") or []:
        for season in show.get("seasons") or [{}]:
            for one in season.get("episodes") or [{}]:
                found.append(("episode", (one.get("ids") or {}).get("tmdb") or
                              ((show.get("ids") or {}).get("tmdb"), season.get("number"), one.get("number"))))
    return found


def trakt(world, method, path, body, headers):
    known = world.trakt
    if path == "/oauth/device/code":
        return 200, {"device_code": "pretend-device-code", "user_code": "KETTLE42", "expires_in": 600, "interval": 1,
                     "verification_url": "https://trakt.tv/activate"}
    if path in ("/oauth/device/token", "/oauth/token"):
        if path.endswith("device/token") and not known["allowed"]:
            return 400, {}
        if path == "/oauth/token" and known["revoked"]:
            return 400, {"error": "invalid_grant", "error_description": "The refresh token has been revoked"}
        known["expired"] = False
        return 200, {"access_token": TOKEN, "token_type": "bearer", "expires_in": 7_776_000, "refresh_token": REFRESH,
                     "scope": "public", "created_at": int(time.time())}
    if known["locked"]:
        return 423, {}
    if headers.get("Authorization") != "Bearer " + TOKEN or known["revoked"] or known["expired"]:
        return 401, {}
    if path == "/users/settings":
        return 200, {"user": {"username": "quillfeather", "private": False, "name": "Quill", "vip": False,
                              "ids": {"slug": "quillfeather"}}, "account": {"timezone": "UTC"}}
    if path == "/sync/last_activities":
        return 200, activities(known)
    if path.startswith("/sync/playback"):
        return 200, [{"progress": one["progress"], "paused_at": one["at"], "id": number + 1, **film_entry(one)}
                     for number, one in enumerate(known["paused"])]
    if path.startswith("/sync/history") and method == "GET":
        return 200, [{"id": number + 1, "watched_at": one["at"], "action": "watch", **film_entry(one)}
                     for number, one in enumerate(known["history"])]
    if path.startswith("/sync/watched/movies"):
        return 200, [{"plays": 1, "last_watched_at": one["at"], "last_updated_at": one["at"],
                      "movie": film_entry(one)["movie"]} for one in known["history"] if one["type"] == "movie"]
    if path.startswith(("/sync/history", "/sync/collection", "/sync/ratings")) and method == "POST":
        known["sent"].append({"path": path, "what": numbers(body)})
        what = "deleted" if path.endswith("remove") else "added"
        return 201, {what: {"movies": len(body.get("movies") or []), "episodes": 0},
                     "not_found": {"movies": [], "shows": [], "seasons": [], "episodes": []}}
    if path.startswith("/scrobble/"):
        known["sent"].append({"path": path, "progress": body.get("progress"),
                              "what": [(kind, ((body.get(kind) or {}).get("ids") or {}).get("tmdb"))
                                       for kind in ("movie", "episode") if body.get(kind)]})
        if path.endswith("pause") and (body.get("progress") or 0) >= 100:
            # As the real one does, by the app's own words in TraktService
            return 422, {}
        return 201, {"id": 1, "action": path.rpartition("/")[2], "progress": body.get("progress", 0),
                     "movie": body.get("movie"), "episode": body.get("episode"), "show": body.get("show")}
    return 200, []


def omdb(asked):
    if (asked.get("apikey") or [""])[0].startswith("bad"):
        return 401, {"Response": "False", "Error": "Invalid API key!"}
    return 200, {"Title": "Made up", "Year": "2001", "imdbID": (asked.get("i") or ["tt0000001"])[0],
                 "imdbRating": "7.4",
                 "imdbVotes": "1,234", "Metascore": "61", "Awards": "Nominated for 1 made-up prize", "Response": "True",
                 "Ratings": [{"Source": "Internet Movie Database", "Value": "7.4/10"},
                             {"Source": "Rotten Tomatoes", "Value": "83%"},
                             {"Source": "Metacritic", "Value": "61/100"}]}


def introdb(path, asked):
    """Both of them: one with a single piece of each kind, the other with lists."""
    if path.startswith("/segments"):
        return 200, {"imdb_id": (asked.get("imdb_id") or [""])[0], "season": 1, "episode": 1,
                     "intro": {"start_ms": 10_000, "end_ms": 25_000, "confidence": 0.9, "submission_count": 4},
                     "recap": None, "outro": None, "post_credits": None}
    return 200, {"tmdb_id": int((asked.get("tmdb_id") or ["1"])[0]), "type": "tv" if "season" in asked else "movie",
                 "intro": [{"start_ms": 10_000, "end_ms": 25_000}], "recap": [], "credits": [], "preview": []}


def opensubtitles(path):
    if path.endswith("/login"):
        return 401, {"message": "Error, invalid username/password", "status": 401}
    return 200, {"total_pages": 0, "total_count": 0, "per_page": 60, "page": 1, "data": []}


def a_picture(path):
    """Any picture, drawn once: a grey-blue card, or a small transparent one for logos."""
    from PIL import Image
    file = io.BytesIO()
    if path.endswith(".png"):
        Image.new("RGBA", (185, 80), (220, 220, 230, 255)).save(file, "PNG")
    else:
        Image.new("RGB", (780, 439), (70, 90, 120)).save(file, "JPEG")
    return file.getvalue()


def answer(world, service, method, path, asked, body, headers):
    """(status, kind, bytes) a service gives when all is well."""
    if service == "pictures":
        return 200, "image/png" if path.endswith(".png") else "image/jpeg", a_picture(path)
    status, told = {"tmdb": lambda: tmdb(path, asked), "trakt": lambda: trakt(world, method, path, body, headers),
                    "omdb": lambda: omdb(asked), "introdb": lambda: introdb(path, asked),
                    "opensubtitles": lambda: opensubtitles(path)}.get(service, lambda: (404, {}))()
    return status, "application/json", json.dumps(told).encode()


def spoiled(mode, status, kind, body):
    """The answer as the wish has it; None when the line is simply cut. Pure."""
    if mode == "drop":
        return None
    if mode in ("error", "busy", "refused", "missing"):
        return {"error": 500, "busy": 429, "refused": 401, "missing": 404}[mode], "text/html", b"<html>No</html>"
    if mode == "nonsense":
        return 200, kind, b"{\"results\": [{\"id\": \"not a number\", \"title\": 7, \"seasons\": {}}], \"page\": [" \
            if kind.endswith("json") else body[:20] + b"\x00" * 200
    if mode == "empty":
        return 200, kind, b""
    return status, kind, body


# ---- the servers ----

class Door(http.server.BaseHTTPRequestHandler):
    """The services' own door, and with `world.door` the checks' one."""
    protocol_version = "HTTP/1.1"
    world = None
    timeout = 60

    def log_message(self, *_):
        pass

    def read(self):
        length = int(self.headers.get("Content-Length") or 0)
        body = self.rfile.read(length) if length else b""
        try:
            return json.loads(body or b"{}")
        except ValueError:
            return {}

    def say(self, status, kind, body, more=()):
        self.send_response(status)
        self.send_header("Content-Type", kind)
        self.send_header("Content-Length", str(len(body)))
        for name, value in more:
            self.send_header(name, value)
        self.end_headers()
        if self.command != "HEAD":
            self.wfile.write(body)

    def serve(self):
        host = (self.headers.get("Host") or "").partition(":")[0]
        service = SERVICES.get(host, "")
        address = urllib.parse.urlsplit(self.path)
        asked = urllib.parse.parse_qs(address.query)
        body = self.read()
        mode = self.world.mode(service)
        self.world.ask(service=service, host=host, method=self.command, address=self.path, mode=mode,
                       secure=isinstance(self.connection, ssl.SSLSocket), authorised="Authorization" in self.headers)
        if mode in ("slow", "late"):
            time.sleep(4 if mode == "slow" else 45)
        with self.world.lock:
            status, kind, told = answer(self.world, service, self.command, address.path, asked,
                                        body if isinstance(body, dict) else {}, self.headers)
        if mode == "missing" and "/search/" in address.path:
            # The real one never says so to a search: one that finds nothing is a full answer with nothing in it
            mode = "fine"
        whole = spoiled(mode, status, kind, told)
        if whole is None:
            self.close_connection = True
            self.connection.close()
            return
        more = [("Retry-After", "2")] if whole[0] == 429 else []
        self.say(*whole, more)

    do_GET = do_POST = do_PUT = do_DELETE = do_HEAD = serve


class Checks(Door):
    """Where the checks wish and ask."""

    def serve(self):
        body = self.read()
        world = self.world
        if self.path == "/clear":
            world.fresh()
        elif self.path == "/mode":
            with world.lock:
                world.modes.update(body)
        elif self.path == "/names":
            world.name_mode = body["mode"]
        elif self.path == "/trakt":
            with world.lock:
                world.trakt.update(body)
        told = {"asked": world.asked, "names": world.names[-2000:], "trakt": world.trakt, "modes": world.modes}
        self.say(200, "application/json", json.dumps(told).encode())

    do_GET = do_POST = serve


def asked_name(packet):
    """(the name, the kind of address asked for, where the question ends) of a question to a name server. Pure."""
    at, parts = 12, []
    while packet[at]:
        parts.append(packet[at + 1:at + 1 + packet[at]].decode("ascii", "replace"))
        at += packet[at] + 1
    return ".".join(parts).lower(), struct.unpack(">H", packet[at + 1:at + 3])[0], at + 5


def named(packet, mode):
    """The answer to a question about one of the services' names, or None for silence. Pure."""
    _, kind, end = asked_name(packet)
    question = packet[12:end]
    if mode == "silent":
        return None
    if mode in ("fail", "unknown"):
        return packet[:2] + (b"\x81\x82" if mode == "fail" else b"\x81\x83") + b"\0\1\0\0\0\0\0\0" + question
    data = b""
    if kind == 1 and mode != "six":
        data = socket.inet_aton(HOST)
    elif kind == 28 and mode == "six":
        data = socket.inet_pton(socket.AF_INET6, HOST_SIX)
    answers = b"\xc0\x0c" + struct.pack(">HHIH", kind, 1, 5, len(data)) + data if data else b""
    return packet[:2] + b"\x81\x80\0\1" + struct.pack(">H", bool(data)) + b"\0\0\0\0" + question + answers


def real_server():
    for file in ("/run/systemd/resolve/resolv.conf", "/etc/resolv.conf"):
        try:
            for line in open(file):
                if line.startswith("nameserver") and ":" not in line and not line.split()[1].startswith("127."):
                    return line.split()[1]
        except OSError:
            pass
    return "1.1.1.1"


class Names(socketserver.BaseRequestHandler):
    world = None

    def handle(self):
        packet, line = self.request
        try:
            name = asked_name(packet)[0]
        except (IndexError, struct.error):
            return
        self.world.names.append(name)
        if name in SERVICES:
            told = named(packet, self.world.name_mode)
        else:
            with socket.socket(socket.AF_INET, socket.SOCK_DGRAM) as other:
                other.settimeout(4)
                other.sendto(packet, (real_server(), 53))
                try:
                    told = other.recv(4096)
                except TimeoutError:
                    told = None
        if told:
            line.sendto(told, self.client_address)


class Six(http.server.ThreadingHTTPServer):
    address_family = socket.AF_INET6


def serve(certificate, key, world=None, ports=(443, 80, DOOR, NAMES), names_at=NAMES_AT):
    """Everything at once, each on a thread of its own. Returns the servers, for closing them."""
    world = world or World()
    door = type("Services", (Door,), {"world": world})
    checks = type("Wishes", (Checks,), {"world": world})
    socketserver.ThreadingUDPServer.allow_reuse_address = True
    secure = http.server.ThreadingHTTPServer(("127.0.0.1", ports[0]), door)
    made = [secure, http.server.ThreadingHTTPServer(("127.0.0.1", ports[1]), door),
            http.server.ThreadingHTTPServer(("127.0.0.1", ports[2]), checks),
            socketserver.ThreadingUDPServer((names_at, ports[3]), type("Naming", (Names,), {"world": world}))]
    context = ssl.SSLContext(ssl.PROTOCOL_TLS_SERVER)
    context.load_cert_chain(certificate, key)
    try:
        made.append(Six(("::1", ports[0]), door))
        made[-1].socket = context.wrap_socket(made[-1].socket, server_side=True, do_handshake_on_connect=False)
    except OSError as failure:
        print("No newer addresses here:", failure, flush=True)
    secure.socket = context.wrap_socket(secure.socket, server_side=True, do_handshake_on_connect=False)
    for server in made:
        server.daemon_threads = True
        threading.Thread(target=server.serve_forever, daemon=True).start()
    return made


# ---- for the checks ----

def wish(path="", **body):
    """Says or asks something at the checks' door; returns all it knows."""
    asked = urllib.request.Request(f"http://127.0.0.1:{DOOR}/{path}", json.dumps(body).encode(),
                                   {"Content-Type": "application/json"})
    with urllib.request.build_opener(urllib.request.ProxyHandler({})).open(asked, timeout=20) as said:
        return json.loads(said.read())


def modes(**services):
    """modes(tmdb="slow", trakt="fine"); "all" is every service not named."""
    return wish("mode", **services)


def asked(service=None, since=0.0):
    return [one for one in wish()["asked"] if one["at"] >= since and service in (None, one["service"])]


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--certificate", required=True)
    parser.add_argument("--key", required=True)
    told = parser.parse_args()
    serve(told.certificate, told.key)
    print("ready", flush=True)
    threading.Event().wait()


if __name__ == "__main__":
    main()

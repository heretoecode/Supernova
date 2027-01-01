"""Check 56: the app with the pretend services.

Trakt: a sign-in that waits, is allowed, and is refused; access that has run out is renewed without a word; access taken
away is said, once, and the app goes on without it; a locked account; an account that answers that it is too busy. OMDb
with a good key and a bad one. TMDB's pages, IntroDB's pieces to skip. And from what the services were asked: nothing
goes unprotected, no token or password stands in an address, and nothing is asked over and over.
"""
import collections
import os
import re
import time

import cinema
import page as pages
import pretend
import remote
from remote import ask, press, shell

#: The most one service may be asked in any one minute. The app's own pace is far below it.
MOST_A_MINUTE = 120
SAME_ADDRESS = 12


def trusted():
    """The emulator is told to trust the pretend services' authority, as a tester would add one in its settings."""
    authority = os.environ.get("SUPERNOVA_AUTHORITY", "")
    if not authority:
        return False
    import subprocess
    hashed = subprocess.run(["openssl", "x509", "-inform", "PEM", "-subject_hash_old", "-noout", "-in", authority],
                            capture_output=True, text=True).stdout.strip()
    folder = "/data/misc/user/0/cacerts-added"
    remote.adb("push", authority, "/data/local/tmp/authority.pem")
    shell(f"mkdir -p {folder} && cp /data/local/tmp/authority.pem {folder}/{hashed}.0 && "
          f"chown -R system:system {folder} && chmod 755 {folder} && chmod 644 {folder}/{hashed}.0 && "
          f"restorecon -R {folder}")
    return True


def detour():
    """
    Every question after a name goes to the pretend name server. The emulator's own flag for that changes nothing on
    the newer images, whose wireless network has another name server; so Android's own firewall turns the questions.
    """
    shell("settings put global private_dns_mode off")
    for kind in ("udp", "tcp"):
        rule = f"OUTPUT -p {kind} --dport 53"
        turn = f"{rule} -j DNAT --to-destination {pretend.HOST}:{pretend.NAMES}"
        shell(f"iptables -t nat -C {turn} 2> /dev/null || iptables -t nat -I {turn}")
        shell(f"ip6tables -C {rule} -j REJECT 2> /dev/null || ip6tables -I {rule} -j REJECT")


def by_hosts_file():
    """The second way: Android's own list of names, with ours on it, laid over the one it came with."""
    lines = ["127.0.0.1 localhost", "::1 ip6-localhost"] + [f"{pretend.HOST} {name}" for name in pretend.SERVICES]
    written = "\\n".join(lines)
    shell(f"printf '{written}\\n' > /data/local/tmp/hosts && chmod 644 /data/local/tmp/hosts && "
          "chcon u:object_r:system_file:s0 /data/local/tmp/hosts")
    print("  by the hosts file:", shell("mount -o bind /data/local/tmp/hosts /system/etc/hosts 2>&1; "
                                        "cat /system/etc/hosts | tail -1"), flush=True)


def why():
    """What a person would look at to see why a name still leads elsewhere."""
    for command in ("id", "ping -c 1 -W 1 api.trakt.tv 2>&1 | head -3", f"ping -c 1 -W 1 {pretend.HOST} 2>&1 | head -3",
                    "iptables -t nat -L OUTPUT -n -v 2>&1 | head", "ip6tables -L OUTPUT -n -v 2>&1 | head -5",
                    "dumpsys dnsresolver 2>&1 | grep -iE 'server|private|netid|hosts' | head -12",
                    "ip address | grep inet; ip route show table all | head -12"):
        print(f"  $ {command}\n    " + shell(command).replace("\n", "\n    "), flush=True)


def astray():
    """The services whose real address the emulator would still go to."""
    return [name for name in pretend.SERVICES
            if f"({pretend.HOST})" not in shell(f"ping -c 1 -W 1 {name} 2>&1 | head -1")]


def led():
    """True once every service's name leads to the pretend ones; what Android remembered from before is dropped."""
    detour()
    for attempt in range(4):
        lost = astray()
        if not lost:
            return True
        print("  not at the pretend services:", ", ".join(lost), flush=True)
        if attempt == 0:
            why()
        if attempt == 1:
            by_hosts_file()
        for state in ("enable", "disable"):
            shell(f"cmd connectivity airplane-mode {state}")
            time.sleep(6)
    return False


def ready(bench):
    """The services as new, trusted, and the app started with them. Never with the real ones in their place."""
    pretend.wish("clear")
    if not trusted():
        raise SystemExit("pretend.sh has not run: there are no pretend services to ask")
    if not led():
        raise SystemExit("the emulator does not go to the pretend services, and the real ones are left in peace")
    bench.restart()
    time.sleep(5)


def sign_in(bench, allow=True):
    """Trakt's sign-in from Settings. True once the app has its token."""
    if not bench.tab("settings", "settings.tab.4"):
        return False
    if pages.reach("settings.preference.trakt_signin", limit=40) is None:
        return False
    press("ok", pause=5)
    shown = "KETTLE42" in " ".join(pages.look().texts()).replace(" ", "").replace("-", "")
    bench.measured["Trakt's code was shown"] = shown
    if not allow:
        return shown
    pretend.wish("trakt", allowed=True)
    for _ in range(20):
        time.sleep(1.5)
        if any("sync/last_activities" in one["address"] for one in pretend.asked("trakt")):
            break
    signed = any(one["authorised"] for one in pretend.asked("trakt"))
    press("back", pause=1.5)
    return signed


def too_often(asked):
    """[(service or address, how many)] of what was asked over and over. Pure."""
    found = []
    for service in {one["service"] for one in asked}:
        times = sorted(one["at"] for one in asked if one["service"] == service)
        most = max((sum(1 for other in times[at:at + 400] if other - start < 60) for at, start in enumerate(times)),
                   default=0)
        if most > MOST_A_MINUTE and service != "pictures":
            found.append((service, most))
    same = collections.Counter((one["service"], one["address"].partition("?")[0]) for one in asked
                               if one["method"] == "GET" and one["service"] not in ("pictures", "trakt"))
    found += [(service + address, times) for (service, address), times in same.items() if times > SAME_ADDRESS]
    return sorted(found)


def unsafe(asked):
    """[what is wrong] with how the services were asked: unprotected, or a secret in an address. Pure."""
    found = set()
    for one in asked:
        if not one["secure"]:
            found.add(f"{one['host']}{one['address'].partition('?')[0]} is asked without protection (http)")
        secret = re.search(r"(?i)[?&](access_token|token|password|client_secret|refresh_token|session_id)=",
                           one["address"])
        if secret:
            found.add(f"{one['host']}: “{secret[1]}” stands in the address")
        if pretend.TOKEN in one["address"] or pretend.REFRESH in one["address"]:
            found.add(f"{one['host']}: Trakt's token stands in the address")
    return sorted(found)


class Services:
    def __init__(self, bench):
        self.bench = bench

    def trakt(self):
        where = "Signing in to Trakt"
        self.bench.did(where + ", given up")
        if not sign_in(self.bench, allow=False):
            self.bench.find(where, "its code never shows", area="settings", serious=True,
                            evidence={"on the page": pages.look().texts()[:20],
                                      "asked": pretend.asked("trakt")[-5:]})
        press("back", pause=2)
        self.bench.alive(where)
        time.sleep(6)
        left = len(pretend.asked("trakt", time.time() - 4))
        if left:
            self.bench.find(where, f"given up, it goes on asking ({left} times in 4 s)", area="settings")
        self.bench.did(where)
        if not sign_in(self.bench):
            self.bench.find(where, "allowed on Trakt's side, the app never comes with its token", area="settings",
                            serious=True, evidence={"asked": pretend.asked("trakt")[-10:]})
            return
        self.expired()
        self.busy()
        self.locked()
        self.revoked()

    def used(self):
        """Something for which Trakt is asked: the app opened anew, and a title's page."""
        self.bench.restart()
        ask("open", words="Orchard")
        time.sleep(10)
        return pages.look()

    def expired(self):
        where = "Trakt's access has run out"
        self.bench.did(where)
        began = time.time()
        pretend.wish("trakt", expired=True)
        self.used()
        renewed = any(one["address"].startswith("/oauth/token") for one in pretend.asked("trakt", began))
        if not renewed:
            self.bench.find(where, "the app doesn't renew it", area="settings", serious=True)
        elif pretend.wish()["trakt"]["expired"]:
            self.bench.find(where, "it was renewed and still is not used", area="settings")
        self.bench.alive(where)

    def busy(self):
        where = "Trakt is too busy"
        self.bench.did(where)
        pretend.modes(trakt="busy")
        began = time.time()
        self.used()
        time.sleep(20)
        asked = len(pretend.asked("trakt", began))
        self.bench.measured["Trakt asked while too busy, times"] = asked
        if asked > 40:
            self.bench.find(where, f"it is asked {asked} times within half a minute all the same", area="settings")
        pretend.modes(trakt="fine")
        self.bench.alive(where)

    def locked(self):
        where = "Trakt has locked the account"
        self.bench.did(where)
        pretend.wish("trakt", locked=True)
        self.used()
        self.bench.measured["with the account locked, on the page"] = self.row()
        pretend.wish("trakt", locked=False)
        self.bench.alive(where)

    def row(self):
        """What Settings says of Trakt."""
        self.bench.tab("settings", "settings.tab.4")
        at = pages.reach("settings.preference.trakt_signin", limit=40)
        said = at.says_all() if at is not None else ""
        press("down", pause=0.6)
        said += " | " + " · ".join(words for words in remote.words()[0] if "Sign in to Trakt first" in words)
        self.bench.home()
        return said

    def revoked(self):
        where = "Access to Trakt taken away"
        self.bench.did(where)
        signed = self.row()
        pretend.wish("trakt", revoked=True)
        asked = False
        for _ in range(2):
            self.used()
            asked = asked or any("signed you out" in words for words in remote.words()[0])
            press("back", pause=1)
        said = self.row()
        self.bench.measured["Trakt's row before and after"] = [signed, said]
        self.bench.measured["Trakt has signed you out, asked"] = asked
        if said == signed and not asked:
            self.bench.find(where, f"Settings still says “{said}”", area="settings",
                            key="revoked", evidence={"asked": pretend.asked("trakt")[-8:]})
        began = time.time()
        self.used()
        again = len(pretend.asked("trakt", began))
        if again > 15:
            self.bench.find(where, f"it goes on asking, {again} times at one start", area="settings")
        pretend.wish("trakt", revoked=False, allowed=True)
        self.bench.alive(where)

    def omdb(self):
        for key, called in (("good0001", "a good key"), ("bad00001", "a bad key")):
            where = f"OMDb with {called}"
            self.bench.did(where)
            ask("pref", name="omdb_api_key", kind="words", value=key)
            began = time.time()
            self.bench.restart()
            ask("open", words="Ferry" if key.startswith("good") else "Lighthouse")
            time.sleep(12)
            asked = pretend.asked("omdb", began)
            self.bench.measured[where + ", asked"] = len(asked)
            said = " | ".join(pages.look().texts())
            if key.startswith("good") and asked and "7.4" not in said and "83" not in said:
                self.bench.measured[where + ", on the page"] = said[:400]
            if "Invalid" in said or "error" in said.lower():
                self.bench.find(where, "the service's own words stand on the page: " + said[:200], area="design")
            self.bench.alive(where)
        ask("pref", name="omdb_api_key", kind="gone", value="")

    def introdb(self):
        where = "IntroDB's pieces to skip"
        began = time.time()
        self.bench.home()
        ask("open", words="Kettle and Quill S01E01")
        time.sleep(5)
        press("ok", pause=3)
        if not cinema.started(30):
            self.bench.skip(where, "no episode plays")
            return
        cinema.choose("place", 8_000)
        time.sleep(5)
        asked = pretend.asked("introdb", began)
        self.bench.measured["IntroDB asked"] = [one["address"] for one in asked][:6]
        if not asked:
            self.bench.skip(where, "IntroDB was not asked; the made-up episodes may lack what it goes by")
        else:
            self.bench.did(where)
            if not pages.look().find(r"playback\.segment\.skip.*"):
                self.bench.find(where, "an intro from 0:10 to 0:25 is known, and no Skip shows at 0:12", area="player")
        self.bench.out_of_player()
        self.bench.alive(where)

    def asked_well(self):
        """What all the services were asked through all of it."""
        every = pretend.asked()
        self.bench.measured["questions"] = dict(collections.Counter(one["service"] for one in every))
        self.bench.did("how the services were asked")
        for what in unsafe(every):
            self.bench.find("What the services are asked", what, area="settings", serious=True)
        for what, times in too_often(every):
            self.bench.find("What the services are asked", f"{what} is asked {times} times", area="settings",
                            key="often|" + re.sub(r"\d+", "#", what))


def run(bench):
    ready(bench)
    check = Services(bench)
    check.trakt()
    check.omdb()
    check.introdb()
    check.asked_well()


def rehearsal(folder):
    """The services themselves, without their doors."""
    import sys
    from unittest import mock
    here = sys.modules[__name__]
    world = pretend.World()

    def wish(path="", **body):
        if path == "clear":
            world.fresh()
        elif path:
            (world.modes if path == "mode" else world.trakt).update(body)
        return {"asked": list(world.asked), "names": [], "trakt": world.trakt, "modes": world.modes}
    return [mock.patch.object(here, "trusted", lambda: True), mock.patch.object(pretend, "wish", wish)]

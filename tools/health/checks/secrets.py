"""Check 35: no password, key or server name where it shouldn't be (#351, #352).

Made-up logins are used everywhere the app takes one: a connection that works, one with a wrong password, one to a
server that doesn't exist, and a key typed with the app's own keyboard. Then the robot reads what the app leaves
behind: Android's log, the diagnostics report, a backup, its own files, files that other apps can read, notifications.
"""
import time

import leaks
import page as pages
import places
import remote
import servers
from remote import adb, ask, press, shell


def used(bench):
    """The logins, put to use."""
    machine = servers.Machine(bench.out / "server")
    servers.make(machine.folder / "A Film Behind A Login (2001).mkv", 1 << 20, 1)
    machine.permit()
    name, wrong = leaks.PLANTED["a user name"], leaks.PLANTED["another password"]
    machine.join("smb")
    ask("share", address=machine.address("sftp"), user=name, password=wrong, name="A wrong login")
    bench.did("a connection with a wrong password")
    for kind in ("smbj", "sftp", "ftp", "webdavs"):
        ask("share", address=f"{kind}://{leaks.PLANTED[leaks.ADDRESS[1]]}.example/films/", user=name,
            password=leaks.PLANTED["a password"], name="No such server")
        bench.did(f"a connection by {kind} to a server that isn't there")
        time.sleep(3)
    ask("copy", address=f"smbj://{leaks.PLANTED[leaks.ADDRESS[1]]}.example/films/Nothing.mkv")
    # Their folders are opened too: what fails there is written down with its reason
    if bench.tab("network", "semantic:tabs.1"):
        for _ in range(5):
            press("down", pause=0.6)
            press("ok", pause=6)
            press("back", pause=1.5)
    return machine


def typed(bench):
    """A key typed letter by letter on the app's own keyboard, and then left without saving."""
    if not bench.tab("settings", "settings.tab.4"):
        return
    if pages.reach("settings.preference.omdb_api_key", limit=50) is None:
        bench.skip("the OMDb key typed", "its row was not reached")
        return
    press("ok", pause=2)
    lost = places.write(leaks.PLANTED["an API key"])
    bench.did("a key typed on the keyboard")
    if lost:
        bench.skip("letters " + "".join(lost), "not found on the keyboard")
    time.sleep(2)
    press("back", "back", pause=1)


def report(bench, where, data, but=(), serious=True):
    bench.did("read: " + where)
    for kind, inside in sorted(leaks.inside(data)):
        if kind in but:
            continue
        bench.find(where, f"{kind} can be read in it" + (f", in {inside}" if inside else ""), area="diagnostics",
                   serious=serious, key=f"{where}|{kind}",
                   evidence={"just before it": leaks.around(data, leaks.PLANTED[kind])})


def ours(log):
    """Android's log without its own words about the robot's questions (adb writes down what it is asked)."""
    return "\n".join(line for line in log.splitlines()
                     if "HealthProbe" not in line and "am broadcast" not in line and "adbd" not in line)


def run(bench):
    adb("logcat", "-c")
    machine = used(bench)
    typed(bench)
    bench.alive("With made-up logins")
    report(bench, "Android's log", ours(adb("logcat", "-d", timeout=120)).encode())
    if remote.job("report", limit=180).get("saved"):
        report(bench, "The diagnostics report", remote.app_file("health-report.zip"))
    else:
        bench.skip("the diagnostics report", "it was not saved")
    ask("backup")
    time.sleep(20)
    for path, data in leaks.shared_files().items():
        backup = path.endswith(".zip")
        # A backup has to know its connections again; their addresses may be in it, their passwords may not
        report(bench, "A backup" if backup else "A file other apps can read", data, leaks.ADDRESS if backup else ())
    for path, data in leaks.own_files().items():
        found = leaks.inside(data)
        if any("password" in kind or "key" in kind for kind, _ in found):
            report(bench, "The app's own file " + path.rpartition("/")[2], data, leaks.ADDRESS)
    bench.did("the app's own files")
    report(bench, "Notifications", shell("dumpsys notification --noredact", timeout=60).encode())
    machine.close()

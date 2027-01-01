#!/usr/bin/env python3
"""The emulator's remote (0.160.3): adb, the keys, and what the app's own debug probe says about where it is."""
import collections
import json
import re
import subprocess
import time

APP = "app.supernova.player"
PROBE = APP + "/com.archos.mediacenter.video.diagnostics.HealthProbe"
MAIN = APP + "/com.archos.mediacenter.video.leanback.MainActivityLeanback"
KEYS = {"up": "DPAD_UP", "down": "DPAD_DOWN", "left": "DPAD_LEFT", "right": "DPAD_RIGHT", "ok": "DPAD_CENTER",
        "back": "BACK", "menu": "MENU", "play": "MEDIA_PLAY_PAUSE", "home": "HOME"}
#: What other remotes, keyboards and Android itself send; not on the owner's own remote, so the monkey leaves them.
MORE = {"forward": "MEDIA_FAST_FORWARD", "rewind": "MEDIA_REWIND", "stop": "MEDIA_STOP", "next": "MEDIA_NEXT",
        "previous": "MEDIA_PREVIOUS", "sleep": "SLEEP", "wake": "WAKEUP", "search": "SEARCH", "assist": "ASSIST"}
#: The last things done, so that every finding can say how to come to it (the test expansion).
trail = collections.deque(maxlen=60)


def adb(*arguments, timeout=60, raw=False):
    done = subprocess.run(["adb", *map(str, arguments)], capture_output=True, timeout=timeout)
    return done.stdout if raw else done.stdout.decode(errors="replace").strip()


def shell(command, timeout=60):
    return adb("shell", command, timeout=timeout)


def code(name):
    return KEYS.get(name) or MORE[name]


def press(*names, pause=0.35):
    for name in names:
        trail.append(name)
        shell("input keyevent KEYCODE_" + code(name))
        time.sleep(pause)


def begin(command):
    """A command on the television that isn't waited for; the caller ends it."""
    return subprocess.Popen(["adb", "shell", command], stdin=subprocess.DEVNULL, stdout=subprocess.DEVNULL,
                            stderr=subprocess.DEVNULL)


def hold(name, pause=0.8):
    """A long press."""
    trail.append("hold " + name)
    shell("input keyevent --longpress KEYCODE_" + code(name))
    time.sleep(pause)


def ask(question, **extras):
    """What the probe answers, or an empty dict when the app is too busy (or gone) to answer."""
    words = "".join(f" --es {name} '{value}'" for name, value in extras.items())
    if question in ("open", "card", "setup", "copy", "share", "fill", "people", "pref", "change", "type"):
        told = {name: "…" if name == "password" else value for name, value in extras.items()}
        trail.append(f"[{question} {told}]")
    try:
        reply = shell("am broadcast -f 32 --receiver-foreground --allow-background-activity-starts "
                      f"-n {PROBE} --es ask {question}{words}", timeout=30)
    except subprocess.TimeoutExpired:
        print(f"  {question}: no answer in 30 s; the app is {'running' if alive() else 'gone'}", flush=True)
        return {}
    answer = answered(reply)
    if not answer:
        print(f"  {question}: {reply.strip()[-600:]}", flush=True)
    return answer


def job(question, limit=600, **extras):
    """A job too long for one broadcast (0.161.1): asked once, then asked after until it is done."""
    ask(question, **extras)
    working = alive()
    until = time.time() + limit
    while time.time() < until:
        time.sleep(0.7)
        came = ask("result")
        if came.get("job") == question and not came.get("running"):
            return came
        if alive() != working:
            return {"job": question, "failed": "the app ended while it worked on it"}
    return {"job": question, "failed": f"no answer in {limit} s"}


def words():
    """Every word on the page in front, and how many rings say "wait"."""
    now = ask("words")
    return now.get("words", []), now.get("waiting", 0)


def answered(reply):
    """Android prints the answer as: Broadcast completed: result=0, data="{…}"."""
    found = re.search(r'result=0, data="(.*)"', reply, re.S)
    return json.loads(found.group(1)) if found else {}


def app_file(name):
    """A file the probe left in the app's own folder; only a debug build can be read like this."""
    return adb("exec-out", f"run-as {APP} cat files/{name}", raw=True)


def from_app(question, name, **extras):
    """For answers too long for a broadcast: the probe writes them to a file."""
    for _ in range(3):
        told = ask(question, **extras)
        if not told:
            return {}
        written = app_file(name).decode(errors="replace").strip()
        if "error" not in told and written.startswith(("{", "[")):
            return json.loads(written)
        time.sleep(2)
    print(f"  {question}: no answer could be read: {str(told)[:200]} {written[:200]}", flush=True)
    return {}


def state():
    return ask("state")


def focus(now=None):
    now = state() if now is None else now
    at = now.get("focus") or {}
    return at.get("tag") or at.get("words") or at.get("says") or at.get("type") or "nothing"


def settled(limit=8.0):
    """Waits until the page stops changing, and returns its state and how long that took."""
    started = time.time()
    before = state()
    while time.time() - started < limit:
        time.sleep(0.5)
        now = state()
        if now and (now.get("texts"), now.get("views"), focus(now)) == (before.get("texts"), before.get("views"),
                                                                       focus(before)):
            return now, round(time.time() - started, 1)
        before = now
    return before, limit


# #340: weighed the usual way, the app itself counts its views, and with a huge library that takes it many seconds. Android
# hands an app one such request at a time, so the check's next question waited behind it, and after ten seconds Android
# ended an app whose screen had answered all along. From outside, the app is not asked; its views are then not counted.
from_outside = False


def memory():
    """The app's memory in MB by kind, from dumpsys meminfo's summary."""
    return parsed_memory(shell("dumpsys meminfo " + ("--local " if from_outside else "") + APP))


def parsed_memory(text):
    kinds = {"Java Heap": "java", "Native Heap": "native", "Graphics": "graphics", "Code": "code",
             "TOTAL PSS": "total"}
    found = {}
    summary = text[text.find("App Summary"):]
    for words, name in kinds.items():
        line = re.search(re.escape(words) + r":\s+(\d+)", summary)
        if line:
            found[name] = round(int(line.group(1)) / 1024, 1)
    views = re.search(r"Views:\s+(\d+)", text)
    activities = re.search(r"Activities:\s+(\d+)", text)
    found["views"] = int(views.group(1)) if views else -1
    found["activities"] = int(activities.group(1)) if activities else -1
    return found


def alive():
    return shell("pidof " + APP).split()


def still_there():
    """Stops the run when the emulator itself has gone: every page after that would be blamed on the app."""
    if adb("get-state") != "device":
        raise SystemExit("The emulator itself has stopped (its own log is below); nothing after this was measured")


def screenshot(path):
    path.write_bytes(adb("exec-out", "screencap -p", raw=True))


def front():
    """The app and page in front: ("app.supernova.player", "MainActivityLeanback")."""
    # Android 11 and older call it mResumedActivity
    line = shell("dumpsys activity activities | grep -m1 -E '(top|m)ResumedActivity'")
    found = re.search(r" ([\w.]+)/([\w.$]*?)([\w$]+)[ }]", line)
    return (found.group(1), found.group(3)) if found else ("", "")


def open_again():
    """Its tile on the launcher: the library pages as they were; whatever stood on top of them is closed."""
    return shell("am start -W -a android.intent.action.MAIN -c android.intent.category.LEANBACK_LAUNCHER -n " + MAIN,
                 timeout=120)


def recent():
    """From the list of the apps used last (Home pressed twice), or as the TV wakes: what was in front comes back."""
    return ask("recent").get("tasks", 0)


def in_front(limit=20):
    """Waits until the app is in front with something under the remote; False if it never is."""
    until = time.time() + limit
    while time.time() < until:
        if front()[0] == APP and state().get("focus"):
            return True
        time.sleep(0.5)
    return False


def playing():
    """What the player itself says of its film: playing, paused, busy (it waits for its data), none; and its place in s.

    Android's media session can't be asked: the app never tells it the place, and "paused" was read as nothing at all.
    """
    now = ask("film")
    return now.get("state", "no answer"), round(now.get("at", -1000) / 1000, 1)


def like_a_tv():
    """On a phone's Android the app first asks for a size, which no television ever sees: answered beforehand."""
    if "true" in shell("pm has-feature android.software.leanback"):
        return
    ask("pref", name="user_defined_density", kind="number", value="320")
    ask("pref", name="user_defined_density_confirmed", kind="switch", value="true")
    time.sleep(1)


def open_app():
    """Starts the app cold and returns Android's own figure for the first picture, in ms."""
    shell("am force-stop " + APP)
    time.sleep(2)
    found = re.search(r"TotalTime: (\d+)", open_again())
    return int(found.group(1)) if found else -1

#!/usr/bin/env python3
"""The emulator's remote (0.160.3): adb, the keys, and what the app's own debug probe says about where it is."""
import json
import re
import subprocess
import time

APP = "app.supernova.player"
PROBE = APP + "/com.archos.mediacenter.video.diagnostics.HealthProbe"
MAIN = APP + "/com.archos.mediacenter.video.leanback.MainActivityLeanback"
KEYS = {"up": "DPAD_UP", "down": "DPAD_DOWN", "left": "DPAD_LEFT", "right": "DPAD_RIGHT", "ok": "DPAD_CENTER",
        "back": "BACK", "menu": "MENU", "play": "MEDIA_PLAY_PAUSE", "home": "HOME"}


def adb(*arguments, timeout=60, raw=False):
    done = subprocess.run(["adb", *map(str, arguments)], capture_output=True, timeout=timeout)
    return done.stdout if raw else done.stdout.decode(errors="replace").strip()


def shell(command, timeout=60):
    return adb("shell", command, timeout=timeout)


def press(*names, pause=0.35):
    for name in names:
        shell("input keyevent KEYCODE_" + KEYS[name])
        time.sleep(pause)


def ask(question, **extras):
    """What the probe answers, or an empty dict when the app is too busy (or gone) to answer."""
    words = "".join(f" --es {name} '{value}'" for name, value in extras.items())
    try:
        reply = shell(f"am broadcast --receiver-foreground -n {PROBE} --es ask {question}{words}", timeout=30)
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
    until = time.time() + limit
    while time.time() < until:
        time.sleep(0.7)
        came = ask("result")
        if came.get("job") == question and not came.get("running"):
            return came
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


def from_app(question, name):
    """For answers too long for a broadcast: the probe writes them to a file."""
    if not ask(question):
        return {}
    return json.loads(app_file(name).decode() or "{}")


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


def memory():
    """The app's memory in MB by kind, from dumpsys meminfo's summary."""
    return parsed_memory(shell("dumpsys meminfo " + APP))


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
    line = shell("dumpsys activity activities | grep -m1 topResumedActivity")
    found = re.search(r" ([\w.]+)/([\w.$]*?)([\w$]+)[ }]", line)
    return (found.group(1), found.group(3)) if found else ("", "")


def open_again():
    """As the launcher does it: a running app comes to the front as it was, a closed one starts."""
    shell("am start -W -a android.intent.action.MAIN -c android.intent.category.LEANBACK_LAUNCHER -n " + MAIN,
          timeout=120)


def playing():
    """What Android's media session says of the player: state (3 plays, 2 paused, 6 waiting for data), position in s."""
    line = shell("dumpsys media_session | grep -m1 'state=PlaybackState'")
    found = re.search(r"state=(?:\w+\()?(\d+)\)?, position=(\d+)", line)
    return (int(found.group(1)), int(found.group(2)) / 1000) if found else (0, -1.0)


def open_app():
    """Starts the app cold and returns Android's own figure for the first picture, in ms."""
    shell("am force-stop " + APP)
    time.sleep(2)
    reply = shell("am start -W -n " + MAIN, timeout=120)
    found = re.search(r"TotalTime: (\d+)", reply)
    return int(found.group(1)) if found else -1

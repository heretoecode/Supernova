"""Check 52: the health of the code while it runs.

Four things on every place of the app: which screen stays in memory after it is closed, by name; files or network used
on the thread that draws, with the line that did it (the #343 kind); how long anything there took, with what it was
doing; and frames, start-up time, opening time and memory against limits that fail the run.
"""
import time

import bench as benches
import page as pages
import places
import remote
from remote import ask, press, shell

#: Limits for this machine, which draws without a graphics chip: a start, a page opening (ms), a frozen frame, memory.
LIMITS = {"start": 13000, "opening": 6000, "work": 2000, "java": 300, "native": 420, "growth": 40}
AGAIN = 6
#: Closed for this long and still in memory, twice asked: held.
GONE_S = 20


def guarded():
    return remote.from_app("guarded", "health-guard.json")


def held(told, least=1):
    """{screen: how many} of closed screens that something still holds. One of each may be Android's own last. Pure."""
    counted = {}
    for one in told.get("held", []):
        if one["closed_for_s"] >= GONE_S:
            counted[one["screen"]] = counted.get(one["screen"], 0) + 1
    return {screen: count for screen, count in counted.items() if count > least}


def blamed(one):
    """The app's own line that did it, short enough to read. Pure."""
    lines = [line for line in one.get("stack", []) if line.startswith("com.archos.") and ".Health" not in line]
    return lines[0].rpartition("(")[2].rstrip(")") if lines else ""


def threads(bench, told):
    """What the drawing thread did that it shouldn't."""
    for one in told.get("wrong_thread", []):
        if not one["own"]:
            continue
        own = one["own"].rpartition(".")[0].rpartition(".")[2] + "." + one["own"].rpartition(".")[2]
        network = "Network" in one["kind"]
        what = "the network is used" if network else "files are read or written"
        bench.measured.setdefault("on the drawing thread", {})[own] = one["times"]
        if network or one["times"] >= 20:
            bench.find(one["page"] or "The app", f"{what} on the drawing thread by {own} ({blamed(one)}), "
                       f"{one['times']} times", area="diagnostics", key=f"thread|{own}", evidence=one, serious=network)
    for one in told.get("long_work", []):
        own = one["own"].rpartition(".")[0].rpartition(".")[2] + "." + one["own"].rpartition(".")[2]
        bench.measured.setdefault("long on the drawing thread, ms", {})[own or "Android's own"] = one["longest_ms"]
        if one["own"] and one["longest_ms"] > LIMITS["work"]:
            bench.find(one["page"] or "The app", f"{own} ({blamed(one)}) kept the drawing thread for "
                       f"{one['longest_ms']} ms", area="diagnostics", key=f"long|{own}", evidence=one)


def starts(bench):
    """Five cold starts, the first after installing left out."""
    took = []
    for _ in range(6):
        shell("am force-stop " + remote.APP)
        time.sleep(3)
        took.append(bench.restart())
    took = sorted(took[1:])
    bench.measured["cold starts, ms"] = took
    bench.did("cold starts")
    if took[len(took) // 2] > LIMITS["start"]:
        bench.find("Starting", f"half of the starts take longer than {took[len(took) // 2]} ms", area="diagnostics")


def each_place(bench):
    """Every place opened: how long until it stands still, its frames, its memory."""
    for place in places.all_places():
        ask("watch")
        fine = place.go(bench)
        press("down", "down", "up", pause=0.3)
        _, took = remote.settled()
        if not bench.alive(place.name):
            ask("guard")
            continue
        if not fine:
            bench.skip(place.name, "it could not be opened")
            continue
        seen = benches.watched()
        memory = remote.memory()
        bench.did(place.name)
        bench.measured.setdefault("places", {})[place.name] = {
            "frames": seen.get("frames"), "slow": seen.get("slow"), "frozen": seen.get("frozen"),
            "longest_ms": seen.get("longest_ms"), "still_after_s": round(took, 1), "memory": memory}
        for kind in ("java", "native"):
            if memory.get(kind, 0) > LIMITS[kind]:
                bench.find(place.name, f"its {kind} memory is {memory[kind]} MB, over {LIMITS[kind]}",
                           area="diagnostics", key="memory|" + kind)
        places.leave(bench)


def again_and_again(bench):
    """Every kind of screen opened and left six times; what it left behind is still there after the clean-up."""
    kinds = ["Film Details", "Show Details", "Player", "Search › results", "Settings › Playback", "Your own page",
             "Files › " + places.files_tabs()[0]]
    for place in [one for one in places.all_places() if one.name in kinds]:
        before = None
        for number in range(AGAIN):
            place.go(bench)
            places.leave(bench)
            bench.home()
            if number == 1:
                time.sleep(3)
                before = remote.memory()
        time.sleep(GONE_S + 5)
        told = guarded()
        after = remote.memory()
        bench.did(f"{place.name} opened and left {AGAIN} times")
        for screen, count in held(told).items():
            bench.find(place.name, f"{count} closed screens of the kind {screen} are still in memory",
                       area="diagnostics", key="leak|" + screen, evidence={"held": told["held"]})
        grew = after.get("native", 0) + after.get("java", 0) - before.get("native", 0) - before.get("java", 0)
        bench.measured.setdefault("grew, MB", {})[place.name] = round(grew, 1)
        if grew > LIMITS["growth"]:
            bench.find(place.name, f"opening and leaving it {AGAIN - 2} times leaves {grew:.0f} MB behind",
                       area="diagnostics", key="grew|" + place.name)
        if not bench.alive(place.name):
            ask("guard")


def scrolled(bench):
    """Frames while the remote is held down on a long page."""
    for name in ("Home", "Movies", "TV Shows"):
        place = next(one for one in places.all_places() if one.name == name)
        place.go(bench)
        ask("watch")
        for key in ("down", "down", "down", "up", "up"):
            remote.hold(key, pause=0.2)
        seen = benches.watched()
        bench.did(name + " scrolled")
        bench.measured.setdefault("scrolled", {})[name] = {key: seen.get(key) for key in
                                                           ("frames", "slow", "frozen", "longest_ms")}
        if seen.get("longest_ms", 0) > LIMITS["work"]:
            bench.find(name, f"scrolling stood still for {seen['longest_ms']} ms", area="diagnostics",
                       emulator="it draws without a graphics chip" if seen["longest_ms"] < 3000 else "",
                       key="scroll|" + name, evidence=seen)


def run(bench):
    starts(bench)
    places.ready(bench)
    ask("guard")
    each_place(bench)
    threads(bench, guarded())
    ask("guard")
    scrolled(bench)
    again_and_again(bench)
    threads(bench, guarded())
    if pages.look().focus is None:
        bench.find("Home", "nothing is under the remote after all of it", area="finding the way")

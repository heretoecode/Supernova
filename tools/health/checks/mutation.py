"""Check 58: mutation testing. Small faults are put into the app on purpose; do the tests notice?

Only lines the tests run are changed (the newest conformance's coverage says which): a comparison turned round, an "and"
made an "or", a yes made a no, one added where one was taken away, an answer swapped. Each change is compiled alone and
the tests that name its class are run with it. A change nobody notices is a fault the tests would let through as well.
The run goes on until its time is up, every night with other classes, and writes each unnoticed change to mutation.md. A
class is a finding when most of a good handful of faults pass unnoticed: the tests need looking at there, not the app.
"""
import concurrent.futures
import json
import os
import queue
import random
import re
import shutil
import subprocess
import time
import xml.etree.ElementTree as xml
from pathlib import Path

import javatests
import kept

#: Seconds, leaving time to compile everything first.
LONG = int(os.environ.get("SUPERNOVA_MUTATION_S", 4 * 3600))
AT_ONCE = int(os.environ.get("SUPERNOVA_MUTATION_JOBS", os.cpu_count() or 2))
EACH_CLASS = 12
#: A class with this many faults tried, and fewer than this share noticed, is a finding.
ENOUGH = 8
NOTICED = 0.4
TESTS_EACH = 6
CHANGES = [(" == ", " != "), (" != ", " == "), (" && ", " || "), (" || ", " && "), (" < ", " >= "), (" > ", " <= "),
           (" <= ", " > "), (" >= ", " < "), (" + 1", " - 1"), (" - 1", " + 1"), ("return true;", "return false;"),
           ("return false;", "return true;"), ("if (!", "if ("), (" * ", " / "), ("Math.max(", "Math.min("),
           ("Math.min(", "Math.max(")]


def places(text, ran):
    """Every (line, from, to) that could be changed in this source, on lines the tests run. Pure."""
    told = []
    for number, line in enumerate(text.splitlines(), 1):
        code = line.split(" // ")[0]
        if number not in ran or re.match(r"\s*(//|\*|/\*|@|import |package )", line) or '"' in code:
            continue
        told += [(number, before, after) for before, after in CHANGES if before in code]
    return told


def changed(text, place):
    """The source with one change made. Pure."""
    number, before, after = place
    lines = text.split("\n")
    lines[number - 1] = lines[number - 1].replace(before, after, 1)
    return "\n".join(lines)


def covered(report):
    """{source file of the app: the lines its tests run}."""
    newest = kept.artifacts(kept.EVIDENCE)
    if not newest:
        raise SystemExit("No conformance run's evidence is kept, so which lines the tests run isn't known")
    found = next(iter(kept.fetch(newest[0], kept.aside(report.folder) / "evidence").rglob("coverage.xml")), None)
    if found is None:
        raise SystemExit("The newest conformance run kept no coverage")
    return lines_run(found)


def lines_run(file):
    """{"com/…/Name.java": {lines}} out of a coverage report."""
    told, package = {}, ""
    for event, element in xml.iterparse(file, events=("start", "end")):
        if event == "start" and element.tag == "package":
            package = element.get("name")
        elif event == "end" and element.tag == "sourcefile":
            lines = {int(line.get("nr")) for line in element.iter("line") if int(line.get("ci", 0))}
            told[f"{package}/{element.get('name')}"] = lines
            element.clear()
    return told


def made_ready(report):
    """Everything compiled, and how Gradle would run the tests."""
    answer = (report.folder / "tests.json").resolve()
    fine, said = javatests.gradle("healthClassPath", "-I", str(javatests.HERE / "gradle/robot.gradle"), timeout=3000,
                                  environment={"SUPERNOVA_HEALTH_OUT": str(answer)},
                                  log=report.folder / "compiling.log")
    if not answer.exists():
        raise SystemExit(f"The app's tests didn't compile: {said[-1500:]}")
    ready = json.loads(answer.read_text())
    platforms = sorted(Path(os.environ["ANDROID_HOME"], "platforms").glob("*/android.jar"))
    return {**ready, "compile": [*ready["compile"], *map(str, platforms[-1:])]}


def tests_of(sources):
    """{class: the test classes that name it, those called after it first}."""
    told = {}
    names = {path.stem for path in sources}
    for path in sorted((javatests.APP / "src/test/java").rglob("*Test.java")):
        text = path.read_text(errors="replace")
        test = ".".join(path.relative_to(javatests.APP / "src/test/java").with_suffix("").parts)
        for name in names & set(re.findall(r"\b[A-Z]\w+", text)):
            told.setdefault(name, []).append((not path.stem.startswith(name), len(text), test))
    return {name: [test for _, _, test in sorted(those)[:TESTS_EACH]] for name, those in told.items()}


def tried(ready, over, tests, timeout):
    """Whether these tests pass with the classes of `over` in front. A test that hangs has noticed."""
    path = ":".join([str(over), *ready["classpath"]])
    try:
        done = subprocess.run(["java", *ready["jvm"], "-cp", path, "org.junit.runner.JUnitCore", *tests],
                              cwd=ready["folder"],
                              capture_output=True, text=True, timeout=timeout, errors="replace")
    except subprocess.TimeoutExpired:
        return False
    return done.returncode == 0


def compiled(ready, over, source, text):
    shutil.rmtree(over, ignore_errors=True)
    (over / "made").mkdir(parents=True)
    file = over / source.name
    file.write_text(text)
    path = ":".join([ready["classes"], *ready["compile"]])
    done = subprocess.run(["javac", "-nowarn", "-proc:none", "-g", "-encoding", "UTF-8", "-cp", path, "-d",
                           str(over / "made"),
                           str(file)], capture_output=True, text=True, timeout=300)
    return done.returncode == 0


def one_class(ready, place_of, source, chosen, tests, until):
    """What came of up to a dozen faults in one class, or None when its tests can't be run like this."""
    over = place_of.get()
    try:
        text = source.read_text()
        if time.monotonic() > until:
            return None
        began = time.monotonic()
        if not compiled(ready, over, source, text) or not tried(ready, over / "made", tests, 180):
            return None
        usual = time.monotonic() - began
        told = []
        for place in chosen:
            if time.monotonic() > until:
                break
            if compiled(ready, over, source, changed(text, place)):
                told.append((place, not tried(ready, over / "made", tests, 30 + 4 * usual)))
        return told
    finally:
        place_of.put(over)


def told_of(report, name, tests, came):
    missed = [(number, before.strip(), after.strip()) for (number, before, after), noticed in came if not noticed]
    share = 1 - len(missed) / len(came) if came else 1
    report.did(f"{name}: {len(came)} faults, {len(missed)} unnoticed")
    if len(came) >= ENOUGH and share < NOTICED:
        report.find(f"The tests of {name}",
                    f"{len(missed)} of {len(came)} faults put into it on purpose went unnoticed",
                    area="engine", key=f"mutation|{name}", evidence={"tests run": tests, "unnoticed": [
                        f"line {number}: “{before}” made “{after}”" for number, before, after in missed]})
    return missed


def run(report):
    ready = made_ready(report)
    until = time.monotonic() + LONG
    ran = covered(report)
    root = javatests.APP / "src/main/java"
    sources = {root / name: lines for name, lines in ran.items() if lines and (root / name).is_file()}
    tests = tests_of(sources)
    chance = random.Random(report.seed)
    every = []
    for source in sorted(sources):
        could = places(source.read_text(errors="replace"), sources[source])
        if could and source.stem in tests:
            every.append((source, chance.sample(could, min(EACH_CLASS, len(could)))))
    chance.shuffle(every)
    every = report.share(every)
    folders = queue.Queue()
    for number in range(AT_ONCE):
        folders.put((report.folder / f"over{number}").resolve())
    written, tried_, unnoticed = ["# Faults the tests let through", ""], 0, 0
    with concurrent.futures.ThreadPoolExecutor(AT_ONCE) as at_once:
        waiting = {at_once.submit(one_class, ready, folders, source, chosen, tests[source.stem], until): source
                   for source, chosen in every}
        for done in concurrent.futures.as_completed(waiting):
            name, came = waiting[done].stem, done.result()
            if came is None:
                if time.monotonic() < until:
                    report.skip(name, "its tests don't pass outside Gradle")
                continue
            missed = told_of(report, name, tests[name], came)
            tried_ += len(came)
            unnoticed += len(missed)
            written += [f"- `{name}` line {number}: “{before}” made “{after}”" for number, before, after in missed]
    report.measured["faults put in"] = tried_
    report.measured["faults noticed, %"] = round(100 * (1 - unnoticed / tried_), 1) if tried_ else None
    report.measured["classes that could be tried"] = len(every)
    (report.folder / "mutation.md").write_text("\n".join(written) + "\n")


def rehearsal(folder):
    import sys
    from unittest import mock
    here = sys.modules[__name__]
    root = javatests.APP / "src/main/java"
    some = {str(path.relative_to(root)): set(range(1, 9999)) for path in sorted(root.rglob("*Policy.java"))[:3]}
    return [mock.patch.object(here, "made_ready", lambda _: {}), mock.patch.object(here, "covered", lambda _: some),
            mock.patch.object(here, "compiled", lambda *_: True),
            mock.patch.object(here, "tried", lambda ready, over, tests, timeout: timeout == 180)]

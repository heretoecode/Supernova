#!/usr/bin/env python3
"""The app's own code, called without a television (the test expansion): classes of java/ run as tests on the build
machine.

They are laid among the app's tests only while the check runs, so conformance neither compiles nor counts them.
"""
import os
import shutil
import subprocess
from pathlib import Path

HERE = Path(__file__).resolve().parent
#: The workspace's app folder: this checkout on GitHub, a copy of it in a session's scratchpad.
APP = Path(os.environ.get("SUPERNOVA_APP", HERE.parents[1]))
PACKAGE = "com.archos.mediacenter.video.robot"
GRADLE = ["-PfoundationVerify", "-PsupernovaQa", "-Puniversal", "-Parm64only", "--no-configuration-cache",
          "-x", ":FileCoreLibrary:ndkBuild", "-x", ":MediaLib:ndkBuild"]


def gradle(*tasks, environment=None, timeout=3600, log):
    """(whether it went well, the end of what it said). All of it goes to the log: the tests have a lot to say."""
    more = os.environ.get("SUPERNOVA_GRADLE", "--no-daemon").split()
    log = Path(log)
    with log.open("w") as into:
        done = subprocess.run(["./gradlew", *tasks, *GRADLE, *more], cwd=APP, stdout=into, stderr=subprocess.STDOUT,
                              timeout=timeout, env={**os.environ, **(environment or {})})
    with log.open("rb") as told:
        told.seek(max(0, log.stat().st_size - 4000))
        return done.returncode == 0, told.read().decode(errors="replace")


def run(report, name, given, environment=None, timeout=3600):
    """Runs one class of java/ on what is given; what it wrote, or None with the reason kept as the check's failure."""
    there = APP / "src/test/java" / PACKAGE.replace(".", "/")
    laid = there / f"{name}.java"
    asked, answer = (report.folder / f"{name}.in").resolve(), (report.folder / f"{name}.out").resolve()
    asked.write_text(given)
    answer.unlink(missing_ok=True)
    try:
        there.mkdir(parents=True, exist_ok=True)
        shutil.copyfile(HERE / "java" / PACKAGE.replace(".", "/") / laid.name, laid)
        fine, said = gradle("testNoamazonReleaseUnitTest", "--tests", f"{PACKAGE}.{name}", timeout=timeout,
                            log=report.folder / f"{name}.log", environment={
                                "SUPERNOVA_HEALTH_IN": str(asked), "SUPERNOVA_HEALTH_OUT": str(answer),
                                "SUPERNOVA_HEALTH_SEED": str(report.seed), **(environment or {})})
    finally:
        # The one file laid there, and nothing else
        laid.unlink(missing_ok=True)
    if not answer.exists():
        raise SystemExit(f"{name} gave no answer (Gradle {'went well' if fine else 'failed'}): {said[-1500:]}")
    return answer.read_text()

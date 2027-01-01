#!/usr/bin/env python3
"""What is inside an APK (the test expansion), by Android's own aapt2 and the zip's own list. Reading only."""
import os
import re
import subprocess
import zipfile
from pathlib import Path

#: Names of ours that only the debug build may have in it.
DEBUG_ONLY = (b"HealthProbe", b"HealthSetUp", b"HealthWatch", b"HealthTitles")
PARTS = [("code", r".*\.dex$"), ("engine and other libraries", r"lib/"), ("pictures and layouts", r"res/"),
         ("text and tables", r"resources\.arsc$"), ("assets", r"assets/"), ("signing", r"META-INF/.*\.(SF|RSA|EC|MF)$")]


def aapt2(*words):
    tools = sorted(Path(os.environ["ANDROID_HOME"], "build-tools").glob("*/aapt2"),
                   key=lambda one: numbers(one.parent.name))
    done = subprocess.run([str(tools[-1]), *map(str, words)], capture_output=True, text=True, timeout=300,
                          errors="replace")
    if done.returncode:
        raise SystemExit(f"aapt2 {words[0]} {words[1]} failed: {done.stderr[:300]}")
    return done.stdout


def numbers(words):
    return [int(one) for one in re.findall(r"\d+", words)]


def parts(file):
    """{part: bytes as packed}."""
    told = {}
    with zipfile.ZipFile(file) as opened:
        for one in opened.infolist():
            part = next((called for called, names in PARTS if re.match(names, one.filename)), "the rest")
            told[part] = told.get(part, 0) + one.compress_size
    return told


def manifest(tree):
    """{permissions, features, components: {name: exported}, switches} out of aapt2's tree of the manifest. Pure."""
    told = {"permissions": set(), "features": set(), "components": {}, "switches": {}, "authorities": set(), "sdk": {}}
    current = {}
    elements = []
    for line in tree.splitlines():
        element = re.match(r"\s*E: ([\w.-]+)", line)
        if element:
            current = {"is": element[1]}
            elements.append(current)
            continue
        attribute = re.match(r"\s*A: (?:[\w./:-]+:)?(\w+)(?:\(0x[0-9a-f]+\))?=(.*)", line)
        if attribute:
            value = re.match(r'"((?:[^"\\]|\\.)*)"', attribute[2])
            current[attribute[1]] = value[1] if value else attribute[2].split(" ")[0]
    for one in elements:
        kind, name = one["is"], one.get("name", "")
        if kind.startswith("uses-permission"):
            told["permissions"].add(name)
        elif kind == "uses-feature":
            told["features"].add(name)
        elif kind == "uses-sdk":
            told["sdk"] = {key: one[key] for key in ("minSdkVersion", "targetSdkVersion") if key in one}
        elif kind in ("activity", "activity-alias", "service", "receiver", "provider"):
            told["components"][f"{kind} {name}"] = (one.get("exported") in ("true", "0xffffffff"),
                                                    one.get("permission", ""))
            told["authorities"].update(filter(None, one.get("authorities", "").split(";")))
        if kind in ("application", "manifest", "profileable"):
            for switch in ("debuggable", "testOnly", "shell", "allowNativeHeapPointerTagging"):
                if switch in one:
                    told["switches"][switch] = one[switch]
    return told


def texts(file):
    """{name: text} of the app's own English texts."""
    told = {}
    name = ""
    for line in aapt2("dump", "resources", file).splitlines():
        named = re.match(r"\s*resource 0x[0-9a-f]+ string/(\S+)", line)
        if re.match(r"\s*resource 0x", line):
            name = named[1] if named else ""
        elif name and (english := re.match(r'\s*\(\) "(.*)"', line)):
            told.setdefault(name, english[1])
    return told


def debug_names(file):
    """Which classes that belong in the debug build alone are in it."""
    found = set()
    with zipfile.ZipFile(file) as opened:
        for name in opened.namelist():
            if name.endswith(".dex"):
                code = opened.read(name)
                found.update(one.decode() for one in DEBUG_ONLY if one in code)
    return found


def facts(file):
    told = manifest(aapt2("dump", "xmltree", "--file", "AndroidManifest.xml", file))
    with zipfile.ZipFile(file) as opened:
        told["files"] = {one.filename: one.compress_size for one in opened.infolist()}
    told["size"] = Path(file).stat().st_size
    told["parts"] = parts(file)
    return told

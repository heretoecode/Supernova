"""Check 77: what changed in the APK.

The newest signed version beside the one signed before it: permissions, what other apps may open, the Android versions
it runs on, its libraries, files come and gone, and the size of each part. A permission more, something newly open to
other apps without one, or a jump in size is told as a finding for someone to say "yes, meant"; the rest is listed.
"""
import apk
import kept
from checks import apk as itself

JUMP = 1.05
#: A file this much bigger (or new and as big) is named, in KB.
NAMED_KB = 100


def libraries(facts):
    return {name for name in facts["files"] if name.startswith("lib/")}


def compared(new, old):
    """{what: what changed} between two versions' facts. Pure."""
    told = {"permissions asked for": sorted(new["permissions"] - old["permissions"]),
            "permissions given up": sorted(old["permissions"] - new["permissions"]),
            "features": sorted(new["features"] ^ old["features"]),
            "newly open to other apps": sorted(name for name, (open_, permission) in new["components"].items()
                                               if open_ and not old["components"].get(name, (False, ""))[0]),
            "no longer there": sorted(set(old["components"]) - set(new["components"])),
            "Android versions": [f"{key}: {old['sdk'].get(key)} to {value}" for key, value in new["sdk"].items()
                                 if old["sdk"].get(key) != value],
            "libraries come": sorted(libraries(new) - libraries(old)),
            "libraries gone": sorted(libraries(old) - libraries(new)),
            "KB more, by part": {part: (size - old["parts"].get(part, 0)) // 1024 for part,
                                 size in new["parts"].items()}}
    # Pictures have short made-up names that change with every build, so only what is big is told by name
    told["files grown"] = {name: f"{(size - old['files'].get(name, 0)) // 1024} KB more" for name, size
                           in new["files"].items() if size - old["files"].get(name, 0) > NAMED_KB * 1024}
    return told


def run(report):
    signed = kept.signed(kept.aside(report.folder) / "signed", most=6)
    if len(signed) < 2:
        report.skip("The version before", "only one signed version is kept")
        report.did(signed[0][0] if signed else "Nothing signed is kept")
        return
    (version, new_file), (before, old_file) = signed[:2]
    new, old = apk.facts(new_file), apk.facts(old_file)
    changes = compared(new, old)
    report.did(f"{version} beside {before}")
    report.measured[f"{version} beside {before}"] = {key: value for key, value in changes.items() if value}
    for permission in changes["permissions asked for"]:
        report.find(f"The signed {version}", f"it asks for a permission {before} didn't: {permission}", area="engine",
                    key=f"apk|permission|{permission}")
    for name in changes["newly open to other apps"]:
        guard = new["components"][name][1]
        if not guard:
            report.find(f"The signed {version}", f"other apps can now open {name}", area="engine",
                        key=f"apk|open|{name}")
    if new["size"] > old["size"] * JUMP:
        report.find(f"The size of {version}", f"{(new['size'] - old['size']) // 1024} KB more than {before}",
                    area="engine",
                    key="apk|jump", evidence={"parts": changes["KB more, by part"], "files": changes["files grown"]})


def rehearsal(folder):
    return itself.pretend(folder)

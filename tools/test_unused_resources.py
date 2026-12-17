"""0.159.1 item 10: no unreferenced layout or picture.

Every file in res/layout*, res/drawable* and res/mipmap* must be named somewhere else: Java or Kotlin code, another
resource, the manifest, Gradle, the tools, the workflows or the assets. Flags (region_*, lang_*) are loaded by name
through getIdentifier, so they are exempt; KEPT lists the few named only by library patches.
"""
import pathlib
import re
import unittest

ROOT = pathlib.Path(__file__).resolve().parent.parent
SOURCES = ["src", "res", "tools", ".github", "assets", "AndroidManifest.xml", "build.gradle"]
SUFFIXES = (".java", ".kt", ".xml", ".gradle", ".py", ".json", ".yml", ".txt", ".sh", ".patch")
BY_NAME = ("region_", "lang_")
KEPT = {"stat_notify_scraper"}
WORD = re.compile(r"[A-Za-z0-9_]+")


def resources(root):
    found = {}
    for folder in (root / "res").iterdir():
        if folder.is_dir() and folder.name.startswith(("layout", "drawable", "mipmap")):
            for path in folder.iterdir():
                found.setdefault(path.name.split(".")[0], set()).add(path)
    return found


def files(root):
    for name in SOURCES:
        path = root / name
        if path.is_file():
            yield path
        elif path.is_dir():
            for child in path.rglob("*"):
                if child.is_file() and child.name.endswith(SUFFIXES):
                    yield child


def unreferenced(root):
    owned = resources(root)
    seen = {}
    for path in files(root):
        text = path.read_text(encoding="utf-8", errors="ignore")
        for word in set(WORD.findall(text)):
            seen.setdefault(word, set()).add(path)
    unused = []
    for name, paths in sorted(owned.items()):
        if name.startswith(BY_NAME) or name in KEPT:
            continue
        if not seen.get(name, set()) - paths:
            unused.append(name)
    return unused


class UnusedResourcesTest(unittest.TestCase):
    def test_every_layout_and_picture_is_used(self):
        self.assertEqual([], unreferenced(ROOT))

    def test_the_check_catches_an_unused_layout(self):
        import tempfile
        with tempfile.TemporaryDirectory() as folder:
            root = pathlib.Path(folder)
            (root / "res/layout").mkdir(parents=True)
            (root / "res/layout/used_row.xml").write_text("<FrameLayout/>")
            (root / "res/layout/forgotten_row.xml").write_text("<FrameLayout/>")
            (root / "src").mkdir()
            (root / "src/Page.java").write_text("inflate(R.layout.used_row);")
            self.assertEqual(["forgotten_row"], unreferenced(root))


if __name__ == "__main__":
    unittest.main()

"""0.160.3: the app's file library may move on from the engine's only while the engine's own part stays the same."""
import importlib.util
import json
import subprocess
import tempfile
import unittest
from pathlib import Path

BUILD = Path(__file__).resolve().parent.parent / ".github" / "build"
SPEC = importlib.util.spec_from_file_location("workspace", BUILD / "prepare-supernova159-workspace.py")
workspace = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(workspace)


class LibraryPins(unittest.TestCase):
    def setUp(self):
        self.temporary = tempfile.TemporaryDirectory()
        self.addCleanup(self.temporary.cleanup)
        self.source = Path(self.temporary.name) / "library"
        (self.source / "jni").mkdir(parents=True)
        self.git("init", "-q")
        self.git("config", "uploadpack.allowAnySHA1InWant", "true")
        self.engine = self.commit("jni/reader.c", "the engine's part")

    def git(self, *arguments):
        command = ["git", "-C", str(self.source), "-c", "user.name=Test", "-c", "user.email=test@example.invalid",
                   "-c", "commit.gpgsign=false", *arguments]
        return subprocess.check_output(command, text=True).strip()

    def commit(self, name, text):
        (self.source / name).write_text(text)
        self.git("add", "-A")
        self.git("commit", "-q", "-m", name)
        return self.git("rev-parse", "HEAD")

    def fetch(self, commit):
        item = {"name": "Library", "repository": str(self.source), "commit": commit, "engine_commit": self.engine,
                "engine_source": ["jni"]}
        workspace.fetch(item, Path(self.temporary.name) / "Library")

    def test_the_apps_part_may_move_on(self):
        self.fetch(self.commit("Reader.java", "the app's part"))
        self.assertTrue((Path(self.temporary.name) / "Library" / "Reader.java").exists())

    def test_the_engines_part_may_not(self):
        with self.assertRaisesRegex(ValueError, "rebuild the engine"):
            self.fetch(self.commit("jni/reader.c", "changed"))

    def test_the_engine_was_built_from_the_commit_named(self):
        libraries = json.loads((BUILD / "libraries.json").read_text())["libraries"]
        modules = json.loads((BUILD / "engine-supernova159.lock.json").read_text())["modules"]
        engine = {item["name"]: item["commit"] for item in modules}
        for item in libraries:
            if item["name"] in engine:
                self.assertEqual(engine[item["name"]], item.get("engine_commit", item["commit"]), item["name"])


if __name__ == "__main__":
    unittest.main()

"""0.159.6: only the pinned engine is packed, and only into empty folders."""
import importlib.util
import json
import tarfile
import tempfile
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
spec = importlib.util.spec_from_file_location("engine_install", ROOT / ".github/build/install-supernova159-engine.py")
engine = importlib.util.module_from_spec(spec)
spec.loader.exec_module(engine)
ABI = "arm64-v8a"


class EngineInstallTests(unittest.TestCase):
    def setUp(self):
        self.temporary = tempfile.TemporaryDirectory()
        self.folder = Path(self.temporary.name)
        self.lock = self.folder / "lock.json"
        self.lock.write_text("{}")
        payload = self.folder / "payload"
        libraries = []
        for module, name in (("MediaLib", "libavos.so"), ("FileCoreLibrary", "libhelper.so")):
            path = payload / "libraries" / module / "libs" / ABI / name
            path.parent.mkdir(parents=True)
            path.write_text(name)
            libraries.append({"path": str(path.relative_to(payload / "libraries")), "sha256": engine.sha256(path)})
        (payload / "engine.json").write_text(json.dumps(
            {"source_commit": "abc", "lock_sha256": engine.sha256(self.lock), "libraries": libraries}))
        self.archive = self.folder / "engine.tar.gz"
        with tarfile.open(self.archive, "w:gz") as packed:
            packed.add(payload, arcname=".")
        self.release = {"source_commit": "abc", "archive_sha256": engine.sha256(self.archive)}

    def tearDown(self):
        self.temporary.cleanup()

    def install(self, **changes):
        engine.install(self.archive, self.folder / "root", self.folder / "evidence.json",
                       dict(self.release, **changes), self.lock)

    def test_the_pinned_engine_goes_in_with_its_receipt(self):
        self.install()
        installed = self.folder / "root/MediaLib/libs" / ABI / "libavos.so"
        self.assertEqual("libavos.so", installed.read_text())
        self.assertEqual("abc", json.loads((self.folder / "evidence.json").read_text())["engine"]["source_commit"])

    def test_another_archive_source_or_lock_is_refused(self):
        with self.assertRaises(ValueError):
            self.install(archive_sha256="0" * 64)
        with self.assertRaises(ValueError):
            self.install(source_commit="def")
        self.lock.write_text('{"changed": true}')
        with self.assertRaises(ValueError):
            self.install()

    def test_an_old_engine_left_behind_is_refused(self):
        old = self.folder / "root/MediaLib/libs" / ABI / "libold.so"
        old.parent.mkdir(parents=True)
        old.write_text("old")
        with self.assertRaises(ValueError):
            self.install()

    def test_the_emulators_engine_goes_into_its_own_folder(self):
        media = self.folder / "payload/libraries/MediaLib/libs"
        files = self.folder / "payload/libraries/FileCoreLibrary/libs"
        for folder in (media, files):
            (folder / ABI).rename(folder / "x86_64")
        receipt = json.loads((self.folder / "payload/engine.json").read_text())
        for item in receipt["libraries"]:
            item["path"] = item["path"].replace(ABI, "x86_64")
        (self.folder / "payload/engine.json").write_text(json.dumps(receipt))
        with tarfile.open(self.archive, "w:gz") as packed:
            packed.add(self.folder / "payload", arcname=".")
        engine.install(self.archive, self.folder / "root", self.folder / "evidence.json",
                       dict(self.release, archive_sha256=engine.sha256(self.archive)), self.lock, "x86_64")
        self.assertTrue((self.folder / "root/MediaLib/libs/x86_64/libavos.so").is_file())
        self.assertFalse((self.folder / "root/MediaLib/libs" / ABI).exists())


if __name__ == "__main__":
    unittest.main()

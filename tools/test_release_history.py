"""0.162.1: the app's own release history is complete, checked here as conformance checks it before it builds.

The last signed version had been moved into the history without its APK's proof, and only GitHub's run said so.
"""
import importlib.util
import json
import tempfile
import unittest
from pathlib import Path
from unittest.mock import patch

ROOT = Path(__file__).resolve().parents[1]
SPEC = importlib.util.spec_from_file_location("verify_next_qa", ROOT / ".github/build/verify-next-qa.py")
GATE = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(GATE)


class ReleaseHistoryTest(unittest.TestCase):
    def setUp(self):
        folder = tempfile.TemporaryDirectory()
        self.addCleanup(folder.cleanup)
        self.root = Path(folder.name)
        (self.root / "MediaLib").mkdir()
        video = self.root / "Video"
        video.mkdir()
        # The real one gets its Supernova names only as the build is prepared; that is the gate's other half.
        (video / "AndroidManifest.xml").write_text("<manifest/>")
        for shared in ("assets", "docs"):
            (video / shared).symlink_to(ROOT / shared)

    def test_this_version_may_be_built(self):
        self.assertEqual("In development; not a signed or accepted release", GATE.sources(self.root)["kind"])

    def test_a_signed_version_without_its_proof_is_refused(self):
        history = json.loads((ROOT / "assets/foundation/release-history.json").read_text())
        del history["history"][0]["apks"]
        with patch.object(GATE.json, "loads", return_value=history), self.assertRaisesRegex(ValueError, "evidence"):
            GATE.sources(self.root)


if __name__ == "__main__":
    unittest.main()

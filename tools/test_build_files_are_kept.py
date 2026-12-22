"""Every file a build names is in the repository.

`.github/build/` falls under an ignore rule, so a new file there is easily left behind: it works on the machine that
wrote it, and the build stops within seconds (0.160.5's first conformance run, 22 Dec 2026).
"""
import re
import subprocess
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
# Made by a build step, not kept.
MADE = {".github/build/supernova146-jetty"}


class BuildFilesAreKeptTest(unittest.TestCase):

    def test_every_file_a_workflow_or_script_names_is_kept(self):
        kept = set(subprocess.run(["git", "ls-files"], cwd=ROOT, capture_output=True, text=True, check=True)
                   .stdout.splitlines())
        named = set()
        for place in (*(ROOT / ".github" / "workflows").glob("*.yml"), ROOT / "build.gradle"):
            named.update(re.findall(r"\.github/build/[\w./-]*\w\.(?:gradle|json|py|sh|xml|txt|pro|patch)\b",
                                    place.read_text(encoding="utf-8")))
        self.assertGreater(len(named), 5)
        self.assertEqual([], sorted(named - kept - MADE), "add them with: git add -f")


if __name__ == "__main__":
    unittest.main()

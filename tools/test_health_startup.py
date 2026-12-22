"""0.160.5 item 2: the start-up profile holds only the released app's own code, and comes whole out of the log."""
import contextlib
import io
import sys
import tempfile
import unittest
from pathlib import Path
from unittest import mock

sys.path.insert(0, str(Path(__file__).resolve().parent / "health"))
import startup  # noqa: E402

SAID = """HSPLcom/archos/mediacenter/video/leanback/PreviewCardPresenter;->onBindViewHolder(Ljava/lang/Object;)V
Lcom/archos/mediacenter/video/leanback/PreviewCardPresenter;
HSPLandroidx/leanback/widget/GridLayoutManager;->onLayoutChildren()V
HSPLcom/archos/mediacenter/video/diagnostics/HealthProbe;->onReceive()V
PLleakcanary/AppWatcher;->install()V
HSPLjava/lang/String;->length()I
[Lcom/archos/mediacenter/video/leanback/PreviewIcon;
HSPLandroidx/leanback/widget/GridLayoutManager;->onLayoutChildren()V
=== profile header
"""


class StartUpProfileTest(unittest.TestCase):
    def test_only_the_released_apps_code_each_line_once(self):
        self.assertEqual([
            "HSPLandroidx/leanback/widget/GridLayoutManager;->onLayoutChildren()V",
            "HSPLcom/archos/mediacenter/video/leanback/PreviewCardPresenter;->onBindViewHolder(Ljava/lang/Object;)V",
            "Lcom/archos/mediacenter/video/leanback/PreviewCardPresenter;",
        ], startup.rules(SAID))

    def test_the_files_come_back_out_of_the_log(self):
        folder = Path(tempfile.mkdtemp())
        lines = [f"HSPLcom/archos/Example{number};->run{number * 7919}()V" for number in range(4000)]
        said = io.StringIO()
        with mock.patch.object(startup, "focus", return_value="Home"), contextlib.redirect_stdout(said):
            startup.keep(folder / "baseline-prof.txt", lines)
            startup.keep(folder / "startup-prof.txt", lines[:9])
        log = folder / "log"
        log.write_text("".join("2026-12-22T10:00:00Z " + line + "\n" for line in said.getvalue().splitlines()))
        with mock.patch.object(startup, "KEPT_IN", folder / "kept"), contextlib.redirect_stdout(io.StringIO()):
            startup.read(log)
        self.assertEqual("\n".join(lines) + "\n", (folder / "kept" / "baseline-prof.txt").read_text())
        self.assertEqual("\n".join(lines[:9]) + "\n", (folder / "kept" / "startup-prof.txt").read_text())


if __name__ == "__main__":
    unittest.main()

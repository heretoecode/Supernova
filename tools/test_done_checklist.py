"""Proof, or it isn't done (owner, 30 Nov 2026; CLAUDE.md Definition of done 7).

Reads the DONE_CHECKLIST.md of 0.158 to 0.163. Every table row is: item | test | render | status. A row whose status is "done"
must name at least one test that exists in src/test (a class, or Class.method with the method present in that class)
and at least one render that a test writes (a PreviewPagesTest.capture name), a render kept in
docs/0.158/proof/renders/, or a file committed in the repository.
Rows marked anything else ("not proven", "not started", "in progress", "held back", ...) pass: this check catches
false claims only, never stops an honest run.
"""
import pathlib
import re
import unittest

ROOT = pathlib.Path(__file__).resolve().parent.parent
CHECKLIST = ROOT / "docs" / "0.158" / "DONE_CHECKLIST.md"
CHECKLISTS = [CHECKLIST] + [ROOT / "docs" / version / "DONE_CHECKLIST.md" for version in ("0.159", "0.160", "0.161", "0.162", "0.163")]
CHECKLISTS.append(ROOT / "docs" / "0.162" / "DONE_CHECKLIST_0162_2.md")
TESTS = ROOT / "src" / "test" / "java"
RENDERS = ROOT / "docs" / "0.158" / "proof" / "renders"
DONE = "done"


def rows(text):
    """Table rows (item, test, render, status), skipping the header and its rule."""
    found = []
    for line in text.splitlines():
        line = line.strip()
        if not line.startswith("|") or not line.endswith("|"):
            continue
        cells = [cell.strip() for cell in line[1:-1].split("|")]
        if len(cells) != 4:
            continue
        if cells[0].lower() == "item" or set(cells[0]) <= set("-: "):
            continue
        found.append(tuple(cells))
    return found


def names(cell):
    """Backticked names in a cell, or the cell's comma-separated words when none are backticked."""
    quoted = re.findall(r"`([^`]+)`", cell)
    if quoted:
        return [name.strip() for name in quoted if name.strip()]
    return [word.strip() for word in cell.split(",") if word.strip() and word.strip() not in ("-", "—")]


def test_sources():
    return {path.stem: path.read_text(encoding="utf-8", errors="replace") for path in TESTS.rglob("*.java")}


def test_exists(name, sources):
    if "." in name:
        cls, method = name.split(".", 1)
    else:
        cls, method = name, None
    source = sources.get(cls)
    if source is None:
        return False
    if method is None:
        return True
    return re.search(r"void\s+" + re.escape(method) + r"\s*\(", source) is not None


def render_exists(name, sources):
    stem = name[:-4] if name.endswith(".png") else name
    capture = re.compile(r"(?:capture(?:Menu)?|saveWithMenu|save|picture)\([^;]*\"" + re.escape(stem) + r"\"")
    if any(capture.search(source) for source in sources.values()):
        return True
    if (ROOT / name).is_file():
        return True
    return (RENDERS / (stem + ".png")).is_file()


def problems(text, sources):
    found = []
    for item, tests, renders, status in rows(text):
        if status.strip().lower() != DONE:
            continue
        test_names = names(tests)
        render_names = names(renders)
        if not test_names:
            found.append(f"{item}: marked done but names no test")
        for name in test_names:
            if not test_exists(name, sources):
                found.append(f"{item}: test {name} not found in src/test")
        if not render_names:
            found.append(f"{item}: marked done but has no render")
        for name in render_names:
            if not render_exists(name, sources):
                found.append(f"{item}: render {name} is neither written by a test nor in the repository")
    return found


class DoneChecklistTest(unittest.TestCase):
    def test_checklist_exists_with_r2_and_dt3_first(self):
        self.assertTrue(CHECKLIST.is_file(), "docs/0.158/DONE_CHECKLIST.md is missing")
        first = [row[0] for row in rows(CHECKLIST.read_text(encoding="utf-8"))][:2]
        self.assertEqual(2, len(first))
        self.assertIn("R2", first[0])
        self.assertIn("DT3", first[1])

    def test_no_false_done(self):
        sources = test_sources()
        for checklist in CHECKLISTS:
            found = problems(checklist.read_text(encoding="utf-8"), sources)
            self.assertEqual([], found, checklist.name + ":\n" + "\n".join(found))

    def test_checker_catches_false_claims(self):
        sources = {"RealTest": 'void provesIt() { PreviewPagesTest.capture(root, "real-render"); }'}
        table = "\n".join([
            "| Item | Test | Render | Status |",
            "| --- | --- | --- | --- |",
            "| A | `RealTest.provesIt` | `real-render` | done |",
            "| B | `MissingTest` | `real-render` | done |",
            "| C | `RealTest.noSuchMethod` | `real-render` | done |",
            "| D | `RealTest` | — | done |",
            "| E | — | `real-render` | done |",
            "| F | — | — | not proven |",
        ])
        found = problems(table, sources)
        self.assertEqual(4, len(found), found)
        self.assertFalse(any(line.startswith("A:") or line.startswith("F:") for line in found))


if __name__ == "__main__":
    unittest.main()

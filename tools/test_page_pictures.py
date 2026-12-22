"""0.160.5 item 1: every page's approved pictures are listed, unswapped and really compared."""
import json
import re
import tempfile
import unittest
from pathlib import Path

try:
    from PIL import Image, ImageDraw
    import page_pictures as pictures
except ImportError:
    try:
        from tools import page_pictures as pictures
    except ImportError:
        pictures = None

ROOT = Path(__file__).resolve().parent.parent


@unittest.skipIf(pictures is None, "Pillow not installed")
class PagePicturesTest(unittest.TestCase):
    def test_every_page_sheet_has_its_pictures(self):
        listing = pictures.listed()
        sheets = {sheet.stem for sheet in (ROOT / "docs" / "design" / "pages").glob("*.md")}
        self.assertEqual(sheets, set(listing["pages"]) | set(listing["not_built"]))
        for page, states in listing["pages"].items():
            self.assertGreaterEqual(len(states), 6, page)

    def test_no_picture_was_swapped_without_a_reason(self):
        names = set()
        listed = set()
        for page, state in pictures.every(pictures.listed()):
            name = state["picture"]
            self.assertNotIn(name, names)
            names.add(name)
            path = pictures.kept(pictures.APPROVED, page, name)
            listed.add(path)
            self.assertEqual(state["sha256"], pictures.sha256(path), f"{name}: use tools/page_pictures.py --approve")
            self.assertGreaterEqual(len(state["why"].split()), 2, name)
            self.assertRegex(state["approved"], r"^\d{1,2} [A-Z][a-z]{2} \d{4}$")
            for part in state.get("left_out", ()):
                self.assertTrue(part["why"], name)
        self.assertEqual(listed, set(pictures.APPROVED.rglob("*.webp")))

    def test_conformance_compares_them(self):
        steps = (ROOT / ".github" / "workflows" / "supernova-0157-conformance.yml").read_text()
        self.assertTrue(re.search(r"python3 tools/page_pictures\.py", steps))

    def setUp(self):
        self.folder = Path(tempfile.mkdtemp())
        self.renders = self.folder / "renders"
        self.renders.mkdir()
        page = Image.new("RGBA", (400, 200), (0, 0, 0, 255))
        ImageDraw.Draw(page).rectangle((20, 20, 120, 60), fill=(255, 255, 255, 255))
        page.save(self.renders / "page.png")
        state = {"state": "At rest", "picture": "page"}
        pictures.store(self.folder, "HOME", state, self.renders / "page.png", "the first picture")
        pictures.save(self.folder, {"pages": {"HOME": [state]}, "not_built": []})

    def wrong(self):
        return pictures.compare(self.folder, self.renders, self.folder / "report")

    def test_the_same_picture_passes_and_a_moved_box_fails(self):
        self.assertEqual([], self.wrong())
        moved = Image.new("RGBA", (400, 200), (0, 0, 0, 255))
        ImageDraw.Draw(moved).rectangle((20, 26, 120, 66), fill=(255, 255, 255, 255))
        moved.save(self.renders / "page.png")
        self.assertRegex(self.wrong()[0], r"HOME › At rest \(page\): 1,212 pixels differ, between \(20, 20\)")
        self.assertTrue((self.folder / "report" / "page-3-where.png").exists())

    def test_a_machines_own_rounding_passes(self):
        close = Image.new("RGBA", (400, 200), (2, 2, 2, 255))
        ImageDraw.Draw(close).rectangle((20, 20, 120, 60), fill=(253, 253, 253, 255))
        close.save(self.renders / "page.png")
        self.assertEqual([], self.wrong())

    def test_a_missing_or_resized_picture_fails(self):
        (self.renders / "page.png").unlink()
        self.assertIn("no longer draw it", self.wrong()[0])
        Image.new("RGBA", (400, 210)).save(self.renders / "page.png")
        self.assertIn("was 400 × 200, now 400 × 210", self.wrong()[0])

    def test_only_the_part_left_out_may_change(self):
        listing = json.loads((self.folder / "pictures.json").read_text())
        listing["pages"]["HOME"][0]["left_out"] = [{"box": [200, 100, 100, 50], "why": "today's date"}]
        pictures.save(self.folder, listing)
        page = Image.open(self.renders / "page.png")
        ImageDraw.Draw(page).rectangle((200, 100, 299, 149), fill=(255, 0, 0, 255))
        page.save(self.renders / "page.png")
        self.assertEqual([], self.wrong())
        ImageDraw.Draw(page).rectangle((300, 100, 340, 149), fill=(255, 0, 0, 255))
        page.save(self.renders / "page.png")
        self.assertEqual(1, len(self.wrong()))


if __name__ == "__main__":
    unittest.main()

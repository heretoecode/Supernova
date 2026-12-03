"""Checks the P45 comparison on made-up pictures: a picture matches itself, a moved panel does not."""
import unittest

from PIL import Image, ImageDraw

import design_compare


def picture(panel_left):
    image = Image.new("RGB", (960, 540), (22, 24, 28))
    draw = ImageDraw.Draw(image)
    draw.rectangle((panel_left, 90, panel_left + 640, 450), outline=(255, 255, 255), width=2, fill=(0, 0, 0))
    return image


def mockup(panel_left):
    """At 1920 x 1080 with a thin frame and a caption strip, as the mock-ups are."""
    image = picture(panel_left).resize((1920, 1080))
    draw = ImageDraw.Draw(image)
    draw.rectangle((0, 0, 1919, 1079), outline=(200, 200, 200), width=2)
    draw.rectangle((0, 1000, 1919, 1079), fill=(30, 30, 30))
    draw.text((960, 1030), "29 · caption", fill=(255, 255, 255))
    return image


class DesignCompareTest(unittest.TestCase):
    def test_a_render_like_its_mockup_passes(self):
        layout, tone = design_compare.scores(picture(160), mockup(160))
        self.assertEqual("like the design", design_compare.verdict(layout, tone), (layout, tone))

    def test_a_moved_panel_is_flagged(self):
        layout, tone = design_compare.scores(picture(20), mockup(300))
        self.assertEqual("not like the design", design_compare.verdict(layout, tone), (layout, tone))


if __name__ == "__main__":
    unittest.main()

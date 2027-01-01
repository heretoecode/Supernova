"""Every video format with a decoder on board is switched on for the build (Supernova #397: Theora wasn't)."""

import re
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent


class VideoFormats(unittest.TestCase):
    def test_theora_is_switched_on(self):
        makefile = (ROOT / "codecs.mk").read_text()
        source = (ROOT / "Source" / "codec_ffmpeg_video.c").read_text(errors="replace")
        switch = re.search(r"#ifdef (\w+)\nSTREAM_REGISTER_DEC_VIDEO\( VIDEO_FORMAT_THEORA", source).group(1)
        self.assertRegex(makefile, r"DEFINES \+= -D" + switch + r"\b")

    def test_and_so_is_the_file_it_comes_in(self):
        makefile = (ROOT / "codecs.mk").read_text()
        for name, line in (("file_type.c", r'\{ "OGV"'), ("stream_parser_ffmpeg.c", r"STREAM_REGISTER_PARSER\( ETYPE_OGV")):
            source = (ROOT / "Source" / name).read_text(errors="replace")
            switch = re.search(r"#ifdef (\w+)\n\s*" + line, source).group(1)
            self.assertRegex(makefile, r"DEFINES \+= -D" + switch + r"\b")


if __name__ == "__main__":
    unittest.main()

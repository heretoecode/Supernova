import pathlib
import subprocess
import tempfile
import unittest

ROOT = pathlib.Path(__file__).resolve().parents[1]


class DvdSubtitleColoursTest(unittest.TestCase):
    def test_letters_are_light_and_their_edge_is_dark(self):
        with tempfile.TemporaryDirectory() as folder:
            executable = pathlib.Path(folder) / 'dvd-colours'
            subprocess.run(['cc', '-std=c11', '-Wall', '-Wextra', '-Werror', '-fsanitize=undefined',
                            '-I', str(ROOT / 'Include'), str(ROOT / 'test/dvd_subtitle_colours.c'), '-o', str(executable)],
                           check=True)
            subprocess.run([str(executable)], check=True)


if __name__ == '__main__':
    unittest.main()

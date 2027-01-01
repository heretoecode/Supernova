import pathlib
import subprocess
import tempfile
import unittest

ROOT = pathlib.Path(__file__).resolve().parents[1]


class VideoRotationTest(unittest.TestCase):
    def test_a_phone_film_stands_upright(self):
        with tempfile.TemporaryDirectory() as folder:
            executable = pathlib.Path(folder) / 'video-rotation'
            subprocess.run(['cc', '-std=c11', '-Wall', '-Wextra', '-Werror', '-fsanitize=undefined',
                            '-I', str(ROOT / 'Include'), str(ROOT / 'test/video_rotation.c'), '-o', str(executable)],
                           check=True)
            subprocess.run([str(executable)], check=True)


if __name__ == '__main__':
    unittest.main()

import pathlib
import subprocess
import tempfile
import unittest

ROOT = pathlib.Path(__file__).resolve().parents[1]


class AudioBoostTest(unittest.TestCase):
    def test_a_change_of_boost_eases_in_without_a_jump(self):
        self.passes('audio_boost')

    def test_voices_are_lifted_above_the_rest(self):
        self.passes('audio_dialogue')

    def passes(self, name):
        with tempfile.TemporaryDirectory() as folder:
            executable = pathlib.Path(folder) / name
            subprocess.run(['cc', '-std=gnu11', '-Wall', '-Wextra', '-Werror', '-fsanitize=undefined', '-pthread',
                            '-I', str(ROOT / 'Include'), str(ROOT / 'test' / (name + '.c')), '-o', str(executable), '-lm'],
                           check=True)
            subprocess.run([str(executable)], check=True)


if __name__ == '__main__':
    unittest.main()

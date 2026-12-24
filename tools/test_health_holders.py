"""Check 8's reader of a heap: a small one made here, in Android's own format."""
import struct
import sys
import tempfile
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent / "health"))
import holders  # noqa: E402


def record(tag, body):
    return struct.pack(">BII", tag, 0, len(body)) + body


def described(owner, parent, statics, fields):
    entry = struct.pack(">BIIIIIIIII", 0x20, owner, 0, parent, 0, 0, 0, 0, 0, 0)
    entry += struct.pack(">HH", 0, len(statics))
    entry += b"".join(struct.pack(">IBI", name, 2, value) for name, value in statics)
    entry += struct.pack(">H", len(fields))
    return entry + b"".join(struct.pack(">IB", name, kind) for name, kind in fields)


def small_heap():
    """A Page holds one library, a static of Loader another; a list's array holds the Page."""
    words = {1: "app/Loader$Snapshot", 2: "app/Page", 3: "app/Loader", 4: "snapshot", 5: "cached", 6: "width",
             7: "app/Page[]"}
    file = b"JAVA PROFILE 1.0.3\0" + struct.pack(">IQ", 4, 0)
    file += b"".join(record(1, struct.pack(">I", key) + word.encode()) for key, word in words.items())
    file += b"".join(record(2, struct.pack(">IIII", 0, owner, 0, name))
                     for owner, name in ((0x100, 1), (0x200, 2), (0x300, 3), (0x700, 7)))
    body = struct.pack(">BI", 0xFF, 0x1001)
    body += struct.pack(">BII", 0xFE, 0, 0)
    body += described(0x100, 0, [], [(6, 10)])
    body += described(0x200, 0, [], [(6, 11), (4, 2)])
    body += described(0x300, 0, [(5, 0x1002)], [])
    body += struct.pack(">BIIIIi", 0x21, 0x1001, 0, 0x100, 4, 9)
    body += struct.pack(">BIIIIi", 0x21, 0x1002, 0, 0x100, 4, 9)
    body += struct.pack(">BIIIIqI", 0x21, 0x2001, 0, 0x200, 12, 7, 0x1001)
    body += struct.pack(">BIIIII", 0x22, 0x3001, 0, 1, 0x700, 0x2001)
    body += struct.pack(">BIIIB", 0x23, 0x4001, 0, 1000, 8) + bytes(1000)
    return file + record(0x1C, body)


class HoldersTest(unittest.TestCase):
    def test_says_what_weighs_most_and_who_holds_each_library(self):
        heap = holders.Heap(small_heap())
        self.assertEqual((1, "byte[]"), holders.heaviest(heap)[0][1:])
        held = holders.holders(heap, {0x1001, 0x1002, 0x2001})
        self.assertEqual([(0x2001, "app.Page.snapshot")], held[0x1001])
        self.assertEqual([(0x300, "static app.Loader.cached")], held[0x1002])
        self.assertEqual([(0x3001, "app.Page[]")], held[0x2001])

    def test_the_whole_of_it_runs_on_a_file(self):
        with tempfile.NamedTemporaryFile(suffix=".hprof") as file:
            Path(file.name).write_bytes(small_heap())
            holders.main(file.name, ["Loader$Snapshot"])


if __name__ == "__main__":
    unittest.main()

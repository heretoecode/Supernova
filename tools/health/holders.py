#!/usr/bin/env python3
"""What a big library's memory is made of (check 8): the kinds of object that weigh most, and who holds each library.

holders.py <heap.hprof> <class name ending>... prints the heaviest classes, then for every object of the classes named
the fields that point at it. Reads Android's own heap format; needs nothing installed.
"""
import collections
import mmap
import struct
import sys

SIZES = {2: 4, 4: 1, 5: 2, 6: 4, 7: 8, 8: 1, 9: 2, 10: 4, 11: 8}
ROOTS = {0xFF: 0, 0x01: 4, 0x02: 8, 0x03: 8, 0x04: 4, 0x05: 0, 0x06: 4, 0x07: 0, 0x08: 8, 0x89: 0, 0x8A: 0, 0x8B: 0,
         0x8C: 0, 0x8D: 0, 0x8E: 8}


class Heap:
    """The heap's classes and objects, read once from start to end."""

    def __init__(self, data):
        self.data = data
        self.names = {}
        self.class_names = {}
        self.fields = {}
        self.parents = {}
        self.statics = {}
        start = data.find(b"\0") + 1
        self.width = struct.unpack_from(">I", data, start)[0]
        if self.width != 4:
            raise ValueError("Android writes four-byte addresses")
        self.body = start + 12

    def segments(self):
        """The parts of the file with objects in them; the names are taken in on the way."""
        at, data = self.body, self.data
        while at + 9 <= len(data):
            tag, _, length = struct.unpack_from(">BII", data, at)
            at += 9
            if tag == 0x01:
                self.names[struct.unpack_from(">I", data, at)[0]] = bytes(data[at + 4:at + length]).decode("utf-8", "replace")
            elif tag == 0x02:
                _, owner, _, name = struct.unpack_from(">IIII", data, at)
                self.class_names[owner] = name
            elif tag in (0x0C, 0x1C):
                yield at, at + length
            at += length

    def name(self, owner):
        return self.names.get(self.class_names.get(owner), "?").replace("/", ".")

    def described(self, at):
        """One class's own entry: what it extends, its statics and its fields. Gives where the next entry starts."""
        data = self.data
        owner, _, parent = struct.unpack_from(">III", data, at)
        self.parents[owner] = parent
        at += 7 * 4 + 4
        for _ in range(self.short(at)):
            at += 3 + SIZES[data[at + 4]]
        at += 2
        held = []
        count = self.short(at)
        at += 2
        for _ in range(count):
            field, kind = struct.unpack_from(">IB", data, at)
            if kind == 2:
                held.append((struct.unpack_from(">I", data, at + 5)[0], field))
            at += 5 + SIZES[kind]
        self.statics[owner] = held
        count = self.short(at)
        self.fields[owner] = [struct.unpack_from(">IB", data, at + 2 + 5 * i) for i in range(count)]
        return at + 2 + 5 * count

    def short(self, at):
        return struct.unpack_from(">H", self.data, at)[0]

    def objects(self):
        """Every object as (kind, address, class or element type, where its content starts, its length)."""
        data = self.data
        for at, end in self.segments():
            while at < end:
                tag = data[at]
                at += 1
                if tag == 0x21:
                    address, _, owner, length = struct.unpack_from(">IIII", data, at)
                    yield "object", address, owner, at + 16, length
                    at += 16 + length
                elif tag == 0x22:
                    address, _, count, owner = struct.unpack_from(">IIII", data, at)
                    yield "array", address, owner, at + 16, count * 4
                    at += 16 + count * 4
                elif tag in (0x23, 0xC3):
                    address, _, count, kind = struct.unpack_from(">IIIB", data, at)
                    length = 0 if tag == 0xC3 else count * SIZES[kind]
                    yield "numbers", address, kind, at + 13, length
                    at += 13 + length
                elif tag == 0x20:
                    at = self.described(at)
                elif tag == 0xFE:
                    at += 8
                elif tag in ROOTS:
                    at += 4 + ROOTS[tag] if tag != 0xFF else 4
                else:
                    raise ValueError(f"Unknown entry {tag:#x} at {at}")


def heaviest(heap, count=30):
    """The classes whose objects weigh most by themselves: (MB, how many, name)."""
    weight, number = collections.Counter(), collections.Counter()
    kinds = {4: "boolean[]", 5: "char[]", 6: "float[]", 7: "double[]", 8: "byte[]", 9: "short[]", 10: "int[]",
             11: "long[]"}
    for sort, _, owner, _, length in heap.objects():
        key = kinds.get(owner, "?") if sort == "numbers" else owner
        weight[key] += length + 8
        number[key] += 1
    return [(size / 1e6, number[key], key if isinstance(key, str) else heap.name(key))
            for key, size in weight.most_common(count)]


def field_at(heap, owner, offset):
    """The name of the field an object of this class keeps at this place of its content."""
    while owner:
        for name, kind in heap.fields.get(owner, []):
            if offset == 0:
                return heap.names.get(name, "?")
            offset -= SIZES[kind]
        owner = heap.parents.get(owner)
    return "?"


def holders(heap, wanted):
    """{address: [who points at it]} for these addresses."""
    needles = {struct.pack(">I", address): address for address in wanted}
    found = collections.defaultdict(list)
    for sort, address, owner, at, length in heap.objects():
        if sort == "numbers":
            continue
        content = heap.data[at:at + length]
        for needle, target in needles.items():
            offset = content.find(needle)
            if offset >= 0 and address != target:
                where = "[]" if sort == "array" else "." + field_at(heap, owner, offset)
                found[target].append((address, heap.name(owner) + where))
    for owner, held in heap.statics.items():
        for target, name in held:
            if target in wanted:
                found[target].append((owner, "static " + heap.name(owner) + "." + heap.names.get(name, "?")))
    return found


def main(path, endings):
    with open(path, "rb") as file, mmap.mmap(file.fileno(), 0, access=mmap.ACCESS_READ) as data:
        heap = Heap(data)
        print("| MB by itself | How many | Kind |\n| --- | --- | --- |")
        for size, number, name in heaviest(heap):
            print(f"| {size:.1f} | {number} | {name} |")
        wanted = [address for sort, address, owner, _, _ in heap.objects()
                  if sort == "object" and heap.name(owner).endswith(tuple(endings))][:40]
        level = holders(heap, set(wanted))
        above = holders(heap, {a for held in level.values() for a, _ in held[:6]}) if level else {}
        for number, address in enumerate(wanted, 1):
            print(f"\nlibrary {number}: held by {len(level.get(address, []))}")
            for holder, name in level.get(address, [])[:8]:
                print("    " + name + "  <  " + (", ".join(n for _, n in above.get(holder, [])[:3]) or "a root"))


if __name__ == "__main__":
    main(sys.argv[1], sys.argv[2:])

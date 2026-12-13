"""Small read-only JVM class file reader for the client audit (JVMS 4.4, 4.7, 6.5).

Read descriptors, annotations and member instructions directly, independent of
javap version, localization and formatting. Never load or execute the classes.
"""
from __future__ import annotations

import struct
from dataclasses import dataclass


class Reader:
    def __init__(self, data):
        self.data = data
        self.pos = 0

    def take(self, n):
        self.pos += n
        if self.pos > len(self.data):
            raise ValueError('truncated class file')
        return self.data[self.pos - n:self.pos]

    def u1(self):
        return self.take(1)[0]

    def u2(self):
        return int.from_bytes(self.take(2), 'big')

    def u4(self):
        return int.from_bytes(self.take(4), 'big')


@dataclass
class Member:
    name: str
    desc: str
    static: bool
    annotations: dict
    code: bytes


class ClassFile:
    def __init__(self, data: bytes, *, annotations=False):
        r = Reader(data)
        if r.u4() != 0xCAFEBABE:
            raise ValueError('invalid class file')
        r.take(4)
        cp = self.cp = [None] * r.u2()
        self.refs = []
        self.classes = []
        i = 1
        while i < len(cp):
            tag = r.u1()
            if tag == 1:
                cp[i] = r.take(r.u2()).decode('utf-8', 'replace')
            elif tag == 3:
                cp[i] = struct.unpack('>i', r.take(4))[0]
            elif tag in (5, 6):
                r.take(8)
                i += 1
            elif tag in (7, 8, 16, 19, 20):
                cp[i] = r.u2()
                if tag == 7:
                    self.classes.append(i)
            elif tag in (9, 10, 11, 12):
                cp[i] = (r.u2(), r.u2())
                if tag != 12:
                    self.refs.append(i)
            elif tag in (4, 17, 18):
                r.take(4)
            elif tag == 15:
                r.take(3)
            else:
                raise ValueError(f'unknown constant pool tag {tag}')
            i += 1
        r.u2()
        self.name = self.class_name(r.u2())
        parent = r.u2()
        self.parents = [self.class_name(parent)] if parent else []
        self.parents.extend(self.class_name(r.u2()) for _ in range(r.u2()))

        def attributes():
            ann, code = {}, b''
            for _ in range(r.u2()):
                name = cp[r.u2()]
                attr = Reader(r.take(r.u4()))
                if name == 'Code':
                    attr.take(4)
                    code = attr.take(attr.u4())
                elif annotations and name in ('RuntimeVisibleAnnotations', 'RuntimeInvisibleAnnotations'):
                    for _ in range(attr.u2()):
                        kind, args = self.annotation(attr)
                        ann[kind] = args
            return ann, code

        self.members = []
        for _ in ('fields', 'methods'):
            for _ in range(r.u2()):
                flags, name, desc = r.u2(), cp[r.u2()], cp[r.u2()]
                self.members.append(Member(name, desc, bool(flags & 8), *attributes()))
        self.annotations, _ = attributes()
        if r.pos != len(data):
            raise ValueError('trailing class file data')

    def class_name(self, index):
        return self.cp[self.cp[index]]

    def reference(self, index):
        owner, signature = self.cp[index]
        name, desc = self.cp[signature]
        return self.class_name(owner), self.cp[name], self.cp[desc]

    def annotation(self, r):
        def value():
            tag = chr(r.u1())
            if tag == '[':
                return [value() for _ in range(r.u2())]
            if tag == '@':
                return self.annotation(r)
            if tag == 'e':
                r.u2()
            return self.cp[r.u2()]

        kind = self.cp[r.u2()]
        return kind, {self.cp[r.u2()]: value() for _ in range(r.u2())}


# Number of operand bytes after the opcode, excluding variable-length instructions.
_WIDTH = {op: 1 for op in (16, 18, *range(21, 26), *range(54, 59), 169, 188)}
_WIDTH.update({op: 2 for op in (17, 19, 20, 132, *range(153, 169), *range(178, 185), 187, 189, 192, 193, 198, 199)})
_WIDTH.update({185: 4, 186: 4, 197: 3, 200: 4, 201: 4})


def instructions(code):
    """Yield (opcode, member constant index or None), skipping operands and switch tables."""
    r = Reader(code)
    while r.pos < len(code):
        op = r.u1()
        args = b''
        if op in (170, 171):  # tableswitch / lookupswitch
            r.take(-r.pos % 4 + 4)
            if op == 170:
                low, high = struct.unpack('>ii', r.take(8))
                if high < low:
                    raise ValueError('invalid tableswitch')
                r.take(4 * (high - low + 1))
            else:
                r.take(8 * r.u4())
        elif op == 196:  # wide
            r.take(4 if r.u1() == 132 else 2)
        elif op > 201:
            raise ValueError(f'invalid opcode {op}')
        else:
            args = r.take(_WIDTH.get(op, 0))
        yield op, int.from_bytes(args[:2], 'big') if 178 <= op <= 185 else None

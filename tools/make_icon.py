#!/usr/bin/env python3
"""Generates the Bearings HUD pixel-art icon (a brass compass) with no dependencies.

Usage: python3 tools/make_icon.py [output.png] [scale]
Default: src/main/resources/assets/bearings-hud/icon.png at 32x32 pixels scaled x4 (128x128).
"""
import math
import struct
import sys
import zlib

SIZE = 32
C = (SIZE - 1) / 2  # centre (15.5)

# Palette (RGBA)
CLEAR = (0, 0, 0, 0)
SHADOW = (0, 0, 0, 90)
BRASS_HI = (246, 214, 112, 255)
BRASS = (205, 160, 58, 255)
BRASS_LO = (138, 100, 32, 255)
OUTLINE = (58, 40, 16, 255)
FACE_HI = (242, 232, 200, 255)
FACE = (226, 212, 170, 255)
FACE_LO = (196, 180, 136, 255)
TICK = (92, 72, 48, 255)
RED_HI = (240, 90, 80, 255)
RED = (205, 48, 48, 255)
RED_LO = (130, 28, 28, 255)
STEEL_HI = (236, 236, 240, 255)
STEEL = (176, 180, 190, 255)
STEEL_LO = (110, 114, 126, 255)
PIN = (52, 52, 60, 255)
PIN_HI = (150, 150, 160, 255)
GRID = (210, 194, 150, 255)


def make():
    px = [[CLEAR] * SIZE for _ in range(SIZE)]

    def put(x, y, c):
        if 0 <= x < SIZE and 0 <= y < SIZE:
            px[y][x] = c

    # Drop shadow (offset circle)
    for y in range(SIZE):
        for x in range(SIZE):
            if math.hypot(x - C - 1, y - C - 1) <= 15.0:
                px[y][x] = SHADOW

    # Body: outline, brass ring with lighting, parchment face
    for y in range(SIZE):
        for x in range(SIZE):
            d = math.hypot(x - C, y - C)
            light = ((C - x) + (C - y)) / (2 * C)  # +1 top-left, -1 bottom-right
            if d <= 15.0:
                px[y][x] = OUTLINE
            if d <= 14.0:
                px[y][x] = BRASS_HI if light > 0.35 else BRASS_LO if light < -0.35 else BRASS
            if d <= 11.6:
                px[y][x] = OUTLINE
            if d <= 10.8:
                px[y][x] = FACE_HI if light > 0.45 else FACE_LO if light < -0.45 else FACE

    # Faint map grid on the face
    for y in range(SIZE):
        for x in range(SIZE):
            if math.hypot(x - C, y - C) <= 10.0 and px[y][x] == FACE and (x % 4 == 0 or y % 4 == 0):
                px[y][x] = GRID

    # Cardinal tick marks on the ring
    for (x, y) in [(15, 3), (16, 3), (15, 4), (16, 4),   # N
                   (15, 27), (16, 27), (15, 28), (16, 28),  # S
                   (3, 15), (3, 16), (4, 15), (4, 16),   # W
                   (27, 15), (27, 16), (28, 15), (28, 16)]:  # E
        put(x, y, OUTLINE)

    # Small diagonal ticks on the face
    for dx, dy in [(-1, -1), (1, -1), (-1, 1), (1, 1)]:
        for r in (8.6, 9.4):
            put(round(C + dx * r / math.sqrt(2)), round(C + dy * r / math.sqrt(2)), TICK)

    # Needle: a diamond along the N-S axis; north half red, south half steel.
    length, half_width = 10.0, 3.8
    for y in range(SIZE):
        for x in range(SIZE):
            fx, fy = x - C, y - C
            t = abs(fy) / length
            if t > 1:
                continue
            w = half_width * (1 - t)
            if abs(fx) <= w:
                north = fy < 0
                lit = fx < 0  # left half catches the light
                edge = abs(fx) > w - 0.9
                if north:
                    px[y][x] = RED_LO if edge and not lit else (RED_HI if lit else RED)
                else:
                    px[y][x] = STEEL_LO if edge and not lit else (STEEL_HI if lit else STEEL)

    # Centre pin
    for (x, y) in [(15, 15), (16, 15), (15, 16), (16, 16)]:
        put(x, y, PIN)
    put(15, 15, PIN_HI)

    # Glint on the ring
    for (x, y) in [(7, 5), (6, 6), (5, 7)]:
        put(x, y, (255, 240, 180, 255))

    return px


def write_png(path, px, scale):
    h, w = len(px) * scale, len(px[0]) * scale
    raw = bytearray()
    for row in px:
        line = bytearray([0])  # filter type: none
        for c in row:
            line += bytes(c) * scale
        raw += bytes(line) * scale

    def chunk(tag, data):
        return struct.pack(">I", len(data)) + tag + data + struct.pack(">I", zlib.crc32(tag + data) & 0xFFFFFFFF)

    png = b"\x89PNG\r\n\x1a\n"
    png += chunk(b"IHDR", struct.pack(">IIBBBBB", w, h, 8, 6, 0, 0, 0))  # 8-bit RGBA
    png += chunk(b"IDAT", zlib.compress(bytes(raw), 9))
    png += chunk(b"IEND", b"")
    with open(path, "wb") as f:
        f.write(png)


if __name__ == "__main__":
    out = sys.argv[1] if len(sys.argv) > 1 else "src/main/resources/assets/bearings-hud/icon.png"
    scale = int(sys.argv[2]) if len(sys.argv) > 2 else 4
    write_png(out, make(), scale)
    print(f"wrote {out} ({SIZE * scale}x{SIZE * scale})")

#!/usr/bin/env python3
"""Generate Kragle's mod menu icon: a brick wall blown open, and the one glued
block still hanging in the middle of the hole.

A glued block is taken out of the blast and everything round it goes as it
would have, so the icon is the moment after: a ragged hole through a brick
wall down to the grass, brick shards in the air, and in the middle of it one
brick block left where it was, glue running off its top edge and a dark line
round it so it holds against the sky. The kragle bottle stands on the grass
in front. Front-on, every block and the bottle at two icon pixels to a texel.

Pure stdlib PNG reader and writer (zlib + struct) so it runs without Pillow,
the same script generated art approach as the rest of the suite.
Deterministic: re-running produces identical bytes. Source pixels are read
straight out of the vanilla Minecraft jar and the mod's own bottle texture,
scaled nearest neighbour, never smoothed.

Usage: python3 generate_icon.py [path/to/minecraft.jar]
"""


import glob
import os
import struct
import sys
import zipfile
import zlib

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(HERE, "src/main/resources/assets/kragle/icon.png")

_JAR = None


def minecraft_version():
    """The version this mod targets, so the icon is cut from the same jar the
    mod is built against rather than whatever happens to be cached."""
    path = os.path.join(HERE, "gradle.properties")
    if not os.path.exists(path):
        return None
    for line in open(path):
        key, sep, value = line.partition("=")
        if sep and key.strip() == "minecraft_version":
            return value.strip()
    return None


def find_jar():
    """Loom caches the remapped Minecraft jars after a build; that is where the
    vanilla art comes from. Override with an argument or $MINECRAFT_JAR."""
    global _JAR
    if _JAR:
        return _JAR
    if len(sys.argv) > 1:
        _JAR = sys.argv[1]
        return _JAR
    if os.environ.get("MINECRAFT_JAR"):
        _JAR = os.environ["MINECRAFT_JAR"]
        return _JAR
    cache = os.path.expanduser("~/.gradle/caches/fabric-loom")
    names = ("minecraft-merged.jar", "minecraft-client.jar")
    found = []
    version = minecraft_version()
    if version:
        for name in names:
            found += glob.glob(os.path.join(cache, version, name))
    if not found:
        for name in names:
            found += glob.glob(os.path.join(cache, "*", name))
    if not found:
        sys.exit("no cached Minecraft jar found: build the mod once, "
                 "or pass a jar path as the first argument")
    _JAR = max(found, key=os.path.getmtime)
    return _JAR


def vanilla(name):
    """Read assets/minecraft/textures/<name> out of the vanilla jar."""
    with zipfile.ZipFile(find_jar()) as jar:
        return decode_png(jar.read("assets/minecraft/textures/" + name))


def decode_png(data):
    """Minimal PNG reader: no interlacing, every colour type and bit depth
    vanilla actually ships. Returns rows of RGBA tuples."""
    pos = 8
    idat = b""
    width = height = depth = ctype = None
    palette = trns = None
    while pos < len(data):
        (length,) = struct.unpack(">I", data[pos:pos + 4])
        tag = data[pos + 4:pos + 8]
        body = data[pos + 8:pos + 8 + length]
        pos += 12 + length
        if tag == b"IHDR":
            width, height, depth, ctype, _, _, interlace = struct.unpack(">IIBBBBB", body)
            assert interlace == 0, "interlaced PNG not supported"
        elif tag == b"PLTE":
            palette = body
        elif tag == b"tRNS":
            trns = body
        elif tag == b"IDAT":
            idat += body
        elif tag == b"IEND":
            break

    channels = {0: 1, 2: 3, 3: 1, 4: 2, 6: 4}[ctype]
    stride = (width * channels * depth + 7) // 8
    step = max(1, (channels * depth) // 8)
    raw = zlib.decompress(idat)
    out = bytearray(stride * height)
    prev = bytearray(stride)
    p = 0
    for y in range(height):
        filt = raw[p]
        p += 1
        line = bytearray(raw[p:p + stride])
        p += stride
        if filt == 1:
            for i in range(step, stride):
                line[i] = (line[i] + line[i - step]) & 0xFF
        elif filt == 2:
            for i in range(stride):
                line[i] = (line[i] + prev[i]) & 0xFF
        elif filt == 3:
            for i in range(stride):
                a = line[i - step] if i >= step else 0
                line[i] = (line[i] + ((a + prev[i]) >> 1)) & 0xFF
        elif filt == 4:
            for i in range(stride):
                a = line[i - step] if i >= step else 0
                b = prev[i]
                c = prev[i - step] if i >= step else 0
                pa, pb, pc = abs(b - c), abs(a - c), abs(a + b - 2 * c)
                pr = a if (pa <= pb and pa <= pc) else (b if pb <= pc else c)
                line[i] = (line[i] + pr) & 0xFF
        out[y * stride:(y + 1) * stride] = line
        prev = line

    pixels = []
    if depth < 8:
        per = 8 // depth
        mask = (1 << depth) - 1
        for y in range(height):
            base = y * stride
            row = []
            for x in range(width):
                i = x * channels
                value = (out[base + i // per] >> (8 - depth * (i % per + 1))) & mask
                if ctype == 3:
                    r, g, b = palette[value * 3:value * 3 + 3]
                    a = trns[value] if trns and value < len(trns) else 255
                    row.append((r, g, b, a))
                else:
                    v = value * 255 // mask
                    row.append((v, v, v, 255))
            pixels.append(row)
        return pixels

    for y in range(height):
        base = y * stride
        row = []
        for x in range(width):
            i = base + x * channels
            if ctype == 6:
                row.append(tuple(out[i:i + 4]))
            elif ctype == 2:
                row.append((out[i], out[i + 1], out[i + 2], 255))
            elif ctype == 4:
                row.append((out[i], out[i], out[i], out[i + 1]))
            elif ctype == 0:
                row.append((out[i], out[i], out[i], 255))
            else:
                r, g, b = palette[out[i] * 3:out[i] * 3 + 3]
                a = trns[out[i]] if trns and out[i] < len(trns) else 255
                row.append((r, g, b, a))
        pixels.append(row)
    return pixels


def write_png(path, pixels):
    """pixels: rows of RGBA tuples."""
    height = len(pixels)
    width = len(pixels[0])
    raw = b"".join(b"\x00" + b"".join(bytes(px) for px in row) for row in pixels)

    def chunk(tag, body):
        c = tag + body
        return struct.pack(">I", len(body)) + c + struct.pack(">I", zlib.crc32(c))

    ihdr = struct.pack(">IIBBBBB", width, height, 8, 6, 0, 0, 0)
    png = (b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", ihdr)
           + chunk(b"IDAT", zlib.compress(raw, 9)) + chunk(b"IEND", b""))
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "wb") as f:
        f.write(png)
    print("wrote %s (%dx%d)" % (path, width, height))


def shade(px, factor):
    return (min(255, int(px[0] * factor)), min(255, int(px[1] * factor)),
            min(255, int(px[2] * factor)), px[3])




SIZE = 128
K = 2                                   # icon pixels to a texel, everywhere
MOD = os.path.join(HERE, "src/main/resources/assets/kragle/textures/item/kragle.png")
SKY = (0x8E, 0xB4, 0xEC, 0xFF)
RIM = (0x16, 0x17, 0x1C, 0xFF)
# the glue, from the bottle's own contents
GLUE_LIGHT, GLUE_MID, GLUE_DARK = (0xEE, 0xEC, 0xE2), (0xB7, 0xB6, 0xAE), (0x8F, 0x8E, 0x88)
GLUE_ALPHA = 235
GROUND = 104                            # top of the grass
CX = 48                                 # left edge of the glued block's column
GLUED = (0, 1)                          # (column, row) of the glued block
# the blast hole: (column, row) of the bricks it took, row 0 on the grass
GONE = {(-1, 1), (1, 1), (0, 0), (0, 2), (-1, 2), (1, 0)}
# glue runs down the glued block's face: (texel column, length)
DRIPS = ((1, 5), (5, 8), (10, 4), (13, 7))
# shards of brick in the air: (x, y, texels square)
SHARDS = ((52, 14, 4), (20, 18, 3), (22, 50, 4), (98, 56, 3), (58, 84, 3))
BOTTLE = (88, 84)


def blit(px, tex, x0, y0, k=K, light=1.0):
    for y in range(len(tex) * k):
        for x in range(len(tex[0]) * k):
            p = tex[y // k][x // k]
            if p[3] and 0 <= x0 + x < SIZE and 0 <= y0 + y < SIZE:
                px[y0 + y][x0 + x] = shade(p, light)


def sprite(px, tex, x0, y0, k=K):
    """A sprite with a 1px dark outline, so it holds against any ground."""
    h, w = len(tex) * k, len(tex[0]) * k

    def solid(x, y):
        return 0 <= x < w and 0 <= y < h and tex[y // k][x // k][3] > 0
    for y in range(-1, h + 1):
        for x in range(-1, w + 1):
            if not solid(x, y) and any(solid(x + dx, y + dy) for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                if 0 <= x0 + x < SIZE and 0 <= y0 + y < SIZE:
                    px[y0 + y][x0 + x] = RIM
    blit(px, tex, x0, y0, k)


def glue(px, gx, gy):
    def coat(u, v, colour):
        for a in range(K):
            for b in range(K):
                x, y = gx + u * K + a, gy + v * K + b
                p = px[y][x]
                f = GLUE_ALPHA / 255
                px[y][x] = tuple(int(colour[i] * f + p[i] * (1 - f)) for i in range(3)) + (255,)
    for u in range(16):
        coat(u, 0, GLUE_LIGHT)
        coat(u, 1, GLUE_MID if u % 5 else GLUE_LIGHT)
    for du, n in DRIPS:
        for v in range(2, n):
            coat(du, v, GLUE_LIGHT)
            coat(du + 1, v, GLUE_MID)
        coat(du, n, GLUE_DARK)
        coat(du + 1, n, GLUE_DARK)


def build_icon():
    bricks = vanilla("block/bricks.png")
    grass = vanilla("block/grass_block_side.png")
    bottle = decode_png(open(MOD, "rb").read())
    px = [[SKY] * SIZE for _ in range(SIZE)]
    # the grass the wall stands on
    for x in range(-16, SIZE, 16 * K):
        blit(px, grass, x, GROUND, light=0.85)
    # the wall, five columns wide and four rows high, the hole blown in it
    for col in (-2, -1, 0, 1, 2):
        for row in range(4):
            if (col, row) in GONE:
                continue
            blit(px, bricks, CX + 16 * K * col, GROUND - 16 * K * (row + 1))
    gx, gy = CX + 16 * K * GLUED[0], GROUND - 16 * K * (GLUED[1] + 1)
    glue(px, gx, gy)
    for x in range(gx - 1, gx + 16 * K + 1):
        px[gy - 1][x] = px[gy + 16 * K][x] = RIM
    for y in range(gy - 1, gy + 16 * K + 1):
        px[y][gx - 1] = px[y][gx + 16 * K] = RIM
    for x, y, s in SHARDS:
        sprite(px, [row[:s] for row in bricks[:s]], x, y)
    sprite(px, bottle, *BOTTLE)
    return px


if __name__ == "__main__":
    write_png(OUT, build_icon())

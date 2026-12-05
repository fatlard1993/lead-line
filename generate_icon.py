#!/usr/bin/env python3
"""Generate Lead Line's mod menu icon: a player rappelling down a cliff on a
lead tied to a fence post at the top.

Side view. A grass-topped stone cliff fills the lower left; an oak fence post
stands back from its edge with vanilla's lead knot round it, and the lead runs
taut over the lip and down to the player's hands. The player leans out from the
face, feet on the stone, arms out along the lead, the way a climber sits back
on a rope. The player is the default Steve skin's left-side faces, the post is
oak planks cut to a fence post's four texels, the knot is the lead knot
entity's own side, and the lead is drawn in the lead item's browns, banded the
way the game draws a leash. One texel scale throughout, a 64 pixel grid drawn
at x2, over a clean sky.

Pure stdlib PNG reader and writer (zlib + struct) so it runs without Pillow,
the same script generated art approach as the rest of the suite. Deterministic:
re-running produces identical bytes. Source pixels are read straight out of the
vanilla Minecraft jar and scaled nearest neighbour, never smoothed.

Usage: python3 generate_icon.py [path/to/minecraft.jar]
"""

import glob
import math
import os
import struct
import sys
import zipfile
import zlib

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(HERE, "src/main/resources/assets/lead-line-justfatlard/icon.png")

CLEAR = (0, 0, 0, 0)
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


def scale(pixels, n):
    """Nearest neighbour only: these are pixel textures, never smooth them."""
    return [[px for px in row for _ in range(n)] for row in pixels for _ in range(n)]


def paste(canvas, sprite, left, top):
    """Lay a sprite on the canvas, its transparent pixels left out."""
    for y, row in enumerate(sprite):
        for x, px in enumerate(row):
            if px[3] > 0 and 0 <= top + y < len(canvas) and 0 <= left + x < len(canvas[0]):
                canvas[top + y][left + x] = px


def crop(pixels, left, top, width, height):
    return [row[left:left + width] for row in pixels[top:top + height]]


def solid(width, height, colour):
    return [[colour] * width for _ in range(height)]


def outline(canvas, colour):
    """A one pixel rim round everything opaque, so a shape holds its edge when
    the mod menu draws the icon at 32px."""
    h, w = len(canvas), len(canvas[0])
    out = [row[:] for row in canvas]
    for y in range(h):
        for x in range(w):
            if canvas[y][x][3]:
                continue
            if any(0 <= y + dy < h and 0 <= x + dx < w and canvas[y + dy][x + dx][3]
                   for dy, dx in ((-1, 0), (1, 0), (0, -1), (0, 1))):
                out[y][x] = colour
    return out




def rotate_onto(canvas, sprite, deg, pivot, at):
    """Draw a sprite turned `deg` degrees clockwise about its own `pivot`
    (x, y), with that pivot landing on canvas point `at`. Nearest neighbour,
    each canvas pixel looked up back in the sprite, so no texel is smeared."""
    a = math.radians(deg)
    ca, sa = math.cos(a), math.sin(a)
    h, w = len(sprite), len(sprite[0])
    reach = int(math.hypot(w, h)) + 2
    px, py = pivot
    ax, ay = at
    for y in range(int(ay) - reach, int(ay) + reach):
        for x in range(int(ax) - reach, int(ax) + reach):
            if not (0 <= y < len(canvas) and 0 <= x < len(canvas[0])):
                continue
            dx, dy = x + 0.5 - ax, y + 0.5 - ay
            sx = dx * ca + dy * sa + px
            sy = -dx * sa + dy * ca + py
            ix, iy = math.floor(sx), math.floor(sy)
            if 0 <= ix < w and 0 <= iy < h and sprite[iy][ix][3]:
                canvas[y][x] = sprite[iy][ix]


def layered(skin, base, over, width, height):
    """A face of a player skin with its outer layer laid over it."""
    face = crop(skin, base[0], base[1], width, height)
    paste(face, crop(skin, over[0], over[1], width, height), 0, 0)
    return face


def shade(sprite, f):
    """Darken a sprite: the post's edges, the limbs on the far side."""
    return [[(int(r * f), int(g * f), int(b * f), a) for r, g, b, a in row] for row in sprite]


SKY = (0x8E, 0xB9, 0xF0, 0xFF)
RIM = (0x1A, 0x1A, 0x1E, 0xFF)
N = 64          # the picture's grid, drawn at x2
TOP = 21        # the cliff's grass surface
EDGE = 33       # the first column of sky past the cliff's lip
POST = 12        # the fence post's left column
TILT = 34       # how far the climber leans out from the face, in degrees
FEET = (EDGE + 2, 62)   # the middle of the soles, against the face
LIP = (EDGE, TOP - 1)   # where the lead goes over the edge


def cliff(canvas):
    """Grass block on top, stone under it, in whole blocks with a lip."""
    grass = vanilla("block/grass_block_side.png")
    top = vanilla("block/grass_block_top.png")
    stone = vanilla("block/stone.png")
    tint = (0x7C, 0xBD, 0x6B)   # the plains grass colour the top is tinted with
    for y in range(TOP, N):
        for x in range(EDGE):
            d = y - TOP
            canvas[y][x] = grass[d][x % 16] if d < 16 else stone[d % 16][x % 16]
    for x in range(EDGE):  # a texel of lit lawn over the side, the lip catching the sun
        r, g, b, _ = top[0][x % 16]
        canvas[TOP - 1][x] = (r * tint[0] // 255, g * tint[1] // 255, b * tint[2] // 255, 255)


def post(fig):
    """An oak fence post a block tall, the lead knot round it."""
    planks = vanilla("block/oak_planks.png")
    p = crop(planks, 6, 0, 4, 16)
    for row in p:
        row[0] = shade([[row[0]]], 0.75)[0][0]
        row[3] = shade([[row[3]]], 0.75)[0][0]
    paste(fig, p, POST, TOP - 17)
    knot = crop(vanilla("entity/lead_knot/lead_knot.png"), 0, 6, 6, 8)
    paste(fig, knot, POST - 1, TOP - 15)


def climber(fig):
    """Steve from his left side, facing the cliff, leaning out on the lead:
    straight from heel to head at TILT degrees, both arms out along the line
    of the lead."""
    skin = vanilla("entity/player/wide/steve.png")
    head = layered(skin, (16, 8), (48, 8), 8, 8)
    body = layered(skin, (28, 20), (28, 36), 4, 12)
    arm = layered(skin, (40, 52), (56, 52), 4, 12)
    far_arm = shade(layered(skin, (48, 20), (48, 36), 4, 12), 0.72)
    leg = layered(skin, (24, 52), (8, 52), 4, 12)
    far_leg = shade(layered(skin, (8, 20), (8, 36), 4, 12), 0.72)

    # the whole figure upright in its own sprite, feet at the bottom
    man = solid(8, 32, CLEAR)
    paste(man, far_leg, 2, 20)
    paste(man, leg, 2, 20)
    paste(man, body, 2, 8)
    paste(man, head, 0, 0)
    fx, fy = FEET
    a = math.radians(TILT)
    shoulder = (fx + 22 * math.sin(a), fy - 22 * math.cos(a))
    # arms aimed straight up the lead at the lip, the far one a little lower
    reach = math.degrees(math.atan2(shoulder[0] - LIP[0], shoulder[1] - LIP[1]))
    reach = 180 - reach
    rotate_onto(fig, far_arm, reach - 10, (2, 2), shoulder)
    rotate_onto(fig, man, TILT, (4, 32), (fx, fy))
    rotate_onto(fig, arm, reach, (2, 2), shoulder)
    a = math.radians(reach)
    return shoulder[0] - 11 * math.sin(a), shoulder[1] + 11 * math.cos(a)


def lead(canvas, points):
    """The lead, two texels thick, banded in the lead item's own browns the
    way the game draws a leash."""
    tex = vanilla("item/lead.png")
    light, dark = tex[2][5], tex[3][7]
    n = 0
    for (x0, y0), (x1, y1) in zip(points, points[1:]):
        steps = int(max(abs(x1 - x0), abs(y1 - y0)) * 2) + 1
        for i in range(steps + 1):
            t = i / steps
            x, y = x0 + (x1 - x0) * t, y0 + (y1 - y0) * t
            band = light if (n // 6) % 2 else dark
            n += 1
            for dy in (0, 1):
                for dx in (0, 1):
                    xx, yy = int(x) + dx - 1, int(y) + dy - 1
                    if 0 <= yy < N and 0 <= xx < N:
                        canvas[yy][xx] = band


def build_icon():
    canvas = solid(N, N, SKY)
    cliff(canvas)
    fig = solid(N, N, CLEAR)
    post(fig)
    hands = climber(fig)
    lead(fig, [(POST + 5, TOP - 11), LIP, hands])
    paste(canvas, outline(fig, RIM), 0, 0)
    return scale(canvas, 2)


if __name__ == "__main__":
    icon = build_icon()
    assert len(icon) == 128 and len(icon[0]) == 128, "mod menu icons are 128x128"
    write_png(OUT, icon)

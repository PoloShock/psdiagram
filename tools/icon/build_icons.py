"""Builds the PS Diagram icon files from the original icon, attempt5.ico (2013, made from attempt5.psd).

attempt5.ico has 16, 32, 48, 64, 128 and 256 px frames, the small ones adjusted by hand. This script keeps them
byte for byte and adds the sizes Windows also asks for: 20 and 24 px (small icons at 125/150 %), 40 px (125 %) and
96 px (large icons). Each new frame is a box downscale of the 256 px frame, with premultiplied alpha (user's choice
2026-12-05: from the 256 px frame, not sharpened, rather than from the next bigger hand-tuned frame).

Writes:
- src/main/resources/img/icon.ico: all ten frames, 32-bit BMP like the original ones; PS Diagram.exe embeds it
  (tools/launcher/launcher.rc);
- src/main/resources/intozip/Linux, macOS/icons/psdiagram-<n>.png: the frames whose sizes the hicolor icon theme
  has folders for (16, 24, 32, 48, 64, 96, 128, 256), installed by install.sh.

Needs Python 3 with Pillow and numpy.
usage: python build_icons.py
"""
import os
import struct

import numpy as np
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
REPO = os.path.join(HERE, "..", "..")
SOURCE = os.path.join(HERE, "attempt5.ico")
ICO_OUT = os.path.join(REPO, "src", "main", "resources", "img", "icon.ico")
PNG_DIR = os.path.join(REPO, "src", "main", "resources", "intozip", "Linux, macOS", "icons")
NEW_SIZES = (20, 24, 40, 96)
HICOLOR_SIZES = (16, 24, 32, 48, 64, 96, 128, 256)


def read_ico(path):
    """{size: (directory entry without the offset, image bytes)} of an ICO file."""
    d = open(path, "rb").read()
    frames = {}
    for i in range(struct.unpack("<H", d[4:6])[0]):
        entry = d[6 + 16 * i:22 + 16 * i]
        size, offset = struct.unpack("<II", entry[8:16])
        frames[entry[0] or 256] = (entry[:8], d[offset:offset + size])
    return frames


def bmp_to_rgba(data):
    """The 32-bit BMP frame of an ICO as an RGBA array."""
    _, w, h2, _, bpp = struct.unpack("<IiiHH", data[:16])
    assert bpp == 32, "only 32-bit frames are supported"
    h = h2 // 2
    px = np.frombuffer(data[40:40 + w * h * 4], np.uint8).reshape(h, w, 4)[::-1]
    return px[..., [2, 1, 0, 3]].astype(float)


def rgba_to_bmp(rgba):
    """A 32-bit BMP frame (BITMAPINFOHEADER, bottom-up BGRA, AND mask: 1 = transparent) of an RGBA array."""
    h, w = rgba.shape[:2]
    header = struct.pack("<IiiHHIIiiII", 40, w, 2 * h, 1, 32, 0, 0, 0, 0, 0, 0)
    pixels = rgba[::-1][..., [2, 1, 0, 3]].astype(np.uint8).tobytes()
    row = ((w + 31) // 32) * 4
    mask = bytearray()
    for y in range(h - 1, -1, -1):
        bits = np.packbits(rgba[y, :, 3] == 0)
        mask += bits.tobytes() + bytes(row - len(bits))
    return header + pixels + bytes(mask)


def downscale(rgba, n):
    """Box downscale with premultiplied alpha, rounded to 8 bits."""
    p = rgba.copy()
    p[..., :3] *= rgba[..., 3:4] / 255
    s = np.dstack([np.asarray(Image.fromarray(p[..., i].astype(np.float32), "F").resize((n, n), Image.BOX))
                   for i in range(4)])
    alpha = s[..., 3:4]
    rgb = np.where(alpha > 0, s[..., :3] * 255 / np.maximum(alpha, 1e-6), 0)
    return np.clip(np.round(np.dstack([rgb, alpha])), 0, 255)


def write_ico(path, frames):
    sizes = sorted(frames)
    out = bytearray(struct.pack("<HHH", 0, 1, len(sizes)))
    offset = 6 + 16 * len(sizes)
    for n in sizes:
        entry, data = frames[n]
        out += entry + struct.pack("<II", len(data), offset)
        offset += len(data)
    for n in sizes:
        out += frames[n][1]
    open(path, "wb").write(bytes(out))


def main():
    frames = read_ico(SOURCE)
    big = bmp_to_rgba(frames[256][1])
    for n in NEW_SIZES:
        entry = struct.pack("<BBBBHH", n, n, 0, 0, 1, 32)
        frames[n] = (entry, rgba_to_bmp(downscale(big, n)))
    write_ico(ICO_OUT, frames)
    print("%s: %s px" % (os.path.relpath(ICO_OUT, REPO), ", ".join(str(n) for n in sorted(frames))))
    os.makedirs(PNG_DIR, exist_ok=True)
    for n in HICOLOR_SIZES:
        path = os.path.join(PNG_DIR, "psdiagram-%d.png" % n)
        Image.fromarray(bmp_to_rgba(frames[n][1]).astype(np.uint8), "RGBA").save(path, optimize=True)
    print("%s: psdiagram-{%s}.png" % (os.path.relpath(PNG_DIR, REPO), ",".join(str(n) for n in HICOLOR_SIZES)))


if __name__ == "__main__":
    main()

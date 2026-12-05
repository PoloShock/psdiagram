"""Builds the PS Diagram app icon files: the "PS" diamond of attempt5.psd.

The 16 px frame is the hand-tuned one of attempt5.ico (2013). Every other size is drawn by render_app_icon.py,
which redraws the PSD's layers and approximates its layer effects (user's choice 2026-12-05: hand-tuned 16 px,
the redraw from 20 px up).

Writes:
- src/main/resources/img/icon.ico: 16, 20, 24, 32, 40, 48, 64, 96, 128 and 256 px, 32-bit BMP frames like the
  original ones; PS Diagram.exe embeds it (tools/launcher/launcher.rc), so rebuild the exe after it changes;
- src/main/resources/intozip/Linux, macOS/icons/psdiagram-<n>.png: the sizes the hicolor icon theme has folders for
  (16, 24, 32, 48, 64, 96, 128, 256, 512), installed by install.sh; the macOS launcher uses the 512 px one;
- tools/icon/app_icon.svg: the design as an SVG approximation (render_app_icon.svg()).

Needs Windows (Segoe UI) and Python 3 with Pillow and numpy.
usage: python build_icons.py
"""
import os
import struct
import sys

import numpy as np
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)  # python -I leaves the script's folder out
import render_app_icon  # noqa: E402
REPO = os.path.join(HERE, "..", "..")
SOURCE = os.path.join(HERE, "attempt5.ico")
ICO_OUT = os.path.join(REPO, "src", "main", "resources", "img", "icon.ico")
PNG_DIR = os.path.join(REPO, "src", "main", "resources", "intozip", "Linux, macOS", "icons")
SVG_OUT = os.path.join(HERE, "app_icon.svg")
HAND_TUNED = 16
ICO_SIZES = (16, 20, 24, 32, 40, 48, 64, 96, 128, 256)
HICOLOR_SIZES = (16, 24, 32, 48, 64, 96, 128, 256, 512)


def read_ico(path):
    """{size: image bytes} of an ICO file."""
    d = open(path, "rb").read()
    frames = {}
    for i in range(struct.unpack("<H", d[4:6])[0]):
        entry = d[6 + 16 * i:22 + 16 * i]
        size, offset = struct.unpack("<II", entry[8:16])
        frames[entry[0] or 256] = d[offset:offset + size]
    return frames


def bmp_to_rgba(data):
    """The 32-bit BMP frame of an ICO as an RGBA array."""
    _, w, h2, _, bpp = struct.unpack("<IiiHH", data[:16])
    assert bpp == 32, "only 32-bit frames are supported"
    h = h2 // 2
    px = np.frombuffer(data[40:40 + w * h * 4], np.uint8).reshape(h, w, 4)[::-1]
    return px[..., [2, 1, 0, 3]]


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


def write_ico(path, frames):
    """frames: {size: BMP frame bytes}."""
    sizes = sorted(frames)
    out = bytearray(struct.pack("<HHH", 0, 1, len(sizes)))
    offset = 6 + 16 * len(sizes)
    for n in sizes:
        out += struct.pack("<BBBBHHII", n % 256, n % 256, 0, 0, 1, 32, len(frames[n]), offset)
        offset += len(frames[n])
    for n in sizes:
        out += frames[n]
    open(path, "wb").write(bytes(out))


def main():
    hand_tuned = read_ico(SOURCE)[HAND_TUNED]
    images = {HAND_TUNED: bmp_to_rgba(hand_tuned)}
    for n in sorted(set(ICO_SIZES + HICOLOR_SIZES) - {HAND_TUNED}):
        images[n] = np.asarray(render_app_icon.render(n))
    frames = {n: hand_tuned if n == HAND_TUNED else rgba_to_bmp(images[n]) for n in ICO_SIZES}
    write_ico(ICO_OUT, frames)
    print("%s: %s px" % (os.path.normpath(ICO_OUT), ", ".join(str(n) for n in ICO_SIZES)))
    os.makedirs(PNG_DIR, exist_ok=True)
    for n in HICOLOR_SIZES:
        Image.fromarray(images[n], "RGBA").save(os.path.join(PNG_DIR, "psdiagram-%d.png" % n), optimize=True)
    print("%s: psdiagram-{%s}.png" % (os.path.normpath(PNG_DIR), ",".join(str(n) for n in HICOLOR_SIZES)))
    with open(SVG_OUT, "w", encoding="utf-8", newline="\n") as f:
        f.write(render_app_icon.svg())
    print(os.path.normpath(SVG_OUT))


if __name__ == "__main__":
    main()

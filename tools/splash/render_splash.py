"""Renders the splash screen images (src/main/resources/img/splash*.png) from the original 2013 Photoshop design.

The design is 380x249 px: a card #323232 with a drop shadow and two text layers in Segoe UI, #EEEEEE. Its card
and shadow are pixels at that size only, so this script draws the whole design anew at each scale:
- card: x 7..373, y 6..242 (at 100 %);
- drop shadow: black, 55 % opacity, offset 2 px right and 2 px down (global light 135 deg, distance 3), blurred
  by three box passes 3.1 px wide; these values reproduce Photoshop's 100 % export within 2 colour levels;
- texts: "PS Diagram" 200 pt and the note 60 pt, both scaled by 0.31667 (the text layers' transform). The title
  is centred on its glyph box in Photoshop's 100 % export. The design's note is "nahrávám..." (Czech); the English
  note "loading..." sits on that text's baseline, right-aligned to its glyph box. The text is drawn 8x (4x, 2x for
  the big scales) larger and scaled down, so the font's hinting doesn't change its shape.

One image set per UI language (NOTES): splash*.png in English (the jar's SplashScreen-Image, shown for every
language without its own set) and splash_cs*.png in Czech, which PS Diagram.exe shows for the Czech UI.

It also writes splash.svg and splash_cs.svg next to this script: the same design as a vector file for other uses
(the PNGs come from render()).

Needs Windows (Segoe UI from C:\\Windows\\Fonts, which can't be redistributed), Python 3 with Pillow and numpy.
usage: python render_splash.py [output folder]   (default: ../../src/main/resources/img)
"""
import math
import os
import sys

import numpy as np
from PIL import Image, ImageDraw, ImageFont

FONT = os.path.join(os.environ.get("WINDIR", r"C:\Windows"), "Fonts", "segoeui.ttf")
W, H = 380, 249
CARD = (7, 6, 374, 243)              # x0, y0, x1, y1 (exclusive), at 100 %
TITLE_BOX = (34, 63, 348, 125)       # glyph box of "PS Diagram" in Photoshop's 100 % export
NOTE_BOX = (271, 210, 363, 224)      # glyph box of the design's note (with its accents)
DESIGN_NOTE = "nahrávám..."          # the note NOTE_BOX was measured on
NOTES = {"": "loading...", "_cs": DESIGN_NOTE}  # file name suffix of a language's set -> its note
PT = 0.3166666666666666
SHADOW_OFFSET = 2.0
SHADOW_BOX = 3.1
SHADOW_OPACITY = 0.55
CARD_GREY = 50
TEXT_GREY = 238

# file name suffix per scale, as java.exe's splashscreen.dll and PS Diagram.exe look them up
SCALES = {1.0: "", 1.25: "@125pct", 1.5: "@150pct", 1.75: "@175pct", 2.0: "@2x", 2.25: "@225pct",
          2.5: "@250pct", 3.0: "@3x", 3.5: "@350pct", 4.0: "@4x"}


def round_half_up(x):
    return int(math.floor(x + 0.5))


def box_blur(a, width, axis):
    """Centred moving average of an odd number of samples, zero outside."""
    n = int(round(width)) | 1
    r = n // 2
    pad = [(0, 0), (0, 0)]
    pad[axis] = (r + 1, r)
    c = np.cumsum(np.pad(a, pad), axis=axis)
    hi = np.take(c, np.arange(n, c.shape[axis]), axis=axis)
    lo = np.take(c, np.arange(0, c.shape[axis] - n), axis=axis)
    return (hi - lo) / n


def downsample(a, w, h, ss):
    return a.reshape(h, ss, w, ss).mean(axis=(1, 3))


def anchor_point(font, text, box, scale):
    """The baseline end ("rs") of `text` centred on its glyph box `box`, `box` given at 100 % and scaled by
    `scale`."""
    l, t, r, b = font.getbbox(text, anchor="rs")  # relative to the end of the baseline
    cx = (box[0] + box[2]) / 2 * scale
    cy = (box[1] + box[3]) / 2 * scale
    return cx - (l + r) / 2, cy - (t + b) / 2


def texts(note):
    """(size, text drawn, text whose glyph box is box, box): the drawn text keeps the measured text's baseline and
    right end."""
    return ((200, "PS Diagram", "PS Diagram", TITLE_BOX), (60, note, DESIGN_NOTE, NOTE_BOX))


def text_layer(size, text, measured, box, s, w, h, ss):
    font = ImageFont.truetype(FONT, size * PT * s * ss)
    layer = Image.new("L", (w * ss, h * ss), 0)
    d = ImageDraw.Draw(layer)
    d.text(anchor_point(font, measured, box, s * ss), text, font=font, fill=255, anchor="rs")
    return downsample(np.asarray(layer).astype(float) / 255, w, h, ss)


def render(s, note):
    ss = 8 if s <= 1.5 else 4 if s <= 3 else 2
    w, h = round_half_up(W * s), round_half_up(H * s)
    x0, y0, x1, y1 = (round_half_up(c * s * ss) for c in CARD)
    card = np.zeros((h * ss, w * ss))
    card[y0:y1, x0:x1] = 1
    off = round_half_up(SHADOW_OFFSET * s * ss)
    shadow = np.zeros_like(card)
    shadow[y0 + off:y1 + off, x0 + off:x1 + off] = 1
    for axis in (0, 1):
        for _ in range(3):
            shadow = box_blur(shadow, SHADOW_BOX * s * ss, axis)
    ca = downsample(card, w, h, ss)
    sa = downsample(shadow, w, h, ss) * SHADOW_OPACITY
    alpha = ca + sa * (1 - ca)
    grey = np.where(alpha > 0, CARD_GREY * ca / np.maximum(alpha, 1e-9), 0)
    for size, text, measured, box in texts(note):
        t = text_layer(size, text, measured, box, s, w, h, ss)
        grey = grey * (1 - t) + TEXT_GREY * t
        alpha = alpha + t * (1 - alpha)
    out = np.dstack([grey, grey, grey, alpha * 255])
    return Image.fromarray(np.clip(np.round(out), 0, 255).astype(np.uint8), "RGBA")


def svg(note):
    """The same design as an SVG (380x249 at 100 %), for vector programs and web pages. The texts stay text in
    Segoe UI (the font can't be redistributed, not even as outlines); a viewer without it substitutes a similar font.
    The three box blurs become one Gaussian blur of the same spread (sigma = SHADOW_BOX / 2)."""
    ref = 16  # measure the glyphs large, for sub-pixel positions
    elements = []
    for size, text, measured, box in texts(note):
        font =ImageFont.truetype(FONT, size * PT * ref)
        x, y = anchor_point(font, measured, box, ref)
        elements.append('<text x="%.2f" y="%.2f" font-size="%.3f" text-anchor="end">%s</text>'
                        % (x / ref, y / ref, size * PT, text))
    x0, y0, x1, y1 = CARD
    return "\n".join([
        '<svg xmlns="http://www.w3.org/2000/svg" width="%d" height="%d" viewBox="0 0 %d %d">' % (W, H, W, H),
        "<!-- PS Diagram splash screen at 100 %; written by tools/splash/render_splash.py, edit the values there -->",
        "<defs>",
        '<filter id="shadow" x="-10%%" y="-10%%" width="120%%" height="120%%">'
        '<feGaussianBlur stdDeviation="%g"/></filter>' % (SHADOW_BOX / 2),
        "</defs>",
        '<rect x="%g" y="%g" width="%d" height="%d" fill="#000" fill-opacity="%g" filter="url(#shadow)"/>' % (
            x0 + SHADOW_OFFSET, y0 + SHADOW_OFFSET, x1 - x0, y1 - y0, SHADOW_OPACITY),
        '<rect x="%d" y="%d" width="%d" height="%d" fill="#%02x%02x%02x"/>' % ((x0, y0, x1 - x0, y1 - y0) + (CARD_GREY,) * 3),
        '<g font-family="Segoe UI, sans-serif" fill="#%02x%02x%02x">' % ((TEXT_GREY,) * 3),
        *elements,
        "</g>",
        "</svg>",
    ]) + "\n"


if __name__ == "__main__":
    here = os.path.dirname(os.path.abspath(__file__))
    out_dir = sys.argv[1] if len(sys.argv) > 1 else os.path.join(here, "..", "..", "src", "main", "resources", "img")
    for language, note in NOTES.items():
        for scale, suffix in SCALES.items():
            path = os.path.join(out_dir, "splash%s%s.png" % (language, suffix))
            # grey + alpha: the same pixels as RGBA (the design has no colour), about half the size
            render(scale, note).convert("LA").save(path, optimize=True)
            print("%-24s %4.0f %%  %dx%d" % (os.path.basename(path), scale * 100, round_half_up(W * scale),
                                             round_half_up(H * scale)))
        svg_path = os.path.join(here, "splash%s.svg" % language)
        with open(svg_path, "w", encoding="utf-8", newline="\n") as f:
            f.write(svg(note))
        print(os.path.normpath(svg_path))

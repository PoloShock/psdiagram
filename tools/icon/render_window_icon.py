"""Draws the PS Diagram window icon (a flowchart symbol: a black frame with three panels, a line and a blue circle)
and writes src/main/resources/img/icon_<n>.png, the images MainWindow.setIconImages gives the window.

The design comes from attempt1.ico (2013), which has no PSD. Its 256 px frame was measured: the edges from the
anti-aliased pixels, the circle by fitting the render to it, the fills as linear gradients (least squares, max error
about 1 level). Coordinates below are in units of the 256 px icon; colours are 8-bit sRGB; a gradient is
c0 + dx * x + dy * y. Every size keeps the exact proportions, without snapping edges to whole pixels (user's choice
2026-12-05, after a comparison with hinted edges and the original hand-tuned 16 px).

Needs Python 3 with Pillow and numpy.
usage: python render_window_icon.py [out dir] (default: src/main/resources/img)
"""
import os
import sys

import numpy as np
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
OUT_DIR = os.path.join(HERE, "..", "..", "src", "main", "resources", "img")
SIZES = (16, 20, 24, 32, 40, 48, 64, 96, 128, 256)

UNIT = 256.0
FRAME_X = (28.1, 226.9)        # the black frame, full height
INNER_X = (39.7, 215.6)        # inside of the frame's side borders
TOP_PANEL_Y = (11.05, 42.85)   # light grey panel between the top border and the first bar
BAND_Y = (54.3, 70.75)         # grey band under the first bar
WHITE_Y = (70.75, 200.85)      # white middle part
BOTTOM_PANEL_Y = (212.25, 243.9)
LINE_X = (122.0, 134.0)        # vertical line from the first to the second bar, through the circle
CIRCLE = (127.6, 127.4, 39.4, 50.9)  # centre x, y, radius of the fill, radius of the black ring

TOP_PANEL = ((238.38, -0.0211, -0.0307),) * 3
BOTTOM_PANEL = ((257.96, -0.0209, -0.0254),) * 3
CIRCLE_FILL = ((250.59, -0.2474, -0.4948), (283.94, -0.2782, -0.5567), (346.78, -0.3403, -0.6806))
BAND = 155.0
RIM = 1.5        # width of the lighter inner rim of the panels and the circle fill
RIM_LIGHT = 6.0  # how much lighter the rim is
RIM_MIN_SIZE = 64  # below this size the rim is under half a pixel, so it is left out
SUPERSAMPLE = 8  # samples per pixel and axis (twice as many below 64 px)


def render(size):
    s = size / UNIT
    ss = SUPERSAMPLE if size >= 64 else SUPERSAMPLE * 2
    n = size * ss
    coords = (np.arange(n) + 0.5) / ss / s  # sample centres in units
    y, x = np.meshgrid(coords, coords, indexing="ij")

    def inside(x_range, y_range):
        return (x >= x_range[0]) & (x < x_range[1]) & (y >= y_range[0]) & (y < y_range[1])

    def gradient(g):
        return np.dstack([c0 + dx * x + dy * y for c0, dx, dy in g])

    def rim(x_range, y_range, sides="ltrb"):
        m = np.zeros(x.shape, bool)
        if size < RIM_MIN_SIZE:
            return m
        if "l" in sides: m |= x < x_range[0] + RIM
        if "r" in sides: m |= x >= x_range[1] - RIM
        if "t" in sides: m |= y < y_range[0] + RIM
        if "b" in sides: m |= y >= y_range[1] - RIM
        return m & inside(x_range, y_range)

    rgb = np.zeros((n, n, 3))
    alpha = inside(FRAME_X, (0, UNIT)).astype(float)

    for y_range, g in ((TOP_PANEL_Y, TOP_PANEL), (BOTTOM_PANEL_Y, BOTTOM_PANEL)):
        m = inside(INNER_X, y_range)
        rgb[m] = gradient(g)[m]
        rgb[rim(INNER_X, y_range)] += RIM_LIGHT
    rgb[inside(INNER_X, BAND_Y)] = BAND
    rgb[rim(INNER_X, BAND_Y, "t")] += RIM_LIGHT * 5 / 6
    rgb[inside(INNER_X, WHITE_Y)] = 255
    rgb[inside(LINE_X, (BAND_Y[0], WHITE_Y[1]))] = 0

    cx, cy, r_in, r_out = CIRCLE
    d = np.hypot(x - cx, y - cy)
    rgb[d < r_out] = 0
    fill = d < r_in
    rgb[fill] = gradient(CIRCLE_FILL)[fill]
    if size >= RIM_MIN_SIZE:
        rgb[fill & (d >= r_in - RIM)] += RIM_LIGHT

    # box downscale with premultiplied alpha
    pm = np.dstack([np.clip(rgb, 0, 255) * alpha[..., None], alpha * 255])
    pm = pm.reshape(size, ss, size, ss, 4).mean(axis=(1, 3))
    a = pm[..., 3:4]
    out_rgb = np.where(a > 0, pm[..., :3] * 255 / np.maximum(a, 1e-6), 0)
    return Image.fromarray(np.clip(np.round(np.dstack([out_rgb, a])), 0, 255).astype(np.uint8), "RGBA")


def main():
    out = sys.argv[1] if len(sys.argv) > 1 else OUT_DIR
    os.makedirs(out, exist_ok=True)
    for size in SIZES:
        render(size).save(os.path.join(out, "icon_%d.png" % size), optimize=True)
    print("%s: icon_{%s}.png" % (os.path.normpath(out), ",".join(str(n) for n in SIZES)))


if __name__ == "__main__":
    main()

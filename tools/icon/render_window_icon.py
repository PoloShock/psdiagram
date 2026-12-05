"""Draws the PS Diagram window icon (a flowchart symbol: a black frame with three panels, a line and a blue circle)
and writes src/main/resources/img/icon_<n>.png, the images MainWindow.setIconImages gives the window, plus
window_icon.svg next to this script: the same design as a vector file for other uses (the PNGs come from render()).

The design comes from attempt1.ico (2013), which has no PSD. Its 256 px frame was measured: the edges from the
anti-aliased pixels, the circle by fitting the render to it, the fills as linear gradients (least squares, max error
about 1 level). Coordinates below are in units of the 256 px icon; colours are 8-bit sRGB; a gradient is
c0 + dx * x + dy * y. Every size keeps the exact proportions, without snapping edges to whole pixels (user's choice
2026-12-05, after a comparison with hinted edges and the original hand-tuned 16 px).

Needs Python 3 with Pillow and numpy.
usage: python render_window_icon.py [out dir] (default: src/main/resources/img)
"""
import math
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


def svg():
    """The same design as an SVG (256x256 units), for vector programs and web pages."""

    def colour(g, px, py):
        return "#" + "".join("%02x" % int(round(min(255, max(0, c0 + dx * px + dy * py)))) for c0, dx, dy in g)

    def linear(name, g, x0, y0, x1, y1):
        """A gradient along (dx, dy) of g, spanning the box (x0, y0)-(x1, y1)."""
        dx, dy = g[0][1], g[0][2]
        length = math.hypot(dx, dy)
        ux, uy = dx / length, dy / length
        cx, cy = (x0 + x1) / 2, (y0 + y1) / 2
        half = max(abs((x - cx) * ux + (y - cy) * uy) for x in (x0, x1) for y in (y0, y1))
        ax, ay, bx, by = cx - ux * half, cy - uy * half, cx + ux * half, cy + uy * half
        return ('<linearGradient id="%s" gradientUnits="userSpaceOnUse" x1="%.2f" y1="%.2f" x2="%.2f" y2="%.2f">'
                '<stop offset="0" stop-color="%s"/><stop offset="1" stop-color="%s"/></linearGradient>'
                % (name, ax, ay, bx, by, colour(g, ax, ay), colour(g, bx, by)))

    def rect(x_range, y_range, fill, extra=""):
        return '<rect x="%g" y="%g" width="%.2f" height="%.2f" fill="%s"%s/>' % (
            x_range[0], y_range[0], x_range[1] - x_range[0], y_range[1] - y_range[0], fill, extra)

    def rim(x_range, y_range, opacity):
        """The lighter inner rim: a white stroke inside the edge, as light as RIM_LIGHT over the fill."""
        h = RIM / 2
        return ('<rect x="%g" y="%g" width="%.2f" height="%.2f" fill="none" stroke="#fff" stroke-width="%g" '
                'stroke-opacity="%.2f"/>' % (x_range[0] + h, y_range[0] + h, x_range[1] - x_range[0] - RIM,
                                             y_range[1] - y_range[0] - RIM, RIM, opacity))

    cx, cy, r_in, r_out = CIRCLE
    top_mid = colour(TOP_PANEL, sum(INNER_X) / 2, sum(TOP_PANEL_Y) / 2)
    circle_mid = colour(CIRCLE_FILL, cx, cy)
    parts = [
        '<svg xmlns="http://www.w3.org/2000/svg" width="256" height="256" viewBox="0 0 256 256">',
        "<!-- PS Diagram window icon; written by tools/icon/render_window_icon.py, edit the values there -->",
        "<defs>",
        linear("top", TOP_PANEL, INNER_X[0], TOP_PANEL_Y[0], INNER_X[1], TOP_PANEL_Y[1]),
        linear("bottom", BOTTOM_PANEL, INNER_X[0], BOTTOM_PANEL_Y[0], INNER_X[1], BOTTOM_PANEL_Y[1]),
        linear("circle", CIRCLE_FILL, cx - r_in, cy - r_in, cx + r_in, cy + r_in),
        "</defs>",
        rect(FRAME_X, (0, UNIT), "#000"),
        rect(INNER_X, TOP_PANEL_Y, "url(#top)"),
        rim(INNER_X, TOP_PANEL_Y, RIM_LIGHT / (255 - int(top_mid[1:3], 16))),
        rect(INNER_X, BOTTOM_PANEL_Y, "url(#bottom)"),
        rim(INNER_X, BOTTOM_PANEL_Y, 1),
        rect(INNER_X, BAND_Y, "#%02x%02x%02x" % ((int(BAND),) * 3)),
        rect(INNER_X, (BAND_Y[0], BAND_Y[0] + RIM), "#fff", ' fill-opacity="%.2f"' % (RIM_LIGHT * 5 / 6 / (255 - BAND))),
        rect(INNER_X, WHITE_Y, "#fff"),
        rect(LINE_X, (BAND_Y[0], WHITE_Y[1]), "#000"),
        '<circle cx="%g" cy="%g" r="%g" fill="#000"/>' % (cx, cy, r_out),
        '<circle cx="%g" cy="%g" r="%g" fill="url(#circle)"/>' % (cx, cy, r_in),
        '<circle cx="%g" cy="%g" r="%g" fill="none" stroke="#fff" stroke-width="%g" stroke-opacity="%.3f"/>' % (
            cx, cy, r_in - RIM / 2, RIM, RIM_LIGHT / (255 - int(circle_mid[1:3], 16))),
        "</svg>",
    ]
    return "\n".join(parts) + "\n"


def main():
    out = sys.argv[1] if len(sys.argv) > 1 else OUT_DIR
    os.makedirs(out, exist_ok=True)
    for size in SIZES:
        render(size).save(os.path.join(out, "icon_%d.png" % size), optimize=True)
    print("%s: icon_{%s}.png" % (os.path.normpath(out), ",".join(str(n) for n in SIZES)))
    svg_path = os.path.join(HERE, "window_icon.svg")
    with open(svg_path, "w", encoding="utf-8", newline="\n") as f:
        f.write(svg())
    print(os.path.normpath(svg_path))


if __name__ == "__main__":
    main()

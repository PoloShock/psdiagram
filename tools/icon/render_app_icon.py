"""Draws the PS Diagram app icon (the "PS" diamond) at any size, and as an SVG approximation.

The design is the original 2013 Photoshop icon (256x256). Its three layers, measured from their pixels:
- the diamond: a square turned 45 deg (centre 128, 127.75, half-diagonal 122) with a radial fill, grey 62.5 at
  (125, 124.8) to 28 at radius 88;
- a grey (66) strip along the top-left edge, fading inwards (the diamond rotated on a grey background);
- "PS" in Segoe UI, 120 px, #EEEEEE.
Most of the look comes from the diamond's Photoshop layer effects (drop shadow, outer glow, bevel and emboss,
satin) and the text's drop shadow. Their angles and opacities are Photoshop's settings; render() approximates each
effect, with widths and strengths fitted to Photoshop's 256 px image (mean difference about 2 levels; the outline
and the letters' anti-aliasing differ most). All values are in units of the 256 px design, so every size has the
same look.

build_icons.py uses render() for every size from 20 px up (the 16 px image is the hand-tuned app_icon_16.png;
user's choice 2026-12-05). svg() writes app_icon.svg: the same design with SVG filters (lighting for
the bevel, blurs for the shadows); browsers draw it close to, not exactly like, render().

Needs Windows (Segoe UI from C:\\Windows\\Fonts) and Python 3 with Pillow and numpy.
"""
import math
import os

import numpy as np
from PIL import Image, ImageDraw, ImageFont

FONT = os.path.join(os.environ.get("WINDIR", r"C:\Windows"), "Fonts", "segoeui.ttf")
DIAMOND = (128.0, 127.75, 122.0)           # centre x, y, half-diagonal
FILL = (125.0, 124.8, 88.0, 62.5, 28.0)    # radial fill: centre x, y, radius, grey at the centre, grey outside
STRIP_GREY = 66.0
STRIP_U = (-86.4, 84.0)                    # extent along the top-left edge (0 = middle of the edge)
STRIP_V = [(3.5, 0.0), (4.5, 0.75), (6, 1.0), (8, 0.996), (12, 0.957), (16, 0.896), (20, 0.823), (24, 0.755),
           (28, 0.667), (32, 0.580), (36, 0.492), (40, 0.396), (44, 0.318), (48, 0.232), (52, 0.151), (56, 0.092),
           (60, 0.035), (64, 0.0)]         # distance inwards from the top-left edge -> alpha
TEXT = ("PS", 120.0, 127.92, 122.97, 238.0)  # text, px size, centre of its ink x, y, grey
SATIN_CURVE = [(0, 0), (32, 7), (64, 38), (96, 101), (128, 166), (159, 209), (191, 235), (223, 248), (255, 255)]

# effect values: angles and opacities from Photoshop's settings, blur widths (sigma) and strengths fitted
SHADOW = dict(opacity=0.7125, angle=120, distance=5, sigma=1.5625)        # the diamond's drop shadow
GLOW = dict(size=2.3125, gamma=0.8875)                                    # outer glow, black: falls off with distance
BEVEL = dict(sigma=60.0, depth=60.0, angle=120, altitude=30, soften=0.75, highlight=0.7875, shadow=0.85)
SATIN = dict(opacity=0.11, angle=19, distance=11, sigma=1.75)
TEXT_SHADOW = dict(opacity=0.525, angle=-23, distance=5.375, sigma=2.375)
# SVG only, chosen by drawing app_icon.svg in Edge and comparing with render(256): the outline as a dilation and a
# blur; a blur after the lighting, which also hides the 8-bit steps of the browsers' lighting
SVG_GLOW = dict(dilate=0.8, sigma=0.6)
SVG_LIGHT_BLUR = 5.0


def gauss(a, sigma):
    """Gaussian blur through FFT, zero outside."""
    if sigma <= 0:
        return a.copy()
    n = a.shape[0]
    pad = int(min(3 * sigma + 2, 2 * n))
    big = np.pad(a, pad)
    f = np.fft.fftfreq(big.shape[0])
    g = np.exp(-2 * (math.pi * sigma) ** 2 * (f[:, None] ** 2 + f[None, :] ** 2))
    return np.real(np.fft.ifft2(np.fft.fft2(big) * g))[pad:pad + n, pad:pad + n]


def shift(a, dx, dy):
    """Sub-pixel shift through FFT (content moves by +dx, +dy); used only on images that get blurred after."""
    n = a.shape[0]
    pad = int(abs(dx) + abs(dy) + 4)
    big = np.pad(a, pad)
    f = np.fft.fftfreq(big.shape[0])
    ph = np.exp(-2j * math.pi * (f[None, :] * dx + f[:, None] * dy))
    return np.real(np.fft.ifft2(np.fft.fft2(big) * ph))[pad:pad + n, pad:pad + n]


def offset(angle, distance):
    """Photoshop's shadow offset for a light angle (counter-clockwise from +x, y up): away from the light."""
    a = math.radians(angle)
    return -distance * math.cos(a), distance * math.sin(a)


def satin_curve(x):
    return np.interp(x, [p[0] / 255 for p in SATIN_CURVE], [p[1] / 255 for p in SATIN_CURVE])


def text_coverage(n, s, big=8):
    """The text's coverage at size n, placed by the centre of its ink; and its baseline origin in units."""
    text, px, tx, ty, _ = TEXT
    font = ImageFont.truetype(FONT, px * s * big)
    im = Image.new("L", (n * big, n * big))
    ImageDraw.Draw(im).text((0, 0), text, font=font, fill=255)
    t0 = np.asarray(im).astype(float).reshape(n, big, n, big).mean(axis=(1, 3)) / 255
    yy, xx = np.mgrid[0:n, 0:n] + 0.5
    ox = tx * s - (t0 * xx).sum() / t0.sum()
    oy = ty * s - (t0 * yy).sum() / t0.sum()
    im = Image.new("L", (n * big, n * big))
    ImageDraw.Draw(im).text((ox * big, oy * big), text, font=font, fill=255)
    t = np.asarray(im).astype(float).reshape(n, big, n, big).mean(axis=(1, 3)) / 255
    ascent = font.getmetrics()[0] / big
    return t, (ox / s, (oy + ascent) / s)


def render(size, ss=4):
    s = size / 256.0
    n = size
    c = (np.arange(n * ss) + 0.5) / ss / s  # sample centres in units
    Y, X = np.meshgrid(c, c, indexing="ij")
    cx, cy, h = DIAMOND
    A = ((np.abs(X - cx) + np.abs(Y - cy) <= h).astype(float)).reshape(n, ss, n, ss).mean(axis=(1, 3))
    yy, xx = (np.mgrid[0:n, 0:n] + 0.5) / s

    fx, fy, fr, g0, g1 = FILL
    C = g1 + (g0 - g1) * np.clip(1 - np.hypot(xx - fx, yy - fy) / fr, 0, 1)

    # satin: multiply black, inverted, Gaussian contour
    dx, dy = offset(SATIN["angle"], SATIN["distance"] * s)
    sa = np.abs(gauss(shift(A, dx, dy), SATIN["sigma"] * s) - gauss(shift(A, -dx, -dy), SATIN["sigma"] * s))
    C = C * (1 - (1 - satin_curve(np.clip(sa, 0, 1))) * SATIN["opacity"] * A)

    # bevel and emboss (inner, smooth): the blurred shape as a height map, lit from the light angle
    H = gauss(A, BEVEL["sigma"] * s)
    gy, gx = np.gradient(H)
    gx, gy = gx * s * BEVEL["depth"], gy * s * BEVEL["depth"]  # slope per unit
    norm = np.sqrt(gx * gx + gy * gy + 1)
    a, alt = math.radians(BEVEL["angle"]), math.radians(BEVEL["altitude"])
    lx, ly, lz = math.cos(alt) * math.cos(a), -math.cos(alt) * math.sin(a), math.sin(alt)
    shade = (-gx * lx - gy * ly + lz) / norm
    hi = gauss(np.clip((shade - lz) / (1 - lz), 0, 1), BEVEL["soften"] * s) * BEVEL["highlight"] * A
    lo = gauss(np.clip((lz - shade) / lz, 0, 1), BEVEL["soften"] * s) * BEVEL["shadow"] * A
    C = (255 - (255 - C) * (1 - hi)) * (1 - lo)

    # premultiplied composite, bottom to top: drop shadow, outer glow, diamond, strip, text shadow, text
    dx, dy = offset(SHADOW["angle"], SHADOW["distance"] * s)
    out_a = np.clip(gauss(shift(A, dx, dy), SHADOW["sigma"] * s), 0, 1) * SHADOW["opacity"]
    out_c = np.zeros((n, n))
    dout = np.where(A > 0, 0, np.maximum(0, (np.abs(xx - cx) + np.abs(yy - cy) - h) / math.sqrt(2)) * s)
    glow = np.maximum(np.clip(1 - dout / (GLOW["size"] * s), 0, 1) ** GLOW["gamma"], A)
    out_c, out_a = out_c * (1 - glow), out_a + glow * (1 - out_a)
    out_c, out_a = C * A + out_c * (1 - A), A + out_a * (1 - A)

    v = (h - ((cx - xx) + (cy - yy))) / math.sqrt(2)
    u = ((xx - cx) - (yy - cy)) / math.sqrt(2)
    vs, al = zip(*STRIP_V)
    st = np.interp(v, vs, al) * ((u >= STRIP_U[0]) & (u <= STRIP_U[1])) * A
    out_c = STRIP_GREY * st + out_c * (1 - st)

    T, _ = text_coverage(n, s)
    dx, dy = offset(TEXT_SHADOW["angle"], TEXT_SHADOW["distance"] * s)
    ts = np.clip(gauss(shift(T, dx, dy), TEXT_SHADOW["sigma"] * s), 0, 1) * TEXT_SHADOW["opacity"]
    out_c = out_c * (1 - ts)
    out_c, out_a = TEXT[4] * T + out_c * (1 - T), T + out_a * (1 - T)

    grey = np.where(out_a > 1e-6, out_c / np.maximum(out_a, 1e-6), 0)
    rgba = np.dstack([grey, grey, grey, out_a * 255])
    return Image.fromarray(np.clip(np.round(rgba), 0, 255).astype(np.uint8), "RGBA")


def svg():
    """The design as an SVG (256x256 units). The bevel is SVG lighting on the blurred shape, the satin the
    difference of two offset blurs, the glow a dilated and slightly blurred shape."""
    cx, cy, h = DIAMOND
    fx, fy, fr, g0, g1 = FILL
    diamond = "M%g,%g L%g,%g L%g,%g L%g,%g Z" % (cx, cy - h, cx + h, cy, cx, cy + h, cx - h, cy)
    grey = lambda g: "#%02x%02x%02x" % ((int(round(g)),) * 3)
    sdx, sdy = offset(SHADOW["angle"], SHADOW["distance"])
    tdx, tdy = offset(TEXT_SHADOW["angle"], TEXT_SHADOW["distance"])
    adx, ady = offset(SATIN["angle"], SATIN["distance"])
    # SVG light azimuth: clockwise from +x with y down
    azimuth = (-BEVEL["angle"]) % 360
    lz = math.sin(math.radians(BEVEL["altitude"]))
    satin_table = " ".join("%.4f" % (SATIN["opacity"] * (1 - satin_curve(x))) for x in np.linspace(0, 1, 17))
    # the strip: a gradient across the top-left edge, from the edge's middle inwards
    ex, ey = cx - h / 2, cy - h / 2
    end = STRIP_V[-1][0]
    stops = "".join('<stop offset="%.4f" stop-color="%s" stop-opacity="%.3f"/>' % (v / end, grey(STRIP_GREY), a)
                    for v, a in STRIP_V)
    _, (text_x, text_y) = text_coverage(256, 1.0)
    return "\n".join([
        '<svg xmlns="http://www.w3.org/2000/svg" width="256" height="256" viewBox="0 0 256 256">',
        "<!-- PS Diagram app icon (an approximation of the 2013 Photoshop design); written by tools/icon/render_app_icon.py,"
        " edit the values there -->",
        "<defs>",
        '<radialGradient id="fill" gradientUnits="userSpaceOnUse" cx="%g" cy="%g" r="%g">'
        '<stop offset="0" stop-color="%s"/><stop offset="1" stop-color="%s"/></radialGradient>'
        % (fx, fy, fr, grey(g0), grey(g1)),
        '<linearGradient id="strip" gradientUnits="userSpaceOnUse" x1="%.3f" y1="%.3f" x2="%.3f" y2="%.3f">%s'
        "</linearGradient>" % (ex, ey, ex + end / math.sqrt(2), ey + end / math.sqrt(2), stops),
        '<filter id="shadow" x="-10%%" y="-10%%" width="120%%" height="120%%">'
        '<feOffset in="SourceAlpha" dx="%.3f" dy="%.3f"/><feGaussianBlur stdDeviation="%g"/>'
        '<feComponentTransfer><feFuncA type="linear" slope="%g"/></feComponentTransfer></filter>'
        % (sdx, sdy, SHADOW["sigma"], SHADOW["opacity"]),
        '<filter id="glow" x="-10%%" y="-10%%" width="120%%" height="120%%">'
        '<feMorphology in="SourceAlpha" operator="dilate" radius="%g"/><feGaussianBlur stdDeviation="%g"/>'
        "</filter>" % (SVG_GLOW["dilate"], SVG_GLOW["sigma"]),
        '<filter id="effects" x="0" y="0" width="100%" height="100%" color-interpolation-filters="sRGB">',
        # satin: |blur(shape moved one way) - blur(shape moved the other way)|, through the contour, as black
        '<feOffset in="SourceAlpha" dx="%.3f" dy="%.3f" result="sa1"/>' % (adx, ady),
        '<feGaussianBlur in="sa1" stdDeviation="%g" result="sb1"/>' % SATIN["sigma"],
        '<feOffset in="SourceAlpha" dx="%.3f" dy="%.3f" result="sa2"/>' % (-adx, -ady),
        '<feGaussianBlur in="sa2" stdDeviation="%g" result="sb2"/>' % SATIN["sigma"],
        '<feComposite in="sb1" in2="sb2" operator="arithmetic" k2="1" k3="-1" result="sd1"/>',
        '<feComposite in="sb2" in2="sb1" operator="arithmetic" k2="1" k3="-1" result="sd2"/>',
        '<feComposite in="sd1" in2="sd2" operator="arithmetic" k2="1" k3="1" result="sd"/>',
        '<feComponentTransfer in="sd" result="satinA"><feFuncA type="table" tableValues="%s"/></feComponentTransfer>'
        % satin_table,
        '<feFlood flood-color="#000" result="black"/>',
        '<feComposite in="black" in2="satinA" operator="in" result="satin"/>',
        # bevel: diffuse lighting of the blurred shape = cos(angle to the light); highlight above the flat value,
        # shadow below it
        '<feGaussianBlur in="SourceAlpha" stdDeviation="%g" result="height"/>' % BEVEL["sigma"],
        '<feDiffuseLighting in="height" surfaceScale="%g" diffuseConstant="1" lighting-color="#fff" '
        'result="lit"><feDistantLight azimuth="%g" elevation="%g"/></feDiffuseLighting>'
        % (BEVEL["depth"] / 2, azimuth, BEVEL["altitude"]),  # a Sobel slope is twice the central difference
        '<feGaussianBlur in="lit" stdDeviation="%g" result="lits"/>' % SVG_LIGHT_BLUR,
        '<feColorMatrix in="lits" type="matrix" values="0 0 0 0 1  0 0 0 0 1  0 0 0 0 1  %.4f 0 0 0 %.4f" '
        'result="hi"/>' % (BEVEL["highlight"] / (1 - lz), -BEVEL["highlight"] * lz / (1 - lz)),
        '<feColorMatrix in="lits" type="matrix" values="0 0 0 0 0  0 0 0 0 0  0 0 0 0 0  %.4f 0 0 0 %.4f" '
        'result="lo"/>' % (-BEVEL["shadow"] / lz, BEVEL["shadow"]),
        '<feMerge result="all"><feMergeNode in="SourceGraphic"/><feMergeNode in="satin"/>'
        '<feMergeNode in="hi"/><feMergeNode in="lo"/></feMerge>',
        '<feComposite in="all" in2="SourceAlpha" operator="in"/>',
        "</filter>",
        '<filter id="textshadow" x="-20%%" y="-20%%" width="140%%" height="140%%">'
        '<feOffset in="SourceAlpha" dx="%.3f" dy="%.3f"/><feGaussianBlur stdDeviation="%g"/>'
        '<feComponentTransfer><feFuncA type="linear" slope="%g"/></feComponentTransfer></filter>'
        % (tdx, tdy, TEXT_SHADOW["sigma"], TEXT_SHADOW["opacity"]),
        '<clipPath id="inside"><path d="%s"/></clipPath>' % diamond,
        "</defs>",
        '<path d="%s" fill="#000" filter="url(#shadow)"/>' % diamond,
        '<path d="%s" fill="#000" filter="url(#glow)"/>' % diamond,
        '<path d="%s" fill="url(#fill)" filter="url(#effects)"/>' % diamond,
        '<path d="%s" fill="url(#strip)" clip-path="url(#inside)"/>' % diamond,
        '<g font-family="Segoe UI, sans-serif" font-size="%g">' % TEXT[1],
        '<text x="%.2f" y="%.2f" fill="#000" filter="url(#textshadow)" clip-path="url(#inside)">%s</text>'
        % (text_x, text_y, TEXT[0]),
        '<text x="%.2f" y="%.2f" fill="%s">%s</text>' % (text_x, text_y, grey(TEXT[4]), TEXT[0]),
        "</g>",
        "</svg>",
    ]) + "\n"

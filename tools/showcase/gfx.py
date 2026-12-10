"""A small Pillow-only drawing layer: anti-aliased shapes, gradients, clipping, shadows and SVG path strokes.

Coordinates are in dp (the unit the Kotlin code uses); the canvas multiplies by `scale` to get pixels. Shapes are drawn
into a supersampled mask and averaged down, which gives clean edges without any dependency beyond Pillow.
Gradients use absolute dp coordinates and are built with Pillow's own gradient generators and an affine transform.
"""
import math
import re
from dataclasses import dataclass
from typing import List, Optional, Sequence, Tuple

from PIL import Image, ImageChops, ImageDraw, ImageFilter

SS = 4  # supersampling factor for shape masks


def hex_rgb(h: str) -> Tuple[int, int, int]:
    return int(h[1:3], 16), int(h[3:5], 16), int(h[5:7], 16)


def rgb_hex(c) -> str:
    return "#%02X%02X%02X" % tuple(int(round(v)) for v in c)


def mix(a: str, b: str, t: float) -> str:
    ra, rb = hex_rgb(a), hex_rgb(b)
    return rgb_hex([ra[i] + (rb[i] - ra[i]) * t for i in range(3)])


def over(fg: str, alpha: float, bg: str) -> str:
    """fg at `alpha` composited over opaque bg (Compose's compositeOver)."""
    return mix(bg, fg, alpha)


# ---------------------------------------------------------------------------------------------------------------
# Paints
# ---------------------------------------------------------------------------------------------------------------
Stop = Tuple[str, float]  # (hex color, alpha 0..1)


@dataclass(frozen=True)
class Solid:
    color: str
    alpha: float = 1.0


@dataclass(frozen=True)
class Linear:
    """Two-stop linear gradient between absolute dp points p0 and p1 (clamped outside), like Brush.linearGradient."""
    p0: Tuple[float, float]
    p1: Tuple[float, float]
    c0: Stop
    c1: Stop


@dataclass(frozen=True)
class Radial:
    """Two-stop radial gradient, like Brush.radialGradient(listOf(inner, outer), center, radius)."""
    center: Tuple[float, float]
    radius: float
    c0: Stop
    c1: Stop


@dataclass(frozen=True)
class Sweep:
    """Two-stop sweep (conic) gradient from start_deg over sweep_deg (clockwise, 0 = 3 o'clock), like Brush.sweepGradient.
    Both stops must share one alpha."""
    center: Tuple[float, float]
    start_deg: float
    sweep_deg: float
    c0: Stop
    c1: Stop


Paint = object


def _premultiplied_pair(c0: Stop, c1: Stop):
    """A stop with alpha 0 contributes no color of its own (Compose interpolates premultiplied)."""
    (h0, a0), (h1, a1) = c0, c1
    if a0 == 0:
        h0 = h1
    if a1 == 0:
        h1 = h0
    return (h0, a0), (h1, a1)


def _padded_ramp() -> Image.Image:
    ramp = Image.new("L", (256, 768), 0)
    ramp.paste(Image.linear_gradient("L"), (0, 256))
    ramp.paste(255, (0, 512, 256, 768))
    return ramp


_RAMP = _padded_ramp()
# Pillow's radial gradient reaches 255 only in the corners (about 179 at the middle of each side); stretch it so that
# 255 is exactly the radius, as in Brush.radialGradient.
_RADIAL = Image.radial_gradient("L").point(lambda v: min(255, int(round(v * 255 / 179.5))))


def _alpha_from_t(t: Image.Image, a0: float, a1: float) -> Image.Image:
    if a0 == a1:
        return Image.new("L", t.size, int(round(a0 * 255)))
    return t.point(lambda v: int(round(255 * (a0 + (a1 - a0) * v / 255.0))))


def _color_from_t(t: Image.Image, h0: str, h1: str) -> Image.Image:
    if h0 == h1:
        return Image.new("RGB", t.size, hex_rgb(h0))
    return Image.composite(Image.new("RGB", t.size, hex_rgb(h1)), Image.new("RGB", t.size, hex_rgb(h0)), t)


# ---------------------------------------------------------------------------------------------------------------
# SVG path flattening (the Lucide path data the app draws with Compose's PathParser)
# ---------------------------------------------------------------------------------------------------------------
_NUM = re.compile(r"[-+]?(?:\d*\.\d+|\d+\.?)(?:[eE][-+]?\d+)?")


def _arc_points(x1, y1, rx, ry, phi_deg, fa, fs, x2, y2, steps=24):
    if rx == 0 or ry == 0 or (x1 == x2 and y1 == y2):
        return [(x2, y2)]
    phi = math.radians(phi_deg)
    cp, sp = math.cos(phi), math.sin(phi)
    dx, dy = (x1 - x2) / 2, (y1 - y2) / 2
    x1p, y1p = cp * dx + sp * dy, -sp * dx + cp * dy
    rx, ry = abs(rx), abs(ry)
    lam = (x1p ** 2) / (rx ** 2) + (y1p ** 2) / (ry ** 2)
    if lam > 1:
        s = math.sqrt(lam)
        rx, ry = rx * s, ry * s
    num = rx ** 2 * ry ** 2 - rx ** 2 * y1p ** 2 - ry ** 2 * x1p ** 2
    den = rx ** 2 * y1p ** 2 + ry ** 2 * x1p ** 2
    coef = math.sqrt(max(0.0, num / den)) * (-1 if fa == fs else 1)
    cxp, cyp = coef * rx * y1p / ry, -coef * ry * x1p / rx
    cx, cy = cp * cxp - sp * cyp + (x1 + x2) / 2, sp * cxp + cp * cyp + (y1 + y2) / 2

    def angle(ux, uy, vx, vy):
        a = math.atan2(ux * vy - uy * vx, ux * vx + uy * vy)
        return a

    th1 = angle(1, 0, (x1p - cxp) / rx, (y1p - cyp) / ry)
    dth = angle((x1p - cxp) / rx, (y1p - cyp) / ry, (-x1p - cxp) / rx, (-y1p - cyp) / ry)
    if not fs and dth > 0:
        dth -= 2 * math.pi
    elif fs and dth < 0:
        dth += 2 * math.pi
    pts = []
    for i in range(1, steps + 1):
        t = th1 + dth * i / steps
        x = cp * rx * math.cos(t) - sp * ry * math.sin(t) + cx
        y = sp * rx * math.cos(t) + cp * ry * math.sin(t) + cy
        pts.append((x, y))
    pts[-1] = (x2, y2)
    return pts


def flatten_svg_path(d: str, curve_steps: int = 16) -> List[List[Tuple[float, float]]]:
    """Returns a list of polylines (one per subpath) for an SVG path string, in the path's own units."""
    i, n = 0, len(d)
    subpaths: List[List[Tuple[float, float]]] = []
    cur: List[Tuple[float, float]] = []
    x = y = sx = sy = 0.0
    last_c2 = last_q = None
    cmd = None

    def skip():
        nonlocal i
        while i < n and d[i] in " ,\t\n\r":
            i += 1

    def number():
        nonlocal i
        skip()
        m = _NUM.match(d, i)
        if not m:
            raise ValueError(f"bad number in path at {i}: {d[i:i + 12]!r}")
        i = m.end()
        return float(m.group(0))

    def flag():
        nonlocal i
        skip()
        v = d[i]
        i += 1
        return int(v)

    def has_number():
        skip()
        return i < n and (d[i] in "+-." or d[i].isdigit())

    while True:
        skip()
        if i >= n:
            break
        if d[i].isalpha():
            cmd = d[i]
            i += 1
            if cmd in "Zz":
                if cur:
                    cur.append((sx, sy))
                    subpaths.append(cur)
                    cur = []
                x, y = sx, sy
                last_c2 = last_q = None
                continue
        elif cmd is None:
            raise ValueError("path must start with a command")
        rel = cmd.islower()
        c = cmd.upper()
        if c == "M":
            nx, ny = number(), number()
            if rel:
                nx, ny = x + nx, y + ny
            if cur:
                subpaths.append(cur)
            cur = [(nx, ny)]
            x, y, sx, sy = nx, ny, nx, ny
            cmd = "l" if rel else "L"  # extra pairs are implicit line-to
            last_c2 = last_q = None
        elif c == "L":
            nx, ny = number(), number()
            if rel:
                nx, ny = x + nx, y + ny
            cur.append((nx, ny))
            x, y = nx, ny
            last_c2 = last_q = None
        elif c == "H":
            nx = number()
            x = x + nx if rel else nx
            cur.append((x, y))
            last_c2 = last_q = None
        elif c == "V":
            ny = number()
            y = y + ny if rel else ny
            cur.append((x, y))
            last_c2 = last_q = None
        elif c in "CS":
            if c == "C":
                x1, y1 = number(), number()
                if rel:
                    x1, y1 = x + x1, y + y1
            else:
                x1, y1 = (2 * x - last_c2[0], 2 * y - last_c2[1]) if last_c2 else (x, y)
            x2, y2, nx, ny = number(), number(), number(), number()
            if rel:
                x2, y2, nx, ny = x + x2, y + y2, x + nx, y + ny
            for k in range(1, curve_steps + 1):
                t = k / curve_steps
                u = 1 - t
                cur.append((u ** 3 * x + 3 * u * u * t * x1 + 3 * u * t * t * x2 + t ** 3 * nx,
                            u ** 3 * y + 3 * u * u * t * y1 + 3 * u * t * t * y2 + t ** 3 * ny))
            last_c2 = (x2, y2)
            last_q = None
            x, y = nx, ny
        elif c in "QT":
            if c == "Q":
                x1, y1 = number(), number()
                if rel:
                    x1, y1 = x + x1, y + y1
            else:
                x1, y1 = (2 * x - last_q[0], 2 * y - last_q[1]) if last_q else (x, y)
            nx, ny = number(), number()
            if rel:
                nx, ny = x + nx, y + ny
            for k in range(1, curve_steps + 1):
                t = k / curve_steps
                u = 1 - t
                cur.append((u * u * x + 2 * u * t * x1 + t * t * nx, u * u * y + 2 * u * t * y1 + t * t * ny))
            last_q = (x1, y1)
            last_c2 = None
            x, y = nx, ny
        elif c == "A":
            rx, ry, rot = number(), number(), number()
            fa, fs = flag(), flag()
            nx, ny = number(), number()
            if rel:
                nx, ny = x + nx, y + ny
            cur.extend(_arc_points(x, y, rx, ry, rot, fa, fs, nx, ny))
            x, y = nx, ny
            last_c2 = last_q = None
        else:
            raise ValueError(f"unsupported path command {cmd!r}")
        skip()
        if i < n and not d[i].isalpha() and not has_number():
            raise ValueError(f"unexpected character in path at {i}")
    if cur:
        subpaths.append(cur)
    return subpaths


# ---------------------------------------------------------------------------------------------------------------
# Canvas
# ---------------------------------------------------------------------------------------------------------------
Rect = Tuple[float, float, float, float]  # x, y, w, h in dp


class Canvas:
    def __init__(self, width_dp: float, height_dp: float, scale: float, background: str):
        self.S = scale
        self.w_dp, self.h_dp = width_dp, height_dp
        self.img = Image.new("RGB", (int(math.ceil(width_dp * scale)), int(math.ceil(height_dp * scale))), hex_rgb(background))
        self._clips: List[Tuple[Tuple[int, int, int, int], Image.Image]] = []

    # -- internals -------------------------------------------------------------------------------------------
    def _px_box(self, x, y, w, h, pad=1):
        S = self.S
        return (int(math.floor(x * S)) - pad, int(math.floor(y * S)) - pad,
                int(math.ceil((x + w) * S)) + pad, int(math.ceil((y + h) * S)) + pad)

    def _mask(self, box, draw_fn, antialias=True) -> Image.Image:
        """Draws a shape into an 'L' mask for the pixel box `box`, supersampled; draw_fn(draw, to_ss) does the drawing."""
        bw, bh = box[2] - box[0], box[3] - box[1]
        if bw <= 0 or bh <= 0:
            return Image.new("L", (max(bw, 1), max(bh, 1)), 0)
        k = SS if antialias else 1
        m = Image.new("L", (bw * k, bh * k), 0)
        d = ImageDraw.Draw(m)

        def to_ss(px, py):  # dp -> supersampled local pixel
            return ((px * self.S - box[0]) * k, (py * self.S - box[1]) * k)

        draw_fn(d, to_ss, k)
        return m.reduce(k) if k > 1 else m

    def _paint_layer(self, paint, box) -> Tuple[Image.Image, Image.Image]:
        bw, bh = box[2] - box[0], box[3] - box[1]
        size = (bw, bh)
        S = self.S
        if isinstance(paint, Solid):
            return Image.new("RGB", size, hex_rgb(paint.color)), Image.new("L", size, int(round(paint.alpha * 255)))
        if isinstance(paint, Linear):
            (h0, a0), (h1, a1) = _premultiplied_pair(paint.c0, paint.c1)
            (x0, y0), (x1, y1) = paint.p0, paint.p1
            dx, dy = x1 - x0, y1 - y0
            l2 = dx * dx + dy * dy
            if l2 == 0:
                return Image.new("RGB", size, hex_rgb(h1)), Image.new("L", size, int(round(a1 * 255)))
            # t(i, j) for layer pixel (i, j): absolute dp = ((box0 + i + .5) / S, (box1 + j + .5) / S)
            ax, ay = dx / (S * l2), dy / (S * l2)
            c = (dx * ((box[0] + 0.5) / S - x0) + dy * ((box[1] + 0.5) / S - y0)) / l2
            # source row = 256 + 255 * t  (the ramp is padded so t outside 0..1 clamps)
            t = _RAMP.transform(size, Image.AFFINE, (0, 0, 128, 255 * ax, 255 * ay, 256 + 255 * c + 0.5), resample=Image.BILINEAR)
            return _color_from_t(t, h0, h1), _alpha_from_t(t, a0, a1)
        if isinstance(paint, Radial):
            (h0, a0), (h1, a1) = _premultiplied_pair(paint.c0, paint.c1)
            r_px = max(1, int(round(paint.radius * S)))
            g = _RADIAL.resize((2 * r_px, 2 * r_px), Image.BILINEAR)
            t = Image.new("L", size, 255)
            cx = int(round(paint.center[0] * S)) - box[0] - r_px
            cy = int(round(paint.center[1] * S)) - box[1] - r_px
            t.paste(g, (cx, cy))
            return _color_from_t(t, h0, h1), _alpha_from_t(t, a0, a1)
        if isinstance(paint, Sweep):
            (h0, a0), (h1, a1) = _premultiplied_pair(paint.c0, paint.c1)
            layer = Image.new("RGB", size, hex_rgb(h1))
            d = ImageDraw.Draw(layer)
            cx, cy = paint.center[0] * S - box[0], paint.center[1] * S - box[1]
            reach = math.hypot(bw, bh) + 4 * S
            n = 180
            for i in range(n):
                t0, t1 = i / n, (i + 1) / n
                a_start = paint.start_deg + paint.sweep_deg * t0
                a_end = paint.start_deg + paint.sweep_deg * t1 + 0.6
                d.pieslice([cx - reach, cy - reach, cx + reach, cy + reach], a_start, a_end, fill=hex_rgb(mix(h0, h1, (t0 + t1) / 2)))
            return layer, Image.new("L", size, int(round(a0 * 255)))
        raise TypeError(paint)

    def _apply(self, box, mask: Image.Image, paint, extra_alpha: float = 1.0):
        # clip the box to the canvas and to active clips
        cw, ch = self.img.size
        x0, y0 = max(box[0], 0), max(box[1], 0)
        x1, y1 = min(box[2], cw), min(box[3], ch)
        for cbox, cmask in self._clips:
            x0, y0, x1, y1 = max(x0, cbox[0]), max(y0, cbox[1]), min(x1, cbox[2]), min(y1, cbox[3])
        if x1 <= x0 or y1 <= y0:
            return
        sub = (x0 - box[0], y0 - box[1], x1 - box[0], y1 - box[1])
        m = mask.crop(sub)
        for cbox, cmask in self._clips:
            m = ImageChops.multiply(m, cmask.crop((x0 - cbox[0], y0 - cbox[1], x1 - cbox[0], y1 - cbox[1])))
        layer_rgb, layer_a = self._paint_layer(paint, box)
        a = ImageChops.multiply(m, layer_a.crop(sub))
        if extra_alpha < 1.0:
            a = a.point(lambda v: int(round(v * extra_alpha)))
        region = self.img.crop((x0, y0, x1, y1))
        self.img.paste(Image.composite(layer_rgb.crop(sub), region, a), (x0, y0))

    # -- clipping --------------------------------------------------------------------------------------------
    def push_clip_rrect(self, x, y, w, h, r):
        box = self._px_box(x, y, w, h)
        mask = self._mask(box, lambda d, t, k: d.rounded_rectangle([*t(x, y), *t(x + w, y + h)], radius=min(r, w / 2, h / 2) * self.S * k, fill=255))
        self._clips.append((box, mask))

    def pop_clip(self):
        self._clips.pop()

    # -- shapes ----------------------------------------------------------------------------------------------
    def rrect(self, x, y, w, h, r, paint):
        box = self._px_box(x, y, w, h)
        rr = min(r, w / 2, h / 2)
        mask = self._mask(box, lambda d, t, k: d.rounded_rectangle([*t(x, y), *t(x + w, y + h)], radius=rr * self.S * k, fill=255))
        self._apply(box, mask, paint)

    def rrect_border(self, x, y, w, h, r, width, paint):
        """A border drawn inside the bounds, like Modifier.border."""
        box = self._px_box(x, y, w, h)
        rr = min(r, w / 2, h / 2)

        def draw(d, t, k):
            d.rounded_rectangle([*t(x, y), *t(x + w, y + h)], radius=rr * self.S * k, fill=255)
            if w - 2 * width > 0 and h - 2 * width > 0:
                d.rounded_rectangle([*t(x + width, y + width), *t(x + w - width, y + h - width)],
                                    radius=max(rr - width, 0) * self.S * k, fill=0)

        self._apply(box, self._mask(box, draw), paint)

    def rrect_stroke(self, x, y, w, h, r, width, paint):
        """A stroke centered on the rounded-rectangle path (DrawScope's Stroke style)."""
        pad = width
        box = self._px_box(x - pad, y - pad, w + 2 * pad, h + 2 * pad)

        def draw(d, t, k):
            ox0, oy0 = t(x - width / 2, y - width / 2)
            ox1, oy1 = t(x + w + width / 2, y + h + width / 2)
            d.rounded_rectangle([ox0, oy0, ox1, oy1], radius=(r + width / 2) * self.S * k, fill=255)
            ix0, iy0 = t(x + width / 2, y + width / 2)
            ix1, iy1 = t(x + w - width / 2, y + h - width / 2)
            d.rounded_rectangle([ix0, iy0, ix1, iy1], radius=max(r - width / 2, 0) * self.S * k, fill=0)

        self._apply(box, self._mask(box, draw), paint)

    def rect(self, x, y, w, h, paint):
        box = self._px_box(x, y, w, h, pad=0)
        mask = Image.new("L", (box[2] - box[0], box[3] - box[1]), 255)
        self._apply(box, mask, paint)

    def circle(self, cx, cy, r, paint):
        box = self._px_box(cx - r, cy - r, 2 * r, 2 * r)
        mask = self._mask(box, lambda d, t, k: d.ellipse([*t(cx - r, cy - r), *t(cx + r, cy + r)], fill=255))
        self._apply(box, mask, paint)

    def circle_stroke(self, cx, cy, r, width, paint):
        box = self._px_box(cx - r - width, cy - r - width, 2 * (r + width), 2 * (r + width))

        def draw(d, t, k):
            d.ellipse([*t(cx - r - width / 2, cy - r - width / 2), *t(cx + r + width / 2, cy + r + width / 2)], fill=255)
            d.ellipse([*t(cx - r + width / 2, cy - r + width / 2), *t(cx + r - width / 2, cy + r - width / 2)], fill=0)

        self._apply(box, self._mask(box, draw), paint)

    def polygon(self, pts: Sequence[Tuple[float, float]], paint):
        xs, ys = [p[0] for p in pts], [p[1] for p in pts]
        box = self._px_box(min(xs), min(ys), max(xs) - min(xs), max(ys) - min(ys))
        mask = self._mask(box, lambda d, t, k: d.polygon([t(*p) for p in pts], fill=255))
        self._apply(box, mask, paint)

    def polyline(self, pts: Sequence[Tuple[float, float]], width: float, paint, round_caps: bool = True):
        """A stroked polyline with round caps and joins. `width` in dp."""
        if not pts:
            return
        xs, ys = [p[0] for p in pts], [p[1] for p in pts]
        pad = width
        box = self._px_box(min(xs) - pad, min(ys) - pad, max(xs) - min(xs) + 2 * pad, max(ys) - min(ys) + 2 * pad)

        def draw(d, t, k):
            wpx = max(1, int(round(width * self.S * k)))
            tp = [t(*p) for p in pts]
            if len(tp) > 1:
                d.line(tp, fill=255, width=wpx, joint="curve")
            if round_caps:
                rr = wpx / 2
                for (px, py) in tp:
                    d.ellipse([px - rr, py - rr, px + rr, py + rr], fill=255)

        self._apply(box, self._mask(box, draw), paint)

    def arc_stroke(self, cx, cy, r, start_deg, sweep_deg, width, paint, round_caps=True, steps_per_deg=0.5):
        """A circular arc stroke; 0 degrees = 3 o'clock, angles grow clockwise (y-down), like drawArc."""
        n = max(2, int(abs(sweep_deg) * steps_per_deg) + 2)
        pts = [(cx + r * math.cos(math.radians(start_deg + sweep_deg * i / n)),
                cy + r * math.sin(math.radians(start_deg + sweep_deg * i / n))) for i in range(n + 1)]
        self.polyline(pts, width, paint, round_caps)

    def shadow_rrect(self, x, y, w, h, r, blur_dp, dy_dp, color, alpha):
        """A soft drop shadow (an approximation of Android's elevation shadow, not its exact algorithm)."""
        pad = blur_dp * 3 + 2
        box = self._px_box(x - pad, y - pad + dy_dp, w + 2 * pad, h + 2 * pad)
        rr = min(r, w / 2, h / 2)
        m = self._mask(box, lambda d, t, k: d.rounded_rectangle([*t(x, y + dy_dp), *t(x + w, y + h + dy_dp)], radius=rr * self.S * k, fill=255))
        m = m.filter(ImageFilter.GaussianBlur(blur_dp * self.S / 2))
        self._apply(box, m, Solid(color, alpha))

    # -- text mask -------------------------------------------------------------------------------------------
    def mask_from_draw(self, box_dp: Rect, draw_fn):
        """Lets text code draw into a full-resolution 'L' mask covering box_dp (no supersampling: text is already smooth)."""
        x, y, w, h = box_dp
        box = self._px_box(x, y, w, h, pad=2)
        bw, bh = box[2] - box[0], box[3] - box[1]
        m = Image.new("L", (bw, bh), 0)
        draw_fn(ImageDraw.Draw(m), lambda px, py: (px * self.S - box[0], py * self.S - box[1]))
        return box, m

    def apply_mask(self, box, mask, paint):
        self._apply(box, mask, paint)

    def save(self, path, **kw):
        self.img.save(path, **kw)

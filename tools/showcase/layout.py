"""A tiny layout toolkit that follows Compose's rules closely enough to measure and place the components.

Every widget has measure(max_w) -> (w, h) in dp and paint(x, y, w, h). Rows and padding use START and END, so in a
right-to-left context the first child sits at the right edge, exactly as the Kotlin components mirror.
"""
import math
from typing import List, Optional, Sequence, Tuple

import gfx
import text as textlib
import tokens

INF = 10 ** 6


class Ctx:
    """Everything a widget needs: theme colors, language, direction, typesetter, the canvas and a coverage log."""

    def __init__(self, theme: str, lang: str, scale: float = 1.5, font_scale: float = 1.0):
        self.theme = theme
        self.lang = lang
        self.rtl = lang == "ar"
        self.script = "arabic" if self.rtl else "latin"
        self.c = tokens.theme_colors(theme)
        self.dark = theme == "dark"
        self.a = tokens.specs()["alpha"]
        self.sz = tokens.specs()["size"]
        self.sp = tokens.spacing()
        self.shapes = tokens.shapes()
        self.elev = tokens.elevation(theme)
        self.subjects = tokens.subject_colors()
        self.scale = scale
        self.font_scale = font_scale
        self.ts = textlib.Typesetter(scale, self.rtl, lang)
        # Labels, captions and legends are documentation, always English and left to right, whatever the specimen language.
        self.chrome = textlib.Typesetter(scale, False, "en")
        self.cv: Optional[gfx.Canvas] = None
        self.coverage: set = set()   # {(component, state)} actually painted
        self.marks: dict = {}        # named rectangles painted, for layout tests: name -> (x, y, w, h)
        self.facts: set = set()      # specimen parameters recorded while building, compared with the Kotlin source

    def fact(self, kind: str, value) -> None:
        """Records one parameter of the specimen being built ("flag:disabled", "num:0.62", ...); see kotlin_specimens.py."""
        self.facts.add(f"{kind}:{value}")

    def st(self, role: str) -> textlib.Style:
        return textlib.style(self.script, role, self.font_scale)

    def chrome_style(self, role: str) -> textlib.Style:
        return textlib.style("latin", role)

    def mark(self, name: str, x: float, y: float, w: float, h: float):
        self.marks[name] = (x, y, w, h)

    # start/end helpers -------------------------------------------------------------------------------------
    def start_x(self, x: float, w: float, offset: float, size: float) -> float:
        """Left coordinate of a child of width `size` placed `offset` from the START edge of a box (x, w)."""
        return x + w - offset - size if self.rtl else x + offset


class W:
    def measure(self, max_w: float) -> Tuple[float, float]:
        raise NotImplementedError

    def paint(self, x: float, y: float, w: float, h: float) -> None:
        raise NotImplementedError


class Spacer(W):
    def __init__(self, w: float = 0, h: float = 0):
        self.w, self.h = w, h

    def measure(self, max_w):
        return self.w, self.h

    def paint(self, x, y, w, h):
        pass


class Text(W):
    """Wrapped text. Content-sized (like a Compose Text); `align` is start | center | end inside its own box."""

    def __init__(self, ctx: Ctx, string: str, role: str, color: str, alpha: float = 1.0, align: str = "start",
                 rtl: Optional[bool] = None, max_lines: Optional[int] = None, st: Optional[textlib.Style] = None,
                 no_wrap: bool = False):
        self.ctx, self.string, self.align, self.rtl = ctx, string, align, rtl
        self.style = st or ctx.st(role)
        self.paint_ = gfx.Solid(color, alpha)
        self.max_lines, self.no_wrap = max_lines, no_wrap
        self._lines: List[str] = []

    def _lines_for(self, max_w):
        if self.no_wrap:
            return [self.string]
        lines = self.ctx.ts.wrap(self.string, self.style, max_w, self.rtl)
        if self.max_lines and len(lines) > self.max_lines:
            lines = lines[: self.max_lines]
        return lines

    def measure(self, max_w):
        self._lines = self._lines_for(max_w)
        return self.ctx.ts.block_width(self._lines, self.style, self.rtl), len(self._lines) * self.style.line

    def paint(self, x, y, w, h):
        lines = self._lines or self._lines_for(w)
        self.ctx.ts.draw_block(self.ctx.cv, x, y, lines, self.style, self.paint_, w, self.rtl, self.align)


class Row(W):
    """Children from START to END. `flex` indexes shrink-to-fit text children (weight(1f, fill = false));
    `fill` indexes expand to the remaining width (weight(1f)). `center` centres the content when the row is wider."""

    def __init__(self, ctx: Ctx, children: Sequence[Optional[W]], gap: float = 0, valign: str = "center",
                 flex: Sequence[int] = (), fill: Sequence[int] = (), center: bool = False, full_width: bool = False):
        self.ctx = ctx
        self.children = [c for c in children if c is not None]
        remap = {i: j for j, i in enumerate([i for i, c in enumerate(children) if c is not None])}
        self.flex = {remap[i] for i in flex if i in remap}
        self.fill = {remap[i] for i in fill if i in remap}
        self.gap, self.valign, self.center, self.full_width = gap, valign, center, full_width
        self._sizes: List[Tuple[float, float]] = []

    def measure(self, max_w):
        n = len(self.children)
        gaps = self.gap * max(n - 1, 0)
        sizes: List[Optional[Tuple[float, float]]] = [None] * n
        used = gaps
        for i, ch in enumerate(self.children):
            if i in self.flex or i in self.fill:
                continue
            sizes[i] = ch.measure(max(max_w - used, 0))
            used += sizes[i][0]
        remaining = max(max_w - used, 0)
        flexible = [i for i in range(n) if i in self.flex or i in self.fill]
        for i in flexible:
            sizes[i] = self.children[i].measure(remaining)
            if i in self.fill and max_w < INF:
                sizes[i] = (remaining / max(len([j for j in flexible if j in self.fill]), 1), sizes[i][1])
        self._sizes = sizes  # type: ignore
        w = sum(s[0] for s in sizes) + gaps
        if self.full_width and max_w < INF:
            w = max_w
        return w, max((s[1] for s in sizes), default=0)

    def paint(self, x, y, w, h):
        if not self._sizes:
            self.measure(w)
        content = sum(s[0] for s in self._sizes) + self.gap * max(len(self._sizes) - 1, 0)
        offset = (w - content) / 2 if (self.center and w > content) else 0
        for ch, (cw, chh) in zip(self.children, self._sizes):
            cy = y + {"center": (h - chh) / 2, "top": 0, "bottom": h - chh}[self.valign]
            ch.paint(self.ctx.start_x(x, w, offset, cw), cy, cw, chh)
            offset += cw + self.gap


class Column(W):
    def __init__(self, ctx: Ctx, children: Sequence[Optional[W]], gap: float = 0, halign: str = "start"):
        self.ctx = ctx
        self.children = [c for c in children if c is not None]
        self.gap, self.halign = gap, halign
        self._sizes: List[Tuple[float, float]] = []

    def measure(self, max_w):
        self._sizes = [c.measure(max_w) for c in self.children]
        w = max((s[0] for s in self._sizes), default=0)
        h = sum(s[1] for s in self._sizes) + self.gap * max(len(self._sizes) - 1, 0)
        if self.halign == "stretch" and max_w < INF:
            w = max_w
        return w, h

    def paint(self, x, y, w, h):
        if not self._sizes:
            self.measure(w)
        cy = y
        for ch, (cw, chh) in zip(self.children, self._sizes):
            if self.halign == "stretch":
                ch.paint(x, cy, w, chh)
            elif self.halign == "center":
                ch.paint(x + (w - cw) / 2, cy, cw, chh)
            else:
                ch.paint(self.ctx.start_x(x, w, 0, cw), cy, cw, chh)
            cy += chh + self.gap


class Pad(W):
    """Padding with start/end, like Modifier.padding(start =, end =)."""

    def __init__(self, ctx: Ctx, child: W, start: float = 0, top: float = 0, end: float = 0, bottom: float = 0):
        self.ctx, self.child, self.s, self.t, self.e, self.b = ctx, child, start, top, end, bottom

    def measure(self, max_w):
        cw, ch = self.child.measure(max(max_w - self.s - self.e, 0))
        return cw + self.s + self.e, ch + self.t + self.b

    def paint(self, x, y, w, h):
        left = self.s if not self.ctx.rtl else self.e
        self.child.paint(x + left, y + self.t, w - self.s - self.e, h - self.t - self.b)


class Sized(W):
    """Forces a minimum size (defaultMinSize) and optionally centres the child."""

    def __init__(self, child: W, min_w: float = 0, min_h: float = 0, fill_width: bool = False):
        self.child, self.min_w, self.min_h, self.fill_width = child, min_w, min_h, fill_width

    def measure(self, max_w):
        cw, ch = self.child.measure(max_w)
        return (max_w if self.fill_width and max_w < INF else max(cw, self.min_w)), max(ch, self.min_h)

    def paint(self, x, y, w, h):
        cw, ch = self.child.measure(w)
        self.child.paint(x + (w - cw) / 2, y + (h - ch) / 2, cw, ch)


class Fixed(W):
    """Draws via a callback with a known size (icons, dots, bars)."""

    def __init__(self, w: float, h: float, fn):
        self.w, self.h, self.fn = w, h, fn

    def measure(self, max_w):
        return self.w, self.h

    def paint(self, x, y, w, h):
        self.fn(x, y, w, h)


# ---------------------------------------------------------------------------------------------------------------
# Icons
# ---------------------------------------------------------------------------------------------------------------
def draw_glyph(ctx: Ctx, name: str, x: float, y: float, size: float, tint: str, mirror: Optional[bool] = None, alpha: float = 1.0):
    """The Lucide strokes the app draws (GlyphPaths.kt) on their 24-unit grid, mirrored in RTL for direction glyphs."""
    if mirror is None:
        mirror = ctx.rtl and tokens.mirrors_in_rtl(name)
    unit = size / 24.0
    width = 24.0 * ctx.a["GlyphStrokeFraction"] * unit
    paint = gfx.Solid(tint, alpha)
    for d in tokens.glyphs()[name]:
        for sub in gfx.flatten_svg_path(d):
            pts = [((24 - px if mirror else px) * unit + x, py * unit + y) for px, py in sub]
            ctx.cv.polyline(pts, width, paint)


class Icon(W):
    def __init__(self, ctx: Ctx, name: str, tint: Optional[str] = None, size: Optional[float] = None, mirror: Optional[bool] = None):
        self.ctx, self.name, self.mirror = ctx, name, mirror
        self.tint = tint or ctx.c["textPrimary"]
        self.size = size or ctx.sz["IconMedium"]

    def measure(self, max_w):
        return self.size, self.size

    def paint(self, x, y, w, h):
        draw_glyph(self.ctx, self.name, x, y, self.size, self.tint, self.mirror)


class Dots(W):
    """The loading dots as one still frame (what the app shows with 'remove animations' on)."""

    def __init__(self, ctx: Ctx, dot: float, color: str):
        self.ctx, self.dot, self.color = ctx, dot, color

    def measure(self, max_w):
        gap = self.ctx.sz["LoadingDotGap"]
        return 3 * self.dot + 2 * gap, self.dot

    def paint(self, x, y, w, h):
        gap, step = self.ctx.sz["LoadingDotGap"], self.ctx.a["DotStaticStep"]
        for i in range(3):
            cx = self.ctx.start_x(x, w, i * (self.dot + gap), self.dot) + self.dot / 2
            self.ctx.cv.circle(cx, y + h / 2, self.dot / 2, gfx.Solid(self.color, 1 - i * step))


class Flow(W):
    """FlowRow: children from START to END, wrapping to a new line when the next one does not fit."""

    def __init__(self, ctx: Ctx, children: Sequence[W], hgap: float = 8, vgap: float = 8):
        self.ctx, self.children, self.hgap, self.vgap = ctx, list(children), hgap, vgap
        self._lines: List[List[Tuple[W, float, float]]] = []

    def measure(self, max_w):
        self._lines, cur, used = [], [], 0.0
        for ch in self.children:
            cw, chh = ch.measure(max_w)
            if cur and used + self.hgap + cw > max_w + 0.01:
                self._lines.append(cur)
                cur, used = [], 0.0
            used += (self.hgap if cur else 0) + cw
            cur.append((ch, cw, chh))
        if cur:
            self._lines.append(cur)
        widths = [sum(c[1] for c in line) + self.hgap * (len(line) - 1) for line in self._lines]
        heights = [max(c[2] for c in line) for line in self._lines]
        return (max(widths) if widths else 0), sum(heights) + self.vgap * max(len(heights) - 1, 0)

    def paint(self, x, y, w, h):
        if not self._lines:
            self.measure(w)
        cy = y
        for line in self._lines:
            lh = max(c[2] for c in line)
            off = 0.0
            for ch, cw, chh in line:
                ch.paint(self.ctx.start_x(x, w, off, cw), cy + (lh - chh) / 2, cw, chh)
                off += cw + self.hgap
            cy += lh + self.vgap


class Clipped(W):
    """Clips its child to the box it is given (a single-line text field cuts long text at its edge)."""

    def __init__(self, ctx: Ctx, child: W):
        self.ctx, self.child = ctx, child

    def measure(self, max_w):
        return self.child.measure(max_w)

    def paint(self, x, y, w, h):
        self.ctx.cv.push_clip_rrect(x - 1, y - 2, w + 2, h + 4, 0)
        self.child.paint(x, y, w, h)
        self.ctx.cv.pop_clip()


class Chrome(W):
    """Documentation text (captions, legends): English, left to right, placed at the START edge of its box."""

    def __init__(self, ctx: Ctx, string: str, role: str = "micro", color: Optional[str] = None, alpha: float = 1.0,
                 align: str = "start", weight: Optional[int] = None, tracking: Optional[float] = None):
        self.ctx, self.string, self.align = ctx, string, align
        st = ctx.chrome_style(role)
        if weight is not None or tracking is not None:
            st = textlib.Style(st.script, st.size, st.line, weight or st.weight, st.spacing if tracking is None else tracking, st.tabular)
        self.style = st
        self.paint_ = gfx.Solid(color or ctx.c["textTertiary"], alpha)
        self._lines: List[str] = []

    def measure(self, max_w):
        self._lines = self.ctx.chrome.wrap(self.string, self.style, max_w, False)
        return self.ctx.chrome.block_width(self._lines, self.style, False), len(self._lines) * self.style.line

    def paint(self, x, y, w, h):
        lines = self._lines or self.ctx.chrome.wrap(self.string, self.style, w, False)
        for i, line in enumerate(lines):
            tw = self.ctx.chrome.width(line, self.style, False)
            if self.align == "center":
                px = x + (w - tw) / 2
            elif self.align == "end":
                px = x if self.ctx.rtl and False else x + w - tw
            else:  # start: the right edge in a right-to-left context
                px = x + w - tw if self.ctx.rtl else x
            self.ctx.chrome.draw_line(self.ctx.cv, px, y + i * self.style.line, line, self.style, self.paint_, False)

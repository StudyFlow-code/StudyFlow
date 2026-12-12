"""The 16 StudyFlow components, drawn the way the Kotlin code draws them (a SIMULATION, not Compose).

Colors, alphas, sizes, spacing, type roles and icon paths are read from the Kotlin sources (tokens.py). The decisions
per variant and state (which token a disabled button uses, what a focused field looks like) mirror the plain functions
in ComponentSpecs.kt; that file is part of the freshness hash, so a change there forces a regeneration and review.
"""
import math
from typing import List, Optional, Sequence, Tuple

import gfx
import tokens
from gfx import Linear, Radial, Solid, Sweep, over
from layout import (INF, Clipped, Column, Ctx, Dots, Fixed, Flow, Icon, Pad, Row, Sized, Spacer, Text, W, draw_glyph)

TRANSPARENT = None


# ---------------------------------------------------------------------------------------------------------------
# Decisions from ComponentSpecs.kt
# ---------------------------------------------------------------------------------------------------------------
def _num(x: float) -> str:
    """Same spelling as kotlin_specimens._num, so recorded and parsed numbers compare equal."""
    return "nan" if math.isnan(x) else repr(round(float(x), 6))


def progress_fraction(value: float) -> float:
    return 0.0 if value != value else min(1.0, max(0.0, value))


def progress_percent(value: float) -> int:
    return int(progress_fraction(value) * 100.0 + 0.001)


def button_spec(ctx: Ctx, variant: str, enabled: bool) -> dict:
    c = ctx.c
    if not enabled:
        filled = variant in ("primary", "secondary")
        return dict(container=[c["surfaceHigh"]] if filled else [], content=c["textTertiary"],
                    border=[c["divider"]] if variant == "outlined" else [], highlight=False)
    return {
        "primary": dict(container=[c["buttonGradientStart"], c["buttonGradientEnd"]], content=c["onGradientButton"], border=[], highlight=True),
        "secondary": dict(container=[c["surfaceHigh"]], content=c["textPrimary"], border=[], highlight=False),
        "outlined": dict(container=[], content=c["textPrimary"], border=[c["primary"], c["accent"]], highlight=False),
        "text": dict(container=[], content=c["primary"], border=[], highlight=False),
    }[variant]


def field_spec(ctx: Ctx, focused: bool, error: bool, enabled: bool) -> dict:
    c, a = ctx.c, ctx.a
    if not enabled:
        return dict(fill=None, border=c["divider"], bw=ctx.elev["hairline"], text=c["textTertiary"], placeholder=c["textTertiary"],
                    label=c["textTertiary"], supporting=c["textTertiary"], icon=c["textTertiary"], halo=None)
    if error:
        return dict(fill=(c["error"], a["FaintTint"]), border=c["error"], bw=ctx.sz["FocusRingWidth"], text=c["textPrimary"],
                    placeholder=c["textTertiary"], label=c["textSecondary"], supporting=c["error"], icon=c["error"], halo=(c["error"], a["Halo"]))
    if focused:
        return dict(fill=(c["primary"], a["FaintTint"]), border=c["focusRing"], bw=ctx.sz["FocusRingWidth"], text=c["textPrimary"],
                    placeholder=c["textTertiary"], label=c["textSecondary"], supporting=c["textSecondary"], icon=c["primary"],
                    halo=(c["focusRing"], a["Halo"]))
    return dict(fill=(c["surfaceHigh"], a["FieldFill"]), border=c["outline"], bw=ctx.elev["hairline"], text=c["textPrimary"],
                placeholder=c["textTertiary"], label=c["textSecondary"], supporting=c["textSecondary"], icon=c["textSecondary"], halo=None)


def chip_spec(ctx: Ctx, selected: bool, enabled: bool) -> dict:
    c, a = ctx.c, ctx.a
    if not enabled:
        return dict(container=None, content=c["textTertiary"], border=c["divider"])
    if selected:
        return dict(container=(c["primary"], a["SoftTint"]), content=c["textPrimary"], border=c["primary"])
    return dict(container=None, content=c["textSecondary"], border=c["outline"])


def card_spec(ctx: Ctx, kind: str) -> dict:
    c, a = ctx.c, ctx.a
    if kind == "hero":
        base = c["surfaceHigh"] if ctx.dark else c["surface"]
        tint = c["buttonGradientStart"] if ctx.dark else c["brandGradientStart"]
        amount = a["HeroTintDark"] if ctx.dark else a["HeroTintLight"]
        return dict(fill=[over(tint, amount, base), c["surface"]], sheen=None, wave=(c["primary"], a["HeroWave"]),
                    border=[((c["primary"] if ctx.dark else c["brandGradientStart"]), a["HeroEdge"]), (c["divider"], 1.0)], from_end=True)
    if kind == "quiet" or not ctx.dark:
        return dict(fill=[c["surface"]], sheen=None, wave=None, border=[(c["divider"], 1.0), (c["divider"], 1.0)], from_end=False)
    return dict(fill=[c["surfaceHigh"], c["surface"]], sheen=(c["primary"], a["Sheen"]), wave=None,
                border=[(c["outline"], a["BorderTop"]), (c["divider"], 1.0)], from_end=False)


def card_elevation(ctx: Ctx, kind: str) -> float:
    if kind == "quiet":
        return 0.0
    if kind == "hero":
        return min(ctx.elev["raised"], ctx.sz["HeroShadowMax"])
    return min(ctx.elev["card"], ctx.sz["CardShadowMax"])


# ---------------------------------------------------------------------------------------------------------------
# Atmosphere pieces
# ---------------------------------------------------------------------------------------------------------------
def draw_waves(ctx: Ctx, x, y, w, h, color: str, alpha: float):
    """Three flowing lines (Atmosphere.kt wavePaths), faded in toward the END edge, mirrored in RTL."""
    k = tokens.constants("Atmosphere.kt")
    stroke = ctx.sz["WaveStroke"]
    for i in range(int(k["WAVE_COUNT"])):
        drop = h * k["WAVE_STEP"] * i
        p0 = (w, h * k["WAVE_START_Y"] + drop)
        c1 = (w * k["WAVE_C1_X"], h * k["WAVE_C1_Y"] + drop)
        c2 = (w * k["WAVE_C2_X"], h * k["WAVE_C2_Y"] + drop)
        p3 = (0.0, h * k["WAVE_END_Y"] + drop)
        pts = []
        for s in range(61):
            t, u = s / 60, 1 - s / 60
            px = u ** 3 * p0[0] + 3 * u * u * t * c1[0] + 3 * u * t * t * c2[0] + t ** 3 * p3[0]
            py = u ** 3 * p0[1] + 3 * u * u * t * c1[1] + 3 * u * t * t * c2[1] + t ** 3 * p3[1]
            pts.append(((w - px if ctx.rtl else px) + x, py + y))
        a_x, b_x = (x + w, x) if ctx.rtl else (x, x + w)
        ctx.cv.polyline(pts, stroke, Linear((a_x, 0), (b_x, 0), (color, 0.0), (color, alpha)), round_caps=False)


def draw_backdrop(ctx: Ctx, x, y, w, h):
    """StudyFlowBackdrop: background, two soft glows and faint waves, all mirrored in RTL."""
    c, a, k = ctx.c, ctx.a, tokens.constants("Atmosphere.kt")
    cv = ctx.cv
    top_a = a["BackdropTopDark"] if ctx.dark else a["BackdropTopLight"]
    bot_a = a["BackdropBottomDark"] if ctx.dark else a["BackdropBottomLight"]
    cv.rect(x, y, w, h, Solid(c["background"]))
    tx = x + (w * (1 - k["GLOW_TOP_X"]) if ctx.rtl else w * k["GLOW_TOP_X"])
    bx = x + (w if ctx.rtl else 0)
    cv.rect(x, y, w, h, Radial((tx, y), w * k["GLOW_RADIUS"], (c["brandGradientStart"], top_a), (c["brandGradientStart"], 0.0)))
    cv.rect(x, y, w, h, Radial((bx, y + h * k["GLOW_BOTTOM_Y"]), w * k["GLOW_RADIUS"], (c["brandGradientEnd"], bot_a), (c["brandGradientEnd"], 0.0)))
    draw_waves(ctx, x, y, w, h * k["BACKDROP_WAVE_REACH"], c["primary"], a["BackdropWave"])


# ---------------------------------------------------------------------------------------------------------------
# Buttons
# ---------------------------------------------------------------------------------------------------------------
class Button(W):
    def __init__(self, ctx: Ctx, text: str, variant: str = "primary", enabled: bool = True, loading: bool = False,
                 leading: Optional[str] = None, trailing: Optional[str] = None, full: bool = False):
        self.ctx, self.variant, self.enabled, self.loading, self.full = ctx, variant, enabled, loading, full
        ctx.fact("flag", f"variant:{variant}")
        for name, on in (("disabled", not enabled), ("loading", loading), ("fullWidth", full)):
            if on:
                ctx.fact("flag", name)
        self.spec = button_spec(ctx, variant, enabled)
        content = self.spec["content"]
        # Like the Kotlin button: the label and icons are measured while loading too (so the size never changes);
        # they are only hidden, and the dots are drawn over the middle.
        lead = Icon(ctx, leading, content) if leading else None
        trail = Icon(ctx, trailing, content) if trailing else None
        self.dots = Dots(ctx, ctx.sz["LoadingDotSmall"], content) if loading else None
        self.row = Row(ctx, [lead, Text(ctx, text, "button", content, align="center"), trail], gap=ctx.sp["xs"], flex=[1], center=True)
        self.pad_h, self.pad_v = ctx.sp["lg"], ctx.sp["xs"]

    def measure(self, max_w):
        ctx = self.ctx
        rw, rh = self.row.measure(max(max_w - 2 * self.pad_h, 0))
        w = max_w if (self.full and max_w < INF) else max(rw + 2 * self.pad_h, ctx.sz["MinTouchTarget"])
        return w, max(rh + 2 * self.pad_v, ctx.sz["MinTouchTarget"])

    def paint(self, x, y, w, h):
        ctx, cv, spec = self.ctx, self.ctx.cv, self.spec
        r, hair = ctx.sz["ButtonCorner"], ctx.elev["hairline"]
        if self.variant == "primary" and self.enabled:
            layers = int(tokens.constants("Buttons.kt")["GLOW_LAYERS"])
            for i in range(1, layers + 1):
                grow = ctx.sz["ButtonGlowBleed"] * i / layers
                cv.rrect(x - grow, y + ctx.sz["ButtonGlowDrop"] - grow, w + 2 * grow, h + 2 * grow, r + grow,
                         Solid(ctx.c["buttonGradientStart"], ctx.a["Glow"] / layers))
        if spec["container"]:
            cols = spec["container"]
            paint = Solid(cols[0]) if len(cols) == 1 else Linear((x, y), (x + w, y), (cols[0], 1), (cols[1], 1))
            cv.rrect(x, y, w, h, r, paint)
        if len(spec["border"]) == 1:
            cv.rrect_border(x, y, w, h, r, hair, Solid(spec["border"][0]))
        elif len(spec["border"]) > 1:
            cv.rrect_border(x, y, w, h, r, hair, Linear((x, y), (x + w, y), (spec["border"][0], 1), (spec["border"][1], 1)))
        elif spec["highlight"]:
            white = ctx.c["onGradientButton"]
            cv.rrect_border(x, y, w, h, r, hair, Linear((x, y), (x, y + h), (white, ctx.a["Highlight"]), (white, 0.0)))
        if self.dots is not None:
            dw, dh = self.dots.measure(INF)
            self.dots.paint(x + (w - dw) / 2, y + (h - dh) / 2, dw, dh)
            return
        rw, rh = self.row.measure(max(w - 2 * self.pad_h, 0))
        self.row.paint(x + self.pad_h, y + (h - rh) / 2, w - 2 * self.pad_h, rh)


# ---------------------------------------------------------------------------------------------------------------
# Surfaces: cards, tiles, dividers, section headers
# ---------------------------------------------------------------------------------------------------------------
class Surface(W):
    """StudyFlowCard (ordinary, quiet) and StudyFlowHeroCard: fill, light, waves, hairline, then padded content."""

    def __init__(self, ctx: Ctx, child: W, kind: str = "ordinary", padding: Optional[float] = None, min_height: float = 0):
        self.ctx, self.child, self.kind, self.min_height = ctx, child, kind, min_height
        if kind == "quiet":
            ctx.fact("flag", "quiet")
        self.padding = padding if padding is not None else (ctx.sp["lg"] if kind == "hero" else ctx.sp["md"])
        self.spec = card_spec(ctx, kind)

    def measure(self, max_w):
        cw, ch = self.child.measure(max(max_w - 2 * self.padding, 0))
        w = max_w if max_w < INF else cw + 2 * self.padding
        return w, max(ch + 2 * self.padding, self.min_height)

    def paint(self, x, y, w, h):
        ctx, cv, spec = self.ctx, self.ctx.cv, self.spec
        r = ctx.shapes["card"]
        elev = card_elevation(ctx, self.kind)
        if elev > 0:
            cv.shadow_rrect(x, y, w, h, r, blur_dp=elev * 2 + 1, dy_dp=elev * 0.5 + 0.5, color=ctx.c["textPrimary"], alpha=0.10 + 0.02 * elev)
        cv.push_clip_rrect(x, y, w, h, r)
        fills = spec["fill"]
        if len(fills) == 1:
            cv.rect(x, y, w, h, Solid(fills[0]))
        else:
            begins_right = spec["from_end"] != ctx.rtl
            p0, p1 = ((x + w, y), (x, y + h)) if begins_right else ((x, y), (x + w, y + h))
            cv.rect(x, y, w, h, Linear(p0, p1, (fills[0], 1), (fills[1], 1)))
        if spec["sheen"]:
            col, al = spec["sheen"]
            cv.rect(x, y, w, h, Radial((x + (w if ctx.rtl else 0), y), max(w, h) * tokens.constants("Surfaces.kt")["SHEEN_REACH"], (col, al), (col, 0.0)))
        if spec["wave"]:
            draw_waves(ctx, x, y, w, h, spec["wave"][0], spec["wave"][1])
        cv.pop_clip()
        (b0, a0), (b1, a1) = spec["border"]
        cv.rrect_border(x, y, w, h, r, ctx.elev["hairline"], Linear((x, y), (x, y + h), (b0, a0), (b1, a1)))
        ctx.mark(f"card.{self.kind}", x, y, w, h)
        cw, ch = self.child.measure(w - 2 * self.padding)
        self.child.paint(x + self.padding, y + self.padding, w - 2 * self.padding, h - 2 * self.padding)


class IconTile(W):
    def __init__(self, ctx: Ctx, glyph: str, tint: Optional[str] = None, large: bool = False):
        self.ctx, self.glyph, self.large = ctx, glyph, large
        if large:
            ctx.fact("flag", "large")
        self.tint = tint or ctx.c["primary"]

    def measure(self, max_w):
        n = self.ctx.sz["IconTileLarge" if self.large else "IconTile"]
        return n, n

    def paint(self, x, y, w, h):
        ctx, cv, a = self.ctx, self.ctx.cv, self.ctx.a
        r = ctx.sz["TileCornerLarge" if self.large else "TileCorner"]
        cv.rrect(x, y, w, h, r, Linear((x, y), (x, y + h), (self.tint, a["TileTop"]), (self.tint, a["TileBottom"])))
        cv.rrect_border(x, y, w, h, r, ctx.elev["hairline"], Linear((x, y), (x, y + h), (self.tint, a["TileBorder"]), (self.tint, a["TileBottom"])))
        size = 28 if self.large else ctx.sz["IconMedium"]
        draw_glyph(ctx, self.glyph, x + (w - size) / 2, y + (h - size) / 2, size, self.tint)


class Divider(W):
    def __init__(self, ctx: Ctx, start_inset: float = 0):
        self.ctx, self.inset = ctx, start_inset

    def measure(self, max_w):
        return (max_w if max_w < INF else 100), self.ctx.elev["hairline"]

    def paint(self, x, y, w, h):
        left = x + (0 if self.ctx.rtl else self.inset)
        self.ctx.cv.rect(left, y, w - self.inset, h, Solid(self.ctx.c["divider"]))
        self.ctx.mark("divider", left, y, w - self.inset, h)


class SectionHeader(W):
    def __init__(self, ctx: Ctx, title: str, subtitle: Optional[str] = None, action: Optional[W] = None):
        c = ctx.c
        self.ctx, self.action = ctx, action
        self.col = Column(ctx, [Text(ctx, title, "sectionHeading", c["textPrimary"]),
                                Text(ctx, subtitle, "bodySecondary", c["textSecondary"]) if subtitle else None])
        self.gap = ctx.sp["sm"]
        self.bar = ctx.sz["AccentBarWidth"]

    def measure(self, max_w):
        aw, ah = self.action.measure(max_w * 0.5) if self.action else (0, 0)
        used = self.bar + self.gap + ((aw + self.gap) if self.action else 0)
        cw, ch = self.col.measure(max(max_w - used, 0))
        self._cols = (cw, ch, aw, ah)
        return (max_w if max_w < INF else cw + used), max(ch, ah)

    def paint(self, x, y, w, h):
        ctx = self.ctx
        cw, ch, aw, ah = self._cols
        bar_x = ctx.start_x(x, w, 0, self.bar)
        ctx.cv.rrect(bar_x, y, self.bar, h, self.bar / 2, Linear((0, y), (0, y + h), (ctx.c["primary"], 1), (ctx.c["accent"], 1)))
        ctx.mark("header.bar", bar_x, y, self.bar, h)
        col_w = w - self.bar - self.gap - ((aw + self.gap) if self.action else 0)
        col_x = ctx.start_x(x, w, self.bar + self.gap, col_w)
        self.col.paint(col_x, y + (h - ch) / 2, col_w, ch)
        ctx.mark("header.title", col_x, y, col_w, ch)
        if self.action:
            ax = ctx.start_x(x, w, w - aw, aw)
            self.action.paint(ax, y + (h - ah) / 2, aw, ah)
            ctx.mark("header.action", ax, y, aw, ah)


# ---------------------------------------------------------------------------------------------------------------
# Text field
# ---------------------------------------------------------------------------------------------------------------
class Field(W):
    def __init__(self, ctx: Ctx, label: str, value: str = "", placeholder: Optional[str] = None, supporting: Optional[str] = None,
                 error: Optional[str] = None, enabled: bool = True, focused: bool = False, leading: Optional[str] = None,
                 clearable: bool = False, single_line: bool = True):
        self.ctx, self.value, self.focused, self.enabled = ctx, value, focused, enabled
        for name, on in (("disabled", not enabled), ("focused", focused), ("error", error is not None),
                         ("clearable", clearable), ("multiLine", not single_line)):
            if on:
                ctx.fact("flag", name)
        self.spec = field_spec(ctx, focused, error is not None, enabled)
        s, sp = self.spec, ctx.sp
        self.label = Text(ctx, label, "label", s["label"])
        shown, color = (value, s["text"]) if value else (placeholder or "", s["placeholder"])
        self.text = Text(ctx, shown, "body", color, no_wrap=single_line)
        self.show_clear = clearable and enabled and bool(value) and not (error is not None)
        trailing: Optional[W] = None
        if error is not None and enabled:
            trailing = Icon(ctx, "Warning", s["icon"])
        elif self.show_clear:
            trailing = Sized(Icon(ctx, "Close", s["icon"], ctx.sz["IconSmall"]), ctx.sz["MinTouchTarget"], ctx.sz["MinTouchTarget"])
        lead = Icon(ctx, leading, s["icon"]) if leading else None
        self.inner = Row(ctx, [lead, Pad(ctx, Clipped(ctx, self.text), top=sp["sm"], bottom=sp["sm"]), trailing], gap=sp["sm"], fill=[1], full_width=True)
        message = error if error is not None else supporting
        self.msg = Text(ctx, message, "caption", s["supporting"]) if message else None

    def measure(self, max_w):
        ctx, sp = self.ctx, self.ctx.sp
        end_pad = 0 if self.show_clear else sp["md"]
        lw, lh = self.label.measure(max_w)
        iw, ih = self.inner.measure(max(max_w - sp["md"] - end_pad, 0))
        box_h = max(ih, ctx.sz["TextFieldMinHeight"])
        mh = self.msg.measure(max_w)[1] if self.msg else 0
        self._m = (lh, box_h, mh, end_pad)
        h = lh + sp["xxs"] + box_h + ((sp["xxs"] + mh) if self.msg else 0)
        return (max_w if max_w < INF else 320), h

    def paint(self, x, y, w, h):
        ctx, cv, sp, s = self.ctx, self.ctx.cv, self.ctx.sp, self.spec
        lh, box_h, mh, end_pad = self._m
        self.label.paint(x, y, w, lh)
        by = y + lh + sp["xxs"]
        r = ctx.sz["FieldCorner"]
        if s["halo"]:
            hw = ctx.sz["FieldHalo"]
            cv.rrect_stroke(x - hw / 2, by - hw / 2, w + hw, box_h + hw, r + hw / 2, hw, Solid(*s["halo"]))
        if s["fill"]:
            cv.rrect(x, by, w, box_h, r, Solid(*s["fill"]))
        cv.rrect_border(x, by, w, box_h, r, s["bw"], Solid(s["border"]))
        ctx.mark("field.box", x, by, w, box_h)
        inner_w = w - sp["md"] - end_pad
        ix = ctx.start_x(x, w, sp["md"], inner_w)
        iw, ih = self.inner.measure(inner_w)
        self.inner.paint(ix, by + (box_h - ih) / 2, inner_w, ih)
        if self.focused and self.enabled:
            self._caret(ix, by, inner_w, box_h)
        if self.msg:
            self.msg.paint(x, by + box_h + sp["xxs"], w, mh)

    def _caret(self, ix, by, inner_w, box_h):
        """The text cursor (2 dp, brand color) at the end of the text; it blinks on a device, so this is one frame."""
        ctx = self.ctx
        st = ctx.st("body")
        lines = self.text._lines or [self.value]
        last = lines[-1] if self.value else ""
        lw = ctx.ts.width(last, st) if last else 0
        text_w = inner_w
        mark = ctx.marks.get("field.box")
        top = by + ctx.sp["sm"] + (len(lines) - 1) * st.line if self.value else by + (box_h - st.line) / 2
        if not self.value:
            top = by + (box_h - st.line) / 2
        # the text starts at the START edge of the inner row; with a leading icon it is shifted (kept simple: no leading icon when focused)
        cx = ctx.start_x(ix, inner_w, lw, 2.0)
        ctx.cv.rect(cx - (2.0 if ctx.rtl else 0), top + 2, 2.0, st.line - 4, Solid(ctx.c["primary"]))
        ctx.mark("field.caret", cx, top, 2.0, st.line)


# ---------------------------------------------------------------------------------------------------------------
# Chips
# ---------------------------------------------------------------------------------------------------------------
class Chip(W):
    def __init__(self, ctx: Ctx, label: str, subject_color: str, selected: bool = False, enabled: bool = True, clickable: bool = True):
        self.ctx, self.selected, self.enabled, self.clickable = ctx, selected, enabled, clickable
        for name, on in (("selected", selected), ("disabled", not enabled), ("static", not clickable)):
            if on:
                ctx.fact("flag", name)
        self.spec = chip_spec(ctx, selected, enabled)
        content = self.spec["content"]
        dot = ctx.sz["ChipDot"]
        dot_color = subject_color if enabled else ctx.c["divider"]
        self.row = Row(ctx, [Fixed(dot, dot, lambda x, y, w, h: ctx.cv.circle(x + w / 2, y + h / 2, dot / 2, Solid(dot_color))),
                             Text(ctx, label, "label", content),
                             Icon(ctx, "Check", content, ctx.sz["IconSmall"]) if selected else None],
                       gap=ctx.sp["xs"], flex=[1])

    def measure(self, max_w):
        sp = self.ctx.sp
        rw, rh = self.row.measure(max(max_w - 2 * sp["sm"], 0))
        self._pill = (rw + 2 * sp["sm"], rh + 2 * sp["xs"])
        return self._pill[0], max(self._pill[1], self.ctx.sz["MinTouchTarget"] if self.clickable else 0)

    def paint(self, x, y, w, h):
        ctx, cv, sp, s = self.ctx, self.ctx.cv, self.ctx.sp, self.spec
        pw, ph = self._pill
        py = y + (h - ph) / 2
        bw = ctx.sz["FocusRingWidth"] if self.selected else ctx.elev["hairline"]
        if s["container"]:
            cv.rrect(x, py, pw, ph, ph / 2, Solid(*s["container"]))
        cv.rrect_border(x, py, pw, ph, ph / 2, bw, Solid(s["border"]))
        ctx.mark("chip.pill", x, py, pw, ph)
        rw, rh = self.row.measure(pw - 2 * sp["sm"])
        self.row.paint(x + sp["sm"], py + (ph - rh) / 2, pw - 2 * sp["sm"], rh)


# ---------------------------------------------------------------------------------------------------------------
# Progress
# ---------------------------------------------------------------------------------------------------------------
class Bar(W):
    def __init__(self, ctx: Ctx, progress: float, color: Optional[str] = None):
        self.ctx, self.progress, self.color = ctx, progress, color
        ctx.fact("num", _num(progress))

    def measure(self, max_w):
        return (max_w if max_w < INF else 200), self.ctx.sz["ProgressBarHeight"]

    def paint(self, x, y, w, h):
        ctx, cv, c = self.ctx, self.ctx.cv, self.ctx.c
        f = progress_fraction(self.progress)
        cv.rrect(x, y, w, h, h / 2, Solid(c["surfaceHigh"]))
        fw = w * f
        ctx.mark("bar.track", x, y, w, h)
        if fw <= 0:
            return
        fx = x + w - fw if ctx.rtl else x
        paint = Solid(self.color) if self.color else Linear((fx, y), (fx + fw, y), (c["primary"], 1), (c["accent"], 1))
        cv.rrect(fx, y, fw, h, h / 2, paint)
        ctx.mark("bar.fill", fx, y, fw, h)
        if fw >= h * tokens.constants("Progress.kt")["HEAD_MIN_LENGTH"]:
            edge = h / 2
            hx = fx + edge if ctx.rtl else fx + fw - edge
            cv.circle(hx, y + h / 2, h * tokens.constants("Progress.kt")["BAR_HEAD_RADIUS"], Solid(c["onGradientButton"], ctx.a["ProgressHead"]))
            ctx.mark("bar.head", hx, y + h / 2, 0, 0)


class Ring(W):
    def __init__(self, ctx: Ctx, progress: float, center: Optional[W] = None):
        self.ctx, self.progress, self.center = ctx, progress, center
        ctx.fact("num", _num(progress))

    def measure(self, max_w):
        n = self.ctx.sz["RingSize"]
        return n, n

    def paint(self, x, y, w, h):
        ctx, cv, c, k = self.ctx, self.ctx.cv, self.ctx.c, tokens.constants("Progress.kt")
        f = progress_fraction(self.progress)
        stroke = ctx.sz["RingStroke"]
        cx, cy, r = x + w / 2, y + h / 2, (w - stroke) / 2
        cv.circle_stroke(cx, cy, r, stroke, Solid(c["surfaceHigh"]))
        if f > 0:
            sweep = 360.0 * f
            halo = Sweep((cx, cy), -90.0, sweep, (c["primary"], ctx.a["RingHalo"]), (c["accent"], ctx.a["RingHalo"]))
            cv.arc_stroke(cx, cy, r, -90.0, sweep, stroke * k["RING_HALO_WIDTH"], halo)
            cv.arc_stroke(cx, cy, r, -90.0, sweep, stroke, Sweep((cx, cy), -90.0, sweep, (c["primary"], 1.0), (c["accent"], 1.0)))
            ang = math.radians(sweep - 90.0)
            hx, hy = cx + r * math.cos(ang), cy + r * math.sin(ang)
            cv.circle(hx, hy, stroke * k["RING_HEAD_RADIUS"], Solid(c["onGradientButton"], ctx.a["ProgressHead"]))
            ctx.mark("ring.start", cx, cy - r, 0, 0)
            ctx.mark("ring.end", hx, hy, 0, 0)
        ctx.mark("ring.box", x, y, w, h)
        center = self.center or Text(ctx, f"{progress_percent(self.progress)}%", "numberMedium", c["textPrimary"], rtl=False, no_wrap=True)
        cw, ch = center.measure(w)
        center.paint(x + (w - cw) / 2, y + (h - ch) / 2, cw, ch)


class ProgressCard(W):
    def __init__(self, ctx: Ctx, title: str, progress: float, supporting: Optional[str] = None, accent: Optional[str] = None,
                 icon: Optional[str] = None, tappable: bool = False):
        c, sp = ctx.c, ctx.sp
        tint = accent or c["primary"]
        if tappable:
            ctx.fact("flag", "tappable")
        pct = Text(ctx, f"{progress_percent(progress)}%", "numberMedium", c["textPrimary"], rtl=False, no_wrap=True)
        head = Row(ctx, [IconTile(ctx, icon, tint) if icon else None,
                         Column(ctx, [Text(ctx, title, "sectionHeading", c["textPrimary"]),
                                      Text(ctx, supporting, "bodySecondary", c["textSecondary"]) if supporting else None]),
                         pct, Icon(ctx, "Chevron", c["textSecondary"]) if tappable else None],
                   gap=sp["sm"], fill=[1], full_width=True)
        body = Column(ctx, [head, Spacer(0, sp["sm"]), Bar(ctx, progress, accent)], halign="stretch")
        self.card = Surface(ctx, body, "ordinary", min_height=ctx.sz["MinTouchTarget"] if tappable else 0)

    def measure(self, max_w):
        return self.card.measure(max_w)

    def paint(self, x, y, w, h):
        self.card.paint(x, y, w, h)


# ---------------------------------------------------------------------------------------------------------------
# Loading and empty states
# ---------------------------------------------------------------------------------------------------------------
class Loading(W):
    def __init__(self, ctx: Ctx, label: Optional[str] = None, color: Optional[str] = None):
        c = ctx.c
        self.col = Column(ctx, [Dots(ctx, ctx.sz["LoadingDot"], color or c["primary"]),
                                Text(ctx, label, "bodySecondary", c["textSecondary"], align="center") if label else None],
                          gap=ctx.sp["sm"], halign="center")

    def measure(self, max_w):
        return self.col.measure(max_w)

    def paint(self, x, y, w, h):
        self.col.paint(x, y, w, h)


def _rotate(pts, pivot, deg):
    t = math.radians(deg)
    ct, st = math.cos(t), math.sin(t)
    return [(pivot[0] + (px - pivot[0]) * ct - (py - pivot[1]) * st, pivot[1] + (px - pivot[0]) * st + (py - pivot[1]) * ct) for px, py in pts]


def _rrect_points(x, y, w, h, r, steps=10):
    r = min(r, w / 2, h / 2)
    pts = []
    for cx, cy, a0 in ((x + w - r, y + r, -90), (x + w - r, y + h - r, 0), (x + r, y + h - r, 90), (x + r, y + r, 180)):
        for i in range(steps + 1):
            a = math.radians(a0 + 90 * i / steps)
            pts.append((cx + r * math.cos(a), cy + r * math.sin(a)))
    return pts


def _sparkle_points(cx, cy, r, steps=14):
    corners = [(cx, cy - r), (cx + r, cy), (cx, cy + r), (cx - r, cy), (cx, cy - r)]
    pts = []
    for a, b in zip(corners, corners[1:]):
        for s in range(steps):
            t, u = s / steps, 1 - s / steps
            pts.append((u ** 3 * a[0] + 3 * u * u * t * cx + 3 * u * t * t * cx + t ** 3 * b[0],
                        u ** 3 * a[1] + 3 * u * u * t * cy + 3 * u * t * t * cy + t ** 3 * b[1]))
    return pts


class Illustration(W):
    """StudyFlowEmptyIllustration: two sheets, a check badge, a soft glow and three sparkles (Illustration.kt)."""

    def __init__(self, ctx: Ctx):
        self.ctx = ctx
        ctx.fact("flag", "illustration")

    def measure(self, max_w):
        n = self.ctx.sz["IllustrationSize"]
        return n, n

    def paint(self, x, y, w, h):
        ctx, cv, c, k = self.ctx, self.ctx.cv, self.ctx.c, tokens.constants("Illustration.kt")
        s = ctx.sz["IllustrationSize"]
        at = lambda fx, fy: (x + fx * s, y + fy * s)
        gx, gy = at(0.5, 0.55)
        cv.circle(gx, gy, s * 0.5, Radial((gx, gy), s * 0.5, (c["brandGradientStart"], ctx.a["TileTop"]), (c["brandGradientStart"], 0.0)))
        sw, sh, sc = k["SHEET_W"] * s, k["SHEET_H"] * s, k["SHEET_CORNER"] * s
        # back sheet
        pv = at(0.55, 0.5)
        tl = at(0.55 - k["SHEET_W"] / 2, 0.5 - k["SHEET_H"] / 2)
        back = _rotate(_rrect_points(tl[0], tl[1], sw, sh, sc), pv, k["BACK_TILT"])
        cv.polygon(back, Solid(c["surfaceHigh"]))
        cv.polyline(back + [back[0]], s * k["HAIRLINE"], Solid(c["outline"]), round_caps=False)
        # front sheet with lines
        pv = at(0.45, 0.52)
        tl = at(0.45 - k["SHEET_W"] / 2, 0.52 - k["SHEET_H"] / 2)
        front = _rotate(_rrect_points(tl[0], tl[1], sw, sh, sc), pv, k["FRONT_TILT"])
        cv.polygon(front, Linear((x, y), (x + s, y + s), (c["primary"], 1), (c["accent"], 1)))
        lx = tl[0] + s * k["LINE_INSET"]
        for i, length in enumerate(k["LINES"]):
            ly = tl[1] + s * (k["LINE_FIRST_Y"] + i * k["LINE_STEP"])
            line = _rotate(_rrect_points(lx, ly, s * length, s * k["LINE_THICKNESS"], s * k["LINE_THICKNESS"]), pv, k["FRONT_TILT"])
            cv.polygon(line, Solid(c["onGradientButton"], ctx.a["ProgressHead"]))
        # badge
        bx, by = at(0.69, 0.74)
        cv.circle(bx, by, s * k["BADGE_RADIUS"], Solid(c["surface"]))
        cv.circle_stroke(bx, by, s * k["BADGE_RADIUS"] - s * k["BADGE_RING"] / 2, s * k["BADGE_RING"], Solid(c["accent"]))
        cv.polyline([(bx - s * k["CHECK_A"], by), (bx - s * k["CHECK_B"], by + s * k["CHECK_B"]), (bx + s * k["CHECK_A"], by - s * k["CHECK_B"])],
                    s * k["CHECK_STROKE"], Solid(c["accent"]))
        for (fx, fy), rad, col in (((0.82, 0.2), k["SPARKLE_LARGE"], c["accent"]), ((0.16, 0.3), k["SPARKLE_MEDIUM"], c["primary"]),
                                   ((0.87, 0.52), k["SPARKLE_SMALL"], c["textSecondary"])):
            px, py = at(fx, fy)
            cv.polygon(_sparkle_points(px, py, s * rad), Solid(col))


class EmptyState(W):
    def __init__(self, ctx: Ctx, title: str, message: str, illustration: bool = False, icon: Optional[str] = None, action: Optional[W] = None):
        c, sp = ctx.c, ctx.sp
        art: Optional[W] = Illustration(ctx) if illustration else (IconTile(ctx, icon, large=True) if icon else None)
        children = [art, Spacer(0, sp["xs"]) if art else None,
                    Text(ctx, title, "title", c["textPrimary"], align="center"),
                    Text(ctx, message, "bodySecondary", c["textSecondary"], align="center"),
                    Spacer(0, sp["xs"]) if action else None, action]
        self.col = Column(ctx, children, gap=sp["xs"], halign="center")
        self.pad = sp["xl"]
        self.ctx = ctx

    def measure(self, max_w):
        cw, ch = self.col.measure(max(max_w - 2 * self.pad, 0))
        return (max_w if max_w < INF else cw + 2 * self.pad), ch + 2 * self.pad

    def paint(self, x, y, w, h):
        self.col.paint(x + self.pad, y + self.pad, w - 2 * self.pad, h - 2 * self.pad)


class BackdropSample(W):
    """StudyFlowBackdrop shown as a small screen: glows, waves and some text on top."""

    def __init__(self, ctx: Ctx, title: str, body: str, height: float = 190):
        c = ctx.c
        self.ctx, self.height = ctx, height
        self.col = Column(ctx, [Text(ctx, title, "title", c["textPrimary"]), Text(ctx, body, "bodySecondary", c["textSecondary"])], gap=ctx.sp["xxs"])

    def measure(self, max_w):
        return (max_w if max_w < INF else 320), self.height

    def paint(self, x, y, w, h):
        ctx = self.ctx
        ctx.cv.push_clip_rrect(x, y, w, h, ctx.shapes["card"])
        draw_backdrop(ctx, x, y, w, h)
        ctx.cv.pop_clip()
        ctx.cv.rrect_border(x, y, w, h, ctx.shapes["card"], ctx.elev["hairline"], Solid(ctx.c["divider"]))
        pad = ctx.sp["md"]
        cw, ch = self.col.measure(w - 2 * pad)
        self.col.paint(x + pad, y + h - pad - ch, w - 2 * pad, ch)

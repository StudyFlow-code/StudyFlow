"""One builder per (component, state) of manifest.json: the specimens every board is made of.

A builder takes (ctx, copy) and returns a Specimen. The Kotlin showcase has one `Specimen(component, state)` per
entry too; tests compare both against the manifest.
"""
import json
import math
from pathlib import Path
from typing import Callable, Dict, List, Optional, Tuple

import gfx
import tokens
from layout import (Chrome, Column, Ctx, Fixed, Flow, Icon, Pad, Row, Sized, Spacer, Text, W, draw_glyph)
from widgets import (BackdropSample, Bar, Button, Chip, Divider, EmptyState, Field, IconTile, Illustration, Loading,
                     ProgressCard, Ring, SectionHeader, Surface)

MANIFEST_PATH = Path(__file__).resolve().parent / "manifest.json"


def load_manifest() -> dict:
    return json.loads(MANIFEST_PATH.read_text(encoding="utf-8"))


class Specimen(W):
    """A widget with its caption underneath. Painting it records (component, state) as covered."""

    def __init__(self, ctx: Ctx, component: str, state: str, widget: W, note: Optional[str] = None, cell: str = "full"):
        self.ctx, self.component, self.state, self.widget, self.cell = ctx, component, state, widget, cell
        label = state.replace("/", " · ").replace("-", " ") + (f" · {note}" if note else "")
        self.caption = Chrome(ctx, label, "micro")

    def measure(self, max_w):
        ww, wh = self.widget.measure(max_w)
        cw, ch = self.caption.measure(max_w)
        self._m = (ww, wh, ch)
        return max(ww, cw), wh + 6 + ch

    def paint(self, x, y, w, h):
        ww, wh, ch = self._m
        self.ctx.coverage.add((self.component, self.state))
        # content-sized widgets sit at the START edge of the cell
        wx = self.ctx.start_x(x, w, 0, ww)
        self.widget.paint(wx, y, ww, wh)
        self.caption.paint(x, y + wh + 6, w, ch)


def _c(ctx):
    return ctx.c


def _subject(ctx, i):
    ctx.fact("subject", i)
    return ctx.subjects[i]


def _g(ctx, name):
    """A glyph the specimen passes explicitly (as the Kotlin entry does); records it and returns the name."""
    ctx.fact("glyph", name)
    return name


class RecordingCopy(dict):
    """Sample copy that records which keys a builder reads (copy:<key>, label:<i> for subject labels)."""

    def __init__(self, copy: dict, ctx: Ctx):
        super().__init__(copy)
        self._ctx = ctx

    def __getitem__(self, key):
        value = super().__getitem__(key)
        if key == "subjects":
            return _RecordingList(value, self._ctx)
        self._ctx.fact("copy", key)
        return value


class _RecordingList(list):
    def __init__(self, items, ctx):
        super().__init__(items)
        self._ctx = ctx

    def __getitem__(self, i):
        self._ctx.fact("label", i)
        return super().__getitem__(i)


# ---------------------------------------------------------------------------------------------------------------
# Special widgets used only by specimens
# ---------------------------------------------------------------------------------------------------------------
class GlyphGrid(W):
    def __init__(self, ctx: Ctx, columns: int = 4):
        self.ctx, self.cols = ctx, columns
        self.names = [n for n, _ in tokens.glyph_order()]
        for n in self.names:
            ctx.fact("glyph", n)

    def measure(self, max_w):
        rows = math.ceil(len(self.names) / self.cols)
        self.row_h = 24 + 6 + 14
        return max_w, rows * self.row_h + (rows - 1) * 12

    def paint(self, x, y, w, h):
        ctx = self.ctx
        cw = w / self.cols
        for i, name in enumerate(self.names):
            col, row = i % self.cols, i // self.cols
            cx = x + (w - (col + 1) * cw if ctx.rtl else col * cw)
            top = y + row * (self.row_h + 12)
            draw_glyph(ctx, name, cx + (cw - 22) / 2, top, 22, ctx.c["textPrimary"])
            tw = ctx.chrome.width(name, ctx.chrome_style("micro"), False)
            ctx.chrome.draw_line(ctx.cv, cx + (cw - tw) / 2, top + 30, name, ctx.chrome_style("micro"), gfx.Solid(ctx.c["textTertiary"]), False)


class MirrorTable(W):
    """The same glyphs in LTR and RTL: Arrow and Chevron flip, Trending (a time axis) and Check do not."""

    def __init__(self, ctx: Ctx):
        self.ctx = ctx
        order = tokens.glyph_order()
        # the Kotlin showcase: every glyph that mirrors in RTL, then the first two that do not
        self.NAMES = tuple([n for n, m in order if m] + [n for n, m in order if not m][:2])
        for n in self.NAMES:
            ctx.fact("glyph", n)

    def measure(self, max_w):
        return max_w, 14 + 8 + 2 * 28 + 8

    def paint(self, x, y, w, h):
        ctx = self.ctx
        label_w = 40
        cw = (w - label_w) / len(self.NAMES)
        st = ctx.chrome_style("micro")
        paint = gfx.Solid(ctx.c["textTertiary"])
        for i, name in enumerate(self.NAMES):
            tw = ctx.chrome.width(name, st, False)
            ctx.chrome.draw_line(ctx.cv, x + label_w + i * cw + (cw - tw) / 2, y, name, st, paint, False)
        for r, rtl_row in enumerate((False, True)):
            ry = y + 22 + r * 36
            ctx.chrome.draw_line(ctx.cv, x, ry + 2, "RTL" if rtl_row else "LTR", st, paint, False)
            for i, name in enumerate(self.NAMES):
                mirror = rtl_row and tokens.mirrors_in_rtl(name)
                draw_glyph(ctx, name, x + label_w + i * cw + (cw - 22) / 2, ry, 22, ctx.c["textPrimary"], mirror=mirror)
        ctx.mark("mirror.table", x, y, w, h)


class RowsWithDividers(W):
    """Three list rows with StudyFlowDivider between them (the second with a start inset after a tile)."""

    def __init__(self, ctx: Ctx, copy: dict, inset: bool = False):
        c, sp = ctx.c, ctx.sp
        def row(text, glyph, i):
            ctx.fact("glyph", glyph)
            ctx.fact("subject", i)
            return Row(ctx, [IconTile(ctx, glyph, ctx.subjects[i]), Text(ctx, text, "body", c["textPrimary"])], gap=sp["sm"], valign="center")
        inset = (ctx.sz["IconTile"] + sp["sm"]) if inset else 0
        if inset:
            ctx.fact("flag", "startInset")
        self.col = Column(ctx, [row(copy["row1"], "Book", 0), Spacer(0, sp["xs"]), Divider(ctx, inset if inset else 0), Spacer(0, sp["xs"]),
                                row(copy["row2"], "Focus", 1), Spacer(0, sp["xs"]), Divider(ctx, inset if inset else 0), Spacer(0, sp["xs"]),
                                row(copy["row3"], "Document", 2)], halign="stretch")

    def measure(self, max_w):
        return self.col.measure(max_w)

    def paint(self, x, y, w, h):
        self.col.paint(x, y, w, h)


class LabeledBars(W):
    """Three bars given out-of-range values, with what the component makes of them."""

    CASES = ((-0.5, "-0.5"), (1.7, "1.7"), (float("nan"), "NaN"))

    def __init__(self, ctx: Ctx):
        from widgets import progress_percent
        self.ctx = ctx
        rows = []
        for value, label in self.CASES:
            rows.append(Row(ctx, [Bar(ctx, value), Chrome(ctx, f"{label} → {progress_percent(value)}%", "micro", ctx.c["textSecondary"], align="end")],
                            gap=ctx.sp["sm"], fill=[0], full_width=True))
        self.col = Column(ctx, rows, gap=ctx.sp["sm"], halign="stretch")

    def measure(self, max_w):
        return self.col.measure(max_w)

    def paint(self, x, y, w, h):
        self.col.paint(x, y, w, h)


# ---------------------------------------------------------------------------------------------------------------
# Builders
# ---------------------------------------------------------------------------------------------------------------
Builder = Callable[[Ctx, dict], Specimen]
BUILDERS: Dict[Tuple[str, str], Builder] = {}


def reg(component: str, state: str, cell: str = "full", note: Optional[str] = None):
    def deco(fn):
        def build(ctx, copy):
            result = fn(ctx, copy)
            widget, extra = result if isinstance(result, tuple) else (result, None)
            return Specimen(ctx, component, state, widget, extra or note, cell)
        BUILDERS[(component, state)] = build
        return fn
    return deco


# StudyFlowButton ---------------------------------------------------------------------------------------------
# Every builder below mirrors the entry of the same name in the Kotlin ShowcaseSpecimens.kt (Kotlin is the source of
# truth). Parameters are recorded as facts while building (Ctx.fact) and compared with the Kotlin source by the tests.
_BTN_KEY = {"primary": "btn_primary", "secondary": "btn_secondary", "outlined": "btn_outlined", "text": "btn_text"}


def _button_states():
    for variant in _BTN_KEY:
        for state in ("normal", "disabled", "loading"):
            def make(variant=variant, state=state):
                def fn(ctx, copy):
                    if state == "loading":
                        copy["saving"]  # Kotlin passes this as loadingDescription (accessibility text): recorded, not drawn
                    return Button(ctx, copy[_BTN_KEY[variant]], variant, enabled=state != "disabled", loading=state == "loading")
                return fn
            reg("StudyFlowButton", f"{variant}/{state}", cell="half")(make())


_button_states()


@reg("StudyFlowButton", "with-icons")
def _(ctx, copy):
    return Button(ctx, copy["start"], "primary", leading=_g(ctx, "Add"), trailing=_g(ctx, "Arrow"))


@reg("StudyFlowButton", "full-width")
def _(ctx, copy):
    return Button(ctx, copy["add_subject"], "primary", full=True)


@reg("StudyFlowButton", "long-label")
def _(ctx, copy):
    return Button(ctx, copy["long_button"], "primary", full=True)


# Cards -------------------------------------------------------------------------------------------------------
def _hero(ctx, copy, body_key):
    c, sp = ctx.c, ctx.sp
    col = Column(ctx, [Text(ctx, copy["hero_label"], "label", c["textSecondary"]),
                       Text(ctx, copy["hero_title"], "numberLarge", c["textPrimary"]),
                       Text(ctx, copy[body_key], "bodySecondary", c["textSecondary"])], gap=sp["xxs"], halign="stretch")
    return Surface(ctx, col, "hero")


@reg("StudyFlowHeroCard", "default")
def _(ctx, copy):
    return _hero(ctx, copy, "hero_next")


@reg("StudyFlowHeroCard", "long-content")
def _(ctx, copy):
    return _hero(ctx, copy, "long_card")


def _card(ctx, copy, title_key, body_key, quiet=False):
    c, sp = ctx.c, ctx.sp
    title = Text(ctx, copy[title_key], "label" if quiet else "sectionHeading", c["textSecondary"] if quiet else c["textPrimary"])
    col = Column(ctx, [title, Text(ctx, copy[body_key], "bodySecondary", c["textSecondary"])], gap=sp["xxs"], halign="stretch")
    return Surface(ctx, col, "quiet" if quiet else "ordinary")


@reg("StudyFlowCard", "ordinary")
def _(ctx, copy):
    return _card(ctx, copy, "card_title", "card_body")


@reg("StudyFlowCard", "quiet")
def _(ctx, copy):
    return _card(ctx, copy, "quiet_title", "quiet_body", quiet=True)


@reg("StudyFlowCard", "tappable", note="looks the same; ripple and focus ring only when used")
def _(ctx, copy):
    c, sp = ctx.c, ctx.sp
    ctx.fact("flag", "tappable")
    row = Row(ctx, [IconTile(ctx, _g(ctx, "Document")), Column(ctx, [Text(ctx, copy["card_title"], "sectionHeading", c["textPrimary"]),
                                                                     Text(ctx, copy["card_body"], "bodySecondary", c["textSecondary"])]),
                    Icon(ctx, _g(ctx, "Chevron"), c["textSecondary"])], gap=sp["sm"], fill=[1], full_width=True)
    return Surface(ctx, row, "ordinary", min_height=ctx.sz["MinTouchTarget"])


@reg("StudyFlowCard", "long-content")
def _(ctx, copy):
    return _card(ctx, copy, "card_title", "long_card")


# Text fields -------------------------------------------------------------------------------------------------
@reg("StudyFlowTextField", "idle")
def _(ctx, copy):
    return Field(ctx, copy["f_label"], placeholder=copy["f_ph"], supporting=copy["f_hint"])


@reg("StudyFlowTextField", "filled-clearable")
def _(ctx, copy):
    copy["btn_text"]  # Kotlin passes this as clearDescription (accessibility text): recorded, not drawn
    return Field(ctx, copy["f_label"], value=copy["f_value"], clearable=True)


@reg("StudyFlowTextField", "focused", note="cursor drawn as one frame; it blinks on a device")
def _(ctx, copy):
    return Field(ctx, copy["f_label"], value=copy["f_value"], focused=True)


@reg("StudyFlowTextField", "error")
def _(ctx, copy):
    return Field(ctx, copy["f_date"], placeholder=copy["f_date_ph"], error=copy["f_date_err"])


@reg("StudyFlowTextField", "disabled")
def _(ctx, copy):
    return Field(ctx, copy["f_dis_label"], value=copy["f_dis_value"], enabled=False)


@reg("StudyFlowTextField", "multi-line")
def _(ctx, copy):
    return Field(ctx, copy["f_notes"], value=copy["f_multi"], single_line=False)


@reg("StudyFlowTextField", "leading-icon")
def _(ctx, copy):
    return Field(ctx, copy["f_search"], placeholder=copy["f_search_ph"], leading=_g(ctx, "Book"))


@reg("StudyFlowTextField", "long-value", note="single line: text is cut at the box edge")
def _(ctx, copy):
    return Field(ctx, copy["f_label"], value=copy["f_long"])


# Chips -------------------------------------------------------------------------------------------------------
@reg("SubjectChip", "unselected", cell="half")
def _(ctx, copy):
    return Chip(ctx, copy["subjects"][0], _subject(ctx, 0))


@reg("SubjectChip", "selected", cell="half")
def _(ctx, copy):
    return Chip(ctx, copy["subjects"][0], _subject(ctx, 0), selected=True)


@reg("SubjectChip", "disabled", cell="half")
def _(ctx, copy):
    return Chip(ctx, copy["subjects"][1], _subject(ctx, 1), enabled=False)


@reg("SubjectChip", "static-label", cell="half", note="no onClick")
def _(ctx, copy):
    return Chip(ctx, copy["subjects"][2], _subject(ctx, 2), clickable=False)


@reg("SubjectChip", "all-subject-colors", note="the 8 SubjectColors in their fixed order")
def _(ctx, copy):
    return Flow(ctx, [Chip(ctx, copy["subjects"][i], _subject(ctx, i)) for i in range(8)], hgap=ctx.sp["xs"], vgap=ctx.sp["xs"])


@reg("SubjectChip", "long-label")
def _(ctx, copy):
    return Chip(ctx, copy["long_chip"], _subject(ctx, 3), selected=True)


# Progress ----------------------------------------------------------------------------------------------------
def _bar(state, value, color_index=None):
    def fn(ctx, copy):
        return Bar(ctx, value, _subject(ctx, color_index) if color_index is not None else None), f"{round(value * 100)}%"
    reg("StudyFlowProgressBar", state)(fn)


_bar("empty", 0.0)
_bar("partial", 0.62)
_bar("complete", 1.0)
_bar("subject-color", 0.45, 2)


@reg("StudyFlowProgressBar", "out-of-range", note="clamped to 0..1, NaN counts as 0")
def _(ctx, copy):
    return LabeledBars(ctx)


def _ring(state, value):
    def fn(ctx, copy):
        return Ring(ctx, value), f"{round(value * 100)}%"
    reg("StudyFlowProgressRing", state, cell="half")(fn)


_ring("empty", 0.0)
_ring("partial", 0.72)
_ring("complete", 1.0)


@reg("StudyFlowProgressRing", "custom-center", cell="half")
def _(ctx, copy):
    return Ring(ctx, 0.35, Icon(ctx, _g(ctx, "Trophy"), ctx.c["primary"], 28))


@reg("StudyFlowProgressCard", "with-icon")
def _(ctx, copy):
    return ProgressCard(ctx, copy["p_title"], 0.62, copy["p_sub"], _subject(ctx, 0), _g(ctx, "Book"))


@reg("StudyFlowProgressCard", "no-icon")
def _(ctx, copy):
    return ProgressCard(ctx, copy["p2_title"], 0.4, copy["p2_sub"], _subject(ctx, 1))


@reg("StudyFlowProgressCard", "tappable", note="forward chevron when onClick is set")
def _(ctx, copy):
    return ProgressCard(ctx, copy["p2_title"], 0.4, copy["p2_sub"], _subject(ctx, 2), _g(ctx, "Focus"), tappable=True)


@reg("StudyFlowProgressCard", "long-title")
def _(ctx, copy):
    return ProgressCard(ctx, copy["p_long"], 0.3, copy["p_long_sub"], _subject(ctx, 3))


# Loading, empty ----------------------------------------------------------------------------------------------
@reg("StudyFlowLoadingIndicator", "default", cell="half", note="still frame (animations off)")
def _(ctx, copy):
    copy["loading"]  # Kotlin passes this as the accessibility description: recorded, not drawn
    return Loading(ctx)


@reg("StudyFlowLoadingIndicator", "with-label", cell="half", note="still frame")
def _(ctx, copy):
    return Loading(ctx, copy["loading"])


@reg("StudyFlowEmptyState", "illustration-action")
def _(ctx, copy):
    return EmptyState(ctx, copy["e_title"], copy["e_msg"], illustration=True, action=Button(ctx, copy["e_cta"], "primary"))


@reg("StudyFlowEmptyState", "icon-tile")
def _(ctx, copy):
    return EmptyState(ctx, copy["e2_title"], copy["e2_msg"], icon=_g(ctx, "Plan"))


@reg("StudyFlowEmptyState", "long-copy")
def _(ctx, copy):
    return EmptyState(ctx, copy["e_title"], copy["e_long"], illustration=True)


@reg("StudyFlowEmptyIllustration", "default")
def _(ctx, copy):
    return Illustration(ctx)


# Icons and tiles ---------------------------------------------------------------------------------------------
@reg("StudyFlowIcon", "all-glyphs", note="16 Lucide glyphs from GlyphPaths.kt")
def _(ctx, copy):
    return GlyphGrid(ctx)


@reg("StudyFlowIcon", "rtl-mirroring", note="direction glyphs flip in RTL")
def _(ctx, copy):
    return MirrorTable(ctx)


@reg("StudyFlowIcon", "sizes-and-tints", note="16, 20, 22 and 44 dp")
def _(ctx, copy):
    c = ctx.c
    items = [Icon(ctx, _g(ctx, "Trophy"), _subject(ctx, 0), ctx.sz["IconSmall"]), Icon(ctx, "Trophy", _subject(ctx, 1), ctx.sz["IconMedium"]),
             Icon(ctx, "Trophy", _subject(ctx, 2), ctx.sz["IconTile"] / 2), Icon(ctx, "Trophy", c["primary"], ctx.sz["IconTile"])]
    return Flow(ctx, items, hgap=ctx.sp["md"], vgap=ctx.sp["xs"])


@reg("StudyFlowIconTile", "default", cell="half", note="44 dp")
def _(ctx, copy):
    return IconTile(ctx, _g(ctx, "Bell"))


@reg("StudyFlowIconTile", "large", cell="half", note="64 dp")
def _(ctx, copy):
    return IconTile(ctx, _g(ctx, "Timer"), large=True)


@reg("StudyFlowIconTile", "subject-tints")
def _(ctx, copy):
    glyphs = ("Book", "Trending", "Achieve", "Plan")
    return Flow(ctx, [IconTile(ctx, _g(ctx, g), _subject(ctx, i)) for i, g in enumerate(glyphs)], hgap=ctx.sp["sm"], vgap=ctx.sp["sm"])


# Structure ---------------------------------------------------------------------------------------------------
@reg("SectionHeader", "title-only")
def _(ctx, copy):
    return SectionHeader(ctx, copy["h_title"])


@reg("SectionHeader", "with-subtitle")
def _(ctx, copy):
    return SectionHeader(ctx, copy["h_title"], copy["h_sub"])


@reg("SectionHeader", "with-action")
def _(ctx, copy):
    return SectionHeader(ctx, copy["h_title"], copy["h_sub"], Button(ctx, copy["see_all"], "text"))


@reg("SectionHeader", "long-title")
def _(ctx, copy):
    return SectionHeader(ctx, copy["h_long"], copy["h_sub"], Button(ctx, copy["see_all"], "text"))


@reg("StudyFlowDivider", "default")
def _(ctx, copy):
    return RowsWithDividers(ctx, copy)


@reg("StudyFlowDivider", "start-inset", note="startInset = tile width + gap")
def _(ctx, copy):
    return RowsWithDividers(ctx, copy, inset=True)


@reg("StudyFlowBackdrop", "sample")
def _(ctx, copy):
    return BackdropSample(ctx, copy["bd_title"], copy["bd_body"], height=200)


# ---------------------------------------------------------------------------------------------------------------
# Registry
# ---------------------------------------------------------------------------------------------------------------
def build(ctx: Ctx, copy: dict, component: str, state: str) -> Specimen:
    return BUILDERS[(component, state)](ctx, RecordingCopy(copy, ctx))


def facts_of(component: str, state: str, theme: str = "dark", lang: str = "en") -> set:
    """The parameters the Python builder of one specimen uses, as recorded while building it (no painting needed)."""
    import samples
    ctx = Ctx(theme, lang, 1.0)
    build(ctx, samples.COPY[lang], component, state)
    return set(ctx.facts)


def check_registry_matches_manifest() -> None:
    manifest = load_manifest()
    wanted = {(c["name"], s) for c in manifest["components"] for s in c["states"]}
    have = set(BUILDERS)
    if wanted != have:
        raise RuntimeError(f"specimen builders and manifest differ: missing {sorted(wanted - have)}, extra {sorted(have - wanted)}")

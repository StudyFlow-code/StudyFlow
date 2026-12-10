"""Lays specimens out as design-system boards and renders them to Pillow images.

Boards: the complete showcase sheet (per theme and language), one board per component (2 themes x 3 languages),
the side-by-side language comparison, the long-text and edge-case board, and the index/legend.
"""
import math
from typing import Dict, List, Optional, Sequence, Tuple

from PIL import Image

import gfx
import specimens
import tokens
from gfx import Solid
from layout import Chrome, Column, Ctx, INF, Row, Spacer, W
from samples import COPY, LANGS, THEMES
from widgets import draw_backdrop

COL_W = 360.0        # content width of one column (a phone's content width)
GUTTER = 48.0
MARGIN = 48.0
CELL_GAP = 12.0
ITEM_GAP = 22.0


# ---------------------------------------------------------------------------------------------------------------
# Manifest helpers
# ---------------------------------------------------------------------------------------------------------------
def manifest() -> dict:
    return specimens.load_manifest()


def component_numbers() -> Dict[str, int]:
    return {c["name"]: i + 1 for i, c in enumerate(manifest()["components"])}


def section_letters() -> Dict[str, str]:
    return {s["id"]: chr(ord("A") + i) for i, s in enumerate(manifest()["sections"])}


def states_of(component: str) -> List[str]:
    return next(c["states"] for c in manifest()["components"] if c["name"] == component)


def section_items(section_id: str) -> List[Tuple[str, str]]:
    """(component, state) pairs shown in a section. The edge section collects every edge-case state."""
    m = manifest()
    edge = set(m["edgeStates"])
    if section_id == "edge":
        return [(c["name"], s) for c in m["components"] for s in c["states"] if s in edge]
    return [(name, s) for name in m["placement"][section_id] for s in states_of(name) if s not in edge]


def all_pairs() -> List[Tuple[str, str]]:
    return [(c["name"], s) for c in manifest()["components"] for s in c["states"]]


# ---------------------------------------------------------------------------------------------------------------
# Small chrome widgets
# ---------------------------------------------------------------------------------------------------------------
class Pill(W):
    def __init__(self, ctx: Ctx, label: str, color: Optional[str] = None, fill: Optional[Tuple[str, float]] = None,
                 role: str = "micro", weight: int = 600, pad: Tuple[float, float] = (10, 5)):
        self.ctx, self.pad = ctx, pad
        col = color or ctx.c["textSecondary"]
        self.border = color or ctx.c["outline"]
        self.fill = fill
        self.text = Chrome(ctx, label, role, col, weight=weight)

    def measure(self, max_w):
        tw, th = self.text.measure(max_w - 2 * self.pad[0])
        return tw + 2 * self.pad[0], th + 2 * self.pad[1]

    def paint(self, x, y, w, h):
        cv = self.ctx.cv
        if self.fill:
            cv.rrect(x, y, w, h, h / 2, Solid(*self.fill))
        cv.rrect_border(x, y, w, h, h / 2, 1, Solid(self.border))
        self.text.paint(x + self.pad[0], y + self.pad[1], w - 2 * self.pad[0], h - 2 * self.pad[1])


class Badge(W):
    """A small rounded square with a letter or number (the plate letter or the component number)."""

    def __init__(self, ctx: Ctx, label: str, size: float = 28):
        self.ctx, self.label, self.size = ctx, label, size
        self.text = Chrome(ctx, label, "label", ctx.c["primary"], weight=700, tracking=0.0, align="center")

    def measure(self, max_w):
        return self.size, self.size

    def paint(self, x, y, w, h):
        ctx = self.ctx
        ctx.cv.rrect(x, y, w, h, 8, Solid(ctx.c["primary"], ctx.a["SoftTint"]))
        ctx.cv.rrect_border(x, y, w, h, 8, 1, Solid(ctx.c["primary"], 0.55))
        tw, th = self.text.measure(w)
        self.text.paint(x, y + (h - th) / 2, w, th)


class GroupLayout(W):
    """Specimens in a column; consecutive 'half' specimens share a row of two cells."""

    def __init__(self, ctx: Ctx, items: Sequence[specimens.Specimen]):
        self.ctx, self.items = ctx, list(items)
        self._rows: List[List[Tuple[specimens.Specimen, float, float, float]]] = []

    def _rows_for(self, max_w):
        rows, i = [], 0
        cell_w = (max_w - CELL_GAP) / 2
        while i < len(self.items):
            it = self.items[i]
            if it.cell == "half" and i + 1 < len(self.items) and self.items[i + 1].cell == "half":
                pair = []
                for sp in (it, self.items[i + 1]):
                    w, h = sp.measure(cell_w)
                    pair.append((sp, cell_w, h))
                rows.append(pair)
                i += 2
            elif it.cell == "half":
                w, h = it.measure(cell_w)
                rows.append([(it, cell_w, h)])
                i += 1
            else:
                w, h = it.measure(max_w)
                rows.append([(it, max_w, h)])
                i += 1
        return rows

    def measure(self, max_w):
        self._rows = self._rows_for(max_w)
        h = sum(max(c[2] for c in row) for row in self._rows) + ITEM_GAP * max(len(self._rows) - 1, 0)
        return max_w, h

    def paint(self, x, y, w, h):
        if not self._rows:
            self.measure(w)
        cy = y
        for row in self._rows:
            rh = max(c[2] for c in row)
            off = 0.0
            for sp, cw, ch in row:
                sp.paint(self.ctx.start_x(x, w, off, cw), cy, cw, ch)
                off += cw + CELL_GAP
            cy += rh + ITEM_GAP


class ComponentGroup(W):
    """'01 StudyFlowButton' label with a hairline, then its specimens."""

    def __init__(self, ctx: Ctx, doc: Ctx, component: str, items: Sequence[specimens.Specimen]):
        self.ctx = ctx
        n = component_numbers()[component]
        self.label = Row(doc, [Badge(doc, f"{n:02d}", 26), Chrome(doc, component, "label", doc.c["textPrimary"], weight=700, tracking=0.0),
                               Chrome(doc, f"{len(items)} state{'s' if len(items) != 1 else ''}", "micro", doc.c["textTertiary"], align="end")],
                         gap=10, fill=[1], full_width=True)
        self.body = GroupLayout(ctx, items)

    def measure(self, max_w):
        lw, lh = self.label.measure(max_w)
        bw, bh = self.body.measure(max_w)
        self._m = (lh, bh)
        return max_w, lh + 14 + bh

    def paint(self, x, y, w, h):
        lh, bh = self._m
        self.label.paint(x, y, w, lh)
        self.ctx.cv.rect(x, y + lh + 6, w, 1, Solid(self.ctx.c["divider"]))
        self.body.paint(x, y + lh + 14, w, bh)


class Plate(W):
    def __init__(self, ctx: Ctx, doc: Ctx, copy: dict, section_id: str, title: str, letter: str):
        self.ctx = ctx
        pairs = section_items(section_id)
        order: List[str] = []
        for comp, _ in pairs:
            if comp not in order:
                order.append(comp)
        groups = []
        for comp in order:
            built = [specimens.build(ctx, copy, comp, s) for c2, s in pairs if c2 == comp]
            groups.append(ComponentGroup(ctx, doc, comp, built))
        self.groups = groups
        count = len(pairs)
        self.header = Row(doc, [Badge(doc, letter, 32), Chrome(doc, title, "sectionHeading", doc.c["textPrimary"]),
                                Chrome(doc, f"{count} specimens", "micro", doc.c["textTertiary"], align="end")], gap=12, fill=[1], full_width=True)
        self.col = Column(doc, groups, gap=34, halign="stretch")

    def measure(self, max_w):
        hw, hh = self.header.measure(max_w)
        cw, ch = self.col.measure(max_w)
        self._m = (hh, ch)
        return max_w, hh + 18 + ch

    def paint(self, x, y, w, h):
        hh, ch = self._m
        self.header.paint(x, y, w, hh)
        self.col.paint(x, y + hh + 18, w, ch)


# ---------------------------------------------------------------------------------------------------------------
# Board plumbing
# ---------------------------------------------------------------------------------------------------------------
def finalize(cv: gfx.Canvas, ctx_list: Sequence[Ctx], input_hash: str, path=None) -> Image.Image:
    return cv.img


def new_ctx(theme: str, lang: str, scale: float, font_scale: float = 1.0) -> Ctx:
    return Ctx(theme, lang, scale, font_scale)


def paint_widget(ctx: Ctx, widget: W, x: float, y: float, w: float) -> float:
    ww, hh = widget.measure(w)
    widget.paint(x, y, w, hh)
    return hh


# Where the simulation label was actually painted, in dp, by the last header that was drawn: {"pill": (x, y, w, h),
# "notice": (x, y, w, h)}. render_showcase.py stores it in previews.json so --check and the tests can look at the PNG's
# pixels there, instead of trusting the SIM_NOTICE constant.
NOTICE_BOXES: dict = {}


class Marked(W):
    """Paints its child and remembers where, under `name` in NOTICE_BOXES."""

    def __init__(self, name: str, child: W):
        self.name, self.child = name, child

    def measure(self, max_w):
        self._m = self.child.measure(max_w)
        return self._m

    def paint(self, x, y, w, h):
        NOTICE_BOXES[self.name] = (x, y, self._m[0], self._m[1])
        self.child.paint(x, y, w, h)


def header_block(ctx: Ctx, width: float, title: str, kicker: str, pills: Sequence[Tuple[str, Optional[str], Optional[Tuple[str, float]]]],
                 description: Optional[str]) -> Tuple[W, float]:
    """Kicker, title, pills and the simulation notice. Returns (widget, height)."""
    c = ctx.c
    kick = Chrome(ctx, kicker, "micro", c["textTertiary"], weight=700, tracking=1.2)
    head = Chrome(ctx, title, "display", c["textPrimary"], tracking=-0.3)
    pill_row = Row(ctx, [Marked("pill", Pill(ctx, label, color, fill)) if label.startswith("SIMULATION") else Pill(ctx, label, color, fill)
                         for label, color, fill in pills], gap=10)
    parts: List[Optional[W]] = [kick, Spacer(0, 6), head, Spacer(0, 14), pill_row]
    if description:
        text = Chrome(ctx, description, "bodySecondary", c["textSecondary"])
        parts += [Spacer(0, 16), Marked("notice", text) if "SIMULATION" in description else text]
    col = Column(ctx, parts, halign="start")
    w, h = col.measure(width)
    return col, h


SIM_NOTICE = ("SIMULATION, not an Android screenshot. Drawn in Python from the real color tokens, type scale, spacing and shape tokens, "
              "Lucide icon paths and the Manrope and Vazirmatn font files. Layout, gradients, shadows and the ring are re-drawn to imitate the "
              "Compose code, so this does not verify Compose layout, touch targets, focus, ripples, animation or TalkBack.")


def sim_pill(ctx: Ctx) -> Tuple[str, Optional[str], Optional[Tuple[str, float]]]:
    return ("SIMULATION · not an Android screenshot", ctx.c["warning"], (ctx.c["warning"], 0.10))


def footer(ctx: Ctx, x: float, y: float, w: float, input_hash: str) -> float:
    text = Chrome(ctx, f"Generated by tools/showcase/render_showcase.py · inputs {input_hash[:12]} · fonts Manrope and Vazirmatn (SIL OFL 1.1) · icons Lucide (ISC)",
                  "micro", ctx.c["textTertiary"])
    tw, th = text.measure(w)
    text.paint(x, y, w, th)
    return th


# ---------------------------------------------------------------------------------------------------------------
# Complete sheet
# ---------------------------------------------------------------------------------------------------------------
def legend_widget(ctx: Ctx, width: float) -> Tuple[W, float]:
    """The index: every plate (letter) with its components (number), state counts."""
    c = ctx.c
    letters = section_letters()
    nums = component_numbers()
    blocks: List[W] = []
    for sec in manifest()["sections"]:
        pairs = section_items(sec["id"])
        comps: List[str] = []
        for comp, _ in pairs:
            if comp not in comps:
                comps.append(comp)
        lines: List[W] = [Row(ctx, [Badge(ctx, letters[sec["id"]], 24), Chrome(ctx, sec["title"], "label", c["textPrimary"], weight=700, tracking=0.0)], gap=8)]
        if sec["id"] == "edge":
            lines.append(Chrome(ctx, "edge-case states of: " + ", ".join(f"{nums[n]:02d}" for n in comps), "micro", c["textTertiary"]))
        else:
            for comp in comps:
                count = len([1 for cc, _ in pairs if cc == comp])
                lines.append(Chrome(ctx, f"{nums[comp]:02d}  {comp} · {count}", "micro", c["textSecondary"]))
        blocks.append(Column(ctx, lines, gap=4))
    cols = 3
    col_w = (width - (cols - 1) * GUTTER) / cols
    columns: List[List[W]] = [[] for _ in range(cols)]
    for i, b in enumerate(blocks):
        columns[i % cols].append(b)
    col_widgets = [Column(ctx, [x for pair in zip(col, [Spacer(0, 18)] * len(col)) for x in pair][:-1] if col else [], halign="start") for col in columns]
    sizes = [cw.measure(col_w) for cw in col_widgets]
    height = max(s[1] for s in sizes)

    class _Legend(W):
        def measure(self, max_w):
            return width, height

        def paint(self, x, y, w, h):
            for i, cw in enumerate(col_widgets):
                cw.paint(x + i * (col_w + GUTTER), y, col_w, sizes[i][1])

    return _Legend(), height


def render_sheet(theme: str, lang: str, scale: float, input_hash: str) -> Tuple[Image.Image, Ctx]:
    ctx = new_ctx(theme, lang, scale)
    doc = new_ctx(theme, "en", scale)   # page chrome is documentation: English, left to right, in every language
    copy = COPY[lang]
    c = ctx.c
    cols = 3
    page_w = MARGIN * 2 + cols * COL_W + (cols - 1) * GUTTER
    content_w = page_w - 2 * MARGIN
    letters = section_letters()
    plates = [Plate(ctx, doc, copy, s["id"], s["title"], letters[s["id"]]) for s in manifest()["sections"]]
    heights = [p.measure(COL_W)[1] for p in plates]
    columns: List[List[int]] = [[] for _ in range(cols)]
    totals = [0.0] * cols
    for i, h in enumerate(heights):
        k = totals.index(min(totals))
        columns[k].append(i)
        totals[k] += h + 56
    total_pairs = len(all_pairs())
    head, head_h = header_block(
        doc, content_w, "Component showcase", "STUDYFLOW · DESIGN SYSTEM · PHASE 1 · MILESTONE 6",
        [(f"{'Dark' if theme == 'dark' else 'Light'} theme", None, None),
         (language_label(lang), None, None),
         (f"{len(component_numbers())} components · {total_pairs} states", c["primary"], None),
         sim_pill(doc)], SIM_NOTICE)
    legend, legend_h = legend_widget(doc, content_w)
    top = 56 + head_h + 36
    legend_top = top + 28
    plates_top = legend_top + legend_h + 56
    page_h = plates_top + max(totals) + 40 + 40
    ctx.cv = gfx.Canvas(page_w, page_h, scale, c["background"])
    doc.cv = ctx.cv
    draw_backdrop(ctx, 0, 0, page_w, page_h)
    head.paint(MARGIN, 56, content_w, head_h)
    Chrome(doc, "INDEX · plates A to I, components 01 to 16, number of states", "micro", c["textTertiary"], weight=700, tracking=1.2).paint(MARGIN, top, content_w, 14)
    legend.paint(MARGIN, legend_top, content_w, legend_h)
    ctx.cv.rect(MARGIN, plates_top - 28, content_w, 1, Solid(c["divider"]))
    for k, idxs in enumerate(columns):
        y = plates_top
        x = MARGIN + k * (COL_W + GUTTER)
        for i in idxs:
            plates[i].paint(x, y, COL_W, heights[i])
            y += heights[i] + 56
    footer(doc, MARGIN, page_h - 40, content_w, input_hash)
    return ctx.cv.img, ctx


# ---------------------------------------------------------------------------------------------------------------
# Boards with several theme/language cells
# ---------------------------------------------------------------------------------------------------------------
CellSpec = Tuple[str, str, float, str]  # theme, lang, font_scale, header label


EN_NAMES = {"en": "English", "fr": "French", "ar": "Arabic"}


def language_label(lang: str) -> str:
    return f"{EN_NAMES[lang]} · {COPY[lang]['dir']}"


def render_columns(title: str, kicker: str, theme: str, columns: Sequence[CellSpec], pairs: Sequence[Tuple[str, str]],
                   scale: float, input_hash: str, description: Optional[str] = None) -> Tuple[Image.Image, List[Ctx]]:
    """Same specimens side by side in several languages (one theme)."""
    ctxs = [new_ctx(t, l, scale, fs) for (t, l, fs, _) in columns]
    head_ctx = new_ctx(theme, "en", scale)   # page chrome: English, left to right
    c = head_ctx.c
    n = len(columns)
    page_w = MARGIN * 2 + n * COL_W + (n - 1) * GUTTER
    content_w = page_w - 2 * MARGIN
    head, head_h = header_block(head_ctx, content_w, title, kicker,
                                [(f"{'Dark' if theme == 'dark' else 'Light'} theme", None, None), sim_pill(head_ctx)], description or SIM_NOTICE)
    # one group per column, built with that column's language
    col_widgets = []
    for (t, l, fs, label), ctx in zip(columns, ctxs):
        items = [specimens.build(ctx, COPY[l], comp, st) for comp, st in pairs]
        col_widgets.append(GroupLayout(ctx, items))
    heights = [w.measure(COL_W)[1] for w in col_widgets]
    top = 56 + head_h + 40
    page_h = top + 60 + max(heights) + 80
    cv = gfx.Canvas(page_w, page_h, scale, c["background"])
    for ctx in ctxs:
        ctx.cv = cv
    head_ctx.cv = cv
    draw_backdrop(head_ctx, 0, 0, page_w, page_h)
    head.paint(MARGIN, 56, content_w, head_h)
    for k, ((t, l, fs, label), ctx, w) in enumerate(zip(columns, ctxs, col_widgets)):
        x = MARGIN + k * (COL_W + GUTTER)
        ctx_head = Chrome(head_ctx, label, "sectionHeading", ctx.c["textPrimary"])
        ctx_head.paint(x, top, COL_W, 24)
        cv.rect(x, top + 34, COL_W, 1, Solid(ctx.c["divider"]))
        w.paint(x, top + 52, COL_W, heights[k])
    footer(head_ctx, MARGIN, page_h - 40, content_w, input_hash)
    return cv.img, ctxs


def render_component_board(component: str, scale: float, input_hash: str) -> Tuple[Image.Image, List[Ctx]]:
    """One component, every state, in 2 themes x 3 languages."""
    cells = [(t, l) for t in THEMES for l in LANGS]
    ctxs = [new_ctx(t, l, scale) for t, l in cells]
    n = len(LANGS)
    page_w = MARGIN * 2 + n * COL_W + (n - 1) * GUTTER
    content_w = page_w - 2 * MARGIN
    num = component_numbers()[component]
    sec = next(s["title"] for s in manifest()["sections"] if component in manifest()["placement"][s["id"]] or False) if any(
        component in v for v in manifest()["placement"].values()) else "Edge cases"
    states = states_of(component)
    dark_ctx = new_ctx("dark", "en", scale)   # page chrome: English, left to right
    head, head_h = header_block(dark_ctx, content_w, component, f"COMPONENT {num:02d} OF {len(component_numbers())} · {sec.upper()}",
                                [(f"{len(states)} states", dark_ctx.c["primary"], None), ("2 themes x 3 languages", None, None), sim_pill(dark_ctx)],
                                "Every state of this component, as drawn by the Python simulation. Top row dark, bottom row light; English, French and Arabic (right to left).")
    widgets = []
    for ctx, (t, l) in zip(ctxs, cells):
        items = [specimens.build(ctx, COPY[l], component, s) for s in states]
        widgets.append(GroupLayout(ctx, items))
    heights = [w.measure(COL_W)[1] for w in widgets]
    row_h = [max(heights[0:3]), max(heights[3:6])]
    top = 56 + head_h + 36
    strip = 44
    row_gap = 40
    page_h = top + strip + row_h[0] + row_gap + strip + row_h[1] + 70 + 40
    bg_dark, bg_light = ctxs[0].c["background"], ctxs[3].c["background"]
    cv = gfx.Canvas(page_w, page_h, scale, bg_dark)
    for ctx in ctxs:
        ctx.cv = cv
    dark_ctx.cv = cv
    light_doc = new_ctx("light", "en", scale)
    light_doc.cv = cv
    draw_backdrop(ctxs[0], 0, 0, page_w, top + strip + row_h[0] + row_gap / 2)
    light_top = top + strip + row_h[0] + row_gap / 2
    draw_backdrop(ctxs[3], 0, light_top, page_w, page_h - light_top)
    head.paint(MARGIN, 56, content_w, head_h)
    y0 = top
    for r, (theme, hh) in enumerate((("dark", row_h[0]), ("light", row_h[1]))):
        base = r * 3
        for k in range(3):
            ctx = ctxs[base + k]
            x = MARGIN + k * (COL_W + GUTTER)
            Chrome(dark_ctx if theme == "dark" else light_doc, f"{'Dark' if theme == 'dark' else 'Light'} · {language_label(LANGS[k])}", "label", ctx.c["textPrimary"]).paint(x, y0, COL_W, 22)
            cv.rect(x, y0 + 30, COL_W, 1, Solid(ctx.c["divider"]))
            widgets[base + k].paint(x, y0 + strip, COL_W, heights[base + k])
        y0 += strip + hh + row_gap
    footer(light_doc, MARGIN, page_h - 40, content_w, input_hash)
    return cv.img, ctxs


# ---------------------------------------------------------------------------------------------------------------
# Index and legend
# ---------------------------------------------------------------------------------------------------------------
def render_index(theme: str, scale: float, input_hash: str) -> Tuple[Image.Image, Ctx]:
    ctx = new_ctx(theme, "en", scale)
    c = ctx.c
    page_w = MARGIN * 2 + 3 * COL_W + 2 * GUTTER
    content_w = page_w - 2 * MARGIN
    head, head_h = header_block(ctx, content_w, "Index and legend", "STUDYFLOW · COMPONENT SHOWCASE",
                                [(f"{'Dark' if theme == 'dark' else 'Light'} theme", None, None),
                                 (f"{len(component_numbers())} components · {len(all_pairs())} states", c["primary"], None), sim_pill(ctx)],
                                "Every component and every state in the showcase, in the order of the numbered plates. Each state appears in the Kotlin debug "
                                "showcase, in the Python simulation and in the tests. The state names are the captions under each specimen. " + SIM_NOTICE)
    letters = section_letters()
    sec_of = {}
    for s in manifest()["sections"]:
        for comp in manifest()["placement"][s["id"]]:
            sec_of[comp] = s
    rows: List[W] = []
    edge = set(manifest()["edgeStates"])
    for comp in manifest()["components"]:
        name = comp["name"]
        n = component_numbers()[name]
        sec = sec_of[name]
        pills = [Pill(ctx, s.replace("/", " · "), color=(c["warning"] if s in edge else None)) for s in comp["states"]]
        from layout import Flow
        title_row = Row(ctx, [Badge(ctx, f"{n:02d}", 28), Chrome(ctx, name, "sectionHeading", c["textPrimary"]),
                              Chrome(ctx, f"plate {letters[sec['id']]} · {sec['title']} · {comp['file']}", "micro", c["textTertiary"], align="end")],
                        gap=12, fill=[1], full_width=True)
        rows.append(Column(ctx, [title_row, Spacer(0, 10), Flow(ctx, pills, hgap=8, vgap=8)], halign="stretch"))
    legend_note = Chrome(ctx, "Amber pills mark edge-case states (long text, out-of-range values).", "micro", c["warning"])
    col = Column(ctx, [x for r in rows for x in (r, Spacer(0, 26))] + [legend_note], halign="stretch")
    cw, ch = col.measure(content_w)
    top = 56 + head_h + 40
    page_h = top + ch + 40 + 40
    ctx.cv = gfx.Canvas(page_w, page_h, scale, c["background"])
    draw_backdrop(ctx, 0, 0, page_w, page_h)
    head.paint(MARGIN, 56, content_w, head_h)
    col.paint(MARGIN, top, content_w, ch)
    footer(ctx, MARGIN, page_h - 40, content_w, input_hash)
    return ctx.cv.img, ctx


# ---------------------------------------------------------------------------------------------------------------
# Curated sets
# ---------------------------------------------------------------------------------------------------------------
COMPARE_PAIRS = [
    ("SectionHeader", "with-action"), ("StudyFlowHeroCard", "default"), ("SubjectChip", "all-subject-colors"),
    ("SubjectChip", "selected"), ("StudyFlowTextField", "focused"), ("StudyFlowTextField", "error"),
    ("StudyFlowProgressCard", "with-icon"), ("StudyFlowProgressCard", "tappable"), ("StudyFlowProgressRing", "partial"),
    ("StudyFlowButton", "primary/normal"), ("StudyFlowButton", "secondary/normal"), ("StudyFlowButton", "outlined/normal"),
    ("StudyFlowButton", "text/normal"), ("StudyFlowButton", "primary/loading"), ("StudyFlowButton", "secondary/disabled"),
    ("StudyFlowEmptyState", "illustration-action"),
]


def edge_pairs() -> List[Tuple[str, str]]:
    return section_items("edge")

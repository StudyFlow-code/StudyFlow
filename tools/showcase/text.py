"""Text with the real fonts and the real type scale: measuring, wrapping and drawing.

Complex layout (Arabic joining, bidirectional reordering, tabular figures) goes through Pillow's Raqm engine
(HarfBuzz + FriBiDi). Without it Arabic would come out as disconnected, left-to-right letters, so `require_raqm()`
fails loudly instead of quietly producing wrong pictures.
"""
from dataclasses import dataclass
from functools import lru_cache
from typing import List, Optional, Tuple

from PIL import ImageFont, features

import tokens

LAYOUT = ImageFont.Layout.RAQM


def require_raqm() -> None:
    missing = [n for n in ("raqm", "fribidi", "harfbuzz") if not features.check(n)]
    if missing:
        raise RuntimeError(
            "Pillow is missing " + ", ".join(missing) + ". Arabic right-to-left text cannot be drawn correctly without "
            "them (install libfribidi0 and a Pillow wheel with raqm, see docs/component-showcase.md).")


@dataclass(frozen=True)
class Style:
    """One role of the type scale for one script."""
    script: str          # 'latin' | 'arabic'
    size: float          # sp
    line: float          # sp
    weight: int
    spacing: float       # sp of letter spacing (always 0 for Arabic)
    tabular: bool


def style(script: str, role: str, font_scale: float = 1.0) -> Style:
    r = tokens.typography()[script][role]
    return Style(script, r["size"] * font_scale, r["line"] * font_scale, tokens.WEIGHTS[r["weight"]], r["spacing"], r["tabular"])


@lru_cache(maxsize=None)
def _font(script: str, size_px: float, weight: int) -> ImageFont.FreeTypeFont:
    f = ImageFont.truetype(str(tokens.FONT_FILES[script]), size_px, layout_engine=LAYOUT)
    f.set_variation_by_axes([weight])
    return f


class Typesetter:
    """Binds a pixel scale and a text direction. All measurements come back in dp."""

    def __init__(self, scale: float, rtl: bool, language: str):
        require_raqm()
        self.S = scale
        self.rtl = rtl
        self.lang = language

    # -- low level -------------------------------------------------------------------------------------------
    def font(self, st: Style) -> ImageFont.FreeTypeFont:
        return _font(st.script, round(st.size * self.S, 2), st.weight)

    def _kw(self, st: Style, rtl: Optional[bool]):
        rtl = self.rtl if rtl is None else rtl
        kw = dict(direction="rtl" if rtl else "ltr", language=self.lang if not (rtl and self.lang != "ar") else None)
        feats = ["tnum"] if st.tabular else None
        if feats:
            kw["features"] = feats
        return kw

    def width(self, text: str, st: Style, rtl: Optional[bool] = None) -> float:
        """Advance width in dp (letter spacing included)."""
        if not text:
            return 0.0
        f = self.font(st)
        w = f.getlength(text, **self._kw(st, rtl))
        return w / self.S + st.spacing * len(text) if st.spacing else w / self.S

    def metrics(self, st: Style) -> Tuple[float, float]:
        asc, desc = self.font(st).getmetrics()
        return asc / self.S, desc / self.S

    # -- wrapping ---------------------------------------------------------------------------------------------
    def wrap(self, text: str, st: Style, max_w: float, rtl: Optional[bool] = None) -> List[str]:
        """Greedy word wrap. Each returned line is a logical string; bidi reordering happens when it is drawn."""
        lines: List[str] = []
        for para in text.split("\n"):
            words = para.split(" ")
            cur = ""
            for word in words:
                trial = word if not cur else cur + " " + word
                if self.width(trial, st, rtl) <= max_w + 0.01 or not cur:
                    cur = trial
                else:
                    lines.append(cur)
                    cur = word
                # a single word longer than the line is broken by characters, as Compose does
                while self.width(cur, st, rtl) > max_w + 0.01 and len(cur) > 1:
                    cut = len(cur) - 1
                    while cut > 1 and self.width(cur[:cut], st, rtl) > max_w + 0.01:
                        cut -= 1
                    lines.append(cur[:cut])
                    cur = cur[cut:]
            lines.append(cur)
        return lines

    def block_height(self, lines: int, st: Style) -> float:
        return lines * st.line

    def block_width(self, lines: List[str], st: Style, rtl: Optional[bool] = None) -> float:
        return max((self.width(l, st, rtl) for l in lines), default=0.0)

    # -- drawing ----------------------------------------------------------------------------------------------
    def draw_line(self, cv, x: float, y_top: float, text: str, st: Style, paint, rtl: Optional[bool] = None,
                  width: Optional[float] = None, align: str = "start"):
        """Draws one line in a line box starting at y_top (height st.line), vertically centered like Compose's
        LineHeightStyle.Alignment.Center. x is the line box's left edge; with `width` and align 'start'/'center'/'end'
        the text is placed inside that box (start = right edge in RTL)."""
        if not text:
            return
        rtl_eff = self.rtl if rtl is None else rtl
        tw = self.width(text, st, rtl)
        if width is not None:
            if align == "center":
                x = x + (width - tw) / 2
            elif (align == "start") == rtl_eff:  # start in RTL or end in LTR: flush right
                x = x + width - tw
        asc, desc = self.metrics(st)
        baseline = y_top + (st.line - (asc + desc)) / 2 + asc
        f = self.font(st)
        kw = self._kw(st, rtl)
        box = (x - 1, y_top - st.line * 0.3, tw + 2, st.line * 1.6)

        def draw(d, to_px):
            if st.spacing and not rtl_eff:
                # letter spacing: place each character at its kerned prefix width plus the tracking
                for i, ch in enumerate(text):
                    px = f.getlength(text[:i], **kw) / self.S + st.spacing * i if i else 0.0
                    d.text(to_px(x + px, baseline), ch, font=f, fill=255, anchor="ls", **kw)
            else:
                d.text(to_px(x, baseline), text, font=f, fill=255, anchor="ls", **kw)

        px_box, mask = cv.mask_from_draw(box, draw)
        cv.apply_mask(px_box, mask, paint)

    def draw_block(self, cv, x: float, y_top: float, lines: List[str], st: Style, paint, width: float,
                   rtl: Optional[bool] = None, align: str = "start") -> float:
        for i, line in enumerate(lines):
            self.draw_line(cv, x, y_top + i * st.line, line, st, paint, rtl, width, align)
        return len(lines) * st.line

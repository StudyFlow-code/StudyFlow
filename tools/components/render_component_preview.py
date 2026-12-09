#!/usr/bin/env python3
"""Draws a SIMULATION of StudyFlow components composed into realistic screens (dark English, dark Arabic, light English).

What is real: colors are PARSED from ui/theme/StudyFlowColors.kt, alphas and sizes from ui/components/ComponentSpecs.kt,
icon strokes from ui/components/GlyphPaths.kt (the same Lucide data the app draws), and the real Manrope and Vazirmatn
font files are used. What is not: the layout, gradients, shadows and the ring are re-drawn in HTML/CSS/SVG by hand to
imitate the Compose code in ui/components. It is NOT an Android screenshot and not a runtime test (real Compose
measuring, gradient rendering, ripples, animation and TalkBack are not reproduced). The sample "screens" are only
a composition of components to judge the look; the app has no such screens yet.

Local use only (needs playwright). Usage: python3 tools/components/render_component_preview.py OUT.png
"""
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
COMP = ROOT / "app/src/main/java/com/studyflow/app/ui/components"
SRC = (ROOT / "app/src/main/java/com/studyflow/app/ui/theme/StudyFlowColors.kt").read_text()
SPECS = (COMP / "ComponentSpecs.kt").read_text()
GLYPH_SRC = (COMP / "GlyphPaths.kt").read_text()
ICONS_SRC = (COMP / "Icons.kt").read_text()
FONTS = ROOT / "app/src/main/res/font"

ALPHA = {k: float(v) for k, v in re.findall(r"const val (\w+): Float = ([0-9.]+)f", SPECS)}
SIZE = {k: float(v) for k, v in re.findall(r"val (\w+): Dp = ([0-9.]+)\.dp", SPECS)}
GLYPHS = {n: re.findall(r'"([^"]+)",', body) for n, body in re.findall(r'"(\w+)" to listOf\((.*?)\n        \),', GLYPH_SRC, re.S)}
MIRRORS = {n for n, flag in re.findall(r"^\s+(\w+)\((true|false)\),?$", ICONS_SRC, re.M) if flag == "true"}


def tokens(name):
    block = SRC[SRC.index(f"val {name} = StudyFlowColors("):]
    block = block[: block.index("\n)\n")]
    return {k: "#" + v for k, v in re.findall(r"(\w+) = Color\(0xFF([0-9A-Fa-f]{6})\)", block)}


def subject_colors():
    block = SRC[SRC.index("val SubjectColors"):]
    block = block[: block.index("\n)\n")]
    return ["#" + h for h in re.findall(r"Color\(0xFF([0-9A-Fa-f]{6})\)", block)]


def rgb(h):
    return tuple(int(h[i:i + 2], 16) for i in (1, 3, 5))


def rgba(h, a):
    r, g, b = rgb(h)
    return f"rgba({r},{g},{b},{a:.3f})"


def mix(a, b, t):
    ra, rb = rgb(a), rgb(b)
    return "#%02x%02x%02x" % tuple(round(ra[i] + (rb[i] - ra[i]) * t) for i in range(3))


def over(fg, a, bg):
    return mix(bg, fg, a)


# (size, line, weight, tracking) from StudyFlowTypography.kt
TEXT = {
    "en": dict(button=(15, 20, 600, .1), label=(14, 20, 600, .1), body=(16, 24, 400, 0), bodySecondary=(14, 20, 400, .1),
               caption=(13, 18, 400, .2), sectionHeading=(18, 24, 600, 0), title=(22, 28, 600, 0), screenTitle=(28, 34, 700, -.2),
               numberMedium=(20, 26, 600, 0), numberLarge=(32, 38, 700, -.2)),
    "ar": dict(button=(16, 24, 600, 0), label=(15, 22, 600, 0), body=(17, 28, 400, 0), bodySecondary=(15, 24, 400, 0),
               caption=(14, 22, 400, 0), sectionHeading=(20, 30, 600, 0), title=(24, 34, 600, 0), screenTitle=(30, 42, 700, 0),
               numberMedium=(20, 28, 600, 0), numberLarge=(32, 42, 700, 0)),
}
COPY = {
    "en": dict(dir="ltr", date="Tuesday, 8 December", hello="Good evening, Salma", plan="Today's plan", planTitle="3 sessions",
               planNext="Next: Math revision at 18:30", ringLabel="Done", start="Start session", subjects="Your subjects",
               subjectsSub="4 active", seeall="See all", chips=["Math", "Physics", "Chemistry", "Arabic"],
               math="Math", mathSub="5 of 8 chapters", phys="Physics", physSub="2 of 5 chapters",
               fieldA="Task title", fieldAText="Solve exercises 4 to 9", fieldAHint="Shown on your plan",
               fieldB="Due date", fieldBPh="Choose a date", fieldBErr="Pick a date to continue",
               add="Add subject", view="View plan", more="Learn more", saving="Saving", disabled="Unavailable",
               emptyT="No tasks yet", emptyM="Add your first task and StudyFlow will plan the rest.", cta="Add task",
               loading="Loading your data", states="Buttons and states", longT="Long text (French)",
               longChip="Mathématiques appliquées et statistiques", longBtn="Réviser le chapitre sur les équations différentielles",
               longTitle="Physique : mécanique et ondes", longSub="Chapitres terminés cette semaine"),
    "ar": dict(dir="rtl", date="الثلاثاء 8 ديسمبر", hello="مساء الخير، سلمى", plan="خطة اليوم", planTitle="3 جلسات",
               planNext="التالي: مراجعة الرياضيات الساعة 18:30", ringLabel="منجز", start="ابدأ الجلسة", subjects="موادك",
               subjectsSub="4 مواد نشطة", seeall="عرض الكل", chips=["الرياضيات", "الفيزياء", "الكيمياء", "العربية"],
               math="الرياضيات", mathSub="5 من 8 فصول", phys="الفيزياء", physSub="2 من 5 فصول",
               fieldA="عنوان المهمة", fieldAText="حل التمارين من 4 إلى 9", fieldAHint="يظهر في خطتك",
               fieldB="تاريخ الاستحقاق", fieldBPh="اختر تاريخاً", fieldBErr="اختر تاريخاً للمتابعة",
               add="إضافة مادة", view="عرض الخطة", more="اعرف المزيد", saving="جارٍ الحفظ", disabled="غير متاح",
               emptyT="لا توجد مهام بعد", emptyM="أضف أول مهمة وسنخطط لك الباقي.", cta="إضافة مهمة",
               loading="جارٍ تحميل بياناتك", states="الأزرار والحالات", longT="نص طويل",
               longChip="الرياضيات التطبيقية والإحصاء المتقدم", longBtn="مراجعة الفصل الخاص بالمعادلات التفاضلية",
               longTitle="الفيزياء: الميكانيكا والموجات", longSub="الفصول المنجزة هذا الأسبوع"),
}

SCREEN_H = 800  # a phone screen's height in dp: the backdrop is fixed to the screen, not to the scrolling content
_n = [0]


def uid(prefix):
    _n[0] += 1
    return f"{prefix}{_n[0]}"


def glyph(name, color, rtl, size=20):
    """The Lucide strokes the app draws (GlyphPaths.kt), at the app's stroke of 1.8 on the 24-unit grid."""
    paths = "".join(f"<path d='{d}'/>" for d in GLYPHS[name])
    flip = "transform:scaleX(-1);" if (rtl and name in MIRRORS) else ""
    return (f"<svg width='{size}' height='{size}' viewBox='0 0 24 24' style='flex:none;{flip}' fill='none' stroke='{color}' "
            f"stroke-width='{24 * 0.075:.2f}' stroke-linecap='round' stroke-linejoin='round'>{paths}</svg>")


def waves(color, rtl, w, h, stroke=1.5, bleed=0):
    """Three flowing lines, as Atmosphere.kt drawWaves (fractions of w and h), mirrored in RTL."""
    gid = uid("wg")
    paths = ""
    for i in range(3):
        drop = h * 0.09 * i
        paths += (f"<path d='M{w} {h * .12 + drop} C{w * .7} {h * 0 + drop} {w * .4} {h * .5 + drop} 0 {h * .34 + drop}' fill='none' "
                  f"stroke='url(#{gid})' stroke-width='{stroke}' vector-effect='non-scaling-stroke'/>")
    flip = "transform:scaleX(-1);" if rtl else ""
    return (f"<svg width='100%' height='100%' viewBox='0 0 {w} {h}' preserveAspectRatio='none' style='position:absolute;inset:0;{flip}'>"
            f"<defs><linearGradient id='{gid}' x1='0' y1='0' x2='{w}' y2='0' gradientUnits='userSpaceOnUse'>"
            f"<stop offset='0' stop-color='{color[0]}' stop-opacity='0'/><stop offset='1' stop-color='{color[0]}' stop-opacity='{color[1]}'/></linearGradient></defs>"
            f"{paths}</svg>")


def sparkle(cx, cy, r, color):
    return (f"<path d='M{cx} {cy - r} C{cx} {cy} {cx} {cy} {cx + r} {cy} C{cx} {cy} {cx} {cy} {cx} {cy + r} "
            f"C{cx} {cy} {cx} {cy} {cx - r} {cy} C{cx} {cy} {cx} {cy} {cx} {cy - r}Z' fill='{color}'/>")


def illustration(c):
    """The same drawing as Illustration.kt (all positions are fractions of the 148 dp square)."""
    S = SIZE["IllustrationSize"]
    gid, fid = uid("ig"), uid("if")
    u = lambda f: f * S
    sw, sh, sc = 0.46, 0.58, 0.07
    ink = rgba(c["onGradientButton"], ALPHA["ProgressHead"])
    lines = "".join(
        f"<rect x='{u(.45 - sw / 2 + .07)}' y='{u(.52 - sh / 2 + .12 + i * .1)}' width='{u(l)}' height='{u(.035)}' rx='{u(.035)}' fill='{ink}'/>"
        for i, l in enumerate((.3, .3, .18)))
    bx, by = u(.69), u(.74)
    return (
        f"<svg width='{S}' height='{S}' viewBox='0 0 {S} {S}' style='flex:none'><defs>"
        f"<radialGradient id='{gid}' cx='{u(.5)}' cy='{u(.55)}' r='{u(.5)}' gradientUnits='userSpaceOnUse'>"
        f"<stop offset='0' stop-color='{c['brandGradientStart']}' stop-opacity='{ALPHA['TileTop']}'/><stop offset='1' stop-color='{c['brandGradientStart']}' stop-opacity='0'/></radialGradient>"
        f"<linearGradient id='{fid}' x1='0' y1='0' x2='1' y2='1'><stop offset='0' stop-color='{c['primary']}'/><stop offset='1' stop-color='{c['accent']}'/></linearGradient></defs>"
        f"<circle cx='{u(.5)}' cy='{u(.55)}' r='{u(.5)}' fill='url(#{gid})'/>"
        f"<g transform='rotate(9 {u(.55)} {u(.5)})'><rect x='{u(.55 - sw / 2)}' y='{u(.5 - sh / 2)}' width='{u(sw)}' height='{u(sh)}' rx='{u(sc)}' "
        f"fill='{c['surfaceHigh']}' stroke='{c['outline']}' stroke-width='{u(.008)}'/></g>"
        f"<g transform='rotate(-7 {u(.45)} {u(.52)})'><rect x='{u(.45 - sw / 2)}' y='{u(.52 - sh / 2)}' width='{u(sw)}' height='{u(sh)}' rx='{u(sc)}' fill='url(#{fid})'/>{lines}</g>"
        f"<circle cx='{bx}' cy='{by}' r='{u(.1)}' fill='{c['surface']}' stroke='{c['accent']}' stroke-width='{u(.014)}'/>"
        f"<path d='M{bx - u(.045)} {by} L{bx - u(.025)} {by + u(.025)} L{bx + u(.045)} {by - u(.025)}' fill='none' stroke='{c['accent']}' stroke-width='{u(.022)}' stroke-linecap='round' stroke-linejoin='round'/>"
        f"{sparkle(u(.82), u(.2), u(.075), c['accent'])}{sparkle(u(.16), u(.3), u(.05), c['primary'])}{sparkle(u(.87), u(.52), u(.035), c['textSecondary'])}</svg>")


def ring(c, pct, label_html):
    """ProgressRing: track, a faint halo, a gradient arc with round caps, and a small bright head dot."""
    S, st = SIZE["RingSize"], SIZE["RingStroke"]
    r, cx = (S - st) / 2, S / 2
    import math
    f = pct / 100
    n = 90
    def pt(a):
        t = math.radians(a - 90)
        return cx + r * math.cos(t), cx + r * math.sin(t)
    def arcs(width, opacity=None):
        out = []
        for i in range(n):
            a0, a1 = 360 * f * i / n, 360 * f * (i + 1) / n + (0.6 if i < n - 1 else 0)
            x0, y0 = pt(a0)
            x1, y1 = pt(a1)
            col = mix(c["primary"], c["accent"], (i + .5) / n)
            out.append(f"<path d='M{x0:.2f} {y0:.2f} A{r} {r} 0 0 1 {x1:.2f} {y1:.2f}' stroke='{col}' stroke-width='{width}' fill='none'/>")
        sx, sy = pt(0)
        ex, ey = pt(360 * f)
        out.append(f"<circle cx='{sx:.2f}' cy='{sy:.2f}' r='{width / 2}' fill='{c['primary']}'/><circle cx='{ex:.2f}' cy='{ey:.2f}' r='{width / 2}' fill='{c['accent']}'/>")
        return "".join(out)
    hx, hy = pt(360 * f)
    head = rgba(c["onGradientButton"], ALPHA["ProgressHead"])
    return (f"<div style='position:relative;width:{S}px;height:{S}px;flex:none'><svg width='{S}' height='{S}' viewBox='0 0 {S} {S}'>"
            f"<circle cx='{cx}' cy='{cx}' r='{r}' fill='none' stroke='{c['surfaceHigh']}' stroke-width='{st}'/>"
            f"<g opacity='{ALPHA['RingHalo']}'>{arcs(st * 1.6)}</g>{arcs(st)}"
            f"<circle cx='{hx:.2f}' cy='{hy:.2f}' r='{st * .2}' fill='{head}'/></svg>"
            f"<div style='position:absolute;inset:0;display:flex;flex-direction:column;align-items:center;justify-content:center;direction:ltr'>{label_html}</div></div>")


def panel(theme, c, lang):
    t, copy = TEXT[lang], COPY[lang]
    dark, rtl = theme == "dark", lang == "ar"
    font = "Vazirmatn" if rtl else "Manrope"
    subs = subject_colors()
    W = 390
    end, start = ("left", "right") if rtl else ("right", "left")

    def ts(role, color, extra=""):
        s, l, w, sp = t[role]
        return f"font:{w} {s}px/{l}px {font};letter-spacing:{sp}px;color:{color};{extra}"

    # ---- surfaces -------------------------------------------------------------------------------------------
    hairline_top = rgba(c["outline"], ALPHA["BorderTop"])
    if dark:
        card_fill = f"linear-gradient({'225deg' if rtl else '135deg'},{c['surfaceHigh']},{c['surface']})"
        card_border = f"linear-gradient({hairline_top},{c['divider']})"
        shadow = "none"
        sheen = (f"radial-gradient(circle at {'100%' if rtl else '0'} 0,{rgba(c['primary'], ALPHA['Sheen'])} 0,transparent 90%)")
    else:
        card_fill, card_border, shadow, sheen = c["surface"], f"linear-gradient({c['divider']},{c['divider']})", "0 1px 3px rgba(14,21,53,.10)", "none"
    hero_edge = c['primary'] if dark else c['brandGradientStart']
    hero_border = f"linear-gradient({rgba(hero_edge, ALPHA['HeroEdge'])},{c['divider']})"
    quiet_css = f"border:1px solid {c['divider']};border-radius:20px;background:{c['surface']};padding:16px"
    card_css = (f"border:1px solid transparent;border-radius:20px;background:{sheen},{card_fill} padding-box,{card_border} border-box;"
                f"box-shadow:{shadow};padding:16px")
    hero_top = over(c["buttonGradientStart"] if dark else c["brandGradientStart"], ALPHA["HeroTintDark"] if dark else ALPHA["HeroTintLight"],
                    c["surfaceHigh"] if dark else c["surface"])
    hero_css = (f"position:relative;overflow:hidden;border:1px solid transparent;border-radius:20px;"
                f"background:linear-gradient({'to bottom right' if rtl else 'to bottom left'},{hero_top},{c['surface']}) padding-box,{hero_border} border-box;"
                f"box-shadow:{'none' if dark else '0 4px 10px rgba(14,21,53,.12)'};padding:24px")
    hero_wave = (c["primary"], ALPHA["HeroWave"])

    def tile(inner, tint, large=False):
        n = SIZE["IconTileLarge"] if large else SIZE["IconTile"]
        rad = SIZE["TileCornerLarge"] if large else SIZE["TileCorner"]
        top, bot, bd = ALPHA["TileTop"], ALPHA["TileBottom"], ALPHA["TileBorder"]
        return (f"<div style='width:{n}px;height:{n}px;border-radius:{rad}px;border:1px solid transparent;flex:none;"
                f"background:linear-gradient({rgba(tint, top)},{rgba(tint, bot)}) padding-box,linear-gradient({rgba(tint, bd)},{rgba(tint, bot)}) border-box;"
                f"display:flex;align-items:center;justify-content:center'>{inner}</div>")

    # ---- buttons --------------------------------------------------------------------------------------------
    on = c["onGradientButton"]
    grad = f"linear-gradient(90deg,{c['buttonGradientStart']},{c['buttonGradientEnd']})"
    glow = "".join(
        f",0 {SIZE['ButtonGlowDrop']}px 0 {SIZE['ButtonGlowBleed'] * i / 4:.1f}px {rgba(c['buttonGradientStart'], ALPHA['Glow'] / 4)}" for i in range(1, 5))
    base_btn = (f"min-height:48px;box-sizing:border-box;border-radius:{SIZE['ButtonCorner']}px;padding:8px 24px;display:inline-flex;"
                f"align-items:center;justify-content:center;gap:8px;{ts('button', c['textPrimary'])}")

    def dots(color, size, frame=(1, .65, .3)):
        return ("<span style='display:inline-flex;gap:%spx;align-items:center'>" % SIZE["LoadingDotGap"] +
                "".join(f"<i style='width:{size}px;height:{size}px;border-radius:50%;background:{color};opacity:{a};display:inline-block'></i>" for a in frame) + "</span>")

    def button(kind, label, lead="", trail="", full=False):
        w = "display:flex;width:100%;" if full else ""
        if kind == "primary":
            style = (f"border:1px solid transparent;background:{grad} padding-box,linear-gradient({rgba(on, ALPHA['Highlight'])},transparent) border-box;"
                     f"color:{on};box-shadow:0 0 0 0 transparent{glow}")
        elif kind == "secondary":
            style = f"background:{c['surfaceHigh']}"
        elif kind == "outlined":
            style = (f"border:1px solid transparent;background:linear-gradient({c['background']},{c['background']}) padding-box,"
                     f"linear-gradient(90deg,{c['primary']},{c['accent']}) border-box")
        elif kind == "text":
            style = f"color:{c['primary']};padding:8px 12px"
        elif kind == "disabled":
            style = f"background:{c['surfaceHigh']};color:{c['textTertiary']}"
        return f"<span style=\"{base_btn}{w}{style}\">{lead}{label}{trail}</span>"

    # ---- fields ---------------------------------------------------------------------------------------------
    def field(kind):
        halo = SIZE["FieldHalo"]
        if kind == "focus":
            fill, border, bw = rgba(c["primary"], ALPHA["FaintTint"]), c["focusRing"], 2
            text, tc, lab, msg, mc = copy["fieldAText"], c["textPrimary"], copy["fieldA"], copy["fieldAHint"], c["textSecondary"]
            hal = f"0 0 0 {halo}px {rgba(c['focusRing'], ALPHA['Halo'])}"
            icon = (f"<span style='min-width:48px;min-height:48px;display:flex;align-items:center;justify-content:center;margin-inline-end:-16px'>"
                    f"{glyph('Close', c['primary'], rtl, 16)}</span>")
        else:
            fill, border, bw = rgba(c["error"], ALPHA["FaintTint"]), c["error"], 2
            text, tc, lab, msg, mc = copy["fieldBPh"], c["textTertiary"], copy["fieldB"], copy["fieldBErr"], c["error"]
            hal = f"0 0 0 {halo}px {rgba(c['error'], ALPHA['Halo'])}"
            icon = glyph("Warning", c["error"], rtl, 20)
        return (f"<div style='display:flex;flex-direction:column;gap:4px'><div style=\"{ts('label', c['textSecondary'])}\">{lab}</div>"
                f"<div style='min-height:56px;box-sizing:border-box;border-radius:{SIZE['FieldCorner']}px;border:{bw}px solid {border};background:{fill};"
                f"box-shadow:{hal};padding:0 16px;display:flex;align-items:center;gap:12px'>"
                f"<div style=\"flex:1;padding:8px 0;{ts('body', tc)}\">{text}</div>{icon}</div>"
                f"<div style=\"{ts('caption', mc)}\">{msg}</div></div>")

    # ---- chips ----------------------------------------------------------------------------------------------
    def chip(i, name, selected=False, disabled=False):
        border = c["divider"] if disabled else (c["primary"] if selected else c["outline"])
        fg = c["textTertiary"] if disabled else (c["textPrimary"] if selected else c["textSecondary"])
        return (f"<span style='display:inline-flex;max-width:100%;box-sizing:border-box;align-items:center;gap:8px;border-radius:999px;padding:8px 12px;"
                f"background:{rgba(c['primary'], ALPHA['SoftTint']) if selected else 'transparent'};border:{2 if selected else 1}px solid {border};{ts('label', fg)}'>"
                f"<i style='flex:none;width:10px;height:10px;border-radius:50%;background:{c['divider'] if disabled else subs[i]};display:inline-block'></i><span style='min-width:0'>{name}</span>"
                f"{glyph('Check', fg, rtl, 16) if selected else ''}</span>")

    chips = "".join([chip(0, copy["chips"][0], True), chip(1, copy["chips"][1]), chip(2, copy["chips"][2]), chip(3, copy["chips"][3], disabled=True)])

    # ---- progress -------------------------------------------------------------------------------------------
    def bar(pct, color=None):
        h = SIZE["ProgressBarHeight"]
        fill = color or f"linear-gradient(90deg,{c['primary']},{c['accent']})"
        headcol = rgba(c["onGradientButton"], ALPHA["ProgressHead"])
        return (f"<div style='height:{h}px;border-radius:999px;background:{c['surfaceHigh']};overflow:hidden;display:flex'>"
                f"<div style='width:{pct}%;height:100%;border-radius:999px;background:{fill};position:relative'>"
                f"<i style='position:absolute;{'left' if rtl else 'right'}:{h / 2 - h * .18}px;top:{h / 2 - h * .18}px;width:{h * .36}px;height:{h * .36}px;border-radius:50%;background:{headcol}'></i></div></div>")

    def pcard(title, sub, pct, tint, icon_name):
        return (f"<div style='{card_css}'><div style='display:flex;gap:12px;align-items:center'>{tile(glyph(icon_name, tint, rtl, 20), tint)}"
                f"<div style='flex:1'><div style=\"{ts('sectionHeading', c['textPrimary'])}\">{title}</div>"
                f"<div style=\"{ts('bodySecondary', c['textSecondary'])}\">{sub}</div></div>"
                f"<div style=\"{ts('numberMedium', c['textPrimary'])};font-variant-numeric:tabular-nums;direction:ltr\">{pct}%</div>"
                f"{glyph('Chevron', c['textSecondary'], rtl)}</div><div style='height:12px'></div>{bar(pct, tint)}</div>")

    # ---- screen ---------------------------------------------------------------------------------------------
    glow_top, glow_bot = (ALPHA["BackdropTopDark"], ALPHA["BackdropBottomDark"]) if dark else (ALPHA["BackdropTopLight"], ALPHA["BackdropBottomLight"])
    bg = (f"radial-gradient(circle at {'10%' if rtl else '90%'} 0,{rgba(c['brandGradientStart'], glow_top)} 0,transparent {W * .95}px),"
          f"radial-gradient(circle at {'100%' if rtl else '0'} {SCREEN_H * .78:.0f}px,{rgba(c['brandGradientEnd'], glow_bot)} 0,transparent {W * .95}px),{c['background']}")

    header = (f"<div style='display:flex;align-items:center;gap:12px'><div style='flex:1'>"
              f"<div style=\"{ts('caption', c['textSecondary'])}\">{copy['date']}</div>"
              f"<div style=\"{ts('screenTitle', c['textPrimary'])}\">{copy['hello']}</div></div>"
              f"{tile(glyph('Bell', c['textPrimary'], rtl, 20), c['primary'])}</div>")

    ring_label = (f"<div style=\"{ts('numberMedium', c['textPrimary'])}\">65%</div>"
                  f"<div style=\"{ts('caption', c['textSecondary'])}\">{copy['ringLabel']}</div>")
    hero = (f"<div style='{hero_css}'>{waves(hero_wave, rtl, 100, 100)}<div style='position:relative'>"
            f"<div style='display:flex;align-items:center;gap:16px'><div style='flex:1;display:flex;flex-direction:column;gap:6px'>"
            f"<div style='display:flex;align-items:center;gap:8px'>{glyph('Plan', c['primary'], rtl, 18)}<span style=\"{ts('label', c['textSecondary'])}\">{copy['plan']}</span></div>"
            f"<div style=\"{ts('numberLarge', c['textPrimary'])}\">{copy['planTitle']}</div>"
            f"<div style=\"{ts('bodySecondary', c['textSecondary'])}\">{copy['planNext']}</div></div>"
            f"{ring(c, 65, ring_label)}</div>"
            f"<div style='height:20px'></div>{button('primary', copy['start'], trail=glyph('Arrow', on, rtl), full=True)}</div></div>")

    sec_h = lambda title, sub, action="": (
        f"<div style='display:flex;align-items:stretch;gap:12px'><div style='width:{SIZE['AccentBarWidth']}px;border-radius:999px;background:linear-gradient({c['primary']},{c['accent']})'></div>"
        f"<div style='flex:1'><div style=\"{ts('sectionHeading', c['textPrimary'])}\">{title}</div><div style=\"{ts('bodySecondary', c['textSecondary'])}\">{sub}</div></div>{action}</div>")
    see_all = (f"<span style=\"{base_btn}{ts('button', c['primary'])}padding:8px 12px;align-self:center\">{copy['seeall']}{glyph('Arrow', c['primary'], rtl, 18)}</span>")

    states = (f"<div style='{quiet_css};display:flex;flex-direction:column;gap:12px'>"
              f"<div style=\"{ts('label', c['textSecondary'])}\">{copy['states']}</div>"
              f"<div style='display:flex;flex-wrap:wrap;gap:10px'>{button('secondary', copy['add'], trail=glyph('Add', c['textPrimary'], rtl))}"
              f"{button('outlined', copy['view'])}{button('text', copy['more'], trail=glyph('Arrow', c['primary'], rtl))}</div>"
              f"<div style='display:flex;flex-wrap:wrap;gap:10px'>{button('primary', copy['saving'], lead=dots(on, SIZE['LoadingDotSmall']))}{button('disabled', copy['disabled'])}</div></div>")

    long_card = (f"<div style='{quiet_css};display:flex;flex-direction:column;gap:12px'>"
                 f"<div style=\"{ts('label', c['textSecondary'])}\">{copy['longT']}</div>"
                 f"<div>{chip(0, copy['longChip'], True)}</div>"
                 f"{button('secondary', copy['longBtn'], trail=glyph('Arrow', c['textPrimary'], rtl), full=True)}"
                 f"{pcard(copy['longTitle'], copy['longSub'], 48, subs[2], 'Trending')}</div>")
    empty = (f"<div style='{card_css};display:flex;flex-direction:column;align-items:center;gap:8px;text-align:center;padding:24px 16px'>"
             f"{illustration(c)}<div style=\"{ts('title', c['textPrimary'])}\">{copy['emptyT']}</div>"
             f"<div style=\"{ts('bodySecondary', c['textSecondary'])};max-width:280px\">{copy['emptyM']}</div><div style='height:8px'></div>"
             f"{button('primary', copy['cta'], trail=glyph('Add', on, rtl))}"
             f"<div style='height:16px'></div>{dots(c['primary'], SIZE['LoadingDot'])}<div style=\"{ts('bodySecondary', c['textSecondary'])}\">{copy['loading']}</div></div>")

    label = f"{theme} theme · {'Arabic, right to left' if rtl else 'English, left to right'}"
    return (f"<section dir='{copy['dir']}' style='position:relative;overflow:hidden;width:{W}px;border-radius:28px;background:{bg};padding:20px 16px 24px;"
            f"display:flex;flex-direction:column;gap:20px;font-family:{font};box-sizing:border-box'>"
            f"<div style='position:absolute;inset:0 0 auto 0;height:{SCREEN_H * .42:.0f}px;pointer-events:none'>{waves((c['primary'], ALPHA['BackdropWave']), rtl, W, SCREEN_H * .42)}</div>"
            f"<div style='position:relative;font:600 11px Manrope;color:{c['textTertiary']};direction:ltr'>{label}</div>"
            f"<div style='position:relative;display:flex;flex-direction:column;gap:20px'>"
            f"{header}{hero}{sec_h(copy['subjects'], copy['subjectsSub'], see_all)}"
            f"<div style='display:flex;flex-wrap:wrap;gap:8px'>{chips}</div>"
            f"{pcard(copy['math'], copy['mathSub'], 62, subs[0], 'Book')}{pcard(copy['phys'], copy['physSub'], 40, subs[1], 'Focus')}"
            f"<div style='display:flex;flex-direction:column;gap:16px'>{field('focus')}{field('error')}</div>"
            f"{states}{long_card}{empty}</div></section>")


def main(out):
    from playwright.sync_api import sync_playwright
    dark, light = tokens("DarkStudyFlowColors"), tokens("LightStudyFlowColors")
    css = (f"@font-face{{font-family:Manrope;src:url('{(FONTS / 'manrope_variable.ttf').as_uri()}');font-weight:200 800}}"
           f"@font-face{{font-family:Vazirmatn;src:url('{(FONTS / 'vazirmatn_variable.ttf').as_uri()}');font-weight:100 900}}")
    note = ("SIMULATION, not an Android screenshot. Real tokens, real fonts and the real icon paths from the Kotlin sources; layout, gradients, "
            "shadows and the ring are re-drawn in HTML/CSS/SVG to imitate the Compose code. The screens are only a composition of components.")
    html = (f"<html><head><meta charset='utf-8'><style>{css}body{{margin:0;background:#05081a;padding:24px;font-family:Manrope}}</style></head><body>"
            f"<div style='color:#AEB7DC;font:13px/18px Manrope;margin-bottom:14px;max-width:1200px'>{note}</div>"
            f"<div style='display:flex;gap:24px;align-items:flex-start'>{panel('dark', dark, 'en')}{panel('dark', dark, 'ar')}{panel('light', light, 'en')}</div></body></html>")
    tmp = Path(out).with_suffix(".html")
    tmp.write_text(html, encoding="utf-8")
    with sync_playwright() as p:
        b = p.chromium.launch()
        pg = b.new_page(viewport={"width": 1290, "height": 900}, device_scale_factor=1.5)
        pg.goto(tmp.resolve().as_uri())
        pg.wait_for_timeout(600)
        pg.screenshot(path=out, full_page=True)
        b.close()
    tmp.unlink()


if __name__ == "__main__":
    main(sys.argv[1])

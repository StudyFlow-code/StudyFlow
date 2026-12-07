#!/usr/bin/env python3
"""Draws a preview sheet of the Milestone 5 components with the real design tokens.

Colors are PARSED from ui/theme/StudyFlowColors.kt and the real font files are used, but the layout is a
hand-written HTML/CSS imitation of the Compose code in ui/components. It is a visual simulation, NOT an
Android runtime test (real Compose measuring, ripples and TalkBack are not reproduced).
Local use only (needs playwright). Usage: python3 tools/components/render_component_preview.py OUT.png
"""
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
SRC = (ROOT / "app/src/main/java/com/studyflow/app/ui/theme/StudyFlowColors.kt").read_text()
FONTS = ROOT / "app/src/main/res/font"


def tokens(name):
    block = SRC[SRC.index(f"val {name} = StudyFlowColors("):]
    block = block[: block.index("\n)\n")]
    return {k: "#" + v for k, v in re.findall(r"(\w+) = Color\(0xFF([0-9A-Fa-f]{6})\)", block)}


def subject_colors():
    block = SRC[SRC.index("val SubjectColors"):]
    block = block[: block.index("\n)\n")]
    return ["#" + h for h in re.findall(r"Color\(0xFF([0-9A-Fa-f]{6})\)", block)]


TEXT = {  # (size, line, weight, tracking) from docs/typography.md (Latin / Arabic tables)
    "en": dict(button=(15, 20, 600, .1), label=(14, 20, 600, .1), body=(16, 24, 400, 0), bodySecondary=(14, 20, 400, .1),
               caption=(13, 18, 400, .2), sectionHeading=(18, 24, 600, 0), title=(22, 28, 600, 0), numberMedium=(20, 26, 600, 0)),
    "ar": dict(button=(16, 24, 600, 0), label=(15, 22, 600, 0), body=(17, 28, 400, 0), bodySecondary=(15, 24, 400, 0),
               caption=(14, 22, 400, 0), sectionHeading=(20, 30, 600, 0), title=(24, 34, 600, 0), numberMedium=(20, 28, 600, 0)),
}
COPY = {
    "en": dict(h="Your progress", hs="Keep going, you are doing great", seeall="See all", primary="Start session", secondary="Add subject",
               outlined="View plan", text="Learn more", loading="Loading", disabled="Disabled", field="Subject name", ph="Enter a name",
               hint="You can change it later", err="Enter a name to continue", typed="Mathematics",
               subjects=["Math", "Physics", "Chemistry", "Arabic"], card="Today's plan", cardSub="3 tasks", prog="Math mastery",
               progSub="3 of 8 chapters", ring="Study goal", loadingLabel="Loading your data", emptyT="No tasks yet",
               emptyM="Add your first task to get started.", cta="Add task", dir="ltr", lang="en"),
    "ar": dict(h="تقدمك", hs="واصل، أنت تبلي بلاءً حسناً", seeall="عرض الكل", primary="ابدأ الجلسة", secondary="إضافة مادة",
               outlined="عرض الخطة", text="اعرف المزيد", loading="جارٍ التحميل", disabled="غير متاح", field="اسم المادة", ph="أدخل اسماً",
               hint="يمكنك تغييره لاحقاً", err="أدخل اسماً للمتابعة", typed="الرياضيات",
               subjects=["الرياضيات", "الفيزياء", "الكيمياء", "العربية"], card="خطة اليوم", cardSub="3 مهام", prog="إتقان الرياضيات",
               progSub="3 من 8 فصول", ring="هدف الدراسة", loadingLabel="جارٍ تحميل بياناتك", emptyT="لا توجد مهام بعد",
               emptyM="أضف أول مهمة لتبدأ.", cta="إضافة مهمة", dir="rtl", lang="ar"),
}
GRAD = lambda c: f"linear-gradient(90deg,{c['buttonGradientStart']},{c['buttonGradientEnd']})"
LINES = {
    "arrow": [(4, 12, 19, 12), (13, 6, 19, 12), (13, 18, 19, 12)], "chevron": [(9, 5, 16, 12), (9, 19, 16, 12)],
    "plus": [(12, 5, 12, 19), (5, 12, 19, 12)], "check": [(4, 12.5, 9.5, 18), (9.5, 18, 20, 6.5)],
    "close": [(6, 6, 18, 18), (18, 6, 6, 18)],
}
MIRRORS = {"arrow", "chevron"}


def glyph(name, color, rtl, size=20):
    """Same 24-unit line icons as ui/components/Icons.kt; arrow and chevron mirror in RTL."""
    w = 0.085 * 24
    if name == "warning":
        body = (f"<circle cx='12' cy='12' r='9' fill='none' stroke='{color}' stroke-width='{w}'/>"
                f"<path d='M12 7.5V13M12 16.4V16.6' stroke='{color}' stroke-width='{w}' stroke-linecap='round'/>")
    else:
        body = "".join(f"<path d='M{a} {b}L{c} {d}' stroke='{color}' stroke-width='{w}' stroke-linecap='round'/>" for a, b, c, d in LINES[name])
    flip = "transform:scaleX(-1);" if (rtl and name in MIRRORS) else ""
    return f"<svg width='{size}' height='{size}' viewBox='0 0 24 24' style='flex:none;{flip}'>{body}</svg>"


_ids = [0]


def panel(theme, c, lang):
    t, copy = TEXT[lang], COPY[lang]
    dark, rtl = theme == "dark", lang == "ar"
    font = "Vazirmatn" if rtl else "Manrope"
    subs = subject_colors()
    A = lambda col, a: f"color-mix(in srgb, {col} {int(a * 100)}%, transparent)"

    def ts(role, color, extra=""):
        s, l, w, sp = t[role]
        return f"font:{w} {s}px/{l}px '{font}';letter-spacing:{sp}px;color:{color};{extra}"

    pill = "min-height:48px;box-sizing:border-box;border-radius:999px;padding:8px 24px;display:inline-flex;align-items:center;justify-content:center;gap:8px;"
    spinner = lambda col: f"<span style='width:18px;height:18px;border-radius:50%;border:2px solid {col};border-top-color:transparent;display:inline-block'></span>"

    def button(kind, label, lead="", trail=""):
        base = pill + ts("button", c["textPrimary"])
        if kind == "primary":
            style = base + f"background:{GRAD(c)};color:{c['onGradientButton']};box-shadow:inset 0 1px 0 {A(c['onGradientButton'], .28)}"
        elif kind == "secondary":
            style = base + f"background:{c['surfaceHigh']}"
        elif kind == "outlined":
            style = (base + f"border:1px solid transparent;background:linear-gradient({c['background']},{c['background']}) padding-box,"
                     f"linear-gradient(90deg,{c['primary']},{c['accent']}) border-box")
        elif kind == "text":
            style = base + f"color:{c['primary']};padding:8px 12px"
        elif kind == "disabled":
            style = base + f"background:{c['surfaceHigh']};color:{c['textTertiary']}"
        elif kind == "disabled-outlined":
            style = base + f"border:1px solid {c['divider']};color:{c['textTertiary']}"
        elif kind == "focus":
            style = base + f"background:{GRAD(c)};color:{c['onGradientButton']};outline:2px solid {c['focusRing']};outline-offset:-2px"
        return f"<span style=\"{style}\">{lead}{label}{trail}</span>"

    on = c["onGradientButton"]
    row1 = " ".join([button("primary", copy["primary"], trail=glyph("arrow", on, rtl)),
                     button("secondary", copy["secondary"], trail=glyph("plus", c["textPrimary"], rtl))])
    row2 = " ".join([button("outlined", copy["outlined"]), button("text", copy["text"], trail=glyph("arrow", c["primary"], rtl))])
    row3 = " ".join([button("primary", copy["loading"], lead=spinner(on)), button("disabled", copy["disabled"]),
                     button("disabled-outlined", copy["disabled"]), button("focus", copy["primary"])])

    def field(kind):
        spec = {"idle": (A(c["surfaceHigh"], .5), c["outline"], 1, c["textTertiary"], copy["ph"], c["textSecondary"], copy["hint"], ""),
                "focus": (A(c["primary"], .08), c["focusRing"], 2, c["textPrimary"], copy["typed"], c["textSecondary"], copy["hint"], "close"),
                "error": (A(c["error"], .08), c["error"], 2, c["textTertiary"], copy["ph"], c["error"], copy["err"], "warning"),
                "disabled": ("transparent", c["divider"], 1, c["textTertiary"], copy["ph"], c["textTertiary"], copy["hint"], "")}[kind]
        fill, border, bw, tc, text, msgcol, msg, icon = spec
        icon_color = {"close": c["primary"], "warning": c["error"]}.get(icon, c["textSecondary"])
        ic = glyph(icon, icon_color, rtl, 16 if icon == "close" else 20) if icon else ""
        return (f"<div style='display:flex;flex-direction:column;gap:4px'><div style=\"{ts('label', c['textSecondary'] if kind != 'disabled' else c['textTertiary'])}\">{copy['field']}</div>"
                f"<div style='min-height:56px;box-sizing:border-box;border-radius:12px;border:{bw}px solid {border};background:{fill};padding:0 16px;display:flex;align-items:center;gap:12px'>"
                f"<div style=\"flex:1;padding:8px 0;{ts('body', tc)}\">{text}</div>{ic}</div>"
                f"<div style=\"{ts('caption', msgcol)}\">{msg}</div></div>")

    fields = field("idle") + field("focus") + field("error") + field("disabled")

    def chip(i, name, selected=False, disabled=False):
        border = c["divider"] if disabled else (c["primary"] if selected else c["outline"])
        fg = c["textTertiary"] if disabled else (c["textPrimary"] if selected else c["textSecondary"])
        return (f"<span style='display:inline-flex;align-items:center;gap:8px;border-radius:999px;padding:8px 12px;"
                f"background:{A(c['primary'], .14) if selected else 'transparent'};border:{2 if selected else 1}px solid {border};{ts('label', fg)}'>"
                f"<i style='width:10px;height:10px;border-radius:50%;background:{c['divider'] if disabled else subs[i]};display:inline-block'></i>{name}"
                f"{glyph('check', fg, rtl, 16) if selected else ''}</span>")

    chips = " ".join([chip(0, copy["subjects"][0], True), chip(1, copy["subjects"][1]), chip(2, copy["subjects"][2]), chip(3, copy["subjects"][3], disabled=True)])

    if dark:
        card_bg = f"linear-gradient(135deg,{c['surfaceHigh']},{c['surface']})"
        card_border = f"border:1px solid {c['divider']};border-top-color:{A(c['outline'], .6)};"
        shadow = "none"
    else:
        card_bg, card_border, shadow = c["surface"], f"border:1px solid {c['divider']};", "0 2px 6px rgba(14,21,53,.12)"
    card_css = f"background:{card_bg};{card_border}border-radius:20px;padding:16px;box-shadow:{shadow}"
    tile = lambda inner, col, big=False: (f"<div style='width:{64 if big else 44}px;height:{64 if big else 44}px;border-radius:12px;background:{A(col, .14)};"
                                          f"display:flex;align-items:center;justify-content:center;flex:none'>{inner}</div>")
    bar = lambda pct, col=None: (f"<div style='height:8px;border-radius:999px;background:{c['surfaceHigh']};overflow:hidden'>"
                                 f"<div style='width:{pct}%;height:100%;border-radius:999px;background:{col or 'linear-gradient(90deg,%s,%s)' % (c['primary'], c['accent'])}'></div></div>")
    cal = (f"<svg width='24' height='24' viewBox='0 0 24 24'><rect x='4' y='6' width='16' height='14' rx='3' fill='none' stroke='{c['primary']}' stroke-width='2'/>"
           f"<path d='M4 11H20M9 4V7M15 4V7' stroke='{c['primary']}' stroke-width='2' stroke-linecap='round'/></svg>")
    plan = (f"<div style='{card_css};display:flex;align-items:center;gap:12px'>{tile(cal, c['primary'])}"
            f"<div style='flex:1'><div style=\"{ts('bodySecondary', c['textSecondary'])}\">{copy['card']}</div>"
            f"<div style=\"{ts('sectionHeading', c['textPrimary'])}\">{copy['cardSub']}</div></div>{glyph('chevron', c['textSecondary'], rtl)}</div>")
    pct = 37
    pcard = (f"<div style='{card_css}'><div style='display:flex;gap:12px;align-items:center'>{tile(cal, subs[0])}"
             f"<div style='flex:1'><div style=\"{ts('sectionHeading', c['textPrimary'])}\">{copy['prog']}</div>"
             f"<div style=\"{ts('bodySecondary', c['textSecondary'])}\">{copy['progSub']}</div></div>"
             f"<div style=\"{ts('numberMedium', c['textPrimary'])};font-variant-numeric:tabular-nums;direction:ltr\">{pct}%</div></div>"
             f"<div style='height:12px'></div>{bar(pct, subs[0])}</div>")
    _ids[0] += 1
    gid = f"rg{_ids[0]}"
    ring_pct = 72
    circ = 2 * 3.14159 * 40
    ring = (f"<div style='display:flex;align-items:center;gap:16px'><div style='position:relative;width:96px;height:96px;flex:none'>"
            f"<svg width='96' height='96' viewBox='0 0 96 96'><defs><linearGradient id='{gid}' x1='0' y1='0' x2='1' y2='1'><stop offset='0' stop-color='{c['primary']}'/><stop offset='1' stop-color='{c['accent']}'/></linearGradient></defs>"
            f"<circle cx='48' cy='48' r='40' fill='none' stroke='{c['surfaceHigh']}' stroke-width='8'/>"
            f"<circle cx='48' cy='48' r='40' fill='none' stroke='url(#{gid})' stroke-width='8' stroke-linecap='round' stroke-dasharray='{circ * ring_pct / 100:.1f} {circ:.1f}' transform='rotate(-90 48 48)'/></svg>"
            f"<div style=\"position:absolute;inset:0;display:flex;align-items:center;justify-content:center;direction:ltr;{ts('numberMedium', c['textPrimary'])}\">{ring_pct}%</div></div>"
            f"<div style=\"{ts('bodySecondary', c['textSecondary'])}\">{copy['ring']}</div></div>")
    dots = "".join(f"<i style='width:8px;height:8px;border-radius:50%;background:{c['primary'] if k < 2 else c['surfaceHigh']};display:inline-block'></i>" for k in range(3))
    loading = (f"<div style='display:flex;flex-direction:column;align-items:center;gap:8px'><span style='width:32px;height:32px;border-radius:50%;border:3px solid {c['surfaceHigh']};border-top-color:{c['primary']};display:inline-block'></span>"
               f"<div style=\"{ts('bodySecondary', c['textSecondary'])}\">{copy['loadingLabel']}</div></div>")
    header = (f"<div style='display:flex;align-items:stretch;gap:12px'><div style='width:4px;border-radius:999px;background:linear-gradient({c['primary']},{c['accent']})'></div>"
              f"<div style='flex:1'><div style=\"{ts('sectionHeading', c['textPrimary'])}\">{copy['h']}</div>"
              f"<div style=\"{ts('bodySecondary', c['textSecondary'])}\">{copy['hs']}</div></div>"
              f"<span style=\"{pill}{ts('button', c['primary'])}padding:8px 12px\">{copy['seeall']}{glyph('arrow', c['primary'], rtl)}</span></div>")
    plus_icon = glyph("plus", c["primary"], rtl, 28)
    empty = (f"<div style='display:flex;flex-direction:column;align-items:center;gap:12px;padding:32px;text-align:center'>{tile(plus_icon, c['primary'], True)}"
             f"<div style=\"{ts('title', c['textPrimary'])}\">{copy['emptyT']}</div><div style=\"{ts('bodySecondary', c['textSecondary'])}\">{copy['emptyM']}</div>"
             f"{button('primary', copy['cta'], trail=glyph('plus', on, rtl))}</div>")
    lang_label = {"en": "English, left to right", "ar": "Arabic, right to left"}[lang]
    return (f"<section dir='{copy['dir']}' style='background:{c['background']};color:{c['textPrimary']};border-radius:24px;padding:24px;width:420px;"
            f"display:flex;flex-direction:column;gap:16px;font-family:{font}'>"
            f"<div style='font:600 12px Manrope;color:{c['textTertiary']};direction:ltr'>{theme} theme · {lang_label}</div>"
            f"{header}<div style='display:flex;flex-wrap:wrap;gap:8px'>{row1}</div><div style='display:flex;flex-wrap:wrap;gap:8px'>{row2}</div>"
            f"<div style='display:flex;flex-wrap:wrap;gap:8px'>{row3}</div>{fields}<div style='display:flex;flex-wrap:wrap;gap:8px'>{chips}</div>"
            f"{plan}{pcard}<div style='{card_css};display:flex;justify-content:space-around;align-items:center'>{ring}{loading}</div>{empty}</section>")


def main(out):
    from playwright.sync_api import sync_playwright
    dark, light = tokens("DarkStudyFlowColors"), tokens("LightStudyFlowColors")
    css = (f"@font-face{{font-family:Manrope;src:url('{(FONTS / 'manrope_variable.ttf').as_uri()}');font-weight:200 800}}"
           f"@font-face{{font-family:Vazirmatn;src:url('{(FONTS / 'vazirmatn_variable.ttf').as_uri()}');font-weight:100 900}}")
    html = (f"<html><head><style>{css}body{{margin:0;background:#05081a;padding:24px;font-family:Manrope}}</style></head><body>"
            f"<div style='color:#AEB7DC;font:13px Manrope;margin-bottom:12px'>StudyFlow components after the premium refinement, simulated with the real tokens and fonts. Not an Android runtime test.</div>"
            f"<div style='display:flex;gap:24px;align-items:flex-start'>{panel('dark', dark, 'en')}{panel('dark', dark, 'ar')}{panel('light', light, 'en')}</div></body></html>")
    tmp = Path(out).with_suffix(".html")
    tmp.write_text(html, encoding="utf-8")
    with sync_playwright() as p:
        b = p.chromium.launch()
        pg = b.new_page(viewport={"width": 1420, "height": 900}, device_scale_factor=1.5)
        pg.goto(tmp.resolve().as_uri())
        pg.wait_for_timeout(500)
        pg.screenshot(path=out, full_page=True)
        b.close()
    tmp.unlink()


if __name__ == "__main__":
    main(sys.argv[1])

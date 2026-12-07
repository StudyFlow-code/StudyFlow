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
    "en": dict(h="Components", primary="Start session", secondary="Add subject", outlined="View plan", text="See all",
               loading="Saving", disabled="Unavailable", card="Revision card", cardBody="Cards group related content and grow with it.",
               field="Subject name", ph="For example Mathematics", err="Enter a name", hint="You can change it later",
               subjects=["Math", "Physics", "Chemistry", "Arabic"], prog="Math progress", progSub="3 of 8 chapters", emptyT="No sessions yet",
               emptyM="Plan your first study session and it will appear here.", cta="Plan a session", dir="ltr", lang="en"),
    "ar": dict(h="المكونات", primary="ابدأ الجلسة", secondary="إضافة مادة", outlined="عرض الخطة", text="عرض الكل",
               loading="جارٍ الحفظ", disabled="غير متاح", card="بطاقة المراجعة", cardBody="تجمع البطاقات المحتوى المترابط وتكبر معه.",
               field="اسم المادة", ph="مثلاً الرياضيات", err="أدخل اسماً", hint="يمكنك تغييره لاحقاً",
               subjects=["الرياضيات", "الفيزياء", "الكيمياء", "العربية"], prog="تقدم الرياضيات", progSub="3 من 8 فصول", emptyT="لا توجد جلسات بعد",
               emptyM="خطّط لأول جلسة دراسة وستظهر هنا.", cta="خطّط لجلسة", dir="rtl", lang="ar"),
}


GRAD = lambda c: f"linear-gradient(90deg,{c['buttonGradientStart']},{c['buttonGradientEnd']})"


def panel(theme, c, lang):
    t, copy = TEXT[lang], COPY[lang]
    dark = theme == "dark"
    font = "Vazirmatn" if lang == "ar" else "Manrope"

    def ts(role, color):
        s, l, w, sp = t[role]
        return f"font:{w} {s}px/{l}px '{font}';letter-spacing:{sp}px;color:{color}"

    shadow = "none" if dark else "0 2px 6px rgba(14,21,53,.12)"
    btn = "min-height:48px;box-sizing:border-box;border-radius:12px;padding:8px 24px;display:inline-flex;align-items:center;justify-content:center;gap:8px;"
    spinner = lambda col: f"<span style='width:18px;height:18px;border-radius:50%;border:2px solid {col};border-top-color:transparent;display:inline-block'></span>"
    b = lambda cls, bg, fg, border, text, extra="": (
        f"<span style=\"{btn}background:{bg};border:{border};{ts('button', fg)};{extra}\">{text}</span>")
    buttons = " ".join([
        b("p", f"linear-gradient(90deg,{c['buttonGradientStart']},{c['buttonGradientEnd']})", c["onGradientButton"], "none", copy["primary"]),
        b("s", c["surfaceHigh"], c["textPrimary"], "none", copy["secondary"]),
        b("o", "transparent", c["primary"], f"1px solid {c['outline']}", copy["outlined"]),
        b("t", "transparent", c["primary"], "none", copy["text"]),
    ])
    buttons2 = " ".join([
        b("l", f"linear-gradient(90deg,{c['buttonGradientStart']},{c['buttonGradientEnd']})", c["onGradientButton"], "none", spinner(c["onGradientButton"]) + copy["loading"]),
        b("d", c["surfaceHigh"], c["textTertiary"], "none", copy["disabled"]),
        b("do", "transparent", c["textTertiary"], f"1px solid {c['divider']}", copy["disabled"]),
        b("f", "linear-gradient(90deg,%s,%s)" % (c["buttonGradientStart"], c["buttonGradientEnd"]), c["onGradientButton"], f"2px solid {c['focusRing']}", copy["primary"]),
    ])
    field = lambda border, bw, text, fg, msg, msgcol: (
        f"<div style='display:flex;flex-direction:column;gap:4px'><div style=\"{ts('label', c['textSecondary'])}\">{copy['field']}</div>"
        f"<div style='min-height:56px;box-sizing:border-box;border-radius:12px;border:{bw}px solid {border};padding:8px 16px;display:flex;align-items:center;{ts('body', fg)}'>{text}</div>"
        f"<div style=\"{ts('caption', msgcol)}\">{msg}</div></div>")
    fields = "".join([
        field(c["outline"], 1, copy["ph"], c["textTertiary"], copy["hint"], c["textSecondary"]),
        field(c["focusRing"], 2, "Math" if lang == "en" else "رياضيات", c["textPrimary"], copy["hint"], c["textSecondary"]),
        field(c["error"], 2, "", c["textPrimary"], copy["err"], c["error"]),
        field(c["divider"], 1, copy["ph"], c["textTertiary"], copy["hint"], c["textTertiary"]),
    ])
    subs = subject_colors()
    chip = lambda i, name, selected=False, disabled=False: (
        f"<span style='display:inline-flex;align-items:center;gap:8px;border-radius:999px;padding:8px 12px;"
        f"background:{c['surfaceHigh'] if selected else 'transparent'};border:{2 if selected else 1}px solid "
        f"{c['divider'] if disabled else (c['primary'] if selected else c['outline'])};{ts('label', c['textTertiary'] if disabled else (c['textPrimary'] if selected else c['textSecondary']))}'>"
        f"<i style='width:10px;height:10px;border-radius:50%;background:{c['divider'] if disabled else subs[i]};display:inline-block'></i>{name}"
        f"{'<b style=\"font-size:14px;line-height:1\">✓</b>' if selected else ''}</span>")
    chips = " ".join([chip(0, copy["subjects"][0], True), chip(1, copy["subjects"][1]), chip(2, copy["subjects"][2]), chip(3, copy["subjects"][3], disabled=True)])
    card = (f"<div style='background:{c['surface']};border:1px solid {c['divider']};border-radius:20px;padding:16px;box-shadow:{shadow}'>"
            f"<div style=\"{ts('sectionHeading', c['textPrimary'])}\">{copy['card']}</div>"
            f"<div style=\"{ts('bodySecondary', c['textSecondary'])};margin-top:4px\">{copy['cardBody']}</div></div>")
    pct = 37
    pcard = (f"<div style='background:{c['surface']};border:1px solid {c['divider']};border-radius:20px;padding:16px;box-shadow:{shadow}'>"
             f"<div style='display:flex;gap:12px;align-items:center'><div style=\"flex:1;{ts('sectionHeading', c['textPrimary'])}\">{copy['prog']}</div>"
             f"<div style=\"{ts('numberMedium', c['textPrimary'])};font-variant-numeric:tabular-nums\">{pct}%</div></div>"
             f"<div style='height:8px;border-radius:999px;background:{c['surfaceHigh']};margin-top:12px;overflow:hidden'><div style='width:{pct}%;height:100%;border-radius:999px;background:{subs[0]}'></div></div>"
             f"<div style=\"{ts('bodySecondary', c['textSecondary'])};margin-top:8px\">{copy['progSub']}</div></div>")
    header = (f"<div style='display:flex;align-items:center;gap:12px'><div style=\"flex:1;{ts('sectionHeading', c['textPrimary'])}\">{copy['h']}</div>"
              f"<span style=\"{btn}{ts('button', c['primary'])}padding:8px 12px\">{copy['text']}</span></div>")
    divider = f"<div style='height:1px;background:{c['divider']}'></div>"
    empty = (f"<div style='display:flex;flex-direction:column;align-items:center;gap:12px;padding:32px;text-align:center'>"
             f"<div style=\"{ts('title', c['textPrimary'])}\">{copy['emptyT']}</div><div style=\"{ts('bodySecondary', c['textSecondary'])}\">{copy['emptyM']}</div>"
             f"{b('c', GRAD(c), c['onGradientButton'], 'none', copy['cta'])}</div>")
    lang_label = {"en": "English, left to right", "ar": "Arabic, right to left"}[lang]
    return (f"<section dir='{copy['dir']}' style='background:{c['background']};color:{c['textPrimary']};border-radius:24px;padding:24px;width:420px;"
            f"display:flex;flex-direction:column;gap:16px;font-family:{font}'>"
            f"<div style='font:600 12px Manrope;color:{c['textTertiary']};direction:ltr'>{theme} theme · {lang_label}</div>"
            f"{header}{divider}<div style='display:flex;flex-wrap:wrap;gap:8px'>{buttons}</div><div style='display:flex;flex-wrap:wrap;gap:8px'>{buttons2}</div>"
            f"{fields}<div style='display:flex;flex-wrap:wrap;gap:8px'>{chips}</div>{card}{pcard}{empty}</section>")


def main(out):
    from playwright.sync_api import sync_playwright
    dark, light = tokens("DarkStudyFlowColors"), tokens("LightStudyFlowColors")
    css = (f"@font-face{{font-family:Manrope;src:url('{(FONTS / 'manrope_variable.ttf').as_uri()}');font-weight:200 800}}"
           f"@font-face{{font-family:Vazirmatn;src:url('{(FONTS / 'vazirmatn_variable.ttf').as_uri()}');font-weight:100 900}}")
    html = (f"<html><head><style>{css}body{{margin:0;background:#05081a;padding:24px;font-family:Manrope}}</style></head><body>"
            f"<div style='color:#AEB7DC;font:13px Manrope;margin-bottom:12px'>StudyFlow components, simulated with the real tokens and fonts. Not an Android runtime test.</div>"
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

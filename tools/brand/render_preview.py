#!/usr/bin/env python3
"""Draws the launcher-icon contact sheet from the real VectorDrawable files in app/src/main/res.

This is a browser rendering of the shipped XML, NOT an Android runtime test: launcher masks, themed-icon
tinting and drop shadows are imitated. Local use only (needs playwright). Usage:
  python3 tools/brand/render_preview.py OUTPUT.png
"""
import re
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
RES = ROOT / "app/src/main/res/drawable"
A = "{http://schemas.android.com/apk/res/android}"
AAPT = "{http://schemas.android.com/aapt}"
_n = 0


def vd_to_svg_inner(name):
    """Converts a VectorDrawable's paths to SVG elements. Returns (defs, body, viewport w, h)."""
    global _n
    root = ET.parse(RES / f"{name}.xml").getroot()
    defs, body = "", ""
    for p in root.iter("path"):
        attrs = {"d": p.get(A + "pathData")}
        for key, svg_key in (("fillColor", "fill"), ("strokeColor", "stroke")):
            val = p.get(A + key)
            for a in p.findall(AAPT + "attr"):
                if a.get("name") == f"android:{key}":
                    g = a.find("gradient")
                    _n += 1
                    gid = f"g{_n}"
                    items = "".join(f'<stop offset="{i.get(A + "offset")}" stop-color="{i.get(A + "color")}"/>' for i in g.findall("item"))
                    defs += (f'<linearGradient id="{gid}" gradientUnits="userSpaceOnUse" x1="{g.get(A + "startX")}" y1="{g.get(A + "startY")}" '
                             f'x2="{g.get(A + "endX")}" y2="{g.get(A + "endY")}">{items}</linearGradient>')
                    val = f"url(#{gid})"
            if val:
                attrs[svg_key] = val
        if "fill" not in attrs:
            attrs["fill"] = "none"
        if p.get(A + "strokeWidth"):
            attrs["stroke-width"] = p.get(A + "strokeWidth")
            attrs["stroke-linecap"] = p.get(A + "strokeLineCap", "butt")
            attrs["stroke-linejoin"] = p.get(A + "strokeLineJoin", "miter")
        body += "<path " + " ".join(f'{k}="{v}"' for k, v in attrs.items()) + "/>"
    return defs, body, float(root.get(A + "viewportWidth")), float(root.get(A + "viewportHeight"))


def layers(*names, tint=None):
    defs, body = "", ""
    for n in names:
        d, b, _, _ = vd_to_svg_inner(n)
        defs += d
        body += b
    if tint:
        body = f'<g style="filter:url(#none)" fill="{tint}">' + body.replace('stroke="#000000"', f'stroke="{tint}"').replace('fill="#000000"', f'fill="{tint}"') + "</g>"
    return defs, body


MASKS = {  # clip shapes on the 108 canvas, visible area is the inner 72 dp
    "Circle": '<circle cx="54" cy="54" r="36"/>',
    "Squircle": '<rect x="18" y="18" width="72" height="72" rx="26"/>',
    "Rounded square": '<rect x="18" y="18" width="72" height="72" rx="14"/>',
    "Teardrop": '<path d="M54 18 a36 36 0 1 0 0 72 h36 v-36 a36 36 0 0 0 -36 -36z"/>',
}
_c = 0


def icon(size, mask="Circle", monochrome=None, guides=False):
    global _c
    _c += 1
    cid = f"m{_c}"
    if monochrome:
        defs, body = layers("ic_launcher_monochrome", tint=monochrome[0])
        bg = f'<rect width="108" height="108" fill="{monochrome[1]}"/>'
    else:
        d1, b1 = layers("ic_launcher_background")
        d2, b2 = layers("ic_launcher_foreground")
        defs, body, bg = d1 + d2, b2, b1
    over = ('<circle cx="54" cy="54" r="33" fill="none" stroke="#FF4D6D" stroke-width="0.6" stroke-dasharray="2 1.5"/>'
            '<rect x="18" y="18" width="72" height="72" fill="none" stroke="#FFD166" stroke-width="0.6"/>') if guides else ""
    shape = MASKS[mask]
    return (f'<svg width="{size}" height="{size}" viewBox="18 18 72 72" xmlns="http://www.w3.org/2000/svg"><defs>{defs}'
            f'<clipPath id="{cid}">{shape}</clipPath></defs><g clip-path="url(#{cid})">{bg}{body}</g>{over}</svg>')


def logo(name, h):
    defs, body, w, vh = vd_to_svg_inner(name)
    return f'<svg height="{h}" viewBox="0 0 {w} {vh}" xmlns="http://www.w3.org/2000/svg"><defs>{defs}</defs>{body}</svg>'


def main(out):
    from playwright.sync_api import sync_playwright
    cell = lambda label, svg, bg="transparent": f'<div class="cell" style="background:{bg}">{svg}<span>{label}</span></div>'
    dark, light = "#0B1230", "#F5F6FD"
    row_masks_dark = "".join(cell(m, icon(120, m), dark) for m in MASKS)
    row_masks_light = "".join(cell(m, icon(120, m), light) for m in MASKS)
    sizes = lambda bg: "".join(cell(f"{s}px", icon(s), bg) for s in (192, 96, 64, 48, 32, 24))
    guides = cell("Safe zone (red 66 dp) and visible area (yellow 72 dp)", icon(240, "Squircle", guides=True), dark)
    themed = (cell("Themed, light wallpaper", icon(120, monochrome=("#3A2F8F", "#D9D3FF")), "#E9E7F6") +
              cell("Themed, dark wallpaper", icon(120, monochrome=("#D3CCFF", "#3A3560")), "#17142B"))
    logos = (f'<div class="logo" style="background:{dark}">{logo("logo_primary_on_dark", 72)}{logo("logo_symbol_on_dark", 72)}</div>'
             f'<div class="logo" style="background:{light}">{logo("logo_primary_on_light", 72)}{logo("logo_symbol_on_light", 72)}</div>')
    html = f'''<html><body style="margin:0;background:#080D24;color:#EEF1FF;font-family:Manrope,Inter,sans-serif;padding:28px;width:1240px">
<style>.row{{display:flex;gap:16px;flex-wrap:wrap;margin-bottom:20px;align-items:flex-end}}.cell{{border-radius:16px;padding:14px;display:flex;flex-direction:column;align-items:center;gap:8px}}
.cell span{{font-size:12px;color:#8791BD;max-width:230px;text-align:center}}h3{{margin:18px 0 8px;font-size:15px;color:#AEB7DC}}
.logo{{display:flex;gap:56px;align-items:center;padding:24px 32px;border-radius:16px;margin-bottom:12px}}</style>
<h2 style="margin:0">StudyFlow launcher icon and logo (browser preview of the shipped XML)</h2>
<div style="font-size:13px;color:#8791BD;margin-top:4px">Not an Android runtime test: launcher masks and themed tinting are imitations.</div>
<h3>Launcher shapes on a dark wallpaper</h3><div class="row">{row_masks_dark}</div>
<h3>Launcher shapes on a light wallpaper</h3><div class="row">{row_masks_light}</div>
<h3>Sizes (circle mask) on dark and light</h3><div class="row">{sizes(dark)}</div><div class="row">{sizes(light)}</div>
<h3>Android 13+ themed icon (monochrome layer) and safe zone</h3><div class="row">{themed}{guides}</div>
<h3>Logos on dark and light</h3>{logos}</body></html>'''
    tmp = Path(out).with_suffix(".html")
    tmp.write_text(html, encoding="utf-8")
    with sync_playwright() as p:
        b = p.chromium.launch()
        pg = b.new_page(viewport={"width": 1296, "height": 800}, device_scale_factor=1.5)
        pg.goto(tmp.resolve().as_uri())
        pg.screenshot(path=out, full_page=True)
        b.close()
    tmp.unlink()


if __name__ == "__main__":
    main(sys.argv[1])

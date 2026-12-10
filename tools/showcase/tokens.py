"""Reads the real StudyFlow design values out of the Kotlin sources, so the simulation never keeps its own copy.

Everything here is PARSED, not typed in: color tokens, alphas and sizes of the components, the type scale of both
scripts, spacing and shape tokens, icon path data, which icons mirror in RTL, and the geometry constants of the
atmosphere, the illustration and the progress drawings. If a Kotlin file changes its format so that a parse
finds nothing, the functions raise instead of returning an empty table.
"""
import re
from functools import lru_cache
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
APP = ROOT / "app/src/main/java/com/studyflow/app"
THEME = APP / "ui/theme"
COMP = APP / "ui/components"
FONT_DIR = ROOT / "app/src/main/res/font"
FONT_FILES = {"latin": FONT_DIR / "manrope_variable.ttf", "arabic": FONT_DIR / "vazirmatn_variable.ttf"}

# Every Kotlin/font/data file the pictures depend on. The input hash (see freshness.py) covers exactly these.
INPUT_FILES = [
    THEME / "StudyFlowColors.kt", THEME / "StudyFlowTypography.kt", THEME / "StudyFlowDimensions.kt",
    COMP / "ComponentSpecs.kt", COMP / "GlyphPaths.kt", COMP / "Icons.kt", COMP / "Atmosphere.kt",
    COMP / "Illustration.kt", COMP / "Progress.kt", COMP / "Surfaces.kt", COMP / "Buttons.kt",
    COMP / "Chips.kt", COMP / "TextField.kt", COMP / "EmptyState.kt",
    FONT_FILES["latin"], FONT_FILES["arabic"],
]


def _read(path: Path) -> str:
    return path.read_text(encoding="utf-8")


def _need(found, what):
    if not found:
        raise RuntimeError(f"Could not read {what} from the Kotlin sources; the parser needs updating")
    return found


@lru_cache(maxsize=None)
def colors(name: str) -> dict:
    """name is 'DarkStudyFlowColors' or 'LightStudyFlowColors'. Returns {token: '#RRGGBB'}."""
    src = _read(THEME / "StudyFlowColors.kt")
    start = src.index(f"val {name} = StudyFlowColors(")
    block = src[start:]
    block = block[: block.index("\n)\n")]
    table = {k: "#" + v.upper() for k, v in re.findall(r"(\w+) = Color\(0xFF([0-9A-Fa-f]{6})\)", block)}
    return _need(table, name)


def theme_colors(theme: str) -> dict:
    return colors("DarkStudyFlowColors" if theme == "dark" else "LightStudyFlowColors")


@lru_cache(maxsize=None)
def subject_colors() -> list:
    src = _read(THEME / "StudyFlowColors.kt")
    block = src[src.index("val SubjectColors"):]
    block = block[: block.index("\n)\n")]
    return _need(["#" + h.upper() for h in re.findall(r"Color\(0xFF([0-9A-Fa-f]{6})\)", block)], "SubjectColors")


@lru_cache(maxsize=None)
def subject_names() -> list:
    """The comment after each subject color in StudyFlowColors.kt (Math, Physics, ...)."""
    src = _read(THEME / "StudyFlowColors.kt")
    block = src[src.index("val SubjectColors"):]
    block = block[: block.index("\n)\n")]
    return _need(re.findall(r"Color\(0xFF[0-9A-Fa-f]{6}\),\s*//\s*(\w+)", block), "subject names")


@lru_cache(maxsize=None)
def specs() -> dict:
    """Alphas (ComponentAlphas etc.) and Dp sizes (ComponentSizes) of ComponentSpecs.kt."""
    src = _read(COMP / "ComponentSpecs.kt")
    floats = {k: float(v) for k, v in re.findall(r"const val (\w+): Float = ([0-9.]+)f", src)}
    sizes = {k: float(v) for k, v in re.findall(r"val (\w+): Dp = ([0-9.]+)\.dp", src)}
    ints = {k: int(v) for k, v in re.findall(r"const val (\w+): Int = (\d+)", src)}
    return {"alpha": _need(floats, "alphas"), "size": _need(sizes, "sizes"), "int": ints}


@lru_cache(maxsize=None)
def typography() -> dict:
    """{'latin'|'arabic': {role: dict(size, line, weight, spacing, tabular)}} from StudyFlowTypography.kt."""
    src = _read(THEME / "StudyFlowTypography.kt")
    out = {}
    pattern = re.compile(
        r"(\w+) = style\(f, FontWeight\.(\w+), (\d+), (\d+)(?:, (-?[0-9.]+))?(?:, tabular = true)?\)")
    for key, marker, end_marker in (("latin", "val Latin:", "val Arabic:"), ("arabic", "val Arabic:", None)):
        block = src[src.index(marker):]
        if end_marker:
            block = block[: block.index(end_marker)]
        roles = {}
        for m in pattern.finditer(block):
            role, weight, size, line, spacing = m.groups()
            roles[role] = dict(size=int(size), line=int(line), weight=weight,
                               spacing=float(spacing) if spacing else 0.0,
                               tabular=m.group(0).rstrip(")").endswith("tabular = true"))
        out[key] = _need(roles, f"{key} type scale")
    return out


WEIGHTS = {"Normal": 400, "Medium": 500, "SemiBold": 600, "Bold": 700}


@lru_cache(maxsize=None)
def spacing() -> dict:
    src = _read(THEME / "StudyFlowDimensions.kt")
    block = src[src.index("data class StudyFlowSpacing("):]
    block = block[: block.index(")")]
    return _need({k: float(v) for k, v in re.findall(r"val (\w+): Dp = ([0-9.]+)\.dp", block)}, "spacing")


@lru_cache(maxsize=None)
def shapes() -> dict:
    src = _read(THEME / "StudyFlowDimensions.kt")
    block = src[src.index("data class StudyFlowShapes("):]
    block = block[: block.index("\n)\n")]
    return _need({k: float(v) for k, v in re.findall(r"val (\w+): RoundedCornerShape = RoundedCornerShape\(([0-9.]+)\.dp\)", block)}, "shapes")


@lru_cache(maxsize=None)
def elevation(theme: str) -> dict:
    src = _read(THEME / "StudyFlowDimensions.kt")
    name = "DarkStudyFlowElevation" if theme == "dark" else "LightStudyFlowElevation"
    m = re.search(rf"val {name} = StudyFlowElevation\(card = ([0-9.]+)\.dp, raised = ([0-9.]+)\.dp\)", src)
    hair = re.search(r"val hairline: Dp = ([0-9.]+)\.dp", src)
    _need(m and hair, name)
    return {"card": float(m.group(1)), "raised": float(m.group(2)), "hairline": float(hair.group(1))}


@lru_cache(maxsize=None)
def glyphs() -> dict:
    """{glyph name: [svg path strings]} from the generated GlyphPaths.kt (the data the app draws)."""
    src = _read(COMP / "GlyphPaths.kt")
    out = {}
    for name, body in re.findall(r'"(\w+)" to listOf\((.*?)\n        \),', src, re.S):
        out[name] = re.findall(r'"([^"]+)",', body)
    return _need(out, "glyph paths")


@lru_cache(maxsize=None)
def glyph_order() -> list:
    """Glyph names in the order of the StudyFlowGlyph enum, with whether each mirrors in RTL."""
    src = _read(COMP / "Icons.kt")
    return _need([(n, flag == "true") for n, flag in re.findall(r"^\s+(\w+)\((true|false)\),?$", src, re.M)], "glyph enum")


def mirrors_in_rtl(name: str) -> bool:
    return dict(glyph_order())[name]


@lru_cache(maxsize=None)
def constants(file_name: str) -> dict:
    """Named float constants and float lists of one components file (the drawing geometry)."""
    src = _read(COMP / file_name)
    out = {k: float(v) for k, v in re.findall(r"const val (\w+)\s*(?::\s*Float)?\s*=\s*(-?[0-9.]+)f", src)}
    for k, body in re.findall(r"val (\w+) = listOf\(([0-9.f, ]+)\)", src):
        out[k] = [float(x.rstrip("f")) for x in body.split(",")]
    ints = {k: int(v) for k, v in re.findall(r"const val (\w+)\s*=\s*(\d+)\s*$", src, re.M)}
    out.update(ints)
    return _need(out, f"constants of {file_name}")

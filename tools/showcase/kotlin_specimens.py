"""Reads the Kotlin showcase (`ShowcaseSpecimens.kt`) and extracts, for every (component, state), a set of *facts*.

The Python specimen builders record the same kinds of facts while they build (see `Ctx.fact`), so a test can compare
the two renderers' specimen definitions instead of only their names:

    copy:<key>     sample-copy key used          label:<i>    subject label index
    num:<x>        float literal (progress ...)  glyph:<Name> explicit StudyFlowGlyph
    subject:<i>    subject color index           flag:<name>  disabled, loading, selected, quiet, large, tappable,
                                                              static, multiLine, clearable, error, focused,
                                                              startInset, illustration, fullWidth, variant:<v>

This is a text parser for the one file we control, not a Kotlin parser. It is deliberately strict: it raises on
anything it does not understand (an unknown loop, an unmatched brace) rather than guessing.
What it does NOT cover: dp sizes, modifiers, ordering, padding, colors other than subject indices (see docs).
"""
import math
import re
from pathlib import Path
from typing import Dict, List, Set, Tuple

import tokens

SPECIMENS_KT = tokens.ROOT / "app/src/debug/java/com/studyflow/app/ui/debug/showcase/ShowcaseSpecimens.kt"
SUBJECT_COUNT = 8


def _match(text: str, open_idx: int, open_ch: str, close_ch: str) -> int:
    """Index of the bracket closing the one at open_idx, ignoring brackets inside double-quoted strings."""
    depth, i, in_str = 0, open_idx, False
    while i < len(text):
        ch = text[i]
        if in_str:
            if ch == "\\":
                i += 1
            elif ch == '"':
                in_str = False
        elif ch == '"':
            in_str = True
        elif ch == open_ch:
            depth += 1
        elif ch == close_ch:
            depth -= 1
            if depth == 0:
                return i
        i += 1
    raise ValueError(f"unbalanced {open_ch}{close_ch} starting at offset {open_idx}")


def _split_args(arg_text: str) -> List[str]:
    out, depth, cur, in_str, i = [], 0, "", False, 0
    while i < len(arg_text):
        ch = arg_text[i]
        if in_str:
            cur += ch
            if ch == "\\":
                i += 1
                cur += arg_text[i]
            elif ch == '"':
                in_str = False
        elif ch == '"':
            in_str = True
            cur += ch
        elif ch in "([{":
            depth += 1
            cur += ch
        elif ch in ")]}":
            depth -= 1
            cur += ch
        elif ch == "," and depth == 0:
            out.append(cur.strip())
            cur = ""
        else:
            cur += ch
        i += 1
    if cur.strip():
        out.append(cur.strip())
    return out


def _helpers(src: str) -> Dict[str, Tuple[List[str], str]]:
    """{name: (parameter names, body)} of the file's private @Composable helpers."""
    found = {}
    for m in re.finditer(r"@Composable\s+private fun (\w+)\(", src):
        close = _match(src, m.end() - 1, "(", ")")
        params = [p.split(":")[0].strip() for p in _split_args(src[m.end():close])]
        brace = src.index("{", close)
        found[m.group(1)] = (params, src[brace + 1:_match(src, brace, "{", "}")])
    return found


def _expand_helpers(text: str, helpers) -> str:
    """Appends each called helper's body, with the call's arguments substituted for its parameters."""
    out, pending, rounds = text, text, 0
    while pending and rounds < 5:
        rounds += 1
        added = ""
        for name, (params, body) in helpers.items():
            for m in re.finditer(rf"\b{name}\(", pending):
                close = _match(pending, m.end() - 1, "(", ")")
                args, mapping, pos = _split_args(pending[m.end():close]), {}, 0
                for a in args:
                    named = re.match(r"(\w+)\s*=\s*(.*)$", a, re.S)
                    if named and named.group(1) in params:
                        mapping[named.group(1)] = named.group(2)
                    else:
                        mapping[params[pos]] = a
                        pos += 1
                expanded = body
                for param, value in mapping.items():
                    if param != "c":
                        expanded = re.sub(rf"\b{param}\b(?!\s*=[^=])", lambda _m: value, expanded)
                added += "\n" + expanded
        out, pending = out + added, added
    return out


def _entries(src: str):
    """Yields (component, state, body) for every entry(...), expanding the button variants loop."""
    variants = re.findall(r'"(\w+)" to ButtonVariant\.(\w+)', src)
    starts = list(re.finditer(r'^\s*entry\("(\w+)", "(\w+)", "([^"]+)"\)', src, re.M))
    if not starts:
        raise ValueError("no entry(...) calls found in ShowcaseSpecimens.kt")
    end_of_list = src.index("\n}\n", starts[-1].end())
    for i, m in enumerate(starts):
        stop = starts[i + 1].start() if i + 1 < len(starts) else end_of_list
        body = src[m.end():stop]
        component, state = m.group(2), m.group(3)
        if "$name" in state:
            if not variants:
                raise ValueError("loop over $name but no variants list found")
            for name, variant in variants:
                yield (component, state.replace("$name", name),
                       body.replace("$name", name).replace("variant = variant", f"variant = ButtonVariant.{variant}"))
        elif "$" in state:
            raise ValueError(f"unsupported loop variable in state {state!r}")
        else:
            yield component, state, body


def _num(x: float) -> str:
    return "nan" if math.isnan(x) else repr(round(float(x), 6))


def _facts(text: str) -> Set[str]:
    f: Set[str] = set()
    f |= {f"copy:{k}" for k in re.findall(r'\bc\["([\w]+)"\]', text)}
    f |= {f"label:{i}" for i in re.findall(r"\bc\.subjects\[(\d+)\]", text)}
    f |= {f"subject:{i}" for i in re.findall(r"\bsubject\((\d+)\)", text)}
    if "c.subjects.forEachIndexed" in text:
        f |= {f"label:{i}" for i in range(SUBJECT_COUNT)} | {f"subject:{i}" for i in range(SUBJECT_COUNT)}
    stripped = re.sub(r"weight\([^)]*\)", "", text)
    f |= {f"num:{_num(float(x))}" for x in re.findall(r"(?<![\w.])(-?\d+(?:\.\d+)?)f\b", stripped)}
    if "Float.NaN" in text:
        f.add("num:nan")
    order = tokens.glyph_order()
    f |= {f"glyph:{g}" for g in re.findall(r"StudyFlowGlyph\.([A-Z]\w*)", text)}
    if re.search(r"StudyFlowGlyph\.entries\.forEach", text):
        f |= {f"glyph:{n}" for n, _ in order}
    if re.search(r"entries\.filter \{ it\.mirrorsInRtl \}", text):
        f |= {f"glyph:{n}" for n, mirrors in order if mirrors}
    m = re.search(r"entries\.filter \{ !it\.mirrorsInRtl \}\.take\((\d+)\)", text)
    if m:
        f |= {f"glyph:{n}" for n, mirrors in [o for o in order if not o[1]][:int(m.group(1))]}
    flags = {
        "disabled": r"\benabled\s*=\s*false", "loading": r"\bloading\s*=\s*true", "selected": r"\bselected\s*=\s*true",
        "quiet": r"\bquiet\s*=\s*true", "large": r"\blarge\s*=\s*true", "multiLine": r"\bsingleLine\s*=\s*false",
        "clearable": r"\bonClear\s*=", "error": r"\berrorText\s*=", "focused": r"focusRequester",
        "startInset": r"\bstartInset\s*=\s*(?!ComponentSizes\.NoInset)\S", "illustration": r"StudyFlowEmptyIllustration\(",
    }
    f |= {f"flag:{name}" for name, rx in flags.items() if re.search(rx, text)}
    for fn in ("StudyFlowCard", "StudyFlowProgressCard", "SubjectChip", "StudyFlowButton"):
        for m in re.finditer(rf"\b{fn}\(", text):
            call = text[m.end():_match(text, m.end() - 1, "(", ")")]
            if fn in ("StudyFlowCard", "StudyFlowProgressCard") and re.search(r"\bonClick\b", call):
                f.add("flag:tappable")
            if fn == "SubjectChip" and not re.search(r"\bonClick\b", call):
                f.add("flag:static")
            if fn == "StudyFlowButton":
                v = re.search(r"variant\s*=\s*ButtonVariant\.(\w+)", call)
                f.add(f"flag:variant:{v.group(1).lower() if v else 'primary'}")
                if "fillMaxWidth" in call:
                    f.add("flag:fullWidth")
    return f


def load(path: Path = SPECIMENS_KT) -> Dict[Tuple[str, str], Set[str]]:
    """{(component, state): facts} for every Kotlin specimen. Raises ValueError on duplicates."""
    src = path.read_text(encoding="utf-8")
    helpers = _helpers(src)
    result: Dict[Tuple[str, str], Set[str]] = {}
    for component, state, body in _entries(src):
        key = (component, state)
        if key in result:
            raise ValueError(f"duplicate Kotlin specimen {key}")
        result[key] = _facts(_expand_helpers(body, helpers))
    return result

"""Compares the Kotlin showcase with the Python simulation and the manifest, and says what differs.

Used by the tests (including the mutation tests, which feed it deliberately broken inputs) and runnable by hand:
    python3 tools/showcase/parity.py            # prints problems, exit 1 if any

What is compared, per (component, state):
  * the pairs themselves: manifest == Kotlin `entry(...)` calls (button loop expanded) == Python builders;
  * the parameters recorded as facts (see kotlin_specimens.py): sample-copy keys, subject label indices, float
    literals, explicit glyphs, subject color indices and the flags disabled / loading / selected / quiet / large /
    tappable / static / multiLine / clearable / error / focused / startInset / illustration / fullWidth / variant.
NOT compared: dp sizes, paddings, modifiers, ordering, typography roles, and anything the Python renderer draws
differently from Compose. Equal facts mean "the same specimen was asked for", not "the pixels are the same".
"""
import sys
from pathlib import Path
from typing import Callable, List, Optional, Set, Tuple

sys.path.insert(0, str(Path(__file__).resolve().parent))

import kotlin_specimens  # noqa: E402
import specimens  # noqa: E402

Pair = Tuple[str, str]


def manifest_pairs(manifest: Optional[dict] = None) -> List[Pair]:
    manifest = manifest or specimens.load_manifest()
    return [(c["name"], s) for c in manifest["components"] for s in c["states"]]


def problems(kotlin_path: Optional[Path] = None, manifest: Optional[dict] = None,
             builders: Optional[Set[Pair]] = None,
             facts_of: Callable[[str, str], Set[str]] = specimens.facts_of) -> List[str]:
    kotlin_path = kotlin_path or kotlin_specimens.SPECIMENS_KT
    wanted = manifest_pairs(manifest)
    out: List[str] = []
    if len(set(wanted)) != len(wanted):
        out.append("the manifest lists a (component, state) twice")
    kotlin = kotlin_specimens.load(kotlin_path)
    python_pairs = set(builders if builders is not None else specimens.BUILDERS)
    for name, have in (("Kotlin", set(kotlin)), ("Python builders", python_pairs)):
        for pair in sorted(set(wanted) - have):
            out.append(f"{name} has no specimen for {pair[0]} / {pair[1]} (listed in manifest.json)")
        for pair in sorted(have - set(wanted)):
            out.append(f"{name} has {pair[0]} / {pair[1]}, which is not in manifest.json")
    for pair in sorted(set(kotlin) & python_pairs & set(wanted)):
        k, p = kotlin[pair], facts_of(*pair)
        if k != p:
            out.append(f"{pair[0]} / {pair[1]}: parameters differ. Kotlin only: {sorted(k - p)}; Python only: {sorted(p - k)}")
    return out


if __name__ == "__main__":
    found = problems()
    for line in found:
        print("-", line)
    print(f"{len(manifest_pairs())} specimens compared;", "no differences" if not found else f"{len(found)} problem(s)")
    sys.exit(1 if found else 0)

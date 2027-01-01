#!/usr/bin/env python3
"""Fail CI when values/strings.xml and values-en/strings.xml drift apart."""
import re
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
ID = ROOT / "app/src/main/res/values/strings.xml"
EN = ROOT / "app/src/main/res/values-en/strings.xml"


def load(path: Path) -> dict[str, str]:
    tree = ET.parse(path)
    out: dict[str, str] = {}
    for el in tree.getroot().iter("string"):
        name = el.get("name")
        if name:
            out[name] = "".join(el.itertext())
    return out


def placeholders(text: str) -> tuple[str, ...]:
    # Normalise positional (%1$s) and plain (%s/%d) placeholders, keep order-insensitive multiset.
    found = re.findall(r"%(\d+)\$[a-zA-Z]", text) or re.findall(r"%([a-zA-Z])", text)
    return tuple(sorted(found))


def main() -> int:
    id_strings = load(ID)
    en_strings = load(EN)
    problems: list[str] = []
    for name in sorted(set(id_strings) - set(en_strings)):
        problems.append(f"missing in values-en: {name}")
    for name in sorted(set(en_strings) - set(id_strings)):
        problems.append(f"missing in values: {name}")
    for name in sorted(set(id_strings) & set(en_strings)):
        if placeholders(id_strings[name]) != placeholders(en_strings[name]):
            problems.append(
                f"placeholder mismatch: {name} id={placeholders(id_strings[name])} en={placeholders(en_strings[name])}"
            )
    if problems:
        print("STRING PARITY FAILED:")
        for problem in problems:
            print(f"  - {problem}")
        return 1
    print(f"String parity OK: {len(id_strings)} strings in ID and EN.")
    return 0


if __name__ == "__main__":
    sys.exit(main())

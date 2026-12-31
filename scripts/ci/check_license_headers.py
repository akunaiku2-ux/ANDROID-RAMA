#!/usr/bin/env python3
"""Fail CI when a source file under app/src (or a root gradle script) lacks the repo license header."""
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
REQUIRED = ("Copyright 2027 Sikik AAAA x CPPxCBBxADB", "SPDX-License-Identifier: Apache-2.0")
EXTENSIONS = {".kt", ".java", ".xml"}
GRADLE_FILES = ["build.gradle.kts", "settings.gradle.kts", "app/build.gradle.kts"]


def files_to_check() -> list[Path]:
    files = [p for p in (ROOT / "app/src").rglob("*") if p.is_file() and p.suffix in EXTENSIONS]
    files += [ROOT / name for name in GRADLE_FILES]
    return sorted(files)


def main() -> int:
    missing: list[str] = []
    for path in files_to_check():
        text = path.read_text(encoding="utf-8", errors="ignore")
        head = text[:2000]
        if not all(token in head for token in REQUIRED):
            missing.append(str(path.relative_to(ROOT)))
    if missing:
        print("LICENSE HEADER MISSING (see AGENTS.md):")
        for name in missing:
            print(f"  - {name}")
        return 1
    print(f"License headers OK on {len(files_to_check())} files.")
    return 0


if __name__ == "__main__":
    sys.exit(main())

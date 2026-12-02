#!/usr/bin/env python3
"""Fail when a mixin merges an unprefixed field into a Minecraft class.

Fields declared in a ``@Mixin`` class are copied into the target class unless
they are ``@Shadow``. Another mod's mixin that declares the same plain name then
fails with "conflicts with static field in the target" (Tekxit 4: Tree Chop's
``EntityChopSettingsMixin.KEY`` against JurassiCraft's ``Entity`` mixin). Every
merged field must therefore carry a mod prefix such as ``jurassicraft$data``.

Usage: check_mixin_member_names.py [ROOT ...]   (defaults to mods/)
"""
from __future__ import annotations

import re
import sys
from pathlib import Path

MIXIN = re.compile(r"^\s*@Mixin\b", re.M)
# A field declaration: optional modifiers, a type, a name, then '=' or ';'. Methods have '('.
FIELD = re.compile(
    r"^(?P<indent>\s*)(?:@\w+(?:\([^)]*\))?\s+)*"
    r"(?P<mods>(?:(?:public|protected|private|static|final|volatile|transient)\s+)*)"
    r"(?P<type>[A-Za-z_][\w.$<>,?\[\] ]*?)\s+(?P<name>[A-Za-z_$][\w$]*)\s*(?:=|;)"
)
NON_FIELD_TYPES = {
    "package", "import", "class", "interface", "enum", "record",
    "return", "throw", "break", "continue", "case", "default", "assert",
}
ANNOTATION = re.compile(r"@(\w+)")
TOKEN = re.compile(r'/\*.*?\*/|//[^\n]*|"(?:\\.|[^"\\])*"|\'(?:\\.|[^\'\\])*\'', re.S)


def _strip_comments_and_strings(text: str) -> str:
    def replace(match: re.Match[str]) -> str:
        token = match.group(0)
        if token.startswith("/*"):
            return "\n" * token.count("\n")
        if token.startswith("//"):
            return ""
        return '""' if token.startswith('"') else "''"

    return TOKEN.sub(replace, text)


def offenders(path: Path) -> list[str]:
    raw_text = path.read_text(encoding="utf-8")
    text = _strip_comments_and_strings(raw_text)
    if not MIXIN.search(text):
        return []
    found = []
    lines = text.splitlines()
    depth = 0
    for number, code in enumerate(lines, 1):
        line_depth = depth
        depth += code.count("{") - code.count("}")
        match = FIELD.match(code)
        # Only direct members of the top-level mixin class are merged into the target.
        if not match or line_depth != 1:
            continue
        first_type_word = match["type"].split()[0].split("<", 1)[0].split("[", 1)[0]
        if first_type_word in NON_FIELD_TYPES:
            continue
        annotations = set(ANNOTATION.findall(code))
        back = number - 2
        while back >= 0 and (not lines[back].strip() or lines[back].strip().startswith("@")):
            annotations.update(ANNOTATION.findall(lines[back]))
            back -= 1
        if "Shadow" in annotations or "$" in match["name"]:
            continue
        found.append(f"{path}:{number}: field '{match['name']}' is merged into the target without a mod prefix")
    return found


def main(argv: list[str]) -> int:
    roots = [Path(a) for a in argv] or [Path("mods")]
    problems = []
    for root in roots:
        files = [root] if root.is_file() else sorted(root.rglob("*.java"))
        for path in files:
            problems.extend(offenders(path))
    for problem in problems:
        print(problem)
    if problems:
        print(f"FAIL: {len(problems)} unprefixed mixin field(s)")
        return 1
    print("PASS: every merged mixin field carries a mod prefix")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))

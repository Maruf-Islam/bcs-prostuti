#!/usr/bin/env python3
"""Bump version.properties and turn CHANGELOG.md's "## অপ্রকাশিত" section into "## vX.Y — date".

Usage:
  bump_version.py            -> 1.4 -> 1.5
  bump_version.py --major    -> 1.4 -> 2.0
  bump_version.py --check    -> exit 1 if the unreleased section is empty (no changes made)
Prints the new versionName.
"""
import datetime
import pathlib
import re
import sys

ROOT = pathlib.Path(__file__).resolve().parent.parent
VERSION = ROOT / "version.properties"
CHANGELOG = ROOT / "CHANGELOG.md"
UNRELEASED = "## অপ্রকাশিত"
BN = str.maketrans("0123456789", "০১২৩৪৫৬৭৮৯")


def unreleased_lines(lines):
    i = lines.index(UNRELEASED)
    j = i + 1
    while j < len(lines) and not lines[j].startswith("## "):
        j += 1
    return i, j, [l for l in lines[i + 1:j] if l.strip()]


def main():
    args = set(sys.argv[1:])
    lines = CHANGELOG.read_text(encoding="utf-8").splitlines()
    if UNRELEASED not in lines:
        sys.exit(f"CHANGELOG.md-এ '{UNRELEASED}' শিরোনাম নেই")
    i, j, body = unreleased_lines(lines)
    if not body:
        sys.exit("CHANGELOG.md-এর 'অপ্রকাশিত' অংশ ফাঁকা — কী বদলেছে এক লাইনে লিখুন")
    if "--check" in args:
        return

    props = VERSION.read_text(encoding="utf-8")
    code = int(re.search(r"^versionCode=(\d+)", props, re.M).group(1))
    name = re.search(r"^versionName=(\S+)", props, re.M).group(1)
    major, minor = (int(x) for x in name.split(".")[:2])
    major, minor = (major + 1, 0) if "--major" in args else (major, minor + 1)
    new_name = f"{major}.{minor}"
    props = re.sub(r"^versionCode=\d+", f"versionCode={code + 1}", props, flags=re.M)
    props = re.sub(r"^versionName=\S+", f"versionName={new_name}", props, flags=re.M)
    VERSION.write_text(props, encoding="utf-8")

    today = datetime.date.today().isoformat().translate(BN)
    new = lines[: i + 1] + ["", f"## v{new_name} — {today}"] + body + [""] + lines[j:]
    CHANGELOG.write_text("\n".join(new).rstrip() + "\n", encoding="utf-8")
    print(new_name)


if __name__ == "__main__":
    main()

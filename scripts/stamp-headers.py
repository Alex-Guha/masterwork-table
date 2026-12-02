#!/usr/bin/env python3
# Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
"""Stamp the origin and licence notice on every Java source file and every model that has none (LICENSING.md).

    python3 scripts/stamp-headers.py            add our notice to every file without one
    python3 scripts/stamp-headers.py --check    stamp nothing; report files without a notice. Exit status 1 on any

Java files (src/*/java): a file written for this mod starts with HEADER below. A file copied from another work keeps
that work's header: any block comment at the top that names a licence ("License" or "Licence") is accepted, so give
such a file a line naming our changes and a row in LICENSING.md's table by hand.

Models (src/*/resources/assets/*/models, those with elements of their own: art, All Rights Reserved): our notice is
the model's "credit" field, ART_CREDIT below, which the game ignores. Blockbench writes "Made with Blockbench" there,
which is replaced. A credit naming a licence or a copyright that isn't ours marks another work's model, kept as it is.
Run from the repository root.
"""
import glob
import json
import re
import sys

HEADER = """/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
"""
OURS = "Masterwork Table, "
ART_CREDIT = "Masterwork Table, Copyright 2026 Alex Guha. All Rights Reserved."


def kind(src):
    """'ours', 'other' (another work's licence header), or None (no header)"""
    head = src.lstrip()[:1200]
    if not head.startswith("/*"):
        return None
    comment = head[:head.find("*/")] if "*/" in head else head
    if OURS in comment and "PolyForm Shield" in comment:
        return "ours"
    if "License" in comment or "Licence" in comment:
        return "other"
    return None


def model_kind(model):
    """'ours', 'other' (another work's credit), None (no notice), or 'skip' (no elements: not art of its own)"""
    if "elements" not in model:
        return "skip"
    credit = str(model.get("credit", ""))
    if credit == ART_CREDIT:
        return "ours"
    if re.search(r"Licen[cs]e|Copyright|©|All Rights Reserved", credit, re.IGNORECASE):
        return "other"
    return None


def stamp_model(src):
    """the model's text with ART_CREDIT as its credit, the rest of the text untouched"""
    value = json.dumps(ART_CREDIT)
    if re.search(r'^(\s*)"credit"\s*:', src, re.MULTILINE):
        return re.sub(r'^(\s*)"credit"\s*:\s*"(?:[^"\\]|\\.)*"', lambda m: f'{m.group(1)}"credit": {value}', src,
                      count=1, flags=re.MULTILINE)
    indent = re.search(r'\{\s*?\n(\s*)"', src)
    return src.replace("{", "{\n" + (indent.group(1) if indent else "  ") + f'"credit": {value},', 1)


def main():
    check = "--check" in sys.argv[1:]
    files = sorted(glob.glob("src/*/java/**/*.java", recursive=True))
    counts = {"ours": 0, "other": 0, "missing": 0}
    missing = []
    for path in files:
        with open(path, encoding="utf-8") as f:
            src = f.read()
        found = kind(src)
        if found:
            counts[found] += 1
            continue
        counts["missing"] += 1
        missing.append(path)
        if not check:
            with open(path, "w", encoding="utf-8") as f:
                f.write(HEADER + src)
    models = sorted(glob.glob("src/*/resources/assets/*/models/**/*.json", recursive=True))
    model_counts = {"ours": 0, "other": 0, "missing": 0, "skip": 0}
    for path in models:
        with open(path, encoding="utf-8") as f:
            src = f.read()
        found = model_kind(json.loads(src))
        if found:
            model_counts[found] += 1
            continue
        model_counts["missing"] += 1
        missing.append(path)
        if not check:
            with open(path, "w", encoding="utf-8") as f:
                f.write(stamp_model(src))
    if check:
        print(f"{len(files)} Java files: {counts['ours']} ours, {counts['other']} under another work's header, "
              f"{counts['missing']} without a header; {len(models) - model_counts['skip']} models with elements: "
              f"{model_counts['ours']} ours, {model_counts['other']} under another work's credit, "
              f"{model_counts['missing']} without a notice")
        for path in missing:
            print("MISSING " + path)
        sys.exit(1 if missing else 0)
    print(f"stamped {len(missing)} file(s)" + "".join("\n  " + p for p in missing))


if __name__ == "__main__":
    main()

#!/usr/bin/env bash
set -euo pipefail
SOURCE_ROOT="${1:?Usage: build-library-swc.sh <main-checkout> <output-dir>}"
OUTPUT_DIR="${2:?Usage: build-library-swc.sh <main-checkout> <output-dir>}"
mkdir -p "$OUTPUT_DIR"
HAXE_CP="$SOURCE_ROOT/modules/haxe/src"
python3 - "$SOURCE_ROOT/libraries" "$OUTPUT_DIR" "$HAXE_CP" <<'PY'
import json, pathlib, subprocess, sys
root = pathlib.Path(sys.argv[1])
out = pathlib.Path(sys.argv[2])
haxe_cp = sys.argv[3]
items = []
for source in sorted(p for p in root.iterdir() if p.is_dir()):
    if source.name in {"dart", "dart-plugin-manifest"}:
        continue
    swf = next(source.rglob("library.swf"), None)
    catalog = next(source.rglob("catalog.xml"), None)
    if swf and catalog:
        target = out / f"as4-library-{source.name}.swc"
        subprocess.run(["haxe", "-cp", haxe_cp, "--run", "as4.packaging.PackageManagerMain",
                        "create-swc", str(swf), str(catalog), str(source), str(target)], check=True)
        subprocess.run(["haxe", "-cp", haxe_cp, "--run", "as4.packaging.PackageManagerMain",
                        "validate", str(target)], check=True)
        items.append({"name": source.name, "status": "BUILT", "file": target.name})
    else:
        items.append({"name": source.name, "status": "BLOCKED",
                      "reason": "No compiled AVM2 library.swf and catalog.xml exist in this main-branch library."})
built = sum(item["status"] == "BUILT" for item in items)
payload = {"format": "SWC", "sourceBranch": "main", "builtCount": built,
           "sourceLibraryCount": len(items), "items": items}
(out / "swc-manifest.json").write_text(json.dumps(payload, indent=2) + "\n", encoding="utf-8")
print(json.dumps(payload, indent=2))
PY

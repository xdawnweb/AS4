#!/usr/bin/env bash
set -euo pipefail
SOURCE_ROOT="${1:?Usage: build-framework-fxpl.sh <main-checkout> <output-dir>}"
OUTPUT_DIR="${2:?Usage: build-framework-fxpl.sh <main-checkout> <output-dir>}"
mkdir -p "$OUTPUT_DIR"
HAXE_CP="$SOURCE_ROOT/modules/haxe/src"

create_fxpl() {
  local name="$1" source="$2" output="$3"
  [[ -d "$source" ]] || { echo "Missing main-branch source: $source" >&2; exit 1; }
  haxe -cp "$HAXE_CP" --run as4.packaging.PackageManagerMain create-fxpl "$name" "0.1.0" "$source" "$output"
  haxe -cp "$HAXE_CP" --run as4.packaging.PackageManagerMain validate "$output"
}

# Package every non-Dart library from the canonical main branch as an FXPL source package.
for source in "$SOURCE_ROOT"/libraries/*; do
  [[ -d "$source" ]] || continue
  name="$(basename "$source")"
  create_fxpl "AS4 Library $name" "$source" "$OUTPUT_DIR/as4-library-$name.fxpl"
done

# Package every non-Dart framework from the canonical main branch.
for source in "$SOURCE_ROOT"/frameworks/*; do
  [[ -d "$source" ]] || continue
  name="$(basename "$source")"
  [[ "$name" == "dart" ]] && continue
  create_fxpl "AS4 Framework $name" "$source" "$OUTPUT_DIR/as4-framework-$name.fxpl"
done

# Dart sources are deliberately deferred to the separately requested as4_dart plugin.

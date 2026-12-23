#!/usr/bin/env bash
set -euo pipefail
SOURCE_ROOT="${1:?Usage: build-framework-fxpl.sh <main-checkout> <output-dir>}"
OUTPUT_DIR="${2:?Usage: build-framework-fxpl.sh <main-checkout> <output-dir>}"
mkdir -p "$OUTPUT_DIR"
HAXE_CP="$SOURCE_ROOT/modules/haxe/src"
manifest="$OUTPUT_DIR/fxpl-manifest.tsv"
: > "$manifest"
for source in "$SOURCE_ROOT"/frameworks/*; do
  [[ -d "$source" ]] || continue
  name="$(basename "$source")"
  [[ "$name" == "dart" ]] && continue
  output="$OUTPUT_DIR/as4-framework-$name.fxpl"
  package_name="AS4.Framework.${name}"
  haxe -cp "$HAXE_CP" --run as4.packaging.PackageManagerMain create-fxpl "$package_name" "0.1.0" "$source" "$output"
  haxe -cp "$HAXE_CP" --run as4.packaging.PackageManagerMain validate "$output"
  printf '%s\tBUILT\t%s\n' "$name" "$output" >> "$manifest"
done
[[ -s "$manifest" ]] || { echo "No non-Dart framework directories found in main." >&2; exit 1; }

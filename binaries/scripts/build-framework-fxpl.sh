#!/usr/bin/env bash
set -euo pipefail
SOURCE_ROOT="${1:?Usage: build-framework-fxpl.sh <main-checkout> <output-dir>"
OUTPUT_DIR="${2:?Usage: build-framework-fxpl.sh <main-checkout> <output-dir>}"
mkdir -p "$OUTPUT_DIR"
HAXE_CP="$SOURCE_ROOT/modules/haxe/src"
create_fxpl() {
  local name="$1" source="$2" output="$3"
  [[ -d "$source" ]] || { echo "Missing framework source: $source" >&2; exit 1; }
  haxe -cp "$HAXE_CP" --run as4.packaging.PackageManagerMain create-fxpl "$name" "0.1.0" "$source" "$output"
  haxe -cp "$HAXE_CP" --run as4.packaging.PackageManagerMain validate "$output"
}
create_fxpl "AS4 Java Framework" "$SOURCE_ROOT/frameworks/java" "$OUTPUT_DIR/as4-java-framework.fxpl"
create_fxpl "AS4 Haxe Framework" "$SOURCE_ROOT/frameworks/haxe" "$OUTPUT_DIR/as4-haxe-framework.fxpl"
create_fxpl "AS4 FSharp Framework" "$SOURCE_ROOT/frameworks/fsharp" "$OUTPUT_DIR/as4-fsharp-framework.fxpl"
# Dart frameworks intentionally excluded; they belong in as4_dart plugin.

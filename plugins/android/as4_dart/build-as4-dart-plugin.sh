#!/usr/bin/env bash
set -euo pipefail
SOURCE_ROOT="${1:?Usage: build-as4-dart-plugin.sh <main-checkout> <output-dir>}"
OUTPUT_DIR="${2:?Usage: build-as4-dart-plugin.sh <main-checkout> <output-dir>}"
mkdir -p "$OUTPUT_DIR"
for item in libraries/dart libraries/dart-plugin-manifest frameworks/dart; do
  [[ -d "$SOURCE_ROOT/$item" ]] || { echo "Missing main Dart source: $item" >&2; exit 1; }
done
(
  cd "$SOURCE_ROOT"
  zip -qr "$OUTPUT_DIR/as4_dart_sources.zip" libraries/dart libraries/dart-plugin-manifest frameworks/dart
)
cat > "$OUTPUT_DIR/as4_dart-status.json" <<'JSON'
{
  "plugin": "as4_dart",
  "sourceBranch": "main",
  "sourceBundle": "as4_dart_sources.zip",
  "targetArtifact": "as4_dart.apks",
  "status": "BLOCKED",
  "reason": "Dart-to-AS4/AVM2 compiler and signed Android artifact receiver are not implemented. No fake SWC or APKS is produced."
}
JSON

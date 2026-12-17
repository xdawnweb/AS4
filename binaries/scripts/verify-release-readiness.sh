#!/usr/bin/env bash
set -euo pipefail
DIST="${1:-binaries/dist}"
missing=0
need(){ if [[ ! -s "$1" ]]; then echo "BLOCKED: missing $1"; missing=1; else echo "OK: $1"; fi; }
need "$DIST/as4-compiler.apk"
need "$DIST/main.1.xyz.xdawnweb.actionscript4.obb"
need "$DIST/as4_dart.apks"
need "$DIST/as4-xapk-installer.apk"
need "$DIST/julia-android-runtime/manifest.json"
need "$DIST/swc-manifest.json"
if [[ "$missing" -ne 0 ]]; then
  echo "Release assembly stopped: Julia Android runtime, valid SWC artifacts, Dart plugin/APKS, and a license-gated XAPK installer are required. No incomplete XAPK will be published."
  exit 2
fi

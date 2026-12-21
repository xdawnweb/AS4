#!/usr/bin/env bash
set -euo pipefail
DIST="${1:-binaries/dist}"
missing=0
need(){ if [[ ! -s "$1" ]]; then echo "BLOCKED: missing $1"; missing=1; else echo "OK: $1"; fi; }
need "$DIST/as4-compiler.apk"
need "$DIST/main.1.xyz.xdawnweb.actionscript4.obb"
need "$DIST/as4_dart.apks"
need "$DIST/as4-xdawn-installer.apk"
need "$DIST/julia-android-runtime/manifest.json"
need "$DIST/swc/swc-manifest.json"
if [[ -s "$DIST/swc/swc-manifest.json" ]]; then
  built="$(python3 -c 'import json,sys; print(json.load(open(sys.argv[1])).get("builtCount",0))' "$DIST/swc/swc-manifest.json")"
  if [[ "$built" -lt 1 ]]; then echo "BLOCKED: no real AVM2 library inputs were available to produce SWC"; missing=1; fi
fi
if [[ "$missing" -ne 0 ]]; then
  echo "Release assembly stopped: native Julia runtime, valid SWC library inputs, signed Dart APKS, and a license-gated XAPK installer are required."
  exit 2
fi

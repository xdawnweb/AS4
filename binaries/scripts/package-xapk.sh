#!/usr/bin/env bash
set -euo pipefail
DIST="${1:-binaries/dist}"
"$(dirname "$0")/verify-release-readiness.sh" "$DIST"
STAGING="$DIST/xapk-staging"
mkdir -p "$STAGING"
cp "$DIST/as4-compiler.apk" "$STAGING/compiler.apk"
cp "$DIST/main.1.xyz.xdawnweb.actionscript4.obb" "$STAGING/main.1.xyz.xdawnweb.actionscript4.obb"
cp "$DIST/as4_dart.apks" "$STAGING/as4_dart.apks"
cp "$DIST/as4-xapk-installer.apk" "$STAGING/installer.apk"
cp "$DIST/LICENSE.txt" "$STAGING/LICENSE.txt"
cat > "$STAGING/manifest.json" <<'JSON'
{
  "name": "xdawnas4",
  "package": "xyz.xdawnweb.actionscript4",
  "format": "XAPK",
  "installer": "installer.apk",
  "license": "Apache-2.0",
  "requiresLicenseAcceptance": true,
  "components": ["compiler.apk", "main.1.xyz.xdawnweb.actionscript4.obb", "as4_dart.apks"]
}
JSON
rm -f "$DIST/xdawnas4.xapk"
(cd "$STAGING" && zip -qr ../xdawnas4.xapk .)
unzip -t "$DIST/xdawnas4.xapk"

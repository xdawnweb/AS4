#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "${BASH_SOURCE[0]}")/../../.."

if ! command -v haxe >/dev/null 2>&1; then
    echo "Haxe 4.3.7+ is required to build the HaxeUI workbench." >&2
    exit 1
fi

if ! haxelib list | grep -q '^haxeui-core:'; then
    echo "Install HaxeUI dependencies with: haxelib install haxeui-core && haxelib install haxeui-html5" >&2
    exit 1
fi

if ! haxelib list | grep -q '^haxeui-html5:'; then
    echo "Install the HaxeUI HTML5 backend with: haxelib install haxeui-html5" >&2
    exit 1
fi

mkdir -p ide/theia/plugins/as4-language-client/media
haxe \
    -cp modules/haxe/src \
    -cp libraries/haxe/src \
    -cp frameworks/haxe/src \
    -cp modules/haxe/ui/web \
    -lib haxeui-core \
    -lib haxeui-html5 \
    -main GeometryWorkbench \
    -js ide/theia/plugins/as4-language-client/media/geometry-workbench.js

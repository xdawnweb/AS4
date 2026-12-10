#!/usr/bin/env bash
set -euo pipefail

repo_root="$(cd "$(dirname "${BASH_SOURCE[0]}")/../../.." && pwd)"
plugin_server="$repo_root/ide/theia/plugins/as4-language-client/server"

cd "$repo_root"
"$repo_root/mvnw" --batch-mode --no-transfer-progress -pl language-server/java -am package
mkdir -p "$plugin_server"
cp "$repo_root/language-server/java/target/as4-language-server-0.1.0-SNAPSHOT-all.jar" \
    "$plugin_server/as4-language-server.jar"
cp "$repo_root/compiler/java/target/as4-compiler-0.1.0-SNAPSHOT-all.jar" \
    "$plugin_server/as4-compiler.jar"
bash "$repo_root/ide/theia/scripts/build-fsharp-workspace.sh"

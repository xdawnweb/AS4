#!/usr/bin/env bash
set -euo pipefail

repo_root="$(cd "$(dirname "${BASH_SOURCE[0]}")/../../.." && pwd)"
project="$repo_root/ide/fsharp/As4.Workspace/As4.Workspace.fsproj"
output="$repo_root/ide/theia/plugins/as4-language-client/server/fsharp-workspace"

if ! command -v dotnet >/dev/null 2>&1; then
    echo ".NET 10 SDK is required to build the F# IDE workspace tool." >&2
    exit 1
fi

dotnet publish "$project" --configuration Release --output "$output"

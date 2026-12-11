#!/usr/bin/env bash
set -euo pipefail

repo_root="$(cd "$(dirname "$0")/.." && pwd)"
version="${1:-0.1.0}"
output_dir="${2:-$repo_root/build/packages/frameworks}"
compiler_jar="$repo_root/compiler/java/target/as4-compiler-0.1.0-SNAPSHOT-all.jar"

"$repo_root/mvnw" --batch-mode --no-transfer-progress -pl compiler/java -am package
mkdir -p "$output_dir"
output_dir="$(cd "$output_dir" && pwd)"

while IFS= read -r framework_dir; do
    framework="$(basename "$framework_dir")"
    package_name="as4-framework-$framework"
    output="$output_dir/$package_name-$version.fxpl"
    java -jar "$compiler_jar" package-fxpl \
        "$package_name" "$version" "$framework_dir" "$output"
done < <(find "$repo_root/frameworks" -mindepth 1 -maxdepth 1 -type d -print | sort)

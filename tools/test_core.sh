#!/usr/bin/env bash
# Plain-Java checks for the feature-independent core (no Android, no JUnit).
set -euo pipefail

root="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
out="$(mktemp -d)"
trap 'rm -rf "$out"' EXIT

tests=(CoreCodecTest BotProfileTest EventCatalogTest RuleSetTest BotSpecTest AddBotTest OpeningBookTest BotArchiveTest CoachReviewTextTest OperationEngineTest DexEditTest)
sources=("$root"/src/local/botpatcher/core/*.java)
for test in "${tests[@]}"; do
    sources+=("$root/tests/$test.java")
done

javac -source 8 -target 8 -proc:none -encoding UTF-8 -d "$out" "${sources[@]}"
cd "$root"
for test in "${tests[@]}"; do
    java -cp "$out" "local.botpatcher.core.$test"
done

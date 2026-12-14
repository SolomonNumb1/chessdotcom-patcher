#!/usr/bin/env bash
# Plain-Java checks for the feature-independent core (no Android, no JUnit).
set -euo pipefail

root="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
out="$(mktemp -d)"
trap 'rm -rf "$out"' EXIT

tests=(CoreCodecTest BotProfileTest EventCatalogTest RuleSetTest BotSpecTest AddBotTest OpeningBookTest BotArchiveTest CoachReviewTextTest OperationEngineTest DexEditTest)
app_tests=(BotChoicesTest AdaptiveFeaturesTest BotPatchProfileTest SpeechAssetsTest BotFormValidatorTest SelectorModelTest BotProfileFilesTest FeatureOperationsTest BuildStagingTest ProfileStorageTest ForwardProfileIoTest EditorDraftTest)
app_sources=(BotChoices AdaptiveFeatures BotPatchProfile SpeechAssets BotFormValidator SelectorModel BotProfileFiles FeatureOperations BuildStaging ProfileStorage ForwardProfile EditorDraft)
sources=("$root"/src/local/botpatcher/core/*.java)
for class in "${app_sources[@]}"; do
    sources+=("$root/src/local/botpatcher/$class.java")
done
for test in "${app_tests[@]}"; do
    sources+=("$root/tests/$test.java")
done
for test in "${tests[@]}"; do
    sources+=("$root/tests/$test.java")
done

javac -source 8 -target 8 -proc:none -encoding UTF-8 -d "$out" "${sources[@]}"
cd "$root"
for test in "${tests[@]}"; do
    java -cp "$out" "local.botpatcher.core.$test"
done
for test in "${app_tests[@]}"; do
    java -cp "$out" "local.botpatcher.$test"
done

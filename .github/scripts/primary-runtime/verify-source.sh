#!/usr/bin/env bash
set -euo pipefail

EXPECTED_PRIMARY_BASE="${EXPECTED_PRIMARY_BASE:-c8e78429f89587e11d6eec5a99f6e6b113bda2ec}"
EXPECTED_SOURCE_SHA="${EXPECTED_SOURCE_SHA:-${GITHUB_SHA:-$(git rev-parse HEAD)}}"
ACTUAL_SOURCE_SHA="$(git rev-parse HEAD)"

if [[ "$ACTUAL_SOURCE_SHA" != "$EXPECTED_SOURCE_SHA" ]]; then
  echo "[PRIMARY_SOURCE_GUARD] FAIL expected_source=$EXPECTED_SOURCE_SHA actual_source=$ACTUAL_SOURCE_SHA"
  exit 1
fi

if ! git cat-file -e "$EXPECTED_PRIMARY_BASE^{commit}" 2>/dev/null; then
  echo "[PRIMARY_SOURCE_GUARD] FAIL primary_base_not_fetched=$EXPECTED_PRIMARY_BASE"
  exit 1
fi

MERGE_BASE="$(git merge-base "$EXPECTED_PRIMARY_BASE" "$ACTUAL_SOURCE_SHA")"
if [[ "$MERGE_BASE" != "$EXPECTED_PRIMARY_BASE" ]]; then
  echo "[PRIMARY_SOURCE_GUARD] FAIL expected_exact_primary_ancestor=$EXPECTED_PRIMARY_BASE merge_base=$MERGE_BASE"
  exit 1
fi

ALLOWED=0
while IFS= read -r path; do
  [[ -z "$path" ]] && continue
  case "$path" in
    .github/workflows/runtime-smoke.yml|.github/workflows/full-minecraft-runtime.yml|.github/workflows/mod-compatibility.yml|.github/scripts/primary-runtime/*|src/main/java/com/watermelon0117/aicraft/common/RuntimeSmokeTest.java|BRANCH_STATUS.md)
      ;;
    *)
      echo "[PRIMARY_SOURCE_GUARD] FAIL unowned_path=$path"
      exit 1
      ;;
  esac
  ALLOWED=$((ALLOWED + 1))
done < <(git diff --name-only "$EXPECTED_PRIMARY_BASE...$ACTUAL_SOURCE_SHA")

if [[ "$ALLOWED" -lt 1 ]]; then
  echo "[PRIMARY_SOURCE_GUARD] FAIL no_validation_changes_detected"
  exit 1
fi

echo "[PRIMARY_SOURCE_GUARD] PASS"
echo "[PRIMARY_SOURCE_GUARD] primary_base=$EXPECTED_PRIMARY_BASE"
echo "[PRIMARY_SOURCE_GUARD] source_under_test=$ACTUAL_SOURCE_SHA"
echo "[PRIMARY_SOURCE_GUARD] allowed_changed_paths=$ALLOWED"

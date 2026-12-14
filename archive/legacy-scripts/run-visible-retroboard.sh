#!/usr/bin/env bash
set -Eeuo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
SRC="$ROOT/dante/applications/retroboard/testsuite-retroboard-selenium4/src/test/java/tests/GeneratedTestSuiteFiredTest.java"
[[ -f "$SRC" ]] || { echo "Generated test class not found: $SRC" >&2; exit 2; }
[[ -x "$ROOT/validate-cdp-pilot.sh" ]] || { echo 'Install existing testception_cdp_validation_v1.zip first (validate-cdp-pilot.sh missing)' >&2; exit 2; }
[[ -n "${DISPLAY:-}${WAYLAND_DISPLAY:-}" ]] || { echo 'WARNING: no DISPLAY/WAYLAND_DISPLAY found; GUI Chrome may fail. Use a graphical desktop session.' >&2; }
export TESTCEPTION_HEADLESS=false
export TESTCEPTION_VISUAL_HIGHLIGHT=true
export TESTCEPTION_WAIT_SCALE="${TESTCEPTION_WAIT_SCALE:-3}"
export TESTCEPTION_DANTE_SRC_CODE_FILES_TO_EXCLUDE='i18n:__tests__'
export TESTCEPTION_DANTE_SRC_CODE_FOLDER=app
printf '\nVisible Chrome run: test000 + test004\nWait scale: %s\nDANTE exclusions: %s\n' "$TESTCEPTION_WAIT_SCALE" "$TESTCEPTION_DANTE_SRC_CODE_FILES_TO_EXCLUDE"
printf 'IMPORTANT: two methods are replayed TWICE, once per coverage pass (total 4 Chrome instances).\n'
python3 "$ROOT/scripts/extract_retroboard_steps.py" --source "$SRC" --output "$ROOT/retroboard-test000-test004-actions.txt"
"$ROOT/validate-cdp-pilot.sh" retroboard test000 test004
printf '\nManual step checklist: %s\n' "$ROOT/retroboard-test000-test004-actions.txt"

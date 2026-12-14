#!/usr/bin/env bash
# Run a SINGLE EXISTING Retroboard Selenium method for manual Chrome DevTools comparison.
# No crawler / LLM; Chrome must already be up and Retroboard Docker image ready.
set -Eeuo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
METHOD="${1:-test000}"
[[ "$METHOD" =~ ^test[0-9]{3}$ ]] || { echo 'Expected testNNN';exit 2; }
APP=retroboard
SUITE="$ROOT/dante/applications/retroboard/testsuite-retroboard-selenium4"
[[ -f "$SUITE/src/test/java/tests/GeneratedTestSuiteFiredTest.java" ]] || { echo 'Existing Selenium tests missing';exit 2; }
grep -qE "void[[:space:]]+${METHOD}\(" "$SUITE/src/test/java/tests/GeneratedTestSuiteFiredTest.java" || { echo "Missing $METHOD"; exit 2; }
JAVA17_HOME="${JAVA17_HOME:-/usr/lib/jvm/java-17-openjdk-amd64}"
[[ -x "$JAVA17_HOME/bin/java" ]] || { echo 'Java17 missing';exit 2; }
export JAVA_HOME="$JAVA17_HOME" PATH="$JAVA17_HOME/bin:$PATH"
STAMP="$(date -u +%Y%m%dT%H%M%SZ)"
OUT="$ROOT/experiments/devtools-validation/${STAMP}-retroboard-${METHOD}"
mkdir -p "$OUT"
export TESTCEPTION_APP="$APP"
export TESTCEPTION_APP_URL='http://localhost:4000'
export TESTCEPTION_WAIT_URL='http://localhost:4000/'
export TESTCEPTION_SUITE_DIR="$SUITE"
export TESTCEPTION_TEST_CLASS="tests.GeneratedTestSuiteFiredTest#${METHOD}"
export TESTCEPTION_COVERAGE_DIR="$OUT/coverage-data"
export TESTCEPTION_COVERAGE_TECHNIQUE='devtools-single'
export TESTCEPTION_HEADLESS=true
export TESTCEPTION_BROWSER_RECYCLE_EVERY=1
export TESTCEPTION_DUMP_RAW_CDP=true
export TESTCEPTION_RUN_POSTPROCESS=true
export TESTCEPTION_DANTE_INCLUDE_REGEX='^http://localhost:4000/(?:.*/)?app\.0\.10\.0\.js(?:\?.*)?$'
export TESTCEPTION_RAW_INCLUDE_REGEX='^http://localhost:4000/.*\.js(?:\?.*)?$'
export TESTCEPTION_SOURCEMAP_URL='http://localhost:4000/assets/app.0.10.0.js.map'
export TESTCEPTION_MAIN_SCRIPT_REGEX='(?:^|/)app\.0\.10\.0\.js(?:\?.*)?$'
export TESTCEPTION_APP_SOURCE_INCLUDE_REGEX='(?:^|/)app/'
export TESTCEPTION_APP_SOURCE_EXCLUDE_REGEX='(?:^|/)(?:node_modules|vendor|webpack)(?:/|$)'
export TESTCEPTION_DANTE_SRC_CODE_FOLDER='app'
export TESTCEPTION_DANTE_SRC_CODE_FILES_TO_EXCLUDE='i18n:__tests__'
export TESTCEPTION_DANTE_EMPTY_EXCLUSION_BEHAVIOR=java
export TESTCEPTION_LOG_DIR="$OUT/pass-logs"
export TESTCEPTION_RESET_COMMAND="${TESTCEPTION_RESET_COMMAND:-$SUITE/scripts/reset-testception-app.sh}"
[[ -f "$TESTCEPTION_RESET_COMMAND" ]] || { echo "Reset script missing: $TESTCEPTION_RESET_COMMAND";exit 2; }
printf 'Existing test: %s\nOutput: %s\nReset: %s\n' "$METHOD" "$OUT" "$TESTCEPTION_RESET_COMMAND"
(
  cd "$SUITE"
  ./scripts/run-three-coverage.sh
) 2>&1 | tee "$OUT/run.log"
mkdir -p "$OUT/assets"
curl -fsSL 'http://localhost:4000/assets/app.0.10.0.js' -o "$OUT/assets/app.0.10.0.js"
curl -fsSL 'http://localhost:4000/assets/app.0.10.0.js.map' -o "$OUT/assets/app.0.10.0.js.map"
sha256sum "$OUT/assets/"* > "$OUT/assets.sha256"
python3 "$ROOT/scripts/independent_sourcemap_audit.py" \
 --script "$OUT/assets/app.0.10.0.js" --map "$OUT/assets/app.0.10.0.js.map" \
 --suite "$OUT/coverage-data/retroboard/devtools-single/modern-raw-run/suite-coverage.json" \
 --report "$OUT/coverage-data/retroboard/devtools-single/modern-application-coverage.json" \
 --output "$OUT/independent-sourcemap-audit.json"
printf '\nSUCCESS: %s\n' "$OUT"
printf 'Next: manually export Chrome DevTools Coverage JSON from a fresh browser and compare:\n'
printf 'python3 scripts/compare_devtools_raw.py ~/Downloads/Coverage-....json "%s/coverage-data/retroboard/devtools-single/modern-raw-run/suite-coverage.json" --url-contains app.0.10.0.js --output "%s/devtools-comparison.json"\n' "$OUT" "$OUT"

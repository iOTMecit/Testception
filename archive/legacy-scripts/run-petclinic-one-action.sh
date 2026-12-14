#!/usr/bin/env bash
# Visible one-interaction Petclinic coverage pilot. Requires existing generated suite.
set -Eeuo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
SUITE="$ROOT/dante/applications/petclinic/testsuite-petclinic-selenium4"
SOURCE="$SUITE/src/test/java/tests/GeneratedTestSuiteFiredTest.java"
[[ -f "$SOURCE" ]] || { echo "ERROR: Missing $SOURCE" >&2; exit 2; }
[[ -x "$SUITE/scripts/run-three-coverage.sh" ]] || { echo "ERROR: Missing suite runner" >&2; exit 2; }
[[ -z "${DISPLAY:-}${WAYLAND_DISPLAY:-}" ]] && echo 'WARNING: Chrome GUI needs an active graphical desktop session.'
JAVA17_HOME="${JAVA17_HOME:-/usr/lib/jvm/java-17-openjdk-amd64}"
[[ -x "$JAVA17_HOME/bin/javac" ]] || { echo "ERROR: Java17 not found: $JAVA17_HOME" >&2; exit 2; }
export JAVA_HOME="$JAVA17_HOME" PATH="$JAVA17_HOME/bin:$PATH"
RESET="${TESTCEPTION_RESET_COMMAND:-}"
if [[ -z "$RESET" ]]; then
    if [[ -x "$SUITE/scripts/reset-petclinic.sh" ]]; then
        RESET="$SUITE/scripts/reset-petclinic.sh"
    elif [[ -x "$SUITE/scripts/reset-testception-app.sh" ]]; then
        RESET="$SUITE/scripts/reset-testception-app.sh"
    else
        echo "ERROR: No Petclinic reset script found. Set TESTCEPTION_RESET_COMMAND manually." >&2
        exit 2
    fi
fi
RUN_ID="$(date -u +%Y%m%dT%H%M%SZ)"
OUT="$ROOT/experiments/petclinic-one-action/${RUN_ID}"
mkdir -p "$OUT/source" "$OUT/pass-logs"
BACKUP="$OUT/source/GeneratedTestSuiteFiredTest.original.java"
cp -p "$SOURCE" "$BACKUP"
ORIGINAL_SHA="$(sha256sum "$SOURCE" | awk '{print $1}')"
restore_source() {
    local rc=$?
    # Restore on completion, Ctrl+C, and errors. Preserve exact original bytes and metadata.
    if [[ -f "$BACKUP" ]]; then cp -p "$BACKUP" "$SOURCE"; fi
    echo "SOURCE_RESTORED: $SOURCE (original SHA-256 $ORIGINAL_SHA)"
    if [[ "$rc" -ne 0 ]]; then echo "RUN_FAILED: exit $rc; see $OUT/run.log" >&2; fi
}
trap restore_source EXIT
python3 "$ROOT/scripts/inject_petclinic_one_action.py" --source "$SOURCE"
cp -p "$SOURCE" "$OUT/source/GeneratedTestSuiteFiredTest.pilot.java"
export TESTCEPTION_APP=petclinic
export TESTCEPTION_APP_URL="${TESTCEPTION_APP_URL:-http://localhost:3000}"
export TESTCEPTION_WAIT_URL="${TESTCEPTION_WAIT_URL:-http://localhost:3000/}"
export TESTCEPTION_SUITE_DIR="$SUITE"
export TESTCEPTION_TEST_CLASS='tests.GeneratedTestSuiteFiredTest#test998'
export TESTCEPTION_COVERAGE_DIR="$OUT/coverage-data"
export TESTCEPTION_COVERAGE_TECHNIQUE='one-action'
export TESTCEPTION_HEADLESS=false
export TESTCEPTION_BROWSER_RECYCLE_EVERY=1
export TESTCEPTION_DUMP_RAW_CDP=true
export TESTCEPTION_RUN_POSTPROCESS=true
export TESTCEPTION_VISUAL_HIGHLIGHT=false
export TESTCEPTION_WAIT_SCALE=1
export TESTCEPTION_LOG_DIR="$OUT/pass-logs"
export TESTCEPTION_DANTE_INCLUDE_REGEX="^http://localhost:3000/(?:.*/)?main\\.js(?:\\?.*)?$"
export TESTCEPTION_RAW_INCLUDE_REGEX="^http://localhost:3000/.*\\.js(?:\\?.*)?$"
export TESTCEPTION_SOURCEMAP_URL="${TESTCEPTION_SOURCEMAP_URL:-http://localhost:3000/main.js.map}"
export TESTCEPTION_MAIN_SCRIPT_REGEX='(?:^|/)main\.js(?:\?.*)?$'
export TESTCEPTION_APP_SOURCE_INCLUDE_REGEX='(?:^|/)(?:src|app)/'
export TESTCEPTION_APP_SOURCE_EXCLUDE_REGEX='(?:^|/)(?:node_modules|vendor|webpack)(?:/|$)'
export TESTCEPTION_DANTE_SRC_CODE_FOLDER=src
export TESTCEPTION_RESET_COMMAND="$RESET"
export PETCLINIC_PILOT_OUT="$OUT"
printf '\nOne interaction: click Owners. Postcondition: All visible.\n'
printf 'Chrome visible: true. The action is run twice (DANTE and MODERN_RAW).\n'
printf 'Application reset before EACH coverage pass: %s\n' "$RESET"
printf 'Output: %s\n' "$OUT"
printf 'Will restore the ORIGINAL generated Java class at EXIT.\n\n'
python3 - <<'PY'
import json,os,platform,subprocess,hashlib
from pathlib import Path
out=Path(os.environ['PETCLINIC_PILOT_OUT'])
def sha(p):return hashlib.sha256(Path(p).read_bytes()).hexdigest()
manifest={'pilot':'petclinic-single-Owners-click','one_business_action':'click Owners','url':os.environ['TESTCEPTION_APP_URL'],
    'test_method':'tests.GeneratedTestSuiteFiredTest#test998',
    'two_passes':['dante-compatible','modern-raw'],
    'reset_script':os.environ['TESTCEPTION_RESET_COMMAND'],
    'reset_script_sha256':sha(os.environ['TESTCEPTION_RESET_COMMAND']),
    'original_java_sha256':sha(out/'source/GeneratedTestSuiteFiredTest.original.java'),
    'pilot_java_sha256':sha(out/'source/GeneratedTestSuiteFiredTest.pilot.java'),
    'note':'Only the Modern/raw pass is compared with DevTools; use same reset & collection window.'}
(out/'manifest.json').write_text(json.dumps(manifest,indent=2)+'\n')
PY
(
  cd "$SUITE"
  ./scripts/run-three-coverage.sh
) 2>&1 | tee "$OUT/run.log"
if ! grep -q 'PETCLINIC_ONE_ACTION_POSTCONDITION: PASS' "$OUT/pass-logs/modern-raw.log"; then
  echo 'ERROR: One-action postcondition missing from Modern/raw pass log.' >&2
  exit 1
fi
if grep -q 'STEP_SKIPPED:' "$OUT/pass-logs/modern-raw.log"; then
  echo 'ERROR: Skipped steps found in Modern/raw pass.' >&2
  exit 1
fi
COV="$OUT/coverage-data/petclinic/one-action/modern-raw-run/suite-coverage.json"
[[ -f "$COV" ]] || { echo "ERROR: Missing $COV" >&2; exit 1; }
mkdir -p "$OUT/assets"
curl --fail --silent --show-error "$TESTCEPTION_APP_URL/main.js" -o "$OUT/assets/main.js" || echo 'WARNING: main.js not found; manual script identity must be verified separately.'
curl --fail --silent --show-error "$TESTCEPTION_SOURCEMAP_URL" -o "$OUT/assets/main.js.map" || echo 'WARNING: main.js.map not found; Modern Application line coverage may be unavailable.'
find "$OUT/assets" -type f -exec sha256sum '{}' \; > "$OUT/assets.sha256"
python3 - "$COV" <<'PY'
import json,sys
r=json.load(open(sys.argv[1]));print('\nSELENIUM MODERN_RAW coverage:')
for x in r.get('scripts',[]):
 print(f"  {x.get('url')}: {x.get('coveredBytes')} / {x.get('knownBytes')} ({x.get('coveragePercent'):.4f}%)")
print(f"Suite: {r.get('coveredBytes')} / {r.get('knownBytes')} ({r.get('coveragePercent')}%)")
PY
printf '\nSUCCESS: %s\n' "$OUT"
printf 'Next: manual DevTools export for ONE Owners click, then ZIP this directory plus the DevTools JSON.\n'

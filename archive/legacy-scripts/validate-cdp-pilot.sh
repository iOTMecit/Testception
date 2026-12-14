#!/usr/bin/env bash
# Reuse an EXISTING generated Selenium4 suite. No Crawljax, no LLM calls.
set -Eeuo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
APP="${1:-retroboard}"
METHOD_A="${2:-test000}"
METHOD_B="${3:-test001}"
case "$APP" in retroboard|petclinic) ;; *) echo "Supported pilot apps: retroboard, petclinic" >&2; exit 2;; esac
for method in "$METHOD_A" "$METHOD_B"; do
  [[ "$method" =~ ^test[0-9]{3}$ ]] || { echo "Invalid test method: $method" >&2; exit 2; }
done
[[ "$METHOD_A" != "$METHOD_B" ]] || { echo "Choose two DIFFERENT test methods" >&2; exit 2; }
SUITE="$ROOT/dante/applications/$APP/testsuite-$APP-selenium4"
CLASS_SRC="$SUITE/src/test/java/tests/GeneratedTestSuiteFiredTest.java"
COLLECTOR="$SUITE/src/test/java/coverage/Selenium4JsCoverage.java"
[[ -f "$CLASS_SRC" && -f "$COLLECTOR" ]] || { echo "Generated Selenium4 suite or collector missing: $SUITE" >&2; exit 2; }
for method in "$METHOD_A" "$METHOD_B"; do
  grep -qE "void[[:space:]]+${method}\(" "$CLASS_SRC" || { echo "Method $method missing in $CLASS_SRC" >&2; exit 2; }
done
[[ -x "$SUITE/scripts/run-three-coverage.sh" ]] || { echo "run-three-coverage.sh missing" >&2; exit 2; }
grep -q 'TESTCEPTION_DUMP_RAW_CDP' "$COLLECTOR" || { echo "Collector lacks TESTCEPTION_DUMP_RAW_CDP support. Do not apply an unreviewed patch." >&2; exit 2; }
JAVA17_HOME="${JAVA17_HOME:-/usr/lib/jvm/java-17-openjdk-amd64}"
[[ -x "$JAVA17_HOME/bin/javac" ]] || { echo "Java 17 not found: $JAVA17_HOME" >&2; exit 2; }
export JAVA_HOME="$JAVA17_HOME" PATH="$JAVA17_HOME/bin:$PATH"
STAMP="$(date -u +%Y%m%dT%H%M%SZ)"
OUT="$ROOT/experiments/cdp-validation/${STAMP}-${APP}-${METHOD_A}-${METHOD_B}"
mkdir -p "$OUT"
case "$APP" in
 retroboard)
  DEFAULT_URL='http://localhost:4000'
  DEFAULT_MAP='http://localhost:4000/assets/app.0.10.0.js.map'
  DEFAULT_MAIN='(?:^|/)app\.0\.10\.0\.js(?:\?.*)?$'
  DEFAULT_DANTE='^http://localhost:4000/(?:.*/)?app\.0\.10\.0\.js(?:\?.*)?$'
  DEFAULT_RAW='^http://localhost:4000/.*\.js(?:\?.*)?$'
  DEFAULT_SRC='(?:^|/)app/'
  DEFAULT_ROOT='app'
  ;;
 petclinic)
  DEFAULT_URL='http://localhost:3000'
  DEFAULT_MAP='http://localhost:3000/main.js.map'
  DEFAULT_MAIN='(?:^|/)main\.js(?:\?.*)?$'
  DEFAULT_DANTE='^http://localhost:3000/(?:.*/)?main\.js(?:\?.*)?$'
  DEFAULT_RAW='^http://localhost:3000/.*\.js(?:\?.*)?$'
  DEFAULT_SRC='(?:^|/)(?:src|app)/'
  DEFAULT_ROOT='src'
  ;;
esac
export TESTCEPTION_APP="$APP"
export TESTCEPTION_APP_URL="${TESTCEPTION_APP_URL:-$DEFAULT_URL}"
export TESTCEPTION_WAIT_URL="${TESTCEPTION_WAIT_URL:-${TESTCEPTION_APP_URL%/}/}"
export TESTCEPTION_SUITE_DIR="$SUITE"
export TESTCEPTION_COVERAGE_DIR="$OUT/coverage-data"
export TESTCEPTION_COVERAGE_TECHNIQUE='cdp-validation'
export TESTCEPTION_TEST_CLASS="tests.GeneratedTestSuiteFiredTest#${METHOD_A}+${METHOD_B}"
export TESTCEPTION_HEADLESS="${TESTCEPTION_HEADLESS:-true}"
export TESTCEPTION_BROWSER_RECYCLE_EVERY=1
export TESTCEPTION_DUMP_RAW_CDP=true
export TESTCEPTION_RUN_POSTPROCESS="${TESTCEPTION_RUN_POSTPROCESS:-true}"
export TESTCEPTION_SOURCEMAP_URL="${TESTCEPTION_SOURCEMAP_URL:-$DEFAULT_MAP}"
export TESTCEPTION_MAIN_SCRIPT_REGEX="${TESTCEPTION_MAIN_SCRIPT_REGEX:-$DEFAULT_MAIN}"
export TESTCEPTION_DANTE_INCLUDE_REGEX="${TESTCEPTION_DANTE_INCLUDE_REGEX:-$DEFAULT_DANTE}"
export TESTCEPTION_RAW_INCLUDE_REGEX="${TESTCEPTION_RAW_INCLUDE_REGEX:-$DEFAULT_RAW}"
export TESTCEPTION_APP_SOURCE_INCLUDE_REGEX="${TESTCEPTION_APP_SOURCE_INCLUDE_REGEX:-$DEFAULT_SRC}"
export TESTCEPTION_APP_SOURCE_EXCLUDE_REGEX="${TESTCEPTION_APP_SOURCE_EXCLUDE_REGEX:-(?:^|/)(?:node_modules|vendor|webpack)(?:/|$)}"
export TESTCEPTION_DANTE_SRC_CODE_FOLDER="${TESTCEPTION_DANTE_SRC_CODE_FOLDER:-$DEFAULT_ROOT}"
export TESTCEPTION_DANTE_SRC_CODE_FILES_TO_EXCLUDE="${TESTCEPTION_DANTE_SRC_CODE_FILES_TO_EXCLUDE:-}"
export TESTCEPTION_DANTE_EMPTY_EXCLUSION_BEHAVIOR="${TESTCEPTION_DANTE_EMPTY_EXCLUSION_BEHAVIOR:-java}"
export TESTCEPTION_LOG_DIR="$OUT/pass-logs"
export TESTCEPTION_VISUAL_HIGHLIGHT="${TESTCEPTION_VISUAL_HIGHLIGHT:-false}"
export TESTCEPTION_WAIT_SCALE="${TESTCEPTION_WAIT_SCALE:-1.0}"
if [[ -z "${TESTCEPTION_RESET_COMMAND:-}" ]]; then
 if [[ "$APP" == "petclinic" && -x "$SUITE/scripts/reset-petclinic.sh" ]]; then
  export TESTCEPTION_RESET_COMMAND="$SUITE/scripts/reset-petclinic.sh"
 elif [[ -x "$SUITE/scripts/reset-$APP.sh" ]]; then
  export TESTCEPTION_RESET_COMMAND="$SUITE/scripts/reset-$APP.sh"
 elif [[ -x "$SUITE/scripts/reset-testception-app.sh" ]]; then
  export TESTCEPTION_RESET_COMMAND="$SUITE/scripts/reset-testception-app.sh"
 fi
fi
[[ -n "${TESTCEPTION_RESET_COMMAND:-}" ]] || {
 echo "No reset script found. Set TESTCEPTION_RESET_COMMAND to the SAME reset command used in your full run." >&2
 exit 2
}
# Do not store secrets; record exact files, browser and reset script fingerprint.
export CDP_VALIDATION_OUT="$OUT" CDP_VALIDATION_ROOT="$ROOT" CDP_VALIDATION_COLLECTOR="$COLLECTOR" CDP_VALIDATION_CLASS_SRC="$CLASS_SRC"
python3 - <<'PY'
import hashlib,json,os,platform,subprocess
from pathlib import Path
def sha(p):
 try:
  x=Path(p);return hashlib.sha256(x.read_bytes()).hexdigest() if x.is_file() else None
 except Exception:return None
def cmd(*args):
 try:return subprocess.check_output(args,stderr=subprocess.STDOUT,text=True,timeout=8).strip()[:500]
 except Exception:return None
root=Path(os.environ['CDP_VALIDATION_ROOT']);out=Path(os.environ['CDP_VALIDATION_OUT'])
reset=os.environ['TESTCEPTION_RESET_COMMAND']
data={'status':'STARTED','app':os.environ['TESTCEPTION_APP'],'tests':os.environ['TESTCEPTION_TEST_CLASS'],
 'mode':'reuse_existing_generated_suite_no_crawl_no_llm','git_commit':cmd('git','-C',str(root),'rev-parse','HEAD'),
 'git_status_short':cmd('git','-C',str(root),'status','--short','--untracked-files=no'),
 'chrome':cmd('google-chrome','--version') or cmd('chromium','--version'),
 'java':cmd('java','-version'), 'host':platform.platform(),
 'collector_sha256':sha(os.environ['CDP_VALIDATION_COLLECTOR']),
 'generated_suite_sha256':sha(os.environ['CDP_VALIDATION_CLASS_SRC']),
 'reset_command':reset, 'reset_sha256':sha(reset),
 'crawl_result_sha256':sha(root/'dante'/'applications'/os.environ['TESTCEPTION_APP']/'localhost'/'crawl-with-inputs'/'result.json'),
 'browser_recycle_every':1, 'dump_raw_cdp':True,
 'coverage_passes':['dante-compatible','modern-raw'],
 'coverage_profile':{x:os.environ.get(x) for x in ['TESTCEPTION_APP_URL','TESTCEPTION_DANTE_INCLUDE_REGEX','TESTCEPTION_RAW_INCLUDE_REGEX','TESTCEPTION_SOURCEMAP_URL','TESTCEPTION_MAIN_SCRIPT_REGEX','TESTCEPTION_APP_SOURCE_INCLUDE_REGEX','TESTCEPTION_APP_SOURCE_EXCLUDE_REGEX','TESTCEPTION_DANTE_SRC_CODE_FOLDER','TESTCEPTION_WAIT_SCALE']}}
(out/'pilot-manifest.json').write_text(json.dumps(data,indent=2)+'\n')
PY
printf '\nCDP validation output: %s\n' "$OUT"
printf 'Methods: %s + %s (two sessions, two coverage passes)\n' "$METHOD_A" "$METHOD_B"
printf 'Reset: %s\n' "$TESTCEPTION_RESET_COMMAND"
printf 'No Crawljax or LLM generation will run.\n\n'
set +e
(
 cd "$SUITE"
 ./scripts/run-three-coverage.sh
) 2>&1 | tee "$OUT/run.log"
RUN_STATUS=${PIPESTATUS[0]}
set -e
export CDP_VALIDATION_RUN_STATUS="$RUN_STATUS"
python3 - <<'PY'
import json,os
from pathlib import Path
p=Path(os.environ['CDP_VALIDATION_OUT'])/'pilot-manifest.json'
d=json.loads(p.read_text());d['runner_exit_code']=int(os.environ['CDP_VALIDATION_RUN_STATUS']);d['status']='RUN_COMPLETE' if d['runner_exit_code']==0 else 'RUN_FAILED';p.write_text(json.dumps(d,indent=2)+'\n')
PY
if (( RUN_STATUS != 0 )); then
 echo "Coverage run FAILED. Inspect $OUT/run.log" >&2
 exit "$RUN_STATUS"
fi
REPORT_DIR="$OUT/reports";mkdir -p "$REPORT_DIR"
python3 "$ROOT/scripts/verify_raw_cdp_union.py" \
 --modern-dir "$OUT/coverage-data/$APP/cdp-validation/modern-raw-run" \
 --output "$REPORT_DIR/raw-cdp-session-parity.json" \
 --log "$OUT/run.log"
echo
echo "Reports: $REPORT_DIR"
echo "Coverage artifacts: $OUT/coverage-data/$APP/cdp-validation"
echo "For review, zip ONLY this timestamped directory (inspect logs for sensitive data first)."

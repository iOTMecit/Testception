#!/usr/bin/env bash
set -Eeuo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
APP="petclinic"
RLM_DIR="$ROOT_DIR/Testception/rlm_project"
VENV="$RLM_DIR/.venv-selenium4"
REQUIREMENTS="$ROOT_DIR/requirements.txt"
DANTE_DIR="$ROOT_DIR/dante"
CRAWL_DIR="$DANTE_DIR/applications/$APP/localhost/crawl-with-inputs"
LEGACY_DIR="$DANTE_DIR/applications/$APP/testsuite-$APP/src/main/java/tests"
LEGACY_GENERATED="$LEGACY_DIR/GeneratedTestSuiteFired.java"
LEGACY_COVERAGE_GENERATED="$LEGACY_DIR/GeneratedTestSuiteFiredCoverage.java"
SELENIUM_SUITE="$DANTE_DIR/applications/$APP/testsuite-$APP-selenium4"
SELENIUM_TEST="$SELENIUM_SUITE/src/test/java/tests/GeneratedTestSuiteFiredTest.java"
BRIDGE_SCRIPT="$ROOT_DIR/scripts/prepare-selenium4-suite.py"
MAIN_RUNNER="$ROOT_DIR/run-testception.sh"
LIVE_COVERAGE="$ROOT_DIR/coverage-results/$APP/selenium4-three-metrics"

STAMP="$(date +%Y%m%d-%H%M%S)"
EXPERIMENT_ROOT="$ROOT_DIR/experiments/$APP/llm-comparison/$STAMP"
RUNS_DIR="$EXPERIMENT_ROOT/runs"
BACKUP_DIR="$EXPERIMENT_ROOT/workspace-backup"
RESULTS_TSV="$EXPERIMENT_ROOT/comparison.tsv"
RESULTS_CSV="$EXPERIMENT_ROOT/comparison.csv"
RESULTS_MD="$EXPERIMENT_ROOT/comparison.md"

ITERATIONS="${TESTCEPTION_STATE_ITERATIONS:-20}"
MAX_DEPTH="${TESTCEPTION_MAX_DEPTH:-0}"
WORKER_TOKENS="${TESTCEPTION_WORKER_MAX_TOKENS:-2200}"
HEADLESS="${TESTCEPTION_COMPARISON_HEADLESS:-true}"

MODELS=(
  "GPT-4o-mini|openrouter/openai/gpt-4o-mini|gpt-4o-mini"
  "Gemini 2.5 Flash|openrouter/google/gemini-2.5-flash|gemini-2.5-flash"
  "Claude Haiku 4.5|openrouter/anthropic/claude-haiku-4.5|claude-haiku-4.5"
  "DeepSeek V3.2|openrouter/deepseek/deepseek-v3.2|deepseek-v3.2"
)

step(){ echo; echo "======================================================================"; echo " $1"; echo "======================================================================"; }
fail(){ echo "ERROR: $*" >&2; exit 1; }
fmt(){ local t="${1:-0}"; printf "%02d:%02d:%02d" $((t/3600)) $(((t%3600)/60)) $((t%60)); }
count_tests(){ [[ -f "$1" ]] && grep -Ec 'public void test[0-9]{3}\(' "$1" || echo 0; }

crawl_digest(){
python3 - "$CRAWL_DIR" <<'PY'
from pathlib import Path
import hashlib, sys
root=Path(sys.argv[1]).resolve(); files=[]
r=root/'result.json'
if r.is_file(): files.append(r)
d=root/'doms'
if d.is_dir(): files += [p for p in d.rglob('*') if p.is_file()]
h=hashlib.sha256()
for p in sorted(files, key=lambda x:str(x.relative_to(root))):
    h.update(str(p.relative_to(root)).encode()); h.update(b'\0')
    with p.open('rb') as f:
        for chunk in iter(lambda:f.read(1024*1024), b''): h.update(chunk)
    h.update(b'\0')
print(h.hexdigest())
PY
}

metric(){
python3 - "$1" "$2" <<'PY'
from pathlib import Path
import re,sys
p=Path(sys.argv[1]); key=sys.argv[2]
if not p.is_file(): print('NA'); raise SystemExit
text=p.read_text(errors='replace')
pat={
'dante':r'DANTE-compatible coverage\s*\|\s*\*\*([0-9.]+)%',
'modern':r'Modern application coverage\s*\|\s*\*\*([0-9.]+)%',
'raw':r'Raw bundle coverage\s*\|\s*\*\*([0-9.]+)%'}[key]
m=re.search(pat,text,re.I); print(m.group(1) if m else 'NA')
PY
}

step_skipped(){ local v; v="$(grep -oE 'step_skipped=[0-9]+' "$1" 2>/dev/null | tail -1 | cut -d= -f2 || true)"; echo "${v:-NA}"; }
exec_time(){ local v; v="$(grep -E 'Generated test execution[[:space:]]*:' "$1" 2>/dev/null | tail -1 | sed -E 's/^.*:[[:space:]]*//' || true)"; echo "${v:-NA}"; }

restore_workspace(){
  set +e
  [[ -f "$BACKUP_DIR/GeneratedTestSuiteFired.java" ]] && cp -f "$BACKUP_DIR/GeneratedTestSuiteFired.java" "$LEGACY_GENERATED"
  [[ -f "$BACKUP_DIR/GeneratedTestSuiteFiredCoverage.java" ]] && cp -f "$BACKUP_DIR/GeneratedTestSuiteFiredCoverage.java" "$LEGACY_COVERAGE_GENERATED"
  [[ -f "$BACKUP_DIR/GeneratedTestSuiteFiredTest.java" ]] && cp -f "$BACKUP_DIR/GeneratedTestSuiteFiredTest.java" "$SELENIUM_TEST"
  set -e
}

write_reports(){
python3 - "$RESULTS_TSV" "$RESULTS_CSV" "$RESULTS_MD" <<'PY'
from pathlib import Path
import csv,sys
src,csvp,mdp=map(Path,sys.argv[1:4])
rows=list(csv.reader(src.open(encoding='utf-8'),delimiter='\t'))
with csvp.open('w',newline='',encoding='utf-8') as f: csv.writer(f).writerows(rows)
lines=['# Petclinic LLM Comparison','', '| '+' | '.join(rows[0])+' |','|'+'|'.join(['---']*len(rows[0]))+'|']
for r in rows[1:]: lines.append('| '+' | '.join(r)+' |')
mdp.write_text('\n'.join(lines)+'\n',encoding='utf-8')
PY
}

step "Checking prerequisites"
[[ -f "$CRAWL_DIR/result.json" ]] || fail "result.json not found: $CRAWL_DIR/result.json"
[[ -d "$CRAWL_DIR/doms" ]] || fail "DOM directory not found: $CRAWL_DIR/doms"
[[ -f "$RLM_DIR/mentor_orchestrator.py" ]] || fail "mentor_orchestrator.py missing"
[[ -f "$BRIDGE_SCRIPT" ]] || fail "prepare-selenium4-suite.py missing"
[[ -x "$MAIN_RUNNER" ]] || fail "run-testception.sh missing/not executable"
[[ -f "$REQUIREMENTS" ]] || fail "requirements.txt missing"
command -v docker >/dev/null || fail "Docker is not installed"
docker info >/dev/null 2>&1 || fail "Docker daemon is not running"

if [[ -z "${OPENROUTER_API_KEY:-}" ]]; then
  read -rsp "OpenRouter API Key: " OPENROUTER_API_KEY; echo; export OPENROUTER_API_KEY
fi

mkdir -p "$RUNS_DIR" "$BACKUP_DIR"
[[ -f "$LEGACY_GENERATED" ]] && cp -f "$LEGACY_GENERATED" "$BACKUP_DIR/GeneratedTestSuiteFired.java"
[[ -f "$LEGACY_COVERAGE_GENERATED" ]] && cp -f "$LEGACY_COVERAGE_GENERATED" "$BACKUP_DIR/GeneratedTestSuiteFiredCoverage.java"
[[ -f "$SELENIUM_TEST" ]] && cp -f "$SELENIUM_TEST" "$BACKUP_DIR/GeneratedTestSuiteFiredTest.java"
trap restore_workspace EXIT

CANONICAL_DIGEST="$(crawl_digest)"
printf '%s\n' "$CANONICAL_DIGEST" > "$EXPERIMENT_ROOT/canonical-crawl.sha256"
cat > "$EXPERIMENT_ROOT/experiment-config.txt" <<CFG
application=$APP
created_at=$(date -Iseconds)
canonical_crawl=$CRAWL_DIR
canonical_crawl_sha256=$CANONICAL_DIGEST
state_iterations=$ITERATIONS
max_depth=$MAX_DEPTH
worker_max_tokens=$WORKER_TOKENS
headless=$HEADLESS
CFG

echo "Canonical crawl SHA256: $CANONICAL_DIGEST"
echo "Results: $EXPERIMENT_ROOT"

step "Preparing Python RLM environment"
[[ -d "$VENV" ]] || python3 -m venv "$VENV"
# shellcheck disable=SC1091
source "$VENV/bin/activate"
python -m pip install --disable-pip-version-check -r "$REQUIREMENTS"

export TESTCEPTION_STATE_ITERATIONS="$ITERATIONS"
export TESTCEPTION_MAX_DEPTH="$MAX_DEPTH"
export TESTCEPTION_WORKER_MAX_TOKENS="$WORKER_TOKENS"
export TESTCEPTION_POSTPROCESS="always"

printf 'Model\tStatus\tGenerated Tests\tDANTE-compatible (%)\tModern Application (%)\tRaw Bundle (%)\tSTEP_SKIPPED\tLLM Time\tExecution Time\n' > "$RESULTS_TSV"

n=0; total="${#MODELS[@]}"
for spec in "${MODELS[@]}"; do
  n=$((n+1)); IFS='|' read -r LABEL MODEL_ID SAFE <<< "$spec"
  RUN_DIR="$RUNS_DIR/$SAFE"; mkdir -p "$RUN_DIR"
  step "[$n/$total] $LABEL"
  echo "Model: $MODEL_ID"

  [[ "$(crawl_digest)" == "$CANONICAL_DIGEST" ]] || fail "Canonical crawl changed before $LABEL"
  export TESTCEPTION_LLM_MODEL="$MODEL_ID"

  llm_start="$(date +%s)"
  set +e
  (cd "$RLM_DIR" && python mentor_orchestrator.py "$APP") 2>&1 | tee "$RUN_DIR/mentor.log"
  llm_rc=${PIPESTATUS[0]}
  set -e
  llm_time="$(fmt $(( $(date +%s)-llm_start )))"

  if [[ "$llm_rc" -ne 0 ]]; then
    printf '%s\tLLM_FAILED\tNA\tNA\tNA\tNA\tNA\t%s\tNA\n' "$LABEL" "$llm_time" >> "$RESULTS_TSV"; continue
  fi

  tests="$(count_tests "$LEGACY_GENERATED")"
  if [[ "$tests" -le 0 ]]; then
    printf '%s\tZERO_TESTS\t0\tNA\tNA\tNA\tNA\t%s\tNA\n' "$LABEL" "$llm_time" >> "$RESULTS_TSV"; continue
  fi
  cp -f "$LEGACY_GENERATED" "$RUN_DIR/GeneratedTestSuiteFired.java"
  [[ -f "$LEGACY_COVERAGE_GENERATED" ]] && cp -f "$LEGACY_COVERAGE_GENERATED" "$RUN_DIR/GeneratedTestSuiteFiredCoverage.java"

  set +e
  python "$BRIDGE_SCRIPT" "$LEGACY_GENERATED" "$SELENIUM_SUITE" 2>&1 | tee "$RUN_DIR/bridge.log"
  bridge_rc=${PIPESTATUS[0]}
  set -e
  if [[ "$bridge_rc" -ne 0 || ! -f "$SELENIUM_TEST" ]]; then
    printf '%s\tBRIDGE_FAILED\t%s\tNA\tNA\tNA\tNA\t%s\tNA\n' "$LABEL" "$tests" "$llm_time" >> "$RESULTS_TSV"; continue
  fi

  selenium_tests="$(count_tests "$SELENIUM_TEST")"
  if [[ "$selenium_tests" != "$tests" ]]; then
    printf '%s\tCOUNT_MISMATCH\t%s\tNA\tNA\tNA\tNA\t%s\tNA\n' "$LABEL" "$selenium_tests" "$llm_time" >> "$RESULTS_TSV"; continue
  fi
  cp -f "$SELENIUM_TEST" "$RUN_DIR/GeneratedTestSuiteFiredTest.before-coverage.java"

  rm -rf "$LIVE_COVERAGE"
  args=("$APP" --coverage --fast --progress)
  [[ "$HEADLESS" == "true" ]] && args+=(--headless) || args+=(--headed)

  set +e
  (cd "$ROOT_DIR" && "$MAIN_RUNNER" "${args[@]}") 2>&1 | tee "$RUN_DIR/coverage-runner.log"
  cov_rc=${PIPESTATUS[0]}
  set -e

  [[ -f "$SELENIUM_TEST" ]] && cp -f "$SELENIUM_TEST" "$RUN_DIR/GeneratedTestSuiteFiredTest.executed.java"
  if [[ -d "$LIVE_COVERAGE" ]]; then rm -rf "$RUN_DIR/coverage"; cp -a "$LIVE_COVERAGE" "$RUN_DIR/coverage"; fi

  summary="$RUN_DIR/coverage/coverage-summary.md"
  skips="$(step_skipped "$RUN_DIR/coverage-runner.log")"
  etime="$(exec_time "$RUN_DIR/coverage-runner.log")"
  if [[ "$cov_rc" -ne 0 || ! -f "$summary" ]]; then
    printf '%s\tCOVERAGE_FAILED\t%s\tNA\tNA\tNA\t%s\t%s\t%s\n' "$LABEL" "$selenium_tests" "$skips" "$llm_time" "$etime" >> "$RESULTS_TSV"; continue
  fi

  dante="$(metric "$summary" dante)"; modern="$(metric "$summary" modern)"; raw="$(metric "$summary" raw)"
  printf '%s\tPASS\t%s\t%s\t%s\t%s\t%s\t%s\t%s\n' "$LABEL" "$selenium_tests" "$dante" "$modern" "$raw" "$skips" "$llm_time" "$etime" >> "$RESULTS_TSV"

  [[ "$(crawl_digest)" == "$CANONICAL_DIGEST" ]] || fail "Canonical crawl changed during $LABEL"
done

write_reports
step "LLM comparison complete"
python3 - "$RESULTS_TSV" <<'PY'
from pathlib import Path
import csv,sys
rows=list(csv.reader(Path(sys.argv[1]).open(encoding='utf-8'),delimiter='\t'))
w=[max(len(r[i]) for r in rows) for i in range(len(rows[0]))]
for j,r in enumerate(rows):
    print(' | '.join(v.ljust(w[i]) for i,v in enumerate(r)))
    if j==0: print('-+-'.join('-'*x for x in w))
PY

echo
echo "TSV : $RESULTS_TSV"
echo "CSV : $RESULTS_CSV"
echo "MD  : $RESULTS_MD"
echo "Runs: $RUNS_DIR"
echo "Crawl SHA256: $CANONICAL_DIGEST"
echo "Original generated suites are restored automatically on exit."

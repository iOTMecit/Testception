#!/usr/bin/env bash
set -Eeuo pipefail

# Splittypie RQ2: LOCAL -> GLOBAL on the SAME existing Crawljax input.
# Does not crawl, patch Worker/Mentor, or generate a new NOHISTORY suite.
# Every run gets its own logs, JSONL, generated test sources, and coverage.

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
# Downloaded script is intended to be placed in the repository root.
RUNNER="$ROOT/run-testception.sh"
APP=splittypie
BASE="$ROOT/experiments/RQ2-split"
LABEL="${1:-$(date +%Y%m%d-%H%M%S)}"
[[ "$LABEL" =~ ^[a-zA-Z0-9._-]+$ ]] || { echo 'ERROR: label may use only letters/numbers/._-' >&2; exit 2; }
OUT="$BASE/$LABEL"
CRAWL="$ROOT/dante/applications/$APP/localhost/crawl-with-inputs"
WORKER="$ROOT/Testception/rlm_project/worker_agent.py"
MENTOR="$ROOT/Testception/rlm_project/mentor_orchestrator.py"

say(){ printf '\n[%s] %s\n' "$(date '+%F %T')" "$*"; }
die(){ echo "ERROR: $*" >&2; exit 1; }

[[ -x "$RUNNER" ]] || die "Cannot execute $RUNNER (place this script in Testception-github/)."
[[ -f "$WORKER" && -f "$MENTOR" ]] || die 'Worker/Mentor source is absent.'
[[ -s "$CRAWL/result.json" && -d "$CRAWL/doms" ]] || die "Existing crawl missing: $CRAWL"
grep -q -- '--reuse-crawl' "$RUNNER" || die 'run-testception.sh lacks --reuse-crawl.'
grep -q 'def get_conversation_history_mode' "$WORKER" || die 'Worker is missing history-mode API; LOCAL/GLOBAL cannot be assumed functional.'
grep -q 'def remember_conversation_turn' "$WORKER" || die 'Worker is missing conversation-history persistence.'
grep -q 'state_key=current_state' "$MENTOR" || die 'Mentor is missing state-key history hook.'
grep -q 'remember_conversation_turn' "$MENTOR" || die 'Mentor is missing history commit hook.'
command -v docker >/dev/null || die 'docker missing.'
command -v rsync >/dev/null || die 'rsync missing (sudo apt install rsync).'
command -v python3 >/dev/null || die 'python3 missing.'
command -v sha256sum >/dev/null || die 'sha256sum missing.'
docker info >/dev/null 2>&1 || die 'Docker daemon not available.'

# Do not silently repeat an experiment or replace its data.
if [[ -e "$OUT" ]]; then die "Output exists; choose a new label: $OUT"; fi
mkdir -p "$OUT/canonical-crawl" "$OUT/local" "$OUT/global"

export TESTCEPTION_LLM_MODEL="${TESTCEPTION_LLM_MODEL:-openrouter/openai/gpt-4o-mini}"
export TESTCEPTION_WORKER_MAX_TOKENS="${TESTCEPTION_WORKER_MAX_TOKENS:-2200}"
export TESTCEPTION_STATE_ITERATIONS="${TESTCEPTION_STATE_ITERATIONS:-20}"
export TESTCEPTION_MAX_DEPTH="${TESTCEPTION_MAX_DEPTH:-0}"
[[ "$TESTCEPTION_LLM_MODEL" == ollama/* || -n "${OPENROUTER_API_KEY:-}" ]] || die 'OPENROUTER_API_KEY not set.'

# Freeze both sources and crawl BEFORE either configuration runs.
cp -a "$WORKER" "$MENTOR" "$RUNNER" "$OUT/"
rsync -a "$CRAWL/" "$OUT/canonical-crawl/"
source_hash(){ (cd "$1" && find result.json doms -type f -print0 | LC_ALL=C sort -z | xargs -0 sha256sum | sha256sum | awk '{print $1}'); }
CANONICAL_SHA="$(source_hash "$OUT/canonical-crawl")"
printf '%s\n' "$CANONICAL_SHA" > "$OUT/canonical-crawl.sha256"
sha256sum "$WORKER" "$MENTOR" "$RUNNER" > "$OUT/source-hashes.sha256"
{
  echo "app=$APP"
  echo 'modes=LOCAL,GLOBAL'
  echo "model=$TESTCEPTION_LLM_MODEL"
  echo "worker_max_tokens=$TESTCEPTION_WORKER_MAX_TOKENS"
  echo "state_iterations=$TESTCEPTION_STATE_ITERATIONS"
  echo "max_depth=$TESTCEPTION_MAX_DEPTH"
  echo 'runner_flags=--full --reuse-crawl --fast --progress --headless'
  echo "canonical_crawl_sha256=$CANONICAL_SHA"
  echo "started=$(date -Is)"
  echo 'NOTE=Worker prompt and temperature are NOT modified by this script.'
  echo 'NOTE=Run on the same current code/crawl used in the revised reference configuration.'
  git -C "$ROOT" rev-parse HEAD 2>/dev/null | sed 's/^/git_commit=/' || true
} > "$OUT/experiment-config.txt"

docker_cleanup(){
  mapfile -t ids < <(docker ps -aq)
  if (( ${#ids[@]} )); then
    say "Removing ${#ids[@]} Docker containers before run."
    docker rm -f "${ids[@]}" > /dev/null
  else
    say 'No Docker containers to remove.'
  fi
  # Splittypie typically binds 4200. Fail early if a non-Docker process holds it.
  if command -v ss >/dev/null 2>&1 && ss -ltnH '( sport = :4200 )' | grep -q .; then
    die 'TCP port 4200 still occupied after Docker cleanup. Inspect: sudo ss -ltnp | grep :4200'
  fi
}

archive(){
  local run_dir="$1"
  local legacy="$ROOT/dante/applications/$APP/testsuite-$APP/src/main/java/tests"
  local selenium="$ROOT/dante/applications/$APP/testsuite-$APP-selenium4/src/test/java/tests"
  mkdir -p "$run_dir/legacy-tests" "$run_dir/selenium4-tests" "$run_dir/coverage"
  if [[ -d "$legacy" ]]; then find "$legacy" -maxdepth 1 -type f -name 'GeneratedTestSuite*.java' -exec cp -a '{}' "$run_dir/legacy-tests/" \;; fi
  if [[ -d "$selenium" ]]; then find "$selenium" -maxdepth 1 -type f -name 'GeneratedTestSuite*.java' -exec cp -a '{}' "$run_dir/selenium4-tests/" \;; fi
  if [[ -d "$ROOT/coverage-results/$APP" ]]; then rsync -a "$ROOT/coverage-results/$APP/" "$run_dir/coverage/"; fi
  if [[ -f "$ROOT/logs/$APP-full-three-coverage.log" ]]; then cp -a "$ROOT/logs/$APP-full-three-coverage.log" "$run_dir/coverage-full.log"; fi
}

run_mode(){
  local mode="$1" lower="$2"
  local dir="$OUT/$lower"
  docker_cleanup
  # Restore exactly the same frozen crawl, without re-crawling.
  rsync -a --delete "$OUT/canonical-crawl/" "$CRAWL/"
  [[ "$(source_hash "$CRAWL")" == "$CANONICAL_SHA" ]] || die "Input crawl differs before $mode."
  export TESTCEPTION_HISTORY_MODE="$mode"
  export TESTCEPTION_LLM_METRICS_FILE="$dir/llm-calls.jsonl"
  : > "$TESTCEPTION_LLM_METRICS_FILE"
  say "Starting $APP / $mode: --full --reuse-crawl --fast --progress --headless"
  set +e
  (cd "$ROOT" && "$RUNNER" "$APP" --full --reuse-crawl --fast --progress --headless) \
    2>&1 | tee "$dir/run.log"
  rc="${PIPESTATUS[0]}"
  set -e
  printf '%s\n' "$rc" > "$dir/exit-code.txt"
  if (( rc == 0 )); then echo SUCCESS > "$dir/status.txt"; else echo FAILED > "$dir/status.txt"; fi
  archive "$dir"
  sha256sum "$WORKER" "$MENTOR" "$RUNNER" > "$dir/source-hashes-after.sha256"
  source_hash "$CRAWL" > "$dir/crawl-after.sha256"
  if [[ "$(cat "$dir/crawl-after.sha256")" != "$CANONICAL_SHA" ]]; then
    die "$mode changed canonical crawl inputs; archived files saved but compare before using."
  fi
  if (( rc != 0 )); then die "$mode exited with status $rc; log: $dir/run.log (GLOBAL has not started)."; fi
  say "$mode completed. Archived: $dir"
}

run_mode LOCAL local
run_mode GLOBAL global

# No guessing: use actual final runner lines and recorded JSONL entries.
python3 - "$OUT" <<'PY'
import csv, json, re, sys
from pathlib import Path
out=Path(sys.argv[1]); rows=[]
for mode in ('local','global'):
 d=out/mode; log=(d/'run.log').read_text(errors='replace'); recs=[]
 p=d/'llm-calls.jsonl'
 if p.exists():
  for line in p.read_text(errors='replace').splitlines():
   try: rec=json.loads(line)
   except json.JSONDecodeError: continue
   if rec.get('event')=='llm_call': recs.append(rec)
 def get(pattern):
  hits=re.findall(pattern,log,re.I|re.M)
  return hits[-1].strip() if hits else ''
 files=list((d/'legacy-tests').glob('GeneratedTestSuite*.java'))
 count=0
 for path in files:
  count=max(count,len(re.findall(r'\bpublic\s+void\s+test\d+\s*\(',path.read_text(errors='replace'))))
 rows.append(dict(mode=mode.upper(),status=(d/'status.txt').read_text().strip(),generated_tests=count or get(r'Generated Selenium4 tests:\s*(\d+)'),dante_pct=get(r'^DANTE-compatible\s*:\s*([\d.]+)%?'),modern_alc_pct=get(r'^Modern application\s*:\s*([\d.]+)%?'),raw_bundle_pct=get(r'^Raw bundle\s*:\s*([\d.]+)%?'),llm_generation=get(r'^LLM scenario generation\s*:\s*([\d:]+)'),test_execution=get(r'^Generated test execution\s*:\s*([\d:]+)'),llm_calls=len(recs),prompt_tokens=sum(int(r.get('prompt_tokens') or 0) for r in recs),completion_tokens=sum(int(r.get('completion_tokens') or 0) for r in recs),api_cost_usd=f"{sum(float(r.get('cost_usd') or 0) for r in recs):.6f}",run_dir=str(d)))
with (out/'rq2-split-summary.csv').open('w',newline='') as f:
 w=csv.DictWriter(f,fieldnames=rows[0].keys());w.writeheader();w.writerows(rows)
print('\nRQ2 SPLITTYPIE SUMMARY')
for row in rows: print(row)
print('\nCSV:',out/'rq2-split-summary.csv')
PY

say "All done: $OUT"

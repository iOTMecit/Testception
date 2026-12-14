#!/usr/bin/env bash
set -Eeuo pipefail
# Splittypie / NOHISTORY / same reusable crawl: Claude Haiku 4.5 -> DeepSeek V3.2
# Place this script in the Testception-github repository root.
# Only generated Splittypie suites, compiled Selenium4 classes and Splittypie
# coverage outputs are cleared between runs; RQ1 and RQ2 archives are untouched.

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
APP=splittypie
RUNNER="$ROOT/run-testception.sh"
CRAWL="$ROOT/dante/applications/$APP/localhost/crawl-with-inputs"
LEGACY="$ROOT/dante/applications/$APP/testsuite-$APP/src/main/java/tests"
SELENIUM="$ROOT/dante/applications/$APP/testsuite-$APP-selenium4"
COVERAGE="$ROOT/coverage-results/$APP/selenium4-three-metrics"
STAMP="$(date +%Y%m%d-%H%M%S)"
OUT="$ROOT/experiments/RQ5-split/$STAMP"

fail(){ echo "ERROR: $*" >&2; exit 1; }
[[ -x "$RUNNER" ]] || fail "Scripti $ROOT içine koyun (run-testception.sh bulunamadı)."
[[ -s "$CRAWL/result.json" && -d "$CRAWL/doms" ]] || fail "Reuse crawl eksik: $CRAWL"
grep -q -- '--reuse-crawl' "$RUNNER" || fail 'run-testception.sh --reuse-crawl desteklemiyor.'
[[ -n "${OPENROUTER_API_KEY:-}" ]] || fail 'OPENROUTER_API_KEY tanımlı değil.'
for cmd in python3 docker rsync sha256sum flock; do command -v "$cmd" >/dev/null || fail "$cmd yok"; done
docker info >/dev/null 2>&1 || fail 'Docker çalışmıyor.'
mkdir -p "$ROOT/experiments/RQ5-split"
exec 9>"$ROOT/experiments/RQ5-split/.run.lock"
flock -n 9 || fail 'Başka bir RQ5-split koşusu devam ediyor.'
mkdir -p "$OUT/canonical-crawl"
rsync -a "$CRAWL/" "$OUT/canonical-crawl/"
crhash(){ (cd "$1" && find result.json doms -type f -print0 | LC_ALL=C sort -z | xargs -0 sha256sum | sha256sum | awk '{print $1}'); }
HASH="$(crhash "$OUT/canonical-crawl")"
printf '%s\n' "$HASH" > "$OUT/crawl.sha256"
export TESTCEPTION_HISTORY_MODE=NOHISTORY
export TESTCEPTION_WORKER_MAX_TOKENS="${TESTCEPTION_WORKER_MAX_TOKENS:-2200}"
export TESTCEPTION_STATE_ITERATIONS="${TESTCEPTION_STATE_ITERATIONS:-20}"
export TESTCEPTION_MAX_DEPTH="${TESTCEPTION_MAX_DEPTH:-0}"
{
  echo "application=$APP"; echo "modes=NOHISTORY"; echo "models=Claude Haiku 4.5;DeepSeek V3.2"
  echo 'flags=--full --reuse-crawl --fast --progress --headless'
  echo "crawl_sha256=$HASH"; echo "started=$(date -Is)"
  echo "worker_sha256=$(sha256sum "$ROOT/Testception/rlm_project/worker_agent.py" | awk '{print $1}')"
  echo "mentor_sha256=$(sha256sum "$ROOT/Testception/rlm_project/mentor_orchestrator.py" | awk '{print $1}')"
  echo 'NOTE=Current Worker prompt and temperature are not modified.'
} > "$OUT/experiment-config.txt"

cleanup_containers(){
  local -a ids=()
  if [[ "${RQ5_DOCKER_CLEAN_ALL:-0}" == 1 ]]; then
    echo 'WARNING: RQ5_DOCKER_CLEAN_ALL=1 -> ALL Docker containers removed (volumes/images kept)'
    mapfile -t ids < <(docker ps -aq)
  else
    mapfile -t ids < <(docker ps -aq --filter "name=$APP")
  fi
  if ((${#ids[@]})); then docker rm -f "${ids[@]}" >/dev/null; fi
  if command -v ss >/dev/null && ss -H -ltn '( sport = :4200 )' | grep -q .; then
    echo 'TCP 4200 halen dolu. Kontrol: sudo ss -ltnp | grep :4200' >&2
    return 1
  fi
}

run_model(){
  local label="$1" model="$2" d="$OUT/$1" rc
  mkdir -p "$d/active-suite-backup" "$d/generated-tests" "$d/selenium4-tests"
  export TESTCEPTION_LLM_MODEL="$model"
  export TESTCEPTION_LLM_METRICS_FILE="$d/llm-calls.jsonl"
  : > "$TESTCEPTION_LLM_METRICS_FILE"
  echo; echo "========== $APP | $label | NOHISTORY | REUSE CRAWL =========="
  # Remove old GLOBAL (or preceding model) generated test sources and compiled tests.
  if [[ -d "$LEGACY" ]]; then
    find "$LEGACY" -maxdepth 1 -type f -name 'GeneratedTestSuite*.java' \
      -exec mv -t "$d/active-suite-backup/" {} +
  fi
  if [[ -d "$SELENIUM/src/test/java/tests" ]]; then
    find "$SELENIUM/src/test/java/tests" -maxdepth 1 -type f \
      -name 'GeneratedTestSuite*.java' -exec mv -t "$d/active-suite-backup/" {} +
  fi
  rm -rf "$SELENIUM/target" "$COVERAGE"
  # Restore the identical frozen crawler input before both model runs.
  rsync -a --delete "$OUT/canonical-crawl/" "$CRAWL/"
  [[ "$(crhash "$CRAWL")" == "$HASH" ]] || fail "$label: crawl hash mismatch (before)"
  if ! cleanup_containers; then
    echo 98 > "$d/exit-code.txt"; echo FAILED > "$d/status.txt"; return 1
  fi
  set +e
  (cd "$ROOT" && "$RUNNER" "$APP" --full --reuse-crawl --fast --progress --headless) \
    2>&1 | tee "$d/run.log"
  rc=${PIPESTATUS[0]}
  set -e
  echo "$rc" > "$d/exit-code.txt"
  if ((rc==0)); then echo SUCCESS > "$d/status.txt"; else echo FAILED > "$d/status.txt"; fi
  if [[ -d "$LEGACY" ]]; then
    find "$LEGACY" -maxdepth 1 -type f -name 'GeneratedTestSuite*.java' -exec cp -t "$d/generated-tests/" {} +
  fi
  if [[ -d "$SELENIUM/src/test/java/tests" ]]; then
    find "$SELENIUM/src/test/java/tests" -maxdepth 1 -type f -name 'GeneratedTestSuite*.java' -exec cp -t "$d/selenium4-tests/" {} +
  fi
  if [[ -d "$COVERAGE" ]]; then
    mkdir -p "$d/coverage"
    for f in coverage-summary.csv coverage-summary.json modern-application-coverage.json dante-compatible-coverage.json raw-bundle-coverage.json; do
      [[ ! -f "$COVERAGE/$f" ]] || cp -a "$COVERAGE/$f" "$d/coverage/"
    done
    for sub in modern-raw-run dante-compatible-run; do
      if [[ -f "$COVERAGE/$sub/test-results.csv" ]]; then
        mkdir -p "$d/coverage/$sub"; cp -a "$COVERAGE/$sub/test-results.csv" "$d/coverage/$sub/"
      fi
    done
  fi
  [[ "$(crhash "$CRAWL")" == "$HASH" ]] || fail "$label: crawl changed (after), results need review!"
  if ((rc!=0)); then echo "WARNING: $label failed with code $rc. Saved $d/run.log" >&2; return 1; fi
  return 0
}

FAIL=0
run_model claude-haiku-4.5 'openrouter/anthropic/claude-haiku-4.5' || FAIL=$((FAIL+1))
run_model deepseek-v3.2 'openrouter/deepseek/deepseek-v3.2' || FAIL=$((FAIL+1))

python3 - "$OUT" <<'PY'
import csv, json, re, sys
from pathlib import Path
out=Path(sys.argv[1]); rows=[]
for slug, title in [('claude-haiku-4.5','Claude Haiku 4.5'),('deepseek-v3.2','DeepSeek V3.2')]:
    d=out/slug
    txt=(d/'run.log').read_text(encoding='utf-8',errors='replace') if (d/'run.log').exists() else ''
    def last(p):
        matches=re.findall(p,txt,re.I|re.M)
        return matches[-1] if matches else ''
    calls=[]; metrics=d/'llm-calls.jsonl'
    if metrics.exists():
        for line in metrics.read_text(encoding='utf-8',errors='replace').splitlines():
            try: obj=json.loads(line)
            except ValueError: continue
            if isinstance(obj,dict) and obj.get('event')=='llm_call': calls.append(obj)
    generated=last(r'Generated Selenium4 tests\s*:\s*(\d+)')
    if not generated:
        counts=[]
        for p in list((d/'generated-tests').glob('GeneratedTestSuite*.java'))+list((d/'selenium4-tests').glob('GeneratedTestSuite*.java')):
            counts.append(len(re.findall(r'\bpublic\s+void\s+test\d+\s*\(',p.read_text(errors='replace'))))
        if counts: generated=str(max(counts))
    hms=last(r'^LLM scenario generation\s*:\s*(\d{2}:\d{2}:\d{2})')
    mins=''
    if hms:
        h,m,s=map(int,hms.split(':')); mins=f'{h*60+m+s/60:.2f}'
    costvals=[c.get('cost_usd') for c in calls]
    cost=f'{sum(float(x) for x in costvals):.6f}' if calls and all(x is not None for x in costvals) else ''
    status=(d/'status.txt').read_text().strip() if (d/'status.txt').exists() else 'FAILED'
    alc=last(r'^Modern application\s*:\s*([0-9.]+)\s*%?')
    cov=d/'coverage/modern-application-coverage.json'
    if cov.exists():
        try: alc=str(json.loads(cov.read_text())['coveragePercent'])
        except (ValueError,KeyError,TypeError): pass
    if status=='SUCCESS' and (not alc or not generated or not hms or not calls): status='INCOMPLETE'
    rows.append(dict(model=title,status=status,modern_alc_pct=alc,
        dante_pct=last(r'^DANTE-compatible\s*:\s*([0-9.]+)\s*%?'),
        raw_bundle_pct=last(r'^Raw bundle\s*:\s*([0-9.]+)\s*%?'),
        generated_tests=generated,llm_calls=len(calls) if calls else '',
        api_cost_usd=cost,llm_generation_min=mins,llm_generation_hms=hms,
        llm_errors=sum(c.get('status')=='error' for c in calls),run_dir=str(d)))
with (out/'summary.csv').open('w',newline='',encoding='utf-8') as f:
    w=csv.DictWriter(f,fieldnames=rows[0].keys()); w.writeheader();w.writerows(rows)
print('\n========== SPLITTYPIE MODEL RESULTS ==========')
for r in rows:
    print(f"{r['model']:18s} | {r['status']:10s} | Modern ALC {r['modern_alc_pct'] or 'N/A':>9}% | "
          f"Tests {r['generated_tests'] or 'N/A':>4} | Calls {str(r['llm_calls'] or 'N/A'):>4} | "
          f"API ${r['api_cost_usd'] or 'N/A'} | Generation {r['llm_generation_min'] or 'N/A'} min")
print('\nCSV:',out/'summary.csv')
PY
printf '\nDONE: %s\n' "$OUT"
((FAIL==0)) || exit 1

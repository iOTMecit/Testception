#!/usr/bin/env bash
# Testception RQ5 — sequential, manually configured sensitivity runs.
# Usage: ./run-rq5-all.sh <variant-label>
# Example: ./run-rq5-all.sh temp02
# This script NEVER edits Testception source code or prompt/temperature settings.
set -Eeuo pipefail

usage() {
  cat <<'HELP'
Usage: ./run-rq5-all.sh <variant-label>
Example: ./run-rq5-all.sh temp02

Runs the 5 applications sequentially with the CURRENT prompt/temperature
configuration in worker_agent.py. Saves data under experiments/RQ5/.

Environment overrides (optional):
  RQ5_APPS="dimeshift petclinic phoenix retroboard splittypie"
  RQ5_REUSE_CRAWL=1             # 1=freeze existing crawl (recommended), 0=fresh crawl
  RQ5_HEADLESS=1                # 1=headless, 0=headed
  RQ5_COPY_FULL_COVERAGE=0     # 1=copy the complete three-metrics folder
  RQ5_DOCKER_CLEANUP=1         # 1=remove ALL Docker containers before EACH app; 0=skip
  TESTCEPTION_LLM_MODEL=openrouter/openai/gpt-4o-mini
  TESTCEPTION_HISTORY_MODE=NOHISTORY

All five applications must have frozen crawl artifacts when RQ5_REUSE_CRAWL=1.
Existing log files will NOT be overwritten. Use a new label per variant.
When Docker cleanup is enabled, ALL running and stopped containers are removed
with docker rm -f before EACH app; Docker images and volumes are preserved.
HELP
}

[[ $# -eq 1 ]] || { usage >&2; exit 2; }
case "$1" in -h|--help) usage; exit 0;; esac
VARIANT="$1"
[[ "$VARIANT" =~ ^[a-zA-Z0-9][a-zA-Z0-9_-]{0,63}$ ]] || {
  echo "ERROR: Label must be 1–64 characters: a-z A-Z 0-9 _ - (start with a letter/number)." >&2
  exit 2
}

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$ROOT"
OUT="$ROOT/experiments/RQ5"
VARIANT_DIR="$OUT/$VARIANT"
RUNNER="$ROOT/run-testception.sh"
WORKER="$ROOT/Testception/rlm_project/worker_agent.py"
MENTOR="$ROOT/Testception/rlm_project/mentor_orchestrator.py"

[[ -f "$RUNNER" ]] || { echo "ERROR: missing $RUNNER" >&2; exit 1; }
[[ -f "$WORKER" ]] || { echo "ERROR: missing $WORKER" >&2; exit 1; }
[[ -f "$MENTOR" ]] || { echo "ERROR: missing $MENTOR" >&2; exit 1; }
command -v python3 >/dev/null || { echo "ERROR: python3 required." >&2; exit 1; }
command -v flock >/dev/null || { echo "ERROR: flock required (util-linux)." >&2; exit 1; }

APPS_STRING="${RQ5_APPS:-dimeshift petclinic phoenix retroboard splittypie}"
read -r -a APPS <<< "$APPS_STRING"
[[ ${#APPS[@]} -gt 0 ]] || { echo "ERROR: empty RQ5_APPS" >&2; exit 1; }
for app in "${APPS[@]}"; do
  case "$app" in dimeshift|petclinic|phoenix|retroboard|splittypie) ;; *) echo "ERROR: unsupported app: $app" >&2; exit 1;; esac
done

REUSE="${RQ5_REUSE_CRAWL:-1}"
HEADLESS="${RQ5_HEADLESS:-1}"
COPY_FULL="${RQ5_COPY_FULL_COVERAGE:-0}"
DOCKER_CLEANUP="${RQ5_DOCKER_CLEANUP:-1}"
for value in "$REUSE" "$HEADLESS" "$COPY_FULL" "$DOCKER_CLEANUP"; do
  [[ "$value" == 0 || "$value" == 1 ]] || { echo "ERROR: switches must be 0 or 1." >&2; exit 2; }
done
if [[ "$REUSE" == 1 ]]; then
  grep -q -- '--reuse-crawl' "$RUNNER" || {
    echo "ERROR: run-testception.sh does not advertise --reuse-crawl." >&2
    echo "Keep the same crawl for OFAT; check your runner before trying RQ5_REUSE_CRAWL=0." >&2
    exit 1
  }
  for app in "${APPS[@]}"; do
    CRAWL="$ROOT/dante/applications/$app/localhost/crawl-with-inputs"
    [[ -f "$CRAWL/result.json" && -d "$CRAWL/doms" ]] || {
      echo "ERROR: frozen crawl missing for $app: $CRAWL" >&2
      echo "Create and freeze it before the OFAT runs, or set RQ5_REUSE_CRAWL=0 (less controlled)." >&2
      exit 1
    }
  done
fi

# Avoid expensive generation only to fail later at coverage due to Docker port collisions.
if [[ "$DOCKER_CLEANUP" == 1 ]]; then
  command -v docker >/dev/null 2>&1 || {
    echo "ERROR: Docker CLI is required for pre-run cleanup." >&2; exit 1;
  }
fi

# Run per-app *before* invoking the pipeline. Never remove Docker images or volumes.
cleanup_docker_for_app() {
  local app="$1" ids_output remaining
  [[ "$DOCKER_CLEANUP" == 1 ]] || {
    echo "RQ5 Docker cleanup: disabled (RQ5_DOCKER_CLEANUP=0)."
    return 0
  }
  echo "RQ5 Docker cleanup: removing ALL running/stopped containers before $app ..."
  if ! ids_output="$(docker ps -aq)"; then
    echo "ERROR: Cannot list Docker containers; check Docker daemon/access." >&2
    return 1
  fi
  if [[ -n "${ids_output//[[:space:]]/}" ]]; then
    local -a ids=()
    mapfile -t ids <<< "$ids_output"
    if ! docker rm -f "${ids[@]}"; then
      echo "ERROR: Docker container removal failed; aborting this app before generation." >&2
      return 1
    fi
    echo "RQ5 Docker cleanup: removed ${#ids[@]} container(s)."
  else
    echo "RQ5 Docker cleanup: no containers to remove."
  fi
  if ! remaining="$(docker ps -aq)"; then
    echo "ERROR: Cannot verify Docker cleanup." >&2
    return 1
  fi
  if [[ -n "${remaining//[[:space:]]/}" ]]; then
    echo "ERROR: Containers still exist after cleanup: $remaining" >&2
    return 1
  fi

  # Detect non-Docker processes using ports that previously blocked coverage.
  local -a ports=()
  case "$app" in
    petclinic) ports=(3000 3306 9966) ;;
    retroboard) ports=(4000) ;;
  esac
  if (( ${#ports[@]} )) && command -v ss >/dev/null 2>&1; then
    local listeners port
    if ! listeners="$(ss -H -ltn)"; then
      echo "ERROR: Could not check listening ports with ss." >&2
      return 1
    fi
    for port in "${ports[@]}"; do
      if awk -v port="$port" '$4 ~ (":" port "$") { found=1 } END { exit !found }' <<< "$listeners"; then
        echo "ERROR: Port $port is still occupied after Docker cleanup." >&2
        echo "       Check: sudo ss -ltnp | grep :$port" >&2
        return 1
      fi
    done
    echo "RQ5 port preflight: $app required ports are available (${ports[*]})."
  fi
}

grep -q -- '--fast' "$RUNNER" || { echo "ERROR: runner does not advertise --fast." >&2; exit 1; }
grep -q -- '--progress' "$RUNNER" || { echo "ERROR: runner does not advertise --progress." >&2; exit 1; }

mkdir -p "$OUT"
exec 9>"$OUT/.rq5-run.lock"
flock -n 9 || { echo "ERROR: another RQ5 run is active in this checkout." >&2; exit 1; }

# A variant label is an immutable experiment identifier. Do not silently replace evidence.
[[ ! -e "$VARIANT_DIR" ]] || {
  echo "ERROR: variant directory already exists: $VARIANT_DIR" >&2
  echo "Use a fresh label (e.g., temp02-retry1)." >&2
  exit 1
}
for app in "${APPS[@]}"; do
  [[ ! -e "$OUT/${app}-${VARIANT}.log" && ! -e "$OUT/${app}-${VARIANT}-llm-calls.jsonl" ]] || {
    echo "ERROR: output already exists for $app-$VARIANT; refusing overwrite." >&2
    exit 1
  }
done

mkdir -p "$VARIANT_DIR/source-snapshot"
cp -a "$WORKER" "$VARIANT_DIR/source-snapshot/worker_agent.py"
cp -a "$MENTOR" "$VARIANT_DIR/source-snapshot/mentor_orchestrator.py"
WORKER_HASH="$(sha256sum "$WORKER" | awk '{print $1}')"
MENTOR_HASH="$(sha256sum "$MENTOR" | awk '{print $1}')"

export TESTCEPTION_LLM_MODEL="${TESTCEPTION_LLM_MODEL:-openrouter/openai/gpt-4o-mini}"
export TESTCEPTION_HISTORY_MODE="${TESTCEPTION_HISTORY_MODE:-NOHISTORY}"
[[ "${TESTCEPTION_HISTORY_MODE^^}" == 'NOHISTORY' ]] || {
  echo "ERROR: RQ5 requires NOHISTORY; current TESTCEPTION_HISTORY_MODE=$TESTCEPTION_HISTORY_MODE" >&2
  exit 1
}

{
  echo "variant=$VARIANT"
  echo "started_at=$(date -Is)"
  echo "apps=$APPS_STRING"
  echo "llm_model=$TESTCEPTION_LLM_MODEL"
  echo "history_mode=$TESTCEPTION_HISTORY_MODE"
  echo "reuse_crawl=$REUSE"
  echo "docker_cleanup_all_containers_before_each_app=$DOCKER_CLEANUP"
  echo "fast=true"
  echo "headless=$HEADLESS"
  echo "worker_sha256=$WORKER_HASH"
  echo "mentor_sha256=$MENTOR_HASH"
  echo "temperature_source_lines:"
  grep -n '"temperature"' "$WORKER" || true
  echo "git_commit=$(git rev-parse HEAD 2>/dev/null || echo unknown)"
  echo "NOTE: Prompt and temperature were set manually BEFORE running this script."
  echo "NOTE: This script never edits source code."
  echo "NOTE: Backend/app state resets are the user's existing test-environment responsibility."
} > "$VARIANT_DIR/metadata.txt"

printf '\nRQ5 variant: %s\n' "$VARIANT"
printf 'Apps       : %s\n' "$APPS_STRING"
printf 'Model      : %s\n' "$TESTCEPTION_LLM_MODEL"
printf 'History    : %s\n' "$TESTCEPTION_HISTORY_MODE"
printf 'Reuse crawl: %s | fast: yes | headless: %s | docker cleanup: %s\n' "$REUSE" "$HEADLESS" "$DOCKER_CLEANUP"
printf 'Output     : %s\n' "$OUT"
printf 'WARNING: ensure the test applications are in their expected initial state.\n\n'

# Machine-readable status (written even if one app fails).
printf 'application,variant,exit_code,log_file,metrics_file,coverage_status\n' > "$VARIANT_DIR/run-status.csv"
FAILURES=0
for app in "${APPS[@]}"; do
  # Source mutation between apps would compromise an OFAT group.
  if [[ "$(sha256sum "$WORKER" | awk '{print $1}')" != "$WORKER_HASH" || \
        "$(sha256sum "$MENTOR" | awk '{print $1}')" != "$MENTOR_HASH" ]]; then
    echo "ERROR: worker_agent.py or mentor_orchestrator.py changed during this variant. Stopping." >&2
    FAILURES=$((FAILURES + 1))
    break
  fi

  LOG="$OUT/${app}-${VARIANT}.log"
  METRICS="$OUT/${app}-${VARIANT}-llm-calls.jsonl"
  export TESTCEPTION_LLM_METRICS_FILE="$METRICS"
  APP_OUT="$VARIANT_DIR/$app"
  mkdir -p "$APP_OUT"
  [[ "$REUSE" == 0 ]] || sha256sum \
    "$ROOT/dante/applications/$app/localhost/crawl-with-inputs/result.json" \
    > "$APP_OUT/crawl-result-sha256.txt"
  MARKER="$APP_OUT/run-start.marker"
  touch "$MARKER"

  CMD=("$RUNNER" "$app" --full --fast --progress)
  [[ "$REUSE" == 0 ]] || CMD+=(--reuse-crawl)
  if [[ "$HEADLESS" == 1 ]]; then CMD+=(--headless); else CMD+=(--headed); fi
  printf '\n============================================================\n'
  printf '[%s] %s / %s\n' "$(date -Is)" "$app" "$VARIANT"
  printf 'Log     : %s\n' "$LOG"
  printf 'Metrics : %s\n' "$METRICS"
  printf 'Command :'; printf ' %q' "${CMD[@]}"; printf '\n'

  # Cleanup output and any preflight failure are captured in this app's log.
  # Explicit `|| exit` prevents launching the LLM if Docker cleanup fails.
  if (
    cleanup_docker_for_app "$app" || exit $?
    "${CMD[@]}"
  ) 2>&1 | tee "$LOG"; then
    CODE=0
  else
    CODE=$?
    FAILURES=$((FAILURES + 1))
    echo "WARNING: $app failed with exit code $CODE. Preserving its logs and continuing." >&2
  fi

  COVERAGE_STATUS="not-copied"
  if [[ "$CODE" == 0 ]]; then
    SRC_COV="$ROOT/coverage-results/$app/selenium4-three-metrics"
    if [[ -f "$SRC_COV/coverage-summary.json" && "$SRC_COV/coverage-summary.json" -nt "$MARKER" ]]; then
      DEST_COV="$APP_OUT/coverage"
      mkdir -p "$DEST_COV"
      if [[ "$COPY_FULL" == 1 ]]; then
        cp -a "$SRC_COV/." "$DEST_COV/"
        COVERAGE_STATUS="full"
      else
        for name in coverage-summary.json coverage-summary.csv coverage-summary.md \
          dante-compatible-coverage.json modern-application-coverage.json \
          modern-application-coverage.csv raw-bundle-coverage.json; do
          [[ ! -f "$SRC_COV/$name" ]] || cp -a "$SRC_COV/$name" "$DEST_COV/$name"
        done
        for sub in dante-compatible-run modern-raw-run; do
          if [[ -d "$SRC_COV/$sub" ]]; then
            mkdir -p "$DEST_COV/$sub"
            for name in test-results.csv suite-coverage.csv suite-coverage.json; do
              [[ ! -f "$SRC_COV/$sub/$name" ]] || cp -a "$SRC_COV/$sub/$name" "$DEST_COV/$sub/$name"
            done
          fi
        done
        COVERAGE_STATUS="summary"
      fi
    else
      COVERAGE_STATUS="missing-or-stale"
      echo "WARNING: $app coverage summary was not freshly updated; old coverage is NOT being attributed to this run." >&2
    fi
    SRC_TEST="$ROOT/dante/applications/$app/testsuite-$app/src/main/java/tests"
    if [[ -d "$SRC_TEST" ]]; then
      mkdir -p "$APP_OUT/generated-tests"
      find "$SRC_TEST" -maxdepth 1 -type f -name 'Generated*.java' \
        -exec cp -t "$APP_OUT/generated-tests/" {} +
    fi
  fi
  printf '%s,%s,%s,%s,%s,%s\n' "$app" "$VARIANT" "$CODE" \
    "${LOG#$ROOT/}" "${METRICS#$ROOT/}" "$COVERAGE_STATUS" \
    >> "$VARIANT_DIR/run-status.csv"
done

# Portable summary from each run's own logs. Never mix runs or guess missing fields.
python3 - "$VARIANT_DIR" "$OUT" "$VARIANT" <<'PY'
import csv, json, re, statistics, sys
from pathlib import Path
vdir, out, variant = Path(sys.argv[1]), Path(sys.argv[2]), sys.argv[3]
rows=[]
with (vdir/'run-status.csv').open(newline='',encoding='utf-8') as f:
    status=list(csv.DictReader(f))
for entry in status:
    app=entry['application']; logpath=out/f'{app}-{variant}.log'; metricpath=out/f'{app}-{variant}-llm-calls.jsonl'
    txt=logpath.read_text(encoding='utf-8',errors='replace') if logpath.exists() else ''
    def capture(pattern):
        matches=re.findall(pattern,txt,flags=re.I|re.M)
        return matches[-1] if matches else ''
    records=[]
    if metricpath.exists():
        with metricpath.open(encoding='utf-8',errors='replace') as f:
            for ln in f:
                try: r=json.loads(ln)
                except json.JSONDecodeError: continue
                if isinstance(r,dict) and r.get('event')=='llm_call': records.append(r)
    def num(field):
        values=[r.get(field) for r in records]
        if not values or any(v is None for v in values): return ''
        try: return sum(values)
        except (TypeError, ValueError): return ''
    latencies=[float(r['latency_seconds']) for r in records if r.get('latency_seconds') is not None]
    rows.append({
      'application':app,'variant':variant,'exit_code':entry['exit_code'],
      'llm_calls':len(records) if metricpath.exists() else '',
      'prompt_tokens':num('prompt_tokens'),
      'completion_tokens':num('completion_tokens'),
      'total_tokens':num('total_tokens'),
      'cost_usd':num('cost_usd'),
      'median_api_latency_seconds':round(statistics.median(latencies),4) if latencies else '',
      'llm_generation_hms':capture(r'^LLM scenario generation\s*:\s*([0-9]{2}:[0-9]{2}:[0-9]{2})'),
      'test_execution_hms':capture(r'^Generated test execution\s*:\s*([0-9]{2}:[0-9]{2}:[0-9]{2})'),
      'total_runner_hms':capture(r'^Total runner time\s*:\s*([0-9]{2}:[0-9]{2}:[0-9]{2})'),
      'dante_compatible_pct':capture(r'^DANTE-compatible\s*:\s*([0-9.]+)%'),
      'modern_application_pct':capture(r'^Modern application\s*:\s*([0-9.]+)%'),
      'raw_bundle_pct':capture(r'^Raw bundle\s*:\s*([0-9.]+)%'),
      'coverage_copy_status':entry['coverage_status'],
    })
if rows:
    dest=vdir/'rq5-summary.csv'
    with dest.open('w',newline='',encoding='utf-8') as f:
        w=csv.DictWriter(f,fieldnames=rows[0].keys());w.writeheader();w.writerows(rows)
    print(f'RQ5 summary: {dest}')
PY

echo
echo "All attempted runs finished. Failed applications: $FAILURES"
echo "Per-application logs : $OUT/<application>-${VARIANT}.log"
echo "Per-application calls: $OUT/<application>-${VARIANT}-llm-calls.jsonl"
echo "Summary               : $VARIANT_DIR/rq5-summary.csv"
(( FAILURES == 0 )) || exit 1

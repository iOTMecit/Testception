#!/usr/bin/env bash
# Petclinic: 5 independent --fast full Testception runs using the existing manifest wrapper.
# Keeps the original Crawljax artifact fixed; removes Petclinic containers before EVERY run.
# Does NOT prune unrelated Docker containers/images or delete named Docker volumes.
set -Eeuo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
APP="petclinic"
N_RUNS="${PETCLINIC_RUNS:-5}"
EXPERIMENT_ID="${PETCLINIC_EXPERIMENT_ID:-$(date +%Y%m%d-%H%M%S)-petclinic-manifest}"
OUT="$ROOT/experiments/five-runs/$EXPERIMENT_ID/$APP"
VALIDATION="$ROOT/experiments/validation"
WRAPPER="$ROOT/run-with-manifest.sh"
MAIN="$ROOT/run-testception.sh"
MANIFEST_RUNNER="$ROOT/scripts/manifest_runner.py"
CRAWL="$ROOT/dante/applications/$APP/localhost/crawl-with-inputs"
LEGACY="$ROOT/dante/applications/$APP/testsuite-$APP/src/main/java/tests/GeneratedTestSuiteFired.java"
SELENIUM4="$ROOT/dante/applications/$APP/testsuite-$APP-selenium4/src/test/java/tests/GeneratedTestSuiteFiredTest.java"
COVERAGE="$ROOT/coverage-results/$APP/selenium4-three-metrics"
RUN_LOG="$ROOT/logs/$APP-full-three-coverage.log"

fail() { printf '\nERROR: %s\n' "$*" >&2; exit 1; }
info() { printf '\n[%s] %s\n' "$(date -Is)" "$*"; }

[[ "$N_RUNS" =~ ^[1-9][0-9]*$ ]] || fail "PETCLINIC_RUNS must be a positive integer"
[[ "$EXPERIMENT_ID" =~ ^[a-zA-Z0-9][a-zA-Z0-9_-]*$ ]] || fail "Invalid PETCLINIC_EXPERIMENT_ID"
[[ -f "$WRAPPER" && -f "$MAIN" && -f "$MANIFEST_RUNNER" ]] || fail \
  "Need run-with-manifest.sh, run-testception.sh, scripts/manifest_runner.py in repo root: $ROOT"
[[ -f "$CRAWL/result.json" && -d "$CRAWL/doms" ]] || fail \
  "Frozen Petclinic crawl missing at $CRAWL (refusing to use a new crawl)"
command -v docker >/dev/null || fail "Docker is required"
command -v python3 >/dev/null || fail "Python 3 is required"
command -v sha256sum >/dev/null || fail "sha256sum is required"
docker info >/dev/null 2>&1 || fail "Docker daemon is unavailable"
[[ ! -e "$OUT" ]] || fail "Experiment output already exists, refusing to overwrite: $OUT"

# Keep model fixed for all runs; let the caller override it explicitly.
export TESTCEPTION_LLM_MODEL="${TESTCEPTION_LLM_MODEL:-openrouter/openai/gpt-4o-mini}"
# Force fast-mode wait behavior even if an old shell environment contains overrides.
export TESTCEPTION_WAIT_SCALE=0.20
export TESTCEPTION_VISUAL_HIGHLIGHT=false
if [[ "$TESTCEPTION_LLM_MODEL" != ollama/* && -z "${OPENROUTER_API_KEY:-}" ]]; then
  fail "OPENROUTER_API_KEY not set (export it in your current shell, never place it in a log)"
fi

# Deliberately copy the canonical crawl only once; per-run SHA256 is recorded below.
crawl_sha256() (
  cd "$CRAWL"
  find result.json doms -type f -print0 \
    | LC_ALL=C sort -z \
    | xargs -0 sha256sum \
    | sha256sum | awk '{print $1}'
)
FROZEN_HASH="$(crawl_sha256)"
mkdir -p "$OUT" "$VALIDATION"
cp -a "$CRAWL" "$OUT/canonical-crawl"
printf '%s\n' "$FROZEN_HASH" > "$OUT/canonical-crawl.sha256"
sha256sum "$CRAWL/result.json" > "$OUT/canonical-result.sha256"
{
  echo "app=$APP"
  echo "runs=$N_RUNS"
  echo "mode=--full --reuse-crawl --fast (manifest_runner defaults to headless)"
  echo "testception_wait_scale=$TESTCEPTION_WAIT_SCALE"
  echo "testception_visual_highlight=$TESTCEPTION_VISUAL_HIGHLIGHT"
  echo "llm_model=$TESTCEPTION_LLM_MODEL"
  echo "canonical_crawl_sha256=$FROZEN_HASH"
  echo "started_at=$(date -Is)"
  echo "git_sha=$(git -C "$ROOT" rev-parse HEAD 2>/dev/null || echo UNVERIFIED)"
  echo "git_dirty=$(test -z "$(git -C "$ROOT" status --porcelain 2>/dev/null)" && echo false || echo true)"
  echo "docker_cleanup=petclinic_containers_only"
  echo "named_volume_and_database_reset=UNVERIFIED_without_app_specific_proof"
} > "$OUT/experiment-config.txt"

# Run after creating a timestamp marker: only archive files produced/updated this turn.
copy_if_newer() {
  local source="$1" target="$2" marker="$3"
  if [[ -f "$source" && "$source" -nt "$marker" ]]; then
    mkdir -p "$(dirname "$target")"
    cp -a -- "$source" "$target"
    sha256sum "$target" > "$target.sha256"
  fi
}

copy_newer_tree() {
  local source="$1" target="$2" marker="$3" src rel
  [[ -d "$source" ]] || return 0
  while IFS= read -r -d '' src; do
    rel="${src#"$source"/}"
    mkdir -p "$target/$(dirname "$rel")"
    cp -a -- "$src" "$target/$rel"
  done < <(find "$source" -type f -newer "$marker" -print0)
}

# Only Petclinic's own containers are removed, NOT all containers on the machine.
# -v removes anonymous volumes attached to removed containers; named volumes survive.
docker_reset() {
  local run_dir="$1"
  local before="$run_dir/reset-evidence.txt" id name image containers
  local -a ids=()
  {
    echo "reset_started_at=$(date -Is)"
    echo "reset_scope=petclinic_containers_only"
    echo "note=Container removal is NOT proof that an external or named-volume DB was reset."
    echo "containers_before:"
  } > "$before"
  containers="$(docker ps -a --format '{{.ID}}|{{.Names}}|{{.Image}}')" || return 1
  while IFS='|' read -r id name image; do
    case "$name" in
      petclinic|petclinic-*)
        printf 'id=%s name=%s image=%s\n' "$id" "$name" "$image" >> "$before"
        # Save selected image and mount provenance, not secrets from full docker inspect.
        docker inspect --format \
          'container={{.Name}} image_id={{.Image}} mounts={{range .Mounts}}{{.Type}}:{{.Name}}:{{.Source}}->{{.Destination}};{{end}}' \
          "$id" >> "$before" 2>&1 || return 1
        ids+=("$id")
        ;;
    esac
  done <<< "$containers"

  if (( ${#ids[@]} )); then
    echo "docker rm -fv: ${ids[*]}" >> "$before"
    docker rm -fv "${ids[@]}" >> "$before" 2>&1 || return 1
  else
    echo "no Petclinic containers found" >> "$before"
  fi

  local remaining
  remaining="$(docker ps -a --format '{{.Names}}')" || return 1
  remaining="$(printf '%s\n' "$remaining" | grep -E '^petclinic($|-)' || true)"
  if [[ -n "$remaining" ]]; then
    printf 'reset_status=FAIL remaining=%s\n' "$remaining" >> "$before"
    return 1
  fi
  echo "container_cleanup_status=PASS" >> "$before"
  echo "database_reset_verification=UNVERIFIED" >> "$before"
  echo "reset_completed_at=$(date -Is)" >> "$before"
}

info "Five-run experiment: $OUT"
info "Frozen crawl SHA-256: $FROZEN_HASH"
info "LLM model: $TESTCEPTION_LLM_MODEL"
info "Fast mode: --fast, wait scale=$TESTCEPTION_WAIT_SCALE, highlight=$TESTCEPTION_VISUAL_HIGHLIGHT"
printf 'run,exit_code,pipeline_status,crawl_hash_match,manifest_found,manifest_verification,coverage_summary_found,started_at,finished_at\n' \
  > "$OUT/run-status.csv"
failed=0
for ((i=1; i<=N_RUNS; i++)); do
  RUN_DIR="$OUT/run-$i"
  mkdir -p "$RUN_DIR"
  info "RUN $i/$N_RUNS | cleaning Petclinic Docker containers"
  if ! docker_reset "$RUN_DIR"; then
    echo "FAILED: Docker cleanup did not complete" | tee "$RUN_DIR/failure.txt"
    failed=1
    # Never attempt the next experiment with an unverified cleanup.
    break
  fi

  BEFORE_HASH="$(crawl_sha256)"
  if [[ "$BEFORE_HASH" != "$FROZEN_HASH" ]]; then
    echo "FAILED: canonical crawl changed BEFORE run $i" | tee "$RUN_DIR/failure.txt"
    failed=1
    break
  fi
  printf '%s\n' "$BEFORE_HASH" > "$RUN_DIR/crawl-before.sha256"
  # Snapshot existing validation directories; prevents accidentally attaching an older manifest.
  find "$VALIDATION" -mindepth 1 -maxdepth 1 -type d -name '*petclinic*' \
    -printf '%f\n' | LC_ALL=C sort > "$RUN_DIR/.validation-before.txt"
  STARTED_AT="$(date -Is)"
  touch "$RUN_DIR/.run-start-marker"

  info "RUN $i/$N_RUNS | executing run-with-manifest.sh petclinic --full --reuse-crawl --fast (headless is default)"
  # Log with tee, but keep the manifest runner's real exit code (not tee's).
  set +e
  ( cd "$ROOT" && bash "$WRAPPER" "$APP" --full --reuse-crawl --fast ) \
    2>&1 | tee "$RUN_DIR/console.log"
  RC=${PIPESTATUS[0]}
  set -e
  FINISHED_AT="$(date -Is)"
  printf '%s\n' "$RC" > "$RUN_DIR/exit-code.txt"

  # Preserve run-specific outputs BEFORE the next pass can overwrite them.
  copy_if_newer "$LEGACY" "$RUN_DIR/generated-tests/GeneratedTestSuiteFired.java" "$RUN_DIR/.run-start-marker"
  copy_if_newer "$SELENIUM4" "$RUN_DIR/generated-tests/GeneratedTestSuiteFiredTest.java" "$RUN_DIR/.run-start-marker"
  copy_if_newer "$RUN_LOG" "$RUN_DIR/execution-logs/petclinic-full-three-coverage.log" "$RUN_DIR/.run-start-marker"
  copy_newer_tree "$COVERAGE" "$RUN_DIR/coverage" "$RUN_DIR/.run-start-marker"

  # manifest_runner.py has historically written to experiments/validation/<timestamp>-petclinic-full.
  # Find each NEW directory, preserving every emitted manifest rather than assuming its exact name.
  mkdir -p "$RUN_DIR/manifest-archive"
  archived=0
  while IFS= read -r -d '' archive; do
    # Archive only directories that did not exist before THIS run.
    archive_name="$(basename "$archive")"
    if grep -Fxq -- "$archive_name" "$RUN_DIR/.validation-before.txt"; then
      continue
    fi
    cp -a -- "$archive" "$RUN_DIR/manifest-archive/"
    printf '%s\n' "$archive" >> "$RUN_DIR/manifest-archive-paths.txt"
    archived=$((archived+1))
  done < <(find "$VALIDATION" -mindepth 1 -maxdepth 1 -type d -name '*petclinic*' -print0)

  # Reject stale manifests, or new manifests that did NOT execute --fast.
  # Verification also makes sure the Python wrapper passed every requested flag.
  manifest_found="NO"
  manifest_verification="UNVERIFIED"
  manifest_audit="$RUN_DIR/manifest-verification.txt"
  if python3 - "$RUN_DIR/manifest-archive" "$STARTED_AT" "$FINISHED_AT" "$RUN_DIR/experiment-manifest.json"       > "$manifest_audit" <<'CHECK_MANIFEST'
import datetime as dt, json, sys
from pathlib import Path
archive, started, finished, target = map(Path, (sys.argv[1], sys.argv[2], sys.argv[3], sys.argv[4]))
start = dt.datetime.fromisoformat(str(started))
end = dt.datetime.fromisoformat(str(finished))
chosen = None
reason = []
for p in sorted(archive.rglob('*manifest*.json')):
    try:
        data = json.loads(p.read_text(encoding='utf-8'))
    except (OSError, ValueError):
        continue
    cmd = data.get('command') or []
    if not isinstance(cmd, list):
        continue
    try:
        timestamp = dt.datetime.fromisoformat(data['started_utc'].replace('Z', '+00:00'))
    except (KeyError, TypeError, ValueError):
        continue
    checks = {
        'application': data.get('app') == 'petclinic',
        'current_run_start': start <= timestamp < (end + dt.timedelta(seconds=1)),
        'full': '--full' in cmd,
        'reuse_crawl': '--reuse-crawl' in cmd,
        'headless': '--headed' not in cmd and str((data.get('log_summary') or {}).get('headless', 'true')).lower() == 'true',
        'fast': '--fast' in cmd,
        'completed': data.get('status') == 'COMPLETED',
        'runner_return_code_zero': data.get('runner_return_code') == 0,
    }
    if all(checks.values()):
        chosen = p
        print('manifest_source=' + str(p))
        print('experiment_id=' + str(data.get('experiment_id', 'UNKNOWN')))
        print('manifest_started_utc=' + str(data.get('started_utc', 'UNKNOWN')))
        print('command=' + ' '.join(map(str, cmd)))
        for key, value in checks.items(): print(f'{key}={"PASS" if value else "FAIL"}')
        break
    reason.append(str(p) + ' rejected: ' + ', '.join(k for k, ok in checks.items() if not ok))
if chosen is None:
    print('manifest_verification=FAIL')
    print('\n'.join(reason) if reason else 'No new manifest JSON found for this run')
    sys.exit(1)
target.write_bytes(chosen.read_bytes())
print('manifest_verification=PASS')
CHECK_MANIFEST
  then
    manifest_found="YES"
    manifest_verification="PASS"
  else
    manifest_verification="FAIL"
    failed=1
  fi
  summary_found="NO"
  [[ -f "$RUN_DIR/coverage/coverage-summary.json" ]] && summary_found="YES"
  AFTER_HASH="$(crawl_sha256)"
  printf '%s\n' "$AFTER_HASH" > "$RUN_DIR/crawl-after.sha256"
  crawl_match="YES"
  if [[ "$AFTER_HASH" != "$FROZEN_HASH" ]]; then crawl_match="NO"; failed=1; fi

  pipeline="PASS"
  if (( RC != 0 )) || [[ "$manifest_verification" != "PASS" || "$summary_found" != "YES" || "$crawl_match" != "YES" ]]; then
    pipeline="FAIL"; failed=1
  fi
  {
    echo "run=$i"
    echo "pipeline_status=$pipeline"
    echo "pipeline_exit_code=$RC"
    echo "canonical_crawl_match=$crawl_match"
    echo "manifest_found=$manifest_found"
    echo "manifest_verification=$manifest_verification"
    echo "new_manifest_archive_dirs=$archived"
    echo "new_coverage_summary_found=$summary_found"
    echo "database_reset_verification=UNVERIFIED"
    echo "started_at=$STARTED_AT"
    echo "finished_at=$FINISHED_AT"
  } > "$RUN_DIR/run-audit.txt"
  printf '%s,%s,%s,%s,%s,%s,%s,%s,%s\n' \
    "$i" "$RC" "$pipeline" "$crawl_match" "$manifest_found" "$manifest_verification" "$summary_found" \
    "$STARTED_AT" "$FINISHED_AT" >> "$OUT/run-status.csv"
  info "RUN $i: pipeline=$pipeline, fast_manifest=$manifest_verification, coverage=$summary_found, crawl_unchanged=$crawl_match"
  if [[ "$pipeline" != "PASS" ]]; then
    info "Stopping: run $i validation failed. See $RUN_DIR/manifest-verification.txt and console.log"
    break
  fi
done

# Generate a small advisor-friendly table without inventing missing coverage numbers.
python3 - "$OUT" <<'PY'
import csv, sys
from pathlib import Path
p=Path(sys.argv[1]); rows=list(csv.DictReader((p/'run-status.csv').open()))
lines=['# Petclinic — five-run reproducibility pilot','',
       '| Run | Pipeline | Crawl hash unchanged | Manifest | --fast verified | Coverage JSON |',
       '| --- | --- | --- | --- | --- | --- |']
for row in rows:
    lines.append('| {run} | {pipeline_status} | {crawl_hash_match} | {manifest_found} | {manifest_verification} | {coverage_summary_found} |'.format(**row))
lines += ['',
    'All runs use `--full --reuse-crawl --fast` with the same frozen crawler artifact; the manifest runner defaults to headless (no `--headed` argument).',
    'Petclinic Docker containers are removed before each run.',
    '**Important:** Container cleanup alone does not prove database reset. '
    'Named volumes/external databases require separate verification.',
    'Missing manifest or coverage artifacts are failures of the automated audit, not PASS.',
    'A manifest must be created inside that run and contain the `--fast` argument.']
(p/'reproducibility-audit.md').write_text('\n'.join(lines)+'\n')
PY

info "Completed experiment archive: $OUT"
info "Summary: $OUT/reproducibility-audit.md"
(( failed == 0 )) || fail "One or more runs failed (check run-status.csv and each console.log)"

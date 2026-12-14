#!/usr/bin/env bash
set -Eeuo pipefail
# Run one fresh Petclinic Testception NOHISTORY suite on EXISTING crawl.
# Archive its EXACT matching Selenium log and compute RQ6 step denominator.

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
APP=petclinic
RUNNER="$ROOT/run-testception.sh"
AUDITOR="$ROOT/rq6_step_audit.py"
CRAWL="$ROOT/dante/applications/$APP/localhost/crawl-with-inputs"
SELENIUM="$ROOT/dante/applications/$APP/testsuite-$APP-selenium4"
LEGACY_DIR="$ROOT/dante/applications/$APP/testsuite-$APP/src/main/java/tests"
SELENIUM_SRC="$SELENIUM/src/test/java/tests"
LOG="$ROOT/logs/$APP-full-three-coverage.log"
COVERAGE="$ROOT/coverage-results/$APP/selenium4-three-metrics"
STAMP="$(date +%Y%m%d-%H%M%S)"
OUT="$ROOT/experiments/RQ6-petclinic/$STAMP"

fail(){ printf 'ERROR: %s\n' "$*" >&2; exit 1; }
[[ -x "$RUNNER" ]] || fail "Script must be in repo root ($ROOT); run-testception.sh missing."
[[ -f "$AUDITOR" ]] || fail "Copy rq6_step_audit.py into $ROOT too."
[[ -s "$CRAWL/result.json" && -d "$CRAWL/doms" ]] || fail "Existing reusable crawl missing at $CRAWL"
grep -q -- '--reuse-crawl' "$RUNNER" || fail 'run-testception.sh does not advertise --reuse-crawl.'
[[ -n "${OPENROUTER_API_KEY:-}" ]] || fail 'OPENROUTER_API_KEY is not set in this terminal.'
for dep in python3 docker sha256sum flock; do command -v "$dep" >/dev/null || fail "$dep is missing"; done
docker info >/dev/null 2>&1 || fail 'Docker is not available.'

mkdir -p "$ROOT/experiments/RQ6-petclinic"
exec 9>"$ROOT/experiments/RQ6-petclinic/.rq6-lock"
flock -n 9 || fail 'Another RQ6 Petclinic job is running.'
mkdir -p "$OUT/previous-backup" "$OUT/generated-tests" "$OUT/coverage"

# Remove only old Petclinic-named containers. Never remove other applications.
mapfile -t old_ids < <(docker ps -aq --filter "name=$APP")
if ((${#old_ids[@]})); then
  echo "Cleaning only Petclinic-named containers: ${#old_ids[@]}"
  docker rm -f "${old_ids[@]}" >/dev/null
fi
# The Petclinic stack uses app, database and Tomcat ports; do not disrupt other workloads.
if command -v ss >/dev/null 2>&1; then
  busy="$(ss -H -ltn '( sport = :3000 or sport = :3306 or sport = :9966 )' || true)"
  if [[ -n "$busy" ]]; then
    echo "$busy" >&2
    fail 'Petclinic ports 3000/3306/9966 are occupied. Check: sudo ss -ltnp | grep -E ":(3000|3306|9966)". Do not kill other app runs.'
  fi
fi

# Preserve old outputs before any cleanup.
if [[ -f "$LOG" ]]; then mv "$LOG" "$OUT/previous-backup/"; fi
if [[ -d "$COVERAGE" ]]; then mv "$COVERAGE" "$OUT/previous-backup/selenium4-three-metrics"; fi
for item in "legacy:$LEGACY_DIR" "selenium:$SELENIUM_SRC"; do
  label="${item%%:*}"; dir="${item#*:}"
  mkdir -p "$OUT/previous-backup/$label"
  if [[ -d "$dir" ]]; then
    find "$dir" -maxdepth 1 -type f -name 'GeneratedTestSuite*.java' -exec mv -t "$OUT/previous-backup/$label" -- {} +
  fi
done
rm -rf "$SELENIUM/target"

# Never run Crawljax; hash crawl artifacts for a before/after integrity check.
CRAWL_HASH_BEFORE="$(cd "$CRAWL" && find result.json doms -type f -print0 | LC_ALL=C sort -z | xargs -0 sha256sum | sha256sum | awk '{print $1}')"
export TESTCEPTION_HISTORY_MODE=NOHISTORY
export TESTCEPTION_LLM_MODEL='openrouter/openai/gpt-4o-mini'
{
  echo "application=$APP"
  echo "model=$TESTCEPTION_LLM_MODEL"
  echo "history=NOHISTORY"
  echo "flags=--full --reuse-crawl --fast --progress --headless"
  echo "crawl_sha256=$CRAWL_HASH_BEFORE"
  echo "time=$(date -Is)"
} > "$OUT/experiment-config.txt"

echo "Running Petclinic; outputs: $OUT"
set +e
(cd "$ROOT" && "$RUNNER" "$APP" --full --reuse-crawl --fast --progress --headless) 2>&1 | tee "$OUT/run.log"
rc=${PIPESTATUS[0]}
set -e
printf '%s\n' "$rc" > "$OUT/exit-code.txt"

if [[ -f "$LOG" ]]; then cp "$LOG" "$OUT/$APP-full-three-coverage.log"; fi
if [[ -d "$COVERAGE" ]]; then
  cp -a "$COVERAGE/" "$OUT/coverage/"
fi
for item in "legacy:$LEGACY_DIR" "selenium:$SELENIUM_SRC"; do
  label="${item%%:*}"; dir="${item#*:}"
  if [[ -d "$dir" ]]; then
    mkdir -p "$OUT/generated-tests/$label"
    find "$dir" -maxdepth 1 -type f -name 'GeneratedTestSuite*.java' -exec cp -t "$OUT/generated-tests/$label" -- {} +
  fi
done
CRAWL_HASH_AFTER="$(cd "$CRAWL" && find result.json doms -type f -print0 | LC_ALL=C sort -z | xargs -0 sha256sum | sha256sum | awk '{print $1}')"
[[ "$CRAWL_HASH_BEFORE" == "$CRAWL_HASH_AFTER" ]] || fail "Crawl was modified; investigate $CRAWL before using results."
((rc==0)) || fail "Run failed (exit code $rc). Logs saved in $OUT"
[[ -s "$OUT/$APP-full-three-coverage.log" ]] || fail "Selenium log was not created; see $OUT/run.log"

python3 "$AUDITOR" --out "$OUT/petclinic-step-diagnostics.csv" \
  --pair "$APP" "$OUT/run.log" "$OUT/$APP-full-three-coverage.log" \
  || fail 'Run/coverage log pairing is not valid; inspect diagnostic output.'

printf '\n=========================================\n'
printf 'RQ6 Petclinic completed: %s\n' "$OUT"
printf 'Share these two files for RQ6:\n'
printf '  %s\n' "$OUT/run.log" "$OUT/$APP-full-three-coverage.log"
printf 'Summary: %s\n' "$OUT/petclinic-step-diagnostics.csv"
printf '=========================================\n'

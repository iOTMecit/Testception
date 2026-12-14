#!/usr/bin/env bash
set -u

APP="${1:-phoenix}"
MODE="${2:-LOCAL}"

MODE="$(printf '%s' "$MODE" | tr '[:lower:]' '[:upper:]')"
case "$MODE" in
  NOHISTORY|LOCAL|GLOBAL) ;;
  *)
    echo "Usage: $0 [app] [NOHISTORY|LOCAL|GLOBAL]"
    exit 2
    ;;
esac

ROOT="${TESTCEPTION_ROOT:-$HOME/workspace/Testception-github}"
RLM_DIR="$ROOT/Testception/rlm_project"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG_DIR="$ROOT/logs/history-smoke"
LOG="$LOG_DIR/${APP}-${MODE,,}-$STAMP.log"

mkdir -p "$LOG_DIR"

if [ ! -f "$RLM_DIR/mentor_orchestrator.py" ]; then
  echo "ERROR: mentor_orchestrator.py not found: $RLM_DIR/mentor_orchestrator.py"
  exit 2
fi

export TESTCEPTION_HISTORY_MODE="$MODE"
# Fixed shared conversational window for LOCAL/GLOBAL. NOHISTORY ignores it.
# Override explicitly only when running a separate sensitivity experiment.
export TESTCEPTION_HISTORY_MAX_TURNS="${TESTCEPTION_HISTORY_MAX_TURNS:-6}"

# Resolve an existing Testception Python environment.
PYTHON_BIN=""
if [ -n "${TESTCEPTION_PYTHON:-}" ] && [ -x "${TESTCEPTION_PYTHON}" ]; then
  PYTHON_BIN="$TESTCEPTION_PYTHON"
elif [ -n "${VIRTUAL_ENV:-}" ] && [ -x "$VIRTUAL_ENV/bin/python" ]; then
  PYTHON_BIN="$VIRTUAL_ENV/bin/python"
else
  for candidate in \
    "$ROOT/.venv/bin/python" \
    "$ROOT/venv/bin/python" \
    "$ROOT/rlm_env/bin/python" \
    "$HOME/rlm_env/bin/python" \
    "$HOME/rlm_project/rlm_env/bin/python"
  do
    if [ -x "$candidate" ] && \
       "$candidate" -c "import bs4, instructor, litellm, pydantic" >/dev/null 2>&1; then
      PYTHON_BIN="$candidate"
      break
    fi
  done
fi

if [ -z "$PYTHON_BIN" ] && python3 -c "import bs4, instructor, litellm, pydantic" >/dev/null 2>&1; then
  PYTHON_BIN="$(command -v python3)"
fi

if [ -z "$PYTHON_BIN" ]; then
  echo "ERROR: Testception Python environment could not be found."
  echo "Set TESTCEPTION_PYTHON=/path/to/venv/bin/python"
  exit 3
fi

START="$(date +%s)"

echo "============================================================"
echo " TESTCEPTION HISTORY SMOKE V3"
echo "============================================================"
echo "application       : $APP"
echo "history mode      : $TESTCEPTION_HISTORY_MODE"
echo "history max turns : $TESTCEPTION_HISTORY_MAX_TURNS"
echo "python            : $PYTHON_BIN"
echo "crawl             : existing crawl artifact (mentor only)"
echo "log               : $LOG"
echo "============================================================"

set +e
(
  cd "$RLM_DIR" &&
  "$PYTHON_BIN" mentor_orchestrator.py "$APP"
) 2>&1 | tee "$LOG"
RC=${PIPESTATUS[0]}
set -e

END="$(date +%s)"
ELAPSED="$((END - START))"
printf -v HH '%02d' $((ELAPSED / 3600))
printf -v MM '%02d' $(((ELAPSED % 3600) / 60))
printf -v SS '%02d' $((ELAPSED % 60))

CONTEXT_ERRORS=$(grep -c 'LLM çağrısı hata verdi:.*context_length_exceeded' "$LOG" 2>/dev/null || true)
ITER_LIMITS=$(grep -c 'State iteration limiti doldu' "$LOG" 2>/dev/null || true)
NO_PROGRESS=$(grep -c 'NO_PROGRESS_SUPPRESSED' "$LOG" 2>/dev/null || true)

# Archive exact generated suites from this mode before another mode overwrites them.
ARCHIVE="$ROOT/experiments/history-rq2-smoke/$STAMP/$APP/${MODE,,}"
mkdir -p "$ARCHIVE"
cp "$LOG" "$ARCHIVE/run.log"

for src in \
  "$ROOT/dante/applications/$APP/testsuite-$APP/src/main/java/tests/GeneratedTestSuiteChecked.java" \
  "$ROOT/dante/applications/$APP/testsuite-$APP/src/main/java/tests/GeneratedTestSuiteFired.java" \
  "$ROOT/dante/applications/$APP/testsuite-$APP/src/main/java/tests/GeneratedTestSuiteCheckedCoverage.java" \
  "$ROOT/dante/applications/$APP/testsuite-$APP/src/main/java/tests/GeneratedTestSuiteFiredCoverage.java"
do
  [ -f "$src" ] && cp "$src" "$ARCHIVE/"
done

echo
echo "============================================================"
echo " HISTORY PATCH DIAGNOSTICS V3"
echo "============================================================"
echo "exit code          : $RC"
echo "mentor wall time   : $HH:$MM:$SS"
echo "history contexts   : $(grep -c 'HISTORY_CONTEXT' "$LOG" 2>/dev/null || true)"
echo "history commits    : $(grep -c 'HISTORY_COMMIT |' "$LOG" 2>/dev/null || true)"
echo "commit skipped     : $(grep -c 'HISTORY_COMMIT_SKIPPED' "$LOG" 2>/dev/null || true)"
echo "no-progress blocks : $NO_PROGRESS"
echo "context errors     : $CONTEXT_ERRORS"
echo "iteration limits   : $ITER_LIMITS"
echo
grep -E \
  'TESTCEPTION_HISTORY_MODE=|NO_PROGRESS_SUPPRESSED|HISTORY_SUMMARY|TOPLAM .*LLM-TABANLI|RESULT.JSON EDGE EXHAUSTION|Valid scenarios:' \
  "$LOG" \
  | tail -80 || true

echo
echo "ARCHIVED TO : $ARCHIVE"
echo "SEND THIS LOG: $LOG"
exit "$RC"

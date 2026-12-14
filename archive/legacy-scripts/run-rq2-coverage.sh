#!/usr/bin/env bash
set -euo pipefail

ROOT="$HOME/workspace/Testception-github"
APP="phoenix"

LOCAL_ARCHIVE="$ROOT/experiments/history-rq2-smoke/20260923-151802/phoenix/local"
GLOBAL_ARCHIVE="$ROOT/experiments/history-rq2-smoke/20260923-152816/phoenix/global"
NOHISTORY_ARCHIVE="$ROOT/experiments/history-rq2-smoke/20260923-153542/phoenix/nohistory"

SOURCE_DIR="$ROOT/dante/applications/$APP/testsuite-$APP/src/main/java/tests"
SELENIUM4_SUITE="$ROOT/dante/applications/$APP/testsuite-$APP-selenium4/src/test/java/tests/GeneratedTestSuiteFiredTest.java"

OUT_ROOT="$ROOT/experiments/history-rq2-coverage"
mkdir -p "$OUT_ROOT"

run_mode() {
    MODE="$1"
    ARCHIVE="$2"
    EXPECTED_TESTS="$3"

    MODE_LC=$(echo "$MODE" | tr '[:upper:]' '[:lower:]')
    OUT="$OUT_ROOT/$MODE_LC"

    mkdir -p "$OUT"

    echo
    echo "============================================================"
    echo " RQ2 COVERAGE: $MODE"
    echo " Expected tests: $EXPECTED_TESTS"
    echo "============================================================"

    if [ ! -f "$ARCHIVE/GeneratedTestSuiteChecked.java" ]; then
        echo "ERROR: archived suite bulunamadı:"
        echo "$ARCHIVE/GeneratedTestSuiteChecked.java"
        exit 1
    fi

    echo
    echo "[1] Restoring archived $MODE suite..."

    cp \
      "$ARCHIVE/GeneratedTestSuiteChecked.java" \
      "$SOURCE_DIR/GeneratedTestSuiteChecked.java"

    if [ -f "$ARCHIVE/GeneratedTestSuiteCheckedCoverage.java" ]; then
        cp \
          "$ARCHIVE/GeneratedTestSuiteCheckedCoverage.java" \
          "$SOURCE_DIR/GeneratedTestSuiteCheckedCoverage.java"
    fi

    echo
    echo "[2] Rebuilding Selenium4 bridge..."

    cd "$ROOT"

    python3 scripts/prepare-selenium4-suite.py "$APP" \
      2>&1 | tee "$OUT/prepare-selenium4.log"

    if [ ! -f "$SELENIUM4_SUITE" ]; then
        echo "ERROR: Selenium4 suite oluşturulamadı:"
        echo "$SELENIUM4_SUITE"
        exit 1
    fi

    cp "$SELENIUM4_SUITE" "$OUT/GeneratedTestSuiteFiredTest.java"

    echo
    echo "[3] Cleaning Phoenix coverage container / port..."

    docker rm -f phoenix-testception-coverage >/dev/null 2>&1 || true

    PORT_CONTAINERS=$(docker ps -q --filter "publish=4000" || true)

    if [ -n "$PORT_CONTAINERS" ]; then
        docker rm -f $PORT_CONTAINERS >/dev/null 2>&1 || true
    fi

    echo
    echo "[4] Running coverage for $MODE..."

    ./run-testception.sh "$APP" \
        --coverage \
        --fast \
        --progress \
        --headless \
        2>&1 | tee "$OUT/runner.log"

    if [ -f "$ROOT/logs/phoenix-full-three-coverage.log" ]; then
        cp \
          "$ROOT/logs/phoenix-full-three-coverage.log" \
          "$OUT/phoenix-three-coverage.log"
    fi

    echo
    echo "============================================================"
    echo " RESULT: $MODE"
    echo "============================================================"

    grep -E \
      'DANTE-compatible coverage|Modern application coverage|Raw bundle coverage|Generated test execution|Total runner time|TESTCEPTION_PROGRESS_COMPLETE' \
      "$OUT/runner.log" \
      | tail -20 || true

    echo
    echo "Saved to: $OUT"
}

run_mode "NOHISTORY" "$NOHISTORY_ARCHIVE" 114
run_mode "LOCAL"     "$LOCAL_ARCHIVE"     95
run_mode "GLOBAL"    "$GLOBAL_ARCHIVE"    39

echo
echo "============================================================"
echo " ALL RQ2 COVERAGE RUNS COMPLETE"
echo "============================================================"

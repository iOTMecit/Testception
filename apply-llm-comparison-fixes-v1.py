#!/usr/bin/env python3
from pathlib import Path
import re
import shutil

ROOT = Path.cwd()
WORKER = ROOT / "Testception/rlm_project/worker_agent.py"
BRIDGE = ROOT / "scripts/prepare-selenium4-suite.py"
RUNNER = ROOT / "run-llm-comparison-with-metrics.sh"

for p in (WORKER, BRIDGE, RUNNER):
    if not p.is_file():
        raise SystemExit(f"Missing required file: {p}")

def backup(p: Path, suffix: str):
    b = p.with_name(p.name + suffix)
    if not b.exists():
        shutil.copy2(p, b)
    return b

# ---------------------------------------------------------------------------
# 1) Cross-model shorthand normalization in Worker
# ---------------------------------------------------------------------------
worker = WORKER.read_text(encoding="utf-8")
worker_marker = "# TESTCEPTION_CROSS_MODEL_ACTION_SHORTHAND_V1"

if worker_marker not in worker:
    backup(WORKER, ".bak-cross-model-shorthand-v1")

    if "from pydantic import BaseModel, Field, field_validator" not in worker:
        worker = worker.replace(
            "from pydantic import BaseModel, Field",
            "from pydantic import BaseModel, Field, field_validator",
            1,
        )

    class_pattern = re.compile(
        r"class TestDecision\(BaseModel\):\n"
        r"(?P<body>(?:[ \t]+.*\n)+?)"
        r"(?=\n#|\ndef |\nclass |\Z)",
        re.M,
    )
    m = class_pattern.search(worker)
    if not m:
        raise SystemExit("Could not locate TestDecision class.")

    body = m.group("body")
    if "actions: list[TestAction]" not in body:
        raise SystemExit("TestDecision.actions field not found.")

    validator = '''
    # TESTCEPTION_CROSS_MODEL_ACTION_SHORTHAND_V1
    # Normalize only serialization shorthand such as "click el_2".
    # The LLM's chosen action and selected element are preserved.
    @field_validator("actions", mode="before")
    @classmethod
    def normalize_action_shorthand(cls, value):
        if not isinstance(value, list):
            return value

        normalized = []
        for item in value:
            if not isinstance(item, str):
                normalized.append(item)
                continue

            raw = item.strip()

            if raw.upper() == "BACKTRACK":
                normalized.append({
                    "selected_id": "NONE",
                    "robust_xpath": "",
                    "action": "BACKTRACK",
                    "input_value": "",
                })
                continue

            match = re.fullmatch(
                r"(?i)(click|input|select)\\s+(el_\\d+)(?:\\s+(.+))?",
                raw,
            )

            if not match:
                normalized.append(item)
                continue

            action, selected_id, trailing = match.groups()
            normalized.append({
                "selected_id": selected_id,
                "robust_xpath": "",
                "action": action.lower(),
                "input_value": (trailing or "").strip(),
            })

        return normalized
'''

    insert_at = m.end("body")
    worker = worker[:insert_at] + validator + worker[insert_at:]
    WORKER.write_text(worker, encoding="utf-8")
    print("PATCHED worker:", WORKER)
else:
    print("ALREADY worker:", WORKER)

# ---------------------------------------------------------------------------
# 2) Atomic browser replacement + CDP rebind retry in bridge
# ---------------------------------------------------------------------------
bridge = BRIDGE.read_text(encoding="utf-8")
bridge_marker = "TESTCEPTION_BROWSER_REBIND_RETRY_V1"

if bridge_marker not in bridge:
    backup(BRIDGE, ".bak-browser-rebind-retry-v1")

    start_token = "\tprivate static void recycleBrowser(String reason) {"
    end_token = "\n\tprivate static void ensureDriverAvailableForStep()"

    start = bridge.find(start_token)
    end = bridge.find(end_token, start + 1)

    if start < 0 or end < 0:
        raise SystemExit("Could not locate recycleBrowser() block in bridge.")

    replacement = '''\tprivate static void recycleBrowser(String reason) {
\t\tSystem.out.println(
\t\t\t"SELENIUM4_BROWSER_RECYCLE_START | reason=" + reason
\t\t\t+ " | testsStarted=" + testsStarted
\t\t);

\t\tboolean oldDriverBroken = driverBroken;
\t\tWebDriver oldDriver = driver;

\t\tif (!oldDriverBroken && jsCoverage != null) {
\t\t\ttry {
\t\t\t\tjsCoverage.prepareForBrowserRecycle();
\t\t\t} catch (RuntimeException prepareError) {
\t\t\t\toldDriverBroken = true;
\t\t\t\tdriverBroken = true;
\t\t\t\tSystem.out.println(
\t\t\t\t\t"SELENIUM4_OLD_COVERAGE_PREPARE_WARNING | "
\t\t\t\t\t+ prepareError.getClass().getSimpleName()
\t\t\t\t\t+ " | "
\t\t\t\t\t+ String.valueOf(prepareError.getMessage())
\t\t\t\t);
\t\t\t}
\t\t}

\t\t/*
\t\t * TESTCEPTION_BROWSER_REBIND_RETRY_V1
\t\t * Treat Chrome creation + HasCdp validation + coverage rebind
\t\t * as one atomic replacement transaction.
\t\t */
\t\tWebDriver replacementDriver = null;
\t\tRuntimeException lastReplacementError = null;

\t\tfor (int attempt = 1; attempt <= 3; attempt++) {
\t\t\tWebDriver candidate = null;
\t\t\ttry {
\t\t\t\tcandidate = createChromeDriver();

\t\t\t\tif (!(candidate instanceof HasCdp)) {
\t\t\t\t\tthrow new IllegalStateException(
\t\t\t\t\t\t"Fresh Chrome driver does not implement HasCdp"
\t\t\t\t\t);
\t\t\t\t}

\t\t\t\tjsCoverage.rebindToNewDriver((HasCdp) candidate);
\t\t\t\treplacementDriver = candidate;
\t\t\t\tlastReplacementError = null;
\t\t\t\tbreak;
\t\t\t} catch (RuntimeException replacementError) {
\t\t\t\tlastReplacementError = replacementError;

\t\t\t\tSystem.out.println(
\t\t\t\t\t"SELENIUM4_BROWSER_REBIND_RETRY | attempt="
\t\t\t\t\t+ attempt
\t\t\t\t\t+ " | "
\t\t\t\t\t+ replacementError.getClass().getSimpleName()
\t\t\t\t\t+ " | "
\t\t\t\t\t+ String.valueOf(replacementError.getMessage())
\t\t\t\t);

\t\t\t\tif (candidate != null) {
\t\t\t\t\ttry {
\t\t\t\t\t\tcandidate.quit();
\t\t\t\t\t} catch (Exception ignored) {
\t\t\t\t\t}
\t\t\t\t}

\t\t\t\tif (attempt < 3) {
\t\t\t\t\ttry {
\t\t\t\t\t\tThread.sleep(750L);
\t\t\t\t\t} catch (InterruptedException interrupted) {
\t\t\t\t\t\tThread.currentThread().interrupt();
\t\t\t\t\t\tthrow new RuntimeException(
\t\t\t\t\t\t\t"Interrupted while retrying browser coverage rebind",
\t\t\t\t\t\t\tinterrupted
\t\t\t\t\t\t);
\t\t\t\t\t}
\t\t\t\t}
\t\t\t}
\t\t}

\t\tif (replacementDriver == null) {
\t\t\tif (lastReplacementError != null) {
\t\t\t\tthrow lastReplacementError;
\t\t\t}
\t\t\tthrow new IllegalStateException(
\t\t\t\t"Unable to create and bind replacement Chrome driver"
\t\t\t);
\t\t}

\t\tif (oldDriver != null && oldDriver != replacementDriver) {
\t\t\tif (!oldDriverBroken) {
\t\t\t\ttry {
\t\t\t\t\toldDriver.quit();
\t\t\t\t} catch (Exception e) {
\t\t\t\t\tSystem.out.println(
\t\t\t\t\t\t"SELENIUM4_OLD_DRIVER_QUIT_WARNING | " + e
\t\t\t\t\t);
\t\t\t\t}
\t\t\t} else {
\t\t\t\tSystem.out.println(
\t\t\t\t\t"SELENIUM4_OLD_DRIVER_QUIT_SKIPPED | "
\t\t\t\t\t+ "reason=DRIVER_UNRESPONSIVE"
\t\t\t\t);
\t\t\t}
\t\t}

\t\tdriver = replacementDriver;
\t\tdriverBroken = false;

\t\tSystem.out.println(
\t\t\t"SELENIUM4_BROWSER_RECYCLE_DONE | reason=" + reason
\t\t);
\t}
'''

    bridge = bridge[:start] + replacement + bridge[end:]
    BRIDGE.write_text(bridge, encoding="utf-8")
    print("PATCHED bridge:", BRIDGE)
else:
    print("ALREADY bridge:", BRIDGE)

# ---------------------------------------------------------------------------
# 3) Comparison runner: continue after ZERO_TESTS / bridge failure
# ---------------------------------------------------------------------------
runner = RUNNER.read_text(encoding="utf-8")
runner_marker = "# TESTCEPTION_LLM_COMPARISON_FAILURE_ISOLATION_V1"

if runner_marker not in runner:
    backup(RUNNER, ".bak-failure-isolation-v1")

    mkdir_anchor = 'mkdir -p "$OUT/runs" "$OUT/workspace-backup"'
    if mkdir_anchor not in runner:
        raise SystemExit("Comparison output mkdir anchor not found.")

    preserve = '''mkdir -p "$OUT/runs" "$OUT/workspace-backup"

# TESTCEPTION_LLM_COMPARISON_FAILURE_ISOLATION_V1
BACKUP_LEGACY="$OUT/workspace-backup/GeneratedTestSuiteFired.java"
BACKUP_SELENIUM="$OUT/workspace-backup/GeneratedTestSuiteFiredTest.java"

[[ -f "$LEGACY" ]] && cp -f "$LEGACY" "$BACKUP_LEGACY"
[[ -f "$SEL_TEST" ]] && cp -f "$SEL_TEST" "$BACKUP_SELENIUM"

restore_comparison_workspace() {
  set +e
  [[ -f "$BACKUP_LEGACY" ]] && cp -f "$BACKUP_LEGACY" "$LEGACY"
  [[ -f "$BACKUP_SELENIUM" ]] && cp -f "$BACKUP_SELENIUM" "$SEL_TEST"
  set -e
}

trap restore_comparison_workspace EXIT'''

    runner = runner.replace(mkdir_anchor, preserve, 1)

    old = '''  TESTS="$(count_tests "$LEGACY")"
  cp -f "$LEGACY" "$RUN/GeneratedTestSuiteFired.java"

  python "$BRIDGE" "$LEGACY" "$SEL_SUITE" 2>&1 | tee "$RUN/bridge.log"
  SELTESTS="$(count_tests "$SEL_TEST")"

  rm -rf "$LIVE"'''

    new = '''  TESTS="$(count_tests "$LEGACY")"
  cp -f "$LEGACY" "$RUN/GeneratedTestSuiteFired.java"

  if [[ "$TESTS" -le 0 ]]; then
    echo "MODEL RESULT: ZERO_TESTS — continuing with next model."
    printf '%s\\tZERO_TESTS\\t0\\tNA\\tNA\\tNA\\t%s\\t%s\\t%s\\t%s\\t%s\\t%s\\t%s\\t%s\\tNA\\t%s\\tNA\\n' \\
      "$LABEL" "$MIN" "$CALLS" "$PT" "$CT" "$TPC" "$COST" "$LAT" "$FAILS" "$HMS" \\
      >> "$OUT/comparison.tsv"
    continue
  fi

  set +e
  python "$BRIDGE" "$LEGACY" "$SEL_SUITE" 2>&1 | tee "$RUN/bridge.log"
  BRC=${PIPESTATUS[0]}
  set -e

  if [[ "$BRC" -ne 0 || ! -f "$SEL_TEST" ]]; then
    echo "MODEL RESULT: BRIDGE_FAILED — continuing with next model."
    printf '%s\\tBRIDGE_FAILED\\t%s\\tNA\\tNA\\tNA\\t%s\\t%s\\t%s\\t%s\\t%s\\t%s\\t%s\\t%s\\tNA\\t%s\\tNA\\n' \\
      "$LABEL" "$TESTS" "$MIN" "$CALLS" "$PT" "$CT" "$TPC" "$COST" "$LAT" "$FAILS" "$HMS" \\
      >> "$OUT/comparison.tsv"
    continue
  fi

  SELTESTS="$(count_tests "$SEL_TEST")"

  if [[ "$SELTESTS" != "$TESTS" ]]; then
    echo "MODEL RESULT: COUNT_MISMATCH — continuing with next model."
    printf '%s\\tCOUNT_MISMATCH\\t%s\\tNA\\tNA\\tNA\\t%s\\t%s\\t%s\\t%s\\t%s\\t%s\\t%s\\t%s\\tNA\\t%s\\tNA\\n' \\
      "$LABEL" "$SELTESTS" "$MIN" "$CALLS" "$PT" "$CT" "$TPC" "$COST" "$LAT" "$FAILS" "$HMS" \\
      >> "$OUT/comparison.tsv"
    continue
  fi

  rm -rf "$LIVE"'''

    if old not in runner:
        raise SystemExit(
            "Expected bridge block not found in comparison runner."
        )

    runner = runner.replace(old, new, 1)
    RUNNER.write_text(runner, encoding="utf-8")
    print("PATCHED runner:", RUNNER)
else:
    print("ALREADY runner:", RUNNER)

print()
print("Done. Run:")
print("  python3 -m py_compile Testception/rlm_project/worker_agent.py")
print("  python3 -m py_compile scripts/prepare-selenium4-suite.py")
print("  bash -n run-llm-comparison-with-metrics.sh")

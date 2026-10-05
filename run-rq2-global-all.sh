#!/usr/bin/env bash
set -uo pipefail

ROOT="${ROOT:-$HOME/workspace/Testception-github}"
APPS=(dimeshift petclinic phoenix retroboard splittypie ecommerce)
STAMP="$(date +%Y%m%d-%H%M%S)"
OUT_DIR="$ROOT/experiments/rq2-global-$STAMP"
SUMMARY_CSV="$OUT_DIR/global-results.csv"
SUMMARY_MD="$OUT_DIR/global-results.md"

mkdir -p "$OUT_DIR" "$ROOT/logs"

if [[ ! -x "$ROOT/run-testception.sh" ]]; then
  echo "ERROR: run-testception.sh not found/executable under: $ROOT" >&2
  exit 1
fi

if ! grep -q "HISTORY_BUDGET" "$ROOT/Testception/rlm_project/worker_agent.py"; then
  echo "ERROR: adaptive LOCAL/GLOBAL worker is not active as worker_agent.py" >&2
  exit 1
fi

if ! grep -q "HISTORY_RETENTION_SUMMARY" "$ROOT/Testception/rlm_project/mentor_orchestrator.py"; then
  echo "ERROR: adaptive LOCAL/GLOBAL mentor is not active as mentor_orchestrator.py" >&2
  exit 1
fi

if [[ -z "${TESTCEPTION_LLM_MODEL:-}" ]]; then
  echo "ERROR: TESTCEPTION_LLM_MODEL is not set." >&2
  exit 1
fi

if [[ -z "${OPENROUTER_API_KEY:-}" ]]; then
  echo "ERROR: OPENROUTER_API_KEY is not set." >&2
  exit 1
fi

export TESTCEPTION_HISTORY_MODE=GLOBAL

printf '%s\n' 'Mode,Application,Generated Tests,DANTE-compatible (%),Modern Application (%),Raw Bundle (%),LLM Generation,Test Execution,LLM Calls,Cost ($)' > "$SUMMARY_CSV"

echo "============================================================"
echo " RQ2 GLOBAL ALL-APPLICATION RUN"
echo "============================================================"
echo "Root      : $ROOT"
echo "Mode      : $TESTCEPTION_HISTORY_MODE"
echo "Apps      : ${APPS[*]}"
echo "Output dir: $OUT_DIR"
echo "============================================================"

for app in "${APPS[@]}"; do
  echo
  echo "################################################################"
  echo "### GLOBAL / $app"
  echo "################################################################"

  metrics="$OUT_DIR/${app}-global-llm-metrics.jsonl"
  log="$OUT_DIR/${app}-global-adaptive-full.log"
  rm -f "$metrics" "$log"
  export TESTCEPTION_LLM_METRICS_FILE="$metrics"

  cd "$ROOT" || exit 1

  set +e
  ./run-testception.sh "$app" --full --fast --progress --headless \
    2>&1 | tee "$log"
  run_status=${PIPESTATUS[0]}
  set -e

  python3 - "$app" "$log" "$metrics" "$SUMMARY_CSV" "$run_status" <<'PY'
import csv
import json
import re
import sys
from pathlib import Path

app, log_path, metrics_path, csv_path, status_raw = sys.argv[1:]
status = int(status_raw)
text = Path(log_path).read_text(encoding="utf-8", errors="ignore") if Path(log_path).exists() else ""

def last_match(pattern, default="N/A"):
    matches = re.findall(pattern, text, flags=re.MULTILINE)
    if not matches:
        return default
    value = matches[-1]
    if isinstance(value, tuple):
        value = value[-1]
    return str(value).strip()

# Final generated Selenium4 count is the most useful "Generated Tests" value.
generated = last_match(r"Generated Selenium4 tests:\s*(\d+)")
if generated == "N/A":
    generated = last_match(r"Valid scenarios:\s*(\d+)")

# Prefer the final three-metric summary lines.
dante = last_match(r"^DANTE-compatible\s*:\s*([0-9.]+)%")
modern = last_match(r"^Modern application\s*:\s*([0-9.]+)%")
raw = last_match(r"^Raw bundle\s*:\s*([0-9.]+)%")

llm_time = last_match(r"^LLM scenario generation\s*:\s*([^\r\n]+)")
test_time = last_match(r"^Generated test execution\s*:\s*([^\r\n]+)")

rows = []
mp = Path(metrics_path)
if mp.exists():
    for line in mp.read_text(encoding="utf-8", errors="ignore").splitlines():
        line = line.strip()
        if not line:
            continue
        try:
            obj = json.loads(line)
        except Exception:
            continue
        if obj.get("event") == "llm_call":
            rows.append(obj)

# Low-level provider calls, including Instructor retries and failed calls.
llm_calls = len(rows)
cost = 0.0
for row in rows:
    value = row.get("cost_usd")
    if value is None:
        continue
    try:
        cost += float(value)
    except Exception:
        pass

# Preserve the requested table schema. If the run failed, missing values stay N/A.
record = [
    "Global",
    app,
    generated,
    dante,
    modern,
    raw,
    llm_time,
    test_time,
    str(llm_calls),
    f"{cost:.6f}",
]

with open(csv_path, "a", encoding="utf-8", newline="") as f:
    csv.writer(f).writerow(record)

print("\n--- GLOBAL METRIC SUMMARY /", app, "---")
print("Run status          :", status)
print("Generated Tests     :", generated)
print("DANTE-compatible    :", dante)
print("Modern Application  :", modern)
print("Raw Bundle          :", raw)
print("LLM Generation      :", llm_time)
print("Test Execution      :", test_time)
print("LLM Calls           :", llm_calls)
print("Cost ($)            :", f"{cost:.6f}")
print("Metrics file        :", metrics_path)
print("Full run log        :", log_path)
PY

done

python3 - "$SUMMARY_CSV" "$SUMMARY_MD" <<'PY'
import csv
import sys
from pathlib import Path

csv_path, md_path = sys.argv[1:]
with open(csv_path, encoding="utf-8", newline="") as f:
    rows = list(csv.reader(f))

if not rows:
    raise SystemExit(0)

headers = rows[0]
data = rows[1:]

def esc(v):
    return str(v).replace("|", "\\|")

lines = []
lines.append("# RQ2 GLOBAL Results")
lines.append("")
lines.append("| " + " | ".join(esc(x) for x in headers) + " |")
lines.append("| " + " | ".join("---" for _ in headers) + " |")
for row in data:
    lines.append("| " + " | ".join(esc(x) for x in row) + " |")

Path(md_path).write_text("\n".join(lines) + "\n", encoding="utf-8")
print("\n" + "\n".join(lines))
PY

echo
echo "============================================================"
echo " GLOBAL RUN COMPLETE"
echo "============================================================"
echo "CSV : $SUMMARY_CSV"
echo "MD  : $SUMMARY_MD"
echo "Logs: $OUT_DIR"
echo "============================================================"

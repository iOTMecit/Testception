#!/usr/bin/env bash
set -Eeuo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
BASE="$ROOT_DIR/run-llm-comparison.sh"
PATCH="$ROOT_DIR/apply-llm-resource-metrics-v1.py"

[[ -x "$BASE" ]] || {
  echo "ERROR: $BASE not found or not executable." >&2
  exit 1
}

[[ -f "$PATCH" ]] || {
  echo "ERROR: $PATCH not found." >&2
  exit 1
}

cd "$ROOT_DIR"
python3 "$PATCH"

# Find the newest comparison directory before execution.
BEFORE="$(
  find experiments/petclinic/llm-comparison \
    -mindepth 1 -maxdepth 1 -type d \
    -printf '%T@ %p\n' 2>/dev/null \
    | sort -nr \
    | head -1 \
    | cut -d' ' -f2- \
    || true
)"

# Exporting this variable activates metrics collection in worker_agent.py.
# The base script will be launched once per model, so we need each model's
# metric path. To accomplish this without changing the base script, run the
# four models explicitly below using the same canonical crawl.
#
# This V2 script therefore replaces the old comparison runner's model loop
# with an embedded fixed-crawl comparison and resource aggregation.

APP="petclinic"
RLM_DIR="$ROOT_DIR/Testception/rlm_project"
VENV="$RLM_DIR/.venv-selenium4"
REQ="$ROOT_DIR/requirements.txt"
DANTE="$ROOT_DIR/dante"
CRAWL="$DANTE/applications/$APP/localhost/crawl-with-inputs"
LEGACY="$DANTE/applications/$APP/testsuite-$APP/src/main/java/tests/GeneratedTestSuiteFired.java"
SEL_SUITE="$DANTE/applications/$APP/testsuite-$APP-selenium4"
SEL_TEST="$SEL_SUITE/src/test/java/tests/GeneratedTestSuiteFiredTest.java"
BRIDGE="$ROOT_DIR/scripts/prepare-selenium4-suite.py"
LIVE="$ROOT_DIR/coverage-results/$APP/selenium4-three-metrics"

STAMP="$(date +%Y%m%d-%H%M%S)"
OUT="$ROOT_DIR/experiments/$APP/llm-comparison/$STAMP"
mkdir -p "$OUT/runs" "$OUT/workspace-backup"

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

trap restore_comparison_workspace EXIT

MODELS=(
  "GPT-4o-mini|openrouter/openai/gpt-4o-mini|gpt-4o-mini"
  "Gemini 2.5 Flash|openrouter/google/gemini-2.5-flash|gemini-2.5-flash"
  "Claude Haiku 4.5|openrouter/anthropic/claude-haiku-4.5|claude-haiku-4.5"
  "DeepSeek V3.2|openrouter/deepseek/deepseek-v3.2|deepseek-v3.2"
)

[[ -f "$CRAWL/result.json" ]] || {
  echo "ERROR: Existing Petclinic crawl not found." >&2
  exit 1
}
[[ -d "$CRAWL/doms" ]] || {
  echo "ERROR: Existing Petclinic DOM states not found." >&2
  exit 1
}

if [[ -z "${OPENROUTER_API_KEY:-}" ]]; then
  read -rsp "OpenRouter API Key: " OPENROUTER_API_KEY
  echo
  export OPENROUTER_API_KEY
fi

[[ -d "$VENV" ]] || python3 -m venv "$VENV"
source "$VENV/bin/activate"
python -m pip install --disable-pip-version-check -r "$REQ"

export TESTCEPTION_STATE_ITERATIONS="${TESTCEPTION_STATE_ITERATIONS:-20}"
export TESTCEPTION_MAX_DEPTH="${TESTCEPTION_MAX_DEPTH:-0}"
export TESTCEPTION_WORKER_MAX_TOKENS="${TESTCEPTION_WORKER_MAX_TOKENS:-2200}"

digest() {
python3 - "$CRAWL" <<'PY'
from pathlib import Path
import hashlib,sys
root=Path(sys.argv[1])
files=[root/"result.json"]
files += [p for p in (root/"doms").rglob("*") if p.is_file()]
h=hashlib.sha256()
for p in sorted(files, key=lambda x:str(x.relative_to(root))):
    h.update(str(p.relative_to(root)).encode()); h.update(b"\0")
    h.update(p.read_bytes()); h.update(b"\0")
print(h.hexdigest())
PY
}

CANON="$(digest)"
echo "$CANON" > "$OUT/canonical-crawl.sha256"

printf '%s\n' \
'Model	Status	Generated Tests	DANTE-compatible (%)	Modern Application (%)	Raw Bundle (%)	Time (min)	LLM calls	Prompt tokens	Completion tokens	Tokens/call	Cost ($)	Decision-cycle latency (s)	Failed LLM calls	STEP_SKIPPED	LLM Time	Execution Time' \
> "$OUT/comparison.tsv"

count_tests() {
  local count
  count="$(grep -Ec 'public void test[0-9]{3}\(' "$1" 2>/dev/null || true)"
  echo "${count:-0}"
}

summary_metric() {
python3 - "$1" "$2" <<'PY'
from pathlib import Path
import re,sys
p=Path(sys.argv[1]); key=sys.argv[2]
if not p.is_file(): print("NA"); raise SystemExit
t=p.read_text(errors="replace")
pat={
"dante":r"DANTE-compatible coverage\s*\|\s*\*\*([0-9.]+)%",
"modern":r"Modern application coverage\s*\|\s*\*\*([0-9.]+)%",
"raw":r"Raw bundle coverage\s*\|\s*\*\*([0-9.]+)%"}[key]
m=re.search(pat,t,re.I)
print(m.group(1) if m else "NA")
PY
}

resource_summary() {
python3 - "$1" <<'PY'
from pathlib import Path
import json,statistics,sys
rs=[]
p=Path(sys.argv[1])
if p.is_file():
    for line in p.read_text(errors="replace").splitlines():
        try: r=json.loads(line)
        except Exception: continue
        if r.get("event")=="llm_call": rs.append(r)
calls=len(rs)
failed=sum(r.get("status")!="success" for r in rs)
lat=[float(r["latency_seconds"]) for r in rs if r.get("latency_seconds") is not None]
pv=[r["prompt_tokens"] for r in rs if r.get("prompt_tokens") is not None]
cv=[r["completion_tokens"] for r in rs if r.get("completion_tokens") is not None]
costv=[r["cost_usd"] for r in rs if r.get("cost_usd") is not None]
p=sum(map(int,pv)) if pv else None
c=sum(map(int,cv)) if cv else None
tpc=((p+c)/calls) if calls and p is not None and c is not None else None
cost=sum(map(float,costv)) if costv else None
med=statistics.median(lat) if lat else None
print("\t".join([
 str(calls),
 str(p) if p is not None else "NA",
 str(c) if c is not None else "NA",
 f"{tpc:.2f}" if tpc is not None else "NA",
 f"{cost:.8f}" if cost is not None else "NA",
 f"{med:.3f}" if med is not None else "NA",
 str(failed)]))
PY
}

for spec in "${MODELS[@]}"; do
  IFS='|' read -r LABEL MODEL SAFE <<< "$spec"
  RUN="$OUT/runs/$SAFE"
  mkdir -p "$RUN"

  [[ "$(digest)" == "$CANON" ]] || {
    echo "ERROR: crawl changed before $LABEL" >&2
    exit 1
  }

  echo
  echo "============================================================"
  echo "$LABEL"
  echo "============================================================"

  export TESTCEPTION_LLM_MODEL="$MODEL"
  export TESTCEPTION_LLM_METRICS_FILE="$RUN/llm-calls.jsonl"
  : > "$TESTCEPTION_LLM_METRICS_FILE"

  START="$(date +%s)"
  set +e
  (cd "$RLM_DIR" && python mentor_orchestrator.py "$APP") 2>&1 | tee "$RUN/mentor.log"
  LRC=${PIPESTATUS[0]}
  set -e
  SEC=$(( $(date +%s)-START ))
  MIN="$(python3 -c 'import sys; print(f"{int(sys.argv[1])/60:.2f}")' "$SEC")"
  HMS="$(printf '%02d:%02d:%02d' $((SEC/3600)) $(((SEC%3600)/60)) $((SEC%60)))"

  IFS=$'\t' read -r CALLS PT CT TPC COST LAT FAILS <<< "$(resource_summary "$TESTCEPTION_LLM_METRICS_FILE")"

  if [[ "$LRC" -ne 0 ]]; then
    printf '%s\tLLM_FAILED\tNA\tNA\tNA\tNA\t%s\t%s\t%s\t%s\t%s\t%s\t%s\t%s\tNA\t%s\tNA\n' \
      "$LABEL" "$MIN" "$CALLS" "$PT" "$CT" "$TPC" "$COST" "$LAT" "$FAILS" "$HMS" \
      >> "$OUT/comparison.tsv"
    continue
  fi

  TESTS="$(count_tests "$LEGACY")"
  cp -f "$LEGACY" "$RUN/GeneratedTestSuiteFired.java"

  if [[ "$TESTS" -le 0 ]]; then
    echo "MODEL RESULT: ZERO_TESTS — continuing with next model."
    printf '%s\tZERO_TESTS\t0\tNA\tNA\tNA\t%s\t%s\t%s\t%s\t%s\t%s\t%s\t%s\tNA\t%s\tNA\n' \
      "$LABEL" "$MIN" "$CALLS" "$PT" "$CT" "$TPC" "$COST" "$LAT" "$FAILS" "$HMS" \
      >> "$OUT/comparison.tsv"
    continue
  fi

  set +e
  python "$BRIDGE" "$LEGACY" "$SEL_SUITE" 2>&1 | tee "$RUN/bridge.log"
  BRC=${PIPESTATUS[0]}
  set -e

  if [[ "$BRC" -ne 0 || ! -f "$SEL_TEST" ]]; then
    echo "MODEL RESULT: BRIDGE_FAILED — continuing with next model."
    printf '%s\tBRIDGE_FAILED\t%s\tNA\tNA\tNA\t%s\t%s\t%s\t%s\t%s\t%s\t%s\t%s\tNA\t%s\tNA\n' \
      "$LABEL" "$TESTS" "$MIN" "$CALLS" "$PT" "$CT" "$TPC" "$COST" "$LAT" "$FAILS" "$HMS" \
      >> "$OUT/comparison.tsv"
    continue
  fi

  SELTESTS="$(count_tests "$SEL_TEST")"

  if [[ "$SELTESTS" != "$TESTS" ]]; then
    echo "MODEL RESULT: COUNT_MISMATCH — continuing with next model."
    printf '%s\tCOUNT_MISMATCH\t%s\tNA\tNA\tNA\t%s\t%s\t%s\t%s\t%s\t%s\t%s\t%s\tNA\t%s\tNA\n' \
      "$LABEL" "$SELTESTS" "$MIN" "$CALLS" "$PT" "$CT" "$TPC" "$COST" "$LAT" "$FAILS" "$HMS" \
      >> "$OUT/comparison.tsv"
    continue
  fi

  rm -rf "$LIVE"
  set +e
  (cd "$ROOT_DIR" && ./run-testception.sh "$APP" --coverage --fast --progress --headless) \
    2>&1 | tee "$RUN/coverage-runner.log"
  CRC=${PIPESTATUS[0]}
  set -e

  [[ -d "$LIVE" ]] && cp -a "$LIVE" "$RUN/coverage"
  SUM="$RUN/coverage/coverage-summary.md"

  DANTE="$(summary_metric "$SUM" dante)"
  MODERN="$(summary_metric "$SUM" modern)"
  RAW="$(summary_metric "$SUM" raw)"
  SKIP="$(grep -oE 'step_skipped=[0-9]+' "$RUN/coverage-runner.log" | tail -1 | cut -d= -f2 || true)"
  EXEC="$(grep -E 'Generated test execution[[:space:]]*:' "$RUN/coverage-runner.log" | tail -1 | sed -E 's/^Generated test execution[[:space:]]*:[[:space:]]*//' || true)"
  STATUS="PASS"
  [[ "$CRC" -ne 0 || ! -f "$SUM" ]] && STATUS="COVERAGE_FAILED"

  printf '%s\t%s\t%s\t%s\t%s\t%s\t%s\t%s\t%s\t%s\t%s\t%s\t%s\t%s\t%s\t%s\t%s\n' \
    "$LABEL" "$STATUS" "$SELTESTS" "$DANTE" "$MODERN" "$RAW" \
    "$MIN" "$CALLS" "$PT" "$CT" "$TPC" "$COST" "$LAT" "$FAILS" \
    "${SKIP:-NA}" "$HMS" "${EXEC:-NA}" \
    >> "$OUT/comparison.tsv"

  [[ "$(digest)" == "$CANON" ]] || {
    echo "ERROR: crawl changed during $LABEL" >&2
    exit 1
  }
done

python3 - "$OUT/comparison.tsv" "$OUT/comparison.csv" "$OUT/resource-comparison.csv" "$OUT/resource-comparison.md" <<'PY'
from pathlib import Path
import csv,sys

tsv,csvout,rescsv,resmd=map(Path,sys.argv[1:5])
rows=list(csv.reader(tsv.open(encoding="utf-8"),delimiter="\t"))

with csvout.open("w",newline="",encoding="utf-8") as f:
    csv.writer(f).writerows(rows)

idx={h:i for i,h in enumerate(rows[0])}
headers=[
 "Model","Time (min)","LLM calls","Prompt tokens","Completion tokens",
 "Tokens/call","Cost ($)","Decision-cycle latency (s)"
]
rr=[headers]
for r in rows[1:]:
    rr.append([r[idx[h]] for h in headers])

with rescsv.open("w",newline="",encoding="utf-8") as f:
    csv.writer(f).writerows(rr)

lines=[
 "# Petclinic LLM Resource Comparison","",
 "| "+" | ".join(headers)+" |",
 "|"+"|".join(["---"]*len(headers))+"|"
]
for r in rr[1:]:
    lines.append("| "+" | ".join(r)+" |")
resmd.write_text("\n".join(lines)+"\n",encoding="utf-8")

w=[max(len(r[i]) for r in rr) for i in range(len(headers))]
for n,r in enumerate(rr):
    print(" | ".join(v.ljust(w[i]) for i,v in enumerate(r)))
    if n==0:
        print("-+-".join("-"*x for x in w))
PY

echo
echo "Full comparison : $OUT/comparison.csv"
echo "RQ4 resource CSV: $OUT/resource-comparison.csv"
echo "RQ4 resource MD : $OUT/resource-comparison.md"
echo "Raw LLM calls   : $OUT/runs/<model>/llm-calls.jsonl"

#!/usr/bin/env bash
set -Eeuo pipefail

# ============================================================
# Testception RQ2 - Fresh Controlled Experiment
#
# For each subject:
#   1) create ONE fresh Crawljax crawl,
#   2) reuse that exact crawl for NOHISTORY / LOCAL / GLOBAL,
#   3) generate a fresh Testception suite for every configuration,
#   4) execute Selenium4 coverage,
#   5) collect history-growth, stale-reference and revisit diagnostics,
#   6) archive every run and produce CSV summaries.
#
# Required:
#   export TESTCEPTION_LLM_MODEL="openrouter/openai/gpt-4o-mini"
#   export OPENROUTER_API_KEY="..."
#
# Usage:
#   cd ~/workspace/Testception-github
#   chmod +x run-rq2-fresh-complete.sh
#   ./run-rq2-fresh-complete.sh
#
# Optional:
#   TESTCEPTION_CRAWL_MINUTES=10 ./run-rq2-fresh-complete.sh
#   RQ2_APPS="dimeshift petclinic" ./run-rq2-fresh-complete.sh
#
# IMPORTANT:
# - run-testception.sh must support --reuse-crawl.
# - The same fresh crawl is shared across all three modes per application.
# ============================================================

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$ROOT_DIR"

RUNNER="$ROOT_DIR/run-testception.sh"
RLM_DIR="$ROOT_DIR/Testception/rlm_project"
WORKER="$RLM_DIR/worker_agent.py"

STAMP="$(date +%Y%m%d-%H%M%S)"
OUT_DIR="$ROOT_DIR/experiments/rq2-fresh-complete/$STAMP"
BACKUP_DIR="$OUT_DIR/source-backups"
mkdir -p "$OUT_DIR" "$BACKUP_DIR"

APPS_STR="${RQ2_APPS:-dimeshift petclinic phoenix retroboard splittypie}"
read -r -a APPS <<< "$APPS_STR"

CRAWL_MINUTES="${TESTCEPTION_CRAWL_MINUTES:-10}"
HEADLESS_FLAG="${RQ2_HEADLESS_FLAG:---headless}"
FAST_FLAG="${RQ2_FAST_FLAG:---fast}"
PROGRESS_FLAG="${RQ2_PROGRESS_FLAG:---progress}"

export TESTCEPTION_WORKER_MAX_TOKENS="${TESTCEPTION_WORKER_MAX_TOKENS:-2200}"
export TESTCEPTION_STATE_ITERATIONS="${TESTCEPTION_STATE_ITERATIONS:-20}"
export TESTCEPTION_MAX_DEPTH="${TESTCEPTION_MAX_DEPTH:-0}"
export TESTCEPTION_CRAWL_MINUTES="$CRAWL_MINUTES"
export TESTCEPTION_RQ2_DIAGNOSTICS=1

log() {
    printf '\n[%s] %s\n' "$(date '+%F %T')" "$*"
}

die() {
    echo
    echo "ERROR: $*" >&2
    exit 1
}

[[ -x "$RUNNER" ]] || die "run-testception.sh not found/executable: $RUNNER"
[[ -f "$WORKER" ]] || die "worker_agent.py not found: $WORKER"

command -v python3 >/dev/null 2>&1 || die "python3 is required"
command -v rsync >/dev/null 2>&1 || die "rsync is required"
command -v sha256sum >/dev/null 2>&1 || die "sha256sum is required"
command -v docker >/dev/null 2>&1 || die "docker is required"
docker info >/dev/null 2>&1 || die "Docker daemon is not running"

[[ -n "${TESTCEPTION_LLM_MODEL:-}" ]] || die \
    'TESTCEPTION_LLM_MODEL is not set. Example:
  export TESTCEPTION_LLM_MODEL="openrouter/openai/gpt-4o-mini"'

[[ -n "${OPENROUTER_API_KEY:-}" ]] || die \
    'OPENROUTER_API_KEY is not set.'

if ! grep -q -- '--reuse-crawl' "$RUNNER"; then
    die "The current run-testception.sh does not support --reuse-crawl.

RQ2 must use the SAME fresh crawl for NOHISTORY, LOCAL and GLOBAL.
Apply the repository's reuse-crawl runner patch first; this script will not
silently run three different crawls because that would confound RQ2."
fi

cp -a "$WORKER" "$BACKUP_DIR/worker_agent.py.original"

restore_source() {
    if [[ -f "$BACKUP_DIR/worker_agent.py.original" ]]; then
        cp -a "$BACKUP_DIR/worker_agent.py.original" "$WORKER"
    fi
}
trap restore_source EXIT INT TERM

log "Injecting temporary RQ2 diagnostic instrumentation"

python3 - "$WORKER" <<'PY'
import sys
from pathlib import Path

path = Path(sys.argv[1])
src = path.read_text(encoding="utf-8")

marker = "# TESTCEPTION_RQ2_DIAGNOSTICS_V1"
if marker in src:
    print("RQ2 diagnostics already present; no patch needed.")
    raise SystemExit(0)

anchor = "\ndef ask_worker_llm("
if anchor not in src:
    raise SystemExit("Could not locate ask_worker_llm() in worker_agent.py")

helper = r'''
# ---------------------------------------------------------------------------
# TESTCEPTION_RQ2_DIAGNOSTICS_V1
# ---------------------------------------------------------------------------

_RQ2_DIAG_STARTED_AT = __import__("time").monotonic()
_RQ2_DIAG_SEEN_STATES = set()
_RQ2_DIAG_LAST_STATE = None
_RQ2_DIAG_REVISIT_RECORDED = set()


def _rq2_diag_elapsed():
    return __import__("time").monotonic() - _RQ2_DIAG_STARTED_AT


def _rq2_diag_norm(value):
    value = str(value or "").strip()
    value = value.replace("\\\\'", "'")
    value = re.sub(r"\s+", " ", value)
    return value


def _rq2_diag_norm_xpath(value):
    return re.sub(r"\s+", "", _rq2_diag_norm(value))


def _rq2_diag_action_name(raw_action, element=None):
    action = str(raw_action or "click").strip().lower()
    if action == "backtrack":
        return "backtrack"

    if element:
        tag = str(element.get("tag", "") or "").strip().lower()
        type_attr = str(element.get("type_attr", "") or "").strip().lower()

        if tag == "input" and type_attr in {
            "submit", "button", "reset", "checkbox", "radio"
        }:
            return "click"
        if tag in {"input", "textarea"}:
            return "input"
        if tag in {"select", "mat-select"}:
            return "select"
        return "click"

    if action not in {"click", "input", "select"}:
        return "click"
    return action


def _rq2_diag_action_keys(action, element=None):
    if not isinstance(action, dict):
        return set()

    action_name = _rq2_diag_action_name(action.get("action"), element)
    if action_name == "backtrack":
        return set()

    sid = _rq2_diag_norm(
        action.get("selected_id")
        or (element or {}).get("llm_id")
    ).replace("[", "").replace("]", "")

    xpath = _rq2_diag_norm_xpath(
        action.get("robust_xpath")
        or (element or {}).get("xpath")
        or (element or {}).get("absolute_xpath")
    )

    keys = set()
    if xpath:
        keys.add(("xpath", action_name, xpath))
    if sid and sid.upper() != "NONE":
        keys.add(("id", action_name, sid))
    return keys


def _rq2_diag_current_keys(elements):
    keys = set()
    for element in elements or []:
        if not isinstance(element, dict):
            continue
        pseudo = {
            "selected_id": element.get("llm_id"),
            "robust_xpath": (
                element.get("xpath")
                or element.get("absolute_xpath")
                or ""
            ),
            "action": _rq2_diag_action_name(None, element),
        }
        keys.update(_rq2_diag_action_keys(pseudo, element))
    return keys


def _rq2_diag_history_keys(history_messages):
    keys = set()
    for message in history_messages or []:
        if not isinstance(message, dict):
            continue
        if message.get("role") != "assistant":
            continue

        content = message.get("content")
        if not isinstance(content, str) or not content.strip():
            continue

        try:
            parsed = json.loads(content)
        except Exception:
            continue

        if not isinstance(parsed, dict):
            continue
        for action in parsed.get("actions", []) or []:
            keys.update(_rq2_diag_action_keys(action))
    return keys


def _rq2_diag_proposal_action_keysets(decision):
    result = []
    if not isinstance(decision, dict):
        return result

    for action in decision.get("actions", []) or []:
        if not isinstance(action, dict):
            continue
        if (
            str(action.get("selected_id", "")).strip().upper() == "NONE"
            or str(action.get("action", "")).strip().lower() == "backtrack"
        ):
            continue
        keys = _rq2_diag_action_keys(action)
        if keys:
            result.append(keys)
    return result


def _rq2_log_decision_diagnostics(
    state_key,
    history_messages,
    elements,
    visited_ids,
    decision,
):
    if os.getenv("TESTCEPTION_RQ2_DIAGNOSTICS", "0").strip() not in {
        "1", "true", "TRUE", "yes", "YES"
    }:
        return

    global _RQ2_DIAG_LAST_STATE

    mode = get_conversation_history_mode()
    state = _normalize_history_state_key(state_key)
    elapsed = _rq2_diag_elapsed()

    history_keys = _rq2_diag_history_keys(history_messages)
    current_keys = _rq2_diag_current_keys(elements)
    proposal_keysets = _rq2_diag_proposal_action_keysets(decision)

    stale_count = 0
    history_referenced_count = 0

    for keys in proposal_keysets:
        in_history = bool(keys & history_keys)
        in_current = bool(keys & current_keys)
        if in_history:
            history_referenced_count += 1
        if in_history and not in_current:
            stale_count += 1

    stale_eligible = int(
        mode != "NOHISTORY"
        and bool(history_keys)
        and bool(proposal_keysets)
    )
    stale = int(stale_eligible and stale_count > 0)

    print(
        "🧠 STALE_REFERENCE | "
        f"diag_elapsed={elapsed:.3f} | "
        f"mode={mode} | "
        f"state={state} | "
        f"eligible={stale_eligible} | "
        f"stale={stale} | "
        f"stale_actions={stale_count} | "
        f"proposal_actions={len(proposal_keysets)} | "
        f"history_referenced_actions={history_referenced_count} | "
        f"history_signatures={len(history_keys)} | "
        f"current_signatures={len(current_keys)}"
    )

    seen_before = state in _RQ2_DIAG_SEEN_STATES
    returned_after_other_state = (
        seen_before
        and _RQ2_DIAG_LAST_STATE is not None
        and _RQ2_DIAG_LAST_STATE != state
    )

    visited = {
        str(v).strip().replace("[", "").replace("]", "")
        for v in (visited_ids or [])
        if str(v).strip()
    }
    current_ids = {
        str(e.get("llm_id", "")).strip()
        for e in (elements or [])
        if isinstance(e, dict) and str(e.get("llm_id", "")).strip()
    }
    unexplored_ids = current_ids - visited

    revisit_eligible = (
        returned_after_other_state
        and state not in _RQ2_DIAG_REVISIT_RECORDED
        and bool(visited)
        and bool(unexplored_ids)
    )

    if revisit_eligible:
        selected_id = ""
        for action in (decision or {}).get("actions", []) or []:
            if not isinstance(action, dict):
                continue
            if str(action.get("action", "")).strip().lower() == "backtrack":
                continue
            candidate = str(action.get("selected_id", "")).strip()
            candidate = candidate.replace("[", "").replace("]", "")
            if candidate and candidate.upper() != "NONE":
                selected_id = candidate
                break

        avoided = int(bool(selected_id) and selected_id not in visited)
        repeated = int(bool(selected_id) and selected_id in visited)

        print(
            "🧠 REVISIT_AVOIDANCE | "
            f"diag_elapsed={elapsed:.3f} | "
            f"mode={mode} | "
            f"state={state} | "
            "eligible=1 | "
            f"avoided={avoided} | "
            f"repeated={repeated} | "
            f"visited_actions={len(visited)} | "
            f"unexplored_executable={len(unexplored_ids)} | "
            f"selected_id={selected_id or 'NONE'}"
        )
        _RQ2_DIAG_REVISIT_RECORDED.add(state)

    _RQ2_DIAG_SEEN_STATES.add(state)
    _RQ2_DIAG_LAST_STATE = state

'''

src = src.replace(anchor, "\n" + helper + anchor, 1)

needle = "        decision_dict = decision.model_dump()\n"
if needle not in src:
    raise SystemExit("Could not locate decision.model_dump() in worker_agent.py")

diag_call = r'''
        _rq2_log_decision_diagnostics(
            state_key=state_key,
            history_messages=history_messages,
            elements=elements,
            visited_ids=visited_ids,
            decision=decision_dict,
        )
'''

src = src.replace(needle, needle + diag_call, 1)

budget_anchor = (
    '    print(\n'
    '        "🧠 HISTORY_BUDGET | "\n'
    '        f"call={call_no} | "\n'
)
budget_repl = (
    '    print(\n'
    '        "🧠 HISTORY_BUDGET | "\n'
    '        f"diag_elapsed={_rq2_diag_elapsed():.3f} | "\n'
    '        f"call={call_no} | "\n'
)
if budget_anchor in src:
    src = src.replace(budget_anchor, budget_repl, 1)
else:
    print("WARNING: HISTORY_BUDGET elapsed-time patch anchor not found.")

path.write_text(src, encoding="utf-8")
print("RQ2 diagnostics injected successfully.")
PY

python3 -m py_compile "$WORKER" || die "Temporary worker_agent.py patch has a syntax error"

crawl_dir_for() {
    local app="$1"
    printf '%s' "$ROOT_DIR/dante/applications/$app/localhost/crawl-with-inputs"
}

legacy_suite_dir_for() {
    local app="$1"
    printf '%s' "$ROOT_DIR/dante/applications/$app/testsuite-$app/src/main/java/tests"
}

selenium_suite_dir_for() {
    local app="$1"
    printf '%s' "$ROOT_DIR/dante/applications/$app/testsuite-$app-selenium4"
}

crawl_hash() {
    local dir="$1"
    (
        cd "$dir"
        find result.json doms -type f -print0 2>/dev/null \
            | sort -z \
            | xargs -0 sha256sum \
            | sha256sum \
            | awk '{print $1}'
    )
}

archive_run_artifacts() {
    local app="$1"
    local run_dir="$2"
    local marker="$3"

    mkdir -p "$run_dir/artifacts"

    local legacy_dir
    legacy_dir="$(legacy_suite_dir_for "$app")"
    if [[ -d "$legacy_dir" ]]; then
        mkdir -p "$run_dir/artifacts/legacy-tests"
        find "$legacy_dir" -maxdepth 1 -type f -name 'GeneratedTestSuite*.java' \
            -exec cp -a {} "$run_dir/artifacts/legacy-tests/" \; 2>/dev/null || true
    fi

    local selenium_dir
    selenium_dir="$(selenium_suite_dir_for "$app")"
    if [[ -d "$selenium_dir/src/test/java/tests" ]]; then
        mkdir -p "$run_dir/artifacts/selenium4-tests"
        find "$selenium_dir/src/test/java/tests" -maxdepth 1 -type f -name 'GeneratedTestSuite*.java' \
            -exec cp -a {} "$run_dir/artifacts/selenium4-tests/" \; 2>/dev/null || true
    fi

    if [[ -d "$ROOT_DIR/coverage-results/$app" ]]; then
        mkdir -p "$run_dir/artifacts/coverage"
        rsync -a "$ROOT_DIR/coverage-results/$app/" "$run_dir/artifacts/coverage/" || true
    fi

    mkdir -p "$run_dir/artifacts/new-logs"
    if [[ -d "$ROOT_DIR/logs" ]]; then
        while IFS= read -r -d '' f; do
            cp -a "$f" "$run_dir/artifacts/new-logs/" || true
        done < <(find "$ROOT_DIR/logs" -maxdepth 1 -type f -newer "$marker" -print0 2>/dev/null)
    fi

    mkdir -p "$run_dir/artifacts/llm-metrics"
    while IFS= read -r -d '' f; do
        cp -a "$f" "$run_dir/artifacts/llm-metrics/" || true
    done < <(
        find "$RLM_DIR" -maxdepth 2 -type f \
            \( -name '*.jsonl' -o -name '*metrics*.json' -o -name '*metrics*.csv' \) \
            -newer "$marker" -print0 2>/dev/null
    )
}

run_one_mode() {
    local app="$1"
    local mode="$2"
    local reuse="$3"

    local mode_lower
    mode_lower="$(printf '%s' "$mode" | tr '[:upper:]' '[:lower:]')"

    local run_dir="$OUT_DIR/$app/$mode_lower"
    mkdir -p "$run_dir"

    local marker="$run_dir/run-start.marker"
    touch "$marker"

    local crawl_dir
    crawl_dir="$(crawl_dir_for "$app")"

    if [[ "$reuse" == "true" ]]; then
        local canonical="$OUT_DIR/$app/canonical-crawl/crawl-with-inputs"
        [[ -f "$canonical/result.json" ]] || die "Canonical crawl missing for $app"

        rm -rf "$crawl_dir"
        mkdir -p "$(dirname "$crawl_dir")"
        rsync -a "$canonical/" "$crawl_dir/"

        crawl_hash "$crawl_dir" > "$run_dir/crawl-input.sha256"
        cp "$OUT_DIR/$app/canonical-crawl/crawl.sha256" "$run_dir/canonical-crawl.sha256"

        if ! cmp -s "$run_dir/crawl-input.sha256" "$run_dir/canonical-crawl.sha256"; then
            die "Restored crawl hash mismatch for $app/$mode"
        fi
    fi

    log "RUN $app / $mode"

    export TESTCEPTION_HISTORY_MODE="$mode"

    local args=(
        "$app"
        --full
        "$HEADLESS_FLAG"
        "$FAST_FLAG"
        "$PROGRESS_FLAG"
    )
    if [[ "$reuse" == "true" ]]; then
        args+=(--reuse-crawl)
    fi

    set +e
    (
        cd "$ROOT_DIR"
        "$RUNNER" "${args[@]}"
    ) 2>&1 | tee "$run_dir/run.log"
    local status=${PIPESTATUS[0]}
    set -e

    echo "$status" > "$run_dir/exit-code.txt"
    if [[ "$status" -eq 0 ]]; then
        echo "PASS" > "$run_dir/status.txt"
    else
        echo "FAIL" > "$run_dir/status.txt"
    fi

    archive_run_artifacts "$app" "$run_dir" "$marker"

    if [[ "$reuse" == "false" && -f "$crawl_dir/result.json" && -d "$crawl_dir/doms" ]]; then
        local canonical_root="$OUT_DIR/$app/canonical-crawl"
        rm -rf "$canonical_root"
        mkdir -p "$canonical_root/crawl-with-inputs"
        rsync -a "$crawl_dir/" "$canonical_root/crawl-with-inputs/"
        crawl_hash "$canonical_root/crawl-with-inputs" > "$canonical_root/crawl.sha256"

        find "$canonical_root/crawl-with-inputs/doms" \
            -maxdepth 1 -type f -name '*.html' 2>/dev/null \
            | wc -l | tr -d ' ' > "$canonical_root/dom-count.txt"

        sha256sum "$canonical_root/crawl-with-inputs/result.json" \
            | awk '{print $1}' > "$canonical_root/result-json.sha256"
    fi

    return 0
}

cat > "$OUT_DIR/experiment-config.txt" <<EOF
timestamp=$STAMP
apps=$APPS_STR
modes=NOHISTORY LOCAL GLOBAL
model=${TESTCEPTION_LLM_MODEL}
crawl_minutes=$CRAWL_MINUTES
worker_max_tokens=$TESTCEPTION_WORKER_MAX_TOKENS
state_iterations=$TESTCEPTION_STATE_ITERATIONS
max_depth=$TESTCEPTION_MAX_DEPTH
headless_flag=$HEADLESS_FLAG
fast_flag=$FAST_FLAG
progress_flag=$PROGRESS_FLAG
EOF

git rev-parse HEAD > "$OUT_DIR/git-commit.txt" 2>/dev/null || true
git status --short > "$OUT_DIR/git-status-before.txt" 2>/dev/null || true

for app in "${APPS[@]}"; do
    log "============================================================"
    log "APPLICATION: $app"
    log "Fresh NOHISTORY run creates the canonical crawl"
    log "============================================================"

    run_one_mode "$app" "NOHISTORY" "false"

    canonical="$OUT_DIR/$app/canonical-crawl/crawl-with-inputs"
    if [[ ! -f "$canonical/result.json" || ! -d "$canonical/doms" ]]; then
        echo "NO_CANONICAL_CRAWL" > "$OUT_DIR/$app/skip-reason.txt"
        echo "Skipping LOCAL/GLOBAL for $app because the fresh crawl was not produced." >&2
        continue
    fi

    run_one_mode "$app" "LOCAL" "true"
    run_one_mode "$app" "GLOBAL" "true"
done

log "Postprocessing RQ2 results"

python3 - "$OUT_DIR" <<'PY'
import csv
import math
import re
import statistics
import sys
from pathlib import Path

root = Path(sys.argv[1])
apps = ["dimeshift", "petclinic", "phoenix", "retroboard", "splittypie"]
modes = ["nohistory", "local", "global"]
checkpoints = [25, 50, 75, 100]

history_re = re.compile(
    r"HISTORY_BUDGET\s*\|\s*"
    r"(?:diag_elapsed=(?P<elapsed>[0-9.]+)\s*\|\s*)?"
    r"call=(?P<call>\d+).*?"
    r"mode=(?P<mode>NOHISTORY|LOCAL|GLOBAL).*?"
    r"stored_turns=(?P<stored>\d+).*?"
    r"retained_turns=(?P<retained>\d+).*?"
    r"dropped_turns=(?P<dropped>\d+).*?"
    r"history_tokens=(?P<history>\d+).*?"
    r"estimated_input_tokens=(?P<input>\d+).*?"
    r"input_budget=(?P<budget>\d+)"
)

stale_re = re.compile(
    r"STALE_REFERENCE\s*\|\s*"
    r"diag_elapsed=(?P<elapsed>[0-9.]+).*?"
    r"mode=(?P<mode>NOHISTORY|LOCAL|GLOBAL).*?"
    r"state=(?P<state>.*?)\s*\|\s*"
    r"eligible=(?P<eligible>[01]).*?"
    r"stale=(?P<stale>[01]).*?"
    r"stale_actions=(?P<stale_actions>\d+).*?"
    r"proposal_actions=(?P<proposal_actions>\d+).*?"
    r"history_referenced_actions=(?P<history_ref>\d+)"
)

revisit_re = re.compile(
    r"REVISIT_AVOIDANCE\s*\|\s*"
    r"diag_elapsed=(?P<elapsed>[0-9.]+).*?"
    r"mode=(?P<mode>NOHISTORY|LOCAL|GLOBAL).*?"
    r"state=(?P<state>.*?)\s*\|\s*"
    r"eligible=(?P<eligible>[01]).*?"
    r"avoided=(?P<avoided>[01]).*?"
    r"repeated=(?P<repeated>[01])"
)

def search_float(text, patterns):
    for pattern in patterns:
        m = re.search(pattern, text, re.I)
        if m:
            try:
                return float(m.group(1))
            except Exception:
                pass
    return None

def search_str(text, patterns):
    for pattern in patterns:
        m = re.search(pattern, text, re.I)
        if m:
            return m.group(1).strip()
    return ""

def count_generated_tests(run_dir):
    best = 0
    for p in (run_dir / "artifacts").rglob("GeneratedTestSuite*.java"):
        try:
            text = p.read_text(encoding="utf-8", errors="replace")
        except Exception:
            continue
        n = len(re.findall(r"\bpublic\s+void\s+test\d{3,}\s*\(", text))
        best = max(best, n)
    return best

def mean_or_blank(vals):
    return statistics.fmean(vals) if vals else ""

def rate(num, den):
    return (100.0 * num / den) if den else ""

summary_rows = []
history_events_all = []
stale_events_all = []
revisit_events_all = []

for app in apps:
    for mode in modes:
        run_dir = root / app / mode
        if not run_dir.exists():
            continue

        run_log = run_dir / "run.log"
        text = run_log.read_text(encoding="utf-8", errors="replace") if run_log.exists() else ""

        status = (run_dir / "status.txt").read_text().strip() if (run_dir / "status.txt").exists() else "MISSING"
        exit_code = (run_dir / "exit-code.txt").read_text().strip() if (run_dir / "exit-code.txt").exists() else ""

        dante = search_float(text, [
            r"DANTE-compatible\s*:\s*([0-9.]+)",
            r"DANTE-compatible[^0-9]+([0-9.]+)\s*%",
        ])
        alc = search_float(text, [
            r"Modern application\s*:\s*([0-9.]+)",
            r"Application Line Coverage[^0-9]+([0-9.]+)",
            r"\bALC\s*[:=]\s*([0-9.]+)",
        ])
        rbc = search_float(text, [
            r"Raw bundle\s*:\s*([0-9.]+)",
            r"Raw Bundle Coverage[^0-9]+([0-9.]+)",
            r"\bRBC\s*[:=]\s*([0-9.]+)",
        ])

        llm_time = search_str(text, [r"LLM scenario generation\s*:\s*([0-9:]+)"])
        exec_time = search_str(text, [r"Generated test execution\s*:\s*([0-9:]+)"])
        total_time = search_str(text, [r"Total runner time\s*:\s*([0-9:]+)"])

        history_events = []
        for m in history_re.finditer(text):
            g = m.groupdict()
            event = {
                "application": app,
                "mode": mode.upper(),
                "elapsed_seconds": float(g["elapsed"]) if g["elapsed"] else "",
                "call": int(g["call"]),
                "stored_turns": int(g["stored"]),
                "retained_turns": int(g["retained"]),
                "dropped_turns": int(g["dropped"]),
                "history_tokens": int(g["history"]),
                "estimated_input_tokens": int(g["input"]),
                "input_budget": int(g["budget"]),
            }
            history_events.append(event)
            history_events_all.append(event)

        stale_events = []
        for m in stale_re.finditer(text):
            g = m.groupdict()
            event = {
                "application": app,
                "mode": mode.upper(),
                "elapsed_seconds": float(g["elapsed"]),
                "state": g["state"].strip(),
                "eligible": int(g["eligible"]),
                "stale": int(g["stale"]),
                "stale_actions": int(g["stale_actions"]),
                "proposal_actions": int(g["proposal_actions"]),
                "history_referenced_actions": int(g["history_ref"]),
            }
            stale_events.append(event)
            stale_events_all.append(event)

        revisit_events = []
        for m in revisit_re.finditer(text):
            g = m.groupdict()
            event = {
                "application": app,
                "mode": mode.upper(),
                "elapsed_seconds": float(g["elapsed"]),
                "state": g["state"].strip(),
                "eligible": int(g["eligible"]),
                "avoided": int(g["avoided"]),
                "repeated": int(g["repeated"]),
            }
            revisit_events.append(event)
            revisit_events_all.append(event)

        stale_eligible = sum(e["eligible"] for e in stale_events)
        stale_count = sum(e["stale"] for e in stale_events if e["eligible"])
        revisit_eligible = sum(e["eligible"] for e in revisit_events)
        revisit_avoided = sum(e["avoided"] for e in revisit_events if e["eligible"])

        if mode == "nohistory":
            hist_mean = 0.0
            retained_mean = 0.0
        else:
            hist_mean = mean_or_blank([e["history_tokens"] for e in history_events])
            retained_mean = mean_or_blank([e["retained_turns"] for e in history_events])

        summary_rows.append({
            "application": app,
            "mode": mode.upper(),
            "status": status,
            "exit_code": exit_code,
            "generated_tests": count_generated_tests(run_dir),
            "dante_compatible_pct": "" if dante is None else dante,
            "alc_pct": "" if alc is None else alc,
            "rbc_pct": "" if rbc is None else rbc,
            "llm_generation": llm_time,
            "test_execution": exec_time,
            "total_runner": total_time,
            "history_budget_decisions": len(history_events),
            "mean_history_tokens": hist_mean,
            "mean_retained_turns": retained_mean,
            "stale_eligible_decisions": stale_eligible,
            "stale_reference_decisions": stale_count,
            "stale_reference_rate_pct": rate(stale_count, stale_eligible),
            "revisit_eligible_states": revisit_eligible,
            "revisit_avoidance_successes": revisit_avoided,
            "revisit_avoidance_rate_pct": rate(revisit_avoided, revisit_eligible),
        })

if summary_rows:
    with (root / "rq2-summary.csv").open("w", newline="", encoding="utf-8") as f:
        w = csv.DictWriter(f, fieldnames=list(summary_rows[0].keys()))
        w.writeheader()
        w.writerows(summary_rows)

def write_events(name, rows):
    p = root / name
    if not rows:
        p.write_text("NO_EVENTS\n", encoding="utf-8")
        return
    with p.open("w", newline="", encoding="utf-8") as f:
        w = csv.DictWriter(f, fieldnames=list(rows[0].keys()))
        w.writeheader()
        w.writerows(rows)

write_events("history-events.csv", history_events_all)
write_events("stale-reference-events.csv", stale_events_all)
write_events("revisit-avoidance-events.csv", revisit_events_all)

decision_rows = []
for app in apps:
    for mode in ["NOHISTORY", "LOCAL", "GLOBAL"]:
        events = [e for e in history_events_all if e["application"] == app and e["mode"] == mode]

        if mode == "NOHISTORY":
            for pct in checkpoints:
                decision_rows.append({
                    "application": app,
                    "mode": mode,
                    "progress_pct": pct,
                    "decisions_in_prefix": 0,
                    "cumulative_mean_history_tokens": 0.0,
                    "cumulative_mean_retained_turns": 0.0,
                    "cumulative_mean_dropped_turns": 0.0,
                })
            continue

        n = len(events)
        if not n:
            continue

        for pct in checkpoints:
            k = max(1, math.ceil(n * pct / 100.0))
            prefix = events[:k]
            decision_rows.append({
                "application": app,
                "mode": mode,
                "progress_pct": pct,
                "decisions_in_prefix": k,
                "cumulative_mean_history_tokens": statistics.fmean(e["history_tokens"] for e in prefix),
                "cumulative_mean_retained_turns": statistics.fmean(e["retained_turns"] for e in prefix),
                "cumulative_mean_dropped_turns": statistics.fmean(e["dropped_turns"] for e in prefix),
            })

write_events("history-decision-progress.csv", decision_rows)

wall_rows = []
for app in apps:
    for mode in ["LOCAL", "GLOBAL"]:
        events = [
            e for e in history_events_all
            if e["application"] == app and e["mode"] == mode and e["elapsed_seconds"] != ""
        ]
        if not events:
            continue
        H = max(e["elapsed_seconds"] for e in events)
        for pct in checkpoints:
            threshold = H * pct / 100.0
            prefix = [e for e in events if e["elapsed_seconds"] <= threshold]
            if not prefix:
                prefix = [events[0]]
            wall_rows.append({
                "application": app,
                "mode": mode,
                "horizon_pct": pct,
                "horizon_seconds": threshold,
                "decisions_in_prefix": len(prefix),
                "cumulative_mean_history_tokens": statistics.fmean(e["history_tokens"] for e in prefix),
                "cumulative_mean_retained_turns": statistics.fmean(e["retained_turns"] for e in prefix),
                "cumulative_mean_dropped_turns": statistics.fmean(e["dropped_turns"] for e in prefix),
            })
write_events("history-wallclock-horizons.csv", wall_rows)

stale_horizon_rows = []
for app in apps:
    for mode in ["LOCAL", "GLOBAL"]:
        events = [e for e in stale_events_all if e["application"] == app and e["mode"] == mode]
        if not events:
            continue
        H = max(e["elapsed_seconds"] for e in events)
        for pct in checkpoints:
            threshold = H * pct / 100.0
            prefix = [e for e in events if e["elapsed_seconds"] <= threshold]
            elig = sum(e["eligible"] for e in prefix)
            stale = sum(e["stale"] for e in prefix if e["eligible"])
            stale_horizon_rows.append({
                "application": app,
                "mode": mode,
                "horizon_pct": pct,
                "eligible_decisions": elig,
                "stale_reference_decisions": stale,
                "stale_reference_rate_pct": rate(stale, elig),
            })
write_events("stale-reference-wallclock-horizons.csv", stale_horizon_rows)

paired = []
for app in apps:
    for pct in checkpoints:
        lhist = next((r for r in wall_rows if r["application"] == app and r["mode"] == "LOCAL" and r["horizon_pct"] == pct), None)
        ghist = next((r for r in wall_rows if r["application"] == app and r["mode"] == "GLOBAL" and r["horizon_pct"] == pct), None)
        lstale = next((r for r in stale_horizon_rows if r["application"] == app and r["mode"] == "LOCAL" and r["horizon_pct"] == pct), None)
        gstale = next((r for r in stale_horizon_rows if r["application"] == app and r["mode"] == "GLOBAL" and r["horizon_pct"] == pct), None)

        if not (lhist and ghist):
            continue

        row = {
            "application": app,
            "horizon_pct": pct,
            "global_minus_local_history_tokens":
                ghist["cumulative_mean_history_tokens"] - lhist["cumulative_mean_history_tokens"],
            "global_minus_local_retained_turns":
                ghist["cumulative_mean_retained_turns"] - lhist["cumulative_mean_retained_turns"],
            "local_stale_rate_pct": lstale["stale_reference_rate_pct"] if lstale else "",
            "global_stale_rate_pct": gstale["stale_reference_rate_pct"] if gstale else "",
            "global_minus_local_stale_rate_pp": "",
        }

        if lstale and gstale and lstale["stale_reference_rate_pct"] != "" and gstale["stale_reference_rate_pct"] != "":
            row["global_minus_local_stale_rate_pp"] = (
                gstale["stale_reference_rate_pct"] - lstale["stale_reference_rate_pct"]
            )
        paired.append(row)

write_events("paired-history-stale-differences.csv", paired)

cross = []
for pct in checkpoints:
    rr = [r for r in paired if r["horizon_pct"] == pct]
    for metric in [
        "global_minus_local_history_tokens",
        "global_minus_local_retained_turns",
        "global_minus_local_stale_rate_pp",
    ]:
        vals = [
            float(r[metric]) for r in rr
            if r.get(metric, "") not in ("", None)
        ]
        if not vals:
            continue
        cross.append({
            "horizon_pct": pct,
            "metric": metric,
            "applications": len(vals),
            "median": statistics.median(vals),
            "minimum": min(vals),
            "maximum": max(vals),
        })

write_events("cross-application-history-stale-summary.csv", cross)

lines = []
lines.append("RQ2 FRESH COMPLETE EXPERIMENT REPORT")
lines.append("=" * 78)
lines.append("")
for r in summary_rows:
    lines.append(
        f"{r['application']:10s} {r['mode']:9s} "
        f"{r['status']:4s} tests={str(r['generated_tests']):>4s} "
        f"ALC={str(r['alc_pct']):>10s} "
        f"history_mean={str(r['mean_history_tokens']):>12s} "
        f"stale={r['stale_reference_decisions']}/{r['stale_eligible_decisions']} "
        f"revisit_avoid={r['revisit_avoidance_successes']}/{r['revisit_eligible_states']}"
    )

lines.append("")
lines.append("Generated files:")
for p in [
    "rq2-summary.csv",
    "history-events.csv",
    "history-decision-progress.csv",
    "history-wallclock-horizons.csv",
    "stale-reference-events.csv",
    "stale-reference-wallclock-horizons.csv",
    "revisit-avoidance-events.csv",
    "paired-history-stale-differences.csv",
    "cross-application-history-stale-summary.csv",
]:
    lines.append(f"  {root / p}")

(root / "REPORT.txt").write_text("\n".join(lines) + "\n", encoding="utf-8")
print("\n".join(lines))
PY

if python3 - <<'PY' >/dev/null 2>&1
import matplotlib
PY
then
    python3 - "$OUT_DIR" <<'PY'
import csv
import sys
from pathlib import Path
import matplotlib.pyplot as plt

root = Path(sys.argv[1])
p = root / "cross-application-history-stale-summary.csv"
if not p.exists():
    raise SystemExit(0)

rows = list(csv.DictReader(p.open(encoding="utf-8")))
if not rows:
    raise SystemExit(0)

def get(metric):
    return sorted(
        [r for r in rows if r["metric"] == metric],
        key=lambda r: float(r["horizon_pct"])
    )

hist = get("global_minus_local_history_tokens")
if hist:
    x = [float(r["horizon_pct"]) for r in hist]
    y = [float(r["median"]) for r in hist]
    lo = [float(r["minimum"]) for r in hist]
    hi = [float(r["maximum"]) for r in hist]
    fig, ax = plt.subplots(figsize=(8.5, 4.8))
    ax.plot(x, y, marker="o")
    ax.fill_between(x, lo, hi, alpha=0.15)
    ax.axhline(0, linewidth=1)
    ax.set_xlabel("Wall-clock horizon (% of run)")
    ax.set_ylabel("GLOBAL - LOCAL history tokens")
    ax.grid(True, alpha=0.25)
    fig.savefig(root / "rq2-history-difference.png", dpi=220, bbox_inches="tight")
    plt.close(fig)

stale = get("global_minus_local_stale_rate_pp")
if stale:
    x = [float(r["horizon_pct"]) for r in stale]
    y = [float(r["median"]) for r in stale]
    lo = [float(r["minimum"]) for r in stale]
    hi = [float(r["maximum"]) for r in stale]
    fig, ax = plt.subplots(figsize=(8.5, 4.8))
    ax.plot(x, y, marker="o")
    ax.fill_between(x, lo, hi, alpha=0.15)
    ax.axhline(0, linewidth=1)
    ax.set_xlabel("Wall-clock horizon (% of run)")
    ax.set_ylabel("GLOBAL - LOCAL stale-reference rate (pp)")
    ax.grid(True, alpha=0.25)
    fig.savefig(root / "rq2-stale-reference-difference.png", dpi=220, bbox_inches="tight")
    plt.close(fig)
PY
fi

git status --short > "$OUT_DIR/git-status-after.txt" 2>/dev/null || true

log "RQ2 complete"

echo
echo "Main report:"
echo "  $OUT_DIR/REPORT.txt"
echo
echo "Main table:"
echo "  $OUT_DIR/rq2-summary.csv"
echo
echo "History growth:"
echo "  $OUT_DIR/history-wallclock-horizons.csv"
echo
echo "Stale reference:"
echo "  $OUT_DIR/stale-reference-wallclock-horizons.csv"
echo
echo "Revisit avoidance:"
echo "  $OUT_DIR/revisit-avoidance-events.csv"
echo
echo "Paired GLOBAL-LOCAL:"
echo "  $OUT_DIR/paired-history-stale-differences.csv"
echo
echo "Cross-application summary:"
echo "  $OUT_DIR/cross-application-history-stale-summary.csv"
echo
echo "Original worker_agent.py will now be restored automatically."

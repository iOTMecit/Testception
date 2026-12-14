#!/usr/bin/env bash
set -Eeuo pipefail

# RQ2 runner for worker_agent.py 20261103-124520 + mentor 20261103-124521.
# RUNNER IS NOT MODIFIED: the existing run-testception.sh must already
# provide --reuse-crawl (the 20261103-133402 runner does).
# History policy is adaptive token-budget; no fixed 6-turn window is used.

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$ROOT_DIR"
RLM_DIR="$ROOT_DIR/Testception/rlm_project"
WORKER="$RLM_DIR/worker_agent.py"
MENTOR="$RLM_DIR/mentor_orchestrator.py"
RUNNER="$ROOT_DIR/run-testception.sh"
CRAWLER="$ROOT_DIR/dante/run-crawling.sh"
STAMP="$(date +%Y%m%d-%H%M%S)"
OUT_DIR="$ROOT_DIR/experiments/rq2-fresh-124520/$STAMP"
BACKUP_DIR="$OUT_DIR/source-backups"
mkdir -p "$OUT_DIR" "$BACKUP_DIR"

APPS_STR="${RQ2_APPS:-dimeshift petclinic phoenix retroboard splittypie}"
read -r -a APPS <<< "$APPS_STR"
CRAWL_MINUTES="${TESTCEPTION_CRAWL_MINUTES:-10}"
HEADLESS_FLAG="${RQ2_HEADLESS_FLAG:---headless}"
FAST_FLAG="${RQ2_FAST_FLAG:---fast}"
PROGRESS_FLAG="${RQ2_PROGRESS_FLAG:---progress}"
export TESTCEPTION_LLM_MODEL="${TESTCEPTION_LLM_MODEL:-openrouter/openai/gpt-4o-mini}"
export TESTCEPTION_WORKER_MAX_TOKENS="${TESTCEPTION_WORKER_MAX_TOKENS:-2200}"
export TESTCEPTION_STATE_ITERATIONS="${TESTCEPTION_STATE_ITERATIONS:-20}"
export TESTCEPTION_MAX_DEPTH="${TESTCEPTION_MAX_DEPTH:-0}"
export TESTCEPTION_CRAWL_MINUTES="$CRAWL_MINUTES"

log(){ printf '\n[%s] %s\n' "$(date '+%F %T')" "$*"; }
die(){ echo; echo "ERROR: $*" >&2; exit 1; }

[[ -f "$WORKER" ]] || die "worker_agent.py not found: $WORKER"
[[ -f "$MENTOR" ]] || die "mentor_orchestrator.py not found: $MENTOR"
[[ -x "$RUNNER" ]] || die "run-testception.sh not found/executable: $RUNNER"
[[ -x "$CRAWLER" ]] || die "run-crawling.sh not found/executable: $CRAWLER"
command -v python3 >/dev/null 2>&1 || die "python3 is required"
command -v rsync >/dev/null 2>&1 || die "rsync is required"
command -v sha256sum >/dev/null 2>&1 || die "sha256sum is required"
cp -a "$WORKER" "$BACKUP_DIR/worker_agent.py.original"
cp -a "$MENTOR" "$BACKUP_DIR/mentor_orchestrator.py.original"
cp -a "$CRAWLER" "$BACKUP_DIR/run-crawling.sh.original"
restore_sources(){
    set +e
    [[ -f "$BACKUP_DIR/worker_agent.py.original" ]] && cp -a "$BACKUP_DIR/worker_agent.py.original" "$WORKER"
    [[ -f "$BACKUP_DIR/mentor_orchestrator.py.original" ]] && cp -a "$BACKUP_DIR/mentor_orchestrator.py.original" "$MENTOR"
    [[ -f "$BACKUP_DIR/run-crawling.sh.original" ]] && cp -a "$BACKUP_DIR/run-crawling.sh.original" "$CRAWLER"
}
trap restore_sources EXIT INT TERM

log "Fixing legacy run-crawling.sh repository paths for this RQ2 run"

log "Preparing legacy run-crawling.sh for safe fresh crawl"

python3 - "$CRAWLER" <<'PY'
import sys
from pathlib import Path

p = Path(sys.argv[1])
s = p.read_text(encoding="utf-8")

marker = "# TESTCEPTION_RQ2_CRAWLER_SAFE_FINALIZE_V3"

if marker in s:
    print("run-crawling.sh safe-finalize patch already present")
    raise SystemExit(0)

if "DANTE_ROOT=" not in s:
    raise SystemExit(
        "run-crawling.sh does not expose DANTE_ROOT"
    )

changed = False

# ============================================================
# Fix legacy repository paths
# ============================================================

old_result = (
    'crawl_results_directory="$HOME/workspace/'
    'ICST20-submission-material-DANTE/dante/applications/'
    '$application_name/localhost"'
)

new_result = (
    'crawl_results_directory="$DANTE_ROOT/applications/'
    '$application_name/localhost"'
)

if old_result in s:
    s = s.replace(
        old_result,
        new_result,
        1,
    )
    changed = True


old_z3 = (
    '$HOME/workspace/ICST20-submission-material-DANTE/'
    'dante/src/main/resources/lib/com.microsoft.z3.jar'
)

new_z3 = (
    '$DANTE_ROOT/src/main/resources/lib/com.microsoft.z3.jar'
)

if old_z3 in s:
    s = s.replace(
        old_z3,
        new_z3,
        1,
    )
    changed = True


# Avoid "kill usage" when no Chrome PID exists.
if "xargs kill -9" in s:
    s = s.replace(
        "xargs kill -9",
        "xargs -r kill -9",
    )
    changed = True


# ============================================================
# Replace aggressive Crawljax SIGKILL watchdog
# ============================================================

start_token = "function runJavaMainClass() {"
end_token = "\n}\n\nfunction setApplicationName()"

start = s.find(start_token)
end = s.find(
    end_token,
    start,
)

if start < 0 or end < 0:
    raise SystemExit(
        "Could not locate runJavaMainClass()"
    )


safe_function = r'''function runJavaMainClass() {
    local application_name_local=$1
    local main_class_name_local=$2
    local crawling_max_runtime_local=$3

    local stdout_log="${TESTCEPTION_LOG_DIR:-$HOME/Desktop}/logs_${main_class_name_local}_${application_name_local}.txt"
    local stderr_log="${TESTCEPTION_LOG_DIR:-$HOME/Desktop}/errors_${main_class_name_local}_${application_name_local}.txt"

    mkdir -p "$(dirname "$stdout_log")"
    mkdir -p "$(dirname "$stderr_log")"

    local chromedriver_bin="${TESTCEPTION_CHROMEDRIVER:-$HOME/bin/chromedriver}"

    if [[ ! -x "$chromedriver_bin" ]]; then
        echo "ERROR: ChromeDriver not executable: $chromedriver_bin"
        return 1
    fi

    echo "ChromeDriver forced to:"
    "$chromedriver_bin" --version

    java \
        -Dwebdriver.chrome.driver="$chromedriver_bin" \
        -cp "$classpath" \
	"com.dante.crawling.$main_class_name_local" \
        > "$stdout_log" \
        2> "$stderr_log" &

    local pid=$!

    echo "Standard output log: $stdout_log"
    echo "Standard error log: $stderr_log"
    echo "PID of running java process: $pid"
    echo "Timeout: $crawling_max_runtime_local m"

    local timeout=$((crawling_max_runtime_local * 60))

    local poll_seconds="${TESTCEPTION_CRAWL_POLL_SECONDS:-30}"

    # Crawljax has its own internal max runtime.
    # This extra window is only for post-crawl finalization:
    # result.json, plugins, screenshots, generated metadata, etc.
    local grace_seconds="${TESTCEPTION_CRAWL_GRACE_SECONDS:-300}"

    local elapsed=0

    local result_file="$DANTE_ROOT/applications/$application_name_local/localhost/crawl0/result.json"


    # --------------------------------------------------------
    # Normal crawl runtime
    # --------------------------------------------------------

    while \
        kill -0 "$pid" >/dev/null 2>&1 \
        && [ "$elapsed" -lt "$timeout" ]
    do
        sleep "$poll_seconds"

        elapsed=$((elapsed + poll_seconds))

        echo "Sleep time: $elapsed"

        if kill -0 "$pid" >/dev/null 2>&1; then
            echo "Java process with pid $pid still active"
        fi
    done


    # Crawljax already exited normally.
    if ! kill -0 "$pid" >/dev/null 2>&1; then
        wait "$pid" 2>/dev/null || true

        echo "Crawljax JVM exited normally."

        return 0
    fi


    # --------------------------------------------------------
    # Crawljax internal max runtime reached.
    #
    # IMPORTANT:
    # Do NOT SIGKILL immediately.
    # Crawljax may still be executing post-crawl plugins and
    # writing result.json.
    # --------------------------------------------------------

    echo
    echo "Scheduled crawl runtime reached."
    echo "Waiting up to ${grace_seconds}s for Crawljax finalization/result.json..."

    local grace_elapsed=0


    while \
        kill -0 "$pid" >/dev/null 2>&1 \
        && [ "$grace_elapsed" -lt "$grace_seconds" ]
    do

        if [ -s "$result_file" ]; then
            echo
            echo "result.json detected during finalization grace period:"
            echo "  $result_file"
            break
        fi

        sleep 10

        grace_elapsed=$((grace_elapsed + 10))

        if [ $((grace_elapsed % 30)) -eq 0 ]; then
            echo \
                "Finalization grace: ${grace_elapsed}/${grace_seconds}s"
        fi
    done


    # result.json is present.
    # Give remaining plugins/files a short final window.
    if \
        [ -s "$result_file" ] \
        && kill -0 "$pid" >/dev/null 2>&1
    then
        echo \
            "Crawl result exists; allowing 15s for companion artifacts."

        sleep 15
    fi


    # --------------------------------------------------------
    # Graceful stop first
    # --------------------------------------------------------

    if kill -0 "$pid" >/dev/null 2>&1; then

        if [ -s "$result_file" ]; then
            echo \
                "Requesting graceful JVM termination after result finalization."
        else
            echo \
                "Grace period expired without result.json; requesting graceful JVM termination."
        fi

        kill -TERM "$pid" >/dev/null 2>&1 || true

        local term_wait=0

        while \
            kill -0 "$pid" >/dev/null 2>&1 \
            && [ "$term_wait" -lt 30 ]
        do
            sleep 2

            term_wait=$((term_wait + 2))
        done
    fi


    # --------------------------------------------------------
    # SIGKILL only as last resort
    # --------------------------------------------------------

    if kill -0 "$pid" >/dev/null 2>&1; then

        echo \
            "JVM did not terminate after TERM; sending KILL."

        kill -KILL "$pid" >/dev/null 2>&1 || true
    fi


    wait "$pid" 2>/dev/null || true


    # --------------------------------------------------------
    # Clean hanging Chrome processes safely
    # --------------------------------------------------------

    if [[ "$os" == "Darwin" ]]; then

        top -l 1 \
            | grep "Google Chrome" \
            | awk '{print $1}' \
            | xargs -r kill -9 \
            || true

    else

        ps -A \
            | grep -w chrome \
            | awk '{print $1}' \
            | xargs -r kill -9 \
            || true

    fi


    # --------------------------------------------------------
    # Final result validation
    # --------------------------------------------------------

    if [ -s "$result_file" ]; then

        echo
        echo "Crawljax result finalized successfully:"
        echo "  $result_file"

        return 0
    fi


    echo
    echo "ERROR: Crawljax did not produce result.json."

    echo
    echo "Crawler stdout tail:"
    tail -80 "$stdout_log" 2>/dev/null || true

    echo
    echo "Crawler stderr tail:"
    tail -80 "$stderr_log" 2>/dev/null || true

    return 1
}'''


s = (
    s[:start]
    + safe_function
    + s[end + 2:]
)

changed = True


# ============================================================
# Make runJavaMainClass failure explicit
# ============================================================

old_call = '''runJavaMainClass $application_name $main_class_name $crawling_max_runtime
stopContainer $application_name $current_date'''

new_call = '''if ! runJavaMainClass \
    $application_name \
    $main_class_name \
    $crawling_max_runtime
then

    echo \
        "ERROR: Crawljax execution/finalization failed for $application_name"

    stopContainer \
        $application_name \
        $current_date \
        || true

    exit 1
fi

stopContainer \
    $application_name \
    $current_date'''


if old_call in s:
    s = s.replace(
        old_call,
        new_call,
        1,
    )


# ============================================================
# Validation
# ============================================================

if "ICST20-submission-material-DANTE" in s:
    raise SystemExit(
        "run-crawling.sh still contains old "
        "ICST20-submission-material-DANTE path"
    )


s = (
    marker
    + "\n"
    + s
)

p.write_text(
    s,
    encoding="utf-8",
)

print(
    "run-crawling.sh patched: "
    "current-repository paths + safe Crawljax finalization"
)
PY


bash -n "$CRAWLER" \
    || die "temporarily patched run-crawling.sh has shell syntax error"


grep -q \
    'crawl_results_directory="$DANTE_ROOT/applications/$application_name/localhost"' \
    "$CRAWLER" \
    || die "run-crawling.sh current-repository crawl path validation failed"


grep -q \
    'TESTCEPTION_CRAWL_GRACE_SECONDS' \
    "$CRAWLER" \
    || die "run-crawling.sh safe-finalization patch validation failed"


if grep -q \
    'ICST20-submission-material-DANTE' \
    "$CRAWLER"
then
    die \
        "run-crawling.sh still contains old repository path"
fi


echo \
    "run-crawling.sh repository-path + safe-finalization validation: PASS"

log "Patching worker_agent.py 124520 with adaptive RQ2 history"
python3 - "$WORKER" <<'PY'
import sys
from pathlib import Path
p=Path(sys.argv[1]); s=p.read_text(encoding='utf-8')
if '# TESTCEPTION_RQ2_HISTORY_V3_ADAPTIVE' in s:
    print('worker already RQ2-ready'); raise SystemExit(0)
req=['TESTCEPTION_CROSS_MODEL_DECISION_NORMALIZATION_V1','TESTCEPTION_LLM_RESOURCE_METRICS_V1','IS_OLLAMA_MODEL','def ask_worker_llm(prompt_text, elements=None, visited_ids=None, preferred_xpaths=None, max_actions=15):']
miss=[x for x in req if x not in s]
if miss: raise SystemExit('worker_agent.py is not the expected 20261103-124520 base. Missing: '+', '.join(miss))
s=s.replace('import re\nimport instructor\n','import re\nimport json\nimport litellm\nimport instructor\n',1)
anchor='IS_OLLAMA_MODEL = LLM_MODEL.lower().startswith("ollama/")\n\n'
if anchor not in s: raise SystemExit('IS_OLLAMA_MODEL anchor missing')
history=r'''
# ---------------------------------------------------------------------------
# TESTCEPTION_RQ2_HISTORY_V3_ADAPTIVE
# ---------------------------------------------------------------------------
_HISTORY_BY_STATE = {}
_GLOBAL_HISTORY = []
_HISTORY_CONFIG_LOGGED = False
_HISTORY_SELECTION_STATS = []
_HISTORY_SELECTION_CALL_SEQ = 0
_RQ2_DIAG_STARTED_AT = __import__("time").monotonic()
_RQ2_SEEN_STATES = set()
_RQ2_LAST_STATE = None
_RQ2_REVISIT_RECORDED = set()

def _rq2_elapsed():
    return __import__("time").monotonic() - _RQ2_DIAG_STARTED_AT

def get_conversation_history_mode():
    raw=os.getenv("TESTCEPTION_HISTORY_MODE","NOHISTORY").strip().upper()
    compact=re.sub(r"[^A-Z]","",raw)
    aliases={"":"NOHISTORY","NONE":"NOHISTORY","OFF":"NOHISTORY","NO":"NOHISTORY","NOHISTORY":"NOHISTORY","LOCAL":"LOCAL","GLOBAL":"GLOBAL"}
    if compact not in aliases:
        raise RuntimeError(f"Invalid TESTCEPTION_HISTORY_MODE={raw!r}")
    return aliases[compact]

def _normalize_history_state_key(state_key):
    value=str(state_key or "__UNKNOWN_STATE__").strip()
    if value.lower().endswith('.html'): value=value[:-5]
    return value or "__UNKNOWN_STATE__"

def _history_bucket(mode,state_key,create=False):
    if mode=="NOHISTORY": return None
    if mode=="GLOBAL": return _GLOBAL_HISTORY
    key=_normalize_history_state_key(state_key)
    return _HISTORY_BY_STATE.setdefault(key,[]) if create else _HISTORY_BY_STATE.get(key,[])

def _positive_env(name,default=None):
    raw=os.getenv(name,'').strip()
    if not raw: return default
    try: value=int(raw)
    except ValueError as exc: raise RuntimeError(f"{name} must be a positive integer") from exc
    if value<=0: raise RuntimeError(f"{name} must be > 0")
    return value

def _get_model_context_limit(model_name):
    override=_positive_env('TESTCEPTION_HISTORY_CONTEXT_LIMIT')
    if override is not None: return override,'env'
    try:
        fn=getattr(litellm,'get_model_info',None)
        if callable(fn):
            info=fn(model_name) or {}
            for key in ('max_input_tokens','max_tokens'):
                value=info.get(key)
                if value is not None and int(value)>0: return int(value),f'litellm:{key}'
    except Exception: pass
    return 128000,'fallback'

def _get_history_safety_tokens(limit):
    override=_positive_env('TESTCEPTION_HISTORY_SAFETY_TOKENS')
    return override if override is not None else max(2048,int(limit*0.02))

def _fallback_token_estimate(messages):
    chars=sum(len(str(m.get('role','')))+len(str(m.get('content',''))) for m in (messages or []))
    return max(1,(chars+3)//4+6*len(messages or []))

def _estimate_messages_tokens(messages,model_name):
    counter=getattr(litellm,'token_counter',None)
    if callable(counter):
        try:
            value=int(counter(model=model_name,messages=messages))
            if value>0: return value,'litellm'
        except Exception: pass
    return _fallback_token_estimate(messages),'fallback_chars'

def _complete_history_turns(history):
    turns=[]; idx=0; history=history or []
    while idx+1<len(history):
        a,b=history[idx],history[idx+1]
        if a.get('role')=='user' and b.get('role')=='assistant':
            turns.append([{'role':a['role'],'content':a['content']},{'role':b['role'],'content':b['content']}]); idx+=2
        else: idx+=1
    return turns

def _record_history_selection(record):
    global _HISTORY_SELECTION_CALL_SEQ
    _HISTORY_SELECTION_CALL_SEQ+=1; record=dict(record); record['call']=_HISTORY_SELECTION_CALL_SEQ; _HISTORY_SELECTION_STATS.append(record)
    return _HISTORY_SELECTION_CALL_SEQ

def select_conversation_history_for_context(state_key,system_prompt,current_prompt,model_name,max_output_tokens):
    mode=get_conversation_history_mode()
    if mode=='NOHISTORY': return []
    turns=_complete_history_turns(_history_bucket(mode,state_key,False) or []); stored=len(turns)
    limit,limit_source=_get_model_context_limit(model_name); safety=_get_history_safety_tokens(limit)
    budget=max(1,limit-max(0,int(max_output_tokens or 0))-safety)
    base=[{'role':'system','content':system_prompt},{'role':'user','content':current_prompt}]
    base_tokens,counter_source=_estimate_messages_tokens(base,model_name)
    selected=[]; estimated=base_tokens
    for turn in reversed(turns):
        candidate=turn+selected; messages=[base[0],*candidate,base[1]]; tokens,_=_estimate_messages_tokens(messages,model_name)
        if tokens>budget: break
        selected=candidate; estimated=tokens
    retained=len(selected)//2; dropped=max(0,stored-retained); hist_tokens=max(0,estimated-base_tokens); util=estimated/budget if budget else 1.0
    call=_record_history_selection({'mode':mode,'state':_normalize_history_state_key(state_key),'stored_turns':stored,'retained_turns':retained,'dropped_turns':dropped,'context_limit':limit,'context_source':limit_source,'input_budget':budget,'base_tokens':base_tokens,'selected_history_tokens':hist_tokens,'estimated_input_tokens':estimated,'token_counter_source':counter_source,'utilization':util})
    print('🧠 HISTORY_BUDGET | '+f'diag_elapsed={_rq2_elapsed():.3f} | call={call} | mode={mode} | state={_normalize_history_state_key(state_key)} | stored_turns={stored} | retained_turns={retained} | dropped_turns={dropped} | base_tokens={base_tokens} | history_tokens={hist_tokens} | estimated_input_tokens={estimated} | input_budget={budget} | context_limit={limit} | context_source={limit_source} | counter={counter_source}')
    return selected

def remember_conversation_turn(state_key,user_prompt,assistant_decision):
    mode=get_conversation_history_mode()
    if mode=='NOHISTORY': return
    history=_history_bucket(mode,state_key,True)
    history.extend([{'role':'user','content':str(user_prompt)},{'role':'assistant','content':json.dumps(assistant_decision,ensure_ascii=False,separators=(',',':'))}])
    actions=assistant_decision.get('actions',[]) if isinstance(assistant_decision,dict) else []
    print('🧠 HISTORY_COMMIT | '+f'mode={mode} | state={_normalize_history_state_key(state_key)} | effective_actions={len(actions) if isinstance(actions,list) else 0} | stored_turns={len(history)//2}')

def reset_conversation_history():
    global _HISTORY_SELECTION_CALL_SEQ,_RQ2_LAST_STATE
    _HISTORY_BY_STATE.clear(); _GLOBAL_HISTORY.clear(); _HISTORY_SELECTION_STATS.clear(); _HISTORY_SELECTION_CALL_SEQ=0
    _RQ2_SEEN_STATES.clear(); _RQ2_REVISIT_RECORDED.clear(); _RQ2_LAST_STATE=None

def get_conversation_history_stats():
    mode=get_conversation_history_mode()
    if mode=='NOHISTORY': return {'mode':mode,'turns':0,'states':0,'selection_calls':0,'retained_turns_avg':0.0,'retained_turns_min':0,'retained_turns_max':0,'max_input_utilization_pct':0.0}
    stored=len(_GLOBAL_HISTORY)//2 if mode=='GLOBAL' else sum(len(h)//2 for h in _HISTORY_BY_STATE.values())
    states=None if mode=='GLOBAL' else len(_HISTORY_BY_STATE)
    vals=[int(x.get('retained_turns',0)) for x in _HISTORY_SELECTION_STATS if x.get('mode')==mode]
    utils=[float(x.get('utilization',0.0)) for x in _HISTORY_SELECTION_STATS if x.get('mode')==mode]
    return {'mode':mode,'turns':stored,'states':states,'selection_calls':len(vals),'retained_turns_avg':sum(vals)/len(vals) if vals else 0.0,'retained_turns_min':min(vals) if vals else 0,'retained_turns_max':max(vals) if vals else 0,'max_input_utilization_pct':100.0*max(utils) if utils else 0.0}

def _log_history_configuration_once():
    global _HISTORY_CONFIG_LOGGED
    if _HISTORY_CONFIG_LOGGED: return
    mode=get_conversation_history_mode(); limit,source=_get_model_context_limit(LLM_MODEL); safety=_get_history_safety_tokens(limit)
    print('🧠 TESTCEPTION_HISTORY_MODE='+f'{mode} | history_policy=adaptive_token_budget | context_limit={limit} | context_source={source} | safety_tokens={safety}')
    _HISTORY_CONFIG_LOGGED=True

def _action_sig(action,elements=None):
    if not isinstance(action,dict): return None
    name=str(action.get('action','click') or 'click').strip().lower()
    if name=='backtrack': return None
    sid=str(action.get('selected_id','') or '').strip().replace('[','').replace(']',''); element=None
    for e in elements or []:
        if isinstance(e,dict) and str(e.get('llm_id',''))==sid: element=e; break
    if element is not None:
        tag=str(element.get('tag','') or '').lower(); typ=str(element.get('type_attr','') or '').lower()
        if tag=='input' and typ in {'submit','button','reset','checkbox','radio'}: name='click'
        elif tag in {'input','textarea'}: name='input'
        elif tag in {'select','mat-select'}: name='select'
        else: name='click'
    xp=action.get('robust_xpath') or (element or {}).get('xpath') or (element or {}).get('absolute_xpath') or ''
    xp=normalize_xpath(xp)
    return (name,xp) if xp else None

def _history_sigs(messages):
    out=set()
    for m in messages or []:
        if not isinstance(m,dict) or m.get('role')!='assistant': continue
        try: payload=json.loads(m.get('content',''))
        except Exception: continue
        for a in payload.get('actions',[]) if isinstance(payload,dict) else []:
            sig=_action_sig(a)
            if sig: out.add(sig)
    return out

def _current_sigs(elements):
    out=set()
    for e in elements or []:
        if not isinstance(e,dict): continue
        sig=_action_sig({'selected_id':e.get('llm_id'),'robust_xpath':e.get('xpath') or e.get('absolute_xpath')},[e])
        if sig: out.add(sig)
    return out

def _log_snapshot(mode,state_key):
    stats={'stored_turns':0,'retained_turns':0,'dropped_turns':0,'selected_history_tokens':0,'estimated_input_tokens':0,'input_budget':0} if mode=='NOHISTORY' or not _HISTORY_SELECTION_STATS else _HISTORY_SELECTION_STATS[-1]
    print('🧠 RQ2_HISTORY_SNAPSHOT | '+f'diag_elapsed={_rq2_elapsed():.3f} | mode={mode} | state={_normalize_history_state_key(state_key)} | stored_turns={int(stats.get("stored_turns",0) or 0)} | retained_turns={int(stats.get("retained_turns",0) or 0)} | dropped_turns={int(stats.get("dropped_turns",0) or 0)} | history_tokens={int(stats.get("selected_history_tokens",0) or 0)} | estimated_input_tokens={int(stats.get("estimated_input_tokens",0) or 0)} | input_budget={int(stats.get("input_budget",0) or 0)}')

def _log_stale(mode,state_key,history_messages,elements,decision):
    hs=_history_sigs(history_messages); cs=_current_sigs(elements); ps=[]
    for a in decision.get('actions',[]) if isinstance(decision,dict) else []:
        sig=_action_sig(a,elements)
        if sig: ps.append(sig)
    href=sum(1 for x in ps if x in hs); stale_actions=sum(1 for x in ps if x in hs and x not in cs)
    eligible=int(mode!='NOHISTORY' and bool(hs) and bool(ps)); stale=int(eligible and stale_actions>0)
    print('🧠 STALE_REFERENCE | '+f'diag_elapsed={_rq2_elapsed():.3f} | mode={mode} | state={_normalize_history_state_key(state_key)} | eligible={eligible} | stale={stale} | stale_actions={stale_actions} | proposal_actions={len(ps)} | history_referenced_actions={href} | history_signatures={len(hs)} | current_signatures={len(cs)}')

def _log_revisit(mode,state_key,visited_ids,elements,decision):
    global _RQ2_LAST_STATE
    state=_normalize_history_state_key(state_key); seen=state in _RQ2_SEEN_STATES; returned=seen and _RQ2_LAST_STATE is not None and _RQ2_LAST_STATE!=state
    visited={str(v).strip().replace('[','').replace(']','') for v in (visited_ids or []) if str(v).strip()}; current={str(e.get('llm_id','')) for e in (elements or []) if isinstance(e,dict) and e.get('llm_id')}; unexplored=current-visited
    if returned and state not in _RQ2_REVISIT_RECORDED and visited and unexplored:
        selected=''
        for a in decision.get('actions',[]) if isinstance(decision,dict) else []:
            c=str(a.get('selected_id','') or '').strip().replace('[','').replace(']','')
            if c and c.upper()!='NONE': selected=c; break
        avoided=int(bool(selected) and selected not in visited); repeated=int(bool(selected) and selected in visited)
        print('🧠 REVISIT_AVOIDANCE | '+f'diag_elapsed={_rq2_elapsed():.3f} | mode={mode} | state={state} | eligible=1 | avoided={avoided} | repeated={repeated} | visited_actions={len(visited)} | unexplored_executable={len(unexplored)} | selected_id={selected or "NONE"}')
        _RQ2_REVISIT_RECORDED.add(state)
    _RQ2_SEEN_STATES.add(state); _RQ2_LAST_STATE=state

'''
s=s.replace(anchor,anchor+history,1)
old='def ask_worker_llm(prompt_text, elements=None, visited_ids=None, preferred_xpaths=None, max_actions=15):\n    print("🧠 Worker LLM (Instructor & Pydantic) sayfayı analiz ediyor...")\n'
new='def ask_worker_llm(prompt_text, elements=None, visited_ids=None, preferred_xpaths=None, max_actions=15, state_key=None):\n    print("🧠 Worker LLM (Instructor & Pydantic) sayfayı analiz ediyor...")\n    _log_history_configuration_once()\n'
if old not in s: raise SystemExit('ask_worker_llm signature anchor missing')
s=s.replace(old,new,1)
old='''    12. Return BACKTRACK with selected_id NONE only when:\n\n        - no [RECORDED_UNTRIED] transition remains;\n        - no meaningful [DOM_DISCOVERY_CANDIDATE]\n          remains;\n        - no incomplete business form remains.\n    """\n'''
new='''    12. Return BACKTRACK with selected_id NONE only when:\n\n        - no [RECORDED_UNTRIED] transition remains;\n        - no meaningful [DOM_DISCOVERY_CANDIDATE]\n          remains;\n        - no incomplete business form remains.\n\n    13. CURRENT CONTEXT OVERRIDES HISTORY:\n       - The current state snapshot is authoritative.\n       - Older conversational messages are historical context only.\n       - Current ALREADY_TRIED/RECORDED state and Mentor memory override history.\n    """\n'''
if old not in s: raise SystemExit('prompt anchor missing')
s=s.replace(old,new,1)
old='''    if not IS_OLLAMA_MODEL and not OPENROUTER_API_KEY:\n        raise RuntimeError(\n            "OPENROUTER_API_KEY tanımlı değil. "\n            "Remote model kullanırken API key'i terminal oturumunda export edin."\n        )\n\n    try:\n'''
new='''    if not IS_OLLAMA_MODEL and not OPENROUTER_API_KEY:\n        raise RuntimeError(\n            "OPENROUTER_API_KEY tanımlı değil. "\n            "Remote model kullanırken API key'i terminal oturumunda export edin."\n        )\n\n    history_mode=get_conversation_history_mode()\n    history_messages=select_conversation_history_for_context(state_key,qa_master_prompt,prompt_text,LLM_MODEL,worker_max_tokens)\n    _log_snapshot(history_mode,state_key)\n    if history_mode!="NOHISTORY":\n        print("🧠 HISTORY_CONTEXT | "+f"mode={history_mode} | state={_normalize_history_state_key(state_key)} | retained_turns={len(history_messages)//2}")\n\n    try:\n'''
if old not in s: raise SystemExit('history selection anchor missing')
s=s.replace(old,new,1)
old='''        completion_kwargs = {\n            "model": LLM_MODEL,\n            "response_model": TestDecision,\n            "messages": [\n                {"role": "system", "content": qa_master_prompt},\n                {"role": "user", "content": prompt_text},\n            ],\n            "temperature": 0.2,\n            "max_tokens": worker_max_tokens,\n        }\n'''
new='''        messages=[{"role":"system","content":qa_master_prompt},*history_messages,{"role":"user","content":prompt_text}]\n        completion_kwargs = {\n            "model": LLM_MODEL,\n            "response_model": TestDecision,\n            "messages": messages,\n            "temperature": 0.2,\n            "max_tokens": worker_max_tokens,\n        }\n'''
if old not in s: raise SystemExit('completion kwargs anchor missing')
s=s.replace(old,new,1)
old='''        decision = client.chat.completions.create(\n            **completion_kwargs\n        )\n\n        return decision.model_dump()\n\n    except Exception as e:\n        print(f"⚠️ LLM çağrısı hata verdi: {e}. Fallback kullanılacak.")\n        return build_backtrack()\n'''
new='''        decision = client.chat.completions.create(\n            **completion_kwargs\n        )\n        decision_dict=decision.model_dump()\n        _log_stale(history_mode,state_key,history_messages,elements,decision_dict)\n        _log_revisit(history_mode,state_key,visited_ids,elements,decision_dict)\n        return decision_dict\n\n    except Exception as e:\n        print(f"⚠️ LLM çağrısı hata verdi: {e}. Fallback kullanılacak.")\n        fallback=build_backtrack(); fallback["_testception_provider_error"]=True; return fallback\n'''
if old not in s: raise SystemExit('return anchor missing')
s=s.replace(old,new,1)
p.write_text(s,encoding='utf-8'); print('worker patched successfully')
PY

log "Patching mentor_orchestrator.py 124521 for accepted-turn history commits"
python3 - "$MENTOR" <<'PY'
import sys
from pathlib import Path
p=Path(sys.argv[1]); s=p.read_text(encoding='utf-8')
if '# TESTCEPTION_RQ2_MENTOR_HISTORY_V3' in s:
    print('mentor already RQ2-ready'); raise SystemExit(0)
old='from worker_agent import ask_worker_llm, build_fallback_decision, validate_llm_decision\n'
if old not in s: raise SystemExit('mentor import anchor missing; expected 124521 base')
s=s.replace(old,'# TESTCEPTION_RQ2_MENTOR_HISTORY_V3\nfrom worker_agent import (\n    ask_worker_llm, build_fallback_decision, validate_llm_decision,\n    remember_conversation_turn, get_conversation_history_stats,\n    get_conversation_history_mode, reset_conversation_history,\n)\n',1)
old='''        decision = None\n\n        for attempt in range(2):\n            llm_text = ask_worker_llm(\n                prompt,\n                elements=elements,\n                visited_ids=memory_visited_ids[current_state],\n                preferred_xpaths=preferred_xpaths,\n                max_actions=15\n            )\n\n            parsed = parse_llm_response(llm_text)\n            decision = validate_llm_decision(parsed, elements) if parsed else None\n\n            if decision:\n                break\n'''
new='''        decision = None\n        decision_from_valid_llm = False\n\n        for attempt in range(2):\n            llm_text = ask_worker_llm(\n                prompt, elements=elements,\n                visited_ids=memory_visited_ids[current_state],\n                preferred_xpaths=preferred_xpaths, max_actions=15,\n                state_key=current_state,\n            )\n            parsed = parse_llm_response(llm_text)\n            provider_fallback = bool(isinstance(parsed, dict) and parsed.get("_testception_provider_error"))\n            decision = validate_llm_decision(parsed, elements) if parsed else None\n            if decision:\n                decision_from_valid_llm = not provider_fallback\n                break\n'''
if old not in s: raise SystemExit('mentor worker-call anchor missing')
s=s.replace(old,new,1)
old='''        if first_action.get("selected_id") == "NONE" or first_action.get("action") == "BACKTRACK":\n            print(f"🔙 Worker LLM backtrack istedi: {decision.get('scenario_reason', '')}")\n            add_scenario_if_new(current_path.copy())\n'''
new='''        if first_action.get("selected_id") == "NONE" or first_action.get("action") == "BACKTRACK":\n            print(f"🔙 Worker LLM backtrack istedi: {decision.get('scenario_reason', '')}")\n            if decision_from_valid_llm:\n                remember_conversation_turn(current_state,prompt,{"scenario_reason":decision.get("scenario_reason",""),"actions":[{"selected_id":"NONE","action":"BACKTRACK","input_value":"","robust_xpath":""}]})\n            add_scenario_if_new(current_path.copy())\n'''
if old not in s: raise SystemExit('backtrack anchor missing')
s=s.replace(old,new,1)
old='''        seen_action_keys_in_response = set()\n\n        for act in actions_list:\n'''
new='''        seen_action_keys_in_response = set()\n        effective_history_actions = []\n\n        for act in actions_list:\n'''
if old not in s: raise SystemExit('effective-history init anchor missing')
s=s.replace(old,new,1)
old='''            temp_path.append(step)\n            applied_any_action = True\n'''
new='''            temp_path.append(step)\n            applied_any_action = True\n            effective_history_actions.append({"selected_id":sid,"action":action,"input_value":input_value,"robust_xpath":stable_xpath})\n'''
if old not in s: raise SystemExit('accepted-action anchor missing')
s=s.replace(old,new,1)
old='''        if dom_only_leaf:\n            add_scenario_if_new(\n'''
new='''        if decision_from_valid_llm and effective_history_actions:\n            remember_conversation_turn(current_state,prompt,{"scenario_reason":scenario_reason,"actions":effective_history_actions})\n        elif decision_from_valid_llm and not effective_history_actions and get_conversation_history_mode() != "NOHISTORY":\n            print("🧠 HISTORY_COMMIT_SKIPPED | "+f"mode={get_conversation_history_mode()} | state={current_state.replace('.html','')} | reason=no_effective_action")\n\n        if dom_only_leaf:\n            add_scenario_if_new(\n'''
if old not in s: raise SystemExit('history commit anchor missing')
s=s.replace(old,new,1)
old='''    initial_unexplored = count_unexplored_recorded_edges()\n'''
new='''    reset_conversation_history()\n    initial_unexplored = count_unexplored_recorded_edges()\n'''
if old not in s: raise SystemExit('reset anchor missing')
s=s.replace(old,new,1)
old='''    print("=" * 50)\n\n\n\n\n    generate_dante_suites(\n'''
new='''    history_stats=get_conversation_history_stats()\n    print("🧠 HISTORY_SUMMARY | "+f"mode={history_stats.get('mode')} | stored_turns={history_stats.get('turns')} | states={history_stats.get('states')} | selection_calls={history_stats.get('selection_calls')}")\n    if history_stats.get("mode") in {"LOCAL","GLOBAL"}:\n        print("🧠 HISTORY_RETENTION_SUMMARY | "+f"calls={history_stats.get('selection_calls',0)} | retained_avg={history_stats.get('retained_turns_avg',0.0):.2f} | retained_min={history_stats.get('retained_turns_min',0)} | retained_max={history_stats.get('retained_turns_max',0)} | max_input_utilization={history_stats.get('max_input_utilization_pct',0.0):.2f}%")\n    print("=" * 50)\n\n    generate_dante_suites(\n'''
if old not in s: raise SystemExit('history summary anchor missing')
s=s.replace(old,new,1)
p.write_text(s,encoding='utf-8'); print('mentor patched successfully')
PY

log "Checking existing run-testception.sh --reuse-crawl support"

# The current 20261103-133402 runner already implements --reuse-crawl.
# RQ2 must not patch the runner; only verify that the checked-in runner
# exposes the required fixed-crawl mechanism.
grep -q -- '--reuse-crawl' "$RUNNER" \
    || die "Current run-testception.sh does not support --reuse-crawl. Use the 20261103-133402 runner."

grep -q 'REUSE_CRAWL="false"' "$RUNNER" \
    || die "run-testception.sh has --reuse-crawl text but not the expected REUSE_CRAWL implementation."

grep -q 'Reusing existing Crawljax exploration' "$RUNNER" \
    || die "run-testception.sh does not contain the expected reuse-crawl execution branch."

echo "run-testception.sh reuse-crawl validation: PASS"

python3 -m py_compile "$WORKER" "$MENTOR" || die "patched Python source has syntax error"
bash -n "$RUNNER" || die "run-testception.sh has syntax error"
bash -n "$CRAWLER" || die "run-crawling.sh has syntax error"
grep -q 'TESTCEPTION_RQ2_HISTORY_V3_ADAPTIVE' "$WORKER" || die "worker RQ2 marker missing"
grep -q 'state_key=current_state' "$MENTOR" || die "mentor state_key hook missing"
echo "RQ2 source patch validation: PASS"

if [[ "${RQ2_PATCH_ONLY:-0}" == "1" ]]; then
    echo "Patch-only validation complete; originals will be restored."
    exit 0
fi

if [[ "$TESTCEPTION_LLM_MODEL" != ollama/* && -z "${OPENROUTER_API_KEY:-}" ]]; then
    die "OPENROUTER_API_KEY is not set for remote model: $TESTCEPTION_LLM_MODEL"
fi

command -v docker >/dev/null 2>&1 || die "Docker is required"
docker info >/dev/null 2>&1 || die "Docker daemon is not running"

crawl_dir_for(){ printf '%s' "$ROOT_DIR/dante/applications/$1/localhost/crawl-with-inputs"; }
crawl_hash(){ local d="$1"; ( cd "$d"; find result.json doms -type f -print0 2>/dev/null | sort -z | xargs -0 sha256sum | sha256sum | awk '{print $1}' ); }
archive_run(){
    local app="$1" run_dir="$2"; mkdir -p "$run_dir/artifacts"
    local legacy="$ROOT_DIR/dante/applications/$app/testsuite-$app/src/main/java/tests"
    local sel="$ROOT_DIR/dante/applications/$app/testsuite-$app-selenium4/src/test/java/tests"
    if [[ -d "$legacy" ]]; then mkdir -p "$run_dir/artifacts/legacy-tests"; find "$legacy" -maxdepth 1 -type f -name 'GeneratedTestSuite*.java' -exec cp -a {} "$run_dir/artifacts/legacy-tests/" \; 2>/dev/null || true; fi
    if [[ -d "$sel" ]]; then mkdir -p "$run_dir/artifacts/selenium4-tests"; find "$sel" -maxdepth 1 -type f -name 'GeneratedTestSuite*.java' -exec cp -a {} "$run_dir/artifacts/selenium4-tests/" \; 2>/dev/null || true; fi
    if [[ -d "$ROOT_DIR/coverage-results/$app" ]]; then mkdir -p "$run_dir/artifacts/coverage"; rsync -a "$ROOT_DIR/coverage-results/$app/" "$run_dir/artifacts/coverage/" || true; fi
}

run_mode(){
    local app="$1" mode="$2" reuse="$3"; local lower; lower="$(printf '%s' "$mode" | tr '[:upper:]' '[:lower:]')"; local run_dir="$OUT_DIR/$app/$lower"; mkdir -p "$run_dir"
    export TESTCEPTION_HISTORY_MODE="$mode"; export TESTCEPTION_LLM_METRICS_FILE="$run_dir/llm-calls.jsonl"; : > "$TESTCEPTION_LLM_METRICS_FILE"
    local crawl_dir; crawl_dir="$(crawl_dir_for "$app")"; local canonical="$OUT_DIR/$app/canonical-crawl/crawl-with-inputs"
    if [[ "$reuse" == "true" ]]; then
        [[ -f "$canonical/result.json" ]] || die "canonical crawl missing for $app"
        rm -rf "$crawl_dir"; mkdir -p "$(dirname "$crawl_dir")"; rsync -a "$canonical/" "$crawl_dir/"
        crawl_hash "$crawl_dir" > "$run_dir/crawl-before.sha256"; cp "$OUT_DIR/$app/canonical-crawl/crawl.sha256" "$run_dir/canonical-crawl.sha256"
        cmp -s "$run_dir/crawl-before.sha256" "$run_dir/canonical-crawl.sha256" || die "crawl restore hash mismatch: $app/$mode"
    fi
    log "RUN $app / $mode"
    local args=("$app" --full "$HEADLESS_FLAG" "$FAST_FLAG" "$PROGRESS_FLAG"); [[ "$reuse" == "true" ]] && args+=(--reuse-crawl)
    set +e; ( cd "$ROOT_DIR"; "$RUNNER" "${args[@]}" ) 2>&1 | tee "$run_dir/run.log"; local status="${PIPESTATUS[0]}"; set -e
    echo "$status" > "$run_dir/exit-code.txt"
    if [[ "$status" -eq 0 ]]; then
        echo PASS > "$run_dir/status.txt"
    else
        echo FAIL > "$run_dir/status.txt"
    fi

# Always preserve generated artifacts.
# A later coverage failure must not destroy a successfully generated suite.
    archive_run "$app" "$run_dir"
    if [[ "$reuse" == "false" && -f "$crawl_dir/result.json" && -d "$crawl_dir/doms" ]]; then
        local root="$OUT_DIR/$app/canonical-crawl"; rm -rf "$root"; mkdir -p "$root/crawl-with-inputs"; rsync -a "$crawl_dir/" "$root/crawl-with-inputs/"; crawl_hash "$root/crawl-with-inputs" > "$root/crawl.sha256"; sha256sum "$root/crawl-with-inputs/result.json" | awk '{print $1}' > "$root/result-json.sha256"; find "$root/crawl-with-inputs/doms" -maxdepth 1 -type f -name '*.html' | wc -l | tr -d ' ' > "$root/dom-count.txt"
    fi
    if [[ "$reuse" == "true" && -f "$crawl_dir/result.json" ]]; then crawl_hash "$crawl_dir" > "$run_dir/crawl-after.sha256"; cmp -s "$run_dir/crawl-after.sha256" "$run_dir/canonical-crawl.sha256" || die "crawl changed during reused run: $app/$mode"; fi
}

cat > "$OUT_DIR/experiment-config.txt" <<EOF
worker_base=20261103-124520
mentor_base=20261103-124521
apps=$APPS_STR
modes=NOHISTORY LOCAL GLOBAL
model=$TESTCEPTION_LLM_MODEL
crawl_minutes=$CRAWL_MINUTES
worker_max_tokens=$TESTCEPTION_WORKER_MAX_TOKENS
state_iterations=$TESTCEPTION_STATE_ITERATIONS
max_depth=$TESTCEPTION_MAX_DEPTH
history_policy=adaptive_token_budget
crawler_path_policy=current_repo_dante_root
EOF
git rev-parse HEAD > "$OUT_DIR/git-commit.txt" 2>/dev/null || true

# ---------------------------------------------------------------------------
# RQ2 PRE-EXISTING CRAWL MODE
#
# Crawljax is NEVER executed by this experiment.
# The crawl-with-inputs directory supplied before the experiment is copied
# once into the experiment directory and becomes the immutable canonical
# crawl for NOHISTORY, LOCAL and GLOBAL.
# ---------------------------------------------------------------------------

prepare_existing_canonical_crawl() {
    local app="$1"

    local crawl_dir
    crawl_dir="$(crawl_dir_for "$app")"

    local canonical_root="$OUT_DIR/$app/canonical-crawl"
    local canonical="$canonical_root/crawl-with-inputs"

    echo
    echo "============================================================"
    echo " PREPARING EXISTING CRAWL: $app"
    echo "============================================================"
    echo "Source: $crawl_dir"

    [[ -f "$crawl_dir/result.json" ]] || {
        echo "ERROR: Existing result.json missing:"
        echo "  $crawl_dir/result.json"
        return 1
    }

    [[ -d "$crawl_dir/doms" ]] || {
        echo "ERROR: Existing DOM directory missing:"
        echo "  $crawl_dir/doms"
        return 1
    }

    local dom_count
    dom_count="$(
        find "$crawl_dir/doms" \
            -maxdepth 1 \
            -type f \
            -name '*.html' \
            | wc -l \
            | tr -d ' '
    )"

    echo "DOM snapshots: $dom_count"

    # Show result.json state/edge counts before spending any LLM credits.
    python3 - "$crawl_dir/result.json" <<'PY'
import json
import sys
from pathlib import Path

p = Path(sys.argv[1])

with p.open("r", encoding="utf-8") as f:
    data = json.load(f)

states = data.get("states", {})
edges = data.get("edges", [])
stats = data.get("statistics", {})
state_stats = stats.get("stateStats", {})

print(f"result.json states : {len(states)}")
print(f"result.json edges  : {len(edges)}")
print(f"statistics states  : {state_stats.get('totalNumberOfStates', 'n/a')}")
print(f"exitStatus         : {data.get('exitStatus', 'n/a')}")

if len(states) == 0:
    raise SystemExit("ERROR: result.json contains zero states")

if len(edges) == 0:
    print("WARNING: result.json contains zero edges")
PY

    # Make an immutable experiment-local copy BEFORE any mode starts.
    rm -rf "$canonical_root"
    mkdir -p "$canonical"

    rsync -a \
        "$crawl_dir/" \
        "$canonical/"

    # Record hashes.
    crawl_hash "$canonical" \
        > "$canonical_root/crawl.sha256"

    sha256sum "$canonical/result.json" \
        | awk '{print $1}' \
        > "$canonical_root/result-json.sha256"

    find "$canonical/doms" \
        -maxdepth 1 \
        -type f \
        -name '*.html' \
        | wc -l \
        | tr -d ' ' \
        > "$canonical_root/dom-count.txt"

    echo
    echo "Canonical crawl prepared:"
    echo "  $canonical"

    echo -n "Canonical crawl SHA256: "
    cat "$canonical_root/crawl.sha256"

    echo -n "result.json SHA256    : "
    cat "$canonical_root/result-json.sha256"

    echo -n "DOM count             : "
    cat "$canonical_root/dom-count.txt"
    echo
}


for app in "${APPS[@]}"; do

    log "APPLICATION $app: EXISTING FIXED CRAWL -> NOHISTORY / LOCAL / GLOBAL"

    # Take the manually supplied old-PC crawl as the canonical input.
    if ! prepare_existing_canonical_crawl "$app"; then
        mkdir -p "$OUT_DIR/$app"
        echo INVALID_EXISTING_CRAWL > "$OUT_DIR/$app/skip-reason.txt"
        echo "Skipping $app."
        continue
    fi

    # IMPORTANT:
    # ALL THREE MODES USE EXACTLY THE SAME CANONICAL CRAWL.
    # No fresh Crawljax execution occurs.

    run_mode "$app" NOHISTORY true
    run_mode "$app" LOCAL     true
    run_mode "$app" GLOBAL    true

done

log "Postprocessing RQ2 results"
python3 - "$OUT_DIR" <<'PY'
import csv,json,math,re,statistics,sys
from pathlib import Path
root=Path(sys.argv[1]); apps=['dimeshift','petclinic','phoenix','retroboard','splittypie']; modes=['nohistory','local','global']; checkpoints=[25,50,75,100]
hist_re=re.compile(r'RQ2_HISTORY_SNAPSHOT\s*\|\s*diag_elapsed=(?P<elapsed>[0-9.]+)\s*\|\s*mode=(?P<mode>NOHISTORY|LOCAL|GLOBAL)\s*\|\s*state=(?P<state>.*?)\s*\|\s*stored_turns=(?P<stored>\d+)\s*\|\s*retained_turns=(?P<retained>\d+)\s*\|\s*dropped_turns=(?P<dropped>\d+)\s*\|\s*history_tokens=(?P<history>\d+)\s*\|\s*estimated_input_tokens=(?P<input>\d+)\s*\|\s*input_budget=(?P<budget>\d+)')
stale_re=re.compile(r'STALE_REFERENCE\s*\|\s*diag_elapsed=(?P<elapsed>[0-9.]+)\s*\|\s*mode=(?P<mode>NOHISTORY|LOCAL|GLOBAL)\s*\|\s*state=(?P<state>.*?)\s*\|\s*eligible=(?P<eligible>[01])\s*\|\s*stale=(?P<stale>[01])\s*\|\s*stale_actions=(?P<stale_actions>\d+)\s*\|\s*proposal_actions=(?P<proposal_actions>\d+)\s*\|\s*history_referenced_actions=(?P<history_ref>\d+)')
rev_re=re.compile(r'REVISIT_AVOIDANCE\s*\|\s*diag_elapsed=(?P<elapsed>[0-9.]+)\s*\|\s*mode=(?P<mode>NOHISTORY|LOCAL|GLOBAL)\s*\|\s*state=(?P<state>.*?)\s*\|\s*eligible=(?P<eligible>[01])\s*\|\s*avoided=(?P<avoided>[01])\s*\|\s*repeated=(?P<repeated>[01])')
def ffloat(text,patterns):
    for p in patterns:
        m=re.search(p,text,re.I)
        if m:
            try:return float(m.group(1))
            except:pass
    return None
def ftext(text,patterns):
    for p in patterns:
        m=re.search(p,text,re.I)
        if m:return m.group(1).strip()
    return ''
def tests(run):
    vals=[]
    for p in (run/'artifacts').rglob('GeneratedTestSuite*.java'):
        try: vals.append(len(re.findall(r'\bpublic\s+void\s+test\d{3,}\s*\(',p.read_text(errors='replace'))))
        except:pass
    return max(vals) if vals else 0
def metrics(run):
    p=run/'llm-calls.jsonl'; rec=[]
    if p.exists():
        for line in p.read_text(errors='replace').splitlines():
            try:r=json.loads(line)
            except:continue
            if r.get('event')=='llm_call':rec.append(r)
    si=lambda k:sum(int(r.get(k) or 0) for r in rec)
    return {'calls':len(rec),'success':sum(r.get('status')=='success' for r in rec),'errors':sum(r.get('status')=='error' for r in rec),'prompt':si('prompt_tokens'),'completion':si('completion_tokens'),'total':si('total_tokens'),'cost':sum(float(r.get('cost_usd') or 0) for r in rec)}
def pct(a,b):return 100.0*a/b if b else ''
summary=[]; H=[]; S=[]; R=[]
for app in apps:
  for mode in modes:
    run=root/app/mode
    if not run.exists():continue
    text=(run/'run.log').read_text(errors='replace') if (run/'run.log').exists() else ''
    status=(run/'status.txt').read_text().strip() if (run/'status.txt').exists() else 'MISSING'; exitc=(run/'exit-code.txt').read_text().strip() if (run/'exit-code.txt').exists() else ''
    for m in hist_re.finditer(text):
        g=m.groupdict(); H.append({'application':app,'mode':mode.upper(),'elapsed_seconds':float(g['elapsed']),'state':g['state'].strip(),'stored_turns':int(g['stored']),'retained_turns':int(g['retained']),'dropped_turns':int(g['dropped']),'history_tokens':int(g['history']),'estimated_input_tokens':int(g['input']),'input_budget':int(g['budget'])})
    ss=[]
    for m in stale_re.finditer(text):
        g=m.groupdict(); e={'application':app,'mode':mode.upper(),'elapsed_seconds':float(g['elapsed']),'state':g['state'].strip(),'eligible':int(g['eligible']),'stale':int(g['stale']),'stale_actions':int(g['stale_actions']),'proposal_actions':int(g['proposal_actions']),'history_referenced_actions':int(g['history_ref'])}; S.append(e); ss.append(e)
    rr=[]
    for m in rev_re.finditer(text):
        g=m.groupdict(); e={'application':app,'mode':mode.upper(),'elapsed_seconds':float(g['elapsed']),'state':g['state'].strip(),'eligible':int(g['eligible']),'avoided':int(g['avoided']),'repeated':int(g['repeated'])}; R.append(e); rr.append(e)
    hh=[e for e in H if e['application']==app and e['mode']==mode.upper()]; mm=metrics(run); se=sum(e['eligible'] for e in ss); sc=sum(e['stale'] for e in ss if e['eligible']); re_=sum(e['eligible'] for e in rr); ra=sum(e['avoided'] for e in rr if e['eligible'])
    d=ffloat(text,[r'DANTE-compatible\s*:\s*([0-9.]+)']); a=ffloat(text,[r'Modern application\s*:\s*([0-9.]+)',r'\bALC\s*[:=]\s*([0-9.]+)']); b=ffloat(text,[r'Raw bundle\s*:\s*([0-9.]+)',r'\bRBC\s*[:=]\s*([0-9.]+)'])
    summary.append({'application':app,'mode':mode.upper(),'status':status,'exit_code':exitc,'generated_tests':tests(run) if status=='PASS' else 0,'dante_compatible_pct':'' if d is None else d,'alc_pct':'' if a is None else a,'rbc_pct':'' if b is None else b,'llm_generation':ftext(text,[r'LLM scenario generation time:\s*([0-9:]+)']),'llm_calls':mm['calls'],'llm_success_calls':mm['success'],'llm_error_calls':mm['errors'],'prompt_tokens':mm['prompt'],'completion_tokens':mm['completion'],'total_tokens':mm['total'],'cost_usd':mm['cost'],'history_decisions':len(hh),'mean_history_tokens':statistics.fmean(e['history_tokens'] for e in hh) if hh else 0.0,'mean_retained_turns':statistics.fmean(e['retained_turns'] for e in hh) if hh else 0.0,'stale_eligible_decisions':se,'stale_reference_decisions':sc,'stale_reference_rate_pct':pct(sc,se),'revisit_eligible_states':re_,'revisit_avoidance_successes':ra,'revisit_avoidance_rate_pct':pct(ra,re_)})
def write(name,rows):
    p=root/name
    if not rows:p.write_text('NO_DATA\n');return
    with p.open('w',newline='') as f:w=csv.DictWriter(f,fieldnames=list(rows[0]));w.writeheader();w.writerows(rows)
write('rq2-summary.csv',summary);write('history-events.csv',H);write('stale-reference-events.csv',S);write('revisit-avoidance-events.csv',R)
wall=[]
for app in apps:
  for mode in ['NOHISTORY','LOCAL','GLOBAL']:
    ev=[e for e in H if e['application']==app and e['mode']==mode]
    if not ev:continue
    horizon=max(e['elapsed_seconds'] for e in ev)
    for cp in checkpoints:
      th=horizon*cp/100; pre=[e for e in ev if e['elapsed_seconds']<=th] or [ev[0]]
      wall.append({'application':app,'mode':mode,'horizon_pct':cp,'horizon_seconds':th,'decisions_in_prefix':len(pre),'cumulative_mean_history_tokens':statistics.fmean(e['history_tokens'] for e in pre),'cumulative_mean_retained_turns':statistics.fmean(e['retained_turns'] for e in pre),'cumulative_mean_dropped_turns':statistics.fmean(e['dropped_turns'] for e in pre)})
write('history-wallclock-horizons.csv',wall)
stwall=[]
for app in apps:
  for mode in ['LOCAL','GLOBAL']:
    ev=[e for e in S if e['application']==app and e['mode']==mode]
    if not ev:continue
    horizon=max(e['elapsed_seconds'] for e in ev)
    for cp in checkpoints:
      pre=[e for e in ev if e['elapsed_seconds']<=horizon*cp/100]; elig=sum(e['eligible'] for e in pre); stale=sum(e['stale'] for e in pre if e['eligible'])
      stwall.append({'application':app,'mode':mode,'horizon_pct':cp,'eligible_decisions':elig,'stale_reference_decisions':stale,'stale_reference_rate_pct':pct(stale,elig)})
write('stale-reference-wallclock-horizons.csv',stwall)
paired=[]
for app in apps:
  for cp in checkpoints:
    lh=next((x for x in wall if x['application']==app and x['mode']=='LOCAL' and x['horizon_pct']==cp),None); gh=next((x for x in wall if x['application']==app and x['mode']=='GLOBAL' and x['horizon_pct']==cp),None); ls=next((x for x in stwall if x['application']==app and x['mode']=='LOCAL' and x['horizon_pct']==cp),None); gs=next((x for x in stwall if x['application']==app and x['mode']=='GLOBAL' and x['horizon_pct']==cp),None)
    if not (lh and gh):continue
    sd=''
    if ls and gs and ls['stale_reference_rate_pct']!='' and gs['stale_reference_rate_pct']!='':sd=gs['stale_reference_rate_pct']-ls['stale_reference_rate_pct']
    paired.append({'application':app,'horizon_pct':cp,'global_minus_local_history_tokens':gh['cumulative_mean_history_tokens']-lh['cumulative_mean_history_tokens'],'global_minus_local_retained_turns':gh['cumulative_mean_retained_turns']-lh['cumulative_mean_retained_turns'],'local_stale_rate_pct':ls['stale_reference_rate_pct'] if ls else '','global_stale_rate_pct':gs['stale_reference_rate_pct'] if gs else '','global_minus_local_stale_rate_pp':sd})
write('paired-history-stale-differences.csv',paired)
cross=[]
for cp in checkpoints:
  rows=[r for r in paired if r['horizon_pct']==cp]
  for metric in ['global_minus_local_history_tokens','global_minus_local_retained_turns','global_minus_local_stale_rate_pp']:
    vals=[float(r[metric]) for r in rows if r.get(metric) not in ('',None)]
    if vals:cross.append({'horizon_pct':cp,'metric':metric,'applications':len(vals),'median':statistics.median(vals),'minimum':min(vals),'maximum':max(vals)})
write('cross-application-history-stale-summary.csv',cross)
lines=['RQ2 FRESH CONTROLLED EXPERIMENT - 124520 BASE','='*78,'']
for r in summary:lines.append(f"{r['application']:10s} {r['mode']:9s} {r['status']:4s} tests={r['generated_tests']:4d} ALC={str(r['alc_pct']):>10s} calls={r['llm_calls']:4d} cost=${r['cost_usd']:.6f} history_mean={r['mean_history_tokens']:.1f} stale={r['stale_reference_decisions']}/{r['stale_eligible_decisions']} revisit={r['revisit_avoidance_successes']}/{r['revisit_eligible_states']}")
(root/'REPORT.txt').write_text('\n'.join(lines)+'\n');print('\n'.join(lines))
PY

log "RQ2 experiment complete"
echo "Experiment directory: $OUT_DIR"
echo "Main report: $OUT_DIR/REPORT.txt"
echo "Main table: $OUT_DIR/rq2-summary.csv"
echo "History horizons: $OUT_DIR/history-wallclock-horizons.csv"
echo "Stale horizons: $OUT_DIR/stale-reference-wallclock-horizons.csv"
echo "Paired differences: $OUT_DIR/paired-history-stale-differences.csv"
echo "Original worker_agent.py, mentor_orchestrator.py and run-crawling.sh will now be restored automatically."

import os
import re
import json
import litellm
import instructor
from pydantic import BaseModel, Field, field_validator, model_validator
from litellm import completion

LLM_MODEL = os.getenv(
    "TESTCEPTION_LLM_MODEL",
    "",
).strip()

OPENROUTER_API_KEY = os.getenv(
    "OPENROUTER_API_KEY",
    "",
).strip()

LLM_API_BASE = os.getenv(
    "TESTCEPTION_LLM_API_BASE",
    "",
).strip()

LLM_THINKING = os.getenv(
    "TESTCEPTION_LLM_THINKING",
    "false",
).strip().lower() in {"1", "true", "yes", "on"}

IS_OLLAMA_MODEL = LLM_MODEL.lower().startswith("ollama/")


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

PLACEHOLDER_RESPONSES = {
    "final_output",
    "final_response",
    "final_json_output",
    "formatted_json_response",
    "final_json_response",
    "final_answer",
    "final_action_response",
    "json_final_output",
    "json_response_participant",
    "backtrack_response",
    "json_output",
    "json_response",
    "final_json_string",
}


class TestAction(BaseModel):
    selected_id: str = Field(description="Seçilen elementin llm_id değeri (örn: el_5). İşlem kalmadıysa 'NONE'")
    robust_xpath: str = Field(description="Seçilen elementin xpath değeri. Yoksa boş bırak.")
    action: str = Field(description="Sadece 'click', 'input', veya 'select' olabilir. İşlem kalmadıysa 'BACKTRACK'")
    input_value: str = Field(description="Eğer action 'input' veya 'select' ise girilecek değer. Yoksa boş bırak.")

class TestDecision(BaseModel):
    scenario_reason: str = Field(description="QA Perspektifiyle bu senaryonun amacı nedir?")
    actions: list[TestAction] = Field(description="Uygulanacak eylemler listesi.")

    # TESTCEPTION_CROSS_MODEL_DECISION_NORMALIZATION_V1
    # Some local models preserve the intended QA decision but serialize it as:
    # {action, element_id, element, reason, next_steps:[...]}.
    # Convert only that serialization shape into the canonical TestDecision
    # schema. No action, element, value, or ordering decision is invented here.
    @model_validator(mode="before")
    @classmethod
    def normalize_cross_model_decision_shape(cls, value):
        if not isinstance(value, dict):
            return value

        # Canonical schema already supplied: leave it untouched.
        if "scenario_reason" in value and "actions" in value:
            return value

        has_alternate_root = (
            "action" in value
            and (
                "element_id" in value
                or "selected_id" in value
                or isinstance(value.get("element"), dict)
            )
        )

        if not has_alternate_root:
            return value

        def normalize_alt_action(item):
            if not isinstance(item, dict):
                return item

            element = item.get("element")
            if not isinstance(element, dict):
                element = {}

            action = str(item.get("action", "click") or "click").strip().lower()
            selected_id = str(
                item.get("selected_id")
                or item.get("element_id")
                or element.get("llm_id")
                or element.get("element_id")
                or ""
            ).strip()

            robust_xpath = str(
                item.get("robust_xpath")
                or item.get("xpath")
                or element.get("xpath")
                or element.get("absolute_xpath")
                or ""
            ).strip()

            input_value = item.get("input_value")
            if input_value is None:
                input_value = item.get("value", "")

            if action == "backtrack":
                selected_id = "NONE"
                robust_xpath = ""
                input_value = ""
            elif action == "click":
                input_value = ""

            return {
                "selected_id": selected_id,
                "robust_xpath": robust_xpath,
                "action": action,
                "input_value": str(input_value or ""),
            }

        actions = [normalize_alt_action(value)]

        next_steps = value.get("next_steps", [])
        if isinstance(next_steps, list):
            actions.extend(
                normalize_alt_action(item)
                for item in next_steps
            )

        reason = (
            value.get("scenario_reason")
            or value.get("reason")
            or value.get("rationale")
            or "LLM selected QA action sequence"
        )

        return {
            "scenario_reason": str(reason),
            "actions": actions,
        }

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
                r"(?i)(click|input|select)\s+(el_\d+)(?:\s+(.+))?",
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

# LiteLLM'i Instructor ile sarıyoruz
# TESTCEPTION_LLM_RESOURCE_METRICS_V1
# Instrument the low-level LiteLLM completion callable. Instructor validation
# retries therefore appear as additional provider calls in the metrics file.

def _testception_metric_value(obj, key, default=None):
    if obj is None:
        return default
    if isinstance(obj, dict):
        return obj.get(key, default)
    return getattr(obj, key, default)


def _testception_write_llm_metric(record):
    metrics_file = os.getenv("TESTCEPTION_LLM_METRICS_FILE", "").strip()
    if not metrics_file:
        return

    try:
        import json
        from pathlib import Path

        path = Path(metrics_file).expanduser()
        path.parent.mkdir(parents=True, exist_ok=True)
        with path.open("a", encoding="utf-8") as f:
            f.write(json.dumps(record, ensure_ascii=False) + "\n")
    except Exception as metric_error:
        print(f"⚠️ LLM metrics write failed: {metric_error}")


def _testception_instrumented_completion(*args, **kwargs):
    import time
    from datetime import datetime, timezone

    started_perf = time.perf_counter()
    started_at = datetime.now(timezone.utc).isoformat()
    model = str(kwargs.get("model") or LLM_MODEL or "")

    try:
        response = completion(*args, **kwargs)
    except Exception as exc:
        _testception_write_llm_metric({
            "event": "llm_call",
            "status": "error",
            "model": model,
            "started_at": started_at,
            "latency_seconds": time.perf_counter() - started_perf,
            "prompt_tokens": None,
            "completion_tokens": None,
            "total_tokens": None,
            "cost_usd": None,
            "error_type": type(exc).__name__,
            "error": str(exc),
        })
        raise

    latency = time.perf_counter() - started_perf
    usage = getattr(response, "usage", None)

    prompt_tokens = _testception_metric_value(usage, "prompt_tokens")
    completion_tokens = _testception_metric_value(usage, "completion_tokens")
    total_tokens = _testception_metric_value(usage, "total_tokens")

    if prompt_tokens is None:
        prompt_tokens = _testception_metric_value(usage, "input_tokens")
    if completion_tokens is None:
        completion_tokens = _testception_metric_value(usage, "output_tokens")

    if (
        total_tokens is None
        and prompt_tokens is not None
        and completion_tokens is not None
    ):
        total_tokens = int(prompt_tokens) + int(completion_tokens)

    hidden = getattr(response, "_hidden_params", None) or {}
    cost = _testception_metric_value(hidden, "response_cost")

    if cost is None:
        try:
            from litellm import completion_cost
            cost = completion_cost(completion_response=response)
        except Exception:
            cost = None

    _testception_write_llm_metric({
        "event": "llm_call",
        "status": "success",
        "model": model,
        "started_at": started_at,
        "latency_seconds": latency,
        "prompt_tokens": int(prompt_tokens) if prompt_tokens is not None else None,
        "completion_tokens": (
            int(completion_tokens) if completion_tokens is not None else None
        ),
        "total_tokens": int(total_tokens) if total_tokens is not None else None,
        "cost_usd": float(cost) if cost is not None else None,
    })

    return response


if IS_OLLAMA_MODEL:
    client = instructor.from_litellm(
        _testception_instrumented_completion,
        mode=instructor.Mode.JSON,
    )
else:
    client = instructor.from_litellm(
        _testception_instrumented_completion
    )


def normalize_xpath(xp):
    if not xp:
        return ""
    return str(xp).replace(" ", "").replace("xpath", "").strip().lower()


def normalize_text(text):
    if not text:
        return ""
    text = str(text).strip().lower()
    text = re.sub(r"\s+", " ", text)
    return text


def fallback_input_value(el):
    """
    Sadece LLM parse edilemezse/boş input döndürürse kullanılan son çare.
    Normal durumda input değerini LLM üretmelidir.
    """
    tag = (el.get("tag") or "").lower()
    type_attr = normalize_text(el.get("type_attr", ""))
    placeholder = normalize_text(el.get("placeholder", ""))
    label = normalize_text(el.get("label_text", ""))
    text = normalize_text(el.get("text", ""))
    name_attr = normalize_text(el.get("name_attr", ""))
    combined = " ".join([placeholder, label, text, name_attr])

    if tag == "select":
        options = el.get("options") or []
        usable = [
            opt for opt in options
            if normalize_text(opt)
               and "select" not in normalize_text(opt)
               and "choose" not in normalize_text(opt)
        ]

        # Coverage için default/ilk seçeneği değil, mümkünse ikinci/alternatif değeri seç.
        if len(usable) >= 2:
            return usable[1]

        if usable:
            return usable[0]

        return options[0] if options else ""

    if type_attr == "email" or "email" in combined:
        return "qa.user@example.com"

    if type_attr == "number" or "amount" in combined or "price" in combined or "count" in combined:
        return "42"

    if type_attr == "date" or "date" in combined or "when" in combined:
        return "2026-01-01"

    if "name" in combined:
        return "QA User"

    if "title" in combined or "subject" in combined:
        return "QA Automation Test"

    if "description" in combined or tag == "textarea":
        return "This is a QA-generated exploratory test input with meaningful content."

    return "QA Test Value"


def is_obviously_low_value_element(el):
    text = normalize_text(el.get("text", ""))
    title = normalize_text(el.get("title_attr", ""))
    aria = normalize_text(el.get("aria_label", ""))
    href_like = " ".join([text, title, aria])

    low_value_keywords = [
        "facebook",
        "twitter",
        "github",
        "source code",
        "language",
        "about",
        "terms",
        "privacy",
        "home page",
    ]

    return any(k in href_like for k in low_value_keywords)


def score_element_for_fallback(el, visited_ids=None, preferred_xpaths=None):
    visited_ids = set(visited_ids or [])
    preferred_xpaths = set(preferred_xpaths or [])

    if el.get("llm_id") in visited_ids:
        return -9999

    if is_obviously_low_value_element(el):
        return -200

    tag = normalize_text(el.get("tag", ""))
    text = normalize_text(el.get("text", ""))
    placeholder = normalize_text(el.get("placeholder", ""))
    label = normalize_text(el.get("label_text", ""))
    title = normalize_text(el.get("title_attr", ""))
    aria = normalize_text(el.get("aria_label", ""))
    role = normalize_text(el.get("role", ""))
    klass = normalize_text(el.get("class_attr", ""))
    xp = normalize_xpath(el.get("xpath", ""))

    combined = " ".join([text, placeholder, label, title, aria, role, klass])

    score = 0

    if xp in preferred_xpaths:
        score += 80

    if tag in {"input", "textarea", "select"}:
        score += 70

    if tag in {"button", "a"}:
        score += 50

    if tag in {"div", "span"}:
        score += 10

    high_value_keywords = [
        "create", "save", "submit", "add", "new",
        "edit", "delete", "remove", "update",
        "transaction", "payment", "amount", "wallet", "goal", "filter", "import",
        "owner", "pet", "visit", "veterinarian", "specialty", "type",
        "board", "card", "list",
        "session", "retro", "note",
        "user", "participant", "share", "details",
        "login", "register", "search",
        "checkout", "cart", "upload", "download", "+"
    ]

    if any(k in combined for k in high_value_keywords):
        score += 60

    return score


def build_backtrack():
    return {
        "scenario_reason": "No meaningful untried business interaction remains on this state, so I should backtrack.",
        "actions": [
            {
                "selected_id": "NONE",
                "action": "BACKTRACK",
                "input_value": "",
                "robust_xpath": ""
            }
        ]
    }


def build_fallback_decision(elements, visited_ids=None, preferred_xpaths=None):
    scored = []
    for el in elements:
        scored.append((score_element_for_fallback(el, visited_ids, preferred_xpaths), el))

    scored.sort(key=lambda x: x[0], reverse=True)

    if not scored or scored[0][0] < 0:
        return build_backtrack()

    best = scored[0][1]
    tag = normalize_text(best.get("tag", ""))

    type_attr = normalize_text(best.get("type_attr", ""))

    if tag == "input" and type_attr in {
        "submit", "button", "reset", "checkbox", "radio"
    }:
        action = "click"
        input_value = ""

    elif tag in {"input", "textarea"}:
        action = "input"
        input_value = fallback_input_value(best)

    elif tag == "select":
        action = "select"
        input_value = fallback_input_value(best)

    else:
        action = "click"
        input_value = ""

    return {
        "scenario_reason": f"Fallback: choosing the highest-value untried interactive element: {best.get('text') or best.get('placeholder') or best.get('xpath')}",
        "actions": [
            {
                "selected_id": best["llm_id"],
                "action": action,
                "input_value": input_value,
                "robust_xpath": best["xpath"]
            }
        ]
    }


def match_element_by_locator(elements, selected_id, robust_xpath):
    if selected_id:
        matched = next(
            (
                element
                for element in elements
                if element.get("llm_id") == selected_id
            ),
            None,
        )
        if matched:
            return matched

    target_xpath = normalize_xpath(robust_xpath)
    if not target_xpath:
        return None

    for element in elements:
        if target_xpath in {
            normalize_xpath(element.get("xpath", "")),
            normalize_xpath(element.get("absolute_xpath", "")),
        }:
            return element

    return None


def validate_llm_decision(decision, elements):
    if not isinstance(decision, dict):
        return None

    actions = decision.get("actions", [])
    if not isinstance(actions, list) or not actions:
        return None

    cleaned_actions = []
    backtrack_requested = False
    seen_locators = set()

    for act in actions:
        if not isinstance(act, dict):
            continue

        sid = act.get("selected_id")
        if isinstance(sid, str):
            sid = sid.strip().replace("[", "").replace("]", "")

        action = str(act.get("action", "click")).strip().lower()
        robust_xpath = act.get("robust_xpath", "")
        input_value = act.get("input_value", "")

        if sid == "NONE" or action == "backtrack":
            backtrack_requested = True
            continue

        if isinstance(robust_xpath, str):
            robust_xpath = robust_xpath.replace("\\'", "'").strip()

        matched = match_element_by_locator(
            elements,
            sid,
            robust_xpath,
        )
        if not matched:
            continue

        sid = matched.get("llm_id")
        tag = normalize_text(matched.get("tag", ""))
        type_attr = normalize_text(matched.get("type_attr", ""))

        if tag == "input" and type_attr in {
            "submit",
            "button",
            "reset",
            "checkbox",
            "radio",
        }:
            action = "click"
            input_value = ""

        elif tag in {"input", "textarea"}:
            action = "input"
            if input_value is None or str(input_value).strip() == "":
                input_value = fallback_input_value(matched)

        elif tag in {"select", "mat-select"}:
            action = "select"
            if input_value is None or str(input_value).strip() == "":
                input_value = fallback_input_value(matched)

        else:
            action = "click"
            input_value = ""

        locator_key = (
            action,
            normalize_xpath(
                matched.get("xpath", "")
                or matched.get("absolute_xpath", "")
                or robust_xpath
            ),
        )

        # Multiple different values for the same field in one LLM response
        # are not a valid sequential form plan.
        if locator_key in seen_locators:
            continue
        seen_locators.add(locator_key)

        cleaned_actions.append({
            "selected_id": sid,
            "action": action,
            "input_value": str(input_value),
            "robust_xpath": (
                matched.get("xpath", "")
                or matched.get(
                    "absolute_xpath",
                    "",)
            ),
        })

    if cleaned_actions:
        return {
            "scenario_reason": decision.get(
                "scenario_reason",
                "LLM selected QA action",
            ),
            "actions": cleaned_actions,
        }

    if backtrack_requested:
        return build_backtrack()

    return None


def ask_worker_llm(prompt_text, elements=None, visited_ids=None, preferred_xpaths=None, max_actions=15, state_key=None):
    print("🧠 Worker LLM (Instructor & Pydantic) sayfayı analiz ediyor...")
    _log_history_configuration_once()

    elements = elements or []
    visited_ids = visited_ids or []
    preferred_xpaths = preferred_xpaths or set()
    # The orchestrator already asks for 15 actions. The old hard clamp of 6
    # silently prevented the Worker from using that budget on larger forms.
    max_actions = max(1, min(int(max_actions), 20))

    worker_max_tokens = max(
        1000,
        min(
            int(os.getenv("TESTCEPTION_WORKER_MAX_TOKENS", "2200")),
            6000,
        ),
    )

    # Dev JSON kurallarını sildik, prompt %60 küçüldü.
     # RQ5 PROMPT DESIGN: DETAILED
    qa_master_prompt = f"""
    ROLE:
    You are a Senior QA Automation Engineer planning a short, executable
    sequence of actions for the current web-application state.

    OBJECTIVE:
    Select a meaningful test action sequence using only the current DOM
    skeleton, exploration markers and instructions supplied by the Mentor.
    Select no more than {max_actions} actions. Do not invent DOM elements,
    locators, page states, field values or hidden transitions.

    EVIDENCE AND MEMORY:
    - The current DOM snapshot and current Mentor state are authoritative.
    - Historical conversation is advisory; it cannot override current
      [ALREADY_TRIED], [RECORDED_UNTRIED], [RECORDED_EXPLORED] or
      [DOM_DISCOVERY_CANDIDATE] markers.
    - Prefer business operations such as Create, Add, Edit, Update, Delete,
      Details, Transactions, Search, Filter, board/card and form flows,
      rather than static navigation, footer, logo, social or external links.
    - Do not repeatedly choose elements already tried, except when they
      are necessary prerequisites to an untried business operation.

    EXPLORATION MODE: Read exploration_mode from the user prompt.

    GRAPH_FIRST:
    1. Give [RECORDED_UNTRIED] result.json transitions priority.
    2. Use current-page inputs/selects needed for a recorded submit action.
    3. Do not choose a [DOM_DISCOVERY_CANDIDATE] click while any recorded
       untried transition remains for this state.
    4. Choose exactly one state-changing click.
    5. Stop the sequence after that click; do not plan actions for the
       destination page in the same response.

    DOM_FALLBACK:
    1. Known recorded transitions for this state have already been explored.
    2. Select a meaningful untried [DOM_DISCOVERY_CANDIDATE], giving
       priority to distinct business functionality and not repeatedly
       choosing the same type of Create/New or add-field control.
    3. Mentor may invoke you again on the same recorded state after a
       DOM-only action is saved as a leaf; keep exploring eligible candidates.
    4. If the chosen DOM-only flow is a form, fill its visible required
       fields before the final submit action.
    5. Choose exactly one state-changing click, then stop.

    CANDIDATE SELECTION CHECKLIST:
    - First identify which exploration mode the current request declares.
      Do not infer the mode from earlier messages or from a previous page.
    - Then inspect the current exploration markers and candidate elements.
      A candidate already tested is not a new exploration opportunity.
    - Prioritize a currently reachable functional action that has not yet
      been explored under the active mode. Prefer meaningful form commits,
      CRUD controls, details, and transactions where such elements exist.
    - Choose a sequence that can be executed on the current page without
      assuming a transition has already happened. If a click can navigate
      or mutate state, it is the last state-changing click in the reply.
    - Do not replace an absent control with a guessed XPath or textual
      instruction. Use the concrete candidate the Mentor provided.

    FORM AND ACTION CORRECTNESS:
    - Map input and textarea to input; select and mat-select to select;
      button and anchor (a) to click.
    - Use a given form field at most once per response.
    - For a positive form scenario: fill required-looking inputs, select
      valid options, and finally click the actual Save/Add/Create/Update/
      Submit control belonging to that form. Submit must be LAST.
    - Controls that only open a form or add an input field are not the
      final submit control; do not confuse intermediate controls with commit.
    - Do not output only inputs for a positive form if its visible final
      submit control is available in the current state.
    - Run negative validation scenarios only when explicitly requested.

    BACKTRACK RULE:
    Return BACKTRACK with selected_id NONE only when all three hold:
    (i) no [RECORDED_UNTRIED] transition remains,
    (ii) no meaningful [DOM_DISCOVERY_CANDIDATE] remains, and
    (iii) no incomplete business form remains.
    Do not return NONE or BACKTRACK alongside ordinary actions.

    OUTPUT:
    Follow the structured response schema enforced by the caller.
    Use only current-page candidates and valid action types.
    """

    if not LLM_MODEL:
        raise RuntimeError(
            "TESTCEPTION_LLM_MODEL tanımlı değil. "
            "Modeli terminal oturumunda export edin."
        )

    if not IS_OLLAMA_MODEL and not OPENROUTER_API_KEY:
        raise RuntimeError(
            "OPENROUTER_API_KEY tanımlı değil. "
            "Remote model kullanırken API key'i terminal oturumunda export edin."
        )

    history_mode=get_conversation_history_mode()
    history_messages=select_conversation_history_for_context(state_key,qa_master_prompt,prompt_text,LLM_MODEL,worker_max_tokens)
    _log_snapshot(history_mode,state_key)
    if history_mode!="NOHISTORY":
        print("🧠 HISTORY_CONTEXT | "+f"mode={history_mode} | state={_normalize_history_state_key(state_key)} | retained_turns={len(history_messages)//2}")

    try:
        messages=[{"role":"system","content":qa_master_prompt},*history_messages,{"role":"user","content":prompt_text}]
        completion_kwargs = {
            "model": LLM_MODEL,
            "response_model": TestDecision,
            "messages": messages,
            "temperature": 0.2,
            "max_tokens": worker_max_tokens,
        }

        if IS_OLLAMA_MODEL:
            if LLM_API_BASE:
                completion_kwargs["api_base"] = LLM_API_BASE

            # Qwen3 thinking kapalı:
            completion_kwargs["extra_body"] = {
                "think": LLM_THINKING
            }

        else:
            completion_kwargs["api_key"] = OPENROUTER_API_KEY

        decision = client.chat.completions.create(
            **completion_kwargs
        )
        decision_dict=decision.model_dump()
        _log_stale(history_mode,state_key,history_messages,elements,decision_dict)
        _log_revisit(history_mode,state_key,visited_ids,elements,decision_dict)
        return decision_dict

    except Exception as e:
        print(f"⚠️ LLM çağrısı hata verdi: {e}. Fallback kullanılacak.")
        fallback=build_backtrack(); fallback["_testception_provider_error"]=True; return fallback

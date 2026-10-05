import os
import re
import json
import instructor
import litellm
from pydantic import BaseModel, Field, field_validator
from litellm import completion

LLM_MODEL = os.getenv(
    "TESTCEPTION_LLM_MODEL",
    "",
).strip()

OPENROUTER_API_KEY = os.getenv(
    "OPENROUTER_API_KEY",
    "",
).strip()


# ---------------------------------------------------------------------------
# TESTCEPTION_CONVERSATION_HISTORY_V2_ADAPTIVE_TOKEN_BUDGET
# ---------------------------------------------------------------------------
# RQ2 ablation switch:
#   NOHISTORY (default): no conversational messages are persisted.
#   LOCAL:               one persistent history per normalized GUI state.
#   GLOBAL:              one persistent application-wide history.
#
# Structured exploration memory remains in mentor_orchestrator.py and is
# intentionally untouched by this switch. Therefore the architectural variable
# changed by LOCAL/GLOBAL is conversational-history scope/persistence.
#
# IMPORTANT: history is NOT truncated to a fixed number of turns anymore.
# The complete accepted conversation history is kept in memory. Before every
# Worker call, Testception dynamically selects the largest *contiguous suffix*
# of complete user/assistant turns that fits the model's available context
# budget. No summarization and no extra LLM call are used.
#
# Context limit resolution order:
#   1) TESTCEPTION_HISTORY_CONTEXT_LIMIT, when explicitly configured.
#   2) LiteLLM model metadata (max_input_tokens / max_tokens).
#   3) 128000-token fallback for models whose metadata is unavailable.
#
# Safety reserve:
#   TESTCEPTION_HISTORY_SAFETY_TOKENS can override the automatic reserve.
#   Otherwise max(2048, 2% of the detected context limit) is reserved for
#   provider / Instructor / response-schema overhead not represented perfectly
#   by message-only token counting.
#
# A "turn" is one user prompt + the assistant's structured TestDecision.

_HISTORY_BY_STATE = {}
_GLOBAL_HISTORY = []
_HISTORY_CONFIG_LOGGED = False
_HISTORY_SELECTION_STATS = []
_HISTORY_SELECTION_CALL_SEQ = 0


def get_conversation_history_mode():
    """Return canonical history mode: NOHISTORY, LOCAL, or GLOBAL."""
    raw = os.getenv(
        "TESTCEPTION_HISTORY_MODE",
        "NOHISTORY",
    ).strip().upper()

    compact = re.sub(r"[^A-Z]", "", raw)

    aliases = {
        "": "NOHISTORY",
        "NONE": "NOHISTORY",
        "OFF": "NOHISTORY",
        "NO": "NOHISTORY",
        "NOHISTORY": "NOHISTORY",
        "LOCAL": "LOCAL",
        "GLOBAL": "GLOBAL",
    }

    if compact not in aliases:
        raise RuntimeError(
            "Geçersiz TESTCEPTION_HISTORY_MODE="
            f"{raw!r}. Desteklenen değerler: "
            "NOHISTORY, LOCAL, GLOBAL."
        )

    return aliases[compact]


def _normalize_history_state_key(state_key):
    value = str(state_key or "__UNKNOWN_STATE__").strip()

    if value.lower().endswith(".html"):
        value = value[:-5]

    return value or "__UNKNOWN_STATE__"


def _history_bucket(mode, state_key, create=False):
    if mode == "NOHISTORY":
        return None

    if mode == "GLOBAL":
        return _GLOBAL_HISTORY

    normalized_state = _normalize_history_state_key(state_key)

    if create:
        return _HISTORY_BY_STATE.setdefault(
            normalized_state,
            [],
        )

    return _HISTORY_BY_STATE.get(
        normalized_state,
        [],
    )


def _parse_positive_int_env(name, default=None):
    raw = os.getenv(name, "").strip()
    if not raw:
        return default

    try:
        value = int(raw)
    except ValueError as exc:
        raise RuntimeError(
            f"{name} pozitif tam sayı olmalı. Alınan değer: {raw!r}"
        ) from exc

    if value <= 0:
        raise RuntimeError(
            f"{name} 0'dan büyük olmalı. Alınan değer: {raw!r}"
        )

    return value


def _get_model_context_limit(model_name):
    """
    Resolve the model context limit without making an extra provider call.

    LiteLLM's local model metadata is preferred so changing the Worker model can
    automatically change the history budget. An explicit environment override
    remains available for provider aliases whose metadata is incomplete.
    """
    override = _parse_positive_int_env(
        "TESTCEPTION_HISTORY_CONTEXT_LIMIT",
        default=None,
    )
    if override is not None:
        return override, "env"

    try:
        get_model_info = getattr(litellm, "get_model_info", None)
        if callable(get_model_info):
            info = get_model_info(model_name) or {}
            for key in (
                "max_input_tokens",
                "max_tokens",
            ):
                value = info.get(key)
                if value is not None:
                    value = int(value)
                    if value > 0:
                        return value, f"litellm:{key}"
    except Exception:
        # Some OpenRouter aliases are not present in LiteLLM's local metadata.
        # Falling back is intentional; the resolved source is logged per call.
        pass

    return 128000, "fallback"


def _get_history_safety_tokens(context_limit):
    override = _parse_positive_int_env(
        "TESTCEPTION_HISTORY_SAFETY_TOKENS",
        default=None,
    )
    if override is not None:
        return override

    return max(2048, int(context_limit * 0.02))


def _fallback_token_estimate(messages):
    """
    Conservative dependency-free fallback when LiteLLM cannot tokenize a model.

    The primary path is litellm.token_counter(). This approximation exists only
    so the experiment can still run with an unknown provider/model alias.
    """
    total_chars = 0
    for message in messages or []:
        total_chars += len(str(message.get("role", "")))
        total_chars += len(str(message.get("content", "")))

    # Approximate four UTF-8/Latin characters per token plus chat-message
    # framing overhead. Safety tokens provide an additional guard.
    return max(1, (total_chars + 3) // 4 + 6 * len(messages or []))


def _estimate_messages_tokens(messages, model_name):
    counter = getattr(litellm, "token_counter", None)

    if callable(counter):
        try:
            value = counter(
                model=model_name,
                messages=messages,
            )
            value = int(value)
            if value > 0:
                return value, "litellm"
        except Exception:
            pass

    return _fallback_token_estimate(messages), "fallback_chars"


def _complete_history_turns(history):
    """Return chronological complete [user, assistant] pairs only."""
    if not history:
        return []

    turns = []
    idx = 0
    while idx + 1 < len(history):
        first = history[idx]
        second = history[idx + 1]

        if (
            first.get("role") == "user"
            and second.get("role") == "assistant"
        ):
            turns.append([
                {
                    "role": first["role"],
                    "content": first["content"],
                },
                {
                    "role": second["role"],
                    "content": second["content"],
                },
            ])
            idx += 2
            continue

        # Defensive recovery for malformed history. Skip one message rather
        # than emitting an incomplete conversational turn.
        idx += 1

    return turns


def _record_history_selection(record):
    global _HISTORY_SELECTION_CALL_SEQ
    _HISTORY_SELECTION_CALL_SEQ += 1
    record = dict(record)
    record["call"] = _HISTORY_SELECTION_CALL_SEQ
    _HISTORY_SELECTION_STATS.append(record)
    return _HISTORY_SELECTION_CALL_SEQ


def select_conversation_history_for_context(
    state_key,
    system_prompt,
    current_prompt,
    model_name,
    max_output_tokens,
):
    """
    Select the maximum recent complete-turn suffix that fits this Worker call.

    Full history is retained in memory. This function only decides which suffix
    is included in the current request; it never deletes or summarizes turns.
    """
    mode = get_conversation_history_mode()

    if mode == "NOHISTORY":
        return []

    history = _history_bucket(
        mode,
        state_key,
        create=False,
    ) or []
    turns = _complete_history_turns(history)
    stored_turns = len(turns)

    context_limit, context_source = _get_model_context_limit(model_name)
    safety_tokens = _get_history_safety_tokens(context_limit)
    max_output_tokens = max(0, int(max_output_tokens or 0))
    input_budget = max(
        1,
        context_limit - max_output_tokens - safety_tokens,
    )

    base_messages = [
        {
            "role": "system",
            "content": system_prompt,
        },
        {
            "role": "user",
            "content": current_prompt,
        },
    ]
    base_tokens, token_counter_source = _estimate_messages_tokens(
        base_messages,
        model_name,
    )

    selected_messages = []
    estimated_input_tokens = base_tokens

    # Greedily prepend complete turns from newest to oldest. Because we stop at
    # the first turn that would overflow the budget, the result is always the
    # newest contiguous history suffix; no old turn can leapfrog a newer turn.
    for turn in reversed(turns):
        candidate_history = turn + selected_messages
        candidate_messages = [
            base_messages[0],
            *candidate_history,
            base_messages[1],
        ]
        candidate_tokens, _ = _estimate_messages_tokens(
            candidate_messages,
            model_name,
        )

        if candidate_tokens > input_budget:
            break

        selected_messages = candidate_history
        estimated_input_tokens = candidate_tokens

    retained_turns = len(selected_messages) // 2
    dropped_turns = max(0, stored_turns - retained_turns)
    selected_history_tokens = max(
        0,
        estimated_input_tokens - base_tokens,
    )
    utilization = (
        estimated_input_tokens / input_budget
        if input_budget > 0
        else 1.0
    )

    call_no = _record_history_selection({
        "mode": mode,
        "state": _normalize_history_state_key(state_key),
        "stored_turns": stored_turns,
        "retained_turns": retained_turns,
        "dropped_turns": dropped_turns,
        "context_limit": context_limit,
        "context_source": context_source,
        "safety_tokens": safety_tokens,
        "max_output_tokens": max_output_tokens,
        "input_budget": input_budget,
        "base_tokens": base_tokens,
        "selected_history_tokens": selected_history_tokens,
        "estimated_input_tokens": estimated_input_tokens,
        "token_counter_source": token_counter_source,
        "utilization": utilization,
    })

    print(
        "🧠 HISTORY_BUDGET | "
        f"call={call_no} | "
        f"mode={mode} | "
        f"state={_normalize_history_state_key(state_key)} | "
        f"stored_turns={stored_turns} | "
        f"retained_turns={retained_turns} | "
        f"dropped_turns={dropped_turns} | "
        f"base_tokens={base_tokens} | "
        f"history_tokens={selected_history_tokens} | "
        f"estimated_input_tokens={estimated_input_tokens} | "
        f"input_budget={input_budget} | "
        f"context_limit={context_limit} | "
        f"context_source={context_source} | "
        f"counter={token_counter_source}"
    )

    if base_tokens > input_budget:
        print(
            "⚠️ HISTORY_BUDGET_BASE_OVERFLOW | "
            f"state={_normalize_history_state_key(state_key)} | "
            f"base_tokens={base_tokens} | input_budget={input_budget} | "
            "history=0"
        )

    return selected_messages


def remember_conversation_turn(
    state_key,
    user_prompt,
    assistant_decision,
):
    """
    Persist one *effective* Mentor-accepted conversational turn.

    The full accepted history is retained. History selection/truncation happens
    only at request-construction time and never mutates this stored history.

    Important: ask_worker_llm() intentionally does NOT call this function.
    The Mentor first validates/filters the proposal against graph state, visited
    transitions and executable DOM actions, then commits only the actions that
    actually survived those controller checks. This prevents stale or rejected
    LLM proposals from becoming false conversational memories.
    """
    mode = get_conversation_history_mode()

    if mode == "NOHISTORY":
        return

    history = _history_bucket(
        mode,
        state_key,
        create=True,
    )

    assistant_content = json.dumps(
        assistant_decision,
        ensure_ascii=False,
        separators=(",", ":"),
    )

    history.extend([
        {
            "role": "user",
            "content": str(user_prompt),
        },
        {
            "role": "assistant",
            "content": assistant_content,
        },
    ])

    actions = assistant_decision.get("actions", []) if isinstance(assistant_decision, dict) else []
    effective_actions = len(actions) if isinstance(actions, list) else 0
    print(
        "🧠 HISTORY_COMMIT | "
        f"mode={mode} | "
        f"state={_normalize_history_state_key(state_key)} | "
        f"effective_actions={effective_actions} | "
        f"stored_turns={len(history) // 2}"
    )


def reset_conversation_history():
    """Explicit reset helper for tests/experiments running in one Python process."""
    global _HISTORY_SELECTION_CALL_SEQ
    _HISTORY_BY_STATE.clear()
    _GLOBAL_HISTORY.clear()
    _HISTORY_SELECTION_STATS.clear()
    _HISTORY_SELECTION_CALL_SEQ = 0


def get_conversation_history_stats():
    """Diagnostic snapshot for experiment logs and RQ2 reporting."""
    mode = get_conversation_history_mode()

    if mode == "NOHISTORY":
        return {
            "mode": mode,
            "turns": 0,
            "states": 0,
            "selection_calls": 0,
            "retained_turns_avg": 0.0,
            "retained_turns_min": 0,
            "retained_turns_max": 0,
            "retention_histogram": {},
            "max_input_utilization_pct": 0.0,
        }

    if mode == "GLOBAL":
        stored_turns = len(_GLOBAL_HISTORY) // 2
        states = None
    else:
        stored_turns = sum(
            len(history) // 2
            for history in _HISTORY_BY_STATE.values()
        )
        states = len(_HISTORY_BY_STATE)

    retained_values = [
        int(item.get("retained_turns", 0))
        for item in _HISTORY_SELECTION_STATS
        if item.get("mode") == mode
    ]
    histogram = {}
    for value in retained_values:
        histogram[value] = histogram.get(value, 0) + 1

    utilization_values = [
        float(item.get("utilization", 0.0))
        for item in _HISTORY_SELECTION_STATS
        if item.get("mode") == mode
    ]

    if retained_values:
        retained_avg = sum(retained_values) / len(retained_values)
        retained_min = min(retained_values)
        retained_max = max(retained_values)
    else:
        retained_avg = 0.0
        retained_min = 0
        retained_max = 0

    return {
        "mode": mode,
        "turns": stored_turns,
        "states": states,
        "selection_calls": len(retained_values),
        "retained_turns_avg": retained_avg,
        "retained_turns_min": retained_min,
        "retained_turns_max": retained_max,
        "retention_histogram": dict(sorted(histogram.items())),
        "max_input_utilization_pct": (
            100.0 * max(utilization_values)
            if utilization_values
            else 0.0
        ),
    }


def _log_history_configuration_once():
    global _HISTORY_CONFIG_LOGGED

    if _HISTORY_CONFIG_LOGGED:
        return

    mode = get_conversation_history_mode()
    context_limit, context_source = _get_model_context_limit(LLM_MODEL)
    safety_tokens = _get_history_safety_tokens(context_limit)

    print(
        "🧠 TESTCEPTION_HISTORY_MODE="
        f"{mode} | history_policy=adaptive_token_budget | "
        f"context_limit={context_limit} | "
        f"context_source={context_source} | "
        f"safety_tokens={safety_tokens}"
    )

    _HISTORY_CONFIG_LOGGED = True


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


client = instructor.from_litellm(_testception_instrumented_completion)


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


def ask_worker_llm(
    prompt_text,
    elements=None,
    visited_ids=None,
    preferred_xpaths=None,
    max_actions=15,
    state_key=None,
):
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
    qa_master_prompt = f"""
    ROLE:
    Senior QA Automation Engineer.

    TASK:
    Choose the next meaningful web test action sequence
    from the DOM skeleton.

    Choose at most {max_actions} actions.

    The user prompt contains an exploration_mode value:

    - GRAPH_FIRST
    - DOM_FALLBACK

    PRIORITIES & RULES:

    1. Prefer business flows such as CRUD, Add, Create,
       Save, Edit, Update, Delete, Visit, Transaction,
       Details, Search and Filter over static links.

    2. Negative validation testing is allowed only when
       the scenario explicitly requests a negative test.

    3. Happy-path form sequence:
       - fill required inputs;
       - select valid options;
       - click the final Save/Add/Update/Submit control.
       The submit click must be the LAST action.

    4. Do not repeat elements marked [ALREADY_TRIED]
       unless they are required to reach a new business
       action.

    5. Action mapping:
       - input and textarea -> input
       - select and mat-select -> select
       - button and a -> click

    6. When exploration_mode is GRAPH_FIRST:

       - Prefer elements marked [RECORDED_UNTRIED].
       - result.json transitions have priority over
         DOM-only discovery actions.
       - Visible form inputs and selects may be used
         before the recorded submit transition.
       - Do not choose a
         [DOM_DISCOVERY_CANDIDATE] click while an
         untried recorded transition remains.
       - Choose exactly one state-changing click.
       - Do not include actions belonging to the
         destination page in the same response.

    7. When exploration_mode is DOM_FALLBACK:

       - All known result.json transitions for the
         current state have already been explored.
       - Choose a meaningful untried element marked
         [DOM_DISCOVERY_CANDIDATE].
       - DOM_FALLBACK is iterative: the Mentor may call you again on the same
         recorded state after the selected DOM-only click is saved as a leaf.
         Therefore do NOT BACKTRACK while another meaningful untried business
         candidate is still present.
       - Prefer distinct business controls such as Transactions, Add
         Transaction, Share, Edit, Delete, Save, tabs, dropdowns and modal
         actions over repeated New Event/Add Participant actions.
       - Prefer business controls over Home, logo,
         footer, social, About, Source or external links.
       - A DOM-only form must still be completed:
         fill its visible fields and click its submit
         control last.
       - Choose exactly one state-changing click.

    8. Elements marked [RECORDED_EXPLORED] have already
       been tested. Do not select them unless they are
       a necessary prerequisite for reaching a new
       DOM discovery action.

    9. Use each form field at most once in one response.

    10. When a visible Save, Add, Create, Update or Submit
        control belongs to the current form, include it
        after the form fields. Do not return only input
        actions for a positive form scenario.

    11. Do not return NONE or BACKTRACK together with
        normal actions.

    12. Return BACKTRACK with selected_id NONE only when:

        - no [RECORDED_UNTRIED] transition remains;
        - no meaningful [DOM_DISCOVERY_CANDIDATE]
          remains;
        - no incomplete business form remains.

    13. CURRENT CONTEXT OVERRIDES HISTORY:

        - The CURRENT user message is authoritative.
        - Conversation history is historical context only.
        - Never assume that an older proposed action succeeded merely because
          it appears in conversation history.
        - Current [ALREADY_TRIED], [RECORDED_UNTRIED],
          [RECORDED_EXPLORED], exploration_mode, result.json edge status,
          and Mentor memory always override older conversational messages.
        - If history conflicts with the current state snapshot, follow the
          current state snapshot.
    """

    if not LLM_MODEL:
        raise RuntimeError(
            "TESTCEPTION_LLM_MODEL tanımlı değil. "
            "Modeli terminal oturumunda export edin."
        )

    if not OPENROUTER_API_KEY:
        raise RuntimeError(
            "OPENROUTER_API_KEY tanımlı değil. "
            "API key'i terminal oturumunda export edin."
        )

    history_mode = get_conversation_history_mode()
    history_messages = select_conversation_history_for_context(
        state_key=state_key,
        system_prompt=qa_master_prompt,
        current_prompt=prompt_text,
        model_name=LLM_MODEL,
        max_output_tokens=worker_max_tokens,
    )

    if history_mode != "NOHISTORY":
        print(
            "🧠 HISTORY_CONTEXT | "
            f"mode={history_mode} | "
            f"state={_normalize_history_state_key(state_key)} | "
            f"retained_turns={len(history_messages) // 2}"
        )

    try:
        # Instructor response_model parametresiyle JSON'u garantiye alıyoruz
        messages = [
            {
                "role": "system",
                "content": qa_master_prompt,
            },
        ]

        # NOHISTORY: system + current user prompt only.
        # LOCAL/GLOBAL: prepend the maximum recent complete-turn suffix that
        # fits the current model token budget. Full history remains stored.
        messages.extend(history_messages)
        messages.append({
            "role": "user",
            "content": prompt_text,
        })

        decision = client.chat.completions.create(
            model=LLM_MODEL,
            response_model=TestDecision,
            messages=messages,
            api_key=OPENROUTER_API_KEY,
            temperature=0.2,
            max_tokens=worker_max_tokens
        )

        # Return the structured proposal without persisting it yet.
        # The Mentor owns the commit point because only it knows which proposed
        # actions survived graph/DOM/visited-transition filtering and therefore
        # became effective exploration actions.
        decision_dict = decision.model_dump()

        # Gelen Pydantic objesini doğrudan dict olarak orkestratöre geri yolluyoruz
        return decision_dict

    except Exception as e:
        print(f"⚠️ LLM çağrısı hata verdi: {e}. Fallback kullanılacak.")
        fallback = build_backtrack()
        # Preserve the historical fallback behavior for NOHISTORY while marking
        # this as a controller/provider fallback so LOCAL/GLOBAL history does
        # not persist it as if it were a real assistant turn.
        fallback["_testception_provider_error"] = True
        return fallback

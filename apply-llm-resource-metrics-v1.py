#!/usr/bin/env python3
from pathlib import Path

p = Path("Testception/rlm_project/worker_agent.py")
if not p.is_file():
    raise SystemExit(f"worker_agent.py not found: {p}")

s = p.read_text(encoding="utf-8")
marker = "# TESTCEPTION_LLM_RESOURCE_METRICS_V1"

if marker in s:
    print("Already patched:", p)
    raise SystemExit(0)

anchor = "client = instructor.from_litellm(completion)"
if anchor not in s:
    raise SystemExit("Expected Instructor client anchor not found.")

block = r'''# TESTCEPTION_LLM_RESOURCE_METRICS_V1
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
'''

backup = p.with_name(p.name + ".bak-llm-metrics-v1")
if not backup.exists():
    backup.write_text(s, encoding="utf-8")

p.write_text(s.replace(anchor, block, 1), encoding="utf-8")
print("PATCHED:", p)
print("Backup :", backup)

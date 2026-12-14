#!/usr/bin/env bash
set -Eeuo pipefail

# ============================================================
# Testception - Splittypie NOHISTORY Coverage Accumulation (REUSE CRAWL)
#
# Workflow:
#   1) VERIFY and retain the existing Splittypie crawl-with-inputs artifact;
#   2) clear only generated Testception suites + stale Maven compilation,
#      preventing previous RQ2 GLOBAL/LOCAL suites from leaking into the run;
#   3) run Testception --full --reuse-crawl: no Crawljax, fresh NOHISTORY RLM
#      generation, fresh Selenium4 suite and normal coverage;
#   4) archive the normal coverage and repeat JUST the same Selenium4 suite
#      in MODERN_RAW mode with raw CDP snapshots;
#   5) reconstruct the measured incremental ALC timeline, normalized CSV,
#      and nAUC metrics for RQ1 Fig. 2 and RQ4 Table 14.
#
# Reference Testception configuration:
#   TESTCEPTION_HISTORY_MODE=NOHISTORY
#   TESTCEPTION_LLM_MODEL=openrouter/openai/gpt-4o-mini
#
# Usage:
#   cd ~/workspace/Testception-github
#   chmod +x run-splittypie-reuse-crawl-nohistory-accumulation.sh
#   ./run-splittypie-reuse-crawl-nohistory-accumulation.sh
#
# IMPORTANT:
# - Existing dante/applications/splittypie/localhost/crawl-with-inputs must
#   contain result.json and doms/; the crawler is never called or deleted.
# - OPENROUTER_API_KEY must already be configured for --full.
# - Requires run-testception.sh to support --reuse-crawl.
# - Normal final coverage is archived before the timeline-only replay.
# - DANTE-compatible collection is skipped only during the second,
#   timeline-only replay; the first full run remains unchanged.
# ============================================================

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$ROOT_DIR"

APPS=(splittypie)

HEADLESS_FLAG="${TESTCEPTION_TIMELINE_HEADLESS_FLAG:---headless}"
MODEL="openrouter/openai/gpt-4o-mini"
HISTORY_MODE="NOHISTORY" # Force baseline, never RQ2 GLOBAL

STAMP="$(date +%Y%m%d-%H%M%S)"
OUT_ROOT="$ROOT_DIR/experiments/coverage-accumulation-split/reuse-nohistory-$STAMP"
mkdir -p "$OUT_ROOT"

export TESTCEPTION_LLM_MODEL="$MODEL"
export TESTCEPTION_HISTORY_MODE="$HISTORY_MODE"

die() {
    echo
    echo "ERROR: $*" >&2
    exit 1
}

step() {
    echo
    echo "============================================================"
    echo " $*"
    echo "============================================================"
}

require_cmd() {
    command -v "$1" >/dev/null 2>&1 || die "Required command not found: $1"
}

require_cmd python3
require_cmd docker
require_cmd mvn
require_cmd curl

docker info >/dev/null 2>&1 || die "Docker daemon is not running."
[[ -x "$ROOT_DIR/run-testception.sh" ]] || die "run-testception.sh not found/executable."
[[ -d "$ROOT_DIR/dante/applications" ]] || die "dante/applications not found."
grep -q -- '--reuse-crawl' "$ROOT_DIR/run-testception.sh" || \
    die "run-testception.sh does not support --reuse-crawl."
[[ -n "${OPENROUTER_API_KEY:-}" ]] || die "OPENROUTER_API_KEY is not set."

echo "Repository      : $ROOT_DIR"
echo "Output          : $OUT_ROOT"
echo "Applications    : ${APPS[*]}"
echo "Crawl mode      : reuse-crawl (NO new Crawljax)"
echo "History mode    : $HISTORY_MODE"
echo "LLM model       : $MODEL"
echo "Browser mode    : $HEADLESS_FLAG"

# ------------------------------------------------------------
# Helper 1: ensure every Selenium4 harness exists before we patch it.
# ------------------------------------------------------------

bootstrap_harness_if_needed() {
    local app="$1"
    local suite="$ROOT_DIR/dante/applications/$app/testsuite-$app-selenium4"
    local template="$ROOT_DIR/dante/applications/petclinic/testsuite-petclinic-selenium4"

    if [[ -d "$suite" ]]; then
        return 0
    fi

    [[ "$app" != "petclinic" ]] || \
        die "Petclinic Selenium4 harness is missing: $template"
    [[ -d "$template" ]] || \
        die "Validated Petclinic Selenium4 harness template is missing: $template"

    echo "Bootstrapping Selenium4 harness for $app from Petclinic template..."
    mkdir -p "$(dirname "$suite")"
    cp -a "$template" "$suite"
    rm -rf "$suite/target"
    rm -f "$suite/src/test/java/tests/GeneratedTestSuiteFiredTest.java"
}

# ------------------------------------------------------------
# Helper 2: ensure the collector supports TESTCEPTION_DUMP_RAW_CDP.
#
# The existing Testception DevTools-parity patcher is preferred because
# it also preserves the collector's validated range-normalization behavior.
# ------------------------------------------------------------

ensure_raw_dump_support() {
    local app="$1"
    local collector="$ROOT_DIR/dante/applications/$app/testsuite-$app-selenium4/src/test/java/coverage/Selenium4JsCoverage.java"

    [[ -f "$collector" ]] || die "Coverage collector missing: $collector"

    if grep -q 'TESTCEPTION_DUMP_RAW_CDP' "$collector"; then
        return 0
    fi

    local patcher="$ROOT_DIR/scripts/patch-selenium4-coverage.py"
    [[ -f "$patcher" ]] || {
        echo
        echo "Collector has no raw-CDP dump support and the validated patcher is missing:"
        echo "  $patcher"
        echo
        echo "Do not generate a fake timeline from per-test percentages."
        die "Raw CDP support is required."
    }

    echo "Applying validated DevTools-parity/raw-CDP collector patch for $app..."
    python3 "$patcher" "$collector"

    grep -q 'TESTCEPTION_DUMP_RAW_CDP' "$collector" || \
        die "Collector patch did not add TESTCEPTION_DUMP_RAW_CDP: $collector"
}

# ------------------------------------------------------------
# Helper 3: add an opt-in timeline-only mode to run-three-coverage.sh.
#
# Default behavior is unchanged.
# With TESTCEPTION_TIMELINE_ONLY=true:
#   - skip the DANTE pass;
#   - run MODERN_RAW only.
#
# This prevents hundreds of unnecessary DANTE raw snapshots.
# ------------------------------------------------------------

ensure_timeline_only_support() {
    local app="$1"
    local wrapper="$ROOT_DIR/dante/applications/$app/testsuite-$app-selenium4/scripts/run-three-coverage.sh"

    [[ -f "$wrapper" ]] || die "Coverage wrapper missing: $wrapper"

    if grep -q 'TESTCEPTION_TIMELINE_ONLY_V1' "$wrapper"; then
        chmod +x "$wrapper"
        return 0
    fi

    python3 - "$wrapper" <<'PY'
from pathlib import Path
import sys

path = Path(sys.argv[1])
text = path.read_text(encoding="utf-8")

marker = "# TESTCEPTION_TIMELINE_ONLY_V1"
if marker in text:
    raise SystemExit(0)

start_token = '# DANTE needs its own run because V8 precise coverage cannot be detailed=true'
modern_token = 'run_phase \\\n    "modern-raw"'

start = text.find(start_token)
modern = text.find(modern_token, start if start >= 0 else 0)

if start < 0 or modern < 0:
    raise SystemExit(
        f"Could not find the expected DANTE/modern run block in {path}. "
        "Refusing an unsafe automatic edit."
    )

dante_block = text[start:modern]
wrapped = (
    marker + "\n"
    + 'if [[ "${TESTCEPTION_TIMELINE_ONLY:-false}" != "true" ]]; then\n'
    + dante_block
    + "fi\n\n"
)

text = text[:start] + wrapped + text[modern:]
path.write_text(text, encoding="utf-8")
print(f"Patched timeline-only support: {path}")
PY

    chmod +x "$wrapper"
    grep -q 'TESTCEPTION_TIMELINE_ONLY_V1' "$wrapper" || \
        die "Timeline-only patch failed: $wrapper"
}

# ------------------------------------------------------------
# Helper 4: create the Python timeline reconstructor.
#
# It uses:
#   - final suite known ranges from the normal full run as a fixed denominator;
#   - raw CDP snapshot 000 as the first-test startup baseline;
#   - every successful test-end raw snapshot as newly observed execution;
#   - source maps for mapped subjects;
#   - directly served /scripts/*.js lines for Dimeshift.
#
# V8 offsets and generated source-map columns are treated as UTF-16 code units.
# ------------------------------------------------------------

TIMELINE_BUILDER="$OUT_ROOT/build_alc_timeline.py"

cat > "$TIMELINE_BUILDER" <<'PY'
#!/usr/bin/env python3
import argparse
import bisect
import csv
import json
import math
import os
import re
import sys
import urllib.parse
import urllib.request
from pathlib import Path

BASE64 = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"
B64 = {c: i for i, c in enumerate(BASE64)}

def load_json(path):
    return json.loads(Path(path).read_text(encoding="utf-8"))

def merge_intervals(intervals):
    vals = sorted((int(a), int(b)) for a, b in intervals if int(b) > int(a))
    if not vals:
        return []
    out = [[vals[0][0], vals[0][1]]]
    for a, b in vals[1:]:
        last = out[-1]
        if a <= last[1]:
            if b > last[1]:
                last[1] = b
        else:
            out.append([a, b])
    return [(a, b) for a, b in out]

def add_intervals(current, additions):
    return merge_intervals(list(current) + list(additions))

def effective_covered_ranges(raw_snapshot):
    """
    Match Testception's current DevTools-parity endpoint-sweep semantics.
    Returns {script_url: [(start,end), ...]}.
    """
    out = {}
    for script in raw_snapshot.get("scripts", []):
        url = str(script.get("url") or "")
        if not url:
            continue

        ranges = []
        for fn in script.get("functions", []) or []:
            for r in fn.get("ranges", []) or []:
                try:
                    a = int(r.get("startOffset", 0))
                    b = int(r.get("endOffset", 0))
                    count = int(r.get("count", 0))
                except Exception:
                    continue
                if b > a:
                    ranges.append((a, b, count))

        points = []
        for a, b, count in ranges:
            length = b - a
            # type: 0=start, 1=end
            points.append((a, 0, length, count))
            points.append((b, 1, length, count))

        # Same tie behavior as the Testception endpoint sweep:
        # offset asc; end before start; starts longer first; ends shorter first.
        def key(p):
            off, typ, length, count = p
            if typ == 0:
                length_key = -length
            else:
                length_key = length
            return (off, -typ, length_key)

        points.sort(key=key)

        stack = []
        last = None
        covered = []

        for off, typ, length, count in points:
            if last is not None and stack and last < off and stack[-1] > 0:
                covered.append((last, off))

            last = off

            if typ == 0:
                stack.append(count)
            else:
                if stack:
                    stack.pop()

        out[url] = merge_intervals(covered)

    return out

def strip_query(url):
    p = urllib.parse.urlsplit(url)
    return urllib.parse.urlunsplit((p.scheme, p.netloc, p.path, "", ""))

def fetch_text(url):
    req = urllib.request.Request(url, headers={"User-Agent": "Testception-Timeline/1.0"})
    with urllib.request.urlopen(req, timeout=30) as r:
        data = r.read()
    return data.decode("utf-8", errors="replace")

def utf16_units(text):
    return len(text.encode("utf-16-le")) // 2

def line_unit_ranges(text):
    lines = text.splitlines(keepends=True)
    if not lines:
        lines = [""]
    out = []
    offset = 0
    for idx, line in enumerate(lines, start=1):
        length = utf16_units(line)
        # Preserve an addressable zero-length last line conservatively.
        end = offset + max(length, 1)
        out.append((offset, end, idx))
        offset += length
    return out

def interval_hits(intervals, start, end):
    # intervals are merged/sorted.
    if end <= start or not intervals:
        return False
    starts = [a for a, _ in intervals]
    i = bisect.bisect_right(starts, end - 1) - 1
    if i >= 0:
        a, b = intervals[i]
        if b > start and a < end:
            return True
    i += 1
    if 0 <= i < len(intervals):
        a, b = intervals[i]
        return b > start and a < end
    return False

def decode_vlq(segment):
    values = []
    value = 0
    shift = 0
    for ch in segment:
        digit = B64[ch]
        cont = digit & 32
        digit &= 31
        value += digit << shift
        if cont:
            shift += 5
            continue
        neg = value & 1
        value >>= 1
        values.append(-value if neg else value)
        value = 0
        shift = 0
    return values

def normalize_source_name(s):
    s = urllib.parse.unquote(str(s or "")).replace("\\", "/")
    for prefix in (
        "webpack:///./",
        "webpack:///",
        "webpack://",
        "file:///",
        "file://",
    ):
        if s.startswith(prefix):
            s = s[len(prefix):]
            break
    while s.startswith("./"):
        s = s[2:]
    s = s.lstrip("/")
    s = re.sub(r"/+", "/", s)
    return s

def source_allowed(source, allowed):
    ns = normalize_source_name(source)
    if ns in allowed:
        return ns
    # Source-map producers sometimes prepend a project root.
    matches = [a for a in allowed if ns.endswith("/" + a) or a.endswith("/" + ns)]
    if len(matches) == 1:
        return matches[0]
    return None

def parse_source_map_segments(source_map, script_text, allowed_sources):
    if "sections" in source_map:
        raise RuntimeError("Indexed/sectioned source maps are not supported by this timeline helper.")

    sources = source_map.get("sources") or []
    mappings = source_map.get("mappings") or ""

    # UTF-16 starts for generated script lines.
    generated_lines = script_text.splitlines(keepends=True)
    if not generated_lines:
        generated_lines = [""]
    line_starts = []
    line_lengths = []
    pos = 0
    for line in generated_lines:
        line_starts.append(pos)
        n = utf16_units(line)
        line_lengths.append(n)
        pos += n

    prev_source = 0
    prev_orig_line = 0
    prev_orig_col = 0
    prev_name = 0

    segments = []

    mapping_lines = mappings.split(";")
    for gen_line, line_map in enumerate(mapping_lines):
        if gen_line >= len(line_starts):
            break

        gen_col = 0
        row = []
        raw_segments = line_map.split(",") if line_map else []

        for raw in raw_segments:
            if not raw:
                continue
            vals = decode_vlq(raw)
            if not vals:
                continue

            gen_col += vals[0]

            item = {
                "gen_col": gen_col,
                "mapped": False,
                "source": None,
                "orig_line": None,
            }

            if len(vals) >= 4:
                prev_source += vals[1]
                prev_orig_line += vals[2]
                prev_orig_col += vals[3]
                if len(vals) >= 5:
                    prev_name += vals[4]

                if 0 <= prev_source < len(sources):
                    allowed = source_allowed(sources[prev_source], allowed_sources)
                    if allowed is not None:
                        item["mapped"] = True
                        item["source"] = allowed
                        item["orig_line"] = prev_orig_line + 1

            row.append(item)

        row.sort(key=lambda x: x["gen_col"])
        for i, item in enumerate(row):
            start_col = item["gen_col"]
            end_col = row[i + 1]["gen_col"] if i + 1 < len(row) else line_lengths[gen_line]

            if not item["mapped"] or end_col <= start_col:
                continue

            start = line_starts[gen_line] + start_col
            end = line_starts[gen_line] + end_col
            segments.append((start, end, item["source"], int(item["orig_line"])))

    segments.sort(key=lambda x: (x[0], x[1]))
    return segments

def line_keys_hit(segments, intervals):
    if not intervals:
        return set()
    intervals = merge_intervals(intervals)
    hits = set()
    j = 0
    for start, end, source, line_no in segments:
        while j < len(intervals) and intervals[j][1] <= start:
            j += 1
        k = j
        while k < len(intervals) and intervals[k][0] < end:
            a, b = intervals[k]
            if b > start and a < end:
                hits.add((source, line_no))
                break
            k += 1
    return hits

def find_script_entry(suite, wanted_url):
    wanted_clean = strip_query(wanted_url)
    for s in suite.get("scripts", []):
        u = str(s.get("url") or "")
        if u == wanted_url or strip_query(u) == wanted_clean:
            return s
    return None

def parse_test_results(path):
    rows = []
    with open(path, newline="", encoding="utf-8") as f:
        for row in csv.DictReader(f):
            rows.append(row)
    return rows

def build_sourcemap_timeline(args, suite, modern, snapshots, test_rows):
    script_url = modern.get("scriptUrl")
    if not script_url:
        raise RuntimeError("modern-application-coverage.json has no scriptUrl")

    log_text = Path(args.full_log).read_text(encoding="utf-8", errors="replace")
    m = re.search(r"(?im)^\s*Sourcemap\s*:\s*(\S+)", log_text)
    sourcemap_url = m.group(1) if m else urllib.parse.urljoin(script_url, "splittypie.map")
    if not m:
        # Verified Splittypie source-map endpoint used by current coverage logs.
        sourcemap_url = "http://localhost:4200/assets/splittypie.map"
        print("Sourcemap line not present: trying current Splittypie map endpoint", file=sys.stderr)

    source_map = json.loads(fetch_text(sourcemap_url))
    script_text = fetch_text(script_url)

    allowed = {
        normalize_source_name(item.get("source"))
        for item in (modern.get("files") or [])
        if item.get("source")
    }

    segments = parse_source_map_segments(source_map, script_text, allowed)

    final_script = find_script_entry(suite, script_url)
    if final_script is None:
        raise RuntimeError(f"Final suite coverage has no script matching {script_url}")

    known = [
        (int(r["startOffset"]), int(r["endOffset"]))
        for r in final_script.get("knownRanges", [])
    ]
    denominator = line_keys_hit(segments, known)

    reported_denom = int(modern.get("mappedLines", 0) or 0)
    if reported_denom and len(denominator) != reported_denom:
        print(
            f"WARNING: reconstructed denominator={len(denominator)} "
            f"but final report mappedLines={reported_denom}",
            file=sys.stderr,
        )

    def covered_lines_from_snapshot(snapshot):
        covered_map = effective_covered_ranges(snapshot)
        intervals = []
        wanted = strip_query(script_url)
        for url, vals in covered_map.items():
            if url == script_url or strip_query(url) == wanted:
                intervals = add_intervals(intervals, vals)
        return line_keys_hit(segments, intervals)

    return denominator, covered_lines_from_snapshot

def build_direct_script_timeline(args, suite, modern, snapshots, test_rows):
    # Dimeshift: application-owned JS is directly served under /scripts/.
    script_entries = []
    for s in suite.get("scripts", []):
        url = str(s.get("url") or "")
        if re.search(r"/scripts/.*\.js(?:\?.*)?$", url):
            script_entries.append(s)

    if not script_entries:
        raise RuntimeError("No Dimeshift application-owned /scripts/*.js entries were found.")

    segment_map = {}
    denominator = set()

    for s in script_entries:
        url = str(s["url"])
        text = fetch_text(strip_query(url))
        segments = [(a, b, url, line_no) for a, b, line_no in line_unit_ranges(text)]
        segment_map[url] = segments

        known = [
            (int(r["startOffset"]), int(r["endOffset"]))
            for r in s.get("knownRanges", [])
        ]
        denominator.update(line_keys_hit(segments, known))

    def covered_lines_from_snapshot(snapshot):
        covered_map = effective_covered_ranges(snapshot)
        hits = set()
        for url, segments in segment_map.items():
            vals = []
            clean = strip_query(url)
            for snap_url, snap_vals in covered_map.items():
                if snap_url == url or strip_query(snap_url) == clean:
                    vals = add_intervals(vals, snap_vals)
            hits.update(line_keys_hit(segments, vals))
        return hits

    return denominator, covered_lines_from_snapshot

def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--app", required=True)
    ap.add_argument("--full-coverage", required=True)
    ap.add_argument("--timeline-raw", required=True)
    ap.add_argument("--full-log", required=True)
    ap.add_argument("--output", required=True)
    args = ap.parse_args()

    full = Path(args.full_coverage)
    raw = Path(args.timeline_raw)
    out = Path(args.output)
    out.mkdir(parents=True, exist_ok=True)

    suite_path = full / "modern-raw-run" / "suite-coverage.json"
    modern_path = full / "modern-application-coverage.json"
    test_results_path = raw / "test-results.csv"

    if not suite_path.is_file():
        raise SystemExit(f"Missing final suite coverage: {suite_path}")
    if not modern_path.is_file():
        raise SystemExit(f"Missing final modern application coverage: {modern_path}")
    if not test_results_path.is_file():
        raise SystemExit(f"Missing timeline test results: {test_results_path}")

    suite = load_json(suite_path)
    modern = load_json(modern_path)
    test_rows = parse_test_results(test_results_path)

    snapshot_paths = sorted(raw.glob("raw-cdp-snapshot-*.json"))
    if not snapshot_paths:
        raise SystemExit(
            "No raw CDP snapshots found. "
            "The collector must support TESTCEPTION_DUMP_RAW_CDP=true."
        )

    # beginTest + endTest/abortTest => two snapshots per executed test.
    expected_min = 2 * len(test_rows)
    if len(snapshot_paths) < expected_min:
        raise SystemExit(
            f"Expected at least {expected_min} modern raw snapshots for "
            f"{len(test_rows)} tests, found {len(snapshot_paths)}."
        )

    snapshots = [load_json(p) for p in snapshot_paths]
    t0_ns = snapshot_paths[0].stat().st_mtime_ns

    metric = str(modern.get("metric") or "")
    if args.app == "dimeshift" or metric != "source_map_mapped_application_line_coverage":
        denominator, covered_from_snapshot = build_direct_script_timeline(
            args, suite, modern, snapshots, test_rows
        )
        mapping_mode = "direct-served-script-lines"
    else:
        denominator, covered_from_snapshot = build_sourcemap_timeline(
            args, suite, modern, snapshots, test_rows
        )
        mapping_mode = "source-map-original-lines"

    total_lines = len(denominator)
    if total_lines <= 0:
        raise SystemExit("Reconstructed application line denominator is zero.")

    # Snapshot 0 is the post-initialization/pre-action baseline of test000.
    baseline_lines = covered_from_snapshot(snapshots[0]) & denominator
    cumulative = set(baseline_lines)

    baseline_alc = 100.0 * len(baseline_lines) / total_lines

    timeline = [{
        "elapsed_seconds": 0.0,
        "event": "STARTUP",
        "test": "STARTUP",
        "status": "BASELINE",
        "covered_lines": len(cumulative),
        "total_lines": total_lines,
        "alc_percent": baseline_alc,
        "delta_alc_pp": 0.0,
    }]

    for idx, row in enumerate(test_rows):
        end_snapshot_index = (2 * idx) + 1
        if end_snapshot_index >= len(snapshots):
            break

        status = str(row.get("status") or "").upper()
        test_name = str(row.get("test_name") or f"test-{idx}")

        if status == "PASSED":
            cumulative.update(
                covered_from_snapshot(snapshots[end_snapshot_index]) & denominator
            )

        elapsed = max(
            0.0,
            (snapshot_paths[end_snapshot_index].stat().st_mtime_ns - t0_ns) / 1e9,
        )
        alc = 100.0 * len(cumulative) / total_lines
        delta = alc - baseline_alc

        timeline.append({
            "elapsed_seconds": elapsed,
            "event": "TEST_END",
            "test": test_name,
            "status": status,
            "covered_lines": len(cumulative),
            "total_lines": total_lines,
            "alc_percent": alc,
            "delta_alc_pp": delta,
        })

    csv_path = out / "alc-timeline.csv"
    with csv_path.open("w", newline="", encoding="utf-8") as f:
        fields = [
            "elapsed_seconds",
            "event",
            "test",
            "status",
            "covered_lines",
            "total_lines",
            "alc_percent",
            "delta_alc_pp",
        ]
        w = csv.DictWriter(f, fieldnames=fields)
        w.writeheader()
        w.writerows(timeline)

    meta = {
        "application": args.app,
        "mapping_mode": mapping_mode,
        "baseline_alc_percent": baseline_alc,
        "baseline_covered_lines": len(baseline_lines),
        "total_application_lines": total_lines,
        "final_absolute_alc_percent": timeline[-1]["alc_percent"],
        "final_delta_alc_pp": timeline[-1]["delta_alc_pp"],
        "points": len(timeline),
        "raw_snapshots": len(snapshot_paths),
        "successful_tests": sum(1 for r in test_rows if str(r.get("status","")).upper() == "PASSED"),
        "total_tests": len(test_rows),
        "semantics": (
            "Baseline is raw snapshot 000 before the first generated test action. "
            "Each successful test-end snapshot contributes application lines to a "
            "monotonic cumulative union. Delta ALC is absolute cumulative ALC minus "
            "the startup baseline ALC."
        ),
    }

    (out / "alc-timeline.json").write_text(
        json.dumps({"metadata": meta, "timeline": timeline}, indent=2),
        encoding="utf-8",
    )

    print(
        f"{args.app}: baseline={baseline_alc:.4f}% | "
        f"final={timeline[-1]['alc_percent']:.4f}% | "
        f"delta={timeline[-1]['delta_alc_pp']:.4f} pp | "
        f"points={len(timeline)} | mode={mapping_mode}"
    )

if __name__ == "__main__":
    main()
PY

chmod +x "$TIMELINE_BUILDER"
python3 -m py_compile "$TIMELINE_BUILDER"

# ------------------------------------------------------------
# Combined plot helper.
# ------------------------------------------------------------

PLOTTER="$OUT_ROOT/plot_coverage_accumulation.py"

cat > "$PLOTTER" <<'PY'
#!/usr/bin/env python3
import csv
import sys
from pathlib import Path

try:
    import matplotlib.pyplot as plt
except Exception as exc:
    raise SystemExit(
        "matplotlib is required for the combined PNG. "
        "The CSV files were still generated. Install with: "
        "python3 -m pip install matplotlib"
    ) from exc

root = Path(sys.argv[1])
apps = ["dimeshift", "petclinic", "phoenix", "retroboard", "splittypie"]

fig, axes = plt.subplots(len(apps), 1, figsize=(9.2, 13.0), constrained_layout=True)

for ax, app in zip(axes, apps):
    csv_path = root / app / "alc-timeline.csv"
    if not csv_path.is_file():
        ax.text(0.5, 0.5, f"{app}: unavailable", ha="center", va="center")
        ax.set_axis_off()
        continue

    xs, ys = [], []
    with csv_path.open(newline="", encoding="utf-8") as f:
        for row in csv.DictReader(f):
            xs.append(float(row["elapsed_seconds"]))
            ys.append(float(row["delta_alc_pp"]))

    ax.step(xs, ys, where="post")
    ax.set_title(app.capitalize())
    ax.set_xlabel("Generated-test execution time (s)")
    ax.set_ylabel("ΔALC (pp)")
    ax.grid(True, alpha=0.25)

fig.suptitle("Incremental Application Line Coverage over Time")
out = root / "coverage-accumulation-over-time.png"
fig.savefig(out, dpi=220, bbox_inches="tight")
print(out)
PY

chmod +x "$PLOTTER"
python3 -m py_compile "$PLOTTER"

# ------------------------------------------------------------
# Run all five fresh experiments.
# ------------------------------------------------------------

for app in "${APPS[@]}"; do
    step "Preparing fresh experiment: $app"
    # Remove only stopped/running Splittypie containers; preserve RQ2 archives
    # and unrelated Docker resources. Never delete Docker volumes or images.
    mapfile -t split_containers < <(docker ps -aq --filter 'name=splittypie')
    if (( ${#split_containers[@]} )); then
        echo "Removing old Splittypie containers: ${split_containers[*]}"
        docker rm -f "${split_containers[@]}" >/dev/null
    fi

    APP_DIR="$ROOT_DIR/dante/applications/$app"
    SUITE="$APP_DIR/testsuite-$app-selenium4"
    LEGACY_SUITE="$APP_DIR/testsuite-$app"
    CRAWL_DIR="$APP_DIR/localhost/crawl-with-inputs"
    APP_OUT="$OUT_ROOT/$app"
    mkdir -p "$APP_OUT"

    bootstrap_harness_if_needed "$app"
    ensure_raw_dump_support "$app"
    ensure_timeline_only_support "$app"

    # Keep the exact existing Crawljax artifact.  Changing it would invalidate
    # the intended reuse-crawl comparison and may break this application's crawl.
    [[ -s "$CRAWL_DIR/result.json" ]] || die "Reusable crawl result.json missing/empty: $CRAWL_DIR/result.json"
    [[ -d "$CRAWL_DIR/doms" ]] || die "Reusable crawl DOM directory missing: $CRAWL_DIR/doms"
    find "$CRAWL_DIR/doms" -maxdepth 1 -type f -name '*.html' -print -quit | grep -q . || \
        die "Reusable crawl DOM snapshots missing: $CRAWL_DIR/doms"
    echo "Reusing existing Crawljax input: $CRAWL_DIR"
    ( cd "$CRAWL_DIR"; find result.json doms -type f -print0 | sort -z | xargs -0 sha256sum | sha256sum ) > "$APP_OUT/reused-crawl-before.sha256"

    # Archive existing GLOBAL/local working suite before clearing it.
    if [[ -f "$SUITE/src/test/java/tests/GeneratedTestSuiteFiredTest.java" ]]; then
        cp -a "$SUITE/src/test/java/tests/GeneratedTestSuiteFiredTest.java" "$APP_OUT/previous-active-suite.java"
    fi
    # Back up generated legacy suites before removing obsolete RQ2 versions.
    if [[ -d "$LEGACY_SUITE/src/main/java/tests" ]]; then
        mkdir -p "$APP_OUT/previous-active-legacy-tests"
        find "$LEGACY_SUITE/src/main/java/tests" -maxdepth 1 -type f \
            \( -name 'GeneratedTestSuiteFired*.java' -o -name 'GeneratedTestSuiteChecked*.java' \) \
            -exec cp -a {} "$APP_OUT/previous-active-legacy-tests/" \;
    fi
    # Remove only generated Testception test artifacts. Keep harness/config files.
    if [[ -d "$LEGACY_SUITE/src/main/java/tests" ]]; then
        find "$LEGACY_SUITE/src/main/java/tests" \
            -maxdepth 1 -type f \
            \( -name 'GeneratedTestSuiteFired*.java' \
               -o -name 'GeneratedTestSuiteChecked*.java' \) \
            -delete
    fi

    rm -f "$SUITE/src/test/java/tests/GeneratedTestSuiteFiredTest.java"
    rm -rf "$SUITE/target"
    # Remove stale GLOBAL Java compilation and bridge before fresh build.
    find "$SUITE" -type f -name "GeneratedTestSuiteFiredTest.class" -delete 2>/dev/null || true

    # Remove the standard result directory so no previous/global result can leak in.
    rm -rf "$ROOT_DIR/coverage-results/$app/selenium4-three-metrics"

    step "$app: REUSE crawl + new NOHISTORY RLM + new suite + normal coverage"

    FULL_CONSOLE="$APP_OUT/full-console.log"
    set +e
    (
        export TESTCEPTION_HISTORY_MODE="$HISTORY_MODE"
        export TESTCEPTION_LLM_MODEL="$MODEL"
        unset TESTCEPTION_DUMP_RAW_CDP
        unset TESTCEPTION_TIMELINE_ONLY
        export TESTCEPTION_POSTPROCESS="always"

        "$ROOT_DIR/run-testception.sh" \
            "$app" \
            --full \
            --reuse-crawl \
            --fast \
            --progress \
            "$HEADLESS_FLAG"
    ) 2>&1 | tee "$FULL_CONSOLE"
    FULL_STATUS=${PIPESTATUS[0]}
    set -e

    if [[ "$FULL_STATUS" -ne 0 ]]; then
        echo "FAILED" > "$APP_OUT/status.txt"
        echo "$app generation/coverage failed. See $FULL_CONSOLE" >&2
        continue
    fi
    ( cd "$CRAWL_DIR"; find result.json doms -type f -print0 | sort -z | xargs -0 sha256sum | sha256sum ) > "$APP_OUT/reused-crawl-after.sha256"
    cmp -s "$APP_OUT/reused-crawl-before.sha256" "$APP_OUT/reused-crawl-after.sha256" || \
        die "Reused Crawljax input was modified unexpectedly. Refusing to mix crawl variants."

    FULL_COVERAGE="$ROOT_DIR/coverage-results/$app/selenium4-three-metrics"
    [[ -f "$FULL_COVERAGE/modern-raw-run/suite-coverage.json" ]] || {
        echo "FAILED: missing full modern suite coverage" > "$APP_OUT/status.txt"
        continue
    }
    [[ -f "$FULL_COVERAGE/modern-application-coverage.json" ]] || {
        echo "FAILED: missing modern application coverage" > "$APP_OUT/status.txt"
        continue
    }

    mkdir -p "$APP_OUT/full-coverage"
    cp -a "$FULL_COVERAGE/." "$APP_OUT/full-coverage/"

    if [[ -f "$SUITE/src/test/java/tests/GeneratedTestSuiteFiredTest.java" ]]; then
        cp -a "$SUITE/src/test/java/tests/GeneratedTestSuiteFiredTest.java" \
            "$APP_OUT/GeneratedTestSuiteFiredTest.java"
    fi

    FULL_LOG="$ROOT_DIR/logs/${app}-full-three-coverage.log"
    if [[ -f "$FULL_LOG" ]]; then
        cp -a "$FULL_LOG" "$APP_OUT/full-three-coverage.log"
        FULL_LOG_FOR_TIMELINE="$APP_OUT/full-three-coverage.log"
    else
        # Console log also contains the printed coverage profile.
        FULL_LOG_FOR_TIMELINE="$FULL_CONSOLE"
    fi

    # Count the exact newly generated Selenium4 test methods, then enforce
    # full execution in both ordinary coverage and profiling replay.
    GENERATED_FILE="$SUITE/src/test/java/tests/GeneratedTestSuiteFiredTest.java"
    [[ -f "$GENERATED_FILE" ]] || die "Fresh generated Selenium4 suite missing: $GENERATED_FILE"
    EXPECTED_TESTS="$(grep -Ec 'void[[:space:]]+test[0-9]+[[:space:]]*\(' "$GENERATED_FILE" || true)"
    [[ "$EXPECTED_TESTS" =~ ^[0-9]+$ && "$EXPECTED_TESTS" -gt 0 ]] || die "No generated tests found"
    echo "$EXPECTED_TESTS" > "$APP_OUT/generated-tests-count.txt"
    NORMAL_RESULTS="$APP_OUT/full-coverage/modern-raw-run/test-results.csv"
    [[ -f "$NORMAL_RESULTS" ]] || die "Normal coverage test-results.csv missing"
    NORMAL_COUNT="$(python3 - "$NORMAL_RESULTS" <<'PYCOUNT'
import csv,sys
with open(sys.argv[1],encoding='utf-8',newline='') as f:
 print(sum(1 for _ in csv.DictReader(f)))
PYCOUNT
)"
    if [[ "$NORMAL_COUNT" -ne "$EXPECTED_TESTS" ]]; then
        echo "ERROR: normal coverage executed $NORMAL_COUNT/$EXPECTED_TESTS tests. Refusing partial data." >&2
        echo "FAILED: normal coverage incomplete" > "$APP_OUT/status.txt"
        exit 1
    fi

    # Prefer the fresh full console: some per-app coverage logs omit Sourcemap.
    FULL_LOG_FOR_TIMELINE="$FULL_CONSOLE"

    step "$app: one timeline-only replay of the newly generated suite"

    # The timeline-only replay intentionally overwrites the standard result dir;
    # the normal result is already archived above and restored afterward.
    # Force recompilation of current NOHISTORY suite (not old GLOBAL bytecode).
    rm -rf "$SUITE/target"
    rm -rf "$ROOT_DIR/coverage-results/$app/selenium4-three-metrics"

    TIMELINE_CONSOLE="$APP_OUT/timeline-console.log"

    set +e
    (
        export TESTCEPTION_HISTORY_MODE="$HISTORY_MODE"
        export TESTCEPTION_LLM_MODEL="$MODEL"
        export TESTCEPTION_DUMP_RAW_CDP="true"
        export TESTCEPTION_TIMELINE_ONLY="true"
        export TESTCEPTION_POSTPROCESS="never"

        "$ROOT_DIR/run-testception.sh" \
            "$app" \
            --coverage \
            --fast \
            --progress \
            "$HEADLESS_FLAG"
    ) 2>&1 | tee "$TIMELINE_CONSOLE"
    TIMELINE_STATUS=${PIPESTATUS[0]}
    set -e

    if [[ "$TIMELINE_STATUS" -ne 0 ]]; then
        echo "FAILED: timeline replay" > "$APP_OUT/status.txt"

        # Restore normal full coverage before continuing.
        rm -rf "$ROOT_DIR/coverage-results/$app/selenium4-three-metrics"
        mkdir -p "$ROOT_DIR/coverage-results/$app/selenium4-three-metrics"
        cp -a "$APP_OUT/full-coverage/." \
            "$ROOT_DIR/coverage-results/$app/selenium4-three-metrics/"
        continue
    fi

    TIMELINE_RAW_ROOT="$ROOT_DIR/coverage-results/$app/selenium4-three-metrics/modern-raw-run"
    [[ -d "$TIMELINE_RAW_ROOT" ]] || {
        echo "FAILED: timeline modern-raw-run missing" > "$APP_OUT/status.txt"
        continue
    }

    mkdir -p "$APP_OUT/timeline-raw"
    cp -a "$TIMELINE_RAW_ROOT/." "$APP_OUT/timeline-raw/"

    SNAP_COUNT="$(find "$APP_OUT/timeline-raw" -maxdepth 1 \
        -name 'raw-cdp-snapshot-*.json' -type f | wc -l | tr -d ' ')"

    echo "Raw timeline snapshots: $SNAP_COUNT"
    TIMELINE_RESULTS="$APP_OUT/timeline-raw/test-results.csv"
    [[ -f "$TIMELINE_RESULTS" ]] || die "Timeline test-results.csv missing"
    TIMELINE_COUNT="$(python3 - "$TIMELINE_RESULTS" <<'PYCOUNT'
import csv,sys
with open(sys.argv[1],encoding='utf-8',newline='') as f:
 print(sum(1 for _ in csv.DictReader(f)))
PYCOUNT
)"
    if [[ "$TIMELINE_COUNT" -ne "$EXPECTED_TESTS" || "$SNAP_COUNT" -lt "$((2*EXPECTED_TESTS))" ]]; then
        echo "ERROR: timeline replay incomplete: tests=$TIMELINE_COUNT/$EXPECTED_TESTS snapshots=$SNAP_COUNT" >&2
        echo "FAILED: timeline replay incomplete" > "$APP_OUT/status.txt"
        exit 1
    fi

    step "$app: reconstructing cumulative ALC timeline"

    set +e
    python3 "$TIMELINE_BUILDER" \
        --app "$app" \
        --full-coverage "$APP_OUT/full-coverage" \
        --timeline-raw "$APP_OUT/timeline-raw" \
        --full-log "$FULL_LOG_FOR_TIMELINE" \
        --output "$APP_OUT" \
        2>&1 | tee "$APP_OUT/timeline-builder.log"
    BUILD_STATUS=${PIPESTATUS[0]}
    set -e

    if [[ "$BUILD_STATUS" -eq 0 ]]; then
        echo "PASS" > "$APP_OUT/status.txt"
        echo
        echo "Timeline:"
        echo "  $APP_OUT/alc-timeline.csv"
        echo "  $APP_OUT/alc-timeline.json"
    else
        echo "FAILED: timeline reconstruction" > "$APP_OUT/status.txt"
    fi

    # Restore the normal full-run coverage in the repository.
    rm -rf "$ROOT_DIR/coverage-results/$app/selenium4-three-metrics"
    mkdir -p "$ROOT_DIR/coverage-results/$app/selenium4-three-metrics"
    cp -a "$APP_OUT/full-coverage/." \
        "$ROOT_DIR/coverage-results/$app/selenium4-three-metrics/"
done

# ------------------------------------------------------------
# Figure 2 CSV and RQ4 nAUC from this measured fresh profiling run.
# ------------------------------------------------------------
APP_OUT="$OUT_ROOT/splittypie"
if [[ "$(cat "$APP_OUT/status.txt" 2>/dev/null)" != "PASS" ]]; then
    die "Timeline failed; no nAUC generated. See $APP_OUT"
fi
python3 - "$APP_OUT/alc-timeline.csv" "$APP_OUT/splittypie-alc-normalized.csv" "$APP_OUT/nauc-summary.json" <<'PYNAUC'
import csv,json,sys
from pathlib import Path
src,dst,meta=map(Path,sys.argv[1:])
with src.open(encoding='utf-8',newline='') as f:
 rows=list(csv.DictReader(f))
points=[(float(r['elapsed_seconds']),float(r['delta_alc_pp'])) for r in rows]
assert len(points)>1, 'Timeline needs at least two points'
T=points[-1][0]
assert T>0, 'Final elapsed time must be positive'
assert all(points[i][0]<=points[i+1][0] for i in range(len(points)-1)), 'Timeline timestamps must be sorted'
assert all(points[i][1]<=points[i+1][1]+1e-8 for i in range(len(points)-1)), 'Coverage must be monotonic'
area=sum(points[i][1]*(points[i+1][0]-points[i][0]) for i in range(len(points)-1))/T
final=points[-1][1]
relative=100*area/final if final>0 else None
with dst.open('w',encoding='utf-8',newline='') as f:
 w=csv.writer(f);w.writerow(['progress_pct','delta_alc_pp'])
 for t,v in points:w.writerow([f'{100*t/T:.9f}',f'{v:.9f}'])
result={'final_delta_alc_pp':final,'nauc_exec_pp':area,'relative_nauc_pct':relative,'execution_seconds':T,'points':len(points),'source':'single NOHISTORY profiling run on reused crawl, not RQ1 five-run median'}
meta.write_text(json.dumps(result,indent=2),encoding='utf-8')
print('Figure 2 CSV:',dst)
print('RQ4 nAUC summary:',meta)
print(json.dumps(result,indent=2))
PYNAUC

# ------------------------------------------------------------
# Build summary + combined figure.
# ------------------------------------------------------------

step "Building coverage-accumulation summary"

SUMMARY="$OUT_ROOT/coverage-accumulation-summary.csv"
echo "application,status,baseline_alc_percent,final_alc_percent,final_delta_alc_pp,points" > "$SUMMARY"

for app in "${APPS[@]}"; do
    APP_OUT="$OUT_ROOT/$app"
    STATUS="MISSING"
    [[ -f "$APP_OUT/status.txt" ]] && STATUS="$(cat "$APP_OUT/status.txt")"

    if [[ -f "$APP_OUT/alc-timeline.json" ]]; then
        python3 - "$app" "$STATUS" "$APP_OUT/alc-timeline.json" >> "$SUMMARY" <<'PY'
import json, sys
app, status, path = sys.argv[1:]
meta = json.load(open(path, encoding="utf-8"))["metadata"]
print(
    f"{app},{status},"
    f"{meta['baseline_alc_percent']:.6f},"
    f"{meta['final_absolute_alc_percent']:.6f},"
    f"{meta['final_delta_alc_pp']:.6f},"
    f"{meta['points']}"
)
PY
    else
        echo "$app,$STATUS,,,," >> "$SUMMARY"
    fi
done

PLOT_STATUS=1 # Combined 5-app figure unchanged; only Splittypie CSV is replaced.
echo
echo "============================================================"
echo " COVERAGE ACCUMULATION EXPERIMENT COMPLETE"
echo "============================================================"
echo "Output root:"
echo "  $OUT_ROOT"
echo
echo "Summary:"
echo "  $SUMMARY"
echo
echo "Thesis outputs (Splittypie only):"
echo "  $OUT_ROOT/splittypie/splittypie-alc-normalized.csv"
echo "  $OUT_ROOT/splittypie/nauc-summary.json"
echo "Note: existing other-app curves are unchanged."
echo
echo "Per application:"
for app in "${APPS[@]}"; do
    echo "  $app -> $OUT_ROOT/$app/alc-timeline.csv"
done
echo "============================================================"

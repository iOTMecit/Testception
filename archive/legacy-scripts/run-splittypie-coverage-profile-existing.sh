#!/usr/bin/env bash
set -Eeuo pipefail

# Replays ONLY an archived Splittypie Selenium4 suite to obtain a measured
# test-execution ALC timeline. NEVER runs --full, Crawljax, or LLM generation.
# Requires --suite because latest on-disk suite may belong to RQ2 GLOBAL.
# Usage:
#   ./run-splittypie-coverage-profile-existing.sh \
#     --suite experiments/RQ5/splittypie-default-4additional/repeat-04/selenium4-suite/src/test/java/tests/GeneratedTestSuiteFiredTest.java \
#     --label rq1-representative
# The selected test suite should be linked to a reported RQ1 run.

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$ROOT_DIR"
APP=splittypie
SUITE_FILE=""
RUN_LABEL="rq1-selected"
HEADLESS_FLAG="--headless"
while [[ $# -gt 0 ]]; do
  case "$1" in
    --suite) SUITE_FILE="${2:?missing --suite argument}"; shift 2 ;;
    --label) RUN_LABEL="${2:?missing --label argument}"; shift 2 ;;
    --visible) HEADLESS_FLAG="--no-headless"; shift ;;
    *) echo "ERROR: Unrecognized argument: $1" >&2; exit 2 ;;
  esac
done
[[ -n "$SUITE_FILE" ]] || { echo "ERROR: --suite is mandatory. Choose an ARCHIVED NOHISTORY Selenium4 suite (not the current GLOBAL suite)." >&2; exit 2; }
[[ "$RUN_LABEL" =~ ^[A-Za-z0-9._-]+$ ]] || { echo "ERROR: invalid --label" >&2; exit 2; }
[[ "$SUITE_FILE" = /* ]] || SUITE_FILE="$ROOT_DIR/$SUITE_FILE"
[[ -f "$SUITE_FILE" ]] || { echo "ERROR: suite file not found: $SUITE_FILE" >&2; exit 2; }
[[ "$(basename "$SUITE_FILE")" == GeneratedTestSuiteFiredTest.java ]] || { echo "ERROR: --suite must be the archived Selenium4 GeneratedTestSuiteFiredTest.java file, NOT GeneratedTestSuiteChecked.java." >&2; exit 2; }

STAMP="$(date +%Y%m%d-%H%M%S)"
OUT_ROOT="$ROOT_DIR/experiments/coverage-accumulation-split/$RUN_LABEL-$STAMP"
mkdir -p "$OUT_ROOT"
TIMELINE_BUILDER="$OUT_ROOT/build_alc_timeline.py"

step() { printf '\n========== %s ==========\n' "$*"; }
die() { echo "ERROR: $*" >&2; exit 1; }
require_cmd(){ command -v "$1" >/dev/null 2>&1 || die "Required command not found: $1"; }
require_cmd python3
require_cmd docker
require_cmd mvn
require_cmd curl
require_cmd sha256sum
require_cmd cp
[[ -x "$ROOT_DIR/run-testception.sh" ]] || die "run-testception.sh is not executable"
docker info >/dev/null 2>&1 || die "Docker daemon unavailable"

APP_DIR="$ROOT_DIR/dante/applications/$APP"
SUITE="$APP_DIR/testsuite-$APP-selenium4"
COVERAGE_SOURCE="$SUITE/src/test/java/coverage/Selenium4JsCoverage.java"
COVERAGE_WRAPPER="$SUITE/scripts/run-three-coverage.sh"
TARGET="$SUITE/src/test/java/tests/GeneratedTestSuiteFiredTest.java"
CRAWL="$APP_DIR/localhost/crawl-with-inputs/result.json"
[[ -f "$CRAWL" ]] || die "Existing crawl is missing: $CRAWL"
[[ -f "$TARGET" ]] || die "Current Selenium4 test source missing: $TARGET"
[[ -f "$COVERAGE_SOURCE" ]] || die "Collector missing: $COVERAGE_SOURCE"
[[ -f "$COVERAGE_WRAPPER" ]] || die "Coverage wrapper missing: $COVERAGE_WRAPPER"

mkdir -p "$OUT_ROOT/backups"
ORIGINAL_COVERAGE="$ROOT_DIR/coverage-results/$APP/selenium4-three-metrics"
if [[ -d "$ORIGINAL_COVERAGE" ]]; then
  mkdir -p "$OUT_ROOT/backups/preexisting-coverage"
  cp -a "$ORIGINAL_COVERAGE/." "$OUT_ROOT/backups/preexisting-coverage/"
fi
cp -a "$TARGET" "$OUT_ROOT/backups/GeneratedTestSuiteFiredTest.java.before"
cp -a "$COVERAGE_SOURCE" "$OUT_ROOT/backups/Selenium4JsCoverage.java.before"
cp -a "$COVERAGE_WRAPPER" "$OUT_ROOT/backups/run-three-coverage.sh.before"
# Restore all previous source files even on abnormal exit.
restore_sources(){
  set +e
  cp -a "$OUT_ROOT/backups/GeneratedTestSuiteFiredTest.java.before" "$TARGET"
  cp -a "$OUT_ROOT/backups/Selenium4JsCoverage.java.before" "$COVERAGE_SOURCE"
  cp -a "$OUT_ROOT/backups/run-three-coverage.sh.before" "$COVERAGE_WRAPPER"
  rm -rf "$ORIGINAL_COVERAGE"
  if [[ -d "$OUT_ROOT/backups/preexisting-coverage" ]]; then
    mkdir -p "$ORIGINAL_COVERAGE"
    cp -a "$OUT_ROOT/backups/preexisting-coverage/." "$ORIGINAL_COVERAGE/"
  fi
}
trap restore_sources EXIT
trap 'exit 130' INT
trap 'exit 143' TERM

# Protect against global/local overwrites and record the chosen run's test source.
cp -a "$SUITE_FILE" "$OUT_ROOT/selected-GeneratedTestSuiteFiredTest.java"
cp -a "$SUITE_FILE" "$TARGET"
sha256sum "$SUITE_FILE" > "$OUT_ROOT/suite-sha256.txt"
sha256sum "$CRAWL" > "$OUT_ROOT/crawl-result-json-sha256.txt"
python3 - "$SUITE_FILE" "$OUT_ROOT/selected-suite-count.txt" <<'PYCOUNT'
from pathlib import Path
import re,sys
content=Path(sys.argv[1]).read_text(encoding='utf-8',errors='replace')
methods=re.findall(r'\bvoid\s+test\d+\s*\(',content)
Path(sys.argv[2]).write_text(f'{len(methods)}\n')
print('Selected suite JUnit test method count:',len(methods))
if not methods: raise SystemExit('No test methods in selected Selenium4 suite')
PYCOUNT

# Coverage-only passes need not access LLM provider or alter Worker history.
# Ensure unrelated Docker containers don't compete for Splittypie ports.
docker_cleanup() {
  mapfile -t IDS < <(docker ps -aq)
  if (( ${#IDS[@]} )); then
    echo "Removing ${#IDS[@]} Docker containers before coverage phase..."
    docker rm -f "${IDS[@]}" >/dev/null
  fi
}

# ------------------------------------------------------------
# Helper 1: ensure every Selenium4 harness exists before we patch it.
# ------------------------------------------------------------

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
    m = re.search(r"(?m)^Sourcemap\s*:\s*(\S+)\s*$", log_text)
    if not m:
        raise RuntimeError("Could not find 'Sourcemap :' in the full-run log.")
    sourcemap_url = m.group(1)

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
# Replay selected archived suite in TWO coverage-only passes
# ------------------------------------------------------------
step "Preparing raw CDP support and timeline-only wrapper"
ensure_raw_dump_support "$APP"
ensure_timeline_only_support "$APP"

docker_cleanup
step "Standard coverage-only run for selected suite"
mkdir -p "$OUT_ROOT/normal-coverage"
FULL_CONSOLE="$OUT_ROOT/normal-coverage-console.log"
(
  unset TESTCEPTION_DUMP_RAW_CDP TESTCEPTION_TIMELINE_ONLY
  export TESTCEPTION_POSTPROCESS="always"
  "$ROOT_DIR/run-testception.sh" "$APP" --coverage --fast --progress "$HEADLESS_FLAG"
) 2>&1 | tee "$FULL_CONSOLE"
FULL_COVERAGE="$ROOT_DIR/coverage-results/$APP/selenium4-three-metrics"
[[ -f "$FULL_COVERAGE/modern-raw-run/suite-coverage.json" ]] || die "Missing normal suite-coverage.json"
[[ -f "$FULL_COVERAGE/modern-application-coverage.json" ]] || die "Missing normal modern-application-coverage.json"
cp -a "$FULL_COVERAGE/." "$OUT_ROOT/normal-coverage/"
cmp -s "$TARGET" "$OUT_ROOT/selected-GeneratedTestSuiteFiredTest.java" || die "Selected suite was overwritten during normal coverage; refusing mismatched profiling"
FULL_LOG="$ROOT_DIR/logs/${APP}-full-three-coverage.log"
if [[ -f "$FULL_LOG" ]]; then
  cp -a "$FULL_LOG" "$OUT_ROOT/normal-three-coverage.log"
  FULL_LOG_FOR_TIMELINE="$OUT_ROOT/normal-three-coverage.log"
else
  FULL_LOG_FOR_TIMELINE="$FULL_CONSOLE"
fi

# Normal suite results safely archived. Run the SAME current suite with CDP dumps.
docker_cleanup
step "Timeline-only CDP replay of identical suite"
rm -rf "$FULL_COVERAGE"
TIMELINE_CONSOLE="$OUT_ROOT/timeline-coverage-console.log"
(
  export TESTCEPTION_DUMP_RAW_CDP="true"
  export TESTCEPTION_TIMELINE_ONLY="true"
  export TESTCEPTION_POSTPROCESS="never"
  "$ROOT_DIR/run-testception.sh" "$APP" --coverage --fast --progress "$HEADLESS_FLAG"
) 2>&1 | tee "$TIMELINE_CONSOLE"
TIMELINE_RAW="$FULL_COVERAGE/modern-raw-run"
[[ -f "$TIMELINE_RAW/test-results.csv" ]] || die "Missing timeline test-results.csv"
mkdir -p "$OUT_ROOT/timeline-raw"
cp -a "$TIMELINE_RAW/." "$OUT_ROOT/timeline-raw/"
cmp -s "$TARGET" "$OUT_ROOT/selected-GeneratedTestSuiteFiredTest.java" || die "Selected suite was overwritten during timeline coverage; refusing mismatched profiling"

step "Reconstruct actual incremental application coverage"
python3 "$TIMELINE_BUILDER" \
  --app "$APP" \
  --full-coverage "$OUT_ROOT/normal-coverage" \
  --timeline-raw "$OUT_ROOT/timeline-raw" \
  --full-log "$FULL_LOG_FOR_TIMELINE" \
  --output "$OUT_ROOT" \
  2>&1 | tee "$OUT_ROOT/timeline-builder.log"

step "Normalize and compute right-continuous nAUC"
python3 - "$OUT_ROOT/alc-timeline.csv" "$OUT_ROOT/splittypie-alc-normalized.csv" "$OUT_ROOT/nauc-summary.json" <<'PYNORM'
import csv,json,sys,math
from pathlib import Path
src,dest,summary=map(Path,sys.argv[1:])
with src.open(newline='',encoding='utf-8') as f:
    rows=list(csv.DictReader(f))
points=[]
for row in rows:
    t=float(row['elapsed_seconds']); v=float(row['delta_alc_pp'])
    if not (math.isfinite(t) and math.isfinite(v) and t>=0): raise SystemExit('Invalid timeline measurement')
    points.append((t,v))
points.sort()
if not points or points[0][0]!=0 or abs(points[0][1])>1e-7 or points[-1][0]<=0:
    raise SystemExit('A measured zero baseline and positive execution duration are required')
unique={}
for t,v in points: unique[t]=v
points=sorted(unique.items())
if any(v2 < v1-1e-6 for (_,v1),(_,v2) in zip(points,points[1:])):
    raise SystemExit('Cumulative coverage unexpectedly decreased')
T=points[-1][0]
nauc=sum((t2-t1)*v1 for (t1,v1),(t2,v2) in zip(points,points[1:]))/T
final=points[-1][1]
relative=100*nauc/final if final>0 else None
with dest.open('w',newline='',encoding='utf-8') as f:
    writer=csv.writer(f);writer.writerow(['progress_pct','delta_alc_pp'])
    for t,v in points: writer.writerow([f'{100*t/T:.6f}',f'{v:.8f}'])
results={'application':'splittypie','final_delta_alc_pp':final,'nauc_exec_pp':nauc,'relative_nauc_pct':relative,'elapsed_seconds':T,'measured_points':len(points)}
summary.write_text(json.dumps(results,indent=2)+'\n')
print(json.dumps(results,indent=2))
PYNORM

# Keep original repository coverage unchanged; normal and replay reports are archived in OUT_ROOT.

cat > "$OUT_ROOT/README.txt" <<EOF
Splittypie measured coverage accumulation for selected existing generated suite.
Input suite: $SUITE_FILE
Suite methods: $(cat "$OUT_ROOT/selected-suite-count.txt")
Source: NO LLM and NO new crawl, two coverage-only executions.
Figure 2 replacement: splittypie-alc-normalized.csv
RQ4 Table 14: nauc-summary.json
EOF
step "SUCCESS"
echo "Output: $OUT_ROOT"
echo "Normalized CSV: $OUT_ROOT/splittypie-alc-normalized.csv"
echo "RQ4 nAUC: $OUT_ROOT/nauc-summary.json"
echo "Original working-suite source, collector and preexisting coverage will be restored on exit."

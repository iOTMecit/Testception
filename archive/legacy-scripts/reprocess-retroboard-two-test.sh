#!/usr/bin/env bash
# Recalculate EXISTING DANTE pilot raw data with the 76-test source filter.
# NO selenium, NO crawling, NO LLM. Requires Retroboard's original app.js and .map via localhost:4000.
set -Eeuo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PILOT="${1:?Usage: $0 experiments/cdp-validation/<timestamp>-retroboard-test000-test004}"
PILOT="$(realpath "$PILOT")"
COV="$PILOT/coverage-data/retroboard/cdp-validation"
[[ -f "$COV/dante-compatible-run/test-raw-ranges.json" && -f "$COV/modern-raw-run/suite-coverage.json" ]] || { echo "Missing raw pilot coverage files at $COV" >&2;exit 2; }
POSTPROCESSOR="$ROOT/dante/applications/retroboard/testsuite-retroboard-selenium4/scripts/coverage_postprocessor.py"
[[ -f "$POSTPROCESSOR" ]] || { echo "Missing $POSTPROCESSOR" >&2;exit 2; }
OUT="$PILOT/matched-profile-validation";mkdir -p "$OUT/assets"
MAIN="$OUT/assets/app.0.10.0.js"
MAP="$OUT/assets/app.0.10.0.js.map"
[[ -s "$MAIN" ]] || curl -fsSL 'http://localhost:4000/assets/app.0.10.0.js' -o "$MAIN"
[[ -s "$MAP" ]] || curl -fsSL 'http://localhost:4000/assets/app.0.10.0.js.map' -o "$MAP"
sha256sum "$MAIN" "$MAP" | tee "$OUT/assets.sha256"
python3 "$POSTPROCESSOR" \
 --coverage-root "$COV" \
 --source-url "$MAIN" \
 --sourcemap-url "$MAP" \
 --main-script-regex '(?:^|/)app\.0\.10\.0\.js(?:\?.*)?$' \
 --app-source-include-regex '(?:^|/)app/' \
 --app-source-exclude-regex '(?:^|/)(?:node_modules|vendor|webpack)(?:/|$)' \
 --dante-src-code-folder 'app' \
 --dante-src-code-files-to-exclude 'i18n:__tests__' \
 --dante-empty-exclusion-behavior 'java' \
 --output-dir "$OUT"
python3 "$ROOT/scripts/independent_sourcemap_audit.py" \
 --script "$MAIN" --map "$MAP" \
 --suite "$COV/modern-raw-run/suite-coverage.json" \
 --report "$OUT/modern-application-coverage.json" \
 --output "$OUT/independent-sourcemap-audit.json"
python3 - "$PILOT" "$OUT" <<'PY'
import json,sys
from pathlib import Path
p=Path(sys.argv[1]);o=Path(sys.argv[2]);old=json.loads((p/'coverage-data/retroboard/cdp-validation/dante-compatible-coverage.json').read_text());new=json.loads((o/'dante-compatible-coverage.json').read_text())
rep={'previous_pilot':{'excludes':old['sourceMapParserDiagnostics'].get('rawSrcCodeFilesToExclude'),'covered':old['coveredCoverageUnits'],'known':old['totalCoverageUnits'],'percent':old['coveragePercent']},'reprocessed_pilot':{'excludes':new['sourceMapParserDiagnostics'].get('rawSrcCodeFilesToExclude'),'covered':new['coveredCoverageUnits'],'known':new['totalCoverageUnits'],'percent':new['coveragePercent']},'same_filter_as_76_test_full_run':new['sourceMapParserDiagnostics'].get('rawSrcCodeFilesToExclude')=='i18n:__tests__' and new['totalCoverageUnits']==116915}
(o/'dante-matched-profile-comparison.json').write_text(json.dumps(rep,indent=2)+'\n')
print('DANTE existing 2-test pilot:',rep['previous_pilot'])
print('DANTE corrected 2-test pilot:',rep['reprocessed_pilot'])
print('Same denominator as 76-test run:',rep['same_filter_as_76_test_full_run'])
if not rep['same_filter_as_76_test_full_run']:
 print('WARNING: current JS/map may differ from historical full run; compare assets before interpreting',file=sys.stderr)
PY
printf '\nReports saved: %s\n' "$OUT"

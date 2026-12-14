#!/usr/bin/env python3
"""Read-only validation of Testception's archived coverage reports.
Does not claim independent Chrome DevTools parity or runtime state correctness.
"""
from __future__ import annotations
import argparse
import csv
import json
import math
import re
from pathlib import Path
from datetime import datetime, timezone


def result(kind, name, message, **extra):
    return {'status': kind, 'check': name, 'message': message, **extra}


def safe_json(path):
    try:
        return json.loads(path.read_text(encoding='utf-8'))
    except Exception as exc:
        raise ValueError(f'{path}: {exc}') from exc


def close_pct(reported, covered, known, tolerance=0.005):
    return (abs(float(reported) - 100 * covered / known) <= tolerance) if known else covered == 0


def interval_check(name, items):
    checks = []
    prev_end = None
    total = 0
    for r in items:
        a = int(r['startOffset']); b = int(r['endOffset'])
        if a < 0 or b <= a:
            checks.append(result('FAIL', name, f'Invalid interval [{a}, {b})'))
        if prev_end is not None and a < prev_end:
            checks.append(result('FAIL', name, f'Overlapping/unsorted intervals near {a}'))
        prev_end = b
        total += b - a
    return checks, total


def validate(coverage_root: Path, app: str, log_file: Path | None = None):
    checks = []
    report = {'schema_version': '1.0', 'application': app,
              'coverage_root': str(coverage_root),
              'checked_at_utc': datetime.now(timezone.utc).isoformat(),
              'checks': checks, 'measurements': {}}
    suite = coverage_root / 'modern-raw-run' / 'suite-coverage.json'
    dante = coverage_root / 'dante-compatible-run' / 'suite-coverage.json'
    modern = coverage_root / 'modern-application-coverage.json'
    raw = coverage_root / 'raw-bundle-coverage.json'
    for key, path in [('modern_raw_suite', suite), ('dante_suite', dante),
                      ('modern_app', modern), ('raw_bundle', raw)]:
        checks.append(result('PASS' if path.exists() else 'FAIL', f'file:{key}',
                             'Present' if path.exists() else f'Missing expected report: {path.name}'))
    if modern.exists():
        try:
            d = safe_json(modern)
            metric = str(d.get('metric', ''))
            measurements = {'metric': metric,
                            'known': d.get('mappedLines', d.get('knownBytes', d.get('totalBytes'))),
                            'covered': d.get('coveredLines', d.get('coveredBytes')),
                            'percent': d.get('coveragePercent'),
                            'source_file_count': d.get('mappedSourceFiles')}
            report['measurements']['modern_application'] = measurements
            if app == 'dimeshift':
                checks.append(result('PASS' if metric != 'source_map_mapped_application_line_coverage' else 'FAIL',
                                     'metric_type', f'Dimeshift metric={metric}; expect direct application JS bytes'))
            else:
                checks.append(result('PASS' if metric == 'source_map_mapped_application_line_coverage' else 'FAIL',
                                     'metric_type', f'{app} metric={metric}; expect source-map line coverage'))
                known = int(d.get('mappedLines', -1)); covered = int(d.get('coveredLines', -1))
                valid = 0 <= covered <= known and known > 0
                checks.append(result('PASS' if valid else 'FAIL', 'modern_lines_bounds', f'{covered}/{known}'))
                if valid and 'coveragePercent' in d:
                    checks.append(result('PASS' if close_pct(d['coveragePercent'], covered, known) else 'FAIL',
                                         'modern_percentage', f"Reported={d['coveragePercent']} computed={100*covered/known:.6f}"))
                files = d.get('files')
                if isinstance(files, list):
                    total_known = sum(int(f.get('mappedLines', 0)) for f in files)
                    total_covered = sum(int(f.get('coveredLines', 0)) for f in files)
                    checks.append(result('PASS' if (known,covered)==(total_known,total_covered) else 'FAIL',
                                         'modern_per_file_sum', f'global={covered}/{known}; files={total_covered}/{total_known}'))
                    if 'mappedSourceFiles' in d:
                        checks.append(result('PASS' if len(files)==int(d['mappedSourceFiles']) else 'FAIL',
                                             'modern_source_file_count', f'{len(files)} files'))
                else:
                    checks.append(result('WARN', 'modern_per_file_sum', 'No per-file details to cross-check'))
        except Exception as exc:
            checks.append(result('FAIL', 'modern_parse', str(exc)))
    if suite.exists():
        try:
            d = safe_json(suite)
            scripts = d.get('scripts', [])
            byte_known=byte_covered=0
            for i, script in enumerate(scripts):
                url = script.get('url', str(i))
                known_ranges=script.get('knownRanges', [])
                covered_ranges=script.get('coveredRanges', [])
                ck, ksum = interval_check('known_intervals:'+url, known_ranges)
                cc, csum = interval_check('covered_intervals:'+url, covered_ranges)
                checks.extend(ck + cc)
                byte_known += ksum; byte_covered += csum
                if ksum != int(script.get('knownBytes',ksum)):
                    checks.append(result('FAIL','known_interval_bytes:'+url,
                                         f'{ksum} vs {script.get("knownBytes")}'))
                if csum != int(script.get('coveredBytes',csum)):
                    checks.append(result('FAIL','covered_interval_bytes:'+url,
                                         f'{csum} vs {script.get("coveredBytes")}'))
                if csum > ksum:
                    checks.append(result('FAIL','covered_le_known:'+url, f'{csum}>{ksum}'))
                # Every covered region must lie inside a known region.
                ki = sorted((int(r['startOffset']),int(r['endOffset'])) for r in known_ranges)
                for r in covered_ranges:
                    a,b = int(r['startOffset']),int(r['endOffset'])
                    if not any(k0<=a and b<=k1 for k0,k1 in ki):
                        checks.append(result('FAIL','covered_subset_known:'+url, f'[{a},{b})'))
            report['measurements']['modern_raw_suite']={'scripts':len(scripts),'known_bytes':byte_known,'covered_bytes':byte_covered}
            if byte_covered > byte_known:
                checks.append(result('FAIL','suite_total_bounds',f'{byte_covered}/{byte_known}'))
            else:
                checks.append(result('PASS','suite_total_bounds',f'{byte_covered}/{byte_known}'))
        except Exception as exc:
            checks.append(result('FAIL','modern_raw_suite_parse',str(exc)))
    if raw.exists():
        try:
            d = safe_json(raw)
            root = d.get('rawBundleCoverage', d)
            report['measurements']['raw_bundle']={k:root.get(k) for k in ('metric','coveragePercent','knownBytes','coveredBytes') if k in root}
            scripts = root.get('scripts',[])
            if suite.exists():
                raw_urls = {x.get('url') for x in scripts}
                suite_urls = {x.get('url') for x in safe_json(suite).get('scripts', [])}
                checks.append(result('PASS' if raw_urls==suite_urls else 'WARN','raw_suite_urls',
                                     f'{len(raw_urls)} raw URLs vs {len(suite_urls)} suite URLs; filters may differ'))
        except Exception as exc:
            checks.append(result('FAIL','raw_bundle_parse',str(exc)))
    if log_file and log_file.exists():
        txt=log_file.read_text(encoding='utf-8',errors='replace')
        mode_markers={'dante':'Running dante-compatible coverage', 'modern':'Running modern-raw coverage'}
        for label, marker in mode_markers.items():
            checks.append(result('PASS' if marker in txt else 'WARN','execution_pass:'+label,
                                 f'Found marker={marker in txt}'))
        matches = re.findall(r'TESTCEPTION_PROGRESS_COMPLETE\s*\|\s*observed_test_executions=(\d+)/(\d+)\s*\|\s*step_skipped=(\d+)', txt)
        if matches:
            done, expected, skipped=map(int,matches[-1])
            report['measurements']['run_progress']={'executed':done,'expected':expected,'skipped':skipped}
            checks.append(result('PASS' if done==expected else 'WARN','execution_count',f'{done}/{expected}'))
    # Explicitly mark what this static audit cannot prove.
    checks.append(result('UNVERIFIED','devtools_numeric_parity',
                         'Requires a same-browser, same-timeline manual DevTools export and matching raw CDP dump'))
    checks.append(result('UNVERIFIED','source_map_ground_truth',
                         'Requires independent mapping tests with controlled JavaScript/source-map fixture'))
    checks.append(result('UNVERIFIED','cross_session_aggregation_parity',
                         'Requires per-session raw CDP range dumps or an independent multi-session fixture'))
    fail_count=sum(c['status']=='FAIL' for c in checks)
    report['audit_status']='FAIL' if fail_count else 'STATIC_CHECKS_PASSED_WITH_UNVERIFIED_ITEMS'
    report['counts']={status:sum(c['status']==status for c in checks) for status in ('PASS','WARN','FAIL','UNVERIFIED')}
    return report


def main():
    p=argparse.ArgumentParser(description=__doc__)
    p.add_argument('--coverage-root',required=True,type=Path)
    p.add_argument('--app',required=True)
    p.add_argument('--log',type=Path)
    p.add_argument('--output',type=Path)
    a=p.parse_args()
    report=validate(a.coverage_root,a.app,a.log)
    output=a.output or a.coverage_root/'coverage-audit.json'
    output.parent.mkdir(parents=True,exist_ok=True)
    output.write_text(json.dumps(report,indent=2,ensure_ascii=False)+'\n',encoding='utf-8')
    print('Coverage audit:',report['audit_status'],report['counts'])
    print('Report:',output)
    return 1 if report['audit_status']=='FAIL' else 0

if __name__=='__main__':
    raise SystemExit(main())

#!/usr/bin/env python3
"""Audit same-run Testception run.log + Selenium coverage log pairs.

Example:
python3 rq6_step_audit.py --out rq6-steps.csv \
  --pair petclinic experiments/RQ6-petclinic/2026.../run.log experiments/RQ6-petclinic/2026.../petclinic-full-three-coverage.log

This script NEVER infers an episode count from STEP_SKIPPED.
"""
from __future__ import annotations
import argparse
import csv
import re
import sys
from pathlib import Path


def extract_last(pattern: str, text: str):
    matches = list(re.finditer(pattern, text, re.M | re.I))
    return matches[-1] if matches else None


def audit(app: str, run_path: Path, selenium_path: Path) -> dict:
    if not run_path.is_file() or not selenium_path.is_file():
        raise FileNotFoundError(f"{app}: missing {run_path if not run_path.is_file() else selenium_path}")
    run = run_path.read_text(encoding='utf-8', errors='replace')
    cov = selenium_path.read_text(encoding='utf-8', errors='replace')
    app_in_run = extract_last(r'^Application\s*:\s*([\w-]+)\s*$', run)
    if app_in_run and app_in_run.group(1).lower() != app.lower():
        raise ValueError(f"{app}: run log declares {app_in_run.group(1)}, not {app}")
    gen = extract_last(r'^Generated Selenium4 tests:\s*(\d+)', run)
    summary = extract_last(r'TESTCEPTION_PROGRESS_COMPLETE\s*\|\s*observed_test_executions=(\d+)/(\d+)\s*\|\s*step_skipped=(\d+)', run)
    generated = int(gen.group(1)) if gen else None
    actual, expected, runner_skips = (map(int, summary.groups()) if summary else (None, None, None))
    counts = {'DANTE': {'step': 0, 'skip': 0, 'test_start': 0, 'test_end': 0},
              'MODERN_RAW': {'step': 0, 'skip': 0, 'test_start': 0, 'test_end': 0}}
    current = ''
    for line in cov.splitlines():
        # strip ANSI SGR (Maven colors) when present
        line = re.sub(r'\x1b\[[0-9;]*m', '', line).strip()
        if 'SELENIUM4_COVERAGE_STARTED' in line:
            m = re.search(r'\bmode=([A-Z_]+)', line)
            current = m.group(1) if m else ''
        if current not in counts:
            continue
        c = counts[current]
        if line.startswith('STEP:'):
            c['step'] += 1
        elif line.startswith('STEP_SKIPPED:'):
            c['skip'] += 1
        elif line.startswith('SELENIUM4_COVERAGE_TEST_START:'):
            c['test_start'] += 1
        elif line.startswith('SELENIUM4_COVERAGE_TEST_END:'):
            c['test_end'] += 1
    a, b = counts['DANTE'], counts['MODERN_RAW']
    total_steps = a['step'] + b['step']
    total_skips = a['skip'] + b['skip']
    total_ends = a['test_end'] + b['test_end']
    checks = []
    if generated is None or actual is None:
        checks.append('MISSING_RUN_SUMMARY')
    if actual != expected:
        checks.append('INCOMPLETE_RUN')
    if actual != total_ends:
        checks.append('TEST_COUNT_MISMATCH')
    if runner_skips != total_skips:
        checks.append('SKIP_COUNT_MISMATCH')
    if generated and (a['test_end'] != generated or b['test_end'] != generated):
        checks.append('GENERATED_COUNT_MISMATCH')
    if not a['test_end'] or not b['test_end'] or not total_steps:
        checks.append('MISSING_COVERAGE_PASS_OR_STEPS')
    if total_skips > total_steps:
        checks.append('INVALID_SKIP_GT_STEPS')
    return dict(
        application=app,
        generated_tests=generated if generated is not None else '',
        coverage_executions=f'{actual}/{expected}' if actual is not None else '',
        dante_attempted=a['step'], dante_skipped=a['skip'],
        modern_attempted=b['step'], modern_skipped=b['skip'],
        total_steps=total_steps, skipped_steps=total_skips,
        skip_rate_pct=f'{100*total_skips/total_steps:.2f}' if total_steps else '',
        non_skipped_steps=total_steps-total_skips if total_steps else '',
        validation='MATCHED' if not checks else ';'.join(checks),
        run_log=str(run_path), selenium_log=str(selenium_path),
    )


def main():
    ap = argparse.ArgumentParser(description=__doc__)
    ap.add_argument('--pair', nargs=3, metavar=('APP', 'RUN_LOG', 'SELENIUM_LOG'), action='append', required=True)
    ap.add_argument('--out', default='rq6-step-diagnostics.csv')
    args = ap.parse_args()
    rows = []
    for app, run, cov in args.pair:
        try:
            row = audit(app, Path(run), Path(cov))
        except (OSError, ValueError) as e:
            print(f'ERROR: {e}', file=sys.stderr)
            return 2
        rows.append(row)
        print(f"{app:12s} | {row['validation']:32s} | steps={row['total_steps']:6} | "
              f"skipped={row['skipped_steps']:6} | skip rate={row['skip_rate_pct']}%")
    dest=Path(args.out)
    dest.parent.mkdir(parents=True, exist_ok=True)
    with dest.open('w', encoding='utf-8', newline='') as f:
        writer=csv.DictWriter(f, fieldnames=list(rows[0]))
        writer.writeheader(); writer.writerows(rows)
    print(f'\nSaved: {dest}')
    if any(row['validation']!='MATCHED' for row in rows):
        print('WARNING: mismatched log pair(s) -> do NOT use reported skip rates in RQ6.', file=sys.stderr)
        return 3
    return 0

if __name__ == '__main__':
    raise SystemExit(main())

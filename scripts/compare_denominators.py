#!/usr/bin/env python3
"""Compare reported application-coverage denominators across two or more archived Testception manifests."""
import argparse
import json
from pathlib import Path


def main():
    ap=argparse.ArgumentParser(description=__doc__)
    ap.add_argument('manifests', nargs='+',type=Path)
    args=ap.parse_args()
    if len(args.manifests)<2:ap.error('Provide at least two manifest files')
    rows=[]
    for path in args.manifests:
        d=json.loads(path.read_text(encoding='utf-8'))
        cov=(d.get('coverage_validation') or {}).get('measurements',{}).get('modern_application',{})
        rows.append((d.get('app'),cov.get('metric'),cov.get('known'),cov.get('covered'),str(path)))
    print(f"{'App':<14}{'Metric':<50}{'Known':>9}{'Covered':>10}  Manifest")
    for row in rows:print(f'{str(row[0]):<14}{str(row[1]):<50}{str(row[2]):>9}{str(row[3]):>10}  {row[4]}')
    stable=len({(x[0],x[1],x[2]) for x in rows})==1 and rows[0][2] is not None
    print('Denominator comparison:', 'STABLE_FOR_PROVIDED_RUNS' if stable else 'DIFFERENT_OR_MISSING')
    print('Note: stability across supplied runs does not establish source-map attribution correctness.')
    return 0 if stable else 1

if __name__=='__main__':raise SystemExit(main())

#!/usr/bin/env bash
set -euo pipefail
RUN="${1:?Usage: ./diagnose-splittypie-profile.sh <run-directory>}"
[[ -d "$RUN" ]] || { echo "Directory not found: $RUN" >&2; exit 2; }
python3 - "$RUN" <<'PY'
from pathlib import Path
import csv,sys,re
p=Path(sys.argv[1])
print('PROFILE:',p.resolve())
for filename in ['selected-suite-count.txt','normal-coverage/modern-raw-run/test-results.csv','timeline-raw/test-results.csv']:
    f=p/filename
    if not f.exists():
        print(filename,': NOT FOUND')
    elif f.suffix=='.csv':
        with f.open(newline='',encoding='utf-8') as fp:
            rows=list(csv.DictReader(fp))
        print(filename,':',len(rows),'records')
        if rows: print('  status values:',sorted({str(row.get('status')) for row in rows}))
    else:
        print(filename,':',f.read_text().strip())
snaps=list((p/'timeline-raw').glob('raw-cdp-snapshot-*.json'))
print('Raw CDP snapshots:',len(snaps))
for filename in ['normal-coverage-console.log','normal-three-coverage.log','timeline-coverage-console.log']:
    f=p/filename
    if not f.exists():continue
    s=f.read_text(encoding='utf-8',errors='replace')
    matches=re.findall(r'(?im)^\s*(?:Sourcemap|Source\s*map(?:\s*URL)?)\s*:\s*\S+',s)
    print(filename,': sourcemap matches=',len(matches))
    for m in matches[-3:]:print(' ',m[:250])
    if 'timeline' in filename:
        lines=[x for x in s.splitlines() if re.search(r'(?i)\b(?:error|failure|failed|exception|killed|timeout|tests run|progress_complete|outofmemory)\b',x)]
        print('  suspicious lines (last 25):')
        for line in lines[-25:]: print('  ',line[:300])
PY

#!/usr/bin/env python3
"""Compare an exported Chrome DevTools Coverage JSON against Testception's raw-bundle-coverage.json.
IMPORTANT: use identical application content, reset, browser and capture window. Different sessions
or different starting states are NOT a numerical parity experiment.
"""
from __future__ import annotations
import argparse
import json
from pathlib import Path


def merge(intervals):
    arr=sorted((int(a),int(b)) for a,b in intervals if int(b)>int(a))
    out=[]
    for a,b in arr:
        if out and a <= out[-1][1]:out[-1][1]=max(out[-1][1],b)
        else:out.append([a,b])
    return out


def nbytes(intervals):
    return sum(b-a for a,b in merge(intervals))


def minus(a,b):
    x=merge(a);y=merge(b);ans=[]
    for start,end in x:
        cur=start
        for s,e in y:
            if e<=cur:continue
            if s>=end:break
            if s>cur:ans.append((cur,min(s,end)))
            cur=max(cur,e)
            if cur>=end:break
        if cur<end:ans.append((cur,end))
    return nbytes(ans)


def clean_url(url):return str(url).split('?',1)[0]


def load(path):
    return json.loads(Path(path).read_text(encoding='utf-8'))


def run(args):
    manual=load(args.devtools)
    auto=load(args.testception)
    if isinstance(manual,dict):manual=manual.get('result',manual.get('scripts',[]))
    if not isinstance(manual,list):raise SystemExit('DevTools export should be a JSON list of {url,text,ranges}')
    auto=auto.get('rawBundleCoverage',auto)
    manual_by={clean_url(i.get('url')):i for i in manual if isinstance(i,dict) and i.get('url')}
    auto_by={clean_url(i.get('url')):i for i in auto.get('scripts',[]) if isinstance(i,dict) and i.get('url')}
    if args.url_contains:
        manual_by={k:v for k,v in manual_by.items() if args.url_contains in k}
        auto_by={k:v for k,v in auto_by.items() if args.url_contains in k}
    names=sorted(set(manual_by)|set(auto_by))
    results=[]
    print(f"{'JS bundle':<38} {'DevTools %':>11} {'Testception %':>13} {'Delta pp':>9} {'Extra B':>10} {'Missing B':>11}")
    print('-'*105)
    for url in names:
        m=manual_by.get(url);a=auto_by.get(url)
        if m is None or a is None:
            results.append({'url':url,'status':'MISSING_IN_'+('DEVTOOLS' if m is None else 'TESTCEPTION')})
            print(url[-37:].ljust(38),results[-1]['status'])
            continue
        m_ranges=[(x['start'],x['end']) for x in m.get('ranges',[])]
        a_ranges=[(x['startOffset'],x['endOffset']) for x in a.get('coveredRanges',[])]
        # JS CDP offsets use UTF-16 code units; use the same for manual text length.
        m_known=len(str(m.get('text','')).encode('utf-16-le'))//2
        a_known=int(a.get('knownBytes',0))
        m_cov=nbytes(m_ranges);a_cov=nbytes(a_ranges)
        m_pct=100*m_cov/m_known if m_known else 0
        a_pct=100*a_cov/a_known if a_known else 0
        delta=a_pct-m_pct
        extra=minus(a_ranges,m_ranges)
        missing=minus(m_ranges,a_ranges)
        status='PASS' if m_known==a_known and extra==0 and missing==0 and abs(delta)<=args.tolerance_pp else 'MISMATCH'
        results.append({'url':url,'status':status,
                        'manual_known':m_known,'collector_known':a_known,
                        'manual_covered':m_cov,'collector_covered':a_cov,
                        'manual_percent':m_pct,'collector_percent':a_pct,
                        'delta_percentage_points':delta,
                        'collector_extra_bytes':extra,'collector_missing_bytes':missing})
        print(f'{url[-37:]:<38} {m_pct:>10.4f}% {a_pct:>12.4f}% {delta:>+9.4f} {extra:>10,d} {missing:>11,d}')
    status='PASS' if results and all(r['status']=='PASS' for r in results) else 'MISMATCH_OR_INCOMPLETE'
    report={'status':status,'tolerance_pp':args.tolerance_pp,'results':results,
            'warning':'Only constitutes parity evidence when the two exports represent the same script content and identical coverage capture window.'}
    if args.output:
        Path(args.output).write_text(json.dumps(report,indent=2)+'\n',encoding='utf-8')
    print('\nComparison:',status)
    return 0 if status=='PASS' else 1

if __name__=='__main__':
    p=argparse.ArgumentParser(description=__doc__)
    p.add_argument('devtools',type=Path)
    p.add_argument('testception',type=Path)
    p.add_argument('--url-contains',default='')
    p.add_argument('--tolerance-pp',type=float,default=0.01)
    p.add_argument('--output',type=Path)
    raise SystemExit(run(p.parse_args()))

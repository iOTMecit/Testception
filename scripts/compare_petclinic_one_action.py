#!/usr/bin/env python3
"""Independent generated-JS interval comparison between DevTools export and Testception suite CDP report."""
import argparse
import hashlib
import json
from pathlib import Path
from urllib.parse import urlsplit


def normalize(ranges):
    data = []
    for r in ranges:
        a = int(r.get('startOffset', r.get('start', -1)))
        b = int(r.get('endOffset', r.get('end', -1)))
        if 0 <= a < b:
            data.append((a, b))
    data.sort()
    out = []
    for a, b in data:
        if out and a <= out[-1][1]:
            out[-1] = (out[-1][0], max(out[-1][1], b))
        else:
            out.append((a, b))
    return out


def size(rs):
    return sum(b-a for a, b in rs)


def intersection(a, b):
    i = j = total = 0
    while i < len(a) and j < len(b):
        total += max(0, min(a[i][1], b[j][1]) - max(a[i][0], b[j][0]))
        if a[i][1] < b[j][1]: i += 1
        else: j += 1
    return total


def key(url):
    return url.split('?', 1)[0].split('#', 1)[0]


def js_url(u, host):
    p = urlsplit(u)
    return p.scheme in ('http','https') and p.netloc == host and p.path.endswith('.js')


def main():
    p = argparse.ArgumentParser()
    p.add_argument('devtools', type=Path)
    p.add_argument('collector', type=Path)
    p.add_argument('--output', type=Path)
    p.add_argument('--app-host', default='localhost:3000')
    args = p.parse_args()
    manual = json.loads(args.devtools.read_text(encoding='utf-8'))
    if isinstance(manual, dict):
        manual = manual.get('result', manual.get('scripts', []))
    auto = json.loads(args.collector.read_text(encoding='utf-8'))
    if isinstance(auto, dict) and 'rawBundleCoverage' in auto: auto = auto['rawBundleCoverage']
    if not isinstance(manual, list): raise SystemExit('DevTools format unexpected: expected JSON list')
    m_by = {}
    for obj in manual:
        if not isinstance(obj, dict) or not js_url(str(obj.get('url','')), args.app_host):continue
        k = key(obj['url'])
        if k in m_by and str(m_by[k].get('text','')) != str(obj.get('text','')):
            raise SystemExit('Same script URL with differing DevTools text: ' + k)
        if k in m_by:
            m_by[k]['ranges'] += obj.get('ranges', [])
        else:
            m_by[k] = {'text': obj.get('text',''), 'ranges': list(obj.get('ranges', []))}
    a_by = {}
    for obj in auto.get('scripts', []):
        if not js_url(str(obj.get('url','')), args.app_host):continue
        k = key(obj['url'])
        if k in a_by and a_by[k]['knownBytes'] != obj.get('knownBytes'):
            raise SystemExit('Same collector URL with inconsistent knownBytes: '+k)
        if k in a_by:
            a_by[k]['coveredRanges'] += obj.get('coveredRanges', [])
        else:
            a_by[k] = {'knownBytes': int(obj['knownBytes']), 'coveredRanges': list(obj.get('coveredRanges', []))}
    rows = []
    for url in sorted(set(m_by)|set(a_by)):
        m = m_by.get(url)
        a = a_by.get(url)
        if not a or not m:
            rows.append({'url':url,'status': 'MISSING_COLLECTOR' if not a else 'MISSING_DEVTOOLS'})
            continue
        mr = normalize(m['ranges']); ar = normalize(a['coveredRanges'])
        mc = size(mr); ac = size(ar); inter = intersection(mr,ar); union = mc + ac - inter
        mk = len(m['text'].encode('utf-16-le')) // 2
        ak = a['knownBytes']
        jac = inter/union if union else 1.0
        m_pct=100*mc/mk if mk else 0; a_pct=100*ac/ak if ak else 0
        status = ('DIFFERENT_SCRIPT_LENGTH' if mk != ak else
                  'CLOSE' if abs(m_pct-a_pct)<=1.0 and jac>=.95 else 'DIFFERENT_ACTION_OR_CAPTURE')
        rows.append({'url':url,'status':status,'devtools':{'known':mk,'covered':mc,'percent':round(m_pct,5)},
                     'selenium':{'known':ak,'covered':ac,'percent':round(a_pct,5)},
                     'delta_percentage_points':round(m_pct-a_pct,5),
                     'jaccard':round(jac,6),
                     'shared_covered_units':inter,
                     'devtools_only_covered_units':mc-inter,
                     'selenium_only_covered_units':ac-inter,
                     'devtools_source_sha256':hashlib.sha256(m['text'].encode('utf-8')).hexdigest()})
    total_m = sum(row.get('devtools',{}).get('covered',0) for row in rows)
    total_a = sum(row.get('selenium',{}).get('covered',0) for row in rows)
    known_m=sum(row.get('devtools',{}).get('known',0) for row in rows)
    known_a=sum(row.get('selenium',{}).get('known',0) for row in rows)
    report={'status':'COMPARISON_COMPLETE' if rows else 'NO_COMMON_LOCAL_JS',
            'note':'Independent browser executions: close agreement supports plausibility but does not prove exact equality of coverage windows.',
            'files':rows,'total_matched_scripts':len([r for r in rows if 'selenium' in r]),
            'sum_covered':{'devtools':total_m,'selenium':total_a},
            'sum_known':{'devtools':known_m,'selenium':known_a}}
    print('Petclinic one-action JS coverage: DevTools vs Selenium')
    for x in rows:
        if 'selenium' not in x:
            print(' ',x['url'],x['status']);continue
        print(' ',x['url'])
        print('  DevTools:  %.4f%% (%s/%s)'%(x['devtools']['percent'],x['devtools']['covered'],x['devtools']['known']))
        print('  Selenium:  %.4f%% (%s/%s)'%(x['selenium']['percent'],x['selenium']['covered'],x['selenium']['known']))
        print('  delta pp:  %+0.4f ; Jaccard: %.4f ; %s'%(x['delta_percentage_points'],x['jaccard'],x['status']))
    if args.output:
        args.output.parent.mkdir(parents=True,exist_ok=True)
        args.output.write_text(json.dumps(report,indent=2,ensure_ascii=False)+'\n',encoding='utf-8')
        print('Report:',args.output)
    return 0 if rows else 1

if __name__=='__main__':
    raise SystemExit(main())

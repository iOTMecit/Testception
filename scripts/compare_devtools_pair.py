#!/usr/bin/env python3
"""Merge two independently exported Chrome DevTools Coverage JSON files and
compare their script URL + interval union with Testception Selenium4 raw coverage.

IMPORTANT: This is a cross-run comparison. Coverage can differ when actions,
startup timing, session state, or application resources are not identical.
Never interpret PASS/MISMATCH alone as proof/disproof of collector correctness.
"""
import argparse
import hashlib
import json
from pathlib import Path


def normalized_url(url):
    return url.split('?', 1)[0].split('#', 1)[0]


def utf16_units(text):
    return len(text.encode('utf-16-le', 'surrogatepass')) // 2


def union(ranges):
    result = []
    for a, b in sorted((int(a), int(b)) for a, b in ranges if int(b) > int(a)):
        if result and a <= result[-1][1]:
            result[-1][1] = max(result[-1][1], b)
        else:
            result.append([a, b])
    return result


def length(ranges):
    return sum(b-a for a,b in union(ranges))


def subtract(a, b):
    aa, bb = union(a), union(b)
    output=[]
    for lo, hi in aa:
        cur=lo
        for s,e in bb:
            if e <= cur: continue
            if s >= hi: break
            if s > cur: output.append((cur, min(s,hi)))
            cur = max(cur, e)
            if cur >= hi: break
        if cur < hi: output.append((cur,hi))
    return length(output)


def load_manual(path, url_filter):
    data = json.loads(path.read_text(encoding='utf-8'))
    if isinstance(data, dict):
        data = data.get('result', data.get('scripts', data.get('coverage')))
    if not isinstance(data, list):
        raise ValueError(f'{path}: expected a DevTools Coverage export LIST')
    by_url={}
    for item in data:
        if not isinstance(item, dict) or not item.get('url'): continue
        key=normalized_url(str(item['url']))
        if url_filter not in key: continue
        source_text=item.get('text')
        if not isinstance(source_text, str):
            raise ValueError(f'{path}: missing script `text` for {key}')
        known=utf16_units(source_text)
        chunk=[]
        for r in item.get('ranges', []):
            start=int(r['start']); end=int(r['end'])
            if start < 0 or end > known or start > end:
                raise ValueError(f'{path}: invalid DevTools interval [{start},{end}) for {key}, source length {known}')
            chunk.append((start,end))
        old=by_url.get(key)
        if old is None:
            by_url[key]={'text':source_text,'ranges':union(chunk)}
        else:
            if old['text'] != source_text:
                raise ValueError(f'{path}: identical URL with DIFFERENT source contents: {key}. Cannot safely merge.')
            old['ranges']=union(old['ranges']+chunk)
    return by_url


def main():
    p=argparse.ArgumentParser(description=__doc__)
    p.add_argument('--test000', type=Path, required=True, help='DevTools Coverage JSON after replaying test000 manually')
    p.add_argument('--test004', type=Path, required=True, help='DevTools Coverage JSON after replaying test004 manually')
    p.add_argument('--suite', type=Path, required=True, help='Selenium modern-raw-run/suite-coverage.json from the VISIBLE test000+test004 run')
    p.add_argument('--url-contains', default='app.0.10.0.js')
    p.add_argument('--output', type=Path, required=True)
    args=p.parse_args()

    a=load_manual(args.test000,args.url_contains)
    b=load_manual(args.test004,args.url_contains)
    report=json.loads(args.suite.read_text(encoding='utf-8'))
    scripts={normalized_url(s['url']):s for s in report['scripts'] if args.url_contains in normalized_url(s['url'])}
    all_keys=sorted(set(a)|set(b)|set(scripts))
    if not all_keys:
        raise SystemExit('No script matched --url-contains. Check the DevTools export files.')
    out={'comparison_type':'manual DevTools two-session coverage UNION vs visible Selenium modern/raw suite',
         'warning':'Two different application executions and profiler capture windows may legitimately differ; exact parity requires matched code, steps, reset state, and capture timing.',
         'input_files':{'test000':str(args.test000),'test004':str(args.test004),'selenium_suite':str(args.suite)},
         'scripts':[]}
    for url in all_keys:
        x=a.get(url);y=b.get(url);s=scripts.get(url)
        if not (x and y and s):
            out['scripts'].append({'url':url,'status':'MISSING_SCRIPT','present':{'test000':bool(x),'test004':bool(y),'selenium':bool(s)}})
            continue
        if x['text'] != y['text']:
            out['scripts'].append({'url':url,'status':'DIFFERENT_SCRIPT_CONTENT','test000_sha256':hashlib.sha256(x['text'].encode('utf-8')).hexdigest(),'test004_sha256':hashlib.sha256(y['text'].encode('utf-8')).hexdigest()})
            continue
        known=utf16_units(x['text'])
        ranges_a=x['ranges'];ranges_b=y['ranges'];manual_union=union(ranges_a+ranges_b)
        auto_known=int(s['knownBytes']);auto_cov=int(s['coveredBytes'])
        auto_ranges=union((r['startOffset'],r['endOffset']) for r in s.get('coveredRanges',[]))
        manual_cov=length(manual_union)
        record={'url':url,'script_text_sha256':hashlib.sha256(x['text'].encode('utf-8')).hexdigest(),
                'status':'MATCH' if known==auto_known and manual_cov==auto_cov and not subtract(manual_union,auto_ranges) and not subtract(auto_ranges,manual_union) else 'DIFFERENT',
                'devtools_test000_covered':length(ranges_a),'devtools_test004_covered':length(ranges_b),
                'devtools_intersection':length(ranges_a)+length(ranges_b)-manual_cov,
                'devtools_test004_new_vs_test000':subtract(ranges_b,ranges_a),
                'devtools_test000_new_vs_test004':subtract(ranges_a,ranges_b),
                'devtools_union_covered':manual_cov,'devtools_known':known,
                'devtools_union_pct':round(100*manual_cov/known,6) if known else None,
                'selenium_suite_covered':auto_cov,'selenium_known':auto_known,
                'selenium_suite_pct':round(100*auto_cov/auto_known,6) if auto_known else None,
                'selenium_only_units':subtract(auto_ranges,manual_union),
                'devtools_only_units':subtract(manual_union,auto_ranges),
                'relative_difference_units':auto_cov-manual_cov}
        out['scripts'].append(record)
    out['status']='MATCH' if out['scripts'] and all(x['status']=='MATCH' for x in out['scripts']) else 'DIFFERENT_OR_INCOMPLETE'
    args.output.parent.mkdir(parents=True,exist_ok=True)
    args.output.write_text(json.dumps(out,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
    for x in out['scripts']:
        print('SCRIPT:',x['url'])
        if x['status']=='MISSING_SCRIPT':
            print('  ERROR: missing script in at least one export; check URL and reset:',x['present']);continue
        if x['status']=='DIFFERENT_SCRIPT_CONTENT':
            print('  ERROR: manual DevTools runs loaded different JS contents; comparison invalid.');continue
        print('  DevTools test000:',x['devtools_test000_covered'])
        print('  DevTools test004:',x['devtools_test004_covered'])
        print('  DevTools UNION  :',x['devtools_union_covered'],'/',x['devtools_known'],f"({x['devtools_union_pct']}%)")
        print('  Selenium UNION  :',x['selenium_suite_covered'],'/',x['selenium_known'],f"({x['selenium_suite_pct']}%)")
        print('  Selenium-only   :',x['selenium_only_units'],'DevTools-only:',x['devtools_only_units'])
        print('  RESULT:',x['status'])
    print('\nOverall:',out['status'])
    print('Report:',args.output)
    print('NOTE: manual vs Selenium differences may reflect skipped actions, timing, or startup/sessions, not necessarily collector defects.')
    return 0 if out['status']=='MATCH' else 1

if __name__=='__main__':
    raise SystemExit(main())

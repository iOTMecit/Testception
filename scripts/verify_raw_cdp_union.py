#!/usr/bin/env python3
"""Independently reconstruct modern/raw suite coverage from the SAME raw CDP snapshots.

This is byte-for-byte / interval equality evidence for range resolution and
cross-browser-session union. It is NOT proof of Chrome DevTools UI parity or
source-map correctness. No third-party dependencies.
"""
from __future__ import annotations
import argparse
import csv
import json
import re
from pathlib import Path


def merge(intervals):
    out = []
    for a, b in sorted((int(a), int(b)) for a, b in intervals if int(b) > int(a)):
        if out and a <= out[-1][1]:
            out[-1][1] = max(out[-1][1], b)
        else:
            out.append([a, b])
    return out


def count_bytes(ranges):
    return sum(b-a for a,b in merge(ranges))


def difference(a,b):
    a=merge(a);b=merge(b);out=[]
    for sa,ea in a:
        cursor=sa
        for sb,eb in b:
            if eb<=cursor:continue
            if sb>=ea:break
            if sb>cursor:out.append((cursor,min(sb,ea)))
            cursor=max(cursor,eb)
            if cursor>=ea:break
        if cursor<ea:out.append((cursor,ea))
    return merge(out)


def disjoint_v8_ranges(script):
    """Independent Python endpoint-sweep reference for nested V8 ScriptCoverage.

    Function ranges are flattened as Chrome DevTools/Puppeteer does. When an
    invalid/non-nested range appears, report failure rather than claiming proof.
    """
    points=[];known=[]
    for fn in script.get('functions', []):
        for r in fn.get('ranges', []):
            start,end,count=(int(r[k]) for k in ('startOffset','endOffset','count'))
            if end<=start:continue
            length=end-start
            known.append((start,end))
            # end before start at same offset; longer starts first, shorter ends first
            points.append((start,1,-length,start,end,count))
            points.append((end,0,length,start,end,count))
    points.sort()
    stack=[];last=0;covered=[]
    improperly_nested=0
    for offset,typ,_,start,end,count in points:
        if stack and last<offset and stack[-1][2]>0:
            covered.append((last,offset))
        last=offset
        if typ==1:
            stack.append((start,end,count))
        else:
            if not stack or stack[-1][:2]!=(start,end):
                improperly_nested+=1
                # Recover deterministically, but do NOT consider parity validated.
                for i in range(len(stack)-1,-1,-1):
                    if stack[i][:2]==(start,end):
                        del stack[i];break
            else:
                stack.pop()
    return {'known':merge(known),'covered':merge(covered),'invalid_nesting_events':improperly_nested}


def snapshot_ranges(p):
    doc=json.loads(p.read_text(encoding='utf-8'))
    ans={}
    for script in doc.get('scripts',[]):
        url=script.get('url')
        if not url:continue
        r=disjoint_v8_ranges(script)
        entry=ans.setdefault(url,{'known':[],'covered':[],'invalid_nesting_events':0})
        entry['known']=merge(entry['known']+r['known'])
        entry['covered']=merge(entry['covered']+r['covered'])
        entry['invalid_nesting_events']+=r['invalid_nesting_events']
    return ans


def main():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--modern-dir',type=Path,required=True)
    parser.add_argument('--output',type=Path,required=True)
    parser.add_argument('--log',type=Path)
    args=parser.parse_args()
    base=args.modern_dir
    suitepath=base/'suite-coverage.json'
    testpath=base/'test-results.csv'
    snaps=sorted(base.glob('raw-cdp-snapshot-*.json'))
    report={'status':'UNVERIFIED','method':'independent_raw_v8_snapshot_reconstruction',
            'checks':[], 'limitations':['Same-CDP-payload independent interval calculation, NOT Chrome DevTools UI export equivalence.',
                                      'Does not independently check source-map attribution.',
                                      'Browser-session count inferred from runner recycle log; session IDs are not present in raw snapshot files.']}
    def check(name,good,detail):
        report['checks'].append({'check':name,'status':'PASS' if good else 'FAIL','detail':detail})
    if not suitepath.exists() or not testpath.exists() or not snaps:
        report['missing']=[str(p) for p in [suitepath,testpath] if not p.exists()]
        if not snaps:report['missing'].append('raw-cdp-snapshot-*.json')
        args.output.parent.mkdir(parents=True,exist_ok=True)
        args.output.write_text(json.dumps(report,indent=2)+'\n')
        print('UNVERIFIED: required raw snapshot(s) or reports are missing.')
        return 2
    with testpath.open(newline='',encoding='utf-8') as f:
        tests=list(csv.DictReader(f))
    check('at_least_two_tests',len(tests)>=2,{'tests':len(tests)})
    check('two_snapshots_per_test',len(snaps)==len(tests)*2,
          {'snapshots':len(snaps),'tests':len(tests),'expected':2*len(tests)})
    indices=[]
    for p in snaps:
        m=re.search(r'(\d+)\.json$',p.name)
        if m:indices.append(int(m.group(1)))
    check('continuous_snapshot_sequence',indices==list(range(len(snaps))),indices)
    if len(snaps)!=len(tests)*2 or indices!=list(range(len(snaps))):
        report['status']='UNVERIFIED'
        args.output.parent.mkdir(parents=True,exist_ok=True)
        args.output.write_text(json.dumps(report,indent=2)+'\n')
        print('UNVERIFIED: cannot safely map start/end snapshots to tests.')
        return 2

    all_known={};all_covered={};details=[];invalid_nesting=0
    for index,row in enumerate(tests):
        before=snapshot_ranges(snaps[2*index])
        after=snapshot_ranges(snaps[2*index+1])
        for url,obj in before.items():
            all_known[url]=merge(all_known.get(url,[])+obj['known'])
            invalid_nesting+=obj['invalid_nesting_events']
        for url,obj in after.items():
            all_known[url]=merge(all_known.get(url,[])+obj['known'])
            invalid_nesting+=obj['invalid_nesting_events']
            if row.get('status')=='PASSED':
                all_covered[url]=merge(all_covered.get(url,[])+obj['covered'])
        details.append({'test':row.get('test_name'),'status':row.get('status'),
                        'baseline_file':snaps[2*index].name,
                        'end_file':snaps[2*index+1].name,
                        'end_raw_covered_bytes':sum(count_bytes(x['covered']) for x in after.values()),
                        'baseline_covered_excluded':True})
    report['test_snapshots']=details
    check('properly_nested_v8_ranges',invalid_nesting==0,{'unexpected_end_events':invalid_nesting})
    expected=json.loads(suitepath.read_text(encoding='utf-8'))
    per_script=[]
    expected_urls={x['url'] for x in expected.get('scripts',[])}
    actual_urls=set(all_known)|set(all_covered)
    check('script_url_set',expected_urls==actual_urls,
          {'report_urls':sorted(expected_urls),'raw_snapshot_urls':sorted(actual_urls)})
    for script in expected.get('scripts',[]):
        url=script['url']
        k=merge((r['startOffset'],r['endOffset']) for r in script.get('knownRanges',[]))
        c=merge((r['startOffset'],r['endOffset']) for r in script.get('coveredRanges',[]))
        rk=all_known.get(url,[]);rc=all_covered.get(url,[])
        diff_known=count_bytes(difference(k,rk))+count_bytes(difference(rk,k))
        diff_covered=count_bytes(difference(c,rc))+count_bytes(difference(rc,c))
        per_script.append({'url':url,'expected_known_bytes':int(script['knownBytes']),
                           'independent_known_bytes':count_bytes(rk),
                           'expected_covered_bytes':int(script['coveredBytes']),
                           'independent_covered_bytes':count_bytes(rc),
                           'known_range_symmetric_difference_bytes':diff_known,
                           'covered_range_symmetric_difference_bytes':diff_covered,
                           'pass':diff_known==0 and diff_covered==0 and
                           int(script['knownBytes'])==count_bytes(rk) and int(script['coveredBytes'])==count_bytes(rc)})
    report['per_script']=per_script
    check('suite_raw_range_union_exact',bool(per_script) and all(x['pass'] for x in per_script),
          {'script_count':len(per_script),'mismatching_scripts':sum(not x['pass'] for x in per_script)})
    known=sum(count_bytes(r) for r in all_known.values()); covered=sum(count_bytes(r) for r in all_covered.values())
    check('suite_raw_byte_totals',known==int(expected.get('knownBytes',-1)) and covered==int(expected.get('coveredBytes',-1)),
          {'expected_known':expected.get('knownBytes'),'computed_known':known,
           'expected_covered':expected.get('coveredBytes'),'computed_covered':covered})
    if args.log and args.log.exists():
        log=args.log.read_text(encoding='utf-8',errors='replace')
        rebound=len(re.findall('SELENIUM4_COVERAGE_REBOUND_TO_NEW_DRIVER',log))
        report['browser_rebind_evidence']={'log_mentions_across_two_passes':rebound,
                                          'note':'One or more rebinding events support browser recycling but do not prove script content identity.'}
    report['status']='PASS' if report['checks'] and all(x['status']=='PASS' for x in report['checks']) else 'FAIL'
    args.output.parent.mkdir(parents=True,exist_ok=True)
    args.output.write_text(json.dumps(report,indent=2)+'\n',encoding='utf-8')
    print('CDP raw snapshot parity: '+report['status'])
    for x in report['checks']:
        print(f"  {x['status']:4} {x['check']} — {x['detail']}")
    print('Report:',args.output)
    return 0 if report['status']=='PASS' else 1

if __name__=='__main__':raise SystemExit(main())

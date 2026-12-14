#!/usr/bin/env python3
"""Independent, stdlib-only Source Map v3 => CDP ranges => app-owned original-line audit.
Does NOT import Testception's coverage_postprocessor.py.
A matching result is a differential parser/attribution check, not proof of source-map correctness.
"""
import argparse
import bisect
import collections
import hashlib
import json
import random
import re
import sys
from pathlib import Path

BASE64 = 'ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/'
DIGITS = {c:i for i,c in enumerate(BASE64)}

def signed_varints(encoded):
    number=0; shift=0; values=[]
    for ch in encoded:
        if ch not in DIGITS: raise ValueError('Invalid VLQ char '+repr(ch))
        d=DIGITS[ch]; number|=(d&31)<<shift
        if d&32: shift+=5
        else:
            values.append(-(number>>1) if number&1 else number>>1)
            number=0;shift=0
    if shift: raise ValueError('Truncated VLQ')
    return values

def decode_source_map(m):
    """Return indexed by generated line: [(generated_column, source_id or None, source_line or None)]."""
    out=[]; prev_src=prev_line=prev_col=0
    for code_line in m['mappings'].split(';'):
        prev_generated=0;entries=[]
        for code_seg in code_line.split(','):
            if not code_seg:continue
            v=signed_varints(code_seg)
            if len(v) not in (1,4,5): raise ValueError('Unexpected VLQ mapping arity')
            prev_generated+=v[0]
            if len(v)==1:entries.append((prev_generated,None,None));continue
            prev_src+=v[1];prev_line+=v[2];prev_col+=v[3]
            entries.append((prev_generated,prev_src,prev_line))
        out.append(entries)
    return out

def union(pairs):
    out=[]
    for a,b in sorted((int(a),int(b)) for a,b in pairs if int(b)>int(a)):
        if out and a<=out[-1][1]:out[-1][1]=max(out[-1][1],b)
        else:out.append([a,b])
    return out

def prefix_intersects(ranges, start, end):
    if not ranges or start>=end:return False
    # ranges ordered and disjoint, end bounds strictly increasing
    idx=bisect.bisect_right([r[1] for r in ranges],start)
    return idx<len(ranges) and ranges[idx][0]<end

def hit(ranges, ends, start,end):
    if not ranges or start>=end:return False
    idx=bisect.bisect_right(ends,start)
    return idx<len(ranges) and ranges[idx][0]<end

def src_path(source, source_root):
    s=(source or '').replace('\\','/')
    root=(source_root or '').replace('\\','/')
    if s.startswith('webpack:///'):s=s[11:]
    elif s.startswith('webpack://'):s=s[10:]
    while s.startswith('./'):s=s[2:]
    if root and not re.match(r'^[A-Za-z]+://',s):s=root.rstrip('/')+'/'+s.lstrip('/')
    return s

def run(script, sourcemap, suite, expected, include, exclude, out):
    src=Path(script).read_bytes().decode('utf-8')
    map_data=json.loads(Path(sourcemap).read_text(encoding='utf-8'))
    cov=json.loads(Path(suite).read_text(encoding='utf-8'))
    report=json.loads(Path(expected).read_text(encoding='utf-8'))
    if report.get('modernApplicationCoverage'):
        report=report['modernApplicationCoverage']
    main_url=report.get('scriptUrl')
    candidates=[x for x in cov['scripts'] if x.get('url')==main_url]
    if len(candidates)!=1:raise ValueError(f'Exactly one suite script required for {main_url}, found {len(candidates)}')
    main=candidates[0]
    known=union((x['startOffset'],x['endOffset']) for x in main.get('knownRanges',[]))
    covered=union((x['startOffset'],x['endOffset']) for x in main.get('coveredRanges',[]))
    k_ends=[r[1] for r in known]; c_ends=[r[1] for r in covered]
    lines=src.splitlines(keepends=True)
    offsets=[];cursor=0
    for line in lines:
        offsets.append((cursor,cursor+len(line.rstrip('\r\n'))))
        cursor+=len(line)
    raw_map=decode_source_map(map_data)
    sources=[src_path(x,map_data.get('sourceRoot')) for x in map_data.get('sources',[])]
    include_re=re.compile(include,re.I);exclude_re=re.compile(exclude,re.I)
    known_lines=collections.defaultdict(set);cov_lines=collections.defaultdict(set)
    total_segments=mapped_segments=0
    for line_no,segments in enumerate(raw_map):
        if line_no>=len(offsets):continue
        line_start,line_end=offsets[line_no]
        for j,(col,src_id,orig_line) in enumerate(segments):
            total_segments+=1
            if src_id is None or src_id<0 or src_id>=len(sources):continue
            s=sources[src_id]
            if not include_re.search(s) or exclude_re.search(s):continue
            start=min(line_end,line_start+col)
            end=min(line_end,line_start+(segments[j+1][0] if j+1<len(segments) else line_end-line_start))
            if start>=end:continue
            mapped_segments+=1
            if hit(known,k_ends,start,end):known_lines[s].add(orig_line+1)
            if hit(covered,c_ends,start,end):cov_lines[s].add(orig_line+1)
    file_data=[]
    for s in sorted(known_lines):
        k=known_lines[s];c=cov_lines[s]&k
        file_data.append({'source':s,'mappedLines':len(k),'coveredLines':len(c)})
    actual={'mappedSourceFiles':len(file_data),'mappedLines':sum(f['mappedLines'] for f in file_data),'coveredLines':sum(f['coveredLines'] for f in file_data)}
    want={k:int(report.get(k,0)) for k in actual}
    match=actual==want
    content_by_source={s:((map_data.get('sourcesContent') or [])[i] if i<len(map_data.get('sourcesContent') or []) else None) for i,s in enumerate(sources)}
    samples=[]
    all_items=[]
    for s,lineset in known_lines.items():
        for l in lineset:
            all_items.append((s,l,l in cov_lines[s]))
    random.Random(42).shuffle(all_items)
    for s,l,covered_bool in all_items:
        if sum(x['covered'] == covered_bool for x in samples)>=8:continue
        cont=content_by_source.get(s)
        text=''
        if cont:
            orig=cont.splitlines()
            if 0<l<=len(orig):text=orig[l-1][:180]
        samples.append({'source':s,'original_line':l,'covered':covered_bool,'source_text':text})
        if len(samples)>=16:break
    cp=len(src);u16=len(src.encode('utf-16-le'))//2
    result={'status':'PASS' if match else 'MISMATCH','method':'independent stdlib VLQ decoder + bisect interval attribution',
            'source_js_sha256':hashlib.sha256(src.encode('utf-8')).hexdigest(),
            'source_map_sha256':hashlib.sha256(Path(sourcemap).read_bytes()).hexdigest(),
            'script_url':main_url,'source_map_version':map_data.get('version'),
            'script_codepoints':cp,'script_utf16_units':u16,
            'utf16_offset_warning':u16!=cp,
            'mapped_generated_segments':mapped_segments,'parsed_generated_segments':total_segments,
            'expected':want,'independently_computed':actual,
            'files_mismatch':[], 'samples':samples,
            'limitation':'Checks attribution against supplied source map; does not validate that the map accurately represents original source and does not validate runtime behavior.'}
    ef={x['source']:x for x in report.get('files',[])}
    ff={x['source']:x for x in file_data}
    result['files_mismatch']=[{'source':s,'independent':ff.get(s),'collector':ef.get(s)} for s in sorted(set(ef)|set(ff)) if ff.get(s)!= {k:ef.get(s,{}).get(k) for k in ['source','mappedLines','coveredLines']}]
    if result['files_mismatch']: result['status']='MISMATCH'
    Path(out).parent.mkdir(parents=True,exist_ok=True)
    Path(out).write_text(json.dumps(result,indent=2,ensure_ascii=False)+'\n',encoding='utf-8')
    print('Independent source-map audit:',result['status'])
    print('Expected  ',want)
    print('Calculated',actual)
    print('Source map and JS saved hashes in',out)
    if u16!=cp:print('WARNING: non-ASCII script: Python offsets and CDP UTF16 offsets may differ')
    return 0 if result['status']=='PASS' else 1

if __name__=='__main__':
    p=argparse.ArgumentParser(description=__doc__)
    p.add_argument('--script',required=True);p.add_argument('--map',required=True)
    p.add_argument('--suite',required=True);p.add_argument('--report',required=True)
    p.add_argument('--include',default=r'(?:^|/)app/')
    p.add_argument('--exclude',default=r'(?:^|/)(?:node_modules|vendor|webpack)(?:/|$)')
    p.add_argument('--output',required=True)
    a=p.parse_args()
    raise SystemExit(run(a.script,a.map,a.suite,a.report,a.include,a.exclude,a.output))

#!/usr/bin/env python3
"""Inspect matching DANTE profile, JS offset preservation, ALC and independent audit.
Prints a report; exits nonzero if verification expectations are not satisfied.
"""
import json,hashlib,argparse,sys
from pathlib import Path

def data(p):return json.loads(p.read_bytes().decode('utf-8'))

def main():
    p=argparse.ArgumentParser();p.add_argument('pilot',type=Path);a=p.parse_args()
    root=a.pilot.resolve();orig=root/'coverage-data/retroboard/cdp-validation'
    new=root/'matched-profile-validation'
    raw=new/'assets/app.0.10.0.js'
    checks=[]
    def check(name,ok,info):
        checks.append((name,bool(ok),str(info)))
        print(('PASS' if ok else 'FAIL'),name,'—',info)
    if not (new/'modern-application-coverage.json').is_file():
        sys.exit('Missing reprocessed coverage: run reprocess-retroboard-two-test.sh first')
    orig_alc=data(orig/'modern-application-coverage.json')
    new_alc=data(new/'modern-application-coverage.json')
    dante=data(new/'dante-compatible-coverage.json')
    raw_suite=data(orig/'modern-raw-run/suite-coverage.json')
    aud=data(new/'independent-sourcemap-audit.json')
    text=raw.read_bytes().decode('utf-8')
    scripts=[s for s in raw_suite['scripts'] if s['url']==new_alc['scriptUrl']]
    check('source_script_unique',len(scripts)==1,len(scripts))
    known=scripts[0]['knownBytes'] if scripts else None
    check('CDP_source_character_offsets',len(text)==known,f'file_codepoints={len(text)} CDP_known={known} CRLF={text.count(chr(13)+chr(10))}')
    check('same_ALC_as_original_pilot',
          (new_alc['coveredLines'],new_alc['mappedLines'])==(orig_alc['coveredLines'],orig_alc['mappedLines']),
          f"before={orig_alc['coveredLines']}/{orig_alc['mappedLines']} after={new_alc['coveredLines']}/{new_alc['mappedLines']}")
    check('ALC_2235_of_2385',new_alc['coveredLines']==2235 and new_alc['mappedLines']==2385,
          f"{new_alc['coveredLines']}/{new_alc['mappedLines']}")
    check('DANTE_matched_116915',dante['totalCoverageUnits']==116915,
          f"{dante['coveredCoverageUnits']}/{dante['totalCoverageUnits']} ({dante['coveragePercent']}%)")
    check('independent_audit_pass',aud['status']=='PASS' and aud['independently_computed']['coveredLines']==2235,
          f"status={aud['status']}, computed={aud['independently_computed']}")
    expected_hash=hashlib.sha256(raw.read_bytes()).hexdigest()
    check('independent_audit_exact_source_bytes',aud['source_js_sha256']==expected_hash,
          f"bundle={expected_hash[:16]} audit={aud['source_js_sha256'][:16]}")
    check('no_unexpected_crlf_loss_in_audit',aud['script_codepoints']==len(text),
          f"audited={aud['script_codepoints']} actual={len(text)}")
    print('\nSUMMARY:',sum(x[1] for x in checks),'PASS /',len(checks),'checks')
    return 0 if all(x[1] for x in checks) else 1
if __name__=='__main__':sys.exit(main())

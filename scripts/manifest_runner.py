#!/usr/bin/env python3
"""Wrap Testception run in an immutable, hashed, auditable experiment directory."""
from __future__ import annotations
import argparse
import datetime as dt
import hashlib
import json
import os
import platform
import re
import shutil
import subprocess
import sys
import tarfile
import urllib.request
from urllib.parse import urlparse
from pathlib import Path
from coverage_audit import validate

HERE=Path(__file__).resolve().parent
MODEL_ENV_KEYS=('TESTCEPTION_LLM_MODEL','TESTCEPTION_HISTORY_MODE','TESTCEPTION_TEMPERATURE',
    'TESTCEPTION_CRAWL_MINUTES','TESTCEPTION_WAIT_SCALE','TESTCEPTION_BROWSER_RECYCLE_EVERY',
    'TESTCEPTION_POSTPROCESS','TESTCEPTION_MAX_DEPTH','TESTCEPTION_STATE_ITERATIONS',
    'TESTCEPTION_APP_URL','TESTCEPTION_SOURCEMAP_URL','TESTCEPTION_MAIN_SCRIPT_REGEX',
    'TESTCEPTION_APP_SOURCE_INCLUDE_REGEX','TESTCEPTION_APP_SOURCE_EXCLUDE_REGEX',
    'TESTCEPTION_COVERAGE_INCLUDE_REGEX','TESTCEPTION_DANTE_SRC_CODE_FOLDER',
    'TESTCEPTION_DANTE_EMPTY_EXCLUSION_BEHAVIOR','TESTCEPTION_ENABLE_DOM_FALLBACK',
    'TESTCEPTION_ENABLE_GRAPH_GAP')


def now():
    return dt.datetime.now(dt.timezone.utc).isoformat()


def sha(path):
    h=hashlib.sha256()
    with path.open('rb') as f:
        for block in iter(lambda: f.read(1024*1024),b''):
            h.update(block)
    return h.hexdigest()


def call(argv,cwd=None):
    try:
        p=subprocess.run(argv,cwd=cwd,stdout=subprocess.PIPE,stderr=subprocess.STDOUT,
                         text=True,timeout=15,check=False)
        return p.stdout.strip() if p.returncode==0 else None
    except (OSError,subprocess.TimeoutExpired):
        return None


def git_info(path):
    if call(['git','rev-parse','--is-inside-work-tree'],cwd=path) != 'true':
        return {'available':False}
    return {'available':True,'commit':call(['git','rev-parse','HEAD'],cwd=path),
            'branch':call(['git','branch','--show-current'],cwd=path),
            'dirty':call(['git','status','--porcelain','--untracked-files=no'],cwd=path) not in (None,''),
            'tracked_changes':(call(['git','status','--porcelain','--untracked-files=no'],cwd=path) or '').splitlines()[:250]}


def docker_images():
    out=call(['docker','ps','-a','--format','{{json .}}'])
    if out is None: return {'available':False}
    containers=[]
    for line in out.splitlines():
        try:
            obj=json.loads(line)
            item={k:obj.get(k) for k in ('ID','Names','Image','Status')}
            cid=item.get('ID')
            if cid:
                item['docker_image_id']=call(['docker','inspect','--format','{{.Image}}',cid])
                if item.get('Image'):
                    digests=call(['docker','image','inspect','--format','{{json .RepoDigests}}',item['Image']])
                    try: item['repo_digests']=json.loads(digests) if digests else []
                    except json.JSONDecodeError: item['repo_digests']=[]
            containers.append(item)
        except json.JSONDecodeError: pass
    return {'available':True,'containers':containers}


def files_to_snapshot(root,app):
    dirs = root/'dante'/'applications'/app
    suite=dirs/f'testsuite-{app}-selenium4'
    legacy=dirs/f'testsuite-{app}'
    return [
        root/'run-testception.sh',
        root/'scripts'/'prepare-selenium4-suite.py',
        root/'Testception'/'rlm_project'/'mentor_orchestrator.py',
        root/'Testception'/'rlm_project'/'worker_agent.py',
        root/'Testception'/'rlm_project'/'dante_suite_generator.py',
        suite/'scripts'/'run-three-coverage.sh',
        suite/'scripts'/'reset-testception-app.sh',
        root/'dante'/'src'/'main'/'java'/'com'/'dante'/'subjects'/'config'/f'{app.capitalize()}Config.java',
        suite/'scripts'/'coverage_postprocessor.py',
        suite/'src'/'test'/'java'/'coverage'/'Selenium4JsCoverage.java',
        suite/'src'/'test'/'java'/'tests'/'GeneratedTestSuiteFiredTest.java',
        legacy/'src'/'main'/'resources'/'app.properties',
        legacy/'src'/'main'/'java'/'tests'/'GeneratedTestSuiteFired.java',
        legacy/'src'/'main'/'java'/'tests'/'GeneratedTestSuiteChecked.java',
    ]


def collect_file_manifest(root,app,out):
    artifacts=[]
    for path in files_to_snapshot(root,app):
        if not path.is_file(): continue
        try:
            rel=path.relative_to(root)
            record={'path':str(rel),'sha256':sha(path),'size_bytes':path.stat().st_size}
            artifacts.append(record)
            if path.stat().st_size < 24*1024*1024:
                dest=out/'snapshots'/rel
                dest.parent.mkdir(parents=True,exist_ok=True)
                shutil.copy2(path,dest)
        except (PermissionError,OSError) as exc:
            artifacts.append({'path':str(path),'error':str(exc)})
    return artifacts


def archive_crawl(root,app,out):
    crawl=root/'dante'/'applications'/app/'localhost'/'crawl-with-inputs'
    source=crawl/'result.json'
    if not source.is_file(): return {'available':False,'expected_location':str(source.relative_to(root))}
    record={'available':True,'result_json_sha256':sha(source),
            'result_json_size_bytes':source.stat().st_size,'dom_count':len(list((crawl/'doms').glob('*.html')))}
    dest=out/'crawl-artifacts.tar.gz'
    with tarfile.open(dest,'w:gz') as tar:
        tar.add(source,arcname='crawl-with-inputs/result.json')
        if (crawl/'doms').is_dir(): tar.add(crawl/'doms',arcname='crawl-with-inputs/doms')
    record['archive']=dest.name
    record['archive_sha256']=sha(dest)
    return record


def parse_log(logfile):
    text=logfile.read_text(encoding='utf-8',errors='replace')
    data={}
    keys={
        'llm_model':r'(?m)^LLM model\s*:\s*(.+?)\s*$',
        'source_map_url':r'(?m)^Sourcemap\s*:\s*(.+?)\s*$',
        'reset_command_reported':r'(?m)^Reset\s*:\s*(.+?)\s*$',
        'headless':r'(?m)^Headless\s*:\s*(.+?)\s*$',
        'coverage_mode':r'(?m)^Coverage mode\s*:\s*(.+?)\s*$',
        'generated_tests':r'(?m)^Generated Selenium4 tests:\s*(\d+)',
        'dante_compatible_pct':r'(?m)^DANTE-compatible\s*:\s*([\d.]+)%',
        'modern_application_pct':r'(?m)^Modern application\s*:\s*([\d.]+)%',
        'raw_bundle_pct':r'(?m)^Raw bundle\s*:\s*([\d.]+)%',
    }
    for key,regex in keys.items():
        matches=re.findall(regex,text)
        if matches:
            val=matches[-1]
            if key=='reset_command_reported':
                # Runner can log a reset command containing credentials: never publish it.
                data['reset_command_recorded']=True
                data['reset_command_sha256']=hashlib.sha256(val.encode()).hexdigest()
            else:data[key]=val
    p=re.findall(r'TESTCEPTION_PROGRESS_COMPLETE\s*\|\s*observed_test_executions=(\d+)/(\d+)\s*\|\s*step_skipped=(\d+)',text)
    if p:
        data.update({'executions_observed':int(p[-1][0]), 'executions_expected':int(p[-1][1]),
                     'steps_skipped':int(p[-1][2])})
    return data



def archive_source_assets(out, coverage_root, log_summary):
    """Best-effort post-run snapshot; not evidence of exact in-test bytes."""
    result = {'captured_at': 'post_run', 'assets': []}
    urls = []
    sm = (log_summary or {}).get('source_map_url')
    if sm: urls.append(('source_map', sm, 'source-map.json'))
    app_report = coverage_root / 'modern-application-coverage.json'
    if app_report.is_file():
        try:
            source_url = json.loads(app_report.read_text(encoding='utf-8')).get('scriptUrl')
            if source_url: urls.append(('bundle', source_url, 'application-bundle.js'))
        except (OSError, json.JSONDecodeError): pass
    for typ,url,name in urls:
        record = {'kind':typ,'url':url}
        parsed = urlparse(url)
        if parsed.scheme not in ('http','https') or parsed.hostname not in ('localhost','127.0.0.1','::1'):
            record['error']='Only local HTTP resources are eligible for capture'
            result['assets'].append(record)
            continue
        dest = out / 'source-assets' / name
        try:
            req = urllib.request.Request(url, headers={'User-Agent':'Testception-Manifest/2.0'})
            with urllib.request.urlopen(req, timeout=12) as r:
                if r.status != 200: raise ValueError(f'HTTP {r.status}')
                raw = r.read(40*1024*1024+1)
            if len(raw) > 40*1024*1024: raise ValueError('Asset exceeds 40 MiB cap')
            dest.parent.mkdir(parents=True,exist_ok=True)
            dest.write_bytes(raw)
            record.update({'file':str(dest.relative_to(out)), 'sha256':sha(dest),'size_bytes':len(raw)})
        except Exception as exc:
            record['error']=str(exc)
        result['assets'].append(record)
    return result

def run(args):
    root=args.root.resolve()
    runner=root/'run-testception.sh'
    if not runner.is_file():
        raise SystemExit(f'Missing {runner}. Run from Testception-github or specify --root.')
    stamp=dt.datetime.now(dt.timezone.utc).strftime('%Y%m%dT%H%M%SZ')
    mode='coverage' if args.coverage else 'full'
    parent=root/'experiments'/'validation'
    out=parent/f'{stamp}-{args.app}-{mode}'
    count=1
    while out.exists():
        out=parent/f'{stamp}-{args.app}-{mode}-{count}';count+=1
    out.mkdir(parents=True)
    cmd=['bash',str(runner),args.app, '--coverage' if args.coverage else '--full']
    if args.reuse_crawl:cmd.append('--reuse-crawl')
    cmd.append('--headed' if args.headed else '--headless')
    if args.fast:cmd.append('--fast')
    initial_crawl=root/'dante'/'applications'/args.app/'localhost'/'crawl-with-inputs'/'result.json'
    crawl_sha_before=sha(initial_crawl) if initial_crawl.is_file() else None
    meta={'schema_version':'1.0','experiment_id':out.name,'app':args.app,'started_utc':now(),
          'status':'STARTED','command':cmd[1:], 'root':str(root),
          'mode':mode,'reuse_crawl':bool(args.reuse_crawl),
          'host':{'os':platform.platform(),'python':sys.version.split()[0],
                  'java':call(['java','-version']), 'maven':call(['mvn','-version']),
                  'browser':call(['google-chrome','--version']) or call(['chromium','--version']),
                  'docker_server':call(['docker','version','--format','{{.Server.Version}}'])},
          'git':git_info(root), 'crawl_sha256_before_run':crawl_sha_before,
          'application_revision_declared':os.environ.get('TESTCEPTION_APP_REVISION'),
          'environment':{k:os.environ[k] for k in MODEL_ENV_KEYS if k in os.environ},
          'application_containers_before':docker_images()}
    meta['source_files_before']=collect_file_manifest(root,args.app,out/'before')
    (out/'manifest.json').write_text(json.dumps(meta,indent=2,ensure_ascii=False)+'\n',encoding='utf-8')
    code=127
    logfile=out/'run.log'
    print('Evidence directory:',out,flush=True)
    print('Command:',' '.join(cmd),flush=True)
    try:
        with logfile.open('w',encoding='utf-8') as sink:
            p=subprocess.Popen(cmd,cwd=root,stdout=subprocess.PIPE,stderr=subprocess.STDOUT,
                               text=True,bufsize=1,errors='replace')
            for line in p.stdout:
                sink.write(line)
                sink.flush()
                sys.stdout.write(line)
                sys.stdout.flush()
            code=p.wait()
    except (KeyboardInterrupt,BaseException) as exc:
        meta['runner_error']=str(exc)
        if 'p' in locals() and p.poll() is None:
            p.terminate()
            try:p.wait(timeout=10)
            except subprocess.TimeoutExpired: p.kill()
    finally:
        meta['ended_utc']=now()
        meta['runner_return_code']=code
        meta['status']='COMPLETED' if code==0 else 'RUN_FAILED'
        if logfile.exists():
            meta['log_sha256']=sha(logfile)
            meta['log_summary']=parse_log(logfile)
        meta['application_containers_after']=docker_images()
        meta['source_files_after']=collect_file_manifest(root,args.app,out/'after')
        before={item['path']:item.get('sha256') for item in meta['source_files_before']}
        after={item['path']:item.get('sha256') for item in meta['source_files_after']}
        meta['changed_source_files_during_run']=[x for x in sorted(set(before)|set(after)) if before.get(x)!=after.get(x)]
        collector=next((x for x in files_to_snapshot(root,args.app) if x.name=='Selenium4JsCoverage.java' and x.is_file()),None)
        meta['collector_devtools_patch_marker_present']=('TESTCEPTION_DEVTOOLS_PARITY_RANGE_RESOLUTION_V1' in collector.read_text(encoding='utf-8',errors='replace')) if collector else None
        meta['crawl']=archive_crawl(root,args.app,out)
        root_cov=root/'coverage-results'/args.app/'selenium4-three-metrics'
        dest=out/'coverage'
        if root_cov.is_dir():
            shutil.copytree(root_cov,dest,dirs_exist_ok=True)
            meta['coverage_archive']='coverage/'
            meta['source_assets']=archive_source_assets(out,dest,meta.get('log_summary',{}))
            meta['coverage_may_be_partial_or_stale']=bool(code!=0)
            validation=validate(dest,args.app,logfile)
            (out/'coverage-audit.json').write_text(json.dumps(validation,indent=2,ensure_ascii=False)+'\n',encoding='utf-8')
            meta['coverage_validation']={'status':validation['audit_status'],'counts':validation['counts'],
                                         'measurements':validation['measurements']}
            if validation['audit_status']=='FAIL':
                meta['status']='COVERAGE_STATIC_AUDIT_FAILED' if code==0 else 'RUN_FAILED'
        else:
            meta['coverage_archive']=None
            meta['coverage_validation']={'status':'NOT_AVAILABLE'}
        (out/'manifest.json').write_text(json.dumps(meta,indent=2,ensure_ascii=False)+'\n',encoding='utf-8')
        print('\nManifest:',out/'manifest.json',flush=True)
        print('Coverage audit:',out/'coverage-audit.json' if (out/'coverage-audit.json').exists() else 'unavailable',flush=True)
    return 1 if meta['status']!='COMPLETED' else 0


def main():
    p=argparse.ArgumentParser(description=__doc__)
    p.add_argument('app',choices=['retroboard','petclinic','splittypie','phoenix','dimeshift'])
    run_mode=p.add_mutually_exclusive_group(required=True)
    run_mode.add_argument('--full',action='store_true')
    run_mode.add_argument('--coverage',action='store_true')
    p.add_argument('--reuse-crawl',action='store_true')
    p.add_argument('--headed',action='store_true')
    p.add_argument('--fast',action='store_true')
    p.add_argument('--root',type=Path,default=Path.cwd())
    args=p.parse_args()
    if args.reuse_crawl and args.coverage:p.error('--reuse-crawl only with --full')
    return run(args)

if __name__=='__main__':
    raise SystemExit(main())

#!/usr/bin/env python3
"""Offline smoke tests. These use synthetic fixtures, NOT a real Testception/Selenium run."""
import json
import os
from pathlib import Path
import shutil
import subprocess
import tempfile
import unittest

PACKAGE=Path(__file__).resolve().parents[1]

class Smoke(unittest.TestCase):
    def test_manifest_success_and_archival(self):
        with tempfile.TemporaryDirectory() as tmp:
            root=Path(tmp)
            shutil.copytree(PACKAGE/'scripts',root/'scripts')
            shutil.copy(PACKAGE/'run-with-manifest.sh',root/'run-with-manifest.sh')
            fake='''#!/usr/bin/env bash
set -e
mkdir -p coverage-results/retroboard/selenium4-three-metrics/{modern-raw-run,dante-compatible-run}
mkdir -p dante/applications/retroboard/localhost/crawl-with-inputs/doms
printf '{"edges": [], "states": {}}' > dante/applications/retroboard/localhost/crawl-with-inputs/result.json
printf '<html><body>test</body></html>' > dante/applications/retroboard/localhost/crawl-with-inputs/doms/index.html
python3 - <<'PY2'
import json,pathlib
p=pathlib.Path('coverage-results/retroboard/selenium4-three-metrics')
scripts={'scripts':[{'url':'http://localhost:4000/assets/app.js','knownBytes':20,'coveredBytes':10,'knownRanges':[{'startOffset':0,'endOffset':20}], 'coveredRanges':[{'startOffset':0,'endOffset':10}]}]}
for f in ['modern-raw-run/suite-coverage.json','dante-compatible-run/suite-coverage.json']:
 (p/f).write_text(json.dumps(scripts))
(p/'modern-application-coverage.json').write_text(json.dumps({'metric':'source_map_mapped_application_line_coverage','mappedLines':2,'coveredLines':1,'coveragePercent':50.0,'mappedSourceFiles':1,'files':[{'source':'src/a.ts','mappedLines':2,'coveredLines':1}]}))
(p/'raw-bundle-coverage.json').write_text(json.dumps({'rawBundleCoverage':scripts}))
PY2
echo 'Running dante-compatible coverage'
echo 'Running modern-raw coverage'
echo 'DANTE-compatible : 15.0000%'
echo 'Modern application: 50.0000%'
echo 'Raw bundle       : 50.0000%'
echo 'TESTCEPTION_PROGRESS_COMPLETE | observed_test_executions=2/2 | step_skipped=0'
'''
            (root/'run-testception.sh').write_text(fake)
            result=subprocess.run(['bash',str(root/'run-with-manifest.sh'),'retroboard','--full'],cwd=root,text=True,capture_output=True,timeout=90)
            self.assertEqual(result.returncode,0,result.stdout+'\n'+result.stderr)
            runs=list((root/'experiments'/'validation').glob('*/manifest.json'))
            self.assertEqual(len(runs),1)
            d=json.loads(runs[0].read_text())
            self.assertEqual(d['status'],'COMPLETED')
            self.assertEqual(d['coverage_validation']['status'],'STATIC_CHECKS_PASSED_WITH_UNVERIFIED_ITEMS')
            self.assertEqual(d['coverage_validation']['counts']['FAIL'],0)
            self.assertTrue((runs[0].parent/'crawl-artifacts.tar.gz').exists())
            self.assertEqual(d['crawl_sha256_before_run'], None)
            self.assertEqual(d['crawl']['dom_count'], 1)
            self.assertTrue((runs[0].parent/'coverage'/'modern-application-coverage.json').exists())
            self.assertEqual(d['log_summary']['executions_observed'],2)
            self.assertEqual(d['coverage_validation']['measurements']['modern_application']['known'],2)

    def test_manifest_failure_still_saved(self):
        with tempfile.TemporaryDirectory() as tmp:
            root=Path(tmp)
            shutil.copytree(PACKAGE/'scripts',root/'scripts')
            shutil.copy(PACKAGE/'run-with-manifest.sh',root/'run-with-manifest.sh')
            (root/'run-testception.sh').write_text('#!/usr/bin/env bash\necho fail-expected\nexit 37\n')
            result=subprocess.run(['bash',str(root/'run-with-manifest.sh'),'retroboard','--full'],cwd=root,text=True,capture_output=True,timeout=90)
            self.assertNotEqual(result.returncode,0)
            runs=list((root/'experiments'/'validation').glob('*/manifest.json'))
            self.assertEqual(len(runs),1)
            d=json.loads(runs[0].read_text())
            self.assertEqual(d['status'],'RUN_FAILED')
            self.assertEqual(d['runner_return_code'],37)

    def test_devtools_comparator(self):
        with tempfile.TemporaryDirectory() as tmp:
            root=Path(tmp)
            manual=[{'url':'http://localhost:4000/assets/app.js','text':'01234567890123456789','ranges':[{'start':0,'end':10}]}]
            auto={'rawBundleCoverage':{'scripts':[{'url':'http://localhost:4000/assets/app.js','knownBytes':20,'coveredRanges':[{'startOffset':0,'endOffset':10}]}]}}
            (root/'manual.json').write_text(json.dumps(manual))
            (root/'auto.json').write_text(json.dumps(auto))
            p=subprocess.run(['python3',str(PACKAGE/'scripts'/'compare_devtools_raw.py'),str(root/'manual.json'),str(root/'auto.json')],capture_output=True,text=True)
            self.assertEqual(p.returncode,0,p.stdout)
            auto['rawBundleCoverage']['scripts'][0]['coveredRanges'][0]['endOffset']=12
            (root/'auto.json').write_text(json.dumps(auto))
            p=subprocess.run(['python3',str(PACKAGE/'scripts'/'compare_devtools_raw.py'),str(root/'manual.json'),str(root/'auto.json')],capture_output=True,text=True)
            self.assertNotEqual(p.returncode,0)

if __name__=='__main__':unittest.main(verbosity=2)

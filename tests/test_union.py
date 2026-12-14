from __future__ import annotations
import json
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path
ROOT=Path(__file__).resolve().parents[1]
VERIFY=ROOT/'scripts'/'verify_raw_cdp_union.py'
URL='http://localhost:4000/assets/app.0.10.0.js'

def blob(inner):
    return {'scripts':[{'scriptId':'1','url':URL,'functions':[
       {'functionName':'example','isBlockCoverage':True,'ranges':[
         {'startOffset':0,'endOffset':100,'count':1},
         *[{'startOffset':a,'endOffset':b,'count':0} for a,b in inner]
       ]}]}]}

class RawUnionTest(unittest.TestCase):
 def fixture(self,folder):
    base=Path(folder);base.mkdir(parents=True,exist_ok=True)
    # Raw snapshots 000 and 002 are initialization baselines; their covered spans
    # must not be included in the successful-test numerator.
    for i,x in enumerate([blob([]),blob([(20,30),(40,50)]),
                          blob([]),blob([(70,80)])]):
       (base/f'raw-cdp-snapshot-{i:03d}.json').write_text(json.dumps(x))
    (base/'test-results.csv').write_text('test_name,status,known_bytes,covered_bytes,coverage_percent\n'
                                        'test000,PASSED,100,80,80\n'
                                        'test001,PASSED,100,90,90\n')
    expected={'knownBytes':100,'coveredBytes':100,
              'scripts':[{'url':URL,'knownBytes':100,'coveredBytes':100,
                          'knownRanges':[{'startOffset':0,'endOffset':100}],
                          'coveredRanges':[{'startOffset':0,'endOffset':100}]}]}
    (base/'suite-coverage.json').write_text(json.dumps(expected))
 def runcheck(self,base):
    result=Path(base)/'report.json'
    proc=subprocess.run([sys.executable,str(VERIFY),'--modern-dir',str(base),
       '--output',str(result)],text=True,capture_output=True)
    return proc,json.loads(result.read_text())
 def test_true_union_of_two_sessions(self):
    with tempfile.TemporaryDirectory() as d:
      base=Path(d);self.fixture(base)
      proc,data=self.runcheck(base)
      self.assertEqual(proc.returncode,0,proc.stdout+'\n'+proc.stderr)
      self.assertEqual(data['status'],'PASS')
 def test_fails_if_suite_union_wrong(self):
    with tempfile.TemporaryDirectory() as d:
      base=Path(d);self.fixture(base)
      suite=base/'suite-coverage.json';j=json.loads(suite.read_text())
      j['scripts'][0]['coveredRanges'][0]['endOffset']=99
      suite.write_text(json.dumps(j))
      proc,data=self.runcheck(base)
      self.assertEqual(proc.returncode,1)
      self.assertEqual(data['status'],'FAIL')
 def test_fails_if_raw_snapshot_missing(self):
    with tempfile.TemporaryDirectory() as d:
      base=Path(d);self.fixture(base)
      (base/'raw-cdp-snapshot-002.json').unlink()
      proc,data=self.runcheck(base)
      self.assertEqual(proc.returncode,2)
      self.assertEqual(data['status'],'UNVERIFIED')
if __name__=='__main__':unittest.main()

import importlib.util
import json
import tempfile
import unittest
from pathlib import Path

MOD = Path(__file__).resolve().parents[1] / 'scripts' / 'independent_sourcemap_audit.py'
spec=importlib.util.spec_from_file_location('auditmod',MOD)
mod=importlib.util.module_from_spec(spec)
spec.loader.exec_module(mod)

class IndependentMapTests(unittest.TestCase):
    def test_vlq_positive_negative(self):
        self.assertEqual(mod.signed_varints('AAAA'),[0,0,0,0])
        self.assertEqual(mod.signed_varints('KCAA'),[5,1,0,0])
        self.assertEqual(mod.signed_varints('D'),[-1])

    def test_simple_fixture_with_known_app_segment(self):
        with tempfile.TemporaryDirectory() as t:
            d=Path(t)
            (d/'bundle.js').write_text('abcde12345\n')
            (d/'bundle.js.map').write_text(json.dumps({'version':3,'file':'bundle.js','sources':['webpack:///app/a.js','webpack:///vendor/x.js'],'sourcesContent':['console.log(1)','n/a'],'names':[],'mappings':'AAAA,KCAA'}))
            (d/'suite.json').write_text(json.dumps({'scripts':[{'url':'http://localhost:4000/assets/bundle.js','knownRanges':[{'startOffset':0,'endOffset':10}],'coveredRanges':[{'startOffset':0,'endOffset':3}]}]}))
            (d/'report.json').write_text(json.dumps({'scriptUrl':'http://localhost:4000/assets/bundle.js','mappedSourceFiles':1,'mappedLines':1,'coveredLines':1,'files':[{'source':'app/a.js','mappedLines':1,'coveredLines':1}]}))
            rc=mod.run(d/'bundle.js',d/'bundle.js.map',d/'suite.json',d/'report.json',r'(?:^|/)app/',r'(?:^|/)vendor/',d/'out.json')
            self.assertEqual(rc,0)
            self.assertEqual(json.loads((d/'out.json').read_text())['status'],'PASS')

    def test_uncovered_or_wrong_map_rejected(self):
        with tempfile.TemporaryDirectory() as t:
            d=Path(t)
            (d/'bundle.js').write_text('abcde12345\n')
            (d/'bundle.js.map').write_text(json.dumps({'version':3,'sources':['webpack:///app/a.js','webpack:///vendor/x.js'],'mappings':'AAAA,KCAA'}))
            (d/'suite.json').write_text(json.dumps({'scripts':[{'url':'http://localhost:4000/assets/bundle.js','knownRanges':[{'startOffset':0,'endOffset':10}],'coveredRanges':[{'startOffset':5,'endOffset':8}]}]}))
            (d/'report.json').write_text(json.dumps({'scriptUrl':'http://localhost:4000/assets/bundle.js','mappedSourceFiles':1,'mappedLines':1,'coveredLines':1,'files':[{'source':'app/a.js','mappedLines':1,'coveredLines':1}]}))
            rc=mod.run(d/'bundle.js',d/'bundle.js.map',d/'suite.json',d/'report.json',r'(?:^|/)app/',r'(?:^|/)vendor/',d/'out.json')
            self.assertEqual(rc,1)
            self.assertEqual(json.loads((d/'out.json').read_text())['status'],'MISMATCH')

if __name__=='__main__':unittest.main()

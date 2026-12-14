RQ6 Petclinic NOHISTORY / reuse crawl reproducibility pack

Files:
  run-rq6-petclinic-reuse-crawl.sh  - executes one new Petclinic run
  rq6_step_audit.py               - counts attempted and skipped STEP lines in MATCHED logs
  RQ6_with_TotalSteps_SkipRate_Template.tex - updated RQ6 manuscript section (unknown denominators blank)
  RQ6_StepRate_Table_Only.tex     - table alone

IMPORTANT: The script does not rerun Crawljax or delete other applications' containers.
Run only after any unrelated full Testception job has completed (avoid shared resources).

Usage from ~/workspace/Testception-github:
  unzip ~/Downloads/RQ6_Petclinic_StepRate_Kit.zip
  chmod +x run-rq6-petclinic-reuse-crawl.sh
  ./run-rq6-petclinic-reuse-crawl.sh

The output folder is experiments/RQ6-petclinic/<timestamp>.
Key files: run.log, petclinic-full-three-coverage.log,
petclinic-step-diagnostics.csv. Share those for RQ6.

For already completed applications, run audit only if run.log and
Selenium coverage log come from the SAME run:

python3 rq6_step_audit.py --out /tmp/rq6-four-steps.csv \
  --pair dimeshift /path/to/dimeshift/run.log /path/to/dimeshift/dimeshift-full-three-coverage.log \
  --pair phoenix /path/to/phoenix/run.log /path/to/phoenix/phoenix-full-three-coverage.log \
  --pair retroboard /path/to/retroboard/run.log /path/to/retroboard/retroboard-full-three-coverage.log \
  --pair splittypie /path/to/splittypie/run.log /path/to/splittypie/splittypie-full-three-coverage.log

The audit refuses mismatched generated-tests count, executed-test count,
and skipped-step count. DO NOT combine 314-test run.log with a 368-test
coverage log. STEP_SKIPPED is an attempt-level diagnostic, not a validated
unique failure-episode count or proof of flaky-test prevalence.

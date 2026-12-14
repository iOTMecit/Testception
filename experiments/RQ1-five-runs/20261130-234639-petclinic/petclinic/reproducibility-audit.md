# Petclinic — five-run reproducibility pilot

| Run | Pipeline | Crawl hash unchanged | Manifest | --fast verified | Coverage JSON |
| --- | --- | --- | --- | --- | --- |
| 1 | PASS | YES | YES | PASS | YES |
| 2 | PASS | YES | YES | PASS | YES |
| 3 | PASS | YES | YES | PASS | YES |
| 4 | PASS | YES | YES | PASS | YES |
| 5 | PASS | YES | YES | PASS | YES |

All runs use `--full --reuse-crawl --fast` with the same frozen crawler artifact; the manifest runner defaults to headless (no `--headed` argument).
Petclinic Docker containers are removed before each run.
**Important:** Container cleanup alone does not prove database reset. Named volumes/external databases require separate verification.
Missing manifest or coverage artifacts are failures of the automated audit, not PASS.
A manifest must be created inside that run and contain the `--fast` argument.

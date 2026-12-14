# Testception — Experiment Archive and Reproducibility Guide

This directory contains the research artifacts used to inspect and reproduce Testception's reported experiments. It is **part of the publication evidence**, not disposable scratch space. Reviewers should be able to trace reported coverage values back to the generated Java tests, Selenium/LLM execution logs, coverage files, and (where available) run manifests and crawl checksums.

For installation and the main pipeline, return to the [project README](../README.md).

## Study Scope and Reproduction Rule

The main five-run evaluation covers **five applications**: `dimeshift`, `petclinic`, `phoenix`, `retroboard`, and `splittypie` (**5 × 5 = 25 full runs**). `ecommerce` may exist among development subjects but is **not included in that evaluation**.

> **Required for controlled repeats:** use `./run-testception.sh <app> --full --reuse-crawl ...` so all compared runs of the same application consume an identical frozen `result.json` and `doms/` corpus. Plain `--full` without `--reuse-crawl` performs a new crawl and is not equivalent to repeating the reference experiment.

A representative command, after restoring and verifying the application's reference crawl:

```bash
export TESTCEPTION_LLM_MODEL="openrouter/openai/gpt-4o-mini"
export OPENROUTER_API_KEY="your_key"
./run-testception.sh petclinic --full --reuse-crawl --fast --progress
```

The concrete model and `--fast` settings must match the selected **reference condition**, not necessarily this example. `--reuse-crawl` freezes only the crawler output; application state/reset, application revision, source revisions, LLM settings, browser/runtime environment, and recorded outputs must also be considered.

To create a new provenance manifest for a compatible full run:

```bash
./run-with-manifest.sh petclinic --full --reuse-crawl --fast
```

The manifest wrapper uses **headless by default**. Do not pass the main runner's `--headless` or `--progress` flags to this wrapper. When needed, consult `python3 scripts/manifest_runner.py --help` from the repository root.

## Directory Map

| Directory | Contents and intended research use |
|---|---|
| [`RQ1-five-runs/`](RQ1-five-runs/) | Per-application five-run generated suites and coverage artifacts; later Petclinic manifest-controlled reproduction; supplementary Splittypie accumulation experiments. |
| [`cdp-validation/`](cdp-validation/) | CDP raw range snapshots, test-pair/session aggregation and source-map matching checks, pass logs and pilot manifests. |
| [`devtools-validation/`](devtools-validation/) | Independent Chrome DevTools comparison for Retroboard, including source assets and source-map audit evidence. |
| [`petclinic-one-action/`](petclinic-one-action/) | One-action Petclinic DevTools comparison, its `manifest.json`, logs, source assets and coverage results. |
| [`RQ2-NoHist-Local-Global/`](RQ2-NoHist-Local-Global/) | NO HISTORY / LOCAL / GLOBAL context-history comparisons; historical/smoke and fresh controlled experiment artifacts. |
| [`RQ5/`](RQ5/) | Prompt and temperature-condition experiments, including detailed logs and LLM call JSONL traces. |
| [`RQ6-petclinic/`](RQ6-petclinic/) | Petclinic per-step / action-level study artifacts and execution logs. |
| [`global-baseline-results/`](global-baseline-results/) | Global-planner baseline outputs (plans, prompts, metrics, validation reports) where present. |
| [`validation/`](validation/) | Full-run manifest/provenance captures and source snapshots produced by the experiment wrapper. |

Folders may include additional exploratory, retry, diagnostic, or incomplete runs. **Do not automatically treat every dated folder as a reported paper result.** Select the run set actually identified by the paper/analysis and preserve failures as documented evidence rather than silently removing them.

## RQ1: Five Full Runs and Coverage Evidence

Two distinct archive styles are present and should not be conflated:

**Historical runs (before automatic manifest integration):**

```text
RQ1-five-runs/20260921-124600/
    dimeshift/run-1/ ... run-5/
    phoenix/run-1/ ... run-5/
    retroboard/20260922-164414/run-1/ ... run-5/
    splittypie/run-1/ ... run-5/
```

These runs preserve coverage files and generated test code where present, but **they did not originally emit the newer per-run experiment manifest**. Any missing application revision, prompt configuration, reset proof, or exact source-tree snapshot must be reported as an evidence limitation; do not retroactively claim it was automatically recorded.

**Petclinic manifest-controlled five-run experiment:**

```text
RQ1-five-runs/20261130-234639-petclinic/petclinic/
    canonical-crawl/
    canonical-crawl.sha256
    canonical-result.sha256
    experiment-config.txt
    reproducibility-audit.md
    run-status.csv
    run-1/ ... run-5/
```

Per Petclinic run, the archived outputs may include:

```text
run-N/
    console.log
    experiment-manifest.json
    crawl-before.sha256
    crawl-after.sha256
    generated-tests/
    execution-logs/
    coverage/
    manifest-archive/
    reset-evidence.txt
    run-audit.txt
```

The full manifest backup within `manifest-archive/` may itself contain `manifest.json`, `run.log`, a crawler artifact archive, and post-run JavaScript bundle/source-map evidence. **The presence of a log or a reset-command record is not proof that the initial database states were identical**; see the accompanying audit notes.

### Metric outputs and denominators

Within each `run-N/coverage/`, use these paths (if archived):

| Reported metric / evidence | Primary artifact | Interpretation |
|---|---|---|
| DANTE collector raw coverage | `dante-compatible-run/suite-coverage.json` | `mode`, `knownBytes`, `coveredBytes`, and per-script `url`, `knownBytes`, `knownRanges` for the DANTE collection pass. |
| Final DANTE-compatible metric | `dante-compatible-coverage.json` | Final postprocessed DANTE-compatible result. Check this separately; its denominator/aggregation need not be identical to the collector's raw `knownBytes`. |
| Modern/raw pass | `modern-raw-run/suite-coverage.json` | Raw V8 coverage scope and union for the modern pass. |
| Raw Bundle metric | `raw-bundle-coverage.json` | Bundle-level byte/coverage-unit metric and its denominator. |
| Modern Application metric | `modern-application-coverage.json` | Application-owned source coverage where attributed via source maps; Dimeshift uses its subject-specific direct application script metric because it has no source map. |
| Overall presentation | `coverage-summary.json`, `coverage-summary.csv`, `coverage-summary.md` | Convenient summaries; verify with underlying metric JSON files for audits. |
| Generated tests | `GeneratedTestSuiteFired*.java` or `generated-java/` | Actual generated suite snapshot, not just a reported test count. |
| Execution evidence | `*.log`, `test-results.csv`, `console.log`, `run-status.csv` | Execution details; JUnit `PASSED` alone is not a strict proof that intended interactions/workflows succeeded. |

Do not equate **DANTE-compatible**, **Modern Application**, and **Raw Bundle** denominators: they use different coverage definitions/collection passes, and Modern source-line denominators do not mean the entirety of the subject's original source code was measured. For the denominator-stability study, compare *within the same application and metric* across all five runs.

A quick check for DANTE collection-pass denominators (adjust `APP_RUNS` to a real folder above):

```bash
APP_RUNS="experiments/RQ1-five-runs/20260921-124600/dimeshift"
for i in 1 2 3 4 5; do
  f="$APP_RUNS/run-$i/coverage/dante-compatible-run/suite-coverage.json"
  jq -r --arg run "$i" '["run", $run, "mode", .mode,
    "knownBytes", .knownBytes,
    "scripts", (.scripts | length),
    "sumKnownBytes", ([.scripts[].knownBytes] | add)] | @tsv' "$f"
done
```

For a stronger test of recognized *scope*, compare the sorted `(url, knownBytes, knownRanges)` records for every run, not merely the sum. Source asset or application image hashes are additional evidence that the scripts' actual content remained the same.

## CDP and Chrome DevTools Validation

`cdp-validation/` stores collector verification runs with raw CDP execution ranges, coverage logs, and comparisons of independent session/range unions. `devtools-validation/` holds a separate Retroboard DevTools validation path. `petclinic-one-action/` includes a smaller controlled interaction with a separately exported DevTools result.

When interpreting these files, verify the matching Chrome version, target application build, browser initialization/capture window, interaction sequence, and units. **DevTools generated JavaScript byte coverage is not directly the same metric as source-map-attributed original source-line coverage.**

## RQ2, RQ5, RQ6 and Baselines

- `RQ2-NoHist-Local-Global/`: history-condition experiments; the applicable Mentor/Worker files and history mode matter, not just the model name. Fixed crawler input is essential for fair condition comparisons.
- `RQ5/`: prompt-style and sampling-temperature comparisons. Where available, preserve prompt text, model IDs, call records, test generation logs, and related coverage runs so conditions can be reconstructed.
- `RQ6-petclinic/`: step/action-focused evidence. Count skipped interactions and fallbacks separately from strict success and independently checked postconditions; a completed JUnit method does not establish workflow success.
- `global-baseline-results/`: global planner experiments for comparison, not a substitute for recursive full-run measurements.

## How to Audit or Reproduce an Individual Result

1. Identify its application, condition, run number, and **exact archive directory** in the analysis/paper.
2. Read `coverage-summary.json`, then confirm the numerator/denominator in the corresponding detailed metric file.
3. Inspect generated Java suite, Selenium/JUnit `test-results.csv`, and `*.log`/`console.log`. Note skipped actions, retries, resets, errors and exceptional cases.
4. Verify the *frozen input* by matching `result.json` and `doms/` (or archived crawl/checksums) where provided. `--reuse-crawl` is required for new equivalent full runs.
5. Record the Testception code revision and relevant script SHA-256 values, application image/build, browser/runtime, LLM model/settings and reset mechanism. Manifest-controlled runs capture substantially more of this automatically than historical runs.
6. Flag missing information explicitly as **UNVERIFIED** rather than inferring equivalence from matching coverage percentages or a successful process exit code.

The manifest archive is evidence of the execution and its configuration, **not** a guarantee of source reproducibility when Git working trees were dirty, the application revision was not declared, or external model services have changed.

## Publication and Evidence Retention Policy

The intention is for reviewers to inspect **all relevant experimental evidence**, including execution logs (`.log`), LLM traces (`.jsonl`), generated tests (`.java`), raw/processed coverage (`.json`, `.csv`), test reports, provenance manifests and source/crawl fingerprints. Keep these alongside the results they support; do not hide them behind blanket `.gitignore` exclusions.

The repository root also contains `logs/` and `coverage-results/`, which may contain additional runtime diagnostics. Dated per-run archives are the primary source for a published result because the root runtime outputs can be overwritten on the next run. Large artifacts can be stored in Git LFS or a linked immutable research release **only if links, versions and checksums remain in the repository**.

Before pushing, scan *all* log/trace/configuration files for API tokens, cookies, credentials and private data; redact public copies and record any redaction. GitHub does not accept ordinary Git files above its per-file size limit. Use `git status`, `git check-ignore -v <path>`, `git ls-files` and a large-file check to confirm the intended evidence has truly been staged. Do not add the Python environment, build `target/` caches, or unrelated temporary files just to retain experimental logs.

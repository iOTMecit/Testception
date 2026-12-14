# Testception

Testception is a crawling-based web test generation prototype that combines **Crawljax/DANTE**, a **Recursive LLM (RLM)** planner, and a **Selenium 4 + Chrome DevTools Protocol (CDP)** execution/coverage layer.

The `selenium4-rlm` branch contains the current multi-application pipeline. The legacy Crawljax/DANTE environment is intentionally kept separate from the newer Recursive LLM and Selenium 4 layers so that historical DANTE-compatible measurements can still be produced while using a modern browser automation stack.

Testception has primarily been developed and evaluated on **Ubuntu 24.04 LTS**.

> **Reproducing the paper experiments:** For repeated full runs, model comparisons, and ablations, use **`--full --reuse-crawl`**, not an ordinary fresh `--full` run. All compared runs of a given application must start from the **same frozen `result.json` and `doms/` snapshot set**. The crawler input must be retained and its SHA-256 verified across runs. See [Reproducing the reported experiments](#reproducing-the-reported-experiments) and the [experiment archive guide](experiments/README.md).

The **five research subjects** are `dimeshift`, `petclinic`, `phoenix`, `retroboard`, and `splittypie`. `ecommerce` is supported by the development pipeline but is **not part of the five-application evaluation reported here**.

## Pipeline Overview

```text
Crawljax crawl
    |
    v
result.json + saved DOM states
    |
    v
Recursive Mentor / Worker LLM exploration
    |
    v
Generated DANTE-compatible Java scenarios
    |
    v
Exact-prefix scenario reduction
    |
    v
Selenium 4 suite conversion
    |
    v
Per-test browser-isolated execution
    |
    v
DANTE-compatible + Modern Application + Raw Bundle coverage
```

The current implementation supports the following subject applications used during development/evaluation:

```text
splittypie
petclinic
phoenix
dimeshift
retroboard
ecommerce
```

## Requirements

Testception uses two Java environments:

```text
Java 8   - legacy Crawljax/DANTE crawling
Java 17  - generated Selenium 4 tests and coverage
```

The development environment used is Ubuntu Linux with the following main system dependencies:

```text
Git
Python 3
python3-venv
pip
Maven 3.x
Java 8
Java 17
Docker
Google Chrome / Chromium
a compatible ChromeDriver / Selenium setup
```


## Fresh Ubuntu Setup

For a fresh Ubuntu installation, install the required system packages first:

```bash
sudo apt update

sudo apt install -y \
  git \
  curl \
  wget \
  unzip \
  zip \
  jq \
  build-essential \
  python3 \
  python3-pip \
  python3-venv \
  maven \
  openjdk-8-jdk \
  openjdk-17-jdk \
  ca-certificates
```

Verify the main tools:

```bash
git --version
python3 --version
mvn --version
```

Verify both Java installations:

```bash
/usr/lib/jvm/java-8-openjdk-amd64/bin/java -version
/usr/lib/jvm/java-17-openjdk-amd64/bin/java -version
```

Testception uses them as follows:

```text
Java 8   -> Crawljax and legacy DANTE
Java 17  -> Selenium 4 execution and JavaScript coverage
Python 3 -> Recursive LLM layer and helper scripts
Maven    -> Crawljax, DANTE, and Selenium 4 builds
```

### Install Python Dependencies

After cloning the repository, Python dependencies can be installed directly from `requirements.txt`.

Using a virtual environment is recommended:

```bash
cd ~/workspace/Testception-github

python3 -m venv .venv
source .venv/bin/activate

python3 -m pip install --upgrade pip
python3 -m pip install -r requirements.txt
```

The main Testception runner also creates/uses its own RLM virtual environment when necessary, so users normally do not need to install the Python packages one by one.

### Docker

Docker is required by subject reset/start workflows where applicable.

Install Docker Engine for Ubuntu and verify:

```bash
docker --version
docker ps
```

If Docker requires root privileges, add the current user to the `docker` group and log in again:

```bash
sudo usermod -aG docker "$USER"
```

### Chrome / Chromium

Install Google Chrome or Chromium together with a compatible ChromeDriver/Selenium setup.

Verify the installed browser:

```bash
google-chrome --version
```

or:

```bash
chromium --version
```

The Selenium 4 runner requires a Chromium-based browser with Chrome DevTools Protocol support.

#### Linux ARM64 / explicit ChromeDriver

On the tested Linux ARM64 setup, Selenium Manager could not resolve ChromeDriver automatically. The working configuration used the ChromeDriver shipped with the Chromium snap and passed it explicitly to Java/Selenium.

First verify that Chromium and ChromeDriver have matching versions:

```bash
chromium --version
/snap/bin/chromium.chromedriver --version
```

For example, the tested machine used matching Chromium/ChromeDriver `151.0.7922.173`.

A small local wrapper can be created without committing a machine-specific path to the repository:

```bash
mkdir -p "$HOME/.local/bin"

cat > "$HOME/.local/bin/chromedriver" <<'EOF'
#!/usr/bin/env bash
exec /snap/bin/chromium.chromedriver "$@"
EOF

chmod +x "$HOME/.local/bin/chromedriver"
export PATH="$HOME/.local/bin:$PATH"
hash -r

chromedriver --version
```

Then expose that driver to Testception:

```bash
export TESTCEPTION_CHROMEDRIVER="$HOME/.local/bin/chromedriver"
```

`run-testception.sh` converts this environment variable into the Java system property:

```text
-Dwebdriver.chrome.driver=<TESTCEPTION_CHROMEDRIVER>
```

This workaround is intentionally optional. On systems where Selenium can discover a compatible driver normally, `TESTCEPTION_CHROMEDRIVER` does not need to be set.

## Clone the Repository

```bash
git clone \
  --branch selenium4-rlm \
  https://github.com/iOTMecit/Testception.git

cd Testception
```

Verify the branch:

```bash
git branch --show-current
```

Expected:

```text
selenium4-rlm
```

## Python and LLM Configuration

The Recursive LLM implementation is under:

```text
Testception/rlm_project/
```

Main components include:

```text
crawljax_parser.py
mentor_orchestrator.py
worker_agent.py
dante_suite_generator.py
```

Python dependencies are defined in the root-level:

```text
requirements.txt
```

The full runner creates/uses the RLM virtual environment and installs the required dependencies when necessary.

For a full LLM run, configure the model. Do not commit a real API token, `.env` with secrets, or credentials copied from a log:

```bash
export TESTCEPTION_LLM_MODEL="openrouter/openai/gpt-4o-mini"
```

Set the OpenRouter API key:

```bash
export OPENROUTER_API_KEY="your_key"
```

For a local Ollama model, the current tested configuration is Qwen3 8B:

```bash
export TESTCEPTION_LLM_MODEL="ollama/qwen3:8b"
export TESTCEPTION_LLM_API_BASE="http://localhost:11434"
export TESTCEPTION_LLM_THINKING=false
```

The Worker uses Instructor JSON mode for Ollama-backed models so the same Pydantic decision schema is preserved across local and remote models.

On machines with limited RAM, long Recursive LLM runs may allow llama.cpp/Ollama prompt cache memory to grow significantly. The tested machine uses a 1 GiB prompt-cache guard:

```bash
sudo mkdir -p /etc/systemd/system/ollama.service.d

printf '%s\n' \
  '[Service]' \
  'Environment="LLAMA_ARG_CACHE_RAM=1024"' \
  | sudo tee /etc/systemd/system/ollama.service.d/testception-cache.conf

sudo systemctl daemon-reload
sudo systemctl restart ollama
```

Verify the setting with:

```bash
systemctl show ollama --property=Environment --value --no-pager \
  | tr ' ' '\n' \
  | grep LLAMA_ARG_CACHE_RAM
```

`LLAMA_ARG_CACHE_RAM=1024` limits the prompt cache; it does **not** reduce Qwen3 8B itself to 1 GiB and does not change the model context window to 1024 tokens.

API keys and model configuration are intentionally **not stored in the repository or in a committed `.env` file**.

Useful RLM/runtime environment variables include:

```bash
# Maximum Worker output token budget.
# Default: 2200
export TESTCEPTION_WORKER_MAX_TOKENS=2200

# Maximum state-local exploration iterations.
# Default: 20
export TESTCEPTION_STATE_ITERATIONS=20

# 0 means no artificial graph-depth limit.
export TESTCEPTION_MAX_DEPTH=0
```

## Quick Start

For a **fresh exploratory run** (creates a new crawl; **not** the controlled paper reproduction command):

```bash
./run-testception.sh petclinic --full --fast --progress
```

For a **controlled/repeated experimental run** (reuse the frozen crawl; recommended for reproducing the paper):

```bash
./run-testception.sh petclinic --full --reuse-crawl --fast --progress
```

To rerun only the existing Selenium 4 suite and coverage:

```bash
./run-testception.sh petclinic --coverage --fast --progress
```

To observe browser interactions:

```bash
./run-testception.sh retroboard \
  --full \
  --fast \
  --progress \
  --headed
```

## Running Testception

The main entry point is:

```bash
./run-testception.sh
```

### Full Pipeline: `--full`

```bash
./run-testception.sh petclinic --full
```

`--full` performs the complete workflow. **Without `--reuse-crawl` it removes the previous crawl output and generates a fresh Crawljax crawl.** Do not run plain `--full` against the frozen crawl of a published experiment unless you intend to replace that input:

1. switches to Java 8;
2. performs a fresh Crawljax crawl through the legacy crawler;
3. loads the newly generated `result.json` and saved DOM states;
4. runs Recursive LLM scenario generation;
5. explores recorded graph transitions and DOM fallback actions;
6. generates a DANTE-compatible Java test suite;
7. removes scenarios that are exact prefixes of longer scenarios;
8. converts the generated suite into the Selenium 4 project;
9. verifies that legacy and Selenium 4 test counts match;
10. switches to Java 17;
11. executes the Selenium 4 suite; and
12. calculates the supported JavaScript coverage metrics.

The legacy crawler is invoked through:

```text
dante/run-crawling.sh
```

### Reuse Existing Crawl: `--reuse-crawl`

**Required for reproducing the controlled comparisons in this study:** freeze one Crawljax output per application and use that identical artifact for every compared LLM generation run. Re-running the crawler introduces a changing graph and changing saved states, so differences cannot reliably be attributed to the LLM/test generator alone.

For controlled experiments, the same Crawljax artifact can be reused across multiple LLM runs:

```bash
./run-testception.sh petclinic --full --reuse-crawl --fast --progress
```

`--reuse-crawl` is valid only together with `--full`.

When enabled, Testception:

```text
keeps dante/applications/<app>/localhost/crawl-with-inputs/
does not delete the existing crawl
does not run Crawljax again
requires result.json
requires doms/
runs Recursive LLM generation on the existing crawl
```

The runner also prints:

```text
result.json SHA-256
Crawl input SHA-256
DOM snapshot count
```

The combined crawl hash covers `result.json` and the saved DOM files. For model-comparison experiments, the `Crawl input SHA-256` value **must** be identical across compared runs of the same subject. This makes it possible to compare, for example, GPT-4o-mini and Qwen3 8B on exactly the same recorded crawl rather than on two independently generated crawls.

**Important limitations:** `--reuse-crawl` freezes the *crawler input*, not the live application's database, session state, source revision, model sampling, or external services. Preserve the application/container revision, reset mechanism, Testception code revision, LLM parameters, and execution logs separately. A stable crawl alone is not proof of full end-to-end determinism.

Example:

```bash
# Remote model
export TESTCEPTION_LLM_MODEL="openrouter/openai/gpt-4o-mini"
export OPENROUTER_API_KEY="your_key"

./run-testception.sh petclinic \
  --full \
  --reuse-crawl \
  --fast \
  --progress

# Local model
export TESTCEPTION_LLM_MODEL="ollama/qwen3:8b"
export TESTCEPTION_LLM_API_BASE="http://localhost:11434"
export TESTCEPTION_LLM_THINKING=false

./run-testception.sh petclinic \
  --full \
  --reuse-crawl \
  --fast \
  --progress
```

### Reproducing the Reported Experiments

The published evaluation contains **five subject applications with five full runs per application (25 runs in total)**. Use this procedure when rerunning a study condition or creating additional comparable runs:

1. **Select the exact application and its reference version.** Use the same container image/build and reset procedure as the reference experiment. If an image digest or application commit is known, record it rather than relying on a mutable image tag.
2. **Restore the frozen crawl** to `dante/applications/<app>/localhost/crawl-with-inputs/`. Verify that both `result.json` and `doms/` exist, and keep their bytes unchanged throughout the comparison. Reference crawl snapshots and/or checksums can be found in the archived experiment where supplied.
3. **Fix the experimental configuration:** use the intended Testception revision, the same prompt/history condition, LLM model and sampling configuration, and the same `--fast`/wait, Chrome, and coverage settings. Record any deviation from the published run; `--fast` changes timing/visual-overhead settings.
4. **Reset the application to a comparable starting state** before runs and before tests when required by that application's reset procedure. Docker container cleanup alone is not proof of an identical backend database; verify initialization separately.
5. **Run the LLM generation and Selenium 4 coverage using the frozen crawl**. Do not rerun Crawljax between repetitions.
6. **Archive each run individually:** generated Java suites, execution/LLM logs, coverage JSON/CSV, crawler checksums, revision/configuration evidence, and pass/fail or limitation notes.

```bash
# Example: reproduce a full generation + Selenium coverage run using a frozen crawl
export TESTCEPTION_LLM_MODEL="openrouter/openai/gpt-4o-mini"
export OPENROUTER_API_KEY="your_key"
./run-testception.sh petclinic --full --reuse-crawl --fast --progress
```

For a full run **with an experiment manifest**, use the repository's wrapper:

```bash
./run-with-manifest.sh petclinic --full --reuse-crawl --fast
```

`run-with-manifest.sh` invokes `scripts/manifest_runner.py`, which records execution context and archives evidence under `experiments/validation/<experiment-id>/` when successful. Its CLI differs from the main runner: **headless is the default**, the optional browser flag is `--headed`, and `--headless`/`--progress` should **not** be passed to this wrapper. For manifest-only coverage verification, use its supported `--coverage` mode instead of an LLM-generation run. Consult `python3 scripts/manifest_runner.py --help` for the exact options in your checkout.

The five-run Petclinic manifest experiment in this repository is a later provenance-controlled reproduction. The other four subjects' historical five-run archives **predate the manifest integration**; they contain coverage/test artifacts but should not be described as if they originally generated per-run manifests. Their provenance must be assessed from the retained evidence. See [experiments/README.md](experiments/README.md) for exact archive locations and how to interpret the evidence.

**Reproducibility scope:** equal denominators and matching crawl hashes establish stable *measured scope / crawler input*; they do not prove that every application source file was measured or that every generated Selenium action reached its intended state. A JUnit `PASSED` status is not a substitute for independently checked workflow postconditions.

### Coverage-Only: `--coverage`

```bash
./run-testception.sh petclinic --coverage
```

`--coverage` skips:

```text
Crawljax
Recursive LLM generation
Java scenario generation
```

and executes the currently available Selenium 4 suite directly.

This mode is useful for:

```text
rerunning an already generated suite
debugging Selenium 4 execution
debugging coverage collection/post-processing
recomputing coverage without another crawl or LLM run
```

`--coverage` does **not** require an OpenRouter API key or LLM model configuration.

### Progress View: `--progress`

```bash
./run-testception.sh petclinic --full --progress
```

or:

```bash
./run-testception.sh petclinic --coverage --progress
```

`--progress` enables a compact runtime progress view instead of printing every Selenium step to the terminal.

Example:

```text
[################----------------] 50.00% DANTE: 100/200 overall: 100/400
```

Detailed execution output is still preserved in the run log.


### Fast Runtime Mode: `--fast`

```bash
./run-testception.sh petclinic --full --fast
```

`--fast` reduces Selenium-side waiting/highlight overhead to make large generated suites finish faster.

It does **not** reduce the generated test count or intentionally skip coverage passes. For controlled comparisons, use the same wait/highlight settings in all compared runs (and report the setting) because timing can influence browser/application behavior.

A typical full experiment uses:

```bash
./run-testception.sh petclinic \
  --full \
  --fast \
  --progress
```

### Headed / Headless Execution

Headed:

```bash
./run-testception.sh petclinic --full --headed
```

Headless:

```bash
./run-testception.sh petclinic --coverage --headless
```

Flags can be combined:

```bash
./run-testception.sh retroboard \
  --full \
  --fast \
  --progress \
  --headed
```

### Crawl Duration

Override the default crawl duration with:

```bash
TESTCEPTION_CRAWL_MINUTES=15 \
  ./run-testception.sh petclinic --full
```

## LLM Context Variants

The standard Testception implementation is the **NO HISTORY** configuration:

```text
Testception/rlm_project/worker_agent.py
Testception/rlm_project/mentor_orchestrator.py
```

These original files remain the canonical implementation used by the normal runner.

Two experimental context-history conditions were also implemented for controlled comparison:

```text
LOCAL
GLOBAL
```

The experimental implementations are kept separately as:

```text
Testception/rlm_project/worker_agent(local-global).py
Testception/rlm_project/mentor_orchestrator(local-global).py
```

To run LOCAL or GLOBAL, temporarily activate the experimental Worker/Mentor files as the canonical filenames and set:

```bash
export TESTCEPTION_HISTORY_MODE=LOCAL
```

or:

```bash
export TESTCEPTION_HISTORY_MODE=GLOBAL
```

Then run the normal Testception pipeline. For the standard NO HISTORY condition, restore the original `worker_agent.py` and `mentor_orchestrator.py`.

The LOCAL/GLOBAL implementation keeps the largest complete user/assistant history suffix that fits within the configured context budget rather than using a fixed number of previous turns.

For fair comparisons between NO HISTORY, LOCAL and GLOBAL, use `--reuse-crawl` so all variants consume the same `result.json` and DOM snapshots.

## Recursive Exploration

A fresh full run creates crawl artifacts under:

```text
dante/applications/<app>/localhost/crawl-with-inputs/
```

Important artifacts include:

```text
result.json
doms/
```

`result.json` contains transitions recorded by Crawljax. Saved DOM states are parsed by the Recursive LLM layer.

Testception uses two complementary exploration modes:

```text
GRAPH_FIRST
DOM_FALLBACK
```

`GRAPH_FIRST` prioritizes currently unconsumed transitions that were actually recorded by Crawljax.

`DOM_FALLBACK` allows the Worker LLM to reason about additional actionable elements present in the current DOM when no useful recorded transition remains.

With:

```bash
export TESTCEPTION_MAX_DEPTH=0
```

the Mentor is not limited by a small artificial graph depth and can continue until the available exploration space is exhausted.

Recorded-edge injection can expose transitions from `result.json` to the Worker when corresponding actionable elements are absent from the reduced DOM skeleton. This preserves graph coverage without inventing transitions that were never observed by Crawljax.

## Recursive LLM State and Memory

The Mentor maintains structured exploration state while Worker calls remain independent LLM requests.

The Worker receives bounded context describing:

```text
current state
state-local exploration memory
graph-level exploration memory
recent path context
currently unconsumed recorded transitions
```

This keeps the LLM central to action selection while preventing a continuously growing chat history from becoming the main state mechanism.

## Generated Test Execution

The Selenium 4 bridge is generated/updated through:

```text
scripts/prepare-selenium4-suite.py
```

The generated suite uses Selenium 4 and the same ChromeDriver instance for browser actions and CDP coverage collection.

By default, browser isolation is performed per test:

```text
TESTCEPTION_BROWSER_RECYCLE_EVERY=1
```

The browser recycle implementation creates a replacement ChromeDriver before discarding the previous usable driver and uses a deterministic browser window size instead of a post-start `maximize()` call.

Application-specific backend/database reset hooks can also be injected where required so that stateful applications do not leak data from one generated test into the next.

## ENTER-After-Input Semantics

Some legacy DANTE subject configurations identify input fields that require pressing **Enter** after typing.

The Selenium 4 bridge preserves this configuration generically:

```text
DANTE subject Config.java
        |
        v
inputFieldIdsWithEnterClick
        |
        v
generated step metadata
        |
        v
sendKeys(value)
sendKeys(Keys.ENTER)
```

This behavior is derived from the subject configuration rather than hard-coded for a specific application.

## Selenium 4 Coverage

The Selenium 4 execution layer collects JavaScript coverage from the same ChromeDriver used to perform test actions.

Raw CDP commands are issued through Selenium 4 using:

```text
HasCdp.executeCdpCommand(...)
```

The Selenium 4 Testception path does not use the old cdp4j-based DANTE session.

Coverage normally executes in two browser passes because DANTE-compatible function coverage and modern detailed V8 coverage require different profiler configurations.

### 1. DANTE-Compatible Coverage

This metric reproduces historical DANTE coverage semantics as closely as possible while collecting raw execution ranges through Selenium 4/CDP.

It is intended primarily for comparison with historical DANTE results.

The postprocessor validates that impossible results such as:

```text
covered > denominator
```

are rejected instead of silently clamped to 100%.

### 2. Modern Application Coverage

For source-map-enabled applications, this metric maps execution back to application-owned original source lines.

This provides an application-level view that excludes unrelated generated/vendor code where possible.

### 3. Raw Bundle Coverage

Raw generated JavaScript byte coverage over accepted JavaScript resources.

This is primarily a low-level diagnostic metric.

## Dimeshift Legacy Multi-Script Coverage

Dimeshift differs from the source-map-based applications.

Its historical DANTE configuration uses:

```text
coverage_type=bytes
no source map
multiple JavaScript files
script exclusion rules
```

The current Dimeshift profile therefore uses a dedicated legacy multi-script postprocessor.

For DANTE-compatible Dimeshift coverage:

```text
only subject-origin JavaScript is considered
historical DANTE ignore/exclusion rules are applied
coverage is calculated per accepted script
the historical arithmetic-mean aggregation is preserved
```

The explicit subject-origin boundary prevents navigation to external sites from contaminating application coverage.

For the modern Dimeshift application metric, direct application-owned JavaScript served under:

```text
/scripts/
```

is measured because no source map is available.

## Coverage Output

Runtime coverage artifacts are written under:

```text
coverage-results/
```

Example:

```text
coverage-results/petclinic/selenium4-three-metrics/
```

The final postprocessed console summary is:

```text
THREE_COVERAGE_RESULTS
DANTE-compatible  : ...
Modern application: ...
Raw bundle        : ...
```

Execution logs are written under:

```text
logs/
```

### Preserving Research Logs and Evidence for Reviewers

**This research repository is intended to publish the evidence needed to inspect the reported results**, including relevant test-execution and LLM logs, generated Java test suites, coverage JSON/CSV, collector validation artifacts, and run manifests where available. Evidence is primarily organized under:

```text
experiments/
```

The top-level `logs/` and `coverage-results/` directories hold additional run outputs and may also be included in the research release after review. The dated, per-run files under `experiments/` are preferred when determining **which log belongs to which result**, because the top-level runtime output may be overwritten by later executions.

**Do not apply blanket `*.log`, `*.json`, or `experiments/` ignore rules to the research evidence.** Depending on the local `.gitignore`, `logs/` or `coverage-results/` may be excluded from staging; ensure that intentionally published evidence is actually tracked (`git status`, `git check-ignore -v`, `git ls-files`). Avoid committing Python environments, Maven `target/` output, or temporary build caches solely to preserve experiment provenance.

Before staging or publishing any artifact, inspect `*.log`, `*.jsonl`, manifests, prompts, shell history exports, and configuration snapshots for API keys, tokens, cookies, user data, and machine-specific sensitive values. Redact sensitive values in **public copies**, and document redactions so checksums and provenance remain interpretable. Check file sizes against GitHub's limits; use Git LFS or a linked, versioned research artifact release for necessary files too large for ordinary Git. Do not silently discard primary experimental evidence.

The [experiment archive guide](experiments/README.md) explains each research-question folder, the two historical/provenance formats, and the expected reviewer audit trail.

## Baseline Utilities

The repository also contains experimental baseline runners:

```text
run-global-baseline.sh
run-startup-baseline.sh
```

Associated helper files/results are stored under:

```text
scripts/startup-baseline/
global-baseline-results/
```

These baselines are separate from the default `run-testception.sh --full` Recursive LLM workflow.

## Useful Commands

Full run with compact progress and reduced runtime overhead:

```bash
./run-testception.sh splittypie --full --fast --progress
```

Watch browser interactions:

```bash
./run-testception.sh retroboard \
  --full \
  --fast \
  --progress \
  --headed
```

Rerun only the existing Selenium 4 coverage suite:

```bash
./run-testception.sh phoenix \
  --coverage \
  --fast \
  --progress
```

Increase the Worker token budget:

```bash
TESTCEPTION_WORKER_MAX_TOKENS=3000 \
  ./run-testception.sh petclinic \
  --full \
  --fast \
  --progress
```

Increase state-local exploration iterations:

```bash
TESTCEPTION_STATE_ITERATIONS=25 \
  ./run-testception.sh petclinic \
  --full \
  --fast \
  --progress
```

Reuse one frozen crawl for an LLM comparison:

```bash
./run-testception.sh petclinic \
  --full \
  --reuse-crawl \
  --fast \
  --progress
```

## Evidence Navigation

- [Experimental archive and reproducibility guide](experiments/README.md)
- [Five-run coverage experiment (RQ1)](experiments/RQ1-five-runs/)
- [CDP collector validation](experiments/cdp-validation/)
- [Independent DevTools validation](experiments/devtools-validation/)
- [Petclinic one-action DevTools comparison](experiments/petclinic-one-action/)
- [History-context comparisons (RQ2)](experiments/RQ2-NoHist-Local-Global/)
- [Prompt/temperature studies (RQ5)](experiments/RQ5/)
- [Petclinic action-step audit (RQ6)](experiments/RQ6-petclinic/)
- [Manifest/provenance validation archive](experiments/validation/)

## Attribution

Testception builds on the DANTE crawling infrastructure and reuses parts of the original DANTE project.

Original DANTE submission material:

<https://github.com/matteobiagiola/TREL26-Submission-Material-Testception>

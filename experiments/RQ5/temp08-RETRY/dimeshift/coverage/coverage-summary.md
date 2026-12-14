# Three-Metric Coverage Summary — Dimeshift

| Metric | Result | Covered / total | Primary use |
|---|---:|---:|---|
| DANTE-compatible coverage | **35.4166%** | 56 scripts; arithmetic mean | Academic comparison with historical DANTE |
| Modern application coverage | **48.528571%** | 78,131 / 161,000 direct JS bytes | Technical effectiveness on application-owned `/scripts/` code |
| Raw bundle coverage | **49.390228%** | 311,680 / 631,056 JS bytes | Runtime/collector diagnostics |

## Dimeshift compatibility profile

Dimeshift's original DANTE configuration uses no sourcemap. It uses byte coverage and script-name exclusions. The DANTE-compatible result applies those historical filters, unions successful-test coverage per script, and reports the arithmetic mean across exercised scripts.

Modern application coverage is direct application-script byte coverage for `/scripts/` files, not source-mapped line coverage.

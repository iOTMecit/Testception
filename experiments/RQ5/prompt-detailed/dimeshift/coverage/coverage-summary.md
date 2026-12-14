# Three-Metric Coverage Summary — Dimeshift

| Metric | Result | Covered / total | Primary use |
|---|---:|---:|---|
| DANTE-compatible coverage | **23.9202%** | 56 scripts; arithmetic mean | Academic comparison with historical DANTE |
| Modern application coverage | **39.117391%** | 62,979 / 161,000 direct JS bytes | Technical effectiveness on application-owned `/scripts/` code |
| Raw bundle coverage | **50.966000%** | 321,624 / 631,056 JS bytes | Runtime/collector diagnostics |

## Dimeshift compatibility profile

Dimeshift's original DANTE configuration uses no sourcemap. It uses byte coverage and script-name exclusions. The DANTE-compatible result applies those historical filters, unions successful-test coverage per script, and reports the arithmetic mean across exercised scripts.

Modern application coverage is direct application-script byte coverage for `/scripts/` files, not source-mapped line coverage.

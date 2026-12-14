# Retroboard 2026-11-30: DANTE profile + source-map offset validation

**Scope:** Archived `test000 + test004` CDP suite reports and its later `matched-profile-validation` output; no fresh crawling, LLM planning or Selenium replay.

## 1. Matched DANTE profile

| Metric | Two-test pilot, corrected | 76-test full run |
|:--|--:|--:|
| Exclusion tokens | `i18n:__tests__` | `i18n:__tests__` |
| Covered character units | 40,584 | 45,185 |
| Known character units | 116,915 | 116,915 |
| DANTE-compatible coverage | 34.7124% | 38.6477% |

The first pilot's 50.7921% DANTE-compatible coverage used an empty exclusion configuration and is **not directly comparable** to the full run. Under the matched settings, the two-test coverage is below the 76-test coverage, as expected. Remaining independent replay/reset differences are not eliminated by matching filters alone.

## 2. Modern ALC discrepancy: same raw CDP, different source offsets

| Measurement | Covered / known | Percent |
|:--|:--|--:|
| Initial HTTP-source postprocessing | 2,235 / 2,385 | 93.710692% |
| Local-path postprocessing (before fix) | 2,198 / 2,385 | 92.159329% |
| Local-path postprocessing (after fix) | **2,235 / 2,385** | **93.710692%** |

Root cause: `coverage_postprocessor.py` read local `.js` with `Path.read_text(encoding="utf-8")`. Python's default universal-newline conversion changes CRLF to LF. The saved JavaScript contains **486 CRLF sequences**. Consequently:

- Source bytes: 3,174,915 (UTF-8 encoded size)
- Source decoded characters with original line endings: **3,170,747**
- Original decoded UTF-16 code units: **3,170,747**
- Newline-normalized code points: **3,170,261**
- Lost offset positions: **486**, causing wrong V8/source-map interval attribution.

The first standalone `independent_sourcemap_audit.py` had the same `Path.read_text()` issue, so its PASS on 2,198/2,385 did **not** constitute genuinely independent offset-validation evidence.

## 3. Actual repeatable verification

Using the original uploaded two-test CDP raw ranges and JavaScript/sourcemap assets, the following *local file-decoding corrections* were applied to a temporary copy of the postprocessor and independent auditor:

```python
# Before:
return path.read_text(encoding="utf-8")
# After:
return path.read_bytes().decode("utf-8")
```

```python
# Before:
src=Path(script).read_text(encoding='utf-8')
# After:
src=Path(script).read_bytes().decode('utf-8')
```

The corrected local-path postprocessor returned:

- **DANTE** 40,584 / 116,915 = 34.7124%.
- **Modern ALC** 2,235 / 2,385 = 93.710692%.
- **Raw bundle** 2,114,241 / 3,170,747 = 66.679587%.

The corrected independent auditor reported `PASS`, matching all 77 source-file aggregate counts and the source hash of the exact saved JS asset:

- JavaScript SHA-256 (raw, CRLF preserved): `033c8b6a30e4f24d969ea2c5afd9129406f5c71386c5715d6388e5472f39c92e`
- Source map SHA-256: `b18efbc03168a823792665e3be4384ce71f00ec17ae0173426125ef495ec2073`

The raw bundle and source maps must represent the same application version. This audit compares decoding/attribution to supplied mapping, not whether the supplied source map accurately represents upstream source or whether Selenium actions succeeded. DevTools independent execution comparison remains pending.

## 4. User-side application

See `README_TR.md`, use `apply_coverage_crlf_fix.py` followed by existing `reprocess-retroboard-two-test.sh`, then `verify_reprocessed_retroboard.py`. No Selenium run is required.

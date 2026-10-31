# Phase 2 reproducibility check

The Phase 2 runner was executed twice after the implementation commit against the fixed Phase 1 `pairs.jsonl`. SHA-256 hashes matched for `metrics.csv`, all four `scores_*.csv` files, `roc_baselines.png`, and `protocol.md`.

`runtime.csv` and `run_metadata.json` are excluded: elapsed times and timestamps are expected to differ between runs. The runner itself uses no random choices; Phase 1's saved pair stream carries the fixed-seed generated data.

The LCS unit test compares the DP result against exhaustive subsequence enumeration on 200 seeded random pairs (`seed=2002`).

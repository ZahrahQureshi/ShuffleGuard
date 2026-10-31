# Phase 6 verification

## Correctness checks

- `mvnw.cmd test` passed all 58 tests.
- On 300 seeded random bipartite graphs with up to five vertices per side, Hungarian total weight matched brute force exactly and greedy weight was at least half the optimum on every graph.
- On those 300 graph instances converted to unweighted edges, Hopcroft-Karp cardinality equaled Hungarian cardinality.
- The tight greedy construction with edge weights `1`, `1-epsilon`, `1-epsilon` produced a ratio of 0.50005 for epsilon 0.0001.
- A known permutation `[2, 0, 3, 1]` was recovered exactly; its Kendall-tau distance and crossing count were both 3.

## Benchmark protocol and measurements

Edges use `|F(a) ∩ F(b)| / |F(a)|` with `tau2 = 0.10`; fingerprints use `k=5`, winnowing window 4. Coverage is `sum(weight * left_block_length) / source_token_length`. AUC is tie-aware rank AUC over coverage scores.

The Phase 1 benchmark contains only 26 saved negatives, including one text negative. To keep the Hungarian reference run bounded, the seeded evaluation used a reservoir sample of up to 100 positives per modality and included every negative. The selected sample contained 227 pairs: 101 code positives, 25 code negatives, 100 text positives, and 1 text negative. Text AUC is therefore a diagnostic based on one negative, not a stable estimate.

| Matcher | Code AUC | Text AUC | Overall AUC | Overall mean edge-weight gap to Hungarian | Overall mean runtime (ms) |
|---|---:|---:|---:|---:|---:|
| Greedy | 0.876832 | 0.760000 | 0.801952 | 0.008655 | 0.048024 |
| Hopcroft-Karp | 0.876832 | 0.760000 | 0.801952 | 0.061295 | 0.011245 |
| Hungarian | 0.877228 | 0.760000 | 0.802143 | 0.000000 | 0.102357 |

Greedy remained close to the maximum-weight reference in this sample; Hopcroft-Karp optimizes cardinality, so its total edge weight can be lower. Timing is a single seeded run and should be read as descriptive only. Full modality-level values are in `matcher_comparison.csv`.

The saved shuffle example is reported at the selected CDC block granularity. Its injector permutation refers to the original Phase 1 blocks, so the two permutations need not have the same length. The separate known-permutation check confirms the shuffle report's Kendall-tau calculation when block identities align exactly.

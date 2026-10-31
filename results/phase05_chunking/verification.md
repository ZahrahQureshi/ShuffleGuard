# Phase 5 verification

The workspace corpus contains 40 unique documents. It is smaller than the requested 100 unique documents, so 100 seeded perturbation trials sampled these documents with replacement. Token blocks are compared exactly as token lists; raw whitespace/comments are normalized by the Phase 1 tokenizers.

| Method | Modality | Unchanged blocks after insertion | After deletion | After shuffle | Non-overlap insertion mismatches | Mean resync distance | Resync within one rolling window |
|---|---|---:|---:|---:|---:|---:|---:|
| cdc_m3_q16 | code | 0.947115 | 0.951533 | 0.880455 | 35 | 20.043478 | 0.065217 |
| cdc_m3_q16 | text | 0.992188 | 0.992188 | 0.883821 | 1 | 22.625000 | 0.000000 |
| cdc_m3_q32 | code | 0.962604 | 0.950738 | 0.858108 | 31 | 26.021739 | 0.054348 |
| cdc_m3_q32 | text | 0.950893 | 0.943452 | 0.833761 | 4 | 46.375000 | 0.000000 |
| cdc_m3_q64 | code | 0.934037 | 0.928173 | 0.802764 | 47 | 37.750000 | 0.043478 |
| cdc_m3_q64 | text | 0.780754 | 0.887897 | 0.772569 | 12 | 104.000000 | 0.000000 |
| cdc_m5_q16 | code | 0.984828 | 0.973295 | 0.843125 | 28 | 22.076087 | 0.065217 |
| cdc_m5_q16 | text | 1.000000 | 0.990385 | 0.881714 | 0 | 13.125000 | 0.000000 |
| cdc_m5_q32 | code | 0.955701 | 0.958522 | 0.837054 | 36 | 34.554348 | 0.065217 |
| cdc_m5_q32 | text | 0.957386 | 0.949495 | 0.849242 | 3 | 46.000000 | 0.000000 |
| cdc_m5_q64 | code | 0.773612 | 0.829700 | 0.723867 | 125 | 86.641304 | 0.043478 |
| cdc_m5_q64 | text | 0.907738 | 0.964286 | 0.696429 | 5 | 60.375000 | 0.000000 |
| cdc_m8_q16 | code | 0.948826 | 0.933948 | 0.846470 | 36 | 26.923913 | 0.097826 |
| cdc_m8_q16 | text | 0.986235 | 0.962855 | 0.869342 | 2 | 20.875000 | 0.000000 |
| cdc_m8_q32 | code | 0.896204 | 0.900072 | 0.816459 | 58 | 46.793478 | 0.065217 |
| cdc_m8_q32 | text | 0.988636 | 0.929609 | 0.807372 | 1 | 30.000000 | 0.000000 |
| cdc_m8_q64 | code | 0.847729 | 0.837825 | 0.730132 | 85 | 61.010870 | 0.065217 |
| cdc_m8_q64 | text | 0.870536 | 0.867063 | 0.770536 | 8 | 82.250000 | 0.000000 |
| structure_m5_q32 | code | 0.985181 | 0.955192 | 0.482466 | 23 | 24.304348 | 0.130435 |
| fixed_16 | code | 0.498322 | 0.482461 | 0.469694 | 2928 | n/a | n/a |
| fixed_16 | text | 0.344196 | 0.588762 | 0.593961 | 114 | n/a | n/a |
| fixed_32 | code | 0.540817 | 0.509669 | 0.482847 | 1481 | n/a | n/a |
| fixed_32 | text | 0.327083 | 0.584028 | 0.563811 | 57 | n/a | n/a |
| fixed_64 | code | 0.529174 | 0.514796 | 0.514690 | 750 | n/a | n/a |
| fixed_64 | text | 0.291667 | 0.529167 | 0.553571 | 30 | n/a | n/a |
| line | code | 1.000000 | 0.992425 | 1.000000 | 0 | n/a | n/a |
| line | text | 1.000000 | 0.997283 | 1.000000 | 0 | n/a | n/a |
| paragraph | code | 1.000000 | 0.995782 | 1.000000 | 0 | n/a | n/a |
| paragraph | text | 1.000000 | 0.994792 | 1.000000 | 0 | n/a | n/a |

The local rolling hash stream becomes independent of the pre-edit prefix after m tokens, but actual cut positions also depend on minimum-size suppression, maximum-size forced cuts, and the next hash hit. Therefore boundary re-alignment is measured rather than claimed to happen within one window. In these trials, the selected CDC method beats fixed 32-token chunks on insertion, deletion, and shuffle stability in both modalities; it loses to line and paragraph splitting, which preserve these source files' original segments during insertion and shuffling. Selected CDC resynchronizes within one hash window in 0.065217 of code insertion trials and 0.000000 of text trials. Exact non-overlap insertion mismatches total 36 code blocks and 3 text blocks. This experiment had 40 unique workspace documents, so 100 seeded trials sampled with replacement; it did not test 100 unique documents. Shuffle results are multiset overlap, allowing edge blocks to change. See `stability.csv` for exact measurements.

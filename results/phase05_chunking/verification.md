# Phase 5 verification

The corpus has 320 extracted OpenJDK 17 source files and one public-domain text excerpt split into eligible paragraph documents. After excluding documents below the 20-token minimum, the experiment had 317 unique documents (309 code and 8 text). The 100 seeded perturbation trials selected unique documents without replacement, stratified to include the available text examples. Token blocks are compared exactly as token lists; code comments and whitespace are normalized by the Java tokenizer.

| Method | Modality | Unchanged blocks after insertion | After deletion | After shuffle | Non-overlap insertion mismatches | Mean resync distance (tokens) | Mean blocks to resync (observed/trials) |
|---|---|---:|---:|---:|---:|---:|---:|
| cdc_m3_q16 | code | 0.980651 | 0.982200 | 0.870921 | 29 | 19.771739 | 1.296296 (81/92) |
| cdc_m3_q16 | text | 0.833333 | 0.812500 | 0.631250 | 2 | 15.250000 | 1.166667 (6/8) |
| cdc_m3_q32 | code | 0.966956 | 0.937684 | 0.846981 | 74 | 102.130435 | 1.287500 (80/92) |
| cdc_m3_q32 | text | 0.937500 | 0.875000 | 0.718750 | 1 | 23.750000 | 1.000000 (4/8) |
| cdc_m3_q64 | code | 0.957460 | 0.934163 | 0.856582 | 83 | 112.260870 | 1.460526 (76/92) |
| cdc_m3_q64 | text | 0.875000 | 0.812500 | 0.783333 | 2 | 27.000000 | 1.000000 (3/8) |
| cdc_m5_q16 | code | 0.973021 | 0.965839 | 0.813123 | 26 | 20.076087 | 1.208333 (72/92) |
| cdc_m5_q16 | text | 0.916667 | 0.979167 | 0.537202 | 2 | 33.625000 | 1.400000 (5/8) |
| cdc_m5_q32 | code | 0.922458 | 0.921272 | 0.832611 | 51 | 37.902174 | 1.600000 (70/92) |
| cdc_m5_q32 | text | 0.912500 | 0.968750 | 0.762500 | 2 | 36.750000 | 1.400000 (5/8) |
| cdc_m5_q64 | code | 0.861387 | 0.869050 | 0.800787 | 82 | 58.945652 | 2.033898 (59/92) |
| cdc_m5_q64 | text | 0.833333 | 0.875000 | 0.729167 | 3 | 42.000000 | 1.000000 (2/8) |
| cdc_m8_q16 | code | 0.951239 | 0.965419 | 0.869268 | 43 | 25.826087 | 1.480519 (77/92) |
| cdc_m8_q16 | text | 1.000000 | 0.836310 | 0.683036 | 0 | 21.875000 | 1.000000 (5/8) |
| cdc_m8_q32 | code | 0.933869 | 0.927084 | 0.843073 | 57 | 41.032609 | 1.684932 (73/92) |
| cdc_m8_q32 | text | 0.975000 | 0.943750 | 0.608333 | 1 | 25.250000 | 1.250000 (4/8) |
| cdc_m8_q64 | code | 0.903336 | 0.895111 | 0.734034 | 83 | 61.739130 | 2.000000 (67/92) |
| cdc_m8_q64 | text | 1.000000 | 0.927083 | 0.650000 | 0 | 25.250000 | 1.000000 (4/8) |
| structure_m5_q32 | code | 0.969716 | 0.940859 | 0.471447 | 29 | 24.445652 | 1.312500 (80/92) |
| fixed_16 | code | 0.469525 | 0.469115 | 0.469231 | 4527 | n/a | n/a |
| fixed_16 | text | 0.255208 | 0.364583 | 0.225694 | 23 | n/a | n/a |
| fixed_32 | code | 0.504744 | 0.469514 | 0.560163 | 2292 | n/a | n/a |
| fixed_32 | text | 0.281250 | 0.375000 | 0.425000 | 11 | n/a | n/a |
| fixed_64 | code | 0.513131 | 0.482201 | 0.526212 | 1171 | n/a | n/a |
| fixed_64 | text | 0.750000 | 0.687500 | 0.625000 | 4 | n/a | n/a |
| line | code | 1.000000 | 0.983322 | 1.000000 | 0 | n/a | 1.000000 (92/92) |
| line | text | 1.000000 | 1.000000 | 1.000000 | 0 | n/a | n/a |
| paragraph | code | 1.000000 | 0.986431 | 1.000000 | 0 | n/a | 1.000000 (79/92) |
| paragraph | text | 1.000000 | 1.000000 | 1.000000 | 0 | n/a | n/a |

The rolling hash stream is identical on aligned suffix windows after m tokens, but a cut occurs only at a qualifying hash hit. With the selected min/max constraints, measured mean insertion re-sync was 1.460526 blocks for code (observed in 76/92 trials) and 1.400000 for text (5/8); deletion means were 1.500000 (78/92) and 1.333333 (3/8) blocks. These corpus measurements support the working description “boundaries re-sync within a few blocks after an edit,” but are not a worst-case bound. In this sample, selected CDC beats fixed 32-token chunks on all three stability measures for both modalities; it loses to line and paragraph splitting, which preserve their original segments. Exact insertion mismatches among non-overlapping blocks were 83 code blocks and 2 text blocks. The 100 unique selected documents comprised 92 code and 8 text documents; text consists of eligible paragraph excerpts from one Project Gutenberg work. Shuffle results use block multiset overlap, allowing edge blocks to change. See `stability.csv` for the full sweep.

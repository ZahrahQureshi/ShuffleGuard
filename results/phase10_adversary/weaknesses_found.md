# Phase 10 defender-side review

## Protocol

This run uses the shortest Phase 1 positive copy in each modality/recipe stratum that already preserves at least 20% of its source tokens, plus every saved negative. Strata whose source-to-copy overlap is below the floor are excluded before attacks (for example, full text renaming has no exact token overlap). The subset has 10 positives and 26 negatives; Phase 1 has only one unique text source and one text negative, so text estimates are especially weak. The decision threshold is the problem.md default 0.5 for every detector, with no per-detector threshold tuning. Static candidates use the same fixed seed and budget schedule. Adaptive attacks receive exactly 32 score queries per detector/pair, a maximum 80% token-change budget relative to the submitted copy, and a 20% source-token preservation floor.

The preservation proxy is multiset overlap: shared token multiplicities between original source and attacked query divided by source length. The token-change budget is max(original-copy length, attacked length) minus multiset intersection, divided by original-copy length. Reordering costs zero, as do split/merge that preserve the flattened token stream.

## Results and limits

Untouched positive detection at threshold 0.5 was: `plain_lcs` 4/10; `moss_winnowing` 4/10; `greedy_string_tiling` 5/10; `rk_kgram_set` 4/10; `pipeline_l3` 3/10; see `baseline_detection.csv` for negative false positives and modality breakdown.

- `plain_lcs`: adaptive detection at 80% budget was 0.0% (0/10); false-positive rate on the saved negatives was 23.1%.
- `moss_winnowing`: adaptive detection at 80% budget was 0.0% (0/10); false-positive rate on the saved negatives was 0.0%.
- `greedy_string_tiling`: adaptive detection at 80% budget was 0.0% (0/10); false-positive rate on the saved negatives was 0.0%.
- `rk_kgram_set`: adaptive detection at 80% budget was 0.0% (0/10); false-positive rate on the saved negatives was 0.0%.
- `pipeline_l3`: adaptive detection at 80% budget was 0.0% (0/10); false-positive rate on the saved negatives was 0.0%.

These detection rates include misses already present before attack. The minimum-budget table marks those as `already_below_threshold`; it does not count them as attacker-caused evasions. For initially detected pairs, the adaptive run reduced scores below threshold for the recorded minimum budgets; the same-direction result for the repeated `code_pos_0` case under seed 138 is retained in the JSONL log. The Phase 8 bound only lower-bounds token edits needed to hit every disjoint 17-token run. Its fraction uses source length, while observed budgets use submitted-copy length, and the generic attacks do not establish that every disjoint run was hit. The comparison is therefore descriptive and no empirical score drop is treated as a violation of that narrower theorem. It is not an end-to-end score guarantee; reorder-only attacks and misses caused by the initial pipeline are outside that statement.

Static and adaptive trials mutate token sequences; this does not guarantee syntactically valid Java or semantic equivalence after dead-code insertions and substitutions. The multiset preservation proxy measures retained surface tokens, not program behavior or meaning. Re-running `code_pos_0` with seed 138 is recorded as `repeat_seed` in the JSONL log and uses the same query count and budget. The experiment is a limited benchmark probe, not a robustness guarantee.

## Operations implemented

The mutation operators include block shuffling, consistent identifier/content-word renaming, random junk insertion, tokenized dead-code insertion, copied-token insertion from same-modality negative documents, synonym/token substitution, split/merge identity perturbations, within-block token reorder, light synonym-style edits, and deletion. The adaptive attacker observes only the scalar score when deciding whether to keep a proposal; budget/preservation are enforced locally.

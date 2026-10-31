# Phase 11 tuning audit

No Phase 11 parameter was selected by optimizing held-out scores. F1 uses the fixed 0.5 threshold from `docs/problem.md`; Phase 2/7 best-F1-in-sample thresholds are not reused. Partition roles were reconstructed from the Phase 1 manifest and cross-checked against its saved per-modality counts and no-leakage statistics (see `heldout_split_audit.csv`). The current repository has changed since Phase 1, so its present-day file list was not used to recreate the old split.

- L1 k/w/τ1: `results/phase04_l1/chosen_params.json` states selection used index-only self-queries and τ1=1; held-out pairs were used only afterward for evaluation.
- CDC parameters: `results/phase05_chunking/chosen_chunk_params.json` records a stability/granularity tradeoff on 317 unique documents and perturbation trials, not benchmark score optimization.
- τ2: fixed to 0.10 in Phase 6 and carried into Phase 7; the Phase 6 source declares it as a constant and does not search over it.
- Baseline score files were generated in Phase 2 across all benchmark pairs, but Phase 11 only joins exact held-out pair IDs and fixes θ=0.5.

## Relevant Git history

```text
a792afe 2026-10-31 phase07: implement exact DP scoring
0ad3bff 2026-10-31 results: record phase05 resync and phase06 matching
9b652b4 2026-10-31 phase06: implement block matching
30a5fbb 2026-10-31 results: record phase05 chunking
ae3de43 2026-10-31 results: record phase04 L1 sweep
913db6e 2026-10-31 phase03: randomized hashing
abb2517 2026-10-31 phase00: setup

```

The split is held out from the document index, but the corpus is small and positive variants reuse four original source documents (three code, one text). This report therefore does not claim independent-source generalization.

The `no_normalization` ablation bypasses the Phase 3 normalizer on Phase 1 token arrays. Phase 1 loading had already tokenized the input and applied tokenizer cleanup, so this is not a raw-file/no-preprocessing comparison. Sensitivity runs use a stratified subset of up to 100 positive pairs per recipe plus all 26 negatives (1,226 pairs); main and ablation tables use all 4,026 pairs. Bootstrap intervals resample source-document groups to reduce pseudo-replication, but there are only four positive source documents, which is insufficient for broad generalization claims. Text intervals are degenerate because there is one positive source and one negative query document.

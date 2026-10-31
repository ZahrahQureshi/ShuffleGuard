# Claims supported by the current repository

These replace the earlier planned targets. They state only what the current
proofs and saved experiments support. Evidence paths are listed with each
claim; no unrun latency or adversary result is asserted.

## Claim 1 — Conditional shared-run recall certificate

For identical normalized tokenization and hash settings, any shared contiguous
run of at least 17 tokens produces a shared L1 fingerprint at `k=10,w=8` and
passes the L1 count threshold `tau1=1`. This is the threshold-stage guarantee.
Top-C ranking is a separate stage that can remove the source when its rank is
below the cap. Current saved parameter examples cap the list at 12 code
documents and 2 text documents; the demo defaults C to the database size and
lets the user change it. Production token symbols are assigned by an exact
dictionary; distinct tokens receive distinct IDs while the vocabulary is
smaller than the modulus. The Phase 3 random-base collision bound applies
under that dictionary assumption.

**Evidence:** `docs/proofs/main_theorem.md`, `docs/proofs/winnowing_guarantee.md`,
`src/test/java/shuffleguard/l1/WinnowerTest.java`, and
`results/phase04_l1/verification.md`.

## Claim 2 — Shuffle-only benchmark comparison

On the saved Phase 1 benchmark's `SHUFFLE_ONLY` rows, Phase 7's L3 pipeline
scored AUC 1.000000 and in-sample best-threshold F1 1.000000, while plain LCS
scored AUC 0.812356 and F1 0.991098. These values describe this generated
benchmark only; they do not establish performance on external plagiarism data.
The full benchmark has 4,000 positives and only 26 negatives, including one
text negative, and its best F1 thresholds are selected in-sample.

**Evidence:** `results/phase07_dp/pipeline_vs_baselines.csv` and
`results/phase07_dp/verification.md`.

## Claim 3 — Observed CDC re-synchronization in sampled edits

In Phase 5's fixed-seed, no-replacement sample, selected CDC showed conditional
mean re-synchronization after insertion of 1.461 blocks for code (76/92 trials)
and 1.400 for text (5/8 trials), and after deletion of 1.500 blocks for code
(78/92) and 1.333 for text (3/8). These means include only trials with an
observed non-terminal re-sync; other trials did not reach a matching boundary
before EOF. They are empirical and do not imply a worst-case bound.

**Evidence:** `results/phase05_chunking/stability.csv`,
`results/phase05_chunking/verification.md`, and
`docs/proofs/boundary_resynchronization.md`.

## Not claimed yet

There is no supported end-to-end recall guarantee for all edits, no established
adversarial budget bound for forcing the final score below threshold, and no
latency claim for a large database. The Phase 8 adversary note proves only a
narrow run-hitting statement and records why it does not transfer to the final
score. Phase 10 must evaluate adaptive black-box evasion before robustness
against such an adversary is claimed.

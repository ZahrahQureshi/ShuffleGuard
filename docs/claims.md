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
documents and 2 text documents; the CLI defaults C to the database size and
accepts `--top-c`. The Swing Check tab uses the database-size default and has
no top-C control. Production token symbols are assigned by an exact
dictionary; distinct tokens receive distinct IDs while the vocabulary is
smaller than the modulus. The Phase 3 random-base collision bound applies
under that dictionary assumption.

**Evidence:** `docs/proofs/main_theorem.md`, `docs/proofs/winnowing_guarantee.md`,
`src/test/java/shuffleguard/l1/WinnowerTest.java`, and
`results/phase04_l1/verification.md`.

## Claim 2 — Held-out benchmark comparison

On the generated Phase 1 benchmark at a fixed 0.5 threshold, the mean of five
ShuffleGuard runs had AUC 0.782273 (source-cluster bootstrap 95% CI
0.669126--0.993712) and F1 0.667026. Its paired AUC-difference interval
included zero against each of plain LCS, MOSS-style winnowing, GST, and naive
Rabin--Karp. The results do not establish superiority over these baselines or
generalization to external plagiarism data. The benchmark contains 4,000
positive variants from four source documents and 26 negatives, including one
text query.

**Evidence:** `results/phase11_eval/main_table.csv`,
`results/phase11_eval/significance.csv`, and
`results/phase11_eval/tuning_audit.md`.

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

## Claim 4 — Limited adaptive-attack observation

In Phase 10's selected sample (10 eligible positives, all 26 negatives), the
adaptive attack's detection rate at an 80% budget cap was 0/10 for each of the
five detectors. This includes positives already below threshold before an
attack and does not imply that every attack caused evasion. The mutation
preservation metric counts surface-token overlap, not semantic preservation;
no adversarial robustness guarantee is claimed.

**Evidence:** `results/phase10_adversary/weaknesses_found.md`,
`results/phase10_adversary/evasion_curves.csv`, and
`results/phase10_adversary/run_metadata.json`.

## Not claimed

There is no unconditional end-to-end recall guarantee for all edits, no
established lower bound on the budget needed to push the implemented final
score below threshold, and no workload-independent latency guarantee. Phase 9
uses a seeded synthetic corpus for its scaling benchmark. Phase 10's limited
adaptive sample is not a robustness guarantee.

## Interface scope

The Swing application (`src/main/java/shuffleguard/ShuffleGuardApp.java`) has
three tabs: **Compare Files**, **Check a New File**, and **Paste Text**. Paste
Text compares two or more in-memory text/code entries with the same
`CompareFilesService` scores as file comparison and opens the same matched-span
detail view. The command-line interface (`src/main/java/shuffleguard/Main.java`)
supports ingest, check, delete, and rebuild; pairwise baseline tables, colored
matched-span views, and pasted-text entry are Swing-only features. Neither
interface reads Word or PDF files directly.

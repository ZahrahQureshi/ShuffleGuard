# Falsifiable Claims

These are the three claims the ShuffleGuard paper makes.  Each is stated
precisely enough to be falsified by the named experiment.

---

## Claim 1 — Recall under Adversarial Copy Operations

**Statement**: Under the full copy operation set (shuffle, rename, junk insert,
small edits) with budget α ≤ 0.30, ShuffleGuard achieves **recall ≥ 90 %**
at **precision ≥ 80 %** on the synthetic benchmark corpus.

**Experiment**: `experiments/Claim1RecallBenchmark.java`  
**Results directory**: `results/phaseXX_claim1/`  
**Falsified if**: the confusion matrix in `results/phaseXX_claim1/metrics.csv`
shows recall < 0.90 or precision < 0.80 at threshold θ = 0.50.

**Assumption**: The synthetic corpus (generated with `seed.claim1` from
`configs/seeds.properties`) is representative of realistic document pairs
under the stated copy operations.  No claim is made about recall on
hand-crafted adversarial examples.

---

## Claim 2 — Robustness vs. Baseline (Shuffle + Junk Benchmark)

**Statement**: On documents subjected to block shuffling followed by 30 %
junk insertion, ShuffleGuard's F₁ score exceeds that of a plain Rabin-Karp
fingerprint baseline (no CDC, no bipartite matching, Jaccard similarity) by
**≥ 15 percentage points**.

**Experiment**: `experiments/Claim2BaselineComparison.java`  
**Results directory**: `results/phaseXX_claim2/`  
**Falsified if**: `results/phaseXX_claim2/comparison.csv` shows the F₁
difference < 0.15 at any threshold that is optimal for either system.

**Assumption**: Both systems use the same tokenizer and the same corpus
(seed `seed.claim2`).  The baseline is given its best threshold.

---

## Claim 3 — Real-Time Latency

**Statement**: For documents of up to 50,000 tokens and an index of 1,000
documents, the **median end-to-end query latency is ≤ 500 ms** on the
hardware described in `results/phase00_setup/env_report.json`.

**Experiment**: `experiments/Claim3LatencyBenchmark.java`  
**Results directory**: `results/phaseXX_claim3/`  
**Falsified if**: the median latency in `results/phaseXX_claim3/latency.csv`
exceeds 500 ms on that hardware profile.

**Assumption**: Latency is measured on a warm JVM (after one full warm-up
pass) with no competing processes on the machine.  The bound is relative to
the hardware in `env_report.json`; it is not a universal guarantee.

**Note on hardware dependence**: if the experiment is run on different
hardware, update Claim 3 to state the new latency bound and hardware profile.
Do not report the 500 ms figure without also referencing the matching
`env_report.json`.

---

## Phase 5 Observation — Boundary Re-synchronization

**Working description**: boundaries re-sync within a few blocks after an edit.
Among trials where a non-terminal matching boundary was observed, selected CDC
averaged 1.461 blocks after insertion (76/92 trials) and 1.500 after deletion
(78/92) for code; text means were 1.400 (5/8) and 1.333 (3/8), respectively.
These are conditional sample means, not worst-case guarantees; other trials did
not produce a matching non-terminal boundary before EOF. The measurement
definition and limitations are in
`docs/proofs/boundary_resynchronization.md`; trial-level aggregate data is in
`results/phase05_chunking/stability.csv`.

**Falsified if**: a rerun of the fixed-seed Phase 5 experiment reports a mean
above 3 blocks for any edit operation and modality. The separate m-token
property test concerns alignment of hash cut decisions when min size is 1 and
there is no finite maximum; it does not bound the wait to the next sparse hash
hit.

---

## Summary Table

| # | Claim | Metric | Threshold | Experiment |
|---|-------|--------|-----------|------------|
| 1 | Recall under α ≤ 0.30 | Recall, Precision | R ≥ 0.90, P ≥ 0.80 | `Claim1RecallBenchmark` |
| 2 | F₁ vs. RK baseline | ΔF₁ | ≥ 0.15 | `Claim2BaselineComparison` |
| 3 | Query latency | Median latency | ≤ 500 ms | `Claim3LatencyBenchmark` |

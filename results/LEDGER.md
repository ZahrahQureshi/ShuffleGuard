# ShuffleGuard — Results Ledger

One section per phase.  Every number referenced in a write-up must trace to a
file listed here.  Do not invent figures.

---

## Phase 00 — Formalization & Repo Setup

**Date**: 2026-10-31
**Commit**: `abb2517` (phase00: setup)

### Saved files

| File | Description |
|------|-------------|
| `results/phase00_setup/env_report.json` | JVM version, OS, CPU cores, max heap, network reachability |
| `docs/problem.md` | Formal definitions: document, block, copy ops, S(A,B), threshold |
| `docs/threat_model.md` | Adversary model: capabilities, black-box observability, budget α |
| `docs/claims.md` | Three falsifiable paper claims with named experiments |
| `configs/seeds.properties` | Fixed random seeds for all experiments |

### One-line findings

- Maven Wrapper (mvnw.cmd) downloads Maven 3.9.6 on first run — no manual install needed.
- All three claims are falsifiable: each references a named experiment class and a results directory.
- S(A,B) is explicitly asymmetric (containment-based); S(A,B) ≠ S(B,A) documented in problem.md.
- Network access: see `env_report.json` → `network_access` field.
- Java version: see `env_report.json` → `java_version` field.

---

*(Future phases append below this line)*

## Phase 01 — Corpus & Ground-Truth Generator

**Date**: 2026-10-31
**Phase commit**: `4859df8` (`phase01: corpus`)

### Saved files

| File | Description |
|------|-------------|
| `src/main/java/shuffleguard/corpus/CorpusLoader.java` | Recursive UTF-8 loader filtered by file extension |
| `src/main/java/shuffleguard/corpus/CorpusSplit.java` | Fixed-seed disjoint index, positive-source, and negative-query partitions |
| `src/main/java/shuffleguard/inject/PlagiarismInjector.java` | Shuffle, identifier/content-word rename, junk, deletion, and edit operations |
| `src/main/java/shuffleguard/experiments/Phase01Corpus.java` | Reproducible benchmark generator and audit output |
| `results/phase01_corpus/dataset_card.md` | Corpus source, recipe, license, and scope notes |
| `results/phase01_corpus/stats.json` | Pair counts by modality/recipe, length summaries, split checks, observed negative-span bound |
| `results/phase01_corpus/benchmark_manifest.csv` | Pair IDs, labels, recipe parameters, seeds, and ground truth |
| `results/phase01_corpus/pairs.jsonl` | Tokenized source/copy pairs, true block permutation, token alignment |
| `results/phase01_corpus/length_histogram.png` | Token length histogram rendered with Java ImageIO |
| `results/phase01_corpus/sample_audit.md` | Twenty sample pairs per recipe, paired token excerpts, seeded replay and alignment checks, negative-span audit |
| `results/phase01_corpus/run_metadata.json` | Generator git hash, UTC timestamp, seed file, target size |

### One-line findings

- PAN and Project Gutenberg listings were reachable in search, but direct corpus download failed due to DNS/network resolution; the checked-in Java sources and Markdown docs were used as the explicit offline fallback.
- `stats.json` records 2,000 generated positives per modality, while unique filtered negative counts are corpus-limited (25 code, 1 text); the benchmark is a generator smoke set, not a representative corpus.
- The index, positive-source, and negative-query splits have no document ID leakage; every saved negative was checked and the maximum common contiguous token span observed was 8.
- The first 20 injected pairs for each recipe were replayed from their saved seed and source tokens; copy tokens, permutations, and token-to-block annotations matched with zero sampled failures. Side-by-side token excerpts and per-recipe counts are in `sample_audit.md`.
- `mvnw.cmd test` passed before generation; the PNG was produced using the standard Java image API, so the optional JFreeChart path was skipped.

## Phase 02 — Baselines

**Date**: 2026-10-31
**Phase commit**: `dd047b7` (`phase02: implement baselines`)

### Saved files

| File | Description |
|------|-------------|
| `src/main/java/shuffleguard/baseline/Detector.java` | Common `score` and ranked `query` interface |
| `src/main/java/shuffleguard/baseline/PlainLcsDetector.java` | Exact standard LCS DP, normalized by source token count |
| `src/main/java/shuffleguard/baseline/MossStyleDetector.java` | Token 5-gram winnowing with window 4 |
| `src/main/java/shuffleguard/baseline/GreedyStringTilingDetector.java` | Greedy String Tiling with minimum match length 8 |
| `src/main/java/shuffleguard/baseline/RabinKarpSetDetector.java` | Set overlap over token 5-gram rolling hashes |
| `src/main/java/shuffleguard/experiments/Phase02Baselines.java` | Benchmark scoring, metrics, ROC, runtime, and metadata writer |
| `src/test/java/shuffleguard/baseline/BaselineDetectorTest.java` | Hand-made cases and 200 seeded LCS/brute-force comparisons |
| `results/phase02_baselines/metrics.csv` | AUC and in-sample best-threshold precision, recall, F1 per detector/recipe |
| `results/phase02_baselines/roc_baselines.png` | ROC curves for all four detectors |
| `results/phase02_baselines/scores_*.csv` | Per-pair detector scores |
| `results/phase02_baselines/runtime.csv` | Total and mean per-pair scoring time |
| `results/phase02_baselines/protocol.md` | Metric definitions, evaluation scope, and limitations |
| `results/phase02_baselines/run_metadata.json` | Input, parameters, code hash, and timestamp |
| `results/phase02_baselines/reproducibility.md` | Hash-comparison check across repeated score/metric/ROC runs |

### One-line findings

- All four detectors pass identical/disjoint hand cases; LCS drops on a half-shuffled equal-length case, and its standard DP matched a brute-force subsequence enumerator on 200 seeded random pairs.
- `mvnw.cmd test` passed; the Phase 1 benchmark was scored in full by all detectors.
- The Phase 1 class imbalance and limited hard-negative count constrain precision/recall interpretation; best thresholds are selected on the same rows and are in-sample.
- Metrics, pair scores, ROC image, and protocol reproduced byte-for-byte on a repeated run; runtime measurements vary with machine load.

## Phase 03 — Normalization & Randomized Rabin-Karp

**Date**: 2026-10-31
**Phase commit**: `913db6e` (`phase03: randomized hashing`)

### Saved files

| File | Description |
|------|-------------|
| `src/main/java/shuffleguard/hashing/Normalizer.java` | Toggleable code and text normalization |
| `src/main/java/shuffleguard/hashing/NormalizationOptions.java` | Per-step normalization switches |
| `src/main/java/shuffleguard/hashing/RandomizedRabinKarp.java` | Seeded prime/base selection, O(1) sliding update, O(n) k-gram hashing |
| `src/main/java/shuffleguard/hashing/DoubleRabinKarp.java` | Independent double-hash mode |
| `src/main/java/shuffleguard/hashing/TokenEncoder.java` | Injective field-symbol encoding for each comparison vocabulary |
| `src/test/java/shuffleguard/hashing/RandomizedRabinKarpTest.java` | 10,000 rolling/direct checks and normalization/double-hash cases |
| `src/main/java/shuffleguard/experiments/Phase03Hashing.java` | Collision and normalization-ablation experiment |
| `docs/proofs/rolling_hash.md` | Polynomial root-bound derivation and rolling update |
| `results/phase03_hashing/collision_experiment.csv` | Single/double empirical collisions vs bounds by k, modulus, corpus size |
| `results/phase03_hashing/collision_vs_bound.png` | Collision rates and theoretical bounds |
| `results/phase03_hashing/normalization_ablation.csv` | Baseline-style overlap with each normalization toggle on/off |
| `results/phase03_hashing/verification.md` | Verification results and experiment scope |
| `results/phase03_hashing/run_metadata.json` | Seed, settings, code hash, and timestamp |

### One-line findings

- All measured single-hash rates were at or below `k/p`, and all double-hash rates were at or below `(k/p)^2` across the tested settings; see `verification.md` and `collision_experiment.csv`.
- Direct recomputation matched rolling updates on 10,000 seeded random windows; renamed identifiers normalized to identical token sequences and hashes.
- Normalization ablations were measured on controlled code and text pairs; effects are recorded in `normalization_ablation.csv`.
- `mvnw.cmd test` passed; the collision experiment uses distinct synthetic k-grams, three moduli, three k values, three corpus sizes, and fixed seeded base samples.

## Phase 04 — Level 1 Document Fingerprints & Candidate Filter

**Date**: 2026-10-31
**Phase commit**: `81877ff` (`phase04: implement L1 filter`)

### Saved files

| File | Description |
|------|-------------|
| `src/main/java/shuffleguard/l1/Winnower.java` | Rightmost-minimum winnowing over Phase 3 rolling hashes |
| `src/main/java/shuffleguard/l1/InvertedFingerprintIndex.java` | Compact fingerprint postings with document ordinals and counts |
| `src/main/java/shuffleguard/l1/Candidate.java` | Ranked candidate and shared-fingerprint count |
| `src/main/java/shuffleguard/experiments/Phase04L1.java` | Index-only parameter selection, benchmark sweep, and artifact writer |
| `src/test/java/shuffleguard/l1/WinnowerTest.java` | 5,000 planted-run property cases and index/tie checks |
| `docs/proofs/winnowing_guarantee.md` | Shared-run guarantee, greedy choice, and rightmost tie rule |
| `results/phase04_l1/sweep.csv` | Recall, candidate fraction, and index size across 96 settings |
| `results/phase04_l1/recall_vs_candidates.png` | Candidate fraction vs positive filter recall |
| `results/phase04_l1/chosen_params.json` | Index-only selected parameters and guarantee run length |
| `results/phase04_l1/verification.md` | Property-test, held-out benchmark, and leakage/tuning checks |
| `results/phase04_l1/run_metadata.json` | Phase 1 input, seed, code hash, and timestamp |

### One-line findings

- The 5,000 planted-run property cases produced no counterexample; all 2,678 benchmark positives with a normalized shared run meeting the selected 17-token guarantee retained their true source.
- Chosen settings were selected from index documents only (`k=10`, `w=8`, `tau1=1`, `top-C=DB size`); benchmark recall was 0.884 for code and 0.500 for text, with mean candidate fractions 0.332 and 0.250 respectively. Positive pairs without a 17-token shared run are outside the guarantee.
- `mvnw.cmd test` passed; index payload-size estimates exclude JVM map/list object overhead.

## Phase 05 — Content-Defined Chunking

**Date**: 2026-10-31
**Phase commits**: `0d84883` (`phase05: content-defined chunking`), `9352171` (`phase05: expand corpus and verify resync`), `6b26e86` (clarify chart labels), `954aaa7` (report resync coverage)

### Saved files

| File | Description |
|------|-------------|
| `src/main/java/shuffleguard/core/ContentDefinedChunker.java` | Seeded rolling-hash CDC with min/max bounds and optional Java class/member boundary hints |
| `src/main/java/shuffleguard/core/Chunker.java` and implementations | Pluggable CDC, fixed-size, line, and paragraph chunkers |
| `src/main/java/shuffleguard/core/BlockFingerprints.java` | Per-block winnowed fingerprint sets using the Phase 4 winnower |
| `src/main/java/shuffleguard/experiments/Phase05Chunking.java` | Seeded insert/delete/shuffle stability sweep, baselines, charts, and verification report |
| `src/test/java/shuffleguard/core/Phase05ChunkerTest.java` | CDC bounds/reconstruction, structural cuts, and block fingerprint tests |
| `corpus/phase05/` | 320 OpenJDK 17 Java source files with preserved headers, SHA-256 manifest, and Project Gutenberg public-domain excerpt |
| `docs/claims.md`, `docs/proofs/boundary_resynchronization.md` | Empirical few-block observation, definition, and m-token predicate argument |
| `results/phase05_chunking/stability.csv` | Stability, granularity, and resynchronization measurements across CDC and split baselines |
| `results/phase05_chunking/stability_vs_baselines.png` | Stability comparison chart |
| `results/phase05_chunking/block_size_distribution.png` | Chosen CDC block-size distribution chart |
| `results/phase05_chunking/chosen_chunk_params.json` | Selected parameters and measured tradeoff scores |
| `results/phase05_chunking/block_fingerprint_counts.csv` | Per-document/per-block fingerprint counts |
| `results/phase05_chunking/verification.md` | Trial coverage, exact block comparisons, mismatch counts, and resynchronization limitation |
| `results/phase05_chunking/run_metadata.json` | Seed, input size, trial count, and source revision metadata |

### One-line findings

- The expanded corpus has 320 OpenJDK 17 source files and one public-domain text excerpt; 317 documents passed the 20-token eligibility filter (309 code and 8 text paragraph excerpts). The 100 seeded stability trials used 100 unique documents without replacement (92 code, 8 text).
- Selected code parameters are `m=3, q=64, min=8, max=64`; text uses `m=5, q=32, min=8, max=64`. Among trials with observed non-terminal re-sync, insertion means were 1.461 blocks (76/92 code) and 1.400 (5/8 text); deletion means were 1.500 (78/92) and 1.333 (3/8). These are conditional sample means, not worst-case bounds.
- The min-1/no-max property test passed 500 seeded insertions and 500 deletions for suffix cut-decision alignment after m tokens. This does not guarantee a physical hash-trigger boundary within m tokens.
- In these trials, CDC beat fixed 32-token chunks on insertion, deletion, and shuffle stability; line and paragraph splitting scored higher. Details and failures are recorded in `verification.md` and `stability.csv`.
- `mvnw.cmd test` passed all 58 tests after the Phase 5 and Phase 6 additions.

## Phase 06 — Level 2 Bipartite Block Matching

**Date**: 2026-10-31
**Phase commit**: `9b652b4` (`phase06: implement block matching`)

### Saved files

| File | Description |
|------|-------------|
| `src/main/java/shuffleguard/matching/BlockMatchGraph.java` | Thresholded containment-weight graph from block fingerprint sets |
| `src/main/java/shuffleguard/matching/GreedyMatcher.java` | Descending-weight greedy matching |
| `src/main/java/shuffleguard/matching/HopcroftKarpMatcher.java` | Maximum-cardinality matching on thresholded edges |
| `src/main/java/shuffleguard/matching/HungarianMatcher.java` | Maximum-weight reference with dummy unmatched assignments |
| `src/main/java/shuffleguard/matching/BlockCoverage.java`, `ShuffleReport.java` | Containment-weighted source coverage, permutation, Kendall tau, crossings |
| `src/main/java/shuffleguard/experiments/Phase06Matching.java` | Seeded Phase 1 benchmark AUC, quality, runtime, and shuffle-report experiment |
| `src/test/java/shuffleguard/matching/MatchingTest.java` | 300 brute-force graph comparisons, greedy bound, HK cardinality, known permutation |
| `docs/proofs/greedy_matching.md` | One-half greedy guarantee and tight example |
| `results/phase06_matching/matcher_comparison.csv` | AUC, coverage, edge-weight/coverage gaps, and runtime by matcher/modality |
| `results/phase06_matching/greedy_vs_optimal_gap.png` | Mean edge-weight gap to Hungarian reference |
| `results/phase06_matching/shuffle_report_examples.json` | Actual matched block permutation and known-permutation property example |
| `results/phase06_matching/verification.md` | Correctness evidence, protocol, metrics, and benchmark limitations |
| `results/phase06_matching/run_metadata.json` | Input, seed, thresholds, sample size, source revision, and timestamp |

### One-line findings

- Greedy was within 0.008655 mean edge weight of Hungarian overall; Hopcroft-Karp's mean gap was 0.061295 because it maximizes cardinality, not weight. Overall sampled AUCs were 0.801952 (greedy/HK) and 0.802143 (Hungarian).
- The Phase 1 benchmark has only 26 negatives (one text); the seeded evaluation scored 227 pairs (201 positives and all 26 negatives), so text AUC is only a diagnostic. Runtime is a single descriptive run.
- All 300 seeded tiny-graph checks passed: Hungarian equaled brute force, greedy met the half-optimum bound, and Hopcroft-Karp matched Hungarian cardinality on unweighted graphs. The known four-block permutation recovered Kendall tau 3.

## Phase 07 — Level 3 Exact DP on Matched Pairs

**Date**: 2026-10-31
**Phase commit**: `a792afe` (`phase07: implement exact DP scoring`)

### Saved files

| File | Description |
|------|-------------|
| `src/main/java/shuffleguard/dp/LcsReference.java` | Full-table LCS reference with alignment recovery |
| `src/main/java/shuffleguard/dp/HirschbergLcs.java` | Linear-workspace Hirschberg LCS alignment |
| `src/main/java/shuffleguard/dp/SmithWaterman.java` | Local alignment with match/mismatch/gap scores and recovered region |
| `src/main/java/shuffleguard/matching/Level3Scorer.java` | Exact matched-block LCS coverage plus fingerprint-only fallback |
| `src/main/java/shuffleguard/experiments/Phase07Dp.java` | DP space/time sweep and full benchmark AUC/F1 comparison |
| `src/test/java/shuffleguard/dp/LcsAlgorithmsTest.java` | 1,000 seeded reference/Hirschberg comparisons and alignment validity checks |
| `src/test/java/shuffleguard/matching/Level3ScorerTest.java` | Matched-pair-only coverage and fingerprint fallback check |
| `docs/proofs/hirschberg_lcs.md` | LCS recurrence, Hirschberg complexity, workspace scope, and local alignment recurrence |
| `results/phase07_dp/space_time.csv` | Median runtime and exact DP payload by sequence length |
| `results/phase07_dp/memory_vs_length.png` | Reference quadratic payload vs Hirschberg linear payload |
| `results/phase07_dp/pipeline_vs_baselines.csv` | Full Phase 1 benchmark AUC and best-threshold precision/recall/F1 by recipe and modality |
| `results/phase07_dp/roc_pipeline.png` | ROC curves for L3, fingerprint fallback, and Phase 2 baselines |
| `results/phase07_dp/verification.md` | Correctness, memory scope, benchmark protocol, and shuffle comparison |
| `results/phase07_dp/run_metadata.json` | Seed, L2/L3 settings, pair count, code revision, and timestamp |

### One-line findings

- Hirschberg matched the full-table LCS length and returned a valid common-subsequence alignment on all 1,000 seeded pairs. All 61 JUnit tests passed.
- At input length 2,048, tracked DP payload was 16,793,604 bytes for the reference and 16,392 bytes for Hirschberg; these figures exclude array headers, JVM overhead, and alignment output. Runtime and memory rows are in `space_time.csv`.
- On `SHUFFLE_ONLY`, pipeline L3 reached AUC 1.000000 and F1 1.000000, above plain LCS at AUC 0.812356 and F1 0.991098. Across all pairs, pipeline L3 AUC was 0.811923, compared with 0.662726 for plain LCS and 0.816760 for the fingerprint fallback.
- The benchmark contains 4,000 positives but only 26 negatives (one text); best F1 thresholds are in-sample. The selected CDC max block size is 64 tokens, so no banded LCS variant was added.

## Phase 08 — Theory Write-up

**Date**: 2026-10-31

### Saved files

| File | Description |
|------|-------------|
| `docs/proofs/main_theorem.md` | Conditional shared-run, block-edge, and exact-credit results; assumptions, counterexamples, and limits |
| `docs/proofs/complexity.md` | Query/index and L1/L2/L3 time and space bounds, including index scan costs |
| `docs/proofs/adversary_bound.md` | Narrow run-hitting bound and idealized score arithmetic; no unsupported end-to-end evasion claim |
| `docs/claims.md` | Replaced unsupported planned claims with three evidence-backed claims and explicit limitations |
| `src/test/java/shuffleguard/theory/Phase08TheoryTest.java` | Executable edge, matching-conflict, top-C, and shared-run counterexamples |
| `results/phase08_theory/proof_checks.json` | JUnit result and statement-by-statement proof/check status |

### One-line findings

- `.\\mvnw.cmd test` passed all 65 tests, including 5,000 L1 shared-run cases, 1,000 Hirschberg cases, and 300 tiny matching graphs.
- The recall theorem is conditional: shared 17-token runs pass the L1 count threshold before top-C, but selected caps 12/2 can prune by rank; an identical complete 8-token block creates an L2 edge but need not be selected by matching.
- The random-base hash bound assumes injective field symbols; the pre-Phase-9 follow-up replaced the lossy token hash with an exact dictionary and tested distinct IDs even for Java strings `Aa` and `BB` that share a `String.hashCode()` value.
- No end-to-end adversary budget bound is claimed. Phase 10 must evaluate adaptive evasion.

### Phase 8 follow-up before Phase 9

- Clarified in `docs/claims.md`, `docs/proofs/main_theorem.md`, and `docs/proofs/winnowing_guarantee.md` that a shared 17-token run passes the L1 count threshold, while top-C is a separate later rank cap.
- Added `DemoWindow` with configurable C; its default “C = database size” mode returns every qualifying document and custom C can be selected explicitly.
- Replaced production token `String.hashCode()` encoding in `Winnower` and both CDC paths with an exact per-instance `TokenEncoder` dictionary. The hash collision bound applies while the vocabulary is below the modulus and the same encoder is used for indexed documents and queries.
- Added a regression test using Java's colliding strings `Aa` and `BB`; their dictionary IDs remain distinct. The 24 affected JUnit tests passed (hashing, winnowing, chunking, and Phase 8 theory tests).
- Updated `results/phase08_theory/proof_checks.json` to reflect the production dictionary check. A persistent Phase 9 index must persist the dictionary with its fingerprints.

## Phase 09 — Persistent Index & Real-Time Engine

**Date**: 2026-10-31
**Implementation commit**: `5d5f519` (`phase09: add persistent realtime engine`)

### Saved files

| File | Description |
|------|-------------|
| `src/main/java/shuffleguard/realtime/SqliteShuffleGuard.java` | SQLite documents/postings, persistent exact token dictionaries, cached CDC blocks/fingerprints, ingest/check/delete/rebuild, L1 and L2/L3 timings |
| `src/main/java/shuffleguard/Main.java` | Java CLI for ingest, check, delete, rebuild, and Swing demo launch; check defaults C to database size and accepts `--top-c` |
| `src/main/java/shuffleguard/DemoWindow.java` | Swing L1 demo with full-database C default and configurable cap |
| `src/main/java/shuffleguard/experiments/Phase09Realtime.java` | Seeded scale benchmark, exact p95 writer, chart, metadata, and CLI transcript capture |
| `src/test/java/shuffleguard/realtime/SqliteShuffleGuardTest.java` | Restart in a separate CLI process, planted-copy detection, delete/rebuild, and read/ingest concurrency tests |
| `results/phase09_realtime/latency_by_db_size.csv` | Total/L1/L2+L3 p50/p95/p99, throughput, candidate count, and all-pairs LCS scan time |
| `results/phase09_realtime/latency_breakdown.png` | Latency breakdown chart |
| `results/phase09_realtime/index_size.csv` | SQLite on-disk size and build time by database size |
| `results/phase09_realtime/cli_demo_transcript.txt` | Ingest, default-C check, and custom-C CLI output |
| `results/phase09_realtime/run_metadata.json` | UTC timestamp, implementation hash, Java, OS, available processors, max heap, and benchmark settings |
| `results/phase09_realtime/verification.md` | Exact p95 values from the CSV, hardware, methodology, and benchmark limits |

### One-line findings

- `.\\mvnw.cmd test` passed all 70 tests. SQLite restart returned the same planted-copy score in a separate Java process; ingest/check, delete/rebuild, and concurrent reads during ingest passed.
- The seeded 48-token synthetic workload completed at 1k, 5k, 20k, and 100k documents. Total p95 was respectively 1.737500 ms, 0.690800 ms, 0.900300 ms, and 0.167600 ms; the exact values are repeated in `verification.md` and `latency_by_db_size.csv`.
- At 100k docs, p99 was 0.169900 ms, the one-query all-pairs plain-LCS scan took 839.199600 ms, database build took 684,798 ms, and the open SQLite index occupied 175,681,536 bytes.
- The run used Windows 11 amd64, Java 17.0.20.1, 18 available processors, and a 3968 MiB maximum JVM heap. Physical RAM was unavailable from the environment report.
- Each measured query was an exact planted document and returned one candidate. These latency results do not estimate real-world candidate fanout. The 100k size is the largest completed run, not a universal hardware limit.
- The Java-only project instruction takes precedence over Phase 9's older Python API request; no Python API was added.

## Phase 09b — Swing Demo Window

**Date**: 2026-10-31

### Saved files

| File | Description |
|------|-------------|
| `src/main/java/shuffleguard/ShuffleGuardApp.java` | Two-tab Swing app: multi-file pair comparison, persistent SQLite file list/add/remove/check, exact normalized LCS token highlights, and shuffle report detail view |
| `src/main/java/shuffleguard/CompareFilesService.java` | Reuses the existing Plain LCS, MOSS-style, CDC, greedy matching, and L3 scorer; maps normalized token alignments back to raw source offsets |
| `src/main/java/shuffleguard/realtime/SqliteShuffleGuard.java` | Added read-only database file listing used by the UI |
| `src/main/java/shuffleguard/Main.java` | `--demo` launches the new app |
| `run-demo.bat` | Windows launcher using the committed Maven Wrapper |
| `sample_data/` | Project Gutenberg text plus OpenJDK 17 Writer/FilterWriter source and hand-derived reordered/renamed examples; origins are documented in `sample_data/README.md` |
| `src/test/java/shuffleguard/CompareFilesServiceTest.java` | Real sample scoring, offset, reorder-report, and persistent-check consistency tests |
| `src/main/java/shuffleguard/experiments/Phase09bDemoRun.java` | Reproducible invocation of the production file and SQLite check services on checked-in samples |
| `results/phase09b_demo/real_output.txt` | Captured real pair scores, permutations, match counts, and measured check times |
| `results/phase09b_demo/run_metadata.properties` | UTC run timestamp, Git HEAD and dirty state, hash settings, and sample paths |
| `results/phase09b_demo/demo.sqlite` | SQLite database created from the two real source files during the sample check run |

### One-line findings

- `mvnw.cmd test` passed all 74 tests. A regression test verifies that Compare Files and the persistent Check engine use matching seeded hash parameters and return the same directed score for the same text pair.
- The Windows Swing window launched and both tabs were exercised with real files. In the first, pre-fix window, Compare Files showed Alice scores of 81.0%, 94.5%, and 83.5% with the reordered file first. That output used the old hash seed and is stale; the reversed comparison is also affected by the asymmetric source-coverage score. The final production service run with the source file first reports 75.2% ShuffleGuard, as saved in `real_output.txt`.
- The Check tab ingested real `Writer.java`, checked `Writer_reordered_renamed.java`, showed 93.3%, and displayed `Checked against 1 files in 0.05 s`. Double-click opened exact normalized-token spans. Its first-window shuffle report showed tau/crossings 12 because that window had the pre-fix comparer class. The final rebuilt service run reports tau/crossings 4 for Compare Files and check score 93.3%; its measured check time was 0.02 s (database contained two documents, one comparable code file).
- The captured production-service sample run records the Alice text pair at 75.2% and Writer code pair at 93.3%. Writer's reported block permutation has Kendall-tau 4 and crossings 4. Exact observed measurements are in `real_output.txt`.
- A detected development issue was fixed before completion: Compare Files initially used a different random hash seed from SQLite, causing a 92.2% compare score versus 75.2% Check score on the same Alice pair. The paths now share seed 9009, with a test enforcing equal scores.
- Mixed text/code indexes now filter candidates to the query's modality before applying L1 top-C. The real run indexed two documents and correctly reported one comparable file for each query; a regression test checks that the cross-modality document is not returned.
- The shuffle report describes the permutation among blocks actually matched by this greedy L2/L3 pipeline; it is not a source-language method-order parser. For the checked Writer pair, the file really does move `write(int)` after `append(char)` and rename parameters, while the comparison view reports the matched-block permutation it recovers.
- The demo uses the existing text/code normalization settings, so highlights mark normalized-token alignment spans in raw files; identifiers may be normalized into the same placeholder class. It reports current engine scores/timings rather than mock values. The non-fatal SQLite SLF4J binding notice appears on launch/test and logging falls back to no-op.

### Phase 9b follow-up — fully reversed demo pairs and 40-file Check

- Added `sample_data/text/alice_paragraphs_reversed.txt` with all nine excerpt paragraphs reversed and `sample_data/java/Writer_methods_reversed.java` with the 13 outer Writer methods/constructors reversed while retaining each member's original body and comments.
- The production Compare Files service returned, in Plain LCS / fingerprint overlap / ShuffleGuard order: Alice fully reversed = 32.8% / 93.3% / 68.0%; Writer methods reversed = 62.8% / 93.7% / 70.9%. It reported Kendall tau/crossings 91 for Alice and 65 for Writer.
- `Phase09bDemoRun` built a persistent index with 40 SHA-256-unique JDK 17 Java files and checked the reversed Writer sample. The measured Check call was 0.040 s wall time (L1 4.294 ms; L2+L3 34.678 ms; 21 candidates); building/ingesting the index took 0.429 s. This distinguishes the actual check latency from database setup time.
- Saved the run output in `results/phase09b_demo/real_output.txt` and `check_40_code_docs.txt`; `run_metadata.properties` records both reversed samples and the 40-document run. The highest returned match was Writer.java at 70.9%, followed by four other Java files at 31.6–39.2%; those are real ranked scores, not known copied pairs.

## Phase 10 — Adversary experiments

### Saved files

| File | Description |
|------|-------------|
| `src/main/java/shuffleguard/experiments/Phase10Adversary.java` | Seeded static operator combinations and fixed-query black-box score hill-climber using the actual Phase 2 baselines and Phase 7 pipeline scorer |
| `src/test/java/shuffleguard/experiments/Phase10AdversaryTest.java` | Tests multiset token-change budget and source-token preservation calculations |
| `results/phase10_adversary/baseline_detection.csv` | Untouched positive detection and negative false-positive rates at the fixed 0.5 threshold |
| `results/phase10_adversary/static_attacks.csv` | Detector × recipe × modality results for static attack budget caps 10–80%, including applied budget and preservation |
| `results/phase10_adversary/adaptive_attack_log.jsonl` | Every score query and accept/reject decision for primary and repeated-seed adaptive runs |
| `results/phase10_adversary/evasion_curves.csv` | Measured rate, FPR, preservation, and applied budget by detector and budget |
| `results/phase10_adversary/evasion_curves.png` | Static and adaptive detection-rate curves |
| `results/phase10_adversary/min_budget_table.csv` | Minimum observed threshold crossing, initial misses, and comparison with the narrow Phase 8 run-hitting bound |
| `results/phase10_adversary/weaknesses_found.md` | Protocol, measured findings, and methodological limits |
| `results/phase10_adversary/run_metadata.json` | Seed, git head, threshold, floor, budget schedule, query count, sample sizes, and detector list |

### One-line findings

- `.\\mvnw.cmd test` passed all 76 tests. The experiment used 10 eligible positives (6 code, 4 text) and all 26 negatives. It excluded two positive recipe strata whose existing copies had under 20% exact source-token overlap, so the preservation floor held for every attacked positive; this is not a full Phase 1 benchmark evaluation.
- At the unchanged 0.5 threshold, before attacks, the selected sample detected 4/10 positives for Plain LCS, 4/10 for MOSS, 5/10 for Greedy Tiling, 4/10 for Rabin–Karp set overlap, and 3/10 for the pipeline. At static 80% budget cap, detection was 0/10 for all five; mean applied change was 57.6% and mean source-token preservation was 57.8%. Static attacks used one shared candidate per pair/budget across detectors.
- With 32 score queries per detector/pair (including the initial score), adaptive detection at 80% budget was 0/10 for all detectors. Mean applied budget ranged from 3.4% (pipeline) to 20.3% (Plain LCS), and mean source-token preservation ranged from 62.5% to 77.1%. The seed-138 repeat on one code pair reached below threshold for all detectors that were initially above threshold; that single repeated pair does not establish generality.
- The Phase 8 statement only concerns edits needed to hit each disjoint 17-token run. It is not an end-to-end threshold guarantee; reorder operations do not meet its assumptions. No violation of the narrow theorem is inferred. Text evidence remains weak because Phase 1 has one source and one negative text document. Mutation-level token overlap is not proof of semantic preservation, and the code mutations may not compile.

## Phase 11 — Full evaluation and ablations

### Saved files

| File | Description |
|------|-------------|
| `src/main/java/shuffleguard/experiments/Phase11Evaluation.java` | Seeded held-out evaluation, ablations, cluster bootstrap, paired comparisons, error analysis, and parameter sensitivity |
| `results/phase11_eval/main_table.csv` | Detector × modality × recipe AUC, fixed-threshold precision/recall/F1 and 95% bootstrap intervals; five individual full-pipeline runs plus mean-of-run metrics |
| `results/phase11_eval/raw_scores.csv` | Pair scores for all four Phase 2 baselines and each of five pipeline seeds |
| `results/phase11_eval/ablation_table.csv` | Full pipeline and six component ablations with paired metric differences and intervals |
| `results/phase11_eval/ablation_raw_scores.csv` | Pair scores for every ablation and seed |
| `results/phase11_eval/significance.csv` | Paired bootstrap differences and paired score effect size (Cohen's dz) versus each baseline |
| `results/phase11_eval/error_cases.csv`, `error_analysis.md` | Up to 30 lowest-scoring false negatives and 30 highest-scoring false positives, categorized by injected recipe |
| `results/phase11_eval/sensitivity.csv`, `sensitivity_raw_scores.csv` | Sensitivity values and underlying per-pair scores for k, w, τ1, τ2, and max chunk size |
| `results/phase11_eval/sensitivity_*.png` | Five sensitivity charts; bars show ±1 standard deviation across five seeds |
| `results/phase11_eval/heldout_split_audit.csv` | Phase 1 manifest role and no-leakage audit |
| `results/phase11_eval/tuning_audit.md` | Config history, fixed threshold/parameters, source split limits, and sensitivity sample details |
| `results/phase11_eval/recompute_check.json`, `run_metadata.json` | Raw-score recomputation result and exact seeds, parameters, split, timestamp, and git head |

### One-line findings

- `mvnw.cmd test` passed all 76 tests. The experiment evaluated all 4,026 Phase 1 pairs (4,000 positive, 26 negative), using five fixed hash seeds (3141–3145), a fixed 0.5 threshold, and 2,000 bootstrap replicates. Manifest role sets matched Phase 1's saved document counts and were disjoint; the current repository was not used to recreate the historical corpus split.
- On all modalities combined, mean-of-five-run ShuffleGuard L3 metrics were AUC 0.782273, precision 0.999902, recall 0.500500, and F1 0.667026. Its AUC 95% cluster bootstrap interval was 0.669126–0.993712. Baseline AUCs: plain LCS 0.662726 (CI 0.444796–0.947600), MOSS-style 0.791279 (0.668676–1.000000), GST 0.815673 (0.717179–1.000000), and naive RK 0.785620 (0.647217–1.000000). Paired AUC difference intervals against every baseline include zero; superiority over those baselines is not established.
- Mean-of-run recall is 0.500500 at threshold 0.5. Error analysis uses each pair's mean score across five seeds; that ensemble has 2,062/4,000 positive detections (recall 0.515500), 1,938 false negatives, and no false positives among 26 negatives. The 30 lowest-scoring false negatives are saved. Error categories use generator recipe labels, not manual semantic review.
- Ablation AUCs on ALL: no normalization 0.807925, fixed chunks 0.784816, Hungarian matcher 0.780848, no L3 0.785821, Jaccard edges 0.786506, and no L1 0.730101, against full pipeline 0.782273. For several ablations the paired confidence interval spans zero; see the table. No-normalization means bypassing Phase 3 on already-tokenized Phase 1 inputs, not raw files.
- Sensitivity tested 20 settings across five seeds on 1,226 pairs (up to 100 positive examples per recipe plus all 26 negatives). Each summary points to the per-pair score CSV. These are diagnostic subset results, not replacements for the full benchmark.
- The positive set reuses four source documents (three code, one text); there is only one text negative query. Cluster bootstrap intervals reflect these groups but cannot support broad generalization claims. Some text intervals are degenerate. The benchmark has only 26 negatives, so precision and false-positive estimates are weak.
- `recompute_check.json` recomputed all 210 main-table rows from raw pair scores with maximum absolute metric error 0.000000499; passed at tolerance 0.0000011. Baseline raw scores originate in Phase 2 and are joined by exact held-out pair ID.

## Phase 12 — Paper and submission package

### Saved files

| File | Description |
|------|-------------|
| `paper/main.tex` | IEEE conference paper draft with abstract, related work, three-level method, conditional theory, experiments, adversary results, limitations, and conclusion |
| `paper/claim_audit.md` | Paper claim groups mapped to proof, implementation, and result sources |
| `paper/generated_metrics.tex` | Generated macros for abstract and protocol values from saved Phase 1, 10, and 11 results |
| `paper/tables/*.tex` | Generated final comparison, ablation, and Phase 10 budget tables |
| `paper/figures/*.png` | Fourteen plots copied from experiment outputs under `results/` by the Java asset generator |
| `src/main/java/shuffleguard/paper/PaperAssets.java` | Rebuilds generated metrics, tables, and figures from saved results |
| `Makefile` | `paper-assets` target for the Java generator |
| `docs/syllabus_mapping.md` | Course Units I–V mapped to implementation, proofs, and checks |
| `README_reproduce.md` | Java 17 environment, exact phase commands, data provenance, and reproduction limits |
| `slides_outline.md` | Ten-slide outline and two-minute real CLI demonstration script |
| `results/phase12_submission/cli_demo_transcript.txt` | Captured real CLI ingest/check output for the reversed-method Writer example |
| `results/phase12_submission/checksums.txt` | SHA-256 manifest of saved result files (manifest excludes itself) |

### One-line findings

- Phase 11 values are generated into paper macros/tables from raw-backed CSVs; the abstract uses the same overall row as `main_table.csv`. Paired AUC intervals overlap zero against all four baselines, and the draft makes no superiority claim.
- The Java paper-assets generator ran twice on unchanged inputs and produced byte-identical output files. This Windows environment has no GNU Make or LaTeX executable, so `make paper-assets` and PDF compilation could not be invoked here; the exact Maven/Java asset-generator command succeeded.
- The captured CLI demo ingested `sample_data/java/Writer.java`, checked `Writer_methods_reversed.java`, and returned a real score of 0.709199 with one candidate. Its captured call measured L1 11.594 ms and L2+L3 37.998 ms; timings vary across runs. A non-fatal SLF4J no-binding notice appeared.
- `results/phase12_submission/asset_reproducibility.txt` records a fresh Git archive of the committed Phase 12 source tree: all 19 generated metrics/table/figure files matched byte-for-byte after regeneration. GNU Make and pdflatex/xelatex were unavailable; the exact Makefile Maven/Java recipe succeeded from the clean archive, but LaTeX-to-PDF compilation remains unverified. The SHA-256 manifest hashes canonical Git-archive bytes (excluding itself) and was verified from that archive.

### Additional saved artifacts verified in final file audit

| File | Description |
|------|-------------|
| `results/phase09b_demo/check_40_code_docs.txt` | Real 40-document check output and measured query time |
| `results/phase09b_demo/demo_40_code.sqlite` | Persistent index for the 40-document demo run |
| `results/phase11_eval/error_analysis.md` | Error counts and recipe-based diagnostic categories |
| `results/phase11_eval/run_metadata.json` | Phase 11 seeds, parameters, split and run metadata |
| `results/phase11_eval/sensitivity_raw_scores.csv` | Per-pair sensitivity scores for all settings and seeds |
| `results/phase12_submission/asset_reproducibility.txt` | Clean archive regeneration and portable checksum verification record |
| `scripts/run-phase.ps1` | Maps Makefile phase numbers to the correct Java phase runner; Phase 08 runs proof tests, 09b runs its demo workflow, and 12 builds paper assets |
| `results/LEDGER.md` | This phase-by-phase artifact index |

| `results/phase12_submission/final_review.md` | External-review claims/evidence table, weak claims, reproduction scope, integrity audit, and demo-readiness assessment |

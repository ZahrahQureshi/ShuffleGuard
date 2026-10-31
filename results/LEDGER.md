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

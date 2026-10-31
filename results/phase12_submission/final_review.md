# Final external review

Review date: 2026-11-01. Source revision: see the final Git tag `submission-v1`.

## Claims against evidence

| Claim | Evidence checked | Review status |
|---|---|---|
| L1 preserves candidates for shared token runs of at least 17 tokens under the documented winnowing assumptions | `docs/proofs/winnowing_guarantee.md`; 5,000 seeded property cases; Phase 4/11 parameters (`k=10`, `w=8`, threshold `tau1=1`) | Supported conditionally for the threshold filter. The separate top-C truncation may discard a true candidate. |
| The full pipeline performs competitively on the saved held-out benchmark | `results/phase11_eval/main_table.csv`, `significance.csv`, `raw_scores.csv`, `recompute_check.json` | Evidence is limited. Mean-of-run AUC is 0.782273 (95% cluster bootstrap CI 0.669126–0.993712); paired intervals include zero versus every baseline, so superiority is not established. |
| CDC boundaries recover after edits | `results/phase05_chunking/stability.csv`, `docs/claims.md`, Phase 5 checks | Empirical only: observed average resynchronization is about 1.3–1.5 blocks in the tested settings. This is not a worst-case bound. |
| The adaptive attacker study characterizes evasion | `results/phase10_adversary/static_attacks.csv`, `adaptive_attack_log.jsonl`, `weaknesses_found.md` | Limited experiment. At 80% nominal budget, adaptive detector success was 0/10 on the selected sample. The study does not prove resistance; the repeated-seed evidence is one code pair. |
| Results and paper assets reproduce | `results/phase11_eval/recompute_check.json`, `results/phase12_submission/asset_reproducibility.txt`, clean-source test and rerun recorded for this audit | Java tests and the exact Maven/Java paper asset recipe pass. Full end-to-end regeneration of every historical phase was not performed. |

## Weak or unproven points

- The benchmark has 4,000 injected positives but only four source documents (three code, one text), and 26 negatives with one text negative query. The result cannot establish generalization to broad corpora.
- AUC intervals overlap for all pairwise baseline comparisons. There is no supported claim that ShuffleGuard beats every baseline.
- CDC resynchronization and the Phase 8 adversary lower bound are conditional/empirical as documented; neither is a universal end-to-end evasion guarantee.
- Phase 10's token-retention proxy is not semantic preservation, and some code mutations may not compile.
- Paraphrase-level semantic plagiarism, languages beyond the tested text/Java inputs, and production-scale latency/concurrency are not established.
- A paper PDF was not produced or compiled because no LaTeX engine is installed. GNU Make is also absent; its exact Maven/Java recipe was run directly.
- A Git clone was unavailable in this Windows environment because Git's MSYS process failed while creating its helper directory. Clean-source reproduction therefore used a fresh `git archive` extraction.

## Reproduction and integrity

A fresh archive of the committed source was used for `mvnw.cmd test`, Phase 11 evaluation, and the paper-asset generator. The JUnit suite passed 76 tests. Phase 11 evaluated 4,026 held-out pairs across five seeds; the raw-score recomputation checked 210 main-table rows, passed, and had maximum absolute metric error below 0.0000011. Regenerated paper metrics, tables, and 14 figures were byte-identical to the committed assets. The full historical phase chain was not rerun from zero; saved Phase 1 corpus and Phase 2 baseline scores are inputs to later evaluations.

The result ledger audit found every file under `results/` represented by an exact path or listed pattern, excluding the self-referential `checksums.txt` manifest; reverse references in the ledger also resolved. The checksum manifest covers result files using canonical Git-archive bytes, excluding itself, and is verified from a clean archive.

## Demo readiness

The Java Swing and CLI demos use the implemented detector and real sample files. Automated tests pass, and the captured CLI transcript records real score and timing output. This is ready for a course demonstration with the limitations above stated. It is not a 100%-complete empirical research submission: PDF compilation, broad external-corpus evaluation, stronger negative coverage, and independent semantic validation remain unfinished.

# Paper claim and source audit

The paper's quantitative claims are either emitted as macros/tables by `shuffleguard.paper.PaperAssets` or cite the matching Phase result file. Scores are not typed into the abstract or the generated comparison tables.

| Paper claim | Source |
|---|---|
| Abstract pair counts, mean AUC/F1, and bootstrap intervals | `results/phase11_eval/main_table.csv`; macros in `paper/generated_metrics.tex`; pair scores in `results/phase11_eval/raw_scores.csv` |
| L1 run length and threshold-stage guarantee | `docs/proofs/winnowing_guarantee.md`; `docs/proofs/main_theorem.md`; `src/test/java/shuffleguard/l1/WinnowerTest.java`; `results/phase04_l1/verification.md` |
| Random-base hash collision bound | `docs/proofs/rolling_hash.md`; `src/test/java/shuffleguard/hashing/RandomizedRabinKarpTest.java`; `results/phase03_hashing/verification.md` |
| Greedy matching half-optimum-weight statement and tight example | `docs/proofs/greedy_matching.md`; `src/test/java/shuffleguard/matching/MatchingTest.java`; `results/phase06_matching/verification.md` |
| Exact token IDs, normalization, block construction, scoring and matcher implementations | `src/main/java/shuffleguard/hashing/`; `src/main/java/shuffleguard/core/`; `src/main/java/shuffleguard/matching/`; `src/main/java/shuffleguard/experiments/Phase11Evaluation.java` |
| Selected L1 and CDC parameters and tuning protocol | `results/phase04_l1/chosen_params.json`; `results/phase05_chunking/chosen_chunk_params.json`; `results/phase11_eval/tuning_audit.md` |
| Conditional L2/L3 theorem and its assumptions | `docs/proofs/main_theorem.md`; `results/phase08_theory/proof_checks.json` |
| Complexity bounds and output-space caveat | `docs/proofs/complexity.md`; `results/phase07_dp/space_time.csv` |
| Offline corpus size, split roles, negative-span bound | `results/phase01_corpus/stats.json`; `results/phase01_corpus/dataset_card.md`; `results/phase11_eval/heldout_split_audit.csv` |
| Baselines, recipe comparison, fixed threshold and paired AUC intervals | `results/phase02_baselines/scores_*.csv`; `results/phase11_eval/main_table.csv`; `results/phase11_eval/significance.csv`; `results/phase11_eval/recompute_check.json` |
| Ablation effects and limitation of the no-normalization comparison | `results/phase11_eval/ablation_table.csv`; `results/phase11_eval/ablation_raw_scores.csv`; `results/phase11_eval/tuning_audit.md` |
| Sensitivity protocol and selected subset | `results/phase11_eval/sensitivity.csv`; `results/phase11_eval/sensitivity_raw_scores.csv`; `results/phase11_eval/run_metadata.json` |
| Phase 10 sample, query/budget settings, attack outcomes, and surface-token proxy | `results/phase10_adversary/run_metadata.json`; `results/phase10_adversary/evasion_curves.csv`; `results/phase10_adversary/weaknesses_found.md` |
| Phase 9 synthetic scaling measurements | `results/phase09_realtime/latency_by_db_size.csv`; `results/phase09_realtime/verification.md` |

The current draft contains no claim of external-corpus generalization, no claim of superiority over all baselines, and no unconditional end-to-end recall or adaptive-attack guarantee. No unsupported empirical sentence was identified in this audit. Method definitions are supported by the named implementation files; literature summaries cite the primary papers in `main.tex`'s bibliography.

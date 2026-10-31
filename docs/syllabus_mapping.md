# Syllabus mapping

| Course unit | Topic in ShuffleGuard | Source / theorem | Executable experiment or check |
|---|---|---|---|
| Unit I | Time and space analysis for indexing, candidate retrieval, matching, and L3; conditional correctness; limits of an adversary bound | `docs/proofs/complexity.md`; `docs/proofs/main_theorem.md`; `docs/proofs/adversary_bound.md` | `results/phase08_theory/proof_checks.json`; `results/phase10_adversary/` static and adaptive attacks; `src/test/java/shuffleguard/theory/Phase08TheoryTest.java` |
| Unit II | Rabin--Karp rolling hash; seeded randomized base; exact token IDs; winnowing fingerprints | `src/main/java/shuffleguard/hashing/`; `docs/proofs/rolling_hash.md`; `docs/proofs/winnowing_guarantee.md` | `results/phase03_hashing/collision_experiment.csv`; `results/phase04_l1/sweep.csv`; `src/test/java/shuffleguard/hashing/RandomizedRabinKarpTest.java`; `src/test/java/shuffleguard/l1/WinnowerTest.java` |
| Unit III | LCS dynamic programming reference; Hirschberg linear-space alignment; local alignment implementation | `src/main/java/shuffleguard/dp/`; `docs/proofs/hirschberg_lcs.md` | `results/phase07_dp/space_time.csv`; `results/phase07_dp/verification.md`; `src/test/java/shuffleguard/dp/LcsAlgorithmsTest.java` |
| Unit IV | Greedy winnowing selection and weighted greedy block matching; approximation argument | `src/main/java/shuffleguard/l1/Winnower.java`; `src/main/java/shuffleguard/matching/GreedyMatcher.java`; `docs/proofs/greedy_matching.md` | `results/phase06_matching/matcher_comparison.csv`; `results/phase06_matching/verification.md`; `src/test/java/shuffleguard/matching/MatchingTest.java` |
| Unit V | Bipartite graph construction; Hopcroft--Karp cardinality matching; Hungarian maximum-weight reference | `src/main/java/shuffleguard/matching/`; `docs/proofs/greedy_matching.md` | `results/phase06_matching/matcher_comparison.csv`; brute-force checks in `src/test/java/shuffleguard/matching/MatchingTest.java` |

The mapping identifies where each topic is implemented and checked. It does not imply a broader guarantee than the referenced proof or experiment states.

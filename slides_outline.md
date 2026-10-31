# ShuffleGuard course presentation — 10-slide outline

1. **The failure mode** — show two documents with the same material but reordered blocks; explain why a single order-sensitive score can fall.
2. **Threat model and question** — shuffling, identifier renaming, junk, deletions, and light edits; distinguish similarity scoring from a proof of plagiarism.
3. **Three-level design** — L1 fingerprints and candidate filter, L2 content-defined blocks and order-free matching, L3 exact LCS verification.
4. **Hashing and winnowing** — rolling hashes, rightmost-minimum choice, and the 17-token L1 shared-run certificate; note that top-C is separate.
5. **Content-defined blocks** — show how local hash boundaries support block recovery after insertions; report Phase 5 re-sync as conditional empirical data, not a universal bound.
6. **Bipartite matching and shuffle report** — block graph, containment weight, greedy production matching, Hungarian reference, and recovered permutation/Kendall distance.
7. **Evaluation design** — generated Java/text corpus, split audit, four baselines, five Phase 11 seeds, fixed 0.5 threshold; emphasize the small corpus.
8. **Final results and ablations** — use generated `paper/tables/main_comparison.tex` and `ablation.tex`; do not claim superiority where paired intervals cross zero.
9. **Attacks and limits** — selected Phase 10 subset and token-preservation proxy; explain that initial misses and invalid mutations limit interpretation.
10. **Live CLI and takeaways** — ingest a real Java file, check its method-reordered version, read real scores and measured latency; end with corpus expansion as next step.

## Two-minute CLI demo script

Start in the repository root with Java 17 available. In PowerShell, run:

```powershell
\.\mvnw.cmd exec:java "-Dexec.mainClass=shuffleguard.Main" "-Dexec.args=ingest --db target\phase12_demo.sqlite --id writer --mode code --file sample_data\java\Writer.java"
\.\mvnw.cmd exec:java "-Dexec.mainClass=shuffleguard.Main" "-Dexec.args=check --db target\phase12_demo.sqlite --mode code --file sample_data\java\Writer_methods_reversed.java"
```

Narration:

- **0:00–0:20:** “This is ShuffleGuard, a research prototype. The pair is a real checked-in Java file and a copy with the methods reversed.”
- **0:20–0:45:** Run the ingest command. Explain that this stores the source in a persistent SQLite-backed index using the actual pipeline.
- **0:45–1:15:** Run the check command. Point to the candidate name, score, shared fingerprints, and the measured L1 and L2+L3 times in the CLI output. Read the output produced in this run; do not quote a cached or expected score.
- **1:15–1:40:** Explain the result in terms of candidate filtering, order-free block matching, and exact token verification. State that a score is a lead for review, not a plagiarism verdict.
- **1:40–2:00:** State the main limitation: Phase 1's offline benchmark is small and reuses four positive source documents; Phase 11 does not establish that ShuffleGuard beats the baselines.

The commands create or update `target/phase12_demo.sqlite`. Choose a new `--db` path to get an empty index. The process reports current measured timings, which vary between runs.

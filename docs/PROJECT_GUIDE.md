	# ShuffleGuard project guide

This guide describes the checked-in Java code and saved results. It does not claim that the project beats every baseline or detects semantic paraphrases. The reproducibility limits and issues to tell your teacher are at the end.

## Part 1 — How to run it

### Windows setup

1. Install a **64-bit JDK 17**. For example, in PowerShell run `winget install EclipseAdoptium.Temurin.17.JDK`, then open a new PowerShell window. Verify with `java -version` and `javac -version`; both should report version 17. The project uses the JDK to compile, not only a Java runtime. [Adoptium installation instructions](https://adoptium.net/installation/) list current Windows installation choices; the package ID is listed in the [WinGet package repository](https://github.com/microsoft/winget-pkgs/tree/master/manifests/e/EclipseAdoptium/Temurin/17/JDK).
2. Get the project folder from the course submission or the provided repository link, and extract it if it is an archive. The repository address is not recorded in this guide, so use the copy/link supplied with the project rather than guessing one.
3. Open PowerShell and go to the project root:

   ```powershell
   cd D:\DAA_CP
   ```

   If the project is in another folder, use that folder instead. This root is the folder containing `pom.xml`, `mvnw.cmd`, `run-demo.bat`, `sample_data`, `src`, and `results`.
4. On the first build, Maven Wrapper may need network access to download Maven and project dependencies. No separate Maven installation is needed.

### Run the Swing window

From `D:\DAA_CP`, double-click `run-demo.bat`, or run:

```powershell
.\run-demo.bat
```

The batch file changes to its own folder, compiles the project, and opens `shuffleguard.ShuffleGuardApp` through `shuffleguard.Main --demo`. Keep the project root as the working folder because sample paths and the SQLite file use relative paths. The window has **Compare Files**, **Check a New File**, and **Paste Text** tabs.

### Run all tests

```powershell
cd D:\DAA_CP
.\mvnw.cmd test
```

The final clean-source run recorded in this project passed 76 JUnit tests with zero failures or errors. A non-fatal SLF4J message can appear; logging falls back to no output.

### Run the terminal CLI

Open PowerShell in `D:\DAA_CP`. These commands ingest the original Writer Java file into a local SQLite database, then check the methods-reversed file against it:

```powershell
.\mvnw.cmd exec:java "-Dexec.mainClass=shuffleguard.Main" "-Dexec.args=ingest --db target\writer-demo.sqlite --id writer --mode code --file sample_data\java\Writer.java"
.\mvnw.cmd exec:java "-Dexec.mainClass=shuffleguard.Main" "-Dexec.args=check --db target\writer-demo.sqlite --mode code --file sample_data\java\Writer_methods_reversed.java"
```

The check prints the top-C setting, number of indexed documents, measured L1 and L2+L3 times, candidates, and returned document scores. The default C is the number of indexed documents (or 1 if the database is empty). To set the cap explicitly, add `--top-c 10` to the `check` arguments. Other commands are `delete --db ... --id ...` and `rebuild --db ...`; see `Main.main` and `Main.run` in `src/main/java/shuffleguard/Main.java` or run:

```powershell
.\mvnw.cmd exec:java "-Dexec.mainClass=shuffleguard.Main" "-Dexec.args=--help"
```

For a clean repeat, choose a new database name or delete the old demo database from `target` first. The commands above do not compare every baseline or show highlighted spans: the CLI `check` command reports ShuffleGuard results only. Pasted text input, pairwise three-score tables, and colored matched-span details are available only in Swing.

### What is in `sample_data`

- `sample_data\text\alice_adventures_excerpt.txt` is the source text. `alice_paragraphs_reordered.txt` rearranges paragraphs; `alice_paragraphs_reversed.txt` reverses the paragraphs.
- `sample_data\java\Writer.java` and `FilterWriter.java` are OpenJDK 17 sources. `Writer_reordered_renamed.java` moves a method and renames parameters; `Writer_methods_reversed.java` reverses the outer members. `FilterWriter_reordered_renamed.java` is another reordered and renamed example.
- The two `shuffleguard_*.md` text files are copies of project documentation.
- Origins and license caveats are in `sample_data\README.md`. These are genuine source files and hand-made derivatives, not a large independent plagiarism corpus.

## Part 2 — Demo scripts for the teacher

The real saved sample measurements below are from `results/phase09b_demo/real_output.txt`; the 40-document check is from `results/phase09b_demo/check_40_code_docs.txt`. The times are measurements from that run and will vary on another machine.

### Swing demo (about 5–7 minutes)

1. **Open the app.** In File Explorer open `D:\DAA_CP`, then double-click `run-demo.bat`. Wait for the tabs to appear. Say: “This window runs the Java detector on actual files or pasted text. It compares each selected pair in one direction: the score is the fraction of File A’s content credited.”
2. **Compare reversed Alice paragraphs.** Click **Compare Files** → **Add files**. In the file picker, open `D:\DAA_CP\sample_data\text`, select `alice_adventures_excerpt.txt` and `alice_paragraphs_reversed.txt` (Ctrl-click the second file), and choose **Open**. Click **Compare**. Point to the row:

   | Pair | Plain LCS | Fingerprint overlap | ShuffleGuard |
   |---|---:|---:|---:|
   | Alice paragraphs fully reversed | 32.8% | 93.3% | 68.0% |

   Say: “For this reversed pair, ShuffleGuard is higher than order-sensitive plain LCS. The fingerprint baseline is higher than ShuffleGuard, so this example does not show ShuffleGuard winning against every baseline.”
3. **Open highlights and the shuffle report.** Double-click the Alice row. Show both text panes. The same color is used for a matched token span on both sides; the legend labels spans as **Match 1**, **Match 2**, and so on. Read the displayed report: Kendall-tau distance 91 and crossings 91. Explain that it describes the permutation among blocks actually matched by the implemented matcher, not a linguistic or paragraph parser.
4. **Compare reversed Java methods.** Close the detail window. In Compare Files remove the Alice files, then add `D:\DAA_CP\sample_data\java\Writer.java` and `D:\DAA_CP\sample_data\java\Writer_methods_reversed.java`. Click **Compare**. The saved row is Plain LCS 62.8%, Fingerprint overlap 93.7%, ShuffleGuard 70.9%. Say that ShuffleGuard is above plain LCS here, while fingerprint overlap scores higher. Double-click and point out colored spans and Kendall-tau/crossings 65.
5. **Populate the Check database.** Click **Check a New File**. The first time, the database list may be empty. Click **Add**, browse to `D:\DAA_CP\corpus\phase05\jdk17`, select Java source files (Ctrl-click to select multiple), and choose **Open**. For a quick demonstration, adding `Writer.java` is enough; the project’s recorded 40-file run used 40 unique JDK 17 files. The app classifies `.java` as code and checks a query against same-mode documents.
6. **Check the reversed Writer file.** Click **Choose file…**, open `D:\DAA_CP\sample_data\java`, select `Writer_methods_reversed.java`, and click **Check**. The results list shows percentage scores and a status such as “Checked against … files in … s”. In the saved 40-document run, the wall time was 0.040 s; L1 was 4.294 ms and L2+L3 was 34.678 ms. The top result was `Writer.java` at 70.9%, followed by unrelated real Java files at 31.6–39.2%. These are recorded results, not a promise of the time on the classroom computer.
7. **Open a Check result.** Double-click the `Writer.java` result to open the side-by-side detail window. Point to the exact normalized-token highlights and shuffle report. Close the app when done; the SQLite index is under `target\phase9b-demo-index.sqlite`.
8. **Optional Paste Text feature.** Click **Paste Text**, paste the Alice source excerpt into **Text A** and the reversed paragraphs into **Text B**, and click **Compare**. The same three score columns appear; double-click the pair for matched spans. Click **Add another text** to add more boxes (the app compares all pairs), choose **Text** or **Java code** from the selector, and use **Clear** to reset the boxes and results. Inputs need at least five normalized tokens to produce fingerprints; shorter input shows “Paste at least a few sentences” instead of a score.

### Terminal demo (about 5–7 minutes)

1. Open **PowerShell**. Run `cd D:\DAA_CP`. To show the saved three-column pair comparison and the recorded 40-file run, open these files in Notepad or VS Code:

   ```powershell
   notepad .\results\phase09b_demo\real_output.txt
   notepad .\results\phase09b_demo\check_40_code_docs.txt
   ```

   Read the reversed Alice and Writer rows from the table above. They were produced by `Phase09bDemoRun` using `CompareFilesService` and the persistent SQLite check service. The exact ShuffleGuard stage times, permutations, and all scores are saved in those files.
2. **Show a fresh live CLI check.** In the same PowerShell window run the two `mvnw.cmd exec:java` commands from Part 1. The first adds `Writer.java` to `target\writer-demo.sqlite`; the second checks `Writer_methods_reversed.java`. Point out the actual returned score and L1/L2+L3 timing lines. Say: “This is the CLI’s real current output; the timing can differ from the saved measurement.”
3. **Explain the boundary honestly.** The current terminal CLI has `ingest`, `check`, `delete`, and `rebuild`; it does not have a pairwise `compare` command, pasted-text entry, the three-column baseline table, or colored source highlights. Those features exist only in the Swing app. `Phase09bDemoRun` prints the three comparisons in a terminal, but rerunning it rewrites files and SQLite databases under `results\phase09b_demo`; use the saved transcript for a read-only presentation or back up that folder before rerunning it.
4. If the live terminal command fails, show the saved transcript files above, and explain that they are prior real output. Do not describe saved times as live measurements.

### If something fails live

- If Windows says Java is not found, reopen PowerShell after the JDK install and run `java -version`; check that it is JDK 17, not only a JRE.
- If Maven Wrapper cannot download Maven or a dependency, check internet access, then retry `.\mvnw.cmd test`. Do not claim a fresh build if it has not completed.
- If the Swing window opens but Check has no matches, add the original file to the database first, check that it is the same type (`.java` for Java code), then select the reversed file.
- If a query score or elapsed time differs from the transcript, show the live number and say timings and results can differ with settings and machine. Do not edit the score or hide a lower score.
- If the app cannot launch, use the terminal commands for the live ShuffleGuard check and the saved pairwise transcript for the three columns. State that the GUI did not launch; the terminal cannot show its color highlights.

## Part 3 — Syllabus mapping

### Topics from the listed syllabus only

| Syllabus unit and topic | Status | Where used | File, class and method | One-line explanation |
|---|---|---|---|---|
| Unit I — asymptotic notation | USED | Complexity analysis | `docs/proofs/complexity.md`; `SqliteShuffleGuard.checkTokens` | Gives upper-bound costs for hashing, indexing, candidate matching, and DP. |
| Unit I — best/average/worst case | USED, limited to asymptotic bounds | Complexity table | `docs/proofs/complexity.md` | Gives worst-case bounds and explains that frequent fingerprints can make index work large; it does not provide a separate best/average analysis for every method. |
| Unit I — correctness proofs | USED | Conditional theorems | `docs/proofs/winnowing_guarantee.md`; `docs/proofs/main_theorem.md`; `WinnowingTest.plantedSharedRunsAlwaysShareFingerprint` | Proves a shared run survives the L1 threshold under identical normalized tokens/settings, not every later pipeline stage. |
| Unit I — adversary technique | USED | Adaptive black-box mutation experiment | `Phase10Adversary.main`; `results/phase10_adversary/` | A hill-climber queries the real detector scores and keeps mutations that lower them; this is a limited synthetic experiment, not an adversary guarantee. |
| Unit I — DFS/BFS | RELATED, not directly in the syllabus | `src/main/java/shuffleguard/matching/HopcroftKarpMatcher.java` (`match`) | Hopcroft–Karp uses layered BFS/DFS internally to find augmenting paths, but the project studies bipartite matching rather than general graph traversal. |
| Unit I — topological sort | NOT USED | — | — | The project does not build or order a directed acyclic graph. |
| Unit II — divide and conquer | USED | LCS alignment recovery | `HirschbergLcs.align` in `src/main/java/shuffleguard/dp/HirschbergLcs.java` | Splits one sequence and recursively joins LCS alignments. |
| Unit II — recurrences | RELATED, not directly analyzed as a syllabus topic | Hirschberg complexity argument | `docs/proofs/hirschberg_lcs.md` | The proof reasons about recursive subproblem areas, but does not teach or solve a named recurrence. |
| Unit II — Master theorem | NOT USED | — | — | No Master theorem derivation is used. |
| Unit II — randomized algorithms | USED | Randomized Rabin–Karp | `RandomizedRabinKarp.hashAll`, `RandomizedRabinKarp.slide`; `TokenEncoder.encodeTogether`; `docs/proofs/rolling_hash.md` | A seeded random base is used for rolling hashes; an exact token dictionary avoids symbol collisions while the vocabulary fits below the modulus. |
| Unit II — modular exponentiation | NOT USED as a standalone algorithm | — | Rolling hash uses modular arithmetic in `RandomizedRabinKarp`, but no modular exponentiation algorithm is taught or evaluated | Do not claim this syllabus topic as covered. |
| Unit II — Karatsuba | NOT USED | — | — | No fast integer multiplication algorithm is implemented. |
| Unit II — Euclid | NOT USED as a syllabus algorithm | — | — | Prime selection may call Java library routines, but the project does not implement or analyze Euclid’s algorithm. |
| Unit III — dynamic programming | USED | LCS and local alignment | `LcsReference.align`; `HirschbergLcs.align`; `SmithWaterman.align` | LCS and Smith–Waterman use dynamic programming; tests compare Hirschberg with the reference. |
| Unit IV — greedy correctness proofs | USED | Fingerprint selection and block matching | `Winnower.fingerprints`; `GreedyMatcher.match`; `docs/proofs/greedy_matching.md` | Chooses each window minimum and then descending-weight edges; a conditional one-half weighted matching proof is documented. |
| Unit IV — Huffman coding | NOT USED | — | — | No prefix code is built. |
| Unit IV — scheduling | NOT USED | — | — | No jobs or schedules are optimized. |
| Unit IV — backtracking | NOT USED | — | — | No search tree with undo/backtrack is used. |
| Unit V — Ford–Fulkerson | NOT USED | — | — | No flow network or Ford–Fulkerson implementation is present. |
| Unit V — max-flow min-cut | NOT USED | — | — | The detector matches bipartite blocks but does not compute a flow or cut. |
| Unit V — bipartite matching | USED | Order-free block pairing | `BlockMatchGraph.fromBlocks`; `GreedyMatcher.match`; `HopcroftKarpMatcher.match`; `HungarianMatcher.match` | Blocks are vertices on two sides and fingerprint containment gives edges; three matching methods are compared. |
| Unit VI — NP-completeness | NOT USED | — | — | No NP-completeness proof or hardness reduction is included. |
| Unit VI — ILP | NOT USED | — | — | No integer linear program is formulated or solved. |

### Project techniques outside the syllabus list

| Project technique | Project files/classes | Nearest syllabus idea it builds on | What we actually use it for |
|---|---|---|---|
| Hirschberg linear-space LCS | `dp/HirschbergLcs.java`, `docs/proofs/hirschberg_lcs.md` | Unit II divide-and-conquer; Unit III LCS/DP | Recovers an exact LCS alignment using linear DP workspace plus alignment output. |
| Rabin–Karp and winnowing | `hashing/RandomizedRabinKarp.java`, `l1/Winnower.java` | Unit II randomized algorithms | Hashes k-grams and keeps rightmost window minima as document/block fingerprints. |
| Content-defined chunking (CDC) | `core/ContentDefinedChunker.java` | Related to Unit II rolling hash and Unit IV greedy boundary choice | Cuts blocks when a rolling-hash condition is met, subject to min/max lengths. |
| Containment-weighted matching | `matching/BlockMatchGraph.java`, `matching/GreedyMatcher.java` | Unit V bipartite matching; Unit IV greedy | Weights edges by the fraction of the source block’s fingerprints covered. |
| Hopcroft–Karp | `matching/HopcroftKarpMatcher.java` | Unit V bipartite matching | Computes maximum cardinality on the unweighted thresholded graph; it is not a max-flow lesson here. |
| Hungarian assignment | `matching/HungarianMatcher.java` | Unit V weighted bipartite matching | Serves as maximum-weight reference, using a dense assignment matrix. |
| Kendall-tau and crossings | `matching/ShuffleReport.java` | No direct listed topic; builds on permutation counting | Summarizes reorder among matched blocks. |
| SQLite persistent index | `realtime/SqliteShuffleGuard.java` | No direct listed topic; uses the Unit II index output | Stores documents, token IDs, and fingerprint information across runs. |
| Swing user interface | `ShuffleGuardApp.java`, `CompareFilesService.java` | No direct listed topic; displays algorithm output | Lets a user compare files, view matched spans, and query a local database. |
| JUnit tests and Maven Wrapper | `src/test/java/`, `pom.xml`, `mvnw.cmd` | Supports algorithm verification and reproducibility | Builds and checks the Java 17 project; tooling itself is outside the algorithms syllabus. |

The project does **not** use maximum flow to implement the matching. A matching problem can be reduced to flow in theory, but that is not what the code does; do not say that it implements Ford–Fulkerson.

## Part 4 — Split among four members

Split the explanation, not just the file count. Members 1 and 2 should rehearse the detector’s hardest correctness and matching points together so the core theory is shared. Each person should understand the input and output passed between their part and the next.

### Member 1 — Tokens, hashes, L1, and chunk boundaries

**Files/classes:** `src/main/java/shuffleguard/core/Document.java` (`Document`); `Block.java` (`Block`); `Tokenizer.java`, `TextTokenizer.java`, `CodeTokenizer.java`; `src/main/java/shuffleguard/hashing/Normalizer.java` (`normalizeWithOffsets`), `TokenEncoder.java` (`encodeTogether`), `RandomizedRabinKarp.java` (`hashAll`, `slide`); `src/main/java/shuffleguard/l1/Winnower.java` (`fingerprints`), `InvertedFingerprintIndex.java` (`add`, `query`); `src/main/java/shuffleguard/core/Chunker.java`, `ContentDefinedChunker.java`, `FixedSizeChunker.java`, `LineChunker.java`, `ParagraphChunker.java`, `SegmentChunker.java`, and `BlockFingerprints.java` (`fingerprints`).

**In one line:** turns raw text/code into normalized tokens, fingerprints, index candidates, and reusable content-based blocks.

**Syllabus:** Unit I asymptotic/correctness (limited); Unit II randomized algorithms and divide-and-conquer relation; Unit IV greedy selection. CDC and winnowing are beyond the listed syllabus.

**Tests:** `src/test/java/shuffleguard/core/TokenizerTest.java`; `src/test/java/shuffleguard/hashing/RandomizedRabinKarpTest.java`; `src/test/java/shuffleguard/l1/WinnowerTest.java`; `src/test/java/shuffleguard/core/ContentDefinedChunkerTest.java`; `src/test/java/shuffleguard/core/Phase05ChunkerTest.java`.

**Proofs to explain:** `rolling_hash.md`; `winnowing_guarantee.md`; `boundary_resynchronization.md`. State the 17-token L1 condition, the shared-normalization assumption, the top-C caveat, and why “within a few blocks” is only measured, not proved for every edit.

**Five questions this member owns:**

1. Why encode tokens with an exact dictionary before hashing?
2. How does the rolling update avoid recomputing the full k-gram?
3. Why does a shared run of 17 normalized tokens yield a shared L1 fingerprint?
4. What does rightmost-minimum tie-breaking change in `Winnower.fingerprints`?
5. Does CDC guarantee the next physical boundary reappears within m tokens after an edit? Why not?

### Member 2 — Blocks, bipartite matching, L3, shuffle report

**Files/classes:** `src/main/java/shuffleguard/matching/BlockMatchGraph.java` (`fromBlocks`, `fromFingerprintSets`); `BlockMatchEdge.java`; `GreedyMatcher.java` (`match`); `HopcroftKarpMatcher.java` (`match`); `HungarianMatcher.java` (`match`); `BlockCoverage.java` (`score`); `Level3Scorer.java` (`score`); `ShuffleReport.java` (`from`); `src/main/java/shuffleguard/dp/LcsReference.java` (`align`); `HirschbergLcs.java` (`align`); `SmithWaterman.java` (`align`); result/record classes under `src/main/java/shuffleguard/matching/` and `src/main/java/shuffleguard/dp/`.

**In one line:** pairs blocks without requiring order, then checks exact token overlap inside selected pairs and reports their recovered permutation.

**Syllabus:** Unit III DP and LCS; Unit IV greedy proof; Unit V bipartite matching. Hirschberg, Smith–Waterman, and Kendall-tau are beyond the stated syllabus list.

**Tests:** `src/test/java/shuffleguard/matching/MatchingTest.java`; `src/test/java/shuffleguard/matching/Level3ScorerTest.java`; `src/test/java/shuffleguard/dp/LcsAlgorithmsTest.java`; `src/test/java/shuffleguard/theory/Phase08TheoryTest.java`.

**Proofs to explain:** `greedy_matching.md`; `hirschberg_lcs.md`; the selected-edge conditions in `main_theorem.md`. Explain the one-half guarantee only for nonnegative weights and a full greedy scan; it is not a guarantee of the detector’s final score.

**Five questions this member owns:**

1. How are block edges weighted in `BlockMatchGraph.fromBlocks`?
2. What does the greedy one-half guarantee compare, and what assumptions does it need?
3. Why does `HirschbergLcs.align` use linear DP workspace?
4. Why is an L2 edge not enough to guarantee that L3 credits the pair?
5. What do Kendall-tau distance and crossings mean in `ShuffleReport.from`?

### Member 3 — Data, baselines, and experiments

**Files/classes:** `src/main/java/shuffleguard/corpus/CorpusLoader.java` (`load`), `CorpusSplit.java` (`noLeakage`); `src/main/java/shuffleguard/inject/PlagiarismInjector.java` (`inject`), `Recipe.java`, `RecipeParams.java`, `InjectedPair.java`; `src/main/java/shuffleguard/baseline/Detector.java`, `PlainLcsDetector.java`, `MossStyleDetector.java`, `GreedyStringTilingDetector.java`, `RabinKarpSetDetector.java`; `src/main/java/shuffleguard/experiments/Phase01Corpus.java`, `Phase02Baselines.java`, `Phase03Hashing.java`, `Phase04L1.java`, `Phase05Chunking.java`, `Phase06Matching.java`, `Phase07Dp.java`, `Phase10Adversary.java`, `Phase11Evaluation.java`.

**In one line:** constructs labeled copies, scores the baselines, runs the experiments, and records metrics with fixed seeds.

**Syllabus:** Unit I adversary technique and analysis; Unit II randomized hashing; Unit III LCS comparisons; Unit IV greedy and Unit V matching comparisons. Corpus generators and evaluation statistics are outside the algorithms topics.

**Tests:** `src/test/java/shuffleguard/corpus/CorpusSplitTest.java`; `src/test/java/shuffleguard/inject/InjectorTest.java`; `src/test/java/shuffleguard/baseline/BaselineDetectorTest.java`; `src/test/java/shuffleguard/experiments/Phase10AdversaryTest.java`; plus Member 1/2’s listed hash, winnowing, matching, and theory tests.

**Proofs/results to explain:** `docs/claims.md`; `docs/proofs/adversary_bound.md`; `results/phase01_corpus/dataset_card.md`; `results/phase11_eval/main_table.csv`, `significance.csv`, `error_analysis.md`; `results/phase10_adversary/weaknesses_found.md`.

**Five questions this member owns:**

1. What data are real and what transformations are machine-generated in Phase 1?
2. How does `CorpusSplit.noLeakage` check that sources do not cross splits?
3. Why does this result not prove ShuffleGuard is better than MOSS or GST?
4. What exactly does the Phase 10 hill-climber observe and change?
5. Why is the Phase 11 recall near 0.50, and why is the small negative set important?

### Member 4 — Persistent engine, terminal app, Swing demo, and packaging

**Files/classes:** `src/main/java/shuffleguard/realtime/SqliteShuffleGuard.java` (`ingest`, `check`, `delete`, `rebuild`, `checkTokens`); `src/main/java/shuffleguard/Main.java` (`main`, `run`); `src/main/java/shuffleguard/ShuffleGuardApp.java` (`compareSelected`, `checkQuery`, `openDetail`, `applyHighlights`); `src/main/java/shuffleguard/CompareFilesService.java` (`compare`); `src/main/java/shuffleguard/experiments/Phase09Realtime.java`, `Phase09bDemoRun.java`; root `run-demo.bat`, `pom.xml`; `scripts/run-phase.ps1`; `README_reproduce.md`; `results/phase09b_demo/`.

**In one line:** persists fingerprints and documents, exposes the detector through CLI and Swing, and connects the files to the result artifacts.

**Syllabus:** Unit I complexity and correctness; Unit II fingerprints; Units III–V through the called detector stages. SQLite, Swing, Maven, and user-interface work are not syllabus algorithms.

**Tests:** `src/test/java/shuffleguard/realtime/SqliteShuffleGuardTest.java`; `src/test/java/shuffleguard/CompareFilesServiceTest.java`; all 76 tests via `mvnw.cmd test`.

**Proofs/results to explain:** `docs/proofs/complexity.md`; conditional guarantees from `main_theorem.md`; measured 40-file output in `results/phase09b_demo/check_40_code_docs.txt`.

**Five questions this member owns:**

1. What does `SqliteShuffleGuard.ingest` persist, and how does `check` use it?
2. How does `CompareFilesService.compare` keep the GUI score aligned with the engine?
3. Which exact output appears in CLI `check`, and which features exist only in Swing?
4. What does the 40-file timing include, and what does it exclude?
5. Why can the top-C cap reduce recall even when L1 found the right document?

### How the four parts connect

Member 1 provides normalized token sequences, fingerprints, index hits, and blocks. Member 2 receives block pairs and computes exact verified coverage and the shuffle report. Member 3 provides the data, ground-truth labels, baseline scores, and evaluation that tests those stages. Member 4 saves index data and calls the same pipeline from CLI/Swing, displaying the scores and timing. The evaluation and demo both depend on the same core methods; the GUI is not a separate detector.

**Most important shared part:** the core path from tokens through L1, L2, and L3. Members 1 and 2 should both be ready to explain it: a good UI cannot rescue a wrong score, and a correct theorem covers only its stated conditions.

## Part 5 — Questions the teacher may ask

Answers are intentionally short and point to the implementation. “MOSS-style” and “JPlag-style” mean the project’s simplified baselines, not the complete external tools.

1. **[Easy] What does ShuffleGuard do?** It normalizes a document, filters candidates by fingerprints, matches blocks without order, then checks exact token alignment. See `SqliteShuffleGuard.checkTokens` and `Level3Scorer.score`.
2. **[Medium] How is it different from MOSS?** The project’s `MossStyleDetector.score` uses document-level k-gram winnowing and shared fingerprint overlap. ShuffleGuard adds content-defined blocks, block matching, and L3 checking; Phase 11 does not establish that the full system beats the MOSS-style baseline.
3. **[Medium] How is it different from JPlag?** This project has a simplified `GreedyStringTilingDetector.score` baseline. JPlag already addresses moved code fragments/blocks, so “detects reordering” is not a new advantage over JPlag; the project’s experiment compares only its implemented GST baseline.
4. **[Easy] Why compare plain LCS?** `PlainLcsDetector.score` gives an order-sensitive reference. The reversed Alice pair scores 32.8% for plain LCS and 68.0% for ShuffleGuard in `real_output.txt`, while fingerprint overlap scores 93.3%.
5. **[Medium] Why not use only `diff`?** A line diff is order-sensitive and tied to text lines; it does not provide this project’s block-level order-free matching and containment score. It can still be useful as a display tool, but it is not the detector’s scoring method.
6. **[Medium] Why Rabin–Karp?** `RandomizedRabinKarp` updates a k-gram hash in constant work per slide after initialization. It lets the system fingerprint local token runs without hashing every k-gram from scratch.
7. **[Medium] What makes the hash randomized?** A seeded base is chosen for the polynomial hash; `rolling_hash.md` derives a per-pair collision bound assuming injective token IDs and uniform base choices. Hashes are filters, not proof that tokens are equal.
8. **[Easy] What is the exact token dictionary for?** `TokenEncoder` gives distinct tokens different field IDs while the vocabulary is smaller than the modulus. This is an assumption needed for the hash collision argument in `docs/proofs/rolling_hash.md`.
9. **[Hard] What is the winnowing guarantee?** `winnowing_guarantee.md` proves that a shared normalized run of `w+k-1` tokens contains a window of `w` identical k-gram hashes, so both sides choose a shared minimum. With the Phase 4 L1 values this is 17 tokens; it guarantees passing the L1 threshold, not surviving top-C or receiving an L2/L3 match.
10. **[Medium] Why choose the rightmost minimum?** `Winnower.fingerprints` removes trailing hashes with `>=`, so equal minima retain the later position. The proof and test `minimumTiesChooseTheRightmostKGram` use the same deterministic rule.
11. **[Medium] How does CDC help after inserted junk?** `ContentDefinedChunker` cuts based on local rolling-hash windows rather than a fixed token count, so later boundaries can realign after local edits. `boundary_resynchronization.md` reports sampled measurements and explicitly does not prove a worst-case next-boundary limit.
12. **[Easy] Why ignore block order at L2?** `BlockMatchGraph.fromBlocks` compares fingerprint sets across every source/query block pair without requiring equal positions. This allows moved blocks to be paired; L3 then checks the selected pairs.
13. **[Medium] Why use containment instead of Jaccard?** Containment divides shared fingerprints by the source block’s fingerprint count, so extra fingerprints on the other block do not enlarge the denominator. The ablation is in `results/phase11_eval/ablation_table.csv`; it does not alone prove containment is always better.
14. **[Hard] How does matching work?** `BlockMatchGraph.fromBlocks` creates thresholded weighted edges; `GreedyMatcher.match` takes descending-weight edges if both endpoints are free. `HungarianMatcher.match` is the weighted reference and `HopcroftKarpMatcher.match` maximizes cardinality on the unweighted graph.
15. **[Medium] Why max flow?** The project does **not** implement max-flow or Ford–Fulkerson. It directly implements greedy, Hopcroft–Karp, and Hungarian matching; do not say its matching code is a flow algorithm.
16. **[Hard] What does the greedy one-half bound mean?** In `greedy_matching.md`, greedy’s total nonnegative matching weight is at least half the optimal weight for that graph, because an optimal edge can be blocked by a selected edge at one of its endpoints. It is not a lower bound on final document similarity or detection recall.
17. **[Hard] What is the complexity of each stage?** `docs/proofs/complexity.md` gives normalization/L1 O(n), index query O(R+M log M), dense L2 O(bA·bB·f), greedy O(E log E), and Hirschberg L3 O(sum nᵢmᵢ). Index query can visit many postings, so no worst-case sublinear guarantee is claimed.
18. **[Medium] Why use Hirschberg?** `HirschbergLcs.align` recovers an LCS using rolling DP rows and divide-and-conquer. It keeps auxiliary DP space O(min(n,m)), excluding the alignment output; time remains O(nm).
19. **[Medium] What is Smith–Waterman used for?** `SmithWaterman.align` finds a best local region with the configured match, mismatch, and gap scores. The current final coverage score uses exact LCS on matched blocks; local alignment is available for diagnostics rather than replacing that exact score.
20. **[Medium] What is the cheater, and is it real?** `Phase10Adversary` mutates token sequences, asks the real baseline/pipeline scorers for scores, and keeps changes that lower the score. It is an executable black-box experiment, but the content mutations are generated, preservation is surface-token overlap, and this is not a real student or semantic attacker.
21. **[Easy] What data are real and what is generated?** The sample texts and Java sources are real files described in `sample_data/README.md`; reordered/renamed examples are hand-derived. Phase 1 generated labeled variants from a very small number of sources, while Phase 10 generated attack mutations.
22. **[Medium] What did Phase 5 show?** `stability.csv` and `docs/claims.md` report observed resynchronization means of 1.461 blocks for code insertions, 1.400 for text insertions, 1.500 for code deletions, and 1.333 for text deletions, conditional on trials with a matching boundary. The guide does not turn those sample means into a guarantee.
23. **[Medium] What did Phase 8 weaken?** `main_theorem.md` proves conditional results: L1 threshold survival for a shared run, and positive exact credit only if an intact complete block creates an edge and the matcher selects it. It explicitly denies an unconditional end-to-end recall theorem.
24. **[Medium] What did Phase 11 find?** `main_table.csv` reports overall mean-of-five-run AUC 0.782273 and F1 0.667026 at threshold 0.5; paired AUC intervals include zero against every baseline. The small negative set limits interpretation.
25. **[Hard] Why is recall about 0.50?** The mean of per-seed recalls is 0.500500 at threshold 0.5 in the Phase 11 table. The error report’s mean-score ensemble has recall 0.515500 (2,062 of 4,000 positives); these are different summaries, and many medium/hard edited variants score below threshold.
26. **[Medium] What can the top-C cap do?** `SqliteShuffleGuard.checkTokens` truncates candidates after L1 ranking. `main_theorem.md` and `Phase08TheoryTest.topCCanDiscardAQualifyingSourceByRank` show that a true document can be removed even after it passes the L1 threshold.
27. **[Easy] What if two students use different words?** Exact token matching can miss paraphrases and synonyms. Text normalization lowercases and strips punctuation, but it is not semantic language understanding; this limitation is stated in `docs/claims.md` and `README_reproduce.md`.
28. **[Hard] Is this problem NP-hard?** The project does not prove that its plagiarism-detection task is NP-hard, and no NP-completeness reduction appears in the code or proofs. The implemented subproblems are solved with the algorithms described in `docs/proofs/complexity.md`.
29. **[Medium] Can it fail?** Yes: edits can remove long shared runs, chunking can divide copied material, matching can choose a competing edge, and top-C can discard the candidate. The conditional limitations are listed in `docs/proofs/main_theorem.md`.
30. **[Medium] What would you improve next?** Add a larger licensed corpus with many independent negative documents, evaluate on external data, and test semantically preserved code/text attacks. Also add a C control to Swing so the interface matches the claim in `docs/claims.md`.
31. **[Easy] Why not claim the highest score wins?** On reversed Alice and Writer examples the fingerprint baseline scores 93.3% and 93.7%, above ShuffleGuard’s 68.0% and 70.9%. Those values are in `results/phase09b_demo/real_output.txt`; ShuffleGuard only exceeds plain LCS on these examples.
32. **[Medium] What does the shuffle report describe?** `ShuffleReport.from` orders matched block pairs by source position and counts inversions/crossings in their target order. It describes the matched block alignment, not a parser’s exact method permutation in every file.
33. **[Medium] What is the 40-document timing?** `check_40_code_docs.txt` says the check call took 0.040 s; index ingestion took 0.429 s separately, L1 4.294 ms and L2+L3 34.678 ms. This was one measured run on one machine and the top non-copy scores were real results.
34. **[Easy] What does the GUI highlight?** `CompareFilesService.compare` maps matched normalized-token LCS positions back to raw file offsets; `ShuffleGuardApp.applyHighlights` colors corresponding offsets. Because normalization can map different identifiers to a common class, a highlight means normalized-token alignment, not always identical raw spelling.
35. **[Medium] Why do compare scores depend on file order?** Scores use the source document’s coverage as denominator, so they are asymmetric. `CompareFilesService.compare(first, second)` scores coverage from the first file; switch the order and the denominator may differ (`docs/problem.md`).

## Part 6 — Project in simple words

ShuffleGuard is a Java program that looks for copied material even when a person moves paragraphs or code blocks, changes identifier names, or adds unrelated material. It compares normalized tokens, so it can find repeated structure without understanding the meaning of a passage. It is not a semantic plagiarism detector. Its Swing app can compare files, check a new file against SQLite, or compare pasted samples from memory.

The system first normalizes and tokenizes each file or pasted sample. A rolling hash fingerprints short token groups; winnowing selects a small set of those fingerprints. The L1 index uses shared fingerprints to find likely documents. For each candidate, content-defined chunking makes blocks. L2 compares the block fingerprint sets and matches blocks without relying on their order. L3 runs Hirschberg LCS on matched pairs and counts exact normalized tokens. The score is coverage of the source file, so it is directional. For the GUI, `CompareFilesService` also maps matched token positions back to the original character offsets, which lets `ShuffleGuardApp` show the two inputs side by side with same-color spans and a shuffle summary.

**Technology actually used:** Java 17; Maven Wrapper (`mvnw.cmd`) and Maven; JUnit 5 tests; SQLite through sqlite-jdbc for the persistent index; Java Swing for the desktop app; Java ImageIO/AWT for the saved plots. JFreeChart is listed as a Maven dependency but the saved plots are drawn with ImageIO/AWT; do not say they are JFreeChart charts. No Python implementation or Python API is present in this Java-only project. See `pom.xml`, `src/main/java/shuffleguard/`, and `src/test/java/`.

**30-second spoken summary:** “ShuffleGuard checks whether two documents share copied material after blocks have moved. It first uses rolling-hash fingerprints to find candidates, then matches content-based blocks without their original order, and finally verifies exact token matches with LCS. We built a Java desktop and terminal demo and compared it with four baselines. Our results are limited by a small benchmark; they do not show that we beat every baseline.”

**Two-minute spoken summary:** “The problem we studied is that a simple sequence comparison can miss copying if paragraphs or methods are reordered. ShuffleGuard turns text or Java code into normalized tokens. A seeded Rabin–Karp rolling hash and winnowing make document fingerprints; the inverted index uses them to shortlist possible matches. Each candidate is split into content-defined blocks. We compare block fingerprints and use bipartite matching so moved blocks can still match. Then Hirschberg LCS checks exact token alignment inside chosen block pairs. This produces a source-coverage score and a report of the order among matched blocks. The Swing app compares files, shows Plain LCS, fingerprint overlap, and ShuffleGuard, and opens matched spans; the CLI can ingest and check files in SQLite. On the reversed Alice sample, LCS is 32.8%, ShuffleGuard 68.0%, and fingerprint overlap 93.3%. On reversed Writer methods they are 62.8%, 70.9%, and 93.7%. So ShuffleGuard handles these shuffles better than plain LCS, but the fingerprint baseline is higher in both examples. In Phase 11 the mean AUC is 0.782273, but paired intervals overlap zero against all baselines. We therefore present this as a working prototype and course project, not as proof of state-of-the-art plagiarism detection. The dataset has only four positive source documents and 26 negatives, so testing on a larger external corpus is the main next step.”

## Things to fix before the demo

1. **Swing top-C limitation:** the Swing Check tab uses the database-size default and has no top-C input control. The CLI accepts `--top-c`; do not tell the teacher the Swing window can configure C.
2. **Terminal feature limitation:** the CLI does not show the three comparison columns, pasted-text entry, or colored source highlights. Those are Swing features. `Phase09bDemoRun` prints all three real pair scores as a batch experiment, but it rewrites files under `results/phase09b_demo` when run.
3. **Short pasted input:** Paste Text needs at least five tokens after normalization to produce fingerprints. It shows a plain prompt instead of returning a score for shorter input.
4. **Small and generated benchmark:** Phase 11 has 4,000 generated positives from four source documents and 26 negatives. This is not enough evidence for broad performance claims; explain this limitation when showing the research results.
5. **Uneven comparison result:** in both fully reversed demo pairs, fingerprint overlap scores above ShuffleGuard. State this openly; the example demonstrates a gain over plain LCS for those pairs, not a win over every baseline.
6. **Timing varies:** the saved 40-file check time is 0.040 seconds, but a live measurement may differ. Read the live time if demonstrating live, or call the saved output a prior recorded run.
7. **JDK sample licensing:** `sample_data/README.md` points to the OpenJDK source/license context. Keep the notices and check the license before redistributing the sample files.

SLIDES 
PERSON 1 - 1,2,4
PERSON 2 - 5,6,7
PERSON 3 - 9,10,12
PERSON 4 - 3,8,11
# ShuffleGuard

ShuffleGuard is a Java 17 research prototype for finding reused material in text and Java source after blocks have been reordered. It combines document fingerprints, content-defined blocks, order-free block matching, and exact LCS checks. Its Swing app makes the scores and matched spans easy to inspect.

This is an experimental course project, not an automatic plagiarism verdict. Its benchmark is small and generated, and the results do not show that ShuffleGuard is better than every baseline.

## Features

- **Compare Files:** compare two or more text or Java files. The pair table shows Plain LCS, fingerprint overlap, and ShuffleGuard scores. Open a pair to see matched spans and the shuffle report.
- **Check a New File:** keep documents in a local SQLite index, add or remove files, and check a new file against the indexed documents.
- **Paste Text:** compare multiple pasted text or Java code entries through the same comparison service without creating input files.
- **Command line:** ingest, check, delete, and rebuild a persistent SQLite index.
- **Experiments:** baseline comparisons, ablations, sensitivity analysis, and saved experiment results are under `results/`.

## Requirements

- Windows with a 64-bit Java Development Kit (JDK) 17.
- Internet access may be needed on the first run so the Maven Wrapper can download Maven and project dependencies.
- A separate Maven installation is not needed; use the checked-in `mvnw.cmd`.

## Run the Swing app

From PowerShell, open the repository folder and launch the app:

```powershell
cd D:\DAA_CP
.\run-demo.bat
```

You can also double-click `run-demo.bat` in File Explorer. The app opens with the **Compare Files**, **Check a New File**, and **Paste Text** tabs. The demo files are in `sample_data\text` and `sample_data\java`.

## Run tests

```powershell
cd D:\DAA_CP
.\mvnw.cmd test
```

The recorded test run passed 76 JUnit tests. See `README_reproduce.md` for the experiment and reproducibility commands.

## Run the command-line index

These example commands create a local database in `target`, add the original Writer source, and check a reordered version against it:

```powershell
.\mvnw.cmd exec:java "-Dexec.mainClass=shuffleguard.Main" "-Dexec.args=ingest --db target\writer-demo.sqlite --id writer --mode code --file sample_data\java\Writer.java"
.\mvnw.cmd exec:java "-Dexec.mainClass=shuffleguard.Main" "-Dexec.args=check --db target\writer-demo.sqlite --mode code --file sample_data\java\Writer_methods_reversed.java"
```

The check output includes the selected top-C setting, candidate count, per-stage timings, and ranked matches. By default, top-C is the database size. Available operations are `ingest`, `check`, `delete`, and `rebuild`; run `--help` for usage. Choose a fresh database path when you want to repeat the example from an empty index.

The command-line check reports ShuffleGuard scores. The three-score comparison table, pasted-text workflow, and colored matched-span window are features of the Swing app.

## How it works

1. Input text or Java is normalized and tokenized.
2. Seeded Rabin–Karp hashes and winnowing fingerprints identify likely shared content.
3. Content-defined chunking creates blocks whose boundaries depend on token content.
4. The matcher builds a bipartite graph of blocks and pairs blocks using fingerprint containment, ignoring their overall order.
5. LCS verifies matched content and returns token alignments. The app can show aligned spans and a permutation-based shuffle report.

The L1 winnowing guarantee applies to a sufficiently long shared normalized token run passing the L1 threshold under the documented settings. A separate top-C truncation can still remove a candidate. Neither guarantee implies that every match survives all later stages.

## Saved evaluation summary

The Phase 11 held-out benchmark has **4,026 pairs**: 4,000 positives and 26 negatives. These positives reuse four source documents, so this is a small generated benchmark rather than an independent real-world corpus. At threshold 0.5, the five-seed ShuffleGuard result was:

| Measure | Result |
|---|---:|
| Mean AUC | 0.7823 |
| Precision | 1.000 |
| Recall | 0.501 |
| F1 | 0.667 |

GST had the highest baseline mean AUC at 0.8157. Paired AUC difference intervals overlapped zero for all baselines, so these results do not establish a statistically reliable ranking or superiority. The small negative set and reuse of a few positive sources limit what the benchmark can show. See `results/phase11_eval/main_table.csv`, `significance.csv`, and `error_analysis.md` for the underlying results.

The saved Swing-service demonstration includes reversed Alice paragraphs (Plain LCS 32.8%, fingerprint overlap 93.3%, ShuffleGuard 68.0%) and reversed Writer methods (62.8%, 93.7%, and 70.9%, respectively). In the saved 40-document Java check, the reversed Writer query took 0.040 seconds and ranked `Writer.java` first at 70.9%. These are individual recorded runs; they are not latency guarantees. Full transcripts are in `results/phase09b_demo/`.

## Project layout

- `src/main/java/shuffleguard/` — application, comparison, matching, hashing, DP, and experiment code.
- `src/test/java/` — JUnit 5 tests.
- `sample_data/` and `corpus/` — demo files and research corpus.
- `results/` — saved experiment results and `results/LEDGER.md`.
- `docs/` — claims, proofs, project guide, and threat model.
- `paper/` — paper sources and generated assets.
- `README_reproduce.md` — instructions for rebuilding experiments and paper assets.

## Technology

- Java 17
- Maven Wrapper
- JUnit 5
- SQLite JDBC for persistent indexing
- Java Swing for the desktop app
- JFreeChart for experiment plots where used

For the detailed demo script, syllabus mapping, and known limitations, see [`docs/PROJECT_GUIDE.md`](docs/PROJECT_GUIDE.md). For the precise claims and assumptions, see [`docs/claims.md`](docs/claims.md) and [`docs/proofs/`](docs/proofs/). All saved outputs are listed in [`results/LEDGER.md`](results/LEDGER.md).

# Reproducibility guide

ShuffleGuard is a Java 17 Maven project. On Windows, use the checked-in Maven Wrapper (`mvnw.cmd`); a system Maven installation is not required. All experiment random seeds are recorded in `configs/seeds.properties`. Maven dependencies and plugin versions are pinned by `pom.xml` and the wrapper files under `.mvn/wrapper/`.

## Requirements and data

- 64-bit Windows, Java 17, and enough free disk space for results and temporary SQLite indexes.
- Build dependencies are resolved by Maven from the pinned project configuration. The build may need network access on the first run if the Maven cache is empty.
- The offline corpus and benchmark are checked in under `corpus/` and `results/phase01_corpus/`. The saved run used Java sources and project text because external corpus downloads were unavailable. Review `results/phase01_corpus/dataset_card.md` before redistribution: repository source licensing was not independently established, and this benchmark is not an external plagiarism corpus.
- Do not regenerate Phase 1 unless intentionally replacing the saved dataset. Phase 11 reconstructs its historical split from the saved manifest and statistics; the current repository contains later files.

## Build and tests

From PowerShell in the repository root:

```powershell
.\mvnw.cmd test
```

The recorded Phase 11 run passed 76 JUnit tests. The latest test execution took about 7 seconds on the environment described in `results/phase00_setup/env_report.json`; build time depends on the local Maven cache.

## Regenerate experiments

Run experiments in order because each phase consumes earlier saved files. The commands below run the Java experiment classes directly through the Maven exec plugin:

`Makefile`'s `phase` target delegates to `scripts/run-phase.ps1`; it maps phase numbers to their actual Java runners (`N=08` runs proof tests, `N=09b` runs the saved demo workflow, and `N=12` regenerates paper assets). For example, with GNU Make installed, `make phase N=11` runs the full Phase 11 evaluation.

```powershell
.\mvnw.cmd -q compile exec:java "-Dexec.mainClass=shuffleguard.experiments.EnvReport"
.\mvnw.cmd -q compile exec:java "-Dexec.mainClass=shuffleguard.experiments.Phase01Corpus"
.\mvnw.cmd -q compile exec:java "-Dexec.mainClass=shuffleguard.experiments.Phase02Baselines"
.\mvnw.cmd -q compile exec:java "-Dexec.mainClass=shuffleguard.experiments.Phase03Hashing"
.\mvnw.cmd -q compile exec:java "-Dexec.mainClass=shuffleguard.experiments.Phase04L1"
.\mvnw.cmd -q compile exec:java "-Dexec.mainClass=shuffleguard.experiments.Phase05Chunking"
.\mvnw.cmd -q compile exec:java "-Dexec.mainClass=shuffleguard.experiments.Phase06Matching"
.\mvnw.cmd -q compile exec:java "-Dexec.mainClass=shuffleguard.experiments.Phase07Dp"
.\mvnw.cmd test # executable Phase 8 proof checks are in JUnit
.\mvnw.cmd -q compile exec:java "-Dexec.mainClass=shuffleguard.experiments.Phase09Realtime"
.\mvnw.cmd -q compile exec:java "-Dexec.mainClass=shuffleguard.experiments.Phase09bDemoRun"
.\mvnw.cmd -q compile exec:java "-Dexec.mainClass=shuffleguard.experiments.Phase10Adversary"
.\mvnw.cmd -q compile exec:java "-Dexec.mainClass=shuffleguard.experiments.Phase11Evaluation"
```

Each runner writes experiment-specific files under `results/phaseNN_*`. Some phases overwrite outputs and Phase 1 can change pair IDs/splits; preserve or back up the checked-in results if comparing against this submission. The Phase 11 runner evaluates 4,026 pairs for the full pipeline and six ablations over five seeds, then sweeps 20 settings on a 1,226-pair sensitivity subset. On the recorded Windows 11 / Java 17 machine it took roughly four minutes in this session; the runner does not persist wall-clock duration, and different JVM warmup, storage, or available heap can change this substantially. The 100,000-document Phase 9 synthetic index took 684.8 seconds to build and measured 30 queries after five warmups; this is not a guarantee for real data.

## Paper package

After the result files above exist, generate tables, macros, and figures:

```powershell
.\mvnw.cmd -q compile exec:java "-Dexec.mainClass=shuffleguard.paper.PaperAssets"
```

On a machine with GNU Make on PATH, the same action is `make paper-assets`. The generator reads only `results/`, writes LaTeX assets under `paper/tables/`, `paper/figures/`, and `paper/generated_metrics.tex`, and should be run before compiling `paper/main.tex`. The abstract values are generated macros from the Phase 11 main table, not manually maintained values.

## CLI demo

```powershell
.\mvnw.cmd exec:java "-Dexec.mainClass=shuffleguard.Main" "-Dexec.args=ingest --db target\demo.sqlite --id writer --mode code --file sample_data\java\Writer.java"
.\mvnw.cmd exec:java "-Dexec.mainClass=shuffleguard.Main" "-Dexec.args=check --db target\demo.sqlite --mode code --file sample_data\java\Writer_methods_reversed.java"
```

The CLI prints real scores and measured L1/L2+L3 times. Re-running the commands overwrites/updates the SQLite index; use a fresh database path for a clean demo. The saved 40-document example and its exact output are under `results/phase09b_demo/`.

## Known reproducibility limits

Reproduction uses the saved offline corpus, which has four positive source documents and only 26 negative pairs. Sensitivity intervals are based on five seeds but use a subset, and bootstrap source groups are few. Phase 10 mutates token sequences and its preservation score is surface-token overlap. No claim of generalization, semantic paraphrase detection, syntactically valid attacks, or guaranteed adversarial robustness follows from these results.

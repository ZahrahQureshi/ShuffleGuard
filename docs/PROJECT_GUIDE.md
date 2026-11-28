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


## Part 3 — Project in simple words

ShuffleGuard is a Java program that looks for copied material even when a person moves paragraphs or code blocks, changes identifier names, or adds unrelated material. It compares normalized tokens, so it can find repeated structure without understanding the meaning of a passage. It is not a semantic plagiarism detector. Its Swing app can compare files, check a new file against SQLite, or compare pasted samples from memory.

The system first normalizes and tokenizes each file or pasted sample. A rolling hash fingerprints short token groups; winnowing selects a small set of those fingerprints. The L1 index uses shared fingerprints to find likely documents. For each candidate, content-defined chunking makes blocks. L2 compares the block fingerprint sets and matches blocks without relying on their order. L3 runs Hirschberg LCS on matched pairs and counts exact normalized tokens. The score is coverage of the source file, so it is directional. For the GUI, `CompareFilesService` also maps matched token positions back to the original character offsets, which lets `ShuffleGuardApp` show the two inputs side by side with same-color spans and a shuffle summary.

**Technology actually used:** Java 17; Maven Wrapper (`mvnw.cmd`) and Maven; JUnit 5 tests; SQLite through sqlite-jdbc for the persistent index; Java Swing for the desktop app; Java ImageIO/AWT for the saved plots. JFreeChart is listed as a Maven dependency but the saved plots are drawn with ImageIO/AWT; do not say they are JFreeChart charts. No Python implementation or Python API is present in this Java-only project. See `pom.xml`, `src/main/java/shuffleguard/`, and `src/test/java/`.
